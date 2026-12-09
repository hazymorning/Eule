package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.Timing

/**
 * A key that a tap presses once and a finger that holds it presses again and again: after [Timing.remoteHold], then
 * every [Timing.remoteRepeat], until it lifts, slides off or scrolls the list. [onPress] is told whether a press
 * repeats; a press is felt as a key, a repeat as a light tick. [onPressed] tells whether a finger holds it down. Its
 * touches are held, so that holding it is never taken for a long press on what lies around it.
 */
@Composable
internal fun Modifier.repeatingKey(
    description: String,
    onPress: (isRepeat: Boolean) -> Unit,
    onPressed: (Boolean) -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val pressing by rememberUpdatedState(onPress)
    val pressed by rememberUpdatedState(onPressed)
    val send = { isRepeat: Boolean ->
        haptics.performHapticFeedback(
            if (isRepeat) HapticFeedbackType.SegmentFrequentTick else HapticFeedbackType.VirtualKey,
        )
        pressing(isRepeat)
    }
    return semantics {
        contentDescription = description
        role = Role.Button
        onClick {
            send(false)
            true
        }
    }
        .heldTouch()
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()
                pressed(true)
                var count = 0
                try {
                    val lift =
                        holding {
                            send(count > 0)
                            count++
                        }.lift
                    if (lift != null && count == 0) {
                        lift.consume()
                        send(false)
                    }
                } finally {
                    pressed(false)
                }
            }
        }
}

// Waits while a finger holds a key, [onRepeat] after the hold and then at each repeat; how the touch ended.
private suspend fun AwaitPointerEventScope.holding(onRepeat: () -> Unit): End {
    var wait = Timing.remoteHold.inWholeMilliseconds
    while (true) {
        withTimeoutOrNull(wait) { End(waitForUpOrCancellation()) }?.let { return it }
        onRepeat()
        wait = Timing.remoteRepeat.inWholeMilliseconds
    }
}

// How a touch on a key ended: lifted on it, or, without [lift], taken by a scroll or slid off it.
private class End(val lift: PointerInputChange?)
