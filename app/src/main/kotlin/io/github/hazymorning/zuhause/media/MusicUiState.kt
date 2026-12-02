package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.ViewLayout

/**
 * Music: the speakers, each group as one. [top] is the group or speaker that started playing last, with what could
 * join it; with nothing playing, a group to change, else a speaker to group from. The [others] are the other groups
 * and speakers, each with its own playback, in Music's order. Edit mode lists the [speakers] one by one in that order,
 * then those [removed] from Music, which shows neither a group one of them leads nor them as speakers that could join.
 */
data class MusicUiState(
    val playingCount: Int,
    val top: SpeakerGroupUiState?,
    val others: List<SpeakerGroupUiState>,
    val speakers: List<PlayerUiState> = emptyList(),
    val removed: List<PlayerUiState> = emptyList(),
) {
    val isEmpty: Boolean get() = top == null && others.isEmpty()
}

/**
 * Music among the [players], [startOrder] being the leaders as they started, the latest first, in the order and
 * without the speakers [view], Music's own list, has.
 */
fun musicUiState(
    players: List<PlayerUiState>,
    startOrder: List<ControlId>,
    view: ViewLayout = ViewLayout(),
): MusicUiState {
    val place = view.order.withIndex().associate { (index, key) -> key to index }
    val rank = { player: PlayerUiState -> place[LayoutKey.Player(player.id)] ?: Int.MAX_VALUE }
    val all = players.filterNot { it.isTv }.sortedBy(rank)
    val (removed, speakers) = all.partition { LayoutKey.Player(it.id) in view.hidden }
    val gone = removed.map { it.id }.toSet()
    val leading = speakerGroups(all).filter { it.leader.id !in gone }
    val groups = leading.sortedBy { rank(it.leader) }.map { it.withCandidates(speakers) }
    val top =
        startOrder.firstNotNullOfOrNull { id -> groups.find { it.leader.id == id } }
            ?: groups.firstOrNull { it.isGroup && it.isEditable }
            ?: groups.firstOrNull { it.isEditable }
    return MusicUiState(
        playingCount = all.count { it.isPlaying && !it.capabilities.isGroup },
        top = top,
        others = groups.filter { it.leader.id != top?.run { leader.id } },
        speakers = speakers,
        removed = removed,
    )
}

/** The group a speaker's sheet switches to, the one it plays in; null where it can neither join nor leave one. */
fun groupOf(player: PlayerUiState, players: List<PlayerUiState>): SpeakerGroupUiState? {
    val speakers = players.filterNot { it.isTv }
    val group = speakerGroups(speakers).find { group -> group.members.any { it.id == player.id } }
    return group?.run { withCandidates(speakers).takeIf { it.isEditable } }
}
