package com.example.domain.engine

import com.example.domain.model.DomainCategory
import com.example.domain.model.GeneratedPromptResult
import com.example.domain.model.IdeaValidationResult
import com.example.domain.model.PromptBlueprintBreakdown
import com.example.domain.model.PromptFocus
import com.example.domain.model.PromptRequest
import com.example.domain.model.QuickIdeaPreset
import com.example.domain.model.TargetPlatform
import java.security.MessageDigest

class OfflinePromptEngine {

  companion object {
    const val MIN_IDEA_LENGTH = 3
    const val MAX_IDEA_LENGTH = 500
    const val MAX_NOTES_LENGTH = 240

    val featuredPresets: List<QuickIdeaPreset> =
      listOf(
        QuickIdeaPreset(
          title = "UPI Expense Manager",
          notes = "Fast UPI payment logging, category budgets, duplicate guard, CSV export",
          suggestedPlatform = TargetPlatform.ANDROID,
        ),
        QuickIdeaPreset(
          title = "Offline Gym & Habit Logger",
          notes = "Set/rep tracking, rest timer, streak freeze, bodyweight trends",
          suggestedPlatform = TargetPlatform.AUTO,
        ),
        QuickIdeaPreset(
          title = "Pharmacy Expiry & Stock Tracker",
          notes = "Batch lookup, near-expiry alerts, supplier ledger, low-stock threshold",
          suggestedPlatform = TargetPlatform.ANDROID,
        ),
        QuickIdeaPreset(
          title = "Clinic Appointment Queue",
          notes = "Walk-in token queue, doctor slot buffer, no-show recovery, offline check-in",
          suggestedPlatform = TargetPlatform.FLUTTER,
        ),
        QuickIdeaPreset(
          title = "Freelance Invoice & GST Ledger",
          notes = "Client profiles, invoice numbering, tax breakdown, unpaid reminders",
          suggestedPlatform = TargetPlatform.WEB,
        ),
      )

    private val preservedAcronyms =
      setOf(
        "UPI",
        "AI",
        "API",
        "QR",
        "POS",
        "CRM",
        "ERP",
        "GST",
        "EMI",
        "SMS",
        "PDF",
        "CSV",
        "JSON",
        "NFC",
        "GPS",
        "BMI",
        "HRV",
        "UI",
        "UX",
        "OS",
        "ID",
        "VPA",
        "PIN",
        "OTP",
        "SLA",
      )
  }

  fun validateIdea(rawInput: String): IdeaValidationResult {
    val collapsed = rawInput.replace(Regex("\\s+"), " ").trim()
    if (collapsed.isEmpty()) {
      return IdeaValidationResult.Invalid("Enter an app idea such as \"UPI Expense Manager\".")
    }
    if (collapsed.length < MIN_IDEA_LENGTH) {
      return IdeaValidationResult.Invalid(
        "Describe your app idea in at least $MIN_IDEA_LENGTH characters."
      )
    }
    if (collapsed.length > MAX_IDEA_LENGTH) {
      return IdeaValidationResult.Invalid(
        "Keep the app idea within $MAX_IDEA_LENGTH characters (currently ${collapsed.length})."
      )
    }
    val hasLetterOrDigit = collapsed.any { it.isLetterOrDigit() }
    if (!hasLetterOrDigit) {
      return IdeaValidationResult.Invalid("Include descriptive words for your app idea.")
    }
    val wordTokens = collapsed.split(" ").filter { it.any(Char::isLetterOrDigit) }
    if (wordTokens.isEmpty()) {
      return IdeaValidationResult.Invalid("Include at least one valid word in your app idea.")
    }
    return IdeaValidationResult.Valid(normalizeDisplayIdea(collapsed))
  }

