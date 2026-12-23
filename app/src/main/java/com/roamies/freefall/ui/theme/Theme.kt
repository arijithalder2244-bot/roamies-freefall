package com.roamies.freefall.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RoamiesDarkColorScheme = darkColorScheme(
    primary = RoamiesColors.Mint,
    onPrimary = RoamiesColors.OnMint,
    primaryContainer = RoamiesColors.Secondary,
    onPrimaryContainer = RoamiesColors.MintHigh,
    secondary = RoamiesColors.Secondary,
    onSecondary = RoamiesColors.TextPrimary,
    secondaryContainer = RoamiesColors.PanelElevated,
    onSecondaryContainer = RoamiesColors.TextSecondary,
    background = RoamiesColors.Background,
    onBackground = RoamiesColors.TextPrimary,
    surface = RoamiesColors.Panel,
    onSurface = RoamiesColors.TextPrimary,
    surfaceVariant = RoamiesColors.PanelElevated,
    onSurfaceVariant = RoamiesColors.TextSecondary,
    outline = RoamiesColors.Border,
    outlineVariant = RoamiesColors.BorderActive,
    error = RoamiesColors.Danger,
    onError = RoamiesColors.Background,
    errorContainer = RoamiesColors.DangerContainer,
    onErrorContainer = RoamiesColors.Danger
)

@Composable
fun RoamiesFreefallTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoamiesDarkColorScheme,
        typography = RoamiesTypography,
        content = content
    )
}
