package com.fredokaych.eventpass

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.fredokaych.eventpass.data.remote.Supabase
import com.fredokaych.eventpass.di.appContainer
import com.fredokaych.eventpass.ui.navigation.EventPassRoot
import com.fredokaych.eventpass.ui.theme.EventPassTheme

class MainActivity : ComponentActivity() {

    private val container get() = appContainer()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val darkTheme = isSystemInDarkTheme()
            SideEffect {
                // Keep the status-bar icons readable on light and dark backgrounds.
                WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = !darkTheme
            }
            EventPassTheme(darkTheme) { EventPassRoot(container) }
        }

        // A confirmation or reset link can start the app (cold start) ...
        handleDeepLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // ... or arrive while the app is already running (singleTask launch mode).
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent) {
        val repository = container.authRepository ?: return
        val data = intent.data ?: return
        if (data.host == Supabase.PASSWORD_RESET_HOST) {
            container.passwordResetRequested.value = true
        }
        repository.handleDeepLink(
            intent,
            onSession = { Log.i(TAG, "Session updated from the ${data.host} link") },
            onError = { Log.w(TAG, "Could not use the ${data.host} link", it) },
        )
    }

    private companion object {
        const val TAG = "EventPass"
    }
}
