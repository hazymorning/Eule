package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Motion
import kotlinx.coroutines.launch

/**
 * The child lock of locks: the action runs only after a hold of `Motion.lockHold`, while [progress]
 * fills from 0 to 1; letting go earlier springs it back. TalkBack offers it as a long press.
 */
@Composable
internal fun Modifier.holdToRun(progress: Animatable<Float, *>, description: String, onHeld: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val held by rememberUpdatedState(onHeld)
    return semantics {
        contentDescription = description
        role = Role.Button
        onLongClick(label = description) {
            held()
            true
        }
    }.heldTouch().pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown()
            val fill =
                scope.launch {
                    progress.animateTo(1f, tween(Motion.lockHold.inWholeMilliseconds.toInt(), easing = LinearEasing))
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    held()
                }
            waitForUpOrCancellation()
            fill.cancel()
            scope.launch { progress.animateTo(0f, Motion.press()) }
        }
    }
}

@Composable
internal fun rememberHoldProgress(): Animatable<Float, *> = remember { Animatable(0f) }
