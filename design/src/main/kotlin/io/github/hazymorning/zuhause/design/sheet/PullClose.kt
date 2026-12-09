package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.core.FloatExponentialDecaySpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes

/**
 * How a pull down closes what it moves, a sheet or a page, in pixels: let go moving down faster than [speed] a second
 * it closes, moving up as fast it stays, and let go as good as still it closes once pulled further than [distance].
 * What closes does not stop where the finger left it but goes on down at the finger's speed, at least at
 * [throwSpeed]: a sheet slowing as it fades, a page until it is gone.
 */
@Immutable
internal class PullClose(private val distance: Float, private val speed: Float, private val throwSpeed: Float) {
    /**
     * Whether letting go of what is pulled [offset] down at [velocity], downwards when positive, closes it: moving down
     * it closes, moving up it stays, and let go as good as still it closes once pulled far enough.
     */
    fun closes(offset: Float, velocity: Float): Boolean =
        when {
            velocity > speed -> true
            velocity < -speed -> false
            else -> offset > distance
        }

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

    /**
     * Moves a page let go at [offset] and [velocity] on down until it has gone its whole [height], [onMove] taking each
     * step, as whatever is let go moves ([Motion.move]).
     */
    suspend fun throwOff(offset: Float, velocity: Float, height: Float, onMove: (Float) -> Unit) {
        animate(
            initialValue = offset,
            targetValue = height,
            initialVelocity = maxOf(a = velocity, b = throwSpeed),
            animationSpec = Motion.move(visibilityThreshold = GONE),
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

// How near the end of its way, in pixels, a page that goes is gone.
private const val GONE = 1f
