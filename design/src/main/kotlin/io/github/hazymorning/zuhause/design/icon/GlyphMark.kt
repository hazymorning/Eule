package io.github.hazymorning.zuhause.design.icon

import android.graphics.Matrix
import android.graphics.Region
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.Motion
import kotlin.math.roundToInt

/**
 * [glyph] as the mark that heads something, such as a sheet's head: its strokes [stroke] wide, as heavy as the title
 * beside it, in [tint], with no face behind it. While what it stands for is on ([isFilled]) its shapes are filled, the
 * parts that lie inside them cut out of the fill, as a speaker's cone or a window's bars; while it is off, its outline
 * alone. It is [size] large, or less where its ink would grow wider than [widest], so that a wide glyph, as a TV is,
 * leaves the words beside it as much room as a narrow one. It lays out as the bounds of its ink and no more, so that
 * its ink, not its box, stands on the line it is placed on: it lines up by what the eye sees.
 */
@Composable
public fun GlyphMark(
    glyph: Glyph,
    tint: Color,
    isFilled: Boolean,
    size: Dp,
    stroke: Dp,
    widest: Dp,
    modifier: Modifier = Modifier,
) {
    val vector = ImageVector.vectorResource(glyph.drawable)
    val drawing = remember(vector) { Drawing.of(vector) }
    val unit = drawing.unit
    // How large the glyph is drawn: as large as asked, or as large as keeps its ink within [widest].
    val shown = if (unit.width <= 0f) size else minOf(size, (widest - stroke) * (vector.viewportWidth / unit.width))
    val across = shown / vector.viewportWidth
    Box(modifier.size(width = across * unit.width + stroke, height = across * unit.height + stroke)) {
        Crossfade(targetState = isFilled, animationSpec = Motion.fade(), label = "fill") { filled ->
            Canvas(
                Modifier
                    .size(width = across * unit.width + stroke, height = across * unit.height + stroke)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
            ) {
                val px = across.toPx()
                val pen = stroke.toPx() / px
                val line = Stroke(width = pen, cap = StrokeCap.Round, join = StrokeJoin.Round)
                translate(left = stroke.toPx() / 2 - unit.left * px, top = stroke.toPx() / 2 - unit.top * px) {
                    scale(scale = px, pivot = Offset.Zero) {
                        if (filled) {
                            drawing.fills.forEach { drawPath(path = it, color = tint) }
                            drawing.cuts.forEach {
                                drawPath(path = it, color = tint, style = line, blendMode = BlendMode.Clear)
                            }
                            drawing.inked.forEach { drawPath(path = it, color = tint, style = line) }
                        } else {
                            drawing.all.forEach { drawPath(path = it, color = tint, style = line) }
                        }
                    }
                }
            }
        }
    }
}

// A glyph's paths on its grid, sorted for drawing it filled: the shapes that fill ([fills]), what lies inside them and
// is cut out of them ([cuts]), and what is drawn as a line over them, their outlines among it ([inked]); [unit], the
// bounds of its paths on its grid, without its strokes.
@Immutable
private class Drawing(
    val all: List<Path>,
    val fills: List<Path>,
    val cuts: List<Path>,
    val inked: List<Path>,
    val unit: Rect,
) {
    companion object {
        fun of(vector: ImageVector): Drawing {
            val parts = mutableListOf<Part>()
            vector.root.forEach { collect(it, Matrix(), parts) }
            val shapes = parts.filter { it.isShape }
            // A shape that lies inside another, such as a speaker's cone in its box, is cut out of that one.
            val fills = shapes.filter { shape -> shape.share(inside = shapes.filter { it !== shape }) < MOSTLY }
            val cuts = parts.filter { it !in fills && it.share(inside = fills) >= MOSTLY }
            val inked = parts.filter { it !in cuts }
            val unit =
                parts.fold(Rect(Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)) { bounds, part ->
                    Rect(
                        left = minOf(bounds.left, part.bounds.left),
                        top = minOf(bounds.top, part.bounds.top),
                        right = maxOf(bounds.right, part.bounds.right),
                        bottom = maxOf(bounds.bottom, part.bounds.bottom),
                    )
                }
            return Drawing(
                all = parts.map { it.path },
                fills = fills.map { it.path },
                cuts = cuts.map { it.path },
                inked = inked.map { it.path },
                unit = if (parts.isEmpty()) Rect.Zero else unit,
            )
        }

        private fun collect(node: VectorNode, matrix: Matrix, parts: MutableList<Part>) {
            when (node) {
                is VectorGroup -> {
                    val inner =
                        Matrix(matrix).apply {
                            preTranslate(node.translationX + node.pivotX, node.translationY + node.pivotY)
                            preRotate(node.rotation)
                            preScale(node.scaleX, node.scaleY)
                            preTranslate(-node.pivotX, -node.pivotY)
                        }
                    node.forEach { collect(it, inner, parts) }
                }

                is VectorPath -> {
                    if (node.stroke == null && node.fill == null) return
                    val path = node.pathData.toPath().asAndroidPath().apply { transform(matrix) }
                    parts += Part(path = path.asComposePath(), isClosed = node.pathData.any { it is PathNode.Close })
                }
            }
        }
    }
}

// One path of a glyph, as its pen draws it: [isClosed] where it ends where it starts.
private class Part(val path: Path, isClosed: Boolean) {
    // The path as points no further than a twentieth of the grid from it.
    private val points: List<Offset> =
        path.asAndroidPath().approximate(TRACE).let { traced ->
            List(traced.size / 3) { Offset(traced[it * 3 + 1], traced[it * 3 + 2]) }
        }

    val bounds: Rect = path.getBounds()

    // A shape that holds an area: one that closes, or nearly, as a bulb does at its neck, wide and tall enough to be
    // more than a stroke, never a dot or a line.
    val isShape: Boolean =
        run {
            val first = points.firstOrNull() ?: return@run false
            val gap = (points.last() - first).getDistance()
            val narrow = minOf(bounds.width, bounds.height)
            narrow >= LEAST_SHAPE && (isClosed || gap <= NEARLY_CLOSED * narrow)
        }

    // How much of the path lies inside [inside], from 0 to 1.
    fun share(inside: List<Part>): Float {
        if (inside.isEmpty() || points.isEmpty()) return 0f
        val regions = inside.map { it.region }
        val within = points.count { point -> regions.any { it.contains(point.x.grid(), point.y.grid()) } }
        return within.toFloat() / points.size
    }

    // The area the path holds, on a finer grid, as a region can only hold whole points.
    private val region: Region by lazy {
        val scale = Matrix().apply { setScale(FINE, FINE) }
        val fine = android.graphics.Path(path.asAndroidPath()).apply { transform(scale) }
        val clip = Region(-CLIP, -CLIP, CLIP, CLIP)
        Region().apply { setPath(fine, clip) }
    }

    private fun Float.grid(): Int = (this * FINE).roundToInt()
}

// How finely a glyph's paths are traced and how much of a path must lie inside a shape to be cut out of it.
private const val TRACE = 0.05f
private const val MOSTLY = 0.75f

// How near its ends lie for a path that nearly closes to hold an area, as a share of its narrower side, and the
// narrowest a shape is, in the glyph's grid.
private const val NEARLY_CLOSED = 0.6f
private const val LEAST_SHAPE = 2f

// The finer grid a path's area is laid on, and how far it reaches.
private const val FINE = 64f
private const val CLIP = 4096
