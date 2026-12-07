package com.herbarium.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb
import kotlin.math.roundToInt

@Composable
fun HerbSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val progress = remember { Animatable(if (checked) 1f else 0f) }
    val colors = herb
    LaunchedEffect(checked) {
        progress.animateTo(if (checked) 1f else 0f, spring(dampingRatio = 0.72f, stiffness = 520f))
    }
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(shape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .drawBehind {
                drawRoundRect(color = lerp(colors.muted, colors.primary, progress.value))
                drawRoundRect(
                    color = colors.border.copy(alpha = 0.9f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            },
    ) {
        Box(
            Modifier
                .padding(3.dp)
                .size(20.dp)
                .offset { IntOffset((progress.value * 20.dp.toPx()).roundToInt(), 0) }
                .clip(CircleShape)
                .background(herb.card)
                .border(1.dp, herb.border.copy(alpha = 0.5f), CircleShape),
        )
    }
}

@Composable
fun HerbCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val progress = remember { Animatable(if (checked) 1f else 0f) }
    val colors = herb
    LaunchedEffect(checked) {
        progress.animateTo(if (checked) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 600f))
    }
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(shape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .drawBehind {
                val p = progress.value
                drawRoundRect(color = lerp(colors.input, colors.primary, p))
                drawRoundRect(
                    color = lerp(colors.border, colors.primary, p),
                    style = Stroke(width = 1.5.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
                )
                if (p <= 0f) return@drawBehind
                val w = size.width
                val h = size.height
                val a = Offset(w * 0.24f, h * 0.52f)
                val b = Offset(w * 0.43f, h * 0.72f)
                val c = Offset(w * 0.78f, h * 0.30f)
                val color = Color.White
                val stroke = 2.4.dp.toPx()
                if (p < 0.5f) {
                    drawLine(color, a, Offset(a.x + (b.x - a.x) * p * 2f, a.y + (b.y - a.y) * p * 2f), stroke, StrokeCap.Round)
                } else {
                    drawLine(color, a, b, stroke, StrokeCap.Round)
                    val t = (p - 0.5f) * 2f
                    drawLine(color, b, Offset(b.x + (c.x - b.x) * t, b.y + (c.y - b.y) * t), stroke, StrokeCap.Round)
                }
            },
    )
}
