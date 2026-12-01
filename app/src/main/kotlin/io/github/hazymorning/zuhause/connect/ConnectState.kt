package io.github.hazymorning.zuhause.connect

import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.Server
import io.github.hazymorning.zuhause.haclient.SignInError
import io.github.hazymorning.zuhause.haclient.SignInRequest

/**
 * Connect's state. [server] or [address] is what the user signs in to; [request] is the page shown while the step is
 * [ConnectStep.SignIn]. [isLocalNetworkDenied] is the permission answered no.
 */
data class ConnectState(
    val step: ConnectStep = ConnectStep.Discovery,
    val servers: List<Server> = emptyList(),
    val hasNetwork: Boolean = true,
    val isLocalNetworkAllowed: Boolean = true,
    val isLocalNetworkDenied: Boolean = false,
    val server: Server? = null,
    val address: Address? = null,
    val request: SignInRequest? = null,
    val isPending: Boolean = false,
    val error: SignInError? = null,
    val isWebViewMissing: Boolean = false,
)
