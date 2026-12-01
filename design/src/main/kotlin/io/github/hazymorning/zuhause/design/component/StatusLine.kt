package io.github.hazymorning.zuhause.design.component

import androidx.annotation.PluralsRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets
import io.github.hazymorning.zuhause.design.headingMSpec
import kotlin.math.ceil

/**
 * The status line on Home (components 5.2, screens 1.3): what is on or open, warnings first, each
 * part a target of its own that calls [onOpen] with the parts it stands for. At most
 * `Counts.statusParts` parts show (`Counts.statusPartsScaled` from `TextStyles.scaleFewerStatusParts`);
 * when more exist, the last slot says "And 2 more" and stands for the rest. With no part it is quiet:
 * "All quiet", not tappable.
 */
@Composable
public fun StatusLine(
    parts: List<StatusPart>,
    onOpen: (List<StatusPart>) -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    if (parts.isEmpty()) {
        Box(modifier.fillMaxWidth().heightIn(min = TouchTargets.min), contentAlignment = Alignment.CenterStart) {
            AppText(
                text = stringResource(R.string.status_quiet),
                style = TextStyles.headingM,
                colour = palette.onSurface,
                maxLines = 2,
            )
        }
        return
    }
    val ordered = parts.sortedBy { it.rank }
    val slots =
        if (TextStyles.fontScale >=
            TextStyles.scaleFewerStatusParts
        ) {
            Counts.statusPartsScaled
        } else {
            Counts.statusParts
        }
    val shown = if (ordered.size <= slots) ordered else ordered.take(slots - 1)
    val rest = ordered.drop(shown.size)
    Column(modifier.fillMaxWidth()) {
        shown.forEach { part ->
            val text = statusText(part)
            StatusPartRow(
                name = text.name,
                format = text.format,
                colour = if (part.isWarning) palette.warning else palette.onSurface,
                chevron = if (part.isWarning) palette.warning else palette.onSurfaceMuted,
                onTap = { onOpen(listOf(part)) },
                onEdit = onEdit,
            )
        }
        if (rest.isNotEmpty()) {
            StatusPartRow(
                name = null,
                format = countText(id = R.plurals.status_more, count = rest.size),
                colour = palette.onSurface,
                chevron = palette.onSurfaceMuted,
                onTap = { onOpen(rest) },
                onEdit = onEdit,
            )
        }
    }
}

/**
 * One part: up to two lines of headingM and the chevron after its last word. A part with a [name]
 * shows [format] with the name in its `NAME_SLOT`, and only the name is cut, so the format's words
 * stay (components 5.2). Pressed, text and chevron turn muted.
 */
@Composable
internal fun StatusPartRow(
    name: String?,
    format: String,
    colour: Color,
    chevron: Color,
    onTap: () -> Unit,
    onEdit: (() -> Unit)?,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val muted = AppTheme.palette.onSurfaceMuted
    val pressed = rememberPressFraction(interactionSource)
    val spoken = if (name == null) format else format.replace(oldValue = NAME_SLOT, newValue = name)
    val description = stringResource(R.string.status_part_description, spoken)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .heightIn(min = TouchTargets.min)
            .touchTargetOutline()
            .tappable(onTap = onTap, onTapLabel = null, onEdit = onEdit, interactionSource = interactionSource)
            .clearAndSetSemantics { contentDescription = description }
            .padding(vertical = Spacing.s1),
        contentAlignment = Alignment.CenterStart,
    ) {
        val text =
            if (name == null) {
                format
            } else {
                val chevronRoom = Spacing.inlineGap + lineIconSize(IconSizes.card, headingMSpec)
                rememberNameInFormat(
                    name = name,
                    format = format,
                    style = TextStyles.headingM,
                    maxWidth = constraints.maxWidth,
                    maxLines = 2,
                    reserve = with(LocalDensity.current) { chevronRoom.roundToPx() },
                )
            }
        TextWithChevron(
            text = text,
            colour = { lerp(start = colour, stop = muted, fraction = pressed()) },
            chevron = { lerp(start = chevron, stop = muted, fraction = pressed()) },
        )
    }
}

