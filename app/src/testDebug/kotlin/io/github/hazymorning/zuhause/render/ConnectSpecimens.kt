package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.connect.ConnectDiscovery
import io.github.hazymorning.zuhause.connect.ConnectScreen
import io.github.hazymorning.zuhause.connect.ConnectStep
import io.github.hazymorning.zuhause.connect.ConnectUiState
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.ParsedAddress
import io.github.hazymorning.zuhause.haclient.Server
import io.github.hazymorning.zuhause.haclient.recordedHome
import io.github.hazymorning.zuhause.haclient.withoutRooms
import io.github.hazymorning.zuhause.layout.SelfSetup
import io.github.hazymorning.zuhause.proposal.RoomProposalScreen
import io.github.hazymorning.zuhause.proposal.roomProposalUiState
import io.github.hazymorning.zuhause.setupWords
import io.github.hazymorning.zuhause.withSetupInput
import kotlinx.serialization.json.Json
import java.io.File

// Connect in each of its steps, named after the live home; the room proposal on an instance's recorded home with
// every room taken away, read from the fixtures directory the render task is given (render.fixtures).
val connectSpecimens: List<Specimen> =
    listOf(
        Specimen(name = "connect", states = connectStates()),
        Specimen(name = "proposal", states = proposalStates(), needHome = false),
    )

private fun connectStates(): Map<String, @Composable (Home?) -> Unit> =
    mapOf(
        "permission" to connectState { it.copy(discovery = ConnectDiscovery.NeedsPermission) },
        "looking" to connectState { it.copy(discovery = ConnectDiscovery.Looking) },
        "found" to connectState { it },
        "address" to connectState { it.copy(step = ConnectStep.Address, error = NOT_FOUND) },
        "firstLoad" to connectState { it.copy(step = ConnectStep.FirstLoad, title = it.signInName, firstLoadDone = 1) },
    )

private const val NOT_FOUND = R.string.connect_error_not_found

private fun connectState(change: (ConnectUiState) -> ConnectUiState): @Composable (Home?) -> Unit =
    { home -> Connect(change(connect(home))) }

@Composable
private fun Connect(state: ConnectUiState) {
    ZuhauseTheme {
        ConnectScreen(
            state = state,
            onAskLocalNetwork = {},
            onShow = {},
            onChoose = {},
            onEnter = {},
            onSignIn = {},
            onLeave = { _, _ -> },
        )
    }
}

private fun connect(home: Home?): ConnectUiState {
    val address = (Address.parse("192.168.1.20:8123") as ParsedAddress.Valid).probeOrder.first()
    val name = home?.name ?: "Home"
    val server = Server(id = null, homeName = name, internalAddress = address, externalAddresses = emptyList())
    return ConnectUiState(
        step = ConnectStep.Discovery,
        title = null,
        discovery = ConnectDiscovery.Found,
        servers = listOf(server),
        canDiscover = true,
        request = null,
        signInName = name,
        isPending = false,
        error = null,
        isLocalNetworkDenied = false,
        isSignInAgain = false,
        firstLoadDone = 0,
    )
}

private fun proposalStates(): Map<String, @Composable (Home?) -> Unit> =
    listOf("tidy", "grown").associateWith { instance -> @Composable { _: Home? -> Proposal(instance) } }

@Composable
private fun Proposal(instance: String) {
    val directory = File(System.getProperty("render.fixtures") ?: error("render.fixtures is not set"), instance)
    val home =
        recordedHome { command ->
            withoutRooms(command, Json.parseToJsonElement(File(directory, "$command.json").readText())).toString()
        }
    val words = LocalContext.current.setupWords()
    val state = AppState(isSignedIn = true, home = home).withSetupInput(old = AppState(), words = words)
    val generated = state.copy(generated = SelfSetup.generate(home, checkNotNull(state.setupInput)))
    ZuhauseTheme {
        RoomProposalScreen(
            state = roomProposalUiState(generated) ?: error("no proposal for $instance"),
            onUse = {},
            onSkip = {},
        )
    }
}
