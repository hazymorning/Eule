package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntSize
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

public object Motion {
    /** How far a pressed card or button sinks. */
    public val pressScale: Float = 0.97f

    /** A part folding out or in, such as the slider of a light that comes on. */
    public val fold: FiniteAnimationSpec<IntSize> =
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)

    /** How long a protected slider must be held before it drags. */
    public val protectHold: Duration = 260.milliseconds

    /** How long a lock's hold button must be held. */
    public val lockHold: Duration = 1000.milliseconds

    /** How long the hint of a protected slider stays after a short touch. */
    public val hintDuration: Duration = 1600.milliseconds

    /** One turn of the pending ring. */
    public val pendingTurn: Int = 900

    /** A press and its release: quick, with a trace of bounce. */
    public fun <T> press(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    /** A colour or state change on a card. */
    public fun <T> state(): FiniteAnimationSpec<T> = spring(stiffness = Spring.StiffnessMediumLow)

    /** Fading content in and out: the 180 to 220 ms of the reference. */
    public fun <T> fade(): FiniteAnimationSpec<T> = tween(durationMillis = 200)
}
