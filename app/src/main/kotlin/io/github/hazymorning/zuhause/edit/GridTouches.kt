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
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.hazymorning.zuhause.design.control.HeldTouches

/** The touches that landed on a card or room a grid can move: a long press there picks it up, the grid's own way. */
internal object GridTouches {
    private val taken = mutableSetOf<PointerId>()

    operator fun contains(touch: PointerId): Boolean = touch in taken

    fun take(touch: PointerId) {
        taken += touch
    }

    fun release(touch: PointerId) {
        taken -= touch
    }
}

/**
 * A long press anywhere here opens edit mode with a haptic tick, unless it lands on a surface that holds its touches,
 * such as a lock's hold button, or on a card that a grid picks up instead. Nothing else sees the rest of that touch.
 */
@Composable
fun Modifier.longPressToEdit(isEditing: Boolean, onEdit: () -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    val editing by rememberUpdatedState(isEditing)
    val edit by rememberUpdatedState(onEdit)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val isLongPress = !editing && awaitPress(down) == Press.Long
            if (isLongPress && down.id !in HeldTouches && down.id !in GridTouches) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                edit()
                consumeUntilUp()
            }
        }
    }
}

/** Takes every change until the last finger lifts, so that nothing below acts on a touch already used. */
internal suspend fun AwaitPointerEventScope.consumeUntilUp() {
    do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}
