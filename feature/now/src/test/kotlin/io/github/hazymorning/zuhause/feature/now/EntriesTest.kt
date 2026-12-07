package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.Notification
import io.github.hazymorning.zuhause.haclient.Repair
import io.github.hazymorning.zuhause.haclient.RepairSeverity
import io.github.hazymorning.zuhause.haclient.recordedHome
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntriesTest {
    @Test
    fun `open windows and doors show by name and in their room, and shutters that are up do not`() {
        val home = grownWith(WINDOW to "on", DOOR to "on")
        val entries = nowEntries(input(home), setOf(NowTopic.Openings)).entries.associateBy { it.key }
        assertEquals(setOf("generic:$WINDOW", "generic:$DOOR"), entries.keys)
        val window = entries.getValue("generic:$WINDOW")
        assertEquals(Subject.Open("Fenster WZ rechts", ControlKind.Window), window.subject)
        assertEquals(listOf("Wohnzimmer", Alike.Window, "on"), listOf(window.place, window.alike, window.ack))
        val door = entries.getValue("generic:$DOOR")
        assertEquals(listOf(Subject.Open("Terrassentür", ControlKind.Door), null), listOf(door.subject, door.place))
        assertTrue(entries.values.all { it.topic == NowTopic.Openings && it.severity == null && it.server == null })
    }

    @Test
    fun `a detector that detects smoke, water, gas or carbon monoxide is a critical alarm`() {
        val home = grownWith("binary_sensor.rauchmelder_flur" to "on", "binary_sensor.wassermelder_keller" to "on")
        val alarms = nowEntries(input(home), setOf(NowTopic.Alarms)).entries
        assertEquals(
            listOf(
                Subject.Alarm("Rauchmelder Flur", ControlKind.Smoke),
                Subject.Alarm("Wassermelder Keller", ControlKind.Moisture),
            ),
            alarms.map { it.subject }.sortedBy { (it as Subject.Alarm).name },
        )
        assertTrue(alarms.all { it.severity == Severity.Critical && it.topic == NowTopic.Alarms })
        assertEquals(setOf(Alike.Smoke, Alike.Moisture), alarms.mapTo(mutableSetOf()) { it.alike })
    }

    @Test
    fun `a battery at 20 percent or less is low, by its device's name, and each that tells its state is known`() {
        val home =
            grownWith(
                "sensor.$LOCK_BATTERY" to "18",
                "binary_sensor.${LOCK_BATTERY}_critical" to "on",
                "sensor.heizung_bad_battery" to "21",
            )
        val found = nowEntries(input(home), setOf(NowTopic.Batteries))
        val low = found.entries.associateBy { it.key }
        assertEquals(
            setOf("battery:sensor.$LOCK_BATTERY", "battery:binary_sensor.${LOCK_BATTERY}_critical"),
            low.keys,
        )
        val level = low.getValue("battery:sensor.$LOCK_BATTERY")
        assertEquals(Subject.Battery("Nuki Smart Lock 3.0 Pro", 18), level.subject)
        assertEquals(listOf(Severity.Warning, "low", true), listOf(level.severity, level.ack, level.isOnce))
        val critical = low.getValue("battery:binary_sensor.${LOCK_BATTERY}_critical")
        assertEquals(Subject.Battery("Nuki Smart Lock 3.0 Pro", null), critical.subject)
        // Batteries out of reach are not known; all the others are, low or not.
        assertTrue("battery:sensor.heizung_bad_battery" in found.known)
        assertTrue("battery:sensor.kellerfenster_battery" !in found.known)
        assertTrue(found.known.containsAll(low.keys))
    }

    @Test
    fun `an administrator skips an update for everyone, anyone else dismisses it on their phone till a newer one`() {
        val home = grownWith()
        val asAdmin = nowEntries(input(home, isAdmin = true), setOf(NowTopic.Updates)).entries
        assertEquals(home.updates.map { "update:${it.id.value}" }, asAdmin.map { it.key })
        assertTrue(asAdmin.isNotEmpty())
        val firmware = asAdmin.first { it.key == "update:update.hue_go_firmware" }
        assertEquals(ServerDismissal.Skip((firmware.subject as Subject.Update).update), firmware.server)
        assertNull(firmware.ack)
        val asUser = nowEntries(input(home, isAdmin = false), setOf(NowTopic.Updates)).entries
        val own = asUser.first { it.key == "update:update.hue_go_firmware" }
        assertEquals(listOf(null, "1.122.2"), listOf(own.server, own.ack))
    }

    @Test
    fun `notifications read as plain text in the order they came, and only an administrator is shown repairs`() {
        val notes =
            listOf(
                Notification("login", "**Anmeldung** fehlgeschlagen", "Von [192.0.2.4](/config/logs)", minutes(-30)),
                Notification("backup", null, "Sicherung fertig", minutes(-30)),
            )
        val repair =
            Repair("zwave_js", "dead_node", RepairSeverity.Warning, "Gerät antwortet nicht", "Z-Wave", null, NOW)
        val asUser = nowEntries(input(grownWith(), notes = notes, repairs = listOf(repair)), setOf(NowTopic.System))
        assertEquals(
            listOf(Subject.Note("Anmeldung fehlgeschlagen", "Von 192.0.2.4"), Subject.Note("", "Sicherung fertig")),
            asUser.entries.map { it.subject },
        )
        assertEquals(listOf(0, 1), asUser.entries.map { it.order })
        assertEquals(listOf("s:backup", "s:login"), sortEntries(asUser.entries, NOW).map { it.key })
        val asAdmin = input(grownWith(), notes = notes, repairs = listOf(repair), isAdmin = true)
        val issue = nowEntries(asAdmin, setOf(NowTopic.System)).entries.single { it.key == "i:zwave_js/dead_node" }
        assertEquals(listOf(Severity.Warning, ServerDismissal.Issue(repair)), listOf(issue.severity, issue.server))
    }

    @Test
    fun `only the topics the user sees make entries`() {
        val home = grownWith("binary_sensor.rauchmelder_flur" to "on", "binary_sensor.terrassentur" to "on")
        val alarms = nowEntries(input(home, isAdmin = true), setOf(NowTopic.Alarms)).entries
        assertEquals(listOf("generic:binary_sensor.rauchmelder_flur"), alarms.map { it.key })
        assertTrue(nowEntries(input(home, isAdmin = true), emptySet()).entries.isEmpty())
    }

    private fun input(
        home: Home,
        notes: List<Notification> = emptyList(),
        repairs: List<Repair> = emptyList(),
        isAdmin: Boolean = false,
    ) = NowInput(home, layout = null, notifications = notes, repairs = repairs, isAdmin = isAdmin, now = NOW)

    // The grown home as recorded, with each of [states] set; a recorded home knows no time a state changed.
    private fun grownWith(vararg states: Pair<String, String>): Home {
        val set = states.toMap()
        return recordedHome("grown") { command, records ->
            if (command != "get_states") {
                records
            } else {
                JsonArray(
                    records.jsonArray.map { record ->
                        val state = set[record.jsonObject.getValue("entity_id").jsonPrimitive.content]
                        if (state == null) record else JsonObject(record.jsonObject + ("state" to JsonPrimitive(state)))
                    },
                )
            }
        }
    }
}

private const val WINDOW = "binary_sensor.fenster_wz_rechts"
private const val DOOR = "binary_sensor.terrassentur"
private const val LOCK_BATTERY = "nuki_smart_lock_3_0_pro_battery"
