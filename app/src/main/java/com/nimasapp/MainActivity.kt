package com.nimasapp

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nimasapp.ui.NimasApp
import com.nimasapp.ui.navigation.KioskManager

class MainActivity : ComponentActivity() {

    private lateinit var insetsController: WindowInsetsControllerCompat

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        insetsController = WindowInsetsControllerCompat(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Intercept back press when kiosk is active — do nothing
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!KioskManager.isEnabled(this@MainActivity)) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
                // In kiosk mode: swallow back press
            }
        })

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            NimasApp(windowSizeClass = windowSizeClass)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && KioskManager.isEnabled(this)) {
            applyImmersiveMode()
        }
    }

    override fun onResume() {
        super.onResume()
        if (KioskManager.isEnabled(this)) {
            applyImmersiveMode()
        }
    }

    private fun applyImmersiveMode() {
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
    }

    internal fun exitImmersiveMode() {
        insetsController.show(WindowInsetsCompat.Type.systemBars())
    }
}
