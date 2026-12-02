package io.github.hazymorning.zuhause.layout

/**
 * A tab's own list: [order] holds every item it could list, the user's order for those moved there and the server's
 * for the rest; [hidden] the items the user took out of it, in the order they were taken out.
 */
public data class ViewLayout(
    public val order: List<LayoutKey> = emptyList(),
    public val hidden: Set<LayoutKey> = emptySet(),
)
