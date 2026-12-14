package com.example

import com.example.data.backup.PromptBackupCodec
import com.example.domain.model.PromptFocus
import com.example.domain.model.PromptRecord
import com.example.domain.model.TargetPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PromptBackupCodecTest {

  @Test
  fun `export and import round trip preserves prompt records`() {
    val sample =
      PromptRecord(
        id = 1L,
        ideaTitle = "UPI Expense Manager",
        customNotes = "Monthly budget alerts",
        platform = TargetPlatform.ANDROID,
        focus = PromptFocus.BALANCED,
        variantIndex = 1,
        masterPrompt = "Build a complete, responsive, production-ready UPI Expense Manager app.",
        detectedDomain = "Fintech & Payments",
        inferredUsers = "Mobile payers",
        coreScreens = listOf("Dashboard", "Ledger"),
        databaseEntities = listOf("Transaction", "Category"),
        criticalEdgeCases = listOf("Duplicate guard"),
        isPinned = true,
        isSeedExample = false,
        regenerationCount = 2,
        createdAtEpochMs = 1_700_000_000_000L,
        updatedAtEpochMs = 1_700_000_100_000L,
      )

    val json = PromptBackupCodec.exportBackupJson(listOf(sample), exportedAtEpochMs = 1_700_000_200_000L)
    val parsed = PromptBackupCodec.parseBackupJson(json)

    assertTrue(parsed is PromptBackupCodec.ParseResult.Success)
    val restored = (parsed as PromptBackupCodec.ParseResult.Success).records.single()
    assertEquals(sample.ideaTitle, restored.ideaTitle)
    assertEquals(sample.platform, restored.platform)
    assertEquals(sample.focus, restored.focus)
    assertEquals(sample.masterPrompt, restored.masterPrompt)
    assertEquals(sample.isPinned, restored.isPinned)
    assertEquals(sample.coreScreens, restored.coreScreens)
  }

  @Test
  fun `parseBackupJson rejects empty and invalid payloads`() {
    assertTrue(PromptBackupCodec.parseBackupJson("") is PromptBackupCodec.ParseResult.Failure)
    assertTrue(
      PromptBackupCodec.parseBackupJson("{not valid json") is PromptBackupCodec.ParseResult.Failure
    )
    assertTrue(
      PromptBackupCodec.parseBackupJson("""{"schemaVersion":99,"prompts":[]}""")
        is PromptBackupCodec.ParseResult.Failure
    )
  }
}
