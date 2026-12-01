package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Strokes

/** True only in the catalog, which outlines every touch target so 48 and 64 dp can be checked on a render. */
internal val LocalShowsTouchTargets = staticCompositionLocalOf { false }

/** Outlines this element's bounds, its touch target, when the catalog asks for it. */
internal fun Modifier.touchTargetOutline(): Modifier =
    composed {
        if (LocalShowsTouchTargets.current) {
            val colour = AppTheme.palette.selection
            drawWithContent {
                drawContent()
                drawRect(colour, style = Stroke(Strokes.hairline.toPx()))
            }
        } else {
            Modifier
        }
    }
