package com.herbarium.app.data.db

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The column description has to agree with the entities and with the exported Room
 * schema, or a migration and the app would disagree about a table. These tests are the
 * link: they read the schema Room wrote and compare it with [Columns].
 */
class ColumnsTest {

    private fun schema(): JSONObject {
        val relative = "schemas/com.herbarium.app.data.db.HerbariumDatabase/3.json"
        val file = listOf(File(relative), File("app/$relative")).firstOrNull { it.isFile }
        assertNotNull("Room's schema export must be readable from $relative", file)
        return JSONObject(file!!.readText()).getJSONObject("database")
    }

    /** Every stored table is described. */
    @Test
    fun everyExportedTableIsDescribed() {
        val exported = schema().getJSONArray("entities")
        val described = Columns.all.map { it.name }.toSet()

        for (i in 0 until exported.length()) {
            val table = exported.getJSONObject(i).getString("tableName")
            assertTrue("$table is not described in Columns", table in described)
        }
    }

    /** Column names, types, defaults and primary keys match Room's export exactly. */
    @Test
    fun everyColumnMatchesTheRoomExport() {
        val exported = schema().getJSONArray("entities")

        for (i in 0 until exported.length()) {
            val entity = exported.getJSONObject(i)
            val tableName = entity.getString("tableName")
            val table = Columns.all.first { it.name == tableName }
            val fields = entity.getJSONArray("fields")

            assertEquals("$tableName column count", fields.length(), table.columns.size)
            for (f in 0 until fields.length()) {
                val field = fields.getJSONObject(f)
                val column = table.columns[f]
                val label = "$tableName.${column.name}"

                assertEquals("$label name", field.getString("columnName"), column.name)
                assertEquals("$label type", field.getString("affinity"), column.type)
                assertTrue("$label must be NOT NULL", field.getBoolean("notNull"))
                assertEquals(
                    "$label default",
                    if (field.has("defaultValue")) field.getString("defaultValue") else null,
                    column.default,
                )

                val primaryKey = entity.getJSONObject("primaryKey")
                val keyed = primaryKey.getJSONArray("columnNames")
                val isKey = (0 until keyed.length()).any { keyed.getString(it) == column.name }
                assertEquals("$label primary key", isKey, column.primaryKey)
                if (isKey) {
                    assertEquals(
                        "$label autoGenerate",
                        primaryKey.optBoolean("autoGenerate", false),
                        column.autoGenerate,
                    )
                }
            }
        }
    }

    /** Every index Room declares is described with the same name and columns. */
    @Test
    fun everyIndexMatchesTheRoomExport() {
        val exported = schema().getJSONArray("entities")

        for (i in 0 until exported.length()) {
            val entity = exported.getJSONObject(i)
            val tableName = entity.getString("tableName")
            val table = Columns.all.first { it.name == tableName }
            val indices = entity.getJSONArray("indices")

            assertEquals("$tableName index count", indices.length(), table.indices.size)
            for (j in 0 until indices.length()) {
                val index = indices.getJSONObject(j)
                val described = table.indices[j]
                val columns = index.getJSONArray("columnNames")
                val names = (0 until columns.length()).map { columns.getString(it) }

                assertEquals("$tableName index name", index.getString("name"), described.name)
                assertEquals("$tableName index columns", names, described.columns)
            }
        }
    }

    /** Every field of every entity is a described column. */
    @Test
    fun everyEntityFieldIsDescribed() {
        val entities = mapOf(
            Columns.categories to CategoryEntity::class.java,
            Columns.expenses to ExpenseEntity::class.java,
            Columns.accounts to AccountEntity::class.java,
            Columns.accountMoves to AccountMoveEntity::class.java,
            Columns.recurringPayments to RecurringEntity::class.java,
            Columns.expenseSplits to ExpenseSplitEntity::class.java,
            Columns.undoActions to UndoEntity::class.java,
            Columns.notifications to NotificationEntity::class.java,
            Columns.customChallenges to CustomChallengeEntity::class.java,
            Columns.pointEvents to PointEventEntity::class.java,
            Columns.unlocks to UnlockEntity::class.java,
            Columns.claims to ClaimEntity::class.java,
        )

        for ((table, entity) in entities) {
            val fields = entity.declaredFields
                .filterNot { it.isSynthetic || java.lang.reflect.Modifier.isStatic(it.modifiers) }
                .map { it.name }
                .toSet()
            val described = table.columns.map { it.name }.toSet()
            assertEquals("${table.name} fields", described, fields)
        }
    }

    /** The generated SQL is the same text the migration wrote by hand before. */
    @Test
    fun theMigrationSqlTextIsUnchanged() {
        assertEquals(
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
            Columns.createTableSql(Columns.accounts, 2),
        )
        assertEquals(
            """
            CREATE TABLE IF NOT EXISTS expense_splits (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                expenseId INTEGER NOT NULL,
                accountId INTEGER NOT NULL,
                amountMinor INTEGER NOT NULL
            )
            """.trimIndent(),
            Columns.createTableSql(Columns.expenseSplits, 3),
        )
        assertEquals(
            "ALTER TABLE expenses ADD COLUMN accountId INTEGER NOT NULL DEFAULT 1",
            Columns.addColumnSql(Columns.expenses, Columns.expenses.column("accountId")),
        )
        assertEquals(
            "ALTER TABLE accounts ADD COLUMN emoji TEXT NOT NULL DEFAULT '🏦'",
            Columns.addColumnSql(Columns.accounts, Columns.accounts.column("emoji")),
        )
        assertEquals(
            "CREATE INDEX IF NOT EXISTS index_account_moves_epochDay ON account_moves (epochDay)",
            Columns.createIndexSql(Columns.accountMoves, Columns.accountMoves.indices.single()),
        )
    }

    /** A version only creates the columns it knew about. */
    @Test
    fun aNewerColumnIsNotInAnOlderTable() {
        val atTwo = Columns.createTableSql(Columns.accounts, 2)
        assertTrue("emoji arrived in v3", !atTwo.contains("emoji"))
        assertTrue(Columns.createTableSql(Columns.accounts, 3).contains("emoji TEXT NOT NULL DEFAULT '🏦'"))
        assertEquals(
            listOf("isIncome"),
            Columns.recurringPayments.addedAt(3).map { it.name },
        )
    }
}
