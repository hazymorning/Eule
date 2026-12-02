package io.github.hazymorning.zuhause.shortcut

import android.content.Intent
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.lights.lightsUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * The launcher's shortcuts to the home: offered as the home is while the app is started, and a tapped one run once the
 * home is live, as a use like a tap in the app. One the home no longer has runs nothing.
 */
class Shortcuts(
    private val launcher: LauncherShortcuts,
    private val state: StateFlow<AppState>,
    private val started: StateFlow<Boolean>,
    private val locale: () -> Locale,
    private val send: (Command, List<LayoutKey>) -> Unit,
) {
    private val tapped = MutableStateFlow<String?>(null)

    /** The app was opened with [intent]: when a shortcut of the launcher opened it, that shortcut runs. */
    fun openedWith(intent: Intent) {
        launcher.tapped(intent)?.let { tapped.value = it }
    }

    /** Offers the shortcuts and runs the tapped ones from now on, in [scope]. */
    fun follow(scope: CoroutineScope) {
        scope.launch {
            combine(flow = started, flow2 = state) { isShown, current -> current.takeIf { isShown && it.isRestored } }
                .filterNotNull()
                .map { shortcutsOf(it) to locale() }
                .distinctUntilChanged()
                .collect { (shortcuts, language) -> launcher.show(shortcuts, language) }
        }
        scope.launch {
            tapped.filterNotNull().collectLatest { id ->
                val live = withTimeoutOrNull(Timing.shortcutWait) { state.first { it.isLive } }
                tapped.value = null
                if (live != null) run(id, live)
            }
        }
    }

    private fun run(id: String, live: AppState) {
        when (val shortcut = shortcutsOf(live).find { it.id == id }) {
            Shortcut.LightsOff -> {
                val on = lightsUiState(live).lightsOn
                if (on.isNotEmpty()) send(Command.TurnOff(on.flatMap { it.controls }), on.flatMap { it.subjects })
            }

            is Shortcut.Run -> {
                send(Command.Run(shortcut.controls), shortcut.subjects)
            }

            null -> {
                return
            }
        }
        launcher.reportUsed(id)
    }
}

private val AppState.isLive: Boolean get() = isSignedIn && connection == Connection.Connected && home != null
