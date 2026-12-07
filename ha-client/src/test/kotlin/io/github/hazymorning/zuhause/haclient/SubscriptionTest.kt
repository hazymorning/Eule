package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * What the client follows only while someone listens, on Home Assistant's WebSocket API: the notifications, the
 * issues to repair, what the home keeps for everyone; and who is signed in.
 */
class SubscriptionTest {
    private val server = FakeServer()
    private val job = SupervisorJob()

    @Suppress("InjectDispatcher") // The threads App's scope gives the client.
    private val client = machineClient(CoroutineScope(job + Dispatchers.Default))

    @After
    fun close() {
        runBlocking { job.cancelAndJoin() }
        server.close()
    }

    @Test
    fun `notifications come at once and follow each change, the newest last, until nobody listens`() =
        connected {
            server.notifications = """{"a": ${note("a", "Backup")}, "b": ${note("b", "New device")}}"""
            val seen = Channel<List<Notification>>(Channel.UNLIMITED)
            val listening = launch { client.notifications.collect { seen.send(it) } }
            assertEquals(emptyList<Notification>(), seen.receive())
            val first = seen.receive()
            assertEquals(listOf("a", "b"), first.map { it.id })
            assertEquals(Instant.parse("2026-12-07T08:00:00Z"), first.first().createdAt)
            val subscription = server.idOf { it.type == NOTIFICATIONS }
            server.send(subscription, """{"type": "updated", "notifications": {"a": ${note("a", "Backup done")}}}""")
            assertEquals(listOf("b" to "New device", "a" to "Backup done"), seen.receive().map { it.id to it.title })
            server.send(subscription, """{"type": "removed", "notifications": {"b": ${note("b", "New device")}}}""")
            assertEquals(listOf("a"), seen.receive().map { it.id })
            listening.cancelAndJoin()
            server.await { it.type == "unsubscribe_events" && it.number("subscription") == subscription }
        }

    @Test
    fun `a notification is dismissed for everyone by its id alone`() =
        connected {
            val note = Notification(id = "a", title = null, message = "", createdAt = Instant.EPOCH)
            assertTrue(client.dismiss(note))
            val call = server.received.last { it.type == "call_service" }
            assertEquals(listOf("persistent_notification", "dismiss"), listOf("domain", "service").map(call::text))
            assertEquals("a", call.getValue("service_data").jsonObject.text("notification_id"))
            assertFalse("target" in call)
        }

