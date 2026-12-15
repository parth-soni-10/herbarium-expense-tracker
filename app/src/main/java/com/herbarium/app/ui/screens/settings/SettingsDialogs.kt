package com.herbarium.app.ui.screens.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.herbarium.app.data.prefs.DEFAULT_USER_NAME
import com.herbarium.app.data.prefs.VoiceTone
import com.herbarium.app.data.prefs.capUserName
import com.herbarium.app.domain.CollectibleKind
import com.herbarium.app.domain.RewardCatalog
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.components.Input
import com.herbarium.app.ui.components.Label
import com.herbarium.app.ui.components.Select
import com.herbarium.app.ui.theme.herb

@Composable
internal fun NameDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(current) }
    HerbDialog(
        title = "What should we call you?",
        onDismiss = onDismiss,
        confirmText = "Save",
        onConfirm = { onSave(name) },
    ) {
        Label("Your name")
        Input(value = name, onValueChange = { name = capUserName(it) }, placeholder = DEFAULT_USER_NAME)
        Text(
            "This greets you on the home page. The ledger stays on your device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun MascotDialog(
    settings: com.herbarium.app.data.prefs.UserSettings,
    unlockedOutfits: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, VoiceTone, String) -> Unit,
) {
    var name by remember { mutableStateOf(settings.mascotName) }
    var tone by remember { mutableStateOf(settings.voiceTone) }
    var outfit by remember { mutableStateOf(settings.mascotOutfit) }
    val outfits = buildList {
        add("" to "Everyday robe")
        RewardCatalog.collectibles
            .filter { it.kind == CollectibleKind.OUTFIT && (it.id in unlockedOutfits || it.id == settings.mascotOutfit) }
            .forEach { add(it.id to it.name) }
    }
    HerbDialog(
        title = "Maomao's little mirror",
        onDismiss = onDismiss,
        confirmText = "Save",
        onConfirm = { onSave(name, tone, outfit) },
    ) {
        Label("Name")
        Input(value = name, onValueChange = { name = it.take(24) }, placeholder = "Maomao")
        Label("Voice")
        Select(
            items = VoiceTone.entries,
            selected = tone,
            onSelect = { tone = it },
            labelOf = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
        )
        Label("Outfit")
        Select(
            items = outfits,
            selected = outfits.firstOrNull { it.first == outfit } ?: outfits.first(),
            onSelect = { outfit = it.first },
            labelOf = { it.second },
        )
        if (unlockedOutfits.isEmpty()) {
            Text(
                "Unlock outfits in the reward cabinet as your herb points grow.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun SetPinDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val valid = pin.length >= 4 && pin == repeat
    HerbDialog(
        title = "Set a PIN",
        onDismiss = onDismiss,
        confirmText = "Set PIN",
        onConfirm = {
            if (valid) onConfirm(pin) else error = true
        },
    ) {
        Label("PIN (4-8 digits)")
        Input(
            value = pin,
            onValueChange = { value -> pin = value.filter { it.isDigit() }.take(8); error = false },
            placeholder = "····",
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
        Label("One more time")
        Input(
            value = repeat,
            onValueChange = { value -> repeat = value.filter { it.isDigit() }.take(8); error = false },
            placeholder = "····",
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
        if (error) {
            Text(
                text = if (pin.length < 4) "At least four digits, please." else "The digits do not match yet.",
                style = MaterialTheme.typography.labelSmall,
                color = herb.destructive,
            )
        }
        Text(
            text = "Stored as a salted hash on this device only.",
            style = MaterialTheme.typography.labelSmall,
            color = herb.mutedForeground,
        )
    }
}

@Composable
internal fun ChangePinDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    HerbDialog(
        title = "Change PIN",
        onDismiss = onDismiss,
        confirmText = "Update",
        onConfirm = { if (current.length >= 4 && next.length >= 4) onConfirm(current, next) },
    ) {
        Label("Current PIN")
        Input(
            value = current,
            onValueChange = { current = it.filter { c -> c.isDigit() }.take(8) },
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
        Label("New PIN")
        Input(
            value = next,
            onValueChange = { next = it.filter { c -> c.isDigit() }.take(8) },
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
    }
}

@Composable
internal fun RemovePinDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var current by remember { mutableStateOf("") }
    HerbDialog(
        title = "Open the door?",
        onDismiss = onDismiss,
        confirmText = "Remove PIN",
        confirmVariant = ButtonVariant.Destructive,
        onConfirm = { if (current.length >= 4) onConfirm(current) },
    ) {
        Text(
            text = "Enter the current PIN to remove the lock.",
            style = MaterialTheme.typography.bodySmall,
            color = herb.mutedForeground,
        )
        Input(
            value = current,
            onValueChange = { current = it.filter { c -> c.isDigit() }.take(8) },
            keyboardType = KeyboardType.NumberPassword,
            visualTransformation = PasswordVisualTransformation(),
        )
    }
}

internal fun crashSummary(note: String): String {
    val lines = note.lineSequence().filter { it.isNotBlank() }.toList()
    val whenLine = lines.firstOrNull { it.startsWith("When:") }
        ?.removePrefix("When:")
        ?.trim()
    val errorLine = lines.firstOrNull { line ->
        (line.contains("Exception") || line.contains("Error")) &&
            (line.startsWith("java.") || line.startsWith("android.") || line.startsWith("kotlin."))
    }
    return buildString {
        if (whenLine != null) append("Last crash: $whenLine")
        if (errorLine != null) {
            if (isNotEmpty()) append('\n')
            append(errorLine)
        }
    }.ifBlank { note.take(240) }
}

internal fun hourLabel(hour: Int): String {
    val suffix = if (hour < 12) "AM" else "PM"
    val display = when {
        hour % 12 == 0 -> 12
        else -> hour % 12
    }
    return "$display:00 $suffix"
}
