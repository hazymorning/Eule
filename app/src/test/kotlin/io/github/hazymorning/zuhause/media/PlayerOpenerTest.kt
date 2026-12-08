package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Capabilities
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.MediaPhase
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerOpenerTest {
    private val living = player("living", ControlKind.Speaker, MediaPhase.Playing)
    private val kitchen = player("kitchen", ControlKind.Speaker, MediaPhase.Idle)
    private val tv = player("tv", ControlKind.Tv, MediaPhase.Playing)
    private val bundle = player("bundle", ControlKind.Tv, MediaPhase.Playing).copy(hasSpeaker = true)
    private val players = listOf(living, kitchen, tv, bundle)

    @Test
    fun `a TV opens the remote on itself, bundled with a speaker or not, though it plays in Music`() {
        assertEquals("remote tv", opened(tv))
        assertEquals("remote bundle", opened(bundle))
        assertEquals(true, isInMusic(players, bundle.id))
    }

    @Test
    fun `a TV the remote leaves out opens its sheet`() {
        assertEquals("sheet bundle", opened(bundle, onRemote = setOf(tv.id)))
    }

    @Test
    fun `a speaker that plays opens Music, one that plays nothing its sheet, and one that is gone nothing`() {
        assertEquals("music living", opened(living))
        assertEquals("sheet kitchen", opened(kitchen))
        assertEquals(null, opened(player("gone", ControlKind.Speaker, MediaPhase.Playing)))
    }

    // Where a tap on [player] leads, as the page and the player it opens on ("remote tv"); null where it leads nowhere.
    private fun opened(player: PlayerUiState, onRemote: Set<ControlId> = setOf(tv.id, bundle.id)): String? {
        var opened: String? = null
        val opener =
            PlayerOpener(
                players = { players },
                toMusic = { opened = "music ${it.key}" },
                toRemote = { opened = "remote ${it.key}" },
                toSheet = { opened = "sheet ${it.key}" },
                isOnRemote = { it in onRemote },
            )
        opener.open(player.id)
        return opened
    }

    private val ControlId.key: String get() = value.removePrefix("media_player.")

    private fun player(key: String, kind: ControlKind, phase: MediaPhase) =
        PlayerUiState(
            id = ControlId("media_player.$key"),
            name = key,
            room = null,
            kind = kind,
            media = ControlState.Media(phase = phase, title = "Track".takeIf { phase == MediaPhase.Playing }),
            capabilities = Capabilities(canPlay = true, canPause = true),
            remote = null,
            isPending = false,
            error = null,
            subjects = emptyList(),
        )
}
