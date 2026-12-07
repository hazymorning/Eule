package io.github.hazymorning.zuhause.feature.now

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rows of the list of what is going on now as entries come and go. */
class ComingAndGoingTest {
    private val first = entry("first")
    private val second = entry("second")
    private val third = entry("third")

    @Test
    fun theRowsThereAsTheListOpensAreThereAtOnce() {
        val rows = ComingAndGoing(listOf(first, second))
        assertEquals(listOf("first", "second"), rows.keys())
        assertTrue(rows.shown.all { it.presence.currentState && it.presence.targetState })
    }

    @Test
    fun anEntryThatComesGrowsInWhereItStands() {
        val rows = ComingAndGoing(listOf(first, third))
        rows.show(listOf(first, second, third))
        assertEquals(listOf("first", "second", "third"), rows.keys())
        val coming = rows.shown[1].presence
        assertFalse(coming.currentState)
        assertTrue(coming.targetState)
    }

    @Test
    fun anEntryThatGoesStaysWhereItStoodWhileItShrinksAway() {
        val rows = ComingAndGoing(listOf(first, second, third))
        rows.show(listOf(first, third))
        assertEquals(listOf("first", "second", "third"), rows.keys())
        assertFalse(rows.shown[1].presence.targetState)
    }

    @Test
    fun theFirstEntryThatGoesStaysFirst() {
        val rows = ComingAndGoing(listOf(first, second))
        rows.show(listOf(second))
        assertEquals(listOf("first", "second"), rows.keys())
        assertFalse(rows.shown[0].presence.targetState)
    }

    @Test
    fun anEntryThatStaysKeepsItsRowAndShowsWhatItSaysNow() {
        val rows = ComingAndGoing(listOf(first, second))
        val before = rows.shown[1].presence
        val changed = second.copy(order = 1)
        rows.show(listOf(first, changed))
        assertSame(before, rows.shown[1].presence)
        assertEquals(changed, rows.shown[1].entry)
    }

    @Test
    fun anEntryThatComesBackWhileItGoesComesAsAnewInOneRow() {
        val rows = ComingAndGoing(listOf(first, second))
        val before = rows.shown[1].presence
        rows.show(listOf(first))
        rows.show(listOf(first, second))
        assertEquals(listOf("first", "second"), rows.keys())
        assertNotSame(before, rows.shown[1].presence)
        assertTrue(rows.shown[1].presence.targetState)
    }

    private fun ComingAndGoing.keys() = shown.map { it.entry.key }
}
