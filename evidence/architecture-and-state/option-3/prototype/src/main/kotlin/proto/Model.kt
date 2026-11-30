package proto

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
value class ControlId(val value: String)

@Immutable
@Serializable
sealed interface ControlState {
    @Serializable @SerialName("off") data object Off : ControlState
    @Serializable @SerialName("on") data class On(
        val brightness: Int? = null,
        val colourTemperatureKelvin: Int? = null,
    ) : ControlState
    @Serializable @SerialName("value") data class Value(val text: String, val unit: String? = null) : ControlState
    @Serializable @SerialName("unavailable") data object Unavailable : ControlState
    @Serializable @SerialName("unknown") data object Unknown : ControlState
}

@Immutable
@Serializable
data class Control(
    val id: ControlId,
    val name: String,
    val deviceId: String? = null,
    val roomId: String? = null,
    val isAuxiliary: Boolean = false,
)

@Immutable
@Serializable
data class Room(val id: String, val name: String, val levelId: String? = null)

@Immutable
@Serializable
data class Device(val id: String, val name: String, val roomId: String? = null)

/** Structure only. Replaced as a whole when a registry changes; never touched by state changes. */
@Immutable
@Serializable
data class Home(val rooms: List<Room>, val devices: List<Device>, val controls: List<Control>)

@Serializable
data class LastKnownState(
    val home: Home,
    val states: Map<ControlId, ControlState>,
    val savedAtMillis: Long,
)

enum class CommandError { Rejected, NotReachable, NoResponse, TimedOut, NotConnected }

@Immutable
data class Pending(
    val sequence: Long,
    val expected: ControlState,
    val sentAtMillis: Long,
    val contextId: String? = null,
    val resultAtMillis: Long? = null,
)

/**
 * One control's live cell. Every write happens on the client's single writer, inside
 * Snapshot.withMutableSnapshot; the UI only reads.
 */
@Stable
class LiveControl(val id: ControlId, initial: ControlState) {
    var state: ControlState by mutableStateOf(initial)
        private set
    var pending: Pending? by mutableStateOf(null)
        private set
    var error: CommandError? by mutableStateOf(null)
        private set

    /** Writer-confined; not snapshot state because nothing in the UI reads it. */
    private var lastContextId: String? = null

    val shown: ControlState get() = pending?.expected ?: state

    fun receive(newState: ControlState, contextId: String?) {
        state = newState
        lastContextId = contextId
        val current = pending ?: return
        if (newState == ControlState.Unavailable) {
            pending = null
            error = CommandError.NotReachable
        } else if (newState.confirms(current.expected) || (current.contextId != null && current.contextId == contextId)) {
            pending = null
        }
    }

    fun begin(sequence: Long, expected: ControlState, now: Long) {
        pending = Pending(sequence, expected, now)
        error = null
    }

    fun result(sequence: Long, contextId: String?, failure: CommandError?, now: Long) {
        val current = pending ?: return
        if (current.sequence != sequence) return
        pending = when {
            failure != null -> null.also { error = failure }
            state.confirms(current.expected) || (contextId != null && lastContextId == contextId) -> null
            state == ControlState.Unavailable -> null.also { error = CommandError.NotReachable }
            else -> current.copy(contextId = contextId, resultAtMillis = now)
        }
    }

    fun tick(now: Long) {
        val current = pending ?: return
        val resultAt = current.resultAtMillis
        if (resultAt != null && now - resultAt > SETTLE_MILLIS) {
            pending = null
            error = CommandError.NoResponse
        } else if (resultAt == null && now - current.sentAtMillis > TIMEOUT_MILLIS) {
            pending = null
            error = CommandError.TimedOut
        }
    }

    companion object {
        /** Home Assistant keeps a call's context on an entity for 5 s (CONTEXT_RECENT_TIME_SECONDS). */
        const val SETTLE_MILLIS = 5_000L
        const val TIMEOUT_MILLIS = 10_000L
    }
}

fun ControlState.confirms(expected: ControlState): Boolean = when (expected) {
    is ControlState.On -> this is ControlState.On &&
        (expected.brightness == null || (brightness != null && kotlin.math.abs(brightness - expected.brightness) <= 2))
    else -> this == expected
}
