package io.github.hazymorning.zuhause.card

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class NameInRoomTest {
    private val german = Locale.GERMANY

    @Test
    fun `a name that starts with its room's name as a word of its own loses it`() {
        assertEquals("Deckenlampe", nameInRoom("Wohnzimmer Deckenlampe", "Wohnzimmer", german))
        assertEquals("Spot", nameInRoom("Küche - Spot", "Küche", german))
        assertEquals("Licht", nameInRoom("küche licht", "Küche", german))
        assertEquals("TV", nameInRoom("Wohnzimmer: TV", "Wohnzimmer", german))
    }

    @Test
    fun `a name stays whole where the room's name is not a word of its own or nothing but a number follows`() {
        assertEquals("Wohnzimmerlampe", nameInRoom("Wohnzimmerlampe", "Wohnzimmer", german))
        assertEquals("Badezimmer Licht", nameInRoom("Badezimmer Licht", "Bad", german))
        assertEquals("Wohnzimmer", nameInRoom("Wohnzimmer", "Wohnzimmer", german))
        assertEquals("Wohnzimmer 2", nameInRoom("Wohnzimmer 2", "Wohnzimmer", german))
        assertEquals("Wohnzimmer's lamp", nameInRoom("Wohnzimmer's lamp", "Wohnzimmer", Locale.UK))
    }

    @Test
    fun `a name without a room stays whole`() {
        assertEquals("Deckenlampe", nameInRoom("Deckenlampe", null, german))
        assertEquals("Deckenlampe", nameInRoom("Deckenlampe", " ", german))
    }

    @Test
    fun `the room stands beside a name unless the name is the room's alone`() {
        assertEquals("Küche", roomBesides("Spot", "Küche"))
        assertEquals("Küche", roomBesides("Küche 2", "Küche"))
        assertEquals(null, roomBesides("Küche", "Küche"))
        assertEquals(null, roomBesides(" küche", "Küche "))
        assertEquals(null, roomBesides("Spot", null))
    }
}