// [text] in up to two lines with the chevron `Spacing.inlineGap` after its last glyph. Where the
// chevron would not fit on the last line, or the text is cut, the text is set narrower by the
// chevron's room, so the chevron always ends the last line.
@Composable
private fun TextWithChevron(text: String, colour: () -> Color, chevron: () -> Color) {
    val chevronSize = lineIconSize(IconSizes.card, headingMSpec)
    val layouts = remember { arrayOfNulls<TextLayoutResult>(2) }
    Layout(
        content = {
            AppText(
                text = text,
                style = TextStyles.headingM,
                colour = colour,
                maxLines = 2,
                onTextLayout = { layouts[0] = it },
            )
            AppText(
                text = text,
                style = TextStyles.headingM,
                colour = colour,
                maxLines = 2,
                onTextLayout = { layouts[1] = it },
            )
            Icon(
                icon = R.drawable.icon_chevron,
                size = chevronSize,
                colour = Color.White,
                description = null,
                modifier = Modifier.tintedBy(chevron),
            )
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val icon = measurables[2].measure(loose)
        val room = Spacing.inlineGap.roundToPx() + icon.width
        val full = measurables[0].measure(loose)
        val fullLayout = checkNotNull(layouts[0])
        val fits =
            !fullLayout.hasVisualOverflow &&
                ceil(fullLayout.getLineRight(fullLayout.lineCount - 1)).toInt() + room <= loose.maxWidth
        val placeable =
            if (fits || loose.maxWidth == Constraints.Infinity) {
                full
            } else {
                measurables[1].measure(loose.copy(maxWidth = (loose.maxWidth - room).coerceAtLeast(0)))
            }
        val layout = checkNotNull(layouts[if (placeable === full) 0 else 1])
        val last = layout.lineCount - 1
        val iconX = ceil(layout.getLineRight(last)).toInt() + Spacing.inlineGap.roundToPx()
        val lineCentre = (layout.getLineTop(last) + layout.getLineBottom(last)) / 2
        val iconY = (lineCentre - icon.height / 2f).toInt()
        layout(width = maxOf(a = placeable.width, b = iconX + icon.width), height = placeable.height) {
            placeable.place(x = 0, y = 0)
            icon.place(x = iconX, y = iconY)
        }
    }
}

/** A status sheet's name for [parts] (components 7.11): the one part's text, or "And 2 more" for the rest. */
@Composable
public fun statusSheetName(parts: List<StatusPart>): String {
    val part = parts.singleOrNull() ?: return countText(id = R.plurals.status_more, count = parts.size)
    val text = statusText(part)
    return text.name?.let { text.format.replace(oldValue = NAME_SLOT, newValue = it) } ?: text.format
}

/** What a part says: [format] alone, or with [name] in its `NAME_SLOT`. */
private data class PartText(val name: String?, val format: String)

// What a part says, by how many it counts (screens 1.3, copy `status_*`).
@Composable
private fun statusText(part: StatusPart): PartText =
    when (part) {
        is StatusPart.Water -> {
            counted(names = part.detectors, one = R.string.status_water_one, many = R.plurals.status_water_many)
        }

        is StatusPart.Smoke -> {
            counted(names = part.detectors, one = R.string.status_smoke_one, many = R.plurals.status_smoke_many)
        }

        is StatusPart.Gas -> {
            counted(names = part.detectors, one = R.string.status_gas_one, many = R.plurals.status_gas_many)
        }

        is StatusPart.Jammed -> {
            counted(names = part.locks, one = R.string.status_jammed_one, many = R.plurals.status_jammed_many)
        }

        is StatusPart.Unlocked -> {
            counted(names = part.locks, one = R.string.status_unlocked_one, many = R.plurals.status_unlocked_many)
        }

        is StatusPart.Open -> {
            openText(doors = part.doors, windows = part.windows)
        }

        is StatusPart.LightsOn -> {
            PartText(name = null, format = countText(id = R.plurals.status_lights_on, count = part.count))
        }
    }

// One name is named; several are counted.
@Composable
private fun counted(names: List<String>, one: Int, many: Int): PartText {
    val name = names.singleOrNull()
    return if (name != null) {
        PartText(name = name, format = stringResource(one, NAME_SLOT))
    } else {
        PartText(name = null, format = countText(id = many, count = names.size))
    }
}

// "Patio Door open", "Patio Door and 1 window open", "2 doors and 3 windows open", "3 windows open".
@Composable
private fun openText(doors: List<String>, windows: List<String>): PartText {
    val door = doors.singleOrNull()
    return when {
        doors.size + windows.size == 1 -> {
            PartText(name = (doors + windows).single(), format = stringResource(R.string.status_open_one, NAME_SLOT))
        }

        door != null -> {
            PartText(
                name = door,
                format =
                pluralStringResource(
                    id = R.plurals.status_open_door_and_windows,
                    count = windows.size,
                    NAME_SLOT,
                    windows.size,
                ),
            )
        }

        windows.isEmpty() -> {
            PartText(name = null, format = countText(id = R.plurals.status_open_doors, count = doors.size))
        }

        doors.isEmpty() -> {
            PartText(name = null, format = countText(id = R.plurals.status_open_windows, count = windows.size))
        }

        else -> {
            PartText(
                name = null,
                format =
                stringResource(
                    R.string.status_open_doors_and_windows,
                    countText(id = R.plurals.status_count_doors, count = doors.size),
                    countText(id = R.plurals.status_count_windows, count = windows.size),
                ),
            )
        }
    }
}

// The icon drawn in [colour], read in the draw phase, so a changing colour recomposes nothing.
private fun Modifier.tintedBy(colour: () -> Color): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(color = colour(), blendMode = BlendMode.SrcIn)
        }

// A plural whose one argument is its count.
@Composable
private fun countText(@PluralsRes id: Int, count: Int): String = pluralStringResource(id = id, count = count, count)
