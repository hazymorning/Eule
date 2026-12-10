package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.ConnectionNote
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.connectionNotice
import io.github.hazymorning.zuhause.design.edit.EditBar
import io.github.hazymorning.zuhause.design.edit.HeldOverlay
import io.github.hazymorning.zuhause.design.edit.LocalHeld
import io.github.hazymorning.zuhause.design.edit.LocalRemoveTarget
import io.github.hazymorning.zuhause.design.edit.RemoveTarget
import io.github.hazymorning.zuhause.design.edit.rememberHeld
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.navigation.BottomNavigation
import io.github.hazymorning.zuhause.design.navigation.Dock
import io.github.hazymorning.zuhause.design.navigation.NavigationEdit
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.defaultTabs
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.LocalBackdrop
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.design.theme.backdropSource
import io.github.hazymorning.zuhause.design.theme.rememberBackdrop
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.generatedAtStart
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.Forecast
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import io.github.hazymorning.zuhause.home.FavouritesScreen
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.HomeUiState
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.pageGroups
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.generatedForm
import io.github.hazymorning.zuhause.layout.move
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.lights.LightsScreen
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.media.LocalPlayerOpener
import io.github.hazymorning.zuhause.media.PlayerBar
import io.github.hazymorning.zuhause.media.PlayerOpener
import io.github.hazymorning.zuhause.media.startOrder
import io.github.hazymorning.zuhause.restored
import io.github.hazymorning.zuhause.room.LocalRoomPictures
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.search.SearchScreen
import io.github.hazymorning.zuhause.search.searchUiState
import io.github.hazymorning.zuhause.setupWords
import io.github.hazymorning.zuhause.tabBadges
import io.github.hazymorning.zuhause.withSetupInput
import kotlinx.coroutines.awaitCancellation
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Home, a room and Lights on the live home, through the same derivations the app runs, under what floats at the bottom
// in the app. "offline" shows the note as after a lost connection, "loading" Home before its layout is there, "update"
// a ready update, "forms" the rooms as tiles and, at its end, the favourites in a row, "icons" and "buttons" the
// favourites as icons or buttons, all of them on their page in "buttonsAll", "favourites" more favourites than show,
// and all of them on their page, "kinds" a favourite of each kind of tile on that page, its title gone up under the bar
// in "kindsScrolled", to its end in "kindsEnd", "wideFavourite" the first light among the favourites set wide on Home,
// across the row, "weather" Home's end with a week of forecast from today on, "sections" Home's end with two sections
// of the user's own, the empty one not showing, "sheet" the vacuum's sheet open over Home; a room is the first one in
// the row, or the one with the most cards, or the first with its devices set wide, also scrolled to its scenes
// ("wideScrolled"), with its sections in rows ("forms"), as icons ("icons") or buttons ("buttons"), or gone up until
// its name stands in the bar ("scrolled"); "longNames" shows Lights with the lights named as long as homes name them;
// search shows its tab before anything is typed and with what the home holds of a word.
val screenSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "home",
            states =
            mapOf(
                CONNECTED to { home: Home? -> Home(appState(checkNotNull(home))) },
                "pulled" to { home: Home? -> Home(appState(checkNotNull(home)), onRefresh = { awaitCancellation() }) },
                "offline" to { home: Home? -> Home(appState(checkNotNull(home)).offline()) },
                "loading" to { home: Home? -> Home(appState(checkNotNull(home)).copy(layout = null)) },
                "update" to { home: Home? -> Home(appState(checkNotNull(home)), updateVersion = UPDATE) },
                "forms" to { home: Home? -> Home(appState(checkNotNull(home)).otherForms()) },
                "formsEnd" to { home: Home? -> Home(appState(checkNotNull(home)).otherForms()) },
                "icons" to { home: Home? -> Home(appState(checkNotNull(home)).iconForms(SectionForm.Icons)) },
                "buttons" to { home: Home? -> Home(appState(checkNotNull(home)).iconForms(SectionForm.Buttons)) },
                "buttonsAll" to { home: Home? ->
                    Favourites(appState(checkNotNull(home)).iconForms(SectionForm.Buttons))
                },
                "scrolled" to { home: Home? -> Home(appState(checkNotNull(home))) },
                "scrolledFar" to { home: Home? -> Home(appState(checkNotNull(home))) },
                "favourites" to { home: Home? -> Home(appState(checkNotNull(home)).moreFavourites()) },
                "favouritesAll" to { home: Home? -> Favourites(appState(checkNotNull(home)).moreFavourites()) },
                "kinds" to { home: Home? -> Favourites(appState(checkNotNull(home)).everyKind()) },
                "kindsScrolled" to { home: Home? -> Favourites(appState(checkNotNull(home)).everyKind()) },
                "kindsEnd" to { home: Home? -> Favourites(appState(checkNotNull(home)).everyKind()) },
                "wideFavourite" to { home: Home? -> Home(appState(checkNotNull(home)).wideFavourite()) },
                "weather" to { home: Home? -> Home(appState(checkNotNull(home)), shown = HomeUiState::withForecast) },
                "sections" to { home: Home? -> Home(appState(checkNotNull(home)).ownSections()) },
                "sheet" to { home: Home? ->
                    val state = appState(checkNotNull(home))
                    Home(state, overlay = { SheetOverScreen(state) })
                },
            ),
            scrolls =
            mapOf(
                "scrolled" to SOME_WAY,
                "scrolledFar" to FAR,
                "kindsScrolled" to PAST_TITLE,
                "kindsEnd" to END,
                "formsEnd" to END,
                "weather" to END,
                "sections" to END,
            ),
            pulls = mapOf("pulled" to PULL),
        ),
        Specimen(
            name = "room",
            states =
            mapOf(
                "first" to { home: Home? -> Room(appState(checkNotNull(home)), isLargest = false) },
                "largest" to { home: Home? -> Room(appState(checkNotNull(home)), isLargest = true) },
                "wide" to { home: Home? -> Room(appState(checkNotNull(home)).wideCards(), isLargest = false) },
                "wideScrolled" to { home: Home? -> Room(appState(checkNotNull(home)).wideCards(), isLargest = false) },
                "forms" to { home: Home? -> Room(appState(checkNotNull(home)).otherForms(), isLargest = false) },
                "icons" to { home: Home? ->
                    Room(appState(checkNotNull(home)).iconForms(SectionForm.Icons), isLargest = false)
                },
                "buttons" to { home: Home? ->
                    Room(appState(checkNotNull(home)).iconForms(SectionForm.Buttons), isLargest = false)
                },
                "scrolled" to { home: Home? -> Room(appState(checkNotNull(home)), isLargest = false) },
            ),
            scrolls = mapOf("scrolled" to FAR, "wideScrolled" to FAR),
        ),
        Specimen(
            name = "lights",
            states =
            mapOf(
                CONNECTED to { home: Home? -> Lights(appState(checkNotNull(home))) },
                "longNames" to { home: Home? -> Lights(appState(checkNotNull(home)).longNames()) },
                "scrolled" to { home: Home? -> Lights(appState(checkNotNull(home))) },
            ),
            scrolls = mapOf("scrolled" to UNDER_HEAD),
        ),
        Specimen(
            name = "search",
            states =
            mapOf(
                "empty" to { home: Home? -> Search(appState(checkNotNull(home)), typed = "") },
                "typed" to { home: Home? -> Search(appState(checkNotNull(home)), typed = TYPED) },
            ),
        ),
    )

