package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schema
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PromptBlueprintBreakdown
import com.example.domain.model.PromptRecord
import com.example.ui.components.BlueprintBreakdownBottomSheet
import com.example.ui.components.ConfirmActionBottomSheet
import com.example.ui.components.MinimalSurfaceCard
import com.example.ui.components.MutedTagPill
import com.example.ui.components.SubtleBlueBadge
import com.example.ui.components.formatFullTimestamp
import com.example.ui.components.sharePromptText
import com.example.ui.theme.DesignTokens
import com.example.ui.theme.LocalSemanticColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptDetailScreen(
  record: PromptRecord?,
  onNavigateBack: () -> Unit,
  onTogglePin: (PromptRecord) -> Unit,
  onRegenerate: (PromptRecord) -> Unit,
  onLoadIntoStudio: (PromptRecord) -> Unit,
  onDelete: (PromptRecord) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onNavigateBack)

  val semantic = LocalSemanticColors.current

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    TopAppBar(
      title = {
        Text(
          text = record?.ideaTitle ?: "Prompt Detail",
          style = MaterialTheme.typography.titleLarge,
          maxLines = 1,
        )
      },
      navigationIcon = {
        IconButton(
          onClick = onNavigateBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Navigate back",
          )
        }
      },
      actions = {
        if (record != null) {
          IconButton(
            onClick = { onTogglePin(record) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_pin_button"),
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
      },
      colors =
        TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background
        ),
    )

    HorizontalDivider(color = semantic.hairlineBorder)

    if (record == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(DesignTokens.Space24),
        contentAlignment = Alignment.Center,
      ) {
        MinimalSurfaceCard {
          Text(text = "Prompt not found", style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(DesignTokens.Space8))
          Text(
            text = "This prompt may have been deleted or cleared.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(DesignTokens.Space12))
          OutlinedButton(
            onClick = onNavigateBack,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text("Back to History")
          }
        }
      }
    } else {
      PromptDetailContent(
        record = record,
        onTogglePin = { onTogglePin(record) },
        onRegenerate = { onRegenerate(record) },
        onLoadIntoStudio = { onLoadIntoStudio(record) },
        onDelete = {
          onDelete(record)
          onNavigateBack()
        },
      )
    }
  }
}

@Composable
fun PromptDetailContent(
  record: PromptRecord,
  onTogglePin: () -> Unit,
  onRegenerate: () -> Unit,
  onLoadIntoStudio: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalSemanticColors.current
  val clipboardManager = LocalClipboardManager.current
  val context = LocalContext.current

  var copied by remember(record.id, record.masterPrompt) { mutableStateOf(false) }
  var showBreakdown by remember { mutableStateOf(false) }
  var showDeleteSheet by remember { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(2_200L)
      copied = false
    }
  }

  val wordCount = remember(record.masterPrompt) { record.masterPrompt.split(" ").count { it.isNotBlank() } }

  Box(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = DesignTokens.MaxReadableWidth)
          .padding(DesignTokens.Space16),
      verticalArrangement = Arrangement.spacedBy(DesignTokens.Space16),
    ) {
      MinimalSurfaceCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = record.ideaTitle,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(DesignTokens.Space4))
            Text(
              text = "Updated ${formatFullTimestamp(record.updatedAtEpochMs)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (record.isSeedExample) {
            MutedTagPill(text = "Sample")
          }
        }

        if (record.customNotes.isNotBlank()) {
          Spacer(modifier = Modifier.height(DesignTokens.Space8))
          Text(
            text = "Constraints: ${record.customNotes}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(DesignTokens.Space12))

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
        ) {
          SubtleBlueBadge(text = record.detectedDomain)
          MutedTagPill(text = record.platform.displayName)
          MutedTagPill(text = record.focus.displayName)
          MutedTagPill(text = "v${record.variantIndex + 1}")
        }

        Spacer(modifier = Modifier.height(DesignTokens.Space16))

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .height(IntrinsicSize.Min)
              .clip(MaterialTheme.shapes.medium)
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(DesignTokens.Space12),
          horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
        ) {
          Box(
            modifier =
              Modifier.width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(semantic.accentBlue)
          )
          SelectionContainer(modifier = Modifier.weight(1f)) {
            Text(
              text = record.masterPrompt,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("detail_prompt_text"),
            )
          }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Space8))

        Text(
          text =
            "$wordCount words · ${record.masterPrompt.length} chars · Regenerated ${record.regenerationCount}x",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(DesignTokens.Space16))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
        ) {
          Button(
            onClick = {
              clipboardManager.setText(AnnotatedString(record.masterPrompt))
              copied = true
            },
            shape = RoundedCornerShape(999.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor =
                  if (copied) semantic.accentBlue else MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier =
              Modifier.weight(1f).minimumInteractiveComponentSize().testTag("detail_copy_button"),
          ) {
            Icon(
              imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (copied) "Copied" else "Copy")
          }

          OutlinedButton(
            onClick = onRegenerate,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(DesignTokens.BorderHairline, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("detail_regenerate_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Regenerate")
          }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Space8))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
        ) {
          OutlinedButton(
            onClick = onLoadIntoStudio,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(DesignTokens.BorderHairline, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("detail_load_studio_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.EditNote,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open in Studio")
          }

          IconButton(
            onClick = { sharePromptText(context, record.ideaTitle, record.masterPrompt) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(imageVector = Icons.Outlined.Share, contentDescription = "Share master prompt")
          }

          IconButton(
            onClick = { showDeleteSheet = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_delete_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = "Delete prompt",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Space4))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = { showBreakdown = true },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Outlined.Schema,
              contentDescription = null,
              tint = semantic.accentBlue,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Inspect Screen & Schema", color = semantic.accentBlue)
          }

          TextButton(
            onClick = onTogglePin,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(
              text = if (record.isPinned) "Unpin" else "Pin",
              color = semantic.accentBlue,
            )
          }
        }
      }
    }
  }

  if (showBreakdown) {
    BlueprintBreakdownBottomSheet(
      ideaTitle = record.ideaTitle,
      breakdown =
        PromptBlueprintBreakdown(
          detectedDomainLabel = record.detectedDomain,
          inferredUsers = record.inferredUsers,
          coreScreens = record.coreScreens,
          databaseEntities = record.databaseEntities,
          criticalEdgeCases = record.criticalEdgeCases,
        ),
      onDismiss = { showBreakdown = false },
    )
  }

  if (showDeleteSheet) {
    ConfirmActionBottomSheet(
      title = "Delete saved prompt?",
      description =
        "Remove \"${record.ideaTitle}\" from local prompt history. You can undo right after deleting.",
      confirmLabel = "Delete",
      isDestructive = true,
      onConfirm = onDelete,
      onDismiss = { showDeleteSheet = false },
    )
  }
}
