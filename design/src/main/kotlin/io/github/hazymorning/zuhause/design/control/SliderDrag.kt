package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.Motion
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Turns touches into values from 0 to 1 across the element, in [resolution] equal steps, and keeps them from what lies
 * under it, so a card neither sinks nor opens under them. A direct slider takes a tap where it lands and a drag that
 * started sideways; a protected one moves only once it was held still for `Motion.protectHold`, which a tick marks. A
 * tap, a scroll or a swipe before that leaves it: let go or dragged along the slider, the touch calls [onShortTouch].
 *
 * A touch within [reach] of the thumb takes the thumb where it is: a tap there changes nothing, and a drag moves the
 * value by as much as the finger moves, without the jump to the finger. A drag anywhere else starts at the value where
 * the finger came down. From there each move counts from the finger's first touch, the whole move while the finger is
 * fast and down to a quarter of it while it is slow, so a slow finger sets single steps, each felt as a light tick. A
 * finger past either end takes the value to it; an end holds against the first millimetres back and ticks when reached.
 * When the finger lifts, the shift of its rolling off is taken back. [onDragging] says when a drag starts and ends.
 */
@Composable
internal fun Modifier.sliderDrag(
    value: Float,
    inset: Dp,
    reach: Dp,
    resolution: Int,
    isProtected: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onShortTouch: () -> Unit,
    onDragging: (Boolean) -> Unit,
): Modifier {
    val haptics = rememberHaptics()
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val shortTouch by rememberUpdatedState(onShortTouch)
    val dragging by rememberUpdatedState(onDragging)
    return pointerInput(isProtected, inset, reach, resolution) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // The card around a slider neither sinks nor opens under its touch.
            down.consume()
            val rail = SliderRail(width = size.width.toFloat(), inset = inset.toPx())
            val steps = SliderSteps(count = resolution, from = current, haptics = haptics, change = change)
            val isOnThumb = abs(down.position.x - rail.xOf(current)) <= reach.toPx()
            val start =
                if (isProtected) {
                    awaitProtectedDrag(down = down, onHeld = haptics::tick, onShortTouch = shortTouch)
                } else {
                    awaitSidewaysDrag(down)
                }
            if (start != null) {
                dragging(true)
                try {
                    // A drag away from the thumb takes the value to where the finger came down first.
                    if (!isOnThumb && !isProtected) steps.show(rail.valueAt(down.position.x))
                    val glide = SliderGlide(rail = rail, steps = steps, density = density, at = start.uptimeMillis)
                    // A direct drag counts the finger's way from where it came down, which the touch slop held back.
                    if (!isProtected) {
                        glide.start(
                            moved = start.position.x - down.position.x,
                            millis = start.uptimeMillis - down.uptimeMillis,
                            x = start.position.x,
                            at = start.uptimeMillis,
                        )
                    }
                    follow(drag = start, glide = glide)
                } finally {
                    dragging(false)
                }
                finished()
            } else if (!isProtected && isTap(down)) {
                currentEvent.changes.forEach { if (it.id == down.id) it.consume() }
                if (!isOnThumb) {
                    steps.show(rail.valueAt(down.position.x))
                    finished()
                }
            }
        }
    }
}

// Moves [glide] with the finger of [drag] until it lifts, and then takes back the roll of the lifting finger.
private suspend fun AwaitPointerEventScope.follow(drag: PointerInputChange, glide: SliderGlide) {
    val isLifted =
        horizontalDrag(drag.id) { next ->
            glide.move(
                moved = next.positionChangeIgnoreConsumed().x,
                x = next.position.x,
                millis = next.uptimeMillis - next.previousUptimeMillis,
                at = next.uptimeMillis,
            )
            next.consume()
        }
    if (isLifted) currentEvent.changes.firstOrNull()?.let { lift -> glide.lift(at = lift.uptimeMillis) }
}

// The thumb's way: its centre from [inset] to the width less [inset].
internal class SliderRail(val width: Float, val inset: Float) {
    val travel = (width - inset * 2).coerceAtLeast(minimumValue = 1f)

    fun valueAt(x: Float): Float = ((x - inset) / travel).coerceIn(minimumValue = 0f, maximumValue = 1f)

    fun xOf(value: Float): Float = inset + travel * value

    fun isPastStart(x: Float): Boolean = x <= inset

    fun isPastEnd(x: Float): Boolean = x >= width - inset
}

