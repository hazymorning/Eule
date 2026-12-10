package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphMark
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.InSheet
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
import io.github.hazymorning.zuhause.design.theme.roundedTop
import io.github.hazymorning.zuhause.design.theme.startingOnCapitals
import kotlin.math.roundToInt

/**
 * The one frame of every sheet, and the rules every sheet keeps, whatever it holds.
 *
 * Its head tells what the sheet is about and how that is, once: the [glyph] of what it is, which every sheet has, in
 * the title's ink and as heavy as its letters, filled while what it stands for is on ([isActive]) and an outline while
 * it is off, with no face behind it ([GlyphMark]); its [title], the largest words on the sheet, and under it one quiet
 * line ([subtitle]), such as a device's room and its state, which TalkBack reads out as it changes: open or shut,
 * locked, cleaning, or what it measures, never what a control shows, such as a lamp's brightness, nor on or off where
 * its switch stands at the head's end ([headEnd]), as it does where a device switches; nothing else stands beside the
 * head, and nothing under it says again what it says.
 *
 * Under the head, in the same order on every sheet ([content]): first the control the sheet is for, across it, such as
 * a lamp's brightness, a player's play between its steps, or a thermostat's target between its minus and plus
 * ([io.github.hazymorning.zuhause.design.control.Stepper]); then what sets it finer; then the tabs or rows of what to
 * choose. What the sheet holds further, such as the rows of what a device reads or its history, lies folded under a
 * row that names it ([details]), with a chevron at its end as every row that unfolds, which a tap or a pull up on the
 * sheet unfolds ([isUnfolded], [onUnfold]), so that the sheet is as small as it can be until more is wanted. Last, at
 * its [foot], what the sheet does, in words: the action it is there for across it in the accent, such as a scene's
 * Activate, with any further ones over it, or a question's answers ([SheetFoot]); else the sheet has none. An action
 * is never a row among rows, nor a small key at a side.
 *
 * One height: every control and row on a sheet is as tall as every other ([Sizes.control]), a slider as a key, tabs as
 * a menu, a row of a group as a field, and a round key as wide; a row with a line of detail under its name is one step
 * taller, the same for all ([Sizes.detailRow]); a switch, a glyph or a mark in a row never makes it taller; taller
 * only where its words need more room.
 *
 * Two gaps, so that what belongs together stands together: [SheetGap] between the groups of the sheet, under the head,
 * between the blocks of [content] and over the foot; [ControlGap], a third of it, between the controls of one group,
 * such as a lamp's sliders, a blind's position and its keys, keys that share a row and the keys of the foot, and under
 * the Details' row, as what it unfolds belongs to it. A block keeps no gap of its own around it, and the rows of a
 * group lie on its face with none between them. Content taller than the sheet may grow scrolls between head and foot,
 * which stay where they are, and fades out where it meets them.
 *
 * One place for every value: a bar or a row says what it sets at its start, in words, and its value at its end, such as
 * a slider's "Brightness … 60 %" or a menu's "Suction … Balanced"; a stepper alone holds its value between its keys,
 * and tabs show theirs by the part that is chosen. A finger on a control changes the control alone, never the head. A
 * name heads a group only where it says what the group is for, such as the music that plays elsewhere, and the rows
 * under it do not say it again.
 *
 * Colour follows one rule on every sheet, as on every screen: one face for every control, row and block, a control's
 * ([Zuhause.controlFace]); one accent, always the same, for the one action the sheet is there for or the answer that
 * goes ahead, and for what is on, open, running or chosen: a switch that is on, a key whose device runs, the chosen
 * part of tabs, a chosen tile, the check of a chosen option. A slider's fill alone takes a quieter tone of it, as its
 * words stand on it. Red marks real problems only. No line parts one row from another, and no rim stands around a
 * face. How a key works stands in its own words ("Hold to unlock"), never in a line beside it.
 *
 * No key only closes it: a pull down, a tap beside it and the back gesture do, as on the phone's own sheets.
 *
 * Two upright lines and no more: its margin ([SheetMargin]) at its sides, where every control and block ends, the ink
 * of its glyph starts and its switch ends; and its content line, [Spacing.sheetInset] further in, where every word
 * starts, its title and subtitle, a group's name, a message, the label of a slider or a row, and where the value at a
 * control's end ends ([InSheet]). Under its last key or block lies more room than at its sides ([SheetEnd]), so that
 * nothing sits down on its edge; over its head a little less than at its sides ([Spacing.sheetTop]), as the title's
 * line brings air of its own. On a phone it lies docked on the screen's foot, across the whole screen and round at its
 * top corners alone ([LocalSheetDocked]). Every corner in the sheet is nested in its own, which stands that margin out
 * from it ([Enclosed]): a block and a control alike take half the sheet's corner ([Radii.card], [Radii.control]), so
 * that faces one over another share one corner. In the light theme a shadow lifts the sheet off the screens ([held]).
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
        InSheet {
            OnSurface {
                val isDocked = LocalSheetDocked.current
                val shape = if (isDocked) DockedShape else SheetShape
                Column(
                    modifier =
                    modifier
                        .fillMaxWidth()
                        .held(shape)
                        .clip(shape)
                        .face(Zuhause.colours.nav, shape)
                        .then(if (isDocked) Modifier.windowInsetsPadding(BarsUnder) else Modifier),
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
                        verticalArrangement = Arrangement.spacedBy(SheetGap),
                    ) {
                        content()
                        if (details != null) Details(isUnfolded = isUnfolded, onUnfold = onUnfold, content = details)
                    }
                    if (foot != null) Foot(foot)
                }
            }
        }
    }
}

// The head on the sheet's two lines: the glyph's ink from the margin, the title over its one quiet line from the
// content line, and what switches the device ending on the margin at its end. The words set its height, from their
// capitals to their last baseline, so that the margin over them is measured from the letters; the glyph or the switch's
// pill where taller, as beside a title alone, so that neither reaches into the margin over the head or the gap under
// it. The glyph and the switch stand on the words' middle line, the switch's touch reaching past its pill; where the
// words run past two lines, as a long name or a narrow phone wraps them, on the middle of their first two, where they
// stand in a head of two lines, so that they stay by the title rather than drift down beside the lines under it. The
// glyph is no wider than leaves the gap between the items of a row before the content line, so that every glyph, a
// wide one as a TV is too, keeps clear room before the title.
@Composable
private fun SheetHead(
    title: String,
    subtitle: String?,
    glyph: Glyph,
    isActive: Boolean,
    end: (@Composable () -> Unit)?,
) {
    val colours = Zuhause.colours
    val titleStyle = Zuhause.type.title
    val subtitleStyle = Zuhause.type.body
    val measurer = rememberTextMeasurer()
    Layout(
        modifier = Modifier.fillMaxWidth().padding(start = SheetMargin, top = Spacing.sheetTop, end = SheetMargin),
        content = {
            Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
                GlyphMark(
                    glyph = shown,
                    tint = colours.textPrimary,
                    isFilled = isActive,
                    size = Sizes.iconHead,
                    stroke = Sizes.headStroke,
                    widest = Spacing.sheetInset - Spacing.item,
                )
            }
            Column(modifier = Modifier.startingOnCapitals().endingOnWords()) {
                Text(
                    text = title,
                    style = titleStyle,
                    colour = colours.textPrimary,
                    maxLines = Counts.nameLines,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = subtitleStyle,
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
        val line = Spacing.sheetInset.roundToPx()
        val gap = Spacing.item.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val shownGlyph = measurables[0].measure(loose)
        val shownEnd = measurables.getOrNull(2)?.measure(loose)
        val beside = line + (shownEnd?.let { it.width + gap } ?: 0)
        val words = measurables[1].measure(loose.copy(maxWidth = (constraints.maxWidth - beside).coerceAtLeast(0)))
        // How tall the words stand in two lines, from the title's capitals to the second line's baseline.
        val titleLine = measurer.measure(text = title, style = titleStyle, maxLines = 1)
        val secondBaseline =
            if (subtitle != null) {
                Spacing.line.roundToPx() + measurer.measure(text = subtitle, style = subtitleStyle, maxLines = 1)
                    .firstBaseline.roundToInt()
            } else {
                titleLine.firstBaseline.roundToInt()
            }
        val firstBaseline = words[FirstBaseline]
        val twoLines =
            if (firstBaseline == AlignmentLine.Unspecified) {
                words.height
            } else {
                firstBaseline + titleLine.size.height - titleLine.firstBaseline.roundToInt() + secondBaseline
            }
        val pill = if (shownEnd != null) Sizes.toggleHeight.roundToPx() else 0
        val height = maxOf(words.height, shownGlyph.height, pill)
        val wordsTop = (height - words.height) / 2
        val middle = wordsTop + minOf(words.height, twoLines) / 2
        layout(constraints.maxWidth, height) {
            shownGlyph.placeRelative(x = 0, y = middle - shownGlyph.height / 2)
            words.placeRelative(x = line, y = wordsTop)
            shownEnd?.placeRelative(x = constraints.maxWidth - shownEnd.width, y = middle - shownEnd.height / 2)
        }
    }
}

// What a sheet holds further: the row that names it, on a group's face as every row of a sheet, its chevron at its end
// pointing down while it is folded and up once it is unfolded, then what it holds, a control's gap under the row and
// between its blocks, so that they stand with the row as one group.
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
                modifier = Modifier.fillMaxWidth().padding(top = ControlGap),
                verticalArrangement = Arrangement.spacedBy(ControlGap),
                content = content,
            )
        }
    }
}

// The room around what a sheet shows under its head, inside what scrolls, so that it goes up under the head and down
// under the foot with what it shows: the sheet's gap over it, and under it the gap over the foot ([hasFoot]), else the
// sheet's margin, where the sheet ends. A sheet that shows nothing there keeps the room under it alone.
private fun Modifier.underHead(hasFoot: Boolean): Modifier =
    layout { measurable, constraints ->
        val over = SheetGap.roundToPx()
        val under = (if (hasFoot) SheetGap else SheetEnd).roundToPx()
        val placeable = measurable.measure(constraints.offset(vertical = -(over + under)))
        if (placeable.height == 0) {
            layout(placeable.width, under) {}
        } else {
            layout(placeable.width, over + placeable.height + under) { placeable.place(x = 0, y = over) }
        }
    }

/** The room between a sheet's sides and what it shows ([Spacing.sheet]). */
public val SheetMargin: Dp = Spacing.sheet

