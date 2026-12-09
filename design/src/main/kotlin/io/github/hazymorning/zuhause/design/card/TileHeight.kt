package io.github.hazymorning.zuhause.design.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The height of every tile at the phone's font scale, so that the tiles of a grid are exactly as tall as each other,
 * whatever each shows: [Sizes.tile], or, where the words have grown, the least height that holds the icon over the
 * name's one line and the state's under it. The lines are measured as the tile's texts measure them, as at a large
 * font scale a line grows with its font's size rather than by its own height in sp.
 */
@Composable
internal fun tileHeight(): Dp {
    val lines = rememberLines()
    val words = Sizes.iconBox + Spacing.related + lines.heading + Spacing.line + lines.label
    return max(Sizes.tile, Spacing.inset * 2 + words)
}

/**
 * The height of a card on one line at the phone's font scale, a compact one or one across the row: its icon's box, or,
 * where the font has grown, its name's one line over its state's, with the card's inset above and under it.
 */
@Composable
internal fun compactHeight(): Dp {
    val lines = rememberLines()
    return Spacing.inset * 2 + max(Sizes.iconBox, lines.heading + Spacing.line + lines.label)
}

/**
 * A tile's width to its height in the page's grid of [Counts.gridColumns] columns, as wide as [columns] are, at the
 * phone's font scale: the one shape of what stands on the grid's lines, as the keys of the remote, even where a large
 * font leaves the cards one to a row, which would make it far flatter.
 */
@Composable
public fun tileAspect(columns: Columns): Float = columns.copy(perRow = Counts.gridColumns).column / tileHeight()

// The height of a line of a card's bold words and of its thin ones at the phone's font scale.
private class Lines(val heading: Dp, val label: Dp)

@Composable
private fun rememberLines(): Lines {
    val type = Zuhause.type
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(type, density, measurer) {
        val heading = measurer.measure(text = LINE, style = type.heading, maxLines = 1).size.height
        val label = measurer.measure(text = LINE, style = type.label, maxLines = 1).size.height
        with(density) { Lines(heading = heading.toDp(), label = label.toDp()) }
    }
}

// A line to measure: a line's height is its style's, whatever it says.
private const val LINE = "A"
