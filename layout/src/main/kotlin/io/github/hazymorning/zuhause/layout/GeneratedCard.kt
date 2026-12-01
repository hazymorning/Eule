package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId

/** A generated card in the room self-setup put it in. */
internal data class GeneratedCard(val unit: CardUnit, val room: RoomId, val leftOut: LeftOutReason?) {
    val key: CardKey get() = unit.key
    val isVisible: Boolean get() = leftOut == null && unit.absorbedBy == null
    val topic: GroupTopic get() = unit.main.cardType.topic

    /** The members of the group the main control is, if it is one. */
    val includedControls: List<ControlId> get() = unit.main.includes
}

/** S12 in a room with [words]: trimmed, or the device's maker and model when trimming leaves nothing. */
internal fun GeneratedCard.nameIn(words: WordSet): String? {
    val device = unit.device
    val model = device?.model?.let { listOfNotNull(device.manufacturer, it).joinToString(" ") }
    val name = unit.generatedName ?: return null
    return trimmed(name, words).ifEmpty { model }
}
