package io.github.hazymorning.malu.ui.dashboard

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.eventFlow
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.StartNotice
import io.github.hazymorning.malu.appupdate.UpdateMessages
import io.github.hazymorning.malu.content.cards
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.DashboardLook
import io.github.hazymorning.malu.data.LibraryStore
import io.github.hazymorning.malu.design.Elevation
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ha.ConnectionStatus
import io.github.hazymorning.malu.ui.FloatingNote
import io.github.hazymorning.malu.ui.NameDialog
import io.github.hazymorning.malu.ui.PageFrame
import io.github.hazymorning.malu.ui.Route
import io.github.hazymorning.malu.ui.StateMessage
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.openLink
import io.github.hazymorning.malu.ui.rememberPageHost
import io.github.hazymorning.malu.ui.rememberToaster
import io.github.hazymorning.malu.ui.settings.loadMaluDashboard
import io.github.hazymorning.malu.ui.settings.withLostFonts
import io.github.hazymorning.malu.ui.theme.Dark
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.Light
import io.github.hazymorning.malu.ui.theme.MaluTheme
import io.github.hazymorning.malu.ui.theme.Motion
import io.github.hazymorning.malu.ui.theme.SettingsTheme
import io.github.hazymorning.malu.web.Insets
import io.github.hazymorning.malu.web.PageBuilder
import io.github.hazymorning.malu.web.PageFonts
import io.github.hazymorning.malu.web.PageHost
import io.github.hazymorning.malu.web.PageProblem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The dashboard's page and what the app shows around it. It stays composed under the other screens: [covered] says that
 * one is over it or on its way, [hidden] that one has come all the way, so that the page need not be drawn.
 */
