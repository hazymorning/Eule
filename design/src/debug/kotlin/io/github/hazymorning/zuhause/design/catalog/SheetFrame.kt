package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.FullHeightBody
import io.github.hazymorning.zuhause.design.component.LocalShowsTouchTargets
import io.github.hazymorning.zuhause.design.component.SheetBody
import io.github.hazymorning.zuhause.design.component.SheetGrip
import io.github.hazymorning.zuhause.design.component.sheetShape

/**
 * A sheet as it rises over a screen, drawn in place for the catalog: the window's width, the sheet
 * scrim over the backdrop above it, the grip and the body. Material's modal lives in a window of its
 * own, which a render does not capture; everything inside the modal is the same code.
 */
@Composable
internal fun SheetFrame(content: @Composable ColumnScope.() -> Unit) {
    SheetPanel { SheetBody(maxHeight = Dp.Infinity, content = content) }
}

/** A full-height sheet in place, its body as tall as on a small phone. */
@Composable
internal fun FullHeightFrame(content: @Composable ColumnScope.() -> Unit) {
    SheetPanel { FullHeightBody(height = FULL_HEIGHT, content = content) }
}

@Composable
private fun SheetPanel(content: @Composable () -> Unit) {
    val palette = AppTheme.palette
    CompositionLocalProvider(LocalShowsTouchTargets provides true) {
        Box(
            Modifier
                .fullWindowWidth()
                .background(Scrims.sheet)
                .padding(top = SCRIM_ABOVE),
        ) {
            Column(Modifier.fillMaxWidth().background(palette.surfaceSheet, sheetShape)) {
                SheetGrip()
                content()
            }
        }
    }
}

/** Widens a page's content to the window, past the page's margins. */
internal fun Modifier.fullWindowWidth(): Modifier =
    layout { measurable, constraints ->
        val margin = Spacing.screenMargin.roundToPx()
        val width = constraints.maxWidth + 2 * margin
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(width = constraints.maxWidth, height = placeable.height) { placeable.place(x = -margin, y = 0) }
    }

// The scrim shown above a sheet; a small phone's window less the sheet's top offset and grip.
private val SCRIM_ABOVE = 48.dp
private val FULL_HEIGHT = 556.dp
