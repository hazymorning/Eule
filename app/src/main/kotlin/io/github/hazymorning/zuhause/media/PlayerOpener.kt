package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * Where a tap on a player leads, from its card, the docked player or a room: a speaker that plays music, or has it
 * paused, to Music with that music on top ([toMusic]), where its speakers and their volumes are; a speaker that plays
 * nothing and a TV to its sheet ([toSheet]), a TV's holding what the remote does not. [players] are the home's as they
 * are now; a player that is gone opens nothing.
 */
class PlayerOpener(
    private val players: () -> List<PlayerUiState>,
    private val toMusic: (ControlId) -> Unit,
    private val toSheet: (ControlId) -> Unit,
) {
    /** Whether [control] is a speaker, as Music lists them, so Music can open on it. */
    fun opensMusic(control: ControlId): Boolean = players().any { it.id == control && it.isSpeaker }

    /** Opens [control]: Music with its music on top for a speaker that plays some, its sheet for any other player. */
    fun open(control: ControlId) {
        val all = players()
        if (all.none { it.id == control }) return
        if (isInMusic(all, control)) toMusic(control) else toSheet(control)
    }

    /** Opens Music, with [control]'s music on top where it plays some: a room's way to Music. */
    fun openMusic(control: ControlId) {
        if (opensMusic(control)) toMusic(control)
    }
}

/** The app's [PlayerOpener]; outside its screens (a render) one without players, which opens nothing. */
val LocalPlayerOpener = staticCompositionLocalOf { PlayerOpener(players = { emptyList() }, toMusic = {}, toSheet = {}) }
