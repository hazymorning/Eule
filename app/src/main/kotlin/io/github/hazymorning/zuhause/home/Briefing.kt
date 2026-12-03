package io.github.hazymorning.zuhause.home


/** What Home's band tells from live states only: what stands open and how many lights are on. */
data class Briefing(
    val openDoors: List<String> = emptyList(),
    val openWindows: List<String> = emptyList(),
    val lightsOn: Int = 0,
    val hasLights: Boolean = false,
)
