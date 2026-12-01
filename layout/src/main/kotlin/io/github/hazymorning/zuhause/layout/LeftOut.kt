package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind

/** S6, the reasons that depend on the unit alone: a junk name, or only metering or technical readings. */
internal fun CardUnit.leftOutByName(junk: LeftOutWords): LeftOutReason? {
    val words = foldedWords(sourceName)
    val text = " ${words.joinToString(" ")} "
    val isJunk =
        junk.words.any { folded(it) in words } ||
            junk.phrases.any { phrase -> " ${foldedWords(phrase).joinToString(" ")} " in text }
    return when {
        isJunk -> LeftOutReason.JunkName

        // The server gives metering and technical readings (power, energy, battery, timestamp) no kind at all.
        isReadingOnly && main.kind == null -> LeftOutReason.TechnicalReading

        else -> null
    }
}

/** S6, the reasons that depend on where the unit ends up. */
internal fun CardUnit.leftOutByRoom(isMore: Boolean, roomReadings: Collection<ControlId>): LeftOutReason? =
    when {
        isReadingOnly && main.id in roomReadings -> LeftOutReason.RoomTemperature
        isMore && main.cardType in readings && main.kind !in shownWithoutRoom -> LeftOutReason.ReadingWithoutRoom
        else -> null
    }

private val readings = setOf(CardType.Sensor, CardType.Detector)

// Detectors that warn, and door contacts, matter even where no room is known.
private val shownWithoutRoom =
    setOf(
        ControlKind.Smoke,
        ControlKind.Moisture,
        ControlKind.Gas,
        ControlKind.CarbonMonoxide,
        ControlKind.Door,
        ControlKind.GarageDoor,
    )
