package com.herbarium.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.data.db.AccountEntity
import com.herbarium.app.data.db.CategoryEntity
import com.herbarium.app.data.db.ClaimEntity
import com.herbarium.app.data.db.CustomChallengeEntity
import com.herbarium.app.data.db.ExpenseEntity
import com.herbarium.app.data.db.ExpenseSplitEntity
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.data.db.PointEventEntity
import com.herbarium.app.data.db.RecurringEntity
import com.herbarium.app.data.db.UnlockEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun exportThenImportRestoresEveryTableAndMergeIsIdempotent() = runBlocking {
        val source = Room.inMemoryDatabaseBuilder(context, HerbariumDatabase::class.java).build()
        val destination = Room.inMemoryDatabaseBuilder(context, HerbariumDatabase::class.java).build()
        try {
            seed(source)
            val json = BackupRepository(source).exportJson()

            val first = BackupRepository(destination).importJson(json)
            assertEquals(10, first.total)
            assertEquals(10, first.added)
            assertEquals(0, first.skipped)

            val second = BackupRepository(destination).importJson(json)
            assertEquals(10, second.total)
            assertEquals(0, second.added)
            assertEquals(10, second.skipped)

            assertEquals(1, destination.categoryDao().all().size)
            assertEquals(1, destination.accountDao().all().size)
            assertEquals(1, destination.expenseDao().all().size)
            assertEquals(1, destination.splitDao().all().size)
            assertEquals(1, destination.recurringDao().all().size)
            assertEquals(1, destination.rewardDao().allPoints().size)
            assertEquals(1, destination.rewardDao().allUnlocks().size)
            assertEquals(1, destination.rewardDao().allClaims().size)
            assertEquals(1, destination.challengeDao().all().size)
            assertEquals(1, destination.accountMoveDao().all().size)

            val expense = destination.expenseDao().all().single()
            assertEquals(447L, expense.amountMinor)
            assertEquals(2L, expense.accountId)
            assertEquals(true, expense.isIncome)
            assertEquals("lunch note", expense.note)
        } finally {
            source.close()
            destination.close()
        }
    }

    @Test
    fun aRestoreWritesIntoTheAccountItStartedFrom() = runBlocking {
        val source = Room.inMemoryDatabaseBuilder(context, HerbariumDatabase::class.java).build()
        val destination = Room.inMemoryDatabaseBuilder(context, HerbariumDatabase::class.java).build()
        try {
            seedOneAccount(source)
            // The phone that starts the restore has its own account, here account 2.
            destination.accountDao().insert(
                AccountEntity(
                    id = 2,
                    name = "Revolut",
                    kind = "BANK",
                    sortOrder = 1,
                ),
            )
            val json = BackupRepository(source).exportJson()

            BackupRepository(destination).importJson(json, targetAccountId = 2)

            // The file carries account 1 and it is merged, yet nothing lands there.
            assertEquals(setOf(1L, 2L), destination.accountDao().all().map { it.id }.toSet())
            assertEquals(2L, destination.expenseDao().all().single().accountId)
            assertEquals(listOf(2L), destination.splitDao().all().map { it.accountId })
            assertEquals(2L, destination.recurringDao().all().single().accountId)
        } finally {
            source.close()
            destination.close()
        }
    }

    @Test
    fun aRestoreCountsTheRowsItCouldNotRead() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, HerbariumDatabase::class.java).build()
        try {
            val json = """
                {
                  "app": "Herbarium",
                  "version": 3,
                  "expenses": [
                    {"id": 1, "amount": 500, "category": 1, "note": "good", "epochDay": 20000, "createdAt": 1, "account": 1},
                    {"id": "not a number", "amount": 500, "category": 1, "note": "bad", "epochDay": 20000, "createdAt": 1, "account": 1}
                  ]
                }
            """.trimIndent()

            val result = BackupRepository(db).importJson(json)

            assertEquals(1, result.added)
            assertEquals(0, result.skipped)
            assertEquals(1, result.droppedTotal)
            assertEquals(mapOf("expenses" to 1), result.dropped)
            assertEquals(1, db.expenseDao().all().size)
        } finally {
            db.close()
        }
    }

    /** One account, one entry, one split and one bill, all under account 1. */
    private suspend fun seedOneAccount(db: HerbariumDatabase) {
        db.categoryDao().insert(
            CategoryEntity(
                id = 1,
                name = "Food",
                emoji = "🍲",
                paletteIndex = 0,
                budgetMinor = 0,
                sortOrder = 0,
                isCustom = false,
            ),
        )
        db.accountDao().insert(
            AccountEntity(id = 1, name = "AIB", kind = "BANK", sortOrder = 0),
        )
        db.expenseDao().insert(
            ExpenseEntity(
                id = 1,
                amountMinor = 1_000,
                categoryId = 1,
                note = "lunch",
                epochDay = 20_000,
                createdAt = 1_000,
                accountId = 1,
            ),
        )
        db.splitDao().insertAll(
            listOf(ExpenseSplitEntity(id = 1, expenseId = 1, accountId = 1, amountMinor = 1_000)),
        )
        db.recurringDao().insert(
            RecurringEntity(
                id = 1,
                title = "Lunch club",
                amountMinor = 1_000,
                categoryId = 1,
                accountId = 1,
                frequency = "MONTHLY",
                dayOfMonth = 1,
                nextEpochDay = 20_030,
                createdAt = 2_000,
            ),
        )
    }

    private suspend fun seed(db: HerbariumDatabase) {
        db.categoryDao().insert(
            CategoryEntity(
                id = 1,
                name = "Food",
                emoji = "🍲",
                paletteIndex = 0,
                budgetMinor = 900_000,
                sortOrder = 0,
                isCustom = false,
            ),
        )
        db.accountDao().insert(
            AccountEntity(
                id = 2,
                name = "Revolut",
                kind = "BANK",
                openingBalanceMinor = 10_000,
                last4 = "",
                sortOrder = 1,
                emoji = "🏦",
                paletteIndex = 1,
                isArchived = false,
            ),
        )
        db.accountMoveDao().insert(
            com.herbarium.app.data.db.AccountMoveEntity(
                id = 1,
                kind = "ADJUST",
                fromAccountId = 2,
                toAccountId = 2,
                amountMinor = 1_000,
                note = "correction",
                epochDay = 20_000,
                createdAt = 1_000,
            ),
        )
        db.expenseDao().insert(
            ExpenseEntity(
                id = 1,
                amountMinor = 447,
                categoryId = 1,
                note = "lunch note",
                epochDay = 20_000,
                createdAt = 2_000,
                accountId = 2,
                giftCardLast4 = "",
                isIncome = true,
            ),
        )
        db.splitDao().insertAll(
            listOf(ExpenseSplitEntity(id = 1, expenseId = 1, accountId = 2, amountMinor = 447)),
        )
        db.recurringDao().insert(
            RecurringEntity(
                id = 1,
                title = "Lunch club",
                amountMinor = 447,
                categoryId = 1,
                accountId = 2,
                frequency = "MONTHLY",
                dayOfMonth = 1,
                nextEpochDay = 20_030,
                note = "",
                isActive = true,
                createdAt = 3_000,
                isIncome = true,
            ),
        )
        db.rewardDao().insertPointsIgnore(
            listOf(PointEventEntity(id = 1, delta = 15, reason = "log", epochDay = 20_000, createdAt = 4_000)),
        )
        db.rewardDao().insertUnlock(
            UnlockEntity(key = "outfit:robe", kind = "OUTFIT", unlockedAt = 5_000),
        )
        db.rewardDao().insertClaim(
            ClaimEntity(id = "weekly-1", points = 60, claimedAt = 6_000),
        )
        db.challengeDao().insert(
            CustomChallengeEntity(
                id = 1,
                title = "No takeaway",
                description = "Stay under the cap",
                emoji = "🎯",
                kind = "CATEGORY_CAP",
                goal = 1,
                categoryId = 1,
                targetMinor = 50_000,
                startEpoch = 19_990,
                endEpoch = 20_020,
                reward = 100,
                createdAt = 7_000,
            ),
        )
    }
}
