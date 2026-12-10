package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.navigationevent.NavigationEvent
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The app's motion, of three kinds, each with one curve wherever it shows, so that whatever moves on a screen moves
 * alike and nothing is moved by two motions at once:
 * - What changes its size or its place moves ([move], [fold]): a part folding out or in, a grid unfolding, cards and
 *   sections making room and settling, a part of the dock, a page let go after a pull. It moves where it changes, and
 *   what lies around it follows where it is laid out, frame by frame, rather than chasing it with a motion of its own.
 * - What comes or goes, or changes its face, fades ([fade], [state]), in 200 ms; a glyph or a word crossfades.
 * - A whole screen or a sheet: a pushed screen or a sheet arrives on a decelerating curve and leaves a little faster on
 *   an accelerating one; tabs and rooms fade through one another ([fadeThrough]), the one at a time; a page pulled down
 *   to close goes down with the finger over the screen beneath, which waits under it ([pullAway]).
 * Nothing zooms or bounces.
 */
public object Motion {
    private const val DIM = 90
    private const val STATE = 200
    private const val WEATHER = 300
    private const val ARRIVE = 300
    private const val LEAVE = 230
    private const val FADE_OUT = 110
    private const val FADE_IN = 250
    private const val FADE_AWAY = 200

    // Material's emphasized curves. Declared before the transitions, which read them as the object is set up.
    private val Decelerate = CubicBezierEasing(a = 0.05f, b = 0.7f, c = 0.1f, d = 1f)
    private val Accelerate = CubicBezierEasing(a = 0.3f, b = 0f, c = 0.8f, d = 0.15f)

    /** How far a pressed card or button dims. */
    public val pressDim: Float = 0.82f

    /**
     * Whatever changes its size or its place: a part folding out or in, a grid unfolding to the cards it was cut short
     * of, cards and sections making room and settling, a part of the dock, a page let go after a pull. One spring for
     * all of it, without bounce, the one Compose moves its own layouts with, settling in about 300 ms: a move that is
     * given a new end on its way carries on from where it is, at the speed it had, rather than starting over. A
     * [visibilityThreshold] in the moved value's unit ends it once it is that near.
     */
    public fun <T> move(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = visibilityThreshold,
        )

    /** A part folding out or in, such as the slider of a light that comes on: as everything that changes size moves. */
    public val fold: FiniteAnimationSpec<IntSize> = move(IntSize.VisibilityThreshold)

    /** Something sliding to its place, such as a section among the others: as everything that changes place moves. */
    public val slide: FiniteAnimationSpec<IntOffset> = move(IntOffset.VisibilityThreshold)

    /**
     * How long a page's sections take to come to their places once they have changed which they are, or edit mode has
     * come or gone: as long as a move takes to settle.
     */
    public val arranging: Duration = 400.milliseconds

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

    /**
     * The mandala in the app's mark's shapes at the foot of Settings: how long it takes to come, its lines drawing
     * themselves one after another, each on [signOffEasing]'s curve, which starts as softly as it ends, so that no
     * line springs into sight, as it turns the last [signOffTurn] degrees into its place; and then, while it is in
     * sight, how long a light takes to go round it once ([signOffSheen]), a ripple to widen from its middle
     * ([signOffRipple]) and the mandala to turn round once ([signOffDrift]): slow, as a tide, but never still.
     */
    public val signOffComing: Int = 2600
    public val signOffTurn: Float = 40f
    public val signOffSheen: Int = 8000
    public val signOffRipple: Int = 4200
    public val signOffDrift: Int = 80_000
    public val signOffEasing: Easing = CubicBezierEasing(a = 0.37f, b = 0f, c = 0.63f, d = 1f)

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

