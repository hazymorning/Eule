package io.github.hazymorning.zuhause.design

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween

/**
 * Durations, easings and springs of every transition (foundations 12.2). Each is a function, so
 * that one token animates any value type. With "Remove animations" each finishes in the next frame.
 */
public object Motion {
    public fun <T> pressIn(): FiniteAnimationSpec<T> = tween(durationMillis = 90, easing = Easings.decelerate)

    public fun <T> pressOut(): FiniteAnimationSpec<T> = tween(durationMillis = 150, easing = Easings.standard)

    public fun <T> stateChange(): FiniteAnimationSpec<T> = tween(durationMillis = 160, easing = Easings.standard)

    public fun <T> backdropCrossfade(): FiniteAnimationSpec<T> = tween(durationMillis = 160, easing = Easings.standard)

    public fun <T> fade(): FiniteAnimationSpec<T> = tween(durationMillis = 150, easing = Easings.standard)

    /** One full turn of the pending ring's arc, repeated. */
    public fun <T> pendingSpin(): InfiniteRepeatableSpec<T> =
        infiniteRepeatable(tween(durationMillis = 1000, easing = Easings.linear), RepeatMode.Restart)

    public fun <T> holdDrain(): FiniteAnimationSpec<T> = tween(durationMillis = 200, easing = Easings.linear)
}
