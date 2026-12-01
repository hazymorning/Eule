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
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A row of a name and its value (components 8.11): Settings' Home, Address and Connection, a
 * sensor's readings, a room to pick. The name in `strong` at the start, the [value] in `body` muted
 * at the end; with [onTap] a chevron follows, unless the row [isSelected] (a check in `selection`) or
 * is one of a set to choose from ([isChoice]: a room in the room picker).
 * [leadingIcon] stands before the name, `Spacing.s4` from it ("New room"). With [hasDivider] a
 * hairline separates it from the row above. A value that [isAddress] breaks only as
 * `Formats.address` allows, at most two lines.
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
    isAddress: Boolean = false,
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
        NameAndValue(name = name, value = value, isAddress = isAddress, modifier = Modifier.weight(1f))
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

// The name at the start and the value at the end, on one line where both fit with Spacing.s4
// between them (the name may then take its two lines); else the value under the name, start-aligned,
// Spacing.s1 below it, wrapping and never cut (components 8.11). An address takes at most two lines.
@Composable
private fun NameAndValue(name: String, value: String?, isAddress: Boolean, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    val nameLines = 2
    val lineHeight = TextStyles.strong.lineHeight
    Layout(
        modifier = modifier,
        content = {
            AppText(text = name, style = TextStyles.strong, colour = palette.onSurface, maxLines = nameLines)
            AppText(text = name, style = TextStyles.strong, colour = palette.onSurface)
            if (value != null) ValueText(value = value, isAddress = isAddress)
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val (nameText, wholeName) = measurables
        val valueText = measurables.getOrNull(2)
        val valueWidth = valueText?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        val nameRoom = if (valueText == null) width else width - valueWidth - Spacing.s4.roundToPx()
        val isBeside =
            nameRoom >= nameText.minIntrinsicWidth(Constraints.Infinity) &&
                wholeName.maxIntrinsicHeight(nameRoom) <= lineHeight.roundToPx() * nameLines
        if (isBeside) {
            sideBySide(
                start = nameText.measure(loose.copy(maxWidth = nameRoom)),
                end = valueText?.measure(loose),
                width = width,
            )
        } else {
            under(
                top = nameText.measure(loose),
                bottom = valueText?.measure(loose),
                gap = Spacing.s1.roundToPx(),
                width = width,
            )
        }
    }
}

// The value in body muted, wrapping and never cut; an address at most two lines (components 8.17).
@Composable
private fun ValueText(value: String, isAddress: Boolean) {
    AppText(
        text = if (isAddress) Formats.address(value) else value,
        style = TextStyles.body,
        colour = AppTheme.palette.onSurfaceMuted,
        maxLines = if (isAddress) 2 else Int.MAX_VALUE,
    )
}

// The name at the start and the value at the end, centred vertically.
private fun MeasureScope.sideBySide(start: Placeable, end: Placeable?, width: Int): MeasureResult {
    val height = maxOf(a = start.height, b = end?.height ?: 0)
    return layout(width = width, height = height) {
        start.place(x = 0, y = (height - start.height) / 2)
        end?.place(x = width - end.width, y = (height - end.height) / 2)
    }
}

// The value under the name, [gap] below it.
private fun MeasureScope.under(top: Placeable, bottom: Placeable?, gap: Int, width: Int): MeasureResult {
    val height = top.height + (bottom?.let { it.height + gap } ?: 0)
    return layout(width = width, height = height) {
        top.placeRelative(x = 0, y = 0)
        bottom?.placeRelative(x = 0, y = top.height + gap)
    }
}
