package com.herbarium.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY epochDay DESC, createdAt DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun byId(id: Long): ExpenseEntity?

    @Query("SELECT * FROM expenses ORDER BY epochDay DESC, createdAt DESC")
    suspend fun all(): List<ExpenseEntity>

    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expenses")
    suspend fun clear()

    @Query("UPDATE expenses SET giftCardLast4 = :last4 WHERE accountId = :accountId AND giftCardLast4 = ''")
    suspend fun stampGiftCard(accountId: Long, last4: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun all(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun byId(id: Long): CategoryEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM categories")
    suspend fun maxSortOrder(): Int

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE expenses SET categoryId = :toId WHERE categoryId = :fromId")
    suspend fun moveExpenses(fromId: Long, toId: Long)

    @Query("DELETE FROM categories")
    suspend fun clear()
}

@Dao
interface RewardDao {
    @Query("SELECT COALESCE(SUM(delta), 0) FROM point_events")
    fun observePoints(): Flow<Int>

    @Query("SELECT COALESCE(SUM(delta), 0) FROM point_events WHERE epochDay = :epochDay")
    suspend fun pointsOn(epochDay: Long): Int

    @Query("SELECT COUNT(*) FROM point_events WHERE epochDay = :epochDay AND reason LIKE 'log%'")
    suspend fun logCountOn(epochDay: Long): Int

    @Insert
    suspend fun addPointEvent(event: PointEventEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPointsIgnore(events: List<PointEventEntity>)

    @Query("SELECT * FROM point_events")
    suspend fun allPoints(): List<PointEventEntity>

    @Query("SELECT * FROM unlocks")
    fun observeUnlocks(): Flow<List<UnlockEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnlock(unlock: UnlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnlocksIgnore(unlocks: List<UnlockEntity>)

    @Query("SELECT * FROM unlocks")
    suspend fun allUnlocks(): List<UnlockEntity>

    @Query("SELECT * FROM claims")
    fun observeClaims(): Flow<List<ClaimEntity>>

    @Query("SELECT * FROM claims")
    suspend fun allClaims(): List<ClaimEntity>

    @Query("DELETE FROM claims")
    suspend fun clearClaims()

    @Query("DELETE FROM unlocks")
    suspend fun clearUnlocks()

    @Query("SELECT COUNT(*) FROM claims WHERE id = :id")
    suspend fun claimCount(id: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClaim(claim: ClaimEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClaimsIgnore(claims: List<ClaimEntity>)

    @Query("DELETE FROM point_events")
    suspend fun clearPoints()
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, id ASC")
    suspend fun all(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun byId(id: Long): AccountEntity?

    @Insert
    suspend fun insert(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(accounts: List<AccountEntity>)

    @Update
    suspend fun update(account: AccountEntity)

    @Query("UPDATE accounts SET last4 = :last4 WHERE id = :id")
    suspend fun setLast4(id: Long, last4: String)

    @Query("UPDATE accounts SET openingBalanceMinor = :minor WHERE id = :id")
    suspend fun setOpeningBalance(id: Long, minor: Long)

    @Query("DELETE FROM accounts")
    suspend fun clear()
}

@Dao
interface AccountMoveDao {
    @Query("SELECT * FROM account_moves ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<AccountMoveEntity>>

    @Query("SELECT * FROM account_moves ORDER BY epochDay ASC, id ASC")
    suspend fun all(): List<AccountMoveEntity>

    @Insert
    suspend fun insert(move: AccountMoveEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(moves: List<AccountMoveEntity>)

    @Query("DELETE FROM account_moves WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM account_moves")
    suspend fun clear()
}

@Dao
interface SplitDao {
    @Query("SELECT * FROM expense_splits")
    fun observeAll(): Flow<List<ExpenseSplitEntity>>

    @Query("SELECT * FROM expense_splits")
    suspend fun all(): List<ExpenseSplitEntity>

    @Query("SELECT * FROM expense_splits WHERE expenseId = :expenseId")
    suspend fun byExpense(expenseId: Long): List<ExpenseSplitEntity>

    @Insert
    suspend fun insertAll(splits: List<ExpenseSplitEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(splits: List<ExpenseSplitEntity>)

    @Query("DELETE FROM expense_splits WHERE expenseId = :expenseId")
    suspend fun deleteByExpense(expenseId: Long)

    @Query("DELETE FROM expense_splits")
    suspend fun clear()
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_payments ORDER BY nextEpochDay ASC, id ASC")
    fun observeAll(): Flow<List<RecurringEntity>>

    @Query("UPDATE recurring_payments SET categoryId = :toId WHERE categoryId = :fromId")
    suspend fun moveCategory(fromId: Long, toId: Long)

    @Query("SELECT * FROM recurring_payments ORDER BY nextEpochDay ASC, id ASC")
    suspend fun all(): List<RecurringEntity>

    @Query("SELECT * FROM recurring_payments WHERE id = :id")
    suspend fun byId(id: Long): RecurringEntity?

    @Insert
    suspend fun insert(item: RecurringEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<RecurringEntity>)

    @Update
    suspend fun update(item: RecurringEntity)

    @Query("DELETE FROM recurring_payments WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM recurring_payments")
    suspend fun clear()
}

@Dao
interface UndoDao {
    @Query("SELECT * FROM undo_actions ORDER BY id DESC LIMIT 1")
    fun observeLatest(): Flow<UndoEntity?>

    @Query("SELECT * FROM undo_actions ORDER BY id DESC LIMIT 1")
    suspend fun latest(): UndoEntity?

    @Insert
    suspend fun insert(action: UndoEntity): Long

    @Query("DELETE FROM undo_actions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM undo_actions WHERE id NOT IN (SELECT id FROM undo_actions ORDER BY id DESC LIMIT 20)")
    suspend fun trim()

    @Query("DELETE FROM undo_actions")
    suspend fun clear()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE readAt = 0")
    fun observeUnread(): Flow<Int>

    @Insert
    suspend fun insert(notice: NotificationEntity): Long

    @Query("UPDATE notifications SET readAt = :at WHERE id = :id")
    suspend fun markRead(id: Long, at: Long)

    @Query("UPDATE notifications SET readAt = :at WHERE readAt = 0")
    suspend fun markAllRead(at: Long)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notifications")
    suspend fun clear()
}

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM custom_challenges ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomChallengeEntity>>

    @Query("UPDATE custom_challenges SET categoryId = :toId WHERE categoryId = :fromId")
    suspend fun moveCategory(fromId: Long, toId: Long)

    @Query("SELECT * FROM custom_challenges ORDER BY createdAt DESC")
    suspend fun all(): List<CustomChallengeEntity>

    @Insert
    suspend fun insert(challenge: CustomChallengeEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(challenges: List<CustomChallengeEntity>)

    @Query("DELETE FROM custom_challenges WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM custom_challenges")
    suspend fun clear()
}
