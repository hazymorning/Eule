package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Which sheet is open, stored so that it survives rotation and process death. */
@Serializable
sealed interface SheetKey {
    /** A device's sheet by its type, or why it cannot be reached. */
    @Serializable
    @SerialName("details")
    data class Details(val card: CardKey) : SheetKey

    /**
     * A player's sheet: a TV's, from its card or the player bar, or a speaker's that plays nothing, from its card or
     * its row on Music; a speaker that plays opens in Music instead.
     */
    @Serializable
    @SerialName("player")
    data class Player(val control: ControlId) : SheetKey

    /** The speakers of the music [leader] leads, from the foot of its card on Music: those that play it, and could. */
    @Serializable
    @SerialName("speakers")
    data class Speakers(val leader: ControlId) : SheetKey

    /** The sources of [control] to choose from, from the foot of its music's card on Music. */
    @Serializable
    @SerialName("sources")
    data class Sources(val control: ControlId) : SheetKey

    /** The house at a glance: what stands open, is unlocked, alarms, the lights that are on; the weather outside. */
    @Serializable
    @SerialName("status")
    data object Status : SheetKey

    /** The weather outside, from the weather card on Home: now, the hours ahead and the days ahead. */
    @Serializable
    @SerialName("weather")
    data object Weather : SheetKey

    /** Why the home is out of reach and as of when its state is shown, from the connection note. */
    @Serializable
    @SerialName("connection")
    data object Connection : SheetKey

    /** A page of the sheet of edit mode. */
    @Serializable
    sealed interface Edit : SheetKey

    /**
     * A card in edit mode: its name, size, room and place among the favourites, and whether it shows where it was
     * tapped ([place]).
     */
    @Serializable
    @SerialName("edit_card")
    data class EditCard(val card: CardKey, val place: EditPlace) : Edit

    /** A speaker without a card of its own on Music, or a TV on the remote ([place]): whether it shows there. */
    @Serializable
    @SerialName("edit_player")
    data class EditPlayer(val control: ControlId, val place: EditPlace) : Edit

    /** A source of [tv] on the remote: whether it shows there. */
    @Serializable
    @SerialName("edit_source")
    data class EditSource(val tv: ControlId, val source: String) : Edit

    /** A tab of the bottom navigation, by its key: the way to its place, the glyph it wears and taking it out. */
    @Serializable
    @SerialName("edit_tab")
    data class EditTab(val tab: String) : Edit

    /** The places the bottom navigation can lead to besides, to add one as a tab. */
    @Serializable
    @SerialName("add_tab")
    data object AddTab : Edit

    /** A room in edit mode: its name, picture and whether it shows; from Home and Lights it also opens the room. */
    @Serializable
    @SerialName("edit_room")
    data class EditRoom(val room: RoomId, val canOpen: Boolean) : Edit

    /** The part of a picked picture a room shows: [picture] is its address on the phone. */
    @Serializable
    @SerialName("crop")
    data class Crop(val room: RoomId, val picture: String) : Edit

    /** Every control of the home to search and add as a card to [room], or to the favourites when it is null. */
    @Serializable
    @SerialName("add_card")
    data class AddCard(val room: RoomId?) : Edit

    /** A room of the user's own, named here. */
    @Serializable
    @SerialName("new_room")
    data object NewRoom : Edit

    /** Back to automatic, after a confirmation: [room] alone, or everything when it is null. */
    @Serializable
    @SerialName("reset")
    data class Reset(val room: RoomId?) : Edit
}

/** Where something was tapped in edit mode: the place its sheet shows or hides it in. */
@Serializable
enum class EditPlace { Favourites, Room, Lights, Music, Remote }
