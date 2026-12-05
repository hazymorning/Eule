package io.github.hazymorning.zuhause.design.edit

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The grip a card or room shows in edit mode where its action stands otherwise, as large as it ([size]: a tile's
 * smaller action, or a card's across the row) and tone in tone: it says the card can be moved, and a touch on it picks
 * the card up at once. [isOnPicture] puts it on dark glass, as on a room picture.
 */
@Composable
public fun EditGrip(modifier: Modifier = Modifier, isOnPicture: Boolean = false, size: Dp = Sizes.action) {
    EditDisc(glyph = Glyph.Grip, modifier = modifier, isOnPicture = isOnPicture, size = size)
}

/**
 * The pencil a section's heading shows in edit mode where its action stands otherwise, in the grip's look: what
 * cannot be moved but can be changed. A tap opens what changes it ([onTap]); [description] says so for TalkBack. It
 * takes the room of a heading's line and stands out over it, rather than making the heading taller.
 */
@Composable
public fun EditPencil(description: String, onTap: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier =
        modifier
            .size(width = Sizes.action, height = Sizes.titleRow)
            .tappable(onTap = onTap)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        EditDisc(
            glyph = Glyph.Edit,
            modifier = Modifier.wrapContentSize(unbounded = true),
            isOnPicture = false,
            size = Sizes.action,
        )
    }
}

// The disc of edit mode's signs, as large as the action it stands for ([size]) and in a control's tone, its glyph
// receding.
@Composable
private fun EditDisc(glyph: Glyph, modifier: Modifier, isOnPicture: Boolean, size: Dp) {
    val colours = Zuhause.colours
    Box(
        modifier =
        modifier
            .size(size)
            .background(if (isOnPicture) FixedColours.photoControlDark else Zuhause.controlFace, CircleShape),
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
