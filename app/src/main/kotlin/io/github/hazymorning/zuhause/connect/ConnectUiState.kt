package io.github.hazymorning.zuhause.connect

import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.haclient.Server
import io.github.hazymorning.zuhause.haclient.SignInError
import io.github.hazymorning.zuhause.haclient.SignInRequest

/** Connect as drawn. [title] replaces the app's name once the home's name is known, on the first load. */
data class ConnectUiState(
    val step: ConnectStep,
    val title: String?,
    val discovery: ConnectDiscovery,
    val servers: List<Server>,
    val canDiscover: Boolean,
    val request: SignInRequest?,
    val signInName: String,
    val isPending: Boolean,
    @param:StringRes val error: Int?,
    val isLocalNetworkDenied: Boolean,
    val isSignInAgain: Boolean,
    val firstLoadDone: Int,
)

/** [signedOut] is the server whose sign-in Home Assistant ended: it is offered first. */
fun connectUiState(state: AppState, connect: ConnectState, signedOut: Server?): ConnectUiState {
    val isSignedOutFound = signedOut != null && connect.servers.any { it.id != null && it.id == signedOut.id }
    val servers = connect.servers + listOfNotNull(signedOut.takeUnless { isSignedOutFound })
    val discovery =
        when {
            !connect.isLocalNetworkAllowed -> ConnectDiscovery.NeedsPermission
            servers.isNotEmpty() -> ConnectDiscovery.Found
            !connect.hasNetwork -> ConnectDiscovery.NoNetwork
            else -> ConnectDiscovery.Looking
        }
    val firstLoadDone =
        when {
            !state.isSignedIn -> 0
            state.home == null -> 1
            else -> FIRST_LOAD_STEPS.size - 1
        }
    return ConnectUiState(
        step = connect.step,
        title = state.server?.homeName.takeIf { connect.step == ConnectStep.FirstLoad },
        discovery = discovery,
        servers = servers.sortedByDescending { it == signedOut },
        canDiscover = connect.isLocalNetworkAllowed || !connect.isLocalNetworkDenied,
        request = connect.request,
        signInName = connect.server?.homeName ?: connect.address?.host.orEmpty(),
        isPending = connect.isPending,
        error = if (connect.isWebViewMissing) R.string.connect_error_no_web_view else connect.error?.text,
        isLocalNetworkDenied = connect.isLocalNetworkDenied && !connect.isLocalNetworkAllowed,
        isSignInAgain = signedOut != null && connect.step == ConnectStep.Discovery,
        firstLoadDone = firstLoadDone,
    )
}

private val SignInError.text: Int
    get() =
        when (this) {
            SignInError.NotFound -> R.string.connect_error_not_found
            SignInError.NotHomeAssistant -> R.string.connect_error_not_home_assistant
            SignInError.NotSetUp -> R.string.connect_error_not_set_up
            SignInError.NeedsHttps -> R.string.connect_error_needs_https
            SignInError.CertificateNotTrusted -> R.string.connect_error_certificate_not_trusted
            SignInError.NeedsLocalNetwork -> R.string.connect_error_needs_local_network
            SignInError.Refused -> R.string.connect_error_refused
            SignInError.PageFailed -> R.string.connect_error_page_failed
        }

internal val FIRST_LOAD_STEPS =
    listOf(R.string.connect_step_rooms, R.string.connect_step_devices, R.string.connect_step_arranging)
