package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The spacing scale on a 4 dp grid, and the few distances that give the screens their rhythm. Anything between two
 * things is one of these; a layout that needs another value is asking for a component.
 */
public object Spacing {
    public val xxs: Dp = 2.dp
    public val xs: Dp = 4.dp
    public val s: Dp = 8.dp
    public val m: Dp = 12.dp
    public val l: Dp = 16.dp
    public val xl: Dp = 20.dp
    public val xxl: Dp = 24.dp
    public val xxxl: Dp = 32.dp

    /** The margin of every screen and sheet: the line every first element starts on. */
    public val page: Dp = xl

    /** Between a sheet and the sides of the screen where it has room: wider than [page], so it sits inside the page. */
    public val sheetSide: Dp = xxxl

    /** Between the tiles of a grid, across and down. */
    public val grid: Dp = m

    /** Inside a tile, a card, a block: the same on all four sides. */
    public val inset: Dp = l

    /**
     * Under the name at the foot of a room's card in Home's row of rooms, in place of [inset]: more, so that the words
     * stand up in the picture, clear of the card's rounded foot.
     */
    public val roomCardFoot: Dp = 28.dp

    /** Above a section's title row; with the row's own air, 28 dp above the words. */
    public val section: Dp = xxl

    /**
     * Between a section's title row and what it heads; with the row's own air, 16 dp below the words. A section without
     * a title row keeps it over what it holds, so that it still stands apart from the section before it rather than
     * running on from it.
     */
    public val sectionTitle: Dp = m

    /**
     * Under the last thing of a page that scrolls, above what floats at the screen's foot: a tile's height and a
     * little, far more than between two sections, so that the page does not end at the dock and its last cards come
     * up to where they are easy to reach.
     */
    public val pageEnd: Dp = 160.dp

    /**
     * Above and below the app's mark and name at the foot of Settings, in place of [section] above and [pageEnd] below:
     * twice a section's, so that the page ends on them, set apart from all above.
     */
    public val signOff: Dp = 48.dp
}
