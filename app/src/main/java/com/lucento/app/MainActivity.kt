package com.lucento.app

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.produceState
import com.lucento.app.core.banks.InstitutionRegistry
import com.lucento.app.core.designsystem.component.LocalInstitutions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.lucento.app.core.security.AppLockSession
import com.lucento.app.core.security.DeviceAuth
import com.lucento.app.feature.lock.LockScreen
import kotlinx.coroutines.launch
import com.lucento.app.core.designsystem.component.EnvironmentBadge
import com.lucento.app.core.designsystem.component.LaunchAnimation
import com.lucento.app.core.designsystem.theme.LucentoTheme
import com.lucento.app.core.designsystem.theme.ThemeSpec
import com.lucento.app.core.designsystem.theme.drawEdgeToEdge
import com.lucento.app.core.designsystem.theme.isDark
import com.lucento.app.core.designsystem.theme.isSystemDark
import com.lucento.app.data.preferences.ThemeId
import com.lucento.app.data.preferences.ThemeMode
import com.lucento.app.feature.widget.WidgetLaunches
import com.lucento.app.feature.widget.widgetLaunchFrom
import com.lucento.app.navigation.LucentoRoot

// A FragmentActivity (still a ComponentActivity) because the app lock's BiometricPrompt needs one.
class MainActivity : FragmentActivity() {

    private val appViewModel: AppViewModel by viewModels { AppViewModel.Factory }
    private val lock by lazy { (application as LucentoApplication).container.appLock }

    override fun onStart() {
        super.onStart()
        lock.onForeground(SystemClock.elapsedRealtime())
        // Opening Lucento (or coming back to it) brings in changes from other devices and sends any waiting here.
        val container = (application as LucentoApplication).container
        container.inForeground.set(true)
        // Lucento Pro: a renewal, a grant or a lapse shows up on the next return to the app, before the sync below runs.
        container.refreshEntitlements()
        container.foregroundSync.request(forced = false)
    }

    override fun onStop() {
        super.onStop()
        (application as LucentoApplication).container.inForeground.set(false)
        // A rotation is not leaving the app.
        if (!isChangingConfigurations) lock.onBackground(SystemClock.elapsedRealtime())
    }

