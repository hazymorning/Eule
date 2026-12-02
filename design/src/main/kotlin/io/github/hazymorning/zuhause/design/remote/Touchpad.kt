package io.github.hazymorning.zuhause.design.remote

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlin.math.abs

/**
 * The D-pad's area as a touchpad, as Google TV's remote has one: a swipe sends one arrow ([onSwipe]), a long swipe one
 * more for each further stretch, and a finger that rests after a swipe repeats its arrow until it lifts or moves on. A
 * tap that no key took is OK ([onTap]). Once the finger moves, the swipe takes the touch from the key it began on and
 * from the list around the pad.
 */
@Composable
internal fun Modifier.touchpad(onSwipe: (DpadKey) -> Unit, onTap: () -> Unit): Modifier {
    val swiped by rememberUpdatedState(onSwipe)
    val tapped by rememberUpdatedState(onTap)
    return pointerInput(Unit) {
        val slop = viewConfiguration.touchSlop
        val first = Sizes.touchpadSwipe.toPx()
        val further = Sizes.touchpadStep.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val stroke = Stroke(start = down.position, slop = slop, first = first, further = further)
            var lift: PointerInputChange? = null
            var isGone = false
            while (lift == null && !isGone) {
                val event = awaitEvent(stroke)
                val change = event?.run { changes.firstOrNull { it.id == down.id } }
                when {
                    event == null -> stroke.rested()?.let(swiped)
                    change == null -> isGone = true
                    !change.pressed -> lift = change
                    else -> stroke.follow(change)?.let(swiped)
                }
            }
            if (lift != null && !stroke.isSwipe && !lift.isConsumed) tapped()
        }
    }
}

// The next event, or null once the finger has rested long enough to repeat the arrow it sent.
private suspend fun AwaitPointerEventScope.awaitEvent(stroke: Stroke): PointerEvent? =
    if (stroke.sent == null) awaitPointerEvent() else withTimeoutOrNull(stroke.untilRepeat()) { awaitPointerEvent() }

// One touch on the pad: where the next arrow's stretch starts, where the finger rests, and the arrow it sent last. A
// finger that moves past [slop] swipes rather than taps; its first arrow takes a [first] stretch, each more [further].
private class Stroke(
    private val start: Offset,
    private val slop: Float,
    private val first: Float,
    private val further: Float,
) {
    private var anchor = start
    private var rest = start
    private var repeatAt = Long.MAX_VALUE

    var isSwipe = false
        private set

    var sent: DpadKey? = null
        private set

    fun untilRepeat(): Long = (repeatAt - SystemClock.uptimeMillis()).coerceAtLeast(0)

    // The finger moved: a swipe takes the touch; it is the arrow to send once it has moved a stretch since the last.
    fun follow(change: PointerInputChange): DpadKey? {
        val position = change.position
        isSwipe = isSwipe || (position - start).getDistance() > slop
        if (isSwipe) change.consume()
        if ((position - rest).getDistance() > slop) {
            rest = position
            holdFromNow()
        }
        val key = arrowFor(moved = position - anchor, stretch = if (sent == null) first else further)
        if (key != null) {
            sent = key
            anchor = position
            holdFromNow()
        }
        return key
    }

    // The finger rested long enough: the arrow to send again, and again after a while if it still rests.
    fun rested(): DpadKey? {
        repeatAt = SystemClock.uptimeMillis() + Timing.touchpadRepeat.inWholeMilliseconds
        return sent
    }

    private fun holdFromNow() {
        repeatAt = SystemClock.uptimeMillis() + Timing.touchpadHold.inWholeMilliseconds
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
