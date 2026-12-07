package io.github.hazymorning.zuhause.design.edit

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.DurationUnit

/** The list a grid lies in: it scrolls by itself while a card being moved is held near its top or its bottom. */
@Stable
public class DragScroll internal constructor(public val list: LazyListState) {
    private var top = 0f
    private var bottom = 0f
    private var header: () -> Int = { 0 }

    internal fun cover(top: Float, bottom: Float, header: () -> Int) {
        this.top = top
        this.bottom = bottom
        this.header = header
    }

    /**
     * Where the list shows its items in the window: from below what floats over its top ([shownTop]) to above what
     * floats over its foot ([shownBottom]).
     */
    public val shownTop: Float get() = top + header()
    public val shownBottom: Float get() = bottom

    /**
     * How fast the list scrolls under a finger at [y] in the window, in pixels a second up to [fastest]: back near the
     * top, on near the bottom, faster the deeper into the [edge] it is.
     */
    public fun speedAt(y: Float, edge: Float, fastest: Float): Float =
        edgeSpeed(at = y, start = shownTop, end = shownBottom, edge = edge, fastest = fastest)
}

/**
 * How fast what shows from [start] to [end] scrolls under a finger [at] a place between them, in pixels a second up to
 * [fastest]: back near the start, on near the end, faster the deeper into the [edge] the finger is.
 */
public fun edgeSpeed(at: Float, start: Float, end: Float, edge: Float, fastest: Float): Float =
    when {
        at < start + edge -> -fastest * ((start + edge - at) / edge).coerceAtMost(1f)
        at > end - edge -> fastest * ((at - end + edge) / edge).coerceAtMost(1f)
        else -> 0f
    }

@Composable
public fun rememberDragScroll(list: LazyListState): DragScroll = remember(list) { DragScroll(list) }

/**
 * Marks where the list shows its items: its bounds in the window less [covered], what floats over its edges, and less
 * [header] pixels at the top, a header over the list whose height is known once it is laid out.
 */
@Composable
public fun Modifier.dragScrollArea(scroll: DragScroll, covered: PaddingValues, header: () -> Int = { 0 }): Modifier {
    val density = LocalDensity.current
    return onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        with(density) {
            scroll.cover(
                top = bounds.top + covered.calculateTopPadding().toPx(),
                bottom = bounds.bottom - covered.calculateBottomPadding().toPx(),
                header = header,
            )
        }
    }
}

/**
 * Scrolls what [scroll] is ([scrollBy]) while what a finger holds rests near one of its edges, the finger at
 * [pointer] in the window, as fast as [speed] says for an edge that deep and a speed that high at most; [onScrolled]
 * keeps what is held under the finger. It scrolls once the finger has come to rest there for a moment, and then takes
 * up its speed gently: a card on its way past an edge, as to the edit bar, leaves it still, however slowly it goes.
 */
@Composable
public fun AutoScroll(
    scroll: Any,
    pointer: () -> Offset,
    speed: (edge: Float, fastest: Float) -> Float,
    scrollBy: suspend (Float) -> Float,
    onScrolled: () -> Unit,
) {
    val density = LocalDensity.current
    val slop = LocalViewConfiguration.current.touchSlop
    val speedNow by rememberUpdatedState(speed)
    val pointerNow by rememberUpdatedState(pointer)
    val scrolled by rememberUpdatedState(onScrolled)
    LaunchedEffect(scroll) {
        val edge = with(density) { Sizes.scrollEdge.toPx() }
        val fastest = with(density) { Sizes.scrollSpeed.toPx() }
        var last = withFrameNanos { it }
        var rested = Duration.ZERO
        var restedAt = pointerNow()
        while (true) {
            val now = withFrameNanos { it }
            val frame = (now - last).nanoseconds
            last = now
            val speed = speedNow(edge, fastest)
            val at = pointerNow()
            // Until the list scrolls, a finger that moves on has not come to rest.
            val movesOn = rested < Timing.scrollDwell && (at - restedAt).getDistance() > slop
            if (speed == 0f || movesOn) {
                rested = Duration.ZERO
                restedAt = at
            } else {
                rested += frame
            }
            val share = ((rested - Timing.scrollDwell) / Timing.scrollRamp).toFloat().coerceIn(0f, 1f)
            val step = speed * share * frame.toDouble(DurationUnit.SECONDS).toFloat()
            if (step != 0f && scrollBy(step) != 0f) scrolled()
        }
    }
}
