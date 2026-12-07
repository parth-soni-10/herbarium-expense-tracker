package com.herbarium.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb
import kotlin.math.roundToInt

/**
 * Segmented tabs with a spring-driven pill. The animation is read inside the offset lambda,
 * so dragging the indicator never recomposes the tab labels.
 */
@Composable
fun Tabs(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val indicator = remember { Animatable(selectedIndex.toFloat()) }
    LaunchedEffect(selectedIndex) {
        indicator.animateTo(selectedIndex.toFloat(), spring(dampingRatio = 0.82f, stiffness = 420f))
    }
    val shape = RoundedCornerShape(13.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(shape)
            .background(herb.muted)
            .padding(4.dp),
    ) {
        val tabWidth = maxWidth / items.size
        Box(
            Modifier
                .fillMaxHeight()
                .width(tabWidth)
                .offset { IntOffset((tabWidth.toPx() * indicator.value).roundToInt(), 0) }
                .clip(RoundedCornerShape(10.dp))
                .background(herb.card)
                .border(1.dp, herb.border, RoundedCornerShape(10.dp)),
        )
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { index, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (index == selectedIndex) herb.foreground else herb.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A small sticky-note style tab strip for the rewards gallery. */
@Composable
fun ScrollableTabs(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp),
    ) {
        items.forEachIndexed { index, label ->
            item(key = label) {
                val selected = index == selectedIndex
                Box(
                    Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) herb.primary else herb.muted)
                        .clickable { onSelect(index) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) herb.primaryForeground else herb.mutedForeground,
                    )
                }
            }
        }
    }
}
