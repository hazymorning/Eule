package io.github.hazymorning.balm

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
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import io.github.hazymorning.balm.ui.BalmUi
import io.github.hazymorning.balm.ui.theme.BalmTheme

class MainActivity : ComponentActivity() {
    private var firstFrameReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val graph = graph
        val savedBackground = graph.settings.settings.value.dashboardBackground
        if (graph.signedIn.value && savedBackground != null) window.setBackgroundDrawable(savedBackground.toDrawable())
        holdFirstFrame()
        setContent {
            BalmTheme {
                val palette = BalmTheme.palette
                val dark = isSystemInDarkTheme()
                var dashboardVisible by remember { mutableStateOf(false) }
                var pageBackground by remember { mutableStateOf(savedBackground) }
                val barsBackground = if (dashboardVisible) pageBackground else null
                val lightBars = barsBackground?.let { ColorUtils.calculateLuminance(it) > 0.5 } ?: !dark
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = lightBars
                    controller.isAppearanceLightNavigationBars = lightBars
                }
                BalmUi(
                    graph = graph,
                    onDashboardReady = ::releaseFirstFrame,
                    onDashboardBackground = { color ->
                        pageBackground = color
                        window.setBackgroundDrawable((color ?: palette.canvas.toArgb()).toDrawable())
                        if (color != null) graph.settings.update { it.copy(dashboardBackground = color) }
                    },
                    onDashboardVisible = { dashboardVisible = it },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        graph.save()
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

    private fun releaseFirstFrame() {
        if (firstFrameReady) return
        firstFrameReady = true
        findViewById<View>(android.R.id.content).invalidate()
    }

    private companion object {
        const val FIRST_FRAME_LIMIT = 900L
    }
}
