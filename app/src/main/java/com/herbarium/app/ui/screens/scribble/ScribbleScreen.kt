package com.herbarium.app.ui.screens.scribble

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herbarium.app.di.AppContainer
import com.herbarium.app.ui.common.HerbTopBar
import com.herbarium.app.ui.components.Badge
import com.herbarium.app.ui.components.BadgeVariant
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.Select
import com.herbarium.app.ui.components.Textarea
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.ui.vm.ScribbleEvent
import com.herbarium.app.ui.vm.ScribbleViewModel
import com.herbarium.app.ui.vm.scribbleViewModelFactory
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

@Composable
fun ScribbleScreen(
    container: AppContainer,
    initialText: String,
    onDone: () -> Unit,
) {
    val vm: ScribbleViewModel = viewModel(factory = scribbleViewModelFactory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val toaster = LocalToaster.current
    val colors = herb

    // The field owns its text. Routing each keystroke through the parser flow made fast
    // typing drop characters, because BasicTextField reset to a stale value.
    var text by rememberSaveable { mutableStateOf(initialText) }
    LaunchedEffect(Unit) {
        if (text.isNotBlank()) vm.setText(text)
    }
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is ScribbleEvent.Saved -> {
                    toaster.show(event.message, "✒️")
                    onDone()
                }
                is ScribbleEvent.Problem -> toaster.show(event.message, "🍵")
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding(),
    ) {
        HerbTopBar(
            title = "Scribble an entry",
            subtitle = "Like cents.: “lidl groceries 4.47 revolut”",
            onBack = onDone,
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Textarea(
                value = text,
                onValueChange = {
                    text = it
                    vm.setText(it)
                },
                placeholder = "rent 850 aib   ·   coffee 3.20 cash   ·   salary 3200 revolut",
                minHeight = 96.dp,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "What I heard",
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedForeground,
            )
            Spacer(Modifier.height(6.dp))
            HerbCard {
                val error = state.parsed.error
                if (error != null && state.text.isNotBlank()) {
                    Text(
                        error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.destructive,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            Money.format(state.parsed.amountMinor, state.currency),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.foreground,
                        )
                        Spacer(Modifier.weight(1f))
                        Badge(
                            text = if (state.parsed.isIncome) "Income" else "Expense",
                            variant = if (state.parsed.isIncome) BadgeVariant.Success else BadgeVariant.Default,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val category = state.categories.firstOrNull { it.id == state.parsed.categoryId }
                    val account = state.accounts.firstOrNull { it.id == state.parsed.accountId }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge(
                            text = "${category?.emoji ?: "🌿"} ${category?.name ?: "Drawer"}",
                            variant = BadgeVariant.Secondary,
                        )
                        Badge(
                            text = "${account?.emoji ?: "🏦"} ${account?.name ?: "Account"}",
                            variant = BadgeVariant.Outline,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${Dates.friendlyDay(state.parsed.epochDay)} · ${state.parsed.note.ifBlank { "no note" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Drawer", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    Select(
                        items = state.categories,
                        selected = state.categories.firstOrNull { it.id == state.parsed.categoryId },
                        onSelect = { vm.chooseCategory(it.id) },
                        labelOf = { it.name },
                        leadingEmojiOf = { it.emoji },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "You can fine-tune any entry from the ledger afterwards.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
            Spacer(Modifier.height(24.dp))
        }
        Box(Modifier.padding(18.dp)) {
            HerbButton(
                text = "Tuck it in",
                onClick = vm::save,
                enabled = state.canSave && !state.saving,
                size = ButtonSize.Lg,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
