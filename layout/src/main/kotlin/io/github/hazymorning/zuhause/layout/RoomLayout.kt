package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * A room. [name] is null only for More, which shows only while it holds a shown card. Its groups may hold cards that
 * are not shown: hidden or left out.
 */
public data class RoomLayout(
    public val id: RoomId,
    public val name: String?,
    public val generatedName: String?,
    public val isCreated: Boolean,
    public val leftOut: LeftOutReason?,
    public val isHidden: Boolean,
    public val groups: List<GroupLayout>,
    public val roomLight: List<ControlId>,
    public val temperatureSources: List<ControlId>,
    public val humiditySources: List<ControlId>,
)
