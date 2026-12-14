package com.example.domain.model

enum class TargetPlatform(
  val displayName: String,
  val shortLabel: String,
  val architectureStack: String,
  val storageStack: String,
  val testingStack: String,
) {
  AUTO(
    displayName = "Auto (Adaptive)",
    shortLabel = "Auto",
    architectureStack =
      "clean MVVM/unidirectional data-flow architecture with responsive compact-to-tablet layouts, declarative UI components, and strict state-machine modeling",
    storageStack =
      "transactional local relational persistence with typed schema migrations, indexed queries, and JSON export/import backup",
    testingStack =
      "automated unit, integration, persistence, and end-to-end UI tests covering business logic, validation, offline storage, and failure recovery",
  ),
  ANDROID(
    displayName = "Android (Kotlin + Compose)",
    shortLabel = "Android",
    architectureStack =
      "native Kotlin, Jetpack Compose, Material 3 design tokens, Navigation Compose, ViewModel with StateFlow, and adaptive NavigationBar/NavigationRail layouts with WindowInsets",
    storageStack =
      "Room SQLite database via KSP with foreign-key constraints, indexed queries, schema migrations, DataStore preferences, and JSON backup/restore",
    testingStack =
      "automated JUnit unit tests, Room persistence tests, and Robolectric Compose UI tests verifying critical user flows, validation, and offline edge cases",
  ),
  IOS(
    displayName = "iOS (SwiftUI)",
    shortLabel = "iOS",
    architectureStack =
      "native Swift, SwiftUI with Observation (@Observable), NavigationStack paired with adaptive NavigationSplitView on iPad, and Dynamic Type accessibility",
    storageStack =
      "SwiftData or SQLite local persistence with explicit schema versioning, indexed predicates, UserDefaults preferences, and local file backup",
    testingStack =
      "automated XCTest/Swift Testing unit, persistence, and XCUITest flow tests covering validation, state transitions, and offline reliability",
  ),
  FLUTTER(
    displayName = "Cross-Platform (Flutter)",
    shortLabel = "Flutter",
    architectureStack =
      "Flutter with Material 3 adaptive widgets, Riverpod state management, GoRouter typed navigation, and responsive mobile-to-tablet breakpoints",
    storageStack =
      "Drift SQLite local database with foreign keys, indexed streams, schema migrations, and JSON export/restore",
    testingStack =
      "automated Dart unit tests, Drift database migration tests, and Flutter widget/integration tests for all screens and edge cases",
  ),
  WEB(
    displayName = "Web App (React + TS)",
    shortLabel = "Web",
    architectureStack =
      "TypeScript, React with strict component modularity, responsive CSS Grid/Flex layout tokens, keyboard-first navigation, and accessible ARIA semantics",
    storageStack =
      "IndexedDB local persistence with versioned object stores, indexed queries, localStorage preferences, and JSON backup/restore",
    testingStack =
      "automated Vitest unit/store tests and Playwright end-to-end tests verifying validation, offline behavior, persistence, and error recovery",
  );

  companion object {
    fun fromNameOrAuto(name: String?): TargetPlatform =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: AUTO
  }
}

enum class PromptFocus(
  val displayName: String,
  val shortDescription: String,
) {
  BALANCED(
    displayName = "Balanced Blueprint",
    shortDescription = "Equal weight across screens, data, interactions, and edge cases",
  ),
  UX_FLOW(
    displayName = "Screen Flow & UX",
    shortDescription = "Emphasizes screen hierarchy, responsive layouts, and micro-interactions",
  ),
  ARCHITECTURE(
    displayName = "Data & Architecture",
    shortDescription = "Emphasizes schema keys, indexes, state flows, and offline sync",
  ),
  EDGE_CASES(
    displayName = "Resilience & QA",
    shortDescription = "Emphasizes validation, boundary conditions, error recovery, and tests",
  );

  companion object {
    fun fromNameOrBalanced(name: String?): PromptFocus =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: BALANCED
  }
}

enum class DomainCategory(val label: String) {
  FINTECH_UPI("Fintech & Payments"),
  HEALTH_FITNESS("Health & Habits"),
  PRODUCTIVITY_TASKS("Productivity & Notes"),
  INVENTORY_COMMERCE("Inventory & Operations"),
  EDUCATION_LEARNING("Learning & Knowledge"),
  BOOKING_SCHEDULING("Scheduling & Queues"),
  UTILITY_CUSTOM("Custom Utility"),
}

data class PromptRequest(
  val rawIdea: String,
  val platform: TargetPlatform = TargetPlatform.AUTO,
  val focus: PromptFocus = PromptFocus.BALANCED,
  val includeRealisticSeedData: Boolean = true,
  val includeAutomatedTests: Boolean = true,
  val customNotes: String = "",
  val variantIndex: Int = 0,
)

data class PromptBlueprintBreakdown(
  val detectedDomainLabel: String,
  val inferredUsers: String,
  val coreScreens: List<String>,
  val databaseEntities: List<String>,
  val criticalEdgeCases: List<String>,
)

data class GeneratedPromptResult(
  val normalizedIdea: String,
  val masterPrompt: String,
  val platform: TargetPlatform,
  val focus: PromptFocus,
  val variantIndex: Int,
  val breakdown: PromptBlueprintBreakdown,
  val wordCount: Int,
  val characterCount: Int,
  val generationSignature: String,
)

sealed interface IdeaValidationResult {
  data class Valid(val normalizedIdea: String) : IdeaValidationResult

  data class Invalid(val message: String) : IdeaValidationResult
}

data class QuickIdeaPreset(
  val title: String,
  val notes: String,
  val suggestedPlatform: TargetPlatform,
)
