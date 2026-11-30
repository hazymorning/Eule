package proto

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotApplyConflictException
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

private fun ms(nanos: Long) = "%.2f ms".format(nanos / 1e6)

fun buildHome(data: File, initial: JsonObject): Home {
    val areas = Json.parseToJsonElement(File(data, "areas.json").readText()).jsonArray.map { it.jsonObject }
    val devices = Json.parseToJsonElement(File(data, "devices.json").readText()).jsonArray.map { it.jsonObject }
    val entities = Json.parseToJsonElement(File(data, "entities.json").readText()).jsonObject["entities"]!!.jsonArray
        .map { it.jsonObject }
    val deviceRoom = devices.associate { it.string("id")!! to it.string("area_id") }
    val controls = entities.map { entry ->
        val entityId = entry.string("ei")!!
        val deviceId = entry.string("di")
        val attributes = initial[entityId]?.jsonObject?.get("a")?.jsonObject
        Control(
            id = ControlId(entityId),
            name = entry.string("en") ?: attributes?.string("friendly_name") ?: entityId,
            deviceId = deviceId,
            roomId = entry.string("ai") ?: deviceId?.let { deviceRoom[it] },
            isAuxiliary = entry["ec"]?.jsonPrimitive?.intOrNull != null ||
                entry["hb"]?.jsonPrimitive?.booleanOrNull == true,
        )
    }
    return Home(
        rooms = areas.map { Room(it.string("area_id")!!, it.string("name")!!, it.string("floor_id")) },
        devices = devices.map {
            Device(it.string("id")!!, it.string("name_by_user") ?: it.string("name") ?: "", it.string("area_id"))
        },
        controls = controls,
    )
}

