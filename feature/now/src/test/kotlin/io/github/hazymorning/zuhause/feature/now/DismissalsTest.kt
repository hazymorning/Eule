package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DismissalsTest {
    @Test
    fun `an entry dismissed on this phone stays away until it changes`() {
        val open = entry("generic:binary_sensor.window", at = minutes(-30), ack = "on")
        val first = shownEntries(listOf(open), known = emptySet(), dismissed = emptyMap(), pending = emptySet())
        val shown = first.entries.single()
        assertEquals("on\u0000${minutes(-30).toEpochMilli()}", shown.signature)
        val dismissed = dismissing(listOf(shown), first.dismissed)
        assertTrue(shownEntries(listOf(open), emptySet(), dismissed, emptySet()).entries.isEmpty())
        // Opened anew, it shows again, and its dismissal goes.
        val again = shownEntries(listOf(open.copy(at = minutes(-5))), emptySet(), dismissed, emptySet())
        assertEquals(listOf(open.key), again.entries.map { it.key })
        assertEquals(emptyMap<String, String>(), again.dismissed)
    }

    @Test
    fun `an entry that counts alone, such as a low battery, stays away as it changes, until it is seen away`() {
        val battery = entry("battery:sensor.lock", at = minutes(-30), ack = "low", isOnce = true)
        val known = setOf(battery.key)
        val dismissed = dismissing(shownEntries(listOf(battery), known, emptyMap(), emptySet()).entries, emptyMap())
        assertEquals(mapOf(battery.key to "low"), dismissed)
        // Its level drops further: it stays away.
        assertTrue(shownEntries(listOf(battery.copy(at = minutes(-5))), known, dismissed, emptySet()).entries.isEmpty())
        // Out of reach, it is not known to be away: its dismissal stays.
        assertEquals(dismissed, shownEntries(emptyList(), emptySet(), dismissed, emptySet()).dismissed)
        // Charged, it is known to be away: its dismissal goes, so that it shows when it is low again.
        assertEquals(emptyMap<String, String>(), shownEntries(emptyList(), known, dismissed, emptySet()).dismissed)
    }

    @Test
    fun `what goes away on Home Assistant is never kept here, and is away while on its way`() {
        val notification = Notification(id = "1", title = null, message = "Hallo", createdAt = minutes(-3))
        val note = entry("s:1", server = ServerDismissal.Note(notification))
        val shown = shownEntries(listOf(note), emptySet(), emptyMap(), emptySet())
        assertNull(shown.entries.single().signature)
        assertEquals(emptyMap<String, String>(), dismissing(shown.entries, emptyMap()))
        assertTrue(shownEntries(listOf(note), emptySet(), emptyMap(), pending = setOf(note.key)).entries.isEmpty())
    }

    @Test
    fun `a group is dismissed as each of its members`() {
        val bath = entry("generic:bath", at = minutes(-30), alike = Alike.Window, ack = "on")
        val kitchen = entry("generic:kitchen", at = minutes(-10), alike = Alike.Window, ack = "on")
        val group = groupAlike(shownEntries(listOf(bath, kitchen), emptySet(), emptyMap(), emptySet()).entries).single()
        assertTrue(group.canDismiss)
        val dismissed = dismissing(listOf(group), emptyMap())
        assertEquals(setOf(bath.key, kitchen.key), dismissed.keys)
        assertTrue(shownEntries(listOf(bath, kitchen), emptySet(), dismissed, emptySet()).entries.isEmpty())
    }

    @Test
    fun `at most 64 dismissals are kept, the oldest of entries not around going first`() {
        val dismissed = (1..70).associate { "generic:$it" to "on" }
        val around = entry("generic:1", ack = "on", isOnce = true)
        val kept = shownEntries(listOf(around), emptySet(), dismissed, emptySet()).dismissed
        assertEquals(listOf("generic:1") + (8..70).map { "generic:$it" }, kept.keys.toList())
    }

    @Test
    fun `an entry dismissed on Home Assistant stays away on its way and for ten seconds after, or shows if refused`() {
        val pending = Pending().started("s:1").started("s:2")
        assertEquals(setOf("s:1", "s:2"), pending.keys(NOW))
        assertNull(pending.until(NOW))
        val answered = pending.done("s:1", NOW).failed("s:2")
        assertEquals(setOf("s:1"), answered.keys(NOW.plusSeconds(9)))
        assertEquals(NOW.plusSeconds(10), answered.until(NOW))
        assertEquals(emptySet<String>(), answered.keys(NOW.plusSeconds(10)))
        assertNull(answered.until(NOW.plusSeconds(10)))
    }
}
