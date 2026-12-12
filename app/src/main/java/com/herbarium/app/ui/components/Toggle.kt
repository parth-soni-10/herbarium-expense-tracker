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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
                // A switch that cannot move must not look active.
                val track = if (enabled) lerp(colors.muted, colors.primary, progress.value) else colors.muted.copy(alpha = 0.45f)
                drawRoundRect(color = track)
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
