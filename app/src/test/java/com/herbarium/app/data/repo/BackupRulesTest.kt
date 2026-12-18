package com.herbarium.app.data.repo

import com.herbarium.app.data.db.ExpenseSplitEntity
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRulesTest {

    @Test
    fun newerBackupVersionIsRejectedAndSupportedVersionsPass() {
        requireSupportedBackupVersion(JSONObject("""{"app":"Herbarium","version":3}"""))
        requireSupportedBackupVersion(JSONObject("""{"app":"Herbarium"}"""))
        assertThrows(IllegalArgumentException::class.java) {
            requireSupportedBackupVersion(JSONObject("""{"app":"Herbarium","version":4}"""))
        }
    }

    @Test
    fun moveAccountsAreRemappedOnlyWhenPositive() {
        val mapped = { id: Long -> if (id == 7L) 1L else id }
        assertEquals(1L, remapMoveAccount(7L, mapped))
        assertEquals(0L, remapMoveAccount(0L, mapped))
        assertEquals(2L, remapMoveAccount(2L, mapped))
    }

    @Test
    fun aGoodSplitGroupThatAddsUpToItsExpenseIsImported() {
        val plan = planSplitImport(
            splits = listOf(
                ExpenseSplitEntity(id = 1, expenseId = 10, accountId = 1, amountMinor = 600),
                ExpenseSplitEntity(id = 2, expenseId = 10, accountId = 2, amountMinor = 400),
            ),
            existingSplitIds = emptySet(),
            existingSplits = emptyList(),
            expenseAmounts = mapOf(10L to 1_000L),
        )
        assertEquals(2, plan.accepted.size)
        assertEquals(0, plan.skipped)
        assertEquals(0, plan.dropped)
    }

    @Test
    fun aSingleLegBackupThatMatchesTheTotalStillImports() {
        val plan = planSplitImport(
            splits = listOf(ExpenseSplitEntity(id = 1, expenseId = 10, accountId = 1, amountMinor = 1_000)),
            existingSplitIds = emptySet(),
            existingSplits = emptyList(),
            expenseAmounts = mapOf(10L to 1_000L),
        )
        assertEquals(1, plan.accepted.size)
    }

    @Test
    fun aSplitForAMissingExpenseIsDropped() {
        val plan = planSplitImport(
            splits = listOf(ExpenseSplitEntity(id = 1, expenseId = 99, accountId = 1, amountMinor = 1_000)),
            existingSplitIds = emptySet(),
            existingSplits = emptyList(),
            expenseAmounts = mapOf(10L to 1_000L),
        )
        assertTrue(plan.accepted.isEmpty())
        assertEquals(1, plan.dropped)
    }

    @Test
    fun aSplitGroupWithTheWrongTotalIsDropped() {
        val plan = planSplitImport(
            splits = listOf(
                ExpenseSplitEntity(id = 1, expenseId = 10, accountId = 1, amountMinor = 600),
                ExpenseSplitEntity(id = 2, expenseId = 10, accountId = 2, amountMinor = 300),
            ),
            existingSplitIds = emptySet(),
            existingSplits = emptyList(),
            expenseAmounts = mapOf(10L to 1_000L),
        )
        assertTrue(plan.accepted.isEmpty())
        assertEquals(2, plan.dropped)
    }

    @Test
    fun aSplitThatWouldPushAnExistingSplitSetPastTheTotalIsDropped() {
        val existing = listOf(ExpenseSplitEntity(id = 5, expenseId = 10, accountId = 1, amountMinor = 1_000))
        val plan = planSplitImport(
            splits = listOf(ExpenseSplitEntity(id = 1, expenseId = 10, accountId = 2, amountMinor = 400)),
            existingSplitIds = setOf(5L),
            existingSplits = existing,
            expenseAmounts = mapOf(10L to 1_000L),
        )
        assertTrue(plan.accepted.isEmpty())
        assertEquals(1, plan.dropped)
    }

    @Test
    fun anExistingSplitIdIsSkippedAndNotAddedAgain() {
        val plan = planSplitImport(
            splits = listOf(ExpenseSplitEntity(id = 5, expenseId = 10, accountId = 1, amountMinor = 1_000)),
            existingSplitIds = setOf(5L),
            existingSplits = listOf(ExpenseSplitEntity(id = 5, expenseId = 10, accountId = 1, amountMinor = 1_000)),
            expenseAmounts = mapOf(10L to 1_000L),
        )
        assertTrue(plan.accepted.isEmpty())
        assertEquals(1, plan.skipped)
        assertEquals(0, plan.dropped)
    }
}
