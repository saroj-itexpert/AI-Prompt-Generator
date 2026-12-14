package com.example.data.repository

import com.example.data.backup.PromptBackupCodec
import com.example.data.local.PromptDao
import com.example.data.local.PromptEntity
import com.example.data.preferences.UserPreferencesStore
import com.example.data.preferences.UserSettings
import com.example.domain.engine.OfflinePromptEngine
import com.example.domain.model.GeneratedPromptResult
import com.example.domain.model.PromptFocus
import com.example.domain.model.PromptRecord
import com.example.domain.model.PromptRequest
import com.example.domain.model.TargetPlatform
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class GenerationOutcome(
  val result: GeneratedPromptResult,
  val savedRecord: PromptRecord?,
)

data class BackupImportOutcome(
  val importedCount: Int,
  val skippedDuplicates: Int,
)

class PromptRepository(
  private val promptDao: PromptDao,
  private val preferencesStore: UserPreferencesStore,
  private val engine: OfflinePromptEngine = OfflinePromptEngine(),
  private val clock: () -> Long = { System.currentTimeMillis() },
) {
  val allPrompts: Flow<List<PromptRecord>> =
    promptDao.observeAll().map { entities -> entities.map { it.toDomain() } }

  val userSettings: Flow<UserSettings> = preferencesStore.settingsFlow

  fun observePromptById(id: Long): Flow<PromptRecord?> =
    promptDao.observeById(id).map { it?.toDomain() }

  suspend fun ensureSeededIfNeeded() {
    val settings = preferencesStore.settingsFlow.first()
    if (!settings.hasSeededInitialData && promptDao.countAll() == 0) {
      seedDemoPromptsInternal()
      preferencesStore.setHasSeededInitialData(true)
    }
  }

  suspend fun resetSeedExamples(): Int {
    promptDao.deleteSeedExamples()
    val inserted = seedDemoPromptsInternal()
    preferencesStore.setHasSeededInitialData(true)
    return inserted
  }

  private suspend fun seedDemoPromptsInternal(): Int {
    val baseTime = clock()
    val seedRequests =
      listOf(
        PromptRequest(
          rawIdea = "UPI Expense Manager",
          platform = TargetPlatform.ANDROID,
          focus = PromptFocus.BALANCED,
          customNotes = "UPI rail tracking, monthly budgets, duplicate guard",
          variantIndex = 0,
        ),
        PromptRequest(
          rawIdea = "Offline Gym & Habit Logger",
          platform = TargetPlatform.AUTO,
          focus = PromptFocus.UX_FLOW,
          customNotes = "Set/rep logs, rest timer, timezone-safe streaks",
          variantIndex = 1,
        ),
        PromptRequest(
          rawIdea = "Pharmacy Expiry & Stock Tracker",
          platform = TargetPlatform.FLUTTER,
          focus = PromptFocus.EDGE_CASES,
          customNotes = "Batch lookup, near-expiry alerts, atomic stock ledger",
          variantIndex = 2,
        ),
      )

    var insertedCount = 0
    seedRequests.forEachIndexed { index, req ->
      val generated = engine.generate(req)
      val duplicate =
        promptDao.findExactDuplicate(
          generated.normalizedIdea,
          generated.platform.name,
          generated.masterPrompt,
        )
      if (duplicate == null) {
        val ts = baseTime - ((index + 1) * 3_600_000L)
        promptDao.insert(
          generated.toEntity(
            customNotes = req.customNotes,
            isPinned = index == 0,
            isSeedExample = true,
            regenerationCount = 0,
            createdAt = ts,
            updatedAt = ts,
          )
        )
        insertedCount++
      }
    }
    return insertedCount
  }

  suspend fun generatePrompt(
    request: PromptRequest,
    existingRecordId: Long? = null,
    saveToHistory: Boolean = true,
    isRegeneration: Boolean = false,
  ): GenerationOutcome {
    val generated = engine.generate(request)
    if (!saveToHistory) {
      return GenerationOutcome(result = generated, savedRecord = null)
    }

    val now = clock()
    val existing = existingRecordId?.let { promptDao.getById(it) }

    val savedEntity =
      if (existing != null && isRegeneration) {
        val updated =
          existing.copy(
            ideaTitle = generated.normalizedIdea,
            customNotes = request.customNotes.trim(),
            platform = generated.platform.name,
            focus = generated.focus.name,
            variantIndex = generated.variantIndex,
            masterPrompt = generated.masterPrompt,
            detectedDomain = generated.breakdown.detectedDomainLabel,
            inferredUsers = generated.breakdown.inferredUsers,
            coreScreensJson = PromptBackupCodec.encodeStringList(generated.breakdown.coreScreens),
            databaseEntitiesJson =
              PromptBackupCodec.encodeStringList(generated.breakdown.databaseEntities),
            criticalEdgeCasesJson =
              PromptBackupCodec.encodeStringList(generated.breakdown.criticalEdgeCases),
            regenerationCount = existing.regenerationCount + 1,
            updatedAtEpochMs = now,
          )
        promptDao.update(updated)
        updated
      } else {
        val duplicate =
          promptDao.findExactDuplicate(
            ideaTitle = generated.normalizedIdea,
            platform = generated.platform.name,
            masterPrompt = generated.masterPrompt,
          )
        if (duplicate != null) {
          val refreshed = duplicate.copy(updatedAtEpochMs = now)
          promptDao.update(refreshed)
          refreshed
        } else {
          val newEntity =
            generated.toEntity(
              customNotes = request.customNotes.trim(),
              isPinned = false,
              isSeedExample = false,
              regenerationCount = if (isRegeneration) 1 else 0,
              createdAt = now,
              updatedAt = now,
            )
          val id = promptDao.insert(newEntity)
          newEntity.copy(id = id)
        }
      }

    return GenerationOutcome(result = generated, savedRecord = savedEntity.toDomain())
  }

  suspend fun togglePin(recordId: Long, pinned: Boolean) {
    promptDao.updatePinned(recordId, pinned, clock())
  }

  suspend fun deleteRecord(recordId: Long) {
    promptDao.deleteById(recordId)
  }

  suspend fun restoreDeletedRecord(record: PromptRecord): Long {
    val entity = record.toEntity(idOverride = 0L)
    return promptDao.insert(entity)
  }

  suspend fun clearAllHistory() {
    promptDao.deleteAll()
  }

  suspend fun exportBackupJson(): String {
    val records = promptDao.getAllOnce().map { it.toDomain() }
    return PromptBackupCodec.exportBackupJson(records, clock())
  }

  suspend fun importBackupJson(rawJson: String): Result<BackupImportOutcome> {
    return when (val parsed = PromptBackupCodec.parseBackupJson(rawJson)) {
      is PromptBackupCodec.ParseResult.Failure -> Result.failure(IllegalArgumentException(parsed.reason))
      is PromptBackupCodec.ParseResult.Success -> {
        var imported = 0
        var skipped = 0
        parsed.records.forEach { record ->
          val duplicate =
            promptDao.findExactDuplicate(
              record.ideaTitle,
              record.platform.name,
              record.masterPrompt,
            )
          if (duplicate != null) {
            skipped++
          } else {
            promptDao.insert(record.toEntity(idOverride = 0L))
            imported++
          }
        }
        Result.success(BackupImportOutcome(importedCount = imported, skippedDuplicates = skipped))
      }
    }
  }

  suspend fun saveDraft(idea: String, notes: String) {
    preferencesStore.saveDraft(idea, notes)
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    preferencesStore.setOnboardingCompleted(completed)
  }

  private fun GeneratedPromptResult.toEntity(
    customNotes: String,
    isPinned: Boolean,
    isSeedExample: Boolean,
    regenerationCount: Int,
    createdAt: Long,
    updatedAt: Long,
  ): PromptEntity =
    PromptEntity(
      ideaTitle = normalizedIdea,
      customNotes = customNotes,
      platform = platform.name,
      focus = focus.name,
      variantIndex = variantIndex,
      masterPrompt = masterPrompt,
      detectedDomain = breakdown.detectedDomainLabel,
      inferredUsers = breakdown.inferredUsers,
      coreScreensJson = PromptBackupCodec.encodeStringList(breakdown.coreScreens),
      databaseEntitiesJson = PromptBackupCodec.encodeStringList(breakdown.databaseEntities),
      criticalEdgeCasesJson = PromptBackupCodec.encodeStringList(breakdown.criticalEdgeCases),
      isPinned = isPinned,
      isSeedExample = isSeedExample,
      regenerationCount = regenerationCount,
      createdAtEpochMs = createdAt,
      updatedAtEpochMs = updatedAt,
    )

  private fun PromptEntity.toDomain(): PromptRecord =
    PromptRecord(
      id = id,
      ideaTitle = ideaTitle,
      customNotes = customNotes,
      platform = TargetPlatform.fromNameOrAuto(platform),
      focus = PromptFocus.fromNameOrBalanced(focus),
      variantIndex = variantIndex,
      masterPrompt = masterPrompt,
      detectedDomain = detectedDomain,
      inferredUsers = inferredUsers,
      coreScreens = PromptBackupCodec.decodeStringList(coreScreensJson),
      databaseEntities = PromptBackupCodec.decodeStringList(databaseEntitiesJson),
      criticalEdgeCases = PromptBackupCodec.decodeStringList(criticalEdgeCasesJson),
      isPinned = isPinned,
      isSeedExample = isSeedExample,
      regenerationCount = regenerationCount,
      createdAtEpochMs = createdAtEpochMs,
      updatedAtEpochMs = updatedAtEpochMs,
    )

  private fun PromptRecord.toEntity(idOverride: Long = id): PromptEntity =
    PromptEntity(
      id = idOverride,
      ideaTitle = ideaTitle,
      customNotes = customNotes,
      platform = platform.name,
      focus = focus.name,
      variantIndex = variantIndex,
      masterPrompt = masterPrompt,
      detectedDomain = detectedDomain,
      inferredUsers = inferredUsers,
      coreScreensJson = PromptBackupCodec.encodeStringList(coreScreens),
      databaseEntitiesJson = PromptBackupCodec.encodeStringList(databaseEntities),
      criticalEdgeCasesJson = PromptBackupCodec.encodeStringList(criticalEdgeCases),
      isPinned = isPinned,
      isSeedExample = isSeedExample,
      regenerationCount = regenerationCount,
      createdAtEpochMs = createdAtEpochMs,
      updatedAtEpochMs = updatedAtEpochMs,
    )
}
