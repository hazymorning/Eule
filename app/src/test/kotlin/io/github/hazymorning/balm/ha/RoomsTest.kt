package io.github.hazymorning.balm.ha

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomsTest {
    private val areas = buildJsonArray {
        add(buildJsonObject { put("area_id", "kitchen"); put("name", "Kitchen"); put("picture", "/api/image/serve/k/original") })
        add(buildJsonObject { put("area_id", "living_room"); put("name", "Living Room"); put("temperature_entity_id", "sensor.sofa") })
        add(buildJsonObject { put("area_id", "attic"); put("name", "Attic") })
    }
    private val devices = buildJsonArray {
        add(buildJsonObject { put("id", "lamp"); put("area_id", "living_room") })
        add(buildJsonObject { put("id", "hub"); put("area_id", null as String?) })
        add(buildJsonObject { put("id", "gone"); put("area_id", "cellar") })
    }

    private fun entry(id: String, area: String? = null, device: String? = null, category: Int? = null, hidden: Boolean = false) = buildJsonObject {
        put("ei", id)
        if (area != null) put("ai", area)
        if (device != null) put("di", device)
        if (category != null) put("ec", category)
        if (hidden) put("hb", true)
    }

    private fun entities(vararg entries: JsonObject) = buildJsonObject {
        put("entity_categories", buildJsonObject { put("0", "config"); put("1", "diagnostic") })
        put("entities", buildJsonArray { entries.forEach { add(it) } })
    }

    @Test
    fun anEntityIsInItsOwnAreaElseInItsDevicesArea() {
        val rooms = Rooms.of(
            areas,
            devices,
            entities(
                entry("light.floor", device = "lamp"),
                entry("light.pendant", area = "kitchen", device = "lamp"),
                entry("switch.hub", device = "hub"),
                entry("sensor.loose"),
            ),
        )
        assertEquals("living_room", rooms.areaOf["light.floor"])
        assertEquals("kitchen", rooms.areaOf["light.pendant"])
        assertEquals(null, rooms.areaOf["switch.hub"])
        assertEquals(null, rooms.areaOf["sensor.loose"])
        assertTrue(rooms.leftOut.isEmpty())
    }

    @Test
    fun hiddenEntitiesAndThoseForConfigurationOrDiagnosticsAreLeftOut() {
        val rooms = Rooms.of(
            areas,
            devices,
            entities(
                entry("light.helper", area = "kitchen", hidden = true),
                entry("switch.child_lock", device = "lamp", category = 0),
                entry("sensor.signal", device = "lamp", category = 1),
                entry("light.floor", device = "lamp"),
            ),
        )
        assertEquals(setOf("light.helper", "switch.child_lock", "sensor.signal"), rooms.leftOut)
        assertEquals(mapOf("light.floor" to "living_room"), rooms.areaOf)
    }

    @Test
    fun theAreasKeepHomeAssistantsOrderAndWhatTheyName() {
        val rooms = Rooms.of(areas, devices, entities())
        assertEquals(listOf("kitchen", "living_room", "attic"), rooms.areas.map { it.id })
        assertEquals(listOf("Kitchen", "Living Room", "Attic"), rooms.areas.map { it.name })
        assertEquals("sensor.sofa", rooms.areas[1].temperature)
    }

    @Test
    fun anAreaTheRegistryDoesNotKnowCountsAsNone() {
        val rooms = Rooms.of(
            areas,
            devices,
            entities(entry("light.cellar", device = "gone"), entry("light.shed", area = "shed"), entry("light.porch", area = "shed", device = "lamp")),
        )
        assertEquals(mapOf("light.porch" to "living_room"), rooms.areaOf)
    }

    @Test
    fun answersThatAreMissingOrBrokenMakeNoRooms() {
        assertEquals(Rooms.NONE, Rooms.of(null, null, null))
        val rooms = Rooms.of(JsonPrimitive("no"), buildJsonObject { }, buildJsonArray { })
        assertTrue(rooms.areas.isEmpty() && rooms.areaOf.isEmpty() && rooms.leftOut.isEmpty())
    }
}
