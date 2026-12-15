package com.herbarium.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.components.Chevron
import com.herbarium.app.ui.components.ChevronDirection
import com.herbarium.app.ui.components.RoundIconButton
import com.herbarium.app.ui.theme.herb

/** Palette lookup by category index, shared by charts, chips and galleries. */
@Composable
fun paletteColor(index: Int): Color {
    val palette = herb.stickerPalette
    return palette[index.mod(palette.size)]
}

@Composable
fun StatPill(emoji: String, text: String) {
    StatChip(emoji = emoji, text = text, tint = herb.primary)
}

/**
 * Pills that wrap onto a new line instead of squeezing on narrow screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatPillRow(
    pills: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        pills.forEach { (emoji, label) -> StatPill(emoji, label) }
    }
}

@Composable
fun StatChip(
    emoji: String,
    text: String,
    tint: Color = herb.primary,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(emoji, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PointsPill(points: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(herb.primary.copy(alpha = 0.13f))
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("🌿", style = MaterialTheme.typography.labelMedium)
        Text(
            text = "$points",
            style = MaterialTheme.typography.labelMedium,
            color = herb.primary,
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = herb.foreground,
            modifier = Modifier.weight(1f),
        )
        action?.invoke()
    }
}

@Composable
fun EmptyBlock(
    emoji: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.padding(top = 4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = herb.foreground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = herb.mutedForeground,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (action != null) {
            Spacer(Modifier.padding(top = 6.dp))
            action()
        }
    }
}

/**
 * True when [width] is too tight for a single row at the current font scale.
 * Bigger text needs more room, so the threshold grows with it.
 */
@Composable
fun isTightWidth(width: Dp, base: Dp = 330.dp): Boolean {
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 2f)
    return width < base * fontScale
}

/** Screen header with optional back button and trailing actions. */
@Composable
fun HerbTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    narrowBase: Dp = 330.dp,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        val narrow = isTightWidth(maxWidth, base = narrowBase)
        val back: @Composable () -> Unit = {
            if (onBack != null) {
                RoundIconButton(
                    onClick = onBack,
                    size = 38.dp,
                    background = herb.card,
                    contentDescription = "Back",
                ) {
                    Chevron(
                        direction = ChevronDirection.Left,
                        color = herb.foreground,
                        size = 14.dp,
                    )
                }
                Spacer(Modifier.width(10.dp))
            }
        }
        val heading: @Composable RowScope.() -> Unit = {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = herb.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = herb.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        val actionsBlock: (@Composable () -> Unit)? = actions?.let { block ->
            {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = block,
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                back()
                heading()
                if (!narrow && actionsBlock != null) actionsBlock()
            }
            if (narrow && actionsBlock != null) {
                // On a small phone the actions go under the title, so neither is squeezed.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actionsBlock()
                }
            }
        }
    }
}
