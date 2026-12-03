package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput

/**
 * The touches that a surface which takes its time over a touch holds: a lock's hold button, a slider. A long press
 * elsewhere on a card picks the card up in edit mode; one on these stays the surface's.
 */
public object HeldTouches {
    private val held = mutableSetOf<PointerId>()

    public operator fun contains(touch: PointerId): Boolean = touch in held

    internal fun add(touch: PointerId) {
        held += touch
    }

    internal fun remove(touch: PointerId) {
        held -= touch
    }
}

/** Counts every touch that lands here among the [HeldTouches] until it lifts. */
internal fun Modifier.heldTouch(): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            HeldTouches.add(down.id)
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                HeldTouches.remove(down.id)
            }
        }
    }
