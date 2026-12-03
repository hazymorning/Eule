package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The corners: one large radius for every surface, smaller ones for what sits on a surface. */
public object Radii {
    public val sheet: Dp = 26.dp

    /** Tiles, cards, room cards, sheet blocks, list groups. */
    public val card: Dp = 20.dp

    /** The remote's volume and channel rockers. */
    public val rocker: Dp = 24.dp

    /** Keys, sources and the search field: controls as wide as a column. */
    public val key: Dp = 14.dp

    /** Device chips and the music card's cover. */
    public val chip: Dp = 12.dp

    /** A tile's cover, and a blind's window inside its block. */
    public val segment: Dp = 9.dp

    /** The docked player's cover. */
    public val cover: Dp = 7.dp
}
