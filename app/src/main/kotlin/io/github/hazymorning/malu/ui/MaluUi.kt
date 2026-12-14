package io.github.hazymorning.malu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.Setup
import io.github.hazymorning.malu.content.cards
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.blocks.BlocksScreen
import io.github.hazymorning.malu.ui.cards.AddCardScreen
import io.github.hazymorning.malu.ui.dashboard.DashboardScreen
import io.github.hazymorning.malu.ui.editor.EditorScreen
import io.github.hazymorning.malu.ui.onboarding.LoginScreen
import io.github.hazymorning.malu.ui.onboarding.SetupScreen
import io.github.hazymorning.malu.ui.onboarding.WelcomeScreen
import io.github.hazymorning.malu.ui.settings.BackupScreen
import io.github.hazymorning.malu.ui.settings.ConnectionScreen
import io.github.hazymorning.malu.ui.settings.FontsScreen
import io.github.hazymorning.malu.ui.settings.LeaveGuard
import io.github.hazymorning.malu.ui.settings.LicencesScreen
import io.github.hazymorning.malu.ui.settings.LocalLeaveGuard
import io.github.hazymorning.malu.ui.settings.SettingsPanes
import io.github.hazymorning.malu.ui.settings.SettingsScreen
import io.github.hazymorning.malu.ui.settings.besideList
import io.github.hazymorning.malu.ui.settings.pageBeside
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import io.github.hazymorning.malu.ui.theme.Motion
import io.github.hazymorning.malu.ui.theme.SettingsTheme
import io.github.hazymorning.malu.ui.theme.rememberSettingsPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

/**
 * The dashboard stays alive under the other screens, so coming back to it is instant and keeps open popups.
 * With [openSettings], a first start shows Settings above it, as does each new count of [settingsAsked]. [opening]
 * says whether the app's window is still to show its first frame; [onDashboardReady] lets it.
 * [onScreenBackground] receives the background color of a screen shown above the dashboard, or null.
 */
