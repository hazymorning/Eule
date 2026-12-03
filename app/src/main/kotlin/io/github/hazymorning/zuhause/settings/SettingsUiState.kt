package io.github.hazymorning.zuhause.settings

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.accent
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.tabs

/**
 * Settings (light-phone6): the home and its connection, the accent and the bottom navigation's tabs as arranged; the
 * update row reads the update's state.
 */
data class SettingsUiState(
    val homeName: String,
    /** The address in use without its scheme ("homeassistant.local:8123"); null before the first connection. */
    val address: String?,
    val isAtHome: Boolean,
    val isCleartext: Boolean,
    val connection: SettingsConnection,
    val accent: Accent,
    val tabs: List<ShownTab>,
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
        accent = state.accent,
        tabs = state.tabs,
    )
}

private const val SCHEME_END = "://"
