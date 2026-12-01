package io.github.hazymorning.zuhause.layout

import kotlinx.serialization.Serializable

/** The uses of a card or a room on one day, counted in days since the epoch. */
@Serializable
public data class UseCount(public val subject: LayoutKey, public val day: Long, public val count: Int)
