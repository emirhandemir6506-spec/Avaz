package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = CyberEmerald,
    onPrimary = CyberSlateBg,
    secondary = CyberEmeraldGlow,
    onSecondary = CyberSlateBg,
    background = CyberSlateBg,
    onBackground = CyberTextPrimary,
    surface = CyberSlateCard,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberSlateCard,
    onSurfaceVariant = CyberTextSecondary
)

private val LightColorScheme = darkColorScheme( // Enforce cohesive dark mode by keeping developer dark slate theme for light mode too
    primary = CyberEmerald,
    onPrimary = CyberSlateBg,
    secondary = CyberEmeraldGlow,
    onSecondary = CyberSlateBg,
    background = CyberSlateBg,
    onBackground = CyberTextPrimary,
    surface = CyberSlateCard,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberSlateCard,
    onSurfaceVariant = CyberTextSecondary
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force modern developer dark workspace style as default
    dynamicColor: Boolean = false, // Disable dynamic material-you colors to preserve custom cyber green branding
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
