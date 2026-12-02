package io.github.hazymorning.zuhause.design.room

/** The light switch of a room card or header: all of the room's lights at once. */
public data class RoomLight(
    public val isOn: Boolean,
    public val description: String,
    public val onToggle: () -> Unit,
    public val isPending: Boolean = false,
)
