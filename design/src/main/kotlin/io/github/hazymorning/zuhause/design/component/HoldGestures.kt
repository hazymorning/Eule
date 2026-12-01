package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * The hold detector (components 0.3.5): it waits for a down even if another element has taken it,
 * and ends on a move past the touch slop, a consumed event (a scroll), an up or a second finger,
 * or completes when the hold's time is up. After completion the rest of the touch is consumed, so
 * the release is no tap.
 */
internal suspend fun PointerInputScope.detectHolds(state: HoldState) =
    coroutineScope {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val press = PressInteraction.Press(down.position)
            state.interactionSource?.tryEmit(press)
            val frames = launch { state.follow(downMillis = down.uptimeMillis, press = press) }
            val end = withTimeoutOrNull(state.holdMillis) { awaitHoldEnd(down = down, state = state) }
            frames.cancel()
            when {
                end == null -> {
                    launch { state.complete() }
                    consumeUntilUp()
                }

                !end.wasHolding -> {
                    launch { state.endPress(press = press, isTap = end.isTap) }
                }

                else -> {
                    launch { state.drain() }
                    if (end.isTap) state.onExplain()
                }
            }
        }
    }

/** How a hold ended before its time was up. */
internal data class HoldEnd(val isTap: Boolean, val wasHolding: Boolean)

private suspend fun AwaitPointerEventScope.awaitHoldEnd(down: PointerInputChange, state: HoldState): HoldEnd {
    var travel = 0f
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Main)
        val change = event.changes.firstOrNull { it.id == down.id }
        travel += change?.run { positionChange().getDistance() } ?: 0f
        val isTap = change != null && !change.pressed && !change.isConsumed
        val isOther =
            change == null ||
                change.isConsumed ||
                event.changes.count { it.pressed } > 1 ||
                travel > viewConfiguration.touchSlop
        if (isTap || isOther || !change.pressed) {
            // A release after the reveal explains here, so the surface's tap must not fire too.
            if (isTap && state.isHolding) change.consume()
            return HoldEnd(isTap = isTap, wasHolding = state.isHolding)
        }
    }
}

private suspend fun AwaitPointerEventScope.consumeUntilUp() {
    do {
        val event = awaitPointerEvent()
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}
