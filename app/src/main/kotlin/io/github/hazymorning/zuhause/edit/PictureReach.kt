package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.ownPictures
import io.github.hazymorning.zuhause.room.OwnPictures

/** Who sees a picture chosen for a room. */
enum class PictureReach {
    /** Everyone in the home: the room is one of Home Assistant's areas, and the user may change it. */
    Everyone,

    /** This phone only: the user is no administrator in Home Assistant, which alone may change a room. */
    NotAdmin,

    /** This phone only: the room exists only in the app. */
    AppRoom,
}

/** Who would see a picture chosen for [room]; null while that cannot be asked, such as without a connection. */
suspend fun App.pictureReach(room: RoomId): PictureReach? {
    val home = state.value.home ?: return null
    if (home.rooms.none { it.id == room }) return PictureReach.AppRoom
    return when (canChangeRooms()) {
        true -> PictureReach.Everyone
        false -> PictureReach.NotAdmin
        null -> null
    }
}

/**
 * Makes [jpeg] the picture of [room]: for everyone in the home where that can be, and this phone's own picture of the
 * room, if it had one, gives way to it; else, or when Home Assistant does not take it, on this phone only, kept in
 * [pictures].
 */
suspend fun App.useRoomPicture(room: RoomId, jpeg: ByteArray, pictures: OwnPictures) {
    val isShared = pictureReach(room) == PictureReach.Everyone && shareRoomPicture(room, jpeg)
    val hasOwn = room in state.value.ownPictures()
    when {
        isShared -> if (hasOwn) setRoomPicture(room, picture = null)
        else -> pictures.store(jpeg, state.value.namedPictures())?.let { setRoomPicture(room, it) }
    }
}

/** Shares this phone's own picture of [room], kept in [pictures], with everyone in the home, where it then lives. */
suspend fun App.shareOwnPicture(room: RoomId, pictures: OwnPictures) {
    val own = state.value.ownPictures()[room] ?: return
    val jpeg = pictures.read(own) ?: return
    if (shareRoomPicture(room, jpeg)) setRoomPicture(room, picture = null)
}
