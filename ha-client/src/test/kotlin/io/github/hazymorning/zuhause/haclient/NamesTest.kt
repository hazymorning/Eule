package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson
import io.github.hazymorning.zuhause.haclient.protocol.DeviceJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityJson
import io.github.hazymorning.zuhause.haclient.protocol.StateJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A control goes by the name Home Assistant shows for it, and by no other. The cases are Home Assistant's own: from
 * its documentation on customizing entities, its post "Naming things in Home Assistant" (2026-11-03) and the code of
 * its frontend (computeEntityNameDisplay) and core (_async_strip_prefix_from_entity_name).
 */
class NamesTest {
    @Test
    fun `a device's main control goes by its device's name, the user's before its integration's`() {
        val device = DeviceJson(id = "amp", name = "WiiM Amp Ultra", nameByUser = "Wohnzimmer")
        val home = home(listOf(device), listOf(entity("media_player.wohnzimmer", device = "amp")))
        assertEquals("Wohnzimmer", home.nameOf("media_player.wohnzimmer"))
        assertEquals("Wohnzimmer", home.devices.single().name)
    }

    @Test
    fun `a control with a name of its own goes by its device's name and its own, a name the user gave it too`() {
        // "A switch you renamed 'Coffee machine' on the device 'Smart plug 3' will show as 'Smart plug 3 Coffee
        // machine'", whatever friendly name it kept from before.
        val plug = DeviceJson(id = "plug", name = "Smart plug 3")
        val switch = entity("switch.smart_plug_3", device = "plug", name = "Coffee machine")
        val power = entity("sensor.smart_plug_3_power", device = "plug", original = "Power")
        val home = home(listOf(plug), listOf(switch, power), friendly = mapOf(switch.entityId to "Coffee machine"))
        assertEquals("Smart plug 3 Coffee machine", home.nameOf(switch.entityId))
        assertEquals("Smart plug 3 Power", home.nameOf(power.entityId))
    }

    @Test
    fun `a control in an area of its own goes without its device's name, unless it has no name of its own`() {
        // "Assign the entity its own area, and Home Assistant shows the entity name without the device name."
        val station = DeviceJson(id = "station", name = "Netatmo")
        val co2 = entity("sensor.netatmo_co2", device = "station", original = "CO2", area = "bedroom")
        val main = entity("sensor.netatmo", device = "station", area = "bedroom")
        val home = home(listOf(station), listOf(co2, main))
        assertEquals("CO2", home.nameOf(co2.entityId))
        assertEquals("Netatmo", home.nameOf(main.entityId))
    }

    @Test
    fun `a control of a device that is part of another goes by both devices' names, while neither has an area`() {
        val strip = DeviceJson(id = "strip", name = "Power strip")
        val outlet = DeviceJson(id = "outlet", name = "Outlet 1", parentDeviceId = "strip", nextNamePart = PARENT)
        val power = entity("sensor.outlet_1_power", device = "outlet", original = "Power")
        assertEquals("Power strip Outlet 1 Power", home(listOf(strip, outlet), listOf(power)).nameOf(power.entityId))
        val moved = outlet.copy(areaId = "garage", nextNamePart = AREA)
        assertEquals("Outlet 1 Power", home(listOf(strip, moved), listOf(power)).nameOf(power.entityId))
    }

    @Test
    fun `a control an integration names the old way does not take its device's name twice`() {
        // Such an integration names a control in full, and Home Assistant puts no device's name before it.
        val thermostat = DeviceJson(id = "trv", name = "Thermostat Wohnzimmer")
        val old = entity("sensor.trv_temperature", device = "trv", original = "Thermostat Wohnzimmer temperature")
        val friendly = mapOf(old.entityId to "Thermostat Wohnzimmer temperature")
        val home = home(listOf(thermostat), listOf(old), friendly)
        assertEquals("Thermostat Wohnzimmer Temperature", home.nameOf(old.entityId))
        // A control named the new way keeps its own name whole, even where it starts with its device's.
        val sun = DeviceJson(id = "sun", name = "Sun")
        val position = entity("sensor.sun_position", device = "sun", original = "Sun position")
        assertEquals("Sun Sun position", home(listOf(sun), listOf(position)).nameOf(position.entityId))
    }

    @Test
    fun `before Home Assistant tells the parts of a name, a control goes by its friendly name`() {
        val plug = DeviceJson(id = "plug", name = "Smart plug 3")
        val switch = entity("switch.smart_plug_3", device = "plug", name = "Coffee machine").copy(nextNamePart = null)
        val home = home(listOf(plug), listOf(switch), friendly = mapOf(switch.entityId to "Coffee machine"))
        assertEquals("Coffee machine", home.nameOf(switch.entityId))
    }

