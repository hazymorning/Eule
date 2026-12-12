package io.github.hazymorning.balm.ui.dashboard

import android.content.ActivityNotFoundException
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.DashboardLook
import io.github.hazymorning.balm.ha.ConnectionStatus
import io.github.hazymorning.balm.ui.Route
import io.github.hazymorning.balm.ui.StateMessage
import io.github.hazymorning.balm.ui.Toasts
import io.github.hazymorning.balm.ui.blocks.NameDialog
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Motion
import io.github.hazymorning.balm.ui.theme.Space
import io.github.hazymorning.balm.web.Insets
import io.github.hazymorning.balm.web.PageBuilder
import io.github.hazymorning.balm.web.PageFonts
import io.github.hazymorning.balm.web.PageHost
import io.github.hazymorning.balm.web.PageProblem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** The start screen: the user's own page, edge to edge, with a way into the settings and a quiet connection hint. */
@Composable
fun DashboardScreen(
    graph: AppGraph,
    covered: Boolean,
    editing: Boolean,
    onEditingChange: (Boolean) -> Unit,
    focus: String?,
    onFocused: () -> Unit,
    onNavigate: (Route) -> Unit,
    onReady: () -> Unit,
    onBackground: (Int?) -> Unit,
) {
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()
    val library by graph.library.library.collectAsStateWithLifecycle()
    val unreadable by graph.library.loadFailed.collectAsStateWithLifecycle()
    // The library and the last known states come from disk; until then there is nothing true to show.
    val loaded by graph.ready.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    val snackbars = remember { SnackbarHostState() }
    val describe = rememberProblemText()
    val readyCallback by rememberUpdatedState(onReady)
    val backgroundCallback by rememberUpdatedState(onBackground)
    var generation by remember { mutableIntStateOf(0) }
    val dark = BalmTheme.palette.isDark
    var pageColor by remember { mutableStateOf(graph.settings.settings.value.dashboardBackground(dark)) }
    var lastProblem by remember { mutableStateOf("" to 0L) }
    // The module whose actions are open while the dashboard is edited.
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf<Pair<String, String>?>(null) }
    // A popup open on the page takes the back key and every drag, also one down from the page's top.
    var popups by remember { mutableStateOf(false) }
    // A view the page went to, such as its lighting, takes the back key next.
    var pageBack by remember { mutableStateOf(false) }
    // A card held while the dashboard is edited, and whether it is over the bin.
    var dragging by remember { mutableStateOf(false) }
    var overBin by remember { mutableStateOf(false) }
    // Whether the page has an element of its own that opens the settings, as the page reported it.
    var reportedOwn by remember(generation) { mutableStateOf<Boolean?>(null) }
    val navigate by rememberUpdatedState(onNavigate)
    val quiet by rememberUpdatedState(editing || covered)
    val resources = LocalResources.current
    val view = LocalView.current
    val removeModule = { id: String ->
        val name = graph.library.library.value[id]?.name.orEmpty()
        val removed = graph.library.delete(id)
        if (removed != null) {
            uiScope.launch {
                snackbars.currentSnackbarData?.dismiss()
                val answer = snackbars.showSnackbar(
                    resources.getString(R.string.block_deleted, name),
                    actionLabel = resources.getString(R.string.action_undo),
                    withDismissAction = false,
                )
                if (answer == SnackbarResult.ActionPerformed) graph.library.restore(removed)
            }
        }
    }

    val hostScope = remember(generation) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val host = remember(generation) {
        PageHost.create(context, graph, hostScope, object : PageHost.Listener {
            override fun onReady(background: Int?) {
                popups = false
                pageColor = background
                backgroundCallback(background)
                readyCallback()
            }

            override fun onProblem(problem: PageProblem) {
                val text = describe(problem)
                val now = System.currentTimeMillis()
                if (lastProblem.first == text && now - lastProblem.second < PROBLEM_REPEAT) return
                lastProblem = text to now
                uiScope.launch {
                    snackbars.currentSnackbarData?.dismiss()
                    snackbars.showSnackbar(text)
                }
            }

            override fun onGone() {
                generation += 1
            }

            override fun onModule(id: String) {
                chosen = id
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
                removeModule(id)
            }

            override fun onSettings() {
                if (!quiet) navigate(Route.Settings)
            }

            override fun onOwnSettings(own: Boolean) {
                reportedOwn = own
            }

            // Only the dashboard's own page dresses the screens above it; what it declares is kept for the next start.
            override fun onLook(look: DashboardLook?, dark: Boolean) {
                graph.settings.update { it.withDashboardLook(look, dark) }
            }
        })
    }
    DisposableEffect(host) {
        onDispose {
            hostScope.cancel()
            host?.destroy()
        }
    }

    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    // The keyboard already shrinks the WebView; as page padding it would count twice.
    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout).exclude(WindowInsets.ime)
    val insets = Insets(
        top = (safe.getTop(density) / density.density).roundToInt(),
        right = (safe.getRight(density, direction) / density.density).roundToInt(),
        bottom = (safe.getBottom(density) / density.density).roundToInt(),
        left = (safe.getLeft(density, direction) / density.density).roundToInt(),
        bar = (WindowInsets.tappableElement.getBottom(density) / density.density).roundToInt(),
    )
    // Until the page says so itself, whether it has an element of its own for the settings, read from its blocks.
    val guessedOwn = remember(library) {
        listOf(BlockKind.MODULE, BlockKind.SCRIPT).any { kind -> library.enabled(kind).any { SETTINGS_MARK in it.content } }
    }
    val ownSettings = reportedOwn ?: guessedOwn
    // While the dashboard is edited, the page makes room for the bars above and below it; otherwise, where it has no
    // element of its own for the settings, for the app's button for them at its bottom.
    val pageInsets = when {
        editing -> insets.copy(top = insets.top + EDIT_ROOM, bottom = insets.bottom + ADD_ROOM)
        !ownSettings -> insets.copy(bottom = insets.bottom + SETTINGS_ROOM, room = SETTINGS_ROOM)
        else -> insets
    }
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val empty = loaded && library.enabled(BlockKind.MODULE).isEmpty()

    val fonts by graph.fonts.fonts.collectAsStateWithLifecycle()
    val font = graph.settings.settings.collectAsStateWithLifecycle().value.dashboardFont
    LaunchedEffect(host, library, language, loaded, fonts, font) {
        // Also while a screen covers the dashboard: coming back, the page is ready and does not load before the eyes.
        // A large dashboard takes a moment to write, which the main thread does not wait for.
        if (host != null && loaded) {
            val snapshot = graph.entities.snapshot.value
            val insets = pageInsets
            val page = withContext(Dispatchers.Default) {
                PageBuilder.dashboard(library, snapshot, insets, language, PageFonts(fonts, font))
            }
            host.show(page)
        }
    }
    LaunchedEffect(host, pageInsets) { host?.setInsets(pageInsets) }
    LaunchedEffect(editing) { if (!editing) chosen = null }
    // A card just added shows chosen, with what can be done with it.
    LaunchedEffect(focus, covered) {
        if (focus != null && !covered) {
            chosen = focus
            onFocused()
        }
    }
    LaunchedEffect(host, editing, chosen) { host?.setEditing(editing, chosen) }
    BackHandler(enabled = editing && !covered) { onEditingChange(false) }
    BackHandler(enabled = pageBack && !editing && !covered) { host?.back() }
    // Registered last, so that an open popup closes before the page goes back.
    BackHandler(enabled = popups && !editing && !covered) { host?.closePopups() }
    LaunchedEffect(host == null, empty) { if (host == null || empty) readyCallback() }

    val disconnected = status is ConnectionStatus.Offline || status is ConnectionStatus.Connecting
    var showOffline by remember { mutableStateOf(false) }
    LaunchedEffect(disconnected) {
        if (disconnected) {
            delay(OFFLINE_HINT_DELAY)
            showOffline = true
        } else {
            showOffline = false
        }
    }

    // A screen that opens fades in over the dashboard as it is; only once it covers it whole does the page go out of
    // sight and back to its place, so that nothing jumps under the fade.
    var hidden by remember { mutableStateOf(covered) }
    LaunchedEffect(covered) {
        if (covered) {
            delay(COVER_FADE)
            hidden = true
        } else {
            hidden = false
        }
    }
    val openSettings = { onNavigate(Route.Settings) }
    val palette = BalmTheme.palette
    val base = pageColor ?: palette.canvas.toArgb()
    val lightPage = ColorUtils.calculateLuminance(base) > 0.5
    val barInk = if (lightPage) palette.ink else Color(0xFFE3E3E3)
    val barMuted = Color(ColorUtils.blendARGB(base, if (lightPage) android.graphics.Color.BLACK else android.graphics.Color.WHITE, BAR_MUTED))
    val dashboardShown = host != null && !hidden && !empty

    Box(Modifier.fillMaxSize()) {
        if (host != null) {
            val description = stringResource(R.string.dashboard_description)
            key(host) {
                AndroidView(
                    // In a frame with an id that only the dashboard's page has.
                    factory = { context ->
                        FrameLayout(context).apply {
                            id = R.id.dashboard
                            val page = host.webView
                            (page.parent as? ViewGroup)?.removeView(page)
                            addView(page, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .semantics { contentDescription = description },
                    update = { it.visibility = if (hidden || empty) View.INVISIBLE else View.VISIBLE },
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
                modifier = Modifier.testTag("dashboard-error"),
            )
            empty && unreadable -> StateMessage(
                title = stringResource(R.string.library_unreadable),
                message = stringResource(R.string.library_unreadable_message),
                icon = Icons.Warning,
                action = stringResource(R.string.open_settings) to openSettings,
                secondary = stringResource(R.string.action_dismiss) to graph.library::dismissLoadFailure,
                modifier = Modifier.testTag("dashboard-error"),
            )
            empty -> StateMessage(
                title = stringResource(R.string.dashboard_empty_title),
                message = stringResource(R.string.dashboard_empty_message),
                icon = Icons.Modules,
                action = stringResource(R.string.dashboard_empty_action) to { onNavigate(Route.AddCard()) },
                secondary = stringResource(R.string.open_settings) to openSettings,
                modifier = Modifier.testTag("dashboard-empty"),
            )
        }
        AnimatedVisibility(
            visible = editing && !covered,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            EditBar(Color(base), barInk, barMuted) { onEditingChange(false) }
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
        // Where the page has no element of its own for the settings, a button for them at its bottom, in the middle.
        AnimatedVisibility(
            visible = dashboardShown && !editing && !ownSettings && !popups,
            enter = fadeIn(Motion.enter()),
            exit = fadeOut(Motion.exit()),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = Space.m),
        ) {
            SettingsButton(onClick = openSettings)
        }
        if (!covered && !editing) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = Space.l, vertical = Space.m),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                AnimatedVisibility(
                    visible = status is ConnectionStatus.LoginRequired || showOffline,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    ConnectionHint(
                        status = status,
                        onRetry = graph.connection::retryNow,
                        onSignIn = { onNavigate(Route.Login()) },
                    )
                }
            }
        }
        Toasts(
            snackbars,
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (editing) ADD_ROOM.dp else 0.dp),
        )
    }

    val block = chosen?.let { library[it] }
    if (editing && !covered && block != null) {
        fun say(text: String, undo: () -> Unit) {
            uiScope.launch {
                snackbars.currentSnackbarData?.dismiss()
                val answer = snackbars.showSnackbar(text, actionLabel = resources.getString(R.string.action_undo), withDismissAction = false)
                if (answer == SnackbarResult.ActionPerformed) undo()
            }
        }
        ModuleSheet(
            block = block,
            uses = remember(block.content) { usesOf(graph, block) },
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
    } else if (chosen != null && block == null && loaded) {
        LaunchedEffect(chosen) { chosen = null }
    }
    naming?.let { (id, name) ->
        NameDialog(
            title = stringResource(R.string.block_rename),
            confirm = stringResource(R.string.action_rename),
            value = name,
            onValueChange = { naming = id to it },
            onConfirm = {
                graph.library.rename(id, name.trim())
                naming = null
            },
            onDismiss = { naming = null },
        )
    }
}

