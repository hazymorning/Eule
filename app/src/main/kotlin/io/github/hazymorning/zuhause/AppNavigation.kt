package io.github.hazymorning.zuhause

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.hazymorning.zuhause.backdrop.LocalBackdropImages
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.navigation.BottomNavigation
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.favourites.FavouritesScreen
import io.github.hazymorning.zuhause.favourites.favouritesUiState
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.updateNotice
import io.github.hazymorning.zuhause.lights.LightsScreen
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.media.LocalPictures
import io.github.hazymorning.zuhause.media.MusicEntry
import io.github.hazymorning.zuhause.media.PlayerBar
import io.github.hazymorning.zuhause.media.PlayerUiState
import io.github.hazymorning.zuhause.media.RemoteEntry
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.media.rememberStartOrder
import io.github.hazymorning.zuhause.room.LocalRoomTransition
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetHost
import io.github.hazymorning.zuhause.sheet.SheetKey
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
                    subclass(MusicKey::class, MusicKey.serializer())
                    subclass(RemoteKey::class, RemoteKey.serializer())
                    subclass(LightsKey::class, LightsKey.serializer())
                    subclass(FavouritesKey::class, FavouritesKey.serializer())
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
 * The screens on one back stack, composed once the stored files are read: Connect without a sign-in, else the room
 * proposal while it is due, else Home with the last known state. The other four tabs lie on Home; a room grows over
 * Home from its card, Settings covers it whole.
 */
@Composable
fun AppNavigation(app: App) {
    val isRestored by app.state.collectUiState { it.isRestored }
    if (isRestored) Screens(app)
}

@Composable
private fun Screens(app: App) {
    val backStack = rememberNavBackStack(navKeyConfiguration, remember { startKey(app.state.value) })
    val sheets = rememberSheets()
    val players by app.state.collectUiState(::players)
    val startOrder = rememberStartOrder(players)
    val accent by app.state.collectUiState { it.accent }
    FollowSignIn(app, backStack)
    LeaveEffect(isSafe = backStack.lastOrNull().isLeaveSafe(), onLeave = app.update::leave)
    ZuhauseTheme(accent = accent) {
        CompositionLocalProvider(
            LocalBackdropImages provides app.backdropImages,
            LocalSheets provides sheets,
            LocalPictures provides app.picture,
        ) {
            // The emulator scenarios find controls by their test tags (TestTags).
            Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
                BarOverlay(
                    bar = {
                        Bottom(app = app, top = backStack.lastOrNull(), onSelect = backStack::select) {
                            PlayerBar(
                                players = players,
                                startOrder = startOrder,
                                onSend = app::send,
                                onOpen = { control -> sheets.open(SheetKey.Player(control)) },
                                modifier =
                                Modifier
                                    .padding(horizontal = Spacing.page)
                                    .padding(bottom = Spacing.floatingGap),
                            )
                        }
                    },
                    isTop = false,
                ) { padding ->
                    SharedTransitionLayout {
                        CompositionLocalProvider(LocalRoomTransition provides this) {
                            NavDisplay(
                                backStack = backStack,
                                onBack = { backStack.removeLastOrNull() },
                                sharedTransitionScope = this,
                                transitionSpec = { fade },
                                popTransitionSpec = { fade },
                                predictivePopTransitionSpec = { fade },
                                entryProvider =
                                entries(
                                    app = app,
                                    backStack = backStack,
                                    padding = padding,
                                    players = players,
                                    startOrder = startOrder,
                                ),
                            )
                        }
                    }
                }
                SheetHost(app, sheets, players)
            }
        }
    }
}

