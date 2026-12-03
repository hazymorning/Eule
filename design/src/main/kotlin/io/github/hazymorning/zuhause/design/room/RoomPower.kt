package io.github.hazymorning.zuhause.design.room

/** The power button of a room's bar: everything in the room that is on, off at once. */
public data class RoomPower(
    public val description: String,
    public val onTurnOff: () -> Unit,
    public val isPending: Boolean = false,
)
