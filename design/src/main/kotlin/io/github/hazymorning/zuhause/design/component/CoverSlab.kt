package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalDensity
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
    val refusal = LocalNotConnected.current
    val isDisabled = condition.isDisabled || refusal != null
    val isOperable = condition.isOperable && refusal == null
    val reported = position / PERCENT
    val band = remember { Animatable(reported) }
    LaunchedEffect(reported) { band.animateTo(targetValue = reported, animationSpec = Motion.stateChange()) }
    var target by remember { mutableStateOf(dragged) }
    // After a release, the band stays at the target while the command is pending (components 8.2).
    var released by remember { mutableStateOf<Float?>(null) }
    var height by remember { mutableFloatStateOf(0f) }
    val shown = target ?: released?.takeIf { condition.isPending } ?: band.value
    val locale = LocalConfiguration.current.locales[0]
    val shownPercent = (shown * PERCENT).roundToInt()
    val valueText = Formats.percentage(value = shownPercent, locale = locale)
    val spoken = stringResource(R.string.sheet_cover_position_description, valueText)
    val drag =
        rememberDraggableState { delta ->
            if (isOperable && height > 0f) {
                target = ((target ?: reported) - delta / height).coerceIn(minimumValue = 0f, maximumValue = 1f)
            }
        }
    val onLit = if (isDisabled) palette.onLitDisabled else palette.onLit
    val surface = Modifier.coverSurface(shown = shown, isDisabled = isDisabled, isError = condition.isError)
    val release = {
        if (isDisabled) refusal?.refuse(view)
        if (isOperable) {
            Haptics.run.play(view)
            released = target
            onPositionChange(((target ?: reported) * PERCENT).roundToInt())
        }
        target = null
    }
    val slider =
        Modifier.sliderSemantics(
            description = spoken,
            percent = shownPercent,
            isEnabled = isOperable,
            onChange = onPositionChange,
        )
    val dragging =
        Modifier.draggable(
            state = drag,
            orientation = Orientation.Vertical,
            onDragStarted = { if (isOperable) target = reported },
            onDragStopped = { release() },
        )
    Box(
        modifier
            .size(width = Sizes.coverSlabWidth, height = Sizes.coverSlabHeight)
            .clip(RoundedCornerShape(Radii.slab))
            .onSizeChanged { height = it.height.toFloat() }
            .then(slider)
            .then(surface)
            .litHairline(isShown = true, radius = Radii.slab)
            .then(dragging),
    ) {
        CoverValue(text = valueText, open = shown, isPending = condition.isPending, colour = onLit)
    }
}

// The value, with the pending ring before it: bottom-left while the open part below the band holds
// it with Spacing.s4 above and below, else top-left on the band, so the edge line never crosses it
// (components 8.2). onLit holds on the band as well: the band is light in both themes.
@Composable
private fun BoxScope.CoverValue(text: String, open: Float, isPending: Boolean, colour: Color) {
    val style = TextStyles.headingL
    val lineHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
    val isAtBottom = Sizes.coverSlabHeight * open >= lineHeight + Spacing.s4 * 2
    Row(
        Modifier
            .align(if (isAtBottom) Alignment.BottomStart else Alignment.TopStart)
            .padding(start = Spacing.s5, top = Spacing.s4, bottom = Spacing.s4),
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isPending) PendingRing(colour = { colour })
        AppText(text = text, style = style, colour = colour, maxLines = 1)
    }
}

// `lit` with the band, at reduced emphasis while disabled; the error outline in warningOnLit.
@Composable
private fun Modifier.coverSurface(shown: Float, isDisabled: Boolean, isError: Boolean): Modifier {
    val palette = AppTheme.palette
    val lit = if (isDisabled) palette.litDisabled else palette.lit
    val edge = if (isDisabled) palette.onLitDisabled else palette.onLit
    return drawBehind {
        drawBand(shown = shown, lit = lit, band = palette.coverBand, edge = edge)
        if (isError) drawOutline(colour = palette.warningOnLit, width = Strokes.error, radius = Radii.slab)
    }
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
