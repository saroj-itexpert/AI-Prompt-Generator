package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.TargetPlatform
import com.example.ui.theme.DesignTokens
import com.example.ui.theme.LocalSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MinimalSurfaceCard(
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val semantic = LocalSemanticColors.current
  val borderColor by
    animateColorAsState(
      targetValue = if (highlighted) semantic.accentBlue else semantic.hairlineBorder,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "card_border",
    )

  Surface(
    modifier =
      modifier.fillMaxWidth().animateContentSize(
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
      ),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(DesignTokens.BorderHairline, borderColor),
  ) {
    Column(modifier = Modifier.padding(DesignTokens.Space16), content = content)
  }
}

@Composable
fun SubtleBlueBadge(
  text: String,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalSemanticColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = semantic.accentBlueContainer,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = semantic.onAccentBlueContainer,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun MutedTagPill(
  text: String,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalSemanticColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(DesignTokens.BorderHairline, semantic.hairlineBorder),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun OfflineStatusPill(modifier: Modifier = Modifier) {
  val semantic = LocalSemanticColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = semantic.accentBlueContainer,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.CloudOff,
        contentDescription = "Offline ready",
        tint = semantic.accentBlue,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = "Offline Ready",
        style = MaterialTheme.typography.labelMedium,
        color = semantic.onAccentBlueContainer,
      )
    }
  }
}

@Composable
fun PlatformSelectorRow(
  selectedPlatform: TargetPlatform,
  onSelectPlatform: (TargetPlatform) -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalSemanticColors.current
  Row(
    modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space8),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    TargetPlatform.entries.forEach { platform ->
      val selected = platform == selectedPlatform
      val containerColor by
        animateColorAsState(
          targetValue =
            if (selected) semantic.accentBlueContainer else MaterialTheme.colorScheme.surface,
          label = "platform_bg",
        )
      val borderColor by
        animateColorAsState(
          targetValue = if (selected) semantic.accentBlue else semantic.hairlineBorder,
          label = "platform_border",
        )
      val textColor =
        if (selected) semantic.onAccentBlueContainer else MaterialTheme.colorScheme.onSurfaceVariant

      Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(DesignTokens.BorderHairline, borderColor),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.RadioButton) { onSelectPlatform(platform) }
            .testTag("platform_chip_${platform.name.lowercase()}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (selected) {
            Box(
              modifier = Modifier.size(6.dp).clip(CircleShape).background(semantic.accentBlue)
            )
          }
          Text(
            text = platform.shortLabel,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          )
        }
      }
    }
  }
}

@Composable
fun FirstRunOnboardingCard(
  onTryUpiExample: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalSemanticColors.current
  MinimalSurfaceCard(modifier = modifier.testTag("onboarding_card")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SubtleBlueBadge(text = "First-Run Guide")
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("dismiss_onboarding_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = "Dismiss guide",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(modifier = Modifier.height(DesignTokens.Space8))

    Image(
      painter = painterResource(id = R.drawable.img_blueprint_header_1797209272908),
      contentDescription = "Minimal wireframe screen flow blueprint illustration",
      modifier =
        Modifier.fillMaxWidth()
          .height(132.dp)
          .clip(MaterialTheme.shapes.medium)
          .background(MaterialTheme.colorScheme.surfaceVariant),
      contentScale = ContentScale.Crop,
    )

    Spacer(modifier = Modifier.height(DesignTokens.Space16))

    Text(
      text = "Turn an app idea into a complete build prompt",
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(DesignTokens.Space8))
    Text(
      text =
        "Enter any product idea—like UPI Expense Manager—and generate a single-paragraph engineering prompt covering screens, navigation, database schema, validation, edge cases, and tests completely offline.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(DesignTokens.Space16))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(DesignTokens.Space12),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = onTryUpiExample,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        shape = RoundedCornerShape(999.dp),
        modifier =
          Modifier.weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("onboarding_try_upi_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(DesignTokens.Space8))
        Text("Try UPI Expense Manager")
      }
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("onboarding_skip_button"),
      ) {
        Text("Dismiss", color = semantic.accentBlue)
      }
    }
  }
}

@Composable
fun EmptyStudioBlueprintCard(
  onLoadUpiExample: () -> Unit,
  modifier: Modifier = Modifier,
) {
  MinimalSurfaceCard(modifier = modifier.testTag("studio_empty_state")) {
    Image(
      painter = painterResource(id = R.drawable.img_blueprint_header_1797209272908),
      contentDescription = "Minimal blueprint wireframe illustration",
      modifier =
        Modifier.fillMaxWidth()
          .height(112.dp)
          .clip(MaterialTheme.shapes.medium)
          .background(MaterialTheme.colorScheme.surfaceVariant),
      contentScale = ContentScale.Crop,
    )
    Spacer(modifier = Modifier.height(DesignTokens.Space16))
    Text(
      text = "Ready to synthesize your master prompt",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(DesignTokens.Space4))
    Text(
      text =
        "Type your app idea above or pick a starter preset. Every prompt is generated locally in one clean paragraph with screen flows, schema, offline storage, error handling, and test coverage.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(DesignTokens.Space12))
    OutlinedButton(
      onClick = onLoadUpiExample,
      shape = RoundedCornerShape(999.dp),
      border = BorderStroke(DesignTokens.BorderHairline, MaterialTheme.colorScheme.outline),
      modifier = Modifier.minimumInteractiveComponentSize().testTag("empty_try_upi_button"),
    ) {
      Text("Load \"UPI Expense Manager\"")
    }
  }
}

fun formatRelativeTimestamp(epochMs: Long, nowMs: Long = System.currentTimeMillis()): String {
  val diff = (nowMs - epochMs).coerceAtLeast(0L)
  val minutes = diff / 60_000L
  val hours = diff / 3_600_000L
  val days = diff / 86_400_000L
  return when {
    minutes < 1L -> "Just now"
    minutes < 60L -> "${minutes}m ago"
    hours < 24L -> "${hours}h ago"
    days < 7L -> "${days}d ago"
    else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochMs))
  }
}

fun formatFullTimestamp(epochMs: Long): String {
  return SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(epochMs))
}

fun sharePromptText(context: Context, title: String, masterPrompt: String) {
  val sendIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "Master Build Prompt: $title")
      putExtra(Intent.EXTRA_TEXT, masterPrompt)
    }
  val chooser = Intent.createChooser(sendIntent, "Share Master Prompt")
  chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  context.startActivity(chooser)
}
