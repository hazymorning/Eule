package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.TabChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EditModeTest {
    private val lamp = CardKey.OfControl(ControlId("light.lamp"))
    private val renamed = LayoutChange.Rename(LayoutKey.Card(lamp), "Lamp")
    private val resized = LayoutChange.Resize(lamp, CardSize.Wide)
    private val home = TabChoice(tab = "Home", glyph = "Home")
    private val lights = TabChoice(tab = "Lights", glyph = "Lights")
    private val start = LayoutChangeRecord(serverId = SERVER, changes = listOf(renamed), tabs = listOf(home))

    @Test
    fun `edit mode tells whether anything changed since it began, and leaving it gives back what it began with`() {
        val editMode = EditMode()
        editMode.enter(start)
        assertTrue(editMode.isOn)
        assertFalse(editMode.hasChanged(start))
        assertTrue(editMode.hasChanged(start.copy(changes = listOf(renamed, resized))))
        assertTrue(editMode.hasChanged(start.copy(tabs = listOf(home, lights))))
        // What Undo could take back is no change of its own.
        assertFalse(editMode.hasChanged(start.copy(undo = listOf(emptyList()))))
        assertEquals(start, editMode.leave())
        assertFalse(editMode.isOn)
        assertFalse(editMode.hasChanged(start.copy(changes = emptyList())))
    }

    @Test
    fun `edit mode that is off has changed nothing and gives back nothing to take back`() {
        val off = EditMode()
        assertFalse(off.isOn)
        assertFalse(off.hasChanged(start))
        assertNull(off.leave())
    }

    @Test
    fun `discarding brings back the changes, the tabs and what Undo takes back as they were, on that server alone`() {
        val began = start.copy(undo = listOf(emptyList()), undoTabs = listOf(emptyList()))
        val now =
            began.copy(
                changes = listOf(renamed, resized),
                undo = began.undo + listOf(listOf(renamed)),
                tabs = listOf(home, lights),
                undoTabs = began.undoTabs + listOf(listOf(home)),
            )
        assertEquals(began, now.restoring(began))
        val other = now.copy(serverId = "other")
        assertSame(other, other.restoring(began))
    }

    private companion object {
        const val SERVER = "server"
    }
}
