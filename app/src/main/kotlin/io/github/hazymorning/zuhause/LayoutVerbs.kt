package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.shownTabs
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Corners
import io.github.hazymorning.zuhause.design.theme.key
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.ProposalAnswer
import io.github.hazymorning.zuhause.layout.ProposalRoom
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.TabChoice
import io.github.hazymorning.zuhause.layout.counted
import io.github.hazymorning.zuhause.layout.withTabs
import java.time.Instant
import kotlin.math.roundToInt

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

/** [section] as a grid, or as a row that scrolls sideways: an edit step, which Undo takes back and a reset drops. */
fun App.setForm(section: Section, form: SectionForm) {
    change(LayoutChange.SetForm(section, form))
}

/**
 * The bottom navigation's tabs in the order and with the glyphs chosen on its page: an edit step that Undo takes back,
 * out of reach of reset.
 */
fun App.setTabs(tabs: List<ShownTab>) {
    val chosen = tabs.map { TabChoice(tab = it.key, glyph = it.glyph.name) }
    reduce { it.copy(changes = it.changes.withTabs(chosen)) }
}

/** The bottom navigation's tabs as its page arranged them, else as they come; a room's tab while the room shows. */
val AppState.tabs: List<ShownTab>
    get() {
        val rooms =
            layout?.rooms.orEmpty().filter { !it.isHidden }.mapNotNull { room -> room.name?.let { room.id.value to it } }
        return shownTabs(changes.tabs.map { it.tab to it.glyph }, rooms.toMap())
    }

/** Settings' accent, kept with the layout's changes on this phone under its key. */
fun App.setAccent(accent: Accent) {
    change(LayoutChange.SetAccent(accent.key))
}

/** The accent chosen in Settings, else the default. */
val AppState.accent: Accent
    get() {
        val chosen =
            changes.changes
                .filterIsInstance<LayoutChange.SetAccent>()
                .lastOrNull()
                ?.accent
        return Accent.fromKey(chosen)
    }

/** Settings' corners, kept with the layout's changes on this phone as the accent is. */
fun App.setCorners(corners: Corners) {
    change(LayoutChange.SetCorners(corners.card.value.roundToInt()))
}

/** The corners chosen in Settings, else the default. */
val AppState.corners: Corners
    get() {
        val chosen = changes.changes.filterIsInstance<LayoutChange.SetCorners>().lastOrNull()
        return chosen?.let { Corners.of(it.corner) } ?: Corners.Default
    }

/** Applies [change] to the layout as an edit step of its own. */
internal fun App.change(change: LayoutChange) {
    change(listOf(change))
}
