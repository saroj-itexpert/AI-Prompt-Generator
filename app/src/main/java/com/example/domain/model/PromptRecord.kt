package com.example.domain.model

data class PromptRecord(
  val id: Long = 0L,
  val ideaTitle: String,
  val customNotes: String = "",
  val platform: TargetPlatform = TargetPlatform.AUTO,
  val focus: PromptFocus = PromptFocus.BALANCED,
  val variantIndex: Int = 0,
  val masterPrompt: String,
  val detectedDomain: String,
  val inferredUsers: String = "",
  val coreScreens: List<String> = emptyList(),
  val databaseEntities: List<String> = emptyList(),
  val criticalEdgeCases: List<String> = emptyList(),
  val isPinned: Boolean = false,
  val isSeedExample: Boolean = false,
  val regenerationCount: Int = 0,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

enum class HistorySortOrder(val label: String) {
  NEWEST_FIRST("Newest first"),
  OLDEST_FIRST("Oldest first"),
  TITLE_AZ("Title A–Z"),
  MOST_ITERATED("Most regenerated"),
}

enum class HistoryFilter(val label: String) {
  ALL("All"),
  PINNED("Pinned"),
  AUTO("Auto"),
  ANDROID("Android"),
  IOS("iOS"),
  FLUTTER("Flutter"),
  WEB("Web"),
}
