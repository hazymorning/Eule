package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * Music: the speakers that play, [nowPlaying] the one that started last; the [group] of the speakers that can play
 * together, around that one if it can; and the [others], each with its own playback.
 */
data class MusicUiState(
    val playingCount: Int,
    val nowPlaying: PlayerUiState?,
    val group: SpeakerGroupUiState?,
    val others: List<PlayerUiState>,
) {
    val isEmpty: Boolean get() = nowPlaying == null && group == null && others.isEmpty()
}

/** Music among the [players], [startOrder] being the leaders as they started, the latest first. */
fun musicUiState(players: List<PlayerUiState>, startOrder: List<ControlId>): MusicUiState {
    val speakers = players.filterNot { it.isTv }
    val byId = speakers.associateBy { it.id }
    val nowPlaying = startOrder.firstNotNullOfOrNull { byId[it] }
    val groupable = speakers.filter { it.capabilities.canGroup }
    val leader =
        nowPlaying?.takeIf { it in groupable }
            ?: groupable.firstOrNull { it.isActive }
            ?: groupable.firstOrNull()
    val group = leader?.takeIf { groupable.size > 1 }?.let { speakerGroup(groupable, it) }
    val grouped = if (group == null) emptyList() else groupable
    return MusicUiState(
        playingCount = speakers.count { it.isPlaying },
        nowPlaying = nowPlaying,
        group = group,
        others = speakers.filter { it != nowPlaying && it !in grouped },
    )
}

/** The group around [leader] among the [speakers] that can group, for Music and a speaker's sheet. */
fun speakerGroup(speakers: List<PlayerUiState>, leader: PlayerUiState): SpeakerGroupUiState {
    val (members, ungrouped) = speakers.filter { it != leader }.partition { isGroupedWith(it, leader) }
    return SpeakerGroupUiState(members = listOf(leader) + members, ungrouped = ungrouped)
}

/** The group a speaker's sheet switches to, around the leader it plays with; null for a player that cannot group. */
fun groupOf(player: PlayerUiState, players: List<PlayerUiState>): SpeakerGroupUiState? {
    val speakers = players.filter { it.capabilities.canGroup && !it.isTv }
    val leader = speakers.find { it.id == player.leader } ?: player
    return if (player in speakers && speakers.size > 1) speakerGroup(speakers, leader) else null
}
