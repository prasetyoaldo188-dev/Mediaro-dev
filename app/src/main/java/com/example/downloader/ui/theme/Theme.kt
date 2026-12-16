package com.example.downloader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF00695C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF80CBC4),
    onPrimaryContainer = Color(0xFF00251A),
    secondary = Color(0xFFFF8F00),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFFFFE0B2),
    onSecondaryContainer = Color(0xFF2B1700),
    surface = Color(0xFFFAF8F5),
    onSurface = Color(0xFF1C1B1A),
    surfaceVariant = Color(0xFFEFECE6),
    onSurfaceVariant = Color(0xFF49454F),
    background = Color(0xFFFAF8F5),
    onBackground = Color(0xFF1C1B1A),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD4),
    onErrorContainer = Color(0xFF3B0907)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DB6AC),
    onPrimary = Color(0xFF00332C),
    primaryContainer = Color(0xFF00504A),
    onPrimaryContainer = Color(0xFF80CBC4),
    secondary = Color(0xFFFFB300),
    onSecondary = Color(0xFF2B1700),
    secondaryContainer = Color(0xFF5C3F00),
    onSecondaryContainer = Color(0xFFFFE0B2),
    surface = Color(0xFF1A1A17),
    onSurface = Color(0xFFE6E2DC),
    surfaceVariant = Color(0xFF262623),
    onSurfaceVariant = Color(0xFFCAC5BD),
    background = Color(0xFF121210),
    onBackground = Color(0xFFE6E2DC),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD4)
)

@Composable
fun UniversalDownloaderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
