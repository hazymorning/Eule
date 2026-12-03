package io.github.hazymorning.zuhause.design.room

/**
 * The power button of a room's bar, there in every room with lights or players: [onTurnOff] turns everything in the
 * room that is on off at once; null while all is off already, when the button shows the room off. [state] says which,
 * for TalkBack.
 */
public data class RoomPower(
    public val description: String,
    public val state: String,
    public val onTurnOff: (() -> Unit)?,
    public val isPending: Boolean = false,
)
