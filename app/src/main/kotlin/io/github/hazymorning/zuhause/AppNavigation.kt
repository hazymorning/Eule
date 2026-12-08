package io.github.hazymorning.zuhause

import androidx.activity.compose.BackHandler
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.edit.EditBar
import io.github.hazymorning.zuhause.design.edit.HeldOverlay
import io.github.hazymorning.zuhause.design.edit.LocalHeld
import io.github.hazymorning.zuhause.design.edit.LocalRemoveTarget
import io.github.hazymorning.zuhause.design.edit.RemoveTarget
import io.github.hazymorning.zuhause.design.edit.rememberHeld
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.navigation.BottomNavigation
import io.github.hazymorning.zuhause.design.navigation.Dock
import io.github.hazymorning.zuhause.design.navigation.DockPart
import io.github.hazymorning.zuhause.design.navigation.NavigationEdit
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.TabStates
import io.github.hazymorning.zuhause.design.navigation.moved
import io.github.hazymorning.zuhause.design.navigation.rememberTabStates
import io.github.hazymorning.zuhause.design.navigation.removed
import io.github.hazymorning.zuhause.design.navigation.settingsTab
import io.github.hazymorning.zuhause.design.theme.LocalBackdrop
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.design.theme.backdropSource
import io.github.hazymorning.zuhause.design.theme.behindSheets
import io.github.hazymorning.zuhause.design.theme.rememberBackdrop
import io.github.hazymorning.zuhause.edit.LocalEditMode
import io.github.hazymorning.zuhause.edit.Undone
import io.github.hazymorning.zuhause.edit.UndoneNote
import io.github.hazymorning.zuhause.edit.keepEdits
import io.github.hazymorning.zuhause.edit.rememberHomeEdit
import io.github.hazymorning.zuhause.edit.undo
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.FavouritesScreen
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.pageCards
import io.github.hazymorning.zuhause.home.updateNotice
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.canUndo
import io.github.hazymorning.zuhause.lights.LightsEntry
import io.github.hazymorning.zuhause.media.ChosenPlayers
import io.github.hazymorning.zuhause.media.LocalCovers
import io.github.hazymorning.zuhause.media.LocalPlayerOpener
import io.github.hazymorning.zuhause.media.MusicEntry
import io.github.hazymorning.zuhause.media.PlayerBar
import io.github.hazymorning.zuhause.media.PlayerOpener
import io.github.hazymorning.zuhause.media.RemoteEntry
import io.github.hazymorning.zuhause.media.rememberChosenPlayers
import io.github.hazymorning.zuhause.media.rememberStartOrder
import io.github.hazymorning.zuhause.room.LocalOwnPictures
import io.github.hazymorning.zuhause.room.LocalRoomPictures
import io.github.hazymorning.zuhause.search.SearchScreen
import io.github.hazymorning.zuhause.search.searchUiState
import io.github.hazymorning.zuhause.settings.LicenceScreen
import io.github.hazymorning.zuhause.settings.LicencesScreen
import io.github.hazymorning.zuhause.settings.PrivacyScreen
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetHost
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets
import io.github.hazymorning.zuhause.sheet.rememberSheets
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
                    subclass(SettingsKey::class, SettingsKey.serializer())
                    subclass(LicencesKey::class, LicencesKey.serializer())
                    subclass(LicenceKey::class, LicenceKey.serializer())
                    subclass(AppearanceKey::class, AppearanceKey.serializer())
                    subclass(ServerKey::class, ServerKey.serializer())
                    subclass(PrivacyKey::class, PrivacyKey.serializer())
                    subclass(RoomProposalKey::class, RoomProposalKey.serializer())
                    subclass(RoomKey::class, RoomKey.serializer())
                    subclass(ConnectKey::class, ConnectKey.serializer())
                    subclass(FavouritesKey::class, FavouritesKey.serializer())
                    subclass(SearchKey::class, SearchKey.serializer())
                    featureKeys()
                }
            }
    }

