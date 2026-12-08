package com.herbarium.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExpenseEntity::class,
        CategoryEntity::class,
        PointEventEntity::class,
        UnlockEntity::class,
        ClaimEntity::class,
        AccountEntity::class,
        AccountMoveEntity::class,
        ExpenseSplitEntity::class,
        RecurringEntity::class,
        UndoEntity::class,
        NotificationEntity::class,
        CustomChallengeEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class HerbariumDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun rewardDao(): RewardDao
    abstract fun accountDao(): AccountDao
    abstract fun accountMoveDao(): AccountMoveDao
    abstract fun splitDao(): SplitDao
    abstract fun recurringDao(): RecurringDao
    abstract fun undoDao(): UndoDao
    abstract fun notificationDao(): NotificationDao
    abstract fun challengeDao(): ChallengeDao

    companion object {
        const val NAME = "herbarium.db"

        fun build(context: Context): HerbariumDatabase =
            Room.databaseBuilder(context.applicationContext, HerbariumDatabase::class.java, NAME)
                .addCallback(SeedCallback)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()
    }
}

/**
 * Adds accounts (AIB, Revolut, gift cards, cash), account moves and recurring
 * payments. Existing expenses belong to AIB, matching cents. where every old
 * row predates payment methods and is treated as the current account.
 */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE expenses ADD COLUMN accountId INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE expenses ADD COLUMN giftCardLast4 TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS accounts (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                kind TEXT NOT NULL,
                openingBalanceMinor INTEGER NOT NULL,
                last4 TEXT NOT NULL,
                sortOrder INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS account_moves (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                kind TEXT NOT NULL,
                fromAccountId INTEGER NOT NULL,
                toAccountId INTEGER NOT NULL,
                amountMinor INTEGER NOT NULL,
                note TEXT NOT NULL,
                epochDay INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_account_moves_epochDay ON account_moves (epochDay)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS recurring_payments (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                amountMinor INTEGER NOT NULL,
                categoryId INTEGER NOT NULL,
                accountId INTEGER NOT NULL,
                frequency TEXT NOT NULL,
                dayOfMonth INTEGER NOT NULL,
                nextEpochDay INTEGER NOT NULL,
                note TEXT NOT NULL,
                isActive INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_payments_nextEpochDay ON recurring_payments (nextEpochDay)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_accountId ON expenses (accountId)")
        db.execSQL(accountSeedSql(includeCustomization = false))
    }
}

/**
 * v3: custom/archived accounts, split payments, income entries, persistent undo
 * journal, in-app notifications and user-created challenges.
 */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE accounts ADD COLUMN emoji TEXT NOT NULL DEFAULT '🏦'")
        db.execSQL("ALTER TABLE accounts ADD COLUMN paletteIndex INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE accounts ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE expenses ADD COLUMN isIncome INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE recurring_payments ADD COLUMN isIncome INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            """
            UPDATE accounts SET emoji = CASE kind
                WHEN 'SAVINGS' THEN '🏮'
                WHEN 'GIFT_CARD' THEN '🎁'
                WHEN 'CASH' THEN '💶'
                ELSE '🏦' END
            """.trimIndent(),
        )
        db.execSQL(
            """
            UPDATE accounts SET paletteIndex = CASE id
                WHEN 1 THEN 1
                WHEN 3 THEN 3
                WHEN 4 THEN 2
                WHEN 5 THEN 5
                WHEN 6 THEN 4
                WHEN 7 THEN 6
                ELSE 0 END
            WHERE id BETWEEN 1 AND 7 AND paletteIndex = 0
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS expense_splits (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                expenseId INTEGER NOT NULL,
                accountId INTEGER NOT NULL,
                amountMinor INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_expense_splits_expenseId ON expense_splits (expenseId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_expense_splits_accountId ON expense_splits (accountId)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS undo_actions (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                kind TEXT NOT NULL,
                label TEXT NOT NULL,
                payload TEXT NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notifications (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                body TEXT NOT NULL,
                kind TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                readAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_createdAt ON notifications (createdAt)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS custom_challenges (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                emoji TEXT NOT NULL,
                kind TEXT NOT NULL,
                goal INTEGER NOT NULL,
                categoryId INTEGER NOT NULL,
                targetMinor INTEGER NOT NULL,
                startEpoch INTEGER NOT NULL,
                endEpoch INTEGER NOT NULL,
                reward INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}

/**
 * Seeds the eight default apothecary drawers and the seven money accounts on
 * first launch. Kept as raw SQL so it runs on Room's creation thread with no
 * coroutine setup.
 */
private object SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val sql = """
            INSERT OR IGNORE INTO categories (id, name, emoji, paletteIndex, budgetMinor, sortOrder, isCustom) VALUES
            (1, 'Food',      '🍜', 0, 900000, 0, 0),
            (2, 'Transport', '🚌', 1, 250000, 1, 0),
            (3, 'Shopping',  '🛍️', 2, 300000, 2, 0),
            (4, 'Bills',     '🧾', 3, 450000, 3, 0),
            (5, 'Fun',       '🎠', 4, 200000, 4, 0),
            (6, 'Health',    '🌿', 5, 150000, 5, 0),
            (7, 'Savings',   '🏮', 6, 500000, 6, 0),
            (8, 'Other',     '🫙', 7, 100000, 7, 0)
        """.trimIndent()
        db.execSQL(sql)
        db.execSQL(accountSeedSql())
    }
}
