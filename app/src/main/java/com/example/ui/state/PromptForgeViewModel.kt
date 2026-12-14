package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferencesStore
import com.example.data.preferences.UserSettings
import com.example.data.repository.PromptRepository
import com.example.domain.engine.OfflinePromptEngine
import com.example.domain.model.GeneratedPromptResult
import com.example.domain.model.HistoryFilter
import com.example.domain.model.HistorySortOrder
import com.example.domain.model.IdeaValidationResult
import com.example.domain.model.PromptBlueprintBreakdown
import com.example.domain.model.PromptFocus
import com.example.domain.model.PromptRecord
import com.example.domain.model.PromptRequest
import com.example.domain.model.QuickIdeaPreset
import com.example.domain.model.TargetPlatform
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudioUiState(
  val ideaInput: String = "",
  val notesInput: String = "",
  val selectedPlatform: TargetPlatform = TargetPlatform.AUTO,
  val selectedFocus: PromptFocus = PromptFocus.BALANCED,
  val includeRealisticSeedData: Boolean = true,
  val includeAutomatedTests: Boolean = true,
  val currentVariantIndex: Int = 0,
  val activeRecordId: Long? = null,
  val generatedResult: GeneratedPromptResult? = null,
  val validationError: String? = null,
  val isGenerating: Boolean = false,
  val showCopiedFeedback: Boolean = false,
)

data class HistoryUiState(
  val searchQuery: String = "",
  val selectedFilter: HistoryFilter = HistoryFilter.ALL,
  val sortOrder: HistorySortOrder = HistorySortOrder.NEWEST_FIRST,
  val selectedDetailId: Long? = null,
  val isLoading: Boolean = true,
  val records: List<PromptRecord> = emptyList(),
  val totalCount: Int = 0,
  val pinnedCount: Int = 0,
)

data class ClearStudioSnapshot(
  val ideaInput: String,
  val notesInput: String,
  val selectedPlatform: TargetPlatform,
  val selectedFocus: PromptFocus,
  val currentVariantIndex: Int,
  val activeRecordId: Long?,
  val generatedResult: GeneratedPromptResult?,
)

sealed interface UiFeedbackEvent {
  data class Message(val text: String) : UiFeedbackEvent

  data class UndoClearStudio(val text: String) : UiFeedbackEvent

  data class UndoDeleteRecord(val text: String) : UiFeedbackEvent
}

