package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.DashedStroke
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.component.drawOutline

/** Every `Strokes` token, a solid width as a solid outline, a dashed stroke dashed (foundations 5). */
@Composable
internal fun StrokeSet() {
    val solid =
        listOf(
            "icon" to Strokes.icon,
            "error" to Strokes.error,
            "selectionGap" to Strokes.selectionGap,
            "selection" to Strokes.selection,
            "focus" to Strokes.focus,
            "focusOffset" to Strokes.focusOffset,
            "hairline" to Strokes.hairline,
            "ring" to Strokes.ring,
            "coverEdge" to Strokes.coverEdge,
            "coverEdgeSheet" to Strokes.coverEdgeSheet,
            "hold" to Strokes.hold,
            "holdTick" to Strokes.holdTick,
            "fieldFocus" to Strokes.fieldFocus,
            "imageRing" to Strokes.imageRing,
            "cropFrame" to Strokes.cropFrame,
        ).map { (name, width) -> StrokeSample(name = name, notation = width.exact(), width = width) }
    val dashed =
        listOf(
            "unavailable" to Strokes.unavailable,
            "hidden" to Strokes.hidden,
            "dropSlot" to Strokes.dropSlot,
        ).map { (name, stroke) -> StrokeSample(name = name, notation = stroke.notation(), dashed = stroke) }
    (solid + dashed).chunked(COLUMNS).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
            row.forEach { sample ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                    StrokeBox(sample)
                    Note("${sample.name} · ${sample.notation}")
                }
            }
            repeat(COLUMNS - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}

private data class StrokeSample(
    val name: String,
    val notation: String,
    val width: Dp? = null,
    val dashed: DashedStroke? = null,
)

@Composable
private fun StrokeBox(sample: StrokeSample) {
    val colour = AppTheme.palette.onSurface
    Box(
        Modifier
            .fillMaxWidth()
            .height(Spacing.s12)
            .drawBehind {
                sample.width?.let { drawOutline(colour = colour, width = it, radius = Radii.card) }
                sample.dashed?.let { drawOutline(colour = colour, stroke = it, radius = Radii.card) }
            },
    )
}

private fun DashedStroke.notation(): String = "${width.exact()}, dash ${dash.notation()}, gap ${gap.notation()}"

// Two decimals where the token has them: the icon stroke is 1.75 dp.
private fun Dp.exact(): String {
    val text = value.notation(digits = 2)
    return (if ('.' in text) text.trimEnd('0') else text) + " dp"
}

private const val COLUMNS = 3
