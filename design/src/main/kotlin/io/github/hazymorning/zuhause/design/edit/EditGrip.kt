package io.github.hazymorning.zuhause.design.edit

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.disc
import io.github.hazymorning.zuhause.design.control.raiseOf
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedBy

/**
 * The grip a card or room shows in edit mode where its action stands otherwise, as large as it ([size]: a tile's
 * smaller action, or a card's across the row) and in its [tone], so that only the glyph changes: it says the card can
 * be moved, and a touch on it picks the card up at once. It stands raised off a card that is off
 * ([RoundTone.Raised]), lies as a control's face on the face of one that is on ([RoundTone.OnFace]), and on dark glass
 * on a picture ([RoundTone.PhotoDark]).
 */
@Composable
public fun EditGrip(tone: RoundTone, modifier: Modifier = Modifier, size: Dp = Sizes.action) {
    EditFace(glyph = Glyph.Grip, modifier = modifier, tone = tone, size = size)
}

/**
 * The grip a section's heading shows in edit mode where its action stands otherwise, as large as a tile's and as tall
 * as the heading's line: a touch on it picks the section up at once, while a tap anywhere on the heading opens what
 * changes the section.
 */
@Composable
public fun HeadingGrip(modifier: Modifier = Modifier) {
    EditFace(glyph = Glyph.Grip, modifier = modifier, tone = RoundTone.Quiet, size = Sizes.tileAction)
}

// The face of edit mode's signs, as large as the action it stands for ([size]) and in its [tone], with a control's
// corners, its glyph receding.
@Composable
private fun EditFace(glyph: Glyph, modifier: Modifier, tone: RoundTone, size: Dp) {
    val colours = Zuhause.colours
    val isOnPicture = tone == RoundTone.PhotoDark
    val face by animateColorAsState(disc(tone, colours, Zuhause.controlFace), Motion.state(), label = "face")
    Box(
        modifier =
        modifier
            .size(size)
            .raisedBy(
                raise = raiseOf(tone),
                face = face,
                shape = RoundedCornerShape(Radii.control),
                lift = Lift.Control,
            ),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(
            glyph = glyph,
            tint = if (isOnPicture) FixedColours.onPhoto else colours.textSecondary,
            size = Sizes.iconSmall,
        )
    }
}

/** [content], or in edit mode ([isEditing]) the [grip] in its place, the one fading quickly into the other. */
@Composable
internal fun GripOr(isEditing: Boolean, grip: @Composable () -> Unit, content: @Composable () -> Unit) {
    Crossfade(targetState = isEditing, animationSpec = Motion.fade(), label = "grip") { isGrip ->
        if (isGrip) grip() else content()
    }
}
