package com.herbarium.app.domain

import androidx.compose.runtime.Immutable
import com.herbarium.app.util.Dates
import kotlin.math.max

enum class AccountKind {
    BANK,
    SAVINGS,
    GIFT_CARD,
    CASH;

    companion object {
        fun from(raw: String): AccountKind = entries.firstOrNull { it.name == raw } ?: BANK
    }
}

@Immutable
data class Account(
    val id: Long,
    val name: String,
    val kind: AccountKind,
    val openingBalanceMinor: Long,
    val last4: String,
    val sortOrder: Int,
    val emoji: String = "🏦",
    val paletteIndex: Int = 0,
    val isArchived: Boolean = false,
) {
    val isGiftCard: Boolean get() = kind == AccountKind.GIFT_CARD
    val isBank: Boolean get() = kind == AccountKind.BANK
    val isCash: Boolean get() = kind == AccountKind.CASH
}

enum class MoveKind {
    TRANSFER,
    ADJUST;

    companion object {
        fun from(raw: String): MoveKind = entries.firstOrNull { it.name == raw } ?: TRANSFER
    }
}

@Immutable
data class AccountMove(
    val id: Long,
    val kind: MoveKind,
    val fromAccountId: Long,
    val toAccountId: Long,
    val amountMinor: Long,
    val note: String,
    val epochDay: Long,
    val createdAt: Long,
)

@Immutable
data class AccountBalance(
    val account: Account,
    val balanceMinor: Long,
    val loadedMinor: Long,
    val spentMinor: Long,
    val moveCount: Int,
    val projectedMinor: Long = 0L,
)

@Immutable
data class ExpenseSplit(
    val id: Long = 0L,
    val expenseId: Long,
    val accountId: Long,
    val amountMinor: Long,
)

/**
 * The account the app picks when none was used yet: the first one shown, not a seed id.
 * Zero when there is none, so a caller can still fall back to the file's own account.
 */
fun defaultAccountId(accounts: List<Account>): Long =
    accounts.firstOrNull { !it.isArchived }?.id ?: 0L

@Immutable
data class Recurring(
    val id: Long,
    val title: String,
    val amountMinor: Long,
    val categoryId: Long,
    val accountId: Long,
    val frequency: Frequency,
    val dayOfMonth: Int,
    val nextEpochDay: Long,
    val note: String,
    val isActive: Boolean,
    val createdAt: Long,
    val isIncome: Boolean = false,
) {
    fun isOverdue(today: Long): Boolean = isActive && nextEpochDay < today
    fun isDueSoon(today: Long, days: Int = 3): Boolean =
        isActive && nextEpochDay <= today + days
}

enum class Frequency(val label: String, val short: String) {
    DAILY("Every day", "Daily"),
    WEEKLY("Every week", "Weekly"),
    FORTNIGHTLY("Every two weeks", "2-weekly"),
    MONTHLY("Every month", "Monthly"),
    YEARLY("Every year", "Yearly");

