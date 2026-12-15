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
        for (column in Columns.expenses.addedAt(2)) {
            db.execSQL(Columns.addColumnSql(Columns.expenses, column))
        }
        db.execSQL(Columns.createTableSql(Columns.accounts, 2))
        db.execSQL(Columns.createTableSql(Columns.accountMoves, 2))
        for (index in Columns.accountMoves.indicesAt(2)) {
            db.execSQL(Columns.createIndexSql(Columns.accountMoves, index))
        }
        db.execSQL(Columns.createTableSql(Columns.recurringPayments, 2))
        for (index in Columns.recurringPayments.indicesAt(2)) {
            db.execSQL(Columns.createIndexSql(Columns.recurringPayments, index))
        }
        for (index in Columns.expenses.indicesAt(2)) {
            db.execSQL(Columns.createIndexSql(Columns.expenses, index))
        }
        db.execSQL(accountSeedSql(includeCustomization = false))
    }
}

/**
 * v3: custom/archived accounts, split payments, income entries, persistent undo
 * journal, in-app notifications and user-created challenges.
 */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (column in Columns.accounts.addedAt(3)) {
            db.execSQL(Columns.addColumnSql(Columns.accounts, column))
        }
        for (column in Columns.expenses.addedAt(3)) {
            db.execSQL(Columns.addColumnSql(Columns.expenses, column))
        }
        for (column in Columns.recurringPayments.addedAt(3)) {
            db.execSQL(Columns.addColumnSql(Columns.recurringPayments, column))
        }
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
        db.execSQL(Columns.createTableSql(Columns.expenseSplits, 3))
        for (index in Columns.expenseSplits.indicesAt(3)) {
            db.execSQL(Columns.createIndexSql(Columns.expenseSplits, index))
        }
        db.execSQL(Columns.createTableSql(Columns.undoActions, 3))
        db.execSQL(Columns.createTableSql(Columns.notifications, 3))
        for (index in Columns.notifications.indicesAt(3)) {
            db.execSQL(Columns.createIndexSql(Columns.notifications, index))
        }
        db.execSQL(Columns.createTableSql(Columns.customChallenges, 3))
    }
}

/**
 * Seeds the eight default apothecary drawers and the seven money accounts on
 * first launch. Kept as raw SQL so it runs on Room's creation thread with no
 * coroutine setup.
 */
private object SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val values = DEFAULT_DRAWERS.joinToString(",\n") { drawer ->
            val name = drawer.name.replace("'", "''")
            "(${drawer.id}, '$name', '${drawer.emoji}', ${drawer.paletteIndex}, " +
                "${drawer.budgetMinor}, ${drawer.sortOrder}, 0)"
        }
        db.execSQL(
            """
            INSERT OR IGNORE INTO categories (id, name, emoji, paletteIndex, budgetMinor, sortOrder, isCustom) VALUES
            $values
            """.trimIndent(),
        )
        db.execSQL(accountSeedSql())
    }
}
