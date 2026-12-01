package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId

/** A room as generated, in order. [bucket] is its level's place in the room order; More comes last. */
internal data class GeneratedRoom(
    val room: SetupRoom,
    val bucket: Int,
    val groups: List<GeneratedGroup>,
    val temperatureSources: List<ControlId>,
    val humiditySources: List<ControlId>,
) {
    val id: RoomId get() = room.id
    val name: String? get() = room.name
    val words: WordSet get() = room.words
}
