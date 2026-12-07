package io.github.hazymorning.zuhause.design.sheet

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Where a sheet ends above and below, at one pixel per dp with a margin of 32: a phone whose status bar is 48 high and
 * whose gestures take no room, as the one that showed a sheet 68 dp under its top and 20 dp over its foot; one with
 * three buttons under a thin status bar; and that phone as its keyboard comes up.
 */
class SheetEndsTest {
    @Test
    fun aSheetKeepsItsMarginPastTheTallerBarAtBothEnds() {
        assertEquals(80 to 80, sheetEnds(top = 48, bottom = 0, keyboard = 0, margin = MARGIN))
        assertEquals(80 to 80, sheetEnds(top = 24, bottom = 48, keyboard = 0, margin = MARGIN))
    }

    @Test
    fun aKeyboardThatComesUpLiftsTheSheetBeforeItShortensIt() {
        // Its foot comes up 12 past the margin over the bar, and its top gives up as much: the sheet keeps its height.
        assertEquals(68 to 92, sheetEnds(top = 24, bottom = 48, keyboard = 60, margin = MARGIN))
        // Up, the sheet stands its margin under the status bar and over the keyboard.
        assertEquals(56 to 332, sheetEnds(top = 24, bottom = 48, keyboard = 300, margin = MARGIN))
    }

    @Test
    fun aKeyboardUnderTheMarginLeavesTheSheetWhereItIs() {
        assertEquals(80 to 80, sheetEnds(top = 24, bottom = 48, keyboard = 40, margin = MARGIN))
    }

    private companion object {
        const val MARGIN = 32
    }
}
