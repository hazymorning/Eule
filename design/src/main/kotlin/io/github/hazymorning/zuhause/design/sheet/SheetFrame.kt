package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.fadingEdges
import io.github.hazymorning.zuhause.design.theme.fadingSides
import io.github.hazymorning.zuhause.design.theme.held
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.startingOnCapitals

/**
 * The one frame of every sheet, and the rules every sheet keeps, whatever it holds.
 *
 * Its head tells what the sheet is about and how that is, once: the [glyph] of what it is, which every sheet has, in
 * the accent while it is on ([isActive]) and in the second ink while it is off, as on its card; its [title], the
 * largest words on the sheet, and under it one quiet line ([subtitle]), such as a device's room and its state, which
 * TalkBack reads out as it changes: on or off, open or shut, locked, cleaning, or what it measures, never a value that
 * a control under it shows, such as a lamp's brightness. At the head's end, where a device switches and has more to
 * set, such as a lamp that dims, its switch ([headEnd]); nothing else stands beside the head, and nothing under it says
 * again what it says.
 *
 * Under the head, in the same order on every sheet ([content]): first the control the sheet is for, across it, such as
 * a lamp's brightness, the switch of what only switches
 * ([io.github.hazymorning.zuhause.design.control.PowerBar]), a player's play between its steps, or a thermostat's
 * target between its minus and plus ([io.github.hazymorning.zuhause.design.control.Stepper]); then what sets it finer;
 * then the tabs, chips or rows of what to choose. What the sheet holds further, such as the rows of what a device
 * reads or its history, lies folded under a row that names it ([details]), with a chevron at its end as every row that
 * unfolds, which a tap or a pull up on the sheet unfolds ([isUnfolded], [onUnfold]), so that the sheet is as small as
 * it can be until more is wanted. Last, at its [foot], what the sheet does: the action it is there for across it in the
 * accent, such as a scene's Activate, with any further ones in their words over it, or a question's answers
 * ([SheetFoot]); else the sheet has none.
 *
 * Every control shows the value it sets itself, and only it: a slider in its track, a stepper between its keys, tabs,
 * chips and a menu by what is chosen; a finger on it changes the control alone, never the head. A control that tells
 * what it is by its value, its signs or its choices stands without a name, as does a graph, whose times and values
 * tell what it shows; a name heads a group only where it says what the group is for, such as the lights of a group,
 * and the rows under it do not say it again.
 *
 * Colour follows one rule on every sheet, as on every screen: the accent marks what is on, open, running or chosen,
 * as the card of it shows, and the one action the sheet is there for or the answer that goes ahead; every other key
 * lies on a control's face. A slider fills in a quiet tone of the accent, its thumb in the accent itself. Red marks
 * real problems only. How a key works stands in its own words ("Hold to unlock"), never in a line beside it.
 *
 * No key only closes it: a pull down, a tap beside it and the back gesture do, as on the phone's own sheets.
 *
 * A group's gap ([Spacing.group]) lies under the head, between the blocks of [content] and over the foot, whatever the
 * sheet: a block keeps no gap of its own around it. Content taller than the sheet may grow scrolls between head and
 * foot, which stay where they are, and fades out where it meets them.
 *
 * One margin, [SheetMargin], runs around all it holds, over its head as under its last key. Every corner in the sheet
 * is nested in its own, which stands that margin out from it ([Enclosed]): a block takes half the sheet's corner
 * ([Radii.card]), a control a control's ([Radii.control]). In the light theme a shadow lifts the sheet off the screens
 * ([held]).
 */
@Composable
public fun SheetFrame(
    title: String,
    glyph: Glyph,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isActive: Boolean = false,
    headEnd: (@Composable () -> Unit)? = null,
    foot: SheetFoot? = null,
    details: (@Composable ColumnScope.() -> Unit)? = null,
    isUnfolded: Boolean = false,
    onUnfold: (Boolean) -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    // What scrolls fades out under the head and over the foot, once it lies there.
    val fade = with(LocalDensity.current) { Sizes.scrollFade.toPx() }
    Enclosed(corner = Radii.sheet, inset = SheetMargin) {
        OnSurface {
            Column(
                modifier =
                modifier
                    .fillMaxWidth()
                    .held(SheetShape)
                    .clip(SheetShape)
                    .face(Zuhause.colours.nav, SheetShape),
            ) {
                SheetHead(title = title, subtitle = subtitle, glyph = glyph, isActive = isActive, end = headEnd)
                Column(
                    modifier =
                    Modifier
                        .weight(weight = 1f, fill = false)
                        .fadingEdges(
                            topShown = { scroll.value / fade },
                            bottomShown = { (scroll.maxValue - scroll.value) / fade },
                        )
                        .verticalScroll(scroll)
                        .underHead(hasFoot = foot != null)
                        .padding(horizontal = SheetMargin),
                    verticalArrangement = Arrangement.spacedBy(Spacing.group),
                ) {
                    content()
                    if (details != null) Details(isUnfolded = isUnfolded, onUnfold = onUnfold, content = details)
                }
                if (foot != null) Foot(foot)
            }
        }
    }
}