    @Test
    fun `a control the registry holds no entry for goes by its friendly name, else by its object id`() {
        val named = state("light.kuche_spots", friendly = "Küche Spots")
        val unnamed = state("script.gute_nacht", friendly = null)
        val home = home(emptyList(), emptyList(), extra = listOf(named, unnamed))
        assertEquals("Küche Spots", home.nameOf("light.kuche_spots"))
        assertEquals("gute nacht", home.nameOf("script.gute_nacht"))
    }

    @Test
    fun `under its device's name a control goes by its own, a main control by its device's`() {
        val plug = DeviceJson(id = "plug", name = "Smart plug 3")
        val switch = entity("switch.smart_plug_3", device = "plug")
        val power = entity("sensor.smart_plug_3_power", device = "plug", original = "Power")
        val home = home(listOf(plug), listOf(switch, power))
        assertEquals("Power", home.underDevice(power.entityId))
        assertEquals("Smart plug 3", home.underDevice(switch.entityId))
        // Named the old way, by its friendly name alone, and part of another device, the same comes off.
        val trv = DeviceJson(id = "trv", name = "Thermostat Wohnzimmer")
        val old = entity("sensor.trv_temperature", device = "trv", original = "Thermostat Wohnzimmer temperature")
        val friendly = mapOf(old.entityId to "Thermostat Wohnzimmer temperature")
        assertEquals("Temperature", home(listOf(trv), listOf(old), friendly).underDevice(old.entityId))
        val strip = DeviceJson(id = "strip", name = "Power strip")
        val outlet = DeviceJson(id = "outlet", name = "Outlet 1", parentDeviceId = "strip", nextNamePart = PARENT)
        val outletPower = entity("sensor.outlet_1_power", device = "outlet", original = "Power")
        assertEquals("Power", home(listOf(strip, outlet), listOf(outletPower)).underDevice(outletPower.entityId))
        // A name of the user's own that does not start with its device's stays whole.
        val coffee = entity("switch.smart_plug_3", device = "plug", name = "Coffee machine").copy(nextNamePart = null)
        val renamed = home(listOf(plug), listOf(coffee), friendly = mapOf(coffee.entityId to "Coffee machine"))
        assertEquals("Coffee machine", renamed.underDevice(coffee.entityId))
    }

    @Test
    fun `a device's name comes off a control's as Home Assistant takes it off`() {
        assertEquals("Light", withoutPrefix("Kitchen light", "kitchen"))
        assertEquals("Light", withoutPrefix("Kitchen - light", "Kitchen"))
        assertEquals("iPhone", withoutPrefix("Kitchen iPhone", "Kitchen"))
        assertEquals("", withoutPrefix("Kitchen", "Kitchen"))
        assertNull(withoutPrefix("Kitchenlight", "Kitchen"))
        assertNull(withoutPrefix("Light kitchen", "Kitchen"))
    }

    private fun home(
        devices: List<DeviceJson>,
        entities: List<EntityJson>,
        friendly: Map<String, String> = emptyMap(),
        extra: List<StateJson> = emptyList(),
    ): Home {
        val byId = devices.associateBy { it.id }
        // Home Assistant's friendly name of a control it names the new way: its device's name, then its own.
        val made = { entity: EntityJson ->
            val device = entity.deviceId?.let(byId::get)?.run { nameByUser ?: name }
            listOfNotNull(device, entity.name ?: entity.originalName).joinToString(" ")
        }
        val states = entities.map { state(it.entityId, friendly[it.entityId] ?: made(it)) } + extra
        val source =
            Source(
                config = ConfigJson(state = RUNNING),
                devices = devices,
                entities = entities,
                states = states.associateBy { it.entityId },
            )
        return Home().apply(HomeInput.Loaded(source))
    }

    private fun Home.nameOf(id: String): String = controls.getValue(ControlId(id)).name

    private fun Home.underDevice(id: String): String = nameUnderDevice(controls.getValue(ControlId(id)))

    // A registry entry as Home Assistant lists it: its next name part is its area where it has one of its own, else
    // its device.
    private fun entity(
        id: String,
        device: String?,
        name: String? = null,
        original: String? = null,
        area: String? = null,
    ) =
        EntityJson(
            entityId = id,
            deviceId = device,
            areaId = area,
            name = name,
            originalName = original,
            nextNamePart = if (area != null) AREA else device?.let { DEVICE },
        )

    private fun state(id: String, friendly: String?) =
        StateJson(
            entityId = id,
            state = "on",
            attributes = JsonObject(friendly?.let { mapOf("friendly_name" to JsonPrimitive(it)) }.orEmpty()),
        )
}

private const val AREA = "area"
private const val DEVICE = "device"
private const val PARENT = "parent_device"
