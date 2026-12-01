package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** An event of a calendar; [start] and [end] are epoch milliseconds, an all-day event's from the server's midnight. */
@Serializable
public data class CalendarEvent(
    public val title: String,
    public val start: Long,
    public val end: Long,
    public val isAllDay: Boolean,
)
