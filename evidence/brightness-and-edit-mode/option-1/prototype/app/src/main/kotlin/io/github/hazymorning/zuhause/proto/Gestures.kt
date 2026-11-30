package io.github.hazymorning.zuhause.proto

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/**
 * Brightness by a horizontal drag across the whole card. Relative, like Android's Device Controls
 * (ToggleRangeBehavior: ratioDiff = -xDiff / v.width): the card's width is the whole range, the
 * level moves by the finger's distance, and nothing jumps when the drag starts.
 */
@Composable
fun Modifier.brightnessDrag(
    enabled: Boolean,
    level: () -> Float,
    onStart: (Float) -> Unit,
    onChange: (Float) -> Unit,
    onStop: (Float) -> Unit,
): Modifier {
    var width by remember { mutableIntStateOf(1) }
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val current by rememberUpdatedState(level)
    val change by rememberUpdatedState(onChange)
    val dragged = remember { FloatArray(1) }
    val state = rememberDraggableState { delta ->
        val old = dragged[0]
        val new = (old + delta / width).coerceIn(0f, 1f)
        if (new == old) return@rememberDraggableState
        dragged[0] = new
        val oldStep = (old * 100).roundToInt()
        val newStep = (new * 100).roundToInt()
        when {
            newStep != oldStep && (newStep == 0 || newStep == 100) ->
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            newStep != oldStep -> haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
        change(new)
    }
    return this
        .onSizeChanged { width = it.width.coerceAtLeast(1) }
        .draggable(
            state = state,
            orientation = Orientation.Horizontal,
            enabled = enabled,
            reverseDirection = rtl,
            onDragStarted = {
                dragged[0] = current()
                onStart(dragged[0])
            },
            onDragStopped = { onStop(dragged[0]) },
        )
}

/**
 * A long press picks the card up and the same touch then moves it, as launchers do. Placed after
 * `clickable` in the chain, so it sees each event first in the main pass and consumes the release
 * of a long press before `clickable` can turn it into a tap.
 */
@Composable
fun Modifier.pickUp(
    enabled: Boolean,
    onPickUp: () -> Unit,
    onMove: (Offset) -> Unit,
    onDrop: () -> Unit,
): Modifier {
    val pickUp by rememberUpdatedState(onPickUp)
    val move by rememberUpdatedState(onMove)
    val drop by rememberUpdatedState(onDrop)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (awaitStillPress(down, viewConfiguration.longPressTimeoutMillis, viewConfiguration.touchSlop) != StillPress.LongPress) {
                return@awaitEachGesture
            }
            pickUp()
            drag(down.id) {
                move(it.positionChange())
                it.consume()
            }
            currentEvent.changes.forEach { if (it.changedToUpIgnoreConsumed()) it.consume() }
            drop()
        }
    }
}

enum class StillPress { Cancelled, Released, LongPress }

/**
 * Like Compose's awaitLongPressOrCancellation, but movement beyond touch slop also cancels, as
 * android.view.GestureDetector does (removeMessages(LONG_PRESS) once distance > slop).
 */
suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.awaitStillPress(
    down: androidx.compose.ui.input.pointer.PointerInputChange,
    timeoutMillis: Long,
    slop: Float,
): StillPress = try {
    withTimeout(timeoutMillis) {
        var result: StillPress? = null
        while (result == null) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            result = when {
                change == null -> StillPress.Cancelled
                change.isConsumed -> StillPress.Cancelled
                !change.pressed -> StillPress.Released
                (change.position - down.position).getDistance() > slop -> StillPress.Cancelled
                else -> {
                    val final = awaitPointerEvent(PointerEventPass.Final)
                    if (final.changes.any { it.id == down.id && it.isConsumed }) StillPress.Cancelled else null
                }
            }
        }
        result
    }
} catch (_: androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException) {
    StillPress.LongPress
}

/** The grip handle in edit mode: moving starts after touch slop, no long press needed. */
@Composable
fun Modifier.grip(onPickUp: () -> Unit, onMove: (Offset) -> Unit, onDrop: () -> Unit): Modifier {
    val pickUp by rememberUpdatedState(onPickUp)
    val move by rememberUpdatedState(onMove)
    val drop by rememberUpdatedState(onDrop)
    return pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { pickUp() },
            onDrag = { change, amount ->
                change.consume()
                move(amount)
            },
            onDragEnd = { drop() },
            onDragCancel = { drop() },
        )
    }
}

/**
 * Press and hold: progress from touch-down, done after [durationMillis]. Movement beyond touch
 * slop, a scroll taking the pointer, or an early release cancels. After completion it consumes the
 * rest of the gesture, so the release is not a tap.
 */
@Composable
fun Modifier.hold(
    enabled: Boolean,
    durationMillis: Long,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onComplete: () -> Unit,
): Modifier {
    val start by rememberUpdatedState(onStart)
    val cancel by rememberUpdatedState(onCancel)
    val complete by rememberUpdatedState(onComplete)
    return pointerInput(enabled, durationMillis) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            start()
            val slop = viewConfiguration.touchSlop
            var cancelled = false
            try {
                withTimeout(durationMillis) {
                    while (!cancelled) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed || change.isConsumed ||
                            (change.position - down.position).getDistance() > slop
                        ) {
                            cancelled = true
                        } else {
                            val final = awaitPointerEvent(PointerEventPass.Final)
                            if (final.changes.any { it.id == down.id && it.isConsumed }) cancelled = true
                        }
                    }
                }
            } catch (_: androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException) {
                complete()
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
                return@awaitEachGesture
            }
            cancel()
        }
    }
}

/** Long press on anything that does not handle the touch itself: the page, the header, gaps. */
@Composable
fun Modifier.longPressAnywhere(onLongPress: () -> Unit, onTap: () -> Unit): Modifier {
    val longPress by rememberUpdatedState(onLongPress)
    val tap by rememberUpdatedState(onTap)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            when (awaitStillPress(down, viewConfiguration.longPressTimeoutMillis, viewConfiguration.touchSlop)) {
                StillPress.LongPress -> {
                    longPress()
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
                StillPress.Released -> tap()
                StillPress.Cancelled -> Unit
            }
        }
    }
}
