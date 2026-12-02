package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.haclient.Room
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import io.github.hazymorning.zuhause.layout.ProposalAnswer

/**
 * The tone of every room for when it shows no picture, in turn in this order so that a new room never repaints an
 * older one: the server's rooms by creation, then the rooms created in the app, then the confirmed proposal's rooms,
 * then More.
 */
fun roomTones(rooms: List<Room>, changes: LayoutChangeRecord): Map<RoomId, RoomTone> {
    val serverRooms = rooms.sortedWith(compareBy<Room>({ it.createdAt }, { it.id.value })).map(Room::id)
    val created = changes.changes.mapNotNull { (it as? LayoutChange.CreateRoom)?.room }
    val proposed = (changes.proposalAnswer as? ProposalAnswer.Confirmed)?.rooms.orEmpty().map { it.id }
    return (serverRooms + created + proposed + RoomId.More).distinct().withIndex().associate { (index, room) ->
        room to RoomTone.entries[index % RoomTone.entries.size]
    }
}
