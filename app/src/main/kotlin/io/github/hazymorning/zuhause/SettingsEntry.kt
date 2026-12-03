package io.github.hazymorning.zuhause

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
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
import io.github.hazymorning.zuhause.settings.SettingsScreen
import io.github.hazymorning.zuhause.settings.UpdateActions
import io.github.hazymorning.zuhause.settings.settingsUiState

/**
 * Settings on its key. Opening it acknowledges a due update notice (update decision S7). Allow opens Android's
 * "Install unknown apps" page for this app, marked as no user action so that it is not read as a leave (S6). A language
 * or an appearance shows as chosen at once, and the activity follows as soon as its configuration does.
 */
@Composable
fun SettingsEntry(app: App, backStack: NavBackStack<NavKey>) {
    val state by app.state.collectUiState(::settingsUiState)
    val update by app.update.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = checkNotNull(LocalActivity.current)
    val choices = remember(activity) { Choices(activity) }
    val add = rememberAdd(backStack)
    val editMode = LocalEditMode.current
    var language by remember(choices) { mutableStateOf(choices.language) }
    var appearance by remember(choices) { mutableStateOf(choices.appearance) }
    LaunchedEffect(Unit) { app.update.acknowledge() }
    SettingsScreen(
        state = state,
        update = update,
        language = language,
        appearance = appearance,
        onBack = { backStack.remove(SettingsKey) },
        onLanguage = { chosen ->
            if (chosen != language) {
                language = chosen
                choices.choose(chosen, activity)
            }
        },
        onAppearance = { chosen ->
            if (chosen != appearance) {
                appearance = chosen
                choices.choose(chosen, activity)
            }
        },
        onAccent = app::setAccent,
        onEdit = {
            editMode.enter()
            backStack.remove(SettingsKey)
        },
        onLicences = { add(LicencesKey) },
        onSignOut = app::signOut,
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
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
