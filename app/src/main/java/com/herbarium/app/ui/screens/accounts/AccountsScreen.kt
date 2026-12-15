package com.herbarium.app.ui.screens.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.AccountBalance
import com.herbarium.app.domain.AccountKind
import com.herbarium.app.domain.RefRow
import com.herbarium.app.ui.common.EmptyBlock
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.common.SectionTitle
import com.herbarium.app.ui.common.isTightWidth
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.HerbSheet
import com.herbarium.app.ui.components.Input
import com.herbarium.app.ui.components.Label
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Select
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.AccountsViewModel
import com.herbarium.app.ui.vm.accountsViewModelFactory
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

@Composable
fun AccountsScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val vm: AccountsViewModel = viewModel(factory = accountsViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current
    val colors = herb

    LaunchedEffect(Unit) {
        vm.events.collect { toaster.show(it, "🏦") }
    }

    var transferOpen by remember { mutableStateOf(false) }
    var transferTo by remember { mutableStateOf(1L) }
    var adjusting by remember { mutableStateOf<AccountBalance?>(null) }
    var editingGift by remember { mutableStateOf<AccountBalance?>(null) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var addingAccount by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        HerbTopBar(
            title = "Money & gift cards",
            subtitle = "AIB, cards, cash and every loaded gift card",
            onBack = onBack,
            actions = {
                HerbButton(
                    text = "New",
                    onClick = { addingAccount = true },
                    size = ButtonSize.Sm,
                    variant = ButtonVariant.Ghost,
                    leadingEmoji = "＋",
                )
                HerbButton(
                    text = "Move",
                    onClick = { transferOpen = true },
                    size = ButtonSize.Sm,
                    variant = ButtonVariant.Outline,
                    leadingEmoji = "↔",
                )
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "total") {
                HerbCard(contentPadding = 18.dp, color = colors.secondary) {
                    Text(
                        "Across every account",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryForeground.copy(alpha = 0.8f),
                    )
                    Text(
                        Money.format(state.totalMinor, state.currency),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.foreground,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(
                        Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Dot(colors.primary, 8.dp)
                        Text(
                            "${state.activeCount} accounts · ${state.activeGiftCardCount} gift cards",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
            }

            if (state.missingAccounts.isNotEmpty()) {
                // A row on a gone account cannot be in any balance. Name it instead of
                // letting the total be silently short.
                item(key = "missing_accounts") {
                    HerbCard(contentPadding = 14.dp) {
                        Text(
                            "Some rows point at a gone account",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.foreground,
                        )
                        Text(
                            "They are not in any balance, and every other number is unchanged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
                        )
                        state.missingAccounts.take(6).forEach { ref ->
                            Text(
                                (if (ref.row == RefRow.MOVE) "Move" else "Entry") +
                                    " #${ref.rowId} on ${Dates.friendlyDay(ref.epochDay)} " +
                                    "uses account #${ref.accountId}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                    }
                }
            }

            item(key = "bank_title") {
                SectionTitle("Accounts") { Text("Balance", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground) }
            }
            items(state.bankBalances.filter { !it.account.isArchived }, key = { "bank_${it.account.id}" }) { balance ->
                AccountRow(
                    balance = balance,
                    currency = state.currency,
                    onAdjust = { adjusting = balance },
                    onEdit = { editingAccount = balance.account },
                )
            }

            item(key = "gift_title") {
                SectionTitle("Gift cards") { Text("Loaded · spent", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground) }
            }
            if (state.visibleGiftCards.isEmpty()) {
                item(key = "gift_empty") {
                    EmptyBlock(
                        emoji = "🎁",
                        title = "No gift cards yet",
                        body = "Gift cards appear here with their own balance and four-digit card label.",
                    )
                }
            } else {
                items(state.visibleGiftCards, key = { "gift_${it.account.id}" }) { balance ->
                    GiftCardRow(
                        balance = balance,
                        currency = state.currency,
                        onTopUp = {
                            transferTo = balance.account.id
                            transferOpen = true
                        },
                        onAdjust = { adjusting = balance },
                        onCardDigits = { editingGift = balance },
                        onEdit = { editingAccount = balance.account },
                    )
                }
            }

            val archived = state.balances.filter { it.account.isArchived }
            if (archived.isNotEmpty()) {
                item(key = "archived_title") {
                    SectionTitle("Archived accounts")
                }
                items(archived, key = { "archived_${it.account.id}" }) { balance ->
                    HerbCard(contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(balance.account.emoji, style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                balance.account.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedForeground,
                                modifier = Modifier.weight(1f),
                            )
                            HerbButton(
                                "Restore",
                                onClick = { vm.archiveAccount(balance.account.id, false) },
                                size = ButtonSize.Sm,
                                variant = ButtonVariant.Ghost,
                            )
                        }
                    }
                }
            }

            item(key = "moves_title") {
                SectionTitle("Recent movements") {
                    Text(
                        "Transfers and corrections",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                }
            }
            if (state.moves.isEmpty()) {
                item(key = "moves_empty") {
                    Text(
                        "No transfers yet. Top up a gift card from AIB or move money between accounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                }
            } else {
                items(state.moves, key = { "move_${it.id}" }) { move ->
                    HerbCard(contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (move.kind.name == "ADJUST") colors.muted else colors.primary.copy(alpha = 0.14f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(if (move.kind.name == "ADJUST") "✎" else "↔", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (move.kind.name == "ADJUST") move.note.ifBlank { "Balance correction" }
                                    else "${move.fromName} → ${move.toName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    Dates.friendlyDay(move.epochDay),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedForeground,
                                )
                            }
                            Text(
                                Money.format(move.amountMinor, state.currency),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (move.amountMinor >= 0) colors.success else colors.accent,
                            )
                        }
                    }
                }
            }
        }
    }

    if (transferOpen) {
        TransferSheet(
            container = container,
            currency = state.currency,
            initialTo = transferTo,
            onDismiss = { transferOpen = false },
            onConfirm = { from, to, amount, note ->
                vm.transfer(from, to, amount, note)
                transferOpen = false
            },
        )
    }

    adjusting?.let { balance ->
        BalanceDialog(
            balance = balance,
            currency = state.currency,
            onDismiss = { adjusting = null },
            onConfirm = { target ->
                vm.adjust(balance.account.id, target, "Balance adjusted")
                adjusting = null
            },
        )
    }

    editingGift?.let { balance ->
        GiftCardDigitsDialog(
            balance = balance,
            onDismiss = { editingGift = null },
            onConfirm = { digits ->
                vm.setGiftCard(balance.account.id, digits)
                editingGift = null
            },
        )
    }

    if (addingAccount || editingAccount != null) {
        AccountEditorSheet(
            existing = editingAccount,
            currency = state.currency,
            onDismiss = {
                addingAccount = false
                editingAccount = null
            },
            onSave = { name, kind, emoji, opening ->
                val current = editingAccount
                if (current == null) {
                    vm.addAccount(name, kind.name, opening, emoji, 0)
                } else {
                    vm.updateAccount(current.id, name, kind.name, emoji, current.paletteIndex)
                }
                addingAccount = false
                editingAccount = null
            },
            onArchive = editingAccount?.let { account ->
                {
                    vm.archiveAccount(account.id, true)
                    editingAccount = null
                }
            },
        )
    }
}

@Composable
private fun AccountRow(
    balance: AccountBalance,
    currency: com.herbarium.app.util.Currency,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = herb
    HerbCard(onClick = onEdit, contentPadding = 14.dp) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = isTightWidth(maxWidth, base = 280.dp)
            val who: @Composable RowScope.() -> Unit = {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(accountEmoji(balance), style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        balance.account.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        accountKindLabel(balance.account.kind),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val amount: @Composable () -> Unit = {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        Money.format(balance.balanceMinor, currency),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (balance.balanceMinor < 0) colors.accent else colors.foreground,
                    )
                    if (balance.projectedMinor != 0L) {
                        Text(
                            "→ ${Money.formatShort(balance.balanceMinor + balance.projectedMinor, currency)} in 30d",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
            }
            val fix: @Composable () -> Unit = {
                HerbButton(
                    text = "Fix",
                    onClick = onAdjust,
                    size = ButtonSize.Sm,
                    variant = ButtonVariant.Ghost,
                )
            }
            if (narrow) {
                // Narrow cards put the balance on its own line, so the name stays whole.
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        who()
                        fix()
                    }
                    Spacer(Modifier.height(6.dp))
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                        amount()
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    who()
                    amount()
                    Spacer(Modifier.width(8.dp))
                    fix()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GiftCardRow(
    balance: AccountBalance,
    currency: com.herbarium.app.util.Currency,
    onTopUp: () -> Unit,
    onAdjust: () -> Unit,
    onCardDigits: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = herb
    HerbCard(onClick = onEdit, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("🎁", style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        balance.account.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (balance.account.last4.length == 4) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "•••• ${balance.account.last4}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.muted)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    "${Money.formatShort(balance.loadedMinor, currency)} loaded · ${
                        Money.formatShort(balance.spentMinor, currency)
                    } spent",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Money.format(balance.balanceMinor, currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (balance.balanceMinor < 0) colors.accent else colors.foreground,
                )
                if (balance.projectedMinor != 0L) {
                    Text(
                        "→ ${Money.formatShort(balance.balanceMinor + balance.projectedMinor, currency)} in 30d",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
        }
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HerbButton("Top up", onTopUp, size = ButtonSize.Sm, variant = ButtonVariant.Secondary)
            HerbButton("Adjust", onAdjust, size = ButtonSize.Sm, variant = ButtonVariant.Ghost)
            HerbButton(
                if (balance.account.last4.length == 4) "Change card" else "Set card",
                onCardDigits,
                size = ButtonSize.Sm,
                variant = ButtonVariant.Ghost,
            )
        }
    }
}

@Composable
private fun TransferSheet(
    container: AppContainer,
    currency: com.herbarium.app.util.Currency,
    initialTo: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long, Long, String) -> Unit,
) {
    val accounts = remember { mutableStateOf(emptyList<com.herbarium.app.domain.Account>()) }
    LaunchedEffect(Unit) {
        // Archived accounts cannot take part in a transfer.
        container.accountsRepository.accounts.collect { all ->
            accounts.value = all.filter { !it.isArchived }
        }
    }
    val available = accounts.value
    var fromId by remember { mutableStateOf(1L) }
    var toId by remember { mutableStateOf(initialTo) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    HerbSheet(visible = true, onDismiss = onDismiss) {
        Text("Move money", style = MaterialTheme.typography.headlineSmall, color = herb.foreground)
        Text(
            "A transfer changes balances only. It never counts as spending.",
            style = MaterialTheme.typography.bodySmall,
            color = herb.mutedForeground,
            modifier = Modifier.padding(top = 3.dp, bottom = 14.dp),
        )
        Label("From")
        Select(
            items = available,
            selected = available.firstOrNull { it.id == fromId },
            onSelect = { fromId = it.id },
            labelOf = { it.name },
            leadingEmojiOf = { accountEmoji(it) },
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(12.dp))
        Label("To")
        Select(
            items = available,
            selected = available.firstOrNull { it.id == toId },
            onSelect = { toId = it.id },
            labelOf = { it.name },
            leadingEmojiOf = { accountEmoji(it) },
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(12.dp))
        Label("Amount")
        Input(
            value = amount,
            onValueChange = { amount = Money.sanitizeAmount(it); error = null },
            placeholder = "0.00",
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
            leading = { Text(currency.symbol, color = herb.mutedForeground) },
            modifier = Modifier.padding(top = 6.dp),
        )
        val problem = error
        if (problem != null) {
            Text(
                text = problem,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = herb.destructive,
            )
        }
        Spacer(Modifier.height(12.dp))
        Label("Note")
        Input(
            value = note,
            onValueChange = { note = it.take(60) },
            placeholder = "Gift card top-up",
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HerbButton("Cancel", onDismiss, variant = ButtonVariant.Ghost)
            HerbButton(
                "Move it",
                onClick = {
                    val minor = Money.parseToMinor(amount)
                    when {
                        minor == null || minor <= 0L -> error = "Enter an amount above zero."
                        fromId == toId -> error = "Choose two different accounts."
                        else -> onConfirm(fromId, toId, minor, note)
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BalanceDialog(
    balance: AccountBalance,
    currency: com.herbarium.app.util.Currency,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var value by remember { mutableStateOf(Money.centsToInput(balance.balanceMinor)) }
    var error by remember { mutableStateOf(false) }
    HerbDialog(
        title = "Correct ${balance.account.name}",
        onDismiss = onDismiss,
        confirmText = "Set balance",
        onConfirm = {
            val minor = Money.parseToMinor(value)
            when {
                minor != null -> onConfirm(minor)
                value.isBlank() -> onConfirm(0L)
                else -> error = true
            }
        },
    ) {
        Text(
            "The difference is written as one quiet correction, so the history stays intact.",
            style = MaterialTheme.typography.bodySmall,
            color = herb.mutedForeground,
        )
        Input(
            value = value,
            onValueChange = { value = Money.sanitizeAmount(it); error = false },
            placeholder = "0.00",
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
            leading = { Text(currency.symbol, color = herb.mutedForeground) },
        )
        if (error) {
            Text(
                text = "Use digits only, like 120 or 120.50.",
                style = MaterialTheme.typography.labelSmall,
                color = herb.destructive,
            )
        }
    }
}

@Composable
private fun GiftCardDigitsDialog(
    balance: AccountBalance,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var digits by remember { mutableStateOf(balance.account.last4) }
    HerbDialog(
        title = "Gift card number",
        onDismiss = onDismiss,
        confirmText = "Save",
        onConfirm = { onConfirm(digits) },
    ) {
        Text(
            "The last four digits on the card. New spends will remember this card.",
            style = MaterialTheme.typography.bodySmall,
            color = herb.mutedForeground,
        )
        Input(
            value = digits,
            onValueChange = { digits = it.filter { c -> c.isDigit() }.take(4) },
            placeholder = "1234",
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
        )
    }
}

@Composable
private fun AccountEditorSheet(
    existing: Account?,
    currency: com.herbarium.app.util.Currency,
    onDismiss: () -> Unit,
    onSave: (String, AccountKind, String, Long) -> Unit,
    onArchive: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var emoji by remember { mutableStateOf(existing?.emoji ?: "🏦") }
    var kind by remember { mutableStateOf(existing?.kind ?: AccountKind.BANK) }
    var opening by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    HerbSheet(visible = true, onDismiss = onDismiss) {
        Text(
            if (existing == null) "New account" else "Edit ${existing.name}",
            style = MaterialTheme.typography.headlineSmall,
            color = herb.foreground,
        )
        Text(
            "Bank, savings, gift card or cash. Archived accounts keep their history.",
            style = MaterialTheme.typography.bodySmall,
            color = herb.mutedForeground,
            modifier = Modifier.padding(top = 3.dp, bottom = 14.dp),
        )
        Label("Name")
        Input(
            value = name,
            onValueChange = { name = it.take(24); error = false },
            placeholder = "My bank",
            modifier = Modifier.padding(top = 6.dp),
        )
        if (error) {
            Text(
                text = "Give the account a name first.",
                style = MaterialTheme.typography.labelSmall,
                color = herb.destructive,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Label("Kind")
                Select(
                    items = AccountKind.entries,
                    selected = kind,
                    onSelect = { kind = it },
                    labelOf = { accountKindLabel(it) },
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Column(Modifier.width(88.dp)) {
                Label("Emoji")
                Input(value = emoji, onValueChange = { emoji = it.take(2) }, placeholder = "🏦", modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (existing == null) {
            Spacer(Modifier.height(10.dp))
            Label("Opening balance")
            Input(
                value = opening,
                onValueChange = { opening = Money.sanitizeAmount(it) },
                placeholder = "0.00",
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                leading = { Text(currency.symbol, color = herb.mutedForeground) },
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HerbButton("Cancel", onDismiss, variant = ButtonVariant.Ghost)
            HerbButton(
                if (existing == null) "Add account" else "Save",
                onClick = {
                    if (name.isBlank()) {
                        error = true
                    } else {
                        onSave(name, kind, emoji, Money.parseToMinor(opening) ?: 0L)
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
        if (onArchive != null) {
            Spacer(Modifier.height(8.dp))
            HerbButton(
                "Archive account",
                onClick = onArchive,
                variant = ButtonVariant.Ghost,
            )
        }
    }
}

private fun accountEmoji(balance: AccountBalance): String = when {
    balance.account.isGiftCard -> "🎁"
    balance.account.isCash -> "💶"
    balance.account.kind == AccountKind.SAVINGS -> "🏮"
    else -> "🏦"
}

private fun accountEmoji(account: com.herbarium.app.domain.Account): String = when {
    account.isGiftCard -> "🎁"
    account.isCash -> "💶"
    account.kind == AccountKind.SAVINGS -> "🏮"
    else -> "🏦"
}

private fun accountKindLabel(kind: AccountKind): String = when (kind) {
    AccountKind.BANK -> "Bank account"
    AccountKind.SAVINGS -> "Savings"
    AccountKind.GIFT_CARD -> "Gift card"
    AccountKind.CASH -> "Cash"
}

@Composable
private fun Dot(color: androidx.compose.ui.graphics.Color, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}
