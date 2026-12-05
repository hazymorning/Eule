package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity

/** The list a grid lies in: it scrolls by itself while a card being moved is held near its top or its bottom. */
@Stable
class DragScroll internal constructor(internal val list: LazyListState) {
    private var top = 0f
    private var bottom = 0f
    private var header: () -> Int = { 0 }

    internal fun cover(top: Float, bottom: Float, header: () -> Int) {
        this.top = top
        this.bottom = bottom
        this.header = header
    }

    /**
     * How fast the list scrolls under a finger at [y] in the window, in pixels a second up to [fastest]: back near the
     * top, on near the bottom, faster the deeper into the [edge] it is.
     */
    internal fun speedAt(y: Float, edge: Float, fastest: Float): Float =
        edgeSpeed(at = y, start = top + header(), end = bottom, edge = edge, fastest = fastest)
}

/**
 * How fast what shows from [start] to [end] scrolls under a finger [at] a place between them, in pixels a second up to
 * [fastest]: back near the start, on near the end, faster the deeper into the [edge] the finger is.
 */
internal fun edgeSpeed(at: Float, start: Float, end: Float, edge: Float, fastest: Float): Float =
    when {
        at < start + edge -> -fastest * ((start + edge - at) / edge).coerceAtMost(1f)
        at > end - edge -> fastest * ((at - end + edge) / edge).coerceAtMost(1f)
        else -> 0f
    }

@Composable
fun rememberDragScroll(list: LazyListState): DragScroll = remember(list) { DragScroll(list) }

/**
 * Marks where the list shows its items: its bounds in the window less [covered], what floats over its edges, and less
 * [header] pixels at the top, a header over the list whose height is known once it is laid out.
 */
@Composable
fun Modifier.dragScrollArea(scroll: DragScroll, covered: PaddingValues, header: () -> Int = { 0 }): Modifier {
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
