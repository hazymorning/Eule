package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AreaRegistryUpdateMessage
import io.github.hazymorning.zuhause.haclient.protocol.CurrentUserMessage
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * A picture in the server's own image store, which serves it under an id no one can guess: the path a room names
 * ([picture], the size Home Assistant's own area dialog names) and the path [Room.image] then shows ([image], the
 * original).
 */
public data class StoredPicture(val picture: String, val image: String)

/**
 * Whether the signed-in user may change the home's rooms, such as their pictures: only an administrator may. Null when
 * it cannot be asked now.
 */
public suspend fun HomeAssistantClient.canChangeRooms(): Boolean? =
    ((loop.ask { CurrentUserMessage(it) } as? JsonObject)?.get("is_admin") as? JsonPrimitive)?.booleanOrNull

/** Puts [jpeg] into the server's image store, as Home Assistant's own picture fields do; null when it was not taken. */
public suspend fun HomeAssistantClient.storePicture(jpeg: ByteArray): StoredPicture? =
    upload(jpeg)?.let { id ->
        val picture = "$IMAGE_SERVE$id/$REGISTRY_SIZE"
        StoredPicture(picture = picture, image = originalImage(picture))
    }

/**
 * Makes [picture] the picture of [room] for everyone in the home, in Home Assistant itself and in every app that shows
 * its areas; null takes it away. Needs an administrator; true once the server has changed the room.
 */
public suspend fun HomeAssistantClient.setRoomPicture(room: RoomId, picture: StoredPicture?): Boolean {
    // JSON null, not a missing field: the protocol leaves nulls out, and then nothing would be taken away.
    val value = picture?.let { JsonPrimitive(it.picture) } ?: JsonNull
    return loop.ask { AreaRegistryUpdateMessage(it, room.value, value) } != null
}

private const val REGISTRY_SIZE = "512x512"
