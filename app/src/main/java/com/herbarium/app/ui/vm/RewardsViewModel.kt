package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Achievement
import com.herbarium.app.domain.Challenge
import com.herbarium.app.domain.Collectible
import com.herbarium.app.domain.CollectibleState
import com.herbarium.app.domain.CustomChallengeKind
import com.herbarium.app.domain.CustomChallengeProgress
import com.herbarium.app.domain.CustomChallenges
import com.herbarium.app.domain.Insights
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.domain.TrackerSnapshot
import com.herbarium.app.domain.toDomain
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class RewardsUiState(
    val points: Int = 0,
    val streak: Int = 0,
    val garden: List<com.herbarium.app.domain.GardenDay> = emptyList(),
    val collectibles: List<CollectibleState> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val weekly: Challenge? = null,
    val monthly: Challenge? = null,
    val next: Collectible? = null,
    val unlockedCount: Int = 0,
    val customChallenges: List<CustomChallengeProgress> = emptyList(),
    val categories: List<com.herbarium.app.domain.Category> = emptyList(),
    val loading: Boolean = true,
    val claimableCount: Int = 0,
)

@Immutable
data class RewardsEvent(val message: String, val points: Int)

class RewardsViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<RewardsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<RewardsEvent> = _events

    val state: StateFlow<RewardsUiState> = combine(
        container.expenseRepository.expenses,
        container.expenseRepository.categories,
        container.rewardRepository.points,
        container.rewardRepository.claims,
        container.challengeRepository.items,
    ) { expenses, categories, points, claims, challenges ->
        build(expenses, categories, points, claims, challenges)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RewardsUiState())

    init {
        viewModelScope.launch {
            container.rewardRepository.points
                .distinctUntilChanged()
                .collect { container.rewardRepository.syncUnlocks(it) }
        }
    }

    private fun build(
        expenses: List<com.herbarium.app.domain.Expense>,
        categories: List<com.herbarium.app.domain.Category>,
        points: Int,
        claims: Set<String>,
        custom: List<com.herbarium.app.data.db.CustomChallengeEntity>,
    ): RewardsUiState {
        val today = Dates.todayEpochDay()
        val streak = Insights.streak(expenses, today)
        val unlocked = RewardCatalog.collectibleStates(points, emptySet())
        val unlockedCount = unlocked.count { it.unlocked }
        val noSpend = Insights.noSpendDaysThisMonth(expenses, today)
        val (lastSpent, lastBudget) = Insights.lastMonthStats(expenses, categories, today)
        val snapshot = TrackerSnapshot(
            entries = expenses.size,
            streak = streak,
            notesCount = expenses.count { it.note.isNotBlank() },
            noSpendDaysThisMonth = noSpend,
            lastMonthUnderBudget = lastBudget > 0L && lastSpent <= lastBudget,
            collectiblesUnlocked = unlockedCount,
            totalPoints = points,
            challengesCompleted = claims.count { it.startsWith("challenge-") || it.startsWith("monthly-") },
            lastMonthSpent = lastSpent,
            lastMonthBudget = lastBudget,
        )
        val achievements = RewardCatalog.achievementStates(snapshot, claims, snapshot.challengesCompleted)
        val week = RewardCatalog.weekExpenses(expenses, today)
        val weekly = RewardCatalog.weeklyChallenge(Dates.weekStart(today), week, today, claims)
        val monthly = RewardCatalog.monthlyChallenge(Dates.monthKey(today), noSpend, claims)
        val customProgress = custom.map {
            CustomChallenges.progress(it.toDomain(), expenses, today, claims)
        }
        val ui = RewardsUiState(
            points = points,
            streak = streak,
            garden = Insights.garden(streak, today),
            collectibles = unlocked,
            achievements = achievements,
            weekly = weekly,
            monthly = monthly,
            next = RewardCatalog.nextCollectible(points),
            unlockedCount = unlockedCount,
            customChallenges = customProgress,
            categories = categories,
            loading = false,
        )
        return ui.copy(claimableCount = claimablesOf(ui).size)
    }

    fun addCustomChallenge(
        title: String,
        emoji: String,
        kind: CustomChallengeKind,
        goal: Int,
        categoryId: Long,
        targetMinor: Long,
        weekly: Boolean,
    ) {
        if (title.isBlank() || goal <= 0) return
        // A cap quest is one decision (stayed under or not), so its goal is always 1.
        val effectiveGoal = if (kind == CustomChallengeKind.CATEGORY_CAP) 1 else goal
        viewModelScope.launch {
            val (start, end) = CustomChallenges.defaultWindow(Dates.todayEpochDay(), weekly)
            container.challengeRepository.add(
                com.herbarium.app.data.db.CustomChallengeEntity(
                    title = title.trim().take(40),
                    description = kind.label,
                    emoji = emoji.take(2).ifBlank { "🎯" },
                    kind = kind.name,
                    goal = effectiveGoal,
                    categoryId = categoryId,
                    targetMinor = targetMinor,
                    startEpoch = start,
                    endEpoch = end,
                    reward = if (weekly) 60 else 100,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            _events.emit(RewardsEvent("A new quest for the cabinet.", 0))
        }
    }

    fun claimCustom(progress: CustomChallengeProgress) {
        if (progress.claimable) award(customReward(progress), progress.challenge.id.hashCode())
    }

    fun deleteCustom(progress: CustomChallengeProgress) {
        viewModelScope.launch {
            container.challengeRepository.delete(progress.challenge.id)
        }
    }

    fun claimAchievement(achievement: Achievement) {
        if (achievement.claimable) award(achievementReward(achievement), achievement.id.hashCode())
    }

    fun claimChallenge(challenge: Challenge) {
        if (challenge.claimable) award(challengeReward(challenge), challenge.id.hashCode())
    }

    fun claimAll() {
        if (claimingAll) return
        val start = state.value
        if (claimablesOf(start).isEmpty()) return
        claimingAll = true
        viewModelScope.launch {
            try {
                var total = 0
                var count = 0
                val done = HashSet<String>()
                // Awarding points can finish a badge, so look again on the fresh state.
                repeat(3) {
                    val pending = claimablesOf(state.value).filter { it.id !in done }
                    if (pending.isEmpty()) return@repeat
                    for (reward in pending) {
                        if (container.rewardRepository.claim(reward.id, reward.points, reward.reason)) {
                            total += reward.points
                            count++
                            done += reward.id
                        }
                    }
                    if (count == 0) return@repeat
                    val target = start.points + total
                    withTimeoutOrNull(1_500) { state.first { it.points >= target } }
                }
                if (total > 0) {
                    val what = if (count == 1) "1 reward tucked away." else "$count rewards tucked away."
                    _events.emit(RewardsEvent(what, total))
                }
            } finally {
                claimingAll = false
            }
        }
    }

    private fun award(reward: ClaimableReward, voiceSeed: Int) {
        viewModelScope.launch {
            if (container.rewardRepository.claim(reward.id, reward.points, reward.reason)) {
                _events.emit(RewardsEvent(container.voice.reward(voiceSeed), reward.points))
            }
        }
    }

    private var claimingAll = false
}

private data class ClaimableReward(val id: String, val points: Int, val reason: String)

private fun challengeReward(challenge: Challenge) =
    ClaimableReward(challenge.id, challenge.reward, "challenge:${challenge.id}")

private fun achievementReward(achievement: Achievement) =
    ClaimableReward(achievement.id, achievement.reward, "achievement:${achievement.id}")

private fun customReward(progress: CustomChallengeProgress) =
    ClaimableReward("custom-${progress.challenge.id}", progress.challenge.reward, "challenge:custom")

private fun claimablesOf(state: RewardsUiState): List<ClaimableReward> = buildList {
    listOfNotNull(state.weekly, state.monthly)
        .filter { it.claimable }
        .forEach { add(challengeReward(it)) }
    state.customChallenges.filter { it.claimable }.forEach { add(customReward(it)) }
    state.achievements.filter { it.claimable }.forEach { add(achievementReward(it)) }
}
