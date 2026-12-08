package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.HoldButton
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.control.WideTone
import io.github.hazymorning.zuhause.design.control.fill
import io.github.hazymorning.zuhause.design.control.ink
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * An action of a sheet, in its foot beside Back ([SheetFrame]): [text] short and saying just what happens, such as
 * "Turn off", which shows where the action is the sheet's only one; among several, each shows its [glyph] alone, which
 * [text] names for TalkBack. [tone] is the main one's for what the sheet is about, a quiet one's for a way past it, as
 * a [WideButton] has them. While [isPending] it takes no further taps; while not [isEnabled], none at all. One that
 * [needsHold], such as a lock's, runs only once a finger has held it for about a second, as the accent fills it
 * ([HoldButton]); it is a sheet's only action and says so in its words.
 */
@Immutable
public class SheetAction(
    public val text: String,
    public val onTap: () -> Unit,
    public val glyph: Glyph? = null,
    public val tone: WideTone = WideTone.Main,
    public val isPending: Boolean = false,
    public val isEnabled: Boolean = true,
    public val needsHold: Boolean = false,
)

/**
 * A sheet's foot, under all it shows: two halves of its width, a gap apart, as tall as each other. In the first,
 * always, Back: a chevron on no face, which leaves the sheet, or cancels what it asks ([isAsking]). In the second the
 * sheet's [actions], each on a face: one in its word across the half, several as glyphs that share it alike, at most
 * [Counts.sheetActions], in the order the sheet gives them, as they belong together: minus before plus, play between
 * back and on, a dialog's confirming action last, furthest from Back. With none, the half stays empty, so that Back is
 * always where it was. The first half is where the language starts its lines, the left in German, and Back's chevron
 * points that way.
 */
@Composable
internal fun SheetFoot(onClose: () -> Unit, isAsking: Boolean, actions: List<SheetAction>) {
    require(actions.size <= Counts.sheetActions) { "A sheet's foot holds ${Counts.sheetActions} actions at most" }
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = SheetMargin, end = SheetMargin, bottom = SheetMargin),
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        val half = Modifier.weight(1f).fillMaxHeight()
        Back(onClose = onClose, isAsking = isAsking, modifier = half)
        Actions(actions = actions, modifier = half)
    }
}

// Back: its chevron alone in the middle of its half, on no face, and the whole half takes the tap.
@Composable
private fun Back(onClose: () -> Unit, isAsking: Boolean, modifier: Modifier) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val description = stringResource(if (isAsking) R.string.control_cancel else R.string.control_back)
    Box(
        modifier =
        modifier
            .heightIn(min = Sizes.touch)
            .tappable(onTap = onClose)
            .semantics { contentDescription = description }
            .testTag(TestTags.SHEET_CLOSE),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = if (isRtl) Glyph.ChevronRight else Glyph.ChevronLeft, tint = Zuhause.colours.textPrimary)
    }
}

// The sheet's actions in their half: one across it in its word, several side by side as glyphs, a related gap apart,
// in the order the sheet gives them.
@Composable
private fun Actions(actions: List<SheetAction>, modifier: Modifier) {
    val only = actions.singleOrNull()
    if (only != null) {
        WordKey(action = only, modifier = modifier)
        return
    }
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.related)) {
        actions.forEach { action ->
            GlyphKey(action = action, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

// The one action, in its word: a wide button across its half, or one that runs once held where it needs a hold.
@Composable
private fun WordKey(action: SheetAction, modifier: Modifier) {
    if (action.needsHold) {
        HoldButton(label = action.text, onHeld = action.onTap, modifier = modifier, isEnabled = action.isEnabled)
    } else {
        WideButton(
            text = action.text,
            onTap = action.onTap,
            modifier = modifier,
            tone = action.tone,
            isPending = action.isPending,
            isEnabled = action.isEnabled,
        )
    }
}

// One action of several: its glyph in the middle of a face as wide as its share of the half, a ring turning around
// it while it is pending, as around a round button.
@Composable
private fun GlyphKey(action: SheetAction, modifier: Modifier) {
    val glyph = checkNotNull(action.glyph) { "An action among several shows its glyph: ${action.text}" }
    check(!action.needsHold) { "An action that needs a hold is a sheet's only one: ${action.text}" }
    val ink = action.tone.ink
    Box(
        modifier =
        modifier
            .heightIn(min = Sizes.touch)
            .pendingRing(isPending = action.isPending, colour = Zuhause.colours.textSecondary, corner = Radii.control)
            .alpha(if (action.isEnabled) 1f else Alphas.disabled)
            .tappable(onTap = action.onTap, isEnabled = action.isEnabled && !action.isPending)
            .semantics { contentDescription = action.text }
            .background(action.tone.fill, rounded(Radii.control)),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = ink)
    }
}
