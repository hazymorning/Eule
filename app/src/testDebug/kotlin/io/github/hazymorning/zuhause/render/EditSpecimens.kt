package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.RoomEdit
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState

// Home and the room with the most cards in edit mode, on the live home, with a step to undo.
val editSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "edit",
            states =
            mapOf(
                "home" to { home: Home? -> EditHome(appState(checkNotNull(home))) },
                "room" to { home: Home? -> EditRoom(appState(checkNotNull(home))) },
            ),
        ),
    )

private val editing = EditBar(isEditing = true, canUndo = true)

@Composable
private fun EditHome(state: AppState) {
    Shell(state, Tab.Home) { padding ->
        HomeScreen(
            state = homeUiState(state),
            onOpenRoom = {},
            onOpenSettings = {},
            onOpenWeather = {},
            onOpenStatus = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = HomeEdit(bar = editing),
        )
    }
}

@Composable
private fun EditRoom(state: AppState) {
    val room = checkNotNull(state.layout).shownRooms().maxBy { it.shownCards().size }
    Shell(state, tab = null) { padding ->
        RoomScreen(
            state = checkNotNull(roomUiState(state, room.id)),
            onBack = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            edit = RoomEdit(bar = editing),
        )
    }
}
