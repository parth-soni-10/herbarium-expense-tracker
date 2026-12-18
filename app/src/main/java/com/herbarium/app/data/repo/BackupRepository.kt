package com.herbarium.app.data.repo

import androidx.room.withTransaction
import com.herbarium.app.data.db.AccountEntity
import com.herbarium.app.data.db.AccountMoveEntity
import com.herbarium.app.data.db.CategoryEntity
import com.herbarium.app.data.db.ClaimEntity
import com.herbarium.app.data.db.CustomChallengeEntity
import com.herbarium.app.data.db.ExpenseEntity
import com.herbarium.app.data.db.ExpenseSplitEntity
import com.herbarium.app.data.db.HerbariumDatabase
import com.herbarium.app.data.db.PointEventEntity
import com.herbarium.app.data.db.RecurringEntity
import com.herbarium.app.data.db.UnlockEntity
import com.herbarium.app.data.prefs.SettingsRepository
import com.herbarium.app.data.prefs.parseBackupSettings
import com.herbarium.app.data.prefs.settingsBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupResult(
    val added: Int,
    val skipped: Int,
    val total: Int,
    /** Table name to the number of rows in the file that could not be read. */
    val dropped: Map<String, Int> = emptyMap(),
) {
    val droppedTotal: Int get() = dropped.values.sum()
}

/**
 * Versioned JSON backup with a merge import. IDs are preserved and clashes are
 * left alone, which makes a restore safe on a device that already has entries.
 * No serialization library: org.json is part of Android.
 */
