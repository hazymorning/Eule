package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.BottomBarScreen
import io.github.hazymorning.zuhause.edit.bundlesUiState
import io.github.hazymorning.zuhause.edit.placesToAdd
import io.github.hazymorning.zuhause.haclient.ActiveAddress
import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.ParsedAddress
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.settings.Appearance
import io.github.hazymorning.zuhause.settings.Language
import io.github.hazymorning.zuhause.settings.SettingsEdit
import io.github.hazymorning.zuhause.settings.SettingsScreen
import io.github.hazymorning.zuhause.settings.UpdateActions
import io.github.hazymorning.zuhause.settings.settingsUiState
import io.github.hazymorning.zuhause.tabs
import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.UpdateError
import io.github.hazymorning.zuhause.update.UpdatePhase
import io.github.hazymorning.zuhause.update.UpdateState

// Settings on the live home over a local http address, one state per kind of update row, and once with an own accent,
// copper, scrolled down to the ways to pick it.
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
                OWN to UpdatePhase.UpToDate,
            ).mapValues { (key, phase) ->
                val accent = if (key == OWN) Accent.fromKey(COPPER) else Accent.Default
                { home: Home? -> Settings(appState(checkNotNull(home)).atHome(), phase, accent) }
            },
            scrolls = mapOf(OWN to TO_ACCENT),
        ),
        Specimen(
            name = "bottomBar",
            states = mapOf("default" to { home: Home? -> BottomBar(appState(checkNotNull(home))) }),
        ),
    )

// The bottom menu's page with the tabs a home starts with and every place it could add.
@Composable
private fun BottomBar(state: AppState) {
    val rooms = checkNotNull(state.layout).shownRooms().mapNotNull { room -> room.name?.let { room.id.value to it } }
    ZuhauseTheme {
        BottomBarScreen(
            tabs = state.tabs,
            places = placesToAdd(state.tabs, rooms),
            onBack = {},
            onTap = {},
            onMove = { _, _, _ -> },
            onAdd = {},
            contentPadding = PaddingValues(),
        )
    }
}

// Settings as the bottom navigation's last tab, under the dock as the app shows it.
@Composable
private fun Settings(state: AppState, phase: UpdatePhase, accent: Accent) {
    Shell(state = state, tab = Tab.Settings, accent = accent) { padding ->
        SettingsScreen(
            state = settingsUiState(state).copy(accent = accent),
            edit = SettingsEdit(tabs = state.tabs, suggested = bundlesUiState(state).suggested.size),
            update = UpdateState(CURRENT, phase),
            language = Language.System,
            appearance = Appearance.System,
            onLanguage = {},
            onAppearance = {},
            onAccent = {},
            onLicences = {},
            onSignOut = {},
            actions = UpdateActions(fetch = {}, install = {}, allow = {}),
            contentPadding = padding,
        )
    }
}

private fun AppState.atHome(): AppState {
    val address = (Address.parse(LOCAL_ADDRESS) as ParsedAddress.Valid).probeOrder.first()
    return copy(activeAddress = ActiveAddress(address, isInternal = true))
}

private const val CURRENT = "0.1.0"
private const val OWN = "ownAccent"
private const val COPPER = "#B45922"

// How far the own accent's state scrolls Settings, in dp: down to the accent's tabs.
private const val TO_ACCENT = 470f
private const val NEXT = "0.2.0"
private const val LOCAL_ADDRESS = "http://homeassistant.local:8123"
