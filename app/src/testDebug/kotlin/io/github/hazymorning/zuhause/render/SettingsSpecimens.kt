package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.navigation.BottomNavigation
import io.github.hazymorning.zuhause.design.navigation.Dock
import io.github.hazymorning.zuhause.design.navigation.MOST_TABS
import io.github.hazymorning.zuhause.design.navigation.NavigationEdit
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.added
import io.github.hazymorning.zuhause.design.navigation.defaultTabs
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.bundlesUiState
import io.github.hazymorning.zuhause.haclient.ActiveAddress
import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.ParsedAddress
import io.github.hazymorning.zuhause.settings.Appearance
import io.github.hazymorning.zuhause.settings.AppearanceScreen
import io.github.hazymorning.zuhause.settings.Language
import io.github.hazymorning.zuhause.settings.ServerScreen
import io.github.hazymorning.zuhause.settings.SettingsEdit
import io.github.hazymorning.zuhause.settings.SettingsScreen
import io.github.hazymorning.zuhause.settings.UpdateActions
import io.github.hazymorning.zuhause.settings.settingsUiState
import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.UpdateError
import io.github.hazymorning.zuhause.update.UpdatePhase
import io.github.hazymorning.zuhause.update.UpdateState

// Settings on the live home over a local http address, one state per kind of update row; its pages, how the app looks
// with a given accent and with an own one, scrolled down to the ways to pick it, and the home's server; and the bottom
// navigation as edit mode arranges it, with room for another tab and full.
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
            ).mapValues { (_, phase) -> { home: Home? -> Settings(appState(checkNotNull(home)).atHome(), phase) } },
        ),
        Specimen(
            name = "appearance",
            states =
            mapOf(
                "neutral" to { _: Home? -> AppearancePage(Accent.Default) },
                "given" to { _: Home? -> AppearancePage(Accent.fromKey(COPPER)) },
                OWN to { _: Home? -> AppearancePage(Accent.fromKey(OWN_COLOUR)) },
            ),
            scrolls = mapOf(OWN to TO_ACCENT),
            needHome = false,
        ),
        Specimen(
            name = "server",
            states = mapOf("atHome" to { home: Home? -> ServerPage(appState(checkNotNull(home)).atHome()) }),
        ),
        Specimen(
            name = "bottomBar",
            states =
            mapOf(
                "arranged" to { _: Home? -> ArrangedBar(defaultTabs) },
                "full" to { _: Home? -> ArrangedBar(defaultTabs.added(ShownTab(Tab.Search))) },
            ),
            needHome = false,
        ),
    )

// The bottom navigation as edit mode arranges it, at the foot of the page: [tabs] on their tiles, and the plus after
// them while they leave room.
@Composable
private fun ArrangedBar(tabs: List<ShownTab>) {
    ZuhauseTheme {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Dock {
                BottomNavigation(
                    tabs = tabs,
                    selected = Tab.Home.name,
                    onSelect = {},
                    edit =
                    NavigationEdit(onOpen = {}, onMove = { _, _, _ -> }, onAdd = {}.takeIf { tabs.size < MOST_TABS }),
                )
            }
        }
    }
}

// Settings as the bottom navigation's last tab, under the dock as the app shows it.
@Composable
private fun Settings(state: AppState, phase: UpdatePhase) {
    Shell(state = state, tab = Tab.Settings) { padding ->
        SettingsScreen(
            state = settingsUiState(state),
            edit = SettingsEdit(suggested = bundlesUiState(state).suggested.size),
            update = UpdateState(CURRENT, phase),
            appearance = Appearance.System,
            actions = UpdateActions(fetch = {}, install = {}, allow = {}),
            contentPadding = padding,
        )
    }
}

// How the app looks, on its page, in [accent].
@Composable
private fun AppearancePage(accent: Accent) {
    ZuhauseTheme(accent = accent) {
        AppearanceScreen(
            appearance = Appearance.System,
            accent = accent,
            language = Language.System,
            onAppearance = {},
            onAccent = {},
            onLanguage = {},
            contentPadding = PaddingValues(),
        )
    }
}

// The home's server on its page.
@Composable
private fun ServerPage(state: AppState) {
    ZuhauseTheme {
        ServerScreen(state = settingsUiState(state), onSignOut = {}, contentPadding = PaddingValues())
    }
}

private fun AppState.atHome(): AppState {
    val address = (Address.parse(LOCAL_ADDRESS) as ParsedAddress.Valid).probeOrder.first()
    return copy(activeAddress = ActiveAddress(address, isInternal = true))
}

private const val CURRENT = "0.1.0"
private const val OWN = "own"
private const val COPPER = "#B45922"
private const val OWN_COLOUR = "#3A6F8F"

// How far the own accent's state scrolls the page, in dp: down to the ways to pick the colour.
private const val TO_ACCENT = 260f
private const val NEXT = "0.2.0"
private const val LOCAL_ADDRESS = "http://homeassistant.local:8123"
