package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.haclient.ActiveAddress
import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.ParsedAddress
import io.github.hazymorning.zuhause.settings.Appearance
import io.github.hazymorning.zuhause.settings.Language
import io.github.hazymorning.zuhause.settings.SettingsScreen
import io.github.hazymorning.zuhause.settings.UpdateActions
import io.github.hazymorning.zuhause.settings.settingsUiState
import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.UpdateError
import io.github.hazymorning.zuhause.update.UpdatePhase
import io.github.hazymorning.zuhause.update.UpdateState

// Settings on the live home over a local http address, one state per kind of update row, and once in the clay accent.
val settingsSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "settings",
            states =
            mapOf(
                "upToDate" to UpdatePhase.UpToDate,
                "checking" to UpdatePhase.Checking,
                "available" to UpdatePhase.Available(NEXT, size = 9_400_000),
                "downloading" to UpdatePhase.Downloading(NEXT, size = 9_400_000, fraction = 0.45f),
                "silent" to UpdatePhase.Ready(NEXT, InstallPath.Silent, isNoticeDue = false),
                "allow" to UpdatePhase.Ready(NEXT, InstallPath.NeedsAllow, isNoticeDue = true),
                "installing" to UpdatePhase.Installing(NEXT),
                "noSpace" to UpdatePhase.Failed(UpdateError.NoSpace),
                CLAY to UpdatePhase.UpToDate,
            ).mapValues { (key, phase) ->
                val accent = if (key == CLAY) Accent.ClayOchre else Accent.NordicMoss
                { home: Home? -> Settings(appState(checkNotNull(home)).atHome(), phase, accent) }
            },
        ),
    )

@Composable
private fun Settings(state: AppState, phase: UpdatePhase, accent: Accent) {
    ZuhauseTheme(accent = accent) {
        SettingsScreen(
            state = settingsUiState(state).copy(accent = accent),
            update = UpdateState(CURRENT, phase),
            language = Language.System,
            appearance = Appearance.System,
            onBack = {},
            onLanguage = {},
            onAppearance = {},
            onAccent = {},
            onEdit = {},
            onLicences = {},
            onSignOut = {},
            actions = UpdateActions(fetch = {}, install = {}, allow = {}),
            contentPadding = PaddingValues(),
        )
    }
}

private fun AppState.atHome(): AppState {
    val address = (Address.parse(LOCAL_ADDRESS) as ParsedAddress.Valid).probeOrder.first()
    return copy(activeAddress = ActiveAddress(address, isInternal = true))
}

private const val CURRENT = "0.1.0"
private const val CLAY = "clay"
private const val NEXT = "0.2.0"
private const val LOCAL_ADDRESS = "http://homeassistant.local:8123"
