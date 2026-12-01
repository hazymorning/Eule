package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.connect.ConnectScreen
import io.github.hazymorning.zuhause.connect.ConnectStep
import io.github.hazymorning.zuhause.connect.ConnectUiState
import io.github.hazymorning.zuhause.connect.Search
import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.ParsedAddress
import io.github.hazymorning.zuhause.haclient.Server

// Connect in each of its steps, named after the live home.
val connectSpecimens: List<Specimen> = listOf(Specimen(name = "connect", states = connectStates()))

private fun connectStates(): Map<String, @Composable (Home?) -> Unit> =
    mapOf(
        "permission" to connectState { it.copy(search = Search.NeedsPermission) },
        "looking" to connectState { it.copy(search = Search.Looking) },
        "found" to connectState { it },
        "address" to connectState { it.copy(step = ConnectStep.Address, error = NOT_FOUND) },
        "firstLoad" to connectState { it.copy(step = ConnectStep.FirstLoad, title = it.signInName, firstLoadDone = 1) },
    )

private const val NOT_FOUND = R.string.connect_error_not_found

private fun connectState(change: (ConnectUiState) -> ConnectUiState): @Composable (Home?) -> Unit =
    { home -> Connect(change(connect(home))) }

@Composable
private fun Connect(state: ConnectUiState) {
    ConnectScreen(
        state = state,
        onSearch = {},
        onShow = {},
        onChoose = {},
        onEnter = {},
        onSignIn = {},
        onLeave = { _, _ -> },
    )
}

private fun connect(home: Home?): ConnectUiState {
    val address = (Address.parse("192.168.1.20:8123") as ParsedAddress.Valid).probeOrder.first()
    val name = home?.name ?: "Home"
    val server = Server(id = null, homeName = name, internalAddress = address, externalAddresses = emptyList())
    return ConnectUiState(
        step = ConnectStep.Search,
        title = null,
        search = Search.Found,
        servers = listOf(server),
        canSearch = true,
        request = null,
        signInName = name,
        isPending = false,
        error = null,
        isLocalNetworkDenied = false,
        isSignInAgain = false,
        firstLoadDone = 0,
    )
}
