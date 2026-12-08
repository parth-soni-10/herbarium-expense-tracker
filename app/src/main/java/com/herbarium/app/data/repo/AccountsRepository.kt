package com.herbarium.app.data.repo

import androidx.room.withTransaction
import com.herbarium.app.data.db.AccountEntity
import com.herbarium.app.data.db.AccountMoveEntity
import com.herbarium.app.data.db.DefaultAccounts
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.domain.Account
import com.herbarium.app.domain.AccountMath
import com.herbarium.app.domain.AccountMove
import com.herbarium.app.domain.ExpenseSplit
import com.herbarium.app.domain.MoveKind
import com.herbarium.app.domain.toDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Bank accounts and gift cards, ported from cents.' balances model:
 * a balance is opening + transfers in - transfers out - expenses on that
 * account. Corrections are ADJUST moves, never a stored override.
 */
class AccountsRepository(
    private val db: HerbariumDatabase,
    private val undo: UndoRepository,
) {

    private val accountDao = db.accountDao()
    private val moveDao = db.accountMoveDao()

    val accounts: Flow<List<Account>> = accountDao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val moves: Flow<List<AccountMove>> = moveDao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val splits: Flow<List<ExpenseSplit>> = db.splitDao().observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    suspend fun transfer(
        fromAccountId: Long,
        toAccountId: Long,
        amountMinor: Long,
        note: String,
        epochDay: Long,
    ): Boolean = withContext(Dispatchers.IO) {
        if (fromAccountId <= 0 || toAccountId <= 0 || fromAccountId == toAccountId || amountMinor <= 0) {
            return@withContext false
        }
        val id = moveDao.insert(
            AccountMoveEntity(
                kind = MoveKind.TRANSFER.name,
                fromAccountId = fromAccountId,
                toAccountId = toAccountId,
                amountMinor = amountMinor,
                note = note.trim(),
                epochDay = epochDay,
                createdAt = System.currentTimeMillis(),
            ),
        )
        undo.recordMoveDelete(id, "Transfer moved")
        true
    }

    /** Set the account to an exact balance by recording the difference as one move. */
    suspend fun adjust(accountId: Long, targetBalanceMinor: Long, note: String): Boolean =
        withContext(Dispatchers.IO) {
            val account = accountDao.byId(accountId) ?: return@withContext false
            val accounts = accountDao.all().map { it.toDomain() }
            val moves = moveDao.all().map { it.toDomain() }
            val expenses = db.expenseDao().all().map { it.toDomain() }
            val splits = db.splitDao().all().map { it.toDomain() }
            val current = AccountMath.balances(accounts, expenses, moves, splits)
                .firstOrNull { it.account.id == accountId }?.balanceMinor ?: 0L
            val delta = targetBalanceMinor - current
            if (delta == 0L) return@withContext true
            val moveId = moveDao.insert(
                AccountMoveEntity(
                    kind = MoveKind.ADJUST.name,
                    fromAccountId = 0L,
                    toAccountId = account.id,
                    amountMinor = delta,
                    note = note.ifBlank { "Balance adjusted" },
                    epochDay = com.herbarium.app.util.Dates.todayEpochDay(),
                    createdAt = System.currentTimeMillis(),
                ),
            )
            undo.recordMoveDelete(moveId, "Balance correction")
            true
        }

    suspend fun setGiftCardLast4(accountId: Long, last4: String) = withContext(Dispatchers.IO) {
        val clean = last4.filter { it.isDigit() }.take(4)
        val account = accountDao.byId(accountId) ?: return@withContext
        val previous = account.last4
        if (previous.isNotBlank() && previous != clean) {
            db.withTransaction { db.expenseDao().stampGiftCard(accountId, previous) }
        }
        accountDao.setLast4(accountId, if (clean.length == 4) clean else "")
    }

    suspend fun addAccount(
        name: String,
        kind: String,
        openingBalanceMinor: Long,
        emoji: String = "🏦",
        paletteIndex: Int = 0,
    ): Long = withContext(Dispatchers.IO) {
        val order = (accountDao.all().maxOfOrNull { it.sortOrder } ?: 0) + 1
        accountDao.insert(
            AccountEntity(
                name = name.trim().ifBlank { "New account" },
                kind = kind,
                openingBalanceMinor = openingBalanceMinor,
                sortOrder = order,
                emoji = emoji.take(2).ifBlank { "🏦" },
                paletteIndex = paletteIndex.mod(8),
            ),
        )
    }

    suspend fun updateAccount(
        id: Long,
        name: String,
        kind: String,
        emoji: String,
        paletteIndex: Int,
    ) = withContext(Dispatchers.IO) {
        val existing = accountDao.byId(id) ?: return@withContext
        accountDao.update(
            existing.copy(
                name = name.trim().ifBlank { existing.name },
                kind = kind,
                emoji = emoji.take(2).ifBlank { existing.emoji },
                paletteIndex = paletteIndex.mod(8),
            ),
        )
    }

    suspend fun setArchived(id: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        val existing = accountDao.byId(id) ?: return@withContext
        accountDao.update(existing.copy(isArchived = archived))
    }

    suspend fun reset() = withContext(Dispatchers.IO) {
        db.withTransaction {
            moveDao.clear()
            accountDao.clear()
            for (account in DefaultAccounts) accountDao.insert(account)
        }
    }

    suspend fun clearMoves() = withContext(Dispatchers.IO) { moveDao.clear() }
}
