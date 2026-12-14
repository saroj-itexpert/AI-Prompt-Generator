package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.PromptFocus
import com.example.domain.model.TargetPlatform
import com.example.ui.theme.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.promptForgeDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "promptforge_preferences")

data class UserSettings(
  val hasCompletedOnboarding: Boolean = false,
  val hasSeededInitialData: Boolean = false,
  val defaultPlatform: TargetPlatform = TargetPlatform.AUTO,
  val defaultFocus: PromptFocus = PromptFocus.BALANCED,
  val autoSaveToHistory: Boolean = true,
  val includeSeedDataByDefault: Boolean = true,
  val includeTestsByDefault: Boolean = true,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val draftIdeaText: String = "",
  val draftNotesText: String = "",
)

class UserPreferencesStore(private val dataStore: DataStore<Preferences>) {
  constructor(context: Context) : this(context.applicationContext.promptForgeDataStore)

  private object Keys {
    val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    val HAS_SEEDED_INITIAL_DATA = booleanPreferencesKey("has_seeded_initial_data")
    val DEFAULT_PLATFORM = stringPreferencesKey("default_platform")
    val DEFAULT_FOCUS = stringPreferencesKey("default_focus")
    val AUTO_SAVE_TO_HISTORY = booleanPreferencesKey("auto_save_to_history")
    val INCLUDE_SEED_DATA = booleanPreferencesKey("include_seed_data")
    val INCLUDE_TESTS = booleanPreferencesKey("include_tests")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DRAFT_IDEA_TEXT = stringPreferencesKey("draft_idea_text")
    val DRAFT_NOTES_TEXT = stringPreferencesKey("draft_notes_text")
  }

  val settingsFlow: Flow<UserSettings> =
    dataStore.data
      .catch { exception ->
        if (exception is IOException) {
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs ->
        UserSettings(
          hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
          hasSeededInitialData = prefs[Keys.HAS_SEEDED_INITIAL_DATA] ?: false,
          defaultPlatform = TargetPlatform.fromNameOrAuto(prefs[Keys.DEFAULT_PLATFORM]),
          defaultFocus = PromptFocus.fromNameOrBalanced(prefs[Keys.DEFAULT_FOCUS]),
          autoSaveToHistory = prefs[Keys.AUTO_SAVE_TO_HISTORY] ?: true,
          includeSeedDataByDefault = prefs[Keys.INCLUDE_SEED_DATA] ?: true,
          includeTestsByDefault = prefs[Keys.INCLUDE_TESTS] ?: true,
          themeMode =
            ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
              ?: ThemeMode.SYSTEM,
          draftIdeaText = prefs[Keys.DRAFT_IDEA_TEXT] ?: "",
          draftNotesText = prefs[Keys.DRAFT_NOTES_TEXT] ?: "",
        )
      }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
  }

  suspend fun setHasSeededInitialData(seeded: Boolean) {
    dataStore.edit { it[Keys.HAS_SEEDED_INITIAL_DATA] = seeded }
  }

  suspend fun setDefaultPlatform(platform: TargetPlatform) {
    dataStore.edit { it[Keys.DEFAULT_PLATFORM] = platform.name }
  }

  suspend fun setDefaultFocus(focus: PromptFocus) {
    dataStore.edit { it[Keys.DEFAULT_FOCUS] = focus.name }
  }

  suspend fun setAutoSaveToHistory(enabled: Boolean) {
    dataStore.edit { it[Keys.AUTO_SAVE_TO_HISTORY] = enabled }
  }

  suspend fun setIncludeSeedDataByDefault(enabled: Boolean) {
    dataStore.edit { it[Keys.INCLUDE_SEED_DATA] = enabled }
  }

  suspend fun setIncludeTestsByDefault(enabled: Boolean) {
    dataStore.edit { it[Keys.INCLUDE_TESTS] = enabled }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun saveDraft(ideaText: String, notesText: String) {
    dataStore.edit {
      it[Keys.DRAFT_IDEA_TEXT] = ideaText.take(600)
      it[Keys.DRAFT_NOTES_TEXT] = notesText.take(300)
    }
  }
}
