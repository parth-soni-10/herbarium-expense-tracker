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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.ui.art.CollectibleArt
import com.herbarium.app.ui.art.HerbGarden
import com.herbarium.app.ui.art.MascotLian
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.common.PointsPill
import com.herbarium.app.ui.common.StatPill
import com.herbarium.app.ui.components.Badge
import com.herbarium.app.ui.components.BadgeVariant
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.HerbSheet
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Progress
import com.herbarium.app.ui.components.ScrollableTabs
import com.herbarium.app.ui.components.Separator
import com.herbarium.app.ui.components.Tabs
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.RewardsUiState
import com.herbarium.app.ui.vm.RewardsViewModel
import com.herbarium.app.ui.vm.rewardsViewModelFactory

@Composable
fun RewardsScreen(container: AppContainer) {
    val vm: RewardsViewModel = viewModel(factory = rewardsViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current
    val colors = herb
    val haptic = LocalHapticFeedback.current

    var tab by rememberSaveable { mutableStateOf(0) }
    var galleryFilter by rememberSaveable { mutableStateOf(0) }
    var detail by remember { mutableStateOf<CollectibleState?>(null) }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            container.celebrate()
            toaster.show("+${event.points} herb points · ${event.message}", "✨")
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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero") { PointsHero(state) }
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
                                text = if (state.streak == 0) {
                                    "One tiny entry plants the first seed."
                                } else {
                                    "${state.streak} days tended in a row."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                        Badge(
                            text = state.streak.takeIf { it > 0 }?.let { "$it days" } ?: "seed",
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
}

@Composable
private fun PointsHero(state: RewardsUiState) {
    val colors = herb
    val shape = RoundedCornerShape(24.dp)
    val brush = Brush.linearGradient(
        listOf(colors.primary.copy(alpha = if (colors.isDark) 0.3f else 0.16f), colors.card),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush)
            .border(1.dp, colors.border, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "HERB POINTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
                Text(
                    text = "${state.points}",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.foreground,
                )
                Text(
                    text = state.next?.let { "${it.threshold - state.points} points until ${it.name}" }
                        ?: "Every treasure in the cabinet is yours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            MascotLian(
                mood = if (state.streak >= 3 || state.points >= 100) MascotMood.PROUD else MascotMood.HAPPY,
                size = 96.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
        val next = state.next
        if (next != null) {
            Progress(
                fraction = state.points.toFloat() / next.threshold,
                height = 7.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill("🔥", "${state.streak}-day streak")
            StatPill("🎁", "${state.unlockedCount} treasures")
            StatPill("🏅", "${state.achievements.count { it.claimed }} badges")
        }
    }
}

@Composable
private fun ChallengeCard(challenge: Challenge, title: String, onClaim: () -> Unit) {
    val colors = herb
    HerbCard(contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.optionsBackground()),
                contentAlignment = Alignment.Center,
            ) {
                Text(challenge.emoji, style = MaterialTheme.typography.titleMedium)
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
                Text(
                    text = challenge.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.foreground,
                )
            }
            Badge(text = "+${challenge.reward}", emoji = "🌿", variant = BadgeVariant.Default)
        }
        Text(
            text = challenge.description,
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
        )
        Spacer(Modifier.height(8.dp))
        Progress(fraction = challenge.progress.toFloat() / challenge.goal, height = 7.dp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${challenge.progress} of ${challenge.goal}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
            )
            when {
                challenge.claimed -> Badge(text = "Collected", emoji = "✓", variant = BadgeVariant.Success)
                challenge.complete -> HerbButton(
                    text = "Claim +${challenge.reward}",
                    onClick = onClaim,
                    size = ButtonSize.Sm,
                )
                else -> Text(
                    text = "In progress",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
            }
        }
    }
}

@Composable
private fun AchievementCard(achievement: Achievement, onClaim: () -> Unit) {
    val colors = herb
    HerbCard(contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.optionsBackground()),
                contentAlignment = Alignment.Center,
            ) {
                Text(achievement.emoji, style = MaterialTheme.typography.titleMedium)
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
            ) {
                Text(
                    text = achievement.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.foreground,
                )
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(6.dp))
                Progress(
                    fraction = achievement.progress.toFloat() / achievement.goal,
                    height = 6.dp,
                    color = if (achievement.complete) colors.success else colors.primary,
                    animate = false,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Badge(text = "+${achievement.reward}", emoji = "🌿", variant = BadgeVariant.Secondary)
                Spacer(Modifier.height(6.dp))
                when {
                    achievement.claimed -> Text(
                        text = "collected",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.success,
                    )
                    achievement.complete -> HerbButton(
                        text = "Claim",
                        onClick = onClaim,
                        size = ButtonSize.Sm,
                    )
                    else -> Text(
                        text = "${achievement.progress}/${achievement.goal}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryCard(
    state: CollectibleState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = herb
    Column(
        modifier = modifier
            .height(150.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(
                1.dp,
                if (state.unlocked) colors.primary.copy(alpha = 0.35f) else colors.border,
                RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        CollectibleArt(
            kind = state.item.kind,
            tier = state.item.tier,
            unlocked = state.unlocked,
            size = 62.dp,
        )
        Text(
            text = state.item.name,
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (state.unlocked) colors.foreground else colors.mutedForeground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (state.unlocked) "collected" else "${state.item.threshold} pts",
            style = MaterialTheme.typography.labelSmall,
            color = if (state.unlocked) colors.primary else colors.mutedForeground,
        )
    }
}

@Composable
private fun com.herbarium.app.ui.theme.ApothecaryColors.optionsBackground() =
    if (isDark) muted.copy(alpha = 0.55f) else muted.copy(alpha = 0.7f)
