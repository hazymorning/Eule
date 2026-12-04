package io.github.hazymorning.zuhause

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.edit.LocalEditMode
import io.github.hazymorning.zuhause.edit.bundlesUiState
import io.github.hazymorning.zuhause.settings.AppearanceScreen
import io.github.hazymorning.zuhause.settings.ServerScreen
import io.github.hazymorning.zuhause.settings.SettingsEdit
import io.github.hazymorning.zuhause.settings.SettingsPages
import io.github.hazymorning.zuhause.settings.SettingsScreen
import io.github.hazymorning.zuhause.settings.UpdateActions
import io.github.hazymorning.zuhause.settings.settingsUiState

/**
 * Settings, the last tab, its content clear of the dock by [padding]. Opening it acknowledges a due update notice
 * (update decision S7). Edit mode, started on its top, turns on for the whole app and leaves Settings for Home. Allow
 * opens Android's "Install unknown apps" page for this app, marked as no user action so that it is not read as a leave
 * (S6). How the app looks, the home's server and the licences open on pages of their own.
 */
@Composable
fun SettingsEntry(app: App, backStack: NavBackStack<NavKey>, padding: PaddingValues) {
    val state by app.state.collectUiState(::settingsUiState)
    val update by app.update.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = checkNotNull(LocalActivity.current)
    val choices = remember(activity) { Choices(activity) }
    val add = rememberAdd(backStack)
    val editMode = LocalEditMode.current
    val bundles by app.state.collectUiState { state ->
        bundlesUiState(state).let { it.suggested.size to it.bundles.size }
    }
    LaunchedEffect(Unit) { app.update.acknowledge() }
    SettingsScreen(
        state = state,
        update = update,
        appearance = choices.appearance,
        edit =
        SettingsEdit(
            suggested = bundles.first,
            bundles = bundles.second,
            onEdit = {
                editMode.enter()
                backStack.remove(SettingsKey)
            },
            onBundles = { add(BundlesKey) },
        ),
        pages =
        SettingsPages(
            onAppearance = { add(AppearanceKey) },
            onServer = { add(ServerKey) },
            onLicences = { add(LicencesKey) },
        ),
        contentPadding = padding,
        actions =
        UpdateActions(
            fetch = app.update::fetch,
            install = app.update::install,
            allow = {
                val page = Uri.fromParts("package", context.packageName, null)
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, page)
                        .addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION),
                )
            },
        ),
    )
}

/**
 * How the app looks, on its page from Settings. A language or a theme shows as chosen at once, and the activity
 * follows as soon as its configuration does; an accent colours the app as it is picked.
 */
@Composable
fun AppearanceEntry(app: App, padding: PaddingValues) {
    val accent by app.state.collectUiState { it.accent }
    val activity = checkNotNull(LocalActivity.current)
    val choices = remember(activity) { Choices(activity) }
    var language by remember(choices) { mutableStateOf(choices.language) }
    var appearance by remember(choices) { mutableStateOf(choices.appearance) }
    AppearanceScreen(
        appearance = appearance,
        accent = accent,
        language = language,
        onAppearance = { chosen ->
            if (chosen != appearance) {
                appearance = chosen
                choices.choose(chosen, activity)
            }
        },
        onAccent = app::setAccent,
        onLanguage = { chosen ->
            if (chosen != language) {
                language = chosen
                choices.choose(chosen, activity)
            }
        },
        contentPadding = padding,
    )
}

/** The home and its server, on their page from Settings, where signing out is. */
@Composable
fun ServerEntry(app: App, padding: PaddingValues) {
    val state by app.state.collectUiState(::settingsUiState)
    ServerScreen(state = state, onSignOut = app::signOut, contentPadding = padding)
}
