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
import io.github.hazymorning.zuhause.design.theme.Sizes

/**
 * The touches of a grid's cards, watched before the cards see them: a long press picks a card up, opening edit mode
 * first with a haptic tick; in edit mode a touch on the grip picks it up at once and a tap opens its sheet. A touch
 * that moves away first is a scroll and stays the list's. In a grid whose order stays, a long press is left to whatever
 * opens edit mode around it. Where the grid [isGripOnly], as a room on Lights holds its lights, only a touch on an
 * item's grip in edit mode is the grid's; every other touch is left to the cards the item holds.
 */
@Composable
internal fun <K : Any> Modifier.reorderGestures(
    state: ReorderState<K>,
    edit: GridEdit<K>,
    isGripOnly: Boolean,
): Modifier {
    val haptics = LocalHapticFeedback.current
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
                    !gripOnly || gesture.isEditing && state.isOnGrip(item, down.position, zone, heading)
                }
            val canMove = gesture.actions.onMove != null
            if (key != null) {
                if (canMove) GridTouches.take(down.id)
                try {
                    touch(gesture = Gesture(down = down, key = key, edit = gesture), state = state, zone = zone) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                } finally {
                    if (canMove) GridTouches.release(down.id)
                }
            }
        }
    }
}

// One touch on one card of a grid, with what the grid did when it began.
private data class Gesture<K : Any>(val down: PointerInputChange, val key: K, val edit: GridEdit<K>)

// A tap opens the card's sheet in edit mode; a long press, or there a touch on the grip, picks the card up, with
// [onPickUp] and opening edit mode on the way, and records where it is set down. A [zone] wide corner is the grip.
private suspend fun <K : Any> AwaitPointerEventScope.touch(
    gesture: Gesture<K>,
    state: ReorderState<K>,
    zone: Float,
    onPickUp: () -> Unit,
) {
    val (down, key, edit) = gesture
    val onMove = edit.actions.onMove
    val isGrip = edit.isEditing && onMove != null && state.isOnGrip(key, down.position, zone)
    val press = if (isGrip) Press.Long else awaitPress(down)
    if (press == Press.Tap && edit.isEditing) edit.actions.onTap(key)
    if (press == Press.Long && onMove != null && down.id !in HeldTouches) {
        onPickUp()
        if (!edit.isEditing) edit.bar.onEdit()
        drag(down, key, state)?.let { (before, after) -> onMove(key, before, after) }
    }
}

// Moves the picked up card with the finger until it lifts, taking every change on the way; the cards it was set down
// between, or null where it stayed.
private suspend fun <K : Any> AwaitPointerEventScope.drag(
    down: PointerInputChange,
    key: K,
    state: ReorderState<K>,
): Pair<K?, K?>? {
    state.pickUp(key, down.position)
    var isHeld = true
    try {
        while (isHeld) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { it.consume() }
            val change = event.changes.find { it.id == down.id }
            if (change == null || !change.pressed) isHeld = false else state.dragTo(change.position)
        }
    } finally {
        if (isHeld) state.cancel()
    }
    return state.drop()
}
