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
    fun unknownNamesArePassedOverAndMissingTabsFollowInTheirOwnOrder() {
        val shown = shownTabs(listOf("Garden" to "Home", "Remote" to "Weather", "Remote" to "Tv"))

        assertEquals(listOf(Tab.Remote, Tab.Home, Tab.Music, Tab.Lights), shown.map { it.tab })
        assertEquals(Glyph.Remote, shown.first().glyph)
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
            defaultTabs.moved(Tab.Home, before = Tab.Lights, after = Tab.Remote).map { it.tab },
        )
        assertEquals(
            listOf(Tab.Music, Tab.Remote, Tab.Lights, Tab.Home),
            defaultTabs.moved(Tab.Home, before = null, after = Tab.Lights).map { it.tab },
        )
        assertEquals(
            listOf(Tab.Lights, Tab.Home, Tab.Music, Tab.Remote),
            defaultTabs.moved(Tab.Lights, before = Tab.Home, after = null).map { it.tab },
        )
    }

    @Test
    fun aTabChoosesAmongItsOwnGlyphAndTheFreeOnes() {
        val choice = defaultTabs.glyphsFor(Tab.Music)

        assertEquals(tabGlyphs.size - 3, choice.size)
        assertTrue(Glyph.Music in choice)
        assertTrue(Glyph.Home !in choice && Glyph.Remote !in choice && Glyph.Lights !in choice)
    }

    @Test
    fun aChosenGlyphReplacesTheTabsOwn() {
        val shown = defaultTabs.withGlyph(Tab.Lights, Glyph.Illuminance)

        assertEquals(Glyph.Illuminance, shown.first { it.tab == Tab.Lights }.glyph)
        assertEquals(defaultTabs.map { it.tab }, shown.map { it.tab })
    }
}
