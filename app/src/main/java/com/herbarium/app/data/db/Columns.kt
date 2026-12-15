package com.herbarium.app.data.db

/**
 * One stored column: its name, its SQL type, the schema version that added it, and
 * the SQL default that version wrote.
 *
 * This is the one place that describes a column. The migrations build their
 * `CREATE TABLE`, `ALTER TABLE ... ADD COLUMN` and `CREATE INDEX` from these
 * descriptions instead of repeating the names, and `ColumnsTest` checks every entry
 * against the Room export, so a description that drifts from the entities fails a test.
 *
 * Copies that use other names are not described here, because they do not agree with
 * the column today: the JSON backup says `amount`, `category`, `account` and `last4`,
 * the undo journal says the same four, and the CSV file says `date`, `category`,
 * `amount`, `currency` and `income`. They stay as they are.
 */
data class Column(
    val name: String,
    val type: String,
    val since: Int = 1,
    val default: String? = null,
    val primaryKey: Boolean = false,
    val autoGenerate: Boolean = false,
)

/** One index, and the schema version that added it. */
data class TableIndex(
    val name: String,
    val columns: List<String>,
    val since: Int = 1,
)

/** One table, its columns in stored order, and its indices. */
data class TableDescription(
    val name: String,
    val columns: List<Column>,
    val indices: List<TableIndex> = emptyList(),
) {
    fun column(name: String): Column =
        columns.firstOrNull { it.name == name } ?: error("No column $name on $this")

    /** The columns that [version] added. */
    fun addedAt(version: Int): List<Column> = columns.filter { it.since == version }

    /** The indices that [version] added. */
    fun indicesAt(version: Int): List<TableIndex> = indices.filter { it.since == version }
}

object Columns {

    val categories = TableDescription(
        name = "categories",
        columns = listOf(
            Column("id", "INTEGER", primaryKey = true, autoGenerate = true),
            Column("name", "TEXT"),
            Column("emoji", "TEXT"),
            Column("paletteIndex", "INTEGER"),
            Column("budgetMinor", "INTEGER"),
            Column("sortOrder", "INTEGER"),
            Column("isCustom", "INTEGER"),
        ),
    )

    val expenses = TableDescription(
        name = "expenses",
        columns = listOf(
            Column("id", "INTEGER", primaryKey = true, autoGenerate = true),
            Column("amountMinor", "INTEGER"),
            Column("categoryId", "INTEGER"),
            Column("note", "TEXT"),
            Column("epochDay", "INTEGER"),
            Column("createdAt", "INTEGER"),
            Column("accountId", "INTEGER", since = 2, default = "1"),
            Column("giftCardLast4", "TEXT", since = 2, default = "''"),
            Column("isIncome", "INTEGER", since = 3, default = "0"),
        ),
        indices = listOf(
            TableIndex("index_expenses_epochDay", listOf("epochDay")),
            TableIndex("index_expenses_categoryId", listOf("categoryId")),
            TableIndex("index_expenses_accountId", listOf("accountId"), since = 2),
        ),
    )

    val accounts = TableDescription(
        name = "accounts",
        columns = listOf(
            Column("id", "INTEGER", since = 2, primaryKey = true, autoGenerate = true),
            Column("name", "TEXT", since = 2),
            Column("kind", "TEXT", since = 2),
            Column("openingBalanceMinor", "INTEGER", since = 2),
            Column("last4", "TEXT", since = 2),
            Column("sortOrder", "INTEGER", since = 2),
            Column("emoji", "TEXT", since = 3, default = "'🏦'"),
            Column("paletteIndex", "INTEGER", since = 3, default = "0"),
            Column("isArchived", "INTEGER", since = 3, default = "0"),
        ),
    )

    val accountMoves = TableDescription(
        name = "account_moves",
        columns = listOf(
            Column("id", "INTEGER", since = 2, primaryKey = true, autoGenerate = true),
            Column("kind", "TEXT", since = 2),
            Column("fromAccountId", "INTEGER", since = 2),
            Column("toAccountId", "INTEGER", since = 2),
            Column("amountMinor", "INTEGER", since = 2),
            Column("note", "TEXT", since = 2),
            Column("epochDay", "INTEGER", since = 2),
            Column("createdAt", "INTEGER", since = 2),
        ),
        indices = listOf(TableIndex("index_account_moves_epochDay", listOf("epochDay"), since = 2)),
    )

    val recurringPayments = TableDescription(
        name = "recurring_payments",
        columns = listOf(
            Column("id", "INTEGER", since = 2, primaryKey = true, autoGenerate = true),
            Column("title", "TEXT", since = 2),
            Column("amountMinor", "INTEGER", since = 2),
            Column("categoryId", "INTEGER", since = 2),
            Column("accountId", "INTEGER", since = 2),
            Column("frequency", "TEXT", since = 2),
            Column("dayOfMonth", "INTEGER", since = 2),
            Column("nextEpochDay", "INTEGER", since = 2),
            Column("note", "TEXT", since = 2),
            Column("isActive", "INTEGER", since = 2),
            Column("createdAt", "INTEGER", since = 2),
            Column("isIncome", "INTEGER", since = 3, default = "0"),
        ),
        indices = listOf(TableIndex("index_recurring_payments_nextEpochDay", listOf("nextEpochDay"), since = 2)),
    )

