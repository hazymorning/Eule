package io.github.hazymorning.zuhause.shortcut

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardGlyph
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.ShortcutMenu
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.lights.lightsUiState

/** A shortcut in the menu of the app's icon on the launcher. */
sealed interface Shortcut {
    /** The launcher's id of the shortcut. */
    val id: String

    /** Turns off every light that is on, as All off on Lights does. */
    data object LightsOff : Shortcut {
        override val id: String = "lights_off"
    }

    /** Runs the scene or script of a card, as a tap on the card does. */
    data class Run(
        val main: ControlId,
        val name: String,
        val glyph: Glyph,
        val controls: List<ControlId>,
        val subjects: List<LayoutKey>,
    ) : Shortcut {
        override val id: String get() = "run_${main.value}"
    }
}

/**
 * The shortcuts for the home of [state]: Lights off while it has a light, then as many as [ShortcutMenu.SCENES] scenes
 * and scripts, those run most often from the app first and the favourites' order after them. None while signed out.
 */
fun shortcutsOf(state: AppState): List<Shortcut> {
    val home = state.home ?: return emptyList()
    val layout = state.layout ?: return emptyList()
    val favourites = layout.favourites.map { cardUiState(it, home, roomName = null) }
    val inRooms = layout.shownRooms().flatMap { room -> room.shownCards().map { cardUiState(it, home, roomName = room.name) } }
    val uses =
        state.use.counts
            .groupingBy { it.subject }
            .fold(initialValue = 0) { total, use -> total + use.count }
    val scenes =
        (favourites + inRooms)
            .asSequence()
            .filter { it.type == CardType.Scene }
            .distinctBy { it.main }
            .sortedByDescending { uses[LayoutKey.Card(it.key)] ?: 0 }
            .take(ShortcutMenu.SCENES)
            .map(::runOf)
            .toList()
    val hasLights = lightsUiState(state).lights.isNotEmpty()
    return listOfNotNull(Shortcut.LightsOff.takeIf { hasLights }) + scenes
}

private fun runOf(card: CardUiState): Shortcut.Run =
    Shortcut.Run(
        main = card.main,
        name = card.name,
        glyph = cardGlyph(card),
        controls = card.controls,
        subjects = card.subjects,
    )
