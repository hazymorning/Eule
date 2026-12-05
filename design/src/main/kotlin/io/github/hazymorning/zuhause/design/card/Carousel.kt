package io.github.hazymorning.zuhause.design.card

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.theme.Spacing
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sign

/**
 * What lies side by side in one row that scrolls sideways, every item [itemWidth] wide and [spacing] from the next,
 * the first on the page's line ([contentPadding]) and the row running to the screen's edges. A fling, or a finger that
 * lets go, settles an item on that line, so the row never rests with one cut at its start. Every row of the app that
 * scrolls sideways is this one: the rooms, the favourites and a room's cards as a row, the days and the hours of the
 * forecast, and a TV's apps. A row cuts off what it draws a little past its top and bottom; with a [reach] it does so
 * only that far past them, as far as a card is carried that edit mode moves out of the row.
 */
@Composable
public fun Carousel(
    itemWidth: Dp,
    modifier: Modifier = Modifier,
    state: ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.page),
    spacing: Dp = Spacing.grid,
    reach: Dp = 0.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val pitch = with(LocalDensity.current) { (itemWidth + spacing).toPx() }
    val settling = remember(state, pitch) { Settling(scroll = state, pitch = pitch) }
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .reaching(reach)
            .horizontalScroll(state = state, flingBehavior = rememberSnapFlingBehavior(settling))
            .padding(vertical = reach)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

// Takes [reach] less room above and below than what it holds, which is that much taller on either side: a scrolling
// row inside, padded by as much, then lies where it would without, but cuts off what it draws only that much further
// out.
private fun Modifier.reaching(reach: Dp): Modifier =
    layout { measurable, constraints ->
        val beyond = reach.roundToPx()
        val placeable = measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
        val height = (placeable.height - 2 * beyond).coerceAtLeast(0)
        layout(placeable.width, height) { placeable.place(x = 0, y = -beyond) }
    }

// Where a row of items a [pitch] apart comes to rest: on the start of an item, or at the row's end.
private class Settling(private val scroll: ScrollState, private val pitch: Float) : SnapLayoutInfoProvider {
    // As far as the fling would carry by itself, less one item: the last of the way is the settling on one.
    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float =
        (abs(decayOffset) - pitch).coerceAtLeast(0f) * sign(decayOffset)

    // To the item that starts next the way the row moves, or to the nearest one where it stands still.
    override fun calculateSnapOffset(velocity: Float): Float {
        val at = scroll.value / pitch
        val item =
            when {
                velocity > 0f -> ceil(at)
                velocity < 0f -> floor(at)
                else -> round(at)
            }
        return (item * pitch).coerceIn(0f, scroll.maxValue.toFloat()) - scroll.value
    }
}