// Home on its tab as the app derives it from [state], and [shown] as a state needs what the recordings do not hold.
@Composable
private fun Home(
    state: AppState,
    updateVersion: String? = null,
    onRefresh: (suspend () -> Unit)? = null,
    overlay: @Composable () -> Unit = {},
    shown: (HomeUiState) -> HomeUiState = { it },
) {
    Shell(state, Tab.Home, overlay) { padding ->
        HomeScreen(
            state = shown(homeUiState(state)),
            onOpenRoom = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
            updateVersion = updateVersion,
            onRefresh = onRefresh,
        )
    }
}

// All favourites on their page, opened from Home.
@Composable
private fun Favourites(state: AppState) {
    Shell(state, Tab.Home) { padding ->
        FavouritesScreen(
            state = homeUiState(state),
            onSend = { _, _, _ -> },
            contentPadding = padding,
        )
    }
}

// Search on its tab, with [typed] in its field and what the home holds of it.
@Composable
private fun Search(state: AppState, typed: String) {
    Shell(state, Tab.Search) { padding ->
        SearchScreen(
            query = remember { TextFieldState(typed) },
            results = searchUiState(state = state, query = typed, moreName = stringResource(R.string.room_more_name)),
            onOpenRoom = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
        )
    }
}

// Three cards more among the favourites than Home shows; its chevron opens all of them.
private fun AppState.moreFavourites(): AppState {
    val layout = checkNotNull(layout)
    val more = layout.statusCards.filter { it !in layout.favourites && it.cardType != CardType.Camera }.take(MORE)
    return copy(layout = layout.copy(favourites = layout.favourites + more))
}

