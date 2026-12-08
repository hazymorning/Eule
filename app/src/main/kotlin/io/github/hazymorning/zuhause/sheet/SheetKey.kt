package io.github.hazymorning.zuhause.sheet

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.feature.Feature
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.Section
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

    /**
     * Everything about the music [leader] leads that its player does not show, from the key at the player's foot: its
     * speakers, those that play it and could, its source, and the other music and speakers in the house.
     */
    @Serializable
    @SerialName("speakers")
    data class Speakers(val leader: ControlId) : SheetKey

    /** The weather outside, from the weather card on Home: now, the hours ahead and the days ahead. */
    @Serializable
    @SerialName("weather")
    data object Weather : SheetKey

    /** A sheet that one of the app's blocks adds, by the block's own [key] ([Feature.sheets]). */
    @Serializable
    @SerialName("block")
    data class Block(val key: NavKey) : SheetKey

    /** Why the home is out of reach and as of when its state is shown, from the connection note. */
    @Serializable
    @SerialName("connection")
    data object Connection : SheetKey

    /** A page of the sheet of edit mode. */
    @Serializable
    sealed interface Edit : SheetKey

    /**
     * A card in edit mode, tapped on the page [place]: what holds on that page, its size, its place and taking it off,
     * and what holds everywhere, its name, its room and whether it is a favourite or hidden.
     */
    @Serializable
    @SerialName("edit_card")
    data class EditCard(val card: CardKey, val place: EditPlace) : Edit

    /** A speaker without a card of its own on Music, or a TV on the remote ([place]): its place and taking it off. */
    @Serializable
    @SerialName("edit_player")
    data class EditPlayer(val control: ControlId, val place: EditPlace) : Edit

    /** A source of [tv] on the remote: taking it off there. */
    @Serializable
    @SerialName("edit_source")
    data class EditSource(val tv: ControlId, val source: String) : Edit

    /**
     * A section of a page, from its heading: its name, the form it shows what it holds in, its place, what it holds
     * and taking it off the page.
     */
    @Serializable
    @SerialName("edit_section")
    data class EditSection(val section: Section) : Edit

    /** A room on Lights, from its heading there: its place among the rooms. */
    @Serializable
    @SerialName("edit_lights_room")
    data class EditLightsRoom(val room: RoomId) : Edit

    /** A room itself, from the pencil at its top: its name and its picture. */
    @Serializable
    @SerialName("edit_room")
    data class EditRoom(val room: RoomId) : Edit

    /** The part of a picked picture a room shows: [picture] is its address on the phone. */
    @Serializable
    @SerialName("crop")
    data class Crop(val room: RoomId, val picture: String) : Edit

    /** All that can stand on a page ([place]), each ticked while it does, to add and to take off. */
    @Serializable
    @SerialName("add")
    data class Add(val place: AddPlace) : Edit

    /** The glyphs a tab of the bottom navigation can wear, by the tab's key. */
    @Serializable
    @SerialName("tab_glyph")
    data class TabGlyph(val tab: String) : Edit

    /** A room of the user's own, named here. */
    @Serializable
    @SerialName("new_room")
    data object NewRoom : Edit

    /**
     * A section of the user's own, named here: on [room]'s page, or on Home where [room] is null; from the list behind
     * Add ([isFromList]), which it leads back to, or from the place of a new section on the page.
     */
    @Serializable
    @SerialName("new_section")
    data class NewSection(val room: RoomId?, val isFromList: Boolean = true) : Edit

    /** Back to automatic, after a confirmation: [room] alone, or everything when it is null. */
    @Serializable
    @SerialName("reset")
    data class Reset(val room: RoomId?) : Edit

    /**
     * Whether to keep what changed in edit mode, asked as it ends any other way than by Done: by Back on a tab, or for
     * the tab whose key is [tab], such as Settings, which the app goes on to once the question is answered.
     */
    @Serializable
    @SerialName("leave_edit")
    data class LeaveEdit(val tab: String? = null) : Edit
}

/**
 * Where something was tapped in edit mode: the page, and the section of Home, its sheet moves it on or takes it off.
 */
@Serializable
sealed interface EditPlace {
    @Serializable
    @SerialName("favourites")
    data object Favourites : EditPlace

    /** A section of the user's own on Home. */
    @Serializable
    @SerialName("own")
    data class Own(val section: GroupId) : EditPlace

    @Serializable
    @SerialName("room")
    data object Room : EditPlace

    @Serializable
    @SerialName("lights")
    data object Lights : EditPlace

    @Serializable
    @SerialName("music")
    data object Music : EditPlace

    @Serializable
    @SerialName("remote")
    data object Remote : EditPlace
}

/** A page that the list behind edit mode's Add fills: Home, all favourites, a room, a tab, or the bottom menu. */
@Serializable
sealed interface AddPlace {
    @Serializable
    @SerialName("home")
    data object Home : AddPlace

    @Serializable
    @SerialName("favourites")
    data object Favourites : AddPlace

    @Serializable
    @SerialName("room")
    data class Room(val room: RoomId) : AddPlace

    @Serializable
    @SerialName("lights")
    data object Lights : AddPlace

    @Serializable
    @SerialName("music")
    data object Music : AddPlace

    @Serializable
    @SerialName("remote")
    data object Remote : AddPlace

    @Serializable
    @SerialName("menu")
    data object Menu : AddPlace

    /** One section of a page, from its sheet: the cards it holds, or Home's rooms. */
    @Serializable
    @SerialName("section")
    data class Of(val section: Section) : AddPlace
}
