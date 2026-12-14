package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "prompt_history",
  indices =
    [
      Index(value = ["updated_at_epoch_ms"]),
      Index(value = ["is_pinned", "updated_at_epoch_ms"]),
      Index(value = ["platform"]),
      Index(value = ["idea_title"]),
    ],
)
data class PromptEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  @ColumnInfo(name = "idea_title") val ideaTitle: String,
  @ColumnInfo(name = "custom_notes") val customNotes: String = "",
  @ColumnInfo(name = "platform") val platform: String,
  @ColumnInfo(name = "focus") val focus: String,
  @ColumnInfo(name = "variant_index") val variantIndex: Int = 0,
  @ColumnInfo(name = "master_prompt") val masterPrompt: String,
  @ColumnInfo(name = "detected_domain") val detectedDomain: String,
  @ColumnInfo(name = "inferred_users") val inferredUsers: String = "",
  @ColumnInfo(name = "core_screens_json") val coreScreensJson: String = "[]",
  @ColumnInfo(name = "database_entities_json") val databaseEntitiesJson: String = "[]",
  @ColumnInfo(name = "critical_edge_cases_json") val criticalEdgeCasesJson: String = "[]",
  @ColumnInfo(name = "is_pinned") val isPinned: Boolean = false,
  @ColumnInfo(name = "is_seed_example") val isSeedExample: Boolean = false,
  @ColumnInfo(name = "regeneration_count") val regenerationCount: Int = 0,
  @ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long,
  @ColumnInfo(name = "updated_at_epoch_ms") val updatedAtEpochMs: Long,
)
