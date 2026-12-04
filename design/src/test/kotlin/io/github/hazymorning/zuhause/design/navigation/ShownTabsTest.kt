package io.github.hazymorning.zuhause.design.navigation

import io.github.hazymorning.zuhause.design.icon.Glyph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShownTabsTest {
    @Test
    fun nothingStoredShowsTheTabsAsTheyCome() {
        assertEquals(defaultTabs, shownTabs(emptyList()))
    }

    @Test
    fun theStoredOrderAndGlyphsShow() {
        val stored = listOf("Lights" to "LightFloor", "Home" to "Star", "Music" to "Speaker", "Remote" to "Tv")

        val shown = shownTabs(stored)

        assertEquals(
            listOf(
                ShownTab(Tab.Lights, Glyph.LightFloor),
                ShownTab(Tab.Home, Glyph.Star),
                ShownTab(Tab.Music, Glyph.Speaker),
                ShownTab(Tab.Remote, Glyph.Tv),
            ),
            shown,
        )
    }

    @Test
    fun unknownNamesArePassedOverAndHomeIsAlwaysThere() {
        val shown = shownTabs(listOf("Garden" to "Home", "Remote" to "Weather", "Remote" to "Tv"))

        assertEquals(listOf(Tab.Home, Tab.Remote), shown.map { it.tab })
        assertEquals(Glyph.Remote, shown.first { it.tab == Tab.Remote }.glyph)
    }

    @Test
    fun aRoomShowsUnderItsNameAndAGoneRoomIsPassedOver() {
        val stored = listOf("Home" to "Home", "room:kitchen" to "", "room:attic" to "")

        val shown = shownTabs(stored, rooms = mapOf("kitchen" to "Küche"))

        assertEquals(listOf("Home", "room:kitchen"), shown.map { it.key })
        assertEquals("Küche", shown.last().name)
    }

    @Test
    fun homeStaysAndNoMoreThanTheMostAreAdded() {
        assertEquals(defaultTabs, defaultTabs.removed(Tab.Home.name))
        assertEquals(defaultTabs.size - 1, defaultTabs.removed(Tab.Music.name).size)

        val rooms = (1..MOST_TABS).map { ShownTab(Tab.Room, room = "room$it", name = "Room $it") }
        val full = rooms.fold(defaultTabs) { tabs, room -> tabs.added(room) }

        assertEquals(MOST_TABS, full.size)
    }

    @Test
    fun settingsIsNoTabToChooseAndAStoredOneIsPassedOver() {
        val shown = shownTabs(listOf("Home" to "Home", "Settings" to "Settings", "Music" to "Music"))

        assertEquals(listOf(Tab.Home, Tab.Music), shown.map { it.tab })
        assertTrue(Tab.Settings !in choosablePlaces && Tab.Room !in choosablePlaces)
        assertEquals(Tab.Settings, settingsTab.tab)
    }

    @Test
    fun aGlyphOutsideTheChoiceGivesWayToTheTabsOwn() {
        val shown = shownTabs(listOf("Home" to "Warning"))

        assertEquals(Glyph.Home, shown.first { it.tab == Tab.Home }.glyph)
    }

    @Test
    fun noTwoTabsWearTheSameGlyph() {
        val shown = shownTabs(listOf("Home" to "Music", "Music" to "Music", "Lights" to "Music"))

        assertEquals(Glyph.Music, shown.first { it.tab == Tab.Home }.glyph)
        assertEquals(shown.size, shown.map { it.glyph }.toSet().size)
    }

    @Test
    fun aDropSetsTheTabDownBetweenTheTwoItLiesBetween() {
        assertEquals(
            listOf(Tab.Music, Tab.Remote, Tab.Home, Tab.Lights),
            defaultTabs.moved(Tab.Home.name, before = Tab.Lights.name, after = Tab.Remote.name).map { it.tab },
        )
        assertEquals(
            listOf(Tab.Music, Tab.Remote, Tab.Lights, Tab.Home),
            defaultTabs.moved(Tab.Home.name, before = null, after = Tab.Lights.name).map { it.tab },
        )
        assertEquals(
            listOf(Tab.Lights, Tab.Home, Tab.Music, Tab.Remote),
            defaultTabs.moved(Tab.Lights.name, before = Tab.Home.name, after = null).map { it.tab },
        )
    }

    @Test
    fun aTabChoosesAmongItsOwnGlyphAndTheFreeOnes() {
        val choice = defaultTabs.glyphsFor(Tab.Music.name)

        assertEquals(tabGlyphs.size - 3, choice.size)
        assertTrue(Glyph.Music in choice)
        assertTrue(Glyph.Home !in choice && Glyph.Remote !in choice && Glyph.Lights !in choice)
    }

    @Test
    fun aChosenGlyphReplacesTheTabsOwn() {
        val shown = defaultTabs.withGlyph(Tab.Lights.name, Glyph.Illuminance)

        assertEquals(Glyph.Illuminance, shown.first { it.tab == Tab.Lights }.glyph)
        assertEquals(defaultTabs.map { it.tab }, shown.map { it.tab })
    }
}
