package com.herbarium.app.data.db

/**
 * Mirrors the account groups in cents.: a current account (AIB), spending
 * accounts, gift cards, savings and cash. Gift cards load from another
 * account and spend like a debit card.
 */
val DefaultAccounts: List<AccountEntity> = listOf(
    AccountEntity(1, "AIB bank", "BANK", 0, "", 0, "🏦", 1),
    AccountEntity(2, "Revolut", "BANK", 0, "", 1, "💳", 0),
    AccountEntity(3, "Revolut Savings", "SAVINGS", 0, "", 2, "🏮", 3),
    AccountEntity(4, "Tesco gift card", "GIFT_CARD", 0, "", 3, "🎁", 2),
    AccountEntity(5, "Lidl gift card", "GIFT_CARD", 0, "", 4, "🛒", 5),
    AccountEntity(6, "Aldi gift card", "GIFT_CARD", 0, "", 5, "🥕", 4),
    AccountEntity(7, "Cash on hand", "CASH", 0, "", 6, "💶", 6),
)

/**
 * Builds the account seed for either a fresh v3 database or the v1→v2 migration.
 * The v2 accounts table has no emoji/palette/archive columns yet, so the migration
 * must use the base column list; v2→v3 adds the decorations afterwards.
 */
fun accountSeedSql(includeCustomization: Boolean = true): String = buildString {
    val columns = if (includeCustomization) {
        "id, name, kind, openingBalanceMinor, last4, sortOrder, emoji, paletteIndex, isArchived"
    } else {
        "id, name, kind, openingBalanceMinor, last4, sortOrder"
    }
    append("INSERT OR IGNORE INTO accounts ($columns) VALUES ")
    DefaultAccounts.forEachIndexed { index, account ->
        if (index > 0) append(",")
        append("(${account.id}, '${account.name.replace("'", "''")}', '${account.kind}', ")
        append("${account.openingBalanceMinor}, '${account.last4}', ${account.sortOrder}")
        if (includeCustomization) {
            append(", '${account.emoji}', ${account.paletteIndex}, 0")
        }
        append(")")
    }
}
