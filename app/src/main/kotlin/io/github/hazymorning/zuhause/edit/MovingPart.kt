package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex

/**
 * A part of a page that holds a grid, as an item of the page's list: while a card of it is being moved, the part is
 * drawn over the page's other parts, so that the card can leave its grid on its way to the edit bar without going
 * under what comes after it.
 */
@Composable
fun MovingPart(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val isMoving = remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalMovingPart provides isMoving) {
        Box(modifier.zIndex(if (isMoving.value) 1f else 0f)) { content() }
    }
}

/** Whether a card of the part a grid lies in is being moved, which the grid says; null outside a [MovingPart]. */
internal val LocalMovingPart = compositionLocalOf<MutableState<Boolean>?> { null }
