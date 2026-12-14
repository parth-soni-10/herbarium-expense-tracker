package com.herbarium.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herbarium.app.di.AppContainer
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.theme.herb
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The undo journal's UI. The row is driven by Room's latest action, so it
 * survives process death; the button restores the previous snapshot.
 */
@Composable
fun UndoHost(container: AppContainer, modifier: Modifier = Modifier) {
    val action by container.undoRepository.latest.collectAsStateWithLifecycle(initialValue = null)
    var dismissedId by remember { mutableLongStateOf(-1L) }
    var visibleId by remember { mutableLongStateOf(-1L) }
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val current = action

    LaunchedEffect(current?.id) {
        val id = current?.id ?: return@LaunchedEffect
        if (id == dismissedId) return@LaunchedEffect
        visibleId = id
        delay(6500)
        if (visibleId == id) {
            dismissedId = id
            visibleId = -1L
        }
    }

    if (current != null && current.id == visibleId) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(herb.foreground)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = current.label,
                style = MaterialTheme.typography.bodySmall,
                color = herb.background,
                modifier = Modifier.weight(1f),
            )
            HerbButton(
                text = "Undo",
                onClick = {
                    scope.launch {
                        try {
                            val label = container.undoRepository.undo()
                            dismissedId = current.id
                            visibleId = -1L
                            if (label != null) toaster.show("Undone: $label", "↩️")
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (failed: Exception) {
                            // The row is still in the journal, so a second tap can retry.
                            toaster.show("The undo did not work. It is still in the journal.", "🍵")
                        }
                    }
                },
                size = ButtonSize.Sm,
                variant = ButtonVariant.Ghost,
            )
        }
    }
}