class BackupRepository(
    private val db: HerbariumDatabase,
    private val settings: SettingsRepository? = null,
) {

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "Herbarium")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        settings?.settings?.first()?.let { current ->
            root.put("settings", settingsBlock(current))
        }
        root.put("categories", JSONArray().apply {
            for (e in db.categoryDao().all()) put(JSONObject().apply {
                put("id", e.id); put("name", e.name); put("emoji", e.emoji)
                put("palette", e.paletteIndex); put("budget", e.budgetMinor)
                put("sort", e.sortOrder); put("custom", e.isCustom)
            })
        })
        root.put("accounts", JSONArray().apply {
            for (e in db.accountDao().all()) put(JSONObject().apply {
                put("id", e.id); put("name", e.name); put("kind", e.kind)
                put("opening", e.openingBalanceMinor); put("last4", e.last4)
                put("sort", e.sortOrder); put("emoji", e.emoji)
                put("palette", e.paletteIndex); put("archived", e.isArchived)
            })
        })
        root.put("moves", JSONArray().apply {
            for (e in db.accountMoveDao().all()) put(JSONObject().apply {
                put("id", e.id); put("kind", e.kind); put("from", e.fromAccountId)
                put("to", e.toAccountId); put("amount", e.amountMinor); put("note", e.note)
                put("epochDay", e.epochDay); put("createdAt", e.createdAt)
            })
        })
        root.put("expenses", JSONArray().apply {
            for (e in db.expenseDao().all()) put(JSONObject().apply {
                put("id", e.id); put("amount", e.amountMinor); put("category", e.categoryId)
                put("note", e.note); put("epochDay", e.epochDay); put("createdAt", e.createdAt)
                put("account", e.accountId); put("last4", e.giftCardLast4); put("income", e.isIncome)
            })
        })
        root.put("splits", JSONArray().apply {
            for (e in db.splitDao().all()) put(JSONObject().apply {
                put("id", e.id); put("expense", e.expenseId); put("account", e.accountId)
                put("amount", e.amountMinor)
            })
        })
        root.put("recurring", JSONArray().apply {
            for (e in db.recurringDao().all()) put(JSONObject().apply {
                put("id", e.id); put("title", e.title); put("amount", e.amountMinor)
                put("category", e.categoryId); put("account", e.accountId)
                put("frequency", e.frequency); put("day", e.dayOfMonth)
                put("next", e.nextEpochDay); put("note", e.note)
                put("active", e.isActive); put("createdAt", e.createdAt); put("income", e.isIncome)
            })
        })
        root.put("points", JSONArray().apply {
            for (e in db.rewardDao().allPoints()) put(JSONObject().apply {
                put("id", e.id); put("delta", e.delta); put("reason", e.reason)
                put("epochDay", e.epochDay); put("createdAt", e.createdAt)
            })
        })
        root.put("unlocks", JSONArray().apply {
            for (e in db.rewardDao().allUnlocks()) put(JSONObject().apply {
                put("key", e.key); put("kind", e.kind); put("at", e.unlockedAt)
            })
        })
        root.put("claims", JSONArray().apply {
            for (e in db.rewardDao().allClaims()) put(JSONObject().apply {
                put("id", e.id); put("points", e.points); put("at", e.claimedAt)
            })
        })
        root.put("challenges", JSONArray().apply {
            for (e in db.challengeDao().all()) put(JSONObject().apply {
                put("id", e.id); put("title", e.title); put("description", e.description)
                put("emoji", e.emoji); put("kind", e.kind); put("goal", e.goal)
                put("category", e.categoryId); put("target", e.targetMinor)
                put("start", e.startEpoch); put("end", e.endEpoch)
                put("reward", e.reward); put("createdAt", e.createdAt)
            })
        })
        root.toString(2)
    }

    /**
     * Merges a backup into this ledger. When [targetAccountId] is a real account, the
     * entries and bills are written into it, so a restore can never leave data under
     * another account or an id this phone does not have.
     */
    suspend fun importJson(text: String, targetAccountId: Long = 0L): BackupResult = withContext(Dispatchers.IO) {
        val root = JSONObject(text)
        if (root.optString("app") != "Herbarium") {
            throw IllegalArgumentException("That is not a Herbarium backup.")
        }
        requireSupportedBackupVersion(root)
        val backupSettings = parseBackupSettings(root)
        var added = 0
        var skipped = 0
        val dropped = LinkedHashMap<String, Int>()
        db.withTransaction {
            val categoryIds = db.categoryDao().all().mapTo(HashSet()) { it.id }
            val categories = read("categories", root, dropped) { o ->
                CategoryEntity(
                    id = o.getLong("id"), name = o.getString("name"), emoji = o.getString("emoji"),
                    paletteIndex = o.optInt("palette"), budgetMinor = o.optLong("budget"),
                    sortOrder = o.optInt("sort"), isCustom = o.optBoolean("custom"),
                )
            }
            val newCategories = categories.filter { categoryIds.add(it.id) }
            db.categoryDao().insertAllIgnore(newCategories)
            added += newCategories.size; skipped += categories.size - newCategories.size

            val accountIds = db.accountDao().all().mapTo(HashSet()) { it.id }
            val accounts = read("accounts", root, dropped) { o ->
                AccountEntity(
                    id = o.getLong("id"), name = o.getString("name"), kind = o.getString("kind"),
                    openingBalanceMinor = o.optLong("opening"), last4 = o.optString("last4"),
                    sortOrder = o.optInt("sort"), emoji = o.optString("emoji", "🏦"),
                    paletteIndex = o.optInt("palette"), isArchived = o.optBoolean("archived"),
                )
            }
            val newAccounts = accounts.filter { accountIds.add(it.id) }
            db.accountDao().insertAllIgnore(newAccounts)
            added += newAccounts.size; skipped += accounts.size - newAccounts.size

            // The account that started the restore wins when it exists here. Without one,
            // an account from the file is kept only if this phone has it; otherwise the
            // first real account catches the rows instead of a stale id.
            val usableAccountIds = db.accountDao().all().mapTo(HashSet()) { it.id }
            val restoreAccount = targetAccountId.takeIf { it > 0L && it in usableAccountIds }
            fun accountFor(fileAccountId: Long): Long = restoreAccount
                ?: fileAccountId.takeIf { it in usableAccountIds }
                ?: usableAccountIds.firstOrNull()
                ?: 1L

            val moveIds = db.accountMoveDao().all().mapTo(HashSet()) { it.id }
            val moves = read("moves", root, dropped) { o ->
                AccountMoveEntity(
                    id = o.getLong("id"), kind = o.getString("kind"),
                    fromAccountId = remapMoveAccount(o.getLong("from"), ::accountFor),
                    toAccountId = remapMoveAccount(o.getLong("to"), ::accountFor),
                    amountMinor = o.getLong("amount"), note = o.optString("note"),
                    epochDay = o.getLong("epochDay"), createdAt = o.optLong("createdAt"),
                )
            }
            val newMoves = moves.filter { moveIds.add(it.id) }
            db.accountMoveDao().insertAllIgnore(newMoves)
            added += newMoves.size; skipped += moves.size - newMoves.size

            val expenseIds = db.expenseDao().all().mapTo(HashSet()) { it.id }
            val expenses = read("expenses", root, dropped) { o ->
                ExpenseEntity(
                    id = o.getLong("id"), amountMinor = o.getLong("amount"),
                    categoryId = o.getLong("category"), note = o.optString("note"),
                    epochDay = o.getLong("epochDay"), createdAt = o.optLong("createdAt"),
                    accountId = accountFor(o.optLong("account", 1)), giftCardLast4 = o.optString("last4"),
                    isIncome = o.optBoolean("income"),
                )
            }
            val newExpenses = expenses.filter { expenseIds.add(it.id) }
            db.expenseDao().insertAllIgnore(newExpenses)
            added += newExpenses.size; skipped += expenses.size - newExpenses.size

            val existingSplits = db.splitDao().all()
            val splits = read("splits", root, dropped) { o ->
                ExpenseSplitEntity(
                    id = o.getLong("id"), expenseId = o.getLong("expense"),
                    accountId = accountFor(o.getLong("account")), amountMinor = o.getLong("amount"),
                )
            }
            // A split may join only an entry that exists after the merge, and the
            // whole split set for that entry must add up to the entry total.
            val splitPlan = planSplitImport(
                splits = splits,
                existingSplitIds = existingSplits.mapTo(HashSet()) { it.id },
                existingSplits = existingSplits,
                expenseAmounts = db.expenseDao().all().associate { it.id to it.amountMinor },
            )
            db.splitDao().insertAllIgnore(splitPlan.accepted)
            added += splitPlan.accepted.size
            skipped += splitPlan.skipped
            if (splitPlan.dropped > 0) dropped["splits"] = (dropped["splits"] ?: 0) + splitPlan.dropped

            val recurringIds = db.recurringDao().all().mapTo(HashSet()) { it.id }
            val recurring = read("recurring", root, dropped) { o ->
                RecurringEntity(
                    id = o.getLong("id"), title = o.getString("title"), amountMinor = o.getLong("amount"),
                    categoryId = o.getLong("category"), accountId = accountFor(o.getLong("account")),
                    frequency = o.getString("frequency"), dayOfMonth = o.optInt("day", 1),
                    nextEpochDay = o.getLong("next"), note = o.optString("note"),
                    isActive = o.optBoolean("active", true), createdAt = o.optLong("createdAt"),
                    isIncome = o.optBoolean("income"),
                )
            }
            val newRecurring = recurring.filter { recurringIds.add(it.id) }
            db.recurringDao().insertAllIgnore(newRecurring)
            added += newRecurring.size; skipped += recurring.size - newRecurring.size

            val points = read("points", root, dropped) { o ->
                PointEventEntity(
                    id = o.getLong("id"), delta = o.getInt("delta"), reason = o.optString("reason"),
                    epochDay = o.optLong("epochDay"), createdAt = o.optLong("createdAt"),
                )
            }
            val existingPointIds = db.rewardDao().allPoints().mapTo(HashSet()) { it.id }
            val newPoints = points.filter { existingPointIds.add(it.id) }
            db.rewardDao().insertPointsIgnore(newPoints)
            added += newPoints.size; skipped += points.size - newPoints.size

            val unlocks = read("unlocks", root, dropped) { o ->
                UnlockEntity(o.getString("key"), o.optString("kind"), o.optLong("at"))
            }
            val existingUnlockKeys = db.rewardDao().allUnlocks().mapTo(HashSet()) { it.key }
            val newUnlocks = unlocks.filter { existingUnlockKeys.add(it.key) }
            db.rewardDao().insertUnlocksIgnore(newUnlocks)
            added += newUnlocks.size; skipped += unlocks.size - newUnlocks.size

            val claims = read("claims", root, dropped) { o ->
                ClaimEntity(o.getString("id"), o.optInt("points"), o.optLong("at"))
            }
            val existingClaimIds = db.rewardDao().allClaims().mapTo(HashSet()) { it.id }
            val newClaims = claims.filter { existingClaimIds.add(it.id) }
            db.rewardDao().insertClaimsIgnore(newClaims)
            added += newClaims.size; skipped += claims.size - newClaims.size

            val challengeIds = db.challengeDao().all().mapTo(HashSet()) { it.id }
            val challenges = read("challenges", root, dropped) { o ->
                CustomChallengeEntity(
                    id = o.getLong("id"), title = o.getString("title"),
                    description = o.optString("description"), emoji = o.optString("emoji", "🎯"),
                    kind = o.getString("kind"), goal = o.optInt("goal", 1),
                    categoryId = o.optLong("category"), targetMinor = o.optLong("target"),
                    startEpoch = o.getLong("start"), endEpoch = o.getLong("end"),
                    reward = o.optInt("reward", 30), createdAt = o.optLong("createdAt"),
                )
            }
            val newChallenges = challenges.filter { challengeIds.add(it.id) }
            db.challengeDao().insertAllIgnore(newChallenges)
            added += newChallenges.size; skipped += challenges.size - newChallenges.size
        }
        if (backupSettings != null) {
            settings?.applyBackupSettings(backupSettings)
        }
        BackupResult(added = added, skipped = skipped, total = added + skipped, dropped = dropped)
    }

    /**
     * The rows of one table. An entry that is not a JSON object is counted under
     * [key] in [dropped], so a restore that loses rows cannot report a full merge.
     */
    private fun array(root: JSONObject, key: String, dropped: MutableMap<String, Int>): List<JSONObject> {
        val a = root.optJSONArray(key) ?: return emptyList()
        val rows = ArrayList<JSONObject>(a.length())
        for (i in 0 until a.length()) {
            val row = runCatching { a.getJSONObject(i) }.getOrNull()
            if (row == null) {
                dropped[key] = (dropped[key] ?: 0) + 1
            } else {
                rows += row
            }
        }
        return rows
    }

    /** Reads every row it can and counts the ones [map] rejects, by table name. */
    private inline fun <T : Any> read(
        key: String,
        root: JSONObject,
        dropped: MutableMap<String, Int>,
        map: (JSONObject) -> T,
    ): List<T> {
        val rows = array(root, key, dropped)
        val out = ArrayList<T>(rows.size)
        for (row in rows) {
            val value = runCatching { map(row) }.getOrNull()
            if (value == null) {
                dropped[key] = (dropped[key] ?: 0) + 1
            } else {
                out += value
            }
        }
        return out
    }
}

