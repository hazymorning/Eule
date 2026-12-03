package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * Where a tap on a player leads, from its card, the docked player or a room: a speaker to Music with its group in
 * front ([toMusic]), so there is one place for all a speaker does; a TV to its sheet ([toSheet]), which holds what the
 * remote does not. [players] are the home's as they are now; a player that is gone opens nothing.
 */
class PlayerOpener(
    private val players: () -> List<PlayerUiState>,
    private val toMusic: (ControlId) -> Unit,
    private val toSheet: (ControlId) -> Unit,
) {
    /** Whether a tap on [control] opens Music: it is a speaker, as Music lists them. */
    fun opensMusic(control: ControlId): Boolean = players().any { it.id == control && !it.isTv }

    /** Opens [control]: Music with its group in front for a speaker, its sheet for a TV. */
    fun open(control: ControlId) {
        val player = players().find { it.id == control } ?: return
        if (player.isTv) toSheet(control) else toMusic(control)
    }
}

/** The app's [PlayerOpener]; outside its screens (a render) one without players, which opens nothing. */
val LocalPlayerOpener = staticCompositionLocalOf { PlayerOpener(players = { emptyList() }, toMusic = {}, toSheet = {}) }
