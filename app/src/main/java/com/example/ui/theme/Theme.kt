package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

@Immutable
data class SemanticColors(
  val accentBlue: Color,
  val accentBlueContainer: Color,
  val onAccentBlueContainer: Color,
  val hairlineBorder: Color,
  val strongBorder: Color,
  val success: Color,
  val successContainer: Color,
)

private val LightSemanticColors =
  SemanticColors(
    accentBlue = SubtleBlue,
    accentBlueContainer = IceBlueContainer,
    onAccentBlueContainer = DeepBlueInk,
    hairlineBorder = HairlineBorder,
    strongBorder = StrongBorder,
    success = SuccessGreen,
    successContainer = SuccessContainer,
  )

private val DarkSemanticColors =
  SemanticColors(
    accentBlue = SubtleBlueDark,
    accentBlueContainer = DarkBlueContainer,
    onAccentBlueContainer = DarkBlueInk,
    hairlineBorder = DarkBorder,
    strongBorder = StrongDarkBorder,
    success = SuccessGreenDark,
    successContainer = SuccessContainerDark,
  )

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme =
  lightColorScheme(
    primary = CarbonBlack,
    onPrimary = PureWhite,
    primaryContainer = MutedSurfaceHigh,
    onPrimaryContainer = CarbonBlack,
    secondary = SubtleBlue,
    onSecondary = PureWhite,
    secondaryContainer = IceBlueContainer,
    onSecondaryContainer = DeepBlueInk,
    tertiary = SlateSecondary,
    onTertiary = PureWhite,
    background = SoftCanvas,
    onBackground = CarbonBlack,
    surface = PureWhite,
    onSurface = CarbonBlack,
    surfaceVariant = MutedSurface,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SoftCanvas,
    surfaceContainer = MutedSurface,
    surfaceContainerHigh = MutedSurfaceHigh,
    outline = StrongBorder,
    outlineVariant = HairlineBorder,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = PureWhiteText,
    onPrimary = DarkCanvas,
    primaryContainer = DarkSurfaceHigh,
    onPrimaryContainer = PureWhiteText,
    secondary = SubtleBlueDark,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkBlueContainer,
    onSecondaryContainer = DarkBlueInk,
    tertiary = DarkTextSecondary,
    onTertiary = DarkCanvas,
    background = DarkCanvas,
    onBackground = PureWhiteText,
    surface = DarkSurface,
    onSurface = PureWhiteText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = StrongDarkBorder,
    outlineVariant = DarkBorder,
    error = CrimsonErrorDark,
    onError = DarkCanvas,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = CrimsonErrorDark,
  )

@Composable
fun PromptForgeTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }
  val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
  val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors

  CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PromptForgeTypography,
      shapes = PromptForgeShapes,
      content = content,
    )
  }
}
