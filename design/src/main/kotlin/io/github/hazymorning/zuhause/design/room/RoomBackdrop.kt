package io.github.hazymorning.zuhause.design.room

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import io.github.hazymorning.zuhause.design.card.activeFace
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.calmPicture
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * A room's picture, calmed for the theme ([calmPicture]) and receded into the card's own face
 * ([io.github.hazymorning.zuhause.design.theme.Colours.surfaceCard]): over all of it ([Alphas.roomVeil]), so that it
 * lies only as a quiet ground under the card's glyph and words, and the more from [scrimFrom] (a fraction of its
 * height) to its foot ([Alphas.roomFoot]), under its name. In the light theme the picture so is bright and the words on
 * it dark, in the dark theme dark and the words light, as on every card of the theme. Or the flat face of a room
 * without one
 * ([io.github.hazymorning.zuhause.design.theme.Colours.surfaceCard]), which while the room's lights are on
 * ([isActive]) is the accent dimmed to a face, as a device card's that is on ([activeFace]). A picture that comes after
 * the card, as one decoded while the app starts, fades in over that face rather than taking its place at a stroke.
 */
@Composable
internal fun BoxScope.RoomBackdrop(picture: ImageBitmap?, scrimFrom: Float, isActive: Boolean = false) {
    val colours = Zuhause.colours
    val face by
        animateColorAsState(if (isActive) activeFace() else colours.surfaceCard, Motion.state(), label = "face")
    val veil = colours.surfaceCard
    Spacer(Modifier.matchParentSize().face(face, rounded(Radii.card)))
    Crossfade(
        targetState = picture,
        animationSpec = Motion.fade(),
        modifier = Modifier.matchParentSize(),
        label = "picture",
    ) { shown ->
        if (shown != null) {
            Image(
                bitmap = shown,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = calmPicture(),
                modifier =
                Modifier.fillMaxSize().drawWithContent {
                    drawContent()
                    drawRect(veil, alpha = Alphas.roomVeil)
                    drawRect(easedFade(scrimFrom, veil, Alphas.roomFoot))
                },
            )
        }
    }
}

/**
 * A vertical fade from clear at [from] to [colour] at [alpha] at the foot, eased (smoothstep) so it starts without an
 * edge on any picture: a two-stop linear fade shows a line where it begins on a bright picture.
 */
internal fun easedFade(from: Float, colour: Color, alpha: Float): Brush =
    Brush.verticalGradient(
        *Array(EASE_STEPS + 1) { step ->
            val fraction = step.toFloat() / EASE_STEPS
            val eased = fraction * fraction * (EASE_CURVE - 2 * fraction)
            (from + (1f - from) * fraction) to colour.copy(alpha = alpha * eased)
        },
    )

/** The scrim of a picture with text at its foot, such as a camera's still: darkening from its middle down. */
internal val photoScrim: Brush = easedFade(from = 0.4f, colour = FixedColours.photoScrim, alpha = Alphas.scrimFoot)

// Smoothstep: 3t² − 2t³, flat where the fade begins and where it ends.
private const val EASE_STEPS = 8
private const val EASE_CURVE = 3f

/** The text colours over a room's picture or its face, or over a camera's still. */
internal class RoomInk(val strong: Color, val muted: Color)

/** The words on a room's card, its picture receded into the card's face: the theme's own inks, as on any card. */
@Composable
internal fun roomInk(): RoomInk {
    val colours = Zuhause.colours
    return RoomInk(strong = colours.textPrimary, muted = colours.textSecondary)
}

/** The words over the darkening at the foot of a camera's still: white, the second line a little back. */
internal fun photoInk(): RoomInk =
    RoomInk(strong = FixedColours.onPhoto, muted = FixedColours.onPhoto.copy(alpha = Alphas.onPhotoSecondary))
