package io.github.hazymorning.zuhause.home


/** What Home's head tells from live states only: how many lights are on, and whether the home has any. */
data class Briefing(val lightsOn: Int = 0, val hasLights: Boolean = false)