/**
 * The screens on one back stack, composed once the stored files are read: Connect without a sign-in, else the room
 * proposal while it is due, else Home with the last known state. The other tabs, Settings last among them, lie on Home
 * one at a time; a room comes over Home, Music over whatever shows when a speaker opens it, each fading through what
 * was there ([Motion.fadeThrough]), and a page a step down, such as the licences, slides in over its tab.
 */
@Composable
fun AppNavigation(app: App) {
    KnownInsets()
    val isRestored by app.state.collectUiState { it.isRestored }
    if (isRestored) Screens(app)
}

// Compose learns the window's insets only once a composition asks for them, and then a frame late. Asked for here from
// the first composition on, while the stored files are still read, they are known by the time the screens are first
// laid out: else Home's header would lack the status bar's height in its first frame, and its sections would slide
// down by that height in the next.
@Composable
private fun KnownInsets() {
    WindowInsets.systemBars
}

@Composable
private fun Screens(app: App) {
    val backStack = rememberNavBackStack(navKeyConfiguration, remember { startKey(app.state.value) })
    val sheets = rememberSheets()
    val players by app.state.collectUiState(::players)
    val startOrder = rememberStartOrder(players)
    val accent by app.state.collectUiState { it.accent }
    val corners by app.state.collectUiState { it.corners }
    val editMode = app.editMode
    val removeTarget = remember { RemoveTarget() }
    val held = rememberHeld()
    val tabs = rememberTabStates()
    val chosen = rememberChosenPlayers()
    val opener = rememberPlayerOpener(app, backStack, sheets, tabs, chosen, rememberUpdatedState(players))
    val backdrop = rememberBackdrop()
    // What lay on Home when Settings was chosen, which edit mode, started there, comes back to.
    val beforeSettings = remember { mutableStateOf<NavKey?>(null) }
    val show = { tab: ShownTab ->
        val top = backStack.lastOrNull()
        val shown = top.shownTab
        if (tab.tab == shown && tab.tab != Tab.Room) tabs.toTop(tab.tab)
        // Music chosen here shows what plays, not the speaker it was last opened on, and the remote the TV that is on.
        if (tab.tab == Tab.Music && shown != Tab.Music) chosen.speaker.value = null
        if (tab.tab == Tab.Remote && shown != Tab.Remote) chosen.tv.value = null
        if (tab.tab == Tab.Settings && top != SettingsKey) {
            beforeSettings.value = top.takeIf { it != HomeKey && it.shownTab != null }
        }
        backStack.select(tab)
    }
    // Settings and search arrange nothing, so edit mode ends before either shows: at once where nothing changed in it,
    // else once the user has said whether to keep what changed, and the tab shows after.
    val select = { tab: ShownTab ->
        when {
            !editMode.isOn || !tab.tab.arrangesNothing -> show(tab)
            editMode.hasChanged(app.state.value.changes) -> sheets.open(SheetKey.LeaveEdit(tab.key))
            else -> {
                editMode.leave()
                show(tab)
            }
        }
    }
    LaunchedEffect(editMode.next) {
        val next = editMode.next ?: return@LaunchedEffect
        editMode.next = null
        val tab = app.state.value.tabs.find { it.key == next } ?: Tab.entries.find { it.name == next }?.let(::ShownTab)
        tab?.let(show)
    }
    // However else Settings or search came to show, edit mode ends there, keeping what changed.
    val showsNoArrangement = backStack.lastOrNull()?.tab?.arrangesNothing == true
    LaunchedEffect(showsNoArrangement) { if (showsNoArrangement && editMode.isOn) app.keepEdits(editMode) }
    val startEdit = {
        editMode.enter(app.state.value.changes)
        backStack.remove(SettingsKey)
        val before = beforeSettings.value
        if (before != null) backStack += before
    }
    FollowSignIn(app, backStack)
    LeaveEffect(isSafe = backStack.lastOrNull().isLeaveSafe(), onLeave = app.update::leave)
    ZuhauseTheme(accent = accent, corners = corners) {
        CompositionLocalProvider(
            LocalRoomPictures provides app.roomPictures,
            LocalOwnPictures provides app.ownPictures,
            LocalSheets provides sheets,
            LocalCovers provides app.covers,
            LocalEditMode provides editMode,
            LocalRemoveTarget provides removeTarget,
            LocalHeld provides held,
            LocalPlayerOpener provides opener,
            LocalBackdrop provides backdrop,
        ) {
            // The emulator scenarios find controls by their test tags (TestTags).
            Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
                BarOverlay(
                    // Behind an open sheet the screens and their bars blur, and only the sheet is reached by
                    // TalkBack.
                    modifier =
                    Modifier
                        .behindSheets(backdrop)
                        .then(if (sheets.shown != null) Modifier.clearAndSetSemantics {} else Modifier),
                    bar = {
                        val top = backStack.lastOrNull()
                        Bottom(app = app, top = top, onSelect = select) {
                            // Edit mode's bar stands where the player is docked, so the player rests meanwhile.
                            PlayerBar(
                                players = players,
                                startOrder = startOrder,
                                onSend = app::send,
                                onOpen = opener::open,
                                isShown = { playing ->
                                    !editMode.isOn && app.state.value.showsDockedPlayer(top, playing)
                                },
                            )
                        }
                    },
                    isTop = false,
                ) { padding ->
                    // NavDisplay keeps each entry's content from when its key joined the back stack, so the entries
                    // read the padding and the players when they show: values taken then would stay as they were,
                    // such as a padding without the navigation that slides back in after a page a step down.
                    val shownPadding = rememberUpdatedState(padding)
                    val shownPlayers = rememberUpdatedState(players)
                    // The screens are kept as they draw, for the docked player to show them blurred through its
                    // face.
                    NavDisplay(
                        modifier = Modifier.backdropSource(backdrop),
                        backStack = backStack,
                        onBack = { backStack.removeLastOrNull() },
                        transitionSpec = { Motion.fadeThrough },
                        popTransitionSpec = { Motion.fadeThrough },
                        predictivePopTransitionSpec = { Motion.fadeAway },
                        entryProvider =
                        entries(
                            app = app,
                            backStack = backStack,
                            tabs = tabs,
                            padding = shownPadding,
                            players = shownPlayers,
                            chosen = chosen,
                            onSelect = select,
                            onEdit = startEdit,
                        ),
                    )
                    // Back leads back a page as always; on a tab, where it would leave for Home or the app, it ends
                    // edit mode instead: at once where nothing changed in it, else once the user has said whether to
                    // keep what changed.
                    val isOnTab = backStack.lastOrNull()?.tab != null
                    BackHandler(enabled = editMode.isOn && isOnTab) {
                        if (editMode.hasChanged(app.state.value.changes)) {
                            sheets.open(SheetKey.LeaveEdit())
                        } else {
                            editMode.leave()
                        }
                    }
                }
                // What edit mode holds is drawn over the screens and the dock, on its way to the edit bar.
                HeldOverlay(held)
                SheetHost(
                    app = app,
                    sheets = sheets,
                    players = players,
                    pages = rememberSheetPages(app, backStack, sheets),
                )
            }
        }
    }
}