// Home's weather with a week of forecast from today on, which the recordings do not hold, as a service tells it: each
// day's weather, its high and its low, and its chance of rain.
private fun HomeUiState.withForecast(): HomeUiState {
    val weather = weather ?: return this
    val today = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
    val days =
        WEEK.mapIndexed { index, (condition, high, low, rain) ->
            Forecast(
                time = today.plusDays(index.toLong()).toInstant().toEpochMilli(),
                condition = condition,
                temperature = high,
                lowTemperature = low,
                precipitationChance = rain,
            )
        }
    return copy(weather = weather.copy(daily = days))
}

// A day of [WEEK]: its weather, its high and its low, and its chance of rain in percent.
private data class WeekDay(val condition: WeatherCondition, val high: Double, val low: Double, val rain: Int)

private val WEEK =
    listOf(
        WeekDay(WeatherCondition.PartlyCloudy, high = 14.0, low = 6.0, rain = 10),
        WeekDay(WeatherCondition.Rainy, high = 11.0, low = 7.0, rain = 70),
        WeekDay(WeatherCondition.Cloudy, high = 12.0, low = 5.0, rain = 30),
        WeekDay(WeatherCondition.Sunny, high = 16.0, low = 4.0, rain = 0),
        WeekDay(WeatherCondition.Sunny, high = 18.0, low = 6.0, rain = 0),
        WeekDay(WeatherCondition.Pouring, high = 13.0, low = 9.0, rain = 90),
        WeekDay(WeatherCondition.Windy, high = 12.0, low = 6.0, rain = 20),
    )

// The first light among the favourites, or the first of them, set wide on Home, as its sheet sets it there.
private fun AppState.wideFavourite(): AppState {
    val favourites = checkNotNull(layout).favourites
    val wide = favourites.firstOrNull { it.cardType == CardType.Light } ?: favourites.first()
    val resized = LayoutChange.Resize(wide.key, CardSize.Wide, Container.HomeSections)
    return copy(layout = checkNotNull(generated).with(changes.changes + resized))
}

// The first lights renamed as long as homes name them: a compound wider than a tile, names that differ only at their
// end, a bulb's product name and a short one, as Rename changes, the way a user names them.
private fun AppState.longNames(): AppState {
    val lights = checkNotNull(layout).statusCards.filter { it.cardType == CardType.Light }
    val renames = lights.zip(LONG_NAMES) { card, name -> LayoutChange.Rename(LayoutKey.Card(card.key), name) }
    return copy(layout = checkNotNull(generated).with(changes.changes + renames))
}

