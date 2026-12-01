package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.Rewrite
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.haclient.deviceMoved
import io.github.hazymorning.zuhause.haclient.devicesLinked
import io.github.hazymorning.zuhause.haclient.recordedHome
import io.github.hazymorning.zuhause.haclient.then
import io.github.hazymorning.zuhause.haclient.withoutDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class LayoutChangeTest {
    @Test
    fun `new device lands after its generated predecessor in a user order`() {
        val before = generated(recordedHome("grown", withoutDevice("grown", name = "Klimaanlage Schlafzimmer")))
        val changes = before.moved(FAN, into = BEDROOM, before = CEILING)
        val names = generated(recordedHome("grown")).with(changes).group(BEDROOM).map { it.name }
        assertEquals(listOf("Ventilator", "Bedrom Ceiling", "Hue white lamp 1", "Klimaanlage", "Rollo", "Temp"), names)
    }

    @Test
    fun `removing a device leaves the user order of the others`() {
        val changes = generated(recordedHome("grown")).moved(FAN, into = BEDROOM, before = CEILING)
        val without = generated(recordedHome("grown", withoutDevice("grown", name = "Schlafzimmer Rollo")))
        val names = without.with(changes).group(BEDROOM).map { it.name }
        assertEquals(listOf("Ventilator", "Bedrom Ceiling", "Hue white lamp 1", "Klimaanlage", "Temp"), names)
    }

    @Test
    fun `room row keeps following use after one drag`() {
        val home = recordedHome("grown")
        val first = generated(home)
        val bedroom = LayoutKey.Room(RoomId("schlafzimmer"))
        val livingRoom = LayoutKey.Room(RoomId("wohnzimmer"))
        val changes = first.move(changes = emptyList(), subject = bedroom, into = Container.Home, before = livingRoom)
        val now = Instant.parse("2026-12-01T18:00:00Z")
        val kitchen = listOf(LayoutKey.Room(RoomId("kuche")))
        val used = (1..20).fold(UseRecord()) { use, _ -> use.counted(kitchen, now) }
        val rooms = generated(home, used.rerank(first, emptySet(), now)).with(changes).rooms.map { it.id.value }
        assertEquals(listOf("schlafzimmer", "kuche", "wohnzimmer", RoomId.More.value), rooms)
    }

    @Test
    fun `room change in the server lapses a placement`() {
        val generated = generated(recordedHome("grown"))
        val record = LayoutChangeRecord().with(generated.moved(AIR_CONDITIONER, into = LIVING_CLIMATE), generated)
        assertEquals(RoomId("wohnzimmer"), generated.with(record.changes).cardOf(AIR_CONDITIONER).room)
        val moved = generated(recordedHome("grown", deviceMoved("Klimaanlage Schlafzimmer", room = "kuche")))
        assertEquals(RoomId("kuche"), moved.with(record.changes).cardOf(AIR_CONDITIONER).room)
        val moves = record.changes.compact(moved).filterIsInstance<LayoutChange.Move>()
        assertTrue(moves.all { it.placed.isEmpty() })
    }

    @Test
    fun `room reset brings a moved card home`() {
        val generated = generated(recordedHome("grown"))
        val record = LayoutChangeRecord().with(generated.moved(AIR_CONDITIONER, into = LIVING_CLIMATE), generated)
        val reset = record.reset(ResetScope.Room(RoomId("schlafzimmer")), generated)
        assertEquals(RoomId("schlafzimmer"), generated.with(reset.changes).cardOf(AIR_CONDITIONER).room)
        assertEquals(record.changes, reset.undone().changes)
    }

    @Test
    fun `add card on a left out device shows that card instead of a second one`() {
        val generated = generated(recordedHome("grown"))
        val plug = ControlId("switch.zz_test_plug")
        val step = generated.addCard(emptyList(), plug, Container.InGroup(BEDROOM))
        val layout = generated.with(LayoutChangeRecord().with(step, generated).changes)
        assertEquals(1, layout.statusCards.count { plug in it.controls })
        assertTrue(layout.group(BEDROOM).any { it.mainControl == plug && it.leftOut == null && !it.isAdded })
    }

    @Test
    fun `cards placed or added in a group the threshold dissolves stay in that room`() {
        val home = recordedHome("grown")
        val auxiliary = home.controls.values.first { it.isAuxiliary }
        val added = LayoutChange.AddCard(auxiliary.id, Container.InGroup(KITCHEN))
        val changes = generated(home).moved(AIR_CONDITIONER, into = KITCHEN) + added
        val toKitchen = listOf("Kaffeemaschine", "Fernseher", "Markise", "Arbeitsplatte LED").map(::intoKitchen)
        val grouped = generated(recordedHome("grown", toKitchen.reduce { a, b -> a then b })).with(changes)
        val kitchen = grouped.rooms.single { it.id == RoomId("kuche") }.groups
        val controls = kitchen.flatMap { group -> group.cards.map { it.mainControl } }
        assertTrue(controls.containsAll(listOf(ControlId(AIR_CONDITIONER), auxiliary.id)))
    }

    @Test
    fun `rename of a moved card is judged against the room it is shown in`() {
        val generated = generated(recordedHome("grown"))
        val moved = LayoutChangeRecord().with(generated.moved(AIR_CONDITIONER, into = LIVING_CLIMATE), generated)
        val card = LayoutKey.Card(generated.with(moved.changes).cardOf(AIR_CONDITIONER).key)
        val renamed = moved.with(LayoutChange.Rename(card, "Klimaanlage"), generated)
        assertEquals("Klimaanlage", generated.with(renamed.changes).cardOf(AIR_CONDITIONER).name)
    }

    @Test
    fun `add card on Home brings back a card hidden from the favourites`() {
        val generated = generated(recordedHome("grown"))
        val spots = generated.with(emptyList()).cardOf(SPOTS).key
        val hide = LayoutChange.Hide(LayoutKey.Card(spots), fromFavouritesOnly = true)
        val hidden = LayoutChangeRecord().with(hide, generated)
        val added = hidden.with(generated.addCard(hidden.changes, ControlId(SPOTS), Container.Favourites), generated)
        assertTrue(generated.with(added.changes).favourites.any { it.key == spots })
    }

    @Test
    fun `use between re-ranks moves no favourite`() {
        val home = recordedHome("grown")
        val now = Instant.parse("2026-12-01T18:00:00Z")
        val ranked = UseRecord().rerank(generated(home), emptySet(), now)
        val used = ranked.counted(listOf(LayoutKey.Card(generated(home).with(emptyList()).cardOf(FAN).key)), now)
        val names = { use: UseRecord -> generated(home, use).with(emptyList()).favourites.map { it.name } }
        assertEquals(names(ranked), names(used))
    }

    @Test
    fun `linked devices make one card, and a change follows its device when the link goes`() {
        val apart = generated(recordedHome("grown"))
        val link = devicesLinked("grown", name = "Hue color lamp 3", other = "Hue color lamp 2")
        val linked = generated(recordedHome("grown", link))
        val lamp = LayoutKey.Card(apart.with(emptyList()).cardOf(LAMP).key)
        val changes = LayoutChangeRecord().with(LayoutChange.Rename(lamp, "Leselampe"), apart).changes
        val merged = linked.with(changes).statusCards.single { ControlId(LAMP) in it.controls }
        assertEquals("Leselampe" to 2, merged.name to merged.controls.count { it.value.startsWith("light.") })
        assertEquals("Leselampe", apart.with(changes.compact(linked)).cardOf(LAMP).name)
    }

    private fun intoKitchen(device: String): Rewrite = deviceMoved(device, room = "kuche")

    private fun generated(home: Home, use: UseRecord = UseRecord()): GeneratedLayout =
        SelfSetup.generate(home, inputFor(home, use))

    // The edit step of dragging the card of [control] into the group [into], before the card of [before] or last.
    private fun GeneratedLayout.moved(control: String, into: GroupId, before: String? = null): List<LayoutChange> {
        val layout = with(emptyList())
        val card = LayoutKey.Card(layout.cardOf(control).key)
        val next = before?.let { LayoutKey.Card(layout.cardOf(it).key) }
        return move(changes = emptyList(), subject = card, into = Container.InGroup(into), before = next)
    }

    private fun HomeLayout.cardOf(control: String): CardLayout =
        statusCards.single { it.mainControl == ControlId(control) }

    private fun HomeLayout.group(id: GroupId): List<CardLayout> =
        rooms.flatMap { it.groups }.single { it.id == id }.cards

    private companion object {
        val BEDROOM = GroupId("schlafzimmer/all")
        val LIVING_CLIMATE = GroupId("wohnzimmer/climate")
        val KITCHEN = GroupId("kuche/all")
        const val FAN = "fan.ventilator_schlafzimmer"
        const val CEILING = "light.bedrom_ceiling"
        const val LAMP = "light.hue_color_lamp_3"
        const val SPOTS = "light.kuche_spots"
        const val AIR_CONDITIONER = "climate.klimaanlage_schlafzimmer"
    }
}
