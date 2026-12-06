package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.Device
import io.github.hazymorning.zuhause.haclient.RoomId
import java.util.Locale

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

    /** The name the unit is generated with, before any cleaning: the user's control name, else the device's. */
    val sourceName: String
        get() =
            when {
                main.isUserNamed -> main.name
                key is CardKey.OfDevice -> device?.name.orEmpty()
                else -> main.name.ifEmpty { device?.name.orEmpty() }
            }

    /**
     * [sourceName] without a sort prefix, and the device's model instead of a name an integration made up, however long
     * the model's name is: a card shows as much of it as fits, which tells the thing better than no name at all.
     */
    val generatedName: String?
        get() {
            val name = sourceName.replace(sortPrefix, "").trim()
            val parts = name.lowercase(Locale.ROOT).split(alphanumerics)
            val isMachine = parts.any { machineWord.matches(it) && it.count(Char::isDigit) >= MACHINE_DIGITS }
            return if (isMachine) device?.model else name
        }

    /** The names room words are looked for in: the unit's, then its device's. */
    val names: List<String> get() = listOfNotNull(sourceName, device?.name)
}

internal val CardType.isControllable: Boolean
    get() = this != CardType.Sensor && this != CardType.Detector && this != CardType.Camera

private val sortPrefix = Regex("^(x|z+|_+|\\d{1,2})[_\\-]+", RegexOption.IGNORE_CASE)
private val machineWord = Regex("^(0x[0-9a-f]{6,}|[0-9a-f]{6,})$")
private val alphanumerics = Regex("[^0-9a-z]+")
private const val MACHINE_DIGITS = 2