// The favourites as a tile of each kind whose words and control differ, a light's, a thermostat's, a speaker's, a
// camera's, a lock's and a scene's, and every blind and gate, unfolded: each tile Home shows, as tall as the others.
private fun AppState.everyKind(): AppState {
    val layout = checkNotNull(layout)
    val cards = layout.statusCards.filter { !it.isHidden }
    val kinds = cards.filter { it.cardType in TILE_KINDS }.distinctBy { it.cardType }
    return copy(layout = layout.copy(favourites = kinds + cards.filter { it.cardType == CardType.Cover }))
}

private val TILE_KINDS =
    setOf(
        CardType.Light,
        CardType.Climate,
        CardType.Media,
        CardType.Camera,
        CardType.Lock,
        CardType.Scene,
        CardType.Vacuum,
    )

// The first room's lights, thermostats, blinds and scenes across the row, as their sheets set them wide: each on one
// line, ending in a chevron.
private fun AppState.wideCards(): AppState {
    val kinds = setOf(CardType.Light, CardType.Climate, CardType.Cover, CardType.Scene)
    val cards = checkNotNull(layout).shownRooms().first().shownCards().filter { it.cardType in kinds }
    val resized = cards.map { LayoutChange.Resize(it.key, CardSize.Wide) }
    return copy(layout = checkNotNull(generated).with(changes.changes + resized))
}

// The sections whose forms edit mode changed, each in its other form: Home's rooms as tiles and its favourites, eight
// of them, in a row, and the sections of the first room in rows.
private fun AppState.otherForms(): AppState {
    val layout = checkNotNull(layout)
    val groups = layout.shownRooms().first().pageGroups()
    val sections = listOf(Section.Rooms, Section.Favourites) + groups.map { Section.Group(it.id) }
    val forms =
        sections.map { section ->
            val other = SectionForm.entries.first { it != section.generatedForm }
            LayoutChange.SetForm(section, other)
        }
    return copy(layout = checkNotNull(generated).with(changes.changes + forms))
}

// The favourites, three more of them than they hold by themselves, and the sections of the first room in [form], as
// icons or buttons.
internal fun AppState.iconForms(form: SectionForm): AppState {
    val layout = checkNotNull(layout)
    val groups = layout.shownRooms().first().pageGroups()
    val sections = listOf(Section.Favourites) + groups.map { Section.Group(it.id) }
    val forms = sections.map { LayoutChange.SetForm(it, form) }
    return copy(layout = checkNotNull(generated).with(changes.changes + forms)).moreFavourites()
}

// Two sections of the user's own on Home, before its forecast: one holding the first room's first cards, the other
// made a moment ago and still empty.
@Composable
internal fun AppState.ownSections(): AppState {
    val live = this
    return edited { layout ->
        val generated = checkNotNull(live.generated)
        val evening = GroupId(EVENING)
        val empty = GroupId(NEW)
        val made =
            listOf(LayoutChange.CreateSection(evening, EVENING), LayoutChange.CreateSection(empty, NEW)) +
                layout.shownRooms().first().shownCards().take(OWN_CARDS).map {
                    LayoutChange.ShowIn(LayoutKey.Card(it.key), Container.OwnSection(evening))
                }
        listOf(evening, empty).fold(made) { changes, section ->
            changes +
                generated.move(
                    changes = live.changes.changes + changes,
                    subject = LayoutKey.Block(Section.Own(section)),
                    into = Container.HomeSections,
                    before = LayoutKey.Block(Section.Weather),
                )
        }
    }
}

