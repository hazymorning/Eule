package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AreaRegistryListMessage
import io.github.hazymorning.zuhause.haclient.protocol.ClientMessage
import io.github.hazymorning.zuhause.haclient.protocol.ContextJson
import io.github.hazymorning.zuhause.haclient.protocol.DeviceRegistryListMessage
import io.github.hazymorning.zuhause.haclient.protocol.EntityChangesJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityRegistryListMessage
import io.github.hazymorning.zuhause.haclient.protocol.EventJson
import io.github.hazymorning.zuhause.haclient.protocol.EventMessage
import io.github.hazymorning.zuhause.haclient.protocol.FeaturesJson
import io.github.hazymorning.zuhause.haclient.protocol.FloorRegistryListMessage
import io.github.hazymorning.zuhause.haclient.protocol.ForecastEventJson
import io.github.hazymorning.zuhause.haclient.protocol.GetConfigMessage
import io.github.hazymorning.zuhause.haclient.protocol.NetworkUrlMessage
import io.github.hazymorning.zuhause.haclient.protocol.ResultMessage
import io.github.hazymorning.zuhause.haclient.protocol.ServerMessage
import io.github.hazymorning.zuhause.haclient.protocol.SubscribeEntitiesMessage
import io.github.hazymorning.zuhause.haclient.protocol.SubscribeEventsMessage
import io.github.hazymorning.zuhause.haclient.protocol.SupportedFeaturesMessage
import io.github.hazymorning.zuhause.haclient.protocol.UnsubscribeEventsMessage
import io.github.hazymorning.zuhause.haclient.protocol.UsagePredictionCommonControlMessage
import io.github.hazymorning.zuhause.haclient.protocol.UsagePredictionJson
import io.github.hazymorning.zuhause.haclient.protocol.WeatherSubscribeForecastMessage
import io.github.hazymorning.zuhause.haclient.protocol.expand
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The life of one authenticated socket: subscribe, load, follow, and write commands. It runs
 * on one thread, so its fields need no locks. It ends only by failing or by being cancelled.
 *
 * A pass that is to take over from another one starts with [isWriting] false: it loads, but writes no command
 * until [writing] completes.
 */
internal class ConnectionPass(private val socket: Socket, private val state: ClientState, isWriting: Boolean) {
    /** Completes once the first load has been applied. */
    val loaded = CompletableDeferred<Unit>()

    /** Completes when this pass may write commands; complete it to let a pass that took over write. */
    val writing = CompletableDeferred<Unit>().apply { if (isWriting) complete(Unit) }
    private val requests = mutableMapOf<Int, CompletableDeferred<ResultMessage>>()
    private val commands = mutableMapOf<Int, Call>()
    private val events = mutableMapOf<Int, String>()
    private val forecasts = mutableSetOf<Int>()
    private val subscriptions = mutableMapOf<Int, SendChannel<JsonElement>>()
    private var forecastControl: ControlId? = null
    private val refetches = mutableMapOf<String, Job>()
    private val changesWhileLoading = mutableListOf<EntityChangesJson>()
    private var isLoading = true
    private var entities = 0
    private var snapshot = CompletableDeferred<EntityChangesJson>()

    // The sign-in this pass serves; once it is forgotten, nothing this pass loads reaches the home.
    private val generation = state.generation

    suspend fun serve(): Nothing =
        coroutineScope {
            launch {
                while (true) {
                    for (message in socket.receive()) receive(message)
                }
            }
            socket.send { SupportedFeaturesMessage(it, FeaturesJson(coalesceMessages = 1)) }
            subscribeEntities()
            // From here a command can be written: the server handles messages in order.
            launch {
                writing.await()
                state.wake.trySend(Unit)
                while (true) {
                    write()
                    state.wake.receive()
                }
            }
            for (type in EVENT_TYPES) events[socket.send { SubscribeEventsMessage(it, type) }] = type
            val config = load()
            loaded.complete(Unit)
            state.learn(config, request { NetworkUrlMessage(it) }?.let { decode(it) }, generation)
            awaitCancellation()
        }

    // Forecasts come from the first weather control. After a load the subscription is made again, because one made
    // while the server started may have gone to a weather control that was not loaded yet; otherwise only when the
    // weather control changed.
    private fun followForecasts(isAfterLoad: Boolean) {
        val control = state.home.value?.run { weatherControls.firstOrNull() }
        if (!isAfterLoad && control == forecastControl) return
        for (old in forecasts) socket.send { UnsubscribeEventsMessage(id = it, subscription = old) }
        forecasts.clear()
        forecastControl = control
        val entity = control?.value ?: return
        for (kind in listOf(DAILY, HOURLY)) {
            forecasts += socket.send { WeatherSubscribeForecastMessage(it, entityId = entity, forecastType = kind) }
        }
    }

