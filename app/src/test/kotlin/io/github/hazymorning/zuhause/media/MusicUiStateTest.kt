package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Capabilities
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.ViewLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicUiStateTest {
    private val pair = listOf("living", "office")
    private val living = speaker("living", room = "Living Room", phase = MediaPhase.Playing, group = pair)
    private val office = speaker("office", room = "Office", phase = MediaPhase.Paused, group = pair)
    private val kitchen = speaker("kitchen", room = "Kitchen", phase = MediaPhase.Idle)
    private val bath = speaker("bath", room = "Bath", phase = MediaPhase.Playing)
    private val tv = speaker("tv", room = "Living Room", phase = MediaPhase.Playing).copy(kind = ControlKind.Tv)

    @Test
    fun `each speaker shows once, in the music it plays or else among the idle`() {
        val state = musicUiState(listOf(living, office, kitchen, tv))
        assertEquals(listOf(listOf("living", "office")), state.streams.map { music -> music.members.map { it.key } })
        assertEquals(listOf("kitchen"), state.idle.map { it.key })
        assertEquals(listOf("kitchen"), state.streams.single().candidates.map { it.key })
        assertEquals(1, state.playingCount)
    }

    @Test
    fun `music keeps the order of Music's own list`() {
        val view = ViewLayout(order = listOf(bath, kitchen, living, office).map { LayoutKey.Player(it.id) })
        val state = musicUiState(listOf(living, office, kitchen, bath), view)
        assertEquals(listOf("bath", "living"), state.streams.map { it.leader.key })
    }

    @Test
    fun `the music of the speaker Music was opened on comes first`() {
        val view = ViewLayout(order = listOf(bath, living, office).map { LayoutKey.Player(it.id) })
        val state = musicUiState(listOf(living, office, bath), view, chosen = office.id)
        assertEquals(listOf("living", "bath"), state.streams.map { it.leader.key })
    }

    @Test
    fun `a speaker taken out of Music shows neither itself nor the music it leads`() {
        val view = ViewLayout(hidden = setOf(LayoutKey.Player(bath.id), LayoutKey.Player(kitchen.id)))
        val state = musicUiState(listOf(living, office, kitchen, bath), view)
        assertEquals(listOf("living"), state.streams.map { it.leader.key })
        assertTrue(state.idle.isEmpty())
        assertEquals(listOf("bath", "kitchen"), state.removed.map { it.key }.sorted())
    }

    @Test
    fun `nothing playing leaves every speaker idle`() {
        val quiet = listOf(kitchen, speaker("hall", room = "Hall", phase = MediaPhase.Off))
        val state = musicUiState(quiet)
        assertTrue(state.streams.isEmpty())
        assertEquals(listOf("kitchen", "hall"), state.idle.map { it.key })
    }

    @Test
    fun `speakers in one room are one place, a speaker without a room is its name`() {
        val sub = speaker("sub", room = "Living Room", phase = MediaPhase.Playing)
        val roomless = speaker("garden", room = null, phase = MediaPhase.Playing)
        assertEquals(listOf("Living Room", "garden speaker"), placesOf(listOf(living, sub, roomless)))
    }

    @Test
    fun `a speaker plays along with music of its own integration only, its own music among it`() {
        val other = speaker("cast", room = "Hall", phase = MediaPhase.Playing).copy(integration = "cast")
        val players = listOf(living, office, kitchen, bath, other, tv)
        assertEquals(listOf("living", "bath"), playAlongOf(players, kitchen.id).map { it.leader.key })
        assertEquals(listOf("living", "bath"), playAlongOf(players, office.id).map { it.leader.key })
        assertTrue(playAlongOf(players, tv.id).isEmpty())
    }

    @Test
    fun `a speaker that plays opens in Music, one that plays nothing and a TV open their sheet`() {
        val players = listOf(living, office, kitchen, tv)
        assertTrue(isInMusic(players, living.id))
        assertTrue(isInMusic(players, office.id))
        assertFalse(isInMusic(players, kitchen.id))
        assertFalse(isInMusic(players, tv.id))
    }

    @Test
    fun `a TV plays in Music bundled with a speaker, as the speaker it plays through`() {
        val bundle = tv.copy(id = ControlId("media_player.bundle"), hasSpeaker = true)
        val players = listOf(tv, bundle, kitchen)
        assertEquals(listOf("bundle"), musicUiState(players).streams.map { it.leader.key })
        assertTrue(isInMusic(players, bundle.id) && !isInMusic(players, tv.id))
    }

    @Test
    fun `the speakers of music follow its leader, and are gone once it leads none`() {
        val players = listOf(living, office, kitchen)
        assertEquals(listOf("living", "office"), speakersOf(players, living.id)?.members?.map { it.key })
        assertEquals(listOf("kitchen"), speakersOf(players, living.id)?.candidates?.map { it.key })
        assertNull(speakersOf(players, office.id))
    }

    private val PlayerUiState.key: String get() = id.value.removePrefix("media_player.")

    private fun speaker(key: String, room: String?, phase: MediaPhase, group: List<String> = emptyList()) =
        PlayerUiState(
            id = ControlId("media_player.$key"),
            name = "$key speaker",
            room = room,
            kind = ControlKind.Speaker,
            media =
            ControlState.Media(
                phase = phase,
                title = "Track".takeIf { phase == MediaPhase.Playing || phase == MediaPhase.Paused },
                volume = 0.3,
                group = group.map { ControlId("media_player.$it") },
            ),
            capabilities = Capabilities(canPlay = true, canPause = true, canSetVolume = true, canGroup = true),
            remote = null,
            isPending = false,
            error = null,
            subjects = emptyList(),
            integration = "sonos",
        )
}
