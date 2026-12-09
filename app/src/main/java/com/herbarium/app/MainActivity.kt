package com.herbarium.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.herbarium.app.ui.HerbariumRoot
import com.herbarium.app.util.FrameRate

const val EXTRA_OPEN = "com.herbarium.app.OPEN"

class MainActivity : FragmentActivity() {

    private var startRoute by mutableStateOf("home")
    private var sharedText by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FrameRate.applyMaxDisplayMode(this)
        readIntent(intent)

        val container = (application as HerbariumApp).container
        // Do not hold the splash for data: the first frame is a themed skeleton and Room warms
        // in the background. This keeps the launch well inside the cold-start budget.
        setContent {
            HerbariumRoot(
                container = container,
                startDestination = startRoute,
                sharedText = sharedText,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.getStringExtra(EXTRA_OPEN)) {
            "inbox" -> {
                startRoute = "inbox"
                return
            }
            "recurring" -> {
                startRoute = "recurring"
                return
            }
        }
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim().take(300)
            if (text.isNotBlank()) {
                sharedText = text
                startRoute = "scribble"
                return
            }
        }
        val shortcut = intent.getStringExtra(Intent.EXTRA_SHORTCUT_ID)
        startRoute = when (intent.action) {
            "com.herbarium.app.NEW_EXPENSE" -> "add"
            "com.herbarium.app.SCRIBBLE" -> "scribble"
            "com.herbarium.app.REWARDS" -> "rewards"
            "com.herbarium.app.ACCOUNTS" -> "accounts"
            else -> when (shortcut) {
                "new_expense" -> "add"
                "scribble" -> "scribble"
                "rewards" -> "rewards"
                "accounts" -> "accounts"
                else -> "home"
            }
        }
    }
}
