package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.core.FloatExponentialDecaySpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import io.github.hazymorning.zuhause.design.theme.Sizes

/**
 * How a pull down closes what it moves, a sheet or a page that closes as one, in pixels: let go pulled further than
 * [distance], or faster than [speed] a second, it closes, and does not stop where the finger left it but flies on down
 * at the finger's speed, at least at [throwSpeed], slowing as it fades.
 */
@Immutable
internal class PullClose(private val distance: Float, private val speed: Float, private val throwSpeed: Float) {
    /** Whether letting go of what is pulled [offset] down at [velocity], downwards when positive, closes it. */
    fun closes(offset: Float, velocity: Float): Boolean = offset > distance || velocity > speed

    /** How far towards closing a pull [offset] down has come, from 0 to 1. */
    fun share(offset: Float): Float = (offset / distance).coerceIn(minimumValue = 0f, maximumValue = 1f)

    /** Moves what was let go at [offset] and [velocity] on down as it closes, [onMove] taking each step. */
    suspend fun throwOn(offset: Float, velocity: Float, onMove: (Float) -> Unit) {
        animateDecay(
            initialValue = offset,
            initialVelocity = maxOf(a = velocity, b = throwSpeed),
            animationSpec = FloatExponentialDecaySpec(),
        ) { value, _ -> onMove(value) }
    }
}

/** The one [PullClose] of the app's sheets and pages. */
@Composable
internal fun rememberPullClose(): PullClose {
    val density = LocalDensity.current
    return remember(density) {
        with(density) {
            PullClose(
                distance = Sizes.sheetPullToClose.toPx(),
                speed = Sizes.sheetFlingToClose.toPx(),
                throwSpeed = Sizes.sheetThrow.toPx(),
            )
        }
    }
}
