package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.haclient.ControlId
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

    /** A speaker's or TV's sheet, from its card, Music or the player bar. */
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
}
