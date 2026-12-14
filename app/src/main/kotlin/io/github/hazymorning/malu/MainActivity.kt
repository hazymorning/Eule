package io.github.hazymorning.malu

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import io.github.hazymorning.malu.ui.MaluUi
import io.github.hazymorning.malu.ui.theme.Appearance
import io.github.hazymorning.malu.ui.theme.MaluTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {
    /** The start still hides the dashboard, under the system's start screen or the cover. Pages ask from other threads. */
    @Volatile private var opening = true
    /** Hides the window in the start screen's color until the dashboard is drawn. */
    private var cover: View? = null
    /** The system's start screen is out of the way: handed over and removed, or never there. */
    private var handedOver = false
    private var dashboardDrawn = false
    private var firstFrameReady = true
    /** How often the launcher's shortcut asked for Settings while the app was open. */
    private val settingsAsked = MutableStateFlow(0)
    private val askedForSettings = settingsAsked.asStateFlow()

    // The app's own light or dark and language, before anything reads a resource.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyOverrideConfiguration(Appearance.override(newBase.resources.configuration, newBase.graph.settings.settings.value))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        // No system scrim behind the navigation buttons: the dashboard and the other screens color that bar themselves.
        window.isNavigationBarContrastEnforced = false
        super.onCreate(savedInstanceState)
        val graph = graph
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val savedBackground = graph.settings.settings.value.dashboardPage(night)
        if (graph.signedIn.value && savedBackground != null) window.setBackgroundDrawable(savedBackground.toDrawable())
        // From Android 12 the system covers a new start with its start screen and hands it over when asked to, from
        // Android 13 also a plain one, as on the return to an app that it closed in the background. A screen that only
        // replaces itself in the running app, as after a change of light or dark, comes with none.
        val restarted = savedInstanceState != null && !started && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val startScreen = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (savedInstanceState == null || restarted)
        started = true
        if (!startScreen) holdFirstFrame()
        // The launcher's shortcut opens Settings above the dashboard, a way there that no page can hide.
        val openSettings = savedInstanceState == null && asksForSettings(intent)
        setContent {
            MaluTheme {
                val palette = MaluTheme.palette
                val dark = isSystemInDarkTheme()
                var dashboardVisible by remember { mutableStateOf(false) }
                var pageBackground by remember { mutableStateOf(savedBackground) }
                var screenBackground by remember { mutableStateOf<Int?>(null) }
                // The bars lie on the dashboard's page, on a screen above it, or on the app's own background.
                val barsBackground = if (dashboardVisible) pageBackground else screenBackground
                val lightBars = barsBackground?.let { ColorUtils.calculateLuminance(it) > 0.5 } ?: !dark
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = lightBars
                    controller.isAppearanceLightNavigationBars = lightBars
                }
                MaluUi(
                    graph = graph,
                    openSettings = openSettings,
                    settingsAsked = askedForSettings,
                    opening = { opening },
                    onDashboardReady = ::dashboardReady,
                    onDashboardBackground = { color ->
                        pageBackground = color
                        window.setBackgroundDrawable((color ?: palette.canvas.toArgb()).toDrawable())
                        if (color != null) graph.settings.update { it.copy(dashboardBackground = color, dashboardBackgroundDark = dark) }
                    },
                    onDashboardVisible = { dashboardVisible = it },
                    onScreenBackground = { screenBackground = it },
                )
            }
        }
        if (startScreen) coverUntilDrawn()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (asksForSettings(intent)) settingsAsked.value += 1
    }

    // Reopened from Recents, the app shows what it showed, not what the shortcut that once started it asked for.
    // Another app may start this screen with extras that do not unpack; that asks for nothing.
    private fun asksForSettings(intent: Intent?): Boolean = intent != null &&
        intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0 &&
        (intent.action == OPEN_SETTINGS || runCatching { intent.getBooleanExtra(OPEN_SETTINGS, false) }.getOrDefault(false))

    override fun onStop() {
        super.onStop()
        graph.save()
    }

    /**
     * The window draws at once, under a cover in the color of the system's start screen, and the cover fades once the
     * dashboard is drawn: the dashboard appears once, whole, and never before. For the fade the app has to take the
     * start screen over, and the system hands it over as a copy inside the app's window; between the system's screen
     * going and the copy arriving, a frame of what lies below can show. Below lies the cover, which looks the same,
     * and the copy goes as soon as it arrives.
     */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun coverUntilDrawn() {
        val cover = View(this).apply {
            // In the system's light or dark, like its start screen, not in the app's own.
            setBackgroundColor(applicationContext.getColor(R.color.page))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        (window.decorView as ViewGroup).addView(cover, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        this.cover = cover
        splashScreen.setOnExitAnimationListener { startScreen ->
            startScreen.remove()
            startScreenGone()
        }
        // A start for which the system showed no start screen hands none over; it counts as gone a while after the
        // first frame is drawn, which is what the handover follows.
        cover.viewTreeObserver.registerFrameCommitCallback { cover.postDelayed(::startScreenGone, START_SCREEN_LIMIT) }
        cover.postDelayed(::uncover, FIRST_FRAME_LIMIT)
    }

    private fun startScreenGone() {
        handedOver = true
        if (dashboardDrawn) uncover()
    }

    private fun uncover() {
        val cover = cover ?: return
        this.cover = null
        opening = false
        cover.animate().alpha(0f).setDuration(UNCOVER).withEndAction { (cover.parent as? ViewGroup)?.removeView(cover) }.start()
    }

    /**
     * Where the system hands no start screen over, it keeps what it shows until the window has drawn: the first frame
     * waits for the dashboard, so that the system uncovers the finished dashboard, and only once.
     */
    private fun holdFirstFrame() {
        firstFrameReady = false
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!firstFrameReady) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
        content.postDelayed(::releaseFirstFrame, FIRST_FRAME_LIMIT)
    }

    /** The dashboard has drawn its page: the start gives way to it, and is done. */
    private fun dashboardReady() {
        dashboardDrawn = true
        releaseFirstFrame()
        if (handedOver) uncover()
        reportFullyDrawn()
    }

    private fun releaseFirstFrame() {
        if (firstFrameReady) return
        firstFrameReady = true
        opening = false
        findViewById<View>(android.R.id.content).invalidate()
    }

    companion object {
        /** This process has shown the app before: a screen created now has saved state from here, not from an earlier run. */
        private var started = false

        /** What the launcher's shortcut to Settings asks for, through [SettingsShortcut]; earlier versions used it as the action. */
        const val OPEN_SETTINGS = "io.github.hazymorning.malu.SETTINGS"

        /** How long the start waits for the dashboard; a page that takes longer appears in the open window. */
        const val FIRST_FRAME_LIMIT = 3_000L
        // The system hands its start screen over within a few frames of the first one, on a slow device within a
        // second. The cover never fades before that, or the frame that can show at the handover would show the dashboard.
        private const val START_SCREEN_LIMIT = 1_500L
        private const val UNCOVER = 150L
    }
}
