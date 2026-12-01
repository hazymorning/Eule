package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.areControlsDisabled
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.design.component.CardSize as DesignCardSize

/**
 * What a sheet about one card shows (screens 4): the card with its room's name, the controls it includes (a light
 * group's lights) and the readings of its device (the main control first, then its other sensors and detectors).
 */
data class CardSheetUiState(
    val card: CardUiState,
    val included: List<Reading>,
    val readings: List<Reading>,
    val isDisabled: Boolean,
)

/** The sheet of the card [key]; null when the card is gone. */
fun cardSheetUiState(state: AppState, key: CardKey): CardSheetUiState? {
    val home = state.home
    val card = state.layout?.run { allCards().firstOrNull { it.key == key } }
    if (home == null || card == null) return null
    val main = home.controls[card.mainControl]
    val readings = home.controls.values.filter { it.id == card.mainControl || it.isReadingOf(main) }
    val included = main?.run { includes.mapNotNull { home.reading(it) }.sortedBy { it.name } }
    val roomName = state.layout.roomName(card)
    return CardSheetUiState(
        card = cardUiState(card = card, home = home, size = DesignCardSize.Small, roomName = roomName),
        included = included.orEmpty(),
        readings = readings.sortedBy { it.mainRank }.mapNotNull { home.reading(it.id) },
        isDisabled = state.areControlsDisabled,
    )
}

// A sensor or detector of the main control's device.
private fun Control.isReadingOf(main: Control?): Boolean =
    main?.device != null && device == main.device && cardType in readingTypes

private val readingTypes = setOf(CardType.Sensor, CardType.Detector)

private fun Home.reading(id: ControlId): Reading? =
    controls[id]?.let { control ->
        val name = control.name.ifEmpty { devices.firstOrNull { it.id == control.device }?.name.orEmpty() }
        Reading(id = id, name = name, control = control, state = states[id] ?: ControlState.Unknown)
    }

private fun HomeLayout.allCards(): Sequence<CardLayout> =
    rooms.asSequence().flatMap { room -> room.groups.flatMap { it.cards } } + favourites + statusCards

private fun HomeLayout?.roomName(card: CardLayout): String? = this?.rooms?.firstOrNull { it.id == card.room }?.name