    @Test
    fun `repairs come titled in the language asked for, the ignored left out, and anew after a change`() =
        connected {
            server.issues =
                "[${issue("mqtt", "deprecated_yaml", placeholders = """{"integration": "MQTT"}""")}," +
                "${issue("hue", "old_bridge", ignored = true)}]"
            server.translations["issues"] =
                """{"component.mqtt.issues.deprecated_yaml.title": "{integration} in YAML wird entfernt"}"""
            server.translations["title"] = """{"component.mqtt.title": "MQTT"}"""
            val seen = Channel<List<Repair>>(Channel.UNLIMITED)
            val listening = launch { client.repairs(language = "de").collect { seen.send(it) } }
            val yaml =
                Repair(
                    domain = "mqtt",
                    id = "deprecated_yaml",
                    severity = RepairSeverity.Warning,
                    title = "MQTT in YAML wird entfernt",
                    integration = "MQTT",
                    breaksIn = "2027.6.0",
                    createdAt = Instant.parse("2026-12-07T08:00:00Z"),
                )
            assertEquals(listOf(yaml), seen.receive())
            val asked = server.received.filter { it.type == TRANSLATIONS }
            assertEquals(listOf("issues", "title"), asked.map { it.text("category") })
            assertTrue(asked.all { it.text("language") == "de" })
            server.issues = "[${issue("zwave_js", "dead_node", severity = "critical")}]"
            val changes = server.idOf { it.type == "subscribe_events" && it.text("event_type") == ISSUES_UPDATED }
            server.send(changes, """{"event_type": "$ISSUES_UPDATED", "data": {"action": "create"}}""")
            val node = seen.receive().single()
            assertEquals(listOf("Dead node", ""), listOf(node.title, node.integration))
            assertEquals(RepairSeverity.Critical, node.severity)
            assertTrue(client.ignore(node))
            val ignored = server.received.last { it.type == "repairs/ignore_issue" }
            assertEquals(
                listOf("zwave_js", "dead_node", "true"),
                listOf("domain", "issue_id", "ignore").map(ignored::text),
            )
            listening.cancelAndJoin()
        }

    @Test
    fun `what the home keeps for everyone comes at once and on each change, and only an administrator changes it`() =
        connected {
            val seen = Channel<JsonElement?>(Channel.UNLIMITED)
            val listening = launch { client.systemData(KEY).collect { seen.send(it) } }
            assertNull(seen.receive())
            val kept = JsonObject(mapOf("updates" to JsonPrimitive("everyone")))
            assertTrue(client.setSystemData(KEY, kept))
            assertEquals(kept, seen.receive())
            server.isAdmin = false
            assertFalse(client.setSystemData(KEY, JsonObject(emptyMap())))
            listening.cancelAndJoin()
        }

    @Test
    fun `what the home keeps for the user alone comes at once and on each change, and any user changes it`() =
        connected {
            server.isAdmin = false
            val seen = Channel<JsonElement?>(Channel.UNLIMITED)
            val listening = launch { client.userData(KEY).collect { seen.send(it) } }
            assertNull(seen.receive())
            val kept = JsonObject(mapOf("updates" to JsonPrimitive(false)))
            assertTrue(client.setUserData(KEY, kept))
            assertEquals(kept, seen.receive())
            assertEquals(kept.toString(), server.userData[KEY])
            assertNull(server.systemData[KEY])
            listening.cancelAndJoin()
        }

    @Test
    fun `a home that keeps nothing for its users tells that nothing is kept`() =
        connected {
            server.keepsData = false
            assertNull(client.systemData(KEY).first())
            assertNull(client.userData(KEY).first())
        }

    @Test
    fun `who is signed in comes with whether they are an administrator, asked or followed`() =
        connected {
            val tester = User(id = "user", name = "Tester", isAdmin = true)
            assertEquals(tester, client.user())
            assertEquals(tester, client.signedIn.first())
        }

    @Test
    fun `an update is installed or skipped by its entity`() =
        connected {
            val update =
                PendingUpdate(
                    id = ControlId("update.floor_lamp_firmware"),
                    title = null,
                    name = "Floor Lamp Firmware",
                    installed = "1.122.2",
                    latest = "1.123.0",
                    isInstalling = false,
                    progress = null,
                    canInstall = true,
                    installsItself = false,
                    device = null,
                    changedAt = null,
                )
            assertTrue(client.install(update))
            assertTrue(client.skip(update))
            val calls = server.received.filter { it.type == "call_service" }.takeLast(2)
            assertEquals(listOf("install", "skip"), calls.map { it.text("service") })
            assertTrue(calls.all { it.text("domain") == "update" })
            val targets = calls.map { it.getValue("target").jsonObject.getValue("entity_id").toString() }
            assertEquals(listOf("[\"update.floor_lamp_firmware\"]", "[\"update.floor_lamp_firmware\"]"), targets)
        }

    private fun connected(block: suspend CoroutineScope.() -> Unit) =
        runBlocking {
            client.restore(signIn(server.home, accessToken = FRESH), emptyList())
            withTimeout(TIMEOUT) {
                client.connection.first { it == Connection.Connected }
                block()
            }
        }

    // Returns once a client has sent a message that [matches].
    private suspend fun FakeServer.await(matches: (JsonObject) -> Boolean) {
        while (received.none(matches)) delay(POLL)
    }
}

private val JsonObject.type: String get() = text("type")

private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

private fun JsonObject.number(key: String): Int = getValue(key).jsonPrimitive.content.toInt()

private fun note(id: String, title: String) =
    """{"notification_id": "$id", "title": "$title", "message": "**$title**",
    |"created_at": "2026-12-07T08:00:00+00:00"}
    """.trimMargin()

private fun issue(
    domain: String,
    id: String,
    severity: String = "warning",
    placeholders: String = "null",
    ignored: Boolean = false,
) = """{"domain": "$domain", "issue_id": "$id", "issue_domain": null, "severity": "$severity",
    |"translation_key": "$id", "translation_placeholders": $placeholders, "breaks_in_ha_version": "2027.6.0",
    |"created": "2026-12-07T08:00:00+00:00", "ignored": $ignored, "is_fixable": false}
    """.trimMargin()

private const val NOTIFICATIONS = "persistent_notification/subscribe"
private const val TRANSLATIONS = "frontend/get_translations"
private const val ISSUES_UPDATED = "repairs_issue_registry_updated"
private const val KEY = "balm_test"
private val TIMEOUT = 15.seconds
private val POLL = 10.milliseconds
