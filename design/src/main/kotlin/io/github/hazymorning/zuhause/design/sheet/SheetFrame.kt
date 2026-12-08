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
 * The one frame of every sheet: a card that holds what the sheet is about, and at its foot the way back and what the
 * sheet does.
 *
 * The card's head tells what the sheet is about and how that is, once: its [title], the largest words on the sheet,
 * and under it one quiet line ([subtitle]), such as a device's room and its state, which TalkBack reads out as it
 * changes. Nothing under the head says again what the head says, and nothing stands beside it.
 *
 * Under it [content], a group's gap ([Spacing.group]) under the head and between its blocks, whatever the sheet: a
 * block keeps no gap of its own around it. Content taller than the sheet may grow scrolls between head and foot, which
 * stay where they are, and fades out where it meets them.
 *
 * The foot, a group's gap under what the sheet shows, is the same on every sheet ([SheetFoot]): Back in one half,
 * always, a chevron on no face, or Cancel where the sheet asks something ([isAsking]), such as whether to reset; the
 * sheet's [actions] in the other half, each on a face, one in its word, several as glyphs, such as a thermostat's
 * minus and plus. Which half is which follows the hand the phone is held in, the actions under its thumb.
 *
 * One margin, [SheetMargin], runs around all that the card holds, the same on all four sides. Every corner in the card
 * is nested in its own, which stands that margin out from it ([Enclosed]): a block takes half the sheet's corner
 * ([Radii.card]), a control a control's ([Radii.control]). In the light theme a shadow lifts the card off the screens
 * ([held]).
 */
@Composable
public fun SheetFrame(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: List<SheetAction> = emptyList(),
    isAsking: Boolean = false,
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
                        .betweenHeadAndFoot()
                        .padding(horizontal = SheetMargin),
                    verticalArrangement = Arrangement.spacedBy(Spacing.group),
                ) {
                    content()
                }
                SheetFoot(onClose = onClose, isAsking = isAsking, actions = actions)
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
            style = Zuhause.type.headline,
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

// The room around what a sheet shows between its head and its foot: a group's gap over it and under it, inside what
// scrolls, so that it goes up under the head and down under the foot with what it shows. A sheet that shows nothing
// there, such as a switch's, which its head and its action say all of, keeps one gap between its head and its foot.
private fun Modifier.betweenHeadAndFoot(): Modifier =
    layout { measurable, constraints ->
        val gap = Spacing.group.roundToPx()
        val placeable = measurable.measure(constraints.offset(vertical = -2 * gap))
        if (placeable.height == 0) {
            layout(placeable.width, gap) {}
        } else {
            layout(placeable.width, gap + placeable.height + gap) { placeable.place(x = 0, y = gap) }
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
