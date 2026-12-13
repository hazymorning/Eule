package io.github.hazymorning.balm

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import io.github.hazymorning.balm.ui.BalmUi
import io.github.hazymorning.balm.ui.theme.Appearance
import io.github.hazymorning.balm.ui.theme.BalmTheme

class MainActivity : ComponentActivity() {
    private var firstFrameReady = false
    private var dashboardDrawn = false
    /** What fades the start into the app, while it waits for the dashboard. */
    private var reveal: (() -> Unit)? = null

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
        fadeIn()
        holdFirstFrame()
        setContent {
            BalmTheme {
                val palette = BalmTheme.palette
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
                BalmUi(
                    graph = graph,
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
    }

    override fun onStop() {
        super.onStop()
        graph.save()
    }

    /**
     * From Android 12 the system's splash screen, which shows no logo here, fades out over the first frame; before
     * that the first frame fades in over the window. Either waits for the dashboard, should the first frame come
     * without it, so that the start gives way to the dashboard once and not to an empty page first.
     */
    private fun fadeIn() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splash ->
                afterDashboard { splash.animate().alpha(0f).setDuration(FADE_IN).withEndAction(splash::remove).start() }
            }
        } else {
            findViewById<View>(android.R.id.content).alpha = 0f
        }
    }

    private fun afterDashboard(fade: () -> Unit) {
        if (dashboardDrawn) return fade()
        reveal = fade
        window.decorView.postDelayed(::revealNow, REVEAL_LIMIT)
    }

    private fun revealNow() {
        reveal?.invoke()
        reveal = null
    }

    /** Keeps the window as it is until the dashboard has drawn its page, so the first frame is the real one. */
    private fun holdFirstFrame() {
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

    /** The dashboard has drawn its page: the first frame may show, and the start is done. */
    private fun dashboardReady() {
        dashboardDrawn = true
        releaseFirstFrame()
        revealNow()
        reportFullyDrawn()
    }

    private fun releaseFirstFrame() {
        if (firstFrameReady) return
        firstFrameReady = true
        val content = findViewById<View>(android.R.id.content)
        content.invalidate()
        if (content.alpha < 1f) afterDashboard { content.animate().alpha(1f).setDuration(FADE_IN).start() }
    }

    private companion object {
        const val FIRST_FRAME_LIMIT = 900L
        // How long the start may wait for the dashboard after the first frame, should the page take longer.
        const val REVEAL_LIMIT = 2_000L
        const val FADE_IN = 220L
    }
}
