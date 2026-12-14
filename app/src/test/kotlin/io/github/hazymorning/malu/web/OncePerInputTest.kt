package io.github.hazymorning.malu.web

import android.view.MotionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OncePerInputTest {
    /** Whether a short dialog shows on the dashboard for [input], the last of which came at [lastInput]. */
    private fun shows(dialogs: OncePerInput, input: Long, lastInput: Long, now: Long, covered: Boolean = false) =
        dialogShows(covered, preview = false, length = 12, dialogs, input, lastInput, now)

    @Test
    fun aDialogShowsOnceForEachTouch() {
        val dialogs = OncePerInput()
        assertTrue(shows(dialogs, input = 1, lastInput = 10_000, now = 10_200))
        // alert() again and again, as from setInterval: no new touch, no new dialog.
        assertFalse(shows(dialogs, input = 1, lastInput = 10_000, now = 10_700))
        assertFalse(shows(dialogs, input = 1, lastInput = 10_000, now = 11_200))
        assertTrue(shows(dialogs, input = 2, lastInput = 12_000, now = 12_100))
    }

    @Test
    fun noneWithoutARecentTouch() {
        assertFalse(shows(OncePerInput(), input = 0, lastInput = 0, now = 10_000))
        assertFalse(shows(OncePerInput(), input = 1, lastInput = 10_000, now = 70_000))
    }

    @Test
    fun noneAboveAnotherScreenOfTheApp() {
        val dialogs = OncePerInput()
        assertFalse(shows(dialogs, input = 1, lastInput = 10_000, now = 10_200, covered = true))
        assertFalse(shows(dialogs, input = 2, lastInput = 12_000, now = 12_100, covered = true))
    }

    @Test
    fun noneInThePreview() {
        // The preview runs code that may only have been pasted to look at, while its prompt reads like the app's own.
        val dialogs = OncePerInput()
        assertFalse(dialogShows(covered = false, preview = true, length = 40, dialogs, input = 1, lastInput = 10_000, now = 10_100))
        assertFalse(dialogShows(covered = false, preview = true, length = 40, dialogs, input = 2, lastInput = 12_000, now = 12_100))
    }

    @Test
    fun noneTooLongToLayOut() {
        val dialogs = OncePerInput()
        assertFalse(dialogShows(covered = false, preview = false, length = 2_000_000, dialogs, input = 1, lastInput = 10_000, now = 10_100))
        // The touch is left for a short one.
        assertTrue(dialogShows(covered = false, preview = false, length = 300, dialogs, input = 1, lastInput = 10_000, now = 10_200))
    }

    @Test
    fun aTapThatOpensSettingsOpensNoDialogAboveThem() {
        val dialogs = OncePerInput()
        assertTrue(opensSettings(dialogs, input = 1, lastInput = 10_000, now = 10_050))
        // Settings covers the page only from its next frame on; the alert() of the same tap comes before that.
        assertFalse(shows(dialogs, input = 1, lastInput = 10_000, now = 10_060))
        assertTrue(shows(dialogs, input = 2, lastInput = 15_000, now = 15_100))
        // A dialog holds the page's script until it is answered; Settings may still open after it.
        assertTrue(opensSettings(dialogs, input = 2, lastInput = 15_000, now = 17_000))
        // Not without a touch.
        assertFalse(opensSettings(OncePerInput(), input = 0, lastInput = 0, now = 10_000))
        assertFalse(opensSettings(OncePerInput(), input = 1, lastInput = 10_000, now = 16_000))
    }

    @Test
    fun twoRemovalsAfterOneTouchRemoveOneModule() {
        val removals = OncePerInput()
        val removed = listOf("lights", "heating", "doors").filter {
            editAllowed(editing = true, removals, input = 1, lastInput = 10_000, now = 10_100)
        }
        assertEquals(listOf("lights"), removed)
        // The next drag to the bin is a new touch.
        assertTrue(editAllowed(editing = true, removals, input = 2, lastInput = 13_000, now = 13_050))
    }

    @Test
    fun oneRemovalForEachTouchHoweverLongTheFingerMoves() {
        var input = 0L
        var lastInput = 0L
        fun touch(action: Int, at: Long) {
            if (startsInput(action)) input++
            lastInput = at
        }
        val removals = OncePerInput()
        touch(MotionEvent.ACTION_DOWN, 10_000)
        // A page posts a removal with every move of one drag, as from its own pointermove handler.
        var removed = 0
        for (move in 1..120) {
            touch(MotionEvent.ACTION_MOVE, 10_000L + 8 * move)
            if (editAllowed(editing = true, removals, input, lastInput, now = lastInput + 1)) removed++
        }
        touch(MotionEvent.ACTION_UP, 11_000)
        assertEquals(1, removed)
        // The next touch removes the next one.
        touch(MotionEvent.ACTION_DOWN, 12_000)
        assertTrue(editAllowed(editing = true, removals, input, lastInput, now = 12_400))
        // A drop on the bin at the end of a long drag counts, as the finger moved until then.
        val drop = OncePerInput()
        touch(MotionEvent.ACTION_DOWN, 20_000)
        for (move in 1..1_200) touch(MotionEvent.ACTION_MOVE, 20_000L + 8 * move)
        touch(MotionEvent.ACTION_UP, 29_700)
        assertTrue(editAllowed(editing = true, drop, input, lastInput, now = 29_710))
    }

    @Test
    fun aModulesSheetOpensOnlyRightAfterATouchAndOnceForIt() {
        val edits = OncePerInput()
        // Posted every frame while nobody touches the page, as to keep a sheet above the Undo of a removed module.
        assertFalse(editAllowed(editing = true, edits, input = 0, lastInput = 0, now = 10_000))
        assertFalse(editAllowed(editing = true, edits, input = 3, lastInput = 10_000, now = 16_000))
        assertTrue(editAllowed(editing = true, edits, input = 4, lastInput = 20_000, now = 20_050))
        assertFalse(editAllowed(editing = true, edits, input = 4, lastInput = 20_000, now = 20_070))
        // The touch that removed a module opens no sheet above its Undo.
        val removal = OncePerInput()
        assertTrue(editAllowed(editing = true, removal, input = 5, lastInput = 30_000, now = 30_010))
        assertFalse(editAllowed(editing = true, removal, input = 5, lastInput = 30_000, now = 30_020))
        // Nothing while the dashboard is not edited.
        assertFalse(editAllowed(editing = false, OncePerInput(), input = 6, lastInput = 40_000, now = 40_010))
    }
}
