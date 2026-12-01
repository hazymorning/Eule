package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.areControlsDisabled
import io.github.hazymorning.zuhause.backdrop.backdropUiState
import io.github.hazymorning.zuhause.backdrop.generatedRoomSeeds
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.card.drawn
import io.github.hazymorning.zuhause.connectionNotice
import io.github.hazymorning.zuhause.design.component.ConnectionNotice
import io.github.hazymorning.zuhause.haclient.RoomId

/** A room (screens 3): its header and room light, and its groups of shown cards in the generated layout. */
data class RoomUiState(
    val summary: RoomSummary,
    val groups: List<GroupUiState>,
    val notice: ConnectionNotice?,
    val isDisabled: Boolean,
) {
    val isEmpty: Boolean get() = groups.isEmpty()
}

/** [room] in [state]; null once the room is gone. */
fun roomUiState(state: AppState, room: RoomId): RoomUiState? {
    val home = state.home
    val layout = state.layout?.run { rooms.find { it.id == room } }
    if (home == null || layout == null) return null
    val seeds = generatedRoomSeeds(home.rooms, state.changes)
    val groups =
        layout.groups.filter { !it.isHidden }.mapNotNull { group ->
            val cards = group.cards.filter { !it.isHidden && it.leftOut == null }
            GroupUiState(
                key = group.id.value,
                name = group.name,
                topic = group.topic,
                cards = cards.map { cardUiState(card = it, home = home, size = it.size.drawn, roomName = null) },
            ).takeIf { cards.isNotEmpty() }
        }
    return RoomUiState(
        summary = roomSummary(layout, home, state.backdropUiState(room, seeds)),
        groups = groups,
        notice = state.connectionNotice(),
        isDisabled = state.areControlsDisabled,
    )
}
