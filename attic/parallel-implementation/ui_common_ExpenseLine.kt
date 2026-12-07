package com.herbarium.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.herbarium.app.domain.ExpenseUi
import com.herbarium.app.ui.theme.herb
import com.herbarium.app.util.Currency
import com.herbarium.app.util.Dates
import com.herbarium.app.util.Money

@Composable
fun ExpenseLine(
    expense: ExpenseUi,
    currency: Currency,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val palette = herb.stickerPalette
    val tint = palette[expense.paletteIndex.mod(palette.size)]
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(expense.emoji, style = MaterialTheme.typography.bodyLarge)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = expense.note.ifBlank { expense.categoryName },
                style = MaterialTheme.typography.bodyLarge,
                color = herb.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(expense.categoryName)
                    append(" · ")
                    append(Dates.friendlyDay(expense.epochDay))
                    if (showDate) append(" · ")
                    if (showDate) append(Dates.formatTime(expense.createdAt))
                },
                style = MaterialTheme.typography.bodySmall,
                color = herb.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = Money.format(expense.amountMinor, currency),
            style = MaterialTheme.typography.titleSmall,
            color = herb.foreground,
        )
    }
}