@Composable
fun DashboardScreen(
    graph: AppGraph,
    covered: Boolean,
    hidden: Boolean,
    editing: Boolean,
    onEditingChange: (Boolean) -> Unit,
    focus: String?,
    onFocused: () -> Unit,
    onNavigate: (Route) -> Unit,
    opening: () -> Boolean,
    onShown: () -> Unit,
    onBackground: (Int?) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val toaster = rememberToaster()
    val library by graph.library.library.collectAsStateWithLifecycle()
    val unreadable by graph.library.loadFailed.collectAsStateWithLifecycle()
    val loaded by graph.ready.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    val away by graph.routing.away.collectAsStateWithLifecycle()
    val skipsLocal by graph.routing.skipsLocal.collectAsStateWithLifecycle()
    val building by graph.onboarding.buildingExamples.collectAsStateWithLifecycle()
    val notice by graph.onboarding.startNotice.collectAsStateWithLifecycle()
    val fonts by graph.fonts.fonts.collectAsStateWithLifecycle()
    val settings by graph.settings.settings.collectAsStateWithLifecycle()
    // The local address refused the login: a new login is what brings it back.
    val loginRequired = status is ConnectionStatus.LoginRequired || skipsLocal && status !is ConnectionStatus.Connected
    val certificateChanged = status is ConnectionStatus.CertificateChanged
    if (!covered) UpdateMessages(toaster.state)

    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    // A card just added: outlined on the page, its sheet closed, so that the person sees what they made.
    var marked by rememberSaveable { mutableStateOf<String?>(null) }
    var chosenLeads by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var renaming by remember { mutableStateOf<String?>(null) }
    var editBar by remember { mutableStateOf(Sizes.editRoom) }
    var dragging by remember { mutableStateOf(false) }
    var overBin by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(PageState()) }
    val removals = remember { RecentRemovals() }

    fun removeModule(id: String) {
        val name = graph.library.library.value[id]?.name.orEmpty()
        val removed = graph.library.delete(id) ?: return
        if (chosen == id) chosen = null
        val together = removals.add(removed)
        val text = if (together.size == 1) {
            resources.getString(R.string.block_deleted, name)
        } else {
            resources.getQuantityString(R.plurals.cards_deleted, together.size, together.size)
        }
        toaster.say(text, undo = {
            graph.library.restore(together)
            removals.restored(together)
        })
    }

    val describe = rememberProblemText()
    val shown by rememberUpdatedState(onShown)
    val stillOpening by rememberUpdatedState(opening)
    val navigate by rememberUpdatedState(onNavigate)
    val quiet by rememberUpdatedState(editing || covered)
    val stillCovered by rememberUpdatedState(covered)
    val listener = remember {
        object : PageHost.Listener {
            override fun opening(): Boolean = stillOpening()

            override fun onReady() {
                page.popups = false
                page.scrolled = false
            }

            override fun onDrawn() {
                page.drawn = true
                shown()
            }

            override fun onProblem(problem: PageProblem) {
                toaster.problem(describe(problem))
            }

            override fun onGone() {
                page = PageState()
            }

            override fun onModule(id: String, leads: List<String>) {
                chosenLeads = id to leads
                chosen = id
                marked = null
            }

            override fun onPopups(open: Boolean) {
                page.popups = open
            }

            override fun onView(away: Boolean) {
                page.away = away
            }

            override fun onScrolled(scrolled: Boolean) {
                page.scrolled = scrolled
            }

            override fun onDrag(phase: String, bin: Boolean) {
                dragging = phase != "end"
                if (bin && !overBin) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                overBin = dragging && bin
            }

            override fun onOrder(ids: List<String>) {
                graph.library.reorder(BlockKind.MODULE, ids)
            }

            override fun onRemove(id: String) {
                if (graph.library.library.value[id]?.kind == BlockKind.MODULE) removeModule(id)
            }

            override fun onSettings() {
                if (!quiet) navigate(Route.Settings)
            }

            override fun onOwnSettings(own: Boolean) {
                page.ownSettings = own
            }

            override fun onLook(look: DashboardLook?, dark: Boolean) {
                graph.settings.update { it.withDashboardLook(look, dark) }
            }

            override fun covered(): Boolean = stillCovered
        }
    }
    val outdated = remember { PageHost.outdated() }
    val host = if (outdated) null else rememberPageHost(graph, listener)
    // Pausing the timers of one WebView pauses those of all, so a host that goes leaves them running.
    DisposableEffect(host) {
        onDispose { host?.webView?.resumeTimers() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { host?.webView?.pauseTimers() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { host?.webView?.resumeTimers() }

    val insets by rememberPageInsets()
    // Until the page tells, one that names the settings element is taken to have its own.
    val guessedOwn = remember(library) {
        listOf(BlockKind.MODULE, BlockKind.SCRIPT).any { kind -> library.enabled(kind).any { SETTINGS_MARK in it.content } }
    }
    val ownSettings = page.ownSettings ?: guessedOwn
    val editRoom = max(EDIT_ROOM, ceil(editBar.value).toInt())
    val pageInsets = when {
        editing -> insets.copy(top = insets.top + editRoom, bottom = insets.bottom + ADD_ROOM)
        !ownSettings -> insets.copy(bottom = insets.bottom + SETTINGS_ROOM, room = SETTINGS_ROOM)
        else -> insets
    }
    val latestInsets by rememberUpdatedState(pageInsets)
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val empty = loaded && library.cards().isEmpty()
    val font = settings.dashboardFont
    val look = settings.dashboardLook(isSystemInDarkTheme())
    val pageColor = look?.page
    LaunchedEffect(pageColor) { onBackground(pageColor) }
    LaunchedEffect(host, library, language, loaded, fonts, font) {
        if (host == null || !loaded) return@LaunchedEffect
        // While another screen covers a dashboard with cards, as the editor does, a rebuild waits for the changes to
        // pause, so that a run of them loads the page once; the dashboard showing again ends the wait.
        if (page.cards) withTimeoutOrNull(COVERED_REBUILD_WAIT) { snapshotFlow { stillCovered }.first { !it } }
        val snapshot = graph.entities.snapshot.value
        val insets = latestInsets
        val next = withContext(Dispatchers.Default) {
            PageBuilder.dashboard(library, snapshot, insets, language, PageFonts(fonts, font))
        }
        if (host.show(next)) page.drawn = false
        page.key = next.key
        page.cards = library.cards().isNotEmpty()
        graph.startPicture.keepOnly(next.key)
    }
    LaunchedEffect(host, pageInsets) { host?.setInsets(pageInsets) }
    LaunchedEffect(editing) {
        if (!editing) {
            chosen = null
            marked = null
            removals.clear()
        }
    }
    LaunchedEffect(focus, covered) {
        if (focus == null || covered) return@LaunchedEffect
        marked = focus
        onFocused()
        graph.library.library.value[focus]?.let { card ->
            toaster.say(resources.getString(R.string.card_added, card.name), undo = { graph.library.delete(card.id) })
        }
    }
    val block = chosen?.let { library[it] }
    LaunchedEffect(host, editing, block?.id, marked) { host?.setEditing(editing, block?.id ?: marked) }
    LaunchedEffect(notice, covered) {
        val told = notice ?: return@LaunchedEffect
        if (covered) return@LaunchedEffect
        graph.onboarding.noticeShown()
        when (told) {
            StartNotice.Built -> toaster.say(resources.getString(R.string.start_built), resources.getString(R.string.action_edit)) {
                onEditingChange(true)
            }
            StartNotice.Restored -> toaster.say(resources.getString(R.string.start_restored))
            is StartNotice.Imported ->
                toaster.say(resources.withLostFonts(resources.getQuantityString(R.plurals.import_added, told.count, told.count), told.lostFonts))
        }
    }
    BackHandler(enabled = editing && !covered) { onEditingChange(false) }
    BackHandler(enabled = page.away && !covered) { host?.back() }
    BackHandler(enabled = page.popups && !editing && !covered) { host?.closePopups() }
    // Without a page, or with no card for it to draw, the screen shows as it is.
    LaunchedEffect(host == null, empty) { if (host == null || empty) shown() }

    val disconnected = status is ConnectionStatus.Offline || status is ConnectionStatus.Connecting
    var showOffline by remember { mutableStateOf(false) }
    // A connection that comes back within a moment never shows the note.
    LaunchedEffect(disconnected) {
        if (disconnected) delay(OFFLINE_HINT_DELAY)
        showOffline = disconnected
    }

    fun openWebViewUpdate() {
        if (!context.openLink(WEBVIEW_IN_STORE.toUri()) && !context.openLink(WEBVIEW_ON_WEB.toUri())) {
            toaster.say(resources.getString(R.string.problem_link, WEBVIEW_ON_WEB))
        }
    }
    val openSettings = { onNavigate(Route.Settings) }
    val palette = MaluTheme.palette
    val base = pageColor ?: palette.canvas.toArgb()
    val lightPage = ColorUtils.calculateLuminance(base) > 0.5
    val barInk = if (lightPage) Light.ink else Dark.ink
    val barMuted = Color(ColorUtils.blendARGB(base, if (lightPage) android.graphics.Color.BLACK else android.graphics.Color.WHITE, BAR_MUTED))

    val density = LocalDensity.current
    val keyboard = WindowInsets.ime
    val typing by remember(keyboard, density) { derivedStateOf { keyboard.getBottom(density) > 0 } }
    val showHint = loginRequired || certificateChanged || showOffline
    val atStart = host != null && page.drawn && !hidden && !empty && !covered && !editing && !page.popups && !page.away &&
        !page.scrolled && !showHint && !typing && toaster.state.currentSnackbarData == null && !opening()
    if (host != null) KeepStartPicture(graph.startPicture, host, page.key, atStart)

    Box(Modifier.fillMaxSize()) {
        if (host != null) {
            val description = stringResource(R.string.dashboard_description)
            PageFrame(host, Modifier.fillMaxSize().imePadding().semantics { contentDescription = description }) {
                it.visibility = if (hidden || empty) View.INVISIBLE else View.VISIBLE
                it.setBackgroundColor(base)
            }
        }
        when {
            outdated -> StateMessage(
                title = stringResource(R.string.webview_old_title),
                message = stringResource(R.string.webview_old_message),
                action = stringResource(R.string.webview_missing_action) to ::openWebViewUpdate,
            )
            host == null -> StateMessage(
                title = stringResource(R.string.webview_missing_title),
                message = stringResource(R.string.webview_missing_message),
                icon = Icons.Warning,
                action = stringResource(R.string.webview_missing_action) to ::openWebViewUpdate,
                secondary = stringResource(R.string.open_settings) to openSettings,
            )
            empty && unreadable -> StateMessage(
                title = stringResource(R.string.library_unreadable),
                message = stringResource(R.string.library_unreadable_message),
                icon = Icons.Warning,
                action = stringResource(R.string.open_settings) to openSettings,
                secondary = stringResource(R.string.action_dismiss) to graph.library::dismissLoadFailure,
            )
            empty -> DashboardEmpty(
                building = building,
                onAdd = { onNavigate(Route.AddCard()) },
                onLoad = { scope.launch { loadMaluDashboard(graph, resources, toaster) } },
                modifier = Modifier.navigationBarsPadding().padding(bottom = Sizes.settingsRoom),
            )
        }
        AnimatedVisibility(
            visible = host != null && !hidden && !editing && !page.popups && if (empty) !unreadable else !ownSettings,
            enter = fadeIn(Motion.enter()),
            exit = fadeOut(Motion.exit()),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = Spacing.float),
        ) {
            SettingsButton(onClick = openSettings)
        }
        if (host != null && !covered && !editing) {
            AnimatedVisibility(
                visible = showHint,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = Spacing.edge, vertical = Spacing.float),
            ) {
                ConnectionHint(
                    loginRequired = loginRequired,
                    certificateChanged = certificateChanged,
                    away = away,
                    onRetry = { graph.connection.retry() },
                    onSignIn = { onNavigate(Route.Login()) },
                    onConnection = { onNavigate(Route.Connection) },
                )
            }
        }
        // What the app puts over the page in edit mode takes on the page's look.
        SettingsTheme(look) {
            AnimatedVisibility(
                visible = editing && !covered,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                EditBar(Color(base), barInk, barMuted, onHeight = { editBar = it }) { onEditingChange(false) }
            }
            AnimatedVisibility(
                visible = editing && !covered,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                AnimatedContent(dragging, transitionSpec = { fadeIn() togetherWith fadeOut() }) { held ->
                    if (held) BinBar(Color(base), overBin) else AddBar(Color(base)) { onNavigate(Route.AddCard()) }
                }
            }
            Toasts(
                toaster,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .then(if (editing) Modifier.padding(bottom = Sizes.addRoom) else Modifier),
            )
            if (editing && !covered && block != null) {
                fun close() {
                    chosen = null
                }
                ModuleSheet(
                    block = block,
                    uses = remember(block.content) { usesOf(graph, block) },
                    leads = chosenLeads?.takeIf { it.first == block.id }?.second.orEmpty(),
                    onLead = { index ->
                        close()
                        host?.openLead(block.id, index)
                    },
                    canMoveUp = moveTarget(graph, block.id, up = true) != null,
                    canMoveDown = moveTarget(graph, block.id, up = false) != null,
                    onEdit = {
                        close()
                        onNavigate(Route.Editor(block.id))
                    },
                    onAddBelow = {
                        close()
                        onNavigate(Route.AddCard(block.id))
                    },
                    onRename = { renaming = block.id },
                    onMove = { up -> moveTarget(graph, block.id, up)?.let { (from, to) -> graph.library.move(BlockKind.MODULE, from, to) } },
                    onDuplicate = {
                        chosen = graph.library.duplicate(block.id, resources.getString(R.string.block_copy_name, block.name))?.id
                    },
                    onHide = {
                        close()
                        graph.library.setEnabled(block.id, false)
                        toaster.say(resources.getString(R.string.module_hidden, block.name), undo = { graph.library.setEnabled(block.id, true) })
                    },
                    onDelete = { removeModule(block.id) },
                    onDismiss = ::close,
                )
            }
            renaming?.let { library[it] }?.let { named ->
                NameDialog(
                    title = stringResource(R.string.block_rename),
                    confirm = stringResource(R.string.action_rename),
                    initial = named.name,
                    onConfirm = { text ->
                        renaming = null
                        graph.library.rename(named.id, text)
                    },
                    onDismiss = { renaming = null },
                )
            }
        }
    }
}

