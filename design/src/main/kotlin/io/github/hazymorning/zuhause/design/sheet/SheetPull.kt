package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.core.animate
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
 * A sheet pulled down by the finger: what its content does not scroll downwards moves the sheet [offset] down, an
 * upward drag first lifts it back, and on letting go it closes ([onClose]) when pulled far or flung fast enough, or
 * glides back up.
 */
@Stable
internal class SheetPull(closeDistance: Float, closeSpeed: Float, onClose: () -> Unit) {
    // Written by the connection below; a private setter would cost a synthetic accessor.
    var offset: Float by mutableFloatStateOf(0f)

    val connection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y >= 0f || offset <= 0f) return Offset.Zero
                val lifted = maxOf(a = available.y, b = -offset)
                offset += lifted
                return Offset(x = 0f, y = lifted)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                offset += available.y
                return Offset(x = 0f, y = available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset <= 0f) return Velocity.Zero
                if (offset > closeDistance || available.y > closeSpeed) {
                    onClose()
                } else {
                    animate(initialValue = offset, targetValue = 0f, animationSpec = Motion.arrive()) { value, _ ->
                        offset = value
                    }
                }
                return available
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
                onClose = { close() },
            )
        }
    }
}
