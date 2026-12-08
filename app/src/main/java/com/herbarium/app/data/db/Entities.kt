package com.herbarium.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    val paletteIndex: Int,
    val budgetMinor: Long,
    val sortOrder: Int,
    val isCustom: Boolean = false,
)

@Entity(
    tableName = "expenses",
    indices = [Index("epochDay"), Index("categoryId"), Index("accountId")],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMinor: Long,
    val categoryId: Long,
    val note: String = "",
    val epochDay: Long,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "1") val accountId: Long = 1L,
    @ColumnInfo(defaultValue = "''") val giftCardLast4: String = "",
    @ColumnInfo(defaultValue = "0") val isIncome: Boolean = false,
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String,
    val openingBalanceMinor: Long = 0,
    val last4: String = "",
    val sortOrder: Int = 0,
    @ColumnInfo(defaultValue = "'🏦'") val emoji: String = "🏦",
    @ColumnInfo(defaultValue = "0") val paletteIndex: Int = 0,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
)

@Entity(
    tableName = "account_moves",
    indices = [Index("epochDay")],
)
data class AccountMoveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** TRANSFER or ADJUST */
    val kind: String,
    val fromAccountId: Long,
    val toAccountId: Long,
    val amountMinor: Long,
    val note: String = "",
    val epochDay: Long,
    val createdAt: Long,
)

@Entity(
    tableName = "expense_splits",
    indices = [Index("expenseId"), Index("accountId")],
)
data class ExpenseSplitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseId: Long,
    val accountId: Long,
    val amountMinor: Long,
)

@Entity(
    tableName = "recurring_payments",
    indices = [Index("nextEpochDay")],
)
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountMinor: Long,
    val categoryId: Long,
    val accountId: Long,
    val frequency: String,
    val dayOfMonth: Int,
    val nextEpochDay: Long,
    val note: String = "",
    val isActive: Boolean = true,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "0") val isIncome: Boolean = false,
)

@Entity(tableName = "undo_actions")
data class UndoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val label: String,
    val payload: String,
    val createdAt: Long,
)

@Entity(
    tableName = "notifications",
    indices = [Index("createdAt")],
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val kind: String,
    val createdAt: Long,
    val readAt: Long = 0L,
)

@Entity(tableName = "custom_challenges")
data class CustomChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val emoji: String,
    /** LOG_COUNT, NO_SPEND_DAYS, CATEGORY_CAP */
    val kind: String,
    val goal: Int,
    val categoryId: Long,
    val targetMinor: Long,
    val startEpoch: Long,
    val endEpoch: Long,
    val reward: Int,
    val createdAt: Long,
)

@Entity(tableName = "point_events")
data class PointEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val delta: Int,
    val reason: String,
    val epochDay: Long,
    val createdAt: Long,
)

@Entity(tableName = "unlocks")
data class UnlockEntity(
    @PrimaryKey val key: String,
    val kind: String,
    val unlockedAt: Long,
)

@Entity(tableName = "claims")
data class ClaimEntity(
    @PrimaryKey val id: String,
    val points: Int,
    val claimedAt: Long,
)
