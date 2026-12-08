package com.herbarium.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb

/** 1dp hairline used between list rows and inside cards. */
@Composable
fun Separator(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(herb.border.copy(alpha = 0.7f)),
    )
}

@Composable
fun Avatar(
    emoji: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    background: Color = herb.secondary,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, herb.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.titleMedium)
    }
}

/** Circular header action button with an emoji or a single glyph. */
@Composable
fun RoundIconButton(
    glyph: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    background: Color = herb.card,
    contentColor: Color = herb.foreground,
    contentDescription: String? = null,
) {
    val desc = contentDescription
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, herb.border, CircleShape)
            .clickable(onClick = onClick)
            .semantics { if (desc != null) this.contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
        )
    }
}

/** Same chrome, caller-drawn content (chevrons, sparkles, custom glyphs). */
@Composable
fun RoundIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    background: Color = herb.card,
    contentDescription: String? = null,
    content: @Composable () -> Unit,
) {
    val desc = contentDescription
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, herb.border, CircleShape)
            .clickable(onClick = onClick)
            .semantics { if (desc != null) this.contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Shimmering placeholder. The gradient offset is animated in the draw phase,
 * so it stays smooth without recomposing its parents.
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val colors = herb
    val shift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
        ),
        label = "shimmer",
    )
    Box(
        modifier
            .clip(shape)
            .background(colors.muted)
            .drawBehind {
                val w = size.width
                val x = -w + shift.value * w * 2.2f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, colors.card.copy(alpha = 0.65f), Color.Transparent),
                        start = Offset(x, 0f),
                        end = Offset(x + w * 0.6f, size.height),
                    ),
                )
            },
    )
}

enum class ChevronDirection { Down, Left, Right }

/** Hand-drawn chevron so glyphs never depend on font coverage. */
@Composable
fun Chevron(
    direction: ChevronDirection,
    modifier: Modifier = Modifier,
    color: Color = herb.foreground,
    size: Dp = 16.dp,
    strokeWidth: Dp = 2.dp,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = strokeWidth.toPx()
        val midY = h * 0.52f
        when (direction) {
            ChevronDirection.Down -> {
                drawLine(color, Offset(w * 0.22f, h * 0.36f), Offset(w * 0.5f, h * 0.64f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.64f), Offset(w * 0.78f, h * 0.36f), sw, StrokeCap.Round)
            }
            ChevronDirection.Left -> {
                drawLine(color, Offset(w * 0.62f, h * 0.2f), Offset(w * 0.36f, midY), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.36f, midY), Offset(w * 0.62f, h * 0.8f), sw, StrokeCap.Round)
            }
            ChevronDirection.Right -> {
                drawLine(color, Offset(w * 0.38f, h * 0.2f), Offset(w * 0.64f, midY), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.64f, midY), Offset(w * 0.38f, h * 0.8f), sw, StrokeCap.Round)
            }
        }
    }
}
