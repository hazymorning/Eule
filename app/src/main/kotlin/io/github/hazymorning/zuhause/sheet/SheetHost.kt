package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.edit.EditSheet
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.media.PlayerSheetEntry
import io.github.hazymorning.zuhause.media.PlayerUiState
import io.github.hazymorning.zuhause.media.SourcesSheetEntry
import io.github.hazymorning.zuhause.media.SpeakersSheetEntry

/**
 * The sheet [sheets] has open, in the middle of whichever screen is shown, live with the home's state; a device that
 * is gone closes its sheet. [onOpenRoom] opens a room from its edit sheet, [onOpenTab] a tab's place from its.
 */
@Composable
fun SheetHost(
    app: App,
    sheets: Sheets,
    players: List<PlayerUiState>,
    onOpenRoom: (RoomId) -> Unit,
    onOpenBundle: (ControlId) -> Unit,
    onOpenTab: (ShownTab) -> Unit,
) {
    val close = sheets::close
    when (val shown = sheets.shown) {
        is SheetKey.Details -> DeviceSheet(app, sheets, shown)
        is SheetKey.Player -> PlayerSheetEntry(app = app, players = players, control = shown.control, onClose = close)
        is SheetKey.Speakers -> SpeakersSheetEntry(app = app, players = players, leader = shown.leader, onClose = close)
        is SheetKey.Sources -> SourcesSheetEntry(app = app, players = players, control = shown.control, onClose = close)
        SheetKey.Status -> StatusSheet(app, onDismiss = close)
        SheetKey.Weather -> WeatherSheet(app, onDismiss = close)
        SheetKey.Connection -> ConnectionSheet(app, onDismiss = close)
        is SheetKey.Edit -> {
            EditSheet(
                app = app,
                sheets = sheets,
                key = shown,
                onOpenRoom = onOpenRoom,
                onOpenBundle = onOpenBundle,
                onOpenTab = onOpenTab,
            )
        }

        null -> Unit
    }
}

@Composable
private fun DeviceSheet(app: App, sheets: Sheets, key: SheetKey.Details) {
    val state by app.state.collectUiState { detailsSheetUiState(it, key.card) }
    val shown = state
    if (shown == null) {
        LaunchedEffect(key) { sheets.close() }
        return
    }
    val card = shown.card
    val page =
        devicePage(
            state = shown,
            send = { command, isUse -> app.send(command, card.subjects, isUse) },
            still = app.still,
        )
    Sheet(
        title = page.title,
        subtitle = page.subtitle,
        action = page.action,
        onDismiss = sheets::close,
        content = page.content,
    )
}
