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
            // Two actions squeeze the heading at phone widths, so they sit under it.
            narrowBase = 480.dp,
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
