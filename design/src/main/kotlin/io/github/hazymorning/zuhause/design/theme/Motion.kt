package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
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
 * arrives on a decelerating curve and leaves a little faster on an accelerating one; tabs and rooms fade through one
 * another; a state change crossfades in 200 ms, the face of the weather in 300.
 */
public object Motion {
    private const val DIM = 90
    private const val STATE = 200
    private const val WEATHER = 300
    private const val UNFOLD = 300
    private const val ARRIVE = 300
    private const val LEAVE = 230
    private const val FADE_OUT = 90
    private const val FADE_IN = 210
    private const val FADE_IN_DELAY = 50
    private const val FADE_AWAY = 200
    private const val SIGN_OFF = 1800
    private const val SIGN_OFF_NAME = 700
    private const val SIGN_OFF_NAME_DELAY = 600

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

    /** How far the app's mark at the foot of Settings turns into its place as it comes ([signOffMark]), in degrees. */
    public val signOffTurn: Float = 40f

    /** One breath of a placeholder, out or in, and how far it fades as it breathes out. */
    public val placeholderBreath: Int = 1100
    public val placeholderRest: Float = 0.55f

    /** A screen pushed in from the end edge, such as Settings. */
    public val pushIn: EnterTransition = slideInHorizontally(arrive<IntOffset>()) { it }

    /** A pushed screen leaving towards the end edge. */
    public val pushOut: ExitTransition = slideOutHorizontally(leave<IntOffset>()) { it }

    /**
     * Back by the back gesture, from a room or a tab: it fades away above the screen beneath, which stays as it is,
     * as far as the finger has gone, and once the finger lets go the rest of the way in 200 ms.
     */
    public val fadeAway: ContentTransform =
        ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = fadeOut(tween(durationMillis = FADE_AWAY, easing = FastOutSlowInEasing)),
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

    /**
     * Between tabs, the screens before Home, and a room coming in over Home or going back: a fade through. The screen
     * that leaves fades out first, in 90 ms; the one that comes fades in as it goes, from 50 ms on, at once almost
     * whole and then settling softly over 210 ms. The two never show through one another for more than a moment, so
     * the change reads at once and yet calmly.
     */
    public val fadeThrough: ContentTransform =
        fadeIn(tween(durationMillis = FADE_IN, delayMillis = FADE_IN_DELAY, easing = Decelerate)) togetherWith
            fadeOut(tween(durationMillis = FADE_OUT, easing = FastOutLinearInEasing))

    /** A press and its release: quick, with a trace of bounce. */
    public fun <T> press(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    /** A pressed element dimming, and coming back. */
    public fun <T> dim(): FiniteAnimationSpec<T> = tween(durationMillis = DIM)

    /** A colour or state change on a card, a button or a bar. */
    public fun <T> state(): FiniteAnimationSpec<T> = tween(durationMillis = STATE, easing = FastOutSlowInEasing)

    /**
     * A section's cards cut short unfolding to all of them, or folding back: longer than a part's fold, as it moves
     * the page under it further.
     */
    public fun <T> unfold(): FiniteAnimationSpec<T> = tween(durationMillis = UNFOLD, easing = FastOutSlowInEasing)

    /** The face of the weather in Home's head turning with the weather: a slower crossfade. */
    public fun <T> weather(): FiniteAnimationSpec<T> = tween(durationMillis = WEATHER, easing = FastOutSlowInEasing)

    /** Fading content in and out: the 180 to 220 ms of the reference. */
    public fun <T> fade(): FiniteAnimationSpec<T> = tween(durationMillis = STATE)

    /** A screen or sheet arriving: it decelerates into place. */
    public fun <T> arrive(): FiniteAnimationSpec<T> = tween(durationMillis = ARRIVE, easing = Decelerate)

    /**
     * The app's mark coming at the foot of Settings: its lines draw themselves as it turns the last of [signOffTurn]
     * into its place, slow to settle, as the mark turns wherever the app is alive.
     */
    public fun <T> signOffMark(): FiniteAnimationSpec<T> = tween(durationMillis = SIGN_OFF, easing = Decelerate)

    /** The app's name over that mark, once most of it is drawn: it rises into its place as it fades in. */
    public fun <T> signOffName(): FiniteAnimationSpec<T> =
        tween(durationMillis = SIGN_OFF_NAME, delayMillis = SIGN_OFF_NAME_DELAY, easing = Decelerate)

    /** A screen or sheet leaving: it accelerates away, a little faster than it came. */
    public fun <T> leave(): FiniteAnimationSpec<T> = tween(durationMillis = LEAVE, easing = Accelerate)

    /** Cards making room for one being moved, and the moved one settling into its place: short, without bounce. */
    public fun <T> reorder(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)
}