internal const val BACKUP_VERSION = 3

internal fun backupVersion(root: JSONObject): Int = when (val raw = root.opt("version")) {
    is Number -> raw.toInt()
    is String -> raw.toIntOrNull() ?: 0
    else -> 0
}

internal fun requireSupportedBackupVersion(root: JSONObject) {
    if (backupVersion(root) > BACKUP_VERSION) {
        throw IllegalArgumentException("This backup was made by a newer version of Herbarium.")
    }
}

internal fun remapMoveAccount(fileAccountId: Long, accountFor: (Long) -> Long): Long =
    if (fileAccountId > 0L) accountFor(fileAccountId) else fileAccountId

internal data class SplitImportPlan(
    val accepted: List<ExpenseSplitEntity>,
    val skipped: Int,
    val dropped: Int,
)

/**
 * Keeps a split only for an expense that exists in the final ledger, keeps no ID
 * clash, and accepts the split group only when every leg is positive and the whole
 * set for that expense (old rows plus imported rows) adds up to the expense total.
 */
internal fun planSplitImport(
    splits: List<ExpenseSplitEntity>,
    existingSplitIds: Set<Long>,
    existingSplits: List<ExpenseSplitEntity>,
    expenseAmounts: Map<Long, Long>,
): SplitImportPlan {
    val seenIds = existingSplitIds.toHashSet()
    var skipped = 0
    val fresh = ArrayList<ExpenseSplitEntity>(splits.size)
    for (split in splits) {
        if (seenIds.add(split.id)) fresh += split else skipped++
    }

    val existingByExpense = existingSplits.groupBy { it.expenseId }
    val accepted = ArrayList<ExpenseSplitEntity>(fresh.size)
    var dropped = 0
    for ((expenseId, group) in fresh.groupBy { it.expenseId }) {
        val total = expenseAmounts[expenseId]
        if (total == null || total <= 0L) {
            dropped += group.size
            continue
        }
        val combined = existingByExpense[expenseId].orEmpty() + group
        if (combined.any { it.amountMinor <= 0L } || combined.sumOf { it.amountMinor } != total) {
            dropped += group.size
            continue
        }
        accepted += group
    }
    return SplitImportPlan(accepted = accepted, skipped = skipped, dropped = dropped)
}