@Suppress("LongParameterList") // The shell's state that the entries read, one parameter each.
private fun entries(
    app: App,
    backStack: NavBackStack<NavKey>,
    tabs: TabStates,
    padding: State<PaddingValues>,
    players: State<List<PlayerUiState>>,
    chosen: ChosenPlayers,
    onSelect: (ShownTab) -> Unit,
    onEdit: () -> Unit,
): (NavKey) -> NavEntry<NavKey> {
    // Every page a step down closes on a pull down, as Back does and as a sheet closes: a room, all favourites, the pages
    // from Settings and the blocks' pages; not a tab the bottom navigation shows, which is a place rather than a page,
    // nor a page while edit mode arranges it.
    val back: () -> Unit = { backStack.removeLastOrNull() }
    return entryProvider {
        entry<HomeKey> { tabs.Content(Tab.Home) { HomeEntry(app, backStack, padding.value, onSelect) } }
        // Music and the remote, a player's pages, close on a pull down wherever they lie, as the player's sheet does.
        entry<MusicKey> {
            tabs.Content(Tab.Music) {
                MusicEntry(
                    app = app,
                    players = players.value,
                    chosen = chosen.speaker.value,
                    contentPadding = padding.value,
                    onClose = back,
                )
            }
        }
        entry<RemoteKey> {
            tabs.Content(Tab.Remote) {
                RemoteEntry(
                    app = app,
                    players = players.value,
                    picked = chosen.tv,
                    contentPadding = padding.value,
                    onClose = back,
                )
            }
        }
        entry<LightsKey> {
            tabs.Content(Tab.Lights) { LightsEntry(app = app, contentPadding = padding.value) }
        }
        entry<RoomKey> { key ->
            RoomEntry(app = app, backStack = backStack, key = key, padding = padding.value, onClose = back)
        }
        entry<SettingsKey> {
            tabs.Content(Tab.Settings) { SettingsEntry(app, backStack, padding.value, onEdit = onEdit) }
        }
        entry<AppearanceKey>(metadata = push) {
            AppearanceEntry(app, WindowInsets.navigationBars.asPaddingValues(), onClose = back)
        }
        entry<ServerKey>(metadata = push) {
            ServerEntry(app, WindowInsets.navigationBars.asPaddingValues(), onClose = back)
        }
        entry<PrivacyKey>(metadata = push) {
            PrivacyScreen(contentPadding = WindowInsets.navigationBars.asPaddingValues(), onClose = back)
        }
        entry<LicencesKey>(metadata = push) {
            val add = rememberAdd(backStack)
            LicencesScreen(
                onOpen = { notice -> add(LicenceKey(notice)) },
                contentPadding = WindowInsets.navigationBars.asPaddingValues(),
                onClose = back,
            )
        }
        entry<LicenceKey>(metadata = push) { key ->
            LicenceScreen(
                notice = key.notice,
                contentPadding = WindowInsets.navigationBars.asPaddingValues(),
                onClose = back,
            )
        }
        entry<FavouritesKey> {
            tabs.Content(Tab.Favourites) { FavouritesEntry(app = app, padding = padding.value, onClose = back) }
        }
        entry<SearchKey> { tabs.Content(Tab.Search) { SearchEntry(app, backStack, padding.value) } }
        featurePages(app = app, backStack = backStack, metadata = push, onClose = back)
        entry<ConnectKey> { key -> ConnectEntry(app, key.server) }
        entry<RoomProposalKey> { RoomProposalEntry(app, onDone = { backStack.setAll(HomeKey) }) }
    }
}

