package io.github.hazymorning.malu.ha

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class StoredStateTest {
    private fun entity(id: String, attributes: String) =
        EntityState(id, "home", Json.parseToJsonElement(attributes).jsonObject)

    @Test
    fun wherePeopleAreIsNeverStored() {
        val anna = entity("person.anna", """{"friendly_name":"Anna","latitude":52.52,"longitude":13.4,"gps_accuracy":12}""")
        val stored = anna.forStorage()
        assertEquals(listOf("friendly_name", "latitude", "longitude", "gps_accuracy"), stored.attributes.keys.toList())
        assertEquals(JsonNull, stored.attributes["latitude"])
        assertEquals(JsonNull, stored.attributes["gps_accuracy"])
        assertEquals("Anna", stored.friendlyName)
    }

    @Test
    fun anEntityWithoutAPlaceStaysAsItIs() {
        val lamp = entity("light.desk", """{"friendly_name":"Desk","brightness":120}""")
        assertSame(lamp, lamp.forStorage())
    }
}
