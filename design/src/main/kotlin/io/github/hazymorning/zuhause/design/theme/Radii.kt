package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The corners: one large radius for every surface, smaller ones for what sits on a surface. These are the radii on
 * the page and the least anywhere; inside a rounded shape a shape takes its radius from [concentric], so its corner
 * follows the one around it where the room between them allows.
 */
public object Radii {
    /** A sheet's corner: its content starts [Spacing.page] in, so a key at its edge runs parallel to it. */
    public val sheet: Dp = 34.dp

    /**
     * Tiles, cards, room cards, sheet blocks, list groups, the remote's rockers: Material's extra large step, so that
     * what sits [Spacing.inset] in from a card's corner keeps a corner of its own, 12 dp, around the same centre.
     */
    public val card: Dp = 28.dp

    /** Keys, sources and the search field: controls as wide as a column; and a day's narrow tile of the forecast. */
    public val key: Dp = 14.dp

    /** Device chips and the music card's cover. */
    public val chip: Dp = 12.dp

    /** A tile's cover, and a blind's window inside its block. */
    public val segment: Dp = 9.dp

    /** The docked player's cover. */
    public val cover: Dp = 7.dp
}
