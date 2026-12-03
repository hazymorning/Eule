package io.github.hazymorning.zuhause.design.room

/**
 * The power button of a room's bar, there in every room with lights or players: [onTurnOff] turns everything in the
 * room that is on off at once; null while all is off already. It is in the accent only while the room [isActive], a
 * light on or music playing, and grey while the room is at rest, as an idle player leaves it. [state] says which, for
 * TalkBack.
 */
public data class RoomPower(
    public val description: String,
    public val state: String,
    public val onTurnOff: (() -> Unit)?,
    public val isActive: Boolean,
    public val isPending: Boolean = false,
)