// The values a gesture shows, rounded to one of [count] steps; each new one goes to [change]. Reaching an end ticks;
// so does each step a slow finger makes, at most every FINE_TICK_MILLIS, so it can be counted by feel.
internal class SliderSteps(
    private val count: Int,
    from: Float,
    private val haptics: Haptics,
    private val change: (Float) -> Unit,
) {
    var shown: Int = stepOf(from)
        private set
    private var tickedAt: Long? = null

    val isAtStart: Boolean get() = shown == 0
    val isAtEnd: Boolean get() = shown == count

    fun stepOf(value: Float): Int = (value.coerceIn(minimumValue = 0f, maximumValue = 1f) * count).roundToInt()

    fun valueOf(step: Int): Float = step.toFloat() / count

    // Shows [value] rounded, ticking where it reaches an end.
    fun show(value: Float) {
        show(step = stepOf(value), isFine = false, at = 0L)
    }

    fun show(step: Int, isFine: Boolean, at: Long) {
        if (step == shown) return
        val wasEnd = isAtStart || isAtEnd
        shown = step
        when {
            (isAtStart || isAtEnd) && !wasEnd -> haptics.tick()
            isFine && tickedAt.let { it == null || at - it >= FINE_TICK_MILLIS } -> {
                haptics.step()
                tickedAt = at
            }
        }
        change(valueOf(step))
    }
}

// One drag's way to its value from the uptime [at] it starts: the finger's moves, scaled by its speed, added to where
// the value was; the ends taken by a finger past them and held against the first millimetres back; the steps of the
// last moments kept, so that the roll of a lifting finger can be taken back.
internal class SliderGlide(
    private val rail: SliderRail,
    private val steps: SliderSteps,
    private val density: Float,
    at: Long,
) {
    private var level = steps.valueOf(steps.shown)
    private var speed = 0f
    private var held = 0f
    private val recent = ArrayDeque<Pair<Long, Int>>().apply { addLast(at to steps.shown) }

    // The way the finger [moved] in [millis] from where it came down until the touch slop let the drag start at [x],
    // at the speed it went, so that neither is the start lost nor a fast finger slowed at it.
    fun start(moved: Float, millis: Long, x: Float, at: Long) {
        speed = dpPerSecond(moved, millis)
        move(moved = moved, x = x, millis = 0L, at = at)
    }

    // The finger [moved] sideways to [x] in the [millis] since its last move, at the uptime [at].
    fun move(moved: Float, x: Float, millis: Long, at: Long) {
        if (millis > 0) {
            val instant = dpPerSecond(moved, millis)
            val smoothing = if (instant > speed) SPEED_RISE_MILLIS else SPEED_FALL_MILLIS
            speed += (instant - speed) * (1f - exp(-millis / smoothing))
        }
        val gain = gainAt(speed)
        level = (level + gain * free(moved) / rail.travel).coerceIn(minimumValue = 0f, maximumValue = 1f)
        if (moved < 0f && rail.isPastStart(x)) level = 0f
        if (moved > 0f && rail.isPastEnd(x)) level = 1f
        val wasEnd = steps.isAtStart || steps.isAtEnd
        steps.show(step = steps.stepOf(level), isFine = gain < FINE_GAIN_TICKS, at = at)
        val isEnd = steps.isAtStart || steps.isAtEnd
        if (isEnd && !wasEnd) held = END_HOLD_DP * density
        recent.addLast(at to steps.shown)
        if (recent.size > RECENT_MOVES) recent.removeFirst()
    }

    // The value a finger had shortly before it lifted at [at], where it moved but a step or two since: the roll of
    // lifting it.
    fun lift(at: Long) {
        val before = recent.lastOrNull { (time) -> time <= at - LIFT_MILLIS }?.second ?: return
        if (abs(before - steps.shown) <= LIFT_STEPS) steps.show(step = before, isFine = false, at = at)
    }

    // What of [moved] leaves an end once its hold is used up; a move towards the end renews the hold.
    private fun free(moved: Float): Float {
        val isAway = (steps.isAtStart && moved > 0f) || (steps.isAtEnd && moved < 0f)
        if (!isAway) {
            if (steps.isAtStart || steps.isAtEnd) held = END_HOLD_DP * density
            return moved
        }
        val taken = min(abs(moved), held)
        held -= taken
        return sign(moved) * (abs(moved) - taken)
    }

    private fun dpPerSecond(moved: Float, millis: Long): Float =
        if (millis <= 0) 0f else abs(moved) / density / (millis / MILLIS_PER_SECOND)
}

