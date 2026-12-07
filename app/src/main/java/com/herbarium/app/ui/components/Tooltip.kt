package com.herbarium.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.herbarium.app.ui.theme.herb
import kotlinx.coroutines.delay

@Composable
fun Tooltip(text: String, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    var anchorHeight by remember { mutableIntStateOf(0) }
    Box(
        modifier = Modifier
            .onSizeChanged { anchorHeight = it.height }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { visible = true })
            },
    ) {
        content()
        if (visible) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -anchorHeight - 10),
                onDismissRequest = { visible = false },
                properties = PopupProperties(focusable = false),
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    color = herb.background,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(herb.foreground)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
                LaunchedEffect(Unit) {
                    delay(1900)
                    visible = false
                }
            }
        }
    }
}
