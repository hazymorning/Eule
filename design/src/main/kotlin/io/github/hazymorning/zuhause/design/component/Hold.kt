package io.github.hazymorning.zuhause.design.component

import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.Timing

@Composable
public fun rememberHoldState(): HoldState = remember { HoldState() }

/**
 * Makes this surface a hold surface (components 0.3.5). A hold of [holdMillis], fixed by the
 * caller at touch-down from the long-press timeout and its margin, calls [onComplete]; a tap, or a
 * release after the reveal, calls [onExplain]. Sideways drags are caught; a scroll, a move past the
 * touch slop or a second finger cancels the hold. While not [enabled] only the tap remains, with no
 * press shown. [interactionSource] gets the press, which ends at the reveal: a hold is no press.
 */
@Suppress("LongParameterList") // The specification fixes this signature (components 0.3.3).
public fun Modifier.hold(
    state: HoldState,
    enabled: Boolean,
    holdMillis: Long,
    onExplain: () -> Unit,
    onComplete: () -> Unit,
    interactionSource: MutableInteractionSource,
): Modifier =
    composed {
        val view = LocalView.current
        SideEffect {
            state.holdMillis = holdMillis
            state.view = view
            state.interactionSource = interactionSource
            state.onExplain = onExplain
            state.onComplete = onComplete
        }
        val caught = rememberDraggableState {}
        val holds = if (enabled) Modifier.pointerInput(state) { detectHolds(state) } else Modifier
        val explains =
            Modifier.clickable(interactionSource = null, indication = null) {
                if (enabled) Haptics.holdTick.play(view)
                onExplain()
            }
        draggable(state = caught, orientation = Orientation.Horizontal)
            .then(explains)
            .then(holds)
    }

/**
 * The hold on a hold surface: [progress] runs from touch-down by frame time, so "Remove
 * animations" cannot finish it early; [trackAlpha] shows the hold track from `Timing.holdReveal`
 * and fades it after the end.
 */
@Stable
public class HoldState internal constructor(progress: Float = 0f, trackAlpha: Float = 0f, isHolding: Boolean = false) {
    private val progressAnimatable = Animatable(progress)
    private val trackAlphaAnimatable = Animatable(trackAlpha)

    /** How far the hold has run, 0 to 1. Read it in the draw phase. */
    public val progress: Float get() = progressAnimatable.value

    /** The hold track's alpha. Read it in the draw phase. */
    public val trackAlpha: Float get() = trackAlphaAnimatable.value

    /** True from the reveal until the hold completes or ends early: the state line reads "Keep holding". */
    public var isHolding: Boolean by mutableStateOf(isHolding)
        private set

    internal var holdMillis: Long = 0
    internal var view: View? = null
    internal var interactionSource: MutableInteractionSource? = null
    internal var onExplain: () -> Unit = {}
    internal var onComplete: () -> Unit = {}

    // The command is fixed at touch-down: the completion runs the one given then.
    private var armed: () -> Unit = {}

    /** Draws the hold from touch-down at [downMillis] until cancelled, with a tick haptic at each tick. */
    internal suspend fun follow(downMillis: Long, press: PressInteraction.Press) {
        armed = onComplete
        trackAlphaAnimatable.snapTo(0f)
        progressAnimatable.snapTo(0f)
        var ticks = 0
        while (true) {
            val elapsed = withFrameMillis { it } - downMillis
            if (elapsed >= Timing.holdReveal.inWholeMilliseconds && !isHolding) {
                isHolding = true
                interactionSource?.tryEmit(PressInteraction.Cancel(press))
                trackAlphaAnimatable.snapTo(1f)
            }
            val fraction = (elapsed.toFloat() / holdMillis).coerceIn(minimumValue = 0f, maximumValue = 1f)
            progressAnimatable.snapTo(fraction)
            val passed = Steps.holdTicks.count { fraction >= it }
            if (passed > ticks) {
                ticks = passed
                view?.let(Haptics.holdTick::play)
            }
        }
    }

    internal suspend fun complete() {
        isHolding = false
        view?.let(Haptics.holdDone::play)
        armed()
        progressAnimatable.snapTo(1f)
        trackAlphaAnimatable.animateTo(targetValue = 0f, animationSpec = Motion.fade())
    }

    /** Ended before the reveal: it was a press, released ([isTap]) or taken by another gesture. */
    internal suspend fun endPress(press: PressInteraction.Press, isTap: Boolean) {
        interactionSource?.tryEmit(if (isTap) PressInteraction.Release(press) else PressInteraction.Cancel(press))
        progressAnimatable.snapTo(0f)
    }

    /** Ended after the reveal and before completion: nothing is sent and the progress drains. */
    internal suspend fun drain() {
        isHolding = false
        view?.let(Haptics.holdCancel::play)
        progressAnimatable.animateTo(targetValue = 0f, animationSpec = Motion.holdDrain())
        trackAlphaAnimatable.animateTo(targetValue = 0f, animationSpec = Motion.fade())
    }
}