  fun generate(request: PromptRequest): GeneratedPromptResult {
    val validation = validateIdea(request.rawIdea)
    val ideaTitle =
      when (validation) {
        is IdeaValidationResult.Valid -> validation.normalizedIdea
        is IdeaValidationResult.Invalid -> throw IllegalArgumentException(validation.message)
      }

    val cleanNotes = request.customNotes.replace(Regex("\\s+"), " ").trim().take(MAX_NOTES_LENGTH)
    val combinedText = "$ideaTitle $cleanNotes".lowercase()
    val domain = classifyDomain(combinedText)
    val blueprint = buildDomainBlueprint(ideaTitle, cleanNotes, combinedText, domain)

    val singleParagraph =
      composeSingleParagraph(
        ideaTitle = ideaTitle,
        cleanNotes = cleanNotes,
        platform = request.platform,
        focus = request.focus,
        variantIndex = request.variantIndex,
        includeSeedData = request.includeRealisticSeedData,
        includeTests = request.includeAutomatedTests,
        blueprint = blueprint,
      )

    // Guarantee single-paragraph invariant: collapse any accidental line breaks or double spaces
    val sanitizedParagraph = singleParagraph.replace(Regex("\\s+"), " ").trim()
    val words = sanitizedParagraph.split(" ").count { it.isNotBlank() }

    return GeneratedPromptResult(
      normalizedIdea = ideaTitle,
      masterPrompt = sanitizedParagraph,
      platform = request.platform,
      focus = request.focus,
      variantIndex = request.variantIndex,
      breakdown = blueprint.toSummaryBreakdown(domain.label),
      wordCount = words,
      characterCount = sanitizedParagraph.length,
      generationSignature = sha256Short("$sanitizedParagraph|${request.platform.name}"),
    )
  }

  internal fun classifyDomain(text: String): DomainCategory {
    val scores =
      mapOf(
        DomainCategory.FINTECH_UPI to
          countMatches(
            text,
            "upi",
            "expense",
            "budget",
            "money",
            "spend",
            "wallet",
            "bank",
            "payment",
            "merchant",
            "split",
            "bill",
            "invoice",
            "tax",
            "gst",
            "emi",
            "ledger",
            "finance",
            "rupee",
            "cashflow",
            "transaction",
            "vpa",
            "salary",
          ),
        DomainCategory.HEALTH_FITNESS to
          countMatches(
            text,
            "gym",
            "workout",
            "fitness",
            "habit",
            "health",
            "sleep",
            "water",
            "calorie",
            "meal",
            "diet",
            "meditation",
            "run",
            "step",
            "pill",
            "medicine",
            "fasting",
            "yoga",
            "weight",
            "exercise",
          ),
        DomainCategory.PRODUCTIVITY_TASKS to
          countMatches(
            text,
            "todo",
            "task",
            "note",
            "journal",
            "pomodoro",
            "focus",
            "project",
            "kanban",
            "goal",
            "checklist",
            "bookmark",
            "prompt",
            "planner",
            "time",
            "reminder",
          ),
        DomainCategory.INVENTORY_COMMERCE to
          countMatches(
            text,
            "inventory",
            "stock",
            "pharmacy",
            "warehouse",
            "shop",
            "store",
            "pos",
            "order",
            "expiry",
            "batch",
            "supplier",
            "catalog",
            "barcode",
            "qr",
            "delivery",
            "retail",
            "asset",
          ),
        DomainCategory.EDUCATION_LEARNING to
          countMatches(
            text,
            "flashcard",
            "quiz",
            "study",
            "learn",
            "course",
            "exam",
            "vocabulary",
            "language",
            "spaced",
            "deck",
            "lesson",
            "tutor",
            "student",
          ),
        DomainCategory.BOOKING_SCHEDULING to
          countMatches(
            text,
            "appointment",
            "queue",
            "clinic",
            "salon",
            "booking",
            "slot",
            "reservation",
            "ticket",
            "table",
            "schedule",
            "roster",
            "shift",
            "visit",
          ),
      )
    val best = scores.maxByOrNull { it.value }
    return if (best != null && best.value > 0) best.key else DomainCategory.UTILITY_CUSTOM
  }

  private fun countMatches(text: String, vararg keywords: String): Int =
    keywords.count { keyword -> Regex("\\b${Regex.escape(keyword)}\\w*\\b").containsMatchIn(text) }

  private fun normalizeDisplayIdea(input: String): String {
    val words = input.split(" ")
    return words.joinToString(" ") { word ->
      val stripped = word.trim(',', '.', ';', ':')
      val upper = stripped.uppercase()
      when {
        upper in preservedAcronyms -> word.replace(stripped, upper)
        word.length > 1 && word.any(Char::isUpperCase) -> word
        else -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
      }
    }
  }

