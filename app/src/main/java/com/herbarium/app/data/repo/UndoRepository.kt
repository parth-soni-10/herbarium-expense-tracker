package com.herbarium.app.data.repo

import androidx.room.withTransaction
import com.herbarium.app.data.db.ExpenseEntity
import com.herbarium.app.data.db.ExpenseSplitEntity
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.data.db.UndoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A reload-safe, last-20 undo journal, modelled on cents.' `trackAction`. */
class UndoRepository(private val db: HerbariumDatabase) {

    private val dao = db.undoDao()

    val latest: Flow<UndoEntity?> = dao.observeLatest()

    suspend fun recordExpenseDelete(expense: ExpenseEntity): Long = withContext(Dispatchers.IO) {
        val splits = db.splitDao().byExpense(expense.id)
        val payload = JSONObject().apply {
            put("expense", expenseJson(expense))
            put("splits", splitsJson(splits))
        }
        push("DELETE_EXPENSE", "Entry removed", payload.toString())
    }

    suspend fun recordExpenseEdit(
        previous: ExpenseEntity,
        previousSplits: List<ExpenseSplitEntity>,
    ): Long = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("expense", expenseJson(previous))
            put("splits", splitsJson(previousSplits))
        }
        push("EDIT_EXPENSE", "Entry edited", payload.toString())
    }

    suspend fun recordMoveDelete(moveId: Long, label: String = "Transfer removed"): Long =
        withContext(Dispatchers.IO) {
            val move = db.accountMoveDao().all().firstOrNull { it.id == moveId } ?: return@withContext 0L
            val payload = JSONObject().apply {
                put("id", move.id)
                put("kind", move.kind)
                put("from", move.fromAccountId)
                put("to", move.toAccountId)
                put("amount", move.amountMinor)
                put("note", move.note)
                put("epochDay", move.epochDay)
                put("createdAt", move.createdAt)
            }
            push("DELETE_MOVE", label, payload.toString())
        }

    suspend fun recordRecurringPaid(entryId: Long, recurringId: Long, oldNext: Long): Long =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("entryId", entryId)
                put("recurringId", recurringId)
                put("oldNext", oldNext)
            }
            push("RECURRING_PAID", "Bill marked paid", payload.toString())
        }

    suspend fun recordRecurringSkip(recurringId: Long, oldNext: Long): Long =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("recurringId", recurringId)
                put("oldNext", oldNext)
            }
            push("RECURRING_SKIP", "Bill skipped", payload.toString())
        }

    private suspend fun push(kind: String, label: String, payload: String): Long {
        val id = dao.insert(UndoEntity(kind = kind, label = label, payload = payload, createdAt = System.currentTimeMillis()))
        dao.trim()
        return id
    }

    /**
     * Returns the label that was undone, or null when the journal is empty.
     * Throws when the restore fails: the transaction rolls back, the row stays,
     * and a second tap can try again instead of a lost restore reading as done.
     */
    suspend fun undo(): String? = withContext(Dispatchers.IO) {
        val action = dao.latest() ?: return@withContext null
        db.withTransaction {
            apply(action)
            dao.delete(action.id)
        }
        action.label
    }

    private suspend fun apply(action: UndoEntity) {
        val payload = JSONObject(action.payload)
        when (action.kind) {
            "DELETE_EXPENSE" -> {
                val expense = expenseFromJson(payload.getJSONObject("expense"))
                db.expenseDao().insertAll(listOf(expense))
                db.splitDao().insertAll(
                    splitsFromJson(payload.optJSONArray("splits")).map { it.copy(expenseId = expense.id) },
                )
            }
            "EDIT_EXPENSE" -> {
                val expense = expenseFromJson(payload.getJSONObject("expense"))
                db.expenseDao().update(expense)
                db.splitDao().deleteByExpense(expense.id)
                db.splitDao().insertAll(
                    splitsFromJson(payload.optJSONArray("splits")).map { it.copy(expenseId = expense.id) },
                )
            }
            "DELETE_MOVE" -> {
                db.accountMoveDao().insert(
                    com.herbarium.app.data.db.AccountMoveEntity(
                        id = payload.getLong("id"),
                        kind = payload.getString("kind"),
                        fromAccountId = payload.getLong("from"),
                        toAccountId = payload.getLong("to"),
                        amountMinor = payload.getLong("amount"),
                        note = payload.optString("note"),
                        epochDay = payload.getLong("epochDay"),
                        createdAt = payload.optLong("createdAt", System.currentTimeMillis()),
                    ),
                )
            }
            "RECURRING_PAID" -> {
                db.expenseDao().deleteById(payload.getLong("entryId"))
                val rec = db.recurringDao().byId(payload.getLong("recurringId"))
                if (rec != null) db.recurringDao().update(rec.copy(nextEpochDay = payload.getLong("oldNext")))
            }
            "RECURRING_SKIP" -> {
                val rec = db.recurringDao().byId(payload.getLong("recurringId"))
                if (rec != null) db.recurringDao().update(rec.copy(nextEpochDay = payload.getLong("oldNext")))
            }
            // An action this build cannot replay is a failure, not a no-op: keep it.
            else -> throw IllegalArgumentException("Unknown undo action: ${action.kind}")
        }
    }

    private fun expenseJson(e: ExpenseEntity): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("amount", e.amountMinor)
        put("category", e.categoryId)
        put("note", e.note)
        put("epochDay", e.epochDay)
        put("createdAt", e.createdAt)
        put("account", e.accountId)
        put("last4", e.giftCardLast4)
        put("income", e.isIncome)
    }

    private fun expenseFromJson(o: JSONObject) = ExpenseEntity(
        id = o.getLong("id"),
        amountMinor = o.getLong("amount"),
        categoryId = o.getLong("category"),
        note = o.optString("note"),
        epochDay = o.getLong("epochDay"),
        createdAt = o.getLong("createdAt"),
        accountId = o.optLong("account", 1L),
        giftCardLast4 = o.optString("last4"),
        isIncome = o.optBoolean("income", false),
    )

    private fun splitsJson(splits: List<ExpenseSplitEntity>): JSONArray = JSONArray().apply {
        splits.forEach { split ->
            put(JSONObject().put("account", split.accountId).put("amount", split.amountMinor))
        }
    }

    private fun splitsFromJson(array: JSONArray?): List<ExpenseSplitEntity> {
        if (array == null) return emptyList()
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            ExpenseSplitEntity(expenseId = 0L, accountId = o.getLong("account"), amountMinor = o.getLong("amount"))
        }
    }
}

