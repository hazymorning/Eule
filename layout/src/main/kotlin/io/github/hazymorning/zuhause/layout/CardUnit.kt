package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.Device
import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * The controls one card stands for. [controls] starts with the main control. [room] is the server room it is in,
 * [absorbedBy] is the group card that stands for this unit instead, and [includes] are the units this one absorbed.
 */
internal data class CardUnit(
    val key: CardKey,
    val controls: List<Control>,
    val device: Device?,
    val room: RoomId?,
    val absorbedBy: CardKey? = null,
    val includes: List<CardKey> = emptyList(),
) {
    val main: Control get() = controls.first()
    val isControllable: Boolean get() = main.cardType.isControllable
    val isReadingOnly: Boolean get() = controls.all { it.cardType == CardType.Sensor }

    /**
     * The unit's name: the name Home Assistant shows for its main control, else, for a control it names nothing, its
     * device's. It is never trimmed of a room's name, never put together anew, never replaced by a maker's or a
     * model's: a thing goes by the name it has in Home Assistant, where the user named it and looks for it.
     */
    val name: String get() = main.name.ifEmpty { device?.name.orEmpty() }

    /** The names room words are looked for in: the unit's, then its device's. */
    val names: List<String> get() = listOfNotNull(name, device?.name)
}

internal val CardType.isControllable: Boolean
    get() = this != CardType.Sensor && this != CardType.Detector && this != CardType.Camera
