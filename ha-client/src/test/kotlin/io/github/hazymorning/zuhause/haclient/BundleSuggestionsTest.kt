package io.github.hazymorning.zuhause.haclient

import org.junit.Assert.assertEquals
import org.junit.Test

class BundleSuggestionsTest {
    @Test
    fun `one speaker in three integrations is one bundle led by Music Assistant`() {
        val players =
            listOf(
                player("media_player.kitchen", "Kitchen", "cast", room = "kitchen"),
                player("media_player.kitchen_2", "Kitchen (DLNA)", "dlna_dmr"),
                player("media_player.kitchen_3", "Kitchen speaker", "music_assistant", room = "kitchen"),
                player("media_player.bath", "Bath", "cast", room = "bath"),
            )
        val bundle = suggestedBundles(players, devices = emptyList()).single()
        assertEquals(ControlId("media_player.kitchen_3"), bundle.main)
        assertEquals(
            listOf("media_player.kitchen_3", "media_player.kitchen", "media_player.kitchen_2"),
            bundle.members.map { it.value },
        )
    }

    @Test
    fun `players of one name in different rooms or of one integration stay apart`() {
        val players =
            listOf(
                player("media_player.speaker_a", "Speaker Office", "cast", room = "office"),
                player("media_player.speaker_b", "Office", "dlna_dmr", room = "bedroom"),
                player("media_player.sonos_a", "Hall", "sonos", room = "hall"),
                player("media_player.sonos_b", "Hall", "sonos", room = "hall"),
            )
        assertEquals(emptyList<PlayerBundle>(), suggestedBundles(players, devices = emptyList()))
    }

    @Test
    fun `players of linked devices are one bundle led by the TV`() {
        val players =
            listOf(
                player("media_player.living_room_cast", "Chromecast", "cast", device = "cast"),
                player("media_player.tv", "Television", "webostv", device = "tv", isTv = true),
            )
        val devices = listOf(device("cast", linked = listOf("tv")), device("tv", linked = listOf("cast")))
        val bundle = suggestedBundles(players, devices).single()
        assertEquals(listOf("media_player.tv", "media_player.living_room_cast"), bundle.members.map { it.value })
    }

    @Test
    fun `a name of integration words alone suggests nothing`() {
        assertEquals("", bundleName("Spotify"))
        assertEquals("küche oben", bundleName("Küche (oben) – AirPlay"))
        val players = listOf(player("media_player.a", "Spotify", "spotify"), player("media_player.b", "Music", "cast"))
        assertEquals(emptyList<PlayerBundle>(), suggestedBundles(players, devices = emptyList()))
    }

    private fun player(
        id: String,
        name: String,
        integration: String,
        room: String? = null,
        device: String? = null,
        isTv: Boolean = false,
    ) = Control(
        id = ControlId(id),
        device = device?.let(::DeviceId),
        room = room?.let(::RoomId),
        cardType = CardType.Media,
        kind = if (isTv) ControlKind.Tv else null,
        capabilities = Capabilities(canPlay = true, canSetVolume = true),
        includes = emptyList(),
        isAuxiliary = false,
        mainRank = 0,
        name = name,
        isUserNamed = false,
        unit = null,
        integration = integration,
    )

    private fun device(id: String, linked: List<String>) =
        Device(
            id = DeviceId(id),
            name = id,
            isUserNamed = false,
            room = null,
            parent = null,
            model = null,
            manufacturer = null,
            linked = linked.map(::DeviceId),
            mainControl = null,
        )
}