// Home, whose update notice leads to Settings as the bottom navigation does ([onSelect]).
@Composable
private fun HomeEntry(
    app: App,
    backStack: NavBackStack<NavKey>,
    padding: PaddingValues,
    onSelect: (ShownTab) -> Unit,
) {
    val state by app.state.collectUiState(::homeUiState)
    val updateVersion by app.update.state.collectUiState(::updateNotice)
    val add = rememberAdd(backStack)
    val sheets = LocalSheets.current
    val pages = rememberPages(app, backStack)
    val openRoom = { room: RoomId ->
        add(RoomKey(room))
        app.countUse(room)
    }
    HomeScreen(
        state = state,
        onOpenRoom = openRoom,
        onSend = app::send,
        contentPadding = padding,
        headEnd = { features.HomeHead(host = app, pages = pages) },
        onOpenWeather = { sheets.open(SheetKey.Weather) },
        updateVersion = updateVersion,
        onOpenUpdate = { onSelect(settingsTab) },
        onOpenFavourites = { add(FavouritesKey) },
        onRefresh = app::refresh,
        edit = rememberHomeEdit(app, sheets, onOpenRoom = openRoom),
    )
}

// All favourites: a tab of their own where the bottom navigation has one, else a page over Home, which a pull down
// closes ([onClose]) unless edit mode arranges it.
@Composable
private fun FavouritesEntry(app: App, padding: PaddingValues, onClose: () -> Unit) {
    val state by app.state.collectUiState(::homeUiState)
    val isTab by app.state.collectUiState { shown -> shown.tabs.any { it.tab == Tab.Favourites } }
    FavouritesScreen(
        state = state,
        onSend = app::send,
        contentPadding = padding,
        // The favourites hold no room to open.
        edit = rememberHomeEdit(app, LocalSheets.current, onOpenRoom = {}),
        onClose = onClose.takeUnless { isTab || LocalEditMode.current.isOn },
    )
}

