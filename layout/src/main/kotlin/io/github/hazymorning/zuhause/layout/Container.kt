package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An ordered place: the room row, the favourites, a room's groups, a group's cards, or a tab's own list. */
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

    /** Lights: the rooms in an order of its own, and the lights it leaves out. */
    @Serializable
    @SerialName("lights")
    public data object Lights : Container

    /** Music: the speakers in an order of its own, and those it leaves out. */
    @Serializable
    @SerialName("music")
    public data object Music : Container

    /** The remote: the TVs its picker leaves out, and the sources it leaves out of their grid. */
    @Serializable
    @SerialName("remote")
    public data object Remote : Container

    /**
     * Home's sections ([LayoutKey.Block]): the rooms, the favourites, the weather and those of the user's own, in their
     * order, and those Home leaves out. It is also the page a card's size on Home holds on ([LayoutChange.Resize]).
     */
    @Serializable
    @SerialName("home_sections")
    public data object HomeSections : Container

    /**
     * A section of the user's own on Home ([LayoutChange.CreateSection]): the cards put in it ([LayoutChange.ShowIn]),
     * in their order. It shows only what was put in it.
     */
    @Serializable
    @SerialName("own_section")
    public data class OwnSection(public val id: GroupId) : Container
}

/**
 * Whether a move into the container puts an item there; the favourites, a section of the user's own, Home's sections
 * and a tab's list only order what they show.
 */
internal val Container.places: Boolean
    get() =
        when (this) {
            Container.Home, is Container.InRoom, is Container.InGroup -> true
            Container.Favourites, Container.Lights, Container.Music, Container.Remote -> false
            Container.HomeSections, is Container.OwnSection -> false
        }
