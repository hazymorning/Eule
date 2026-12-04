package io.github.hazymorning.zuhause.haclient

/**
 * A call on its way: held until it can be written, then written, then answered. [pending] starts as everything it
 * changes: its targets, and the players a join takes in. Of these, [followed] have reported a change the call caused
 * that is not yet what it expects, as a lamp does on its way to a brightness.
 */
internal data class CommandEntry(
    val call: Call,
    val pending: Set<ControlId>,
    val expectations: Map<ControlId, ControlState>,
    val messageId: Int? = null,
    val contextId: String? = null,
    val isAnswered: Boolean = false,
    val isTimedOut: Boolean = false,
    val followed: Set<ControlId> = emptySet(),
) {
    val key: Long get() = call.key
    val covered: Set<ControlId> get() = call.targets.toSet() + expectations.keys
    val isHeld: Boolean get() = messageId == null
    val isInFlight: Boolean get() = messageId != null && !isAnswered && !isTimedOut
}
