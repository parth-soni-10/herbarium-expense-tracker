package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.AccountBalance
import com.herbarium.app.domain.AccountMath
import com.herbarium.app.domain.AccountMove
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
    val loading: Boolean = true,
) {
    val bankBalances: List<AccountBalance> get() = balances.filter { !it.account.isGiftCard }
    val giftCards: List<AccountBalance> get() = balances.filter { it.account.isGiftCard }
}

class AccountsViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events

    val state: StateFlow<AccountsUiState> = combine(
        container.accountsRepository.accounts,
        container.accountsRepository.moves,
        container.expenseRepository.expenses,
        container.settingsRepository.settings,
    ) { accounts, moves, expenses, settings ->
        val balances = AccountMath.balances(accounts, expenses, moves)
        val byId = accounts.associateBy { it.id }
        AccountsUiState(
            currency = settings.currency,
            accounts = accounts,
            balances = balances,
            totalMinor = AccountMath.total(balances),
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

    fun addAccount(name: String, kind: String, openingMinor: Long) {
        if (name.isBlank()) {
            viewModelScope.launch { _events.emit("Name the new account first.") }
            return
        }
        viewModelScope.launch {
            container.accountsRepository.addAccount(name, kind, openingMinor)
            _events.emit("A new account joins the shelf.")
        }
    }
}