@Composable
private fun Room(state: AppState, isLargest: Boolean) {
    val rooms = checkNotNull(state.layout).shownRooms()
    val room = if (isLargest) rooms.maxBy { it.shownCards().size } else rooms.first()
    Shell(state, tab = null) { padding ->
        RoomScreen(
            state = checkNotNull(roomUiState(state, room.id)),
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


// The screen under what floats at the bottom in the app: the connection note, the player, and the navigation on a tab,
// with its badges. In edit mode ([editing]) its bar stands where the player is docked and the navigation is arranged
// in place; with something held, the bar is the place to set it down.
@Composable
internal fun Shell(
    state: AppState,
    tab: Tab?,
    overlay: @Composable () -> Unit = {},
    accent: Accent = Render.accent,
    editing: Editing? = null,
    screen: @Composable (PaddingValues) -> Unit,
) {
    val players = players(state)
    val backdrop = rememberBackdrop()
    val target = remember(editing) { RemoveTarget().apply { if (editing == Editing.Held) offer() } }
    val held = rememberHeld()
    ZuhauseTheme(accent = accent) {
        CompositionLocalProvider(
            LocalRoomPictures provides renderRoomPictures(state),
            LocalPlayerOpener provides PlayerOpener(players = { players }, toMusic = {}, toRemote = {}, toSheet = {}),
            LocalBackdrop provides backdrop,
            LocalRemoveTarget provides target,
            LocalHeld provides held,
        ) {
            Box(Modifier.fillMaxSize()) {
                BarOverlay(
                    bar = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            state.connectionNotice()?.takeIf { tab != Tab.Settings }?.let {
                                ConnectionNote(it, Modifier.padding(bottom = Spacing.related))
                            }
                            Dock {
                                if (editing != null) EditBar(canUndo = true, onUndo = {}, onDone = {}, onAdd = {})
                                // The docked player where the app docks it: on Lights, the remote and Settings, and in
                                // a room.
                                if (editing == null && tab != Tab.Home && tab != Tab.Music) {
                                    PlayerBar(
                                        players = players,
                                        startOrder = startOrder(previous = emptyList(), players = players),
                                        onSend = { _, _, _ -> },
                                        onOpen = {},
                                    )
                                }
                                if (tab != null) {
                                    BottomNavigation(
                                        tabs = defaultTabs,
                                        selected = tab.name,
                                        onSelect = {},
                                        badges = state.tabBadges(),
                                        edit =
                                        NavigationEdit(onMove = { _, _, _ -> }, onRemove = {}, onAdd = {})
                                            .takeIf { editing != null },
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    isTop = false,
                ) { padding ->
                    // The screen is kept as it draws, for the docked player to show it blurred, as in the app.
                    Box(Modifier.backdropSource(backdrop)) { screen(padding) }
                }
                HeldOverlay(held)
                // A sheet open over the screen, as the app opens it last over its shell.
                overlay()
            }
        }
    }
}

/** How a screen shows in edit mode: at rest, or with something held, which the edit bar offers to take. */
internal enum class Editing { AtRest, Held }

@Composable
internal fun appState(home: Home, changes: LayoutChangeRecord? = null): AppState {
    val context = LocalContext.current
    return remember(home, changes) {
        val restored =
            AppState(isRestored = true, connection = Connection.Connected)
                .restored(home = home, isSignedIn = true, changes = changes, use = null, lastKnownAt = null)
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

// How far the scrolled states scroll Home, in dp: its head halfway out of sight, and well past it; all favourites,
// their large title just gone up under the bar; and Lights, its first room some way under its head.
private const val SOME_WAY = 64f
private const val FAR = 420f
private const val PAST_TITLE = 140f
private const val UNDER_HEAD = 120f
internal const val END = 4000f

// How far a finger pulls Home down past its top, far enough to refresh.
private const val PULL = 240f
private const val CONNECTED = "connected"
private const val MORE = 3

// A word a home's lights and rooms hold.
private const val TYPED = "li"

// Sections of the user's own, named as a user would name them, and how many cards the first holds.
private const val EVENING = "Abends"
internal const val NEW = "Neu"
private const val OWN_CARDS = 3

private val LONG_NAMES =
    listOf(
        "Wohnzimmerdeckenleuchte",
        "Deckenlampe rechts",
        "Deckenlampe Esstisch links",
        "Deckenlampe Esstisch rechts",
        "TRADFRI bulb E27 WS opal 980lm",
        "Nachttischlampe links",
        "Spiegelschrankbeleuchtung",
        "Stehlampe",
    )
