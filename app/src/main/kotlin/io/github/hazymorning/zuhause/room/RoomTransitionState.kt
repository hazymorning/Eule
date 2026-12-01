package io.github.hazymorning.zuhause.room

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import io.github.hazymorning.zuhause.design.Motion
import kotlinx.coroutines.flow.first

/**
 * The progress of one room's transition (room transition decision 5.1): 0 is the card on the scene beneath, 1 the
 * room at rest. A spring drives it, and the back gesture moves it directly.
 */
@Stable
class RoomTransitionState(initial: Float) {
    private val animatable = Animatable(initial).apply { updateBounds(lowerBound = 0f, upperBound = 1f) }

    val progress: Float get() = animatable.value

    /** Its target is 1. */
    var isOpen: Boolean by mutableStateOf(initial == 1f)
        private set

    /** What the room's content shows at this progress: nothing at first, all of it at rest. */
    val contentAlpha: Float get() = Motion.roomContentFade.valueAt(progress)

    suspend fun open() {
        isOpen = true
        animatable.animateTo(targetValue = 1f, animationSpec = Motion.roomTransition)
    }

    suspend fun close() {
        isOpen = false
        animatable.animateTo(targetValue = 0f, animationSpec = Motion.roomTransition)
    }

    /** The back gesture holds the room at [progress]. */
    suspend fun follow(progress: Float) {
        animatable.stop()
        animatable.snapTo(progress)
    }

    suspend fun awaitClosed() {
        snapshotFlow { !isOpen && progress == 0f && !animatable.isRunning }.first { it }
    }
}
