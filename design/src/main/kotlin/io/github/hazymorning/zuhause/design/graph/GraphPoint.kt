package io.github.hazymorning.zuhause.design.graph

/** A value of a [LineGraph] from [time], in epoch milliseconds, until the next; null where there was none. */
public data class GraphPoint(public val time: Long, public val value: Double?)
