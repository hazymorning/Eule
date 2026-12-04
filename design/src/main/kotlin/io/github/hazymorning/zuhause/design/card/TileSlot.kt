package io.github.hazymorning.zuhause.design.card

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * A tile's place in a row of a grid, so that the words of the tiles side by side stand on one line, whatever each
 * shows under them: the tile tells it how tall the control at its foot is ([foot]), such as a light's slider while it
 * shows, and the grid tells each tile of the row the tallest of these ([rowFoot]); every tile holds its words above
 * that. A tile outside a grid holds them above its own foot.
 */
@Stable
public class TileSlot {
    /** How tall the control at the tile's foot is, in pixels, as the tile last measured it. */
    public var foot: Int by mutableIntStateOf(0)
        internal set

    /** How tall the tallest foot of the tile's row is, in pixels, as the grid last set it. */
    public var rowFoot: Int by mutableIntStateOf(0)
        internal set
}

/** The slot of the tile in composition, which the grid that holds it gives it; none outside a grid. */
public val LocalTileSlot: ProvidableCompositionLocal<TileSlot?> = staticCompositionLocalOf { null }

/**
 * Tells the tiles of one row ([row]) the tallest foot among them. A grid calls it once it has measured the row's tiles
 * and before it places them, so they place their words on one line in the same pass.
 */
public fun alignFeet(row: List<TileSlot>) {
    val tallest = row.maxOfOrNull { it.foot } ?: 0
    row.forEach { slot -> if (slot.rowFoot != tallest) slot.rowFoot = tallest }
}
