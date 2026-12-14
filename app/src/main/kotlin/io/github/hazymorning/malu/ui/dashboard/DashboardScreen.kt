package io.github.hazymorning.malu.ui.dashboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import io.github.hazymorning.malu.ui.Route
import io.github.hazymorning.malu.ui.StateMessage
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.blocks.NameDialog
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    graph: AppGraph,
    covered: Boolean,
    editing: Boolean,
    onEditingChange: (Boolean) -> Unit,
    focus: String?,
    onFocused: () -> Unit,
    onNavigate: (Route) -> Unit,
    opening: () -> Boolean,
    onReady: () -> Unit,
    onBackground: (Int?) -> Unit,
) {
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()
    val library by graph.library.library.collectAsStateWithLifecycle()
    val unreadable by graph.library.loadFailed.collectAsStateWithLifecycle()
    val loaded by graph.ready.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    val away by graph.away.collectAsStateWithLifecycle()
    val skipsLocal by graph.skipsLocal.collectAsStateWithLifecycle()
    // The local address refused the login: a new login is what brings it back.
    val loginRequired = status is ConnectionStatus.LoginRequired || skipsLocal && status !is ConnectionStatus.Connected
    val snackbars = remember { SnackbarHostState() }
    // Under another screen the dashboard stays composed; that screen shows the update's messages then.
    if (!covered) UpdateMessages(snackbars)
    val describe = rememberProblemText()
    val readyCallback by rememberUpdatedState(onReady)
    val stillOpening by rememberUpdatedState(opening)
    val backgroundCallback by rememberUpdatedState(onBackground)
    var generation by remember { mutableIntStateOf(0) }
    val dark = MaluTheme.palette.isDark
    var pageColor by remember { mutableStateOf(graph.settings.settings.value.dashboardPage(dark)) }
    var lastProblem by remember { mutableStateOf("" to 0L) }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    // A card just added: outlined on the page, its sheet closed, so that the person sees what they made.
    var marked by rememberSaveable { mutableStateOf<String?>(null) }
    val building by graph.buildingExamples.collectAsStateWithLifecycle()
    var editBar by remember { mutableStateOf(Sizes.editRoom) }
    var chosenLeads by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var naming by remember { mutableStateOf<Pair<String, String>?>(null) }
    var popups by remember { mutableStateOf(false) }
    var pageBack by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var overBin by remember { mutableStateOf(false) }
    var reportedOwn by remember(generation) { mutableStateOf<Boolean?>(null) }
    val navigate by rememberUpdatedState(onNavigate)
    val quiet by rememberUpdatedState(editing || covered)
    val stillCovered by rememberUpdatedState(covered)
    val resources = LocalResources.current
    val view = LocalView.current
    val removals = remember { RecentRemovals() }
    LaunchedEffect(editing) { if (!editing) removals.clear() }
    // The problem the page reported last, while it shows or waits for an Undo to go.
    var problemShown by remember { mutableStateOf<Job?>(null) }
    fun tell(text: String, action: String? = null, onAction: () -> Unit = {}) {
        uiScope.launch {
            // Malu's own word goes first: a problem the page reported is dropped, also one still waiting to show.
            problemShown?.cancel()
            snackbars.currentSnackbarData?.dismiss()
            val answer = snackbars.showSnackbar(text, actionLabel = action, withDismissAction = false)
            if (answer == SnackbarResult.ActionPerformed) onAction()
        }
    }
    fun say(text: String, undo: () -> Unit) = tell(text, resources.getString(R.string.action_undo), undo)
    fun removeModule(id: String) {
        val name = graph.library.library.value[id]?.name.orEmpty()
        val removed = graph.library.delete(id) ?: return
        val together = removals.add(removed)
        val text = if (together.size == 1) {
            resources.getString(R.string.block_deleted, name)
        } else {
            resources.getQuantityString(R.plurals.cards_deleted, together.size, together.size)
        }
        say(text) {
            graph.library.restore(together)
            removals.restored(together)
        }
    }

    val hostScope = remember(generation) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val host = remember(generation) {
        PageHost.create(context, graph, hostScope, object : PageHost.Listener {
            override fun opening(): Boolean = stillOpening()

            override fun onReady(background: Int?) {
                popups = false
                pageColor = background
                backgroundCallback(background)
            }

            override fun onDrawn() = readyCallback()

            override fun onProblem(problem: PageProblem) {
                val text = describe(problem)
                val now = System.currentTimeMillis()
                if (lastProblem.first == text && now - lastProblem.second < PROBLEM_REPEAT) return
                lastProblem = text to now
                problemShown?.cancel()
                problemShown = uiScope.launch { snackbars.showProblem(text) }
            }

            override fun onGone() {
                generation += 1
            }

            override fun onModule(id: String, leads: List<String>) {
                chosenLeads = id to leads
                chosen = id
                marked = null
            }

            override fun onPopups(open: Boolean) {
                popups = open
            }

            override fun onView(away: Boolean) {
                pageBack = away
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
                reportedOwn = own
            }

            override fun onLook(look: DashboardLook?, dark: Boolean) {
                graph.settings.update { it.withDashboardLook(look, dark) }
            }

            override fun covered(): Boolean = stillCovered
        })
    }
    DisposableEffect(host) {
        onDispose {
            hostScope.cancel()
            // Paused timers apply to every WebView in the process, such as the login's after signing out.
            host?.webView?.resumeTimers()
            host?.destroy()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { host?.webView?.pauseTimers() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { host?.webView?.resumeTimers() }

    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    // The keyboard already shrinks the WebView; as page padding it would count twice.
    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout).exclude(WindowInsets.ime)
    val gestures = WindowInsets.systemGestures
    val composed = Insets(
        top = (safe.getTop(density) / density.density).roundToInt(),
        right = (safe.getRight(density, direction) / density.density).roundToInt(),
        bottom = (safe.getBottom(density) / density.density).roundToInt(),
        left = (safe.getLeft(density, direction) / density.density).roundToInt(),
        bar = (WindowInsets.tappableElement.getBottom(density) / density.density).roundToInt(),
        edgeLeft = (gestures.getLeft(density, direction) / density.density).roundToInt(),
        edgeRight = (gestures.getRight(density, direction) / density.density).roundToInt(),
    )
    // Compose learns the insets one frame after its first composition, which may already build the page; until then
    // they come from the window, so that the first page has them and does not slide into place as it appears.
    val insets = if (composed == Insets()) windowInsets(view) ?: composed else composed
    // Until the page reports whether it has its own settings element, guess from its blocks.
    val guessedOwn = remember(library) {
        listOf(BlockKind.MODULE, BlockKind.SCRIPT).any { kind -> library.enabled(kind).any { SETTINGS_MARK in it.content } }
    }
    val ownSettings = reportedOwn ?: guessedOwn
    // The edit bar grows with the font; the page keeps room for all of it, so that it never covers the first card.
    val editRoom = max(EDIT_ROOM, ceil(editBar.value).toInt())
    val pageInsets = when {
        editing -> insets.copy(top = insets.top + editRoom, bottom = insets.bottom + ADD_ROOM)
        !ownSettings -> insets.copy(bottom = insets.bottom + SETTINGS_ROOM, room = SETTINGS_ROOM)
        else -> insets
    }
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val empty = loaded && library.cards().isEmpty()

    val fonts by graph.fonts.fonts.collectAsStateWithLifecycle()
    val settings by graph.settings.settings.collectAsStateWithLifecycle()
    val font = settings.dashboardFont
    val look = settings.dashboardLook(isSystemInDarkTheme())
    var built by remember(host) { mutableStateOf(false) }
    var shownEmpty by remember(host) { mutableStateOf(true) }
    LaunchedEffect(host, library, language, loaded, fonts, font) {
        // Also built while covered, so that the page is ready when the dashboard shows again.
        if (host != null && loaded) {
            // While covered, a list sorted by drag changes the library on every step; only the last change is built.
            // A page without cards has nothing to sort: its first cards are built at once.
            if (built && !shownEmpty) withTimeoutOrNull(COVERED_REBUILD_WAIT) { snapshotFlow { stillCovered }.first { !it } }
            val snapshot = graph.entities.snapshot.value
            val insets = pageInsets
            val page = withContext(Dispatchers.Default) {
                PageBuilder.dashboard(library, snapshot, insets, language, PageFonts(fonts, font), graph.carried)
            }
            host.show(page)
            built = true
            shownEmpty = library.cards().isEmpty()
        }
    }
    LaunchedEffect(host, pageInsets) { host?.setInsets(pageInsets) }
    LaunchedEffect(editing) {
        if (!editing) {
            chosen = null
            marked = null
        }
    }
    LaunchedEffect(focus, covered) {
        if (focus != null && !covered) {
            marked = focus
            onFocused()
            graph.library.library.value[focus]?.let { card ->
                say(resources.getString(R.string.card_added, card.name)) { graph.library.delete(card.id) }
            }
        }
    }
    LaunchedEffect(host, editing, chosen, marked) { host?.setEditing(editing, chosen ?: marked) }
    // Once the start is chosen, the dashboard says what comes next, once.
    val notice by graph.startNotice.collectAsStateWithLifecycle()
    LaunchedEffect(notice, covered) {
        val shown = notice ?: return@LaunchedEffect
        if (covered) return@LaunchedEffect
        graph.noticeShown()
        when (shown) {
            StartNotice.Built -> tell(resources.getString(R.string.start_built), resources.getString(R.string.action_edit)) {
                onEditingChange(true)
            }
            StartNotice.Restored -> tell(resources.getString(R.string.start_restored))
            is StartNotice.Imported -> tell(resources.getQuantityString(R.plurals.import_added, shown.count, shown.count))
        }
    }
    fun loadMalu() {
        if (building) return
        uiScope.launch {
            try {
                val previous = graph.useExamples() ?: return@launch
                say(resources.getString(R.string.examples_done)) { graph.library.replaceAll(previous) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tell(resources.getString(R.string.examples_failed))
            }
        }
    }
    BackHandler(enabled = editing && !covered) { onEditingChange(false) }
    // Also while editing: back first leaves a view the page opened from a module's sheet.
    BackHandler(enabled = pageBack && !covered) { host?.back() }
    // Registered last, so that an open popup closes before the page goes back.
    BackHandler(enabled = popups && !editing && !covered) { host?.closePopups() }
    LaunchedEffect(host == null, empty) { if (host == null || empty) readyCallback() }

    val disconnected = status is ConnectionStatus.Offline || status is ConnectionStatus.Connecting
    var showOffline by remember { mutableStateOf(false) }
    LaunchedEffect(disconnected) {
        if (disconnected) delay(OFFLINE_HINT_DELAY)
        showOffline = disconnected
    }

    // The page hides only once a screen opening above it has faded in, so that nothing jumps under the fade.
    var hidden by remember { mutableStateOf(covered) }
    LaunchedEffect(covered) {
        if (covered) delay(COVER_FADE)
        hidden = covered
    }
    val openSettings = { onNavigate(Route.Settings) }
    val palette = MaluTheme.palette
    val base = pageColor ?: palette.canvas.toArgb()
    val lightPage = ColorUtils.calculateLuminance(base) > 0.5
    // The bar lies on the page, so its words follow the page, whatever the system shows.
    val barInk = if (lightPage) Light.ink else Dark.ink
    val barMuted = Color(ColorUtils.blendARGB(base, if (lightPage) android.graphics.Color.BLACK else android.graphics.Color.WHITE, BAR_MUTED))
    val dashboardShown = host != null && !hidden && !empty

    Box(Modifier.fillMaxSize()) {
        if (host != null) {
            val description = stringResource(R.string.dashboard_description)
            key(host) {
                AndroidView(
                    factory = { context ->
                        FrameLayout(context).apply {
                            val page = host.webView
                            (page.parent as? ViewGroup)?.removeView(page)
                            addView(page, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .semantics { contentDescription = description },
                    update = {
                        it.visibility = if (hidden || empty) View.INVISIBLE else View.VISIBLE
                        // Until the page has drawn, the WebView is clear; what shows through is the page's own color.
                        it.setBackgroundColor(base)
                    },
                )
            }
        }
        when {
            host == null -> StateMessage(
                title = stringResource(R.string.webview_missing_title),
                message = stringResource(R.string.webview_missing_message),
                icon = Icons.Warning,
                action = stringResource(R.string.webview_missing_action) to { openWebViewUpdate(context) },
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
                onLoad = ::loadMalu,
                modifier = Modifier.navigationBarsPadding().padding(bottom = Sizes.settingsRoom),
            )
        }
        AnimatedVisibility(
            visible = editing && !covered,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            SettingsTheme(look) { EditBar(Color(base), barInk, barMuted, onHeight = { editBar = it }) { onEditingChange(false) } }
        }
        AnimatedVisibility(
            visible = editing && !covered,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SettingsTheme(look) {
                AnimatedContent(dragging, transitionSpec = { fadeIn() togetherWith fadeOut() }) { held ->
                    if (held) BinBar(Color(base), overBin) else AddBar(Color(base)) { onNavigate(Route.AddCard()) }
                }
            }
        }
        // An empty dashboard has no page to carry its own way into the settings.
        AnimatedVisibility(
            visible = host != null && !hidden && !editing && !popups && if (empty) !unreadable else !ownSettings,
            enter = fadeIn(Motion.enter()),
            exit = fadeOut(Motion.exit()),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = Spacing.float),
        ) {
            SettingsButton(onClick = openSettings)
        }
        if (!covered && !editing) {
            AnimatedVisibility(
                visible = loginRequired || showOffline,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = Spacing.edge, vertical = Spacing.float),
            ) {
                ConnectionHint(
                    loginRequired = loginRequired,
                    away = away,
                    onRetry = graph.connection::retryNow,
                    onSignIn = { onNavigate(Route.Login()) },
                    onAway = { onNavigate(Route.Connection) },
                )
            }
        }
        SettingsTheme(look) {
            Toasts(
                snackbars,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .then(if (editing) Modifier.padding(bottom = Sizes.addRoom) else Modifier),
            )
        }
    }

    val block = chosen?.let { library[it] }
    if (editing && !covered && block != null) {
        SettingsTheme(look) {
            ModuleSheet(
                block = block,
                uses = remember(block.content) { usesOf(graph, block) },
                leads = chosenLeads?.takeIf { it.first == block.id }?.second.orEmpty(),
                onLead = { index ->
                    chosen = null
                    host?.openLead(block.id, index)
                },
                canMoveUp = moveTarget(graph, block.id, up = true) != null,
                canMoveDown = moveTarget(graph, block.id, up = false) != null,
                onEdit = {
                    chosen = null
                    onNavigate(Route.Editor(block.id))
                },
                onAddBelow = {
                    chosen = null
                    onNavigate(Route.AddCard(block.id))
                },
                onRename = {
                    naming = block.id to block.name
                },
                onMove = { up -> moveTarget(graph, block.id, up)?.let { (from, to) -> graph.library.move(BlockKind.MODULE, from, to) } },
                onDuplicate = {
                    chosen = graph.library.duplicate(block.id, resources.getString(R.string.block_copy_name, block.name))?.id
                },
                onHide = {
                    chosen = null
                    graph.library.setEnabled(block.id, false)
                    say(resources.getString(R.string.module_hidden, block.name)) { graph.library.setEnabled(block.id, true) }
                },
                onDelete = {
                    chosen = null
                    removeModule(block.id)
                },
                onDismiss = { chosen = null },
            )
        }
    } else if (chosen != null && block == null && loaded) {
        LaunchedEffect(chosen) { chosen = null }
    }
    naming?.let { (id, name) ->
        NameDialog(
            title = stringResource(R.string.block_rename),
            confirm = stringResource(R.string.action_rename),
            initial = name,
            onConfirm = { text ->
                graph.library.rename(id, text)
                naming = null
            },
            onDismiss = { naming = null },
        )
    }
}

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
    away: Boolean,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    onAway: () -> Unit,
) {
    FloatingNote(
        text = stringResource(
            when {
                loginRequired -> R.string.hint_login_required
                away -> R.string.hint_away
                else -> R.string.hint_offline
            },
        ),
        glyph = Icons.Offline,
        // Away from home, or at a home not confirmed yet, the connection settings are where the user can say otherwise.
        onClick = when {
            loginRequired -> onSignIn
            away -> onAway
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
 * What the app says about a page's [problem], in the words that [string] looks up by their resource and arguments. A
 * page may report anything, also in the app's own wording, so the text is marked as the dashboard's, and what the page
 * wrote is kept to one short line.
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

/**
 * Text that a page wrote, on one line and cut short after [MOST_PAGE_TEXT] characters. Every line break, space and
 * control character becomes a plain space, the same on the phone as in the tests, and the embeddings, overrides and
 * isolates of bidirectional text are dropped, so that what the page wrote cannot turn the app's own words around.
 */
internal fun fromPage(text: String): String {
    val kept = StringBuilder()
    for (char in text) {
        if (char in '\u202A'..'\u202E' || char in '\u2066'..'\u2069') continue
        val plain = if (char.isWhitespace() || char.isISOControl()) ' ' else char
        if (plain == ' ' && (kept.isEmpty() || kept.last() == ' ')) continue
        kept.append(plain)
        // A page may send a long text; what follows once it has to be cut no longer matters.
        if (plain != ' ' && kept.length > MOST_PAGE_TEXT) break
    }
    val line = kept.toString().trimEnd()
    if (line.length <= MOST_PAGE_TEXT) return line
    val cut = line.take(MOST_PAGE_TEXT - 1)
    return (if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut).trimEnd() + "…"
}

/**
 * Shows a page's problem [text] in place of a message without an action. A message with one, such as the Undo of a
 * removed card, is never replaced by what a page reports: the problem waits until it has gone.
 */
internal suspend fun SnackbarHostState.showProblem(text: String) {
    val current = currentSnackbarData
    if (current?.visuals?.actionLabel == null) current?.dismiss()
    showSnackbar(text)
}

/**
 * The cards removed in one session of editing the dashboard. The Undo for the last one brings them all back, so that a
 * page that removes one card after another, one for each touch, cannot leave all but the last beyond undoing.
 */
internal class RecentRemovals {
    private var removed: List<LibraryStore.Removed> = emptyList()

    /** Adds [one] and returns all that its Undo brings back, in the order they were removed. */
    fun add(one: LibraryStore.Removed): List<LibraryStore.Removed> = (removed + one).also { removed = it }

    /** An Undo brought [these] back, so that a later Undo leaves them be. */
    fun restored(these: List<LibraryStore.Removed>) {
        removed = removed - these.toSet()
    }

    /** The session ended: a card removed in the next one has an Undo of its own. */
    fun clear() {
        removed = emptyList()
    }
}

/** The insets of [view]'s window as [DashboardScreen] computes them from Compose's, or null before it has any. */
private fun windowInsets(view: View): Insets? {
    val window = ViewCompat.getRootWindowInsets(view) ?: return null
    val density = view.resources.displayMetrics.density
    fun dp(px: Int) = (px / density).roundToInt()
    val safe = window.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
    val gestures = window.getInsets(WindowInsetsCompat.Type.systemGestures())
    return Insets(
        top = dp(safe.top),
        right = dp(safe.right),
        bottom = dp(safe.bottom),
        left = dp(safe.left),
        bar = dp(window.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom),
        edgeLeft = dp(gestures.left),
        edgeRight = dp(gestures.right),
    )
}

private fun openWebViewUpdate(context: Context) {
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=com.google.android.webview".toUri())
    try {
        context.startActivity(market)
    } catch (e: ActivityNotFoundException) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=com.google.android.webview".toUri()),
            )
        } catch (e: ActivityNotFoundException) {
            return
        }
    }
}

private const val OFFLINE_HINT_DELAY = 2_000L
private const val PROBLEM_REPEAT = 4_000L
// What a page wrote shows up to this long in a problem, in characters.
private const val MOST_PAGE_TEXT = 100
// Longer than the fade of a screen that opens above the dashboard.
private const val COVER_FADE = Motion.ENTER + 120L
private const val COVERED_REBUILD_WAIT = 750L
private const val BAR_MUTED = 0.55f
// The class or id of a page's own element for the settings.
private const val SETTINGS_MARK = "malu-settings"
// The rooms the page leaves for what floats over it, in CSS pixels, which are as many dp.
private val SETTINGS_ROOM = Sizes.settingsRoom.value.roundToInt()
private val EDIT_ROOM = Sizes.editRoom.value.roundToInt()
private val ADD_ROOM = Sizes.addRoom.value.roundToInt()
