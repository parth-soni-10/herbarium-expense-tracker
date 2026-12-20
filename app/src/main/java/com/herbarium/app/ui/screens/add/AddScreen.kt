package com.herbarium.app.ui.screens.add

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.AccountKind
import com.herbarium.app.domain.Category
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.common.paletteColor
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.Chevron
import com.herbarium.app.ui.components.ChevronDirection
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbSwitch
import com.herbarium.app.ui.components.Input
import com.herbarium.app.ui.components.Label
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Select
import com.herbarium.app.ui.components.StickerChip
import com.herbarium.app.ui.components.Textarea
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.AddEvent
import com.herbarium.app.ui.vm.AddUiState
import com.herbarium.app.ui.vm.AddViewModel
import com.herbarium.app.ui.vm.addViewModelFactory
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

@Composable
fun AddScreen(
    container: AppContainer,
    expenseId: Long,
    initialCategoryId: Long,
    onDone: () -> Unit,
) {
    val vm: AddViewModel = viewModel(factory = addViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current
    val colors = herb
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(expenseId) { vm.load(expenseId) }
    LaunchedEffect(initialCategoryId) { vm.preselect(initialCategoryId) }
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is AddEvent.Saved -> {
                    if (vm.state.value.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    container.celebrate()
                    toaster.show(event.message, "🌿")
                    onDone()
                }
                AddEvent.Invalid -> toaster.show("Add an amount and choose a drawer first.", "🍵")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        HerbTopBar(
            title = if (state.editingId > 0L) "Polish entry" else "New entry",
            subtitle = "Tuck it into the ledger",
            onBack = onDone,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            AmountDisplay(state = state)
            Spacer(Modifier.height(10.dp))
            DateRow(
                epochDay = state.epochDay,
                onShift = { vm.shiftDate(it) },
                onToday = { vm.shiftDate(Dates.todayEpochDay() - state.epochDay) },
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Choose a drawer",
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Spacer(Modifier.height(8.dp))
            CategoryGrid(
                categories = state.categories,
                selectedId = state.selectedCategoryId,
                onSelect = vm::selectCategory,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Paid with",
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedForeground,
            )
            Spacer(Modifier.height(7.dp))
            val accountRowState = rememberLazyListState()
            val moreAccounts by remember {
                derivedStateOf { accountRowState.canScrollForward }
            }
            LazyRow(
                state = accountRowState,
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        drawContent()
                        if (moreAccounts) {
                            // A soft fade at the trailing edge shows there are more drawers to the right.
                            val fadeWidth = 28.dp.toPx()
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, colors.background),
                                    startX = size.width - fadeWidth,
                                    endX = size.width,
                                ),
                                topLeft = Offset(size.width - fadeWidth, 0f),
                                size = Size(fadeWidth, size.height),
                            )
                        }
                    },
                contentPadding = PaddingValues(end = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.accounts, key = { it.id }) { account ->
                    StickerChip(
                        text = account.name,
                        emoji = accountEmoji(account),
                        selected = account.id == state.selectedAccountId,
                        accent = if (account.isGiftCard) colors.accent else colors.primary,
                        onClick = { vm.selectAccount(account.id) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StickerChip(
                    text = "Expense",
                    emoji = "🧾",
                    selected = !state.isIncome,
                    accent = colors.primary,
                    onClick = { if (state.isIncome) vm.toggleIncome() },
                )
                StickerChip(
                    text = "Income",
                    emoji = "🌾",
                    selected = state.isIncome,
                    accent = colors.success,
                    onClick = { if (!state.isIncome) vm.toggleIncome() },
                )
            }
            if (!state.isIncome) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Split across two accounts",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.foreground,
                        )
                        Text(
                            if (state.splitEnabled) "The second account takes its own leg." else "One account pays the whole entry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                    HerbSwitch(checked = state.splitEnabled, onCheckedChange = { vm.toggleSplit() })
                }
                if (state.splitEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Label("Second account")
                    Select(
                        items = state.accounts.filter { it.id != state.selectedAccountId },
                        selected = state.accounts.firstOrNull { it.id == state.splitAccountId },
                        onSelect = { vm.selectSplitAccount(it.id) },
                        labelOf = { it.name },
                        leadingEmojiOf = { accountEmoji(it) },
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Input(
                        value = state.splitAmountText,
                        onValueChange = vm::setSplitAmount,
                        placeholder = "Amount from the second account",
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                        leading = { Text(state.currency.symbol, color = colors.mutedForeground) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "A little note",
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedForeground,
            )
            Spacer(Modifier.height(6.dp))
            Textarea(
                value = state.note,
                onValueChange = vm::setNote,
                placeholder = "Peach buns, bus fare, a small treat…",
                minHeight = 74.dp,
            )
            Spacer(Modifier.height(12.dp))
        }

        KeypadBlock(
            state = state,
            onKey = vm::key,
            onSave = vm::save,
        )
    }
}

private fun accountEmoji(account: Account): String = when {
    account.isGiftCard -> "🎁"
    account.isCash -> "💶"
    account.kind == AccountKind.SAVINGS -> "🏮"
    else -> "🏦"
}

@Composable
private fun AmountDisplay(state: AddUiState) {    val colors = herb
    val shown = state.amount.ifEmpty { "0" }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "HOW MUCH?",
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = state.currency.symbol,
                style = MaterialTheme.typography.headlineLarge,
                color = colors.primary,
                modifier = Modifier.padding(end = 4.dp, top = 6.dp),
            )
            Text(
                text = shown,
                style = MaterialTheme.typography.displayLarge,
                color = colors.foreground,
            )
        }
    }
}

