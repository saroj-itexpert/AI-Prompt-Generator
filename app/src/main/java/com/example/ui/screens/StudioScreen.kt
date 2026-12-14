package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schema
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserSettings
import com.example.domain.engine.OfflinePromptEngine
import com.example.domain.model.GeneratedPromptResult
import com.example.domain.model.PromptFocus
import com.example.domain.model.QuickIdeaPreset
import com.example.domain.model.TargetPlatform
import com.example.ui.components.BlueprintBreakdownBottomSheet
import com.example.ui.components.EmptyStudioBlueprintCard
import com.example.ui.components.FirstRunOnboardingCard
import com.example.ui.components.MinimalSurfaceCard
import com.example.ui.components.MutedTagPill
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.PlatformSelectorRow
import com.example.ui.components.PromptOptionsBottomSheet
import com.example.ui.components.SubtleBlueBadge
import com.example.ui.components.sharePromptText
import com.example.ui.state.StudioUiState
import com.example.ui.theme.DesignTokens
import com.example.ui.theme.LocalSemanticColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
  studioState: StudioUiState,
  userSettings: UserSettings,
  onIdeaChanged: (String) -> Unit,
  onNotesChanged: (String) -> Unit,
  onPresetSelected: (QuickIdeaPreset) -> Unit,
  onPlatformSelected: (TargetPlatform) -> Unit,
  onFocusSelected: (PromptFocus) -> Unit,
  onIncludeSeedDataChanged: (Boolean) -> Unit,
  onIncludeTestsChanged: (Boolean) -> Unit,
  onGenerate: () -> Unit,
  onRegenerate: () -> Unit,
  onClear: () -> Unit,
  onCopied: () -> Unit,
  onResetCopiedFlag: () -> Unit,
  onDismissOnboarding: () -> Unit,
  onReplayOnboarding: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalSemanticColors.current
  val clipboardManager = LocalClipboardManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val context = LocalContext.current

  var showOptionsSheet by remember { mutableStateOf(false) }
  var showBreakdownSheet by remember { mutableStateOf(false) }

  LaunchedEffect(studioState.showCopiedFeedback) {
    if (studioState.showCopiedFeedback) {
      delay(2_200L)
      onResetCopiedFlag()
    }
  }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    TopAppBar(
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
        ) {
          Text(
            text = "PromptForge",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
          )
          OfflineStatusPill()
        }
      },
      actions = {
        if (userSettings.hasCompletedOnboarding) {
          IconButton(
            onClick = onReplayOnboarding,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_help_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.HelpOutline,
              contentDescription = "Show quick start guide",
            )
          }
        }
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = "Open settings",
          )
        }
      },
      colors =
        TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
          titleContentColor = MaterialTheme.colorScheme.onBackground,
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
            .padding(horizontal = DesignTokens.Space16, vertical = DesignTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Space16),
      ) {
        AnimatedVisibility(
          visible = !userSettings.hasCompletedOnboarding,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          FirstRunOnboardingCard(
            onTryUpiExample = {
              onPresetSelected(OfflinePromptEngine.featuredPresets.first())
              onDismissOnboarding()
              onGenerate()
            },
            onDismiss = onDismissOnboarding,
          )
        }

        // Core Idea Input Card
        MinimalSurfaceCard(highlighted = studioState.validationError != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "App Idea",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "${studioState.ideaInput.trim().length}/${OfflinePromptEngine.MAX_IDEA_LENGTH}",
              style = MaterialTheme.typography.labelSmall,
              color =
                if (studioState.ideaInput.length > OfflinePromptEngine.MAX_IDEA_LENGTH) {
                  MaterialTheme.colorScheme.error
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
          }

          Spacer(modifier = Modifier.height(DesignTokens.Space8))

          OutlinedTextField(
            value = studioState.ideaInput,
            onValueChange = onIdeaChanged,
            placeholder = {
              Text("Enter your app idea (e.g., UPI Expense Manager)")
            },
            trailingIcon = {
              if (studioState.ideaInput.isNotEmpty()) {
                IconButton(
                  onClick = { onIdeaChanged("") },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_idea_icon"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Clear idea text",
                  )
                }
              }
            },
            isError = studioState.validationError != null,
            supportingText =
              studioState.validationError?.let { err ->
                {
                  Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("idea_validation_error"),
                  )
                }
              },
            minLines = 2,
            maxLines = 4,
            keyboardOptions =
              KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
              ),
            keyboardActions =
              KeyboardActions(
                onDone = {
                  keyboardController?.hide()
                  onGenerate()
                }
              ),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = semantic.accentBlue,
                unfocusedBorderColor = semantic.hairlineBorder,
              ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().testTag("idea_input_field"),
          )

          Spacer(modifier = Modifier.height(DesignTokens.Space12))

          Text(
            text = "Quick Starters",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(DesignTokens.Space8))

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
          ) {
            OfflinePromptEngine.featuredPresets.forEachIndexed { index, preset ->
              val isActive =
                studioState.ideaInput.trim().equals(preset.title, ignoreCase = true)
              Surface(
                shape = RoundedCornerShape(999.dp),
                color =
                  if (isActive) semantic.accentBlueContainer
                  else MaterialTheme.colorScheme.surfaceVariant,
                border =
                  BorderStroke(
                    DesignTokens.BorderHairline,
                    if (isActive) semantic.accentBlue else semantic.hairlineBorder,
                  ),
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onPresetSelected(preset) }
                    .testTag("preset_chip_$index"),
              ) {
                Text(
                  text = preset.title,
                  style = MaterialTheme.typography.labelLarge,
                  color =
                    if (isActive) semantic.onAccentBlueContainer
                    else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(DesignTokens.Space16))
          HorizontalDivider(color = semantic.hairlineBorder)
          Spacer(modifier = Modifier.height(DesignTokens.Space12))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Platform (Optional)",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
              onClick = { showOptionsSheet = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("refine_options_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                tint = semantic.accentBlue,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (studioState.selectedFocus == PromptFocus.BALANCED &&
                    studioState.notesInput.isBlank()
                  ) {
                    "Options"
                  } else {
                    "Options · ${studioState.selectedFocus.displayName.split(" ").first()}"
                  },
                color = semantic.accentBlue,
              )
            }
          }

          PlatformSelectorRow(
            selectedPlatform = studioState.selectedPlatform,
            onSelectPlatform = onPlatformSelected,
          )

          Spacer(modifier = Modifier.height(DesignTokens.Space16))

          // Primary Action Row: Generate + Clear
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = {
                keyboardController?.hide()
                onGenerate()
              },
              enabled = !studioState.isGenerating,
              shape = RoundedCornerShape(999.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("generate_button"),
            ) {
              if (studioState.isGenerating) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(
                  imageVector = Icons.Outlined.AutoAwesome,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(modifier = Modifier.width(DesignTokens.Space8))
              Text(
                text = if (studioState.isGenerating) "Synthesizing…" else "Generate",
                fontWeight = FontWeight.SemiBold,
              )
            }

            val hasClearableContent =
              studioState.ideaInput.isNotBlank() ||
                studioState.notesInput.isNotBlank() ||
                studioState.generatedResult != null

            OutlinedButton(
              onClick = {
                keyboardController?.hide()
                onClear()
              },
              enabled = hasClearableContent && !studioState.isGenerating,
              shape = RoundedCornerShape(999.dp),
              border =
                BorderStroke(
                  DesignTokens.BorderHairline,
                  if (hasClearableContent) MaterialTheme.colorScheme.outline
                  else semantic.hairlineBorder,
                ),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Clear")
            }
          }
        }

        // Generated Single-Paragraph Master Prompt Section
        AnimatedVisibility(
          visible = studioState.generatedResult != null,
          enter = fadeIn(spring()) + expandVertically(spring()),
          exit = fadeOut() + shrinkVertically(),
        ) {
          studioState.generatedResult?.let { result ->
            GeneratedPromptCard(
              result = result,
              showCopiedFeedback = studioState.showCopiedFeedback,
              isGenerating = studioState.isGenerating,
              onCopy = {
                clipboardManager.setText(AnnotatedString(result.masterPrompt))
                onCopied()
              },
              onRegenerate = onRegenerate,
              onShowBreakdown = { showBreakdownSheet = true },
              onShare = {
                sharePromptText(context, result.normalizedIdea, result.masterPrompt)
              },
            )
          }
        }

        AnimatedVisibility(
          visible = studioState.generatedResult == null && userSettings.hasCompletedOnboarding,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          EmptyStudioBlueprintCard(
            onLoadUpiExample = {
              onPresetSelected(OfflinePromptEngine.featuredPresets.first())
              onGenerate()
            }
          )
        }

        Spacer(modifier = Modifier.height(DesignTokens.Space16))
      }
    }
  }

  if (showOptionsSheet) {
    PromptOptionsBottomSheet(
      selectedFocus = studioState.selectedFocus,
      customNotes = studioState.notesInput,
      includeSeedData = studioState.includeRealisticSeedData,
      includeAutomatedTests = studioState.includeAutomatedTests,
      onFocusSelected = onFocusSelected,
      onNotesChanged = onNotesChanged,
      onIncludeSeedDataChanged = onIncludeSeedDataChanged,
      onIncludeTestsChanged = onIncludeTestsChanged,
      onDismiss = { showOptionsSheet = false },
    )
  }

  if (showBreakdownSheet && studioState.generatedResult != null) {
    BlueprintBreakdownBottomSheet(
      ideaTitle = studioState.generatedResult.normalizedIdea,
      breakdown = studioState.generatedResult.breakdown,
      onDismiss = { showBreakdownSheet = false },
    )
  }
}

