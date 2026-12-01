package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An ordered place: the room row, the favourites, a room's groups, or a group's cards. */
@Serializable
public sealed interface Container {
    @Serializable
    @SerialName("home")
    public data object Home : Container

    @Serializable
    @SerialName("favourites")
    public data object Favourites : Container

    @Serializable
    @SerialName("in_room")
    public data class InRoom(public val room: RoomId) : Container

    @Serializable
    @SerialName("in_group")
    public data class InGroup(public val group: GroupId) : Container
}
