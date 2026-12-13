package com.herbarium.app.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herbarium.app.data.db.AccountEntity
import com.herbarium.app.data.db.CategoryEntity
import com.herbarium.app.data.db.HerbariumDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CsvMergeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aCsvAddsItsRowsOnceAndKeepsIncome() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, HerbariumDatabase::class.java).build()
        try {
            db.categoryDao().insert(
                CategoryEntity(
                    id = 1, name = "Food", emoji = "🍲", paletteIndex = 0,
                    budgetMinor = 0, sortOrder = 0, isCustom = false,
                ),
            )
            db.categoryDao().insert(
                CategoryEntity(
                    id = 8, name = "Other", emoji = "🫙", paletteIndex = 7,
                    budgetMinor = 0, sortOrder = 7, isCustom = false,
                ),
            )
            db.accountDao().insert(AccountEntity(id = 1, name = "AIB", kind = "BANK", sortOrder = 0))
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val repo = ExpenseRepository(db, RewardRepository(db, scope), UndoRepository(db))

            val csv = CsvExporter.HEADER + "\n" +
                "2026-12-12,Food,12.50,INR,lunch,0\n" +
                "2026-12-12,Salary,900.00,INR,payday,1\n" +
                "2026-12-12,Gone,3.00,INR,mystery,0\n"
            val entries = CsvImporter().parse(csv)

            val first = repo.importCsv(entries, accountId = 1)
            assertEquals(3, first.added)
            assertEquals(0, first.skipped)

            val rows = db.expenseDao().all()
            assertEquals(3, rows.size)
            assertEquals(1, rows.count { it.isIncome })
            assertEquals(setOf(1L, 8L), rows.map { it.categoryId }.toSet())
            assertEquals(setOf(1L), rows.map { it.accountId }.toSet())

            val second = repo.importCsv(entries, accountId = 1)
            assertEquals(0, second.added)
            assertEquals(3, second.skipped)
            assertEquals(3, db.expenseDao().all().size)
        } finally {
            db.close()
        }
    }
}
