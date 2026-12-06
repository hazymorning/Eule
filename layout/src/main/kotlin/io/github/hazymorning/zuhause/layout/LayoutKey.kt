package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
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

    /** A speaker, TV or receiver as Music and the remote list it, whether it has a card or not. */
    @Serializable
    @SerialName("player")
    public data class Player(public val control: ControlId) : LayoutKey

    /** An input of a TV or receiver, by the name its [player] gives it. */
    @Serializable
    @SerialName("source")
    public data class Source(public val player: ControlId, public val name: String) : LayoutKey

    /** A section of Home: its rooms, its favourites, its weather or one of the user's own. */
    @Serializable
    @SerialName("block")
    public data class Block(public val section: Section) : LayoutKey
}
