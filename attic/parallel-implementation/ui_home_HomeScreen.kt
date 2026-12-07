package com.herbarium.app.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herbarium.app.domain.BudgetJar
import com.herbarium.app.domain.CategorySpend
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.ui.art.DonutChart
import com.herbarium.app.ui.art.HerbGarden
import com.herbarium.app.ui.art.MedicineJar
import com.herbarium.app.ui.art.MascotLian
import com.herbarium.app.ui.art.PaperLantern
import com.herbarium.app.ui.art.WeeklyBars
import com.herbarium.app.ui.common.Dot
import com.herbarium.app.ui.common.EmptyState
import com.herbarium.app.ui.common.ExpenseLine
import com.herbarium.app.ui.common.SectionHeader
import com.herbarium.app.ui.common.StatChip
import com.herbarium.app.ui.common.revealOnEnter
import com.herbarium.app.ui.components.Badge
import com.herbarium.app.ui.components.BadgeVariant
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.Progress
import com.herbarium.app.ui.components.Skeleton
import com.herbarium.app.ui.components.StickerChip
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onQuickAdd: (Long?) -> Unit,
    onOpenBudget: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenRewards: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) {
        HomeLoading()
        return
    }
    val colors = herb
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            HomeHeader(state, onOpenRewards)
        }
        item(key = "mascot") {
            MascotHero(state, Modifier.revealOnEnter(1), onOpenRewards)
        }
        item(key = "quick") {
            QuickLogCard(state, onQuickAdd, Modifier.revealOnEnter(2))
        }
        item(key = "jar") {
            BudgetCard(state, onOpenBudget, Modifier.revealOnEnter(3))
        }
        item(key = "donut") {
            SpendingCard(state, Modifier.revealOnEnter(4))
        }
        item(key = "week") {
            WeekCard(state, Modifier.revealOnEnter(5))
        }
        item(key = "garden") {
            GardenCard(state, Modifier.revealOnEnter(6))
        }
        item(key = "recent") {
            RecentCard(state, onOpenHistory, onQuickAdd, Modifier.revealOnEnter(7))
        }
        item(key = "footer") {
            Text(
                text = "Everything lives on this phone. No accounts, no analytics, no internet.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun HomeHeader(state: HomeUiState, onOpenRewards: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = Dates.greeting(),
                style = MaterialTheme.typography.labelMedium,
                color = herb.mutedForeground,
            )
            Text(
                text = "Herbarium",
                style = MaterialTheme.typography.displayMedium,
                color = herb.foreground,
                modifier = Modifier.padding(top = 1.dp),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                StatChip("🌿", "${state.points} pts", tint = herb.primary)
                StatChip("🏮", "${state.streak} day${if (state.streak == 1) "" else "s"}", tint = herb.accent)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PaperLantern(diameter = 46.dp)
            Text(
                text = "Lian",
                style = MaterialTheme.typography.labelSmall,
                color = herb.mutedForeground,
            )
        }
    }
}

@Composable
private fun MascotHero(state: HomeUiState, modifier: Modifier = Modifier, onOpenRewards: () -> Unit) {
    HerbCard(modifier = modifier, color = herb.secondary, contentPadding = 12.dp, onClick = onOpenRewards) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MascotLian(mood = state.mood, size = 118.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(
                        text = moodLabel(state.mood),
                        variant = when (state.mood) {
                            MascotMood.PROUD -> BadgeVariant.Success
                            MascotMood.WORRIED -> BadgeVariant.Secondary
                            else -> BadgeVariant.Default
                        },
                        emoji = moodEmoji(state.mood),
                    )
                    Spacer(Modifier.width(6.dp))
                    Badge(text = state.monthLabel, variant = BadgeVariant.Outline)
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(herb.card)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = state.speech,
                        style = MaterialTheme.typography.bodyMedium,
                        color = herb.cardForeground,
                    )
                }
                val next = state.nextCollectible
                if (next != null) {
                    Text(
                        text = "${state.pointsToNext} leaves until ${next.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = herb.secondaryForeground.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLogCard(state: HomeUiState, onQuickAdd: (Long?) -> Unit, modifier: Modifier = Modifier) {
    HerbCard(modifier = modifier) {
        SectionHeader(
            title = "Quick log",
            subtitle = "Pick a drawer, type the amount, tuck it in.",
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.quickCategories, key = { it.id }) { category ->
                StickerChip(
                    text = category.name,
                    emoji = category.emoji,
                    selected = false,
                    accent = herb.stickerPalette[category.paletteIndex.mod(herb.stickerPalette.size)],
                    onClick = { onQuickAdd(category.id) },
                )
            }
            item(key = "new") {
                StickerChip(
                    text = "New",
                    emoji = "＋",
                    selected = false,
                    accent = herb.primary,
                    onClick = { onQuickAdd(null) },
                )
            }
        }
    }
}

