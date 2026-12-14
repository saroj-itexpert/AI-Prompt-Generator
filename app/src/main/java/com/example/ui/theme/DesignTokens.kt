package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object DesignTokens {
  val Space2 = 2.dp
  val Space4 = 4.dp
  val Space8 = 8.dp
  val Space12 = 12.dp
  val Space16 = 16.dp
  val Space20 = 20.dp
  val Space24 = 24.dp
  val Space32 = 32.dp
  val Space40 = 40.dp

  val BorderHairline = 1.dp
  val BorderFocused = 1.5.dp
  val MinTouchTarget = 48.dp
  val MaxReadableWidth = 680.dp
  val CompactBreakpoint = 600.dp
  val ExpandedBreakpoint = 840.dp
}

val PromptForgeShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )
