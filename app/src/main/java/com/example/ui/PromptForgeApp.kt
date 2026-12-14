package com.example.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PromptDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.state.PromptForgeViewModel
import com.example.ui.state.UiFeedbackEvent
import com.example.ui.theme.DesignTokens
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.PromptForgeTheme
import kotlinx.coroutines.launch

object Routes {
  const val STUDIO = "studio"
  const val HISTORY = "history"
  const val SETTINGS = "settings"
  const val DETAIL_PATTERN = "detail/{recordId}"

  fun detail(recordId: Long): String = "detail/$recordId"
}

@Composable
fun PromptForgeApp(viewModel: PromptForgeViewModel) {
  val studioState by viewModel.studioState.collectAsStateWithLifecycle()
  val historyState by viewModel.historyState.collectAsStateWithLifecycle()
  val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()

  PromptForgeTheme(themeMode = userSettings.themeMode) {
    val semantic = LocalSemanticColors.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.STUDIO
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
      viewModel.feedbackEvents.collect { event ->
        snackbarHostState.currentSnackbarData?.dismiss()
        when (event) {
          is UiFeedbackEvent.Message -> {
            snackbarHostState.showSnackbar(
              message = event.text,
              duration = SnackbarDuration.Short,
            )
          }
          is UiFeedbackEvent.UndoClearStudio -> {
            val result =
              snackbarHostState.showSnackbar(
                message = event.text,
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
              )
            if (result == SnackbarResult.ActionPerformed) {
              viewModel.undoClearStudio()
            }
          }
          is UiFeedbackEvent.UndoDeleteRecord -> {
            val result =
              snackbarHostState.showSnackbar(
                message = event.text,
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
              )
            if (result == SnackbarResult.ActionPerformed) {
              viewModel.undoDeleteRecord()
            }
          }
        }
      }
    }

    val isTopLevelRoute = currentRoute == Routes.STUDIO || currentRoute == Routes.HISTORY

    fun navigateTopLevel(route: String) {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavigationRail = maxWidth >= DesignTokens.CompactBreakpoint
      val useExpandedListDetail = maxWidth >= DesignTokens.ExpandedBreakpoint

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
          SnackbarHost(hostState = snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              actionColor = semantic.accentBlue,
            )
          }
        },
        bottomBar = {
          if (isTopLevelRoute && !useNavigationRail) {
            Column {
              HorizontalDivider(color = semantic.hairlineBorder)
              NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = DesignTokens.Space2,
              ) {
                NavigationBarItem(
                  selected = currentRoute == Routes.STUDIO,
                  onClick = { navigateTopLevel(Routes.STUDIO) },
                  icon = {
                    Icon(
                      imageVector =
                        if (currentRoute == Routes.STUDIO) Icons.Filled.AutoAwesome
                        else Icons.Outlined.AutoAwesome,
                      contentDescription = "Studio",
                    )
                  },
                  label = { Text("Studio") },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = semantic.accentBlue,
                      selectedTextColor = semantic.accentBlue,
                      indicatorColor = semantic.accentBlueContainer,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  modifier = Modifier.testTag("nav_studio"),
                )
                NavigationBarItem(
                  selected = currentRoute == Routes.HISTORY,
                  onClick = { navigateTopLevel(Routes.HISTORY) },
                  icon = {
                    Icon(
                      imageVector =
                        if (currentRoute == Routes.HISTORY) Icons.Filled.History
                        else Icons.Outlined.History,
                      contentDescription = "History",
                    )
                  },
                  label = { Text("History") },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = semantic.accentBlue,
                      selectedTextColor = semantic.accentBlue,
                      indicatorColor = semantic.accentBlueContainer,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  modifier = Modifier.testTag("nav_history"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (isTopLevelRoute && useNavigationRail) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
              NavigationRailItem(
                selected = currentRoute == Routes.STUDIO,
                onClick = { navigateTopLevel(Routes.STUDIO) },
                icon = {
                  Icon(
                    imageVector =
                      if (currentRoute == Routes.STUDIO) Icons.Filled.AutoAwesome
                      else Icons.Outlined.AutoAwesome,
                    contentDescription = "Studio",
                  )
                },
                label = { Text("Studio") },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = semantic.accentBlue,
                    selectedTextColor = semantic.accentBlue,
                    indicatorColor = semantic.accentBlueContainer,
                  ),
                modifier = Modifier.testTag("rail_studio"),
              )
              NavigationRailItem(
                selected = currentRoute == Routes.HISTORY,
                onClick = { navigateTopLevel(Routes.HISTORY) },
                icon = {
                  Icon(
                    imageVector =
                      if (currentRoute == Routes.HISTORY) Icons.Filled.History
                      else Icons.Outlined.History,
                    contentDescription = "History",
                  )
                },
                label = { Text("History") },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = semantic.accentBlue,
                    selectedTextColor = semantic.accentBlue,
                    indicatorColor = semantic.accentBlueContainer,
                  ),
                modifier = Modifier.testTag("rail_history"),
              )
            }
            VerticalDivider(color = semantic.hairlineBorder)
          }

          NavHost(
            navController = navController,
            startDestination = Routes.STUDIO,
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            composable(Routes.STUDIO) {
              StudioScreen(
                studioState = studioState,
                userSettings = userSettings,
                onIdeaChanged = viewModel::onIdeaChanged,
                onNotesChanged = viewModel::onNotesChanged,
                onPresetSelected = viewModel::onPresetSelected,
                onPlatformSelected = viewModel::onPlatformSelected,
                onFocusSelected = viewModel::onFocusSelected,
                onIncludeSeedDataChanged = viewModel::onIncludeSeedDataChanged,
                onIncludeTestsChanged = viewModel::onIncludeTestsChanged,
                onGenerate = viewModel::generateMasterPrompt,
                onRegenerate = viewModel::regenerateMasterPrompt,
                onClear = viewModel::clearStudio,
                onCopied = viewModel::markCopied,
                onResetCopiedFlag = viewModel::resetCopiedFlag,
                onDismissOnboarding = viewModel::completeOnboarding,
                onReplayOnboarding = viewModel::replayOnboarding,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
              )
            }

            composable(Routes.HISTORY) {
              HistoryScreen(
                historyState = historyState,
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onFilterChanged = viewModel::onHistoryFilterChanged,
                onSortChanged = viewModel::onHistorySortChanged,
                onResetFilters = viewModel::resetHistoryFilters,
                onRecordClicked = { record ->
                  if (useExpandedListDetail) {
                    viewModel.selectDetailRecord(record.id)
                  } else {
                    navController.navigate(Routes.detail(record.id))
                  }
                },
                onTogglePin = viewModel::togglePin,
                onRegenerateRecord = viewModel::regenerateRecordInPlace,
                onLoadIntoStudio = { record ->
                  viewModel.loadRecordIntoStudio(record)
                  navigateTopLevel(Routes.STUDIO)
                },
                onDeleteRecord = viewModel::deleteRecordWithUndo,
                onGoToStudio = { navigateTopLevel(Routes.STUDIO) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
              )
            }

            composable(
              route = Routes.DETAIL_PATTERN,
              arguments = listOf(navArgument("recordId") { type = NavType.LongType }),
            ) { entry ->
              val recordId = entry.arguments?.getLong("recordId") ?: -1L
              val record by viewModel.observeRecord(recordId).collectAsStateWithLifecycle(initialValue = null)
              PromptDetailScreen(
                record = record,
                onNavigateBack = { navController.popBackStack() },
                onTogglePin = viewModel::togglePin,
                onRegenerate = viewModel::regenerateRecordInPlace,
                onLoadIntoStudio = { loaded ->
                  viewModel.loadRecordIntoStudio(loaded)
                  navigateTopLevel(Routes.STUDIO)
                },
                onDelete = viewModel::deleteRecordWithUndo,
              )
            }

            composable(Routes.SETTINGS) {
              SettingsScreen(
                userSettings = userSettings,
                totalSavedCount = historyState.totalCount,
                pinnedCount = historyState.pinnedCount,
                onNavigateBack = { navController.popBackStack() },
                onSetThemeMode = viewModel::setThemeMode,
                onSetDefaultPlatform = viewModel::setDefaultPlatform,
                onSetDefaultFocus = viewModel::setDefaultFocus,
                onSetAutoSave = viewModel::setAutoSave,
                onSetIncludeSeedDefault = viewModel::setIncludeSeedDefault,
                onSetIncludeTestsDefault = viewModel::setIncludeTestsDefault,
                onBuildBackupJson = viewModel::buildBackupJson,
                onImportBackupJson = viewModel::importBackupJson,
                onShowStatusMessage = { msg ->
                  coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg)
                  }
                },
                onResetSeedExamples = viewModel::resetSeedExamples,
                onClearAllHistory = viewModel::clearAllHistory,
                onReplayOnboarding = viewModel::replayOnboarding,
              )
            }
          }
        }
      }
    }
  }
}
