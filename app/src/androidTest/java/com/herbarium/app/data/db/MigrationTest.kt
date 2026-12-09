package com.herbarium.app.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        HerbariumDatabase::class.java,
    )

    @Test
    fun migrate1To3KeepsEntriesAndSeedsAccounts() {
        helper.createDatabase(DB_V1, 1).use { db ->
            db.execSQL(
                "INSERT INTO categories (id, name, emoji, paletteIndex, budgetMinor, sortOrder, isCustom) " +
                    "VALUES (1, 'Food', '🍲', 0, 900000, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO expenses (id, amountMinor, categoryId, note, epochDay, createdAt) " +
                    "VALUES (1, 447, 1, 'old lunch', 20000, 123456)",
            )
        }

        val db = helper.runMigrationsAndValidate(DB_V1, 3, true, MIGRATION_1_2, MIGRATION_2_3)

        db.query("SELECT amountMinor, note, accountId, giftCardLast4, isIncome FROM expenses WHERE id = 1")
            .use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(447L, c.getLong(0))
                assertEquals("old lunch", c.getString(1))
                assertEquals(1L, c.getLong(2))
                assertEquals("", c.getString(3))
                assertEquals(0, c.getInt(4))
            }

        db.query("SELECT COUNT(*) FROM accounts").use { c ->
            assertTrue(c.moveToFirst())
            assertTrue("migration should seed the default accounts", c.getInt(0) >= 7)
        }

        db.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name IN " +
                "('expense_splits', 'undo_actions', 'notifications', 'custom_challenges', 'recurring_payments')",
        ).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(5, c.getInt(0))
        }
    }

    @Test
    fun migrate2To3AddsDefaultsAndNewTables() {
        helper.createDatabase(DB_V2, 2).use { db ->
            db.execSQL(
                "INSERT INTO categories (id, name, emoji, paletteIndex, budgetMinor, sortOrder, isCustom) " +
                    "VALUES (1, 'Bills', '💡', 3, 450000, 3, 0)",
            )
            db.execSQL(
                "INSERT INTO accounts (id, name, kind, openingBalanceMinor, last4, sortOrder) " +
                    "VALUES (1, 'AIB', 'BANK', 5000, '', 0)",
            )
            db.execSQL(
                "INSERT INTO expenses (id, amountMinor, categoryId, note, epochDay, createdAt, accountId, giftCardLast4) " +
                    "VALUES (1, 85000, 1, 'rent', 20000, 123456, 1, '')",
            )
            db.execSQL(
                "INSERT INTO recurring_payments (id, title, amountMinor, categoryId, accountId, frequency, " +
                    "dayOfMonth, nextEpochDay, note, isActive, createdAt) " +
                    "VALUES (1, 'Rent', 85000, 1, 1, 'MONTHLY', 1, 20010, '', 1, 123456)",
            )
        }

        val db = helper.runMigrationsAndValidate(DB_V2, 3, true, MIGRATION_1_2, MIGRATION_2_3)

        db.query("SELECT name, emoji, paletteIndex, isArchived FROM accounts WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("AIB", c.getString(0))
            assertTrue(c.getString(1).isNotBlank())
            assertEquals(1, c.getInt(2))
            assertEquals(0, c.getInt(3))
        }

        db.query("SELECT isIncome FROM expenses WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
        }

        db.query("SELECT isIncome FROM recurring_payments WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
        }

        db.query("SELECT COUNT(*) FROM notifications").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
        }
    }

    private companion object {
        const val DB_V1 = "migration-v1.db"
        const val DB_V2 = "migration-v2.db"
    }
}
