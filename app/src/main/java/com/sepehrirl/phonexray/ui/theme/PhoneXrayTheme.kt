package com.sepehrirl.phonexray.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.sepehrirl.phonexray.domain.AppThemeMode

private val XrayDarkColors = darkColorScheme(
    primary = Color(0xFF8BEA67), onPrimary = Color(0xFF10200B),
    secondary = Color(0xFFB6F59D), tertiary = Color(0xFFE3BC70), background = Color(0xFF080B09),
    surface = Color(0xFF111713), surfaceVariant = Color(0xFF1B241E),
    onBackground = Color(0xFFEAF2EB), onSurface = Color(0xFFEAF2EB),
    onSurfaceVariant = Color(0xFFA8B5AA)
)
private val XrayLightColors = lightColorScheme(
    primary = Color(0xFF286B1D), onPrimary = Color.White,
    secondary = Color(0xFF477B37), tertiary = Color(0xFF805500), background = Color(0xFFF4F7F2),
    surface = Color.White, surfaceVariant = Color(0xFFE6EDE3),
    onBackground = Color(0xFF172016), onSurface = Color(0xFF172016),
    onSurfaceVariant = Color(0xFF465346)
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
