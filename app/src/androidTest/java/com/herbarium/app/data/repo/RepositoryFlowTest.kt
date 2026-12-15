package com.herbarium.app.data.repo

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.data.db.AccountEntity
import com.herbarium.app.data.db.CategoryEntity
import com.herbarium.app.data.db.CustomChallengeEntity
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.data.db.NotificationEntity
import com.herbarium.app.data.db.PointEventEntity
import com.herbarium.app.domain.Payment
import com.herbarium.app.domain.PaymentLeg
import com.herbarium.app.domain.Frequency
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.domain.Recurring
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepositoryFlowTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theFirstEntryBonusCountsTheLogReasonsByName() = runBlocking {
        val db = open()
        try {
            val day = 20_000L
            db.rewardDao().insertPointsIgnore(
                listOf(
                    PointEventEntity(id = 1, delta = 15, reason = "log", epochDay = day, createdAt = 1),
                    PointEventEntity(id = 2, delta = 10, reason = "log+daily", epochDay = day, createdAt = 2),
                    PointEventEntity(
                        id = 3,
                        delta = 60,
                        reason = "achievement:first_entry",
                        epochDay = day,
                        createdAt = 3,
                    ),
                ),
            )

            assertEquals(2, db.rewardDao().logCountOn(day, RewardCatalog.LOG_REASONS))
            assertEquals(0, db.rewardDao().logCountOn(day + 1, RewardCatalog.LOG_REASONS))
        } finally {
            db.close()
        }
    }

    @Test
    fun theAppOptsOutOfAndroidBackup() {
        val flags = context.applicationInfo.flags
        assertEquals("Android backup must stay off", 0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun splitExpenseDeleteUndoAndInboxRoundTrip() = runBlocking {
        val db = open()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            seed(db)
            val undo = UndoRepository(db)
            val expenses = ExpenseRepository(db, RewardRepository(db, scope), undo)
            val inbox = db.notificationDao()

            val saved = expenses.save(
                id = 0,
                amountMinor = 1_000,
                categoryId = 1,
                note = "shared lunch",
                epochDay = 20_000,
                accountId = 1,
                payment = Payment.of(
                    totalMinor = 1_000,
                    legs = listOf(
                        PaymentLeg(accountId = 1, amountMinor = 600),
                        PaymentLeg(accountId = 2, amountMinor = 400),
                    ),
                )!!,
            )
            assertTrue(saved.isNew)
            assertEquals(2, expenses.splitsFor(saved.id).size)
            assertEquals(1_000L, expenses.splitsFor(saved.id).sumOf { it.amountMinor })

            expenses.delete(saved.id)
            assertNull(expenses.byId(saved.id))
            assertNotNull(undo.undo())
            assertNotNull(expenses.byId(saved.id))
            assertEquals(2, expenses.splitsFor(saved.id).size)

            inbox.insert(NotificationEntity(title = "A note", body = "Body", kind = "note", createdAt = 1))
            assertEquals(1, inbox.observeUnread().first())
            inbox.markAllRead(2)
            assertEquals(0, inbox.observeUnread().first())

            val extraId = inbox.insert(
                NotificationEntity(title = "Another note", body = "Body", kind = "note", createdAt = 3),
            )
            assertEquals(2, inbox.observeAll().first().size)
            inbox.deleteById(extraId)
            assertEquals(1, inbox.observeAll().first().size)
            assertTrue(inbox.observeAll().first().none { it.id == extraId })
            inbox.clear()
            assertTrue(inbox.observeAll().first().isEmpty())
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test
    fun payingRecurringWritesEntryAndUndoRestoresNextDate() = runBlocking {
        val db = open()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            seed(db)
            val undo = UndoRepository(db)
            val expenses = ExpenseRepository(db, RewardRepository(db, scope), undo)
            val recurring = RecurringRepository(db, expenses, undo)

            val next = 20_000L
            val id = recurring.save(
                Recurring(
                    id = 0,
                    title = "Rent",
                    amountMinor = 85_000,
                    categoryId = 1,
                    accountId = 1,
                    frequency = Frequency.MONTHLY,
                    dayOfMonth = 1,
                    nextEpochDay = next,
                    note = "",
                    isActive = true,
                    createdAt = 1_000,
                ),
            )
            val paid = recurring.pay(id)
            assertNotNull(paid)
            assertNotNull(expenses.byId(paid!!.entryId))
            assertEquals(85_000L, expenses.byId(paid.entryId)?.amountMinor)

            assertNotNull(undo.undo())
            assertNull(expenses.byId(paid.entryId))
            assertEquals(next, recurring.all().single().nextEpochDay)
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test
    fun deletingADrawerMovesItsRecordsAndKeepsTheLastOne() = runBlocking {
        val db = open()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            seed(db)
            db.categoryDao().insert(
                CategoryEntity(
                    id = 8,
                    name = "Other",
                    emoji = "🫙",
                    paletteIndex = 7,
                    budgetMinor = 100_000,
                    sortOrder = 1,
                    isCustom = false,
                ),
            )
            val undo = UndoRepository(db)
            val expenses = ExpenseRepository(db, RewardRepository(db, scope), undo)
            val recurring = RecurringRepository(db, expenses, undo)

            val saved = expenses.save(
                id = 0,
                amountMinor = 1_000,
                categoryId = 1,
                note = "moves with the drawer",
                epochDay = 20_000,
            )
            recurring.save(
                Recurring(
                    id = 0,
                    title = "Rent",
                    amountMinor = 85_000,
                    categoryId = 1,
                    accountId = 1,
                    frequency = Frequency.MONTHLY,
                    dayOfMonth = 1,
                    nextEpochDay = 20_000,
                    note = "",
                    isActive = true,
                    createdAt = 1_000,
                ),
            )
            db.challengeDao().insert(
                CustomChallengeEntity(
                    title = "Cap the drawer",
                    description = "",
                    emoji = "🎯",
                    kind = "CATEGORY_CAP",
                    goal = 1,
                    categoryId = 1,
                    targetMinor = 50_000,
                    startEpoch = 19_000,
                    endEpoch = 30_000,
                    reward = 100,
                    createdAt = 1_000,
                ),
            )

            assertEquals("Other", expenses.deleteCategory(1))
            assertEquals(8L, expenses.byId(saved.id)?.categoryId)
            assertEquals(8L, recurring.all().single().categoryId)
            assertEquals(8L, db.challengeDao().all().single().categoryId)

            assertNull(expenses.deleteCategory(8))
            assertEquals(1, db.categoryDao().count())
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test
    fun restoringADefaultDrawerKeepsRecordsInPlace() = runBlocking {
        val db = open()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            seed(db)
            db.categoryDao().insert(
                CategoryEntity(
                    id = 8,
                    name = "Other",
                    emoji = "🫙",
                    paletteIndex = 7,
                    budgetMinor = 100_000,
                    sortOrder = 1,
                    isCustom = false,
                ),
            )
            val expenses = ExpenseRepository(db, RewardRepository(db, scope), UndoRepository(db))
            val saved = expenses.save(
                id = 0,
                amountMinor = 1_000,
                categoryId = 1,
                note = "stays in Other",
                epochDay = 20_000,
            )

            assertEquals("Other", expenses.deleteCategory(1))
            assertEquals(8L, expenses.byId(saved.id)?.categoryId)

            val restored = expenses.restoreDefaultDrawers()
            assertEquals(7, restored.size)
            assertEquals("Food", restored.first())
            val food = db.categoryDao().byId(1)
            assertNotNull(food)
            assertEquals(900_000L, food!!.budgetMinor)
            assertEquals(8L, expenses.byId(saved.id)?.categoryId)
            assertTrue(expenses.restoreDefaultDrawers().isEmpty())
            assertEquals(8, db.categoryDao().count())
        } finally {
            scope.cancel()
            db.close()
        }
    }

    private fun open(): HerbariumDatabase =
        Room.inMemoryDatabaseBuilder(context, HerbariumDatabase::class.java).build()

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
        db.accountDao().insertAllIgnore(
            listOf(
                AccountEntity(1, "AIB", "BANK", 0, "", 0, "🏦", 1),
                AccountEntity(2, "Revolut", "BANK", 0, "", 1, "💳", 0),
            ),
        )
    }
}