/** What the page in the host has told and been given; the page of a new host starts from nothing. */
private class PageState {
    var drawn by mutableStateOf(false)
    var popups by mutableStateOf(false)
    /** The page shows another view than its first, which back returns from. */
    var away by mutableStateOf(false)
    /** A part of the page in sight, such as a row, is scrolled from where a new load shows it. */
    var scrolled by mutableStateOf(false)
    var ownSettings by mutableStateOf<Boolean?>(null)
    /** The key of the page last given to the host. */
    var key by mutableStateOf<String?>(null)
    /** Whether that page has cards. */
    var cards = false
}

/**
 * Keeps the start view as the picture for the next start once [atStart] has held a while with the page untouched, and
 * again as the app goes while it still shows.
 */
@Composable
private fun KeepStartPicture(pictures: StartPicture, host: PageHost, page: String?, atStart: Boolean) {
    val activity = LocalActivity.current ?: return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(host, page, atStart) {
        if (!atStart || page == null) return@LaunchedEffect
        fun keep() {
            if (host.webView.scrollY == 0 && host.untouchedFor(START_UNTOUCHED)) pictures.take(activity, page, host.contentVersion)
        }
        delay(START_SETTLE)
        keep()
        lifecycle.eventFlow.filter { it == Lifecycle.Event.ON_PAUSE }.collect { keep() }
    }
}

