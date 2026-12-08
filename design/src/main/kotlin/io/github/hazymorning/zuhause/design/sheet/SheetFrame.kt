package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.design.theme.fadingEdges
import io.github.hazymorning.zuhause.design.theme.fadingSides
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * The one frame of every sheet: its head, which tells what the sheet is about and how that is, once: its [title], the
 * largest words on the sheet, and under it one quiet line ([subtitle]), such as a device's room and its state, which
 * TalkBack reads out as it changes; at the head's end the close button, and before it the one [action] of what the
 * sheet is about, such as a light's switch. Nothing under the head says again what the head says. Under it [content] in
 * a column, a group's gap ([Spacing.group]) under the head and between its blocks, whatever the sheet: a block keeps no
 * gap of its own around it. One margin, [SheetMargin], runs around all of it, the same on all four sides, so that no
 * sheet stands taller at its foot than at its sides. Every corner in the sheet is nested in the sheet's own, which
 * stands that margin out from it ([Enclosed]): a block takes half the sheet's corner ([Radii.card]), a control a
 * control's ([Radii.control]). Content taller than the sheet may grow scrolls under the head, which stays where it is,
 * and fades out where it meets the head or the sheet's foot.
 */
@Composable
public fun SheetFrame(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val scroll = rememberScrollState()
    // What scrolls fades out under the head and at the foot, once it lies there.
    val fade = with(LocalDensity.current) { Sizes.scrollFade.toPx() }
    Enclosed(corner = Radii.sheet, inset = SheetMargin) {
        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = SheetMargin, end = SheetMargin, top = SheetMargin)
                    .endingOnWords(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(Spacing.item),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = type.headline,
                        colour = colours.textPrimary,
                        maxLines = Counts.nameLines,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = type.body,
                            colour = colours.textSecondary,
                            modifier =
                            Modifier
                                .padding(top = Spacing.line)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
                action?.invoke()
                RoundButton(
                    glyph = Glyph.Close,
                    description = stringResource(R.string.control_close),
                    onTap = onClose,
                    tone = RoundTone.Quiet,
                    size = Sizes.button,
                    modifier = Modifier.testTag(TestTags.SHEET_CLOSE),
                )
            }
            Column(
                modifier =
                Modifier
                    .weight(weight = 1f, fill = false)
                    .fadingEdges(
                        topShown = { scroll.value / fade },
                        bottomShown = { (scroll.maxValue - scroll.value) / fade },
                    )
                    .verticalScroll(scroll)
                    .underHead()
                    .padding(horizontal = SheetMargin),
                verticalArrangement = Arrangement.spacedBy(Spacing.group),
            ) {
                content()
            }
        }
    }
}

// The room around what a sheet shows under its head: a group's gap under the head and the sheet's margin under the
// last block. A sheet that shows nothing there, such as a switch's, which its head says all of, ends its margin under
// the head instead.
private fun Modifier.underHead(): Modifier =
    layout { measurable, constraints ->
        val above = Spacing.group.roundToPx()
        val below = SheetMargin.roundToPx()
        val placeable = measurable.measure(constraints.offset(vertical = -(above + below)))
        if (placeable.height == 0) {
            layout(placeable.width, below) {}
        } else {
            layout(placeable.width, above + placeable.height + below) { placeable.place(x = 0, y = above) }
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
