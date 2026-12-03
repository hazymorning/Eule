package io.github.hazymorning.zuhause.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutChangeRecordTest {
    private val home = TabChoice(tab = "Home", glyph = "Home")
    private val lights = TabChoice(tab = "Lights", glyph = "Lights")

    @Test
    fun `undo takes back a move of the tabs`() {
        val moved = LayoutChangeRecord(tabs = listOf(home, lights)).withTabs(listOf(lights, home))
        assertEquals(listOf(lights, home), moved.tabs)
        assertTrue(moved.canUndo)
        assertEquals(listOf(home, lights), moved.undone().tabs)
        assertFalse(moved.undone().canUndo)
    }

    @Test
    fun `the same tabs again are no step`() {
        val record = LayoutChangeRecord(tabs = listOf(home, lights))
        assertEquals(record, record.withTabs(listOf(home, lights)))
    }

    @Test
    fun `a step from before the tabs were kept with it leaves the tabs as they are`() {
        val record = LayoutChangeRecord(undo = listOf(emptyList()), tabs = listOf(lights, home))
        assertEquals(listOf(lights, home), record.undone().tabs)
    }

    @Test
    fun `undo past a step from before the tabs were kept takes back the newer tabs first`() {
        val older = LayoutChangeRecord(undo = listOf(emptyList()), tabs = listOf(home, lights))
        val moved = older.withTabs(listOf(lights, home)).undone()
        assertEquals(listOf(home, lights), moved.tabs)
        assertEquals(listOf(home, lights), moved.undone().tabs)
    }
}
