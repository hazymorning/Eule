package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The corners. A surface is as round as what it holds stands in from its edge: then the corner of what it holds, the
 * first or last line of words, a glyph, lies on the centre of the curve, and the curve keeps as much room from it as
 * the straight edges do. A rounder corner comes closer to the words in it than its edges: 28 dp around words 16 dp in
 * came within 11 dp of them. What stands inside a surface keeps a radius of its own, as the room between its corner
 * and the surface's leaves no parallel one to follow; circles and capsules keep their shape.
 */
public object Radii {
    /** A sheet's corner: what it shows stands the page's margin in ([Spacing.page]). */
    public val sheet: Dp = Spacing.page

    /** Tiles, cards, room cards, sheet blocks and list groups: what they hold stands [Spacing.inset] in. */
    public val card: Dp = Spacing.inset

    /**
     * Keys, sources and the search field: controls a touch high ([Sizes.touch]) around one line of words, which stands
     * about 14 dp in above and below them, a key's label a little more and the search field's a little less.
     */
    public val key: Dp = 14.dp

    /** A blind's window inside its block. */
    public val segment: Dp = 9.dp

    /** A cover, a small picture that holds nothing: on a tile, on a player's card and in the docked player. */
    public val cover: Dp = 7.dp

    /** A card's icon box ([Sizes.iconBox]): its glyph ([Sizes.icon]) stands in the middle, this far from its edge. */
    public val iconBox: Dp = (Sizes.iconBox - Sizes.icon) / 2
}
