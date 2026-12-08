package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Achievement
import com.herbarium.app.domain.Challenge
import com.herbarium.app.domain.Collectible
import com.herbarium.app.domain.CollectibleState
import com.herbarium.app.domain.CustomChallenge
import com.herbarium.app.domain.CustomChallengeKind
import com.herbarium.app.domain.CustomChallengeProgress
import com.herbarium.app.domain.CustomChallenges
import com.herbarium.app.domain.Insights
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.domain.TrackerSnapshot
import com.herbarium.app.domain.toDomain
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
        return RewardsUiState(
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
        viewModelScope.launch {
            val (start, end) = CustomChallenges.defaultWindow(Dates.todayEpochDay(), weekly)
            container.challengeRepository.add(
                com.herbarium.app.data.db.CustomChallengeEntity(
                    title = title.trim().take(40),
                    description = kind.label,
                    emoji = emoji.take(2).ifBlank { "🎯" },
                    kind = kind.name,
                    goal = goal,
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
        if (!progress.claimable) return
        viewModelScope.launch {
            val awarded = container.rewardRepository.claim(
                id = "custom-${progress.challenge.id}",
                points = progress.challenge.reward,
                reason = "challenge:custom",
            )
            if (awarded) {
                _events.emit(
                    RewardsEvent(
                        container.voice.reward(progress.challenge.id.hashCode()),
                        progress.challenge.reward,
                    ),
                )
            }
        }
    }

    fun deleteCustom(progress: CustomChallengeProgress) {
        viewModelScope.launch {
            container.challengeRepository.delete(progress.challenge.id)
        }
    }

    fun claimAchievement(achievement: Achievement) {
        if (!achievement.claimable) return
        viewModelScope.launch {
            val awarded = container.rewardRepository.claim(
                id = achievement.id,
                points = achievement.reward,
                reason = "achievement:${achievement.id}",
            )
            if (awarded) {
                _events.emit(RewardsEvent(container.voice.reward(achievement.id.hashCode()), achievement.reward))
            }
        }
    }

    fun claimChallenge(challenge: Challenge) {
        if (!challenge.claimable) return
        viewModelScope.launch {
            val awarded = container.rewardRepository.claim(
                id = challenge.id,
                points = challenge.reward,
                reason = "challenge:${challenge.id}",
            )
            if (awarded) {
                _events.emit(RewardsEvent(container.voice.reward(challenge.id.hashCode()), challenge.reward))
            }
        }
    }
}
