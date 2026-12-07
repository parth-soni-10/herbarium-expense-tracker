package com.herbarium.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb

enum class BadgeVariant { Default, Secondary, Outline, Destructive, Success }

@Composable
fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    variant: BadgeVariant = BadgeVariant.Default,
    emoji: String? = null,
) {
    val background = when (variant) {
        BadgeVariant.Default -> herb.primary.copy(alpha = 0.14f)
        BadgeVariant.Secondary -> herb.secondary
        BadgeVariant.Outline -> Color.Transparent
        BadgeVariant.Destructive -> herb.destructive.copy(alpha = 0.14f)
        BadgeVariant.Success -> herb.success.copy(alpha = 0.16f)
    }
    val foreground = when (variant) {
        BadgeVariant.Default -> herb.primary
        BadgeVariant.Secondary -> herb.secondaryForeground
        BadgeVariant.Outline -> herb.foreground
        BadgeVariant.Destructive -> herb.destructive
        BadgeVariant.Success -> herb.success
    }
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(if (variant == BadgeVariant.Outline) Modifier.border(1.dp, herb.border, shape) else Modifier)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (emoji != null) {
            Text(text = emoji, style = MaterialTheme.typography.labelSmall)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            maxLines = 1,
        )
    }
}

/** Larger sticker chip used for category and filter selection. */
@Composable
fun StickerChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    accent: Color = herb.primary,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.16f) else herb.card)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else herb.border,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (emoji != null) Text(emoji, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) herb.foreground else herb.mutedForeground,
            maxLines = 1,
        )
    }
}
