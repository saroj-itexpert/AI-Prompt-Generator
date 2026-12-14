package com.example

import com.example.domain.engine.OfflinePromptEngine
import com.example.domain.model.DomainCategory
import com.example.domain.model.IdeaValidationResult
import com.example.domain.model.PromptFocus
import com.example.domain.model.PromptRequest
import com.example.domain.model.TargetPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflinePromptEngineTest {

  private val engine = OfflinePromptEngine()

  @Test
  fun `validateIdea rejects blank, too short, symbol-only, and oversized inputs`() {
    assertTrue(engine.validateIdea("   ") is IdeaValidationResult.Invalid)
    assertTrue(engine.validateIdea("ab") is IdeaValidationResult.Invalid)
    assertTrue(engine.validateIdea("!!!@@@") is IdeaValidationResult.Invalid)
    assertTrue(
      engine.validateIdea("a".repeat(OfflinePromptEngine.MAX_IDEA_LENGTH + 1))
        is IdeaValidationResult.Invalid
    )
  }

  @Test
  fun `validateIdea normalizes acronyms like UPI while preserving words`() {
    val valid = engine.validateIdea("  upi   expense   manager ")
    assertTrue(valid is IdeaValidationResult.Valid)
    assertEquals("UPI Expense Manager", (valid as IdeaValidationResult.Valid).normalizedIdea)
  }

  @Test
  fun `generate produces single paragraph master prompt for UPI Expense Manager`() {
    val result =
      engine.generate(
        PromptRequest(
          rawIdea = "UPI Expense Manager",
          platform = TargetPlatform.ANDROID,
          focus = PromptFocus.BALANCED,
        )
      )

    assertEquals("UPI Expense Manager", result.normalizedIdea)
    assertEquals(DomainCategory.FINTECH_UPI.label, result.breakdown.detectedDomainLabel)
    assertFalse(result.masterPrompt.contains("\n"))
    assertFalse(result.masterPrompt.contains("\r"))
    assertTrue(result.masterPrompt.contains("UPI Expense Manager"))
    assertTrue(result.masterPrompt.contains("Room SQLite"))
    assertTrue(result.masterPrompt.contains("offline"))
    assertTrue(result.masterPrompt.contains("validation", ignoreCase = true))
    assertTrue(result.masterPrompt.contains("test", ignoreCase = true))
    assertTrue(result.wordCount >= 140)
  }

  @Test
  fun `regenerate variants produce distinct single-paragraph prompts`() {
    val base =
      PromptRequest(
        rawIdea = "UPI Expense Manager",
        platform = TargetPlatform.AUTO,
        focus = PromptFocus.BALANCED,
        variantIndex = 0,
      )
    val v1 = engine.generate(base)
    val v2 = engine.generate(base.copy(variantIndex = 1))
    val v3 = engine.generate(base.copy(variantIndex = 2))

    assertNotEquals(v1.masterPrompt, v2.masterPrompt)
    assertNotEquals(v2.masterPrompt, v3.masterPrompt)
    assertFalse(v2.masterPrompt.contains("\n"))
  }

  @Test
  fun `platform selection adapts architecture and storage stack`() {
    val iosPrompt =
      engine.generate(
        PromptRequest(rawIdea = "Clinic Queue", platform = TargetPlatform.IOS)
      )
    val webPrompt =
      engine.generate(
        PromptRequest(rawIdea = "Clinic Queue", platform = TargetPlatform.WEB)
      )

    assertTrue(iosPrompt.masterPrompt.contains("SwiftUI"))
    assertTrue(webPrompt.masterPrompt.contains("IndexedDB"))
  }
}
