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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.room.LocalRoomTransitions
import io.github.hazymorning.zuhause.room.RoomOverlayStrategy
import io.github.hazymorning.zuhause.room.RoomTransitions
import io.github.hazymorning.zuhause.room.roomMetadata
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
    FollowSignIn(app, backStack)
    CompositionLocalProvider(LocalRoomTransitions provides transitions) {
        Box(Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                sceneStrategies = listOf(RoomOverlayStrategy(transitions), SinglePaneSceneStrategy()),
                entryProvider =
                entryProvider {
                    entry<HomeKey> { HomeScreen(homeName = null) }
                    entry<AllRoomsKey> {}
                    entry<RoomKey>(metadata = { roomMetadata(it.roomId) }) {}
                    // Built by the Settings screen; until then it shows nothing.
                    entry<SettingsKey> {}
                    entry<ConnectKey> { key -> ConnectEntry(app, key.server) }
                    entry<RoomProposalKey> { RoomProposalEntry(app, onDone = { backStack.setAll(HomeKey) }) }
                },
            )
        }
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