@Composable
fun MaluUi(
    graph: AppGraph,
    openSettings: Boolean,
    settingsAsked: StateFlow<Int>,
    opening: () -> Boolean,
    onDashboardReady: () -> Unit,
    onDashboardBackground: (Int?) -> Unit,
    onDashboardVisible: (Boolean) -> Unit,
    onScreenBackground: (Int?) -> Unit,
) {
    val signedIn by graph.signedIn.collectAsStateWithLifecycle()
    val setup by graph.setup.collectAsStateWithLifecycle()
    val saveFailed by graph.library.saveFailed.collectAsStateWithLifecycle()
    val look = graph.settings.settings.collectAsStateWithLifecycle().value.dashboardLook(isSystemInDarkTheme())
    val stack = rememberSaveable(saver = RouteStackSaver) {
        mutableStateListOf<Route>().apply { if (openSettings && graph.signedIn.value) add(Route.Settings) }
    }
    var stackOwner by rememberSaveable { mutableStateOf(signedIn) }
    val asked by settingsAsked.collectAsStateWithLifecycle()
    LaunchedEffect(asked) {
        if (asked > 0 && graph.signedIn.value && stack.lastOrNull() != Route.Settings) stack.add(Route.Settings)
    }
    val screens = rememberSaveableStateHolder()
    LaunchedEffect(signedIn) {
        if (stackOwner != signedIn) {
            stackOwner = signedIn
            // The pages of the account that went keep nothing for the next, such as typed addresses or an open question.
            (stack + Route.Connection).forEach { screens.removeState(it.encode()) }
            stack.clear()
        }
        if (!signedIn) onDashboardReady()
    }
    // Until the effect above clears it, the stack still holds the screens from before signing in or out.
    val top = stack.lastOrNull().takeIf { stackOwner == signedIn }
    val navigate: (Route) -> Unit = { stack.add(it) }
    val back: () -> Unit = {
        if (stack.isNotEmpty()) {
            val closed = stack.removeAt(stack.lastIndex)
            if (closed !in stack) screens.removeState(closed.encode())
            // The list alone shows Home Assistant beside it without that page being in the stack.
            if (closed == Route.Settings && Route.Connection !in stack) screens.removeState(Route.Connection.encode())
        }
    }
    BackHandler(enabled = stack.isNotEmpty()) { back() }
    // Beside the list, back leaves the settings: the list and its page go together.
    val closeSettings: () -> Unit = {
        val list = stack.lastIndexOf(Route.Settings)
        if (list < 0) back() else while (stack.size > list) back()
    }
    // What the list does to the page beside it, the page may first ask about, as one with unsaved changes does.
    val guard = remember { LeaveGuard() }
    // Beside the list, a page takes the place of the one shown: never deeper than the list and one page.
    val showBeside: (Route) -> Unit = { route ->
        if (route.besideList && stack.lastOrNull() != route) {
            val list = stack.lastIndexOf(Route.Settings)
            while (stack.lastIndex > list) back()
            navigate(route)
        } else if (!route.besideList) {
            navigate(route)
        }
    }

    var editing by rememberSaveable { mutableStateOf(false) }
    var added by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(signedIn) { if (!signedIn) editing = false }
    val editDashboard: () -> Unit = {
        while (stack.isNotEmpty()) back()
        editing = true
    }
    val cardAdded: (Block) -> Unit = { block ->
        // Added from the list of modules, the list shows it; otherwise the dashboard does, in its edit mode.
        if (stack.getOrNull(stack.lastIndex - 1) is Route.Blocks) {
            back()
        } else {
            editDashboard()
            added = block.id
        }
    }
    val ownCard: (Block) -> Unit = { block ->
        back()
        navigate(Route.Editor(block.id))
    }
    // The start's layer stays until the page has drawn what the start brought, so that no half-drawn page shows.
    var revealing by remember { mutableStateOf(false) }
    LaunchedEffect(setup) {
        if (setup != Setup.Done) {
            revealing = true
        } else if (revealing) {
            if (graph.library.library.value.cards().isNotEmpty()) delay(REVEAL_WAIT)
            revealing = false
        }
    }
    // While the layer fades out, it keeps what it showed last.
    var lastStart by remember { mutableStateOf<Setup>(Setup.Choose) }
    SideEffect { if (setup != Setup.Done) lastStart = setup }
    val layer = setup != Setup.Done || revealing
    val covered = top != null || layer
    LaunchedEffect(signedIn, covered) { onDashboardVisible(signedIn && !covered) }
    // A screen above the dashboard may be darker or lighter than the app; the system's bars follow it.
    val canvas = rememberSettingsPalette(look).canvas.toArgb()
    val screenBackground = canvas.takeIf { signedIn && !layer && top != null }
    LaunchedEffect(screenBackground) { onScreenBackground(screenBackground) }

    Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }, color = MaluTheme.palette.canvas) {
        if (!signedIn) {
            AnimatedContent(top, transitionSpec = { fade() }, contentKey = ::screenKey) { route ->
                screens.SaveableStateProvider(route?.encode() ?: "welcome") {
                    ReadingColumn {
                        if (route is Route.Login) {
                            LoginScreen(graph, route.url, onBack = back, onSignedIn = {})
                        } else {
                            WelcomeScreen(graph, onServer = { url -> navigate(Route.Login(url)) })
                        }
                    }
                }
            }
        } else Box(Modifier.fillMaxSize()) {
            DashboardScreen(
                graph = graph,
                covered = covered,
                editing = editing,
                onEditingChange = { editing = it },
                focus = added,
                onFocused = { added = null },
                onNavigate = navigate,
                opening = opening,
                onReady = {
                    if (graph.setup.value == Setup.Done) revealing = false
                    onDashboardReady()
                },
                onBackground = onDashboardBackground,
            )
            AnimatedVisibility(layer, enter = fadeIn(Motion.enter()), exit = fadeOut(Motion.exit())) {
                // Its own surface covers the dashboard; the column only holds its words.
                Surface(Modifier.fillMaxSize(), color = MaluTheme.palette.canvas) {
                    ReadingColumn { SetupScreen(graph, if (setup == Setup.Done) lastStart else setup, interactive = setup != Setup.Done) }
                }
            }
            if (!layer) {
                SettingsTheme(look) {
                    // A wide window shows the list of settings and one page side by side.
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val beside = if (top != null && maxWidth >= Sizes.twoPanes) pageBeside(stack) else null
                        BackHandler(enabled = beside != null, onBack = closeSettings)
                        val moves = Moves(navigate, back, editDashboard, cardAdded, ownCard)
                        // Between one pane and two, the screen changes at once: a fade would hold both, and both hold the
                        // same pages, whose saved state can only be in one place at a time.
                        key(beside != null) {
                            AnimatedContent(top?.let { Shown(it, beside) }, transitionSpec = { fade() }, contentKey = { it?.key }) { shown ->
                                if (shown != null) {
                                    Surface(Modifier.fillMaxSize(), color = MaluTheme.palette.canvas) {
                                        val page = shown.beside
                                        if (page == null) {
                                            screens.SaveableStateProvider(shown.route.encode()) { Screen(graph, shown.route, moves) }
                                        } else {
                                            Panes(graph, page, screens, guard, moves, close = closeSettings, show = showBeside)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = saveFailed,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = Spacing.float),
            ) {
                SaveFailedNotice()
            }
        }
    }
}

@Composable
private fun SaveFailedNotice() {
    FloatingNote(
        text = stringResource(R.string.save_failed),
        glyph = Icons.Warning,
        contentColor = MaluTheme.palette.danger,
        modifier = Modifier.padding(horizontal = Spacing.edge).semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Keys the screens by text: some routes hash differently in each process, which would lose their saved state. */
private fun screenKey(route: Route?): String? = route?.encode()

/**
 * The list of settings and [page] beside it. Back on either leaves the settings; what the list does to the page goes
 * through [guard] first, so that a page with unsaved changes can ask.
 */
@Composable
private fun Panes(
    graph: AppGraph,
    page: Route,
    screens: SaveableStateHolder,
    guard: LeaveGuard,
    moves: Moves,
    close: () -> Unit,
    show: (Route) -> Unit,
) {
    SettingsPanes(
        list = {
            screens.SaveableStateProvider(Route.Settings.encode()) {
                SettingsScreen(
                    graph,
                    onBack = { guard.leave(close) },
                    onNavigate = { route -> if (route != page) guard.leave { show(route) } },
                    onEditDashboard = { guard.leave(moves.editDashboard) },
                    selected = page,
                )
            }
        },
        page = {
            CompositionLocalProvider(LocalLeaveGuard provides guard) {
                AnimatedContent(page, transitionSpec = { fade() }, contentKey = Route::encode) { shown ->
                    screens.SaveableStateProvider(shown.encode()) {
                        Page(graph, shown, Moves(moves.navigate, close, moves.editDashboard, moves.cardAdded, moves.ownCard))
                    }
                }
            }
        },
    )
}

private fun <S> AnimatedContentTransitionScope<S>.fade(): ContentTransform = (fadeIn(Motion.enter()) togetherWith fadeOut(Motion.exit())) using null

/** What the settings layer shows: [route] on its own, or the list of settings with [beside] next to it. */
private data class Shown(val route: Route, val beside: Route?) {
    // The two panes stay one screen while the page beside the list changes.
    val key: String get() = if (beside != null) "panes" else route.encode()
}

private class Moves(
    val navigate: (Route) -> Unit,
    val back: () -> Unit,
    val editDashboard: () -> Unit,
    val cardAdded: (Block) -> Unit,
    val ownCard: (Block) -> Unit,
)

@Composable
private fun Screen(graph: AppGraph, route: Route, moves: Moves) {
    val navigate = moves.navigate
    val back = moves.back
    // Code reads better the wider it can be; every other screen keeps to a column.
    if (route is Route.Editor) {
        EditorScreen(graph, route.id, onBack = back)
        return
    }
    ReadingColumn { Page(graph, route, moves) }
}

@Composable
private fun Page(graph: AppGraph, route: Route, moves: Moves) {
    val navigate = moves.navigate
    val back = moves.back
    when (route) {
        Route.Settings -> SettingsScreen(graph, onBack = back, onNavigate = navigate, onEditDashboard = moves.editDashboard)
        Route.Backup -> BackupScreen(graph, onBack = back)
        is Route.Blocks -> BlocksScreen(
            graph,
            route.kind,
            onBack = back,
            onOpen = { navigate(Route.Editor(it)) },
            onAddCard = { navigate(Route.AddCard()) },
        )
        is Route.AddCard -> AddCardScreen(graph, route.after, onBack = back, onAdded = moves.cardAdded, onOwn = moves.ownCard)
        is Route.Editor -> Unit
        Route.Connection -> ConnectionScreen(graph, onBack = back, onNavigate = navigate)
        Route.Fonts -> FontsScreen(graph, onBack = back)
        Route.Licences -> LicencesScreen(onBack = back)
        is Route.Login -> LoginScreen(graph, route.url, onBack = back, onSignedIn = back)
    }
}

// The page normally reports itself drawn sooner.
private const val REVEAL_WAIT = 1_500L
