package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URLDecoder
import javax.net.SocketFactory
import kotlin.time.Duration.Companion.seconds

/**
 * A client for a server on this machine, signed in through the same `/auth/authorize` request the sign-in page
 * makes, with [username] and [password] given to Home Assistant's login flow in place of a person at the web
 * view. For the live check and the render harness; never shipped.
 */
public suspend fun signedInClient(
    address: String,
    username: String,
    password: String,
    scope: CoroutineScope,
): HomeAssistantClient {
    val client = machineClient(scope)
    val checked = client.check(Address.parse(address) as ParsedAddress.Valid)
    check(checked is CheckResult.HomeAssistant) { "No Home Assistant at $address: $checked" }
    val request = checkNotNull(client.signInRequest(checked.address)) { "No route to $address" }
    val code = passwordCode(request, username, password)
    val match = request.match(code)
    check(match is RedirectMatch.Code) { "The redirect did not match the request" }
    val error = client.completeSignIn(request, match)
    check(error == null) { "Sign-in failed: ${error?.name.orEmpty()}" }
    return client
}

/** The complete home of a server on this machine, read once; the sign-in is revoked afterwards. */
public suspend fun liveHome(address: String, username: String, password: String): Home {
    val scope = toolScope()
    try {
        val client = signedInClient(address = address, username = username, password = password, scope = scope)
        // The forecasts come by subscription after the first home; a home without weather has none to wait for.
        val withForecast =
            withTimeoutOrNull(forecastWait) {
                client.home.first { home ->
                    home != null && home.weather?.run { daily.isNotEmpty() && hourly.isNotEmpty() } != false
                }
            }
        val home = checkNotNull(withForecast ?: client.home.value)
        client.signOut()
        client.revocations.first { it.isEmpty() }
        return home
    } finally {
        scope.cancel()
    }
}

/** A client on this machine's network, on screen, as a phone on the home Wi-Fi would be. */
public fun machineClient(scope: CoroutineScope, lastKnown: HomeRecord? = null): HomeAssistantClient {
    val route =
        Route(id = 1, kind = RouteKind.Local, socketFactory = SocketFactory.getDefault()) { host ->
            InetAddress.getAllByName(host).toList()
        }
    return HomeAssistantClient(
        lastKnown = lastKnown,
        routes = MutableStateFlow(Routes(local = route, internet = null)),
        announcements = MutableStateFlow(emptyList()),
        localNetworkAllowed = MutableStateFlow(true),
        isStarted = MutableStateFlow(true),
        packageName = "io.github.hazymorning.zuhause",
        errorDuration = 5.seconds,
        scope = scope,
    )
}

@Suppress("InjectDispatcher") // A tool's own scope.
private fun toolScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default)

// The redirect the sign-in page would follow: start the login flow with the request's parameters, then submit
// the account, as Home Assistant's frontend does.
@Suppress("InjectDispatcher") // A tool's blocking requests.
private suspend fun passwordCode(request: SignInRequest, username: String, password: String): String =
    withContext(Dispatchers.IO) {
        val parameters =
            URI(request.pageUri).rawQuery.split('&').associate { parameter ->
                parameter.substringBefore('=') to URLDecoder.decode(parameter.substringAfter('='), "UTF-8")
            }
        val clientId = parameters.getValue(CLIENT_ID)
        val redirect = parameters.getValue("redirect_uri")
        val start =
            mapOf(
                CLIENT_ID to JsonPrimitive(clientId),
                "handler" to JsonArray(listOf(JsonPrimitive("homeassistant"), JsonNull)),
                "redirect_uri" to JsonPrimitive(redirect),
                "code_challenge" to JsonPrimitive(parameters.getValue("code_challenge")),
                "code_challenge_method" to JsonPrimitive("S256"),
            )
        val origin = request.origin.origin
        val flowId = post("$origin/auth/login_flow", JsonObject(start)).text("flow_id")
        val account = mapOf(CLIENT_ID to clientId, "username" to username, "password" to password)
        val result = post("$origin/auth/login_flow/$flowId", JsonObject(account.mapValues { JsonPrimitive(it.value) }))
        "$redirect?code=${result.text("result")}&state=${parameters.getValue("state")}"
    }

private fun post(url: String, body: JsonObject): JsonObject {
    val connection = URI(url).toURL().openConnection() as HttpURLConnection
    connection.requestMethod = "POST"
    connection.doOutput = true
    connection.setRequestProperty("Content-Type", "application/json")
    connection.outputStream.use { it.write(body.toString().toByteArray()) }
    val stream = if (connection.responseCode < BAD_REQUEST) connection.inputStream else connection.errorStream
    return Json.parseToJsonElement(stream.use { it.readBytes() }.decodeToString()).jsonObject
}

private fun JsonObject.text(key: String): String = (get(key) as? JsonPrimitive)?.content ?: error("No $key in $this")

private const val BAD_REQUEST = 400
private const val CLIENT_ID = "client_id"

private val forecastWait = 5.seconds