/**
 * The room under what a sheet shows, its foot's keys or its last block ([Spacing.sheetEnd]), well more than at its
 * sides. What a sheet's last block draws ends there, so a block keeps no air of its own under it.
 */
public val SheetEnd: Dp = Spacing.sheetEnd

/**
 * The gap between the groups of a sheet ([Spacing.group]): under its head, between its blocks, over its foot, as wide
 * as its margin, so that each group stands apart as the sheet stands in its margin.
 */
public val SheetGap: Dp = Spacing.group

/**
 * The gap between the controls of one group of a sheet ([Spacing.related]), a third of the gap between its groups
 * ([SheetGap]): a lamp's sliders, a blind's position and its keys, keys that share a row and the keys of its foot, so
 * that what belongs together reads as one.
 */
public val ControlGap: Dp = Spacing.related

/** The shape of a sheet: a sheet's corner ([Radii.sheet]) at every corner, as it floats over the screen's foot. */
public val SheetShape: RoundedCornerShape
    @Composable @ReadOnlyComposable
    get() = rounded(Radii.sheet)

/**
 * Whether the sheet being drawn lies docked on the screen's foot across the whole screen, as on a phone ([isDockedIn]):
 * round at its top corners alone, its face running on under the bars at the screen's foot, what it shows above them.
 * The one that lays the sheet out provides it.
 */
public val LocalSheetDocked: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * Whether a sheet docks on the foot of a window [width] wide ([LocalSheetDocked]): where a floating one, a gap off
 * its sides, would be narrower than a sheet's width, as on any phone held upright, it takes the window's width instead.
 */
public fun isDockedIn(width: Dp): Boolean = width < Sizes.sheetWidth + Spacing.item * 2

// The shape of a docked sheet: a sheet's corner at its top corners, square on the screen's foot.
private val DockedShape: RoundedCornerShape
    @Composable @ReadOnlyComposable
    get() = roundedTop(Radii.sheet)

// What a docked sheet's face runs on under, and keeps what it shows above: the bars at the screen's foot, unless the
// keyboard is up, over which the sheet lies.
private val BarsUnder: WindowInsets
    @Composable
    get() = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).exclude(WindowInsets.ime)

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
