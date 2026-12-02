package io.github.hazymorning.zuhause.design.sheet

/** Whether a device is among the favourites, and how to change that from its sheet. */
public data class Pin(public val isPinned: Boolean, public val onChange: (Boolean) -> Unit)
