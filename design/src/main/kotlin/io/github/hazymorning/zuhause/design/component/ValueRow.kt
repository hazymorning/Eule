package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * A row of a name and its value (components 8.11): Settings' Home, Address and Connection, a
 * sensor's readings, a room to pick. The name in `strong` at the start, the [value] in `body` muted
 * at the end; with [onTap] a chevron follows, unless the row [isSelected] (a check in `selection`) or
 * is one of a set to choose from ([isChoice]: a room in the room picker).
 * [leadingIcon] stands before the name, `Spacing.s4` from it ("New room"). With [hasDivider] a
 * hairline separates it from the row above.
 */
@Composable
public fun ValueRow(
    name: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    onTap: (() -> Unit)? = null,
    isSelected: Boolean = false,
    @DrawableRes leadingIcon: Int? = null,
    hasDivider: Boolean = false,
    isChoice: Boolean = false,
) {
    val palette = AppTheme.palette
    val interactionSource = rememberInteractionSource()
    val input =
        if (onTap == null) {
            Modifier.semantics(mergeDescendants = true) {}
        } else {
            Modifier
                .touchTargetOutline()
                .semantics { selected = isSelected }
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onTap,
                )
        }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.rowHeightCompact)
            .topDivider(isShown = hasDivider, colour = palette.hairline)
            .then(input)
            .padding(vertical = Spacing.s2),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                icon = leadingIcon,
                size = scaledIconSize(IconSizes.card),
                colour = palette.onSurface,
                description = null,
                modifier = Modifier.padding(end = Spacing.s4 - Spacing.s3),
            )
        }
        NameAndValue(name = name, value = value, modifier = Modifier.weight(1f))
        when {
            isSelected -> {
                Icon(
                    icon = R.drawable.icon_check,
                    size = scaledIconSize(IconSizes.card),
                    colour = palette.selection,
                    description = null,
                )
            }

            onTap != null && !isChoice -> {
                Icon(
                    icon = R.drawable.icon_chevron,
                    size = stateLineIconSize(IconSizes.inline),
                    colour = palette.onSurfaceMuted,
                    description = null,
                )
            }
        }
    }
}

// The name at the start and the value at the end, on one line where both fit. Where they do not, the
// name keeps at least its widest word and half the width, and the value is cut with "…"; with less
// than a touch target left for it, the value goes under the name.
@Composable
private fun NameAndValue(name: String, value: String?, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Layout(
        modifier = modifier,
        content = {
            AppText(text = name, style = TextStyles.strong, colour = palette.onSurface, maxLines = 2)
            value?.let { AppText(text = it, style = TextStyles.body, colour = palette.onSurfaceMuted, maxLines = 1) }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val nameText = measurables.first()
        val valueText = measurables.getOrNull(1)
        val gap = Spacing.s3.roundToPx()
        val nameShare = nameShare(name = nameText, value = valueText, width = width, gap = gap)
        val rest = width - nameShare - gap
        val namePlaceable = nameText.measure(loose.copy(maxWidth = nameShare))
        val isBeside = rest >= TouchTargets.min.roundToPx()
        val valuePlaceable = valueText?.measure(if (isBeside) loose.copy(maxWidth = rest) else loose)
        if (isBeside) {
            sideBySide(start = namePlaceable, end = valuePlaceable, width = width)
        } else {
            under(top = namePlaceable, bottom = valuePlaceable, width = width)
        }
    }
}

// The name at the start and the value at the end, centred vertically.
private fun MeasureScope.sideBySide(start: Placeable, end: Placeable?, width: Int): MeasureResult {
    val height = maxOf(a = start.height, b = end?.height ?: 0)
    return layout(width = width, height = height) {
        start.place(x = 0, y = (height - start.height) / 2)
        end?.place(x = width - end.width, y = (height - end.height) / 2)
    }
}

// The value under the name.
private fun MeasureScope.under(top: Placeable, bottom: Placeable?, width: Int): MeasureResult =
    layout(width = width, height = top.height + (bottom?.height ?: 0)) {
        top.place(x = 0, y = 0)
        bottom?.place(x = 0, y = top.height)
    }

// The name's width: all of it where the value fits beside, else at least its widest word and half the row.
private fun nameShare(name: Measurable, value: Measurable?, width: Int, gap: Int): Int {
    val nameWidth = name.maxIntrinsicWidth(Constraints.Infinity)
    val valueWidth = value?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
    return if (value == null || nameWidth + gap + valueWidth <= width) {
        nameWidth.coerceAtMost(width)
    } else {
        maxOf(
            a = name.minIntrinsicWidth(Constraints.Infinity),
            b = minOf(a = nameWidth, b = width / 2),
        ).coerceAtMost(width)
    }
}
