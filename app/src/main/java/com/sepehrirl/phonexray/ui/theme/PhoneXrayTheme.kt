package com.sepehrirl.phonexray.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.sepehrirl.phonexray.domain.AppThemeMode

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
        typography = MaterialTheme.typography,
        content = content
    )
}
