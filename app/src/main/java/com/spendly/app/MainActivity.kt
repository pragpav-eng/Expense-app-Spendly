package com.spendly.app

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendly.app.security.AppLock
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.nav.AppShell
import com.spendly.app.ui.screens.settings.LockScreen
import com.spendly.app.ui.screens.settings.OnboardingScreen
import com.spendly.app.ui.theme.SpendlyTheme
import com.spendly.app.util.Money

/** FragmentActivity (a ComponentActivity) is required by BiometricPrompt. */
class MainActivity : FragmentActivity() {

    /** Re-lock after the app has been in the background this long. */
    private val relockAfterMs = 30_000L
    private var backgroundedAt = 0L
    private var locked by mutableStateOf(true)
    private var lockError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SpendlyApp).container
        val repo = container.repo
        splash.setKeepOnScreenCondition { !repo.data.value.loaded || !repo.settings.value.loaded }

        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { backgroundedAt = SystemClock.elapsedRealtime() }
            override fun onStart(owner: LifecycleOwner) {
                if (backgroundedAt > 0 && SystemClock.elapsedRealtime() - backgroundedAt > relockAfterMs) locked = true
            }
        })

        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle()

            // SECURITY: FLAG_SECURE hides content from screenshots, screen recording and the recents thumbnail.
            LaunchedEffect(settings.secureScreen) {
                if (settings.secureScreen) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            val needsLock = settings.appLock && locked
            LaunchedEffect(needsLock) { if (needsLock) unlock() }
            LaunchedEffect(settings.loaded, settings.appLock) { if (settings.loaded && !settings.appLock) locked = false }

            val money = remember(settings.currency, settings.hideAmounts) { Money(settings.currency, settings.hideAmounts) }
            SpendlyTheme(settings.theme) {
                CompositionLocalProvider(LocalRepo provides repo, LocalMoney provides money) {
                    // Surface (not a plain Box) so LocalContentColor = onBackground: all text defaults to
                    // white in dark mode / near-black in light mode instead of the framework's black.
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                        when {
                            !settings.loaded -> Unit
                            needsLock -> LockScreen(lockError) { unlock() }
                            !settings.onboarded -> OnboardingScreen()
                            else -> AppShell()
                        }
                    }
                }
            }
        }
    }

    private fun unlock() {
        if (!AppLock.canAuthenticate(this)) { locked = false; return } // device lock removed → don't brick the app
        AppLock.authenticate(this) { ok, err ->
            if (ok) { locked = false; lockError = null } else lockError = err
        }
    }
}