    private fun subscribeEntities() {
        snapshot = CompletableDeferred()
        isLoading = true
        entities = socket.send { SubscribeEntitiesMessage(it) }
    }

    // The config, the lists and the state snapshot go in as one input; changes that came meanwhile follow.
    private suspend fun load(): JsonObject =
        coroutineScope {
            val config = async { request { GetConfigMessage(it) }.required().jsonObject }
            val floors = async { request { FloorRegistryListMessage(it) }.required() }
            val areas = async { request { AreaRegistryListMessage(it) }.required() }
            val devices = async { request { DeviceRegistryListMessage(it) }.required() }
            val entityList = async { request { EntityRegistryListMessage(it) }.required() }
            val parsed = config.await().toConfig()
            // The prior is asked for once, at the first load of a running server after sign-in, and then frozen:
            // the server answers only for the current time of day, so asking again would rotate it. A failure
            // counts as empty and is not retried.
            val isPriorDue = parsed.state == RUNNING && state.isPriorDue.getAndSet(false)
            val prior =
                when {
                    !isPriorDue -> {
                        state.home.value
                            ?.run { source.prior }
                            .orEmpty()
                    }

                    parsed.hasUsagePrediction() -> {
                        val answer = request { UsagePredictionCommonControlMessage(id = it, limit = PRIOR_LIMIT) }
                        answer?.let { decode<UsagePredictionJson>(it).entities }.orEmpty()
                    }

                    else -> {
                        emptyList()
                    }
                }
            val source =
                Source(
                    config = parsed,
                    floors = decode(floors.await()),
                    areas = decode(areas.await()),
                    devices = decode(devices.await()),
                    entities = decode(entityList.await()),
                    states = snapshot.await().a.mapValues { (id, compressed) -> compressed.expand(id) },
                    prior = prior,
                )
            state.update(HomeInput.Loaded(source), generation)
            changesWhileLoading.forEach { state.update(HomeInput.StatesChanged(it), generation) }
            changesWhileLoading.clear()
            isLoading = false
            state.loaded(isRunning = source.isRunning, generation = generation)
            followForecasts(isAfterLoad = true)
            config.await()
        }

    // Writes every held call that can go now. Each is marked written before its bytes go out: the hold timer runs
    // on another thread, and a call it has dropped must never reach the server.
    private fun write() {
        val home = state.home.value ?: return
        for (entry in home.commands.writable()) {
            val id = socket.nextId()
            val after = state.update(HomeInput.Written(entry.key, id), generation)
            val isClaimed = after?.run { commands.entries.any { it.key == entry.key && it.messageId == id } } == true
            if (!isClaimed) continue
            commands[id] = entry.call
            socket.send(entry.call.toMessage(id))
            state.after(ANSWER_TIMEOUT, HomeInput.TimedOut(entry.key))
            state.after(LATE_ANSWER, HomeInput.LateAnswerOver(entry.key))
        }
    }

    private fun CoroutineScope.receive(message: ServerMessage) {
        if (message is ResultMessage) answer(message)
        if (message !is EventMessage) return
        when (message.id) {
            entities -> {
                statesChanged(decode(message.event))
            }

            in forecasts -> {
                val forecast = decode<ForecastEventJson>(message.event)
                state.update(HomeInput.ForecastReceived(forecast.type, forecast.forecast.orEmpty()), generation)
            }

            in events -> {
                refetchLater(decode<EventJson>(message.event).eventType)
            }

            in subscriptions -> {
                subscriptions[message.id]?.trySend(message.event)
            }
        }
    }

    private fun answer(message: ResultMessage) {
        requests.remove(message.id)?.complete(message)
        if (!message.success) subscriptions.remove(message.id)?.close()
        val call = commands.remove(message.id) ?: return
        val context = (message.result as? JsonObject)?.get("context")?.let { decode<ContextJson>(it) }
        val answered =
            HomeInput.Answered(
                messageId = message.id,
                isSuccess = message.success,
                contextId = context?.id,
                refusal = message.error?.message,
            )
        state.update(answered, generation)
        if (message.success) state.after(call.command.confirmationWindow, HomeInput.WindowOver(call.key))
        write()
    }

    private fun statesChanged(changes: EntityChangesJson) {
        when {
            !snapshot.isCompleted -> snapshot.complete(changes)
            isLoading -> changesWhileLoading += changes
            else -> state.update(HomeInput.StatesChanged(changes), generation)
        }
        if (!isLoading) followForecasts(isAfterLoad = false)
    }

