package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.OfflinePromptEngine
import com.example.domain.model.HistorySortOrder
import com.example.domain.model.PromptBlueprintBreakdown
import com.example.domain.model.PromptFocus
import com.example.ui.theme.DesignTokens
import com.example.ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptOptionsBottomSheet(
  selectedFocus: PromptFocus,
  customNotes: String,
  includeSeedData: Boolean,
  includeAutomatedTests: Boolean,
  onFocusSelected: (PromptFocus) -> Unit,
  onNotesChanged: (String) -> Unit,
  onIncludeSeedDataChanged: (Boolean) -> Unit,
  onIncludeTestsChanged: (Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val semantic = LocalSemanticColors.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = DesignTokens.Space20)
          .padding(bottom = DesignTokens.Space32),
      verticalArrangement = Arrangement.spacedBy(DesignTokens.Space16),
    ) {
      Text(
        text = "Prompt Options",
        style = MaterialTheme.typography.headlineSmall,
      )

      Text(
        text = "Architectural Focus",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Space8)) {
        PromptFocus.entries.forEach { focus ->
          val selected = focus == selectedFocus
          Surface(
            shape = MaterialTheme.shapes.medium,
            color =
              if (selected) semantic.accentBlueContainer else MaterialTheme.colorScheme.surfaceVariant,
            border =
              BorderStroke(
                DesignTokens.BorderHairline,
                if (selected) semantic.accentBlue else semantic.hairlineBorder,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(MaterialTheme.shapes.medium)
                .clickable { onFocusSelected(focus) }
                .testTag("focus_option_${focus.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(DesignTokens.Space12),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = focus.displayName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  color =
                    if (selected) semantic.onAccentBlueContainer
                    else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = focus.shortDescription,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (selected) {
                Icon(
                  imageVector = Icons.Outlined.Check,
                  contentDescription = "Selected focus",
                  tint = semantic.accentBlue,
                )
              }
            }
          }
        }
      }

      OutlinedTextField(
        value = customNotes,
        onValueChange = onNotesChanged,
        label = { Text("Optional domain constraints or features") },
        placeholder = { Text("e.g., GPay/PhonePe rail tags, monthly budget cap, CSV export") },
        supportingText = {
          Text("${customNotes.length}/${OfflinePromptEngine.MAX_NOTES_LENGTH}")
        },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("options_notes_input"),
      )

      HorizontalDivider(color = semantic.hairlineBorder)

      Row(
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = DesignTokens.Space12)) {
          Text(
            text = "Include resettable seed data instruction",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "Instructs the AI agent to ship realistic demo records that can be reset",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = includeSeedData,
          onCheckedChange = onIncludeSeedDataChanged,
          modifier = Modifier.testTag("options_seed_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = DesignTokens.Space12)) {
          Text(
            text = "Include automated test suite instruction",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "Requires unit, persistence, and UI verification tests",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = includeAutomatedTests,
          onCheckedChange = onIncludeTestsChanged,
          modifier = Modifier.testTag("options_tests_switch"),
        )
      }

      Button(
        onClick = onDismiss,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
      ) {
        Text("Done")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlueprintBreakdownBottomSheet(
  ideaTitle: String,
  breakdown: PromptBlueprintBreakdown,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val semantic = LocalSemanticColors.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = DesignTokens.Space20)
          .padding(bottom = DesignTokens.Space32),
      verticalArrangement = Arrangement.spacedBy(DesignTokens.Space16),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Extracted Blueprint",
            style = MaterialTheme.typography.headlineSmall,
          )
          Text(
            text = ideaTitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        SubtleBlueBadge(text = breakdown.detectedDomainLabel)
      }

      if (breakdown.inferredUsers.isNotBlank()) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(DesignTokens.BorderHairline, semantic.hairlineBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(DesignTokens.Space12)) {
            Text(
              text = "Target Users",
              style = MaterialTheme.typography.labelMedium,
              color = semantic.accentBlue,
            )
            Spacer(modifier = Modifier.height(DesignTokens.Space4))
            Text(
              text = breakdown.inferredUsers,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }

      BreakdownSection(
        title = "Screen-Wise Coverage",
        icon = Icons.Outlined.Layers,
        items = breakdown.coreScreens,
      )

      BreakdownSection(
        title = "Database Entities & Keys",
        icon = Icons.Outlined.Storage,
        items = breakdown.databaseEntities,
      )

      BreakdownSection(
        title = "Critical Edge Cases",
        icon = Icons.Outlined.Shield,
        items = breakdown.criticalEdgeCases,
      )

      OutlinedButton(
        onClick = onDismiss,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
      ) {
        Text("Close")
      }
    }
  }
}

@Composable
private fun BreakdownSection(
  title: String,
  icon: ImageVector,
  items: List<String>,
) {
  val semantic = LocalSemanticColors.current
  Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Space8)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = semantic.accentBlue,
        modifier = Modifier.size(18.dp),
      )
      Text(text = title, style = MaterialTheme.typography.titleSmall)
    }
    items.forEach { item ->
      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = item,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(horizontal = DesignTokens.Space12, vertical = 10.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortHistoryBottomSheet(
  currentSort: HistorySortOrder,
  onSelectSort: (HistorySortOrder) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = DesignTokens.Space20)
          .padding(bottom = DesignTokens.Space32),
      verticalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
    ) {
      Text(
        text = "Sort Prompt History",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(bottom = DesignTokens.Space8),
      )
      HistorySortOrder.entries.forEach { option ->
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(MaterialTheme.shapes.medium)
              .clickable {
                onSelectSort(option)
                onDismiss()
              }
              .padding(horizontal = DesignTokens.Space8, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          RadioButton(
            selected = option == currentSort,
            onClick = {
              onSelectSort(option)
              onDismiss()
            },
          )
          Spacer(modifier = Modifier.width(DesignTokens.Space8))
          Text(text = option.label, style = MaterialTheme.typography.bodyLarge)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmActionBottomSheet(
  title: String,
  description: String,
  confirmLabel: String,
  isDestructive: Boolean = false,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = DesignTokens.Space20)
          .padding(bottom = DesignTokens.Space32),
      verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
    ) {
      Text(text = title, style = MaterialTheme.typography.headlineSmall)
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(DesignTokens.Space4))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
        ) {
          Text("Cancel")
        }
        Button(
          onClick = {
            onConfirm()
            onDismiss()
          },
          shape = RoundedCornerShape(999.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (isDestructive) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
              contentColor =
                if (isDestructive) MaterialTheme.colorScheme.onError
                else MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("confirm_sheet_button"),
        ) {
          Text(confirmLabel)
        }
      }
    }
  }
}
