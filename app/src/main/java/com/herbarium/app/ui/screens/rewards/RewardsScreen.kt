package com.herbarium.app.ui.screens.rewards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Achievement
import com.herbarium.app.domain.Challenge
import com.herbarium.app.domain.CollectibleKind
import com.herbarium.app.domain.CollectibleState
import com.herbarium.app.domain.CustomChallengeKind
import com.herbarium.app.domain.CustomChallengeProgress
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.ui.art.CollectibleArt
import com.herbarium.app.ui.art.HerbGarden
import com.herbarium.app.ui.art.MascotMaomao
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.common.PointsPill
import com.herbarium.app.ui.common.StatPillRow
import com.herbarium.app.ui.common.floatingBarContentPadding
import com.herbarium.app.ui.components.Badge
import com.herbarium.app.ui.components.BadgeVariant
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.HerbSheet
import com.herbarium.app.ui.components.Input
import com.herbarium.app.ui.components.Label
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Progress
import com.herbarium.app.ui.components.ScrollableTabs
import com.herbarium.app.ui.components.Select
import com.herbarium.app.ui.components.Tabs
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.RewardsUiState
import com.herbarium.app.ui.vm.RewardsViewModel
import com.herbarium.app.ui.vm.rewardsViewModelFactory

@Composable
fun RewardsScreen(container: AppContainer) {
    val vm: RewardsViewModel = viewModel(factory = rewardsViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = com.herbarium.app.data.prefs.UserSettings(),
    )
    val currency = settings.currency
    val toaster = LocalToaster.current
    val colors = herb
    val haptic = LocalHapticFeedback.current

    var tab by rememberSaveable { mutableStateOf(0) }
    var galleryFilter by rememberSaveable { mutableStateOf(0) }
    var detail by remember { mutableStateOf<CollectibleState?>(null) }
    var addingQuest by remember { mutableStateOf(false) }
    var removingQuest by remember { mutableStateOf<CustomChallengeProgress?>(null) }
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            container.celebrate()
            toaster.show(
                if (event.points > 0) "+${event.points} herb points · ${event.message}" else event.message,
                "✨",
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        HerbTopBar(
            title = "The reward cabinet",
            subtitle = "Herb points, treasures and little badges",
            actions = { PointsPill(state.points) },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 4.dp,
                bottom = floatingBarContentPadding(navigationBarBottom),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero") { PointsHero(state) }
            if (state.claimableCount > 0) {
                item(key = "claim-all") {
                    HerbButton(
                        text = if (state.claimableCount == 1) {
                            "Claim 1 reward"
                        } else {
                            "Claim all ${state.claimableCount} rewards"
                        },
                        onClick = { vm.claimAll() },
                        modifier = Modifier.fillMaxWidth(),
                        leadingEmoji = "✨",
                    )
                }
            }
            item(key = "garden") {
                HerbCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Your herb garden",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.foreground,
                            )
                            Text(
                                text = when (state.streak) {
                                    0 -> "One tiny entry plants the first seed."
                                    1 -> "1 day tended in a row."
                                    else -> "${state.streak} days tended in a row."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                        Badge(
                            text = when (state.streak) {
                                0 -> "seed"
                                1 -> "1 day"
                                else -> "${state.streak} days"
                            },
                            emoji = "🌱",
                        )
                    }
                    HerbGarden(streak = state.streak, modifier = Modifier.fillMaxWidth())
                }
            }
            val weekly = state.weekly
            if (weekly != null) {
                item(key = "weekly") {
                    ChallengeCard(
                        challenge = weekly,
                        title = "Weekly quest",
                        onClaim = { vm.claimChallenge(weekly) },
                    )
                }
            }
            val monthly = state.monthly
            if (monthly != null) {
                item(key = "monthly") {
                    ChallengeCard(
                        challenge = monthly,
                        title = "Monthly quest",
                        onClaim = { vm.claimChallenge(monthly) },
                    )
                }
            }
            item(key = "custom-quests") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Your quests",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.foreground,
                            modifier = Modifier.weight(1f),
                        )
                        HerbButton(
                            "New quest",
                            onClick = { addingQuest = true },
                            size = ButtonSize.Sm,
                            variant = ButtonVariant.Outline,
                            leadingEmoji = "🎯",
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.customChallenges.isEmpty()) {
                        Text(
                            "Make a no-spend count, a logging streak or a category cap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.customChallenges.forEach { quest ->
                                CustomQuestCard(
                                    quest = quest,
                                    onClaim = { vm.claimCustom(quest) },
                                    onDelete = { removingQuest = quest },
                                )
                            }
                        }
                    }
                }
            }
            item(key = "tabs") {
                Tabs(
                    items = listOf("Badges", "Gallery"),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (tab == 0) {
                items(state.achievements.size, key = { "ach-${state.achievements[it].id}" }) { index ->
                    val achievement = state.achievements[index]
                    AchievementCard(
                        achievement = achievement,
                        onClaim = { vm.claimAchievement(achievement) },
                    )
                }
            } else {
                item(key = "filters") {
                    val filters = listOf("All") + CollectibleKind.entries.map { it.label }
                    ScrollableTabs(
                        items = filters,
                        selectedIndex = galleryFilter,
                        onSelect = { galleryFilter = it },
                    )
                }
                item(key = "count") {
                    Text(
                        text = "${state.unlockedCount} of ${state.collectibles.size} treasures found",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                }
                val filtered = if (galleryFilter == 0) {
                    state.collectibles
                } else {
                    val kind = CollectibleKind.entries[galleryFilter - 1]
                    state.collectibles.filter { it.item.kind == kind }
                }
                items((filtered.size + 2) / 3, key = { row -> "gallery-$galleryFilter-$row" }) { rowIndex ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        filtered.drop(rowIndex * 3).take(3).forEach { item ->
                            GalleryCard(
                                state = item,
                                modifier = Modifier.weight(1f),
                                onClick = { detail = item },
                            )
                        }
                        repeat(3 - minOf(3, filtered.size - rowIndex * 3)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                item(key = "gallery-foot") {
                    Text(
                        text = "Keep tending your ledger. Treasures unlock with herb points.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    val selected = detail
    if (selected != null) {
        HerbSheet(visible = true, onDismiss = { detail = null }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CollectibleArt(
                    kind = selected.item.kind,
                    tier = selected.item.tier,
                    unlocked = selected.unlocked,
                    size = 132.dp,
                )
                Text(
                    text = selected.item.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.foreground,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = selected.item.kind.label + if (selected.unlocked) " · collected" else " · still hidden",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected.unlocked) colors.primary else colors.mutedForeground,
                )
                Text(
                    text = selected.item.blurb,
                    modifier = Modifier.padding(top = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    textAlign = TextAlign.Center,
                )
                if (!selected.unlocked) {
                    Spacer(Modifier.height(10.dp))
                    Badge(
                        text = "${(selected.item.threshold - state.points).coerceAtLeast(0)} more herb points",
                        emoji = "🌿",
                        variant = BadgeVariant.Outline,
                    )
                }
                Spacer(Modifier.height(14.dp))
                HerbButton(
                    text = "Back to the cabinet",
                    onClick = { detail = null },
                    variant = ButtonVariant.Secondary,
                    size = ButtonSize.Sm,
                )
            }
        }
    }

    val removing = removingQuest
    if (removing != null) {
        HerbDialog(
            title = "Let this quest go?",
            onDismiss = { removingQuest = null },
            confirmText = "Remove",
            confirmVariant = ButtonVariant.Destructive,
            onConfirm = {
                vm.deleteCustom(removing)
                removingQuest = null
            },
        ) {
            Text(
                text = "${removing.challenge.emoji} ${removing.challenge.title}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.foreground,
            )
            Text(
                text = "Points you already claimed stay. The quest itself goes away.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }

    if (addingQuest) {
        CustomQuestDialog(
            categories = state.categories,
            currency = currency,
            onDismiss = { addingQuest = false },
            onSave = { title, kind, goal, categoryId, targetMinor, weekly ->
                vm.addCustomChallenge(title, "🎯", kind, goal, categoryId, targetMinor, weekly)
                addingQuest = false
            },
        )
    }
}
