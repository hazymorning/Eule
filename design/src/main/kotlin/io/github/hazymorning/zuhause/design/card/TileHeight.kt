package io.github.hazymorning.zuhause.design.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The height of every tile at the phone's font scale, so that the tiles of a grid are exactly as tall as each other,
 * whatever each shows on either face: [Sizes.tile], or, where the words have grown, the least height that holds the
 * front, the icon over a name of one line and the state under it, and the back, the status over a row of buttons and a
 * slider under them. The lines are measured as the tile's texts measure them, as at a large font scale a line grows
 * with its font's size rather than by its own height in sp. What a tile shows fits this height, never this height what
 * a tile shows: a name takes a second line where it fits.
 */
@Composable
internal fun tileHeight(): Dp {
    val lines = rememberLines()
    val front = Sizes.iconBox + Spacing.related + lines.heading + Spacing.line + lines.label
    val back = lines.heading + Spacing.item + Sizes.tileAction + Spacing.item + Sizes.slider
    return max(Sizes.tile, Spacing.inset * 2 + max(front, back))
}

/**
 * The least height of a card in one line at the phone's font scale: its back's, the status over the one row of
 * controls, so that every such card of a grid has the room to turn over; its front's words may ask more.
 */
@Composable
internal fun lineHeight(): Dp {
    val lines = rememberLines()
    return Spacing.inset * 2 + lines.heading + Spacing.item + max(Sizes.tileAction, Sizes.slider)
}

/**
 * The height of a compact card's front at the phone's font scale: its icon's box, or, where the font has grown, its
 * name's one line over its state's, with the card's inset above and under it.
 */
@Composable
internal fun compactHeight(): Dp {
    val lines = rememberLines()
    return Spacing.inset * 2 + max(Sizes.iconBox, lines.heading + Spacing.line + lines.label)
}

/** A tile's width to its height in [columns]: the proportions a room's card takes from it, a tile and a half wide. */
@Composable
public fun tileAspect(columns: Columns): Float = columns.column / tileHeight()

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
