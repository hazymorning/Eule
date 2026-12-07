package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.feature.PlayerUiState

/**
 * Speakers that play as one: the [members], the leader first, all following the leader's playback; a speaker that
 * plays alone is the only member. The [candidates] could join them: the other speakers of the leader's integration
 * that can play in a group. A Music Assistant group player leads its members without being a speaker of its own.
 */
data class SpeakerGroupUiState(val members: List<PlayerUiState>, val candidates: List<PlayerUiState> = emptyList()) {
    val leader: PlayerUiState get() = members.first()

    val isGroup: Boolean get() = members.size > 1

    /** The members that are speakers: all of them, but for a group player that leads them. */
    val speakers: List<PlayerUiState> get() = if (leader.capabilities.isGroup) members.drop(1) else members

    /** Whether speakers can join it or leave it: its leader can group, and it has members or candidates. */
    val isEditable: Boolean get() = leader.capabilities.canGroup && (isGroup || candidates.isNotEmpty())
}

/**
 * The [players] as they play: each group once, its leader first and its members in the order it reports them, and
 * each player that plays alone. A player whose leader is not among them plays alone.
 */
fun speakerGroups(players: List<PlayerUiState>): List<SpeakerGroupUiState> {
    val ids = players.map { it.id }.toSet()
    return players
        .groupBy { if (it.leader in ids) it.leader else it.id }
        .map { (leader, members) ->
            val (head, rest) = members.partition { it.id == leader }
            SpeakerGroupUiState(head + rest.sortedBy { head.firstOrNull().rank(it) })
        }
}

// Where [member] stands in the group this leader reports: after the ones it lists, if it lists it not.
private fun PlayerUiState?.rank(member: PlayerUiState): Int {
    val order = this?.media?.group.orEmpty()
    return order.indexOf(member.id).takeIf { it >= 0 } ?: order.size
}

/** This group with what could join it among the [speakers]: those of its integration that can group, not in it. */
fun SpeakerGroupUiState.withCandidates(speakers: List<PlayerUiState>): SpeakerGroupUiState {
    val members = members.map { it.id }.toSet()
    val candidates =
        speakers.filter { speaker ->
            speaker.id !in members &&
                speaker.media != null &&
                speaker.capabilities.canGroup &&
                !speaker.capabilities.isGroup &&
                speaker.integration == leader.integration
        }
    return copy(candidates = candidates)
}
