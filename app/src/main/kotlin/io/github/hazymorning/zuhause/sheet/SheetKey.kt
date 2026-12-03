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

    /** A TV's sheet, from its card or the player bar; a speaker opens in Music instead. */
    @Serializable
    @SerialName("player")
    data class Player(val control: ControlId) : SheetKey

    /** Today's weather and the days ahead, from Home's weather card. */
    @Serializable
    @SerialName("weather")
    data object Weather : SheetKey

    /** The house at a glance: what stands open, is unlocked, alarms, the lights that are on. */
    @Serializable
    @SerialName("status")
    data object Status : SheetKey

    /** Why the home is out of reach and as of when its state is shown, from the connection note. */
    @Serializable
    @SerialName("connection")
    data object Connection : SheetKey

    /** A page of the sheet of edit mode. */
    @Serializable
    sealed interface Edit : SheetKey

    /** A card in edit mode: its name, size, room, place among the favourites and whether it shows. */
    @Serializable
    @SerialName("edit_card")
    data class EditCard(val card: CardKey, val isFavourite: Boolean) : Edit

    /** A room in edit mode: its name, picture, whether it shows, and its reset; from Home it also opens the room. */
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
