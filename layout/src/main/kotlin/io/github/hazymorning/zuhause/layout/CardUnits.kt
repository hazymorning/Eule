package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.Device
import io.github.hazymorning.zuhause.haclient.DeviceId
import io.github.hazymorning.zuhause.haclient.Home

/** A home's card units, and the keys of linked devices that stored changes may use for the card they make together. */
internal data class CardUnits(val units: List<CardUnit>, val linkedKeys: Map<CardKey, CardKey>)

/** S2 to S4: a unit per device, linked devices merged, cards for loose scenes, groups and placed controls, groups. */
internal fun cardUnitsOf(home: Home): CardUnits {
    val devices = home.devices.associateBy { it.id }
    val eligible = home.controls.values.filter { !it.isAuxiliary }
    val byDevice = eligible.filter { it.device in devices }.groupBy { it.device }
    val split = home.devices.flatMap { device -> deviceUnits(device, byDevice[device.id].orEmpty()) }
    val (deviceUnits, ownRoom) = split.partition { it.key is CardKey.OfDevice }
    val merged = mergedLinked(deviceUnits)
    val isLoose = { control: Control ->
        val isPlaced = control.cardType == CardType.Scene || control.includes.isNotEmpty() || control.room != null
        control.device !in devices && isPlaced
    }
    val loose =
        eligible
            .filter(isLoose)
            .map { CardUnit(key = CardKey.OfControl(it.id), controls = listOf(it), device = null, room = it.room) }
    return CardUnits(absorbed(merged.units + ownRoom + loose), merged.linkedKeys)
}

private val byMainRank = compareBy<Control> { it.mainRank }.thenBy { it.id.value }

// A control placed in another room than its device is a card of its own there: the control's own room wins.
private fun deviceUnits(device: Device, controls: List<Control>): List<CardUnit> {
    val (own, rest) = controls.partition { it.room != null && it.room != device.room }
    val main = rest.sortedWith(byMainRank)
    val unit = main.takeIf { it.isNotEmpty() }?.let { deviceUnit(CardKey.OfDevice(device.id), it, device) }
    val ownUnits = own.map { control -> deviceUnit(CardKey.OfControl(control.id), listOf(control), device) }
    return listOfNotNull(unit) + ownUnits
}

private fun deviceUnit(key: CardKey, controls: List<Control>, device: Device) =
    CardUnit(key = key, controls = controls, device = device, room = controls.first().room ?: device.room)

// Linked devices make one card, keyed by the member whose main control stands for its device most; on a tie, the
// member with the lower device id, the order [members] are in.
private fun mergedLinked(units: List<CardUnit>): CardUnits {
    val byDevice = units.mapNotNull { unit -> unit.device?.let { it.id to unit } }.toMap()
    val seen = mutableSetOf<DeviceId>()
    val linkedKeys = mutableMapOf<CardKey, CardKey>()
    val merged = mutableListOf<CardUnit>()
    for (id in byDevice.keys) {
        if (id in seen) continue
        val members = linkedClosure(id, byDevice).toSortedMap(compareBy { it.value }).values
        seen += members.mapNotNull { it.device?.id }
        val first = members.minBy { it.main.mainRank }
        members.filter { it !== first }.forEach { linkedKeys[it.key] = first.key }
        val controls = members.flatMap { it.controls }.sortedWith(byMainRank)
        merged += first.copy(controls = controls, room = first.room ?: members.firstNotNullOfOrNull { it.room })
    }
    return CardUnits(merged, linkedKeys)
}

private fun linkedClosure(start: DeviceId, units: Map<DeviceId, CardUnit>): Map<DeviceId, CardUnit> {
    val found = linkedSetOf(start)
    val queue = ArrayDeque(listOf(start))
    while (queue.isNotEmpty()) {
        val linked = units[queue.removeFirst()]?.device?.linked.orEmpty()
        linked.filter { it in units && found.add(it) }.forEach(queue::addLast)
    }
    return found.associateWith(units::getValue)
}

// S4: a group's light, switch or cover card takes in its member units when they and the group share one room or
// have none. When they span several rooms, the group gets no card and the members keep theirs.
private fun absorbed(units: List<CardUnit>): List<CardUnit> {
    val result = units.associateBy { it.key }.toMutableMap()
    val groups = units.filter { it.main.includes.isNotEmpty() && it.main.cardType in groupTypes }
    for (group in groups) {
        val isFree = result[group.key]?.absorbedBy == null
        val members = result.values.filter { it.absorbedBy == null && it.main.id in group.main.includes }
        val rooms = (members.mapNotNull { it.room } + listOfNotNull(group.room)).toSet()
        if (isFree && rooms.size > 1) {
            result.remove(group.key)
        } else if (isFree && members.isNotEmpty()) {
            members.forEach { result[it.key] = it.copy(absorbedBy = group.key) }
            result[group.key] = group.copy(room = rooms.firstOrNull(), includes = members.map { it.key })
        }
    }
    return units.mapNotNull { result[it.key] }
}

internal val groupTypes: Set<CardType> = setOf(CardType.Light, CardType.Switch, CardType.Cover)
