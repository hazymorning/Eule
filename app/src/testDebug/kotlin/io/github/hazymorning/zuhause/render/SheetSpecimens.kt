package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.StatusSheet
import io.github.hazymorning.zuhause.design.component.UnavailableSheet
import io.github.hazymorning.zuhause.design.component.statusSheetName
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.StatusKind
import io.github.hazymorning.zuhause.sheet.DetailsSheet
import io.github.hazymorning.zuhause.sheet.DetailsSheetUiState
import io.github.hazymorning.zuhause.sheet.HoldConfirm
import io.github.hazymorning.zuhause.sheet.detailsSheetUiState
import io.github.hazymorning.zuhause.sheet.statusSheetUiState

// The sheets outside edit mode on the live home, each for the first card of its type (the one with the most included
// lights for "light"), drawn in place: Material's modal lives in a window of its own, which a render does not capture.
val sheetSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "sheet",
            states =
            mapOf(
                "light" to { home: Home? -> Details(appState(checkNotNull(home)), CardType.Light) },
                "climate" to { home: Home? -> Details(appState(checkNotNull(home)), CardType.Climate) },
                "cover" to { home: Home? -> Details(appState(checkNotNull(home)), CardType.Cover) },
                "media" to { home: Home? -> Details(appState(checkNotNull(home)), CardType.Media) },
                "camera" to { home: Home? -> Details(appState(checkNotNull(home)), CardType.Camera) },
                "sensor" to { home: Home? -> Details(appState(checkNotNull(home)), CardType.Sensor) },
                "detector" to { home: Home? -> Details(appState(checkNotNull(home)), CardType.Detector) },
                "generic" to { home: Home? -> Details(appState(checkNotNull(home)), CardType.Generic) },
                "hold" to { home: Home? -> Hold(appState(checkNotNull(home))) },
                "unavailable" to { home: Home? -> Unavailable(appState(checkNotNull(home))) },
                "status" to { home: Home? -> Status(appState(checkNotNull(home))) },
            ),
            tall = true,
        ),
    )

@Composable
private fun Frame(content: @Composable () -> Unit) {
    val palette = AppTheme.palette
    Column(
        Modifier
            .fillMaxWidth()
            .background(palette.surfaceSheet, RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet))
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = Spacing.screenMargin, bottom = Spacing.sheetBottom),
    ) { content() }
}

private fun AppState.sheets(): List<DetailsSheetUiState> =
    checkNotNull(layout).statusCards.mapNotNull { detailsSheetUiState(this, it.key) }

@Composable
private fun Details(state: AppState, type: CardType) {
    val sheets = state.sheets().filter { it.card.type == type && it.card.state != ControlState.Unavailable }
    val sheet = sheets.maxBy { it.included.size }
    Frame { DetailsSheet(state = sheet, send = { _, _ -> }, still = { null }) }
}

@Composable
private fun Hold(state: AppState) {
    val sheet = state.sheets().firstOrNull { it.card.type == CardType.Lock } ?: return
    val withCode = sheet.card.copy(capabilities = sheet.card.capabilities.copy(needsCode = true))
    Frame { HoldConfirm(card = withCode, send = {}, onClose = {}) }
}

@Composable
private fun Unavailable(state: AppState) {
    val sheets = state.sheets()
    val sheet = sheets.firstOrNull { it.card.state == ControlState.Unavailable } ?: sheets.first()
    Frame { UnavailableSheet(name = sheet.card.name, hasBattery = false, onClose = {}) }
}

@Composable
private fun Status(state: AppState) {
    val status = statusSheetUiState(state, StatusKind.entries) ?: return
    Frame {
        StatusSheet(
            name = statusSheetName(status.parts),
            rooms =
            status.rooms.map { (room, cards) ->
                (room ?: "More") to cards.map { card -> @Composable { size -> SmallCard(card, size) } }
            },
        )
    }
}

@Composable
private fun SmallCard(card: CardUiState, size: CardSize) {
    Card(card = card.copy(size = size), isDisabled = false, onSend = { _, _ -> })
}
