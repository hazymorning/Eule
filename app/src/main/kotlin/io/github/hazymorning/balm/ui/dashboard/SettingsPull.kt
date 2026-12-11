package io.github.hazymorning.balm.ui.dashboard

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import androidx.compose.animation.core.animateFloatAsState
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
import io.github.hazymorning.balm.ui.theme.Motion
import io.github.hazymorning.balm.ui.theme.Space
import kotlin.math.abs
import kotlin.math.roundToInt

/** How far the band behind the dashboard opens, above the system's bar at the bottom. */
internal val SettingsBandHeight = 96.dp

/** The pull that the dashboard's frame reports, in pixels; upward, towards the open band, is positive. */
internal interface Pull {
    val shown: Float
    /** False while the dashboard is edited or a popup is open: then every touch belongs to the page. */
    val active: Boolean
    fun drag(by: Float)
    fun release(velocity: Float)
}

/**
 * Holds the dashboard's WebView. A clearly vertical drag up while the page is at its end, or back down while the band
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
                    pulling = (dy < 0 && page?.canScrollVertically(1) == false) || (dy > 0 && pull.shown > 0f)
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
                pull.drag(lastY - event.rawY)
                lastY = event.rawY
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val velocity = tracker?.run {
                    computeCurrentVelocity(1_000)
                    -yVelocity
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
 * The band behind the dashboard's end: [shown] pixels of it show above the system's bar at the bottom ([bottom]), on
 * a tone a little darker than the dashboard. Closed, it only covers that bar, so its tint comes over the first part of
 * a pull. Its words come in one soft, quick fade once it is half open, and go the same way; they do not grow or slide.
 */
@Composable
internal fun SettingsBand(
    shown: () -> Float,
    full: Float,
    bottom: Dp,
    color: Color,
    ink: Color,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val open by remember(full) { derivedStateOf { shown() >= full / 2 } }
    val words by animateFloatAsState(if (open) 1f else 0f, if (open) Motion.enter() else Motion.exit())
    Box(
        modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val height = bottom.roundToPx() + shown().roundToInt()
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
                // In the middle of what the pull has opened, above the system's bar.
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Int.MAX_VALUE))
                    val y = ((shown() - placeable.height) / 2).roundToInt()
                    layout(placeable.width, y + placeable.height) { placeable.place(0, y) }
                }
                .graphicsLayer { alpha = words },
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
