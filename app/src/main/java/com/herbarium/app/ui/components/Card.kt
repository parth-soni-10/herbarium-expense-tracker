package com.herbarium.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb

/**
 * shadcn "Card": 1dp border, generous radius, soft low-elevation shadow.
 * Stateless and cheap; callers pass their own content.
 */
@Composable
fun HerbCard(
    modifier: Modifier = Modifier,
    color: Color = herb.card,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    elevation: Dp = 2.dp,
    border: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .shadow(elevation, shape, clip = false, ambientColor = Color(0x22000000), spotColor = Color(0x18000000))
            .clip(shape)
            .background(color)
            .then(
                if (border) Modifier.border(1.dp, herb.border.copy(alpha = if (herb.isDark) 0.7f else 1f), shape)
                else Modifier,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .fillMaxWidth()
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun HerbCardDivider(modifier: Modifier = Modifier) {
    Separator(modifier = modifier.padding(vertical = 12.dp))
}