// Search, where the bottom navigation has its tab: the results follow the home's state, so a card found switches in
// place, and a room found opens over the tab, which Back returns to.
@Composable
private fun SearchEntry(app: App, backStack: NavBackStack<NavKey>, padding: PaddingValues) {
    val query = rememberTextFieldState()
    val more = stringResource(R.string.room_more_name)
    val appState by app.state.collectAsStateWithLifecycle()
    val typed = query.text.toString()
    val results = remember(appState, typed, more) { searchUiState(state = appState, query = typed, moreName = more) }
    val add = rememberAdd(backStack)
    SearchScreen(
        query = query,
        results = results,
        onOpenRoom = { room ->
            add(RoomKey(room))
            app.countUse(room)
        },
        onSend = app::send,
        contentPadding = padding,
    )
}

/**
 * Whether the docked player shows over [top] while [playing] plays: on Lights, the remote, search and Settings, and on
 * Home, all favourites and in a room while the screen does not show that player itself, as a card of Home's, a
 * favourite or among the cards on the room's page; never on Music, which is all players, nor where the navigation is
 * gone.
 */
private fun AppState.showsDockedPlayer(top: NavKey?, playing: ControlId): Boolean {
    val shown = layout
    val onHome = shown?.run { favourites + sections.filter { it.isShown }.flatMap { it.cards } }
    return when (top) {
        HomeKey -> onHome?.none { playing in it.controls } ?: true
        FavouritesKey -> shown?.favourites?.none { playing in it.controls } ?: true
        is RoomKey -> shown?.rooms?.find { it.id == top.roomId }?.pageCards()?.none { playing in it.controls } ?: true
        LightsKey, RemoteKey, SearchKey, SettingsKey -> true
        else -> false
    }
}