private fun entries(
    app: App,
    backStack: NavBackStack<NavKey>,
    padding: PaddingValues,
    players: List<PlayerUiState>,
    startOrder: List<ControlId>,
): (NavKey) -> NavEntry<NavKey> {
    val back: () -> Unit = { backStack.removeLastOrNull() }
    return entryProvider {
        entry<HomeKey> { ZuhauseTheme { HomeEntry(app, backStack, padding) } }
        entry<MusicKey> {
            ZuhauseTheme {
                val sheets = LocalSheets.current
                MusicEntry(
                    app = app,
                    players = players,
                    startOrder = startOrder,
                    onBack = back,
                    onOpenPlayer = { control -> sheets.open(SheetKey.Player(control)) },
                    contentPadding = padding,
                )
            }
        }
        entry<RemoteKey> {
            ZuhauseTheme { RemoteEntry(app = app, players = players, onBack = back, contentPadding = padding) }
        }
        entry<LightsKey> {
            ZuhauseTheme {
                val state by app.state.collectUiState(::lightsUiState)
                LightsScreen(state = state, onBack = back, onSend = app::send, contentPadding = padding)
            }
        }
        entry<FavouritesKey> {
            ZuhauseTheme {
                val state by app.state.collectUiState(::favouritesUiState)
                FavouritesScreen(state = state, onBack = back, onSend = app::send, contentPadding = padding)
            }
        }
        entry<RoomKey>(metadata = roomTransition) { key ->
            ZuhauseTheme { RoomEntry(app = app, backStack = backStack, key = key, padding = padding) }
        }
        entry<SettingsKey> { SettingsEntry(app, backStack) }
        entry<ConnectKey> { key -> ConnectEntry(app, key.server) }
        entry<RoomProposalKey> { RoomProposalEntry(app, onDone = { backStack.setAll(HomeKey) }) }
    }
}

@Composable
private fun HomeEntry(app: App, backStack: NavBackStack<NavKey>, padding: PaddingValues) {
    val state by app.state.collectUiState(::homeUiState)
    val updateVersion by app.update.state.collectUiState(::updateNotice)
    val add = rememberAdd(backStack)
    val sheets = LocalSheets.current
    HomeScreen(
        state = state,
        onOpenRoom = { room ->
            add(RoomKey(room))
            app.countUse(room)
        },
        onOpenSettings = { add(SettingsKey) },
        onOpenWeather = { sheets.open(SheetKey.Weather) },
        onOpenStatus = { sheets.open(SheetKey.Status) },
        onSend = app::send,
        contentPadding = padding,
        updateVersion = updateVersion,
        onOpenUpdate = { add(SettingsKey) },
    )
}

// A room that is gone removes its own key and draws nothing.
@Composable
private fun RoomEntry(app: App, backStack: NavBackStack<NavKey>, key: RoomKey, padding: PaddingValues) {
    val state by app.state.collectUiState { roomUiState(it, key.roomId) }
    val shown = state
    if (shown == null) {
        LaunchedEffect(key) { backStack.remove(key) }
    } else {
        RoomScreen(state = shown, onBack = { backStack.remove(key) }, onSend = app::send, contentPadding = padding)
    }
}

// What floats at the bottom: the connection note and the player ([content]) over the screens that show the home, and
// on the tabs the bottom navigation, which slides away while a room or Settings covers Home. Rooms and Settings open
// from Home only, so the navigation leaves and returns showing Home.
@Composable
private fun Bottom(
    app: App,
    top: NavKey?,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val notice by app.state.collectUiState { it.connectionNotice() }
    val sheets = LocalSheets.current
    val tab = top?.tab
    val showsHome = tab != null || top is RoomKey
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        notice?.takeIf { showsHome }?.let { shown ->
            ConnectionNote(
                shown,
                modifier = Modifier.padding(bottom = Spacing.floatingGap),
                onTap = { sheets.open(SheetKey.Connection) },
            )
        }
        if (showsHome) content()
        AnimatedVisibility(
            visible = tab != null,
            enter = slideInVertically(Motion.state()) { it } + fadeIn(Motion.fade()),
            exit = slideOutVertically(Motion.state()) { it } + fadeOut(Motion.fade()),
        ) {
            BottomNavigation(selected = tab ?: Tab.Home, onSelect = onSelect)
        }
        if (tab == null) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

// Tabs, Settings and the screens before Home fade into each other.
private val fade: ContentTransform = fadeIn(Motion.fade()) togetherWith fadeOut(Motion.fade())

// A room grows out of its card over Home, which stays still beneath it, and shrinks back into it.
// KeepUntilTransitionsFinished is the transition scope's extension; the companion's member of that name is internal.
@Suppress("MemberExtensionConflict")
private val roomTransition: Map<String, Any> =
    NavDisplay.transitionSpec { EnterTransition.None togetherWith ExitTransition.KeepUntilTransitionsFinished } +
        NavDisplay.popTransitionSpec { EnterTransition.None togetherWith ExitTransition.KeepUntilTransitionsFinished } +
        NavDisplay.predictivePopTransitionSpec {
            EnterTransition.None togetherWith ExitTransition.KeepUntilTransitionsFinished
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

// Navigation the state drives: without a sign-in to Connect; from Connect, once the first load is done, to the room
// proposal or Home.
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