@Composable
private fun DateRow(epochDay: Long, onShift: (Long) -> Unit, onToday: () -> Unit) {    val colors = herb
    val isToday = epochDay == Dates.todayEpochDay()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChevronButton(direction = ChevronDirection.Left, onClick = { onShift(-1) })
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.muted.copy(alpha = 0.7f))
                .clickable(enabled = !isToday, onClick = onToday)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🗓", style = MaterialTheme.typography.labelMedium)
            Text(
                text = Dates.friendlyDay(epochDay),
                modifier = Modifier.padding(start = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = colors.foreground,
            )
            if (isToday) {
                Text(
                    text = " · today",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
            }
        }
        ChevronButton(
            direction = ChevronDirection.Right,
            onClick = { onShift(1) },
            enabled = !isToday,
        )
    }
}

@Composable
private fun ChevronButton(
    direction: ChevronDirection,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(herb.card)
            .border(1.dp, herb.border, RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Chevron(
            direction = direction,
            color = if (enabled) herb.foreground else herb.mutedForeground.copy(alpha = 0.4f),
            size = 14.dp,
        )
    }
}

@Composable
private fun CategoryGrid(
    categories: List<Category>,
    selectedId: Long,
    onSelect: (Long) -> Unit,
) {
    if (categories.isEmpty()) {
        Text("Preparing drawers…", style = MaterialTheme.typography.bodySmall, color = herb.mutedForeground)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category ->
                    val selected = category.id == selectedId
                    val tint = paletteColor(category.paletteIndex)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(66.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) tint.copy(alpha = if (herb.isDark) 0.26f else 0.18f)
                                else herb.card,
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) tint else herb.border,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onSelect(category.id) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(category.emoji, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = category.name,
                            modifier = Modifier.padding(top = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) herb.foreground else herb.mutedForeground,
                            maxLines = 1,
                        )
                    }
                }
                repeat(4 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun KeypadBlock(state: AddUiState, onKey: (String) -> Unit, onSave: () -> Unit) {
    val colors = herb
    val canSave = state.amount.isNotEmpty() && state.selectedCategoryId > 0L && !state.saving
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "⌫"),
        )
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    KeyButton(
                        key = key,
                        modifier = Modifier.weight(1f),
                        onClick = { onKey(key) },
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        HerbButton(
            text = if (state.amount.isEmpty()) {
                "Enter an amount"
            } else {
                "Tuck it in  ·  ${Money.format(Money.parseToMinor(state.amount, state.currency) ?: 0, state.currency)}"
            },
            onClick = onSave,
            enabled = canSave,
            size = ButtonSize.Lg,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun KeyButton(key: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = herb
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 680f, dampingRatio = 0.55f),
        label = "keyScale",
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (key == "⌫") {
            BackspaceGlyph(color = colors.foreground)
        } else {
            Text(
                text = key,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
        }
    }
}

@Composable
private fun BackspaceGlyph(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        drawLine(color, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.92f, h * 0.24f), stroke, cap)
        drawLine(color, Offset(w * 0.92f, h * 0.24f), Offset(w * 0.92f, h * 0.76f), stroke, cap)
        drawLine(color, Offset(w * 0.92f, h * 0.76f), Offset(w * 0.36f, h * 0.76f), stroke, cap)
        drawLine(color, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.08f, h * 0.50f), stroke, cap)
        drawLine(color, Offset(w * 0.08f, h * 0.50f), Offset(w * 0.36f, h * 0.76f), stroke, cap)
        drawLine(color, Offset(w * 0.52f, h * 0.40f), Offset(w * 0.76f, h * 0.60f), stroke, cap)
        drawLine(color, Offset(w * 0.76f, h * 0.40f), Offset(w * 0.52f, h * 0.60f), stroke, cap)
    }
}
