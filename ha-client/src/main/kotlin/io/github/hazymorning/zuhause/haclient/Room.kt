package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * A room as the server knows it. [icon] is the icon chosen for it there, such as "mdi:sofa", if any. [image] is the
 * server's path of the room's picture at its full size, for [HomeAssistantClient.image]. [createdAt] is when the server
 * created it, in epoch seconds; 0 for a room created before the server recorded it (area registry version 1.7).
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
    public val createdAt: Double = 0.0,
    public val icon: String? = null,
)
