package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.hazymorning.zuhause.design.control.HeldTouches
import io.github.hazymorning.zuhause.design.edit.LocalRemoveTarget
import io.github.hazymorning.zuhause.design.edit.RemoveTarget
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The touches of a grid's cards in edit mode, watched before the cards see them: a long press picks a card up with a
 * haptic tick, a touch on its grip at once, and a tap does what the grid says, such as opening the card's sheet. A
 * card picked up follows the finger; where the grid can take cards off their page, the edit bar offers itself for
 * that while the card is held ([RemoveTarget]), and a card let go on it is taken off. A touch that moves away first
 * is a scroll and stays the list's. Outside edit mode every touch is the cards' own: a long press there opens nothing,
 * as edit mode is opened in Settings. Where the grid [isGripOnly], as a room on Lights holds its lights, only a touch
 * on an item's grip is the grid's; every other touch is left to the cards the item holds.
 */
@Composable
internal fun <K : Any> Modifier.reorderGestures(
    state: ReorderState<K>,
    edit: GridEdit<K>,
    isGripOnly: Boolean,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val target = LocalRemoveTarget.current
    val current by rememberUpdatedState(edit)
    val gripOnly by rememberUpdatedState(isGripOnly)
    return pointerInput(state) {
        val zone = Sizes.gripZone.toPx()
        // An item that holds cards has its grip on its heading's line, so its corner ends above the cards.
        val heading = Sizes.action.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val gesture = current
            val key =
                state.itemAt(down.position)?.takeIf { item ->
                    gesture.isEditing && (!gripOnly || state.isOnGrip(item, down.position, zone, heading))
                }
            if (key != null) {
                val touched = Gesture(down = down, key = key, edit = gesture, target = target)
                touch(gesture = touched, state = state, zone = zone) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }
}

// One touch on one card of a grid, with what the grid did when it began and where a card is set down to take it off.
private data class Gesture<K : Any>(
    val down: PointerInputChange,
    val key: K,
    val edit: GridEdit<K>,
    val target: RemoveTarget,
)

// A tap does what the grid says; a long press, or a touch on the grip, picks the card up, with [onPickUp], and
// records where it is set down: on the edit bar it is taken off its page, anywhere else moved. A [zone] wide corner is
// the grip.
private suspend fun <K : Any> AwaitPointerEventScope.touch(
    gesture: Gesture<K>,
    state: ReorderState<K>,
    zone: Float,
    onPickUp: () -> Unit,
) {
    val (down, key, edit, target) = gesture
    val onMove = edit.actions.onMove
    val onRemove = edit.actions.onRemove
    val isHeld = onMove != null || onRemove != null
    val isGrip = isHeld && edit.hasGrips && state.isOnGrip(key, down.position, zone)
    val press = if (isGrip) awaitGrip(down) else awaitPress(down)
    if (press == Press.Tap) edit.actions.onTap(key)
    if (press == Press.Long && isHeld && down.id !in HeldTouches) {
        onPickUp()
        if (onRemove != null) target.offer()
        val isSetDown: Boolean
        try {
            drag(gesture, state)
        } finally {
            // The bar's offer ends with the touch, however it ends.
            isSetDown = target.end()
        }
        if (isSetDown && onRemove != null) {
            state.take { onRemove(key) }
        } else {
            state.drop()?.let { (before, after) -> onMove?.invoke(key, before, after) }
        }
    }
}

// A touch on a grip picks the card up as soon as it moves, or once it has been held as long as a long press; lifted
// before either, it is a tap on the card. The list under the card never scrolls by a touch on its grip.
private suspend fun AwaitPointerEventScope.awaitGrip(down: PointerInputChange): Press =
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

// Moves the picked up card with the finger until it lifts, taking every change on the way and telling the edit bar
// where the finger and the card are. A touch that breaks off puts the card back.
private suspend fun <K : Any> AwaitPointerEventScope.drag(gesture: Gesture<K>, state: ReorderState<K>) {
    val down = gesture.down
    state.pickUp(key = gesture.key, at = down.position, isFree = gesture.edit.actions.onRemove != null)
    var isHeld = true
    try {
        while (isHeld) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { it.consume() }
            val change = event.changes.find { it.id == down.id }
            if (change == null || !change.pressed) {
                isHeld = false
            } else {
                state.dragTo(change.position)
                gesture.target.moveTo(finger = state.pointerInWindow, middle = state.middleInWindow)
                state.leave(isOver = gesture.target.isOver)
            }
        }
    } finally {
        if (isHeld) state.cancel()
    }
}
