package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The app's motion: short and plain. Things slide or fade, nothing zooms or bounces. A pushed screen or a sheet
 * arrives on a decelerating curve and leaves a little faster on an accelerating one; a room fades in over the screen
 * beneath; a state change crossfades in 200 ms, the face of the weather in 300.
 */
public object Motion {
    private const val DIM = 90
    private const val STATE = 200
    private const val WEATHER = 300
    private const val ARRIVE = 300
    private const val LEAVE = 230
    private const val CROSSFADE_IN = 160
    private const val CROSSFADE_OUT = 110
    private const val FADE_OVER = 150
    private const val FADE_AWAY = 100

    // Material's emphasized curves. Declared before the transitions, which read them as the object is set up.
    private val Decelerate = CubicBezierEasing(a = 0.05f, b = 0.7f, c = 0.1f, d = 1f)
    private val Accelerate = CubicBezierEasing(a = 0.3f, b = 0f, c = 0.8f, d = 0.15f)

    /** How far a pressed card or button dims. */
    public val pressDim: Float = 0.82f

    /** A part folding out or in, such as the slider of a light that comes on. */
    public val fold: FiniteAnimationSpec<IntSize> = tween(durationMillis = STATE, easing = FastOutSlowInEasing)

    /** How long a protected slider must be held before it drags. */
    public val protectHold: Duration = 300.milliseconds

    /** How long a lock's hold button must be held. */
    public val lockHold: Duration = 1000.milliseconds

    /** How long the hint of a protected slider stays after a short touch. */
    public val hintDuration: Duration = 1600.milliseconds

    /** One turn of the pending ring. */
    public val pendingTurn: Int = 900

    /** Half a turn of the app's mark while the app is at work, after which it looks as it did: slow, as a tide. */
    public val markTurn: Int = 2400

    /** One breath of a placeholder, out or in, and how far it fades as it breathes out. */
    public val placeholderBreath: Int = 1100
    public val placeholderRest: Float = 0.55f

    /** A room coming in over the screen beneath: a fade, very quick, that eases into place. */
    public val fadeOver: EnterTransition = fadeIn(tween(durationMillis = FADE_OVER, easing = LinearOutSlowInEasing))

    /** A screen pushed in from the end edge, such as Settings. */
    public val pushIn: EnterTransition = slideInHorizontally(arrive<IntOffset>()) { it }

    /** A pushed screen leaving towards the end edge. */
    public val pushOut: ExitTransition = slideOutHorizontally(leave<IntOffset>()) { it }

    /** Back from a room: it fades away above the screen beneath, which stays as it is. */
    public val fadeAway: ContentTransform =
        ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = fadeOut(tween(durationMillis = FADE_AWAY, easing = FastOutLinearInEasing)),
            targetContentZIndex = -1f,
            sizeTransform = null,
        )

    /** Back from a pushed screen: it slides away above the screen beneath. */
    public val pushAway: ContentTransform =
        ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = pushOut,
            targetContentZIndex = -1f,
            sizeTransform = null,
        )

    /** Between tabs and the screens before Home: a quick crossfade. */
    public val crossfade: ContentTransform =
        fadeIn(tween(durationMillis = CROSSFADE_IN)) togetherWith fadeOut(tween(durationMillis = CROSSFADE_OUT))

    /** A press and its release: quick, with a trace of bounce. */
    public fun <T> press(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    /** A pressed element dimming, and coming back. */
    public fun <T> dim(): FiniteAnimationSpec<T> = tween(durationMillis = DIM)

    /** A colour or state change on a card, a button or a bar. */
    public fun <T> state(): FiniteAnimationSpec<T> = tween(durationMillis = STATE, easing = FastOutSlowInEasing)

    /** The face of the weather in Home's head turning with the weather: a slower crossfade. */
    public fun <T> weather(): FiniteAnimationSpec<T> = tween(durationMillis = WEATHER, easing = FastOutSlowInEasing)

    /** Fading content in and out: the 180 to 220 ms of the reference. */
    public fun <T> fade(): FiniteAnimationSpec<T> = tween(durationMillis = STATE)

    /** A screen or sheet arriving: it decelerates into place. */
    public fun <T> arrive(): FiniteAnimationSpec<T> = tween(durationMillis = ARRIVE, easing = Decelerate)

    /** A screen or sheet leaving: it accelerates away, a little faster than it came. */
    public fun <T> leave(): FiniteAnimationSpec<T> = tween(durationMillis = LEAVE, easing = Accelerate)

    /** Cards making room for one being moved, and the moved one settling into its place: short, without bounce. */
    public fun <T> reorder(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)
}
