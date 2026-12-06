package io.github.hazymorning.zuhause.edit

import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import kotlinx.coroutines.withTimeoutOrNull

/** How a touch went before the long press would have been reached. */
internal enum class Press {
    /** Lifted where it went down. */
    Tap,

    /** Held still for a long press. */
    Long,

    /** Moved away, as a scroll does, or joined by a second finger. */
    Moved,
}

/** How the touch that went [down] goes until the long-press timeout, watched before anything below sees it. */
internal suspend fun AwaitPointerEventScope.awaitPress(down: PointerInputChange): Press =
    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var press: Press? = null
        while (press == null) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.find { it.id == down.id }
            press =
                when {
                    change == null || event.changes.size > 1 || change.isConsumed -> Press.Moved
                    !change.pressed -> Press.Tap
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop -> Press.Moved
                    else -> null
                }
        }
        press
    } ?: Press.Long

/**
 * How a touch on a grip goes: it picks up what it moves as soon as it moves, or once it has been held as long as a long
 * press; lifted before either, it is a tap. The list under it never scrolls by a touch on a grip.
 */
internal suspend fun AwaitPointerEventScope.awaitGrip(down: PointerInputChange): Press =
    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var press: Press? = null
        while (press == null) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.find { it.id == down.id }
            press =
                when {
                    change == null || !change.pressed -> Press.Tap
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop -> Press.Long
                    else -> null
                }
            change?.takeIf { it.pressed }?.consume()
        }
        press
    } ?: Press.Long
