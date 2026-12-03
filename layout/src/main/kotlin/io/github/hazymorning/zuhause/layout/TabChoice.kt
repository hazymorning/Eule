package io.github.hazymorning.zuhause.layout

import kotlinx.serialization.Serializable

/** A tab of the bottom navigation as Settings arranged it: the tab and the glyph it wears, by their names. */
@Serializable
public data class TabChoice(public val tab: String, public val glyph: String)
