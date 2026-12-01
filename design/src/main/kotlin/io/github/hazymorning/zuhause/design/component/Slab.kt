package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles
import kotlin.math.roundToInt

/**
 * Brightness or volume in a sheet (components 8.1): a full-width slab set by a sideways drag across
 * it (the value drag, components 0.3.4); a tap does nothing. Off it is `surfaceField`; on, `lit` with
 * `litFill` from the start edge at the value and a knob at the fill's edge. [name] ("Brightness")
 * stands after the icon; the value sits at the end in [valueStyle].
 */
@Composable
internal fun Slab(
    @DrawableRes icon: Int,
    name: String?,
    percent: Int?,
    isOn: Boolean,
    height: Dp,
    valueStyle: TextStyle,
    @StringRes description: Int,
    onChange: (Int) -> Unit,
    onChangeFinished: (Int) -> Unit,
    condition: CardCondition,
    errorText: String,
    modifier: Modifier = Modifier,
    offText: String? = null,
    drag: ValueDragState? = null,
) {
    val view = LocalView.current
    val refusal = LocalNotConnected.current
    val isDisabled = condition.isDisabled || refusal != null
    val value = if (isOn) (percent ?: 0) / PERCENT else 0f
    val own =
        rememberValueDragState(
            value = { value },
            enabled = condition.isOperable && refusal == null,
            onChange = onChange,
            onChangeFinished = onChangeFinished,
            onRefused = { if (isDisabled) refusal?.refuse(view) },
        )
    val state = drag ?: own
    // Only a new whole percent recomposes during a drag.
    val draggedPercent by remember(state) { derivedStateOf { state.dragged?.let { (it * PERCENT).roundToInt() } } }
    val shownPercent = draggedPercent ?: (value * PERCENT).roundToInt()
    val isLit = isOn || shownPercent > 0
    val roles = slabRoles(isLit = isLit, isDisabled = isDisabled)
    val fillExtent = remember { Animatable(value) }
    LaunchedEffect(value) { fillExtent.animateTo(targetValue = value, animationSpec = Motion.stateChange()) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val locale = LocalConfiguration.current.locales[0]
    val percentText = Formats.percentage(value = shownPercent, locale = locale)
    // A light that is off reads "Off"; a volume at 0 reads "0%" (components 8.1).
    val valueText = offText?.takeIf { !isLit } ?: percentText
    val content = remember { SlabContentBounds() }
    val surface =
        Modifier.slabSurface(
            roles = roles,
            isLit = isLit,
            isError = condition.isError,
            extent = { state.dragged ?: fillExtent.value },
            isRtl = isRtl,
            content = content,
        )
    val spoken = stringResource(description, percentText)
    val slider =
        Modifier.sliderSemantics(
            description = spoken,
            percent = shownPercent,
            isEnabled = condition.isOperable,
            onChange = onChangeFinished,
        )
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = height)
                .clip(RoundedCornerShape(Radii.slab))
                .touchTargetOutline()
                .then(slider)
                .onPlaced { content.slab = it }
                .then(surface)
                .litHairline(isShown = true, radius = Radii.slab)
                .valueDrag(state = state, isRtl = isRtl)
                .padding(horizontal = Spacing.s6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SlabContent(
                icon = icon,
                line = name,
                value = valueText,
                valueStyle = valueStyle,
                roles = roles,
                isPending = condition.isPending,
                bounds = content,
            )
        }
        if (condition.isError) ErrorLine(text = errorText)
    }
}

// The slab's surface, its fill and knob while lit, and the error outline: warning off, warningOnLit on.
@Suppress("LongParameterList") // The surface's roles and the states it draws.
@Composable
private fun Modifier.slabSurface(
    roles: SlabRoles,
    isLit: Boolean,
    isError: Boolean,
    extent: () -> Float,
    isRtl: Boolean,
    content: SlabContentBounds,
): Modifier {
    val warning = if (isLit) AppTheme.palette.warningOnLit else AppTheme.palette.warning
    return drawBehind {
        drawRect(roles.surface)
        if (isLit) drawFill(extent = extent(), roles = roles, isRtl = isRtl, content = content)
        if (isError) drawOutline(colour = warning, width = Strokes.error, radius = Radii.slab)
    }
}

