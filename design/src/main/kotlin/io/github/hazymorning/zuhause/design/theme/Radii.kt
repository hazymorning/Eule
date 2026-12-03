package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The corners: one large radius for every surface, smaller ones for what sits on a surface. These are the radii on
 * the page; inside a rounded shape a shape takes its radius from [concentric], so its corner follows the one around it.
 */
public object Radii {
    /** A sheet's corner: its content starts [Spacing.page] in, so what it holds takes a [key]'s radius. */
    public val sheet: Dp = 34.dp

    /** Tiles, cards, room cards, sheet blocks, list groups, the remote's rockers. */
    public val card: Dp = 20.dp

    /** Keys, sources and the search field: controls as wide as a column. */
    public val key: Dp = 14.dp

    /** Device chips and the music card's cover. */
    public val chip: Dp = 12.dp

    /** A tile's cover, and a blind's window inside its block. */
    public val segment: Dp = 9.dp

    /** The docked player's cover. */
    public val cover: Dp = 7.dp

    /** The least radius inside another shape, so that what sits deep inside still has round corners. */
    public val least: Dp = 4.dp
}