@Composable
private fun BudgetCard(state: HomeUiState, onOpenBudget: () -> Unit, modifier: Modifier = Modifier) {
    val colors = herb
    HerbCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(
                title = "The monthly jar",
                subtitle = if (state.stats.budgetMinor > 0) {
                    "${Money.format(state.stats.spentMinor, state.currency)} of ${
                        Money.format(state.stats.budgetMinor, state.currency)
                    }"
                } else {
                    "No budget set yet"
                },
                modifier = Modifier.weight(1f),
                action = {
                    HerbButton(
                        text = "Jars",
                        onClick = onOpenBudget,
                        variant = ButtonVariant.Ghost,
                        size = ButtonSize.Sm,
                    )
                },
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MedicineJar(
                fraction = state.budgetUsed,
                color = if (state.stats.remainingMinor < 0) colors.destructive else colors.primary,
                size = 84.dp,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                if (state.stats.budgetMinor > 0) {
                    Text(
                        text = if (state.stats.remainingMinor >= 0) {
                            "${Money.format(state.stats.remainingMinor, state.currency)} still in the jar"
                        } else {
                            "${Money.format(-state.stats.remainingMinor, state.currency)} over, gently noted"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.stats.remainingMinor >= 0) colors.foreground else colors.foreground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Progress(
                        fraction = state.budgetUsed,
                        color = if (state.budgetUsed >= 0.92f) colors.accent else colors.primary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "${(state.budgetUsed * 100).roundToInt()}% used",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                        Text(
                            "${state.stats.daysLeft} days left",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                } else {
                    Text(
                        "Give each drawer a budget and I will keep the jars topped up.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                    )
                    Spacer(Modifier.height(10.dp))
                    HerbButton("Set budgets", onOpenBudget, size = ButtonSize.Sm, variant = ButtonVariant.Secondary)
                }
            }
        }
    }
}

@Composable
private fun SpendingCard(state: HomeUiState, modifier: Modifier = Modifier) {
    val colors = herb
    HerbCard(modifier = modifier) {
        SectionHeader(
            title = "Where it went",
            subtitle = if (state.byCategory.isEmpty()) "Your first donut is one entry away." else "This month's drawers",
        )
        Spacer(Modifier.height(8.dp))
        if (state.byCategory.isEmpty()) {
            EmptyState(
                emoji = "🫙",
                title = "Jars are still full",
                body = "No spending logged this month. The apothecary is peaceful.",
            )
        } else {
            val palette = colors.stickerPalette
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                    DonutChart(
                        values = state.byCategory.map { it.spentMinor.toFloat() },
                        colors = state.byCategory.map { palette[it.category.paletteIndex.mod(palette.size)] },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = Money.formatShort(state.stats.spentMinor, state.currency),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.foreground,
                        )
                        Text("spent", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    state.byCategory.take(4).forEach { spend ->
                        LegendRow(spend, state.currency, palette[spend.category.paletteIndex.mod(palette.size)])
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendRow(spend: CategorySpend, currency: com.herbarium.app.util.Currency, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color, 8.dp)
        Spacer(Modifier.width(6.dp))
        Text(
            text = spend.category.emoji + " " + spend.category.name,
            style = MaterialTheme.typography.labelMedium,
            color = herb.foreground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Text(
            text = Money.format(spend.spentMinor, currency),
            style = MaterialTheme.typography.labelMedium,
            color = herb.mutedForeground,
        )
    }
}

@Composable
private fun WeekCard(state: HomeUiState, modifier: Modifier = Modifier) {
    val total = state.weekBars.sumOf { it.amountMinor }
    HerbCard(modifier = modifier) {
        SectionHeader(
            title = "This week",
            subtitle = "${Money.format(total, state.currency)} across ${state.weekBars.count { it.amountMinor > 0 }} day${
                if (state.weekBars.count { it.amountMinor > 0 } == 1) "" else "s"
            }",
        )
        Spacer(Modifier.height(10.dp))
        WeeklyBars(
            bars = state.weekBars,
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            state.weekBars.forEach { bar ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = bar.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bar.isToday) herb.accent else herb.mutedForeground,
                    )
                    if (bar.isToday) {
                        Spacer(Modifier.height(2.dp))
                        Dot(herb.accent, 4.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun GardenCard(state: HomeUiState, modifier: Modifier = Modifier) {
    HerbCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(
                title = "Herb garden",
                subtitle = when {
                    state.streak == 0 -> "Plant the first seed today."
                    state.streak < 7 -> "Keep watering. ${7 - state.streak} more for a full row."
                    else -> "A full row in bloom. Extraordinary."
                },
                modifier = Modifier.weight(1f),
            )
            StatChip("🌱", "${state.streak}/7", tint = herb.success)
        }
        Spacer(Modifier.height(4.dp))
        HerbGarden(
            garden = state.garden,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            state.garden.forEach {
                Text(
                    text = "D${it.index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (it.active) herb.success else herb.mutedForeground.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RecentCard(
    state: HomeUiState,
    onOpenHistory: () -> Unit,
    onQuickAdd: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    HerbCard(modifier = modifier) {
        SectionHeader(
            title = "Fresh in the ledger",
            action = {
                HerbButton(
                    text = "See all",
                    onClick = onOpenHistory,
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.Sm,
                )
            },
        )
        Spacer(Modifier.height(4.dp))
        if (state.recent.isEmpty()) {
            EmptyState(
                emoji = "🌙",
                title = "The ledger is sleeping",
                body = "Log the first expense and Lian will wake up with a praise or two.",
                cta = "Log the first one",
                onCta = { onQuickAdd(null) },
            )
        } else {
            state.recent.forEach { expense ->
                ExpenseLine(
                    expense = expense,
                    currency = state.currency,
                    onClick = onOpenHistory,
                )
            }
        }
    }
}

@Composable
private fun HomeLoading() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Skeleton(Modifier.fillMaxWidth().height(66.dp))
        Skeleton(Modifier.fillMaxWidth().height(150.dp), RoundedCornerShape(20.dp))
        Skeleton(Modifier.fillMaxWidth().height(96.dp), RoundedCornerShape(20.dp))
        Skeleton(Modifier.fillMaxWidth().height(170.dp), RoundedCornerShape(20.dp))
        Skeleton(Modifier.fillMaxWidth().height(220.dp), RoundedCornerShape(20.dp))
    }
}

private fun moodLabel(mood: MascotMood): String = when (mood) {
    MascotMood.HAPPY -> "cheerful"
    MascotMood.PROUD -> "proud"
    MascotMood.WORRIED -> "gentle"
    MascotMood.SLEEPY -> "sleepy"
}

private fun moodEmoji(mood: MascotMood): String = when (mood) {
    MascotMood.HAPPY -> "🌿"
    MascotMood.PROUD -> "✨"
    MascotMood.WORRIED -> "🫖"
    MascotMood.SLEEPY -> "🌙"
}
