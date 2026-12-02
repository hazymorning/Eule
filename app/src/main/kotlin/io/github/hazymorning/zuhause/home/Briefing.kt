package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.haclient.CalendarEvent

/** What the greeting tells from live states only: today's next event, what stands open, how many lights are on. */
data class Briefing(
    val event: CalendarEvent? = null,
    val openDoors: List<String> = emptyList(),
    val openWindows: List<String> = emptyList(),
    val lightsOn: Int = 0,
    val hasLights: Boolean = false,
)
