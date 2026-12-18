package com.herbarium.app.ui.screens.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.herbarium.app.data.prefs.UserSettings
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.ui.art.MascotMaomao
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.Chevron
import com.herbarium.app.ui.components.ChevronDirection
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbDialog
import com.herbarium.app.ui.security.BiometricUnlock
import com.herbarium.app.ui.theme.herb
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LockScreen(
    container: AppContainer,
    settings: UserSettings,
    onUnlocked: () -> Unit,
) {
    val colors = herb
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var errorTick by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lockedOut = lockoutUntil > now
    val remainingSeconds = if (lockedOut) ((lockoutUntil - now + 999L) / 1000L) else 0L
    var fingerprintBusy by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    var resetError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val biometricReady = remember(settings.biometricEnabled) {
        settings.biometricEnabled && BiometricUnlock.isAvailable(context)
    }
    val shake = remember { Animatable(0f) }

    LaunchedEffect(errorTick) {
        if (errorTick == 0) return@LaunchedEffect
        shake.animateTo(1f, tween(55))
        shake.animateTo(-1f, tween(55))
        shake.animateTo(0.7f, tween(55))
        shake.animateTo(-0.4f, tween(55))
        shake.animateTo(0f, tween(55))
    }

    LaunchedEffect(lockoutUntil) {
        if (lockoutUntil <= 0L) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            if (now >= lockoutUntil) break
            delay(250L)
        }
    }

    fun submit() {
        if (checking || pin.length < 4 || lockedOut) return
        checking = true
        scope.launch {
            val ok = withContext(Dispatchers.Default) {
                container.settingsRepository.verifyPin(pin, settings)
            }
            checking = false
            if (ok) {
                failedAttempts = 0
                lockoutUntil = 0L
                container.sessionUnlocked.value = true
                onUnlocked()
            } else {
                pin = ""
                errorTick += 1
                failedAttempts += 1
                val wait = pinLockoutMillis(failedAttempts)
                if (wait > 0L) {
                    lockoutUntil = System.currentTimeMillis() + wait
                    now = System.currentTimeMillis()
                }
            }
        }
    }

    fun unlockWithFingerprint() {
        if (fingerprintBusy) return
        fingerprintBusy = true
        val shown = BiometricUnlock.prompt(
            context = context,
            onSuccess = {
                fingerprintBusy = false
                container.sessionUnlocked.value = true
                onUnlocked()
            },
            onDismissed = { fingerprintBusy = false },
        )
        if (!shown) fingerprintBusy = false
    }

    fun resetAndOpen() {
        if (resetting) return
        resetting = true
        resetError = null
        scope.launch {
            val done = runCatching {
                withContext(Dispatchers.IO + NonCancellable) {
                    // Drop the lock first: a wipe that stops halfway must not keep the user out.
                    container.settingsRepository.clearPin()
                    container.settingsRepository.setBiometricEnabled(false)
                    container.wipeRecords()
                    container.settingsRepository.setSeeded(false)
                }
            }.isSuccess
            resetting = false
            if (done) {
                container.sessionUnlocked.value = true
                onUnlocked()
            } else {
                resetError = "The reset did not finish. Clear Herbarium's data in Android Settings."
            }
        }
    }

    // Offer the sensor as soon as the lock screen appears, then leave the PIN as the fallback.
    LaunchedEffect(biometricReady) {
        if (!biometricReady) return@LaunchedEffect
        delay(350)
        unlockWithFingerprint()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.background,
                        if (colors.isDark) Color(0xFF241C28) else Color(0xFFFDF0E4),
                        colors.background,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = "HERBARIUM",
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedForeground,
            )
            Spacer(Modifier.height(10.dp))
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(170.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.glow.copy(alpha = 0.55f), Color.Transparent),
                            center = center,
                            radius = size.minDimension / 2f,
                        ),
                        radius = size.minDimension / 2f,
                        center = center,
                    )
                }
                MascotMaomao(
                    mood = if (errorTick > 0) MascotMood.WORRIED else MascotMood.SLEEPY,
                    size = 140.dp,
                )
            }
            Text(
                text = "The apothecary is resting",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
            Text(
                text = when {
                    lockedOut -> "Too many tries. Try again in ${remainingSeconds}s."
                    errorTick > 0 -> "That is not quite it. Tea first, then try again."
                    else -> "Enter your PIN to open the drawers."
                },
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = if (lockedOut || errorTick > 0) colors.accent else colors.mutedForeground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.graphicsLayer { translationX = shake.value * 12.dp.toPx() },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val slots = maxOf(4, pin.length)
                for (index in 0 until slots) {
                    val filled = index < pin.length
                    Box(
                        Modifier
                            .width(if (filled) 14.dp else 10.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(if (filled) colors.primary else colors.muted)
                            .border(1.dp, if (filled) colors.primary else colors.border, CircleShape),
                    )
                }
            }
            Spacer(Modifier.height(26.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Bottom,
            ) {
                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "⌫"),
                )
                keys.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { key ->
                            if (key.isEmpty()) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                LockKey(
                                    key = key,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (lockedOut) return@LockKey
                                        when (key) {
                                            "⌫" -> pin = pin.dropLast(1)
                                            else -> if (pin.length < 8) pin += key
                                        }
                                        if (errorTick > 0) errorTick = 0
                                    },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                HerbButton(
                    text = if (checking) "Opening…" else "Unlock the apothecary",
                    onClick = ::submit,
                    enabled = pin.length >= 4 && !checking && !lockedOut,
                    size = ButtonSize.Lg,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (biometricReady) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (fingerprintBusy) "Waiting for your finger…" else "👆  Use fingerprint",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !fingerprintBusy) { unlockWithFingerprint() }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (resetting) "Clearing the app…" else "Forgot your PIN?",
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !resetting) { confirmReset = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "You can reset the app. Its records are erased.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                    textAlign = TextAlign.Center,
                )
                resetError?.let { message ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (confirmReset) {
        HerbDialog(
            title = "Reset the app?",
            onDismiss = { confirmReset = false },
            confirmText = "Reset and open",
            confirmVariant = ButtonVariant.Destructive,
            onConfirm = {
                confirmReset = false
                resetAndOpen()
            },
        ) {
            Text(
                text = "This erases the ledger, budgets, points, accounts, recurring bills and " +
                    "notes, and turns off the PIN. It cannot be undone.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
    }
}

@Composable
private fun LockKey(key: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = herb
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (key == "⌫") {
            Chevron(ChevronDirection.Left, color = colors.foreground, size = 18.dp)
        } else {
            Text(
                text = key,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
            )
        }
    }
}
