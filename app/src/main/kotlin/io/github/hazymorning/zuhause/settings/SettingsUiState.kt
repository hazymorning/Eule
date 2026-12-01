package io.github.hazymorning.zuhause.settings

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.backdrop.BackdropUiState
import io.github.hazymorning.zuhause.backdrop.backdropUiState
import io.github.hazymorning.zuhause.connectionNotice
import io.github.hazymorning.zuhause.design.component.ConnectionNotice
import io.github.hazymorning.zuhause.haclient.Connection

/** Settings (screens 6): the server's rows and the connection; the update section reads the update's own state. */
data class SettingsUiState(
    val homeName: String,
    /** The address in use without its scheme ("homeassistant.local:8123"); null before the first connection. */
    val address: String?,
    val isAtHome: Boolean,
    val isCleartext: Boolean,
    val connection: SettingsConnection,
    val notice: ConnectionNotice?,
    val backdrop: BackdropUiState,
)

fun settingsUiState(state: AppState): SettingsUiState {
    val active = state.activeAddress
    val address = active?.address
    return SettingsUiState(
        homeName = state.home?.name ?: state.server?.homeName.orEmpty(),
        address = address?.run { origin.substringAfter(SCHEME_END) },
        isAtHome = active?.isInternal == true,
        isCleartext = address?.isHttps == false,
        connection =
        when {
            state.connection == Connection.Connected -> SettingsConnection.Connected
            state.connection == Connection.Starting -> SettingsConnection.Starting
            state.connection == Connection.Offline -> SettingsConnection.Offline
            state.isUnreachable || state.homeOnlyAway -> SettingsConnection.Unreachable
            else -> SettingsConnection.Reconnecting
        },
        notice = state.connectionNotice(),
        backdrop = state.backdropUiState(room = null, seeds = emptyMap()),
    )
}

private const val SCHEME_END = "://"
