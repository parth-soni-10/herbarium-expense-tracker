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

    private var openRequest by mutableStateOf<OpenRequest?>(null)
    private var openCount = 0L
    private var sharedText by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FrameRate.applyMaxDisplayMode(this)
        // After the process is killed and restored, the nav stack is already back.
        // Reading the old intent again would push the same screen a second time.
        if (savedInstanceState == null) readIntent(intent)

        val container = (application as HerbariumApp).container
        // Do not hold the splash for data: the first frame is a themed skeleton and Room warms
        // in the background. This keeps the launch well inside the cold-start budget.
        setContent {
            HerbariumRoot(
                container = container,
                openRequest = openRequest,
                sharedText = sharedText,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent(intent)
    }

    /**
     * Turns the intent into a screen to open on top of what is showing. Home stays
     * underneath, so Back returns to the previous screen and never gets stuck.
     */
    private fun readIntent(intent: Intent?) {
        if (intent == null) return
        OpenTarget.fromExtra(intent.getStringExtra(EXTRA_OPEN))?.let { target ->
            open(target)
            return
        }
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim().take(300)
            if (text.isNotBlank()) {
                sharedText = text
                open(OpenTarget.SCRIBBLE)
                return
            }
        }
        val shortcut = intent.getStringExtra(Intent.EXTRA_SHORTCUT_ID)
        val target = when (intent.action) {
            "com.herbarium.app.NEW_EXPENSE" -> OpenTarget.ADD
            "com.herbarium.app.SCRIBBLE" -> OpenTarget.SCRIBBLE
            "com.herbarium.app.REWARDS" -> OpenTarget.REWARDS
            "com.herbarium.app.ACCOUNTS" -> OpenTarget.ACCOUNTS
            else -> when (shortcut) {
                "new_expense" -> OpenTarget.ADD
                "scribble" -> OpenTarget.SCRIBBLE
                "rewards" -> OpenTarget.REWARDS
                "accounts" -> OpenTarget.ACCOUNTS
                else -> null
            }
        }
        if (target != null) open(target)
    }

    private fun open(target: OpenTarget) {
        openCount += 1
        openRequest = OpenRequest(target.route, openCount)
    }
}
