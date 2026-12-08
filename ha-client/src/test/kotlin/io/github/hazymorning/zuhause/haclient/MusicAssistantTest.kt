package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson
import io.github.hazymorning.zuhause.haclient.protocol.DeviceJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityChangesJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityJson
import io.github.hazymorning.zuhause.haclient.protocol.StateJson
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicAssistantTest {
    @Test
    fun `a Music Assistant player stands for its speaker on the speaker's device, and its other players step back`() {
        val home = loaded()
        // Sonos's own id, a DLNA player of the same speaker on a device linked by its hardware address, a player taken
        // from Home Assistant, a Google Cast id and an AirPlay id that carries the HomePod's hardware address.
        val expected =
            mapOf(
                "kitchen_ma" to listOf("kitchen_sonos", "kitchen_dlna"),
                "bathroom_ma" to listOf("bathroom_bluesound"),
                "office_ma" to listOf("office_cast"),
                "bedroom_ma" to listOf("bedroom_homepod"),
            )
        for ((assistant, twins) in expected) {
            val speaker = home.control(assistant)
            assertFalse(assistant, speaker.isAuxiliary)
            assertEquals(assistant, home.control(twins.first()).device, speaker.device)
            assertEquals(assistant, speaker.id, home.devices.single { it.id == speaker.device }.mainControl)
            for (twin in twins) assertTrue(twin, home.control(twin).isAuxiliary)
        }
        val kitchen = home.devices.single { it.id == home.control("kitchen_ma").device }
        assertEquals(RoomId("kitchen"), kitchen.room)
        assertEquals(null, home.devices.single { it.id == DeviceId("ma_kitchen") }.mainControl)
    }

    @Test
    fun `while a Music Assistant player is unavailable the speaker's own players stand for it again`() {
        val down = loaded().changed("kitchen_ma" to """{"+": {"s": "unavailable"}, "-": {"a": ["mass_player_type"]}}""")
        assertTrue(down.control("kitchen_ma").isAuxiliary)
        assertFalse(down.control("kitchen_sonos").isAuxiliary)
        assertFalse(down.control("kitchen_dlna").isAuxiliary)
        assertEquals(ControlState.Unavailable, down.states[ControlId("media_player.kitchen_ma")])
        assertTrue(down.control("bathroom_bluesound").isAuxiliary)
        val back = down.changed("kitchen_ma" to """{"+": {"s": "idle", "a": {"mass_player_type": "player"}}}""")
        assertFalse(back.control("kitchen_ma").isAuxiliary)
        assertTrue(back.control("kitchen_sonos").isAuxiliary)
    }

    @Test
    fun `a TV, a display, a group and a hidden Music Assistant player leave the players as they are`() {
        val home = loaded()
        assertFalse(home.control("tv_cast").isAuxiliary)
        assertFalse(home.control("tv_ma").isAuxiliary)
        assertEquals(DeviceId("ma_tv"), home.control("tv_ma").device)
        assertFalse(home.control("display_ma").isAuxiliary)
        assertFalse(home.control("group_ma").isAuxiliary)
        assertFalse(home.control("hall_cast").isAuxiliary)
        assertEquals(DeviceId("ma_hall"), home.control("hall_ma").device)
    }

    @Test
    fun `a Music Assistant player goes by the name Home Assistant shows for it, on its speaker's device too`() {
        // The speaker as Linkplay adds it, and the player Music Assistant adds for it, which the user named Wohnzimmer.
        val devices =
            listOf(
                DeviceJson(id = "wiim", name = SPEAKER, areaId = "living_room", nextNamePart = "area"),
                DeviceJson(id = "ma_wiim", name = "WiiM Amp Ultra", nameByUser = "Wohnzimmer"),
            )
        val entities =
            listOf(
                player("wiim_amp_ultra", "linkplay", "wiim_1a2b3c", "wiim").copy(nextNamePart = "device"),
                player("wohnzimmer", MUSIC_ASSISTANT, "media_player.wiim_amp_ultra", "ma_wiim")
                    .copy(nextNamePart = "device"),
            )
        val names = mapOf("wiim_amp_ultra" to SPEAKER, "wohnzimmer" to "Wohnzimmer")
        val states =
            names.entries.associate { (id, name) ->
                val attributes = mapOf("friendly_name" to name, "mass_player_type" to "player")
                val json = JsonObject(attributes.mapValues { JsonPrimitive(it.value) })
                "media_player.$id" to StateJson("media_player.$id", state = "idle", attributes = json)
            }
        val source = Source(ConfigJson(state = RUNNING), devices = devices, entities = entities, states = states)
        val home = Home().apply(HomeInput.Loaded(source))
        val speaker = home.control("wohnzimmer")
        assertEquals(DeviceId("wiim"), speaker.device)
        assertEquals("Wohnzimmer", speaker.name)
        assertEquals(SPEAKER, home.devices.single { it.id == DeviceId("wiim") }.name)
    }

    private fun loaded(): Home = Home().apply(HomeInput.Loaded(source()))

    private fun Home.control(id: String): Control = controls.getValue(ControlId("media_player.$id"))

    // A subscribe_entities event that changes the media players named by their object ids.
    private fun Home.changed(vararg players: Pair<String, String>): Home {
        val entries = players.joinToString { (id, json) -> "\"media_player.$id\": $json" }
        return apply(HomeInput.StatesChanged(protocolJson.decodeFromString<EntityChangesJson>("""{"c": {$entries}}""")))
    }

    // Speakers as Music Assistant and their own integrations add them, a TV, a display, a group player and a speaker
    // whose Music Assistant player is hidden.
    private fun source(): Source {
        val devices =
            listOf(
                device("sonos_kitchen", room = "kitchen", mac = KITCHEN_MAC),
                device("dlna_kitchen", mac = KITCHEN_MAC),
                device("bluesound_bathroom", room = "bathroom"),
                device("cast_office", room = "office"),
                device("apple_tv_bedroom", room = "bedroom", mac = "aa:bb:cc:dd:ee:ff"),
                device("cast_tv", room = "living_room"),
                device("cast_hall", room = "hall"),
            ) + ASSISTANT_DEVICES.map { device("ma_$it") }
        val entities =
            listOf(
                player("kitchen_sonos", "sonos", "RINCON_5CAAFD12345601400", "sonos_kitchen"),
                player("kitchen_dlna", "dlna_dmr", "uuid:5caafd12-0000-0000-0000-000000000000", "dlna_kitchen"),
                player("bathroom_bluesound", "bluesound", "a0:b1:c2:d3:e4:f5-11000", "bluesound_bathroom"),
                player("office_cast", "cast", OFFICE_CAST, "cast_office"),
                player("bedroom_homepod", "apple_tv", "AABBCCDDEEFF", "apple_tv_bedroom"),
                player("tv_cast", "cast", TV_CAST, "cast_tv"),
                player("hall_cast", "cast", HALL_CAST, "cast_hall"),
                player("kitchen_ma", MUSIC_ASSISTANT, "RINCON_5CAAFD12345601400", "ma_kitchen"),
                player("bathroom_ma", MUSIC_ASSISTANT, "media_player.bathroom_bluesound", "ma_bathroom"),
                player("office_ma", MUSIC_ASSISTANT, OFFICE_CAST, "ma_office"),
                player("bedroom_ma", MUSIC_ASSISTANT, "apaabbccddeeff", "ma_bedroom"),
                player("tv_ma", MUSIC_ASSISTANT, TV_CAST, "ma_tv"),
                player("display_ma", MUSIC_ASSISTANT, "dashboard:kitchen_tablet", "ma_display"),
                player("group_ma", MUSIC_ASSISTANT, "syncgroup_3k1x9a2b", "ma_group"),
                player("hall_ma", MUSIC_ASSISTANT, HALL_CAST, "ma_hall").copy(hiddenBy = "user"),
            )
        val states =
            entities.associate { entity ->
                val isAssistant = entity.platform == MUSIC_ASSISTANT
                val type = if (entity.entityId.contains("group")) "group" else "player"
                val attributes =
                    buildMap {
                        put("supported_features", JsonPrimitive(PLAYER_FEATURES))
                        if (isAssistant) put("mass_player_type", JsonPrimitive(type))
                        if (entity.entityId.startsWith("media_player.tv")) put("device_class", JsonPrimitive("tv"))
                    }
                entity.entityId to StateJson(entity.entityId, state = "idle", attributes = JsonObject(attributes))
            }
        return Source(
            config = ConfigJson(state = RUNNING),
            devices = devices,
            entities = entities,
            states = states,
        )
    }

    private fun device(id: String, room: String? = null, mac: String? = null) =
        DeviceJson(id = id, name = id, areaId = room, connections = listOfNotNull(mac?.let { listOf("mac", it) }))

    private fun player(id: String, platform: String, uniqueId: String, device: String) =
        EntityJson(entityId = "media_player.$id", deviceId = device, platform = platform, uniqueId = uniqueId)
}

private const val MUSIC_ASSISTANT = "music_assistant"
private const val SPEAKER = "WiiM Amp Ultra - Linkplay"
private val ASSISTANT_DEVICES = listOf("kitchen", "bathroom", "office", "bedroom", "tv", "display", "group", "hall")
private const val KITCHEN_MAC = "5c:aa:fd:12:34:56"
private const val OFFICE_CAST = "4b6f2c1e-7a3d-4c55-9e21-0f3a8b7c6d5e"
private const val TV_CAST = "9d2e4f61-3b7a-4e0c-8a15-6c4b2d1e0f9a"
private const val HALL_CAST = "1f0e2d3c-4b5a-4968-8776-a5b4c3d2e1f0"

// Play, pause, volume and grouping.
private const val PLAYER_FEATURES = 1 + 4 + 16_384 + 524_288
