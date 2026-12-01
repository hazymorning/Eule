package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles
import kotlin.math.roundToInt

/**
 * The cover's position in its sheet (components 8.2): `lit`, with the `coverBand` coming down from
 * the top as far as the cover is closed. A vertical drag sets the target (up opens), following the
 * finger; the release sends it once through [onPositionChange] with `Haptics.run`. A tap does
 * nothing. Reported positions move the band over `Motion.stateChange`.
 */
@Composable
internal fun CoverSlab(
    position: Int,
    onPositionChange: (Int) -> Unit,
    condition: CardCondition,
    modifier: Modifier = Modifier,
    dragged: Float? = null,
) {
    val palette = AppTheme.palette
    val view = LocalView.current
    val message = rememberCardMessage()
    val reported = position / PERCENT
    val band = remember { Animatable(reported) }
    LaunchedEffect(reported) { band.animateTo(targetValue = reported, animationSpec = Motion.stateChange()) }
    var target by remember { mutableStateOf(dragged) }
    var height by remember { mutableFloatStateOf(0f) }
    val shown = target ?: band.value
    val locale = LocalConfiguration.current.locales[0]
    val shownPercent = (shown * PERCENT).roundToInt()
    val valueText = Formats.percentage(value = shownPercent, locale = locale)
    val spoken = stringResource(R.string.sheet_cover_position_description, valueText)
    val drag =
        rememberDraggableState { delta ->
            if (condition.isOperable && height > 0f) {
                target = ((target ?: reported) - delta / height).coerceIn(minimumValue = 0f, maximumValue = 1f)
            }
        }
    val onLit = if (condition.isDisabled) palette.onLitDisabled else palette.onLit
    val surface = Modifier.coverSurface(shown = shown, isDisabled = condition.isDisabled)
    val release = {
        if (condition.isDisabled) message.refuse(view)
        if (condition.isOperable) {
            Haptics.run.play(view)
            onPositionChange(((target ?: reported) * PERCENT).roundToInt())
        }
        target = null
    }
    val slider =
        Modifier.sliderSemantics(
            description = spoken,
            percent = shownPercent,
            isEnabled = condition.isOperable,
            onChange = onPositionChange,
        )
    val dragging =
        Modifier.draggable(
            state = drag,
            orientation = Orientation.Vertical,
            onDragStarted = { if (condition.isOperable) target = reported },
            onDragStopped = { release() },
        )
    Box(
        modifier
            .size(width = Sizes.coverSlabWidth, height = Sizes.coverSlabHeight)
            .clip(RoundedCornerShape(Radii.slab))
            .onSizeChanged { height = it.height.toFloat() }
            .then(slider)
            .then(surface)
            .then(dragging),
        contentAlignment = Alignment.BottomStart,
    ) {
        AppText(
            text = message.text ?: valueText,
            style = if (message.text == null) TextStyles.headingL else TextStyles.support,
            // onLit holds on the band as well: the band is light in both themes, onSurface is not in dark.
            colour = onLit,
            modifier =
            Modifier
                .padding(start = Spacing.s5, bottom = Spacing.s4),
            maxLines = 1,
        )
    }
}

// `lit` with the band, at reduced emphasis while disabled.
@Composable
private fun Modifier.coverSurface(shown: Float, isDisabled: Boolean): Modifier {
    val palette = AppTheme.palette
    val lit = if (isDisabled) palette.litDisabled else palette.lit
    val edge = if (isDisabled) palette.onLitDisabled else palette.onLit
    return drawBehind { drawBand(shown = shown, lit = lit, band = palette.coverBand, edge = edge) }
}

// The band from the top as far as the cover is closed, with its edge line at its bottom.
private fun DrawScope.drawBand(shown: Float, lit: Color, band: Color, edge: Color) {
    drawRect(lit)
    val bandHeight = size.height * (1f - shown)
    drawRect(color = band, size = Size(width = size.width, height = bandHeight))
    val line = Strokes.coverEdgeSheet.toPx()
    drawRect(
        color = edge.copy(alpha = Alphas.coverEdgeSheet),
        topLeft = Offset(x = 0f, y = (bandHeight - line).coerceAtLeast(0f)),
        size = Size(width = size.width, height = line),
    )
}

private const val PERCENT = 100f