fun main() {
    val data = File("data")
    val initial = Json.parseToJsonElement(File(data, "initial.json").readText()).jsonObject["a"]!!.jsonObject
    val churn = Json.parseToJsonElement(File(data, "churn.json").readText()).jsonArray
        .map { it.jsonObject["event"]!!.jsonObject }
    val home = buildHome(data, initial)
    val initialRaw = initial.mapValues { parseCompressed(it.value.jsonObject) }
    val writer = Executors.newSingleThreadExecutor { Thread(it, "writer") }.asCoroutineDispatcher()
    println("grown: ${home.rooms.size} rooms, ${home.devices.size} devices, ${home.controls.size} controls " +
        "(${home.controls.count { !it.isAuxiliary }} not auxiliary), ${initialRaw.size} states, " +
        "${churn.size} recorded state messages")

    // S1, S2: fine-grained cells against one immutable map, replaying the recorded churn.
    val live = LiveHome()
    runBlocking(writer) { live.replaceAll(home, initialRaw) }
    Counters.reset()
    Harness { FineRoot(live) }.use { harness ->
        println("\nS1 fine: first composition: presenter ${Counters.presenter}, screen ${Counters.screen}, " +
            "status ${Counters.status}, cards ${Counters.cards}")
        repeat(3) { round ->
            runBlocking(writer) { live.replaceAll(home, initialRaw) }
            harness.drain()
            Counters.reset()
            var changed = 0
            var applyNanos = 0L
            var maxApply = 0L
            var composeNanos = 0L
            for (event in churn) {
                val started = System.nanoTime()
                changed += runBlocking(writer) { live.applyEvent(event) }
                val took = System.nanoTime() - started
                applyNanos += took
                maxApply = maxOf(maxApply, took)
                composeNanos += harness.drain()
            }
            println("S2 fine round ${round + 1}: ${churn.size} messages changed $changed control states; " +
                "recomposed presenter ${Counters.presenter}, screen ${Counters.screen}, status ${Counters.status}, " +
                "cards ${Counters.cards}; writer apply total ${ms(applyNanos)} (max ${ms(maxApply)}), " +
                "frames total ${ms(composeNanos)}")
        }
    }

    val ids = home.controls.filterNot { it.isAuxiliary }.map { it.id }.filter { initialRaw.containsKey(it.value) }
    val mappedInitial = initialRaw.entries.associate { ControlId(it.key) to controlState(it.key, it.value) }
    val replay = run {
        val raw = HashMap(initialRaw)
        churn.map { event ->
            val out = HashMap<ControlId, ControlState>()
            event["a"]?.jsonObject?.forEach { (id, json) ->
                val state = parseCompressed(json.jsonObject); raw[id] = state; out[ControlId(id)] = controlState(id, state)
            }
            event["c"]?.jsonObject?.forEach { (id, diff) ->
                val state = raw[id]?.applyDiff(diff.jsonObject) ?: return@forEach
                raw[id] = state; out[ControlId(id)] = controlState(id, state)
            }
            out
        }
    }
    val visible = ids.toSet()
    println("synthetic churn: ${replay.count { changes -> changes.keys.any { it in visible } }} of ${replay.size} " +
        "messages change a control that has a card")
    val coarse = CoarseHome()
    runBlocking(writer) { Snapshot.withMutableSnapshot { coarse.states = mappedInitial } }
    Counters.reset()
    Harness { CoarseRoot(coarse, ids) }.use { harness ->
        println("\nS1 coarse: first composition: screen ${Counters.coarseScreen}, cards ${Counters.coarseCards}")
        repeat(3) { round ->
            runBlocking(writer) { Snapshot.withMutableSnapshot { coarse.states = mappedInitial } }
            harness.drain()
            Counters.reset()
            var applyNanos = 0L
            var composeNanos = 0L
            for (changes in replay) {
                val started = System.nanoTime()
                runBlocking(writer) { Snapshot.withMutableSnapshot { coarse.states = coarse.states + changes } }
                applyNanos += System.nanoTime() - started
                composeNanos += harness.drain()
            }
            println("S2 coarse round ${round + 1}: recomposed screen ${Counters.coarseScreen}, " +
                "status ${Counters.coarseStatus}, cards ${Counters.coarseCards}; writer apply total ${ms(applyNanos)}, " +
                "frames total ${ms(composeNanos)}")
        }
    }

    // S3: atomic batches. A reader in its own snapshot never sees half a batch; plain global writes it does.
    val cells = List(370) { mutableStateOf(0) }
    fun atomicity(batched: Boolean): Pair<Int, Int> {
        val done = AtomicBoolean(false)
        val mixed = AtomicInteger()
        val reads = AtomicInteger()
        val reader = thread {
            while (!done.get()) {
                val snapshot = Snapshot.takeSnapshot()
                snapshot.enter {
                    val first = cells[0].value
                    if (cells.any { it.value != first }) mixed.incrementAndGet()
                }
                snapshot.dispose()
                reads.incrementAndGet()
            }
        }
        val writerThread = thread {
            for (generation in 1..3000) {
                if (batched) {
                    Snapshot.withMutableSnapshot { cells.forEach { it.value = generation } }
                } else {
                    cells.forEach { it.value = generation }
                    Snapshot.sendApplyNotifications()
                }
            }
        }
        writerThread.join()
        done.set(true)
        reader.join()
        return mixed.get() to reads.get()
    }
    val (mixedBatched, readsBatched) = atomicity(batched = true)
    val (mixedPlain, readsPlain) = atomicity(batched = false)
    println("\nS3 atomicity: withMutableSnapshot batches: $mixedBatched of $readsBatched reads saw a mixed home; " +
        "plain global writes: $mixedPlain of $readsPlain reads saw a mixed home")

    // S3b: two writers on the same object conflict; this is why the client has one writer.
    val shared = mutableStateOf(0)
    val conflicts = AtomicInteger()
    val writers = List(2) {
        thread {
            repeat(20_000) {
                try {
                    Snapshot.withMutableSnapshot { shared.value = shared.value + 1 }
                } catch (_: SnapshotApplyConflictException) {
                    conflicts.incrementAndGet()
                }
            }
        }
    }
    writers.forEach { it.join() }
    println("S3b two writers, 40000 increments: ${conflicts.get()} apply conflicts thrown, " +
        "${40_000 - conflicts.get() - shared.value} increments lost without an error, final value ${shared.value}")

    // S4: reconciliation sequences, step by step, each step applied atomically.
    fun sequence(name: String, start: ControlState, vararg steps: (LiveControl) -> Unit) {
        val control = LiveControl(ControlId("light.test"), start)
        val shown = mutableListOf(control.shown)
        for (step in steps) {
            Snapshot.withMutableSnapshot { step(control) }
            shown += control.shown
        }
        val text = shown.joinToString(" -> ") {
            when (it) {
                is ControlState.On -> "on(${it.brightness})"
                ControlState.Off -> "off"
                else -> it.toString()
            }
        }
        println("  $name: $text | pending ${control.pending != null}, error ${control.error}")
    }
    println("\nS4 reconciliation (shown state after each step)")
    sequence("state before result (observed order)", ControlState.Off,
        { it.begin(1, ControlState.On(102), 0) }, { it.receive(ControlState.On(102), "ctxA") },
        { it.result(1, "ctxA", null, 2) })
    sequence("result before state (slow device)", ControlState.Off,
        { it.begin(1, ControlState.On(102), 0) }, { it.result(1, "ctxB", null, 3) },
        { it.receive(ControlState.On(102), "ctxB") })
    sequence("rejected", ControlState.Off,
        { it.begin(1, ControlState.On(255), 0) }, { it.result(1, null, CommandError.Rejected, 1) })
    sequence("accepted, never reported", ControlState.Off,
        { it.begin(1, ControlState.On(), 0) }, { it.result(1, "ctxD", null, 5) }, { it.tick(3_000) },
        { it.tick(5_006) })
    sequence("drag 40% then 60%, stale report in between", ControlState.Off,
        { it.begin(1, ControlState.On(102), 0) }, { it.begin(2, ControlState.On(153), 40) },
        { it.receive(ControlState.On(102), "ctx1") }, { it.result(1, "ctx1", null, 60) },
        { it.result(2, "ctx2", null, 90) }, { it.receive(ControlState.On(153), "ctx2") })
    sequence("clamped by Home Assistant", ControlState.Off,
        { it.begin(1, ControlState.On(1), 0) }, { it.receive(ControlState.On(3), "ctxF") },
        { it.result(1, "ctxF", null, 2) })
    sequence("no-op (already on)", ControlState.On(102),
        { it.begin(1, ControlState.On(102), 0) }, { it.result(1, "ctxG", null, 1) })
    sequence("becomes unavailable while pending", ControlState.Off,
        { it.begin(1, ControlState.On(), 0) }, { it.receive(ControlState.Unavailable, "ctxH") })

    // S4b: a tap seen by the composition: hop to the writer, then the next frame.
    val tapped = live.home.controls.first { it.id.value.startsWith("light.") && !it.isAuxiliary }.id
    Counters.watched = tapped
    Harness { FineRoot(live) }.use { harness ->
        Counters.reset()
        val cell = live.control(tapped)!!
        val before = cell.state
        val target = if (before is ControlState.On) ControlState.Off else ControlState.On(200)
        val started = System.nanoTime()
        runBlocking(writer) { Snapshot.withMutableSnapshot { cell.begin(99, target, 0) } }
        val hop = System.nanoTime() - started
        val frame = harness.drain()
        println("\nS4b tap on $tapped: writer hop and apply ${ms(hop)}, frame work ${ms(frame)}; " +
            "cards recomposed ${Counters.cards}, status ${Counters.status}, screen ${Counters.screen}; " +
            "state before $before, card saw ${Counters.shownLog}")
    }

    // S5: the last known state on disk.
    val json = Json { encodeDefaults = false }
    val record = live.lastKnownState(System.currentTimeMillis())
    var started = System.nanoTime()
    val text = json.encodeToString(LastKnownState.serializer(), record)
    val encodeCold = System.nanoTime() - started
    started = System.nanoTime()
    val back = json.decodeFromString(LastKnownState.serializer(), text)
    val decodeCold = System.nanoTime() - started
    val warm = List(30) {
        val begin = System.nanoTime()
        json.decodeFromString(LastKnownState.serializer(), text)
        System.nanoTime() - begin
    }.sorted()
    println("\nS5 last known state: ${text.toByteArray().size} bytes for ${record.states.size} states; " +
        "encode cold ${ms(encodeCold)}, decode cold ${ms(decodeCold)}, decode warm median ${ms(warm[15])}; " +
        "round trip equal: ${back == record}")
    started = System.nanoTime()
    runBlocking(writer) { live.replaceAll(back.home, initialRaw) }
    println("S5 full resync applied in one batch: ${ms(System.nanoTime() - started)}")

    writer.close()
}
