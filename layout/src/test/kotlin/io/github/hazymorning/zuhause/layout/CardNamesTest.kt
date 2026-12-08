package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.recordedHome
import io.github.hazymorning.zuhause.haclient.withoutRooms
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every card goes by the name Home Assistant shows for its control, and by no other: self-setup trims no room's name
 * off it, puts none together anew and replaces none by a maker's or a model's, wherever it puts the card. The homes
 * were recorded from Home Assistant 2026.11, whose frontend (20261028.8, computeEntityNameDisplay) shows a control by
 * its friendly name there, but one that lies in an area of its own by its own name alone ("Home Assistant shows the
 * entity name without the device name"), and one of a device that is part of another, neither in an area of its own,
 * behind the other device's name.
 */
class CardNamesTest {
    @Test
    fun `every card goes by the name Home Assistant shows for its control`() {
        for ((instance, home) in listOf("grown" to grown, "tidy" to tidy)) {
            val names = shownNames(instance, hasAreas = true)
            val cards = layoutOf(home).allCards().toList()
            assertTrue(instance, cards.size > MANY)
            for (card in cards) assertEquals("$instance ${card.mainControl}", names[card.mainControl.value], card.name)
        }
    }

    @Test
    fun `a card in a room the setup proposed goes by the name Home Assistant shows for its control too`() {
        val home = recordedHome("grown", withoutRooms)
        val input = inputFor(home)
        val proposal = SelfSetup.generate(home, input).proposal.orEmpty()
        val confirmed = input.copy(proposal = ProposalAnswer.Confirmed(proposal))
        val cards = SelfSetup.generate(home, confirmed).with(emptyList()).allCards().toList()
        val names = shownNames("grown", hasAreas = false)
        assertTrue(cards.size > MANY)
        for (card in cards) assertEquals("${card.mainControl}", names[card.mainControl.value], card.name)
    }

    @Test
    fun `a control's name leaves out its device's or takes another's, as Home Assistant's does`() {
        val cards = layoutOf(grown).allCards().associate { it.mainControl.value to it.name }
        // In an area of its own, apart from its device.
        assertEquals("CO2", cards["sensor.netatmo_wetterstation_co2"])
        // A channel of a Shelly, a device of its own that is part of the Shelly: in no area of its own, then in one.
        assertEquals("$SHELLY Arbeitsplatte LED", cards["switch.${SHELLY.replace('-', '_')}_arbeitsplatte_led"])
        assertEquals("Dunstabzug", cards["switch.${SHELLY.replace('-', '_')}_dunstabzug"])
    }

    private fun layoutOf(home: Home): HomeLayout = SelfSetup.generate(home, inputFor(home)).with(emptyList())

    // The name Home Assistant 2026.11 shows for each control of [instance] it recorded a state for: its friendly name,
    // its own name alone where it lies in an area of its own and has a name of its own, and its friendly name behind
    // the name of the device its device is part of where neither lies in an area of its own.
    private fun shownNames(instance: String, hasAreas: Boolean): Map<String, String> {
        val entities = records(instance, "entity_registry_list").associateBy { it.text("entity_id") }
        val devices = records(instance, "device_registry_list").associateBy { it.text("id") }
        return records(instance, "get_states").associate { state ->
            val id = state.text("entity_id").orEmpty()
            val entity = entities[id]
            val device = entity?.text("device_id")?.let(devices::get)
            val parent = device?.text("parent_device_id")?.let(devices::get)
            val own = entity?.run { text("name") ?: text("original_name") }
            val friendly = state.getValue("attributes").jsonObject.text("friendly_name").orEmpty()
            val isApart = { record: JsonObject? -> hasAreas && record?.text("area_id") != null }
            id to
                when {
                    device != null && isApart(entity) && !own.isNullOrEmpty() -> own
                    parent != null && !isApart(entity) && !isApart(device) -> "${parent.shownName} $friendly"
                    else -> friendly
                }
        }
    }

    // A device's name as Home Assistant shows it: the user's, else its integration's.
    private val JsonObject.shownName: String
        get() = (text("name_by_user")?.ifEmpty { null } ?: text("name")).orEmpty().trim()

    private fun records(instance: String, command: String): List<JsonObject> {
        val resource = checkNotNull(javaClass.getResource("/$instance/$command.json")) { "No $instance/$command" }
        return Json.parseToJsonElement(resource.readText()).jsonArray.map { it.jsonObject }
    }

    private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

    private companion object {
        // Enough cards that a name made otherwise would show.
        const val MANY = 40
        const val SHELLY = "shellyplus2pm-c4d8d5a1b2c3"
    }
}
