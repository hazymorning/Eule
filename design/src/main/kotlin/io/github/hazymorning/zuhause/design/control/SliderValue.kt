package io.github.hazymorning.zuhause.design.control

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import io.github.hazymorning.zuhause.design.Timing
import kotlinx.coroutines.delay

/**
 * What a slider or a set value shows while it is the user's, as Home Assistant's control slider has it: [change] while
 * the finger is down ("slider-moved"), [finish] once when it lifts ("value-changed"). [value] is the user's from the
 * first change until Home Assistant reports a new value or `Timing.settle` passes, else the reported one.
 * [isAdjusting] is true while the finger is down or a step waits to be sent.
 */
@Stable
public class SliderValue<T> internal constructor(
    public val value: T,
    public val isAdjusting: Boolean,
    public val isHeld: Boolean,
    private val onChange: (T) -> Unit,
    private val onFinish: () -> Unit,
) {
    public fun change(to: T) {
        onChange(to)
    }

    public fun finish() {
        onFinish()
    }
}

/**
 * The value of a control fed by [reported]. While the user adjusts it, reports do not move it; when they let go,
 * [commit] sends their value once and the control keeps it until a report differs both from the value before the
 * adjustment and from the one when the finger lifted, or `Timing.settle` passes. [preview] sends the value meanwhile,
 * at most once per `Timing.followInterval`, for a light or a speaker that follows the finger; without it nothing is
 * sent before the finger lifts.
 */
@Composable
public fun <T> rememberSliderValue(reported: T, commit: (T) -> Unit, preview: ((T) -> Unit)? = null): SliderValue<T> {
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(reported)
    val committed by rememberUpdatedState(commit)
    val previewed by rememberUpdatedState(preview)
    var adjustment by remember { mutableStateOf<Adjustment<T>?>(null) }
    val previews = remember { Previews(scope) }
    val shown = adjustment?.takeUnless { it.isSettledBy(reported) }
    // A report that differs ends the hold at once; without one, the hold ends after a while.
    LaunchedEffect(adjustment, shown == null) {
        val held = adjustment
        if (held != null && (shown == null || !held.isDown)) {
            if (shown != null) delay(Timing.settle)
            adjustment = null
        }
    }
    return SliderValue(
        value = if (shown != null) shown.value else reported,
        isAdjusting = shown?.isDown == true,
        isHeld = shown != null,
        onChange = { to ->
            val current = adjustment
            val before = if (current?.isDown == true) current.before else latest
            adjustment = Adjustment(before = before, value = to, isDown = true)
            previewed?.let { send -> previews.offer(to, send) }
        },
        onFinish = {
            val current = adjustment
            if (current != null && current.isDown) {
                previews.stop()
                adjustment = Adjustment(before = current.before, value = current.value, isDown = false, lifted = latest)
                committed(current.value)
            }
        },
    )
}
