package com.tvos27.launcher

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tvos27.launcher.state.LauncherController
import com.tvos27.launcher.ui.TvOsHomeScreen

class MainActivity : ComponentActivity() {

    private lateinit var controller: LauncherController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val insetsController = WindowInsetsControllerCompat(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        controller = LauncherController(this)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Consume Back on root home desktop like a true System Launcher
                    controller.handleBackPressed()
                }
            }
        )

        setContent {
            TvOsHomeScreen(controller = controller)
        }
    }

    override fun onResume() {
        super.onResume()
        controller.refreshSystemStatus()
        controller.onUserInteraction()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing system Home returns cleanly to root desktop
        controller.closeOverlay()
        controller.setJiggleMode(false)
        controller.onUserInteraction()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (::controller.isInitialized && event.action == KeyEvent.ACTION_DOWN) {
            controller.onUserInteraction()
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        if (::controller.isInitialized) {
            controller.dispose()
        }
        super.onDestroy()
    }
}
