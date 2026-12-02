package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.home.StatusKind
import io.github.hazymorning.zuhause.layout.CardKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Which sheet outside edit mode is open (screens 4), stored so that it survives rotation and process death. */
@Serializable
sealed interface SheetKey {
    /** The card's details sheet: `LightSheet`, `ClimateSheet` and the rest by its type. */
    @Serializable
    @SerialName("details")
    data class Details(val card: CardKey) : SheetKey

    @Serializable
    @SerialName("unavailable")
    data class Unavailable(val card: CardKey) : SheetKey

    /** The way to a lock, garage door or gate without the hold, and the way to enter a lock's code. */
    @Serializable
    @SerialName("hold_confirm")
    data class HoldConfirm(val card: CardKey) : SheetKey

    /** Today's weather and the days ahead, from Home's weather card. */
    @Serializable
    @SerialName("weather")
    data object Weather : SheetKey

    /** A speaker's or TV's sheet, from its card, Music or the player bar. */
    @Serializable
    @SerialName("player")
    data class Player(val control: ControlId) : SheetKey

    /** What a status part opens: the cards of these kinds, per room. */
    @Serializable
    @SerialName("status")
    data class Status(val kinds: List<StatusKind>) : SheetKey
}