// The head on the sheet's margins: the glyph, the title over its one quiet line, and what switches the device at its
// end. The words set its height, from their capitals to their last baseline, so that the margin over them is measured
// from the letters; the glyph and the switch stand on their middle line, the switch's touch reaching past them.
@Composable
private fun SheetHead(
    title: String,
    subtitle: String?,
    glyph: Glyph,
    isActive: Boolean,
    end: (@Composable () -> Unit)?,
) {
    val colours = Zuhause.colours
    val ink by animateColorAsState(
        if (isActive) colours.accent else colours.textSecondary,
        Motion.state(),
        label = "ink",
    )
    Layout(
        modifier = Modifier.fillMaxWidth().padding(start = SheetMargin, top = SheetMargin, end = SheetMargin),
        content = {
            Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
                GlyphIcon(glyph = shown, tint = ink, size = Sizes.iconGlyph)
            }
            Column(modifier = Modifier.startingOnCapitals().endingOnWords()) {
                Text(
                    text = title,
                    style = Zuhause.type.title,
                    colour = colours.textPrimary,
                    maxLines = Counts.nameLines,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = Zuhause.type.body,
                        colour = colours.textSecondary,
                        modifier =
                        Modifier
                            .padding(top = Spacing.line)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            if (end != null) Box { end() }
        },
    ) { measurables, constraints ->
        val gap = Spacing.item.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val shownGlyph = measurables[0].measure(loose)
        val shownEnd = measurables.getOrNull(2)?.measure(loose)
        val beside = shownGlyph.width + gap + (shownEnd?.let { it.width + gap } ?: 0)
        val words = measurables[1].measure(loose.copy(maxWidth = (constraints.maxWidth - beside).coerceAtLeast(0)))
        val height = words.height
        layout(constraints.maxWidth, height) {
            shownGlyph.placeRelative(x = 0, y = (height - shownGlyph.height) / 2)
            words.placeRelative(x = shownGlyph.width + gap, y = 0)
            shownEnd?.placeRelative(x = constraints.maxWidth - shownEnd.width, y = (height - shownEnd.height) / 2)
        }
    }
}

// What a sheet holds further: the row that names it, on a group's face as every row of a sheet, its chevron at its end
// pointing down while it is folded and up once it is unfolded, then what it holds, a group's gap under the row.
@Composable
private fun Details(isUnfolded: Boolean, onUnfold: (Boolean) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = stringResource(if (isUnfolded) R.string.control_unfolded else R.string.control_folded)
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroup(
            rows =
            listOf {
                ListRow(
                    title = stringResource(R.string.sheet_details),
                    mark = if (isUnfolded) RowMark.Folds else RowMark.Unfolds,
                    onTap = { onUnfold(!isUnfolded) },
                    isPlain = true,
                    modifier = Modifier.semantics { stateDescription = state },
                )
            },
        )
        AnimatedVisibility(
            visible = isUnfolded,
            enter = expandVertically(Motion.fold) + fadeIn(Motion.fade()),
            exit = shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.group),
                verticalArrangement = Arrangement.spacedBy(Spacing.group),
                content = content,
            )
        }
    }
}

// The room around what a sheet shows under its head, inside what scrolls, so that it goes up under the head and down
// under the foot with what it shows: a group's gap over it, and under it a group's gap over the foot ([hasFoot]), else
// the sheet's margin, where the sheet ends. A sheet that shows nothing there keeps the room under it alone.
private fun Modifier.underHead(hasFoot: Boolean): Modifier =
    layout { measurable, constraints ->
        val over = Spacing.group.roundToPx()
        val under = (if (hasFoot) Spacing.group else SheetMargin).roundToPx()
        val placeable = measurable.measure(constraints.offset(vertical = -(over + under)))
        if (placeable.height == 0) {
            layout(placeable.width, under) {}
        } else {
            layout(placeable.width, over + placeable.height + under) { placeable.place(x = 0, y = over) }
        }
    }

/**
 * The room between a sheet's sides and what it shows, and under what it shows: the page's margin. What a sheet's last
 * block draws ends there too, so a block keeps no air of its own under it.
 */
public val SheetMargin: Dp = Spacing.page

/** The shape of a sheet: a sheet's corner ([Radii.sheet]) at every corner, as it floats over the screen's foot. */
public val SheetShape: RoundedCornerShape
    @Composable @ReadOnlyComposable
    get() = rounded(Radii.sheet)

/**
 * Lays a row that scrolls sideways across the whole sheet, through its margin at either side, as such a row runs to the
 * screen's edges on a page ([io.github.hazymorning.zuhause.design.card.Carousel]): it starts on the sheet's margin and
 * fades out towards its edges instead of being cut off inside them.
 */
@Composable
public fun Modifier.acrossSheet(): Modifier =
    layout { measurable, constraints ->
        val margin = SheetMargin.roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = 2 * margin))
        layout(placeable.width - 2 * margin, placeable.height) { placeable.place(x = -margin, y = 0) }
    }.fadingSides(ground = Zuhause.colours.nav, margin = SheetMargin)
