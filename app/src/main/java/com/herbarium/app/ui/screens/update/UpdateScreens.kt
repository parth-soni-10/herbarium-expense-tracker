package com.herbarium.app.ui.screens.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.herbarium.app.BuildConfig
import com.herbarium.app.data.update.PendingUpdate
import com.herbarium.app.data.update.UpdateFormat
import com.herbarium.app.data.update.UpdatePolicy
import com.herbarium.app.data.update.UpdateState
import com.herbarium.app.di.AppContainer
import com.herbarium.app.domain.MascotMood
import com.herbarium.app.ui.art.MascotMaomao
import com.herbarium.app.ui.components.Badge
import com.herbarium.app.ui.components.BadgeVariant
import com.herbarium.app.ui.components.ButtonSize
import com.herbarium.app.ui.components.ButtonVariant
import com.herbarium.app.ui.components.HerbButton
import com.herbarium.app.ui.components.HerbCard
import com.herbarium.app.ui.components.Progress
import com.herbarium.app.ui.theme.herb
import kotlin.math.roundToInt

/** The full-screen gate shown after a week without installing a known update. */
@Composable
fun UpdateRequiredScreen(container: AppContainer, state: UpdateState) {
    val context = LocalContext.current
    val repository = container.updateRepository
    UpdateGateContent(
        state = state,
        onUpdate = {
            if (!repository.startUpdate()) openInstallSettings(context, repository)
        },
        onCheck = repository::checkNow,
        onOpenPage = { state.pending?.release?.pageUrl?.let { openPage(context, it) } },
    )
}

/** The "App update" card in Settings. */
@Composable
fun UpdatePanel(container: AppContainer, state: UpdateState) {
    val context = LocalContext.current
    val repository = container.updateRepository
    UpdatePanelContent(
        state = state,
        onUpdate = {
            if (!repository.startUpdate()) openInstallSettings(context, repository)
        },
        onCheck = repository::checkNow,
        onOpenPage = { state.pending?.release?.pageUrl?.let { openPage(context, it) } },
    )
}