@Composable
private fun GeneratedPromptCard(
  result: GeneratedPromptResult,
  showCopiedFeedback: Boolean,
  isGenerating: Boolean,
  onCopy: () -> Unit,
  onRegenerate: () -> Unit,
  onShowBreakdown: () -> Unit,
  onShare: () -> Unit,
) {
  val semantic = LocalSemanticColors.current
  val spinRotation by
    animateFloatAsState(
      targetValue = result.variantIndex * 180f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "regenerate_spin",
    )

  MinimalSurfaceCard(modifier = Modifier.testTag("generated_prompt_card")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Master Build Prompt",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "${result.wordCount} words · ${result.characterCount} chars · Single paragraph",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      SubtleBlueBadge(text = "v${result.variantIndex + 1}")
    }

    Spacer(modifier = Modifier.height(DesignTokens.Space8))

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
    ) {
      SubtleBlueBadge(text = result.breakdown.detectedDomainLabel)
      MutedTagPill(text = result.platform.shortLabel)
      MutedTagPill(text = result.focus.displayName)
    }

    Spacer(modifier = Modifier.height(DesignTokens.Space12))

    // Clean vertical blue accent line without heavy gradients or glow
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
          text = result.masterPrompt,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.testTag("generated_prompt_text"),
        )
      }
    }

    Spacer(modifier = Modifier.height(DesignTokens.Space16))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
    ) {
      Button(
        onClick = onCopy,
        shape = RoundedCornerShape(999.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor =
              if (showCopiedFeedback) semantic.accentBlue else MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("copy_button"),
      ) {
        Icon(
          imageVector =
            if (showCopiedFeedback) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (showCopiedFeedback) "Copied" else "Copy")
      }

      OutlinedButton(
        onClick = onRegenerate,
        enabled = !isGenerating,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(DesignTokens.BorderHairline, MaterialTheme.colorScheme.outline),
        modifier =
          Modifier.weight(1f).minimumInteractiveComponentSize().testTag("regenerate_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp).rotate(spinRotation),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Regenerate")
      }
    }

    Spacer(modifier = Modifier.height(DesignTokens.Space4))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(
        onClick = onShowBreakdown,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("breakdown_button"),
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

      IconButton(
        onClick = onShare,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("share_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Share,
          contentDescription = "Share master prompt",
        )
      }
    }
  }
}
