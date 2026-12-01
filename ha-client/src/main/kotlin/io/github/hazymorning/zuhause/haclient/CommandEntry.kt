package io.github.hazymorning.zuhause.haclient

/** A call on its way: held until it can be written, then written, then answered. */
internal data class CommandEntry(
    val call: Call,
    val pending: Set<ControlId>,
    val expectations: Map<ControlId, ControlState>,
    val messageId: Int? = null,
    val contextId: String? = null,
    val isAnswered: Boolean = false,
    val isTimedOut: Boolean = false,
) {
    val key: Long get() = call.key
    val isHeld: Boolean get() = messageId == null
    val isInFlight: Boolean get() = messageId != null && !isAnswered && !isTimedOut
}
