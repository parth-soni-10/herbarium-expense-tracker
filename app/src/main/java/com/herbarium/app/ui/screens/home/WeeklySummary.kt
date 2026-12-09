package com.herbarium.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.CategorySpend
import com.herbarium.app.domain.Expense
import com.herbarium.app.domain.Insights
import com.herbarium.app.ui.common.paletteColor
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * What the Monday-based week around [today] looked like: the total, the biggest
 * drawer and how it compares with the week before.
 */
@Immutable
data class WeeklyDigest(
    val spentMinor: Long,
    val previousMinor: Long,
    val entries: Int,
    val top: CategorySpend?,
) {
    val hasAnything: Boolean get() = spentMinor > 0L || previousMinor > 0L

    val comparison: String?
        get() = when {
            previousMinor <= 0L -> null
            spentMinor == previousMinor -> "About the same as last week."
            else -> {
                val percent = (abs(spentMinor - previousMinor) * 100.0 / previousMinor).roundToInt()
                val change = if (percent == 0) "A little" else "$percent%"
                val direction = if (spentMinor > previousMinor) "more" else "less"
                "$change $direction than last week."
            }
        }
}

fun weeklyDigest(
    expenses: List<Expense>,
    categories: List<Category>,
    today: Long,
): WeeklyDigest {
    val start = Dates.weekStart(today)
    val end = start + 7
    return WeeklyDigest(
        spentMinor = Insights.spentInRange(expenses, start, end),
        previousMinor = Insights.spentInRange(expenses, start - 7, start),
        entries = Insights.entriesInRange(expenses, start, end),
        top = Insights.byCategory(expenses, categories, start, end).firstOrNull(),
    )
}

/** A compact "your week" card for the home page. */
@Composable
fun WeeklySummaryCard(digest: WeeklyDigest, currency: Currency) {
    val colors = herb
    HerbCard(contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Your week",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Text(
                text = "Mon to Sun",
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = Money.format(digest.spentMinor, currency),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
            Text(
                text = if (digest.entries == 1) " · 1 entry" else " · ${digest.entries} entries",
                modifier = Modifier.padding(bottom = 3.dp, start = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
        val top = digest.top
        if (top != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(paletteColor(top.category.paletteIndex)),
                )
                Text(
                    text = "${top.category.emoji} ${top.category.name}",
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 7.dp, end = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${(top.share * 100).toInt()}% of the week",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
            }
        }
        val comparison = digest.comparison
        val line = when {
            digest.spentMinor == 0L -> "Nothing spent yet this week. A tiny entry is enough."
            comparison != null -> comparison
            else -> "The first week with spending on this ledger."
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = line,
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
        )
    }
}
