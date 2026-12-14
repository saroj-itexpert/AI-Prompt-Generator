package com.example

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PromptDatabase
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.PromptRepository
import com.example.domain.model.PromptFocus
import com.example.domain.model.PromptRequest
import com.example.domain.model.TargetPlatform
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PromptRepositoryRobolectricTest {

  private lateinit var database: PromptDatabase
  private lateinit var prefsFile: File
  private lateinit var repository: PromptRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database =
      Room.inMemoryDatabaseBuilder(context, PromptDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    prefsFile = File(context.cacheDir, "repo_test_${UUID.randomUUID()}.preferences_pb")
    val dataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
    repository =
      PromptRepository(
        promptDao = database.promptDao(),
        preferencesStore = UserPreferencesStore(dataStore),
      )
  }

  @After
  fun tearDown() {
    database.close()
    prefsFile.delete()
  }

  @Test
  fun `seeding populates UPI Expense Manager and prevents duplicate generation writes`() = runTest {
    repository.ensureSeededIfNeeded()
    val seeded = repository.allPrompts.first()
    assertEquals(3, seeded.size)
    assertTrue(seeded.any { it.ideaTitle == "UPI Expense Manager" })

    val req =
      PromptRequest(
        rawIdea = "Habit Streak Coach",
        platform = TargetPlatform.ANDROID,
        focus = PromptFocus.BALANCED,
      )
    repository.generatePrompt(req, saveToHistory = true)
    repository.generatePrompt(req, saveToHistory = true)

    val afterDup = repository.allPrompts.first()
    assertEquals(4, afterDup.size)
  }

  @Test
  fun `regeneration updates record in place and backup import deduplicates`() = runTest {
    val firstOutcome =
      repository.generatePrompt(
        PromptRequest(rawIdea = "UPI Expense Manager", platform = TargetPlatform.ANDROID),
        saveToHistory = true,
      )
    val recordId = firstOutcome.savedRecord!!.id

    val regenOutcome =
      repository.generatePrompt(
        PromptRequest(
          rawIdea = "UPI Expense Manager",
          platform = TargetPlatform.ANDROID,
          variantIndex = 1,
        ),
        existingRecordId = recordId,
        saveToHistory = true,
        isRegeneration = true,
      )

    assertEquals(1, regenOutcome.savedRecord!!.regenerationCount)
    val backupJson = repository.exportBackupJson()
    val importResult = repository.importBackupJson(backupJson).getOrThrow()
    assertEquals(0, importResult.importedCount)
    assertEquals(1, importResult.skippedDuplicates)
  }
}
