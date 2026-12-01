package io.github.hazymorning.zuhause.home

import kotlinx.serialization.Serializable

/** The kind of a status part; a status sheet is kept by the kinds it shows. */
@Serializable
enum class StatusKind { Water, Smoke, Gas, Jammed, Unlocked, Open, LightsOn }
