package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Lovable Humanist Serif Display matched with clean system body typefaces
val Typography = getTypographyForLanguage("en")

fun getTypographyForLanguage(lang: String): Typography {
    val isLatin = lang == "en" || lang.isEmpty()
    
    // Scale factor for font sizes in non-Latin scripts to avoid clipping, horizontal wrapping and overflow
    val sizeMultiplier = if (isLatin) 1.0f else 0.88f
    // Line height multiplier to prevent overlap/clipping of taller Indic and Urdu diacritics
    val lineHeightMultiplier = if (isLatin) 1.15f else 1.45f
    
    // Display fonts are Serif for English (lovelier serif display), but SansSerif / Default for others (renders better on system)
    val displayFontFamily = if (isLatin) FontFamily.Serif else FontFamily.Default
    val bodyFontFamily = FontFamily.Default

    val displayLargeSize = (40 * sizeMultiplier).sp
    val displayMediumSize = (32 * sizeMultiplier).sp
    val headlineLargeSize = (24 * sizeMultiplier).sp
    val headlineMediumSize = (20 * sizeMultiplier).sp
    val titleLargeSize = (18 * sizeMultiplier).sp
    val titleMediumSize = (15 * sizeMultiplier).sp
    val bodyLargeSize = (16 * sizeMultiplier).sp
    val bodyMediumSize = (14 * sizeMultiplier).sp
    val labelMediumSize = (13 * sizeMultiplier).sp
    val labelSmallSize = (11 * sizeMultiplier).sp

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = displayLargeSize,
            lineHeight = (displayLargeSize.value * lineHeightMultiplier).sp,
            letterSpacing = if (isLatin) (-1.5).sp else 0.sp
        ),
        displayMedium = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = displayMediumSize,
            lineHeight = (displayMediumSize.value * lineHeightMultiplier).sp,
            letterSpacing = if (isLatin) (-1.2).sp else 0.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = headlineLargeSize,
            lineHeight = (headlineLargeSize.value * lineHeightMultiplier).sp,
            letterSpacing = if (isLatin) (-0.9).sp else 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = headlineMediumSize,
            lineHeight = (headlineMediumSize.value * lineHeightMultiplier).sp,
            letterSpacing = if (isLatin) (-0.5).sp else 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = titleLargeSize,
            lineHeight = (titleLargeSize.value * lineHeightMultiplier).sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = titleMediumSize,
            lineHeight = (titleMediumSize.value * lineHeightMultiplier).sp,
            letterSpacing = 0.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = bodyLargeSize,
            lineHeight = (bodyLargeSize.value * lineHeightMultiplier).sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = bodyMediumSize,
            lineHeight = (bodyMediumSize.value * lineHeightMultiplier).sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = labelMediumSize,
            lineHeight = (labelMediumSize.value * lineHeightMultiplier).sp,
            letterSpacing = if (isLatin) 0.5.sp else 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = labelSmallSize,
            lineHeight = (labelSmallSize.value * lineHeightMultiplier).sp,
            letterSpacing = if (isLatin) 0.5.sp else 0.sp
        )
    )
}

