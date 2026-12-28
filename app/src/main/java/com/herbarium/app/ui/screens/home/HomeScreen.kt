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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.ExpenseUi
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.ui.art.HerbFooterScene
import com.herbarium.app.ui.art.HerbGarden
import com.herbarium.app.ui.art.MascotMaomao
import com.herbarium.app.ui.art.MedicineJar
import com.herbarium.app.ui.charts.DonutChart
import com.herbarium.app.ui.charts.DonutSlice
import com.herbarium.app.ui.charts.WeeklyBars
import com.herbarium.app.ui.common.EmptyBlock
import com.herbarium.app.ui.common.PointsPill
import com.herbarium.app.ui.common.floatingBarContentPadding
import com.herbarium.app.ui.common.SectionTitle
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
    val today = remember { Dates.todayEpochDay() }
    val digest = state.digest
    val colors = herb

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .testTag("home_list"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 6.dp,
            bottom = floatingBarContentPadding(
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
        ),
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HerbFooterScene()
                Text(
                    text = "Herbarium · offline, private, and made with herbs",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}