    /**
     * Back by a pull down, which comes from no edge ([NavigationEvent.EDGE_NONE]): the screen beneath waits under the
     * page as it is, and the page stays over it until back is done or the pull is over. The page goes down by itself,
     * with the finger and on as the pull lets it go, so that it keeps to the finger to the pixel and lifts off the
     * screen beneath within its own room, as no motion of the screens could move it.
     */
    public val pullAway: ContentTransform =
        ContentTransform(
            targetContentEnter = EnterTransition.None,
            // An exit that changes nothing: it only keeps the page while the transition runs.
            initialContentExit = fadeOut(tween(durationMillis = LEAVE), targetAlpha = 1f),
            targetContentZIndex = -1f,
            sizeTransform = null,
        )

    /**
     * Back by a gesture that comes from the edge at [swipeEdge]: by the back gesture from either side as [byGesture]
     * says, and by a pull down, which comes from none, as [pullAway].
     */
    public fun back(swipeEdge: Int, byGesture: ContentTransform): ContentTransform =
        if (swipeEdge == NavigationEvent.EDGE_NONE) pullAway else byGesture

    /** Back from a pushed screen: it slides away above the screen beneath. */
    public val pushAway: ContentTransform =
        ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = pushOut,
            targetContentZIndex = -1f,
            sizeTransform = null,
        )

    /**
     * Between tabs, the screens before Home, and a room coming in over Home or going back: a fade through, the one at a
     * time. The screen that leaves fades out first, in 110 ms, gently at first and then quicker; once it has gone, the
     * one that comes fades in over 250 ms, at once on its way and settling softly. The two never show through one
     * another, and nothing in either pops: the change reads at once and yet calmly.
     */
    public val fadeThrough: ContentTransform =
        ContentTransform(
            targetContentEnter =
            fadeIn(tween(durationMillis = FADE_IN, delayMillis = FADE_OUT, easing = LinearOutSlowInEasing)),
            initialContentExit = fadeOut(tween(durationMillis = FADE_OUT, easing = FastOutLinearInEasing)),
            sizeTransform = null,
        )

    /** A pressed element dimming, and coming back. */
    public fun <T> dim(): FiniteAnimationSpec<T> = tween(durationMillis = DIM)

    /** A colour or state change on a card, a button or a bar. */
    public fun <T> state(): FiniteAnimationSpec<T> = tween(durationMillis = STATE, easing = FastOutSlowInEasing)

    /** A face that turns with what it stands for, as a player's page with its cover: a slower crossfade. */
    public fun <T> weather(): FiniteAnimationSpec<T> = tween(durationMillis = WEATHER, easing = FastOutSlowInEasing)

    /** Content fading in or out, or one crossfading into another. */
    public fun <T> fade(): FiniteAnimationSpec<T> = tween(durationMillis = STATE, easing = FastOutSlowInEasing)

    /**
     * Content coming where something moves to make room for it ([move]), such as a section that comes or the cards a
     * grid shows whole as edit mode comes: it waits a third of the move, then fades in, so that it shows only once
     * what it would show through has mostly gone.
     */
    public fun <T> fadeAfterMove(): FiniteAnimationSpec<T> =
        tween(durationMillis = STATE, delayMillis = STATE / 2, easing = LinearOutSlowInEasing)

    /**
     * Content going where something moves to close up after it ([move]), such as a section that goes or the cards a
     * grid folds back as edit mode goes: in half the time of a fade, so that it has mostly gone before what closes up
     * passes over it.
     */
    public fun <T> fadeBeforeMove(): FiniteAnimationSpec<T> =
        tween(durationMillis = STATE / 2, easing = FastOutLinearInEasing)

    /** A screen or sheet arriving: it decelerates into place. */
    public fun <T> arrive(): FiniteAnimationSpec<T> = tween(durationMillis = ARRIVE, easing = Decelerate)

    /** A screen or sheet leaving: it accelerates away, a little faster than it came. */
    public fun <T> leave(): FiniteAnimationSpec<T> = tween(durationMillis = LEAVE, easing = Accelerate)
}
