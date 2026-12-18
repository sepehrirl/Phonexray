package com.sepehrirl.phonexray.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Semantic colors and layout values shared by PhoneXray diagnostic surfaces.
 * Status must always be paired with a readable label, never color alone.
 */
object PhoneXrayTokens {
    val Accent = Color(0xFF8BEA67)
    val AccentSoft = Color(0xFFB6F59D)
    val CanvasDark = Color(0xFF080B09)
    val SurfaceDark = Color(0xFF111713)
    val SurfaceRaisedDark = Color(0xFF1B241E)
    val TextPrimaryDark = Color(0xFFEAF2EB)
    val TextSecondaryDark = Color(0xFFA8B5AA)
    val TextMutedDark = Color(0xFF738177)
    val StatusAvailable = Color(0xFF8BEA67)
    val StatusUnavailable = Color(0xFFE3BC70)
    val StatusError = Color(0xFFFF8A80)

    val ScreenHorizontalPadding = 18.dp
    val ScreenVerticalPadding = 18.dp
    val SectionSpacing = 12.dp
    val CardPadding = 16.dp
    val CardCornerRadius = 18.dp
}