    val expenseSplits = TableDescription(
        name = "expense_splits",
        columns = listOf(
            Column("id", "INTEGER", since = 3, primaryKey = true, autoGenerate = true),
            Column("expenseId", "INTEGER", since = 3),
            Column("accountId", "INTEGER", since = 3),
            Column("amountMinor", "INTEGER", since = 3),
        ),
        indices = listOf(
            TableIndex("index_expense_splits_expenseId", listOf("expenseId"), since = 3),
            TableIndex("index_expense_splits_accountId", listOf("accountId"), since = 3),
        ),
    )

    val undoActions = TableDescription(
        name = "undo_actions",
        columns = listOf(
            Column("id", "INTEGER", since = 3, primaryKey = true, autoGenerate = true),
            Column("kind", "TEXT", since = 3),
            Column("label", "TEXT", since = 3),
            Column("payload", "TEXT", since = 3),
            Column("createdAt", "INTEGER", since = 3),
        ),
    )

    val notifications = TableDescription(
        name = "notifications",
        columns = listOf(
            Column("id", "INTEGER", since = 3, primaryKey = true, autoGenerate = true),
            Column("title", "TEXT", since = 3),
            Column("body", "TEXT", since = 3),
            Column("kind", "TEXT", since = 3),
            Column("createdAt", "INTEGER", since = 3),
            Column("readAt", "INTEGER", since = 3),
        ),
        indices = listOf(TableIndex("index_notifications_createdAt", listOf("createdAt"), since = 3)),
    )

    val customChallenges = TableDescription(
        name = "custom_challenges",
        columns = listOf(
            Column("id", "INTEGER", since = 3, primaryKey = true, autoGenerate = true),
            Column("title", "TEXT", since = 3),
            Column("description", "TEXT", since = 3),
            Column("emoji", "TEXT", since = 3),
            Column("kind", "TEXT", since = 3),
            Column("goal", "INTEGER", since = 3),
            Column("categoryId", "INTEGER", since = 3),
            Column("targetMinor", "INTEGER", since = 3),
            Column("startEpoch", "INTEGER", since = 3),
            Column("endEpoch", "INTEGER", since = 3),
            Column("reward", "INTEGER", since = 3),
            Column("createdAt", "INTEGER", since = 3),
        ),
    )

    val pointEvents = TableDescription(
        name = "point_events",
        columns = listOf(
            Column("id", "INTEGER", primaryKey = true, autoGenerate = true),
            Column("delta", "INTEGER"),
            Column("reason", "TEXT"),
            Column("epochDay", "INTEGER"),
            Column("createdAt", "INTEGER"),
        ),
    )

    val unlocks = TableDescription(
        name = "unlocks",
        columns = listOf(
            Column("key", "TEXT", primaryKey = true),
            Column("kind", "TEXT"),
            Column("unlockedAt", "INTEGER"),
        ),
    )

    val claims = TableDescription(
        name = "claims",
        columns = listOf(
            Column("id", "TEXT", primaryKey = true),
            Column("points", "INTEGER"),
            Column("claimedAt", "INTEGER"),
        ),
    )

    val all: List<TableDescription> = listOf(
        categories, expenses, accounts, accountMoves, recurringPayments, expenseSplits,
        undoActions, notifications, customChallenges, pointEvents, unlocks, claims,
    )

    /** `CREATE TABLE` with the columns that existed at [version]. */
    fun createTableSql(table: TableDescription, version: Int): String {
        val columns = table.columns.filter { it.since <= version }
        require(columns.isNotEmpty()) { "No columns for ${table.name} at $version" }
        return buildString {
            append("CREATE TABLE IF NOT EXISTS ").append(table.name).append(" (\n")
            columns.forEachIndexed { index, column ->
                append("    ").append(column.name).append(' ').append(column.type)
                when {
                    column.primaryKey && column.autoGenerate ->
                        append(" PRIMARY KEY AUTOINCREMENT NOT NULL")
                    column.primaryKey -> append(" PRIMARY KEY")
                    else -> {
                        append(" NOT NULL")
                        column.default?.let { append(" DEFAULT ").append(it) }
                    }
                }
                if (index < columns.lastIndex) append(',')
                append('\n')
            }
            append(")")
        }
    }

    /** `ALTER TABLE ... ADD COLUMN` for one described column. */
    fun addColumnSql(table: TableDescription, column: Column): String = buildString {
        append("ALTER TABLE ").append(table.name).append(" ADD COLUMN ")
        append(column.name).append(' ').append(column.type).append(" NOT NULL")
        column.default?.let { append(" DEFAULT ").append(it) }
    }

    /** `CREATE INDEX` for one described index. */
    fun createIndexSql(table: TableDescription, index: TableIndex): String =
        "CREATE INDEX IF NOT EXISTS ${index.name} ON ${table.name} (${index.columns.joinToString(", ")})"
}
