package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.theme.Enclosed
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
 * Its head tells what the sheet is about and how that is, once: its [title], the largest words on the sheet, and under
 * it one quiet line ([subtitle]), such as a device's room and its state, which TalkBack reads out as it changes: on or
 * off, open or shut, locked, cleaning, or what it measures, never a value that a control under it shows, such as a
 * lamp's brightness. Nothing under the head says again what the head says, and nothing stands beside it.
 *
 * Under the head, in the same order on every sheet ([content]): first what the sheet is for, across it ([MainKeys]),
 * such as a lamp's switch, a robot vacuum's Start, a scene's Activate, a blind's or a player's keys, or a thermostat's
 * target between its minus and plus ([io.github.hazymorning.zuhause.design.control.Stepper]); then what sets it finer,
 * a slider; then the tabs or the menu of what to choose; then the rows of what it reads. A key stands beside what it
 * changes, never across the sheet from it.
 *
 * Every control shows the value it sets itself, and only it: a slider in its track, a stepper between its signs, tabs
 * and a menu by what is chosen; a finger on it changes the control alone, never the head. A control that tells what it
 * is by its value, its signs or its choices stands without a name, as does a graph, whose times and values tell what it
 * shows; a name heads a group only where it says what the group is for, such as the lights of a group or what holds on
 * this page alone, and the rows under it do not say it again.
 *
 * Colour tells state and nothing else: the accent marks what is on, open, running or chosen, as the card of it shows,
 * and every other key lies on a control's face, the one the sheet is for too; red marks real problems only. How a key
 * works stands in its own words ("Hold to unlock"), never in a line beside it.
 *
 * Its [foot] holds what belongs to no one control: a question's or a form's answers in their words, or a device's
 * further actions as glyphs at its end ([SheetFoot]); else the sheet has none. No key only closes it: a pull down, a
 * tap beside it and the back gesture do, as on the phone's own sheets.
 *
 * A group's gap ([Spacing.group]) lies under the head, between the blocks of [content] and over the foot, whatever the
 * sheet: a block keeps no gap of its own around it. Content taller than the sheet may grow scrolls between head and
 * foot, which stay where they are, and fades out where it meets them.
 *
 * One margin, [SheetMargin], runs around all that the card holds, the same on all four sides. Every corner in the card
 * is nested in its own, which stands that margin out from it ([Enclosed]): a block takes half the sheet's corner
 * ([Radii.card]), a control a control's ([Radii.control]). In the light theme a shadow lifts the card off the screens
 * ([held]).
 */
@Composable
public fun SheetFrame(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    foot: SheetFoot? = null,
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
                SheetHead(title = title, subtitle = subtitle)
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
                }
                if (foot != null) Foot(foot)
            }
        }
    }
}

// The head: the title over its one quiet line, on the sheet's margin, starting where the title's capitals start and
// ending where its words end, so that the margin over it is the margin beside it.
@Composable
private fun SheetHead(title: String, subtitle: String?) {
    val colours = Zuhause.colours
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(start = SheetMargin, end = SheetMargin, top = SheetMargin)
            .startingOnCapitals()
            .endingOnWords(),
    ) {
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
 * The room between a sheet's edge and what it shows, on every side alike: the page's margin. What a sheet's last block
 * draws ends there too, so a block keeps no air of its own under it.
 */
public val SheetMargin: Dp = Spacing.page

/** The shape of a sheet: a sheet's corner ([Radii.sheet]) on every corner. */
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
