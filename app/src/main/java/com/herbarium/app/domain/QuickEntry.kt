package com.herbarium.app.domain

import androidx.compose.runtime.Immutable
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

@Immutable
data class ParsedEntry(
    val amountMinor: Long = 0L,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val epochDay: Long = Dates.todayEpochDay(),
    val note: String = "",
    val isIncome: Boolean = false,
    val matched: Int = 0,
    val error: String? = null,
)

/**
 * A small local grammar in the spirit of cents.' quick entry:
 * "lidl groceries 4.47 revolut", "rent 850 aib yesterday",
 * "salary 3200 revolut". No network, no NLP dependency; deterministic.
 */
object QuickEntryParser {

    private val amountRegex = Regex("""(?<![\w])(?:₹|€|\$|£)?\s*(\d{1,7}(?:[.,]\d{1,2})?)(?![\w])""")

    private val incomeWords = setOf(
        "salary", "income", "payday", "refund", "refunded", "paid me", "got paid", "wages", "bonus",
    )

    private val categoryAliases = mapOf(
        "groceries" to "Food", "grocery" to "Food", "lunch" to "Food", "dinner" to "Food",
        "coffee" to "Food", "cafe" to "Food", "takeaway" to "Food", "restaurant" to "Food",
        "bus" to "Transport", "train" to "Transport", "taxi" to "Transport", "luas" to "Transport",
        "petrol" to "Transport", "fuel" to "Transport", "uber" to "Transport",
        "shop" to "Shopping", "clothes" to "Shopping", "amazon" to "Shopping", "gift" to "Shopping",
        "rent" to "Bills", "bill" to "Bills", "electricity" to "Bills", "internet" to "Bills",
        "phone" to "Bills", "subscription" to "Bills",
        "cinema" to "Fun", "game" to "Fun", "concert" to "Fun", "fun" to "Fun",
        "pharmacy" to "Health", "doctor" to "Health", "medicine" to "Health", "dentist" to "Health",
        "savings" to "Savings", "save" to "Savings", "invest" to "Savings",
    )

    private val accountAliases = mapOf(
        "aib" to "AIB", "bank" to "AIB", "current account" to "AIB",
        "revolut" to "Revolut", "rev" to "Revolut",
        "savings" to "Savings", "revolut savings" to "Savings",
        "tesco" to "Tesco", "tesco gift" to "Tesco", "tesco gift card" to "Tesco",
        "lidl" to "Lidl", "lidl gift" to "Lidl",
        "aldi" to "Aldi", "aldi gift" to "Aldi",
        "cash" to "Cash", "coins" to "Cash",
    )

    fun parse(
        input: String,
        categories: List<Category>,
        accounts: List<Account>,
        currency: Currency,
        today: Long = Dates.todayEpochDay(),
    ): ParsedEntry {
        val raw = input.trim()
        if (raw.isBlank()) return ParsedEntry(error = "Scribble an amount first.")

        val lower = raw.lowercase()
        val amountMatch = amountRegex.find(raw)
        if (amountMatch == null) {
            return ParsedEntry(error = "I could not find an amount in that.")
        }
        val amountMinor = Money.parseToMinor(amountMatch.groupValues[1].replace(',', '.').let {
            if (it.count { c -> c == '.' } == 2) it.replaceFirst(".", "") else it
        }) ?: return ParsedEntry(error = "That amount does not look right.")

        var matched = 1
        val isIncome = incomeWords.any { lower.contains(it) }

        val epochDay = when {
            lower.contains("yesterday") -> today - 1
            lower.contains("today") -> today
            else -> today
        }

        // Account: longest alias wins, then a direct account name.
        var account: Account? = null
        var accountToken = ""
        val accountCandidates = accountAliases.entries
            .sortedByDescending { it.key.length }
            .map { it.key to it.value }
        for ((alias, family) in accountCandidates) {
            if (!lower.contains(alias)) continue
            val found = accounts.firstOrNull {
                !it.isArchived && it.name.lowercase().contains(family.lowercase())
            } ?: accounts.firstOrNull { !it.isArchived && it.name.lowercase().contains(alias) }
            if (found != null) {
                account = found
                accountToken = alias
                matched++
                break
            }
        }
        if (account == null) {
            account = accounts.firstOrNull { !it.isArchived && it.name.lowercase() in lower }
            if (account != null) {
                accountToken = account.name.lowercase()
                matched++
            }
        }

        var category: Category? = null
        var categoryToken = ""
        for (c in categories) {
            if (lower.contains(c.name.lowercase())) {
                category = c
                categoryToken = c.name.lowercase()
                matched++
                break
            }
        }
        if (category == null) {
            for ((alias, name) in categoryAliases) {
                if (lower.contains(alias)) {
                    category = categories.firstOrNull { it.name.equals(name, ignoreCase = true) }
                    if (category != null) {
                        categoryToken = alias
                        matched++
                        break
                    }
                }
            }
        }

        val note = raw
            .replace(amountMatch.value, " ")
            .lowercase()
            .replace(accountToken, " ")
            .replace(categoryToken, " ")
            .replace("today", " ")
            .replace("yesterday", " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            .take(120)

        return ParsedEntry(
            amountMinor = amountMinor,
            categoryId = category?.id,
            accountId = account?.id,
            epochDay = epochDay,
            note = note.ifBlank { category?.name ?: (if (isIncome) "Income" else "") },
            isIncome = isIncome,
            matched = matched,
        )
    }
}
