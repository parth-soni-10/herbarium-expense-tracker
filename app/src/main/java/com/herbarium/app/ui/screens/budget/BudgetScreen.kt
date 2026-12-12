package com.herbarium.app.ui.screens.budget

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.Category
import com.herbarium.app.domain.DEFAULT_DRAWERS
import com.herbarium.app.domain.missingDefaultDrawers
import com.herbarium.app.domain.newHomeFor
import com.herbarium.app.ui.art.MedicineJar
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.common.StatPillRow
import com.herbarium.app.ui.common.paletteColor
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.HerbSlider
import com.herbarium.app.ui.components.Input
import com.herbarium.app.ui.components.Label
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Progress
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.BudgetViewModel
import com.herbarium.app.ui.vm.BudgetUiState
import com.herbarium.app.ui.vm.budgetViewModelFactory
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

private val emojiChoices = listOf("🍜", "🌿", "🧾", "🎠", "🛍️", "🚌", "🏮", "🫙", "🍵", "🌸", "🪷", "🧺")

@Composable
fun BudgetScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: BudgetViewModel = viewModel(factory = budgetViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current
    val colors = herb

    var editing by remember { mutableStateOf<Category?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(Unit) {
        vm.events.collect { message -> toaster.show(message, "🍶") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        HerbTopBar(
            title = "Medicine jars",
            subtitle = "Monthly budgets, gently kept",
            onBack = onBack,
            actions = {
                HerbButton(
                    text = "New drawer",
                    onClick = { adding = true },
                    size = ButtonSize.Sm,
                    variant = ButtonVariant.Outline,
                    leadingEmoji = "🪵",
                )
            },
        )
        val missingDefaults = missingDefaultDrawers(state.categories.mapTo(HashSet()) { it.id })
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "summary") { BudgetSummary(state) }
            if (missingDefaults.isNotEmpty()) {
                item(key = "restore") {
                    Column {
                        HerbButton(
                            text = if (missingDefaults.size == 1) {
                                "Bring back 1 default drawer"
                            } else {
                                "Bring back ${missingDefaults.size} default drawers"
                            },
                            onClick = { vm.restoreDefaultDrawers() },
                            variant = ButtonVariant.Ghost,
                            size = ButtonSize.Md,
                            leadingEmoji = "🩹",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "It returns with its starting budget. Entries stay where they are.",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            item(key = "label") {
                Text(
                    text = "The drawers",
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.foreground,
                )
            }
            items(state.categories, key = { it.id }) { category ->
                val jar = state.jars.firstOrNull { it.category.id == category.id }
                val spent = state.spends.firstOrNull { it.category.id == category.id }?.spentMinor ?: 0L
                SwipeToDeleteDrawer(onDelete = { deleting = category }) {
                    BudgetRow(
                        category = category,
                        spentMinor = spent,
                        fraction = jar?.fraction ?: 0f,
                        currency = state.currency,
                        onClick = { editing = category },
                    )
                }
            }
            item(key = "add") {
                HerbButton(
                    text = "Add another drawer",
                    onClick = { adding = true },
                    variant = ButtonVariant.Outline,
                    size = ButtonSize.Md,
                    leadingEmoji = "＋",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    val edit = editing
    if (edit != null) {
        BudgetEditorDialog(
            category = edit,
            currency = state.currency,
            onDismiss = { editing = null },
            onSave = { minor ->
                vm.setBudget(edit.id, minor)
                editing = null
            },
            onDelete = {
                editing = null
                deleting = edit
            },
        )
    }

    if (adding) {
        AddDrawerDialog(
            currency = state.currency,
            onDismiss = { adding = false },
            onAdd = { name, emoji, minor, palette ->
                vm.addCategory(name, emoji, minor, palette)
                adding = false
            },
        )
    }

    val deleteTarget = deleting
    if (deleteTarget != null) {
        HerbDialog(
            title = "Remove this drawer?",
            onDismiss = { deleting = null },
            confirmText = "Remove",
            confirmVariant = ButtonVariant.Destructive,
            onConfirm = {
                vm.deleteCategory(deleteTarget.id)
                deleting = null
            },
        ) {
            val newHome = newHomeFor(state.categories, deleteTarget.id)
            Text(
                text = "${deleteTarget.emoji} ${deleteTarget.name}",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.foreground,
            )
            Text(
                text = if (newHome == null) {
                    "This is the only drawer, so it stays. Add another one first."
                } else {
                    "Anything inside will move to ${newHome.emoji} ${newHome.name}. Nothing is lost."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
            if (DEFAULT_DRAWERS.any { it.id == deleteTarget.id }) {
                Text(
                    text = "A default drawer can come back on this page.",
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
        }
    }
}

@Composable
private fun BudgetSummary(state: BudgetUiState) {
    val colors = herb
    val stats = state.month
    val fraction = if (stats.budgetMinor > 0) {
        (stats.spentMinor.toFloat() / stats.budgetMinor).coerceIn(0f, 1f)
    } else 0f
    HerbCard(contentPadding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = Dates.monthYear(Dates.todayEpochDay()),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedForeground,
                )
                Text(
                    text = Money.format(stats.spentMinor, state.currency),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.foreground,
                )
                Text(
                    text = if (stats.budgetMinor > 0) {
                        "of ${Money.format(stats.budgetMinor, state.currency)} across " +
                            if (state.categories.size == 1) {
                                "1 drawer"
                            } else {
                                "${state.categories.size} drawers"
                            }
                    } else {
                        "No budgets yet. Set one for any drawer."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            MedicineJar(
                fraction = fraction,
                color = if (fraction >= 0.95f) colors.accent else colors.primary,
                modifier = Modifier
                    .padding(start = 10.dp)
                    .size(width = 54.dp, height = 72.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Progress(fraction = fraction)
        Spacer(Modifier.height(10.dp))
        StatPillRow(
            listOf(
                "🍶" to "${Money.formatShort(stats.remainingMinor.coerceAtLeast(0), state.currency)} left",
                "🗓" to if (stats.daysLeft == 1) "1 day" else "${stats.daysLeft} days",
            ),
        )
    }
}

/**
 * Swipe a drawer either way to ask about removing it. The row springs back while
 * the question is open.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteDrawer(
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = herb
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) onDelete()
            false
        },
        positionalThreshold = { distance -> distance * 0.35f },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val fromStart = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.destructive)
                    .clearAndSetSemantics { },
                contentAlignment = if (fromStart) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("🗑", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Remove",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.destructiveForeground,
                    )
                }
            }
        },
    ) {
        content()
    }
}

@Composable
private fun BudgetRow(
    category: Category,
    spentMinor: Long,
    fraction: Float,
    currency: Currency,
    onClick: () -> Unit,
) {
    val colors = herb
    val tint = paletteColor(category.paletteIndex)
    val hasBudget = category.budgetMinor > 0L
    HerbCard(onClick = onClick, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tint.copy(alpha = if (colors.isDark) 0.24f else 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(category.emoji, style = MaterialTheme.typography.titleMedium)
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (category.isCustom) {
                        Text(
                            text = " · custom",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
                Text(
                    text = if (hasBudget) {
                        "${Money.formatShort(spentMinor, currency)} of ${Money.formatShort(category.budgetMinor, currency)}"
                    } else {
                        "No budget yet · tap to set one"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(5.dp))
                Progress(
                    fraction = if (hasBudget) fraction else 0f,
                    height = 6.dp,
                    color = if (fraction >= 0.92f) colors.accent else tint,
                    animate = false,
                )
            }
            Text(
                text = if (hasBudget) {
                    if (category.budgetMinor - spentMinor >= 0) {
                        Money.formatShort(category.budgetMinor - spentMinor, currency)
                    } else {
                        "over"
                    }
                } else {
                    "Set"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (hasBudget && spentMinor > category.budgetMinor) colors.accent else colors.mutedForeground,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun BudgetEditorDialog(
    category: Category,
    currency: Currency,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = herb
    var text by remember(category.id, category.budgetMinor) {
        mutableStateOf(Money.centsToInput(category.budgetMinor))
    }
    var slider by remember(category.id, category.budgetMinor) {
        mutableFloatStateOf(category.budgetMinor.toFloat())
    }
    // An unparsable or empty field means zero, so clearing it can actually clear a budget.
    val preview = Money.parseToMinor(text) ?: 0L

    HerbDialog(
        title = "${category.emoji} ${category.name}",
        onDismiss = onDismiss,
        confirmText = "Set jar",
        onConfirm = { onSave(preview.coerceAtLeast(0L)) },
    ) {
        Label("Monthly budget")
        Input(
            value = text,
            onValueChange = { value ->
                text = Money.sanitizeAmount(value)
                Money.parseToMinor(text)?.let { slider = it.toFloat() }
            },
            placeholder = "0",
            keyboardType = KeyboardType.Decimal,
            leading = {
                Text(
                    text = currency.symbol,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.mutedForeground,
                )
            },
        )
        Text(
            text = Money.format(preview.coerceAtLeast(0L), currency) + " per month",
            style = MaterialTheme.typography.labelMedium,
            color = colors.primary,
        )
        HerbSlider(
            value = slider,
            onValueChange = { value ->
                slider = value
                text = Money.centsToInput(value.toLong().coerceAtLeast(0L))
            },
            valueRange = 0f..10_000_000f,
        )
        Text(
            text = "Remove this drawer",
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDelete)
                .padding(vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = colors.destructive,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun AddDrawerDialog(
    currency: Currency,
    onDismiss: () -> Unit,
    onAdd: (String, String, Long, Int) -> Unit,
) {
    val colors = herb
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(emojiChoices.first()) }
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    HerbDialog(
        title = "A new drawer",
        onDismiss = onDismiss,
        confirmText = "Add",
        onConfirm = {
            if (name.isBlank()) {
                error = true
            } else {
                onAdd(
                    name,
                    emoji,
                    Money.parseToMinor(text) ?: 0L,
                    emojiChoices.indexOf(emoji).coerceAtLeast(0),
                )
            }
        },
    ) {
        Label("Name")
        Input(
            value = name,
            onValueChange = { name = it.take(24); error = false },
            placeholder = "Bubble tea",
        )
        if (error) {
            Text(
                text = "Name the drawer first.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.destructive,
            )
        }
        Label("Sticker")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            emojiChoices.chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { choice ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (choice == emoji) colors.primary.copy(alpha = 0.18f)
                                    else colors.input,
                                )
                                .border(
                                    if (choice == emoji) 1.5.dp else 1.dp,
                                    if (choice == emoji) colors.primary else colors.border,
                                    RoundedCornerShape(11.dp),
                                )
                                .clickable { emoji = choice },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(choice, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (row.size < 6) {
                        repeat(6 - row.size) { Spacer(Modifier.size(38.dp)) }
                    }
                }
            }
        }
        Label("Monthly budget (optional)")
        Input(
            value = text,
            onValueChange = { text = Money.sanitizeAmount(it) },
            placeholder = "0",
            keyboardType = KeyboardType.Decimal,
            leading = {
                Text(
                    text = currency.symbol,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.mutedForeground,
                )
            },
        )
    }
}
