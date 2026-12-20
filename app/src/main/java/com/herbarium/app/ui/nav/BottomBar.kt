package com.herbarium.app.ui.nav

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.common.FloatingBarBottomMargin
import com.herbarium.app.ui.common.FloatingBarHeight
import com.herbarium.app.ui.theme.herb

private data class NavItem(val route: String, val emoji: String, val label: String)

private val tabs = listOf(
    NavItem("home", "🏠", "Home"),
    NavItem("history", "📜", "Ledger"),
    NavItem("__add", "＋", "Add"),
    NavItem("rewards", "🎁", "Rewards"),
    NavItem("settings", "⚙️", "Settings"),
)

@Composable
fun HerbBottomBar(
    currentRoute: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = herb
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp)
            .padding(bottom = FloatingBarBottomMargin)
            .height(FloatingBarHeight)
            .shadow(14.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x22000000))
            .clip(shape)
            .background(colors.card)
            .border(1.dp, colors.border, shape)
            .padding(horizontal = 7.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val isAdd = tab.route == "__add"
            val selected = currentRoute == tab.route ||
                (tab.route == "home" && currentRoute == "home")
            if (isAdd) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(8.dp, CircleShape, ambientColor = colors.accent.copy(alpha = 0.5f))
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable(onClick = onAdd)
                            .semantics { contentDescription = "Add an expense" },
                        contentAlignment = Alignment.Center,
                    ) {
                        PlusGlyph(color = colors.accentForeground)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            if (selected) colors.primary.copy(alpha = if (colors.isDark) 0.20f else 0.12f)
                            else Color.Transparent,
                        )
                        .clickable { onSelect(tab.route) }
                        .semantics { contentDescription = tab.label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = tab.emoji,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.graphicsLayer { alpha = if (selected) 1f else 0.62f },
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.primary else colors.mutedForeground,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlusGlyph(color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val stroke = 2.2.dp.toPx()
        drawLine(color, Offset(size.width / 2f, size.height * 0.18f), Offset(size.width / 2f, size.height * 0.82f), stroke, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.18f, size.height / 2f), Offset(size.width * 0.82f, size.height / 2f), stroke, StrokeCap.Round)
    }
}
