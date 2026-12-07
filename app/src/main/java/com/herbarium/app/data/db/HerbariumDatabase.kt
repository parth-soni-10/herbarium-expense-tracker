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
        RecurringEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class HerbariumDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun rewardDao(): RewardDao
    abstract fun accountDao(): AccountDao
    abstract fun accountMoveDao(): AccountMoveDao
    abstract fun recurringDao(): RecurringDao

    companion object {
        const val NAME = "herbarium.db"

        fun build(context: Context): HerbariumDatabase =
            Room.databaseBuilder(context.applicationContext, HerbariumDatabase::class.java, NAME)
                .addCallback(SeedCallback)
                .addMigrations(MIGRATION_1_2)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()
    }
}

/**
 * Adds accounts (AIB, Revolut, gift cards, cash), account moves and recurring
 * payments. Existing expenses belong to AIB, matching cents. where every old
 * row predates payment methods and is treated as the current account.
 */
private val MIGRATION_1_2 = object : Migration(1, 2) {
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
        db.execSQL(accountSeedSql())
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
