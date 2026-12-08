package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.haclient.deviceMoved
import io.github.hazymorning.zuhause.haclient.recordedHome
import io.github.hazymorning.zuhause.haclient.then
import io.github.hazymorning.zuhause.haclient.withoutRooms
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelfSetupTest {
    @Test
    fun `tidy instance orders rooms from the ground floor up`() {
        val rooms = layoutOf(tidy).rooms.map { it.id.value }
        val ground = listOf("living_room", "kitchen", "dining_room", "hallway")
        val first = listOf("bedroom", "kids_room", "bathroom", "office")
        assertEquals(ground + first + listOf("utility_room", "garden", RoomId.More.value), rooms)
    }

    @Test
    fun `tidy instance leaves out the utility room`() {
        val leftOut = layoutOf(tidy).rooms.filter { it.leftOut != null }
        assertEquals(
            listOf(RoomId("utility_room") to LeftOutReason.NoControllableCard),
            leftOut.map { it.id to it.leftOut },
        )
    }

    @Test
    fun `grown instance shows no room proposal while the server's rooms hold devices`() {
        val home = grown
        assertNull(SelfSetup.generate(home, inputFor(home)).proposal)
    }

    @Test
    fun `grown instance without rooms proposes six rooms`() {
        val home = grownWithoutRooms
        val proposal = SelfSetup.generate(home, inputFor(home)).proposal.orEmpty()
        assertEquals(
            listOf("Wohnzimmer", "Küche", "Schlafzimmer", "Kinderzimmer", "Bad", "Flur"),
            proposal.map { it.name },
        )
    }

    @Test
    fun `every room's page is laid out by the kind of its devices, in one order`() {
        val rooms = layoutOf(grown).rooms
        for (room in rooms) {
            val topics = room.groups.map { it.topic }
            assertEquals(GroupTopic.entries.filter { it in topics }, topics)
        }
        val more = rooms.single { it.id == RoomId.More }
        assertEquals(40, more.groups.sumOf { group -> group.cards.count { it.leftOut == null } })
    }

    @Test
    fun `a control the user named goes by its device's name and the user's, as Home Assistant shows it`() {
        val light = ControlId("light.shelly1_ab12cd")
        val groups = layoutOf(grown).rooms.flatMap { it.groups }
        val group = groups.single { group -> group.cards.any { it.mainControl == light } }
        assertEquals("Shelly1-AB12CD Licht Flur", group.cards.single { it.mainControl == light }.name)
        assertEquals(GroupId("${RoomId.More.value}/light"), group.id)
    }

    @Test
    fun `light group without a room absorbs its spots and lands in the kitchen`() {
        val layout = layoutOf(grown)
        val spots = layout.statusCards.single { it.mainControl == ControlId("light.kuche_spots") }
        assertEquals(RoomId("kuche") to "Küche Spots", spots.room to spots.name)
        assertEquals(4, spots.includes.size)
        val shown = layout.rooms.flatMap { room -> room.groups.flatMap { it.cards } }.map { it.key }
        assertTrue(spots.includes.none { it in shown })
    }

    @Test
    fun `office printer is not assigned to the office`() {
        val printer = deviceMoved("Desk Plug", room = null, newName = "Officejet Pro")
        val lamp = deviceMoved("Desk Lamp", room = null, newName = "Bürolampe")
        val home = recordedHome("tidy", printer then lamp)
        val rooms = layoutOf(home).statusCards.associate { it.name to it.room }
        assertEquals(RoomId.More, rooms["Officejet Pro"])
        assertEquals(RoomId("office"), rooms["Bürolampe"])
    }

    @Test
    fun `favourites before any use are two scenes and two lights on grown`() {
        val home = grown
        val unavailable = home.states.filterValues { it == ControlState.Unavailable }.keys
        val generated = SelfSetup.generate(home, inputFor(home))
        val use = UseRecord().rerank(generated, unavailable, Instant.parse("2026-12-01T18:00:00Z"))
        val favourites = layoutOf(home, use).favourites
        assertEquals(listOf("Alles aus", "Gute Nacht", "Wohnzimmer Lichter", "Küche Spots"), favourites.map { it.name })
    }

    @Test
    fun `favourites fill every slot when one room holds every card`() {
        val home = grownWithoutRooms
        val skipped = SelfSetup.generate(home, inputFor(home).copy(proposal = ProposalAnswer.Skipped))
        assertEquals(4, skipped.with(emptyList()).favourites.size)
    }

    @Test
    fun `a card in a room the setup proposed keeps its whole name, as Home Assistant shows it`() {
        val home = grownWithoutRooms
        val proposal = SelfSetup.generate(home, inputFor(home)).proposal.orEmpty()
        val confirmed = SelfSetup.generate(home, inputFor(home).copy(proposal = ProposalAnswer.Confirmed(proposal)))
        val bath = confirmed.with(emptyList()).rooms.single { it.id == RoomId("proposal/bath") }
        val lights = bath.groups.flatMap { it.cards }.filter { it.cardType == CardType.Light }
        assertEquals(listOf("x_Spot Bad 1", "x_Spot Bad 2"), lights.map { it.name })
    }

    @Test
    fun `a device its integration named by its address goes by that name, as Home Assistant shows it`() {
        assertEquals("0x84fd27fffe6d1a2e", layoutOf(grown).cardOf("light.0x84fd27fffe6d1a2e").name)
    }

    @Test
    fun `use between re-ranks moves no favourite`() {
        val now = Instant.parse("2026-12-01T18:00:00Z")
        val ranked = UseRecord().rerank(SelfSetup.generate(grown, inputFor(grown)), emptySet(), now)
        val fan = layoutOf(grown).cardOf("fan.ventilator_schlafzimmer").key
        val used = ranked.counted(listOf(LayoutKey.Card(fan)), now)
        val names = { use: UseRecord -> layoutOf(grown, use).favourites.map { it.name } }
        assertEquals(names(ranked), names(used))
    }

    @Test
    fun `adding a card to Home brings back a card hidden from the favourites`() {
        val generated = SelfSetup.generate(grown, inputFor(grown))
        val spots = generated.with(emptyList()).cardOf(SPOTS).key
        val hide = LayoutChange.Hide(LayoutKey.Card(spots), fromFavouritesOnly = true)
        val hidden = LayoutChangeRecord().with(hide, generated)
        val added = hidden.with(generated.addCard(hidden.changes, ControlId(SPOTS), Container.Favourites), generated)
        assertTrue(generated.with(added.changes).favourites.any { it.key == spots })
    }

    private fun HomeLayout.cardOf(control: String): CardLayout =
        statusCards.single { it.mainControl == ControlId(control) }

    private fun layoutOf(home: Home, use: UseRecord = UseRecord()): HomeLayout =
        SelfSetup.generate(home, inputFor(home, use)).with(emptyList())

    private companion object {
        const val SPOTS = "light.kuche_spots"
        val grownWithoutRooms by lazy { recordedHome("grown", withoutRooms) }
    }
}
