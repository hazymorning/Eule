package io.github.hazymorning.zuhause.design.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Every distance of the app, each named for what it does, so that no screen picks a number: a layout asks what lies
 * between two things, or what kind of thing holds them, and takes the one role that answers. All lie on a 4 dp grid,
 * and this is the one place that writes them; the design check turns away a distance written anywhere else.
 *
 * Between things, the more they belong together, the less lies between them, in five steps, each half as much again
 * as the one before at least, so that the eye tells them apart at once: [line], [related], [item], [group] and
 * [section]. A heading lies nearer to what it heads than to what comes before it ([heading]).
 *
 * Inside a thing, its kind decides how far its content stays from its edges: [pill] in a small rounded control, [row]
 * above and below the words of a row, [inset] in every surface, [page] around every screen and sheet. A field or a
 * wide button is a row in a surface of its own, so it keeps [inset] at its sides and [row] above and below its words;
 * a compact key, three or more to a row, keeps [related] at its sides, so that its words have its width.
 */
public object Spacing {
    /** Between the lines of one thing's words: a name and the state under it, a label and its value. */
    public val line: Dp = 4.dp

    /**
     * Between the parts of one small thing: an icon and its words, a field's label and the field; and at the sides
     * of a compact key.
     */
    public val related: Dp = 8.dp

    /**
     * Between things of one kind, across and down: the tiles of a grid, the keys of a pad, the buttons of a bar, and
     * the icon, the words and the control of a row.
     */
    public val item: Dp = 12.dp

    /** Between the groups of a page or a sheet: a sheet's blocks, the fields of a page that edits something. */
    public val group: Dp = 24.dp

    /**
     * Between the sections of a page, above each one, whether it has a heading or not: far more than between two of
     * its tiles, so that a section stands as one, with room around it.
     */
    public val section: Dp = 40.dp

    /**
     * Between a heading's row and what it heads; with the row's own air, 16 dp under the words, much less than
     * [section] above them, so that a heading belongs to what follows it. Without a heading there is no such gap.
     */
    public val heading: Dp = 12.dp

    /** Inside a small rounded control: a chip, a tab, a note. */
    public val pill: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

    /**
     * Above and below the words of a row: of a list, such as a setting, a day of the forecast or an option of a menu,
     * and of a field or a wide button.
     */
    public val row: Dp = 12.dp

    /**
     * Inside every surface, such as a tile, a card or a block: the same on all four sides. A field or a wide button
     * keeps it at its sides only.
     */
    public val inset: Dp = 16.dp

    /** The margin of every screen and sheet: the line every first element starts on. */
    public val page: Dp = 20.dp

    /** Between a sheet and the sides of the screen where it has room: wider than [page], so it sits inside the page. */
    public val sheetSide: Dp = 32.dp

    /**
     * Around the words in the lower corner of a room's card in Home's row of rooms, in place of [inset]: as far from
     * the card's side as from its foot, under the letters of their last line, and more than [inset], so that the words
     * stand in the picture, clear of the card's rounded corner.
     */
    public val roomCardWords: Dp = 28.dp

    /**
     * Under the last thing of a page that scrolls, above what floats at the screen's foot: a tile's height and a
     * little, far more than between two sections, so that the page does not end at the dock and its last cards come
     * up to where they are easy to reach.
     */
    public val pageEnd: Dp = 160.dp
}
