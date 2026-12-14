package io.github.hazymorning.malu.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.malu.design.Radius
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.LocalGroupCorner
import io.github.hazymorning.malu.ui.theme.MaluTheme

/** The shape of the band being drawn, which its group gives it. */
private val LocalBandShape = staticCompositionLocalOf<Shape?> { null }

/** Outer corners at the ends of a group, small ones where two of its bands meet. */
@Composable
fun groupShape(index: Int, count: Int): Shape {
    val outer = LocalGroupCorner.current
    val top = if (index == 0) outer else Radius.between
    val bottom = if (index == count - 1) outer else Radius.between
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** What a group of bands is about; its words line up with the words of a row without a glyph. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaluTheme.palette.inkMuted,
        modifier = modifier.padding(horizontal = Spacing.inset).semantics { heading() },
    )
}

/** A sentence under a group, about all of it. */
@Composable
fun GroupNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaluTheme.palette.inkMuted,
        modifier = modifier.padding(horizontal = Spacing.inset),
    )
}

/** A section with an optional label above it; the column keeps the room under the label. */
@Composable
fun Group(label: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
        if (label != null) GroupLabel(label)
        content()
    }
}

/** Collects the bands of a [SettingsGroup]. */
class GroupScope internal constructor() {
    internal val bands = mutableListOf<@Composable () -> Unit>()

    fun band(content: @Composable () -> Unit) {
        bands += content
    }
}

/** Bands that belong together, close to each other, under an optional label and over an optional note. */
@Composable
fun SettingsGroup(modifier: Modifier = Modifier, label: String? = null, note: String? = null, content: GroupScope.() -> Unit) {
    val bands = GroupScope().apply(content).bands
    Group(label, modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.between)) {
            bands.forEachIndexed { index, band ->
                CompositionLocalProvider(LocalBandShape provides groupShape(index, bands.size)) { band() }
            }
        }
        if (note != null) GroupNote(note)
    }
}

/**
 * One band of a group in a lazy list, with the room above it: [first] above the first band, the gap of a group above
 * every other. A lazy list cannot hold its gaps in a column, so each band brings its own.
 */
@Composable
fun LazyBand(index: Int, count: Int, modifier: Modifier = Modifier, first: Dp = Spacing.section, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth()) {
        Spacer(Modifier.height(if (index == 0) first else Spacing.between))
        CompositionLocalProvider(LocalBandShape provides groupShape(index, count)) { content() }
    }
}

/** The shape of a band: as its group gives it, or rounded all round on its own. */
@Composable
fun bandShape(): Shape = LocalBandShape.current ?: RoundedCornerShape(LocalGroupCorner.current)

/**
 * One row on its own tonal band: a glyph, a title and the row's state as a second line. A row opens, acts or shows,
 * with one tap target; [trailing] holds what has no touch room of its own, [trailingControl] a button that has.
 * Title and state wrap in full, so that a large font never cuts what they say; [titleLines] caps names someone gave,
 * [stateLines] data such as addresses. A screen reader offers [actions] on the row itself.
 */
