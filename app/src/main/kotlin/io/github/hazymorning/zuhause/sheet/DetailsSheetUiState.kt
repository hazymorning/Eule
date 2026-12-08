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
import io.github.hazymorning.zuhause.haclient.nameUnderDevice
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.allCards

/**
 * What a device's sheet shows: the card with its room's name, the controls it includes (a light group's lights), each
 * by its whole name, and the controls of its device (the main control first, then its other sensors and detectors),
 * each by the name it has under its device's ([nameUnderDevice]), as the sheet's head names the device.
 */
data class DetailsSheetUiState(
    val card: CardUiState,
    val included: List<ListedControl>,
    val deviceControls: List<ListedControl>,
    val isDisabled: Boolean,
)

/** The sheet of the card [key]; null when the card is gone. */
fun detailsSheetUiState(state: AppState, key: CardKey): DetailsSheetUiState? {
    val home = state.home
    val card = state.layout?.run { allCards().firstOrNull { it.key == key } }
    if (home == null || card == null) return null
    val main = home.controls[card.mainControl]
    val ofDevice = home.controls.values.filter { it.id == card.mainControl || it.isOnDeviceOf(main) }
    val included = main?.includes?.mapNotNull { home.listed(it, Control::name) }?.sortedBy { it.name }
    val roomName = state.layout.roomName(card)
    return DetailsSheetUiState(
        card = cardUiState(card = card, home = home, roomName = roomName),
        included = included.orEmpty(),
        deviceControls = ofDevice.sortedBy { it.mainRank }.mapNotNull { home.listed(it.id, home::nameUnderDevice) },
        isDisabled = state.areControlsDisabled,
    )
}

// A sensor or detector of the main control's device.
private fun Control.isOnDeviceOf(main: Control?): Boolean =
    main?.device != null && device == main.device && cardType in deviceControlTypes

private val deviceControlTypes = setOf(CardType.Sensor, CardType.Detector)

private fun Home.listed(id: ControlId, name: (Control) -> String): ListedControl? =
    controls[id]?.let { control ->
        ListedControl(id = id, name = name(control), control = control, state = states[id] ?: ControlState.Unknown)
    }

private fun HomeLayout?.roomName(card: CardLayout): String? = this?.rooms?.firstOrNull { it.id == card.room }?.name
