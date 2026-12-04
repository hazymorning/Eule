package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.LightsEdit
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.edit.RemoteEdit
import io.github.hazymorning.zuhause.edit.RoomEdit
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.setFavourite
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.lights.LightsScreen
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.media.MusicScreen
import io.github.hazymorning.zuhause.media.RemoteScreen
import io.github.hazymorning.zuhause.media.musicUiState
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.media.remoteUiState
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.tabs

// Home, the room with the most cards and each tab in edit mode, on the live home, with a step to undo: one thing of
// each hidden, which edit mode lists last.
val editSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "edit",
            states =
            mapOf(
                "home" to { home: Home? -> EditHome(appState(checkNotNull(home))) },
                "room" to { home: Home? -> EditRoom(appState(checkNotNull(home))) },
                "lights" to { home: Home? -> EditLights(appState(checkNotNull(home))) },
                "music" to { home: Home? -> EditMusic(appState(checkNotNull(home))) },
                "remote" to { home: Home? -> EditRemote(appState(checkNotNull(home))) },
            ),
        ),
    )

private val editing = EditBar(isEditing = true, canUndo = true)

// Actions that move, so that the grids show their grips.
private fun <K : Any> moving() = GridActions<K>(onMove = { _, _, _ -> })

// The first favourite taken out as the app takes one out, so that no other takes its place, and the last room hidden.
@Composable
private fun EditHome(live: AppState) {
    val state =
        live.edited { layout ->
            val taken =
                layout.favourites.firstOrNull()?.let { favourite ->
                    checkNotNull(live.generated).setFavourite(live.changes.changes, favourite.key, isFavourite = false)
                }
            val room = layout.shownRooms().lastOrNull()?.let { LayoutChange.Hide(LayoutKey.Room(it.id)) }
            taken.orEmpty() + listOfNotNull(room)
        }
    Shell(state, Tab.Home) { padding ->
        HomeScreen(
            state = homeUiState(state),
            onOpenRoom = {},
            onOpenSettings = {},
            onOpenStatus = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit =
            HomeEdit(
                bar = editing,
                favourites = moving(),
                rooms = moving(),
                tabs = state.tabs,
                tabActions = moving(),
            ),
        )
    }
}

@Composable
private fun EditRoom(live: AppState) {
    val room = checkNotNull(live.layout).shownRooms().maxBy { it.shownCards().size }
    val state = live.edited { listOf(LayoutChange.Hide(LayoutKey.Card(room.shownCards().last().key))) }
    Shell(state, tab = null) { padding ->
        RoomScreen(
            state = checkNotNull(roomUiState(state, room.id)),
            onBack = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = RoomEdit(bar = editing, cards = moving()),
        )
    }
}

@Composable
private fun EditLights(live: AppState) {
    val state =
        live.edited { layout ->
            val light = layout.shownRooms().flatMap { it.shownCards() }.firstOrNull { it.cardType == CardType.Light }
            listOfNotNull(light?.let { LayoutChange.HideIn(LayoutKey.Card(it.key), Container.Lights) })
        }
    Shell(state, Tab.Lights) { padding ->
        LightsScreen(
            state = lightsUiState(state),
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = LightsEdit(bar = editing, rooms = moving(), lights = moving()),
        )
    }
}

@Composable
private fun EditMusic(live: AppState) {
    val speaker = players(live).lastOrNull { !it.isTv }
    val state =
        live.edited {
            listOfNotNull(speaker?.let { player -> LayoutChange.HideIn(LayoutKey.Player(player.id), Container.Music) })
        }
    val players = players(state)
    Shell(state, Tab.Music) { padding ->
        MusicScreen(
            state = musicUiState(players, checkNotNull(state.layout).music),
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = MusicEdit(bar = editing, speakers = moving()),
        )
    }
}

@Composable
private fun EditRemote(live: AppState) {
    val tv = players(live).firstOrNull { it.isTv }
    val source = tv?.media?.run { sources.lastOrNull() }
    val state =
        live.edited {
            listOfNotNull(source?.let { name -> LayoutChange.HideIn(LayoutKey.Source(tv.id, name), Container.Remote) })
        }
    Shell(state, Tab.Remote) { padding ->
        RemoteScreen(
            state = remoteUiState(players(state), picked = null, removed = checkNotNull(state.layout).remote.hidden),
            onPick = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = RemoteEdit(bar = editing),
        )
    }
}

// The state after the edit [step] on its layout, recorded as the app records one.
@Composable
internal fun AppState.edited(step: (HomeLayout) -> List<LayoutChange>): AppState =
    remember(this) {
        val generated = checkNotNull(generated)
        val record = changes.with(step(checkNotNull(layout)), generated)
        copy(changes = record, layout = generated.with(record.changes))
    }