/** The window's insets in CSS pixels, read so that the keyboard's animation does not recompose the caller. */
@Composable
private fun rememberPageInsets(): State<Insets> {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val view = LocalView.current
    val bars = WindowInsets.systemBars
    val cutout = WindowInsets.displayCutout
    val keyboard = WindowInsets.ime
    val tappable = WindowInsets.tappableElement
    val gestures = WindowInsets.systemGestures
    return remember(density, direction, view) {
        // The page ends above the keyboard, so what the keyboard covers needs no room on it.
        val safe = bars.union(cutout).exclude(keyboard)
        derivedStateOf {
            val scale = density.density
            val insets = Insets(
                top = safe.getTop(density).toCss(scale),
                right = safe.getRight(density, direction).toCss(scale),
                bottom = safe.getBottom(density).toCss(scale),
                left = safe.getLeft(density, direction).toCss(scale),
                bar = tappable.getBottom(density).toCss(scale),
                edgeLeft = gestures.getLeft(density, direction).toCss(scale),
                edgeRight = gestures.getRight(density, direction).toCss(scale),
                keyboard = keyboard.getBottom(density) > 0,
            )
            // The view learns the window's insets before Compose does, in time for the first page.
            if (insets == Insets()) viewInsets(view) ?: insets else insets
        }
    }
}

