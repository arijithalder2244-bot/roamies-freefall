package com.roamies.freefall.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.roamies.freefall.ui.theme.RoamiesColors

/**
 * Pixel-inspired stepped-corner container echoing Roamies' `.px` CSS frame.
 */
@Composable
fun PixelFrame(
    modifier: Modifier = Modifier,
    containerColor: Color = RoamiesColors.Panel,
    borderColor: Color = RoamiesColors.Border,
    borderWidth: Dp = 1.5.dp,
    cornerCut: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = CutCornerShape(cornerCut)
    val baseModifier = modifier
        .clip(shape)
        .background(containerColor, shape)
        .border(borderWidth, borderColor, shape)
        .then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )

    Box(modifier = baseModifier, content = content)
}

/**
 * Small square LED indicator inspired by Roamies' `.led` status light.
 */
@Composable
fun LedIndicator(
    isOn: Boolean,
    isBusy: Boolean = false,
    modifier: Modifier = Modifier,
    activeColor: Color = RoamiesColors.Mint,
    size: Dp = 8.dp
) {
    val pulseAlpha = if (isBusy) {
        val transition = rememberInfiniteTransition(label = "ledPulse")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ledAlpha"
        )
        alpha
    } else {
        1f
    }

    val color = if (isOn || isBusy) activeColor else RoamiesColors.LedOff
    Box(
        modifier = modifier
            .size(size)
            .alpha(pulseAlpha)
            .background(color)
    )
}
