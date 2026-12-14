package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.HistoryFilter
import com.example.domain.model.HistorySortOrder
import com.example.domain.model.PromptRecord
import com.example.ui.components.MinimalSurfaceCard
import com.example.ui.components.MutedTagPill
import com.example.ui.components.SortHistoryBottomSheet
import com.example.ui.components.SubtleBlueBadge
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.state.HistoryUiState
import com.example.ui.theme.DesignTokens
import com.example.ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
  historyState: HistoryUiState,
  onSearchQueryChanged: (String) -> Unit,
  onFilterChanged: (HistoryFilter) -> Unit,
  onSortChanged: (HistorySortOrder) -> Unit,
  onResetFilters: () -> Unit,
  onRecordClicked: (PromptRecord) -> Unit,
  onTogglePin: (PromptRecord) -> Unit,
  onRegenerateRecord: (PromptRecord) -> Unit,
  onLoadIntoStudio: (PromptRecord) -> Unit,
  onDeleteRecord: (PromptRecord) -> Unit,
  onGoToStudio: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalSemanticColors.current
  var showSortSheet by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    TopAppBar(
      title = {
        Column {
          Text(
            text = "Prompt History",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "${historyState.totalCount} saved locally · ${historyState.pinnedCount} pinned",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      actions = {
        IconButton(
          onClick = { showSortSheet = true },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("history_sort_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.Sort,
            contentDescription = "Sort prompt history",
          )
        }
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("history_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = "Open settings",
          )
        }
      },
      colors =
        TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background
        ),
    )

    HorizontalDivider(color = semantic.hairlineBorder)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isExpandedLayout = maxWidth >= DesignTokens.ExpandedBreakpoint

      if (isExpandedLayout) {
        // Canonical List-Detail Layout for Tablets / Large Screens
        Row(modifier = Modifier.fillMaxSize()) {
          HistoryListPane(
            historyState = historyState,
            selectedRecordId = historyState.selectedDetailId,
            onSearchQueryChanged = onSearchQueryChanged,
            onFilterChanged = onFilterChanged,
            onResetFilters = onResetFilters,
            onRecordClicked = onRecordClicked,
            onTogglePin = onTogglePin,
            onGoToStudio = onGoToStudio,
            modifier = Modifier.weight(0.45f).fillMaxHeight(),
          )
          VerticalDivider(color = semantic.hairlineBorder)
          Box(modifier = Modifier.weight(0.55f).fillMaxHeight()) {
            val selected =
              historyState.records.firstOrNull { it.id == historyState.selectedDetailId }
            if (selected != null) {
              PromptDetailContent(
                record = selected,
                onTogglePin = { onTogglePin(selected) },
                onRegenerate = { onRegenerateRecord(selected) },
                onLoadIntoStudio = { onLoadIntoStudio(selected) },
                onDelete = { onDeleteRecord(selected) },
              )
            } else {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                  text = "Select a prompt to inspect details",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      } else {
        HistoryListPane(
          historyState = historyState,
          selectedRecordId = null,
          onSearchQueryChanged = onSearchQueryChanged,
          onFilterChanged = onFilterChanged,
          onResetFilters = onResetFilters,
          onRecordClicked = onRecordClicked,
          onTogglePin = onTogglePin,
          onGoToStudio = onGoToStudio,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }

  if (showSortSheet) {
    SortHistoryBottomSheet(
      currentSort = historyState.sortOrder,
      onSelectSort = onSortChanged,
      onDismiss = { showSortSheet = false },
    )
  }
}

@Composable
private fun HistoryListPane(
  historyState: HistoryUiState,
  selectedRecordId: Long?,
  onSearchQueryChanged: (String) -> Unit,
  onFilterChanged: (HistoryFilter) -> Unit,
  onResetFilters: () -> Unit,
  onRecordClicked: (PromptRecord) -> Unit,
  onTogglePin: (PromptRecord) -> Unit,
  onGoToStudio: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalSemanticColors.current

  Column(modifier = modifier) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = DesignTokens.Space16, vertical = DesignTokens.Space12),
      verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
    ) {
      OutlinedTextField(
        value = historyState.searchQuery,
        onValueChange = onSearchQueryChanged,
        placeholder = { Text("Search ideas, domains, or prompts") },
        leadingIcon = {
          Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
        },
        trailingIcon = {
          if (historyState.searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { onSearchQueryChanged("") },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = semantic.accentBlue,
            unfocusedBorderColor = semantic.hairlineBorder,
          ),
        modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
      ) {
        HistoryFilter.entries.forEach { filter ->
          val selected = filter == historyState.selectedFilter
          Surface(
            shape = RoundedCornerShape(999.dp),
            color =
              if (selected) semantic.accentBlueContainer
              else MaterialTheme.colorScheme.surface,
            border =
              BorderStroke(
                DesignTokens.BorderHairline,
                if (selected) semantic.accentBlue else semantic.hairlineBorder,
              ),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(999.dp))
                .clickable { onFilterChanged(filter) }
                .testTag("history_filter_${filter.name.lowercase()}"),
          ) {
            Text(
              text = filter.label,
              style = MaterialTheme.typography.labelLarge,
              color =
                if (selected) semantic.onAccentBlueContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            )
          }
        }
      }
    }

    when {
      historyState.isLoading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(strokeWidth = 2.dp, color = semantic.accentBlue)
        }
      }
      historyState.totalCount == 0 -> {
        Box(
          modifier = Modifier.fillMaxSize().padding(DesignTokens.Space24),
          contentAlignment = Alignment.Center,
        ) {
          MinimalSurfaceCard(modifier = Modifier.testTag("history_empty_state")) {
            Icon(
              imageVector = Icons.Outlined.History,
              contentDescription = null,
              tint = semantic.accentBlue,
              modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(DesignTokens.Space12))
            Text(
              text = "No saved prompts yet",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(DesignTokens.Space4))
            Text(
              text =
                "Generate your first master prompt in Studio and it will automatically be stored offline here.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(DesignTokens.Space16))
            Button(
              onClick = onGoToStudio,
              shape = RoundedCornerShape(999.dp),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text("Open Studio")
            }
          }
        }
      }
      historyState.records.isEmpty() -> {
        Box(
          modifier = Modifier.fillMaxSize().padding(DesignTokens.Space24),
          contentAlignment = Alignment.Center,
        ) {
          MinimalSurfaceCard(modifier = Modifier.testTag("history_no_match_state")) {
            Text(
              text = "No matching prompts",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(DesignTokens.Space4))
            Text(
              text = "Try clearing your search query or switching back to All platforms.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(DesignTokens.Space12))
            OutlinedButton(
              onClick = onResetFilters,
              shape = RoundedCornerShape(999.dp),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text("Reset Filters")
            }
          }
        }
      }
      else -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("history_list"),
          contentPadding =
            androidx.compose.foundation.layout.PaddingValues(
              start = DesignTokens.Space16,
              end = DesignTokens.Space16,
              bottom = DesignTokens.Space24,
            ),
          verticalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
        ) {
          items(items = historyState.records, key = { it.id }) { record ->
            HistoryRecordCard(
              record = record,
              isSelected = record.id == selectedRecordId,
              onClick = { onRecordClicked(record) },
              onTogglePin = { onTogglePin(record) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HistoryRecordCard(
  record: PromptRecord,
  isSelected: Boolean,
  onClick: () -> Unit,
  onTogglePin: () -> Unit,
) {
  val semantic = LocalSemanticColors.current

  MinimalSurfaceCard(
    highlighted = isSelected,
    modifier =
      Modifier.clip(MaterialTheme.shapes.large)
        .clickable(onClick = onClick)
        .testTag("history_item_${record.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = record.ideaTitle,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(DesignTokens.Space4))
        Text(
          text = formatRelativeTimestamp(record.updatedAtEpochMs),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = onTogglePin,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("pin_button_${record.id}"),
      ) {
        Icon(
          imageVector =
            if (record.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
          contentDescription = if (record.isPinned) "Unpin prompt" else "Pin prompt",
          tint =
            if (record.isPinned) semantic.accentBlue
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(modifier = Modifier.height(DesignTokens.Space8))

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
    ) {
      SubtleBlueBadge(text = record.detectedDomain)
      MutedTagPill(text = record.platform.shortLabel)
      MutedTagPill(text = "v${record.variantIndex + 1}")
      if (record.isSeedExample) {
        MutedTagPill(text = "Sample")
      }
    }

    Spacer(modifier = Modifier.height(DesignTokens.Space12))

    Text(
      text = record.masterPrompt,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 3,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
