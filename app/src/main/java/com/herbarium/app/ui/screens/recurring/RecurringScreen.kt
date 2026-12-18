package com.herbarium.app.ui.screens.recurring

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.AccountKind
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.Frequency
import com.herbarium.app.domain.Recurring
import com.herbarium.app.ui.common.EmptyBlock
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.common.SectionTitle
import com.herbarium.app.ui.common.paletteColor
import com.herbarium.app.ui.components.Badge
import com.herbarium.app.ui.components.BadgeVariant
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.Chevron
import com.herbarium.app.ui.components.ChevronDirection
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.HerbSheet
import com.herbarium.app.ui.components.Input
import com.herbarium.app.ui.components.Label
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.RoundIconButton
import com.herbarium.app.ui.components.Select
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.RecurringEvent
import com.herbarium.app.ui.vm.RecurringRow as RowModel
import com.herbarium.app.ui.vm.RecurringViewModel
import com.herbarium.app.ui.vm.recurringViewModelFactory
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

@Composable
fun RecurringScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val vm: RecurringViewModel = viewModel(factory = recurringViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current
    val colors = herb

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is RecurringEvent.Paid -> {
                    toaster.show(event.message, "🧾")
                }
                is RecurringEvent.Message -> toaster.show(event.text, "🔁")
            }
        }
    }

    var editing by remember { mutableStateOf<Recurring?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Recurring?>(null) }
    var seeding by remember { mutableStateOf<com.herbarium.app.ui.vm.RecurringSuggestion?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        HerbTopBar(
            title = "Recurring payments",
            subtitle = "Rent, subscriptions, paydays and the rest",
            onBack = onBack,
            actions = {
                HerbButton(
                    text = "New",
                    onClick = { adding = true },
                    size = ButtonSize.Sm,
                    leadingEmoji = "＋",
                )
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "summary") {
                HerbCard(
                    color = if (state.overdueCount > 0) colors.accent.copy(alpha = 0.18f) else colors.secondary,
                    contentPadding = 18.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                when {
                                    state.overdueCount > 0 -> "${state.overdueCount} overdue"
                                    state.dueSoonCount > 0 -> "${state.dueSoonCount} due soon"
                                    state.rows.isEmpty() -> "A quiet schedule"
                                    else -> "All calm"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.foreground,
                            )
                            Text(
                                if (state.rows.isEmpty()) "Add rent, a subscription, or a payday."
                                else "≈ ${Money.formatShort(state.monthlyEstimateMinor, state.currency)} a month scheduled",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                        Text("🧾", style = MaterialTheme.typography.displayMedium)
                    }
                }
            }

            if (state.suggestions.isNotEmpty()) {
                item(key = "suggestions_title") {
                    SectionTitle("Spotted a rhythm") {
                        Text(
                            "Tap to schedule",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
                item(key = "suggestions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.suggestions.forEach { suggestion ->
                            HerbCard(contentPadding = 12.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🔁", style = MaterialTheme.typography.bodyLarge)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            suggestion.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.foreground,
                                        )
                                        Text(
                                            "Seen ${suggestion.seen}× · ${Money.format(suggestion.amountMinor, state.currency)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                        )
                                    }
                                    HerbButton(
                                        "Schedule",
                                        onClick = { seeding = suggestion },
                                        size = ButtonSize.Sm,
                                        variant = ButtonVariant.Outline,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.rows.isEmpty()) {
                item(key = "empty") {
                    EmptyBlock(
                        emoji = "🌙",
                        title = "Nothing recurring yet",
                        body = "A schedule can be a bill, a subscription or a payday. Mark it paid when it lands.",
                        action = {
                            HerbButton(
                                text = "Add the first one",
                                onClick = { adding = true },
                                size = ButtonSize.Sm,
                                variant = ButtonVariant.Secondary,
                            )
                        },
                    )
                }
            } else {
                item(key = "list_title") {
                    SectionTitle("Scheduled") {
                        Text(
                            "Next date",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
                items(state.rows, key = { it.item.id }) { row ->
                    RecurringRowCard(
                        row = row,
                        currency = state.currency,
                        onPay = { vm.pay(row.item.id) },
                        onSkip = { vm.skip(row.item.id) },
                        onEdit = { editing = row.item },
                        onDelete = { deleting = row.item },
                    )
                }
            }
        }
    }

    if (adding || editing != null || seeding != null) {
        val item = editing
        RecurringEditor(
            item = item,
            seed = seeding,
            categories = state.categories,
            accounts = state.accounts,
            currency = state.currency,
            onDismiss = {
                adding = false
                editing = null
                seeding = null
            },
            onSave = { title, amount, categoryId, accountId, frequency, nextDay, note, createdAt ->
                vm.save(
                    id = item?.id ?: 0L,
                    title = title,
                    amountMinor = amount,
                    categoryId = categoryId,
                    accountId = accountId,
                    frequency = frequency,
                    nextEpochDay = nextDay,
                    note = note,
                    createdAt = createdAt,
                )
                adding = false
                editing = null
                seeding = null
            },
        )
    }

    deleting?.let { item ->
        HerbDialog(
            title = "Remove ${item.title}?",
            onDismiss = { deleting = null },
            confirmText = "Remove",
            confirmVariant = ButtonVariant.Destructive,
            onConfirm = {
                vm.delete(item.id)
                deleting = null
            },
        ) {
            Text(
                "Past entries stay in the ledger. Only the schedule is removed.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }
}

@Composable
private fun RecurringRowCard(
    row: RowModel,
    currency: com.herbarium.app.util.Currency,
    onPay: () -> Unit,
    onSkip: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = herb
    val tint = row.category?.let { paletteColor(it.paletteIndex) } ?: colors.primary
    HerbCard(contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(row.category?.emoji ?: "🧾", style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    row.item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(row.item.frequency.short)
                        append(" · ")
                        append(row.account?.name ?: "Account")
                        row.category?.let {
                            append(" · ")
                            append(it.name)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Money.format(row.item.amountMinor, currency),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.foreground,
                )
                Text(
                    row.nextLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        row.overdue -> colors.destructive
                        row.dueSoon -> colors.accent
                        else -> colors.mutedForeground
                    },
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (row.overdue) {
                Badge("Overdue", variant = BadgeVariant.Destructive, emoji = "!")
            } else if (row.dueSoon) {
                Badge("Due soon", variant = BadgeVariant.Secondary, emoji = "⏳")
            }
            Spacer(Modifier.weight(1f))
            HerbButton("Paid", onPay, size = ButtonSize.Sm)
            HerbButton("Skip", onSkip, size = ButtonSize.Sm, variant = ButtonVariant.Ghost)
            RoundIconButton(
                "✎",
                onClick = onEdit,
                size = 32.dp,
                contentDescription = "Edit ${row.item.title}",
            )
            RoundIconButton(
                "×",
                onClick = onDelete,
                size = 32.dp,
                contentColor = colors.destructive,
                contentDescription = "Delete ${row.item.title}",
            )
        }
    }
}

@Composable
private fun RecurringEditor(
    item: Recurring?,
    seed: com.herbarium.app.ui.vm.RecurringSuggestion?,
    categories: List<Category>,
    accounts: List<Account>,
    currency: com.herbarium.app.util.Currency,
    onDismiss: () -> Unit,
    onSave: (String, Long, Long, Long, Frequency, Long, String, Long) -> Unit,
) {
    val colors = herb
    val today = Dates.todayEpochDay()
    var title by remember { mutableStateOf(item?.title ?: seed?.title ?: "") }
    var amount by remember {
        mutableStateOf(item?.let { Money.centsToInput(it.amountMinor) } ?: seed?.let { Money.centsToInput(it.amountMinor) } ?: "")
    }
    var categoryId by remember {
        mutableStateOf(item?.categoryId ?: seed?.categoryId ?: categories.firstOrNull()?.id ?: 0L)
    }
    var accountId by remember {
        mutableStateOf(item?.accountId ?: seed?.accountId ?: accounts.firstOrNull()?.id ?: 1L)
    }
    var frequency by remember { mutableStateOf(item?.frequency ?: seed?.frequency ?: Frequency.MONTHLY) }
    var nextDay by remember { mutableStateOf(item?.nextEpochDay ?: today) }
    var note by remember { mutableStateOf(item?.note ?: seed?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    HerbSheet(visible = true, onDismiss = onDismiss) {
        Text(
            if (item == null) "New recurring payment" else "Edit ${item.title}",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.foreground,
        )
        Text(
            "Marking it paid writes a normal expense and moves the date on.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
            modifier = Modifier.padding(top = 3.dp, bottom = 12.dp),
        )
        Label("What is it?")
        Input(
            value = title,
            onValueChange = { title = it.take(60); error = null },
            placeholder = "Rent, Spotify, payday…",
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(10.dp))
        Label("Amount")
        Input(
            value = amount,
            onValueChange = { amount = Money.sanitizeAmount(it, currency = currency); error = null },
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal,
            leading = { Text(currency.symbol, color = colors.mutedForeground) },
            modifier = Modifier.padding(top = 6.dp),
        )
        val problem = error
        if (problem != null) {
            Text(
                text = problem,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = colors.destructive,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Label("Drawer")
                Select(
                    items = categories,
                    selected = categories.firstOrNull { it.id == categoryId },
                    onSelect = { categoryId = it.id },
                    labelOf = { it.name },
                    leadingEmojiOf = { it.emoji },
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Label("Paid from")
                Select(
                    items = accounts,
                    selected = accounts.firstOrNull { it.id == accountId },
                    onSelect = { accountId = it.id },
                    labelOf = { it.name },
                    leadingEmojiOf = { accountEmoji(it) },
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Label("How often?")
        Select(
            items = Frequency.entries,
            selected = frequency,
            onSelect = { frequency = it; if (item == null) nextDay = today },
            labelOf = { it.label },
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(10.dp))
        Label("Next date")
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepDate(
                direction = ChevronDirection.Left,
                label = "One day earlier",
                onClick = { nextDay -= 1 },
            )
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.input)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    Dates.friendlyDay(nextDay),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.foreground,
                )
            }
            StepDate(
                direction = ChevronDirection.Right,
                label = "One day later",
                onClick = { nextDay += 1 },
            )
        }
        Spacer(Modifier.height(10.dp))
        Label("Note (optional)")
        Input(
            value = note,
            onValueChange = { note = it.take(120) },
            placeholder = "A quiet note for this bill",
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HerbButton("Cancel", onDismiss, variant = ButtonVariant.Ghost)
            HerbButton(
                if (item == null) "Add schedule" else "Save",
                onClick = {
                    val minor = Money.parseToMinor(amount, currency)
                    if (minor == null || minor <= 0L) {
                        error = "Enter an amount above zero."
                        return@HerbButton
                    }
                    if (title.isBlank()) {
                        error = "Give the payment a name."
                        return@HerbButton
                    }
                    onSave(
                        title,
                        minor,
                        categoryId,
                        accountId,
                        frequency,
                        nextDay,
                        note,
                        item?.createdAt ?: System.currentTimeMillis(),
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StepDate(
    direction: ChevronDirection,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(herb.muted)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 13.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Chevron(direction, color = herb.foreground, size = 14.dp)
    }
}

private fun accountEmoji(account: Account): String = when {
    account.isGiftCard -> "🎁"
    account.isCash -> "💶"
    account.kind == AccountKind.SAVINGS -> "🏮"
    else -> "🏦"
}
