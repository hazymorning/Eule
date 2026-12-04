package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.room.LocalRoomPictures
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.ConnectionNote
import io.github.hazymorning.zuhause.connectionNotice
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.navigation.BottomNavigation
import io.github.hazymorning.zuhause.design.navigation.defaultTabs
import io.github.hazymorning.zuhause.design.navigation.Dock
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.generatedAtStart
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.HomeSearch
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.media.LocalPlayerOpener
import io.github.hazymorning.zuhause.media.PlayerOpener
import io.github.hazymorning.zuhause.lights.LightsScreen
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.media.PlayerBar
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.media.startOrder
import io.github.hazymorning.zuhause.restored
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.search.SearchUiState
import io.github.hazymorning.zuhause.setupWords
import io.github.hazymorning.zuhause.withSetupInput
import java.time.Instant

// Home, a room and Lights on the live home, through the same derivations the app runs, under what floats
// at the bottom in the app. "offline" shows the note as after a lost connection, "update" a ready update, "grid" the
// rooms as tiles, "favourites" more favourites than show, and unfolded; a room is the first one in the carousel, or
// the one with the most cards.
val screenSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "home",
            states =
            mapOf(
                CONNECTED to { home: Home? -> Home(appState(checkNotNull(home))) },
                "offline" to { home: Home? -> Home(appState(checkNotNull(home)).offline()) },
                "update" to { home: Home? -> Home(appState(checkNotNull(home)), updateVersion = UPDATE) },
                "grid" to { home: Home? -> Home(appState(checkNotNull(home)).roomGrid()) },
                "scrolled" to { home: Home? -> Home(appState(checkNotNull(home))) },
                "scrolledFar" to { home: Home? -> Home(appState(checkNotNull(home))) },
                "favourites" to { home: Home? -> Home(appState(checkNotNull(home)).moreFavourites()) },
                "favouritesUnfolded" to { home: Home? -> Home(appState(checkNotNull(home)).moreFavourites()) },
            ),
            scrolls = mapOf("scrolled" to SOME_WAY, "scrolledFar" to FAR, "favouritesUnfolded" to FAR),
            taps = mapOf("favouritesUnfolded" to TestTags.HOME_MORE_FAVOURITES),
        ),
        Specimen(
            name = "room",
            states =
            mapOf(
                "first" to { home: Home? -> Room(appState(checkNotNull(home)), isLargest = false) },
                "largest" to { home: Home? -> Room(appState(checkNotNull(home)), isLargest = true) },
            ),
        ),
        Specimen(
            name = "lights",
            states = mapOf(CONNECTED to { home: Home? -> Lights(appState(checkNotNull(home))) }),
        ),
    )

@Composable
private fun Home(state: AppState, updateVersion: String? = null) {
    Shell(state, Tab.Home) { padding ->
        HomeScreen(
            state = homeUiState(state),
            onOpenRoom = {},
            onOpenSettings = {},
            onOpenStatus = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            updateVersion = updateVersion,
            search = closedSearch(),
        )
    }
}

// Search as Home has it before it opens: the button in the head.
@Composable
private fun closedSearch(): HomeSearch =
    HomeSearch(
        query = remember { TextFieldState() },
        isOpen = false,
        results = SearchUiState(),
        onOpen = {},
        onClose = {},
    )

// Three cards more among the favourites than Home shows until they are unfolded.
private fun AppState.moreFavourites(): AppState {
    val layout = checkNotNull(layout)
    val more = layout.statusCards.filter { it !in layout.favourites && it.cardType != CardType.Camera }.take(MORE)
    return copy(layout = layout.copy(favourites = layout.favourites + more))
}

// The rooms as tiles, as after "Overview".
private fun AppState.roomGrid(): AppState = copy(changes = changes.copy(isRoomGrid = true))

@Composable
private fun Room(state: AppState, isLargest: Boolean) {
    val rooms = checkNotNull(state.layout).shownRooms()
    val room = if (isLargest) rooms.maxBy { it.shownCards().size } else rooms.first()
    Shell(state, tab = null) { padding ->
        RoomScreen(
            state = checkNotNull(roomUiState(state, room.id)),
            onBack = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
        )
    }
}

@Composable
private fun Lights(state: AppState) {
    Shell(state, Tab.Lights) { padding ->
        LightsScreen(state = lightsUiState(state), onSend = { _, _, _ -> }, contentPadding = padding)
    }
}


// The screen under what floats at the bottom in the app: the connection note, the player, and the navigation on a tab.
@Composable
internal fun Shell(state: AppState, tab: Tab?, screen: @Composable (PaddingValues) -> Unit) {
    val players = players(state)
    ZuhauseTheme {
        CompositionLocalProvider(
            LocalRoomPictures provides renderRoomPictures(state),
            LocalPlayerOpener provides PlayerOpener(players = { players }, toMusic = {}, toSheet = {}),
        ) {
            BarOverlay(
                bar = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        state.connectionNotice()?.let { ConnectionNote(it, Modifier.padding(bottom = Spacing.s)) }
                        Dock {
                            // The docked player where the app docks it: on Lights and the remote, and in a room.
                            if (tab != Tab.Home && tab != Tab.Music) {
                                PlayerBar(
                                    players = players,
                                    startOrder = startOrder(previous = emptyList(), players = players),
                                    onSend = { _, _, _ -> },
                                    onOpen = {},
                                )
                            }
                            if (tab != null) BottomNavigation(tabs = defaultTabs, selected = tab, onSelect = {})
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
                isTop = false,
                content = screen,
            )
        }
    }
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

private const val UPDATE = "0.2.0"

// How far the scrolled states scroll Home, in dp: its head halfway out of sight, and well past it.
private const val SOME_WAY = 64f
private const val FAR = 420f
private const val CONNECTED = "connected"
private const val MORE = 3
