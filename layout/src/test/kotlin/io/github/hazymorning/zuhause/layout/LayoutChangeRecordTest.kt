package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.PlayerBundle
import io.github.hazymorning.zuhause.haclient.bundled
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

    @Test
    fun `a bundle is kept as its main player's latest, undone as a step, and taken apart without a trace`() {
        val generated = SelfSetup.generate(tidy, inputFor(tidy))
        val bundle = PlayerBundle(main = TV, members = listOf(TV, SPEAKER))
        val bundled = LayoutChangeRecord().with(LayoutChange.Bundle(bundle), generated)
        assertEquals(listOf(bundle), bundled.changes.bundles())
        val wider = bundle.copy(members = listOf(TV, SPEAKER, KITCHEN))
        val widened = bundled.with(LayoutChange.Bundle(wider), generated)
        val steps = listOf(widened, widened.undone()).map { it.changes.bundles() }
        assertEquals(listOf(listOf(wider), listOf(bundle)), steps)
        assertEquals(emptyList<LayoutChange>(), widened.with(LayoutChange.Unbundle(TV), generated).changes)
        // A player can be in more than one bundle, as an amplifier is in its own and in the TV's it plays for.
        val kitchen = PlayerBundle(main = KITCHEN, members = listOf(KITCHEN, SPEAKER))
        assertEquals(listOf(bundle, kitchen), bundled.with(LayoutChange.Bundle(kitchen), generated).changes.bundles())
    }

    @Test
    fun `a bundled home generates one card for the bundle and none for its other members`() {
        val home = tidy.bundled(listOf(PlayerBundle(main = TV, members = listOf(TV, SPEAKER))))
        val layout = SelfSetup.generate(home, inputFor(home)).with(emptyList())
        val players = layout.rooms.flatMap { room -> room.groups.flatMap { it.cards } }.map { it.mainControl }
        assertTrue(TV in players && SPEAKER !in players)
    }
}

private val TV = ControlId("media_player.living_room_tv")
private val SPEAKER = ControlId("media_player.living_room_speaker")
private val KITCHEN = ControlId("media_player.kitchen_speaker")
