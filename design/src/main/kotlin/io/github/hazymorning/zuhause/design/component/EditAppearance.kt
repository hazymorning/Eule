package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Elevations
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * A card, room card or the weather in edit mode (components 3.15): while [isEditing] it is drawn at
 * `Sizes.editScale` about its centre, reached over `Motion.editEnter`. A hidden one ([isHidden]) is
 * a ghost: its content at `Alphas.ghost`, a dashed outline in [outline] (`outline` on an unlit
 * surface, `onLit` on a lit one, `onWarningSurface` on a warning surface) and the hide mark in
 * [mark] (the state line's colour), centred in the 48 dp square at the top-right where the details
 * handle's target would be. A picked-up one ([isPickedUp]) grows to `Elevations.dragLiftScale` with
 * its shadow over `Motion.lift` and is drawn above the rest. [radius] is the shape's corner radius.
 */
@Suppress("LongParameterList") // The edit appearance takes its states and the hidden card's two colours one by one.
public fun Modifier.editAppearance(
    isEditing: Boolean,
    isHidden: Boolean,
    isPickedUp: Boolean,
    radius: Dp,
    outline: ColorProducer? = null,
    mark: ColorProducer? = null,
): Modifier =
    composed {
        val palette = AppTheme.palette
        val scale by animateFloatAsState(
            targetValue = editScale(isEditing = isEditing, isPickedUp = isPickedUp),
            animationSpec = if (isPickedUp) Motion.lift() else Motion.editEnter(),
            label = "edit scale",
        )
        val lift by animateDpAsState(
            targetValue = liftElevation(isPickedUp),
            animationSpec = Motion.lift(),
            label = "lift",
        )
        val ghost by animateFloatAsState(
            targetValue = ghostFraction(isEditing = isEditing, isHidden = isHidden),
            animationSpec = Motion.stateChange(),
            label = "ghost",
        )
        val hideMark = rememberVectorPainter(iconVector(icon = R.drawable.icon_hide, size = IconSizes.inline))
        val shape = RoundedCornerShape(radius)
        val outlineColour = outline ?: palette.outline.let { colour -> ColorProducer { colour } }
        val markColour = mark ?: palette.onSurfaceMuted.let { colour -> ColorProducer { colour } }
        val shadow =
            Modifier.shadow(
                elevation = lift,
                shape = shape,
                clip = false,
                ambientColor = Elevations.dragLiftAmbient,
                spotColor = Elevations.dragLiftSpot,
            )
        this
            .then(if (isPickedUp) Modifier.zIndex(1f) else Modifier)
            .scale(scale)
            .then(shadow)
            .drawWithContent {
                if (ghost == 0f) {
                    drawContent()
                } else {
                    drawGhost(
                        ghost = ghost,
                        mark = hideMark,
                        colours = outlineColour() to markColour(),
                        radius = radius,
                    )
                }
            }
    }

// The shadow's elevation: risen while picked up.
private fun liftElevation(isPickedUp: Boolean): Dp = if (isPickedUp) Elevations.dragLift else Dp.Hairline

// 1 for a hidden card in edit mode, else 0.
private fun ghostFraction(isEditing: Boolean, isHidden: Boolean): Float = if (isEditing && isHidden) 1f else 0f

// Picked up, edit mode, or neither.
private fun editScale(isEditing: Boolean, isPickedUp: Boolean): Float =
    when {
        isPickedUp -> Elevations.dragLiftScale
        isEditing -> Sizes.editScale
        else -> 1f
    }

// The content at the ghost's alpha, the dashed outline and the hide mark, all faded in by [ghost].
private fun ContentDrawScope.drawGhost(ghost: Float, mark: Painter, colours: Pair<Color, Color>, radius: Dp) {
    val (outline, markColour) = colours
    val alpha = lerp(start = 1f, stop = Alphas.ghost, fraction = ghost)
    drawContext.canvas.saveLayer(
        bounds = Rect(offset = Offset.Zero, size = size),
        paint = Paint().apply { this.alpha = alpha },
    )
    drawContent()
    drawContext.canvas.restore()
    drawOutline(colour = outline.copy(alpha = ghost), stroke = Strokes.hidden, radius = radius)
    val iconSize = IconSizes.inline.toPx()
    val handle = (Spacing.s1 + TouchTargets.min / 2).toPx()
    translate(left = size.width - handle - iconSize / 2, top = handle - iconSize / 2) {
        with(mark) {
            draw(
                size = Size(width = iconSize, height = iconSize),
                alpha = ghost,
                colorFilter = ColorFilter.tint(markColour),
            )
        }
    }
}

/**
 * Where a picked-up card will land, or an empty group's place (components 3.15): its size and shape at
 * `Sizes.editScale`, no fill, a dashed outline. [modifier] gives it the size of what it stands for.
 */
@Composable
public fun DropSlot(radius: Dp, modifier: Modifier = Modifier) {
    val outline = AppTheme.palette.outline
    Box(
        modifier
            .scale(Sizes.editScale)
            .drawBehind { drawOutline(colour = outline, stroke = Strokes.dropSlot, radius = radius) },
    )
}
