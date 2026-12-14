package com.example.data.backup

import com.example.domain.model.PromptFocus
import com.example.domain.model.PromptRecord
import com.example.domain.model.TargetPlatform
import org.json.JSONArray
import org.json.JSONObject

object PromptBackupCodec {
  private const val CURRENT_SCHEMA_VERSION = 1
  private const val MAX_IMPORT_BYTES = 2 * 1024 * 1024 // 2 MB safety ceiling

  fun encodeStringList(items: List<String>): String {
    val array = JSONArray()
    items.forEach { array.put(it) }
    return array.toString()
  }

  fun decodeStringList(rawJson: String): List<String> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(rawJson)
        buildList {
          for (i in 0 until array.length()) {
            val value = array.optString(i, "").trim()
            if (value.isNotEmpty()) add(value)
          }
        }
      }
      .getOrDefault(emptyList())
  }

  fun exportBackupJson(records: List<PromptRecord>, exportedAtEpochMs: Long): String {
    val root = JSONObject()
    root.put("app", "PromptForge")
    root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
    root.put("exportedAtEpochMs", exportedAtEpochMs)

    val promptsArray = JSONArray()
    records.forEach { record ->
      val obj =
        JSONObject().apply {
          put("ideaTitle", record.ideaTitle)
          put("customNotes", record.customNotes)
          put("platform", record.platform.name)
          put("focus", record.focus.name)
          put("variantIndex", record.variantIndex)
          put("masterPrompt", record.masterPrompt)
          put("detectedDomain", record.detectedDomain)
          put("inferredUsers", record.inferredUsers)
          put("coreScreens", JSONArray(record.coreScreens))
          put("databaseEntities", JSONArray(record.databaseEntities))
          put("criticalEdgeCases", JSONArray(record.criticalEdgeCases))
          put("isPinned", record.isPinned)
          put("isSeedExample", record.isSeedExample)
          put("regenerationCount", record.regenerationCount)
          put("createdAtEpochMs", record.createdAtEpochMs)
          put("updatedAtEpochMs", record.updatedAtEpochMs)
        }
      promptsArray.put(obj)
    }
    root.put("prompts", promptsArray)
    return root.toString(2)
  }

  sealed interface ParseResult {
    data class Success(val records: List<PromptRecord>) : ParseResult

    data class Failure(val reason: String) : ParseResult
  }

  fun parseBackupJson(rawJson: String): ParseResult {
    if (rawJson.isBlank()) {
      return ParseResult.Failure("The selected backup file is empty.")
    }
    if (rawJson.toByteArray().size > MAX_IMPORT_BYTES) {
      return ParseResult.Failure("Backup file exceeds the 2 MB local import limit.")
    }

    return runCatching {
        val root = JSONObject(rawJson)
        val version = root.optInt("schemaVersion", -1)
        if (version !in 1..CURRENT_SCHEMA_VERSION) {
          return ParseResult.Failure("Unsupported backup schema version.")
        }
        val array =
          root.optJSONArray("prompts")
            ?: return ParseResult.Failure("Backup file is missing the prompts list.")

        val parsed = mutableListOf<PromptRecord>()
        val now = System.currentTimeMillis()
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val title = obj.optString("ideaTitle", "").replace(Regex("\\s+"), " ").trim()
          val prompt = obj.optString("masterPrompt", "").replace(Regex("\\s+"), " ").trim()
          if (title.isEmpty() || prompt.isEmpty()) continue

          parsed.add(
            PromptRecord(
              ideaTitle = title.take(500),
              customNotes = obj.optString("customNotes", "").take(240),
              platform = TargetPlatform.fromNameOrAuto(obj.optString("platform")),
              focus = PromptFocus.fromNameOrBalanced(obj.optString("focus")),
              variantIndex = obj.optInt("variantIndex", 0).coerceAtLeast(0),
              masterPrompt = prompt,
              detectedDomain = obj.optString("detectedDomain", "Custom Utility"),
              inferredUsers = obj.optString("inferredUsers", ""),
              coreScreens = extractArray(obj.optJSONArray("coreScreens")),
              databaseEntities = extractArray(obj.optJSONArray("databaseEntities")),
              criticalEdgeCases = extractArray(obj.optJSONArray("criticalEdgeCases")),
              isPinned = obj.optBoolean("isPinned", false),
              isSeedExample = obj.optBoolean("isSeedExample", false),
              regenerationCount = obj.optInt("regenerationCount", 0).coerceAtLeast(0),
              createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
              updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now),
            )
          )
        }
        if (parsed.isEmpty()) {
          ParseResult.Failure("No valid prompt records were found in this backup.")
        } else {
          ParseResult.Success(parsed)
        }
      }
      .getOrElse { ParseResult.Failure("Could not read backup JSON. Verify the file format.") }
  }

  private fun extractArray(array: JSONArray?): List<String> {
    if (array == null) return emptyList()
    return buildList {
      for (i in 0 until array.length()) {
        val value = array.optString(i, "").trim()
        if (value.isNotEmpty()) add(value)
      }
    }
  }
}
