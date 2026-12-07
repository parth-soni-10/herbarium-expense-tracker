package com.herbarium.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb
import kotlinx.coroutines.delay

@Immutable
data class ToastMessage(val id: Long, val text: String, val emoji: String)

/** Sonner-style toast queue. UI-only state; keep it remembered at the app root. */
class ToasterState {
    internal val items = mutableStateListOf<ToastMessage>()
    private var nextId = 1L

    fun show(text: String, emoji: String = "🌿") {
        items.add(0, ToastMessage(nextId++, text, emoji))
        while (items.size > 3) items.removeAt(items.lastIndex)
    }

    fun dismiss(id: Long) {
        items.removeAll { it.id == id }
    }
}

val LocalToaster = staticCompositionLocalOf<ToasterState> {
    error("Provide a ToasterState at the root of the composition")
}

@Composable
fun ToastHost(state: ToasterState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.items.forEach { message ->
            key(message.id) {
                var visible by remember { mutableStateOf(true) }
                LaunchedEffect(message.id) {
                    delay(2800)
                    visible = false
                    delay(240)
                    state.dismiss(message.id)
                }
                AnimatedVisibility(
                    visible = visible,
                    enter = slideInVertically(spring(dampingRatio = 0.75f, stiffness = 420f)) { height -> height / 2 } + fadeIn(),
                    exit = slideOutVertically { height -> height / 2 } + fadeOut(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x33000000))
                            .clip(RoundedCornerShape(16.dp))
                            .background(herb.foreground)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(herb.card.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(message.emoji, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = herb.background,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