    // A registry or the config changed: fetch it again 500 ms after the last event, as the frontend does.
    private fun CoroutineScope.refetchLater(eventType: String) {
        refetches.remove(eventType)?.cancel()
        refetches[eventType] =
            launch {
                delay(REFETCH_DELAY)
                val list = lists[eventType]?.let { build -> request(build).required() }
                val input =
                    when (eventType) {
                        FLOORS -> HomeInput.Fetched(floors = list?.let { decode(it) })
                        AREAS -> HomeInput.Fetched(areas = list?.let { decode(it) })
                        DEVICES -> HomeInput.Fetched(devices = list?.let { decode(it) })
                        ENTITIES -> HomeInput.Fetched(entities = list?.let { decode(it) })
                        else -> configFetched(request { GetConfigMessage(it) }.required())
                    }
                if (input != null) state.update(input, generation)
                followForecasts(isAfterLoad = false)
            }
    }

    // When the server has just finished starting, the lists and a new state snapshot replace what was merged
    // while it started; the new snapshot holds every state, so nothing between the two is missed.
    private suspend fun configFetched(config: JsonElement): HomeInput? {
        val parsed = config.toConfig()
        val wasRunning = state.home.value?.isRunning == true
        val isNowRunning = parsed.state == RUNNING && !wasRunning
        if (!isNowRunning) return HomeInput.Fetched(config = parsed)
        val old = entities
        socket.send { UnsubscribeEventsMessage(id = it, subscription = old) }
        subscribeEntities()
        load()
        return null
    }

    /** Asks the server [build]'s question on this socket and waits for its answer; null when it refused. */
    suspend fun request(build: (Int) -> ClientMessage): JsonElement? = result(build)?.takeIf { it.success }?.result

    /** The server's answer to [build]'s question on this socket; null when the socket has closed. */
    suspend fun result(build: (Int) -> ClientMessage): ResultMessage? {
        val answer = CompletableDeferred<ResultMessage>()
        val id =
            try {
                socket.send(build)
            } catch (_: IOException) {
                return null
            }
        requests[id] = answer
        return answer.await()
    }

    /**
     * The events of the subscription [build] makes on this socket, until collection stops, when it is ended on the
     * server too; they end when the server refuses it or the socket has closed. Collected on the pass's lane.
     */
    fun events(build: (Int) -> ClientMessage): Flow<JsonElement> =
        channelFlow {
            val id =
                try {
                    socket.send(build)
                } catch (_: IOException) {
                    return@channelFlow
                }
            subscriptions[id] = channel
            awaitClose {
                // One the server refused is gone already.
                if (subscriptions.remove(id) != null) {
                    try {
                        socket.send { UnsubscribeEventsMessage(id = it, subscription = id) }
                    } catch (_: IOException) {
                        // The socket has closed, and the subscription with it.
                    }
                }
            }
        }
}

private fun JsonElement?.required(): JsonElement = this ?: throw IOException("The server refused a request")

private inline fun <reified T> decode(element: JsonElement): T = protocolJson.decodeFromJsonElement(element)

private const val FLOORS = "floor_registry_updated"
private const val AREAS = "area_registry_updated"
private const val DEVICES = "device_registry_updated"
private const val ENTITIES = "entity_registry_updated"
private val EVENT_TYPES = listOf("core_config_updated", AREAS, FLOORS, DEVICES, ENTITIES)
private val lists: Map<String, (Int) -> ClientMessage> =
    mapOf(
        FLOORS to ::FloorRegistryListMessage,
        AREAS to ::AreaRegistryListMessage,
        DEVICES to ::DeviceRegistryListMessage,
        ENTITIES to ::EntityRegistryListMessage,
    )
private const val PRIOR_LIMIT = 24
private val REFETCH_DELAY = 500.milliseconds
private val ANSWER_TIMEOUT = 10.seconds
private val LATE_ANSWER = 30.seconds
private val CONFIRMATION_WINDOW = 5.seconds

// A group changes once each member has followed, and some integrations report it only at their next poll (LinkPlay
// and Squeezebox every 5 seconds). A robot vacuum reports a run only once it is under way, many through the cloud.
private val SLOW_WINDOW = 15.seconds

private val Command.confirmationWindow: Duration
    get() =
        when (this) {
            is Command.Join, is Command.Unjoin, is Command.Vacuum, is Command.SetFanSpeed -> SLOW_WINDOW
            else -> CONFIRMATION_WINDOW
        }
