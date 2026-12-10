package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes

/**
 * A sheet pulled down by the finger, by its head or by what its content does not scroll downwards: the pull moves it
 * [offset] down, an upward drag first lifts it back, and on letting go it closes ([onClose]) when pulled far or flung
 * fast enough, flying on down as it fades and taking no further pull, or glides back into place ([closing]). A pull up
 * where it stands, by its head or past the end of what its content scrolls, unfolds what it holds further ([onLift])
 * once it has come [liftDistance] in pixels.
 */
@Stable
internal class SheetPull(
    private val closing: PullClose,
    private val liftDistance: Float,
    private val onClose: () -> Unit,
    private val onLift: () -> Unit,
) {
    // Written by the drag and the connection below; a private setter would cost a synthetic accessor.
    var offset: Float by mutableFloatStateOf(0f)

    // Let go to close: the sheet flies on by itself.
    private var isThrown = false

    // How far the finger has pulled the sheet up where it stands since it came down, in pixels.
    private var lifted = 0f

    /** How far towards closing the sheet is pulled, from 0 to 1. */
    val share: Float
        get() = closing.share(offset)

    /** A drag on the sheet's head, which has nothing to scroll. */
    val drag: DraggableState =
        DraggableState { delta ->
            if (isThrown) return@DraggableState
            if (delta < 0f && offset <= 0f) lift(-delta) else offset = maxOf(a = 0f, b = offset + delta)
        }

    // A pull up where the sheet stands: once it has come far enough, it unfolds the sheet, once per touch.
    private fun lift(by: Float) {
        if (lifted >= liftDistance) return
        lifted += by
        if (lifted >= liftDistance) onLift()
    }

    val connection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isThrown || source != NestedScrollSource.UserInput || available.y >= 0f || offset <= 0f) {
                    return Offset.Zero
                }
                val back = maxOf(a = available.y, b = -offset)
                offset += back
                return Offset(x = 0f, y = back)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (isThrown || source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                // Up past the end of what scrolls, the pull unfolds the sheet and leaves the content its stretch.
                if (available.y < 0f) {
                    lift(-available.y)
                    return Offset.Zero
                }
                offset += available.y
                return Offset(x = 0f, y = available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                lifted = 0f
                if (offset <= 0f) return Velocity.Zero
                release(available.y)
                return available
            }
        }

    /** The finger let go at [velocity], downwards when positive. */
    suspend fun release(velocity: Float) {
        lifted = 0f
        if (isThrown) return
        if (closing.closes(offset, velocity)) {
            isThrown = true
            onClose()
            closing.throwOn(offset, velocity) { offset = it }
        } else {
            // Short of closing, it goes back as whatever is let go moves, from the speed the finger left it at.
            animate(
                initialValue = offset,
                targetValue = 0f,
                initialVelocity = velocity,
                animationSpec = Motion.move(),
            ) { value, _ -> offset = value }
        }
    }
}

@Composable
internal fun rememberSheetPull(onClose: () -> Unit, onLift: () -> Unit): SheetPull {
    val closing = rememberPullClose()
    val close by rememberUpdatedState(onClose)
    val lift by rememberUpdatedState(onLift)
    val distance = with(LocalDensity.current) { Sizes.sheetPullToUnfold.toPx() }
    return remember(closing, distance) {
        SheetPull(closing = closing, liftDistance = distance, onClose = { close() }, onLift = { lift() })
    }
}
