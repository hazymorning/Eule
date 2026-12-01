package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.Room
import io.github.hazymorning.zuhause.haclient.RoomId

/** The confirmed proposal rooms whose class no area covers; the others yield to the area (A7). */
internal fun liveProposalRooms(
    answer: ProposalAnswer?,
    areas: List<Room>,
    classes: List<RoomWord>,
): List<ProposalRoom> {
    val rooms = (answer as? ProposalAnswer.Confirmed)?.rooms.orEmpty()
    return rooms.filter { room -> classes.none { it.classId == room.classId && areas.cover(it) } }
}

/**
 * S8: the rooms to propose when no answer is stored and no area holds a shown controllable card, or null. [shown]
 * are the units with a card that is not left out, [unplaced] those of them no area placed. They are clustered by the
 * first class matching their name, then their device's; a class becomes a room when it gathers enough units and no area
 * covers it.
 */
internal fun proposalOf(
    shown: List<CardUnit>,
    unplaced: List<CardUnit>,
    areas: List<Room>,
    input: SetupInput,
): List<ProposalRoom>? {
    if (input.proposal != null || shown.any { it.room != null && it.isControllable }) return null
    val clusters = unplaced.groupBy { unit -> input.roomWords.firstClass(unit.names)?.classId }
    val proposed =
        input.roomWords.filter { word ->
            val units = clusters[word.classId].orEmpty()
            val isEnough =
                units.size >= PROPOSAL_MIN_CARDS && units.count { it.isControllable } >= PROPOSAL_MIN_CONTROLLABLE
            isEnough && !areas.cover(word)
        }
    val rooms = proposed.map { ProposalRoom(RoomId("proposal/${it.classId}"), classId = it.classId, name = it.name) }
    return rooms.ifEmpty { null }
}

private fun List<Room>.cover(word: RoomWord): Boolean =
    any { area -> (listOf(area.name) + area.aliases).any(word.wordSet::matches) }

internal const val PROPOSAL_MIN_CARDS = 2
internal const val PROPOSAL_MIN_CONTROLLABLE = 1
