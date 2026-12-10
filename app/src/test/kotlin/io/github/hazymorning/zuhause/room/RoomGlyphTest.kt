package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.design.icon.Glyph
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomGlyphTest {
    @Test
    fun `a room's name tells its glyph, in German and in English`() {
        val expected =
            mapOf(
                "Wohnzimmer" to Glyph.Room,
                "Living Room" to Glyph.Room,
                "Küche" to Glyph.Kitchen,
                "Esszimmer" to Glyph.Dining,
                "Schlafzimmer" to Glyph.Bed,
                "Gästezimmer" to Glyph.Bed,
                "Master Bedroom" to Glyph.Bed,
                "Kinderzimmer" to Glyph.Toys,
                "Badezimmer" to Glyph.Bath,
                "Gästebad" to Glyph.Bath,
                "Gäste-WC" to Glyph.Toilet,
                "Arbeitszimmer" to Glyph.Office,
                "Home Office" to Glyph.Office,
                "Flur" to Glyph.DoorOpen,
                "Treppenhaus" to Glyph.DoorOpen,
                "Garage" to Glyph.Car,
                "Garten" to Glyph.Garden,
                "Backyard" to Glyph.Garden,
                "Terrasse" to Glyph.WeatherSunny,
                "Balkon" to Glyph.WeatherSunny,
                "Keller" to Glyph.Storage,
                "Dachboden" to Glyph.Storage,
                "Hauswirtschaftsraum" to Glyph.Washer,
                "Fitnessraum" to Glyph.Gym,
                "Heimkino" to Glyph.Tv,
                "Werkstatt" to Glyph.Workshop,
                "Musikzimmer" to Glyph.Music,
                "Bibliothek" to Glyph.Library,
                "Ankleide" to Glyph.Closet,
                "Heizungsraum" to Glyph.Heating,
                "Technikraum" to Glyph.Energy,
                "Obergeschoss" to Glyph.Home,
            )
        assertEquals(expected, expected.mapValues { (name, _) -> roomGlyph(icon = null, names = listOf(name)) })
    }

    @Test
    fun `a name that tells two kinds takes the one it is`() {
        assertEquals(Glyph.Pool, roomGlyph(icon = null, names = listOf("Schwimmbad")))
        assertEquals(Glyph.Washer, roomGlyph(icon = null, names = listOf("Waschküche")))
        assertEquals(Glyph.Kitchen, roomGlyph(icon = null, names = listOf("Speisekammer")))
        assertEquals(Glyph.Kitchen, roomGlyph(icon = null, names = listOf("Wohnküche")))
        assertEquals(Glyph.Home, roomGlyph(icon = null, names = listOf("Wohnung")))
        assertEquals(Glyph.Bath, roomGlyph(icon = null, names = listOf("Bad/WC")))
        assertEquals(Glyph.Gym, roomGlyph(icon = null, names = listOf("Fitnessecke")))
    }

    @Test
    fun `a short word counts only as a word of its own`() {
        assertEquals(Glyph.Car, roomGlyph(icon = null, names = listOf("Car Park")))
        assertEquals(Glyph.Room, roomGlyph(icon = null, names = listOf("Oscar")))
    }

    @Test
    fun `the icon chosen in Home Assistant goes first, then the first name that tells a kind`() {
        assertEquals(Glyph.Bed, roomGlyph(icon = "mdi:bed-king-outline", names = listOf("Küche")))
        assertEquals(Glyph.Kitchen, roomGlyph(icon = "mdi:stove", names = listOf("Wohnzimmer")))
        assertEquals(Glyph.Room, roomGlyph(icon = "mdi:sofa", names = listOf("Küche")))
        assertEquals(Glyph.Toys, roomGlyph(icon = "mdi:alpha-l-box", names = listOf("Lea", "Kinderzimmer")))
        assertEquals(Glyph.Dining, roomGlyph(icon = null, names = listOf("Jonas", "dining_room")))
    }

    @Test
    fun `a room that tells nothing shows the sofa of every room`() {
        assertEquals(Glyph.Room, roomGlyph(icon = null, names = listOf("Lea", "raum_3")))
        assertEquals(Glyph.Room, roomGlyph(icon = null, names = emptyList()))
    }
}
