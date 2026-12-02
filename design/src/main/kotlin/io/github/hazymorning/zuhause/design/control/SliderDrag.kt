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
import kotlin.math.abs

/**
 * Turns touches into values from 0 to 1 across the element, as Home Assistant's control slider does, and keeps them
 * from what lies under it, so a card neither sinks nor opens under them. A direct slider takes a tap where it lands
 * and a drag that started sideways; the value then follows the finger. A protected one moves only once it was held
 * still for `Motion.protectHold`, which a tick marks; then the value moves by as much as the finger does, from where
 * it was, so a hold far from the value does not jump it. A tap, a scroll or a swipe before that leaves the value: let
 * go or dragged along the slider, the touch calls [onShortTouch]. Either ticks once each time the value reaches an
 * end. [onDragging] says when a drag starts and ends.
 */
@Composable
internal fun Modifier.sliderDrag(
    value: Float,
    isProtected: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onShortTouch: () -> Unit,
    onDragging: (Boolean) -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val shortTouch by rememberUpdatedState(onShortTouch)
    val dragging by rememberUpdatedState(onDragging)
    return pointerInput(isProtected) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // The card around a slider neither sinks nor opens under its touch.
            down.consume()
            val tick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }
            val move = endTicking(start = current, onTick = tick, change = change)
            val drag =
                if (isProtected) {
                    awaitProtectedDrag(down = down, onHeld = tick, onShortTouch = shortTouch)
                } else {
                    awaitSidewaysDrag(down)
                }
            if (drag != null) {
                dragging(true)
                try {
                    follow(drag = drag, from = current, isRelative = isProtected, move = move)
                } finally {
                    dragging(false)
                }
                finished()
            } else if (!isProtected && isTap(down)) {
                currentEvent.changes.forEach { if (it.id == down.id) it.consume() }
                move(valueAt(down.position.x))
                finished()
            }
        }
    }
}

// Follows the finger of [drag] until it lifts: to the value under it, or, [isRelative], by as much as it moves from
// the value it starts [from].
private suspend fun AwaitPointerEventScope.follow(
    drag: PointerInputChange,
    from: Float,
    isRelative: Boolean,
    move: (Float) -> Unit,
) {
    val travel = (size.width - handleInset() * 2).coerceAtLeast(minimumValue = 1f)
    var level = if (isRelative) from else valueAt(drag.position.x).also(move)
    var x = drag.position.x
    horizontalDrag(drag.id) { next ->
        level =
            if (isRelative) {
                (level + (next.position.x - x) / travel).coerceIn(minimumValue = 0f, maximumValue = 1f)
            } else {
                valueAt(next.position.x)
            }
        x = next.position.x
        move(level)
        next.consume()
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

// The value under [x], the handle line's centre kept one inset in from either end.
private fun AwaitPointerEventScope.valueAt(x: Float): Float {
    val travel = size.width - handleInset() * 2
    return if (travel <= 0f) 0f else ((x - handleInset()) / travel).coerceIn(minimumValue = 0f, maximumValue = 1f)
}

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

// The drag of a protected slider starts where the finger rests once it was held still long enough.
private suspend fun AwaitPointerEventScope.awaitProtectedDrag(
    down: PointerInputChange,
    onHeld: () -> Unit,
    onShortTouch: () -> Unit,
): PointerInputChange? {
    var resting = down
    val touch =
        withTimeoutOrNull(Motion.protectHold.inWholeMilliseconds) {
            var ended: Touch? = null
            while (ended == null) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change != null) resting = change
                ended = if (change == null) Touch.Scroll else touchBeforeHold(change, down)
            }
            ended
        } ?: Touch.Held
    return when (touch) {
        Touch.Held -> resting.also { onHeld() }
        Touch.Short -> null.also { onShortTouch() }
        Touch.Scroll -> null
    }
}

private enum class Touch { Held, Short, Scroll }

// How a touch not yet held long enough ends, or null while it rests: let go or dragged along the
// slider it was too short; moved across it, or taken by what lies under it, it was a scroll.
private fun AwaitPointerEventScope.touchBeforeHold(change: PointerInputChange, down: PointerInputChange): Touch? {
    val moved = change.position - down.position
    return when {
        !change.pressed -> Touch.Short
        change.isConsumed -> Touch.Scroll
        moved.getDistance() <= viewConfiguration.touchSlop -> null
        abs(moved.x) > abs(moved.y) -> Touch.Short
        else -> Touch.Scroll
    }
}
