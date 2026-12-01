package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Strokes

/**
 * Draws an `icon_<name>` drawable at [size], one of the `IconSizes`, tinted with [colour]. The
 * stroke is rebuilt for the size so that it is `Strokes.icon` wide at every size (foundations 6.3).
 * [description] is for essential icons that no text next to them names; decorative icons pass null.
 */
@Composable
public fun Icon(@DrawableRes icon: Int, size: Dp, colour: Color, description: String?, modifier: Modifier = Modifier) {
    val source = ImageVector.vectorResource(icon)
    val vector =
        remember(source, size) {
            source.withStrokeWidth(Strokes.icon.value * source.viewportWidth / size.value)
        }
    Image(
        painter = rememberVectorPainter(vector),
        contentDescription = description,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(colour),
    )
}

private fun ImageVector.withStrokeWidth(width: Float): ImageVector {
    val builder =
        ImageVector.Builder(
            name = name,
            defaultWidth = defaultWidth,
            defaultHeight = defaultHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            tintColor = tintColor,
            tintBlendMode = tintBlendMode,
            autoMirror = autoMirror,
        )
    builder.addNodes(root, width)
    return builder.build()
}

private fun ImageVector.Builder.addNodes(group: VectorGroup, width: Float) {
    group.forEach { node ->
        when (node) {
            is VectorPath -> {
                addPath(
                    pathData = node.pathData,
                    pathFillType = node.pathFillType,
                    name = node.name,
                    fill = node.fill,
                    fillAlpha = node.fillAlpha,
                    stroke = node.stroke,
                    strokeAlpha = node.strokeAlpha,
                    strokeLineWidth = width,
                    strokeLineCap = node.strokeLineCap,
                    strokeLineJoin = node.strokeLineJoin,
                    strokeLineMiter = node.strokeLineMiter,
                    trimPathStart = node.trimPathStart,
                    trimPathEnd = node.trimPathEnd,
                    trimPathOffset = node.trimPathOffset,
                )
            }

            is VectorGroup -> {
                addGroup(
                    name = node.name,
                    rotate = node.rotation,
                    pivotX = node.pivotX,
                    pivotY = node.pivotY,
                    scaleX = node.scaleX,
                    scaleY = node.scaleY,
                    translationX = node.translationX,
                    translationY = node.translationY,
                    clipPathData = node.clipPathData,
                )
                addNodes(node, width)
                clearGroup()
            }
        }
    }
}