// What stays at the bottom: the connection note over the screens that show the home, and the dock: the docked player
// ([content]) over the bottom navigation with its tabs' badges, on the tabs and in rooms, which open from Home. Both
// sink away while a page a step down covers its tab. In edit mode its bar stands where the player is docked: what adds
// to the page on top, Undo, which a note over the dock answers with what it took back, and Done; and the navigation is
// arranged where it lies: a tab dragged along it is moved, one set down on the bar is taken out, a tap leads to a
// tab's place as always, and its plus opens the places to choose from.
@Composable
private fun Bottom(
    app: App,
    top: NavKey?,
    onSelect: (ShownTab) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val notice by app.state.collectUiState { it.connectionNotice() }
    val tabs by app.state.collectUiState { it.tabs }
    val badges by app.state.collectUiState { it.tabBadges() }
    val canUndo by app.state.collectUiState { it.changes.canUndo }
    val sheets = LocalSheets.current
    val editMode = LocalEditMode.current
    val selected = top.shownTabKey(tabs)
    val showsHome = selected != null
    val undone = remember { mutableStateOf<Undone?>(null) }
    val edit =
        NavigationEdit(
            onMove = { key, before, after -> app.setTabs(tabs.moved(key, before, after)) },
            onRemove = { key -> app.setTabs(tabs.removed(key)) },
            onAdd = { sheets.open(SheetKey.Add(AddPlace.Menu)) },
        ).takeIf { editMode.isOn }
    Column(modifier.fillMaxWidth().testTag(TestTags.BARS), horizontalAlignment = Alignment.CenterHorizontally) {
        notice?.takeIf { showsHome && top != SettingsKey }?.let { shown ->
            ConnectionNote(
                shown,
                modifier = Modifier.padding(bottom = Spacing.related),
                onTap = { sheets.open(SheetKey.Connection) },
            )
        }
        UndoneNote(undone = undone.value.takeIf { editMode.isOn }, onGone = { undone.value = null })
        Dock {
            DockPart(isShown = editMode.isOn && showsHome) {
                EditBar(
                    canUndo = canUndo,
                    onUndo = { undone.value = app.undo()?.let { Undone(it, turn = (undone.value?.turn ?: 0) + 1) } },
                    onDone = { app.keepEdits(editMode) },
                    onAdd = top.addPlace()?.let { place -> { sheets.open(SheetKey.Add(place)) } },
                )
            }
            content()
            DockPart(isShown = showsHome) {
                BottomNavigation(tabs = tabs, selected = selected, onSelect = onSelect, badges = badges, edit = edit)
            }
        }
        if (!showsHome) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

// Whether this tab's place shows nothing that edit mode arranges, as Settings and search do not.
private val Tab.arrangesNothing: Boolean get() = this == Tab.Settings || this == Tab.Search

// The page that the list behind edit mode's Add fills while [this] is on top; null where nothing is to add.
private fun NavKey?.addPlace(): AddPlace? =
    when (this) {
        HomeKey -> AddPlace.Home
        FavouritesKey -> AddPlace.Favourites
        is RoomKey -> AddPlace.Room(roomId)
        LightsKey -> AddPlace.Lights
        MusicKey -> AddPlace.Music
        RemoteKey -> AddPlace.Remote
        else -> null
    }

// A page a step down, such as the licences or a bundle's page, slides in from the end edge over its tab and back out.
@Suppress("MemberExtensionConflict")
private val push: Map<String, Any> =
    NavDisplay.transitionSpec { Motion.pushIn togetherWith ExitTransition.KeepUntilTransitionsFinished } +
        NavDisplay.popTransitionSpec { Motion.pushAway } +
        NavDisplay.predictivePopTransitionSpec { Motion.pushAway }

/**
 * Opens players as [PlayerOpener] says: a TV in the remote, which shows it ([ChosenPlayers.tv]), a speaker that plays
 * in Music, which shows its music on top ([ChosenPlayers.speaker]), each going back to its top, over whatever shows, so
 * Back leads back there; any other player, and a TV that the remote leaves out, in its sheet.
 */
@Composable
private fun rememberPlayerOpener(
    app: App,
    backStack: NavBackStack<NavKey>,
    sheets: Sheets,
    tabs: TabStates,
    chosen: ChosenPlayers,
    players: State<List<PlayerUiState>>,
): PlayerOpener =
    remember(app, backStack, sheets, tabs, chosen, players) {
        PlayerOpener(
            players = { players.value },
            toMusic = { speaker ->
                chosen.speaker.value = speaker
                tabs.toTop(Tab.Music)
                backStack.openOver(MusicKey)
            },
            toRemote = { tv ->
                chosen.tv.value = tv
                tabs.toTop(Tab.Remote)
                backStack.openOver(RemoteKey)
            },
            toSheet = { player -> sheets.open(SheetKey.Player(player)) },
            isOnRemote = { tv -> LayoutKey.Player(tv) !in app.state.value.layout?.remote?.hidden.orEmpty() },
        )
    }

/** Adds a key only while the entry that asks is resumed, so a double tap during a transition cannot push twice. */
@Composable
internal fun rememberAdd(backStack: NavBackStack<NavKey>): (NavKey) -> Unit {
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
