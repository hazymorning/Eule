package io.github.hazymorning.zuhause.design.edit

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The grip a card or room shows in edit mode where its action stands otherwise, tone in tone: it says the card can be
 * moved, and a touch on it picks the card up at once. [isOnPicture] puts it on dark glass, as on a room picture.
 */
@Composable
public fun EditGrip(modifier: Modifier = Modifier, size: Dp = Sizes.action, isOnPicture: Boolean = false) {
    val colours = Zuhause.colours
    Box(
        modifier =
        modifier
            .size(size)
            .background(if (isOnPicture) FixedColours.photoControlDark else Zuhause.controlFace, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(
            glyph = Glyph.Grip,
            tint = if (isOnPicture) FixedColours.onPhoto else colours.textSecondary,
            size = if (size > Sizes.action) Sizes.icon else Sizes.iconSmall,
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
