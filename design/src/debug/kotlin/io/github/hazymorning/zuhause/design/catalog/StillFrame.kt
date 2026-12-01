package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.ui.geometry.Rect

/** One room transition still: the room card's rect and the window, in the frame's pixels, and the progress. */
internal data class StillFrame(val card: Rect, val window: Rect, val progress: Float)
