package io.github.hazymorning.zuhause.haclient

// Temporary probe, run from ha-client/src/test and deleted afterwards (see ../follow-ups.md). It fakes a
// code_format on tidy's lock through the REST state API, sets and clears a default code in the lock's
// registry options, and leaves the instance as it found it.

import io.github.hazymorning.zuhause.haclient.protocol.CallServiceMessage
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Test
import java.io.File
import kotlin.time.Duration.Companion.seconds

class LockCodeProbe {
    private val lock = ControlId("lock.front_door_lock")
    private val token = File("/tmp/home-assistant-instances/tidy.access_token").readText().trim()
    private val http = OkHttpClient()

    private fun rest(method: String, path: String, body: String? = null): String {
        val builder = Request.Builder().url("http://127.0.0.1:8123$path").header("Authorization", "Bearer $token")
        if (body != null) builder.method(method, body.toRequestBody("application/json".toMediaType()))
        return http.newCall(builder.build()).execute().use { "${it.code} ${it.body.string()}" }
    }

    private fun ws(message: String): String {
        val process =
            ProcessBuilder("python3", "home-assistant-instances/instances.py", "ws", "tidy", message)
                .directory(File("/home/user/Eule"))
                .redirectErrorStream(true)
                .start()
        return process.inputStream.bufferedReader().readText().also { process.waitFor() }
    }

    private fun fakeCodeFormat() =
        rest(
            "POST",
            "/api/states/lock.front_door_lock",
            """{"state":"locked","attributes":{"friendly_name":"Front Door Lock","supported_features":1,""" +
                """"code_format":"^\\d{4}$"}}""",
        )

    private suspend fun freshNeedsCode(scope: CoroutineScope): Boolean? {
        val client = signedInClient("http://127.0.0.1:8123", "owner", "owner-test-password", scope)
        val home = withTimeout(30.seconds) { client.home.first { it?.isRunning == true } }
        val value = home?.controls?.get(lock)?.capabilities?.needsCode
        client.signOut()
        return value
    }

    @Test
    fun frame() {
        val call = Command.Unlock(listOf(lock), code = "1234").toCalls(firstKey = 0).single()
        println("PROBE frame: " + protocolJson.encodeToString(CallServiceMessage.serializer(), call.toMessage(7)))
    }

    @Test
    fun probe() =
        runBlocking<Unit> {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                println("PROBE needsCode, no code_format: " + freshNeedsCode(scope))
                println("PROBE set code_format: " + fakeCodeFormat())
                println("PROBE needsCode, code_format: " + freshNeedsCode(scope))
                ws(
                    """{"type":"config/entity_registry/update","entity_id":"lock.front_door_lock",""" +
                        """"options_domain":"lock","options":{"default_code":"1234"}}""",
                )
                println("PROBE set code_format again: " + fakeCodeFormat())
                println("PROBE needsCode, code_format and default_code: " + freshNeedsCode(scope))
                val client = signedInClient("http://127.0.0.1:8123", "owner", "owner-test-password", scope)
                withTimeout(30.seconds) { client.home.first { it?.isRunning == true } }
                client.send(Command.Unlock(listOf(lock), code = "1234"))
                val unlocked =
                    withTimeout(10.seconds) {
                        client.home.first { home ->
                            home?.errors?.isNotEmpty() == true ||
                                (home?.states?.get(lock) as? ControlState.Lock)?.phase == LockPhase.Unlocked
                        }
                    }
                println("PROBE unlock with code: ${unlocked?.states?.get(lock)} errors ${unlocked?.errors}")
                client.send(Command.Lock(listOf(lock), code = "1234"))
                val locked =
                    withTimeout(10.seconds) {
                        client.home.first { home ->
                            home?.errors?.isNotEmpty() == true ||
                                (home?.states?.get(lock) as? ControlState.Lock)?.phase == LockPhase.Locked
                        }
                    }
                println("PROBE lock with code: ${locked?.states?.get(lock)} errors ${locked?.errors}")
                client.signOut()
            } finally {
                // options null removes the lock key altogether; {} would leave "lock": {} behind.
                ws(
                    """{"type":"config/entity_registry/update","entity_id":"lock.front_door_lock",""" +
                        """"options_domain":"lock","options":null}""",
                )
                scope.cancel()
            }
        }
}
