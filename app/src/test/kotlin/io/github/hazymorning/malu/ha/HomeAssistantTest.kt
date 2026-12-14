package io.github.hazymorning.malu.ha

import io.github.hazymorning.malu.FormerName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters

/** Runs against the Home Assistant that testing/home-assistant/start.sh starts, where HA_URL names it. */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class HomeAssistantTest {
    private val url: HttpUrl = (System.getenv("HA_URL") ?: "http://localhost:8123").toHttpUrl()
    private val username = System.getenv("HA_USERNAME") ?: "malu"
    private val password = System.getenv("HA_PASSWORD") ?: "malu-test-password"
    private val http = httpClient()
    private val auth = HaAuth(lazyOf(http))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val light = "light.bed_light"

    @Before
    fun needsHomeAssistant() {
        assumeTrue("no Home Assistant named in HA_URL", System.getenv("HA_URL") != null)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun a_loginFromBeforeTheRenameRenewsForItsOwnClient(): Unit = runBlocking {
        val code = loginCode(FormerName.CLIENT_ID, "${FormerName.CLIENT_ID}auth-callback")
        val form = FormBody.Builder().add("grant_type", "authorization_code").add("code", code).add("client_id", FormerName.CLIENT_ID)
        val request = Request.Builder().url(url.newBuilder().encodedPath("/auth/token").build()).post(form.build()).build()
        val refresh = http.newCall(request).execute().use { HaJson.parseToJsonElement(it.body.string()).jsonObject }
            .getValue("refresh_token").jsonPrimitive.content
        val former = Tokens("", refresh, 0, FormerName.CLIENT_ID)
        assertEquals(200, get("/api/", auth.refresh(url, former).accessToken).first)
        try {
            auth.refresh(url, former.copy(clientId = HaAuth.CLIENT_ID))
            fail("Home Assistant renews a login only for the client it was issued to")
        } catch (expected: AuthRejectedException) {
        }
        auth.revoke(url, refresh)
    }

    @Test
    fun a_loginYieldsTokensThatRenew(): Unit = runBlocking {
        val tokens = auth.exchange(url, loginCode(HaAuth.CLIENT_ID, HaAuth.REDIRECT_URI))
        assertEquals(200, get("/api/", tokens.accessToken).first)

        delay(1_100) // a token minted in the same second as the first one would be identical
        val renewed = auth.refresh(url, tokens)
        assertTrue(renewed.accessToken != tokens.accessToken)
        assertTrue(renewed.expiresAt > System.currentTimeMillis())
        assertEquals(200, get("/api/", renewed.accessToken).first)

        auth.revoke(url, tokens.refreshToken)
        try {
            auth.refresh(url, tokens)
            fail("a revoked refresh token must not renew")
        } catch (expected: AuthRejectedException) {
        }
    }

    @Test
    fun b_stateChangeArrivesThroughTheSubscription(): Unit = runBlocking {
        val (connection, store) = connect()
        // Home Assistant refuses a whole subscription for one malformed ID.
        connection.follow(setOf(light, "sensor.does_not_exist", "sensor.malformed_"))
        val initial = withTimeout(10_000) { store.snapshot.first { it.live && light in it.entities } }
        assertEquals(setOf("sensor.does_not_exist"), initial.missing)

        val next = if (initial.entities.getValue(light).state == "on") "off" else "on"
        service("light", "turn_$next", light)
        val arrived = withTimeout(10_000) { store.snapshot.first { it.entities[light]?.state == next } }
        assertEquals(next, arrived.entities.getValue(light).state)
        if (next == "on") assertTrue(arrived.entities.getValue(light).attributes["brightness"] != null)
    }

    @Test
    fun c_actionSwitches(): Unit = runBlocking {
        val (connection, _) = connect()
        val before = currentState(light)
        // A stale catalog may claim a response where there is none, or the other way round.
        connection.callService(
            "light", "toggle", JsonObject(emptyMap()), buildJsonObject { put("entity_id", light) }, returnResponse = true,
        )
        withTimeout(10_000) {
            while (currentState(light) == before) delay(100)
        }
        val forecast = connection.callService(
            "weather", "get_forecasts", buildJsonObject { put("type", "daily") },
            buildJsonObject { put("entity_id", "weather.demo_weather_south") }, returnResponse = false,
        ) as JsonObject
        assertTrue(forecast.getValue("response").jsonObject.containsKey("weather.demo_weather_south"))
        try {
            connection.callService("light", "does_not_exist", JsonObject(emptyMap()), null)
            fail("an unknown action must fail")
        } catch (expected: HaError) {
            assertEquals("not_found", expected.code)
        }
    }

    @Test
    fun d_reconnectsAfterRestartAndDeliversChangesAgain(): Unit = runBlocking {
        val (connection, store) = connect()
        connection.follow(setOf(light))
        withTimeout(10_000) { store.snapshot.first { it.live && light in it.entities } }

        service("homeassistant", "restart", null)
        withTimeout(60_000) { connection.status.first { it !is ConnectionStatus.Connected } }
        withTimeout(240_000) { connection.status.first { it is ConnectionStatus.Connected } }
        // While Home Assistant starts, it lacks the light and the client keeps the last value.
        val restored = withTimeout(120_000) {
            var state: String? = null
            while (state == null) {
                state = runCatching { currentState(light) }.getOrNull() ?: run { delay(1_000); null }
            }
            state
        }
        withTimeout(60_000) { store.snapshot.first { it.live && it.entities[light]?.state == restored } }

        val next = if (restored == "on") "off" else "on"
        service("light", "turn_$next", light)
        withTimeout(10_000) { store.snapshot.first { it.entities[light]?.state == next } }
    }

    @Test
    fun e_pageReadsAreasThePastAndScenes(): Unit = runBlocking {
        val (connection, _) = connect()
        // An area that Home Assistant creates as it is set up.
        val areas = HomeReads.areas(connection) as JsonArray
        assertTrue(areas.any { it.jsonObject["area_id"]?.jsonPrimitive?.content == "living_room" })

        val next = if (currentState(light) == "on") "off" else "on"
        service("light", "turn_$next", light)
        val past = withTimeout(30_000) {
            var states = emptyList<String>()
            while (next !in states) {
                val history = HomeReads.history(connection, listOf(light), hours = 1) as JsonObject
                states = (history[light] as? JsonArray).orEmpty().map { it.jsonObject.getValue("s").jsonPrimitive.content }
                if (next !in states) delay(500)
            }
            states
        }
        assertTrue(next in past)

        postJson("/api/config/scene/config/malu_reads", buildJsonObject {
            put("name", "Malu reads")
            put("entities", buildJsonObject {
                put(light, buildJsonObject {
                    put("state", "on")
                    put("brightness", 120)
                    put("rgb_color", buildJsonArray { add(JsonPrimitive(255)); add(JsonPrimitive(140)); add(JsonPrimitive(60)) })
                })
            })
        }, operatorToken)
        val settings = HomeReads.scene(http, url, operatorToken, "malu_reads")?.get(light)?.jsonObject
        assertEquals(JsonPrimitive(120), settings?.get("brightness"))
        assertEquals(null, HomeReads.scene(http, url, operatorToken, "malu_no_such_scene"))
    }

    private suspend fun connect(): Pair<HaConnection, EntityStore> {
        val tokens = auth.exchange(url, loginCode(HaAuth.CLIENT_ID, HaAuth.REDIRECT_URI))
        var current = tokens
        val store = EntityStore()
        val connection = HaConnection(
            client = lazyOf(http),
            scope = scope,
            endpoints = { listOf(url) },
            credentials = { base, refresh ->
                if (refresh) current = auth.refresh(base, current)
                current.accessToken
            },
            entities = store,
        )
        connection.start()
        withTimeout(20_000) { connection.status.first { it is ConnectionStatus.Connected } }
        return connection to store
    }

    // The steps the Home Assistant login page takes, to get a code without a browser.
    private fun loginCode(clientId: String, redirectUri: String): String {
        val flow = postJson("/auth/login_flow", buildJsonObject {
            put("client_id", clientId)
            put("handler", buildJsonArray { add(JsonPrimitive("homeassistant")); add(JsonNull) })
            put("redirect_uri", redirectUri)
        }, null)
        val flowId = flow.getValue("flow_id").jsonPrimitive.content
        val done = postJson("/auth/login_flow/$flowId", buildJsonObject {
            put("username", username)
            put("password", password)
            put("client_id", clientId)
        }, null)
        return done.getValue("result").jsonPrimitive.content
    }

    private val operatorToken: String by lazy {
        val code = loginCode("$url", "$url?auth_callback=1")
        val request = Request.Builder()
            .url(url.newBuilder().encodedPath("/auth/token").build())
            .post(FormBody.Builder().add("grant_type", "authorization_code").add("code", code).add("client_id", "$url").build())
            .build()
        http.newCall(request).execute().use { HaJson.parseToJsonElement(it.body.string()).jsonObject }
            .getValue("access_token").jsonPrimitive.content
    }

    /** Changes Home Assistant from outside the connection under test, as another app would. */
    private suspend fun service(domain: String, service: String, entityId: String?) {
        val body = if (entityId == null) JsonObject(emptyMap()) else buildJsonObject { put("entity_id", entityId) }
        withTimeout(120_000) {
            while (true) {
                val sent = runCatching { postJson("/api/services/$domain/$service", body, operatorToken, raw = true) }.isSuccess
                if (sent) break
                delay(1_000)
            }
        }
    }

    private fun currentState(entityId: String): String {
        val (_, body) = get("/api/states/$entityId", operatorToken)
        return HaJson.parseToJsonElement(body).jsonObject.getValue("state").jsonPrimitive.content
    }

    private fun get(path: String, token: String): Pair<Int, String> {
        val request = Request.Builder().url(url.newBuilder().encodedPath(path).build())
            .header("Authorization", "Bearer $token").build()
        return http.newCall(request).execute().use { it.code to it.body.string() }
    }

    private fun postJson(path: String, body: JsonObject, token: String?, raw: Boolean = false): JsonObject {
        val builder = Request.Builder().url(url.newBuilder().encodedPath(path).build())
            .post(body.toString().toRequestBody("application/json".toMediaType()))
        if (token != null) builder.header("Authorization", "Bearer $token")
        http.newCall(builder.build()).execute().use { response ->
            val text = response.body.string()
            check(response.isSuccessful) { "$path: HTTP ${response.code} $text" }
            return if (raw) JsonObject(emptyMap()) else HaJson.parseToJsonElement(text).jsonObject
        }
    }
}
