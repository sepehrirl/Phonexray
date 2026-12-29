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
        bodyLarge = base.bodyLarge.copy(fontFamily = EstedadFontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = EstedadFontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = EstedadFontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = EstedadFontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = EstedadFontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = EstedadFontFamily)
    )
}

private val XrayDarkColors = darkColorScheme(
    primary = Color(0xFF9BEA70),
    onPrimary = Color(0xFF10200B),
    primaryContainer = Color(0xFF203A19),
    onPrimaryContainer = Color(0xFFD8F8C8),
    secondary = Color(0xFFB7CDB0),
    onSecondary = Color(0xFF233322),
    secondaryContainer = Color(0xFF344A37),
    onSecondaryContainer = Color(0xFFE1EDE0),
    tertiary = Color(0xFFE7C47A),
    onTertiary = Color(0xFF392B08),
    tertiaryContainer = Color(0xFF514017),
    onTertiaryContainer = Color(0xFFF6E2B1),
    background = Color(0xFF070A08),
    onBackground = Color(0xFFEAF2EB),
    surface = Color(0xFF101511),
    onSurface = Color(0xFFEAF2EB),
    surfaceVariant = Color(0xFF1A231C),
    onSurfaceVariant = Color(0xFFACB9AE),
    outline = Color(0xFF9AA99C),
    outlineVariant = Color(0xFF303B32),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF4F0000),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceTint = Color(0xFF9BEA70),
    inverseSurface = Color(0xFFEAF2EB),
    inverseOnSurface = Color(0xFF172016),
    inversePrimary = Color(0xFF416D2E),
    scrim = Color.Black
)

private val XrayLightColors = lightColorScheme(
    primary = Color(0xFF286B1D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F3CC),
    onPrimaryContainer = Color(0xFF102A0C),
    secondary = Color(0xFF4E6947),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7E8D0),
    onSecondaryContainer = Color(0xFF132A10),
    tertiary = Color(0xFF805500),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF4E0B4),
    onTertiaryContainer = Color(0xFF281900),
    background = Color(0xFFF3F6F1),
    onBackground = Color(0xFF172016),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF172016),
    surfaceVariant = Color(0xFFE7EDE4),
    onSurfaceVariant = Color(0xFF465346),
    outline = Color(0xFF687568),
    outlineVariant = Color(0xFFD0D9CD),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceTint = Color(0xFF286B1D),
    inverseSurface = Color(0xFF2D322B),
    inverseOnSurface = Color(0xFFF0F1EA),
    inversePrimary = Color(0xFFA4D396),
    scrim = Color.Black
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
