package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.LevelId
import io.github.hazymorning.zuhause.haclient.RoomId

/** A room self-setup can place cards in: a server room, a confirmed proposal room, a created room, or More. */
internal data class SetupRoom(
    val id: RoomId,
    val name: String?,
    val level: LevelId?,
    val words: WordSet,
    val isCreated: Boolean = false,
    val isProposal: Boolean = false,
    val temperatureSource: ControlId? = null,
    val humiditySource: ControlId? = null,
)
