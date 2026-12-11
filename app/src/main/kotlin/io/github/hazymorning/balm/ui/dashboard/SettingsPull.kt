package io.github.hazymorning.balm.ui.dashboard

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import kotlin.math.abs
import kotlin.math.roundToInt

/** How far the band behind the dashboard opens, below the status bar. */
internal val SettingsBandHeight = 96.dp

/** The pull that the dashboard's frame reports, in pixels; downward is positive. */
internal interface Pull {
    val shown: Float
    /** False while the dashboard is edited: then every touch belongs to the page. */
    val active: Boolean
    fun drag(by: Float)
    fun release(velocity: Float)
}

/**
 * Holds the dashboard's WebView. A clearly vertical drag down while the page is at its top, or back up while the band
 * is open, moves the dashboard instead of the page; every other touch, a slider's included, stays with the page.
 */
@SuppressLint("ViewConstructor")
internal class PullFrame(context: Context, private val pull: Pull) : FrameLayout(context) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var lastY = 0f
    private var pulling = false
    private var tracker: VelocityTracker? = null

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                pulling = false
            }
            MotionEvent.ACTION_MOVE -> if (!pulling) {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (pull.active && abs(dy) > slop && abs(dy) > abs(dx) * VERTICAL) {
                    val page: View? = getChildAt(0)
                    pulling = (dy > 0 && page?.canScrollVertically(-1) == false) || (dy < 0 && pull.shown > 0f)
                    if (pulling) {
                        lastY = event.rawY
                        tracker = VelocityTracker.obtain()
                        parent?.requestDisallowInterceptTouchEvent(true)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> pulling = false
        }
        return pulling
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!pulling) return false
        // The frame itself moves with the pull, so only screen coordinates measure the finger.
        val screen = MotionEvent.obtain(event).apply { setLocation(event.rawX, event.rawY) }
        tracker?.addMovement(screen)
        screen.recycle()
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                pull.drag(event.rawY - lastY)
                lastY = event.rawY
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val velocity = tracker?.run {
                    computeCurrentVelocity(1_000)
                    yVelocity
                } ?: 0f
                tracker?.recycle()
                tracker = null
                pulling = false
                pull.release(if (event.actionMasked == MotionEvent.ACTION_UP) velocity else 0f)
            }
        }
        return true
    }
}

/**
 * The band behind the dashboard's top: [shown] pixels of it show below the status bar ([top]), on a tone a little
 * darker than the dashboard. Closed, it only covers the status bar, so its tint fades in over the first part of a pull.
 */
@Composable
internal fun SettingsBand(shown: () -> Float, full: Float, top: Dp, color: Color, ink: Color, onSettings: () -> Unit) {
    val open by remember(full) { derivedStateOf { shown() >= full / 2 } }
    Box(
        Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val height = top.roundToPx() + shown().roundToInt()
                val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(placeable.width, height) { placeable.place(0, 0) }
            }
            .drawBehind { drawRect(color, alpha = (shown() / Space.xl.toPx()).coerceIn(0f, 1f)) }
            .clickable(enabled = open, role = Role.Button, onClick = onSettings)
            .testTag("open-settings")
            .clipToBounds(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Row(
            Modifier
                // Already in its final place, centred in the open band; it only fades and grows in.
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Int.MAX_VALUE))
                    val y = top.roundToPx() + ((full - placeable.height) / 2).roundToInt()
                    layout(placeable.width, y + placeable.height) { placeable.place(0, y) }
                }
                .graphicsLayer {
                    val words = ((shown() / full - WORDS_FROM) / (1f - WORDS_FROM)).coerceIn(0f, 1f)
                    alpha = words
                    scaleX = WORDS_START_SCALE + (1f - WORDS_START_SCALE) * words
                    scaleY = scaleX
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Settings, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(Space.s + Space.xs))
            Text(stringResource(R.string.open_settings), style = MaterialTheme.typography.bodyLarge, color = ink)
        }
    }
}

/** Whether touch exploration (TalkBack) is on; it cannot pull, so the band then stays open. */
@Composable
internal fun touchExploration(): Boolean {
    val manager = LocalContext.current.getSystemService(AccessibilityManager::class.java) ?: return false
    var on by remember(manager) { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        manager.addTouchExplorationStateChangeListener(listener)
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

private const val VERTICAL = 1.2f
private const val WORDS_FROM = 0.5f
private const val WORDS_START_SCALE = 0.94f
