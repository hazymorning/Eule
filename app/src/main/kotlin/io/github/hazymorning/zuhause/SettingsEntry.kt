package io.github.hazymorning.zuhause

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.settings.SettingsScreen
import io.github.hazymorning.zuhause.settings.UpdateActions
import io.github.hazymorning.zuhause.settings.settingsUiState

/**
 * Settings on its key. Opening it acknowledges a due update notice (update decision S7). Allow opens Android's
 * "Install unknown apps" page for this app, marked as no user action so that it is not read as a leave (S6).
 */
@Composable
fun SettingsEntry(app: App, backStack: NavBackStack<NavKey>) {
    val state by app.state.collectUiState(::settingsUiState)
    val update by app.update.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) { app.update.acknowledge() }
    SettingsScreen(
        state = state,
        update = update,
        onBack = { backStack.remove(SettingsKey) },
        onAccent = app::setAccent,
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