    /** A widget tap while Lucento is open: the open copy is brought forward and told here where to go. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        widgetLaunchFrom(intent)?.let(WidgetLaunches::offer)
        takeJoinLink(intent)
    }

    /**
     * A Lucento Shared code's link (docs/shared/JOIN_CODES.md), from a scanned QR code or a shared message: the code is
     * kept, and Lucento Shared (or onboarding, on a new phone) takes the person to asking to join. Nothing is sent yet.
     */
    private fun takeJoinLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val code = com.lucento.app.domain.JoinLink.codeFrom(intent.dataString) ?: return
        val container = (application as LucentoApplication).container
        lifecycleScope.launch { container.sharedSpace.offerJoinCode(code) }
    }

    /** Opens the system prompt; when the phone no longer has any screen lock, the app lock turns itself off. */
    private fun requestUnlock() {
        lock.beginAuthentication()
        DeviceAuth.authenticate(this, title = "Unlock Lucento", subtitle = "Use your fingerprint, face or screen lock") { outcome ->
            when (outcome) {
                DeviceAuth.Outcome.SUCCESS -> lock.unlock()
                DeviceAuth.Outcome.CANCELLED -> lock.endAuthentication()
                DeviceAuth.Outcome.UNAVAILABLE -> {
                    // Removing the phone's screen lock already required it, so the owner has proved who they are; keeping
                    // the lock on would shut them out of their own data.
                    lock.unlock()
                    lifecycleScope.launch { (application as LucentoApplication).container.preferences.setAppLock(false) }
                    Toast.makeText(this, "App lock is off because this phone no longer has a screen lock.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * P2-10: a blank preview in recent apps. FLAG_SECURE on every version: setRecentsScreenshotEnabled (Android 13+) only
     * skips the stored snapshot, and the launcher's live tile of the last app still showed balances (device-verified).
     */
    private fun applyHideInRecents(hide: Boolean) {
        if (hide) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Hold the system splash only until preferences are read (typically a few ms).
        splash.setKeepOnScreenCondition { appViewModel.uiState.value is AppUiState.Loading }
        // Lucento's own, not androidx.activity's enableEdgeToEdge(): see SystemBars.kt (Play flags the deprecated APIs
        // that one calls). Icons follow the phone until the saved theme is known, then the effect below.
        window.drawEdgeToEdge(darkTheme = resources.configuration.isSystemDark)
        // A home-screen widget tap (feature/widget) says where to go, once: a rotation or a restored task isn't a new tap.
        if (savedInstanceState == null) widgetLaunchFrom(intent)?.let(WidgetLaunches::offer)
        // Opened from a Lucento Shared code's link: once, like a widget tap.
        if (savedInstanceState == null) takeJoinLink(intent)

        setContent {
            val state by appViewModel.uiState.collectAsStateWithLifecycle()
            val ready = state as? AppUiState.Ready
            val themeMode = ready?.preferences?.themeMode ?: ThemeMode.SYSTEM
            val savedThemeId = ready?.preferences?.themeId ?: ThemeId.SUNRISE
            // A Pro theme tried on in the profile sheet shows instead while it lasts; it is never saved (owner, 2026-11-19).
            val trial by (application as LucentoApplication).container.themeTrial.trying.collectAsStateWithLifecycle()
            val themeId = trial ?: savedThemeId
            // Where short messages show: the app's snackbar, or an open sheet's (owner, 2026-11-19).
            val messageHosts = androidx.compose.runtime.remember { com.lucento.app.core.designsystem.component.MessageHosts() }
            // A dark-only theme (Midnight) is dark whatever the mode, and the system bars follow it.
            val dark = ThemeSpec.of(themeId).isDark(themeMode.isDark())

            // Keep status / navigation bar icons legible when the in-app theme overrides the system.
            DisposableEffect(dark) {
                window.drawEdgeToEdge(darkTheme = dark)
                onDispose {}
            }

            val hideInRecents = ready?.preferences?.hideInRecents ?: false
            LaunchedEffect(hideInRecents) { applyHideInRecents(hideInRecents) }
            val unlocked by lock.unlocked.collectAsStateWithLifecycle()
            // Lucento Pro: the plan this phone holds, for badges and the plan row (display only; repositories decide).
            val entitlements by (application as LucentoApplication).container.entitlements.state.collectAsStateWithLifecycle()
            val locked = AppLockSession.isLocked(ready?.preferences?.appLock ?: false, unlocked)

            // The rising logo plays once per launch (not on rotation) while the app loads underneath.
            var launching by rememberSaveable { mutableStateOf(true) }
            val institutions by produceState(InstitutionRegistry.EMPTY) {
                value = (application as LucentoApplication).container.institutions.registry()
            }
            // The saved theme arrives with the preferences, during the launch animation: shown at once, not faded in.
            LucentoTheme(darkTheme = dark, theme = themeId, animateChanges = ready != null && !launching) {
                Box(Modifier.fillMaxSize()) {
                    if (ready != null) {
                        // Kept composed while locked so nothing in progress is lost, but hidden from TalkBack.
                        Box(if (locked) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
                            // Hidden amounts apply on every page that shows money (owner, 2026-11-04, round 7).
                            CompositionLocalProvider(
                                LocalInstitutions provides institutions,
                                com.lucento.app.core.designsystem.component.LocalAmountsHidden provides ready.preferences.hideAmounts,
                                com.lucento.app.core.designsystem.component.LocalWholeUnits provides !ready.preferences.showCents,
                                // Multicurrency: the main currency and the day's rates for every screen that records money.
                                com.lucento.app.feature.fx.LocalMainCurrency provides ready.preferences.primaryCurrency,
                                com.lucento.app.feature.fx.LocalFxRates provides (application as LucentoApplication).container.fxRates,
                                com.lucento.app.feature.pro.LocalEntitlements provides entitlements,
                                // A Pro wall met again this session is a short message (owner, 2026-11-19).
                                com.lucento.app.core.designsystem.component.LocalMessageHosts provides messageHosts,
                                com.lucento.app.feature.pro.LocalProWallMemory provides (application as LucentoApplication).container.proWalls,
                                com.lucento.app.feature.profile.LocalThemeTrial provides (application as LucentoApplication).container.themeTrial,
                                // Overlays that would sit above the lock screen or the launch logo (Lucento Pro's welcome) wait.
                                com.lucento.app.navigation.LocalAppObscured provides (locked || launching),
                            ) {
                                LucentoRoot(preferences = ready.preferences)
                            }
                        }
                        if (locked) LockScreen(onUnlock = ::requestUnlock)
                        // Debug builds only (draws nothing in release): marks the test environment on every screen.
                        EnvironmentBadge(Modifier.align(Alignment.BottomStart))
                    }
                    AnimatedVisibility(visible = launching || ready == null, exit = fadeOut(tween(220))) {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                            LaunchAnimation(onFinished = { launching = false })
                        }
                    }
                }
            }
        }
    }
}
