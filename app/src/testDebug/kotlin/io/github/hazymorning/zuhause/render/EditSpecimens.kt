package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.LightsEdit
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.edit.RemoteEdit
import io.github.hazymorning.zuhause.edit.RoomEdit
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.lights.LightsScreen
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.media.MusicScreen
import io.github.hazymorning.zuhause.media.RemoteScreen
import io.github.hazymorning.zuhause.media.musicUiState
import io.github.hazymorning.zuhause.media.remoteUiState
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState

// Home, the room with the most cards and each tab in edit mode, on the live home: each stays the screen it is, its
// cards wear grips, and the edit bar stands in the dock; "held" is Home with something held, the bar offering to take
// it; "sections" Home's end with two sections of the user's own, one empty, and "roomSection" the room's end with an
// empty one, each showing where cards can be dropped into it; "buttons" Home with its favourites as buttons.
val editSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "edit",
            states =
            mapOf(
                "home" to { home: Home? -> EditHome(appState(checkNotNull(home)), Editing.AtRest) },
                "held" to { home: Home? -> EditHome(appState(checkNotNull(home)), Editing.Held) },
                "room" to { home: Home? -> EditRoom(appState(checkNotNull(home))) },
                "sections" to { home: Home? -> EditHome(appState(checkNotNull(home)).ownSections(), Editing.AtRest) },
                "buttons" to { home: Home? ->
                    EditHome(appState(checkNotNull(home)).iconForms(SectionForm.Buttons), Editing.AtRest)
                },
                "roomSection" to { home: Home? -> EditRoom(appState(checkNotNull(home)).newSection()) },
                "lights" to { home: Home? -> EditLights(appState(checkNotNull(home))) },
                "music" to { home: Home? -> EditMusic(appState(checkNotNull(home))) },
                "remote" to { home: Home? -> EditRemote(appState(checkNotNull(home))) },
            ),
            scrolls = mapOf("sections" to END, "roomSection" to END),
        ),
    )

// Actions that move and take off, so that the grids show their grips.
private fun <K : Any> moving() = GridActions<K>(onMove = { _, _, _ -> }, onRemove = {})

@Composable
private fun EditHome(state: AppState, editing: Editing) {
    Shell(state, Tab.Home, editing = editing) { padding ->
        HomeScreen(
            state = homeUiState(state),
            onOpenRoom = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = HomeEdit(isEditing = true, favourites = moving(), rooms = moving(), own = { moving() }),
        )
    }
}

// A room shows under Home's tab, as the app shows it.
@Composable
private fun EditRoom(state: AppState) {
    val room = checkNotNull(state.layout).shownRooms().maxBy { it.shownCards().size }
    Shell(state, tab = Tab.Home, editing = Editing.AtRest) { padding ->
        RoomScreen(
            state = checkNotNull(roomUiState(state, room.id)),
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = RoomEdit(isEditing = true, cards = moving()),
        )
    }
}

// The room with the most cards with a section of the user's own at its end, made a moment ago and still empty.
@Composable
private fun AppState.newSection(): AppState =
    edited { layout ->
        val room = layout.shownRooms().maxBy { it.shownCards().size }
        listOf(LayoutChange.CreateGroup(group = GroupId(NEW), room = room.id, name = NEW))
    }

@Composable
private fun EditLights(state: AppState) {
    Shell(state, Tab.Lights, editing = Editing.AtRest) { padding ->
        LightsScreen(
            state = lightsUiState(state),
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = LightsEdit(isEditing = true, lights = moving()),
        )
    }
}

@Composable
private fun EditMusic(state: AppState) {
    val players = players(state)
    Shell(state, Tab.Music, editing = Editing.AtRest) { padding ->
        MusicScreen(
            state = musicUiState(players, checkNotNull(state.layout).music),
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = MusicEdit(isEditing = true, speakers = moving()),
        )
    }
}

@Composable
private fun EditRemote(state: AppState) {
    Shell(state, Tab.Remote, editing = Editing.AtRest) { padding ->
        RemoteScreen(
            state = remoteUiState(players(state), picked = null, removed = checkNotNull(state.layout).remote.hidden),
            onPick = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = RemoteEdit(isEditing = true, tvs = moving(), sources = { moving() }),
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
