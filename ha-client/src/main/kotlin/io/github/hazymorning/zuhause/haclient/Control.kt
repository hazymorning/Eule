package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * One thing the app can show or operate. [name] is the name Home Assistant shows for it, made as Home Assistant makes
 * it; [isUserNamed] tells whether the user named it there. [room] is set only when the control itself is placed in a
 * room, apart from its device. A lower [mainRank] means the control stands for its device more. [remote] is set for a
 * media player whose keys can be pressed. [integration] names what provides it, such as `sonos`; it is empty for a
 * control the server keeps no entry for. [isBattery] marks a sensor of its device's battery, of its charge, a reading
 * the server gives no kind, as it gives none to power or energy, or of whether it runs low. [bundle] holds the players
 * a bundle's main player stands for, itself first ([PlayerBundle]); it is empty for any other control.
 */
@Serializable
public data class Control(
    public val id: ControlId,
    public val device: DeviceId?,
    public val room: RoomId?,
    public val cardType: CardType,
    public val kind: ControlKind?,
    public val capabilities: Capabilities,
    public val includes: List<ControlId>,
    public val isAuxiliary: Boolean,
    public val mainRank: Int,
    public val name: String,
    public val isUserNamed: Boolean,
    public val unit: String?,
    public val remote: Remote? = null,
    public val integration: String = "",
    public val isBattery: Boolean = false,
    public val bundle: List<ControlId> = emptyList(),
)
