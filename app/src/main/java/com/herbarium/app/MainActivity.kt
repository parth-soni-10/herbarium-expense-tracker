package com.herbarium.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.herbarium.app.ui.HerbariumRoot
import com.herbarium.app.util.FrameRate

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FrameRate.applyMaxDisplayMode(this)

        val container = (application as HerbariumApp).container
        // Do not hold the splash for data: the first frame is a themed skeleton and Room warms
        // in the background. This keeps the launch well inside the cold-start budget.
        setContent { HerbariumRoot(container) }
    }
}
