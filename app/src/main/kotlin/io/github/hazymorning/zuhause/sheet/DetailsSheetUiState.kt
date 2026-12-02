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

/**
 * What a device's sheet shows: the card with its room's name, the controls it includes (a light group's lights), the
 * controls of its device (the main control first, then its other sensors and detectors) and whether it is pinned.
 */
data class DetailsSheetUiState(
    val card: CardUiState,
    val included: List<ListedControl>,
    val deviceControls: List<ListedControl>,
    val isPinned: Boolean,
    val isDisabled: Boolean,
)

/** The sheet of the card [key]; null when the card is gone. */
fun detailsSheetUiState(state: AppState, key: CardKey): DetailsSheetUiState? {
    val home = state.home
    val card = state.layout?.run { allCards().firstOrNull { it.key == key } }
    if (home == null || card == null) return null
    val main = home.controls[card.mainControl]
    val deviceControls = home.controls.values.filter { it.id == card.mainControl || it.isOnDeviceOf(main) }
    val included = main?.run { includes.mapNotNull { home.listedControl(it) }.sortedBy { it.name } }
    val roomName = state.layout.roomName(card)
    return DetailsSheetUiState(
        card = cardUiState(card = card, home = home, roomName = roomName),
        included = included.orEmpty(),
        deviceControls = deviceControls.sortedBy { it.mainRank }.mapNotNull { home.listedControl(it.id) },
        isPinned = card.isPinned,
        isDisabled = state.areControlsDisabled,
    )
}

// A sensor or detector of the main control's device.
private fun Control.isOnDeviceOf(main: Control?): Boolean =
    main?.device != null && device == main.device && cardType in deviceControlTypes

private val deviceControlTypes = setOf(CardType.Sensor, CardType.Detector)

private fun Home.listedControl(id: ControlId): ListedControl? =
    controls[id]?.let { control ->
        val name = control.name.ifEmpty { devices.firstOrNull { it.id == control.device }?.name.orEmpty() }
        ListedControl(id = id, name = name, control = control, state = states[id] ?: ControlState.Unknown)
    }

/** Every card of the layout: the rooms', the favourites and the status cards. */
fun HomeLayout.allCards(): Sequence<CardLayout> =
    rooms.asSequence().flatMap { room -> room.groups.flatMap { it.cards } } + favourites + statusCards

private fun HomeLayout?.roomName(card: CardLayout): String? = this?.rooms?.firstOrNull { it.id == card.room }?.name