@OptIn(FlowPreview::class)
class PromptForgeViewModel(
  private val repository: PromptRepository,
  private val preferencesStore: UserPreferencesStore,
  private val engine: OfflinePromptEngine = OfflinePromptEngine(),
) : ViewModel() {

  private val _studioState = MutableStateFlow(StudioUiState())
  val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  private val _selectedFilter = MutableStateFlow(HistoryFilter.ALL)
  private val _sortOrder = MutableStateFlow(HistorySortOrder.NEWEST_FIRST)
  private val _selectedDetailId = MutableStateFlow<Long?>(null)

  private val _feedbackEvents = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 4)
  val feedbackEvents: SharedFlow<UiFeedbackEvent> = _feedbackEvents.asSharedFlow()

  private var lastClearSnapshot: ClearStudioSnapshot? = null
  private var lastDeletedRecord: PromptRecord? = null
  private var initializedFromPrefs = false

  val userSettings: StateFlow<UserSettings> =
    repository.userSettings.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = UserSettings(),
    )

  val historyState: StateFlow<HistoryUiState> =
    combine(
        repository.allPrompts,
        _searchQuery,
        _selectedFilter,
        _sortOrder,
        _selectedDetailId,
      ) { allRecords, query, filter, sort, detailId ->
        val filtered =
          allRecords
            .filter { record ->
              when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.PINNED -> record.isPinned
                HistoryFilter.AUTO -> record.platform == TargetPlatform.AUTO
                HistoryFilter.ANDROID -> record.platform == TargetPlatform.ANDROID
                HistoryFilter.IOS -> record.platform == TargetPlatform.IOS
                HistoryFilter.FLUTTER -> record.platform == TargetPlatform.FLUTTER
                HistoryFilter.WEB -> record.platform == TargetPlatform.WEB
              }
            }
            .filter { record ->
              if (query.isBlank()) {
                true
              } else {
                val q = query.trim().lowercase()
                record.ideaTitle.lowercase().contains(q) ||
                  record.detectedDomain.lowercase().contains(q) ||
                  record.masterPrompt.lowercase().contains(q) ||
                  record.customNotes.lowercase().contains(q)
              }
            }

        val sorted =
          when (sort) {
            HistorySortOrder.NEWEST_FIRST ->
              filtered.sortedWith(
                compareByDescending<PromptRecord> { it.isPinned }.thenByDescending { it.updatedAtEpochMs }
              )
            HistorySortOrder.OLDEST_FIRST ->
              filtered.sortedWith(
                compareByDescending<PromptRecord> { it.isPinned }.thenBy { it.createdAtEpochMs }
              )
            HistorySortOrder.TITLE_AZ ->
              filtered.sortedWith(
                compareByDescending<PromptRecord> { it.isPinned }.thenBy {
                  it.ideaTitle.lowercase()
                }
              )
            HistorySortOrder.MOST_ITERATED ->
              filtered.sortedWith(
                compareByDescending<PromptRecord> { it.isPinned }
                  .thenByDescending { it.regenerationCount }
                  .thenByDescending { it.updatedAtEpochMs }
              )
          }

        val resolvedDetailId =
          if (detailId != null && allRecords.any { it.id == detailId }) detailId
          else sorted.firstOrNull()?.id

        HistoryUiState(
          searchQuery = query,
          selectedFilter = filter,
          sortOrder = sort,
          selectedDetailId = resolvedDetailId,
          isLoading = false,
          records = sorted,
          totalCount = allRecords.size,
          pinnedCount = allRecords.count { it.isPinned },
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(isLoading = true),
      )

  init {
    viewModelScope.launch {
      repository.ensureSeededIfNeeded()
      val initialSettings = repository.userSettings.first()
      if (!initializedFromPrefs) {
        initializedFromPrefs = true
        _studioState.update { current ->
          current.copy(
            ideaInput =
              if (current.ideaInput.isEmpty()) initialSettings.draftIdeaText else current.ideaInput,
            notesInput =
              if (current.notesInput.isEmpty()) initialSettings.draftNotesText
              else current.notesInput,
            selectedPlatform = initialSettings.defaultPlatform,
            selectedFocus = initialSettings.defaultFocus,
            includeRealisticSeedData = initialSettings.includeSeedDataByDefault,
            includeAutomatedTests = initialSettings.includeTestsByDefault,
          )
        }
      }
    }

    // Debounced draft persistence so interrupted edits survive restarts
    viewModelScope.launch {
      _studioState
        .combine(MutableStateFlow(Unit)) { state, _ -> state.ideaInput to state.notesInput }
        .distinctUntilChanged()
        .debounce(350L)
        .collect { (idea, notes) ->
          if (initializedFromPrefs) {
            repository.saveDraft(idea, notes)
          }
        }
    }
  }

  fun observeRecord(id: Long) = repository.observePromptById(id)

  fun onIdeaChanged(newIdea: String) {
    val capped = newIdea.take(OfflinePromptEngine.MAX_IDEA_LENGTH + 40)
    _studioState.update {
      it.copy(
        ideaInput = capped,
        validationError = null,
        showCopiedFeedback = false,
      )
    }
  }

  fun onNotesChanged(newNotes: String) {
    val capped = newNotes.take(OfflinePromptEngine.MAX_NOTES_LENGTH)
    _studioState.update { it.copy(notesInput = capped, showCopiedFeedback = false) }
  }

  fun onPresetSelected(preset: QuickIdeaPreset) {
    _studioState.update {
      it.copy(
        ideaInput = preset.title,
        notesInput = preset.notes,
        selectedPlatform = preset.suggestedPlatform,
        validationError = null,
        activeRecordId = null,
        currentVariantIndex = 0,
        showCopiedFeedback = false,
      )
    }
  }

  fun onPlatformSelected(platform: TargetPlatform) {
    _studioState.update { it.copy(selectedPlatform = platform, showCopiedFeedback = false) }
  }

  fun onFocusSelected(focus: PromptFocus) {
    _studioState.update { it.copy(selectedFocus = focus, showCopiedFeedback = false) }
  }

  fun onIncludeSeedDataChanged(enabled: Boolean) {
    _studioState.update { it.copy(includeRealisticSeedData = enabled, showCopiedFeedback = false) }
  }

  fun onIncludeTestsChanged(enabled: Boolean) {
    _studioState.update { it.copy(includeAutomatedTests = enabled, showCopiedFeedback = false) }
  }

  fun generateMasterPrompt() {
    val current = _studioState.value
    when (val validation = engine.validateIdea(current.ideaInput)) {
      is IdeaValidationResult.Invalid -> {
        _studioState.update { it.copy(validationError = validation.message) }
        return
      }
      is IdeaValidationResult.Valid -> {
        viewModelScope.launch {
          _studioState.update {
            it.copy(isGenerating = true, validationError = null, showCopiedFeedback = false)
          }
          val autoSave = userSettings.value.autoSaveToHistory
          val request =
            PromptRequest(
              rawIdea = validation.normalizedIdea,
              platform = current.selectedPlatform,
              focus = current.selectedFocus,
              includeRealisticSeedData = current.includeRealisticSeedData,
              includeAutomatedTests = current.includeAutomatedTests,
              customNotes = current.notesInput,
              variantIndex = 0,
            )
          runCatching {
              repository.generatePrompt(
                request = request,
                existingRecordId = null,
                saveToHistory = autoSave,
                isRegeneration = false,
              )
            }
            .onSuccess { outcome ->
              _studioState.update {
                it.copy(
                  ideaInput = outcome.result.normalizedIdea,
                  generatedResult = outcome.result,
                  activeRecordId = outcome.savedRecord?.id,
                  currentVariantIndex = 0,
                  isGenerating = false,
                )
              }
              _feedbackEvents.tryEmit(
                UiFeedbackEvent.Message(
                  if (autoSave) "Master prompt generated and saved locally."
                  else "Master prompt generated offline."
                )
              )
            }
            .onFailure { error ->
              _studioState.update {
                it.copy(
                  isGenerating = false,
                  validationError = error.message ?: "Unable to generate prompt.",
                )
              }
            }
        }
      }
    }
  }

  fun regenerateMasterPrompt() {
    val current = _studioState.value
    when (val validation = engine.validateIdea(current.ideaInput)) {
      is IdeaValidationResult.Invalid -> {
        _studioState.update { it.copy(validationError = validation.message) }
        return
      }
      is IdeaValidationResult.Valid -> {
        val nextVariant = current.currentVariantIndex + 1
        viewModelScope.launch {
          _studioState.update {
            it.copy(isGenerating = true, validationError = null, showCopiedFeedback = false)
          }
          val autoSave = userSettings.value.autoSaveToHistory
          val request =
            PromptRequest(
              rawIdea = validation.normalizedIdea,
              platform = current.selectedPlatform,
              focus = current.selectedFocus,
              includeRealisticSeedData = current.includeRealisticSeedData,
              includeAutomatedTests = current.includeAutomatedTests,
              customNotes = current.notesInput,
              variantIndex = nextVariant,
            )
          runCatching {
              repository.generatePrompt(
                request = request,
                existingRecordId = current.activeRecordId,
                saveToHistory = autoSave,
                isRegeneration = true,
              )
            }
            .onSuccess { outcome ->
              _studioState.update {
                it.copy(
                  ideaInput = outcome.result.normalizedIdea,
                  generatedResult = outcome.result,
                  activeRecordId = outcome.savedRecord?.id ?: it.activeRecordId,
                  currentVariantIndex = nextVariant,
                  isGenerating = false,
                )
              }
              _feedbackEvents.tryEmit(
                UiFeedbackEvent.Message("Regenerated blueprint variant v${nextVariant + 1}.")
              )
            }
            .onFailure { error ->
              _studioState.update {
                it.copy(
                  isGenerating = false,
                  validationError = error.message ?: "Unable to regenerate prompt.",
                )
              }
            }
        }
      }
    }
  }

  fun markCopied() {
    _studioState.update { it.copy(showCopiedFeedback = true) }
    _feedbackEvents.tryEmit(UiFeedbackEvent.Message("Master prompt copied to clipboard."))
  }

  fun resetCopiedFlag() {
    _studioState.update { it.copy(showCopiedFeedback = false) }
  }

  fun clearStudio() {
    val current = _studioState.value
    if (
      current.ideaInput.isBlank() &&
        current.notesInput.isBlank() &&
        current.generatedResult == null
    ) {
      return
    }
    lastClearSnapshot =
      ClearStudioSnapshot(
        ideaInput = current.ideaInput,
        notesInput = current.notesInput,
        selectedPlatform = current.selectedPlatform,
        selectedFocus = current.selectedFocus,
        currentVariantIndex = current.currentVariantIndex,
        activeRecordId = current.activeRecordId,
        generatedResult = current.generatedResult,
      )
    _studioState.update {
      it.copy(
        ideaInput = "",
        notesInput = "",
        currentVariantIndex = 0,
        activeRecordId = null,
        generatedResult = null,
        validationError = null,
        showCopiedFeedback = false,
      )
    }
    viewModelScope.launch { repository.saveDraft("", "") }
    _feedbackEvents.tryEmit(UiFeedbackEvent.UndoClearStudio("Cleared current workspace."))
  }

  fun undoClearStudio() {
    val snapshot = lastClearSnapshot ?: return
    lastClearSnapshot = null
    _studioState.update {
      it.copy(
        ideaInput = snapshot.ideaInput,
        notesInput = snapshot.notesInput,
        selectedPlatform = snapshot.selectedPlatform,
        selectedFocus = snapshot.selectedFocus,
        currentVariantIndex = snapshot.currentVariantIndex,
        activeRecordId = snapshot.activeRecordId,
        generatedResult = snapshot.generatedResult,
        validationError = null,
      )
    }
    viewModelScope.launch { repository.saveDraft(snapshot.ideaInput, snapshot.notesInput) }
  }

  fun loadRecordIntoStudio(record: PromptRecord) {
    val words = record.masterPrompt.split(" ").count { it.isNotBlank() }
    _studioState.update {
      it.copy(
        ideaInput = record.ideaTitle,
        notesInput = record.customNotes,
        selectedPlatform = record.platform,
        selectedFocus = record.focus,
        currentVariantIndex = record.variantIndex,
        activeRecordId = record.id,
        validationError = null,
        showCopiedFeedback = false,
        generatedResult =
          GeneratedPromptResult(
            normalizedIdea = record.ideaTitle,
            masterPrompt = record.masterPrompt,
            platform = record.platform,
            focus = record.focus,
            variantIndex = record.variantIndex,
            breakdown =
              PromptBlueprintBreakdown(
                detectedDomainLabel = record.detectedDomain,
                inferredUsers = record.inferredUsers,
                coreScreens = record.coreScreens,
                databaseEntities = record.databaseEntities,
                criticalEdgeCases = record.criticalEdgeCases,
              ),
            wordCount = words,
            characterCount = record.masterPrompt.length,
            generationSignature = "${record.id}_${record.variantIndex}",
          ),
      )
    }
    _feedbackEvents.tryEmit(UiFeedbackEvent.Message("Loaded \"${record.ideaTitle}\" into Studio."))
  }

  fun onSearchQueryChanged(query: String) {
    _searchQuery.value = query.take(120)
  }

  fun onHistoryFilterChanged(filter: HistoryFilter) {
    _selectedFilter.value = filter
  }

  fun onHistorySortChanged(sortOrder: HistorySortOrder) {
    _sortOrder.value = sortOrder
  }

  fun resetHistoryFilters() {
    _searchQuery.value = ""
    _selectedFilter.value = HistoryFilter.ALL
  }

  fun selectDetailRecord(recordId: Long) {
    _selectedDetailId.value = recordId
  }

  fun togglePin(record: PromptRecord) {
    viewModelScope.launch {
      repository.togglePin(record.id, !record.isPinned)
      _feedbackEvents.tryEmit(
        UiFeedbackEvent.Message(
          if (!record.isPinned) "Pinned to top of history." else "Removed pin."
        )
      )
    }
  }

  fun regenerateRecordInPlace(record: PromptRecord) {
    viewModelScope.launch {
      val nextVariant = record.variantIndex + 1
      val request =
        PromptRequest(
          rawIdea = record.ideaTitle,
          platform = record.platform,
          focus = record.focus,
          includeRealisticSeedData = userSettings.value.includeSeedDataByDefault,
          includeAutomatedTests = userSettings.value.includeTestsByDefault,
          customNotes = record.customNotes,
          variantIndex = nextVariant,
        )
      runCatching {
          repository.generatePrompt(
            request = request,
            existingRecordId = record.id,
            saveToHistory = true,
            isRegeneration = true,
          )
        }
        .onSuccess { outcome ->
          if (_studioState.value.activeRecordId == record.id) {
            _studioState.update {
              it.copy(
                generatedResult = outcome.result,
                currentVariantIndex = nextVariant,
              )
            }
          }
          _feedbackEvents.tryEmit(
            UiFeedbackEvent.Message("Updated \"${record.ideaTitle}\" to variant v${nextVariant + 1}.")
          )
        }
    }
  }

  fun deleteRecordWithUndo(record: PromptRecord) {
    lastDeletedRecord = record
    viewModelScope.launch {
      repository.deleteRecord(record.id)
      if (_studioState.value.activeRecordId == record.id) {
        _studioState.update { it.copy(activeRecordId = null) }
      }
      _feedbackEvents.tryEmit(
        UiFeedbackEvent.UndoDeleteRecord("Removed \"${record.ideaTitle}\".")
      )
    }
  }

  fun undoDeleteRecord() {
    val record = lastDeletedRecord ?: return
    lastDeletedRecord = null
    viewModelScope.launch {
      val restoredId = repository.restoreDeletedRecord(record)
      _selectedDetailId.value = restoredId
      _feedbackEvents.tryEmit(UiFeedbackEvent.Message("Restored \"${record.ideaTitle}\"."))
    }
  }

  fun resetSeedExamples() {
    viewModelScope.launch {
      val count = repository.resetSeedExamples()
      _feedbackEvents.tryEmit(
        UiFeedbackEvent.Message("Restored $count sample prompts (including UPI Expense Manager).")
      )
    }
  }

  fun clearAllHistory() {
    viewModelScope.launch {
      repository.clearAllHistory()
      _studioState.update { it.copy(activeRecordId = null) }
      _feedbackEvents.tryEmit(UiFeedbackEvent.Message("Cleared all local prompt history."))
    }
  }

  suspend fun buildBackupJson(): String = repository.exportBackupJson()

  fun importBackupJson(rawJson: String) {
    viewModelScope.launch {
      repository
        .importBackupJson(rawJson)
        .onSuccess { outcome ->
          _feedbackEvents.tryEmit(
            UiFeedbackEvent.Message(
              "Imported ${outcome.importedCount} prompt(s); skipped ${outcome.skippedDuplicates} duplicate(s)."
            )
          )
        }
        .onFailure { error ->
          _feedbackEvents.tryEmit(
            UiFeedbackEvent.Message(error.message ?: "Failed to import backup file.")
          )
        }
    }
  }

  fun completeOnboarding() {
    viewModelScope.launch { repository.setOnboardingCompleted(true) }
  }

  fun replayOnboarding() {
    viewModelScope.launch { repository.setOnboardingCompleted(false) }
  }

  fun setDefaultPlatform(platform: TargetPlatform) {
    viewModelScope.launch {
      preferencesStore.setDefaultPlatform(platform)
      _studioState.update { it.copy(selectedPlatform = platform) }
    }
  }

  fun setDefaultFocus(focus: PromptFocus) {
    viewModelScope.launch {
      preferencesStore.setDefaultFocus(focus)
      _studioState.update { it.copy(selectedFocus = focus) }
    }
  }

  fun setAutoSave(enabled: Boolean) {
    viewModelScope.launch { preferencesStore.setAutoSaveToHistory(enabled) }
  }

  fun setIncludeSeedDefault(enabled: Boolean) {
    viewModelScope.launch {
      preferencesStore.setIncludeSeedDataByDefault(enabled)
      _studioState.update { it.copy(includeRealisticSeedData = enabled) }
    }
  }

  fun setIncludeTestsDefault(enabled: Boolean) {
    viewModelScope.launch {
      preferencesStore.setIncludeTestsByDefault(enabled)
      _studioState.update { it.copy(includeAutomatedTests = enabled) }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { preferencesStore.setThemeMode(mode) }
  }

  class Factory(
    private val repository: PromptRepository,
    private val preferencesStore: UserPreferencesStore,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return PromptForgeViewModel(repository, preferencesStore) as T
    }
  }
}
