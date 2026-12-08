package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.edit.rememberMusicEdit
import io.github.hazymorning.zuhause.edit.rememberRemoteEdit
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.ViewLayout
import io.github.hazymorning.zuhause.sheet.LocalSheets

/** The leaders as they started playing, the latest first; kept across rotation and process death. */
@Composable
fun rememberStartOrder(players: List<PlayerUiState>): List<ControlId> {
    var saved by rememberSaveable(stateSaver = idsSaver) { mutableStateOf(emptyList()) }
    val order = startOrder(previous = saved, players = players)
    SideEffect { saved = order }
    return order
}

/** The leaders that play or are paused, the one that started last first, as [previous] last saw them. */
fun startOrder(previous: List<ControlId>, players: List<PlayerUiState>): List<ControlId> {
    val active = players.filter { it.isActive && it.leader == it.id }.map { it.id }
    return active.filter { it !in previous } + previous.filter { it in active }
}

/**
 * The players a page was last opened on, kept across rotation and process death: the [speaker] whose music Music shows
 * on top, null while it shows its music in its own order, and the [tv] the remote shows, null while it shows the first
 * that is on.
 */
@Stable
class ChosenPlayers(val speaker: MutableState<ControlId?>, val tv: MutableState<ControlId?>)

/** The app's [ChosenPlayers], none chosen at first. */
@Composable
fun rememberChosenPlayers(): ChosenPlayers {
    val speaker = rememberSaveable(stateSaver = idSaver) { mutableStateOf<ControlId?>(null) }
    val tv = rememberSaveable(stateSaver = idSaver) { mutableStateOf<ControlId?>(null) }
    return remember(speaker, tv) { ChosenPlayers(speaker = speaker, tv = tv) }
}

/**
 * Music with the music of [chosen] on top, else in its own order; its keys and rows open their sheets. A pull down
 * closes it ([onClose]).
 */
@Composable
fun MusicEntry(
    app: App,
    players: List<PlayerUiState>,
    chosen: ControlId?,
    contentPadding: PaddingValues,
    onClose: (() -> Unit)? = null,
) {
    val view by app.state.collectUiState { it.layout?.music ?: ViewLayout() }
    MusicScreen(
        state = musicUiState(players, view, chosen),
        onSend = app::send,
        contentPadding = contentPadding,
        edit = rememberMusicEdit(app, LocalSheets.current),
        onClose = onClose,
    )
}

/**
 * The remote, on the TV [picked] last, by its picker or its card, else on the first that is on. A pull down closes it
 * ([onClose]).
 */
@Composable
fun RemoteEntry(
    app: App,
    players: List<PlayerUiState>,
    picked: MutableState<ControlId?>,
    contentPadding: PaddingValues,
    onClose: (() -> Unit)? = null,
) {
    val removed by app.state.collectUiState { it.layout?.run { remote.hidden }.orEmpty() }
    val state = remoteUiState(players, picked.value, removed)
    VolumeKeysTo(state.tv?.let { tv -> volumeKeysOf(tv, app::send) })
    RemoteScreen(
        state = state,
        onPick = { picked.value = it },
        onSend = app::send,
        contentPadding = contentPadding,
        edit = rememberRemoteEdit(app, LocalSheets.current),
        onClose = onClose,
    )
}

/**
 * A player's sheet, live, with, for a speaker, the music it could play along with; it closes itself when the player is
 * gone.
 */
@Composable
fun PlayerSheetEntry(app: App, players: List<PlayerUiState>, control: ControlId, onClose: () -> Unit) {
    val player = players.find { it.id == control }
    if (player == null) {
        LaunchedEffect(control) { onClose() }
    } else {
        PlayerSheet(
            player = player,
            onSend = app::send,
            onClose = onClose,
            streams = playAlongOf(players, control),
        )
    }
}

/**
 * The sheet of the music [leader] leads, live: its speakers as Music lists them, with the other music in the house and
 * the speakers that play nothing and could not join. Other music shows in the player once chosen, and the sheet
 * leaves; it closes itself once [leader] leads none.
 */
@Composable
fun SpeakersSheetEntry(app: App, players: List<PlayerUiState>, leader: ControlId, onClose: () -> Unit) {
    val view by app.state.collectUiState { it.layout?.music ?: ViewLayout() }
    val group = speakersOf(players, leader, view)
    if (group == null) {
        LaunchedEffect(leader) { onClose() }
        return
    }
    val music = musicUiState(players, view, chosen = leader)
    val opener = LocalPlayerOpener.current
    val sheets = LocalSheets.current
    val listed = (group.members + group.candidates).map { it.id }.toSet()
    SpeakersSheet(
        group = group,
        onSend = app::send,
        onClose = onClose,
        others = music.streams.filter { it.leader.id != leader },
        idle = music.idle.filter { it.id !in listed },
        onShow = { other ->
            onClose()
            opener.openMusic(other)
        },
        onOpen = sheets::open,
    )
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
