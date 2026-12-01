package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * A room as the server knows it. [image] is the server's path of the room's picture at its full
 * size, for [HomeAssistantClient.image].
 */
@Serializable
public data class Room(
    public val id: RoomId,
    public val name: String,
    public val level: LevelId?,
    public val aliases: List<String>,
    public val temperatureSource: ControlId?,
    public val humiditySource: ControlId?,
    public val image: String?,
)
