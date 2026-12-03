package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.shownTabs
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.ProposalAnswer
import io.github.hazymorning.zuhause.layout.ProposalRoom
import io.github.hazymorning.zuhause.layout.TabChoice
import io.github.hazymorning.zuhause.layout.counted
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.layout.withTabs
import java.time.Instant

/** A room transition finished opening [room]: one use of the room (layout §8.6). */
fun App.countUse(room: RoomId) {
    reduce { it.copy(use = it.use.counted(listOf(LayoutKey.Room(room)), Instant.now())) }
}

/** The proposed rooms become rooms; the answer is kept beside the changes, and no reset or undo touches it. */
fun App.confirmProposal(rooms: List<ProposalRoom>) {
    reduce { it.copy(changes = it.changes.copy(proposalAnswer = ProposalAnswer.Confirmed(rooms))) }
}

/** No room is made: the devices without a room stay in More. */
fun App.skipProposal() {
    reduce { it.copy(changes = it.changes.copy(proposalAnswer = ProposalAnswer.Skipped)) }
}

/** Home's rooms as a grid, or the carousel again: a choice kept beside the changes, out of reach of reset and undo. */
fun App.setRoomGrid(isGrid: Boolean) {
    reduce { it.copy(changes = it.changes.copy(isRoomGrid = isGrid)) }
}

/**
 * The bottom navigation's tabs in the order and with the glyphs chosen in edit mode: an edit step that Undo takes back,
 * out of reach of reset.
 */
fun App.setTabs(tabs: List<ShownTab>) {
    val chosen = tabs.map { TabChoice(tab = it.tab.name, glyph = it.glyph.name) }
    reduce { it.copy(changes = it.changes.withTabs(chosen)) }
}

/** The bottom navigation's tabs as edit mode arranged them, else as they come. */
val AppState.tabs: List<ShownTab>
    get() = shownTabs(changes.tabs.map { it.tab to it.glyph })

/** The star of a device's sheet: [card] joins the favourites ahead of the ranked ones, or leaves them. */
fun App.setPinned(card: CardKey, isPinned: Boolean) {
    change(if (isPinned) LayoutChange.Pin(card) else LayoutChange.Unpin(card))
}

/** Settings' accent, kept with the layout's changes on this phone. */
fun App.setAccent(accent: Accent) {
    change(LayoutChange.SetAccent(accent.name))
}

/** The accent chosen in Settings, else the default. */
val AppState.accent: Accent
    get() {
        val chosen =
            changes.changes
                .filterIsInstance<LayoutChange.SetAccent>()
                .lastOrNull()
                ?.accent
        return Accent.entries.find { it.name == chosen } ?: Accent.NordicMoss
    }

internal fun App.change(change: LayoutChange) {
    reduce { state -> state.generated?.let { state.copy(changes = state.changes.with(change, it)) } ?: state }
}
