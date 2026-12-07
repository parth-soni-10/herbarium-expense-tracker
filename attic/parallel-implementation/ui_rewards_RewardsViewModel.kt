package com.herbarium.app.ui.rewards

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Achievement
import com.herbarium.app.domain.Challenge
import com.herbarium.app.domain.Collectible
import com.herbarium.app.domain.CollectibleState
import com.herbarium.app.domain.GardenDay
import com.herbarium.app.domain.Insights
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.domain.TrackerSnapshot
import com.herbarium.app.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class RewardsUiState(
    val points: Int = 0,
    val streak: Int = 0,
    val garden: List<GardenDay> = emptyList(),
    val collectibles: List<CollectibleState> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val weekly: Challenge? = null,
    val monthly: Challenge? = null,
    val unlockedCount: Int = 0,
    val totalCollectibles: Int = RewardCatalog.collectibles.size,
    val nextCollectible: Collectible? = null,
    val pointsToNext: Int = 0,
    val entries: Int = 0,
    val loading: Boolean = true,
)

@Immutable
data class ClaimResult(
    val title: String,
    val points: Int,
    val message: String,
)

class RewardsViewModel(private val container: AppContainer) : ViewModel() {

    private val _events = MutableSharedFlow<ClaimResult>(extraBufferCapacity = 4)
    val events: SharedFlow<ClaimResult> = _events.asSharedFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            container.rewardRepository.points.collect { points ->
                container.rewardRepository.syncUnlocks(points)
            }
        }
    }

    val state: StateFlow<RewardsUiState> = combine(
        container.expenseRepository.expenses,
        container.expenseRepository.categories,
        container.rewardRepository.points,
        container.rewardRepository.claims,
        container.rewardRepository.unlocks,
    ) { expenses, categories, points, claims, unlocks ->
        val today = Dates.todayEpochDay()
        val weekStart = Dates.weekStart(today)
        val streak = Insights.streak(expenses, today)
        val noSpend = Insights.noSpendDaysThisMonth(expenses, today)
        val (lastSpent, lastBudget) = Insights.lastMonthStats(expenses, categories, today)
        val collectibleStates = RewardCatalog.collectibleStates(points, unlocks)
        val unlockedCount = collectibleStates.count { it.unlocked }
        val challengesCompleted = claims.count { it.startsWith("challenge-") || it.startsWith("monthly-") }
        val snapshot = TrackerSnapshot(
            entries = expenses.size,
            streak = streak,
            notesCount = expenses.count { it.note.isNotBlank() },
            noSpendDaysThisMonth = noSpend,
            lastMonthUnderBudget = lastBudget > 0 && lastSpent <= lastBudget,
            collectiblesUnlocked = unlockedCount,
            totalPoints = points,
            challengesCompleted = challengesCompleted,
        )
        val weekly = RewardCatalog.weeklyChallenge(
            weekStart = weekStart,
            weekExpenses = expenses,
            today = today,
            claims = claims,
        )
        val monthly = RewardCatalog.monthlyChallenge(Dates.monthKey(today), noSpend, claims)
        val next = RewardCatalog.nextCollectible(points)
        RewardsUiState(
            points = points,
            streak = streak,
            garden = Insights.garden(streak, today),
            collectibles = collectibleStates,
            achievements = RewardCatalog.achievementStates(snapshot, claims, challengesCompleted),
            weekly = weekly,
            monthly = monthly,
            unlockedCount = unlockedCount,
            nextCollectible = next,
            pointsToNext = ((next?.threshold ?: points) - points).coerceAtLeast(0),
            entries = expenses.size,
            loading = false,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RewardsUiState())

    fun claimAchievement(achievement: Achievement) {
        if (achievement.claimed) return
        if (!achievement.complete) {
            _events.tryEmit(ClaimResult(achievement.title, 0, "Almost there! ${achievement.description}"))
            return
        }
        viewModelScope.launch {
            val ok = container.rewardRepository.claim(
                id = "achievement-${achievement.id}",
                points = achievement.reward,
                reason = "claim:achievement",
            )
            if (ok) {
                _events.tryEmit(
                    ClaimResult(
                        title = achievement.title,
                        points = achievement.reward,
                        message = container.voice.reward(achievement.id.hashCode()),
                    ),
                )
            }
        }
    }

    fun claimChallenge(challenge: Challenge) {
        if (!challenge.complete) {
            _events.tryEmit(ClaimResult(challenge.title, 0, "So close! ${challenge.description}"))
            return
        }
        viewModelScope.launch {
            val ok = container.rewardRepository.claim(
                id = challenge.id,
                points = challenge.reward,
                reason = "claim:challenge",
            )
            if (ok) {
                _events.tryEmit(
                    ClaimResult(
                        title = challenge.title,
                        points = challenge.reward,
                        message = "Challenge complete! ${container.voice.reward(challenge.title.hashCode())}",
                    ),
                )
            }
        }
    }
}

/**
 * The reward screen also needs to refresh when the calendar rolls over; the daily tick
 * provides that without waking the app.
 */
private val DummyTick = kotlinx.coroutines.flow.flow {
    emit(Unit)
    kotlinx.coroutines.delay(60_000L)
}
