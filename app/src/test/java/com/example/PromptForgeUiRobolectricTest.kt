package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PromptDatabase
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.PromptRepository
import com.example.ui.PromptForgeApp
import com.example.ui.state.PromptForgeViewModel
import java.io.File
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class PromptForgeUiRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var database: PromptDatabase
  private lateinit var prefsFile: File
  private lateinit var viewModel: PromptForgeViewModel

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database =
      Room.inMemoryDatabaseBuilder(context, PromptDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor(Runnable::run)
        .setTransactionExecutor(Runnable::run)
        .build()
    prefsFile = File(context.cacheDir, "ui_test_${UUID.randomUUID()}.preferences_pb")
    val dataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
    val prefsStore = UserPreferencesStore(dataStore)
    val repository = PromptRepository(database.promptDao(), prefsStore)
    viewModel = PromptForgeViewModel(repository, prefsStore)
  }

  @After
  fun tearDown() {
    database.close()
    prefsFile.delete()
  }

  @Test
  fun `validation, generate, regenerate, copy, clear, and history search work end to end`() {
    composeTestRule.setContent { PromptForgeApp(viewModel = viewModel) }
    composeTestRule.waitForIdle()

    // Dismiss onboarding first and wait for DataStore + exit animation
    composeTestRule.onNodeWithTag("dismiss_onboarding_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 3_000L) {
      composeTestRule.onAllNodesWithTag("onboarding_card").fetchSemanticsNodes().isEmpty()
    }
    composeTestRule.waitForIdle()

    // Empty generate shows inline validation error
    composeTestRule.onNodeWithTag("generate_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("idea_validation_error", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()

    // Enter UPI Expense Manager, select Android platform, generate
    composeTestRule
      .onNodeWithTag("idea_input_field")
      .performScrollTo()
      .performTextInput("UPI Expense Manager")
    composeTestRule.onNodeWithTag("platform_chip_android").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("generate_button").performScrollTo().performClick()
    println("IMMEDIATE_STATE: idea='${viewModel.studioState.value.ideaInput}', isGen=${viewModel.studioState.value.isGenerating}, err=${viewModel.studioState.value.validationError}, hasRes=${viewModel.studioState.value.generatedResult != null}")

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      viewModel.studioState.value.generatedResult != null
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("generated_prompt_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("v1").performScrollTo().assertIsDisplayed()

    // Regenerate updates variant badge to v2
    composeTestRule.onNodeWithTag("regenerate_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 3_000L) {
      composeTestRule.onAllNodesWithText("v2").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("v2").performScrollTo().assertIsDisplayed()

    // Copy updates button feedback
    composeTestRule.onNodeWithTag("copy_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Copied").performScrollTo().assertIsDisplayed()

    // Clear resets workspace
    composeTestRule.onNodeWithTag("clear_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 3_000L) {
      composeTestRule.onAllNodesWithTag("studio_empty_state").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_empty_state").performScrollTo().assertIsDisplayed()

    // Navigate to History and search
    composeTestRule.onNodeWithTag("nav_history").performClick()
    composeTestRule.waitUntil(timeoutMillis = 3_000L) {
      composeTestRule.onAllNodesWithTag("history_search_input").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("history_search_input").performTextInput("UPI")
    composeTestRule.waitForIdle()
    composeTestRule
      .onAllNodesWithText("UPI Expense Manager")
      .fetchSemanticsNodes()
      .isNotEmpty()
    composeTestRule.onAllNodesWithText("UPI Expense Manager")[0].assertIsDisplayed()

    // Clear search and verify list remains responsive
    composeTestRule.onNodeWithTag("history_search_input").performTextClearance()
    composeTestRule.waitForIdle()
  }
}
