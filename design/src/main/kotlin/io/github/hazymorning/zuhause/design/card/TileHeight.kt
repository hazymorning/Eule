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
 * whatever each shows: [Sizes.tile], or, where the words have grown, the least height that holds the top line, a name
 * of one line, the thin line a player has under what plays, and the line at the foot, a state in words or a slider.
 * The lines are measured as the tile's texts measure them, as at a large font scale a line grows with its font's size
 * rather than by its own height in sp. What a tile shows fits this height, never this height what a tile shows.
 */
@Composable
internal fun tileHeight(): Dp {
    val type = Zuhause.type
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(type, density, measurer) {
        val name = measurer.measure(text = LINE, style = type.heading, maxLines = 1).size.height
        val state = measurer.measure(text = LINE, style = type.label, maxLines = 1).size.height
        with(density) {
            val head = Sizes.action + Spacing.s
            val words = name.toDp() + Spacing.xs + state.toDp()
            val foot = Spacing.s + max(Sizes.tileFoot, state.toDp())
            max(Sizes.tile, Spacing.inset * 2 + head + words + foot)
        }
    }
}

/**
 * A tile's width to its height in [columns]: the proportions a room's card takes from it, a tile and a half wide, and,
 * turned on its side, a day of the forecast, half a tile wide.
 */
@Composable
public fun tileAspect(columns: Columns): Float = columns.column / tileHeight()

// A line to measure: a line's height is its style's, whatever it says.
private const val LINE = "A"
