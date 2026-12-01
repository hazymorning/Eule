package io.github.hazymorning.zuhause.design

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Durations, easings and springs of every transition (foundations 12.2). Each spec is a function, so
 * that one token animates any value type. With "Remove animations" each finishes in the next frame.
 * The room transition's parts are [ProgressRamp]s of its one progress.
 */
@Suppress("TooManyFunctions") // One function per transition token (foundations 12.2).
public object Motion {
    /** The room transition's progress (12.4); the upper bound of 1 cuts its slight overshoot. */
    public val roomTransition: SpringSpec<Float> =
        spring(dampingRatio = 0.9f, stiffness = 200f, visibilityThreshold = 0.001f)

    /** The back gesture's release velocity, in progress per second, is clamped to [−this, 0]. */
    public val roomReleaseVelocityLimit: Float = 8f

    /** The room's content alpha; input passes from content alpha 0.5. */
    public val roomContentFade: ProgressRamp = ProgressRamp(start = 0.55f, end = 1f, easing = Easings.linear)

    /** The content alpha from which touches reach an opening room; before it, none of its controls may fire unseen. */
    public val roomInputAlpha: Float = 0.5f

    /** The room's content rises by this as it fades in. */
    public val roomContentRise: Dp = 24.dp

    /** The card's sharp picture and its scrim fading out over the room's backdrop: alpha 1 − this. */
    public val roomImageSettle: ProgressRamp = ProgressRamp(start = 0.3f, end = 1f, easing = smoothstep)

    /** The card foreground fading out: alpha 1 − this. */
    public val roomCardForegroundFade: ProgressRamp = ProgressRamp(start = 0f, end = 0.2f, easing = smoothstep)

    /** The header's name fading in, and a card-style copy out, when their line breaks differ. */
    public val roomNameCrossfade: ProgressRamp = ProgressRamp(start = 0.1f, end = 0.5f, easing = smoothstep)

    /** Where the name and the room-light icon switch colour when their polarity differs. */
    public val roomNameFlip: Float = 0.5f

    /** The scale of the scene beneath at full progress. */
    public val homeRecede: Float = 0.98f

    /** With no card to grow from, the outline starts inset by this share of the window on each side. */
    public val roomFallbackInset: Float = 0.04f

    /** With no card to grow from, the outline fades in over this. */
    public val roomFallbackFade: ProgressRamp = ProgressRamp(start = 0f, end = 0.3f, easing = smoothstep)

    public fun <T> pressIn(): FiniteAnimationSpec<T> = tween(durationMillis = 90, easing = Easings.decelerate)

    public fun <T> pressOut(): FiniteAnimationSpec<T> = tween(durationMillis = 150, easing = Easings.standard)

    public fun <T> stateChange(): FiniteAnimationSpec<T> = tween(durationMillis = 160, easing = Easings.standard)

    public fun <T> backdropCrossfade(): FiniteAnimationSpec<T> = tween(durationMillis = 160, easing = Easings.standard)

    public fun <T> fade(): FiniteAnimationSpec<T> = tween(durationMillis = 150, easing = Easings.standard)

    /** One full turn of the pending ring's arc, repeated. */
    public fun <T> pendingSpin(): InfiniteRepeatableSpec<T> =
        infiniteRepeatable(tween(durationMillis = 1000, easing = Easings.linear), RepeatMode.Restart)

    /** A sheet rising and settling after a drag; a sheet's height when its content changes. */
    public fun <T> sheet(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 500f)

    /** A sheet leaving; the sheet scrim. */
    public fun <T> sheetEffects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)

    public fun <T> editEnter(): FiniteAnimationSpec<T> = tween(durationMillis = 200, easing = Easings.standard)

    /** Pick-up: scale and shadow. */
    public fun <T> lift(): FiniteAnimationSpec<T> = tween(durationMillis = 150, easing = Easings.decelerate)

    /** Neighbours making room, the drop, items moved by a layout change. */
    public fun <T> reorder(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 400f)

    public fun <T> undoLine(): FiniteAnimationSpec<T> = tween(durationMillis = 200, easing = Easings.standard)

    /** The room row's snap after a fling; its turn during a move. */
    public fun <T> roomRowSnap(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 400f)

    /** A destination other than a room fading in. */
    public fun <T> screen(): FiniteAnimationSpec<T> = tween(durationMillis = 200, easing = Easings.standard)

    /** The destination it replaces fading out. */
    public fun <T> screenExit(): FiniteAnimationSpec<T> = tween(durationMillis = 100, easing = Easings.accelerate)

    public fun <T> holdDrain(): FiniteAnimationSpec<T> = tween(durationMillis = 200, easing = Easings.linear)
}
