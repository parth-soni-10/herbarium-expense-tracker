package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.AccountBalance
import com.herbarium.app.domain.AccountMath
import com.herbarium.app.domain.MissingAccountRef
import com.herbarium.app.domain.MoveKind
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class AccountMoveRow(
    val id: Long,
    val kind: MoveKind,
    val fromName: String,
    val toName: String,
    val amountMinor: Long,
    val note: String,
    val epochDay: Long,
)

@Immutable
data class AccountsUiState(
    val currency: Currency = Currency.INR,
    val accounts: List<Account> = emptyList(),
    val balances: List<AccountBalance> = emptyList(),
    val totalMinor: Long = 0,
    val moves: List<AccountMoveRow> = emptyList(),
    /** Rows that point at an account this ledger does not have. */
    val missingAccounts: List<MissingAccountRef> = emptyList(),
    val loading: Boolean = true,
) {
    val bankBalances: List<AccountBalance> get() = balances.filter { !it.account.isGiftCard }
    val giftCards: List<AccountBalance> get() = balances.filter { it.account.isGiftCard }

    /** The screen lists only live accounts, so the header counts the same rows. */
    val visibleGiftCards: List<AccountBalance> get() = giftCards.filter { !it.account.isArchived }
    val activeCount: Int get() = balances.count { !it.account.isArchived }
    val activeGiftCardCount: Int get() = visibleGiftCards.size
}

class AccountsViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events

    private val base = combine(
        container.accountsRepository.accounts,
        container.accountsRepository.moves,
        container.expenseRepository.expenses,
        container.settingsRepository.settings,
        container.accountsRepository.splits,
    ) { accounts, moves, expenses, settings, splits ->
        val balances = AccountMath.balances(accounts, expenses, moves, splits)
        val byId = accounts.associateBy { it.id }
        AccountsUiState(
            currency = settings.currency,
            accounts = accounts,
            balances = balances,
            // Archived accounts are hidden from the list, so their money must not show in the total.
            totalMinor = AccountMath.total(balances.filter { !it.account.isArchived }),
            missingAccounts = AccountMath.missingAccountRefs(accounts, expenses, moves, splits),
            moves = moves.take(12).map { move ->
                AccountMoveRow(
                    id = move.id,
                    kind = move.kind,
                    fromName = byId[move.fromAccountId]?.name ?: "Outside",
                    toName = byId[move.toAccountId]?.name ?: "Outside",
                    amountMinor = move.amountMinor,
                    note = move.note,
                    epochDay = move.epochDay,
                )
            },
            loading = false,
        )
    }

    val state: StateFlow<AccountsUiState> = combine(
        base,
        container.recurringRepository.items,
    ) { current, recurring ->
        val today = Dates.todayEpochDay()
        val projections = HashMap<Long, Long>()
        for (item in recurring) {
            if (!item.isActive) continue
            var date = item.nextEpochDay
            var guard = 0
            while (date <= today + 30 && guard++ < 400) {
                val signed = if (item.isIncome) item.amountMinor else -item.amountMinor
                projections[item.accountId] = (projections[item.accountId] ?: 0L) + signed
                date = com.herbarium.app.domain.advanceRecurring(date, item.frequency, item.dayOfMonth)
            }
        }
        current.copy(
            balances = current.balances.map {
                it.copy(projectedMinor = projections[it.account.id] ?: 0L)
            },
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountsUiState())

    fun transfer(fromId: Long, toId: Long, amountMinor: Long, note: String) {
        viewModelScope.launch {
            val ok = container.accountsRepository.transfer(
                fromAccountId = fromId,
                toAccountId = toId,
                amountMinor = amountMinor,
                note = note,
                epochDay = Dates.todayEpochDay(),
            )
            _events.emit(
                if (ok) "Moved ${container.voice.action((fromId + toId).toInt())}"
                else "Choose two different accounts and an amount.",
            )
        }
    }

    fun adjust(accountId: Long, targetMinor: Long, note: String) {
        viewModelScope.launch {
            val ok = container.accountsRepository.adjust(accountId, targetMinor, note)
            _events.emit(
                if (ok) "Balance corrected. The ledger remembers why."
                else "That account is missing from the cabinet.",
            )
        }
    }

    fun setGiftCard(accountId: Long, last4: String) {
        viewModelScope.launch {
            container.accountsRepository.setGiftCardLast4(accountId, last4)
            _events.emit(if (last4.length == 4) "Gift card ending $last4 is now active." else "Gift card cleared.")
        }
    }

    fun addAccount(name: String, kind: String, openingMinor: Long, emoji: String, paletteIndex: Int) {
        if (name.isBlank()) {
            viewModelScope.launch { _events.emit("Name the new account first.") }
            return
        }
        viewModelScope.launch {
            container.accountsRepository.addAccount(name, kind, openingMinor, emoji, paletteIndex)
            _events.emit("A new account joins the shelf.")
        }
    }

    fun archiveAccount(accountId: Long, archived: Boolean) {
        viewModelScope.launch {
            container.accountsRepository.setArchived(accountId, archived)
            _events.emit(if (archived) "Account archived. Its history is safe." else "Account restored.")
        }
    }

    fun updateAccount(id: Long, name: String, kind: String, emoji: String, paletteIndex: Int) {
        viewModelScope.launch {
            container.accountsRepository.updateAccount(id, name, kind, emoji, paletteIndex)
            _events.emit("Account details saved.")
        }
    }
}
