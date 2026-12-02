package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout

/**
 * [content] at full size with [bar] over its top, or its bottom when not [isTop]: the content scrolls under the bar
 * and gets the bar's height as its padding on that side, so its first or last part can come out from under it.
 */
@Composable
public fun BarOverlay(
    bar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isTop: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val bars = subcompose(BAR, bar).map { it.measure(loose) }
        val height = bars.maxOfOrNull { it.height } ?: 0
        val padding = if (isTop) PaddingValues(top = height.toDp()) else PaddingValues(bottom = height.toDp())
        val contents = subcompose(CONTENT) { content(padding) }.map { it.measure(constraints) }
        val width = contents.maxOfOrNull { it.width } ?: constraints.minWidth
        val fullHeight = contents.maxOfOrNull { it.height } ?: constraints.minHeight
        layout(width, fullHeight) {
            contents.forEach { it.place(0, 0) }
            bars.forEach { it.place(x = (width - it.width) / 2, y = if (isTop) 0 else fullHeight - it.height) }
        }
    }
}

private const val BAR = "bar"
private const val CONTENT = "content"
