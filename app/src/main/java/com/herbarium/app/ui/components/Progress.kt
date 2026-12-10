package com.herbarium.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb

/**
 * Determinate progress bar. The animated fraction is read in the draw phase only,
 * so a filling jar costs zero recompositions per frame.
 */
@Composable
fun Progress(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    color: Color = herb.primary,
    track: Color = herb.muted,
    animate: Boolean = true,
) {
    val target = fraction.coerceIn(0f, 1f)
    val progress = remember { Animatable(if (animate) 0f else target) }
    LaunchedEffect(target, animate) {
        if (animate) {
            progress.animateTo(target, spring(dampingRatio = 0.86f, stiffness = 260f))
        } else {
            progress.snapTo(target)
        }
    }
    androidx.compose.foundation.layout.Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val radius = CornerRadius(size.height / 2f)
                drawRoundRect(track, size = size, cornerRadius = radius)
                val width = size.width * progress.value
                if (width > 0f) {
                    drawRoundRect(color, size = Size(width, size.height), cornerRadius = radius)
                }
            },
    )
}
