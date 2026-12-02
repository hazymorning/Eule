package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.cardIcon
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.component.HoldCommand
import io.github.hazymorning.zuhause.design.component.HoldConfirmSheet
import io.github.hazymorning.zuhause.design.component.Sheet
import io.github.hazymorning.zuhause.design.component.StatusSheet
import io.github.hazymorning.zuhause.design.component.UnavailableSheet
import io.github.hazymorning.zuhause.design.component.statusSheetName
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.media.PlayerSheetEntry
import io.github.hazymorning.zuhause.media.PlayerUiState

/**
 * The sheet [sheets] has open, over whichever screen is shown, live with the home's state. A sheet whose card or
 * status is gone closes itself.
 */
@Composable
fun SheetHost(app: App, sheets: Sheets, players: List<PlayerUiState>) {
    when (val shown = sheets.shown) {
        null -> {}

        SheetKey.Weather -> {
            ZuhauseTheme { WeatherSheet(app, onDismiss = sheets::close) }
        }

        is SheetKey.Player -> {
            PlayerSheetEntry(app = app, players = players, control = shown.control, onClose = sheets::close)
        }

        is SheetKey.Details, is SheetKey.Unavailable, is SheetKey.HoldConfirm, is SheetKey.Status -> {
            CardSheet(app, sheets, shown)
        }
    }
}

// The sheets about one card or the status, still drawn with the earlier kit.
@Composable
private fun CardSheet(app: App, sheets: Sheets, shown: SheetKey) {
    AppTheme {
        Sheet(shown = shown, onDismiss = sheets::close) { key ->
            when (key) {
                is SheetKey.Details -> {
                    SheetForCard(
                        app,
                        sheets,
                        key.card,
                    ) { state, send -> DetailsSheet(state, send, app.still) }
                }

                is SheetKey.Unavailable -> {
                    SheetForCard(app, sheets, key.card) { state, _ ->
                        UnavailableSheet(name = state.card.name, hasBattery = false, onClose = sheets::close)
                    }
                }

                is SheetKey.HoldConfirm -> {
                    SheetForCard(app, sheets, key.card) { state, send ->
                        HoldConfirm(card = state.card, send = { send(it, true) }, onClose = sheets::close)
                    }
                }

                is SheetKey.Status -> {
                    SheetForStatus(app, sheets, key)
                }

                SheetKey.Weather, is SheetKey.Player -> {}
            }
        }
    }
}

@Composable
private fun SheetForCard(
    app: App,
    sheets: Sheets,
    key: CardKey,
    content: @Composable (DetailsSheetUiState, (Command, Boolean) -> Unit) -> Unit,
) {
    val state by app.state.collectUiState { detailsSheetUiState(it, key) }
    val shown = state
    if (shown == null) {
        LaunchedEffect(key) { sheets.close() }
    } else {
        content(shown) { command, isUse -> app.send(command, shown.card.subjects, isUse) }
    }
}

@Composable
private fun SheetForStatus(app: App, sheets: Sheets, key: SheetKey.Status) {
    val state by app.state.collectUiState { statusSheetUiState(it, key.kinds) }
    val shown = state
    if (shown == null) {
        LaunchedEffect(key) { sheets.close() }
        return
    }
    StatusSheet(
        name = statusSheetName(shown.parts),
        rooms =
        shown.rooms.map { (room, cards) ->
            (room ?: stringResource(R.string.room_more_name)) to
                cards.map { card ->
                    @Composable { _ ->
                        Card(card = card, onSend = { command, isUse -> app.send(command, card.subjects, isUse) })
                    }
                }
        },
    )
}

// A code is kept in memory only, never in the saved state.
@Composable
internal fun HoldConfirm(card: CardUiState, send: (Command) -> Unit, onClose: () -> Unit) {
    val command = holdCommand(card)
    val code = remember(card.key) { TextFieldState() }.takeIf { card.capabilities.needsCode }
    HoldConfirmSheet(
        name = card.name,
        room = card.roomName,
        icon = cardIcon(card),
        command = command,
        onConfirm = {
            val entered = code?.run { text.toString().ifEmpty { null } }
            send(
                when (command) {
                    HoldCommand.Unlock -> Command.Unlock(card.controls, entered)
                    HoldCommand.Lock -> Command.Lock(card.controls, entered)
                    HoldCommand.Open -> Command.Open(card.controls)
                    HoldCommand.Close -> Command.Close(card.controls)
                },
            )
            onClose()
        },
        onCancel = onClose,
        code = code,
    )
}

// What the hold would do now (components 0.3.5): unlock a locked lock, lock any other; open a closed door, else close.
private fun holdCommand(card: CardUiState): HoldCommand {
    val lock = (card.state as? ControlState.Lock)?.phase
    val cover = (card.state as? ControlState.Cover)?.phase
    return when {
        card.type == CardType.Lock -> {
            if (lock == null ||
                lock == LockPhase.Locked
            ) {
                HoldCommand.Unlock
            } else {
                HoldCommand.Lock
            }
        }

        cover == null || cover == CoverPhase.Closed -> {
            HoldCommand.Open
        }

        else -> {
            HoldCommand.Close
        }
    }
}