// How much of a move the value follows at [speed] in dp per second: a quarter while slow, all of it while fast.
internal fun gainAt(speed: Float): Float {
    val fast = ((speed - SLOW_DP_PER_SECOND) / (FAST_DP_PER_SECOND - SLOW_DP_PER_SECOND)).coerceIn(0f, 1f)
    return FINE_GAIN + (1f - FINE_GAIN) * fast
}

// Below this speed a finger sets single steps: a quarter of its move counts.
private const val SLOW_DP_PER_SECOND = 30f
private const val FAST_DP_PER_SECOND = 150f
private const val FINE_GAIN = 0.25f

// Steps made at less than this share of the finger's move tick, at most every FINE_TICK_MILLIS.
private const val FINE_GAIN_TICKS = 0.5f
private const val FINE_TICK_MILLIS = 40L

// The speed is smoothed, so one uneven sample does not change the gain: a finger that speeds up is followed within a few
// moves, one that slows down a little later, once it is clearly slow.
private const val SPEED_RISE_MILLIS = 20f
private const val SPEED_FALL_MILLIS = 80f

// A lifting finger rolls off within about this long and shifts the value by a step or two at most; the moves kept
// reach further back than that at any rate the screen reports them.
private const val LIFT_MILLIS = 80L
private const val LIFT_STEPS = 2
private const val RECENT_MOVES = 64

// How far a finger moves back from an end before the value leaves it.
private const val END_HOLD_DP = 3f

private const val MILLIS_PER_SECOND = 1000f

// The drag of a direct slider: it starts once the finger has moved sideways past the touch slop before it moved as
// far up or down. A move that is more up or down than sideways is the list's scroll and leaves the slider alone, also
// when it drifts sideways later.
private suspend fun AwaitPointerEventScope.awaitSidewaysDrag(down: PointerInputChange): PointerInputChange? {
    val slop = viewConfiguration.touchSlop
    var moved = Offset.Zero
    var change = nextMove(down)
    while (change != null && !isScroll(moved, slop)) {
        moved += change.positionChange()
        if (abs(moved.x) > slop && !isScroll(moved, slop)) {
            change.consume()
            return change
        }
        change = nextMove(down)
    }
    return null
}

// The next move of the finger that went [down]; null once it lifted or something else took it.
private suspend fun AwaitPointerEventScope.nextMove(down: PointerInputChange): PointerInputChange? =
    awaitPointerEvent().changes.firstOrNull { it.id == down.id }?.takeIf { it.pressed && !it.isConsumed }

// A move more up or down than sideways, past the touch slop: the list scrolls.
private fun isScroll(moved: Offset, slop: Float): Boolean = abs(moved.y) > slop && abs(moved.y) >= abs(moved.x)

// A tap: the finger lifted where it went down, and nothing else took the touch.
private fun AwaitPointerEventScope.isTap(down: PointerInputChange): Boolean =
    currentEvent.changes.any { it.id == down.id && !it.pressed && !it.isConsumed }

// The drag of a protected slider starts where the finger rests once it was held still long enough.
private suspend fun AwaitPointerEventScope.awaitProtectedDrag(
    down: PointerInputChange,
    onHeld: () -> Unit,
    onShortTouch: () -> Unit,
): PointerInputChange? {
    var resting = down
    val touch =
        withTimeoutOrNull(Motion.protectHold.inWholeMilliseconds) {
            var ended: Touch? = null
            while (ended == null) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change != null) resting = change
                ended = if (change == null) Touch.Scroll else touchBeforeHold(change, down)
            }
            ended
        } ?: Touch.Held
    return when (touch) {
        Touch.Held -> resting.also { onHeld() }
        Touch.Short -> null.also { onShortTouch() }
        Touch.Scroll -> null
    }
}

private enum class Touch { Held, Short, Scroll }

// How a touch not yet held long enough ends, or null while it rests: let go or dragged along the
// slider it was too short; moved across it, or taken by what lies under it, it was a scroll.
private fun AwaitPointerEventScope.touchBeforeHold(change: PointerInputChange, down: PointerInputChange): Touch? {
    val moved = change.position - down.position
    return when {
        !change.pressed -> Touch.Short
        change.isConsumed -> Touch.Scroll
        moved.getDistance() <= viewConfiguration.touchSlop -> null
        abs(moved.x) > abs(moved.y) -> Touch.Short
        else -> Touch.Scroll
    }
}
