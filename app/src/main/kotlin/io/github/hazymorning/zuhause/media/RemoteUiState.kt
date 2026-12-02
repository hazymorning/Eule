package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.haclient.ControlId

/** The remote: the [tvs] to pick from and the [tv] it drives, the one picked or else the first that is on. */
data class RemoteUiState(val tvs: List<PlayerUiState>, val tv: PlayerUiState?)

fun remoteUiState(players: List<PlayerUiState>, picked: ControlId?): RemoteUiState {
    val tvs = players.filter { it.isTv }
    return RemoteUiState(tvs = tvs, tv = tvs.find { it.id == picked } ?: tvs.find { !it.isOff } ?: tvs.firstOrNull())
}
