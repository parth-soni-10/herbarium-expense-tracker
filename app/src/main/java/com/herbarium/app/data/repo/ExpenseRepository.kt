package com.herbarium.app.data.repo

import androidx.room.withTransaction
import com.herbarium.app.data.db.ExpenseEntity
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.Expense
import com.herbarium.app.domain.toDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class SaveResult(val id: Long, val isNew: Boolean)

class ExpenseRepository(
    private val db: HerbariumDatabase,
    private val rewards: RewardRepository,
) {
    private val expenseDao = db.expenseDao()
    private val categoryDao = db.categoryDao()

    val expenses: Flow<List<Expense>> = expenseDao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val categories: Flow<List<Category>> = categoryDao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    suspend fun save(
        id: Long,
        amountMinor: Long,
        categoryId: Long,
        note: String,
        epochDay: Long,
        accountId: Long = 1L,
        giftCardLast4: String = "",
    ): SaveResult = withContext(Dispatchers.IO) {
        if (amountMinor <= 0 || categoryId <= 0) return@withContext SaveResult(0, false)
        val now = System.currentTimeMillis()
        if (id == 0L) {
            val firstOfDay = db.rewardDao().logCountOn(epochDay) == 0
            val newId = expenseDao.insert(
                ExpenseEntity(
                    amountMinor = amountMinor,
                    categoryId = categoryId,
                    note = note.trim(),
                    epochDay = epochDay,
                    createdAt = now,
                    accountId = accountId.coerceAtLeast(1L),
                    giftCardLast4 = giftCardLast4.take(4),
                ),
            )
            rewards.awardForLog(epochDay, firstOfDay)
            SaveResult(newId, true)
        } else {
            val existing = expenseDao.byId(id) ?: return@withContext SaveResult(0, false)
            expenseDao.update(
                existing.copy(
                    amountMinor = amountMinor,
                    categoryId = categoryId,
                    note = note.trim(),
                    epochDay = epochDay,
                    accountId = accountId.coerceAtLeast(1L),
                    giftCardLast4 = giftCardLast4.take(4),
                ),
            )
            SaveResult(id, false)
        }
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        expenseDao.deleteById(id)
    }

    suspend fun byId(id: Long): Expense? = withContext(Dispatchers.IO) {
        expenseDao.byId(id)?.toDomain()
    }

    suspend fun allForExport(): List<Expense> = withContext(Dispatchers.IO) {
        expenseDao.all().map { it.toDomain() }
    }

    suspend fun setBudget(categoryId: Long, budgetMinor: Long) = withContext(Dispatchers.IO) {
        val existing = categoryDao.byId(categoryId) ?: return@withContext
        categoryDao.update(existing.copy(budgetMinor = budgetMinor.coerceAtLeast(0)))
    }

    suspend fun addCategory(name: String, emoji: String, budgetMinor: Long, paletteIndex: Int): Long =
        withContext(Dispatchers.IO) {
            val order = categoryDao.maxSortOrder() + 1
            categoryDao.insert(
                com.herbarium.app.data.db.CategoryEntity(
                    name = name.trim(),
                    emoji = emoji.ifBlank { "🌿" },
                    paletteIndex = paletteIndex.mod(8),
                    budgetMinor = budgetMinor.coerceAtLeast(0),
                    sortOrder = order,
                    isCustom = true,
                ),
            )
        }

    suspend fun deleteCategory(categoryId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            categoryDao.moveExpenses(categoryId, 8L)
            categoryDao.deleteCustom(categoryId)
        }
    }

    suspend fun seedSamples(today: Long) = withContext(Dispatchers.IO) {
        val templates = listOf(
            Triple(1L, 18_000L, "Lunch at the noodle stall"),
            Triple(2L, 4_500L, "Bus to the market"),
            Triple(1L, 32_000L, "Dumplings with Mei"),
            Triple(4L, 120_000L, "Lantern oil bill"),
            Triple(5L, 15_000L, "Tea house with friends"),
            Triple(3L, 68_000L, "New hair ribbon"),
            Triple(1L, 23_500L, "Market peaches"),
            Triple(6L, 40_000L, "Herbal cough syrup"),
            Triple(2L, 9_000L, "Night carriage home"),
            Triple(7L, 150_000L, "Into the savings jar"),
            Triple(8L, 6_000L, "A small mystery"),
            Triple(1L, 27_000L, "Hot pot for one"),
            Triple(3L, 45_000L, "Paper and ink"),
            Triple(5L, 8_000L, "Lantern festival ticket"),
        )
        val rows = ArrayList<ExpenseEntity>(56)
        var createdAt = System.currentTimeMillis()
        for (offset in 0..27) {
            if (offset in setOf(2, 7, 13, 21)) continue
            val count = if (offset % 5 == 0) 2 else 1
            for (i in 0 until count) {
                val template = templates[(offset * 3 + i) % templates.size]
                val day = today - offset
                rows += ExpenseEntity(
                    amountMinor = template.second + (offset % 4) * 1_200L,
                    categoryId = template.first,
                    note = template.third,
                    epochDay = day,
                    createdAt = createdAt,
                )
                createdAt -= 61_000L
            }
        }
        expenseDao.insertAll(rows)
        rows.size
    }

    suspend fun clearExpenses() = withContext(Dispatchers.IO) { expenseDao.clear() }

    suspend fun categoriesNow(): List<Category> = withContext(Dispatchers.IO) {
        categoryDao.all().map { it.toDomain() }
    }
}
