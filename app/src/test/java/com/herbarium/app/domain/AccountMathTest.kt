package com.herbarium.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AccountMathTest {

    private val accounts = listOf(
        Account(id = 1L, name = "Bank", kind = AccountKind.BANK, openingBalanceMinor = 1_000L, last4 = "", sortOrder = 0),
        Account(id = 2L, name = "Cash", kind = AccountKind.CASH, openingBalanceMinor = 500L, last4 = "", sortOrder = 1),
    )

    private val expenses = listOf(
        // Good row: on account 1.
        Expense(id = 1L, amountMinor = 100L, categoryId = 1L, note = "", epochDay = 10L, createdAt = 0L, accountId = 1L),
        // Wrong row: account 9 is not in the ledger.
        Expense(id = 2L, amountMinor = 700L, categoryId = 1L, note = "", epochDay = 11L, createdAt = 0L, accountId = 9L),
    )

    private val moves = listOf(
        // Good transfer: 200 from 1 to 2.
        AccountMove(id = 1L, kind = MoveKind.TRANSFER, fromAccountId = 1L, toAccountId = 2L, amountMinor = 200L, note = "", epochDay = 12L, createdAt = 0L),
        // Wrong move: 50 from account 3, which is not in the ledger.
        AccountMove(id = 2L, kind = MoveKind.TRANSFER, fromAccountId = 3L, toAccountId = 1L, amountMinor = 50L, note = "", epochDay = 13L, createdAt = 0L),
    )

    @Test
    fun aRowOnAMissingAccountIsReportedByRow() {
        val missing = AccountMath.missingAccountRefs(accounts, expenses, moves)

        assertEquals(2, missing.size)
        assertEquals(RefRow.ENTRY, missing[0].row)
        assertEquals(2L, missing[0].rowId)
        assertEquals(9L, missing[0].accountId)
        assertEquals(11L, missing[0].epochDay)
        assertEquals(700L, missing[0].amountMinor)
        assertEquals(RefRow.MOVE, missing[1].row)
        assertEquals(2L, missing[1].rowId)
        assertEquals(3L, missing[1].accountId)
        assertEquals(50L, missing[1].amountMinor)
    }

    @Test
    fun theRestOfTheTotalStaysCorrect() {
        val balances = AccountMath.balances(accounts, expenses, moves)
        val byId = balances.associateBy { it.account.id }

        // 1,000 - 100 expense - 200 transfer + 50 transfer in
        assertEquals(750L, byId.getValue(1L).balanceMinor)
        // 500 + 200 transfer in
        assertEquals(700L, byId.getValue(2L).balanceMinor)
        assertEquals(1_450L, AccountMath.total(balances))
    }

    @Test
    fun aSplitLegOnAMissingAccountIsReportedToo() {
        val splitExpense = Expense(
            id = 3L, amountMinor = 400L, categoryId = 1L, note = "", epochDay = 14L, createdAt = 0L, accountId = 1L,
        )
        val splits = listOf(
            ExpenseSplit(id = 1L, expenseId = 3L, accountId = 1L, amountMinor = 300L),
            ExpenseSplit(id = 2L, expenseId = 3L, accountId = 8L, amountMinor = 100L),
        )

        val missing = AccountMath.missingAccountRefs(accounts, listOf(splitExpense), emptyList(), splits)

        assertEquals(1, missing.size)
        assertEquals(3L, missing[0].rowId)
        assertEquals(8L, missing[0].accountId)
        assertEquals(100L, missing[0].amountMinor)
    }

    @Test
    fun nothingIsReportedWhenEveryRowHasItsAccount() {
        assertEquals(
            emptyList<MissingAccountRef>(),
            AccountMath.missingAccountRefs(accounts, expenses.take(1), moves.take(1)),
        )
    }
}
