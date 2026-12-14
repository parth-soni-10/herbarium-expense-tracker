package com.herbarium.app.domain

import androidx.compose.runtime.Immutable
import com.herbarium.app.data.db.CustomChallengeEntity
import com.herbarium.app.util.Dates

enum class CustomChallengeKind(val label: String) {
    LOG_COUNT("Log entries"),
    NO_SPEND_DAYS("No-spend days"),
    CATEGORY_CAP("Stay under a cap"),
    ;

    companion object {
        fun from(raw: String): CustomChallengeKind = entries.firstOrNull { it.name == raw } ?: LOG_COUNT
    }
}

@Immutable
data class CustomChallenge(
    val id: Long,
    val title: String,
    val description: String,
    val emoji: String,
    val kind: CustomChallengeKind,
    val goal: Int,
    val categoryId: Long,
    val targetMinor: Long,
    val startEpoch: Long,
    val endEpoch: Long,
    val reward: Int,
    val createdAt: Long,
)

fun CustomChallengeEntity.toDomain() = CustomChallenge(
    id = id,
    title = title,
    description = description,
    emoji = emoji,
    kind = CustomChallengeKind.from(kind),
    goal = goal,
    categoryId = categoryId,
    targetMinor = targetMinor,
    startEpoch = startEpoch,
    endEpoch = endEpoch,
    reward = reward,
    createdAt = createdAt,
)

@Immutable
data class CustomChallengeProgress(
    val challenge: CustomChallenge,
    val progress: Int,
    val claimed: Boolean,
) {
    val complete: Boolean get() = progress >= challenge.goal
    val claimable: Boolean get() = complete && !claimed
}

object CustomChallenges {

    fun progress(
        challenge: CustomChallenge,
        expenses: List<Expense>,
        today: Long,
        claims: Set<String>,
    ): CustomChallengeProgress {
        val inRange = expenses.filter {
            it.epochDay >= challenge.startEpoch && it.epochDay < challenge.endEpoch
        }
        val value = when (challenge.kind) {
            CustomChallengeKind.LOG_COUNT -> if (challenge.categoryId > 0L) {
                inRange.count { it.categoryId == challenge.categoryId }
            } else {
                inRange.size
            }
            CustomChallengeKind.NO_SPEND_DAYS -> {
                val end = minOf(challenge.endEpoch, today)
                val spendDays = inRange.map { it.epochDay }.toHashSet()
                var count = 0
                var day = challenge.startEpoch
                while (day < end) {
                    if (!spendDays.contains(day)) count++
                    day++
                }
                count
            }
            CustomChallengeKind.CATEGORY_CAP -> {
                // A cap is only proven once the window has closed, so it cannot be claimed early.
                if (today < challenge.endEpoch) {
                    0
                } else {
                    val spent = SpendRange.nonIncomeByCategory(
                        inRange,
                        challenge.startEpoch,
                        challenge.endEpoch,
                    )[challenge.categoryId] ?: 0L
                    if (spent <= challenge.targetMinor) 1 else 0
                }
            }
        }
        return CustomChallengeProgress(
            challenge = challenge,
            progress = value.coerceAtMost(challenge.goal),
            claimed = "custom-${challenge.id}" in claims,
        )
    }

    fun defaultWindow(today: Long, weekly: Boolean): Pair<Long, Long> =
        if (weekly) {
            Dates.weekStart(today) to Dates.weekStart(today) + 7
        } else {
            Dates.monthStart(today) to Dates.monthEndExclusive(today)
        }
}
