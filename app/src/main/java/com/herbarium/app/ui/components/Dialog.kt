package com.herbarium.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.herbarium.app.ui.theme.herb

/**
 * shadcn "Dialog": dimmed scrim, centred card, footer actions.
 * Deliberately no scale animation inside content so dialogs stay cheap to recompose.
 */
@Composable
fun HerbDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String = "Save",
    onConfirm: (() -> Unit)? = null,
    dismissText: String = "Cancel",
    confirmVariant: ButtonVariant = ButtonVariant.Default,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(herb.card)
                .padding(20.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = herb.foreground,
            )
            // A tall dialog (or a large font, or landscape) must still reach its buttons.
            val maxContent = LocalConfiguration.current.screenHeightDp.dp * 0.6f
            Column(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .heightIn(max = maxContent)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HerbButton(dismissText, onDismiss, variant = ButtonVariant.Ghost, size = ButtonSize.Sm)
                if (onConfirm != null) {
                    HerbButton(
                        text = confirmText,
                        onClick = onConfirm,
                        variant = confirmVariant,
                        size = ButtonSize.Sm,
                    )
                }
            }
        }
    }
}
