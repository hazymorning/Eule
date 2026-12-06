package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How a section shows what it holds: two to a row down the page, or side by side in one row that scrolls sideways. */
public enum class SectionForm { Grid, Row }

/**
 * A section of a page: Home's rooms, its favourites, its weather and the sections of the user's own there, and a
 * room's sections, which are its groups.
 */
@Serializable
public sealed interface Section {
    @Serializable
    @SerialName("rooms")
    public data object Rooms : Section

    @Serializable
    @SerialName("favourites")
    public data object Favourites : Section

    /** Home's forecast, which has the one form. */
    @Serializable
    @SerialName("weather")
    public data object Weather : Section

    /** A section of the user's own on Home, by the id it was made with ([LayoutChange.CreateSection]). */
    @Serializable
    @SerialName("own")
    public data class Own(public val id: GroupId) : Section

    /** A section of a room's page: one of its groups. */
    @Serializable
    @SerialName("group")
    public data class Group(public val group: GroupId) : Section

    /**
     * A section of a room by its kind, as forms were stored before a room's sections were its groups; it stands for
     * the group of that kind ([current]).
     */
    @Serializable
    @SerialName("in_room")
    public data class InRoom(public val room: RoomId, public val kind: String) : Section
}

/** The form a section has until the user gives it the other: the rooms lie in a row, everything else in a grid. */
public val Section.generatedForm: SectionForm
    get() = if (this == Section.Rooms) SectionForm.Row else SectionForm.Grid

/** The section as it is now: a room's section stored by its kind as the group of that kind, any other as it is. */
internal val Section.current: Section
    get() =
        when (this) {
            is Section.InRoom -> {
                val topic = kinds[kind]?.name?.lowercase() ?: kind
                Section.Group(GroupId("${room.value}/$topic"))
            }

            else -> this
        }

/**
 * What a change of the section is about, such as of its name or its form: a room's section's group, or Home's section.
 */
public val Section.subject: LayoutKey
    get() =
        when (val shown = current) {
            is Section.Group -> LayoutKey.Group(shown.group)
            else -> LayoutKey.Block(shown)
        }

// The kinds a room's sections had before they were its groups, by the topic of the group each now is.
private val kinds =
    mapOf(
        "Lighting" to GroupTopic.Light,
        "Media" to GroupTopic.Media,
        "ClimateAndShading" to GroupTopic.Climate,
        "Scenes" to GroupTopic.Scene,
        "SecurityAndSensors" to GroupTopic.Safety,
        "Other" to GroupTopic.Other,
    )
