package com.spendly.app

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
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
        // Belt and braces with the theme attribute: OEM skins (MIUI) may force-darken anyway.
        if (android.os.Build.VERSION.SDK_INT >= 29) window.decorView.isForceDarkAllowed = false
        val container = (application as SpendlyApp).container
        // If the Keystore key can't even be read, don't crash in a loop: offer recovery instead.
        val repo = runCatching { container.repo }.getOrElse {
            setContent { SpendlyTheme(com.spendly.app.data.ThemeMode.SYSTEM) { com.spendly.app.ui.screens.settings.RecoveryScreen { recreate() } } }
            return
        }
        // The system splash is just the background colour; the animated Pana splash takes over immediately.
        splash.setKeepOnScreenCondition { false }
        val uiPrefs = getSharedPreferences("pana_ui", MODE_PRIVATE)
        val firstLaunch = !uiPrefs.getBoolean("splash_seen", false)
        if (savedInstanceState == null) handleShare(intent)

        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { backgroundedAt = SystemClock.elapsedRealtime() }
            override fun onStart(owner: LifecycleOwner) {
                if (backgroundedAt > 0 && SystemClock.elapsedRealtime() - backgroundedAt > relockAfterMs) locked = true
            }
        })

        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle()
            val data by repo.data.collectAsStateWithLifecycle()
            // Not replayed on rotation / process-preserving recreation.
            var splashDone by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(savedInstanceState != null) }
            val storageError by repo.storageError.collectAsStateWithLifecycle()
            if (storageError != null) {
                SpendlyTheme(settings.theme) { com.spendly.app.ui.screens.settings.RecoveryScreen { repo.storageError.value = null; recreate() } }
                return@setContent
            }

            // SECURITY: FLAG_SECURE hides content from screenshots, screen recording and the recents thumbnail.
            LaunchedEffect(settings.secureScreen) {
                if (settings.secureScreen) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            val needsLock = settings.appLock && locked
            // Ask for fingerprint / PIN after the splash, not on top of it.
            LaunchedEffect(needsLock, splashDone) { if (needsLock && splashDone) unlock() }
            LaunchedEffect(settings.loaded, settings.appLock) { if (settings.loaded && !settings.appLock) locked = false }

            // Status/navigation bar icons must follow the APP theme, not the phone's: otherwise
            // Light theme on a dark-mode phone gets white clock/battery icons on a white background.
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val appDark = when (settings.theme) {
                com.spendly.app.data.ThemeMode.SYSTEM -> systemDark
                com.spendly.app.data.ThemeMode.LIGHT -> false
                com.spendly.app.data.ThemeMode.DARK -> true
            }
            val darkBars = appDark || !splashDone // the splash is always dark
            LaunchedEffect(darkBars) {
                val t = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = if (darkBars) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t),
                    navigationBarStyle = if (darkBars) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t),
                )
            }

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
                        // Animated splash on top while the app loads underneath, then a soft fade out.
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !splashDone,
                            enter = androidx.compose.animation.EnterTransition.None,
                            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(350)),
                        ) {
                            com.spendly.app.ui.components.AnimatedSplash(
                                full = firstLaunch,
                                ready = settings.loaded && data.loaded,
                            ) {
                                splashDone = true
                                uiPrefs.edit().putBoolean("splash_seen", true).apply()
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    /** "Share to Pana": hand the text to the app shell, which opens a pre-filled transaction. */
    private fun handleShare(intent: android.content.Intent?) {
        if (intent?.action != android.content.Intent.ACTION_SEND || intent.type?.startsWith("text/") != true) return
        val text = intent.getStringExtra(android.content.Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() } ?: return
        (application as SpendlyApp).container.repo.incomingShare.value = text
    }

    private fun unlock() {
        if (!AppLock.canAuthenticate(this)) { locked = false; return } // device lock removed → don't brick the app
        AppLock.authenticate(this) { ok, err ->
            if (ok) { locked = false; lockError = null } else lockError = err
        }
    }
}
