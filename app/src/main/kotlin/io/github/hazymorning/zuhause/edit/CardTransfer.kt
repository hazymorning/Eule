package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset

/**
 * The grids of one page among which a card can be carried, each a section of the page by its key ([GridEdit.zone]):
 * the sections of a room, or Home's favourites and the sections of the user's own. A card carried out of its section
 * and over another shows there where it would land, while the section it left closes up behind it; let go there, it is
 * moved into that section ([onMove], by the card, the section it comes from and the one it goes to, and the cards it
 * then lies between there), and settles into its place from where it was let go.
 */
@Stable
internal class CardTransfer(var onMove: (card: Any, from: Any, to: Any, before: Any?, after: Any?) -> Unit) {
    private val zones = mutableMapOf<Any, ReorderState<*>>()

    /** The grid [state] is the section [zone] of the page, for as long as it is composed. */
    fun join(zone: Any, state: ReorderState<*>) {
        zones[zone] = state
    }

    fun leave(zone: Any, state: ReorderState<*>) {
        if (zones[zone] === state) zones.remove(zone)
    }

    /** The section, other than [from], whose grid holds [middle] in the window, with its grid; null for none. */
    fun over(from: Any, middle: Offset): Pair<Any, ReorderState<*>>? =
        zones.entries.firstOrNull { (zone, state) -> zone != from && state.holds(middle) }?.toPair()

    /** The grid of the section [zone]; null once it is gone. */
    fun gridOf(zone: Any): ReorderState<*>? = zones[zone]

    /** No section but [kept], if any, shows a card carried over it any more. */
    fun clear(kept: ReorderState<*>? = null) {
        zones.values.filter { it !== kept }.forEach { it.unvisit() }
    }
}

/** The sections of the page among which cards can be carried; null where a page has one grid alone. */
internal val LocalCardTransfer: ProvidableCompositionLocal<CardTransfer?> = staticCompositionLocalOf { null }
