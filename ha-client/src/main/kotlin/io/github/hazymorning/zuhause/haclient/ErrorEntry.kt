package io.github.hazymorning.zuhause.haclient

/** A command error, kept with what the failed [command] expected, so the error clears once that is reached. */
internal data class ErrorEntry(
    val error: CommandError,
    val key: Long,
    val expectation: ControlState?,
    val command: Command? = null,
)
