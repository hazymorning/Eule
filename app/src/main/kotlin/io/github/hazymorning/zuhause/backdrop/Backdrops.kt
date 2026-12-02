package io.github.hazymorning.zuhause.backdrop

import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.Seed
import io.github.hazymorning.zuhause.design.palette.generatedSeeds
import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.haclient.Room
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import io.github.hazymorning.zuhause.layout.ProposalAnswer
import java.util.UUID

/**
 * The key of the backdrop image of [room], or of Home when it is null: the image its backdrop change
 * names, else its area picture's; null when it has neither.
 */
fun backdropKey(room: RoomId?, rooms: List<Room>, changes: List<LayoutChange>): String? =
    changes.filterIsInstance<LayoutChange.SetBackdrop>().lastOrNull { it.room == room }?.image
        ?: rooms.find { it.id == room }?.let(::areaKey)

/**
 * What a backdrop shows now: its [image] once loaded; before that, and on a cold start, the
 * generated backdrop in the seed of its stored image, or in its own [generated] seed without one.
 */
fun backdropOf(record: BackdropRecord?, image: BackdropImage?, generated: Seed): Backdrop =
    image ?: Backdrop.Generated(record?.seed ?: generated)

/**
 * The generated seed of every room (foundations 9.6.3), keyed in this order so that a new room never
 * repaints an older one: the server's rooms by creation, then the rooms created in the app, then the
 * confirmed proposal's rooms, then More.
 */
fun generatedRoomSeeds(rooms: List<Room>, changes: LayoutChangeRecord): Map<RoomId, Seed> {
    val ids = roomOrder(rooms, changes)
    val seeds = generatedSeeds(ids.map(::seedKey))
    return ids.associateWith { seeds.getValue(seedKey(it)) }
}

/** The canvas tone of every room for when it shows no picture, in turn by the same order as the seeds. */
fun roomTones(rooms: List<Room>, changes: LayoutChangeRecord): Map<RoomId, RoomTone> =
    roomOrder(rooms, changes).withIndex().associate { (index, room) ->
        room to RoomTone.entries[index % RoomTone.entries.size]
    }

private fun roomOrder(rooms: List<Room>, changes: LayoutChangeRecord): List<RoomId> {
    val serverRooms = rooms.sortedWith(compareBy<Room>({ it.createdAt }, { it.id.value })).map(Room::id)
    val created = changes.changes.mapNotNull { (it as? LayoutChange.CreateRoom)?.room }
    val proposed = (changes.proposalAnswer as? ProposalAnswer.Confirmed)?.rooms.orEmpty().map { it.id }
    return (serverRooms + created + proposed + RoomId.More).distinct()
}

// The More room's key is "more"; the others are their ids.
private fun seedKey(room: RoomId): String = if (room == RoomId.More) "more" else room.value

/**
 * The key of the area picture of [room]: the same for the same picture, so it is prepared once, and
 * a new one when the server's picture changes. Null without a picture.
 */
internal fun areaKey(room: Room): String? =
    room.image?.let { UUID.nameUUIDFromBytes("${room.id.value}\n$it".encodeToByteArray()).toString() }
