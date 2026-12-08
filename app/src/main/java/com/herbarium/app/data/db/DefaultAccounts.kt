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

fun accountSeedSql(): String = buildString {
    append("INSERT OR IGNORE INTO accounts (id, name, kind, openingBalanceMinor, last4, sortOrder, emoji, paletteIndex, isArchived) VALUES ")
    DefaultAccounts.forEachIndexed { index, account ->
        if (index > 0) append(",")
        append("(${account.id}, '${account.name.replace("'", "''")}', '${account.kind}', ")
        append("${account.openingBalanceMinor}, '${account.last4}', ${account.sortOrder}, ")
        append("'${account.emoji}', ${account.paletteIndex}, 0)")
    }
}
