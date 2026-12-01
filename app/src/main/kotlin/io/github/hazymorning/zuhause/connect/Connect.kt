package io.github.hazymorning.zuhause.connect

import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.CheckResult
import io.github.hazymorning.zuhause.haclient.ParsedAddress
import io.github.hazymorning.zuhause.haclient.RedirectMatch
import io.github.hazymorning.zuhause.haclient.Routes
import io.github.hazymorning.zuhause.haclient.Server
import io.github.hazymorning.zuhause.haclient.SignInError
import io.github.hazymorning.zuhause.haclient.SignInRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Sign-in and connection (sign-in decision S2 to S5): finds the servers, checks an entered address, holds the sign-in
 * page's request and hands the code to the client. A successful sign-in reaches [io.github.hazymorning.zuhause.App]
 * through the client's sign-in, never through Connect.
 */
@Suppress("LongParameterList") // The client functions it calls and the inputs it reads, as the architecture says.
class Connect(
    servers: StateFlow<List<Server>>,
    routes: StateFlow<Routes>,
    private val localNetworkAllowed: MutableStateFlow<Boolean>,
    private val shown: MutableStateFlow<Boolean>,
    private val check: suspend (ParsedAddress.Valid) -> CheckResult,
    private val requestFor: suspend (Server) -> SignInRequest?,
    private val requestAt: suspend (Address) -> SignInRequest?,
    private val completeSignIn: suspend (SignInRequest, RedirectMatch.Code) -> SignInError?,
    private val scope: CoroutineScope,
) {
    private val own = MutableStateFlow(ConnectState())
    private var work: Job? = null
    private var isSignedIn = false

    val state: StateFlow<ConnectState> =
        combine(
            flow = own,
            flow2 = servers,
            flow3 = routes,
            flow4 = localNetworkAllowed,
        ) { connect, found, routes, isAllowed ->
            connect.copy(
                servers = found,
                hasNetwork = routes.local != null || routes.internet != null,
                isLocalNetworkAllowed = isAllowed,
            )
        }.stateIn(scope, SharingStarted.Eagerly, ConnectState())

    /** Connect is on screen: discovery runs. Shown again after a finished sign-in, it starts afresh. */
    fun startDiscovery() {
        if (isSignedIn) {
            isSignedIn = false
            own.value = ConnectState()
        }
        shown.value = true
    }

    fun stopDiscovery() {
        shown.value = false
    }

    /** Opens the sign-in page of a server discovery found, or of the server whose sign-in Home Assistant ended. */
    fun choose(server: Server) {
        own.update { it.copy(server = server, address = null) }
        load(isFirst = true)
    }

    /** Checks an entered address and opens its sign-in page. */
    fun enter(text: String) {
        when (val parsed = Address.parse(text)) {
            ParsedAddress.Invalid -> {
                own.update { it.copy(error = SignInError.NotFound) }
            }

            ParsedAddress.NeedsHttps -> {
                own.update { it.copy(error = SignInError.NeedsHttps) }
            }

            is ParsedAddress.Valid -> {
                own.update { it.copy(isPending = true, error = null, isWebViewMissing = false) }
                work?.cancel()
                work =
                    scope.launch {
                        when (val result = check(parsed)) {
                            is CheckResult.Failed -> {
                                own.update { it.copy(isPending = false, error = result.error) }
                            }

                            is CheckResult.HomeAssistant -> {
                                own.update { it.copy(server = null, address = result.address) }
                                load(isFirst = true)
                            }
                        }
                    }
            }
        }
    }

    /** A page load the sign-in page made: the code ends the page, our redirect for another request loads a new one. */
    fun signIn(match: RedirectMatch) {
        when (match) {
            is RedirectMatch.Code -> finish(match)
            RedirectMatch.StateMismatch -> load(isFirst = false)
            RedirectMatch.None -> Unit
        }
    }

    /** Shows discovery or the address field. */
    fun show(step: ConnectStep) {
        own.update { it.copy(step = step, error = null, isWebViewMissing = false) }
    }

    /** Leaves the sign-in page: the user went back, the page failed with [error], or there is no web view. */
    fun leave(error: SignInError?, isWebViewMissing: Boolean = false) {
        own.update { current ->
            val step = if (current.address != null) ConnectStep.Address else ConnectStep.Discovery
            current.copy(
                step = step,
                request = null,
                isPending = false,
                error = error,
                isWebViewMissing = isWebViewMissing,
            )
        }
    }

    /** The answer to the local network request: discovery may run, or only an address outside the home works. */
    fun allowLocalNetwork(isGranted: Boolean) {
        localNetworkAllowed.value = isGranted
        if (!isGranted) own.update { it.copy(step = ConnectStep.Address, isLocalNetworkDenied = true) }
    }

    // A new request for what is signed in to; every load has its own state and verifier (sign-in amendments).
    private fun load(isFirst: Boolean) {
        val current = own.value
        own.update { it.copy(isPending = isFirst, error = null, isWebViewMissing = false) }
        work?.cancel()
        work =
            scope.launch {
                val request = current.server?.let { requestFor(it) } ?: current.address?.let { requestAt(it) }
                if (request == null) {
                    leave(SignInError.NotFound)
                } else {
                    own.update { it.copy(step = ConnectStep.SignIn, request = request, isPending = false) }
                }
            }
    }

    private fun finish(code: RedirectMatch.Code) {
        val request = own.value.request ?: return
        own.update { it.copy(step = ConnectStep.FirstLoad, request = null) }
        work?.cancel()
        work =
            scope.launch {
                val error = completeSignIn(request, code)
                if (error == null) isSignedIn = true else leave(error)
            }
    }
}
