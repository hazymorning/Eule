package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId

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
        isMore && main.cardType in readings -> LeftOutReason.ReadingWithoutRoom
        else -> null
    }

private val readings = setOf(CardType.Sensor, CardType.Detector)
