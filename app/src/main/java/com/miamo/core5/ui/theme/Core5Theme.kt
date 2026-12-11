package com.miamo.core5.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Core5LightColorScheme = lightColorScheme(
    primary = Color(0xFFFF6B35),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBD0),
    onPrimaryContainer = Color(0xFF3A0B00),
    secondary = Color(0xFF4CAF50),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC8E6C9),
    onSecondaryContainer = Color(0xFF0A2E0D),
    tertiary = Color(0xFF2196F3),
    onTertiary = Color.White,
    background = Color(0xFFF8F9FA),
    onBackground = Color(0xFF202124),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF202124),
    surfaceVariant = Color(0xFFF1F3F4),
    onSurfaceVariant = Color(0xFF5F6368),
    error = Color(0xFFF44336),
    onError = Color.White
)

private val Core5DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF8A65),
    onPrimary = Color(0xFF2B0A00),
    primaryContainer = Color(0xFF8C2F0F),
    onPrimaryContainer = Color(0xFFFFDBD0),
    secondary = Color(0xFF81C784),
    onSecondary = Color(0xFF003307),
    secondaryContainer = Color(0xFF1B5E20),
    onSecondaryContainer = Color(0xFFC8E6C9),
    tertiary = Color(0xFF64B5F6),
    onTertiary = Color(0xFF002C4E),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF1F3F4),
    surface = Color(0xFF1E1E24),
    onSurface = Color(0xFFF1F3F4),
    surfaceVariant = Color(0xFF2A2A32),
    onSurfaceVariant = Color(0xFFBDC1C6),
    error = Color(0xFFEF9A9A),
    onError = Color(0xFF5F0A0A)
)

@Composable
fun Core5Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) Core5DarkColorScheme else Core5LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
