package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * A device, by the name Home Assistant shows for it: the user's, else its integration's. [linked] are the other devices
 * the server knows as the same unit through another integration.
 */
@Serializable
public data class Device(
    public val id: DeviceId,
    public val name: String,
    public val isUserNamed: Boolean,
    public val room: RoomId?,
    public val parent: DeviceId?,
    public val model: String?,
    public val manufacturer: String?,
    public val linked: List<DeviceId>,
    public val mainControl: ControlId?,
)
