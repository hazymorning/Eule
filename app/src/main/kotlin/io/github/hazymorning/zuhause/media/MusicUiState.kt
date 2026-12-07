package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.ViewLayout

/**
 * Music: what plays where. Each of the [streams] is music that plays or is paused, with the speakers that play it and
 * those that could join them: the one of the speaker Music was opened on first, then in Music's order. Every other
 * speaker is one of the [idle], in that order, so each speaker shows once. Edit mode lists the [speakers] one by one
 * in that order, then those [removed] from Music, which shows neither music one of them leads nor them, unless one of
 * them was opened.
 */
data class MusicUiState(
    val playingCount: Int,
    val streams: List<SpeakerGroupUiState>,
    val idle: List<PlayerUiState>,
    val speakers: List<PlayerUiState> = emptyList(),
    val removed: List<PlayerUiState> = emptyList(),
) {
    val isEmpty: Boolean get() = streams.isEmpty() && idle.isEmpty()
}

/**
 * Music among the [players], in the order and without the speakers [view], Music's own list, has; [chosen] is the
 * speaker it was opened on, if any.
 */
fun musicUiState(
    players: List<PlayerUiState>,
    view: ViewLayout = ViewLayout(),
    chosen: ControlId? = null,
): MusicUiState {
    val music = Music(players, view)
    val streams =
        speakerGroups(music.all)
            .filter { group -> group.leader.isActive && (group.leader.id !in music.gone || group.has(chosen)) }
            .sortedWith(compareBy({ !it.has(chosen) }, { music.rank(it.leader) }))
            .map { it.withCandidates(music.speakers) }
    val playing = streams.flatMap { group -> group.members.map { it.id } }.toSet()
    return MusicUiState(
        playingCount = music.all.count { it.isPlaying && !it.capabilities.isGroup },
        streams = streams,
        idle = music.speakers.filter { it.id !in playing },
        speakers = music.speakers,
        removed = music.removed,
    )
}

/**
 * The speakers [leader] leads among the [players], with those Music lists that could join them, as in [view]; null
 * when it leads none, as after it joined another.
 */
fun speakersOf(players: List<PlayerUiState>, leader: ControlId, view: ViewLayout = ViewLayout()): SpeakerGroupUiState? {
    val music = Music(players, view)
    return speakerGroups(music.all).find { it.leader.id == leader }?.withCandidates(music.speakers)
}

/**
 * The music [speaker] could play along with among the [players]: what another speaker of its integration leads and
 * plays or has paused, its own among it while it plays along. None for a speaker that cannot group, or a TV.
 */
fun playAlongOf(players: List<PlayerUiState>, speaker: ControlId): List<SpeakerGroupUiState> {
    val player = players.find { it.id == speaker }
    val canJoin = player != null && player.isSpeaker && player.capabilities.canGroup && !player.capabilities.isGroup
    if (!canJoin) return emptyList()
    return speakerGroups(players.filter { it.isSpeaker }).filter { group ->
        val leader = group.leader
        val isOthers = leader.id != speaker && leader.integration == player.integration
        isOthers && leader.isActive && leader.capabilities.canGroup
    }
}

/**
 * Whether [speaker] plays music among the [players], or has it paused: its own or another's that it plays along with.
 * Such a speaker opens in Music, any other in its sheet.
 */
fun isInMusic(players: List<PlayerUiState>, speaker: ControlId): Boolean {
    val player = players.find { it.id == speaker } ?: return false
    val leader = players.find { it.id == player.leader } ?: player
    return player.isSpeaker && leader.isActive
}

/**
 * Where [speakers] play, each place once, in their order: a speaker's room, else its name, so two in one room count as
 * one place.
 */
fun placesOf(speakers: List<PlayerUiState>): List<String> = speakers.map { it.room ?: it.name }.distinct()

private fun SpeakerGroupUiState.has(speaker: ControlId?): Boolean = members.any { it.id == speaker }

// Music's players, its speakers, in the order of its own list; those its list hides are [removed].
private class Music(players: List<PlayerUiState>, view: ViewLayout) {
    private val place = view.order.withIndex().associate { (index, key) -> key to index }
    val rank = { player: PlayerUiState -> place[LayoutKey.Player(player.id)] ?: Int.MAX_VALUE }
    val all = players.filter { it.isSpeaker }.sortedBy(rank)
    val removed = all.filter { LayoutKey.Player(it.id) in view.hidden }
    val speakers = all - removed.toSet()
    val gone = removed.map { it.id }.toSet()
}