  private data class DomainBlueprint(
    val users: String,
    val coreProblem: String,
    val screensClause: String,
    val featuresClause: String,
    val logicClause: String,
    val databaseClause: String,
    val edgeCasesClause: String,
    val coreScreensList: List<String>,
    val entitiesList: List<String>,
    val edgeCasesList: List<String>,
  ) {
    fun toSummaryBreakdown(domainLabel: String) =
      PromptBlueprintBreakdown(
        detectedDomainLabel = domainLabel,
        inferredUsers = users,
        coreScreens = coreScreensList,
        databaseEntities = entitiesList,
        criticalEdgeCases = edgeCasesList,
      )
  }

  private fun buildDomainBlueprint(
    ideaTitle: String,
    notes: String,
    combinedLower: String,
    domain: DomainCategory,
  ): DomainBlueprint {
    val isUpiSpecific =
      combinedLower.contains("upi") ||
        combinedLower.contains("vpa") ||
        combinedLower.contains("gpay") ||
        combinedLower.contains("phonepe") ||
        combinedLower.contains("paytm")

    return when (domain) {
      DomainCategory.FINTECH_UPI -> {
        val railText =
          if (isUpiSpecific) {
            "UPI payment rail selection (GPay, PhonePe, Paytm, BHIM, Bank UPI, or Cash), merchant VPA/handle tagging, and optional UTR/reference verification"
          } else {
            "payment method tagging, merchant categorization, recurring billing flags, and split or settlement notes"
          }
        DomainBlueprint(
          users =
            if (isUpiSpecific) {
              "everyday mobile payers, freelancers, and household budgeters tracking high-frequency UPI transfers"
            } else {
              "individuals, freelancers, and households tracking daily spending and cashflow"
            },
          coreProblem =
            "fragmented payment alerts, untracked micro-transactions, and unreliable manual budgeting",
          screensClause =
            "a dismissible First-Run Onboarding screen explaining offline privacy and quick setup, a Home Dashboard summarizing monthly spend against safe-to-spend budget limits with category burn bars and quick-add shortcuts, a Quick Log & Edit Transaction screen/bottom sheet capturing integer minor-unit amounts, merchant name, $railText, a Searchable & Filterable Ledger with date-range, category, payment-rail, and amount sorting, a Transaction Detail view with duplicate/split actions and delete-undo, a Category Budgets & Insights screen, and a Settings/Backup/Help screen for local PIN/biometric lock toggle, CSV/JSON export-import, and seed-data reset",
          featuresClause =
            "one-tap expense logging, inline budget utilization alerts, recurring entry templates, category limit adjustments, instant search/filter chips, and non-blocking bottom-sheet actions without disruptive popup dialogs",
          logicClause =
            "integer minor-unit (paise/cents) currency math to avoid floating-point drift, deterministic monthly cycle rollovers across time zones, real-time budget threshold calculations, and an offline-first pending-sync queue with idempotent retry keys if cloud backup is enabled",
          databaseClause =
            "normalized local tables for Transactions (id, amountMinorUnits, merchantName, paymentIdentifier, paymentRail, categoryId, timestampEpochMs, note, isRecurring, syncState), Categories (id, name, monthlyLimitMinorUnits, colorToken, sortOrder), BudgetCycles, and PendingSyncOps using foreign-key constraints, composite (timestampEpochMs, categoryId) indexes, and versioned schema migrations",
          edgeCasesClause =
            "zero/negative or oversized amount validation, 60-second duplicate transaction detection on matching amount and merchant, malformed merchant/VPA inputs, midnight and month-end timezone rollovers, interrupted entry draft recovery, empty/no-match filter states, and storage/export failure recovery",
          coreScreensList =
            listOf(
              "First-Run Onboarding",
              "Spend & Budget Dashboard",
              "Quick Log / Edit Sheet",
              "Searchable Transaction Ledger",
              "Transaction Detail & Split",
              "Category Budgets & Insights",
              "Settings, Export & Help",
            ),
          entitiesList =
            listOf(
              "Transaction(id, amountMinorUnits, merchant, vpa/rail, categoryId, timestamp, syncState)",
              "Category(id, name, monthlyLimitMinorUnits, sortOrder)",
              "BudgetCycle(id, monthKey, totalCapMinorUnits)",
              "PendingSyncOp(id, entityId, idempotencyKey, retryCount)",
            ),
          edgeCasesList =
            listOf(
              "Integer minor-unit math (zero float rounding drift)",
              "60-second duplicate payment guard",
              "Month-rollover & timezone midnight boundary",
              "Amount upper/lower bound & malformed VPA validation",
              "Offline draft preservation & undo delete",
            ),
        )
      }
      DomainCategory.HEALTH_FITNESS -> {
        DomainBlueprint(
          users =
            "individuals building consistent daily routines, workouts, or personal wellness logs",
          coreProblem =
            "inconsistent tracking, streak anxiety when offline, and cluttered logging forms",
          screensClause =
            "an Onboarding goal setup flow, a Today Dashboard displaying daily completion progress, active streaks, and one-tap check-in cards, a Create/Edit Routine & Log flow with customizable targets, units, and schedule days, a History & Calendar Timeline with search and tag filtering, a Progress Trends screen, and a Settings/Help screen with reminder preferences, JSON backup, and sample reset",
          featuresClause =
            "rapid one-tap logging, adjustable timers or set/rep steppers, streak-freeze grace rules, contextual bottom-sheet editing, and offline-first milestone tracking",
          logicClause =
            "local-date boundary normalization for streaks across time-zone travel, rolling 7-day and 30-day adherence calculations, duplicate-entry throttling, and idempotent local state updates",
          databaseClause =
            "relational tables for Routines (id, title, targetValue, unit, scheduleMask, archived), DailyLogs (id, routineId, loggedValue, localDateIso, note, completedAtEpochMs), and MetricSnapshots with cascading foreign keys, unique (routineId, localDateIso) indexes where appropriate, and safe migrations",
          edgeCasesClause =
            "midnight and travel time-zone streak preservation, negative or unrealistic metric bounds, accidental double-taps, interrupted active timers across process death, empty history states, and corrupted backup import recovery",
          coreScreensList =
            listOf(
              "Goal Onboarding",
              "Today Progress Dashboard",
              "Create / Edit Routine",
              "Log Detail & Timer",
              "Calendar & Search History",
              "Trends & Settings",
            ),
          entitiesList =
            listOf(
              "Routine(id, title, targetValue, unit, scheduleMask)",
              "DailyLog(id, routineId, value, localDateIso, completedAt)",
              "StreakState(routineId, currentStreak, bestStreak)",
            ),
          edgeCasesList =
            listOf(
              "Local-date streak preservation across time zones",
              "Process-death safe active timer state",
              "Duplicate log throttling & bounds validation",
            ),
        )
      }
      DomainCategory.PRODUCTIVITY_TASKS -> {
        DomainBlueprint(
          users =
            "knowledge workers, students, and builders organizing tasks, structured notes, and workflows",
          coreProblem =
            "scattered notes, slow capture flows, and apps that stall without internet connectivity",
          screensClause =
            "a brief First-Run Walkthrough, an Inbox & Focus Dashboard highlighting due-today items, pinned workspaces, and quick capture, a Full Editor/Detail screen with structured fields, checklists, tags, and autosave drafts, a Search & Multi-Filter Archive with sort options, and a Settings/Backup/Help screen with theme, default workspace, and local export",
          featuresClause =
            "instant capture, drag-free priority chips, inline tag filtering, swipe/bottom-sheet actions for pin, archive, and duplicate, and reliable undo feedback",
          logicClause =
            "debounced autosave preventing data loss, deterministic sort/filter queries, overdue calculation anchored to device local dates, and conflict-safe revision timestamps",
          databaseClause =
            "indexed local tables for WorkItems (id, title, body, status, priority, dueDateIso, isPinned, updatedAtEpochMs), Tags, WorkItemTagCrossRef, and RevisionDrafts with foreign keys, full-text or LIKE search indexes, and versioned migrations",
          edgeCasesClause =
            "empty or whitespace-only titles, very large text payloads, duplicate title handling, overdue date recalculation across midnight, interrupted edit recovery, and zero-match search states",
          coreScreensList =
            listOf(
              "First-Run Walkthrough",
              "Focus Dashboard",
              "Capture / Rich Editor",
              "Search & Filter Archive",
              "Detail & Revisions",
              "Settings, Export & Help",
            ),
          entitiesList =
            listOf(
              "WorkItem(id, title, body, status, priority, isPinned, updatedAt)",
              "Tag(id, name)",
              "WorkItemTagCrossRef(itemId, tagId)",
            ),
          edgeCasesList =
            listOf(
              "Autosave draft recovery on interruption",
              "Oversized text bounds & duplicate-write protection",
              "Timezone-safe due-date rollover",
            ),
        )
      }
      DomainCategory.INVENTORY_COMMERCE -> {
        DomainBlueprint(
          users =
            "small shop owners, warehouse staff, and field operators managing stock, batches, and orders offline",
          coreProblem =
            "stockouts, expired inventory, and inaccurate manual counts in low-connectivity environments",
          screensClause =
            "a Setup Onboarding screen, an Inventory Overview Dashboard showing total SKUs, low-stock alerts, and near-expiry warnings, an Add/Edit Item & Batch screen with SKU/code entry, quantity steppers, cost/price fields, and reorder thresholds, a Stock Adjustment & Audit Detail view, a Searchable Catalog with category/status filters, and a Settings/Export/Help screen",
          featuresClause =
            "fast stock-in/stock-out adjustments via bottom sheets, batch expiry sorting, low-stock threshold alerts, SKU uniqueness validation, and offline CSV/JSON inventory snapshots",
          logicClause =
            "atomic stock-ledger delta calculations preventing negative inventory unless explicitly overridden, FEFO (first-expired, first-out) batch prioritization, and queued sync operations with conflict resolution",
          databaseClause =
            "relational tables for CatalogItems (id, sku, name, category, reorderLevel, unitPriceMinorUnits), StockBatches (id, itemId, batchCode, quantity, expiryDateIso), and StockMovements (id, itemId, delta, reason, timestampEpochMs) with unique SKU indexes, foreign keys, and schema migrations",
          edgeCasesClause =
            "duplicate SKU prevention, negative quantity or invalid expiry-date guards, concurrent rapid stock adjustments, oversized catalog queries, partial batch depletion, and failed export/sync recovery",
          coreScreensList =
            listOf(
              "Store Setup Onboarding",
              "Stock & Alert Dashboard",
              "Add / Edit SKU & Batch",
              "Catalog Search & Filters",
              "Stock Movement Ledger",
              "Settings, Backup & Help",
            ),
          entitiesList =
            listOf(
              "CatalogItem(id, sku, name, reorderLevel, unitPriceMinorUnits)",
              "StockBatch(id, itemId, batchCode, quantity, expiryDateIso)",
              "StockMovement(id, itemId, delta, reason, timestamp)",
            ),
          edgeCasesList =
            listOf(
              "Atomic stock delta preventing negative counts",
              "Unique SKU constraint & expiry date validation",
              "Offline conflict-safe movement log",
            ),
        )
      }
      DomainCategory.EDUCATION_LEARNING -> {
        DomainBlueprint(
          users =
            "students, self-learners, and educators mastering concepts through structured offline practice",
          coreProblem =
            "distracting online study apps, lost progress offline, and rigid review schedules",
          screensClause =
            "a Welcome Onboarding screen, a Study Dashboard showing due review decks, daily mastery progress, and quick resume, a Deck & Card Create/Edit flow, an Active Practice Session screen with confidence rating and instant feedback, a Searchable Deck Library with difficulty/mastery filters, and a Settings/Backup/Help screen",
          featuresClause =
            "offline deck authoring, adaptive spaced-repetition scheduling, session pause/resume, card search and tagging, and JSON deck export/import",
          logicClause =
            "deterministic spaced-repetition interval and ease-factor calculations, session state persistence across interruptions, and local-date due-queue rollover",
          databaseClause =
            "tables for Decks (id, title, subject, createdAt), StudyCards (id, deckId, promptText, answerText, intervalDays, easeFactor, nextDueDateIso), and ReviewLogs with foreign-key cascades, due-date indexes, and migrations",
          edgeCasesClause =
            "empty deck protection when starting practice, duplicate card detection, long text wrapping/scrolling, mid-session interruption recovery, and time-zone date shifts",
          coreScreensList =
            listOf(
              "Learning Onboarding",
              "Study Queue Dashboard",
              "Deck & Card Editor",
              "Active Review Session",
              "Library Search & Filter",
              "Settings & Deck Backup",
            ),
          entitiesList =
            listOf(
              "Deck(id, title, subject, cardCount)",
              "StudyCard(id, deckId, prompt, answer, easeFactor, nextDueDateIso)",
              "ReviewLog(id, cardId, rating, reviewedAt)",
            ),
          edgeCasesList =
            listOf(
              "Empty-deck guard before launching session",
              "Interrupted review session preservation",
              "Spaced-repetition bounds & date rollover",
            ),
        )
      }
      DomainCategory.BOOKING_SCHEDULING -> {
        DomainBlueprint(
          users =
            "service providers, reception desks, and coordinators managing appointments or walk-in queues",
          coreProblem =
            "double-booked time slots, chaotic walk-in tracking, and dropped schedules without Wi-Fi",
          screensClause =
            "a First-Run Configuration screen, a Live Schedule & Queue Dashboard displaying active tokens, upcoming slots, and status counters, a Create/Edit Booking screen with client details, duration, and conflict checking, a Slot/Token Detail sheet for check-in, reschedule, no-show, or completion, a Search & Status Filter directory, and a Settings/Help/Export screen",
          featuresClause =
            "one-tap status progression, overlap conflict prevention, walk-in token numbering, filter chips by status or date, and non-blocking undo actions",
          logicClause =
            "time-interval overlap detection, sequential daily token generation, SLA/wait-time estimation, and safe offline state transitions",
          databaseClause =
            "tables for ServiceProviders, Appointments (id, clientName, contact, startEpochMs, endEpochMs, status, tokenNumber, notes), and QueueRules with indexed time-range queries, unique active-token constraints, and versioned migrations",
          edgeCasesClause =
            "overlapping booking prevention, past-time slot validation, midnight token counter reset across time zones, duplicate client rapid submission, and cancellation/undo recovery",
          coreScreensList =
            listOf(
              "Desk Setup Onboarding",
              "Live Queue & Slot Dashboard",
              "Book / Edit Slot Flow",
              "Booking Detail Bottom Sheet",
              "Directory Search & Filters",
              "Settings & Schedule Export",
            ),
          entitiesList =
            listOf(
              "Appointment(id, clientName, startEpochMs, endEpochMs, status, tokenNumber)",
              "ServiceProvider(id, name, slotMinutes)",
              "QueueRule(id, dailyStartHour, bufferMinutes)",
            ),
          edgeCasesList =
            listOf(
              "Time-slot overlap conflict detection",
              "Midnight token reset & past-date guard",
              "Rapid double-submission idempotency",
            ),
        )
      }
      DomainCategory.UTILITY_CUSTOM -> {
        val domainHint =
          if (notes.isNotBlank()) {
            "incorporating $notes"
          } else {
            "tailored specifically to $ideaTitle workflows"
          }
        DomainBlueprint(
          users = "focused end users who need a reliable, fast, offline-capable $ideaTitle workspace",
          coreProblem =
            "manual tracking friction, fragmented records, and slow cloud-dependent tools",
          screensClause =
            "a concise First-Run Onboarding screen, a Primary Dashboard displaying key status metrics and recent entries, a Create/Edit Entry screen with structured validation and contextual options, a Detail view for inspecting, duplicating, or updating records, a Search & Filter Library with sort controls, and a Settings/Backup/Help screen with preferences, local JSON export/import, and sample data reset",
          featuresClause =
            "fast entry creation $domainHint, real-time search and filter chips, pin/archive bottom-sheet actions, inline status feedback, and zero dead-end controls",
          logicClause =
            "strict input validation, deterministic state transitions, duplicate-submission prevention, and an offline-first persistence layer with queued retry semantics if optional sync is added",
          databaseClause =
            "normalized local tables for PrimaryRecords (id, title, category, status, payloadJson, isPinned, createdAtEpochMs, updatedAtEpochMs), Categories, and ActivityLogs with foreign keys, search/sort indexes, and explicit schema migrations",
          edgeCasesClause =
            "empty/oversized text inputs, duplicate record detection, interrupted form edits, midnight/timezone date changes, empty and zero-match states, and corrupted import/storage recovery",
          coreScreensList =
            listOf(
              "First-Run Onboarding",
              "Primary Dashboard",
              "Create / Edit Entry",
              "Record Detail & Actions",
              "Search & Filter Library",
              "Settings, Backup & Help",
            ),
          entitiesList =
            listOf(
              "PrimaryRecord(id, title, categoryId, status, isPinned, updatedAt)",
              "Category(id, name, sortOrder)",
              "ActivityLog(id, recordId, action, timestamp)",
            ),
          edgeCasesList =
            listOf(
              "Empty, malformed & oversized input guards",
              "Duplicate write & interrupted edit recovery",
              "Timezone/date boundary & empty-state handling",
            ),
        )
      }
    }
  }

