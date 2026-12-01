package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.ProposalAnswer
import io.github.hazymorning.zuhause.layout.ProposalRoom
import io.github.hazymorning.zuhause.layout.counted
import java.time.Instant

/** A room transition finished opening [room]: one use of the room (layout §8.6). */
fun App.countUse(room: RoomId) {
    reduce { it.copy(use = it.use.counted(listOf(LayoutKey.Room(room)), Instant.now())) }
}

/** The proposed rooms become rooms; the answer is kept beside the changes, and no reset or undo touches it. */
fun App.confirmProposal(rooms: List<ProposalRoom>) {
    reduce { it.copy(changes = it.changes.copy(proposalAnswer = ProposalAnswer.Confirmed(rooms))) }
}

/** No room is made: the devices without a room stay in More. */
fun App.skipProposal() {
    reduce { it.copy(changes = it.changes.copy(proposalAnswer = ProposalAnswer.Skipped)) }
}
