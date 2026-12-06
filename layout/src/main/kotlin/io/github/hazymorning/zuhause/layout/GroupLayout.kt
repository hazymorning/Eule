package io.github.hazymorning.zuhause.layout

/**
 * A group, a section of its room's page. [name] is the user's name for it, else the one it was made with
 * ([generatedName]); null means the name of its [topic].
 */
public data class GroupLayout(
    public val id: GroupId,
    public val topic: GroupTopic?,
    public val name: String?,
    public val isHidden: Boolean,
    public val cards: List<CardLayout>,
    public val generatedName: String? = null,
)
