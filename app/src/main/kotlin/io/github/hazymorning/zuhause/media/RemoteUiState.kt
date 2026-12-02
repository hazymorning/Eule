package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.LayoutKey

/**
 * The remote: the [tvs] to pick from and the [tv] it drives, the one picked or else the first that is on, with only the
 * sources it offers. Edit mode shows [allTvs], those taken out of the picker among them, and the TV's
 * [removedSources].
 */
data class RemoteUiState(
    val tvs: List<PlayerUiState>,
    val tv: PlayerUiState?,
    val allTvs: List<PlayerUiState> = tvs,
    val removedSources: List<String> = emptyList(),
)

/** The remote among the [players], with [picked] the TV the user chose, without what the user [removed] from it. */
fun remoteUiState(
    players: List<PlayerUiState>,
    picked: ControlId?,
    removed: Set<LayoutKey> = emptySet(),
): RemoteUiState {
    val allTvs = players.filter { it.isTv }
    val tvs = allTvs.filter { LayoutKey.Player(it.id) !in removed }
    val tv = tvs.find { it.id == picked } ?: tvs.find { !it.isOff } ?: tvs.firstOrNull()
    val media = tv?.media
    val (gone, sources) = media?.sources.orEmpty().partition { tv != null && LayoutKey.Source(tv.id, it) in removed }
    return RemoteUiState(
        tvs = tvs,
        tv = tv?.copy(media = media?.copy(sources = sources)),
        allTvs = allTvs,
        removedSources = gone,
    )
}
