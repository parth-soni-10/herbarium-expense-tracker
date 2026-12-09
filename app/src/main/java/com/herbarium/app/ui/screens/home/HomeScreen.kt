package com.herbarium.app.ui.screens.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.BudgetJar
import com.herbarium.app.domain.ExpenseUi
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.ui.art.HerbGarden
import com.herbarium.app.ui.art.MascotMaomao
import com.herbarium.app.ui.art.MedicineJar
import com.herbarium.app.ui.charts.DonutChart
import com.herbarium.app.ui.charts.DonutSlice
import com.herbarium.app.ui.charts.WeeklyBars
import com.herbarium.app.ui.common.EmptyBlock
import com.herbarium.app.ui.common.PointsPill
import com.herbarium.app.ui.common.SectionTitle
import com.herbarium.app.ui.common.StatPill
import com.herbarium.app.ui.common.StatPillRow
import com.herbarium.app.ui.common.paletteColor
import com.herbarium.app.ui.components.Badge
import com.herbarium.app.ui.components.BadgeVariant
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.Progress
import com.herbarium.app.ui.components.Separator
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.HomeUiState
import com.herbarium.app.ui.vm.HomeViewModel
import com.herbarium.app.ui.vm.homeViewModelFactory
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

@Composable
fun HomeScreen(
    container: AppContainer,
    onAdd: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onSeeHistory: () -> Unit,
    onBudget: () -> Unit,
    onRewards: () -> Unit,
    onScribble: () -> Unit,
    onInbox: () -> Unit,
) {
    val vm: HomeViewModel = viewModel(factory = homeViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val expenses by container.expenseRepository.expenses.collectAsStateWithLifecycle(emptyList())
    val today = remember { Dates.todayEpochDay() }
    val digest = remember(expenses, state.categories, today) {
        weeklyDigest(expenses, state.categories, today)
    }
    val colors = herb

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .testTag("home_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = remember { Dates.greeting() },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.mutedForeground,
                    )
                    Text(
                        text = state.settings.userName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = Dates.format(today, "EEEE, d MMMM"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                PointsPill(state.points)
                Box(
                    Modifier
                        .padding(start = 8.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.card)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable(onClick = onInbox)
                        .semantics {
                            contentDescription = if (state.unreadNotifications > 0) {
                                "Lantern notes, ${state.unreadNotifications} unread"
                            } else {
                                "Lantern notes"
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🔔", style = MaterialTheme.typography.bodyLarge)
                    if (state.unreadNotifications > 0) {
                        Text(
                            text = if (state.unreadNotifications > 9) "9+" else state.unreadNotifications.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primaryForeground,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }

        item(key = "mascot", contentType = "mascot") {
            MascotCard(state = state, onClick = onRewards)
        }

        item(key = "quick", contentType = "quick") {
            QuickLogCard(
                categories = state.quickCategories,
                onAdd = onAdd,
                onScribble = onScribble,
            )
        }

        item(key = "budget", contentType = "budget") {
            BudgetHero(state = state, onClick = onBudget)
        }

        if (digest.hasAnything) {
            item(key = "week", contentType = "week") {
                WeeklySummaryCard(digest = digest, currency = state.settings.currency)
            }
        }

        item(key = "charts", contentType = "charts") {
            ChartsCard(
                state = state,
                onSeeHistory = onSeeHistory,
            )
        }

        item(key = "jars", contentType = "jars") {
            JarsCard(state = state, onBudget = onBudget)
        }

        item(key = "streak", contentType = "streak") {
            HerbCard(onClick = onRewards, contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Herb garden",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.foreground,
                        )
                        Text(
                            text = if (state.streak == 0) {
                                "Water it with one tiny entry today."
                            } else {
                                "${state.streak}-day streak. The mint is thriving."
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
                        variant = BadgeVariant.Default,
                    )
                }
                Spacer(Modifier.height(4.dp))
                HerbGarden(streak = state.streak, modifier = Modifier.fillMaxWidth())
            }
        }

        item(key = "recent", contentType = "recent") {
            RecentCard(
                recent = state.recent,
                currency = state.settings.currency,
                onSeeHistory = onSeeHistory,
                onEdit = onEdit,
                onAdd = onAdd,
            )
        }

        item(key = "footer", contentType = "footer") {
            Text(
                text = "Herbarium · offline, private, and made with herbs",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MascotCard(state: HomeUiState, onClick: () -> Unit) {
    val colors = herb
    val shape = RoundedCornerShape(24.dp)
    val brush = Brush.linearGradient(
        colors = listOf(
            colors.secondary.copy(alpha = if (colors.isDark) 0.55f else 0.8f),
            colors.card,
        ),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush)
            .border(1.dp, colors.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val moodLabel = when (state.mood) {
                MascotMood.PROUD -> "proud of you" to "✨"
                MascotMood.WORRIED -> "gentle check-in" to "🍵"
                MascotMood.SLEEPY -> "sleepy" to "🌙"
                MascotMood.HAPPY -> "content" to "🌿"
            }
            Badge(text = moodLabel.first, emoji = moodLabel.second, variant = BadgeVariant.Secondary)
            Text(
                text = "“${state.speech}”",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.foreground,
            )
            Text(
                text = if (state.todayHasEntry) "${state.settings.mascotName} · today's page is written" else "${state.settings.mascotName} · your apothecary friend",
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
            )
        }
        MascotMaomao(
            mood = state.mood,
            size = 118.dp,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun QuickLogCard(
    categories: List<com.herbarium.app.domain.Category>,
    onAdd: (Long) -> Unit,
    onScribble: () -> Unit,
) {
    val colors = herb
    HerbCard(contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Quick log",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.foreground,
                )
                Text(
                    text = "Tap a drawer, then tuck it in",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            Text(
                text = "3 taps",
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
            )
        }
        Spacer(Modifier.height(8.dp))
        HerbButton(
            text = "Scribble it",
            onClick = onScribble,
            variant = ButtonVariant.Outline,
            size = ButtonSize.Sm,
            leadingEmoji = "✒️",
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.take(4).forEach { category ->
                val tint = paletteColor(category.paletteIndex)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tint.copy(alpha = if (colors.isDark) 0.16f else 0.12f))
                        .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable { onAdd(category.id) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(category.emoji, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (categories.isEmpty()) {
                Text(
                    text = "Setting up the drawers…",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
        }
    }
}

@Composable
private fun BudgetHero(state: HomeUiState, onClick: () -> Unit) {
    val colors = herb
    val stats = state.month
    val budgetMinor = if (state.periodBudgetMinor > 0) state.periodBudgetMinor else stats.budgetMinor
    val spentMinor = if (state.periodBudgetMinor > 0) state.periodSpentMinor else stats.spentMinor
    val remainingMinor = (budgetMinor - spentMinor).coerceAtLeast(0)
    val fraction = if (budgetMinor > 0) {
        (spentMinor.toFloat() / budgetMinor).coerceIn(0f, 1f)
    } else 0f
    val overspent = budgetMinor > 0 && spentMinor > budgetMinor
    val accent = if (overspent) colors.accent else colors.primary

    HerbCard(onClick = onClick, contentPadding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = state.periodLabel.ifBlank { Dates.monthYear(Dates.todayEpochDay()) },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedForeground,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = Money.format(spentMinor, state.settings.currency),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.foreground,
                    )
                    Text(
                        text = if (budgetMinor > 0) {
                            " / ${Money.formatShort(budgetMinor, state.settings.currency)}"
                        } else {
                            " · no budget yet"
                        },
                        modifier = Modifier.padding(bottom = 4.dp, start = 2.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                    )
                }
                Text(
                    text = if (overspent) {
                        "A little over, and that is okay. The jars can be refilled gently."
                    } else if (state.periodBudgetMinor > 0) {
                        "A paced window, not a calendar month"
                    } else if (stats.daysLeft > 0) {
                        "${stats.daysLeft} days left in the ledger"
                    } else {
                        "Last day of the month. You did enough."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overspent) colors.accent else colors.mutedForeground,
                )
            }
            MedicineJar(
                fraction = fraction,
                color = accent,
                modifier = Modifier
                    .padding(start = 10.dp)
                    .size(width = 48.dp, height = 64.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Progress(fraction = fraction, color = accent)
        Spacer(Modifier.height(10.dp))
        StatPillRow(
            listOf(
                "🫧" to "${Money.formatShort(state.safeToSpendMinor, state.settings.currency)} safe today",
                "🍶" to "${Money.formatShort(remainingMinor, state.settings.currency)} left",
                "📓" to if (stats.entries == 1) "1 entry" else "${stats.entries} entries",
            ),
        )
    }
}

@Composable
private fun ChartsCard(state: HomeUiState, onSeeHistory: () -> Unit) {
    val colors = herb
    val weekTotal = state.weekBars.sumOf { it.amountMinor }
    HerbCard(contentPadding = 16.dp) {
        SectionTitle(title = "Where it went") {
            Text(
                text = Dates.monthYear(Dates.todayEpochDay()),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutChart(
                segments = state.spends.take(6).map {
                    DonutSlice(paletteColor(it.category.paletteIndex), it.share)
                },
                modifier = Modifier.size(138.dp),
                contentDescription = "Spending this month, " +
                    Money.format(state.month.spentMinor, state.settings.currency) +
                    " across " +
                    if (state.spends.size == 1) "1 drawer" else "${state.spends.size} drawers",
                center = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = Money.formatShort(state.month.spentMinor, state.settings.currency),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.foreground,
                        )
                        Text(
                            text = "this month",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                },
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (state.spends.isEmpty()) {
                    Text(
                        text = "The jars are empty and patient. Add an entry to see your petals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                } else {
                    state.spends.take(4).forEach { spend ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(paletteColor(spend.category.paletteIndex)),
                            )
                            Text(
                                text = spend.category.name,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 7.dp, end = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${(spend.share * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedForeground,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Separator()
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "This week",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Text(
                text = Money.format(weekTotal, state.settings.currency),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )
        }
        Spacer(Modifier.height(6.dp))
        WeeklyBars(
            bars = state.weekBars,
            contentDescription = "Spending this week, ${Money.format(weekTotal, state.settings.currency)}",
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Tap to browse the full ledger",
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSeeHistory)
                .padding(vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

@Composable
private fun RecentCard(
    recent: List<ExpenseUi>,
    currency: com.herbarium.app.util.Currency,
    onSeeHistory: () -> Unit,
    onEdit: (Long) -> Unit,
    onAdd: (Long) -> Unit,
) {
    val colors = herb
    HerbCard(
        contentPadding = 16.dp,
        modifier = Modifier.animateContentSize(spring(stiffness = 380f, dampingRatio = 0.86f)),
    ) {
        SectionTitle(title = "Recent") {
            Text(
                text = "See all",
                modifier = Modifier
                    .clickable(onClick = onSeeHistory)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
            )
        }
        Spacer(Modifier.height(6.dp))
        if (recent.isEmpty()) {
            EmptyBlock(
                emoji = "🧺",
                title = "The ledger is fresh",
                body = "Log a little something, or pour in some sample herbs to see the garden.",
                action = {
                    HerbButton(
                        text = "Log first entry",
                        onClick = { onAdd(0L) },
                        size = ButtonSize.Sm,
                        variant = ButtonVariant.Default,
                        leadingEmoji = "🌱",
                    )
                },
            )
        } else {
            recent.forEachIndexed { index, expense ->
                if (index > 0) Separator(Modifier.padding(vertical = 9.dp))
                RecentRow(expense = expense, currency = currency, onClick = { onEdit(expense.id) })
            }
        }
    }
}

@Composable
private fun RecentRow(expense: ExpenseUi, currency: com.herbarium.app.util.Currency, onClick: () -> Unit) {
    val colors = herb
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(paletteColor(expense.paletteIndex).copy(alpha = if (colors.isDark) 0.22f else 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(expense.emoji, style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 10.dp, end = 10.dp),
        ) {
            Text(
                text = expense.categoryName + if (expense.note.isNotBlank()) " · ${expense.note}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = Dates.friendlyDay(expense.epochDay),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
            )
        }
        Text(
            text = Money.format(expense.amountMinor, currency),
            style = MaterialTheme.typography.titleSmall,
            color = colors.foreground,
        )
    }
}

@Composable
private fun CategoryJarRow(jar: BudgetJar, currency: com.herbarium.app.util.Currency) {
    val colors = herb
    Row(verticalAlignment = Alignment.CenterVertically) {
        MedicineJar(
            fraction = jar.fraction,
            color = paletteColor(jar.category.paletteIndex),
            modifier = Modifier.size(width = 30.dp, height = 38.dp),
            animate = false,
            showLabel = false,
        )
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(jar.category.name, style = MaterialTheme.typography.labelMedium, color = colors.foreground)
            Text(
                text = "${Money.formatShort(jar.spentMinor, currency)} of ${Money.formatShort(jar.category.budgetMinor, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
            )
        }
        Text(
            text = if (jar.remainingMinor >= 0) "${Money.formatShort(jar.remainingMinor, currency)} left" else "over",
            style = MaterialTheme.typography.labelSmall,
            color = if (jar.remainingMinor >= 0) colors.success else colors.accent,
        )
    }
}

@Composable
private fun JarsCard(state: HomeUiState, onBudget: () -> Unit) {
    val colors = herb
    HerbCard(onClick = onBudget, contentPadding = 15.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Medicine jars",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.foreground,
                )
                Text(
                    text = "Each drawer has its own little budget",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            Text(
                text = "Tend them",
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
            )
        }
        Spacer(Modifier.height(10.dp))
        if (state.jars.isEmpty()) {
            Text(
                text = "Set a budget on any drawer and a jar will appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.jars.take(4).forEach { jar ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MedicineJar(
                            fraction = jar.fraction,
                            color = paletteColor(jar.category.paletteIndex),
                            modifier = Modifier.size(width = 30.dp, height = 40.dp),
                            animate = false,
                            showLabel = false,
                        )
                        Text(
                            text = jar.category.name,
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${(jar.fraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (jar.fraction >= 0.92f) colors.accent else colors.mutedForeground,
                        )
                    }
                }
            }
        }
    }
}
