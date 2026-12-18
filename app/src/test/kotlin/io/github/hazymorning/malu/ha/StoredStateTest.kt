package io.github.hazymorning.malu.ha

import io.github.hazymorning.malu.data.Catalog
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class StoredStateTest {
    private fun entity(id: String, attributes: String, state: String = "home") =
        EntityState(id, state, Json.parseToJsonElement(attributes).jsonObject, "2026-12-14T07:58:00+00:00", "2026-12-14T08:00:00+00:00")

    private val anna = entity("person.anna", """{"friendly_name":"Anna","latitude":52.52,"longitude":13.4,"gps_accuracy":12}""")
    private val android = entity(
        "sensor.phone_geocoded_location",
        """{"friendly_name":"Phone Geocoded Location","location":[52.52,13.4],"name":"12","thoroughfare":"Musterstraße",
        "sub_thoroughfare":"12","postal_code":"10115","locality":"Berlin","country":"Germany","iso_country_code":"DE"}""",
        state = "Musterstraße 12, 10115 Berlin, Germany",
    )
    private val iphone = entity(
        "sensor.iphone_geocoded_location",
        """{"friendly_name":"iPhone Geocoded Location","Location":[52.52,13.4],"Name":"Musterstraße 12","Thoroughfare":"Musterstraße",
        "Postal Code":"10115","Locality":"Berlin","ISO Country Code":"DE","Time Zone":"Europe/Berlin"}""",
        state = "Musterstraße 12\n10115 Berlin\nGermany",
    )
    private val camera = entity(
        "camera.front_door",
        """{"friendly_name":"Front Door","access_token":"secret","entity_picture":"/api/camera_proxy/camera.front_door?token=secret",
        "brand":"Acme"}""",
        state = "idle",
    )
    private val thermometer = entity(
        "sensor.kitchen_temperature",
        """{"friendly_name":"Kitchen","device_class":"temperature","unit_of_measurement":"°C","state_class":"measurement"}""",
        state = "21.4",
    )

    private fun text(entity: EntityState, name: String) = (entity.attributes[name] as? JsonPrimitive)?.takeIf { it.isString }?.content

    @Test
    fun wherePeopleAreIsNeverStored() {
        val stored = anna.forStorage()
        assertEquals(listOf("friendly_name", "latitude", "longitude", "gps_accuracy"), stored.attributes.keys.toList())
        assertEquals(JsonNull, stored.attributes["latitude"])
        assertEquals(JsonNull, stored.attributes["gps_accuracy"])
        assertEquals("Anna", stored.friendlyName)
        assertEquals("home", stored.state)
    }

    @Test
    fun anEntityWithoutAPlaceStaysAsItIs() {
        val lamp = entity("light.desk", """{"friendly_name":"Desk","brightness":120}""", state = "on")
        assertSame(lamp, lamp.forStorage())
    }

    @Test
    fun anAddressIsNeverStoredInWholeOrInParts() {
        for (phone in listOf(android, iphone)) {
            val stored = phone.forStorage()
            assertEquals(phone.entityId, "", stored.state)
            assertEquals(phone.attributes.keys, stored.attributes.keys)
            for (part in listOf("location", "name", "thoroughfare", "postal_code", "locality", "iso_country_code")) {
                val name = stored.attributes.keys.single { it.lowercase().replace(' ', '_') == part }
                assertEquals("${phone.entityId} $name", JsonNull, stored.attributes[name])
            }
            assertEquals(phone.friendlyName, stored.friendlyName)
        }
    }

    @Test
    fun aCamerasTokenIsNeverStored() {
        val stored = camera.forStorage()
        assertEquals(JsonNull, stored.attributes["access_token"])
        assertEquals(JsonNull, stored.attributes["entity_picture"])
        assertEquals("Acme", text(stored, "brand"))
        assertEquals("idle", stored.state)
        val face = entity("person.sam", """{"friendly_name":"Sam","entity_picture":"/api/image/serve/sam/512x512"}""")
        assertSame(face, face.forStorage())
    }

    @Test
    fun aPictureAddressWithATokenIsNeverStored() {
        val player = entity(
            "media_player.living_room",
            """{"friendly_name":"Living Room","media_title":"Song",
            "entity_picture":"/api/media_player_proxy/media_player.living_room?token=secret&cache=1",
            "entity_picture_local":"/api/media_player_proxy/media_player.living_room?token=secret"}""",
            state = "playing",
        )
        val stored = player.forStorage()
        assertEquals(JsonNull, stored.attributes["entity_picture"])
        assertEquals(JsonNull, stored.attributes["entity_picture_local"])
        assertEquals("Song", text(stored, "media_title"))
        assertEquals("playing", stored.state)
    }

    @Test
    fun theCatalogKeepsWhatAnEntityIsButNotWhereAnyoneIsOrWhen() {
        for (place in listOf(anna, entity("device_tracker.phone", """{"source_type":"gps","latitude":52.52}"""), entity("zone.home", """{"persons":["person.anna"]}""", state = "1"))) {
            val stored = place.forCatalog()
            assertEquals(place.entityId, "", stored.state)
            assertEquals(place.attributes.keys, stored.attributes.keys)
            assertNull(stored.lastChanged)
            assertNull(stored.lastUpdated)
        }
        assertEquals(JsonNull, anna.forCatalog().attributes["latitude"])
        assertEquals("Anna", anna.forCatalog().friendlyName)
        assertEquals("", android.forCatalog().state)
        assertFalse(android.forCatalog().attributes.values.any { it is JsonPrimitive && it.isString && "Muster" in it.content })
        assertEquals(JsonNull, camera.forCatalog().attributes["access_token"])
        assertEquals(JsonNull, camera.forCatalog().attributes["brand"])
        assertEquals("idle", camera.forCatalog().state)
        val reading = thermometer.forCatalog()
        assertEquals("21.4", reading.state)
        assertEquals("°C", text(reading, "unit_of_measurement"))
        assertEquals("temperature", text(reading, "device_class"))
        assertEquals("Kitchen", reading.friendlyName)
        assertEquals(JsonNull, reading.attributes["state_class"])
    }

    @Test
    fun theCatalogKeepsWhatAnEntityCanDoAndBeSetTo() {
        val tv = entity(
            "media_player.tv",
            """{"friendly_name":"TV","supported_features":21437,"source_list":["HDMI 1","Netflix"],"source":"Netflix","media_title":"Dark"}""",
            state = "playing",
        ).forCatalog()
        assertEquals(21437, (tv.attributes["supported_features"] as JsonPrimitive).content.toInt())
        assertEquals(Json.parseToJsonElement("""["HDMI 1","Netflix"]"""), tv.attributes["source_list"])
        assertEquals(JsonNull, tv.attributes["media_title"])
        assertEquals("playing", tv.state)
        val lights = entity(
            "light.living_room",
            """{"friendly_name":"Living Room","entity_id":["light.a","light.b"],"supported_color_modes":["color_temp"],"brightness":160}""",
            state = "on",
        ).forCatalog()
        assertEquals(Json.parseToJsonElement("""["light.a","light.b"]"""), lights.attributes["entity_id"])
        assertEquals(Json.parseToJsonElement("""["color_temp"]"""), lights.attributes["supported_color_modes"])
        assertEquals(JsonNull, lights.attributes["brightness"])
        val choices = entity("input_select.mode", """{"friendly_name":"Mode","options":["Home","Away"]}""", state = "Home").forCatalog()
        assertEquals(Json.parseToJsonElement("""["Home","Away"]"""), choices.attributes["options"])
    }

    @Test
    fun whatAPhoneTellsAlongWithAnAddressIsNeverStored() {
        val pixel = entity(
            "sensor.pixel_geocoded_location",
            """{"friendly_name":"Pixel Geocoded Location","administrative_area":"Berlin","country":"Germany","iso_country_code":"DE",
            "locality":"Berlin","location":[52.52,13.4],"name":"Praxis Dr. Muster","phone":"+49 30 1234567","premises":null,
            "postal_code":"10115","sub_administrative_area":null,"sub_locality":"Mitte","sub_thoroughfare":"12",
            "thoroughfare":"Musterstraße","url":"https://praxis-muster.example"}""",
            state = "Musterstraße 12, 10115 Berlin, Germany",
        )
        val ios = entity(
            "sensor.iphone_geocoded_location",
            """{"friendly_name":"iPhone Geocoded Location","Name":"Café Kranz","Thoroughfare":"Musterstraße","Postal Code":"10115",
            "Time Zone":"Europe/Berlin","Zones":["Praxis"],"Areas Of Interest":["Tiergarten"]}""",
            state = "Musterstraße 12",
        )
        for (phone in listOf(pixel, ios)) {
            val stored = phone.forStorage()
            assertEquals(phone.attributes.keys, stored.attributes.keys)
            assertEquals(phone.entityId, setOf("friendly_name"), stored.attributes.filterValues { it != JsonNull }.keys)
            assertEquals(phone.friendlyName, stored.friendlyName)
            assertEquals("", stored.state)
        }
    }

    @Test
    fun theCatalogKeepsOfWhatASensorSaysOnlyANumber() {
        val words = listOf(
            entity("sensor.pixel_wifi_connection", """{"friendly_name":"Pixel Wi-Fi Connection","icon":"mdi:wifi"}""", state = "PraxisMuster-Gast"),
            entity("sensor.pixel_wifi_bssid", """{"friendly_name":"Pixel Wi-Fi BSSID"}""", state = "aa:bb:cc:dd:ee:ff"),
            entity("sensor.pixel_next_alarm", """{"device_class":"timestamp"}""", state = "2026-12-15T05:30:00+00:00"),
        )
        for (sensor in words) assertEquals(sensor.entityId, "", sensor.forCatalog().state)
        assertEquals("21.4", thermometer.forCatalog().state)
        assertEquals("-60", entity("sensor.living_room_signal", """{"unit_of_measurement":"dBm"}""", state = "-60").forCatalog().state)
        assertEquals("on", entity("binary_sensor.window", """{"device_class":"window"}""", state = "on").forCatalog().state)
    }

    @Test
    fun theCatalogKeepsThatHomeAssistantHasNoStateForAnEntity() {
        for (state in listOf("unavailable", "unknown")) {
            for (id in listOf("person.former_housemate", "device_tracker.old_phone", "sensor.pixel_wifi_connection")) {
                assertEquals(id, state, entity(id, """{"friendly_name":"Gone"}""", state = state).forCatalog().state)
            }
        }
    }

    @Test
    fun aStoredCatalogKeepsNothingOfWhereAnyoneIsAndStaysAsItIsWhenStoredAgain() {
        val old = """
            {"entities":[
            {"entity_id":"device_tracker.pixel","state":"Praxis","attributes":{"source_type":"gps","latitude":52.52,"longitude":13.4,"gps_accuracy":12}},
            {"entity_id":"person.anna","state":"Praxis","attributes":{"friendly_name":"Anna","latitude":52.52,"longitude":13.4}},
            {"entity_id":"sensor.kitchen_temperature","state":"21.4","attributes":{"unit_of_measurement":"°C","device_class":"temperature"}}
            ],"actions":[{"id":"light.turn_on","fields":["brightness"]}]}
        """.trimIndent()
        val read = HaJson.decodeFromString(Catalog.serializer(), old)
        val stored = read.forStorage()
        val text = HaJson.encodeToString(Catalog.serializer(), stored)
        assertFalse(text, "Praxis" in text)
        assertFalse(text, "52.52" in text)
        assertEquals("21.4", stored.entity("sensor.kitchen_temperature")?.state)
        assertEquals("Anna", stored.entity("person.anna")?.friendlyName)
        assertEquals(read.actions, stored.actions)
        assertEquals(stored, stored.forStorage())
    }
}
