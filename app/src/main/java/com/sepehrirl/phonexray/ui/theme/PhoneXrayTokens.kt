package com.sepehrirl.phonexray.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Semantic design tokens shared by PhoneXray screens.
 * Diagnostic states must always have a readable label; never communicate status by color alone.
 */
object PhoneXrayTokens {
    val Accent = Color(0xFF9BEA70)
    val AccentSoft = Color(0xFFD8F8C8)
    val CanvasDark = Color(0xFF070A08)
    val SurfaceDark = Color(0xFF101511)
    val SurfaceRaisedDark = Color(0xFF1A231C)
    val TextPrimaryDark = Color(0xFFEAF2EB)
    val TextSecondaryDark = Color(0xFFACB9AE)
    val TextMutedDark = Color(0xFF78877B)
    val StatusAvailable = Color(0xFF9BEA70)
    val StatusUnavailable = Color(0xFFE7C47A)
    val StatusError = Color(0xFFFF8A80)

    val ScreenHorizontalPadding = 16.dp
    val ScreenVerticalPadding = 16.dp
    val SectionSpacing = 16.dp
    val CardPadding = 16.dp
    val CardCornerRadius = 20.dp
    val HeroCornerRadius = 28.dp
    val CompactCornerRadius = 14.dp
    val MinimumTouchTarget = 48.dp
}
