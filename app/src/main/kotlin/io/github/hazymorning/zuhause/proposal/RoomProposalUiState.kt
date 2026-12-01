package io.github.hazymorning.zuhause.proposal

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.ProposalAnswer
import io.github.hazymorning.zuhause.layout.ProposalRoom
import io.github.hazymorning.zuhause.layout.RoomLayout
import io.github.hazymorning.zuhause.layout.SelfSetup
import io.github.hazymorning.zuhause.layout.with

/** The room proposal as drawn; [rooms] ends with More when the proposal leaves cards there. */
data class RoomProposalUiState(
    val homeName: String,
    val proposal: List<ProposalRoom>,
    val rooms: List<ProposalRoomCards>,
)

/**
 * The proposal, with the cards each room would hold when it is used: self-setup is run once with the proposal
 * confirmed. Null when no proposal is due.
 */
fun roomProposalUiState(state: AppState): RoomProposalUiState? {
    val home = state.home
    val proposal = state.generated?.proposal
    val input = state.setupInput
    if (home == null || proposal == null || input == null) return null
    val confirmed =
        SelfSetup.generate(home, input.copy(proposal = ProposalAnswer.Confirmed(proposal))).with(emptyList())
    val byId = confirmed.rooms.associateBy { it.id }
    val rooms = proposal.mapNotNull { room -> byId[room.id]?.let { cardsOf(it, room.name, home) } }
    val more = byId[RoomId.More]?.run { cardsOf(room = this, name = null, home = home).takeIf { it.count > 0 } }
    return RoomProposalUiState(homeName = home.name, proposal = proposal, rooms = rooms + listOfNotNull(more))
}

private fun cardsOf(room: RoomLayout, name: String?, home: Home): ProposalRoomCards {
    val cards = room.groups.flatMap { it.cards }.filter { !it.isHidden && it.leftOut == null }
    val names = cards.map { it.name ?: it.generatedName ?: home.controls[it.mainControl]?.name.orEmpty() }
    return ProposalRoomCards(name = name, count = cards.size, names = names.take(Counts.proposalNames))
}
