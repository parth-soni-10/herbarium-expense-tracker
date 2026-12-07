package com.herbarium.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.herb

@Composable
fun Label(text: String, modifier: Modifier = Modifier, required: Boolean = false) {
    Text(
        text = if (required) "$text *" else text,
        modifier = modifier,
        style = MaterialTheme.typography.labelLarge,
        color = herb.foreground,
    )
}

@Composable
fun Input(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val interaction = remember { MutableInteractionSource() }
    TextFieldChrome(
        interaction = interaction,
        modifier = modifier,
        enabled = enabled,
        height = if (singleLine) 46.dp else null,
        leading = leading,
        trailing = trailing,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            interactionSource = interaction,
            visualTransformation = visualTransformation,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = herb.foreground),
            cursorBrush = SolidColor(herb.primary),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = herb.mutedForeground,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
fun Textarea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    minHeight: Dp = 90.dp,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    TextFieldChrome(
        interaction = interaction,
        modifier = modifier,
        enabled = enabled,
        height = minHeight,
        alignTop = true,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            minLines = 3,
            interactionSource = interaction,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = herb.foreground),
            cursorBrush = SolidColor(herb.primary),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = herb.mutedForeground,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

/** Rounded 12dp field, 1dp border, 2dp focus ring. */
@Composable
private fun TextFieldChrome(
    interaction: MutableInteractionSource,
    modifier: Modifier,
    enabled: Boolean,
    height: Dp?,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    alignTop: Boolean = false,
    content: @Composable () -> Unit,
) {
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (height != null) Modifier.height(height) else Modifier)
            .clip(shape)
            .background(if (enabled) herb.input else herb.muted)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = when {
                    !enabled -> herb.border.copy(alpha = 0.6f)
                    focused -> herb.ring
                    else -> herb.border
                },
                shape = shape,
            )
            .padding(horizontal = 14.dp, vertical = if (alignTop) 12.dp else 0.dp),
        verticalAlignment = if (alignTop) Alignment.Top else Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Box(Modifier.padding(end = 8.dp)) { leading() }
        }
        Column(Modifier.weight(1f)) { content() }
        if (trailing != null) {
            Box(Modifier.padding(start = 8.dp)) { trailing() }
        }
    }
}
