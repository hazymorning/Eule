package proto

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

/** Same bound Compose foundation 1.13 uses for nested draggables (Draggable.kt, HorizontalAngleUpperBounds). */
const val SidewaysAngleDegrees = 30f

/** Tap tolerance as a multiple of the system touch slop. */
const val TapToleranceSlops = 2f

fun angleFromHorizontal(travel: Offset): Float =
    (atan2(abs(travel.y), abs(travel.x)) * 180f / PI.toFloat())

/**
 * Who owns a pointer inside one card. A hold control claims the pointer on its down (Main pass, child first), so the
 * card never turns that press into a long press.
 */
class CardPointer {
    var heldBy: PointerId? = null
}

sealed interface CardEvent {
    data object Tap : CardEvent
    data object LongPress : CardEvent
    data class Lifted(val delta: Offset) : CardEvent
    data object Dropped : CardEvent
    data object Sideways : CardEvent
}

private enum class Phase { Up, Cancelled, Timeout }

/**
 * The card's arbiter.
 * - Tap: released inside the card, never consumed by a child or a scroll container, moved at most two slops.
 * - Long press: still (within one slop) for the system long-press timeout. Afterwards the same pointer carries the
 *   card ("lifted") and every event is consumed in the Initial pass, so no child control fires on release.
 * - Sideways: reported once when sideways movement passes the tap tolerance and no child captured it (brightness hint).
 */
@Composable
fun Modifier.cardInput(
    pointer: CardPointer,
    enabled: Boolean = true,
    onEvent: (CardEvent) -> Unit,
): Modifier {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentEnabled by rememberUpdatedState(enabled)
    return pointerInput(pointer) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!currentEnabled || pointer.heldBy == down.id) return@awaitEachGesture
            val slop = viewConfiguration.touchSlop
            var travel = Offset.Zero
            var sidewaysReported = false
            var phase = Phase.Cancelled

            suspend fun AwaitPointerEventScope.track(): Phase {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return Phase.Cancelled
                    if (change.changedToUpIgnoreConsumed()) {
                        val tap = !change.isConsumed &&
                            travel.getDistance() <= slop * TapToleranceSlops &&
                            !change.isOutOfBounds(size, extendedTouchPadding)
                        return if (tap) Phase.Up else Phase.Cancelled
                    }
                    if (change.isConsumed) return Phase.Cancelled
                    travel += change.positionChangeIgnoreConsumed()
                    if (!sidewaysReported && abs(travel.x) > slop * TapToleranceSlops && angleFromHorizontal(travel) <= SidewaysAngleDegrees) {
                        sidewaysReported = true
                        currentOnEvent(CardEvent.Sideways)
                    }
                    val final = awaitPointerEvent(PointerEventPass.Final)
                    if (final.changes.any { it.id == down.id && it.isConsumed }) return Phase.Cancelled
                }
            }

            val first = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { track() }
            phase = when {
                first != null -> first
                travel.getDistance() <= slop && currentEnabled -> Phase.Timeout
                else -> track()
            }
            when (phase) {
                Phase.Up -> currentOnEvent(CardEvent.Tap)
                Phase.Cancelled -> Unit
                Phase.Timeout -> {
                    currentOnEvent(CardEvent.LongPress)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val delta = change.positionChange()
                        change.consume()
                        if (change.changedToUpIgnoreConsumed()) break
                        if (delta != Offset.Zero) currentOnEvent(CardEvent.Lifted(delta))
                    }
                    currentOnEvent(CardEvent.Dropped)
                }
            }
        }
    }
}

sealed interface BarEvent {
    data class Start(val fraction: Float, val uptimeMillis: Long) : BarEvent
    data class Move(val fraction: Float, val uptimeMillis: Long) : BarEvent
    data object End : BarEvent
}

/**
 * The brightness bar's input. It never consumes a down or an up, so a tap on the bar is the card's tap. It captures a
 * pointer only after two slops (the tap tolerance) of sideways travel within 30 degrees of horizontal; vertical or steep movement is left
 * to the scroll container. Positions are reported as fractions of the bar's width.
 */
@Composable
fun Modifier.brightnessInput(enabled: Boolean, onEvent: (BarEvent) -> Unit): Modifier {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentEnabled by rememberUpdatedState(enabled)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!currentEnabled) return@awaitEachGesture
            val slop = viewConfiguration.touchSlop
            var travel = Offset.Zero
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                if (!currentEnabled || change.changedToUpIgnoreConsumed() || change.isConsumed) return@awaitEachGesture
                travel += change.positionChange()
                if (abs(travel.x) >= slop * TapToleranceSlops && angleFromHorizontal(travel) <= SidewaysAngleDegrees) {
                    change.consume()
                    currentOnEvent(BarEvent.Start((change.position.x / size.width).coerceIn(0f, 1f), change.uptimeMillis))
                    break
                }
                val final = awaitPointerEvent(PointerEventPass.Final)
                if (final.changes.any { it.id == down.id && it.isConsumed }) return@awaitEachGesture
            }
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.changedToUpIgnoreConsumed()) {
                    change.consume()
                    break
                }
                if (change.positionChange() != Offset.Zero) {
                    change.consume()
                    currentOnEvent(BarEvent.Move((change.position.x / size.width).coerceIn(0f, 1f), change.uptimeMillis))
                }
            }
            currentOnEvent(BarEvent.End)
        }
    }
}

sealed interface HoldEvent {
    data class Pressed(val uptimeMillis: Long) : HoldEvent
    data object Completed : HoldEvent
    data object Released : HoldEvent
    data object Cancelled : HoldEvent
}

/**
 * The hold control's input: progress from touch-down, completion after [durationMillis] of stillness, release or one
 * slop of travel cancels. It claims the pointer for the card on its down, and never consumes movement, so a scroll
 * that starts on it still scrolls.
 */
@Composable
fun Modifier.holdInput(pointer: CardPointer, enabled: Boolean, durationMillis: Long, onEvent: (HoldEvent) -> Unit): Modifier {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentDuration by rememberUpdatedState(durationMillis)
    val claimed = remember { pointer }
    return pointerInput(claimed) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!currentEnabled) return@awaitEachGesture
            claimed.heldBy = down.id
            currentOnEvent(HoldEvent.Pressed(down.uptimeMillis))
            val slop = viewConfiguration.touchSlop
            var travel = Offset.Zero
            val early = withTimeoutOrNull(currentDuration) {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull HoldEvent.Cancelled
                    if (change.changedToUpIgnoreConsumed()) return@withTimeoutOrNull HoldEvent.Released
                    travel += change.positionChangeIgnoreConsumed()
                    if (travel.getDistance() > slop || change.isConsumed) return@withTimeoutOrNull HoldEvent.Cancelled
                    val final = awaitPointerEvent(PointerEventPass.Final)
                    if (final.changes.any { it.id == down.id && it.isConsumed }) return@withTimeoutOrNull HoldEvent.Cancelled
                }
                @Suppress("UNREACHABLE_CODE") HoldEvent.Cancelled
            }
            if (early == null) {
                currentOnEvent(HoldEvent.Completed)
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    if (change.changedToUpIgnoreConsumed()) break
                }
            } else {
                currentOnEvent(early)
            }
            claimed.heldBy = null
        }
    }
}
