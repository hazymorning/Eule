package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.ControlKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class OrderTest {
    @Test
    fun `alike entries show as one group in the place of the first, telling where, the newest first`() {
        val update = entry("update:update.router", at = minutes(-50))
        val bath = opening("bath", ControlKind.Window, place = "Bad", at = minutes(-30))
        val door = opening("front", ControlKind.Door, place = "Flur", at = minutes(-20))
        val kitchen = opening("kitchen", ControlKind.Window, place = "Küche", at = minutes(-10))
        val shed = opening("shed", ControlKind.Window, place = null, at = minutes(-60))
        val lounge = opening("lounge", ControlKind.Window, place = "Bad", at = minutes(-40))
        val grouped = groupAlike(listOf(update, bath, door, kitchen, shed, lounge))
        assertEquals(listOf("update:update.router", "group:window", "generic:front"), grouped.map { it.key })
        val group = grouped[1]
        // A window in no room goes by its name.
        assertEquals(Subject.Group(Alike.Window, 4, listOf("Küche", "Bad", "shed")), group.subject)
        assertEquals(listOf(kitchen, bath, lounge, shed), group.members)
        assertEquals(listOf(kitchen.at, kitchen.topic), listOf(group.at, group.topic))
    }

    @Test
    fun `critical entries come first, then the nearest in time, gone or due, then the latest received`() {
        val recent = entry("recent", at = minutes(-5))
        val critical = entry("critical", severity = Severity.Critical, at = minutes(-60))
        val due = entry("due", at = minutes(2), isPast = false)
        val timeless = entry("timeless")
        val first = entry("first", at = minutes(-10), order = 1)
        val second = entry("second", at = minutes(-10), order = 2)
        assertEquals(
            listOf("critical", "due", "recent", "second", "first", "timeless"),
            sortEntries(listOf(timeless, first, recent, due, second, critical), NOW).map { it.key },
        )
    }

    @Test
    fun `a list of names tells four and counts the rest`() {
        assertEquals("Bad, Küche, Flur", nameList(listOf("Bad", "Küche", "Flur")))
        val six = listOf("Bad", "Küche", "Flur", "Büro", "Keller", "Dach")
        assertEquals("Bad, Küche, Flur, Büro +2", nameList(six))
    }

    @Test
    fun `a notification reads as plain text`() {
        assertEquals(
            "Achtung: Das Update ist da.\nNeu",
            plainText("**Achtung**: Das [Update](/config/updates) ist da.<br>![Bild](x.png)Neu"),
        )
        assertEquals("Titel\nZitat\nPunkt\n\nEnde", plainText("# Titel\n> Zitat\n- Punkt\n\n\n\nEnde"))
        assertEquals("fett und code und weg", plainText("<b>fett</b> und `code` und ~~weg~~"))
    }

    private fun opening(id: String, kind: ControlKind, place: String?, at: Instant) =
        entry(
            "generic:$id",
            subject = Subject.Open(id, kind),
            at = at,
            place = place,
            alike = if (kind == ControlKind.Window) Alike.Window else Alike.Door,
            ack = "on",
        )
}
