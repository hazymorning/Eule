package io.github.hazymorning.zuhause.haclient

/** A value a control measured from [time], in epoch milliseconds, until its next reading; null while it had none. */
public data class Reading(public val time: Long, public val value: Double?)
