package io.github.hazymorning.zuhause.layout

/** A group as generated; a card absorbed into a group card follows it in [cards]. */
internal data class GeneratedGroup(
    val id: GroupId,
    val topic: GroupTopic?,
    val name: String?,
    val cards: List<CardKey>,
)
