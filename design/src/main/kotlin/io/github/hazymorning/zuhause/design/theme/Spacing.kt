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
 * above and below the words of a row, [inset] in every surface, [page] around every screen, [sheet] around every
 * sheet. A field or a wide button is a row in a surface of its own, so it keeps [inset] at its sides and [row] above
 * and below its words; a compact key, three or more to a row, keeps [related] at its sides, so that its words have its
 * width.
 *
 * A sheet stands on two upright lines and no more: its margin ([sheet]), where its controls, its glyph's ink and its
 * switch end, and its content line, [sheetInset] further in, where every word starts and ends, its title as the label
 * and the value of a slider or a row. [sheetInset] alone keeps off the grid, as it is what joins the two lines.
 */
public object Spacing {
    /** Between the lines of one thing's words: a name and the state under it, a label and its value. */
    public val line: Dp = 4.dp

    /**
     * Between the parts of one small thing: an icon and its words, a field's label and the field; between the controls
     * of one group on a sheet, such as a lamp's sliders or a blind's keys, which belong together far more than to what
     * lies a group's gap ([group]) around them; at the sides of a compact key; and over and under the words of a row of
     * a list, such as a setting, where they need more room than the row's height leaves them.
     */
    public val related: Dp = 8.dp

    /**
     * Between things of one kind, across and down: the tiles of a grid, the keys of a pad, the buttons of a bar, and
     * the icon, the words and the control of a row.
     */
    public val item: Dp = 12.dp

    /**
     * Between the groups of a page or a sheet: a sheet's head and its controls, its blocks and its foot, the fields of
     * a page that edits something; three times what lies between the controls of one group ([related]), so that the
     * eye takes each group as one.
     */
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
     * Above and below the words of a day of the forecast, an option of a menu, a dropdown's row, a field or a wide
     * button.
     */
    public val row: Dp = 12.dp

    /**
     * Inside every surface, such as a tile, a card or a block: the same on all four sides. A field or a wide button
     * keeps it at its sides only.
     */
    public val inset: Dp = 16.dp

    /** The margin of every screen: the line every first element starts on. */
    public val page: Dp = 20.dp

    /**
     * The margin of a sheet at its sides: the outer of its two lines, where its controls, its glyph's ink and its
     * switch end, a little wider than a screen's, as a sheet's controls keep clear of its corners.
     */
    public val sheet: Dp = 24.dp

    /**
     * Under the last of what a sheet holds, its foot's keys or its last block: well more than its margin at the sides
     * ([sheet]), so that nothing on a sheet sits down on its edge, where on a phone the screen ends and the bar of the
     * phone's gestures runs.
     */
    public val sheetEnd: Dp = 40.dp

    /**
     * Over a sheet's head, to its title's capitals: a little less than its margin at the sides ([sheet]), as the line
     * of a title brings air of its own over them, so that the margin looks as wide all round.
     */
    public val sheetTop: Dp = 20.dp

    /**
     * How far the words of a control or a row of a sheet stand in from its edges, and how far words of their own, such
     * as a group's name or a message, stand in from the sheet's margin: so that every word on a sheet starts on one
     * line with its title, 50 dp in from its edge, the sheet's content line.
     */
    public val sheetInset: Dp = 26.dp

    /**
     * Under the last thing of a page that scrolls, above what floats at the screen's foot: a tile's height and a
     * little, far more than between two sections, so that the page does not end at the dock and its last cards come
     * up to where they are easy to reach.
     */
    public val pageEnd: Dp = 160.dp
}
