package io.github.hazymorning.zuhause.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

/** The cubic Bézier curves of every [Motion] tween (foundations 12.2). */
public object Easings {
    /** Anything that starts and ends on screen. */
    public val standard: Easing = CubicBezierEasing(a = 0.4f, b = 0f, c = 0.2f, d = 1f)

    /** Entering: press in, pick-up. */
    public val decelerate: Easing = CubicBezierEasing(a = 0f, b = 0f, c = 0.2f, d = 1f)

    /** Leaving: the outgoing screen. */
    public val accelerate: Easing = CubicBezierEasing(a = 0.4f, b = 0f, c = 1f, d = 1f)

    /** Time shown as progress: hold drain, pending ring. */
    public val linear: Easing = CubicBezierEasing(a = 0f, b = 0f, c = 1f, d = 1f)
}
