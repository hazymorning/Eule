package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.sheet.Pin
import io.github.hazymorning.zuhause.edit.rememberMusicEdit
import io.github.hazymorning.zuhause.edit.rememberRemoteEdit
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.ViewLayout
import io.github.hazymorning.zuhause.setPinned
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.allCards

/** The leaders as they started playing, the latest first; kept across rotation and process death. */
@Composable
fun rememberStartOrder(players: List<PlayerUiState>): List<ControlId> {
    var saved by rememberSaveable(stateSaver = idsSaver) { mutableStateOf(emptyList()) }
    val order = startOrder(previous = saved, players = players)
    SideEffect { saved = order }
    return order
}

/**
 * The speaker Music was last opened on, whose music it shows on top; null when Music shows its music in its own order.
 * Kept across rotation and process death.
 */
@Composable
fun rememberChosenSpeaker(): MutableState<ControlId?> = rememberSaveable(stateSaver = idSaver) { mutableStateOf(null) }

/** Music with the music of [chosen] on top, else in its own order; its keys and rows open their sheets. */
@Composable
fun MusicEntry(app: App, players: List<PlayerUiState>, chosen: ControlId?, contentPadding: PaddingValues) {
    val view by app.state.collectUiState { it.layout?.music ?: ViewLayout() }
    MusicScreen(
        state = musicUiState(players, view, chosen),
        onSend = app::send,
        contentPadding = contentPadding,
        edit = rememberMusicEdit(app, LocalSheets.current),
    )
}

@Composable
fun RemoteEntry(app: App, players: List<PlayerUiState>, contentPadding: PaddingValues) {
    var picked by rememberSaveable(stateSaver = idSaver) { mutableStateOf<ControlId?>(null) }
    val removed by app.state.collectUiState { it.layout?.run { remote.hidden }.orEmpty() }
    val state = remoteUiState(players, picked, removed)
    VolumeKeysTo(state.tv?.let { tv -> volumeKeysOf(tv, app::send) })
    RemoteScreen(
        state = state,
        onPick = { picked = it },
        onSend = app::send,
        contentPadding = contentPadding,
        edit = rememberRemoteEdit(app, LocalSheets.current),
    )
}

/**
 * A player's sheet, live, with the star of its card and, for a speaker, the music it could play along with; it closes
 * itself when the player is gone.
 */
@Composable
fun PlayerSheetEntry(app: App, players: List<PlayerUiState>, control: ControlId, onClose: () -> Unit) {
    val player = players.find { it.id == control }
    val card by app.state.collectUiState { state ->
        state.layout?.run { allCards().firstOrNull { it.mainControl == control } }
    }
    if (player == null) {
        LaunchedEffect(control) { onClose() }
    } else {
        PlayerSheet(
            player = player,
            onSend = app::send,
            onClose = onClose,
            pin = card?.let { shown -> Pin(isPinned = shown.isPinned, onChange = { app.setPinned(shown.key, it) }) },
            streams = playAlongOf(players, control),
        )
    }
}

/** The speakers of the music [leader] leads, live, as Music lists them; it closes itself once [leader] leads none. */
@Composable
fun SpeakersSheetEntry(app: App, players: List<PlayerUiState>, leader: ControlId, onClose: () -> Unit) {
    val view by app.state.collectUiState { it.layout?.music ?: ViewLayout() }
    val group = speakersOf(players, leader, view)
    if (group == null) {
        LaunchedEffect(leader) { onClose() }
    } else {
        SpeakersSheet(group = group, onSend = app::send, onClose = onClose)
    }
}

/** The sources of [control], live; it closes itself when the player is gone or has none. */
@Composable
fun SourcesSheetEntry(app: App, players: List<PlayerUiState>, control: ControlId, onClose: () -> Unit) {
    val player = players.find { it.id == control }?.takeIf { it.hasSources }
    if (player == null) {
        LaunchedEffect(control) { onClose() }
    } else {
        SourcesSheet(player = player, onSend = app::send, onClose = onClose)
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
