package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.animateContentSize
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.zIndex
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.control.WideTone
import io.github.hazymorning.zuhause.design.theme.Colours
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
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The one frame of every sheet: a card that holds what the sheet is about, and behind it a second card, as wide and a
 * little taller, whose foot alone shows under the first, with the sheet's way out on it.
 *
 * The card's head tells what the sheet is about and how that is, once: its [title], the largest words on the sheet,
 * and under it one quiet line ([subtitle]), such as a device's room and its state, which TalkBack reads out as it
 * changes. Nothing under the head says again what the head says, and nothing stands beside it.
 *
 * Under it [content], a group's gap ([Spacing.group]) under the head and between its blocks, whatever the sheet: a
 * block keeps no gap of its own around it. Content taller than the sheet may grow scrolls between head and foot, which
 * stay where they are, and fades out where it meets them.
 *
 * At the card's foot it is acted on: what the sheet is about done in a word ([actions]), such as "Turn off", each a
 * button across the width, a group's gap under what the sheet shows.
 *
 * Under the card, on the card behind it, it is left: the one word "Close", or "Cancel" where the sheet asks something
 * ([isAsking]), such as whether to reset, alone in the middle of that foot, which takes a tap anywhere on it. The card
 * behind is all but clear, the sheet's tone as a veil over the dimmed screens ([Colours.veil]), so that the way out
 * reads as part of the sheet, yet apart from what it holds. In the light theme the shadow that lifts the sheet off the
 * screens falls around both cards together ([held]).
 *
 * One margin, [SheetMargin], runs around all that the card holds, the same on all four sides, and over and under the
 * way out's word. Every corner in the card is nested in its own, which stands that margin out from it ([Enclosed]): a
 * block takes half the sheet's corner ([Radii.card]), a control a control's ([Radii.control]).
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
            Column(modifier = modifier.fillMaxWidth().held(SheetShape)) {
                Column(
                    modifier =
                    Modifier
                        .weight(weight = 1f, fill = false)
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
                            .betweenHeadAndFoot(below = if (actions.isEmpty()) SheetMargin else Spacing.group)
                            .padding(horizontal = SheetMargin),
                        verticalArrangement = Arrangement.spacedBy(Spacing.group),
                    ) {
                        content()
                    }
                    SheetActions(actions = actions)
                }
                SheetWayOut(isAsking = isAsking, onClose = onClose)
            }
        }
    }
}

/**
 * An action of a sheet, at its foot over its way out ([SheetFrame]): [text] short and saying just what happens, such as
 * "Turn off"; [tone] the main one's for what the sheet is about, a quiet one for a way past it, as a [WideButton] has
 * them. While [isPending] it takes no further taps; while not [isEnabled], none at all.
 */
@Immutable
public class SheetAction(
    public val text: String,
    public val onTap: () -> Unit,
    public val tone: WideTone = WideTone.Main,
    public val isPending: Boolean = false,
    public val isEnabled: Boolean = true,
)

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

// The foot of the sheet's card: its [actions], a related gap apart, and the sheet's margin under them; with none,
// nothing, as the room under what the sheet shows is that margin then. As actions come and go, such as Dismiss all
// once one entry is left, it grows and shrinks smoothly.
@Composable
private fun SheetActions(actions: List<SheetAction>) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .animateContentSize(Motion.fold)
            .padding(horizontal = SheetMargin)
            .padding(bottom = if (actions.isEmpty()) 0.dp else SheetMargin),
        verticalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        actions.forEach { action ->
            WideButton(
                text = action.text,
                onTap = action.onTap,
                tone = action.tone,
                isPending = action.isPending,
                isEnabled = action.isEnabled,
            )
        }
    }
}

// The way out, on the card behind the sheet's: its one word in the middle of the foot that shows under the sheet's
// card, the sheet's margin over its capitals and under its line, and a tap anywhere on that foot takes it. It lies
// behind the sheet's card, as the card it is on does, and rises under that card's corners, where it shows beside them.
@Composable
private fun SheetWayOut(isAsking: Boolean, onClose: () -> Unit) {
    val colours = Zuhause.colours
    Box(
        modifier =
        Modifier
            .zIndex(BEHIND)
            .fillMaxWidth()
            .behindCorners(face = colours.veil, corner = Radii.sheet)
            .tappable(onTap = onClose)
            .testTag(TestTags.SHEET_CLOSE)
            .padding(SheetMargin),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(if (isAsking) R.string.control_cancel else R.string.control_close),
            style = Zuhause.type.label,
            colour = colours.onVeil,
            align = TextAlign.Center,
            modifier = Modifier.startingOnCapitals().endingOnWords(),
        )
    }
}

// A face of [face] under the element, with a [corner] at either end of its foot, that reaches up behind what lies
// over it as far as that corner: the foot of the card behind a sheet's, which shows under the sheet's card and beside
// its rounded corners.
private fun Modifier.behindCorners(face: Color, corner: Dp): Modifier =
    drawWithCache {
        val radius = CornerRadius(corner.toPx())
        val outline =
            RoundRect(
                left = 0f,
                top = -radius.y,
                right = size.width,
                bottom = size.height,
                bottomRightCornerRadius = radius,
                bottomLeftCornerRadius = radius,
            )
        val path = Path().apply { addRoundRect(outline) }
        onDrawBehind { drawPath(path, face) }
    }

// The room around what a sheet shows between its head and its foot: a group's gap over it and the room [below] under
// it, inside what scrolls, so that it goes up under the head and down under the foot with what it shows. A sheet that
// shows nothing there, such as a switch's, which its head and its action say all of, keeps the room [below] alone.
private fun Modifier.betweenHeadAndFoot(below: Dp): Modifier =
    layout { measurable, constraints ->
        val over = Spacing.group.roundToPx()
        val under = below.roundToPx()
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

// Where the card behind a sheet's lies: under it.
private const val BEHIND = -1f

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