private fun viewInsets(view: View): Insets? {
    val window = ViewCompat.getRootWindowInsets(view) ?: return null
    val scale = view.resources.displayMetrics.density
    val safe = window.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
    val keyboard = window.getInsets(WindowInsetsCompat.Type.ime())
    val gestures = window.getInsets(WindowInsetsCompat.Type.systemGestures())
    return Insets(
        top = safe.top.toCss(scale),
        right = safe.right.toCss(scale),
        bottom = (safe.bottom - keyboard.bottom).coerceAtLeast(0).toCss(scale),
        left = safe.left.toCss(scale),
        bar = window.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom.toCss(scale),
        edgeLeft = gestures.left.toCss(scale),
        edgeRight = gestures.right.toCss(scale),
        keyboard = keyboard.bottom > 0,
    )
}

private fun Int.toCss(density: Float): Int = (this / density).roundToInt()

/** No card shows: the two ways to start, a card at a time or the whole Malu dashboard at once. */
@Composable
internal fun DashboardEmpty(building: Boolean, onAdd: () -> Unit, onLoad: () -> Unit, modifier: Modifier = Modifier) {
    if (building) {
        StateMessage(
            title = stringResource(R.string.dashboard_building),
            message = stringResource(R.string.dashboard_building_message),
            loading = true,
            modifier = modifier.testTag("dashboard-building"),
        )
    } else {
        StateMessage(
            title = stringResource(R.string.dashboard_empty_title),
            icon = Icons.Modules,
            action = stringResource(R.string.dashboard_empty_action) to onAdd,
            secondary = stringResource(R.string.examples_use) to onLoad,
            modifier = modifier.testTag("dashboard-empty"),
        )
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit) {
    val palette = MaluTheme.palette
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.raised,
        contentColor = palette.inkMuted,
        shadowElevation = if (palette.isDark) Elevation.none else Elevation.float,
        modifier = Modifier.size(Sizes.touch).testTag("open-settings"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Settings, contentDescription = stringResource(R.string.open_settings), modifier = Modifier.size(Sizes.glyph))
        }
    }
}

@Composable
private fun ConnectionHint(
    loginRequired: Boolean,
    certificateChanged: Boolean,
    away: Boolean,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    onConnection: () -> Unit,
) {
    FloatingNote(
        text = stringResource(
            when {
                loginRequired -> R.string.hint_login_required
                certificateChanged -> R.string.hint_certificate_changed
                away -> R.string.hint_away
                else -> R.string.hint_offline
            },
        ),
        glyph = Icons.Offline,
        // The connection settings are where the user trusts a new certificate, or says that this network is home.
        onClick = when {
            loginRequired -> onSignIn
            certificateChanged || away -> onConnection
            else -> onRetry
        },
        modifier = Modifier.testTag("connection-hint"),
    )
}