@Composable
internal fun UpdateGateContent(
    state: UpdateState,
    onUpdate: () -> Unit,
    onCheck: () -> Unit,
    onOpenPage: () -> Unit,
) {
    val colors = herb
    val pending = state.pending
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "HERBARIUM",
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedForeground,
            )
            MascotMaomao(mood = MascotMood.WORRIED, size = 132.dp)
            Text(
                text = "The week is up",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.foreground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Herbarium needs the newest stable build before it opens again. Your ledger is safe on this device.",
                modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
                textAlign = TextAlign.Center,
            )
            HerbCard(contentPadding = 18.dp) {
                if (pending == null) {
                    Text(
                        text = "Looking for the newest build…",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.foreground,
                    )
                    Text(
                        text = state.checkError ?: state.notice ?: "Connect to the internet, then check again.",
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedForeground,
                    )
                    Spacer(Modifier.height(12.dp))
                    HerbButton(
                        text = if (state.checking) "Checking…" else "Check again",
                        onClick = onCheck,
                        enabled = !state.busy && !state.checking,
                        size = ButtonSize.Lg,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Latest stable build",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.foreground,
                            )
                            Text(
                                text = "Published ${UpdateFormat.date(pending.release.publishedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                        Badge(
                            text = "v${BuildConfig.VERSION_NAME}",
                            variant = BadgeVariant.Outline,
                        )
                    }
                    if (pending.release.notes.isNotBlank()) {
                        Text(
                            text = pending.release.notes,
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.foreground,
                        )
                    }
                    Text(
                        text = "Updates have been waiting for a week. Install this build to continue.",
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                    )
                    UpdateProgressBlock(state)
                    val notice = state.notice ?: state.checkError
                    if (notice != null) {
                        Text(
                            text = notice,
                            modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accent,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    HerbButton(
                        text = updateButtonText(state),
                        onClick = onUpdate,
                        enabled = !state.busy && !state.checking,
                        size = ButtonSize.Lg,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    HerbButton(
                        text = if (state.checking) "Checking…" else "Check again",
                        onClick = onCheck,
                        enabled = !state.busy && !state.checking,
                        variant = ButtonVariant.Ghost,
                        size = ButtonSize.Sm,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (pending.release.pageUrl.isNotBlank()) {
                        HerbButton(
                            text = "Open release page",
                            onClick = onOpenPage,
                            variant = ButtonVariant.Ghost,
                            size = ButtonSize.Sm,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun UpdatePanelContent(
    state: UpdateState,
    onUpdate: () -> Unit,
    onCheck: () -> Unit,
    onOpenPage: () -> Unit,
) {
    val colors = herb
    if (BuildConfig.PREVIEW) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Current build",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
            )
            Badge(text = "v${BuildConfig.VERSION_NAME}", variant = BadgeVariant.Outline)
        }
        Text(
            text = UpdatePolicy.PREVIEW_NOTICE,
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
        )
        return
    }
    val pending = state.pending
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Current build",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = colors.foreground,
        )
        Badge(text = "v${BuildConfig.VERSION_NAME}", variant = BadgeVariant.Outline)
    }
    Text(
        text = statusText(state, pending),
        modifier = Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = colors.mutedForeground,
    )
    if (pending != null) {
        Text(
            text = "New stable build published ${UpdateFormat.date(pending.release.publishedAt)}",
            modifier = Modifier.padding(top = 2.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.foreground,
        )
        if (pending.release.notes.isNotBlank()) {
            Text(
                text = pending.release.notes,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
            )
        }
        Text(
            text = deadlineText(state, pending),
            modifier = Modifier.padding(top = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (state.blocked) colors.accent else colors.mutedForeground,
        )
        UpdateProgressBlock(state)
        val notice = state.notice ?: state.checkError
        if (notice != null) {
            Text(
                text = notice,
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.accent,
            )
        }
        Spacer(Modifier.height(10.dp))
        HerbButton(
            text = updateButtonText(state),
            onClick = onUpdate,
            enabled = !state.busy && !state.checking,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        HerbButton(
            text = if (state.checking) "Checking…" else "Check again",
            onClick = onCheck,
            enabled = !state.busy && !state.checking,
            variant = ButtonVariant.Ghost,
            size = ButtonSize.Sm,
            modifier = Modifier.fillMaxWidth(),
        )
        if (pending.release.pageUrl.isNotBlank()) {
            HerbButton(
                text = "Open release page",
                onClick = onOpenPage,
                variant = ButtonVariant.Ghost,
                size = ButtonSize.Sm,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Spacer(Modifier.height(10.dp))
        HerbButton(
            text = when {
                !state.ready -> "Checking…"
                state.checking -> "Checking…"
                else -> "Check for updates"
            },
            onClick = onCheck,
            enabled = state.ready && !state.checking,
            variant = ButtonVariant.Outline,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (state.lastCheckedAt > 0L) {
        Text(
            text = "Last checked ${UpdateFormat.date(state.lastCheckedAt, "d MMM, h:mm a")}",
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
        )
    }
    Text(
        text = "Herbarium only contacts GitHub to check for a new build and to download it.",
        modifier = Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.labelSmall,
        color = colors.mutedForeground,
    )
}

@Composable
private fun UpdateProgressBlock(state: UpdateState) {
    val colors = herb
    if (state.downloading) {
        Spacer(Modifier.height(10.dp))
        Progress(fraction = state.progress)
        Text(
            text = "Downloading ${(state.progress * 100).roundToInt()}%…",
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
        )
    } else if (state.installing) {
        Text(
            text = "Opening Android's installer…",
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
        )
    }
}

private fun updateButtonText(state: UpdateState): String = when {
    state.downloading -> "Downloading…"
    state.installing -> "Opening installer…"
    else -> "Update now"
}

private fun statusText(state: UpdateState, pending: PendingUpdate?): String = when {
    !state.ready -> "Reading the last check…"
    state.checking -> "Checking GitHub for a new build…"
    pending != null -> "A new stable build is ready."
    state.checkError != null -> state.checkError
    else -> "You are on the newest stable build."
}

private fun deadlineText(state: UpdateState, pending: PendingUpdate): String {
    if (state.blocked) return "Herbarium needs this update now."
    val days = UpdatePolicy.daysLeft(pending.firstSeenAt, System.currentTimeMillis())
    return when (days) {
        0, 1 -> "Less than a day left to update."
        else -> "$days days left to update."
    }
}

private fun openInstallSettings(context: Context, repository: com.herbarium.app.data.update.UpdateRepository) {
    runCatching { context.startActivity(repository.installPermissionIntent()) }
}

private fun openPage(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
