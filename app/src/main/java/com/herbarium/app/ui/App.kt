package com.herbarium.app.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.herbarium.app.BuildConfig
import com.herbarium.app.OpenRequest
import com.herbarium.app.data.prefs.ThemeMode
import com.herbarium.app.data.prefs.UserSettings
import com.herbarium.app.di.AppContainer
import com.herbarium.app.ui.art.CelebrationOverlay
import com.herbarium.app.ui.components.LocalToaster
import com.herbarium.app.ui.components.ToastHost
import com.herbarium.app.ui.components.ToasterState
import com.herbarium.app.ui.debug.FrameStatsOverlay
import com.herbarium.app.ui.nav.MainNav
import com.herbarium.app.ui.screens.lock.LockScreen
import com.herbarium.app.ui.screens.update.UpdateRequiredScreen
import com.herbarium.app.ui.theme.HerbariumTheme
import com.herbarium.app.ui.theme.herb

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HerbariumRoot(
    container: AppContainer,
    openRequest: OpenRequest? = null,
    sharedText: String = "",
) {
    val context = LocalView.current.context
    val settings by container.settingsRepository.settings
        .collectAsStateWithLifecycle(initialValue = UserSettings())
    val unlocked by container.sessionUnlocked.collectAsStateWithLifecycle()
    val celebration by container.celebration.collectAsStateWithLifecycle()
    val update by container.updateRepository.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) container.updateRepository.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    HerbariumTheme(darkTheme = dark) {
        val toaster = remember { ToasterState() }
        var activeCelebration by remember { mutableIntStateOf(0) }
        LaunchedEffect(celebration) {
            if (celebration > activeCelebration) activeCelebration = celebration
        }
        SideEffect {
            val activity = context as? Activity ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }

        CompositionLocalProvider(LocalToaster provides toaster) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(herb.background)
                    .semantics { testTagsAsResourceId = true },
            ) {
                when {
                    !update.ready -> Box(Modifier.fillMaxSize())
                    update.blocked -> UpdateRequiredScreen(container = container, state = update)
                    settings.pinEnabled && !unlocked ->
                        LockScreen(container = container, settings = settings, onUnlocked = {})
                    else -> MainNav(container, openRequest = openRequest, sharedText = sharedText)
                }
                if (!update.blocked) {
                    UndoHost(
                        container = container,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 84.dp),
                    )
                    ToastHost(
                        state = toaster,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            // Sit above the undo row, so a toast never covers its button.
                            .padding(bottom = 150.dp)
                            .padding(horizontal = 18.dp),
                    )
                    CelebrationOverlay(
                        trigger = activeCelebration,
                        onFinished = { activeCelebration = 0 },
                    )
                }
                if (BuildConfig.DEBUG) {
                    FrameStatsOverlay(modifier = Modifier.align(Alignment.TopStart))
                }
            }
        }
    }
}
