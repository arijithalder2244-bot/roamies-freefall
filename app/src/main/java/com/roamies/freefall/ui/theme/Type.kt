package com.roamies.freefall.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography tokens designed for Doto (display), Martian Mono (monospace),
 * and Readex Pro (body).
 *
 * Font binaries (.ttf) are NOT bundled in Stage 1 because binary font assets
 * must be placed in res/font/ manually (SIL OFL 1.1). System Monospace and
 * SansSerif are used as safe compile-time defaults so the project builds cleanly
 * immediately. Once doto.ttf, martian_mono.ttf, and readex_pro.ttf are added
 * to app/src/main/res/font/, swap the FontFamily definitions below.
 */
val DisplayFontFamily: FontFamily = FontFamily.Monospace
val MonoFontFamily: FontFamily = FontFamily.Monospace
val BodyFontFamily: FontFamily = FontFamily.SansSerif

val RoamiesTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 1.2.sp,
        color = RoamiesColors.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.6.sp,
        color = RoamiesColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp,
        color = RoamiesColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = RoamiesColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = RoamiesColors.TextMuted
    ),
    labelLarge = TextStyle(
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp,
        color = RoamiesColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp,
        color = RoamiesColors.TextMuted
    )
)
