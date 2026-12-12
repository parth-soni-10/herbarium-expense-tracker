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
    val toaster = LocalToaster.current
    val colors = herb
    val haptic = LocalHapticFeedback.current

    var tab by rememberSaveable { mutableStateOf(0) }
    var galleryFilter by rememberSaveable { mutableStateOf(0) }
    var detail by remember { mutableStateOf<CollectibleState?>(null) }
    var addingQuest by remember { mutableStateOf(false) }
    var removingQuest by remember { mutableStateOf<CustomChallengeProgress?>(null) }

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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 122.dp),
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
            onDismiss = { addingQuest = false },
            onSave = { title, kind, goal, categoryId, targetMinor, weekly ->
                vm.addCustomChallenge(title, "🎯", kind, goal, categoryId, targetMinor, weekly)
                addingQuest = false
            },
        )
    }
}

@Composable
private fun CustomQuestCard(
    quest: CustomChallengeProgress,
    onClaim: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = herb
    val fraction = if (quest.challenge.goal > 0) {
        quest.progress.toFloat() / quest.challenge.goal
    } else 0f
    HerbCard(contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(quest.challenge.emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(quest.challenge.title, style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Text(
                    "${quest.challenge.kind.label} · ${quest.progress}/${quest.challenge.goal}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            Text("+${quest.challenge.reward}🌿", style = MaterialTheme.typography.labelMedium, color = colors.primary)
        }
        Spacer(Modifier.height(8.dp))
        Progress(fraction = fraction.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth())
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (quest.claimed) {
                Badge(text = "Claimed", emoji = "🌿", variant = BadgeVariant.Outline)
            } else if (quest.claimable) {
                HerbButton("Claim", onClick = onClaim, size = ButtonSize.Sm)
            } else {
                Text(
                    "A few more leaves to go",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
            }
            Spacer(Modifier.weight(1f))
            HerbButton(
                "Remove",
                onClick = onDelete,
                size = ButtonSize.Sm,
                variant = ButtonVariant.Ghost,
            )
        }
    }
}

@Composable
private fun CustomQuestDialog(
    categories: List<com.herbarium.app.domain.Category>,
    onDismiss: () -> Unit,
    onSave: (String, CustomChallengeKind, Int, Long, Long, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(CustomChallengeKind.LOG_COUNT) }
    var goalText by remember { mutableStateOf("5") }
    var categoryId by remember { mutableStateOf(0L) }
    var targetText by remember { mutableStateOf("") }
    var weekly by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val goal = goalText.toIntOrNull() ?: 0
    val target = com.herbarium.app.util.Money.parseToMinor(targetText) ?: 0L
    val needsCategory = kind == CustomChallengeKind.CATEGORY_CAP
    val valid = title.isNotBlank() && goal > 0 && (!needsCategory || (categoryId > 0L && target > 0L))

    HerbDialog(
        title = "A quest of your own",
        onDismiss = onDismiss,
        confirmText = "Start quest",
        onConfirm = {
            if (!valid) {
                error = when {
                    title.isBlank() -> "Give the quest a name."
                    needsCategory && categoryId <= 0L -> "Choose a drawer for the cap."
                    needsCategory && target <= 0L -> "Enter a cap above zero."
                    else -> "Enter a number above zero."
                }
            } else {
                onSave(title, kind, goal, categoryId, target, weekly)
            }
        },
    ) {
        val problem = error
        if (problem != null) {
            Text(
                text = problem,
                style = MaterialTheme.typography.labelSmall,
                color = herb.destructive,
            )
        }
        Label("What are you chasing?")
        Input(
            value = title,
            onValueChange = { title = it.take(40); error = null },
            placeholder = "No takeaway week",
        )
        Label("Kind")
        Select(
            items = CustomChallengeKind.entries,
            selected = kind,
            onSelect = { kind = it },
            labelOf = { it.label },
        )
        if (kind == CustomChallengeKind.LOG_COUNT) {
            Label("Entries to log")
            Input(
                value = goalText,
                onValueChange = { goalText = it.filter(Char::isDigit).take(3) },
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
            )
        }
        if (kind == CustomChallengeKind.NO_SPEND_DAYS) {
            Label("No-spend days")
            Input(
                value = goalText,
                onValueChange = { goalText = it.filter(Char::isDigit).take(2) },
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
            )
        }
        if (kind == CustomChallengeKind.CATEGORY_CAP) {
            Label("Drawer")
            Select(
                items = listOf(0L) + categories.map { it.id },
                selected = categoryId,
                onSelect = { categoryId = it },
                labelOf = { id -> categories.firstOrNull { it.id == id }?.let { "${it.emoji} ${it.name}" } ?: "Choose a drawer" },
            )
            Label("Cap")
            Input(
                value = targetText,
                onValueChange = { targetText = com.herbarium.app.util.Money.sanitizeAmount(it); error = null },
                placeholder = "50.00",
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Weekly window",
                style = MaterialTheme.typography.bodyMedium,
                color = herb.foreground,
                modifier = Modifier.weight(1f),
            )
            androidx.compose.material3.Switch(checked = weekly, onCheckedChange = { weekly = it })
        }
        Text(
            if (weekly) "Resets on Monday and pays 60 herb points." else "Runs to the end of the month and pays 100 herb points.",
            style = MaterialTheme.typography.bodySmall,
            color = herb.mutedForeground,
            modifier = Modifier.padding(top = 4.dp),
        )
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
            MascotMaomao(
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
        StatPillRow(
            listOf(
                "🔥" to "${state.streak}-day streak",
                "🎁" to if (state.unlockedCount == 1) "1 treasure" else "${state.unlockedCount} treasures",
                "🏅" to if (state.achievements.count { it.claimed } == 1) {
                    "1 badge"
                } else {
                    "${state.achievements.count { it.claimed }} badges"
                },
            ),
        )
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
