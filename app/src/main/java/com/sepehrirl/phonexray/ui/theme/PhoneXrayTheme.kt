package com.sepehrirl.phonexray.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val XrayColors = darkColorScheme(
    primary = Color(0xFF8BEA67),
    onPrimary = Color(0xFF10200B),
    secondary = Color(0xFFB6F59D),
    background = Color(0xFF080B09),
    surface = Color(0xFF111713),
    surfaceVariant = Color(0xFF1B241E),
    onBackground = Color(0xFFEAF2EB),
    onSurface = Color(0xFFEAF2EB),
    onSurfaceVariant = Color(0xFFA8B5AA)
)

@Composable
fun PhoneXrayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = XrayColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
