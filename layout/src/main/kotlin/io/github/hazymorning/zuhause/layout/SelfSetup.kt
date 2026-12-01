package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.RoomId
import java.text.Collator
import java.util.Locale

/** Computing the generated layout from what the server knows. Pure: the same home and input give the same layout. */
public object SelfSetup {
    public fun generate(home: Home, input: SetupInput): GeneratedLayout {
        val cardUnits = cardUnitsOf(home)
        val units = cardUnits.units
        val early = units.associate { it.key to it.leftOutByName(input.leftOutWords) }
        val shown = units.filter { it.absorbedBy == null && early[it.key] == null }
        val byServer = placedByServer(units, home)
        val unplaced = shown.filter { it.key !in byServer }
        val rooms = setupRooms(home, input)
        val roomChoices = rooms.sortedBy { bucketOf(it.level, home.levels) }.map { it.id to it.words }
        val byName = unplaced.mapNotNull { unit -> bestRoom(unit.names, roomChoices)?.let { unit.key to it } }
        val placed = byServer + byName
        val roomOf = units.associate { it.key to (placed[it.absorbedBy ?: it.key] ?: RoomId.More) }
        val inRoom = { room: SetupRoom -> shown.filter { roomOf[it.key] == room.id } }
        val readings = rooms.associate { room -> room.id to readingsOf(room, inRoom(room)) }
        val cards =
            units.map { unit ->
                val room = roomOf.getValue(unit.key)
                val roomReadings = readings[room]?.let { it.first + it.second }.orEmpty()
                val leftOut = early[unit.key] ?: unit.leftOutByRoom(room == RoomId.More, roomReadings)
                GeneratedCard(unit, room, leftOut)
            }
        val more = SetupRoom(id = RoomId.More, name = null, level = null, words = WordSet.None)
        val collator = Collator.getInstance(Locale.forLanguageTag(home.language))
        collator.strength = Collator.SECONDARY
        val generatedRooms =
            (rooms + more).orderedBy(home, input.use.roomOrder).map { room ->
                val (temperature, humidity) = readings[room.id] ?: Pair(emptyList(), emptyList())
                val inRoom = cards.filter { it.room == room.id }
                val groups = groupsOf(room = room, cards = inRoom, input = input, collator = collator)
                GeneratedRoom(
                    room = room,
                    bucket = bucketOf(room.level, home.levels),
                    groups = groups,
                    temperatureSources = temperature,
                    humiditySources = humidity,
                )
            }
        return GeneratedLayout(
            proposal = proposalOf(shown = shown, unplaced = unplaced, serverRooms = home.rooms, input = input),
            rooms = generatedRooms,
            cards = cards.associateBy { it.key },
            linkedKeys = cardUnits.linkedKeys,
            home = home,
            input = input,
        )
    }
}

// Server rooms in the server's order, then the live proposal rooms, then the created rooms.
private fun setupRooms(home: Home, input: SetupInput): List<SetupRoom> {
    val classes = input.roomWords
    val serverRooms =
        home.rooms.map { room ->
            SetupRoom(
                id = room.id,
                name = room.name,
                level = room.level,
                words = roomWordsOf(room.name, room.aliases, classes),
                temperatureSource = room.temperatureSource,
                humiditySource = room.humiditySource,
            )
        }
    val proposed =
        liveProposalRooms(input.proposal, home.rooms, classes).map { room ->
            val words = classes.first { it.classId == room.classId }.wordSet
            SetupRoom(id = room.id, name = room.name, level = null, words = words, isProposal = true)
        }
    val created =
        input.createdRooms.map { room ->
            val words = createdWords(room.words, classes)
            SetupRoom(id = room.room, name = room.name, level = null, words = words, isCreated = true)
        }
    return serverRooms + proposed + created
}

// S2 and S4 place by the server room a unit is in; S7 adds the server room that reads its temperature or humidity
// from the unit, then for a scene the one room that holds every control it includes.
private fun placedByServer(units: List<CardUnit>, home: Home): Map<CardKey, RoomId> {
    val readers = mutableMapOf<ControlId, RoomId>()
    for (room in home.rooms) {
        listOfNotNull(room.temperatureSource, room.humiditySource).forEach { readers.putIfAbsent(it, room.id) }
    }
    val placed = units.mapNotNull { unit -> (unit.room ?: readers[unit.main.id])?.let { unit.key to it } }.toMap()
    // A control belongs to the card of its unit, or else to the group card that includes it.
    val groups = units.filter { it.main.cardType != CardType.Scene }
    val cardOf =
        groups.flatMap { unit -> unit.main.includes.map { it to unit.key } }.toMap() +
            units.flatMap { unit -> unit.controls.map { it.id to (unit.absorbedBy ?: unit.key) } }
    val scenes = units.filter { it.main.cardType == CardType.Scene && it.key !in placed }
    return placed +
        scenes.mapNotNull { scene ->
            val rooms = scene.main.includes.mapTo(mutableSetOf()) { cardOf[it]?.let(placed::get) }
            rooms.singleOrNull()?.let { scene.key to it }
        }
}

// S9: the room's temperature and humidity sources, from its [units] that are not left out by name.
private fun readingsOf(room: SetupRoom, units: List<CardUnit>): Pair<List<ControlId>, List<ControlId>> {
    fun own(kind: ControlKind) = units.filter { it.isReadingOnly && it.main.kind == kind }.map { it.main.id }
    val climate = units.filter { it.main.cardType == CardType.Climate }.map { it.main.id }
    val temperature = room.temperatureSource?.let(::listOf) ?: own(ControlKind.Temperature).ifEmpty { climate }
    return temperature to (room.humiditySource?.let(::listOf) ?: own(ControlKind.Humidity))
}

// S10 before use: by bucket, More last, and within a bucket in base order rearranged by the last re-rank's room order.
private fun List<SetupRoom>.orderedBy(home: Home, roomOrder: List<RoomId>): List<SetupRoom> =
    groupBy { if (it.id == RoomId.More) Int.MAX_VALUE else bucketOf(it.level, home.levels) }
        .toSortedMap()
        .values
        .flatMap { rooms -> rooms.inOrderOf(roomOrder.mapNotNull { id -> rooms.find { it.id == id } }) }