/**
 * A lightweight inbox. System notifications and in-app praise both write here;
 * the bell reads unread rows and the inbox marks them read.
 */
class NotificationRepository(private val db: HerbariumDatabase) {
    val items = db.notificationDao().observeAll()
    val unread = db.notificationDao().observeUnread()

    suspend fun add(title: String, body: String, kind: String = "note"): Long =
        db.notificationDao().insert(
            com.herbarium.app.data.db.NotificationEntity(
                title = title,
                body = body,
                kind = kind,
                createdAt = System.currentTimeMillis(),
            ),
        )

    suspend fun markRead(id: Long) = db.notificationDao().markRead(id, System.currentTimeMillis())

    suspend fun markAllRead() = db.notificationDao().markAllRead(System.currentTimeMillis())

    suspend fun remove(id: Long) = db.notificationDao().deleteById(id)

    suspend fun clear() = db.notificationDao().clear()
}

class ChallengeRepository(private val db: HerbariumDatabase) {
    val items = db.challengeDao().observeAll()

    suspend fun add(challenge: com.herbarium.app.data.db.CustomChallengeEntity): Long =
        db.challengeDao().insert(challenge)

    suspend fun clear() = db.challengeDao().clear()

    suspend fun delete(id: Long) = db.challengeDao().delete(id)
}
