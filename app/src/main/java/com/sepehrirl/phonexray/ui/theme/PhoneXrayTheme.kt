package com.sepehrirl.phonexray.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sepehrirl.phonexray.R
import com.sepehrirl.phonexray.domain.AppThemeMode

/**
 * Estedad variable font, bundled locally so Persian typography works offline.
 * Repeated weight entries let Compose select the matching variable-font weight.
 */
private val EstedadFontFamily = FontFamily(
    Font(R.font.estedad_variable, weight = FontWeight.Thin),
    Font(R.font.estedad_variable, weight = FontWeight.ExtraLight),
    Font(R.font.estedad_variable, weight = FontWeight.Light),
    Font(R.font.estedad_variable, weight = FontWeight.Normal),
    Font(R.font.estedad_variable, weight = FontWeight.Medium),
    Font(R.font.estedad_variable, weight = FontWeight.SemiBold),
    Font(R.font.estedad_variable, weight = FontWeight.Bold),
    Font(R.font.estedad_variable, weight = FontWeight.ExtraBold),
    Font(R.font.estedad_variable, weight = FontWeight.Black)
)

private val XrayTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = EstedadFontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = EstedadFontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = EstedadFontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = EstedadFontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = EstedadFontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = EstedadFontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = EstedadFontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = EstedadFontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = EstedadFontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = EstedadFontFamily, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = EstedadFontFamily, fontSize = 16.sp, lineHeight = 23.sp),
        bodySmall = base.bodySmall.copy(fontFamily = EstedadFontFamily, fontSize = 14.sp, lineHeight = 21.sp),
        labelLarge = base.labelLarge.copy(fontFamily = EstedadFontFamily, fontSize = 15.sp, lineHeight = 21.sp),
        labelMedium = base.labelMedium.copy(fontFamily = EstedadFontFamily, fontSize = 14.sp, lineHeight = 20.sp),
        labelSmall = base.labelSmall.copy(fontFamily = EstedadFontFamily, fontSize = 14.sp, lineHeight = 20.sp)
    )
}

private val XrayDarkColors = darkColorScheme(
    primary = Color(0xFF9BEA70),
    onPrimary = Color(0xFF10200B),
    primaryContainer = Color(0xFF203A19),
    onPrimaryContainer = Color(0xFFD8F8C8),
    secondary = Color(0xFFB7CDB0),
    onSecondary = Color(0xFF233322),
    tertiary = Color(0xFFE7C47A),
    onTertiary = Color(0xFF392B08),
    background = Color(0xFF070A08),
    surface = Color(0xFF101511),
    surfaceVariant = Color(0xFF1A231C),
    onBackground = Color(0xFFEAF2EB),
    onSurface = Color(0xFFEAF2EB),
    onSurfaceVariant = Color(0xFFACB9AE),
    outline = Color(0xFF78877B),
    outlineVariant = Color(0xFF303B32),
    error = Color(0xFFFF8A80)
)

private val XrayLightColors = lightColorScheme(
    primary = Color(0xFF286B1D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F3CC),
    onPrimaryContainer = Color(0xFF102A0C),
    secondary = Color(0xFF4E6947),
    tertiary = Color(0xFF805500),
    background = Color(0xFFF3F6F1),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE7EDE4),
    onBackground = Color(0xFF172016),
    onSurface = Color(0xFF172016),
    onSurfaceVariant = Color(0xFF465346),
    outline = Color(0xFF687568),
    outlineVariant = Color(0xFFD0D9CD),
    error = Color(0xFFBA1A1A)
)

@Composable
fun PhoneXrayTheme(themeMode: AppThemeMode = AppThemeMode.DARK, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) XrayDarkColors else XrayLightColors,
        typography = XrayTypography,
        content = content
    )
}
