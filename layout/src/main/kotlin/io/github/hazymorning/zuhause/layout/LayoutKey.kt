package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What a change refers to. */
@Serializable
public sealed interface LayoutKey {
    @Serializable
    @SerialName("card")
    public data class Card(public val card: CardKey) : LayoutKey

    @Serializable
    @SerialName("group")
    public data class Group(public val group: GroupId) : LayoutKey

    @Serializable
    @SerialName("room")
    public data class Room(public val room: RoomId) : LayoutKey
}
