package io.github.hazymorning.zuhause

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.hazymorning.zuhause.allrooms.AllRoomsScreen
import io.github.hazymorning.zuhause.allrooms.allRoomsUiState
import io.github.hazymorning.zuhause.backdrop.LocalBackdropImages
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.updateNotice
import io.github.hazymorning.zuhause.room.LocalRoomTransitions
import io.github.hazymorning.zuhause.room.RoomOverlayStrategy
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.RoomTransitions
import io.github.hazymorning.zuhause.room.roomMetadata
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetHost
import io.github.hazymorning.zuhause.sheet.rememberSheets
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

private val navKeyConfiguration =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    subclass(HomeKey::class, HomeKey.serializer())
                    subclass(AllRoomsKey::class, AllRoomsKey.serializer())
                    subclass(SettingsKey::class, SettingsKey.serializer())
                    subclass(RoomProposalKey::class, RoomProposalKey.serializer())
                    subclass(RoomKey::class, RoomKey.serializer())
                    subclass(ConnectKey::class, ConnectKey.serializer())
                }
            }
    }

/** A screen's state derived from [this], from its current value in the first composition. */
@Composable
fun <S, T> StateFlow<S>.collectUiState(derive: (S) -> T): State<T> =
    remember(this) { map(derive).distinctUntilChanged() }
        .collectAsStateWithLifecycle(initialValue = remember(this) { derive(value) })

/**
 * The six screens on one back stack (architecture decision 5.4), composed once the stored files are read: Connect
 * without a sign-in, else the room proposal while it is due, else Home with the last known state.
 */
@Composable
fun AppNavigation(app: App) {
    val isRestored by app.state.collectUiState { it.isRestored }
    if (isRestored) Screens(app)
}

@Composable
private fun Screens(app: App) {
    val backStack = rememberNavBackStack(navKeyConfiguration, remember { startKey(app.state.value) })
    val scope = rememberCoroutineScope()
    val transitions = remember { RoomTransitions(scope = scope, backStack = backStack, onOpened = app::countUse) }
    LaunchedEffect(transitions) {
        withFrameNanos {}
        transitions.isRestoring = false
    }
    val sheets = rememberSheets()
    FollowSignIn(app, backStack)
    LeaveEffect(isSafe = backStack.lastOrNull().isLeaveSafe(), onLeave = app.update::leave)
    CompositionLocalProvider(
        LocalRoomTransitions provides transitions,
        LocalBackdropImages provides app.backdropImages,
        LocalSheets provides sheets,
    ) {
        // The emulator scenarios find controls by their test tags (TestTags).
        Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                sceneStrategies = listOf(RoomOverlayStrategy(transitions), SinglePaneSceneStrategy()),
                entryProvider =
                entryProvider {
                    entry<HomeKey> { HomeEntry(app, backStack, transitions) }
                    entry<AllRoomsKey> { AllRoomsEntry(app, backStack, transitions) }
                    entry<RoomKey>(metadata = { roomMetadata(it.roomId) }) { RoomEntry(app, backStack, it) }
                    entry<SettingsKey> { SettingsEntry(app, backStack) }
                    entry<ConnectKey> { key -> ConnectEntry(app, key.server) }
                    entry<RoomProposalKey> { RoomProposalEntry(app, onDone = { backStack.setAll(HomeKey) }) }
                },
            )
            SheetHost(app, sheets)
        }
    }
}

@Composable
private fun HomeEntry(app: App, backStack: NavBackStack<NavKey>, transitions: RoomTransitions) {
    val state by app.state.collectUiState(::homeUiState)
    val updateVersion by app.update.state.collectUiState(::updateNotice)
    val add = rememberAdd(backStack)
    HomeScreen(
        state = state,
        onOpenRoom = transitions::open,
        onOpenAllRooms = { add(AllRoomsKey) },
        onSend = app::send,
        updateVersion = updateVersion,
        onOpenUpdate = { add(SettingsKey) },
        onOpenSettings = { add(SettingsKey) },
    )
}

@Composable
private fun AllRoomsEntry(app: App, backStack: NavBackStack<NavKey>, transitions: RoomTransitions) {
    val state by app.state.collectUiState(::allRoomsUiState)
    AllRoomsScreen(
        state = state,
        onBack = { backStack.removeLastOrNull() },
        onOpenRoom = transitions::open,
        onSend = app::send,
    )
}

// A room that is gone removes its own key and draws nothing (architecture decision 5.4, rule 3).
@Composable
private fun RoomEntry(app: App, backStack: NavBackStack<NavKey>, key: RoomKey) {
    val state by app.state.collectUiState { roomUiState(it, key.roomId) }
    val shown = state
    if (shown == null) {
        LaunchedEffect(key) { backStack.remove(key) }
    } else {
        RoomScreen(state = shown, onBack = { backStack.remove(key) }, onSend = app::send)
    }
}

// Adds a key only while the entry that asks is resumed, so a double tap during a transition cannot push twice.
@Composable
private fun rememberAdd(backStack: NavBackStack<NavKey>): (NavKey) -> Unit {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return remember(backStack, lifecycle) {
        { key -> if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) backStack += key }
    }
}

private fun startKey(state: AppState): NavKey =
    when {
        !state.isSignedIn -> ConnectKey(state.server)
        state.generated?.proposal != null -> RoomProposalKey
        else -> HomeKey
    }

// Navigation the state drives (architecture decision 5.4): without a sign-in to Connect; from Connect, once the first
// load is done, to the room proposal or Home.
@Composable
private fun FollowSignIn(app: App, backStack: NavBackStack<NavKey>) {
    val signIn by app.state.collectUiState { it.isSignedIn to (it.connection == Connection.Connected) }
    val (isSignedIn, isConnected) = signIn
    LaunchedEffect(key1 = isSignedIn, key2 = isConnected) {
        val top = backStack.lastOrNull()
        when {
            !isSignedIn && top !is ConnectKey -> backStack.setAll(ConnectKey(app.state.value.server))
            isSignedIn && isConnected && top is ConnectKey -> backStack.setAll(startKey(app.state.value))
        }
    }
}

private fun NavBackStack<NavKey>.setAll(key: NavKey) {
    add(key)
    subList(fromIndex = 0, toIndex = lastIndex).clear()
}