    companion object {
        fun from(raw: String): Frequency = entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

/** Advance one occurrence, using the day-of-month anchor for month/year cadences. */
fun advanceRecurring(epochDay: Long, frequency: Frequency, dayOfMonth: Int): Long = when (frequency) {
    Frequency.DAILY -> epochDay + 1
    Frequency.WEEKLY -> epochDay + 7
    Frequency.FORTNIGHTLY -> epochDay + 14
    Frequency.MONTHLY -> addMonthClamped(epochDay, dayOfMonth)
    Frequency.YEARLY -> addYearClamped(epochDay, dayOfMonth)
}

/** Advance until the next occurrence is after [paidEpochDay]. */
fun advancePast(schedule: Recurring, paidEpochDay: Long): Long {
    var next = schedule.nextEpochDay
    var guard = 0
    while (next <= paidEpochDay && guard++ < 400) {
        next = advanceRecurring(next, schedule.frequency, schedule.dayOfMonth)
    }
    return next
}

private fun addMonthClamped(epochDay: Long, preferredDay: Int): Long {
    val c = Dates.civilFromDays(epochDay)
    var year = c[0]
    var month = c[1] + 1
    if (month > 12) {
        month = 1
        year += 1
    }
    val first = Dates.daysFromCivil(year, month, 1)
    val daysInMonth = (Dates.monthEndExclusive(first) - first).toInt()
    return Dates.daysFromCivil(year, month, preferredDay.coerceIn(1, max(1, daysInMonth)))
}

private fun addYearClamped(epochDay: Long, preferredDay: Int): Long {
    val c = Dates.civilFromDays(epochDay)
    val year = c[0] + 1
    val month = c[1]
    val first = Dates.daysFromCivil(year, month, 1)
    val daysInMonth = (Dates.monthEndExclusive(first) - first).toInt()
    return Dates.daysFromCivil(year, month, preferredDay.coerceIn(1, max(1, daysInMonth)))
}

/** The two kinds of row that can point at an account. */
enum class RefRow { ENTRY, MOVE }

/** A stored row that points at an account this ledger does not have. */
@Immutable
data class MissingAccountRef(
    val row: RefRow,
    val rowId: Long,
    val accountId: Long,
    val epochDay: Long,
    val amountMinor: Long,
)

object AccountMath {

    /**
     * Balances follow cents.: opening balance + transfers in - transfers out -
     * expenses booked to the account. A typed correction is an ADJUST move, so
     * the ledger stays the source of truth and the balance can never drift from
     * its history.
     */
    fun balances(
        accounts: List<Account>,
        expenses: List<Expense>,
        moves: List<AccountMove>,
        splits: List<ExpenseSplit> = emptyList(),
    ): List<AccountBalance> {
        val balance = HashMap<Long, Long>(accounts.size)
        val loaded = HashMap<Long, Long>(accounts.size)
        val spent = HashMap<Long, Long>(accounts.size)
        val moveCount = HashMap<Long, Int>(accounts.size)
        for (account in accounts) {
            balance[account.id] = account.openingBalanceMinor
        }
        for (move in moves) {
            if (move.fromAccountId > 0) {
                balance[move.fromAccountId] = (balance[move.fromAccountId] ?: 0) - move.amountMinor
                moveCount[move.fromAccountId] = (moveCount[move.fromAccountId] ?: 0) + 1
            }
            if (move.toAccountId > 0) {
                balance[move.toAccountId] = (balance[move.toAccountId] ?: 0) + move.amountMinor
                moveCount[move.toAccountId] = (moveCount[move.toAccountId] ?: 0) + 1
                val target = accounts.firstOrNull { it.id == move.toAccountId }
                if (target?.isGiftCard == true && move.kind == MoveKind.TRANSFER) {
                    loaded[target.id] = (loaded[target.id] ?: 0) + move.amountMinor
                }
            }
        }
        val splitsByExpense = splits.groupBy { it.expenseId }
        for (expense in expenses) {
            val legs = splitsByExpense[expense.id].orEmpty()
            val sign = if (expense.isIncome) 1L else -1L
            if (legs.isNotEmpty()) {
                for (leg in legs) {
                    applyExpenseLeg(
                        accounts, balance, spent, moveCount,
                        leg.accountId, leg.amountMinor * sign, expense.isIncome,
                    )
                }
            } else {
                applyExpenseLeg(
                    accounts, balance, spent, moveCount,
                    expense.accountId, expense.amountMinor * sign, expense.isIncome,
                )
            }
        }
        return accounts
            .sortedBy { it.sortOrder }
            .map { account ->
                AccountBalance(
                    account = account,
                    balanceMinor = balance[account.id] ?: account.openingBalanceMinor,
                    loadedMinor = loaded[account.id] ?: 0L,
                    spentMinor = spent[account.id] ?: 0L,
                    moveCount = moveCount[account.id] ?: 0,
                )
            }
    }

    private fun applyExpenseLeg(
        accounts: List<Account>,
        balance: MutableMap<Long, Long>,
        spent: MutableMap<Long, Long>,
        moveCount: MutableMap<Long, Int>,
        accountId: Long,
        signedMinor: Long,
        isIncome: Boolean,
    ) {
        balance[accountId] = (balance[accountId] ?: 0L) + signedMinor
        moveCount[accountId] = (moveCount[accountId] ?: 0) + 1
        if (!isIncome) {
            val target = accounts.firstOrNull { it.id == accountId }
            if (target?.isGiftCard == true) {
                spent[target.id] = (spent[target.id] ?: 0L) - signedMinor
            }
        }
    }

    fun total(balances: List<AccountBalance>): Long = balances.sumOf { it.balanceMinor }

    /**
     * The rows that point at an account that is gone. Such a row cannot enter any
     * balance, so it is reported by row instead of being dropped in silence. The
     * rest of the total is untouched.
     */
    fun missingAccountRefs(
        accounts: List<Account>,
        expenses: List<Expense>,
        moves: List<AccountMove>,
        splits: List<ExpenseSplit> = emptyList(),
    ): List<MissingAccountRef> {
        val known = accounts.mapTo(HashSet()) { it.id }
        val splitsByExpense = splits.groupBy { it.expenseId }
        val out = ArrayList<MissingAccountRef>()
        for (expense in expenses) {
            val legs = splitsByExpense[expense.id].orEmpty()
            if (legs.isEmpty()) {
                if (expense.accountId !in known) {
                    out += MissingAccountRef(
                        RefRow.ENTRY, expense.id, expense.accountId, expense.epochDay, expense.amountMinor,
                    )
                }
            } else {
                for (leg in legs) {
                    if (leg.accountId !in known) {
                        out += MissingAccountRef(
                            RefRow.ENTRY, expense.id, leg.accountId, expense.epochDay, leg.amountMinor,
                        )
                    }
                }
            }
        }
        for (move in moves) {
            if (move.fromAccountId > 0L && move.fromAccountId !in known) {
                out += MissingAccountRef(
                    RefRow.MOVE, move.id, move.fromAccountId, move.epochDay, move.amountMinor,
                )
            }
            if (move.toAccountId > 0L && move.toAccountId !in known) {
                out += MissingAccountRef(
                    RefRow.MOVE, move.id, move.toAccountId, move.epochDay, move.amountMinor,
                )
            }
        }
        return out.sortedWith(compareBy({ it.epochDay }, { it.rowId }))
    }

    /** The active four digits for a gift-card account, or "". */
    fun giftCardLabel(balance: AccountBalance): String =
        if (balance.account.isGiftCard && balance.account.last4.length == 4) {
            "•••• ${balance.account.last4}"
        } else {
            ""
        }
}
