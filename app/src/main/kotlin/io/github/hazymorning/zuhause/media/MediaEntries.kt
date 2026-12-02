package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.haclient.ControlId

/** The leaders as they started playing, the latest first; kept across rotation and process death. */
@Composable
fun rememberStartOrder(players: List<PlayerUiState>): List<ControlId> {
    var saved by rememberSaveable(stateSaver = idsSaver) { mutableStateOf(emptyList()) }
    val order = startOrder(previous = saved, players = players)
    SideEffect { saved = order }
    return order
}

@Composable
fun MusicEntry(
    app: App,
    players: List<PlayerUiState>,
    startOrder: List<ControlId>,
    onBack: () -> Unit,
    onOpenPlayer: (ControlId) -> Unit,
    contentPadding: PaddingValues,
) {
    MusicScreen(
        state = musicUiState(players, startOrder),
        onBack = onBack,
        onSend = app::send,
        onOpenPlayer = onOpenPlayer,
        contentPadding = contentPadding,
    )
}

@Composable
fun RemoteEntry(app: App, players: List<PlayerUiState>, onBack: () -> Unit, contentPadding: PaddingValues) {
    var picked by rememberSaveable(stateSaver = idSaver) { mutableStateOf<ControlId?>(null) }
    RemoteScreen(
        state = remoteUiState(players, picked),
        onBack = onBack,
        onPick = { picked = it },
        onSend = app::send,
        contentPadding = contentPadding,
    )
}

/** [control]'s sheet, live; it closes itself when the player is gone. */
@Composable
fun PlayerSheetEntry(app: App, players: List<PlayerUiState>, control: ControlId, onClose: () -> Unit) {
    val player = players.find { it.id == control }
    if (player == null) {
        LaunchedEffect(control) { onClose() }
    } else {
        ZuhauseTheme {
            PlayerSheet(player = player, group = groupOf(player, players), onSend = app::send, onClose = onClose)
        }
    }
}

private val idsSaver =
    listSaver<List<ControlId>, String>(
        save = { ids -> ids.map { it.value } },
        restore = { values -> values.map(::ControlId) },
    )

private val idSaver =
    listSaver<ControlId?, String>(
        save = { id -> listOfNotNull(id?.value) },
        restore = { values -> values.firstOrNull()?.let(::ControlId) },
    )
