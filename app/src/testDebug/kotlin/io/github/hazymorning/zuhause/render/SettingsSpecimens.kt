package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.ActiveAddress
import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.ParsedAddress
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.updateNotice
import io.github.hazymorning.zuhause.settings.SettingsScreen
import io.github.hazymorning.zuhause.settings.UpdateActions
import io.github.hazymorning.zuhause.settings.settingsUiState
import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.UpdateError
import io.github.hazymorning.zuhause.update.UpdatePhase
import io.github.hazymorning.zuhause.update.UpdateState

// Settings on the live home over a local http address, one state per kind of update row; Home with the update notice.
val settingsSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "settings",
            states =
            mapOf(
                "upToDate" to UpdatePhase.UpToDate,
                "available" to UpdatePhase.Available(NEXT, size = 9_400_000),
                "downloading" to UpdatePhase.Downloading(NEXT, size = 9_400_000, fraction = 0.45f),
                "silent" to UpdatePhase.Ready(NEXT, InstallPath.Silent, isNoticeDue = false),
                "allow" to UpdatePhase.Ready(NEXT, InstallPath.NeedsAllow, isNoticeDue = true),
                "noSpace" to UpdatePhase.Failed(UpdateError.NoSpace),
            ).mapValues { (_, phase) -> { home: Home? -> Settings(appState(checkNotNull(home)).atHome(), phase) } },
        ),
        Specimen(
            name = "homeUpdate",
            states =
            mapOf(
                "notice" to { home: Home? ->
                    val ready = UpdatePhase.Ready(NEXT, InstallPath.SystemDialog, isNoticeDue = true)
                    HomeScreen(
                        state = homeUiState(appState(checkNotNull(home))),
                        onOpenRoom = {},
                        onOpenAllRooms = {},
                        onSend = { _, _, _ -> },
                        updateVersion = updateNotice(UpdateState(CURRENT, ready)),
                    )
                },
            ),
        ),
    )

@Composable
private fun Settings(state: AppState, phase: UpdatePhase) {
    SettingsScreen(
        state = settingsUiState(state),
        update = UpdateState(CURRENT, phase),
        onBack = {},
        onSignOut = {},
        actions = UpdateActions(download = {}, install = {}, allow = {}),
    )
}

private fun AppState.atHome(): AppState {
    val address = (Address.parse(LOCAL_ADDRESS) as ParsedAddress.Valid).probeOrder.first()
    return copy(activeAddress = ActiveAddress(address, isInternal = true))
}

private const val CURRENT = "0.1.0"
private const val NEXT = "0.2.0"
private const val LOCAL_ADDRESS = "http://homeassistant.local:8123"
