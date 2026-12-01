package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.Home

/** What self-setup yields for the current home, before any changes. */
public class GeneratedLayout internal constructor(
    /** The rooms to propose, only when no server room holds a shown controllable card and no answer is stored. */
    public val proposal: List<ProposalRoom>?,
    internal val rooms: List<GeneratedRoom>,
    internal val cards: Map<CardKey, GeneratedCard>,
    internal val linkedKeys: Map<CardKey, CardKey>,
    internal val home: Home,
    internal val input: SetupInput,
) {
    private val groups = rooms.flatMap { it.groups }.flatMap { group -> group.cards.map { it to group.id } }.toMap()

    internal fun groupOf(card: CardKey): GroupId? = groups[card]
}
