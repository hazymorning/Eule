package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * Music: the speakers, each group as one. [top] is the group or speaker that started playing last, with what could
 * join it; with nothing playing, a group to change, else a speaker to group from. The [others] are the other groups
 * and speakers, each with its own playback.
 */
data class MusicUiState(val playingCount: Int, val top: SpeakerGroupUiState?, val others: List<SpeakerGroupUiState>) {
    val isEmpty: Boolean get() = top == null && others.isEmpty()
}

/** Music among the [players], [startOrder] being the leaders as they started, the latest first. */
fun musicUiState(players: List<PlayerUiState>, startOrder: List<ControlId>): MusicUiState {
    val speakers = players.filterNot { it.isTv }
    val groups = speakerGroups(speakers).map { it.withCandidates(speakers) }
    val top =
        startOrder.firstNotNullOfOrNull { id -> groups.find { it.leader.id == id } }
            ?: groups.firstOrNull { it.isGroup && it.isEditable }
            ?: groups.firstOrNull { it.isEditable }
    return MusicUiState(
        playingCount = speakers.count { it.isPlaying && !it.capabilities.isGroup },
        top = top,
        others = groups.filter { it.leader.id != top?.run { leader.id } },
    )
}

/** The group a speaker's sheet switches to, the one it plays in; null where it can neither join nor leave one. */
fun groupOf(player: PlayerUiState, players: List<PlayerUiState>): SpeakerGroupUiState? {
    val speakers = players.filterNot { it.isTv }
    val group = speakerGroups(speakers).find { group -> group.members.any { it.id == player.id } }
    return group?.run { withCandidates(speakers).takeIf { it.isEditable } }
}
