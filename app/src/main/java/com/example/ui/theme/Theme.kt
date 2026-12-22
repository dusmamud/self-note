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

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightSurface, // Off-white text on dark buttons
    primaryContainer = LightAccentContainer,
    onPrimaryContainer = LightText,
    secondary = LightSelfBubble,
    onSecondary = LightText,
    secondaryContainer = LightOppositeBubble,
    onSecondaryContainer = LightText,
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurface2,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = LightError,
    onError = LightSurface,
    tertiary = LightPin
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkBg, // Dark background on light-parchment text
    primaryContainer = DarkAccentContainer,
    onPrimaryContainer = DarkText,
    secondary = DarkSelfBubble,
    onSecondary = DarkText,
    secondaryContainer = DarkOppositeBubble,
    onSecondaryContainer = DarkText,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurface2,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = DarkError,
    onError = DarkBg,
    tertiary = DarkPin
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Give manual control / fallback preference first
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Adapt typography dynamically to the active app language to adjust sizing and line heights for Indic/Urdu/Japanese scripts
    val configuration = context.resources.configuration
    val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        if (!configuration.locales.isEmpty) configuration.locales[0] else null
    } else {
        @Suppress("DEPRECATION")
        configuration.locale
    }
    val lang = locale?.language ?: "en"
    val adaptiveTypography = getTypographyForLanguage(lang)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = adaptiveTypography,
        content = content
    )
}
