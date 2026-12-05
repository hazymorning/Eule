package io.github.hazymorning.zuhause.design.room

/**
 * The pencil that stands in a room's bar for its power button while edit mode is open: [onChange] opens what changes
 * the room itself, such as its name and picture; [description] says so for TalkBack.
 */
public data class RoomChange(public val description: String, public val onChange: () -> Unit)