@Composable
fun rememberProblemText(): (PageProblem) -> String {
    val resources = LocalResources.current
    return remember(resources) {
        { problem ->
            problemText(problem) { id, arguments ->
                if (arguments.isEmpty()) resources.getString(id) else resources.getString(id, *arguments)
            }
        }
    }
}

/**
 * What the app says about a page's [problem]. A page may report anything, also in the app's own wording, so the text is
 * marked as the dashboard's, and what the page wrote is kept to one short line.
 */
internal fun problemText(problem: PageProblem, string: (Int, Array<out Any>) -> String): String {
    val detail = fromPage(problem.detail)
    val text = when (problem.code) {
        "entity" -> string(R.string.problem_entity, arrayOf(detail))
        "entity_id" -> string(R.string.problem_entity_id, arrayOf(detail))
        "unavailable" -> string(R.string.problem_unavailable, arrayOf(detail))
        "params_json" -> string(R.string.problem_params_json, arrayOf(detail))
        "params_object" -> string(R.string.problem_params_object, arrayOf(detail))
        "params_value" -> string(R.string.problem_params_value, arrayOf(detail))
        "action" -> if (detail.isBlank()) {
            string(R.string.problem_action_empty, emptyArray())
        } else {
            string(R.string.problem_action, arrayOf(detail))
        }
        "preview" -> string(R.string.problem_preview, arrayOf(detail))
        "script" -> string(R.string.problem_script, arrayOf(detail))
        "link" -> string(R.string.problem_link, arrayOf(detail))
        else -> string(
            R.string.problem_failed,
            arrayOf(detail, fromPage(problem.message).ifBlank { string(R.string.problem_no_answer, emptyArray()) }),
        )
    }
    return string(R.string.problem_from_page, arrayOf(text))
}

internal fun fromPage(text: String): String {
    val kept = StringBuilder()
    for (char in text) {
        if (char in '\u202A'..'\u202E' || char in '\u2066'..'\u2069') continue
        val plain = if (char.isWhitespace() || char.isISOControl()) ' ' else char
        if (plain == ' ' && (kept.isEmpty() || kept.last() == ' ')) continue
        kept.append(plain)
        if (plain != ' ' && kept.length > MOST_PAGE_TEXT) break
    }
    val line = kept.toString().trimEnd()
    if (line.length <= MOST_PAGE_TEXT) return line
    val cut = line.take(MOST_PAGE_TEXT - 1)
    return (if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut).trimEnd() + "…"
}

/**
 * The cards removed in one session of editing the dashboard. The Undo for the last one brings them all back, so that a
 * page that removes one card after another, one for each touch, cannot leave all but the last beyond undoing.
 */
internal class RecentRemovals {
    private var removed: List<LibraryStore.Removed> = emptyList()

    fun add(one: LibraryStore.Removed): List<LibraryStore.Removed> = (removed + one).also { removed = it }

    fun restored(these: List<LibraryStore.Removed>) {
        removed = removed - these.toSet()
    }

    fun clear() {
        removed = emptyList()
    }
}

private const val WEBVIEW_IN_STORE = "market://details?id=com.google.android.webview"
private const val WEBVIEW_ON_WEB = "https://play.google.com/store/apps/details?id=com.google.android.webview"
private const val OFFLINE_HINT_DELAY = 2_000L
// What a page wrote shows up to this long in a problem, in characters.
private const val MOST_PAGE_TEXT = 100
private const val COVERED_REBUILD_WAIT = 750L
// How long the start view shows unchanged, and the page untouched, before it is kept as the picture for the next start.
private const val START_SETTLE = 1_500L
private const val START_UNTOUCHED = 1_000L
private const val BAR_MUTED = 0.55f
// The class or id of a page's own element for the settings.
private const val SETTINGS_MARK = "malu-settings"
private val SETTINGS_ROOM = Sizes.settingsRoom.value.roundToInt()
private val EDIT_ROOM = Sizes.editRoom.value.roundToInt()
private val ADD_ROOM = Sizes.addRoom.value.roundToInt()
