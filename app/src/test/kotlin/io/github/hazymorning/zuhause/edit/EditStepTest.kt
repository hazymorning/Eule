package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.TabChoice
import org.junit.Assert.assertEquals
import org.junit.Test

class EditStepTest {
    private val lamp = CardKey.OfControl(ControlId("light.lamp"))
    private val spots = CardKey.OfControl(ControlId("light.spots"))
    private val kitchen = RoomId("kitchen")
    private val offLights = LayoutChange.HideIn(LayoutKey.Card(lamp), Container.Lights)
    private val kept = listOf(LayoutChange.Pin(spots), LayoutChange.KeepFavourites)

    @Test
    fun `a step says what it took off, added or moved, whatever keeps the favourites beside it`() {
        val offFavourites = kept + LayoutChange.Hide(LayoutKey.Card(lamp), fromFavouritesOnly = true)
        val move = LayoutChange.Move(Container.Favourites, listOf(LayoutKey.Card(lamp)), emptyList(), emptyMap())
        val steps =
            listOf(listOf(offLights), offFavourites, kept + LayoutChange.Pin(lamp), kept + move).map(::stepTo)
        assertEquals(listOf(EditStep.Removed, EditStep.Removed, EditStep.Added, EditStep.Moved), steps)
    }

    @Test
    fun `a step that only wrote one setting says which`() {
        val settings =
            listOf(
                LayoutChange.Resize(lamp, CardSize.Wide),
                LayoutChange.Rename(LayoutKey.Card(lamp), "Lamp"),
                LayoutChange.SetIcon(lamp, "Scene"),
                LayoutChange.SetForm(Section.Favourites, SectionForm.Row),
                LayoutChange.SetBackdrop(kitchen, "picture"),
                LayoutChange.CreateRoom(kitchen, "Kitchen", listOf("Kitchen")),
            )
        val steps =
            listOf(
                EditStep.Sized,
                EditStep.Renamed,
                EditStep.Glyph,
                EditStep.Form,
                EditStep.Picture,
                EditStep.Room,
            )
        assertEquals(steps, settings.map { stepTo(listOf(it)) })
    }

    @Test
    fun `what came back to a page was added, a setting gone back is that setting, and several kinds gone a reset`() {
        val resized = LayoutChange.Resize(lamp, CardSize.Wide)
        val record = { changes: List<LayoutChange> -> LayoutChangeRecord(changes = changes) }
        val none = record(emptyList())
        assertEquals(EditStep.Added, editStep(before = record(listOf(offLights)), after = none))
        assertEquals(EditStep.Sized, editStep(before = record(listOf(resized)), after = none))
        assertEquals(EditStep.Reset, editStep(before = record(listOf(offLights, resized)), after = none))
    }

    @Test
    fun `a step that arranged the bottom menu says so`() {
        val arranged = LayoutChangeRecord(tabs = listOf(TabChoice(tab = "Home", glyph = "Home")))
        assertEquals(EditStep.Menu, editStep(before = LayoutChangeRecord(), after = arranged))
    }

    private fun stepTo(changes: List<LayoutChange>): EditStep =
        editStep(before = LayoutChangeRecord(), after = LayoutChangeRecord(changes = changes))
}
