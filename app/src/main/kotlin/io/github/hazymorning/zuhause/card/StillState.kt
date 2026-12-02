package io.github.hazymorning.zuhause.card

/** What a camera shows: its latest [still], if any, and whether the last try brought none ([isMissing]). */
data class StillState(val still: Still?, val isMissing: Boolean = false)
