package com.herbarium.app.ui.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Achievement
import com.herbarium.app.domain.Challenge
import com.herbarium.app.domain.Collectible
import com.herbarium.app.domain.CollectibleState
import com.herbarium.app.domain.Insights
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.domain.TrackerSnapshot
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
    ) { expenses, categories, points, claims ->
        build(expenses, categories, points, claims)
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
            loading = false,
        )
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
