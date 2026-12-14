package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserSettings
import com.example.domain.model.PromptFocus
import com.example.domain.model.TargetPlatform
import com.example.ui.components.ConfirmActionBottomSheet
import com.example.ui.components.MinimalSurfaceCard
import com.example.ui.components.PlatformSelectorRow
import com.example.ui.components.SubtleBlueBadge
import com.example.ui.theme.DesignTokens
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  userSettings: UserSettings,
  totalSavedCount: Int,
  pinnedCount: Int,
  onNavigateBack: () -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onSetDefaultPlatform: (TargetPlatform) -> Unit,
  onSetDefaultFocus: (PromptFocus) -> Unit,
  onSetAutoSave: (Boolean) -> Unit,
  onSetIncludeSeedDefault: (Boolean) -> Unit,
  onSetIncludeTestsDefault: (Boolean) -> Unit,
  onBuildBackupJson: suspend () -> String,
  onImportBackupJson: (String) -> Unit,
  onShowStatusMessage: (String) -> Unit,
  onResetSeedExamples: () -> Unit,
  onClearAllHistory: () -> Unit,
  onReplayOnboarding: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onNavigateBack)

  val semantic = LocalSemanticColors.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var showResetSeedSheet by remember { mutableStateOf(false) }
  var showClearAllSheet by remember { mutableStateOf(false) }

  val exportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
      if (uri != null) {
        scope.launch {
          runCatching {
              val json = onBuildBackupJson()
              withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                  stream.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open output stream")
              }
            }
            .onSuccess { onShowStatusMessage("Exported local backup JSON.") }
            .onFailure {
              onShowStatusMessage("Export failed: ${it.message ?: "could not write file"}")
            }
        }
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
      if (uri != null) {
        scope.launch {
          runCatching {
              withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                  it.readText()
                } ?: error("Unable to read selected file")
              }
            }
            .onSuccess { rawJson -> onImportBackupJson(rawJson) }
            .onFailure {
              onShowStatusMessage("Import failed: ${it.message ?: "unreadable file"}")
            }
        }
      }
    }

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    TopAppBar(
      title = {
        Text(
          text = "Settings & Backup",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
        )
      },
      navigationIcon = {
        IconButton(
          onClick = onNavigateBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Navigate back",
          )
        }
      },
      colors =
        TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background
        ),
    )

    HorizontalDivider(color = semantic.hairlineBorder)

    Box(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = DesignTokens.MaxReadableWidth)
            .padding(DesignTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Space16),
      ) {
        // Appearance Section
        MinimalSurfaceCard {
          Text(text = "Appearance", style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(DesignTokens.Space12))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
          ) {
            ThemeMode.entries.forEach { mode ->
              val selected = mode == userSettings.themeMode
              Surface(
                shape = RoundedCornerShape(999.dp),
                color =
                  if (selected) semantic.accentBlueContainer
                  else MaterialTheme.colorScheme.surfaceVariant,
                border =
                  BorderStroke(
                    DesignTokens.BorderHairline,
                    if (selected) semantic.accentBlue else semantic.hairlineBorder,
                  ),
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSetThemeMode(mode) }
                    .testTag("theme_option_${mode.name.lowercase()}"),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(vertical = 10.dp),
                ) {
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelLarge,
                    color =
                      if (selected) semantic.onAccentBlueContainer
                      else MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }

        // Prompt Defaults Section
        MinimalSurfaceCard {
          Text(text = "Prompt Engine Defaults", style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(DesignTokens.Space12))

          Text(
            text = "Default Platform",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(DesignTokens.Space8))
          PlatformSelectorRow(
            selectedPlatform = userSettings.defaultPlatform,
            onSelectPlatform = onSetDefaultPlatform,
          )

          Spacer(modifier = Modifier.height(DesignTokens.Space12))

          Text(
            text = "Default Architectural Focus",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(DesignTokens.Space8))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
          ) {
            PromptFocus.entries.forEach { focus ->
              val selected = focus == userSettings.defaultFocus
              Surface(
                shape = RoundedCornerShape(999.dp),
                color =
                  if (selected) semantic.accentBlueContainer
                  else MaterialTheme.colorScheme.surfaceVariant,
                border =
                  BorderStroke(
                    DesignTokens.BorderHairline,
                    if (selected) semantic.accentBlue else semantic.hairlineBorder,
                  ),
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSetDefaultFocus(focus) },
              ) {
                Text(
                  text = focus.displayName,
                  style = MaterialTheme.typography.labelLarge,
                  color =
                    if (selected) semantic.onAccentBlueContainer
                    else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(DesignTokens.Space12))
          HorizontalDivider(color = semantic.hairlineBorder)

          SettingsToggleRow(
            title = "Auto-save generated prompts",
            subtitle = "Save every newly generated master prompt to local Room history",
            checked = userSettings.autoSaveToHistory,
            onCheckedChange = onSetAutoSave,
            tag = "settings_autosave_switch",
          )
          SettingsToggleRow(
            title = "Include realistic seed data clause",
            subtitle = "Ask the target AI agent to pre-populate resettable demo data",
            checked = userSettings.includeSeedDataByDefault,
            onCheckedChange = onSetIncludeSeedDefault,
            tag = "settings_seed_switch",
          )
          SettingsToggleRow(
            title = "Include automated testing clause",
            subtitle = "Ask the target AI agent to write unit, persistence, and UI tests",
            checked = userSettings.includeTestsByDefault,
            onCheckedChange = onSetIncludeTestsDefault,
            tag = "settings_tests_switch",
          )
        }

        // Local Storage & Backup Section
        MinimalSurfaceCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(text = "Offline Storage & Backup", style = MaterialTheme.typography.titleMedium)
            SubtleBlueBadge(text = "$totalSavedCount prompts · $pinnedCount pinned")
          }
          Spacer(modifier = Modifier.height(DesignTokens.Space8))
          Text(
            text =
              "All prompts are stored locally in SQLite (Room) with zero network dependency. Export or restore portable JSON backups anytime.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(DesignTokens.Space12))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
          ) {
            OutlinedButton(
              onClick = { exportLauncher.launch("promptforge_backup.json") },
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(DesignTokens.BorderHairline, MaterialTheme.colorScheme.outline),
              modifier =
                Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_backup_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Export JSON")
            }

            OutlinedButton(
              onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(DesignTokens.BorderHairline, MaterialTheme.colorScheme.outline),
              modifier =
                Modifier.weight(1f).minimumInteractiveComponentSize().testTag("import_backup_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.UploadFile,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Import JSON")
            }
          }

          Spacer(modifier = Modifier.height(DesignTokens.Space8))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
          ) {
            OutlinedButton(
              onClick = { showResetSeedSheet = true },
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(DesignTokens.BorderHairline, MaterialTheme.colorScheme.outline),
              modifier =
                Modifier.weight(1f).minimumInteractiveComponentSize().testTag("reset_seed_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Restore,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Reset Samples")
            }

            OutlinedButton(
              onClick = { showClearAllSheet = true },
              enabled = totalSavedCount > 0,
              shape = RoundedCornerShape(999.dp),
              border =
                BorderStroke(
                  DesignTokens.BorderHairline,
                  if (totalSavedCount > 0) MaterialTheme.colorScheme.error
                  else semantic.hairlineBorder,
                ),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("clear_all_history_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteSweep,
                contentDescription = null,
                tint =
                  if (totalSavedCount > 0) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Clear History",
                color =
                  if (totalSavedCount > 0) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Help & Architecture Info Section
        MinimalSurfaceCard {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
          ) {
            Icon(
              imageVector = Icons.Outlined.CloudOff,
              contentDescription = null,
              tint = semantic.accentBlue,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "How the Offline Prompt Engine Works",
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Spacer(modifier = Modifier.height(DesignTokens.Space8))
          Text(
            text =
              "PromptForge classifies your app idea across domain archetypes (such as UPI & Fintech, Health, Inventory, Learning, and Scheduling), infers target users, screen-wise UI flows, normalized local database entities, and domain edge cases, and synthesizes a single-paragraph production prompt ready for any AI coding agent.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(DesignTokens.Space12))
          OutlinedButton(
            onClick = {
              onReplayOnboarding()
              onNavigateBack()
            },
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(DesignTokens.BorderHairline, MaterialTheme.colorScheme.outline),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("replay_guide_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.HelpOutline,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Show First-Run Guide in Studio")
          }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Space16))
      }
    }
  }

  if (showResetSeedSheet) {
    ConfirmActionBottomSheet(
      title = "Restore sample prompts?",
      description =
        "Re-populates the 3 sample prompts (including UPI Expense Manager) in your local history without deleting your own prompts.",
      confirmLabel = "Restore Samples",
      onConfirm = onResetSeedExamples,
      onDismiss = { showResetSeedSheet = false },
    )
  }

  if (showClearAllSheet) {
    ConfirmActionBottomSheet(
      title = "Clear all prompt history?",
      description =
        "Deletes all $totalSavedCount saved prompts from local SQLite storage. Export a JSON backup first if you want to keep a copy.",
      confirmLabel = "Clear All",
      isDestructive = true,
      onConfirm = onClearAllHistory,
      onDismiss = { showClearAllSheet = false },
    )
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .padding(vertical = DesignTokens.Space8),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = DesignTokens.Space12)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(tag),
    )
  }
}
