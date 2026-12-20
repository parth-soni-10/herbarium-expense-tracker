package com.herbarium.app.ui.screens.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.ExpenseUi
import com.herbarium.app.ui.common.EmptyBlock
import com.herbarium.app.ui.common.floatingBarContentPadding
import com.herbarium.app.ui.common.isTightWidth
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.common.paletteColor
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.Input
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Select
import com.herbarium.app.ui.components.Separator
import com.herbarium.app.ui.components.StickerChip
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.ExpenseDayGroup
import com.herbarium.app.ui.vm.HistoryViewModel
import com.herbarium.app.ui.vm.MonthOption
import com.herbarium.app.ui.vm.historyViewModelFactory
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

@Composable
fun HistoryScreen(
    container: AppContainer,
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    val vm: HistoryViewModel = viewModel(factory = historyViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current
    val colors = herb
    var pendingDelete by remember { mutableStateOf<ExpenseUi?>(null) }
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(Unit) {
        vm.events.collect { event -> toaster.show(event.message, event.emoji) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        HerbTopBar(
            title = "The ledger",
            subtitle = if (state.loading) {
                "Leafing through…"
            } else {
                val entries = if (state.count == 1) "1 entry" else "${state.count} entries"
                "$entries · ${Money.format(state.totalMinor, state.currency)}"
            },
            actions = {
                HerbButton(
                    text = "New",
                    onClick = onAdd,
                    size = ButtonSize.Sm,
                    leadingEmoji = "🌱",
                )
            },
        )

        Input(
            value = state.query,
            onValueChange = vm::setQuery,
            modifier = Modifier.padding(horizontal = 18.dp),
            placeholder = "Search notes and drawers",
            leading = { Text("🔍", style = MaterialTheme.typography.bodyMedium) },
            trailing = if (state.query.isNotEmpty()) {
                {
                    Text(
                        text = "Clear",
                        modifier = Modifier.clickable { vm.setQuery("") },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                    )
                }
            } else null,
        )

        Spacer(Modifier.height(10.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
        ) {
            val options = remember(state.months) {
                listOf(MonthOption(0L, "All time")) + state.months
            }
            val monthSelect: @Composable (Modifier) -> Unit = { modifier ->
                Select(
                    items = options,
                    selected = options.firstOrNull { it.start == state.monthFilter } ?: options.first(),
                    onSelect = { vm.setMonth(it.start) },
                    labelOf = { it.label },
                    modifier = modifier,
                    placeholder = "All time",
                )
            }
            val accountSelect: @Composable (Modifier) -> Unit = { modifier ->
                Select(
                    items = state.accounts,
                    selected = state.accounts.firstOrNull { it.id == state.accountFilter } ?: state.accounts.firstOrNull(),
                    onSelect = { vm.setAccount(it.id) },
                    labelOf = { it.label },
                    modifier = modifier,
                    placeholder = "All accounts",
                )
            }
            if (isTightWidth(maxWidth, base = 280.dp)) {
                // Narrow screens stack the two pickers so neither label is cut.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    monthSelect(Modifier.fillMaxWidth())
                    accountSelect(Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    monthSelect(Modifier.weight(1f))
                    accountSelect(Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "type-all") {
                StickerChip(
                    text = "Everything",
                    selected = state.typeFilter == 0,
                    onClick = { vm.setType(0) },
                    emoji = "📓",
                )
            }
            item(key = "type-spend") {
                StickerChip(
                    text = "Spending",
                    selected = state.typeFilter == 1,
                    onClick = { vm.setType(1) },
                    emoji = "🪙",
                )
            }
            item(key = "type-income") {
                StickerChip(
                    text = "Income",
                    selected = state.typeFilter == 2,
                    onClick = { vm.setType(2) },
                    emoji = "🌾",
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "all") {
                StickerChip(
                    text = "All",
                    selected = state.categoryFilter == 0L,
                    onClick = { vm.setCategory(0L) },
                    emoji = "🫧",
                )
            }
            items(state.categories, key = { it.id }) { category ->
                StickerChip(
                    text = category.name,
                    selected = state.categoryFilter == category.id,
                    onClick = { vm.setCategory(category.id) },
                    emoji = category.emoji,
                    accent = paletteColor(category.paletteIndex),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 6.dp,
                bottom = floatingBarContentPadding(navigationBarBottom),
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.groups.isEmpty()) {
                item(key = "empty") {
                    EmptyBlock(
                        emoji = if (state.allCount == 0) "🧺" else "🍃",
                        title = if (state.allCount == 0) "Nothing on this page" else "No matches",
                        body = if (state.allCount == 0) {
                            "The drawers are tidy and waiting for a little entry."
                        } else {
                            "Try a different word, drawer, or month."
                        },
                        action = {
                            HerbButton(
                                text = if (state.allCount == 0) "Log something" else "Clear filters",
                                onClick = {
                                    if (state.allCount == 0) {
                                        onAdd()
                                    } else {
                                        vm.setQuery("")
                                        vm.setCategory(0L)
                                        vm.setMonth(0L)
                                        vm.setAccount(0L)
                                        vm.setType(0)
                                    }
                                },
                                size = ButtonSize.Sm,
                                variant = ButtonVariant.Outline,
                            )
                        },
                    )
                }
            }
            items(state.groups, key = { it.epochDay }) { group ->
                DayGroupCard(
                    group = group,
                    currency = state.currency,
                    onEdit = onEdit,
                    onDelete = { pendingDelete = it },
                )
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        HerbDialog(
            title = "Let this entry go?",
            onDismiss = { pendingDelete = null },
            confirmText = "Delete",
            confirmVariant = ButtonVariant.Destructive,
            onConfirm = {
                vm.delete(toDelete)
                pendingDelete = null
            },
        ) {
            Text(
                text = "${toDelete.emoji} ${toDelete.categoryName} · ${Money.format(toDelete.amountMinor, state.currency)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.foreground,
            )
            Text(
                text = "It will leave the ledger, but your points and streak stay. No scolding here.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }
}

@Composable
private fun DayGroupCard(
    group: ExpenseDayGroup,
    currency: Currency,
    onEdit: (Long) -> Unit,
    onDelete: (ExpenseUi) -> Unit,
) {
    val colors = herb
    HerbCard(contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = group.label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.foreground,
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Money.format(group.totalMinor, currency),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedForeground,
                )
                Text(
                    text = "balance ${Money.format(group.runningMinor, currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (group.runningMinor < 0) colors.accent else colors.primary,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tight = isTightWidth(maxWidth, base = 280.dp)
            Column {
            group.items.forEachIndexed { index, expense ->
                if (index > 0) Separator(Modifier.padding(vertical = 6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onEdit(expense.id) }
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(paletteColor(expense.paletteIndex).copy(alpha = if (colors.isDark) 0.24f else 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(expense.emoji, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (tight) {
                        // Small screens keep the note wide by tucking the amount under it.
                        Column(Modifier.weight(1f).padding(horizontal = 9.dp)) {
                            Text(
                                text = expense.note.ifBlank { expense.categoryName },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${expense.categoryName} · ${Dates.formatTime(expense.createdAt)}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = Money.format(expense.amountMinor, currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.foreground,
                                )
                            }
                        }
                    } else {
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 9.dp),
                        ) {
                            Text(
                                text = expense.note.ifBlank { expense.categoryName },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${expense.categoryName} · ${Dates.formatTime(expense.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedForeground,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = Money.format(expense.amountMinor, currency),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.foreground,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onDelete(expense) },
                        contentAlignment = Alignment.Center,
                    ) {
                        CrossGlyph(color = colors.mutedForeground)
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun CrossGlyph(color: Color) {
    Canvas(Modifier.size(11.dp)) {
        val stroke = 1.6.dp.toPx()
        drawLine(color, Offset(0f, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
        drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
    }
}
