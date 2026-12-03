package io.github.hazymorning.zuhause.design.remote

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.control.HeldTouches
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlin.math.abs

/**
 * The D-pad's area, as its keys and as a touchpad as Google TV's remote has one. A tap sends the key under the finger:
 * the arrow of the quarter of the [ring] it lands on, OK on the [disc] in its middle, nothing beside the ring; a finger
 * that holds an arrow repeats it. A swipe anywhere on the area sends one arrow, a long swipe one more for each further
 * stretch, and a finger that rests after a swipe repeats its arrow until it lifts or moves on. Once the finger moves,
 * the swipe takes the touch from the list around the pad.
 *
 * [onKey] is told whether a key repeats one the touch sent already; a press is felt as a key, an arrow a swipe sends as
 * a tick, a repeat as a light one. [onPressed] tells which key a finger holds down. A touch on a key is held
 * ([HeldTouches]), so that holding it only repeats the key and is never taken for a long press on what lies around it.
 */
@Composable
internal fun Modifier.touchpad(
    ring: Dp,
    disc: Dp,
    onKey: (key: DpadKey, isRepeat: Boolean) -> Unit,
    onPressed: (DpadKey?) -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val sent by rememberUpdatedState(onKey)
    val pressed by rememberUpdatedState(onPressed)
    return pointerInput(ring, disc) {
        val slop = viewConfiguration.touchSlop
        val first = Sizes.touchpadSwipe.toPx()
        val further = Sizes.touchpadStep.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val middle = Offset(size.width / 2f, size.height / 2f)
            val key = keyAt(from = down.position - middle, ring = ring.toPx(), disc = disc.toPx())
            val stroke = Stroke(down.position, slop, first, further, held = key?.takeIf { it != DpadKey.Ok })
            var count = 0
            fun send(arrow: DpadKey, feel: HapticFeedbackType) {
                haptics.performHapticFeedback(feel)
                sent(arrow, count > 0)
                count++
            }
            if (key != null) HeldTouches.add(down.id)
            pressed(key)
            try {
                var lift: PointerInputChange? = null
                var isGone = false
                while (lift == null && !isGone) {
                    val event = awaitEvent(stroke)
                    val change = event?.run { changes.firstOrNull { it.id == down.id } }
                    when {
                        event == null -> stroke.rested()?.let { send(it, if (count == 0) PRESS else REPEAT) }
                        change == null -> isGone = true
                        !change.pressed -> lift = change
                        else -> stroke.follow(change)?.let { send(it, SWIPE) }
                    }
                    if (stroke.isSwipe) pressed(null)
                }
                if (key != null && lift != null && !lift.isConsumed && !stroke.isSwipe && count == 0) {
                    lift.consume()
                    send(key, PRESS)
                }
            } finally {
                pressed(null)
                HeldTouches.remove(down.id)
            }
        }
    }
}

// The next event, or null once the finger has held or rested long enough to repeat its arrow.
private suspend fun AwaitPointerEventScope.awaitEvent(stroke: Stroke): PointerEvent? =
    if (stroke.repeating == null) {
        awaitPointerEvent()
    } else {
        withTimeoutOrNull(stroke.untilRepeat()) { awaitPointerEvent() }
    }

// One touch on the pad. It holds [held], the arrow it landed on, until it moves past [slop] and swipes instead: the
// swipe's first arrow takes a [first] stretch, each more [further]. A finger that holds still repeats the arrow it
// holds or swiped last.
private class Stroke(
    private val start: Offset,
    private val slop: Float,
    private val first: Float,
    private val further: Float,
    held: DpadKey?,
) {
    private var anchor = start
    private var rest = start
    private var repeatAt = if (held == null) Long.MAX_VALUE else SystemClock.uptimeMillis() + HOLD

    var isSwipe = false
        private set

    // The arrow a finger that holds still repeats: the one it landed on, or the one its swipe sent last.
    var repeating: DpadKey? = held
        private set

    fun untilRepeat(): Long = (repeatAt - SystemClock.uptimeMillis()).coerceAtLeast(0)

    // The finger moved: past the slop it swipes and takes the touch; it is the arrow to send once it has moved a
    // stretch since the last.
    fun follow(change: PointerInputChange): DpadKey? {
        val position = change.position
        if (!isSwipe && (position - start).getDistance() > slop) {
            isSwipe = true
            repeating = null
            repeatAt = Long.MAX_VALUE
        }
        if (!isSwipe) return null
        change.consume()
        if ((position - rest).getDistance() > slop) {
            rest = position
            holdFromNow()
        }
        val key = arrowFor(moved = position - anchor, stretch = if (repeating == null) first else further)
        if (key != null) {
            repeating = key
            anchor = position
            holdFromNow()
        }
        return key
    }

    // The finger held still long enough: the arrow to send again, and again after a while if it still holds.
    fun rested(): DpadKey? {
        repeatAt = SystemClock.uptimeMillis() + Timing.remoteRepeat.inWholeMilliseconds
        return repeating
    }

    private fun holdFromNow() {
        repeatAt = SystemClock.uptimeMillis() + HOLD
    }
}

// The key under a finger [from] the middle of the pad: OK on the disc [disc] across, the arrow of the quarter of the
// ring [ring] across that it lands on, none beside the ring.
private fun keyAt(from: Offset, ring: Float, disc: Float): DpadKey? {
    val distance = from.getDistance()
    return when {
        distance <= disc / 2 -> DpadKey.Ok
        distance <= ring / 2 -> arrowFor(moved = from, stretch = 0f)
        else -> null
    }
}

// The arrow a finger [moved] by points along, once it moved a [stretch] that way: sideways or up and down, whichever
// it moved more.
private fun arrowFor(moved: Offset, stretch: Float): DpadKey? {
    val isSideways = abs(moved.x) >= abs(moved.y)
    val along = if (isSideways) moved.x else moved.y
    return when {
        abs(along) < stretch -> null
        isSideways -> if (along > 0) DpadKey.Right else DpadKey.Left
        else -> if (along > 0) DpadKey.Down else DpadKey.Up
    }
}

private val HOLD = Timing.remoteHold.inWholeMilliseconds

// A key pressed, an arrow a swipe sent, and a key that repeats under a finger that holds it.
private val PRESS = HapticFeedbackType.VirtualKey
private val SWIPE = HapticFeedbackType.SegmentTick
private val REPEAT = HapticFeedbackType.SegmentFrequentTick
