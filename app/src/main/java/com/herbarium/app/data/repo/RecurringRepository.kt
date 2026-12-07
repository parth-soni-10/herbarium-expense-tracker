package com.herbarium.app.data.repo

import androidx.room.withTransaction
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.data.db.RecurringEntity
import com.herbarium.app.domain.Frequency
import com.herbarium.app.domain.Recurring
import com.herbarium.app.domain.advancePast
import com.herbarium.app.domain.advanceRecurring
import com.herbarium.app.domain.toDomain
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RecurringRepository(
    private val db: HerbariumDatabase,
    private val expenses: ExpenseRepository,
) {
    private val dao = db.recurringDao()

    val items: Flow<List<Recurring>> = dao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    suspend fun save(item: Recurring): Long = withContext(Dispatchers.IO) {
        val entity = RecurringEntity(
            id = item.id,
            title = item.title.trim().ifBlank { "Recurring payment" },
            amountMinor = item.amountMinor,
            categoryId = item.categoryId,
            accountId = item.accountId,
            frequency = item.frequency.name,
            dayOfMonth = item.dayOfMonth.coerceIn(1, 31),
            nextEpochDay = item.nextEpochDay,
            note = item.note.trim(),
            isActive = item.isActive,
            createdAt = if (item.createdAt > 0) item.createdAt else System.currentTimeMillis(),
        )
        if (item.id == 0L) dao.insert(entity) else {
            dao.update(entity)
            item.id
        }
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        dao.delete(id)
    }

    suspend fun skip(id: Long): Long? = withContext(Dispatchers.IO) {
        val item = dao.byId(id) ?: return@withContext null
        val next = advancePast(item.toDomain(), item.nextEpochDay)
        dao.update(item.copy(nextEpochDay = next))
        next
    }

    /**
     * Post the pending occurrence as an expense, then move the schedule past the
     * paid date. Returns the next due date when the expense was written.
     */
    suspend fun pay(id: Long): RecurringPayResult? = withContext(Dispatchers.IO) {
        val item = dao.byId(id) ?: return@withContext null
        val account = db.accountDao().byId(item.accountId)
        val result = expenses.save(
            id = 0L,
            amountMinor = item.amountMinor,
            categoryId = item.categoryId,
            note = item.note.ifBlank { item.title },
            epochDay = item.nextEpochDay,
            accountId = item.accountId,
            giftCardLast4 = account?.last4 ?: "",
        )
        if (result.id <= 0L) return@withContext null
        val next = advancePast(item.toDomain(), item.nextEpochDay)
        dao.update(item.copy(nextEpochDay = next))
        RecurringPayResult(
            title = item.title,
            amountMinor = item.amountMinor,
            paidEpochDay = item.nextEpochDay,
            nextEpochDay = next,
        )
    }

    /** Active schedules due within [days] (including overdue), for the reminder worker. */
    suspend fun dueSoon(today: Long = Dates.todayEpochDay(), days: Int = 3): List<Recurring> =
        withContext(Dispatchers.IO) {
            dao.all()
                .map { it.toDomain() }
                .filter { it.isActive && it.nextEpochDay <= today + days }
                .sortedBy { it.nextEpochDay }
        }

    suspend fun all(): List<Recurring> = withContext(Dispatchers.IO) {
        dao.all().map { it.toDomain() }
    }

    suspend fun clear() = withContext(Dispatchers.IO) { dao.clear() }
}

data class RecurringPayResult(
    val title: String,
    val amountMinor: Long,
    val paidEpochDay: Long,
    val nextEpochDay: Long,
)
