package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How a section shows what it holds: two to a row down the page, or side by side in one row that scrolls sideways. */
public enum class SectionForm { Grid, Row }

/** A section that takes either form: Home's rooms, Home's favourites, or a section of a room, named by its kind. */
@Serializable
public sealed interface Section {
    @Serializable
    @SerialName("rooms")
    public data object Rooms : Section

    @Serializable
    @SerialName("favourites")
    public data object Favourites : Section

    @Serializable
    @SerialName("in_room")
    public data class InRoom(public val room: RoomId, public val kind: String) : Section
}

/** The form a section has until the user gives it the other: the rooms lie in a row, everything else in a grid. */
public val Section.generatedForm: SectionForm
    get() = if (this == Section.Rooms) SectionForm.Row else SectionForm.Grid
