package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlin.math.abs

/**
 * Turns touches into values from 0 to 1 across the element. A direct slider follows a sideways
 * drag or takes a tap; a protected one waits for a still hold first and calls [onShortTouch] when
 * it is let go before. Either ticks once each time the value reaches an end.
 */
@Composable
internal fun Modifier.sliderDrag(
    value: Float,
    isProtected: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onShortTouch: () -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val shortTouch by rememberUpdatedState(onShortTouch)
    return pointerInput(isProtected) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val move =
                endTicking(
                    start = current,
                    onTick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) },
                    change = change,
                )
            val inset = Sizes.thumb.toPx() / 2
            val set = { x: Float -> move(valueAt(x = x, width = size.width.toFloat(), inset = inset)) }
            val drag =
                if (isProtected) {
                    awaitProtectedDrag(
                        down = down,
                        onHeld = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                        onShortTouch = shortTouch,
                    )
                } else {
                    awaitSidewaysDrag(down)
                }
            val start = drag ?: down.takeIf { !isProtected && isTap(down) }
            if (start != null) {
                set(start.position.x)
                if (drag != null) {
                    horizontalDrag(drag.id) { next ->
                        set(next.position.x)
                        next.consume()
                    }
                }
                finished()
            }
        }
    }
}

// Passes each value on to [change] and calls [onTick] once whenever the value reaches an end.
private fun endTicking(start: Float, onTick: () -> Unit, change: (Float) -> Unit): (Float) -> Unit {
    var last = start
    return { value ->
        if (isEnd(value) && !isEnd(last)) onTick()
        last = value
        change(value)
    }
}

private fun isEnd(value: Float): Boolean = value <= 0f || value >= 1f

// The drag of a direct slider: it starts once the finger has moved sideways past the touch slop before it moved as
// far up or down. A move that is more up or down than sideways is the list's scroll and leaves the slider alone, also
// when it drifts sideways later.
private suspend fun AwaitPointerEventScope.awaitSidewaysDrag(down: PointerInputChange): PointerInputChange? {
    val slop = viewConfiguration.touchSlop
    var moved = Offset.Zero
    var change = nextMove(down)
    while (change != null && !isScroll(moved, slop)) {
        moved += change.positionChange()
        if (abs(moved.x) > slop && !isScroll(moved, slop)) {
            change.consume()
            return change
        }
        change = nextMove(down)
    }
    return null
}

// The next move of the finger that went [down]; null once it lifted or something else took it.
private suspend fun AwaitPointerEventScope.nextMove(down: PointerInputChange): PointerInputChange? =
    awaitPointerEvent().changes.firstOrNull { it.id == down.id }?.takeIf { it.pressed && !it.isConsumed }

// A move more up or down than sideways, past the touch slop: the list scrolls.
private fun isScroll(moved: Offset, slop: Float): Boolean = abs(moved.y) > slop && abs(moved.y) >= abs(moved.x)

// A tap: the finger lifted where it went down, and nothing else took the touch.
private fun AwaitPointerEventScope.isTap(down: PointerInputChange): Boolean =
    currentEvent.changes.any { it.id == down.id && !it.pressed && !it.isConsumed }

// The drag of a protected slider starts at [down] once it was held still long enough.
private suspend fun AwaitPointerEventScope.awaitProtectedDrag(
    down: PointerInputChange,
    onHeld: () -> Unit,
    onShortTouch: () -> Unit,
): PointerInputChange? =
    when (awaitHold(down)) {
        true -> down.also { onHeld() }
        false -> null.also { onShortTouch() }
        null -> null
    }

// Waits out the protection: true when held still long enough, false when let go before, null when
// the finger moved away first, which is a scroll.
private suspend fun AwaitPointerEventScope.awaitHold(down: PointerInputChange): Boolean? =
    withTimeoutOrNull(Motion.protectHold.inWholeMilliseconds) {
        var change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
        while (change != null && isStill(change, down)) {
            change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
        }
        if (change == null || !change.pressed) false else null
    } ?: true

private fun AwaitPointerEventScope.isStill(change: PointerInputChange, down: PointerInputChange): Boolean =
    change.pressed &&
        !change.isConsumed &&
        (change.position - down.position).getDistance() <= viewConfiguration.touchSlop
