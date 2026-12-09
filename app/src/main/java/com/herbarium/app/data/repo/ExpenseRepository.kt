package com.herbarium.app.data.repo

import androidx.room.withTransaction
import com.herbarium.app.data.db.CategoryEntity
import com.herbarium.app.data.db.ExpenseEntity
import com.herbarium.app.data.db.ExpenseSplitEntity
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.missingDefaultDrawers
import com.herbarium.app.domain.Expense
import com.herbarium.app.domain.ExpenseSplit
import com.herbarium.app.domain.newHomeFor
import com.herbarium.app.domain.toDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class SaveResult(
    val id: Long,
    val isNew: Boolean,
    val previous: Expense? = null,
    val previousSplits: List<ExpenseSplit> = emptyList(),
)

class ExpenseRepository(
    private val db: HerbariumDatabase,
    private val rewards: RewardRepository,
    private val undo: UndoRepository,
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
        isIncome: Boolean = false,
        splits: List<ExpenseSplit> = emptyList(),
    ): SaveResult = withContext(Dispatchers.IO) {
        if (amountMinor <= 0 || categoryId <= 0) return@withContext SaveResult(0, false)
        val now = System.currentTimeMillis()
        val cleanSplits = splits.filter { it.amountMinor > 0 && it.accountId > 0 }
        if (id == 0L) {
            val firstOfDay = db.rewardDao().logCountOn(epochDay) == 0
            val result = db.withTransaction {
                val newId = expenseDao.insert(
                    ExpenseEntity(
                        amountMinor = amountMinor,
                        categoryId = categoryId,
                        note = note.trim(),
                        epochDay = epochDay,
                        createdAt = now,
                        accountId = (cleanSplits.firstOrNull()?.accountId ?: accountId).coerceAtLeast(1L),
                        giftCardLast4 = giftCardLast4.take(4),
                        isIncome = isIncome,
                    ),
                )
                if (cleanSplits.isNotEmpty()) {
                    db.splitDao().insertAll(
                        cleanSplits.map {
                            ExpenseSplitEntity(
                                expenseId = newId,
                                accountId = it.accountId,
                                amountMinor = it.amountMinor,
                            )
                        },
                    )
                }
                SaveResult(newId, true)
            }
            if (!isIncome) rewards.awardForLog(epochDay, firstOfDay)
            result
        } else {
            val existing = expenseDao.byId(id) ?: return@withContext SaveResult(0, false)
            val previousSplits = db.splitDao().byExpense(id)
            db.withTransaction {
                expenseDao.update(
                    existing.copy(
                        amountMinor = amountMinor,
                        categoryId = categoryId,
                        note = note.trim(),
                        epochDay = epochDay,
                        accountId = (cleanSplits.firstOrNull()?.accountId ?: accountId).coerceAtLeast(1L),
                        giftCardLast4 = giftCardLast4.take(4),
                        isIncome = isIncome,
                    ),
                )
                db.splitDao().deleteByExpense(id)
                if (cleanSplits.isNotEmpty()) {
                    db.splitDao().insertAll(
                        cleanSplits.map {
                            ExpenseSplitEntity(
                                expenseId = id,
                                accountId = it.accountId,
                                amountMinor = it.amountMinor,
                            )
                        },
                    )
                }
            }
            undo.recordExpenseEdit(existing, previousSplits)
            SaveResult(
                id = id,
                isNew = false,
                previous = existing.toDomain(),
                previousSplits = previousSplits.map { com.herbarium.app.domain.ExpenseSplit(it.id, it.expenseId, it.accountId, it.amountMinor) },
            )
        }
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        val expense = expenseDao.byId(id) ?: return@withContext
        undo.recordExpenseDelete(expense)
        expenseDao.deleteById(id)
        db.splitDao().deleteByExpense(id)
    }

    suspend fun byId(id: Long): Expense? = withContext(Dispatchers.IO) {
        expenseDao.byId(id)?.toDomain()
    }

    suspend fun splitsFor(expenseId: Long): List<ExpenseSplit> = withContext(Dispatchers.IO) {
        db.splitDao().byExpense(expenseId).map {
            ExpenseSplit(it.id, it.expenseId, it.accountId, it.amountMinor)
        }
    }

    suspend fun allForExport(): List<Expense> = withContext(Dispatchers.IO) {
        expenseDao.all().map { it.toDomain() }
    }

    suspend fun setBudget(categoryId: Long, budgetMinor: Long) = withContext(Dispatchers.IO) {
        val existing = categoryDao.byId(categoryId) ?: return@withContext
        categoryDao.update(existing.copy(budgetMinor = budgetMinor.coerceAtLeast(0)))
    }

    suspend fun addCategory(
        name: String,
        emoji: String,
        budgetMinor: Long,
        paletteIndex: Int,
    ): Long = withContext(Dispatchers.IO) {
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

    /**
     * Puts back any of the eight default drawers that are gone. Records do not move:
     * whatever was tucked elsewhere after a delete stays there.
     */
    suspend fun restoreDefaultDrawers(): List<String> = withContext(Dispatchers.IO) {
        db.withTransaction {
            val missing = missingDefaultDrawers(categoryDao.all().mapTo(HashSet()) { it.id })
            if (missing.isEmpty()) return@withTransaction emptyList()
            categoryDao.insertAllIgnore(
                missing.map { drawer ->
                    CategoryEntity(
                        id = drawer.id,
                        name = drawer.name,
                        emoji = drawer.emoji,
                        paletteIndex = drawer.paletteIndex,
                        budgetMinor = drawer.budgetMinor,
                        sortOrder = drawer.sortOrder,
                        isCustom = false,
                    )
                },
            )
            missing.map { it.name }
        }
    }

    /**
     * Removes any drawer and moves everything that pointed at it to another one.
     * Returns the name of that new home, or null when it is the only drawer left.
     */
    suspend fun deleteCategory(categoryId: Long): String? = withContext(Dispatchers.IO) {
        db.withTransaction {
            val all = categoryDao.all().map { it.toDomain() }
            if (all.size <= 1) return@withTransaction null
            val target = newHomeFor(all, categoryId) ?: return@withTransaction null
            categoryDao.moveExpenses(categoryId, target.id)
            db.recurringDao().moveCategory(categoryId, target.id)
            db.challengeDao().moveCategory(categoryId, target.id)
            categoryDao.delete(categoryId)
            target.name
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

    suspend fun clearExpenses() = withContext(Dispatchers.IO) {
        db.splitDao().clear()
        expenseDao.clear()
    }

    suspend fun categoriesNow(): List<Category> = withContext(Dispatchers.IO) {
        categoryDao.all().map { it.toDomain() }
    }
}
