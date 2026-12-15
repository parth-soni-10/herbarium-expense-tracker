package com.herbarium.app.data.repo

import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.data.db.RecurringEntity
import com.herbarium.app.domain.Recurring
import com.herbarium.app.domain.advancePast
import com.herbarium.app.domain.advanceRecurring
import com.herbarium.app.data.db.toDomain
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RecurringRepository(
    private val db: HerbariumDatabase,
    private val expenses: ExpenseRepository,
    private val undo: UndoRepository,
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
            isIncome = item.isIncome,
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
        val oldNext = item.nextEpochDay
        val next = advancePast(item.toDomain(), item.nextEpochDay)
        dao.update(item.copy(nextEpochDay = next))
        undo.recordRecurringSkip(id, oldNext)
        next
    }

    /**
     * Post the pending occurrence as an expense, then move the schedule past the
     * paid date. Returns the next due date when the expense was written.
     */
    suspend fun pay(id: Long): RecurringPayResult? = withContext(Dispatchers.IO) {
        val item = dao.byId(id) ?: return@withContext null
        val account = db.accountDao().byId(item.accountId)
        // A schedule may be dated ahead; the entry it writes must not sit in the future.
        val paidDay = minOf(item.nextEpochDay, Dates.todayEpochDay())
        val result = expenses.save(
            id = 0L,
            amountMinor = item.amountMinor,
            categoryId = item.categoryId,
            note = item.note.ifBlank { item.title },
            epochDay = paidDay,
            accountId = item.accountId,
            giftCardLast4 = account?.last4 ?: "",
            isIncome = item.isIncome,
        )
        if (result.id <= 0L) return@withContext null
        val next = advancePast(item.toDomain(), item.nextEpochDay)
        val oldNext = item.nextEpochDay
        dao.update(item.copy(nextEpochDay = next))
        undo.recordRecurringPaid(result.id, id, oldNext)
        RecurringPayResult(
            title = item.title,
            amountMinor = item.amountMinor,
            paidEpochDay = paidDay,
            nextEpochDay = next,
            entryId = result.id,
        )
    }

    /** Net recurring amount landing on each account in the next [horizonDays]. */
    suspend fun projections(
        today: Long = Dates.todayEpochDay(),
        horizonDays: Int = 30,
    ): Map<Long, Long> = withContext(Dispatchers.IO) {
        val result = HashMap<Long, Long>()
        for (item in dao.all().map { it.toDomain() }) {
            if (!item.isActive) continue
            var date = item.nextEpochDay
            var guard = 0
            while (date <= today + horizonDays && guard++ < 400) {
                val signed = if (item.isIncome) item.amountMinor else -item.amountMinor
                result[item.accountId] = (result[item.accountId] ?: 0L) + signed
                date = advanceRecurring(date, item.frequency, item.dayOfMonth)
            }
        }
        result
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
    val entryId: Long,
)
