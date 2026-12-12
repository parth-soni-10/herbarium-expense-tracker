package com.herbarium.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb

enum class ButtonVariant { Default, Secondary, Outline, Ghost, Destructive }

enum class ButtonSize(val height: Dp, val horizontal: Dp) {
    Sm(34.dp, 12.dp),
    Md(42.dp, 16.dp),
    Lg(50.dp, 20.dp),
}

@Composable
fun HerbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Default,
    size: ButtonSize = ButtonSize.Md,
    enabled: Boolean = true,
    leadingEmoji: String? = null,
    content: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = herb
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.55f),
        label = "buttonPress",
    )
    val background = when (variant) {
        ButtonVariant.Default -> colors.primary
        ButtonVariant.Secondary -> colors.secondary
        ButtonVariant.Outline -> Color.Transparent
        ButtonVariant.Ghost -> Color.Transparent
        ButtonVariant.Destructive -> colors.destructive
    }
    val foreground = when (variant) {
        ButtonVariant.Default -> colors.primaryForeground
        ButtonVariant.Secondary -> colors.secondaryForeground
        ButtonVariant.Outline, ButtonVariant.Ghost -> colors.foreground
        ButtonVariant.Destructive -> colors.destructiveForeground
    }
    val border = when (variant) {
        ButtonVariant.Outline -> BorderStroke(1.dp, colors.border)
        else -> null
    }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            // A minimum, not a fixed height: a large font must not be cut off.
            .defaultMinSize(minHeight = size.height)
            .graphicsLayer {
                scaleX = if (enabled) scale else 1f
                scaleY = if (enabled) scale else 1f
            }
            .clip(shape)
            .background(if (enabled) background else background.copy(alpha = 0.45f), shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = 44.dp)
            .padding(horizontal = size.horizontal),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingEmoji != null) {
                Text(
                    text = leadingEmoji,
                    modifier = Modifier.padding(end = 6.dp),
                    style = TextStyle(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                )
            }
            Text(
                text = text,
                color = if (enabled) foreground else foreground.copy(alpha = 0.55f),
                style = when (size) {
                    ButtonSize.Sm -> MaterialTheme.typography.labelMedium
                    ButtonSize.Md -> MaterialTheme.typography.labelLarge
                    ButtonSize.Lg -> MaterialTheme.typography.titleSmall
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            content?.invoke(this)
        }
    }
}
