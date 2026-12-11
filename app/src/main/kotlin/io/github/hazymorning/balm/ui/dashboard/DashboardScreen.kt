package io.github.hazymorning.balm.ui.dashboard

import android.content.ActivityNotFoundException
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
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
import io.github.hazymorning.balm.ha.ConnectionStatus
import io.github.hazymorning.balm.ui.Route
import io.github.hazymorning.balm.ui.Snackbars
import io.github.hazymorning.balm.ui.StateMessage
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import io.github.hazymorning.balm.web.Insets
import io.github.hazymorning.balm.web.PageBuilder
import io.github.hazymorning.balm.web.PageHost
import io.github.hazymorning.balm.web.PageProblem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The start screen: the user's own page, edge to edge, with a way into the settings and a quiet connection hint. */
@Composable
fun DashboardScreen(
    graph: AppGraph,
    covered: Boolean,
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

    val hostScope = remember(generation) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val host = remember(generation) {
        PageHost.create(context, graph, hostScope, object : PageHost.Listener {
            override fun onReady(background: Int?) {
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
    )
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val empty = loaded && library.enabled(BlockKind.MODULE).isEmpty()

    LaunchedEffect(host, library, covered, language, loaded) {
        // While a screen covers the dashboard, edits pile up; the page is rebuilt once it is visible again.
        if (host != null && !covered && loaded) {
            host.show(PageBuilder.dashboard(library, graph.entities.snapshot.value, insets, language))
        }
    }
    LaunchedEffect(host, insets) { host?.setInsets(insets) }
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

    val talkBack = touchExploration()
    val full = with(density) { SettingsBandHeight.toPx() }
    val quick = with(density) { QUICK_FLING.toPx() }
    var shown by remember { mutableFloatStateOf(0f) }
    var settle by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(talkBack, covered, full) {
        settle?.cancel()
        shown = if (talkBack && !covered) full else 0f
    }
    val pull = remember(full, quick) {
        object : Pull {
            override val shown: Float get() = shown

            override fun drag(by: Float) {
                settle?.cancel()
                shown = (shown + by).coerceIn(0f, full)
            }

            override fun release(velocity: Float) {
                val target = when {
                    velocity > quick -> full
                    velocity < -quick -> 0f
                    shown > full / 2 -> full
                    else -> 0f
                }
                settle?.cancel()
                settle = uiScope.launch { animate(shown, target) { value, _ -> shown = value } }
            }
        }
    }
    val settingsFound = graph.settings.settings.collectAsStateWithLifecycle().value.settingsFound
    val openSettings = {
        graph.settings.update { it.copy(settingsFound = true) }
        onNavigate(Route.Settings)
    }
    val palette = BalmTheme.palette
    val base = pageColor ?: palette.canvas.toArgb()
    val lightPage = ColorUtils.calculateLuminance(base) > 0.5
    val bandColor = Color(ColorUtils.blendARGB(base, android.graphics.Color.BLACK, if (lightPage) BAND_SHADE_LIGHT else BAND_SHADE_DARK))
    val bandInk = Color(ColorUtils.blendARGB(base, if (lightPage) android.graphics.Color.BLACK else android.graphics.Color.WHITE, BAND_INK))
    val dashboardShown = host != null && !covered && !empty

    Box(Modifier.fillMaxSize()) {
        if (host != null) {
            val description = stringResource(R.string.dashboard_description)
            key(host) {
                AndroidView(
                    factory = { context ->
                        PullFrame(context, pull).apply {
                            val page = host.webView
                            (page.parent as? ViewGroup)?.removeView(page)
                            addView(page, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        // With TalkBack the band stays open above the page, which cannot be pulled then.
                        .then(if (talkBack) Modifier.padding(top = SettingsBandHeight) else Modifier.graphicsLayer { translationY = shown })
                        .semantics { contentDescription = description },
                    update = { it.visibility = if (covered || empty) View.INVISIBLE else View.VISIBLE },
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
                action = stringResource(R.string.dashboard_empty_action) to { onNavigate(Route.Blocks(BlockKind.MODULE)) },
                secondary = stringResource(R.string.open_settings) to openSettings,
                modifier = Modifier.testTag("dashboard-empty"),
            )
        }
        if (dashboardShown) {
            SettingsBand({ shown }, full, insets.top.dp, bandColor, bandInk, openSettings)
        }
        if (!covered) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = Space.l, vertical = Space.m)
                    .graphicsLayer {
                        translationY = if (talkBack) 0f else shown
                        alpha = if (talkBack) 1f else 1f - (shown / full).coerceIn(0f, 1f)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                AnimatedVisibility(visible = dashboardShown && !settingsFound && !talkBack, enter = fadeIn(), exit = fadeOut()) {
                    PullHint(onClick = openSettings)
                }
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
        Snackbars(snackbars, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = SNACKBAR_LIFT))
    }
}

/** Until the band behind the dashboard was used once, this says where the settings are. */
@Composable
private fun PullHint(onClick: () -> Unit) {
    val palette = BalmTheme.palette
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.raised,
        contentColor = palette.inkMuted,
        shadowElevation = if (palette.isDark) 0.dp else 3.dp,
        modifier = Modifier.heightIn(min = 48.dp).testTag("settings-hint"),
    ) {
        Row(
            Modifier.padding(horizontal = Space.l + Space.xs, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s + Space.xs),
        ) {
            Icon(Icons.PullDown, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.settings_pull_hint), style = MaterialTheme.typography.labelLarge)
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
private val QUICK_FLING = 400.dp
// Above a menu bar at the page's bottom.
private val SNACKBAR_LIFT = 104.dp
// The band is a little darker than the page; on a dark page it takes more to show at all.
private const val BAND_SHADE_LIGHT = 0.06f
private const val BAND_SHADE_DARK = 0.3f
private const val BAND_INK = 0.62f