@Composable
fun BandRow(
    title: String,
    modifier: Modifier = Modifier,
    state: String? = null,
    stateColor: Color = Color.Unspecified,
    stateLines: Int = Int.MAX_VALUE,
    titleLines: Int = Int.MAX_VALUE,
    glyph: ImageVector? = null,
    glyphColor: Color = Color.Unspecified,
    busy: Boolean = false,
    titleFont: FontFamily? = null,
    tag: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    actions: List<CustomAccessibilityAction> = emptyList(),
    leadingControl: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    trailingControl: (@Composable () -> Unit)? = null,
) {
    val palette = MaluTheme.palette
    val shape = bandShape()
    val pressable = if (onClick != null) {
        Modifier.clip(shape).clickable(enabled = enabled && !busy, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }.then(if (actions.isEmpty()) Modifier else Modifier.semantics { customActions = actions })
        // What the tone shows, a screen reader says: the band of the page shown beside the list is the chosen one.
        .then(if (selected) Modifier.semantics { this.selected = true } else Modifier)
    // On the tone of what is chosen, quieter ink would not read: words and glyph take the ink.
    val quiet = if (selected) palette.onAccentSoft else Color.Unspecified
    Surface(shape = shape, color = if (selected) palette.accentSoft else palette.surface, modifier = modifier.fillMaxWidth()) {
        RowContent(
            title = title,
            state = state,
            stateColor = stateColor.takeOrElse { quiet },
            stateLines = stateLines,
            titleLines = titleLines,
            glyph = glyph,
            glyphColor = glyphColor.takeOrElse { quiet },
            busy = busy,
            titleFont = titleFont,
            tag = tag,
            enabled = enabled,
            leadingControl = leadingControl,
            trailing = trailing,
            trailingControl = trailingControl,
            modifier = pressable,
        )
    }
}

/** A row that switches something on or off; the whole row takes the tap. */
@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    state: String? = null,
    glyph: ImageVector? = null,
    inBand: Boolean = true,
) {
    val shape = if (inBand) bandShape() else RoundedCornerShape(Radius.between)
    val toggle = Modifier.clip(shape).toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
    val row: @Composable () -> Unit = {
        RowContent(
            title = title,
            state = state,
            glyph = glyph,
            trailing = { SettingSwitch(checked, null) },
            modifier = toggle,
        )
    }
    if (inBand) {
        Surface(shape = shape, color = MaluTheme.palette.surface, modifier = modifier.fillMaxWidth()) { row() }
    } else {
        Box(modifier.fillMaxWidth()) { row() }
    }
}

/** One of several choices; the chosen one carries a tick, and every one keeps the room for it. */
@Composable
fun OptionRow(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    state: String? = null,
    titleFont: FontFamily? = null,
    inBand: Boolean = true,
) {
    val shape = if (inBand) bandShape() else RoundedCornerShape(Radius.between)
    val select = Modifier.clip(shape).selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
    val row: @Composable () -> Unit = {
        RowContent(
            title = title,
            state = state,
            titleFont = titleFont,
            minHeight = if (inBand) Sizes.row else Sizes.option,
            trailing = { Tick(selected) },
            modifier = select,
        )
    }
    if (inBand) {
        Surface(shape = shape, color = MaluTheme.palette.surface, modifier = modifier.fillMaxWidth()) { row() }
    } else {
        Box(modifier.fillMaxWidth()) { row() }
    }
}