// The icon, the name or a short message, and the value at the end.
@Composable
private fun RowScope.SlabContent(
    @DrawableRes icon: Int,
    line: String?,
    value: String?,
    valueStyle: TextStyle,
    roles: SlabRoles,
    isPending: Boolean,
    bounds: SlabContentBounds,
) {
    Icon(
        icon = icon,
        size = scaledIconSize(IconSizes.card),
        colour = roles.icon,
        description = null,
        modifier = Modifier.onPlaced { bounds.icon = it },
    )
    Spacer(Modifier.width(Spacing.s4))
    // The name gives way to the value where name, Spacing.s4 and value do not fit on one line (large
    // font, small phone); TalkBack keeps the name.
    OneLineOrNothing(Modifier.weight(1f).padding(end = Spacing.s4)) {
        AppText(
            text = line.orEmpty(),
            style = TextStyles.strong,
            colour = roles.content,
            maxLines = 1,
            modifier = Modifier.onPlaced { bounds.name = it },
        )
    }
    Row(
        Modifier.onPlaced { bounds.value = it },
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isPending) PendingRing(colour = { roles.content })
        if (value != null) AppText(text = value, style = valueStyle, colour = roles.content, maxLines = 1)
    }
}

/**
 * A slider for TalkBack (components 8.1, 8.2): [description] ("Brightness, 60 percent"), the
 * [percent] in a range of 0 to 100 in steps of 10, and the slider actions while [isEnabled].
 */
internal fun Modifier.sliderSemantics(
    description: String,
    percent: Int,
    isEnabled: Boolean,
    onChange: (Int) -> Unit,
): Modifier =
    semantics(mergeDescendants = true) {
        contentDescription = description
        progressBarRangeInfo =
            ProgressBarRangeInfo(
                current = percent.toFloat(),
                range = 0f..PERCENT,
                steps = TALKBACK_STEPS,
            )
        if (isEnabled) {
            setProgress { target ->
                onChange(target.roundToInt())
                true
            }
        }
    }

// The fill from the start edge at [extent], with the knob at its edge: from Spacing.s2 below the
// top to Spacing.s2 above the bottom, left out within Spacing.s1 of the [content], so it shows as
// short bars above and below what it passes.
private fun DrawScope.drawFill(extent: Float, roles: SlabRoles, isRtl: Boolean, content: SlabContentBounds) {
    val width = size.width * extent
    val start = if (isRtl) size.width - width else 0f
    drawRect(roles.fill, topLeft = Offset(x = start, y = 0f), size = Size(width = width, height = size.height))
    val knob = Sizes.knobWidth.toPx()
    val inset = Spacing.s2.toPx()
    val clearance = Spacing.s1.toPx()
    val edge = if (isRtl) start else width
    val knobX = (edge - knob / 2).coerceIn(minimumValue = 0f, maximumValue = size.width - knob)
    val blocked =
        content
            .all()
            .asSequence()
            .map { it.inflate(clearance) }
            .filter { it.right > knobX && it.left < knobX + knob }
            .sortedBy { it.top }
            .toList()
    var top = inset
    val bottom = size.height - inset
    (blocked.map { it.top to it.bottom } + (bottom to bottom)).forEach { (blockTop, blockBottom) ->
        val end = minOf(a = blockTop, b = bottom)
        if (end > top) {
            drawRoundRect(
                color = roles.content.copy(alpha = Alphas.knob),
                topLeft = Offset(x = knobX, y = top),
                size = Size(width = knob, height = end - top),
                cornerRadius = CornerRadius(knob / 2),
            )
        }
        top = maxOf(a = top, b = blockBottom)
    }
}

/** The roles of a slab: surface, fill, text and icon. */
internal data class SlabRoles(val surface: Color, val fill: Color, val content: Color, val icon: Color)

@Composable
internal fun slabRoles(isLit: Boolean, isDisabled: Boolean): SlabRoles {
    val palette = AppTheme.palette
    return when {
        isLit && isDisabled -> {
            SlabRoles(
                surface = palette.litDisabled,
                fill = palette.litFillDisabled,
                content = palette.onLitDisabled,
                icon = palette.accentOnLitDisabled,
            )
        }

        isLit -> {
            SlabRoles(
                surface = palette.lit,
                fill = palette.litFill,
                content = palette.onLit,
                icon = palette.accentOnLit,
            )
        }

        isDisabled -> {
            SlabRoles(
                surface = palette.surfaceDisabled,
                fill = palette.surfaceDisabled,
                content = palette.onSurface,
                icon = palette.onSurfaceMuted,
            )
        }

        else -> {
            SlabRoles(
                surface = palette.surfaceField,
                fill = palette.surfaceField,
                content = palette.onSurface,
                icon = palette.onSurface,
            )
        }
    }
}

private const val PERCENT = 100f

// TalkBack's slider actions move by 10 %.
private const val TALKBACK_STEPS = 9
