package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.core.FloatExponentialDecaySpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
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
 * fast enough, or glides back into place. A sheet let go to close does not stop where the finger left it: it flies on
 * down at the finger's speed, at least at [throwSpeed], slowing as it fades, and takes no further pull.
 */
@Stable
internal class SheetPull(
    private val closeDistance: Float,
    private val closeSpeed: Float,
    private val throwSpeed: Float,
    private val onClose: () -> Unit,
) {
    // Written by the drag and the connection below; a private setter would cost a synthetic accessor.
    var offset: Float by mutableFloatStateOf(0f)

    // Let go to close: the sheet flies on by itself.
    private var isThrown = false

    /** How far towards closing the sheet is pulled, from 0 to 1. */
    val share: Float
        get() = (offset / closeDistance).coerceIn(minimumValue = 0f, maximumValue = 1f)

    /** A drag on the sheet's head, which has nothing to scroll. */
    val drag: DraggableState = DraggableState { delta -> if (!isThrown) offset = maxOf(a = 0f, b = offset + delta) }

    val connection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isThrown || source != NestedScrollSource.UserInput || available.y >= 0f || offset <= 0f) {
                    return Offset.Zero
                }
                val lifted = maxOf(a = available.y, b = -offset)
                offset += lifted
                return Offset(x = 0f, y = lifted)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (isThrown || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                offset += available.y
                return Offset(x = 0f, y = available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset <= 0f) return Velocity.Zero
                release(available.y)
                return available
            }
        }

    /** The finger let go at [velocity], downwards when positive. */
    suspend fun release(velocity: Float) {
        if (isThrown) return
        if (offset > closeDistance || velocity > closeSpeed) {
            isThrown = true
            onClose()
            animateDecay(
                initialValue = offset,
                initialVelocity = maxOf(a = velocity, b = throwSpeed),
                animationSpec = FloatExponentialDecaySpec(),
            ) { value, _ -> offset = value }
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
internal fun rememberSheetPull(onClose: () -> Unit): SheetPull {
    val density = LocalDensity.current
    val close by rememberUpdatedState(onClose)
    return remember(density) {
        with(density) {
            SheetPull(
                closeDistance = Sizes.sheetPullToClose.toPx(),
                closeSpeed = Sizes.sheetFlingToClose.toPx(),
                throwSpeed = Sizes.sheetThrow.toPx(),
                onClose = { close() },
            )
        }
    }
}