@Composable
private fun RowContent(
    title: String,
    modifier: Modifier = Modifier,
    state: String? = null,
    stateColor: Color = Color.Unspecified,
    stateLines: Int = Int.MAX_VALUE,
    titleLines: Int = Int.MAX_VALUE,
    glyph: ImageVector? = null,
    glyphColor: Color = Color.Unspecified,
    busy: Boolean = false,
    titleFont: FontFamily? = null,
    tag: String? = null,
    enabled: Boolean = true,
    minHeight: Dp = Sizes.row,
    leadingControl: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    trailingControl: (@Composable () -> Unit)? = null,
) {
    val palette = MaluTheme.palette
    Layout(
        content = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    leadingControl != null -> {
                        leadingControl()
                        Spacer(Modifier.width(Spacing.afterControl))
                    }
                    busy -> {
                        Box(Modifier.size(Sizes.glyph), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = palette.accent, strokeWidth = Sizes.stroke, modifier = Modifier.size(Sizes.spinner))
                        }
                        Spacer(Modifier.width(Spacing.glyph))
                    }
                    glyph != null -> {
                        Icon(glyph, contentDescription = null, tint = glyphColor.takeOrElse { palette.inkMuted }, modifier = Modifier.size(Sizes.glyph))
                        Spacer(Modifier.width(Spacing.glyph))
                    }
                }
            }
            Words(title, state, stateColor, stateLines, titleLines, titleFont, tag)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (trailing != null) {
                    Spacer(Modifier.width(Spacing.trail))
                    trailing()
                }
            }
            Box { trailingControl?.invoke() }
        },
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else DISABLED)
            .heightIn(min = minHeight)
            .padding(
                start = if (leadingControl != null) Spacing.controlInset else Spacing.inset,
                end = if (trailingControl != null) Spacing.controlInset else Spacing.inset,
            )
            .padding(vertical = Spacing.row),
    ) { (leadPart, wordsPart, trailPart, controlPart), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val lead = leadPart.measure(loose)
        val trail = trailPart.measure(loose)
        val control = controlPart.measure(loose)
        val width = constraints.maxWidth
        val room = width - lead.width - trail.width - control.width
        // A button at the end that would leave the words less room than itself goes below them, as with a large font;
        // the words then keep to the inset that a row without a button has.
        val below = control.width > 0 && room < control.width
        val reach = Spacing.reach.roundToPx()
        val wordsWidth = (if (below) width - lead.width - trail.width - reach else room).coerceAtLeast(0)
        val words = wordsPart.measure(loose.copy(minWidth = wordsWidth, maxWidth = wordsWidth))
        val line = maxOf(lead.height, words.height, trail.height, if (below) 0 else control.height)
        val height = maxOf(constraints.minHeight, if (below) line + control.height else line)
        // Side by side, everything sits in the middle of the row; with the button below, the rest sits in the middle above it.
        val middle = if (below) line else height
        layout(width, height) {
            lead.placeRelative(0, (middle - lead.height) / 2)
            words.placeRelative(lead.width, (middle - words.height) / 2)
            trail.placeRelative(lead.width + wordsWidth, (middle - trail.height) / 2)
            if (below) {
                control.placeRelative(width - control.width, line)
            } else {
                control.placeRelative(width - control.width, (height - control.height) / 2)
            }
        }
    }
}

/** A row's title, with its tag, over its state. */
@Composable
private fun Words(
    title: String,
    state: String?,
    stateColor: Color,
    stateLines: Int,
    titleLines: Int,
    titleFont: FontFamily?,
    tag: String?,
) {
    val palette = MaluTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
        // A tag stands right after the title and goes to the next line when both do not fit.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
            verticalArrangement = Arrangement.spacedBy(Spacing.line),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = titleFont,
                maxLines = titleLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (tag != null) Tag(tag)
        }
        if (state != null) {
            Text(
                state,
                style = MaterialTheme.typography.bodyMedium,
                color = stateColor.takeOrElse { palette.inkMuted },
                maxLines = stateLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A switch in ink; off, it shows its outline, so that it reads as a switch on any band. */
@Composable
fun SettingSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) {
    Switch(checked = checked, onCheckedChange = onCheckedChange, colors = switchColors())
}

/** The mark of the chosen option, or the room for it. */
@Composable
fun Tick(shown: Boolean) {
    Box(Modifier.size(Sizes.glyph), contentAlignment = Alignment.Center) {
        if (shown) Icon(Icons.Check, contentDescription = null, tint = MaluTheme.palette.accent, modifier = Modifier.size(Sizes.glyph))
    }
}

/** A glyph button at the end of a row; its touch room is the gap before it. */
@Composable
fun RowIconButton(glyph: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(Sizes.touch)) {
        Icon(glyph, contentDescription = label, tint = MaluTheme.palette.inkMuted, modifier = Modifier.size(Sizes.glyph))
    }
}

/** A short word in a quiet pill, such as the one that recommends an option. */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier) {
    val palette = MaluTheme.palette
    Surface(shape = CircleShape, color = palette.accentSoft, contentColor = palette.onAccentSoft, modifier = modifier) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = Spacing.tag, vertical = Spacing.line),
        )
    }
}

private const val DISABLED = 0.38f
