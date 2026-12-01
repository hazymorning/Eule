package io.github.hazymorning.zuhause.layout

/** A group. A null [name] means the name of its [topic], or no heading for a room's one unnamed group. */
public data class GroupLayout(
    public val id: GroupId,
    public val topic: GroupTopic?,
    public val name: String?,
    public val isHidden: Boolean,
    public val cards: List<CardLayout>,
)
