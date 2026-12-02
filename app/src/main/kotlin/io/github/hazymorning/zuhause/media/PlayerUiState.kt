package io.github.hazymorning.zuhause.media

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.Capabilities
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.CommandError
import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.haclient.Remote
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutKey

/**
 * A speaker, TV or receiver as Music, the remote, the player bar and the speaker sheet show it: by the name the user
 * gave its card, else by its full name, since these places do not show its room. [media] is null while the player is
 * unavailable. [subjects] are what a command on it is a use of: its card and room.
 */
data class PlayerUiState(
    val id: ControlId,
    val name: String,
    val room: String?,
    val kind: ControlKind?,
    val media: ControlState.Media?,
    val capabilities: Capabilities,
    val remote: Remote?,
    val isPending: Boolean,
    val error: CommandError?,
    val subjects: List<LayoutKey>,
) {
    val isPlaying: Boolean get() = media?.phase == MediaPhase.Playing

    /** Something is loaded: playing or paused. */
    val isActive: Boolean get() = isPlaying || media?.phase == MediaPhase.Paused

    val isOff: Boolean get() = media == null || media.phase == MediaPhase.Off

    val isTv: Boolean get() = kind == ControlKind.Tv || remote != null

    /** The player whose playback this one follows: the first of its group, or itself. */
    val leader: ControlId get() = media?.group.orEmpty().firstOrNull() ?: id

    /** How many play together with this one, itself included. */
    val groupSize: Int get() = maxOf(a = 1, b = media?.group.orEmpty().size)
}

/** The home's players in the server's order, without those it hides or that only take a TV's keys. */
fun players(state: AppState): List<PlayerUiState> {
    val home = state.home ?: return emptyList()
    val cards = state.layout?.cardsByControl().orEmpty()
    return home.controls.values
        .filter { it.cardType == CardType.Media && !it.isAuxiliary }
        .map { home.player(it, cards[it.id], state.layout) }
}

/** The leaders that play or are paused, the one that started last first, as [previous] last saw them. */
fun startOrder(previous: List<ControlId>, players: List<PlayerUiState>): List<ControlId> {
    val active = players.filter { it.isActive && it.leader == it.id }.map { it.id }
    return active.filter { it !in previous } + previous.filter { it in active }
}

/**
 * Whether [member] plays with [leader]. A join changes the leader's state first and a leave the member's, so while a
 * command on the member is under way its own state says it.
 */
fun isGroupedWith(member: PlayerUiState, leader: PlayerUiState): Boolean =
    when {
        member.id == leader.id -> true
        member.isPending -> leader.id in member.media?.group.orEmpty()
        else -> member.id in leader.media?.group.orEmpty()
    }

private fun Home.player(control: Control, card: CardLayout?, layout: HomeLayout?): PlayerUiState {
    val device = devices.firstOrNull { it.id == control.device }
    val roomId = card?.room ?: control.room ?: device?.room
    val room = layout?.rooms?.firstOrNull { it.id == roomId }?.name ?: rooms.firstOrNull { it.id == roomId }?.name
    return PlayerUiState(
        id = control.id,
        name = card?.name?.takeIf { it != card.generatedName } ?: control.name.ifEmpty { device?.name.orEmpty() },
        room = room,
        kind = control.kind,
        media = states[control.id] as? ControlState.Media,
        capabilities = control.capabilities,
        remote = control.remote,
        isPending = control.id in pending,
        error = errors[control.id],
        subjects = listOfNotNull(card?.let { LayoutKey.Card(it.key) }, roomId?.let(LayoutKey::Room)),
    )
}

// A room's card wins over the same card among the favourites, which has no room of its own to count.
private fun HomeLayout.cardsByControl(): Map<ControlId, CardLayout> =
    (favourites + rooms.flatMap { room -> room.groups.flatMap { it.cards } }).associateBy { it.mainControl }
