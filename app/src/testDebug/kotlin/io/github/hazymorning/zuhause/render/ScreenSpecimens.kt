package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.allrooms.AllRoomsScreen
import io.github.hazymorning.zuhause.allrooms.allRoomsUiState
import io.github.hazymorning.zuhause.generatedAtStart
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.restored
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.setupWords
import io.github.hazymorning.zuhause.withSetupInput
import java.time.Instant

// Home, All rooms and a room on the live home, through the same derivations the app runs. "offline" shows the notice
// as after a lost connection; a room is the first one in the row, or the one with the most cards.
val screenSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "home",
            states =
            mapOf(
                "connected" to { home: Home? -> Home(appState(checkNotNull(home))) },
                "offline" to { home: Home? -> Home(appState(checkNotNull(home)).offline()) },
            ),
        ),
        Specimen(
            name = "allRooms",
            states = mapOf("connected" to { home: Home? -> AllRooms(appState(checkNotNull(home))) }),
        ),
        Specimen(
            name = "room",
            states =
            mapOf(
                "first" to { home: Home? -> Room(appState(checkNotNull(home)), isLargest = false) },
                "largest" to { home: Home? -> Room(appState(checkNotNull(home)), isLargest = true) },
            ),
        ),
    )

@Composable
private fun Home(state: AppState) {
    HomeScreen(state = homeUiState(state), onOpenRoom = {}, onOpenAllRooms = {}, onSend = { _, _, _ -> })
}

@Composable
private fun AllRooms(state: AppState) {
    AllRoomsScreen(state = allRoomsUiState(state), onBack = {}, onOpenRoom = {}, onSend = { _, _, _ -> })
}

@Composable
private fun Room(state: AppState, isLargest: Boolean) {
    val rooms = checkNotNull(state.layout).shownRooms()
    val room = if (isLargest) rooms.maxBy { it.shownCards().size } else rooms.first()
    RoomScreen(state = checkNotNull(roomUiState(state, room.id)), onBack = {}, onSend = { _, _, _ -> })
}

@Composable
internal fun appState(home: Home): AppState {
    val context = LocalContext.current
    return remember(home) {
        val restored =
            AppState(isRestored = true, connection = Connection.Connected)
                .restored(home = home, isSignedIn = true, changes = null, use = null, lastKnownAt = null)
        val ready =
            restored
                .withSetupInput(old = AppState(), words = context.setupWords())
                .generatedAtStart(Instant.now())
        ready.copy(layout = ready.generated?.with(ready.changes.changes))
    }
}

private fun AppState.offline(): AppState =
    copy(connection = Connection.Offline, isNoticeShown = true, lastKnownAt = Instant.now().toEpochMilli())
