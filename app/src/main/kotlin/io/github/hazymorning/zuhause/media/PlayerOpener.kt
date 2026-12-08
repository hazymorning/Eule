package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * Where a tap on a player leads, from its card, the docked player or a room: a TV, bundled with a speaker or not, to
 * the remote with that TV chosen ([toRemote]), or to its sheet where the remote does not show it ([isOnRemote]); a
 * speaker that plays music, or has it paused, to Music with that music on top ([toMusic]), where its speakers and their
 * volumes are; a speaker that plays nothing to its sheet ([toSheet]). [players] are the home's as they are now; a
 * player that is gone opens nothing.
 */
class PlayerOpener(
    private val players: () -> List<PlayerUiState>,
    private val toMusic: (ControlId) -> Unit,
    private val toRemote: (ControlId) -> Unit,
    private val toSheet: (ControlId) -> Unit,
    private val isOnRemote: (ControlId) -> Boolean = { true },
) {
    /** Whether [control] is a speaker, as Music lists them, so Music can open on it. */
    fun opensMusic(control: ControlId): Boolean = players().any { it.id == control && it.isSpeaker }

    /** Opens [control]: a TV in the remote, a speaker that plays some music in Music, any other player in its sheet. */
    fun open(control: ControlId) {
        val all = players()
        val player = all.find { it.id == control } ?: return
        when {
            player.isTv -> if (isOnRemote(control)) toRemote(control) else toSheet(control)
            isInMusic(all, control) -> toMusic(control)
            else -> toSheet(control)
        }
    }

    /** Opens Music, with [control]'s music on top where it plays some: a room's way to Music. */
    fun openMusic(control: ControlId) {
        if (opensMusic(control)) toMusic(control)
    }
}

/** The app's [PlayerOpener]; outside its screens (a render) one without players, which opens nothing. */
val LocalPlayerOpener =
    staticCompositionLocalOf { PlayerOpener(players = { emptyList() }, toMusic = {}, toRemote = {}, toSheet = {}) }
