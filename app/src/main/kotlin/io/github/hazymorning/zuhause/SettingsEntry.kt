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
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.settings.AppearanceScreen
import io.github.hazymorning.zuhause.settings.ServerScreen
import io.github.hazymorning.zuhause.settings.SettingsPages
import io.github.hazymorning.zuhause.settings.SettingsScreen
import io.github.hazymorning.zuhause.settings.UpdateActions
import io.github.hazymorning.zuhause.settings.settingsUiState

/**
 * Settings, the last tab, its content clear of the dock by [padding]. Opening it acknowledges a due update notice
 * (update decision S7). Edit mode, started on its top ([onEdit]), turns on for the whole app and leaves Settings for
 * the page it was opened from. Allow opens Android's "Install unknown apps" page for this app, marked as no user
 * action so that it is not read as a leave (S6). How the app looks, the home's server, privacy and the licences open
 * on pages of their own, and so do the blocks that set the app up.
 */
@Composable
fun SettingsEntry(app: App, backStack: NavBackStack<NavKey>, padding: PaddingValues, onEdit: () -> Unit) {
    val state by app.state.collectUiState(::settingsUiState)
    val update by app.update.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = checkNotNull(LocalActivity.current)
    val choices = remember(activity) { Choices(activity) }
    val add = rememberAdd(backStack)
    val blocks = rememberPages(app, backStack)
    LaunchedEffect(Unit) { app.update.acknowledge() }
    SettingsScreen(
        state = state,
        update = update,
        appearance = choices.appearance,
        onEdit = onEdit,
        setUp = features.setUpRows(host = app, pages = blocks),
        pages =
        SettingsPages(
            onAppearance = { add(AppearanceKey) },
            onServer = { add(ServerKey) },
            onPrivacy = { add(PrivacyKey) },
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
 * follows as soon as its configuration does; an accent colours the app as it is picked, and corners shape it once
 * they are let go of. A pull down closes it ([onClose]).
 */
@Composable
fun AppearanceEntry(app: App, padding: PaddingValues, onClose: () -> Unit) {
    val accent by app.state.collectUiState { it.accent }
    val corners by app.state.collectUiState { it.corners }
    val activity = checkNotNull(LocalActivity.current)
    val choices = remember(activity) { Choices(activity) }
    var language by remember(choices) { mutableStateOf(choices.language) }
    var appearance by remember(choices) { mutableStateOf(choices.appearance) }
    AppearanceScreen(
        appearance = appearance,
        accent = accent,
        corners = corners,
        language = language,
        onAppearance = { chosen ->
            if (chosen != appearance) {
                appearance = chosen
                choices.choose(chosen, activity)
            }
        },
        onAccent = app::setAccent,
        onCorners = app::setCorners,
        onLanguage = { chosen ->
            if (chosen != language) {
                language = chosen
                choices.choose(chosen, activity)
            }
        },
        contentPadding = padding,
        onClose = onClose,
    )
}

/** The home and its server, on their page from Settings, where signing out is; a pull down closes it ([onClose]). */
@Composable
fun ServerEntry(app: App, padding: PaddingValues, onClose: () -> Unit) {
    val state by app.state.collectUiState(::settingsUiState)
    ServerScreen(state = state, onSignOut = app::signOut, contentPadding = padding, onClose = onClose)
}
