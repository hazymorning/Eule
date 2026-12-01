package io.github.hazymorning.zuhause.backdrop

import kotlinx.serialization.Serializable

/** A window's size in dp, as stored. */
@Serializable
data class WindowRecord(val width: Float, val height: Float)
