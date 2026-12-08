package io.github.hazymorning.zuhause.design.room

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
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
import io.github.hazymorning.zuhause.design.theme.PictureLook
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.calmPicture
import io.github.hazymorning.zuhause.design.theme.face

/**
 * A room's picture, calmed for the theme ([calmPicture]), under a scrim that darkens it from [scrimFrom] (a fraction
 * of its height) to its foot, enough for white text on a white picture, and in the dark theme under a faint veil of
 * the same tone all over; or the flat face of a room without one
 * ([io.github.hazymorning.zuhause.design.theme.Colours.surfaceCard]), which while the room's lights are on
 * ([isActive]) is the accent dimmed to a face, as a device card's that is on ([activeFace]). A picture that comes after
 * the card, as one decoded while the app starts, fades in over that face rather than taking its place at a stroke.
 */
@Composable
internal fun BoxScope.RoomBackdrop(picture: ImageBitmap?, scrimFrom: Float, isActive: Boolean = false) {
    val colours = Zuhause.colours
    val face by
        animateColorAsState(if (isActive) activeFace() else colours.surfaceCard, Motion.state(), label = "face")
    Spacer(Modifier.matchParentSize().face(face, RoundedCornerShape(Radii.card)))
    Crossfade(
        targetState = picture,
        animationSpec = Motion.fade(),
        modifier = Modifier.matchParentSize(),
        label = "picture",
    ) { shown ->
        if (shown != null) {
            val veil = if (colours.isDark) PictureLook.VEIL_DARK else 0f
            Image(
                bitmap = shown,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = calmPicture(),
                modifier =
                Modifier.fillMaxSize().drawWithContent {
                    drawContent()
                    drawRect(FixedColours.photoScrim, alpha = veil)
                    drawRect(easedFade(scrimFrom, FixedColours.photoScrim, Alphas.scrimFoot))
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

/** The text colours over a room's picture or its face. */
internal class RoomInk(val strong: Color, val muted: Color)

@Composable
internal fun roomInk(onPicture: Boolean): RoomInk {
    val colours = Zuhause.colours
    if (!onPicture) return RoomInk(strong = colours.textPrimary, muted = colours.textSecondary)
    return RoomInk(strong = FixedColours.onPhoto, muted = FixedColours.onPhoto.copy(alpha = Alphas.onPhotoSecondary))
}
