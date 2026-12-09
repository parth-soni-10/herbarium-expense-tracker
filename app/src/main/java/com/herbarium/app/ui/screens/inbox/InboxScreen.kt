package com.herbarium.app.ui.screens.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.ui.common.EmptyBlock
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.InboxViewModel
import com.herbarium.app.ui.vm.inboxViewModelFactory
import com.herbarium.app.util.Dates

@Composable
fun InboxScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: InboxViewModel = viewModel(factory = inboxViewModelFactory(container))
    val items by vm.items.collectAsStateWithLifecycle()
    val unread by vm.unread.collectAsStateWithLifecycle()
    val colors = herb
    val toaster = LocalToaster.current
    var confirmClear by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(colors.background)) {
        HerbTopBar(
            title = "Lantern notes",
            subtitle = if (unread > 0) "$unread unread" else "All read",
            onBack = onBack,
            actions = {
                if (unread > 0) {
                    HerbButton(
                        text = "Mark all",
                        onClick = vm::markAllRead,
                        size = ButtonSize.Sm,
                        variant = ButtonVariant.Ghost,
                    )
                }
            },
        )
        if (items.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Swipe a note to remove it",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                HerbButton(
                    text = "Clear all",
                    onClick = { confirmClear = true },
                    size = ButtonSize.Sm,
                    variant = ButtonVariant.Ghost,
                    leadingEmoji = "🧹",
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (items.isEmpty()) {
                item {
                    EmptyBlock(
                        emoji = "🏮",
                        title = "No notes yet",
                        body = "Mascot praise, bill nudges and unlocks will gather here.",
                    )
                }
            }
            items(items, key = { it.id }) { notice ->
                val isUnread = notice.readAt == 0L
                SwipeToRemoveNote(
                    onRemove = { vm.remove(notice.id) },
                    modifier = Modifier.animateItem(),
                ) {
                    HerbCard(
                        modifier = Modifier.clickable { vm.markRead(notice.id) },
                        color = if (isUnread) colors.secondary else colors.card,
                        contentPadding = 14.dp,
                    ) {
                        Row(
                            modifier = Modifier.semantics {
                                customActions = listOf(
                                    CustomAccessibilityAction("Remove note") {
                                        vm.remove(notice.id)
                                        true
                                    },
                                )
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) { Text(if (isUnread) "🔔" else "🌿", style = MaterialTheme.typography.bodyMedium) }
                            Spacer(Modifier.size(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(notice.title, style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                                Text(notice.body, style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                                Text(
                                    Dates.format(Dates.epochDayOf(notice.createdAt), "d MMM") +
                                        " · " + Dates.formatTime(notice.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.mutedForeground,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        HerbDialog(
            title = "Clear all lantern notes?",
            onDismiss = { confirmClear = false },
            confirmText = "Clear all",
            confirmVariant = ButtonVariant.Destructive,
            onConfirm = {
                confirmClear = false
                vm.clear()
                toaster.show("All lantern notes cleared.", "🏮")
            },
        ) {
            Text(
                text = "Every note will go, read or not. This cannot be undone.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }
}

/**
 * Swipe a note sideways to remove it. The red tray waits behind the card and the
 * whole row still supports a single tap, so reading stays a one-finger job.
 */
@Composable
private fun SwipeToRemoveNote(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = herb
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) {
                onRemove()
                true
            } else {
                false
            }
        },
        positionalThreshold = { distance -> distance * 0.35f },
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val fromStart = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.destructive)
                    .clearAndSetSemantics { },
                contentAlignment = if (fromStart) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("🗑", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Remove",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.destructiveForeground,
                    )
                }
            }
        },
    ) {
        content()
    }
}
