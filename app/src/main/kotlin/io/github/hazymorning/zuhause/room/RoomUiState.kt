package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.pageCards
import io.github.hazymorning.zuhause.home.pageGroups
import io.github.hazymorning.zuhause.home.roomSummaries
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.formOf
import io.github.hazymorning.zuhause.layout.topic

/**
 * A room: its hero, then the sections of its page, each one of the room's groups, in their order, those taken off the
 * page alone left out. A section shows the cards its page shows there, and may hold none: edit mode shows it so, to be
 * filled. [cards] are all the room shows anywhere, those taken off its page among them, which its power button still
 * reaches.
 */
data class RoomUiState(
    val summary: RoomSummary,
    val sections: List<RoomSection>,
    val cards: List<CardUiState> = sections.flatMap { it.cards },
)

/** [room] in [state]; null once the room is gone. */
fun roomUiState(state: AppState, room: RoomId): RoomUiState? {
    val home = state.home
    val layout = state.layout?.run { rooms.find { it.id == room } }
    if (home == null || layout == null) return null
    val cards = layout.shownCards().map { cardUiState(it, home, roomName = null) }.associateBy { it.key }
    val onPage = layout.pageCards().map { it.key }.toSet()
    return RoomUiState(
        summary = state.roomSummaries(listOf(layout), home).single(),
        cards = cards.values.toList(),
        sections =
        layout.pageGroups().map { group ->
            RoomSection(
                group = group.id,
                cards = group.cards.filter { it.key in onPage }.mapNotNull { cards[it.key] },
                topic = group.topic ?: group.cards.firstOrNull()?.cardType?.topic,
                name = group.name,
                form = state.layout.formOf(Section.Group(group.id)),
            )
        },
    )
}