/** The app's own way into the settings, for a page that has no element of its own for them. */
@Composable
private fun SettingsButton(onClick: () -> Unit) {
    val palette = BalmTheme.palette
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.raised,
        contentColor = palette.inkMuted,
        shadowElevation = if (palette.isDark) 0.dp else 3.dp,
        modifier = Modifier.size(SETTINGS_BUTTON).testTag("open-settings"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Settings, contentDescription = stringResource(R.string.open_settings), modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ConnectionHint(status: ConnectionStatus, onRetry: () -> Unit, onSignIn: () -> Unit) {
    val palette = BalmTheme.palette
    val loginRequired = status is ConnectionStatus.LoginRequired
    Surface(
        onClick = if (loginRequired) onSignIn else onRetry,
        shape = CircleShape,
        color = palette.raised,
        contentColor = palette.inkMuted,
        shadowElevation = if (palette.isDark) 0.dp else 3.dp,
        modifier = Modifier.heightIn(min = 48.dp).testTag("connection-hint"),
    ) {
        Row(
            Modifier.padding(horizontal = Space.l + Space.xs, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s + Space.xs),
        ) {
            Icon(Icons.Offline, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                stringResource(if (loginRequired) R.string.hint_login_required else R.string.hint_offline),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** The text for a problem a page reported, in the user's language. */
@Composable
fun rememberProblemText(): (PageProblem) -> String {
    val resources = LocalResources.current
    return remember(resources) {
        { problem ->
            when (problem.code) {
                "entity" -> resources.getString(R.string.problem_entity, problem.detail)
                "entity_id" -> resources.getString(R.string.problem_entity_id, problem.detail)
                "unavailable" -> resources.getString(R.string.problem_unavailable, problem.detail)
                "params_json" -> resources.getString(R.string.problem_params_json, problem.detail)
                "params_object" -> resources.getString(R.string.problem_params_object, problem.detail)
                "params_value" -> resources.getString(R.string.problem_params_value, problem.detail)
                "action" -> if (problem.detail.isBlank()) {
                    resources.getString(R.string.problem_action_empty)
                } else {
                    resources.getString(R.string.problem_action, problem.detail)
                }
                "preview" -> resources.getString(R.string.problem_preview, problem.detail)
                "script" -> resources.getString(R.string.problem_script, problem.detail)
                "link" -> resources.getString(R.string.problem_link, problem.detail)
                else -> resources.getString(
                    R.string.problem_failed,
                    problem.detail,
                    problem.message.ifBlank { resources.getString(R.string.problem_no_answer) },
                )
            }
        }
    }
}

private fun openWebViewUpdate(context: android.content.Context) {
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
// Longer than the fade of a screen that opens above the dashboard.
private const val COVER_FADE = Motion.ENTER + 120L
private const val BAR_MUTED = 0.55f
// The class or ID that marks a page's own element for the settings.
private const val SETTINGS_MARK = "balm-settings"
// The app's button for the settings, and the room the page leaves for it at its bottom, in CSS pixels: the button
// and the space below and above it.
private val SETTINGS_BUTTON = 48.dp
private const val SETTINGS_ROOM = 72
// Room for the bar above the page while it is edited, in CSS pixels.
private const val EDIT_ROOM = 84
private const val ADD_ROOM = 88
