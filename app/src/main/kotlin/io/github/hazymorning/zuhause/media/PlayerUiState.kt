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
 * A speaker, TV or receiver as Music, the remote, the player bar and a TV's sheet show it: by the name the user
 * gave its card, else by its full name, since these places do not show its room. [media] is null while the player is
 * unavailable. [subjects] are what a command on it is a use of: its card and room. [integration] names what provides
 * it; players group only with others of theirs. [hasSpeaker] marks a bundle with a speaker or receiver among its
 * players.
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
    val integration: String = "",
    val hasSpeaker: Boolean = false,
) {
    val isPlaying: Boolean get() = media?.phase == MediaPhase.Playing

    /** Something is loaded: playing or paused. */
    val isActive: Boolean get() = isPlaying || media?.phase == MediaPhase.Paused

    val isOff: Boolean get() = media == null || media.phase == MediaPhase.Off

    val isTv: Boolean get() = kind == ControlKind.Tv || remote != null

    /** It plays music, which Music lists: a speaker or receiver, or a TV bundled with one. */
    val isSpeaker: Boolean get() = !isTv || hasSpeaker

    /** The player whose playback this one follows: the first of its group, or itself. */
    val leader: ControlId get() = media?.group.orEmpty().firstOrNull() ?: id

    /** Where play and pause go: to the leader for a member that takes neither itself, as a Bluesound follower. */
    val playback: ControlId get() = if (capabilities.canPlay || capabilities.canPause) id else leader
}

/** The home's players in the server's order, without those it hides or that only take a TV's keys. */
fun players(state: AppState): List<PlayerUiState> {
    val home = state.home ?: return emptyList()
    val cards = state.layout?.cardsByControl().orEmpty()
    return home.controls.values
        .filter { it.cardType == CardType.Media && !it.isAuxiliary }
        .map { home.player(it, cards[it.id], state.layout) }
}

/** [control] as a player, as [players] lists it, or as it would list it while a bundle hides it; null for no player. */
fun player(state: AppState, control: ControlId): PlayerUiState? {
    val home = state.home ?: return null
    val found = home.controls[control]?.takeIf { it.cardType == CardType.Media } ?: return null
    return home.player(found, state.layout?.cardsByControl()?.get(control), state.layout)
}

/** The leaders that play or are paused, the one that started last first, as [previous] last saw them. */
fun startOrder(previous: List<ControlId>, players: List<PlayerUiState>): List<ControlId> {
    val active = players.filter { it.isActive && it.leader == it.id }.map { it.id }
    return active.filter { it !in previous } + previous.filter { it in active }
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
        integration = control.integration,
        hasSpeaker = control.bundle.any { controls[it]?.isTv == false },
    )
}

private val Control.isTv: Boolean get() = kind == ControlKind.Tv || remote != null

// A room's card wins over the same card among the favourites, which has no room of its own to count.
private fun HomeLayout.cardsByControl(): Map<ControlId, CardLayout> =
    (favourites + rooms.flatMap { room -> room.groups.flatMap { it.cards } }).associateBy { it.mainControl }
