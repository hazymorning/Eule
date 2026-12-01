package io.github.hazymorning.zuhause.design.component

import android.os.SystemClock
import android.view.View
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.Timing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * A [ValueDragState] for a surface showing [value] (0 to 1; 0 when off, unknown or unavailable).
 * [onChange] gets the newest whole percent at most once per `Timing.brightnessInterval`, never 0;
 * [onChangeFinished] gets the final percent at the release, 0 to turn off. While not [enabled]
 * (not Connected) the drag is caught and the release calls [onRefused].
 */
@Composable
public fun rememberValueDragState(
    value: () -> Float,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    onChangeFinished: (Int) -> Unit,
    onRefused: () -> Unit,
): ValueDragState {
    val scope = rememberCoroutineScope()
    val state = remember(scope) { ValueDragState(scope) }
    val view = LocalView.current
    SideEffect {
        state.value = value
        state.enabled = enabled
        state.onChange = onChange
        state.onChangeFinished = onChangeFinished
        state.onRefused = onRefused
        state.view = view
    }
    return state
}

/** Sets [state] by a sideways drag across this surface (the slabs in sheets). In RTL the drag is mirrored. */
public fun Modifier.valueDrag(state: ValueDragState, isRtl: Boolean): Modifier =
    onSizeChanged { state.width = it.width }
        .draggable(
            state = state.draggable,
            orientation = Orientation.Horizontal,
            onDragStarted = { state.start() },
            onDragStopped = { state.stop() },
            reverseDirection = isRtl,
        )

/**
 * A brightness or volume set by a sideways drag across a surface, relative to its width
 * (components 0.3.4). The fill draws [shown]; [dragged] is read in the draw phase only.
 */
@Stable
public class ValueDragState internal constructor(private val scope: CoroutineScope, initialDragged: Float? = null) {
    /** The value under the finger, 0 to 1, while a drag runs; else null. */
    public var dragged: Float? by mutableStateOf(initialDragged)
        private set

    internal var value: () -> Float = { 0f }
    internal var enabled: Boolean = true
    internal var onChange: (Int) -> Unit = {}
    internal var onChangeFinished: (Int) -> Unit = {}
    internal var onRefused: () -> Unit = {}
    internal var view: View? = null
    internal var width: Int = 0

    private var start = 0f
    private var travel = 0f
    private var isRefusing = false
    private var lastSent: Int? = null
    private var lastSentAt = 0L
    private var latest = 0
    private var pendingSend: Job? = null

    internal val draggable: DraggableState = DraggableState(::drag)

    /** The dragged value while a drag runs, else the value given. */
    public fun shown(): Float = dragged ?: value()

    internal fun start() {
        isRefusing = !enabled
        if (isRefusing) return
        start = value()
        travel = 0f
        lastSent = null
        dragged = start
    }

    private fun drag(delta: Float) {
        if (isRefusing || width == 0) return
        val previous = dragged ?: start
        travel += delta
        val next = (start + travel / width).coerceIn(minimumValue = 0f, maximumValue = 1f)
        dragged = next
        playDetent(previous, next)
        val percent = next.percent()
        latest = percent
        // During a drag 0 % is never sent: a light at 0 % stays on until the release turns it off.
        if (percent > 0) offer()
    }

    internal fun stop() {
        if (isRefusing) {
            onRefused()
            return
        }
        pendingSend?.cancel()
        pendingSend = null
        val final = (dragged ?: start).percent()
        dragged = null
        onChangeFinished(final)
    }

    private fun playDetent(previous: Float, next: Float) {
        val view = view ?: return
        val atEnd = (next == 0f || next == 1f) && next != previous
        when {
            atEnd -> Haptics.brightnessEnd.play(view)
            floor(previous / Steps.brightness) != floor(next / Steps.brightness) -> Haptics.brightnessStep.play(view)
        }
    }

    private fun offer() {
        if (pendingSend != null) return
        val wait = lastSentAt + Timing.brightnessInterval.inWholeMilliseconds - SystemClock.uptimeMillis()
        if (wait <= 0) {
            send()
        } else {
            pendingSend =
                scope.launch {
                    delay(wait)
                    pendingSend = null
                    send()
                }
        }
    }

    private fun send() {
        if (latest == lastSent || latest == 0) return
        lastSent = latest
        lastSentAt = SystemClock.uptimeMillis()
        onChange(latest)
    }
}

internal fun Float.percent(): Int = (this * PERCENT).roundToInt()

private const val PERCENT = 100