  private fun composeSingleParagraph(
    ideaTitle: String,
    cleanNotes: String,
    platform: TargetPlatform,
    focus: PromptFocus,
    variantIndex: Int,
    includeSeedData: Boolean,
    includeTests: Boolean,
    blueprint: DomainBlueprint,
  ): String {
    val notesClause =
      if (cleanNotes.isNotBlank()) " while prioritizing $cleanNotes" else ""

    val introLead =
      when (variantIndex % 4) {
        0 ->
          "Build a complete, responsive, production-ready $ideaTitle application for ${blueprint.users}$notesClause, designed to solve ${blueprint.coreProblem} using ${platform.architectureStack}."
        1 ->
          "Architect and implement a fully working, offline-first $ideaTitle application targeting ${blueprint.users}$notesClause to eliminate ${blueprint.coreProblem}, engineered with ${platform.architectureStack}."
        2 ->
          "Create a production-grade, responsive $ideaTitle app built for ${blueprint.users}$notesClause that directly addresses ${blueprint.coreProblem} through ${platform.architectureStack}."
        else ->
          "Deliver an end-to-end, fully functional $ideaTitle software product for ${blueprint.users}$notesClause, resolving ${blueprint.coreProblem} with ${platform.architectureStack}."
      }

    val designAndInteractions =
      when (variantIndex % 2) {
        0 ->
          "Apply a disciplined minimal design system with consistent typography, spacing, border, and contrast tokens, smooth subtle transitions, accessible screen-reader labels, keyboard navigation, 48dp minimum touch targets, bottom sheets for contextual mobile actions instead of disruptive popup dialogs, and inline validation with non-blocking undo feedback."
        else ->
          "Enforce a crisp, clutter-free visual hierarchy backed by semantic design tokens for typography, spacing, borders, and accessible contrast, pairing responsive phone-to-tablet layouts with smooth micro-animations, bottom-sheet contextual actions, full keyboard and TalkBack accessibility, and zero dead or placeholder controls."
      }

    val screensAndNavigation =
      "Implement complete screen-wise UI and deterministic navigation across ${blueprint.screensClause}, explicitly handling loading, empty, success, validation, and recoverable error states on every route."

    val featuresAndLogic =
      "Wire every visible button, tab, search bar, filter chip, sort control, and gesture to ${blueprint.featuresClause}, powered by ${blueprint.logicClause}."

    val dataAndSync =
      "Persist all user data offline-first via ${platform.storageStack}, structuring ${blueprint.databaseClause}, preserving drafts and records across restarts, preventing duplicate writes, and queuing any optional remote sync operations with deterministic conflict resolution and visible sync status."

    val seedDataClause =
      if (includeSeedData) {
        "Pre-populate realistic, clearly labeled resettable seed/demo data on first launch without ever presenting fabricated live financial metrics as verified facts."
      } else {
        "Provide clean empty states with one-tap creation prompts on first launch and optional sample data loading from settings."
      }

    val testingAndEdgeCases =
      if (includeTests) {
        "Harden all business rules and boundary conditions—including ${blueprint.edgeCasesClause}—and verify everything with ${platform.testingStack}."
      } else {
        "Harden all business rules and boundary conditions—including ${blueprint.edgeCasesClause}—with thorough inline error recovery and manual QA verification."
      }

    val orderedSections =
      when (focus) {
        PromptFocus.BALANCED ->
          listOf(
            introLead,
            screensAndNavigation,
            featuresAndLogic,
            dataAndSync,
            designAndInteractions,
            seedDataClause,
            testingAndEdgeCases,
          )
        PromptFocus.UX_FLOW ->
          listOf(
            introLead,
            designAndInteractions,
            screensAndNavigation,
            featuresAndLogic,
            dataAndSync,
            seedDataClause,
            testingAndEdgeCases,
          )
        PromptFocus.ARCHITECTURE ->
          listOf(
            introLead,
            dataAndSync,
            featuresAndLogic,
            screensAndNavigation,
            designAndInteractions,
            seedDataClause,
            testingAndEdgeCases,
          )
        PromptFocus.EDGE_CASES ->
          listOf(
            introLead,
            testingAndEdgeCases,
            dataAndSync,
            featuresAndLogic,
            screensAndNavigation,
            designAndInteractions,
            seedDataClause,
          )
      }

    return orderedSections.joinToString(" ")
  }

  private fun sha256Short(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
    return digest.take(8).joinToString("") { "%02x".format(it) }
  }
}
