package io.github.hazymorning.zuhause.design.room

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.design.theme.ScrimStops
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.toneGradient

/** A room's picture under its scrim, or its tone's wash when it has no picture. */
@Composable
internal fun BoxScope.RoomBackdrop(picture: ImageBitmap?, tone: RoomTone) {
    if (picture == null) {
        Spacer(Modifier.matchParentSize().background(toneGradient(Zuhause.colours, tone)))
    } else {
        Image(
            bitmap = picture,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Spacer(Modifier.matchParentSize().background(photoScrim))
    }
}

/**
 * Darkens the lower half of a picture enough for white text on a white picture (WCAG AA) from
 * `ScrimStops.text` down. It eases in above that, so no edge shows on a bright picture.
 */
internal val photoScrim: Brush =
    Brush.verticalGradient(
        *Array(EASE_STEPS + 1) { step ->
            val fraction = step.toFloat() / EASE_STEPS
            val eased = fraction * fraction * (EASE_CURVE - 2 * fraction)
            val stop = ScrimStops.start + (ScrimStops.text - ScrimStops.start) * fraction
            stop to FixedColours.photoScrim.copy(alpha = Alphas.scrimText * eased)
        },
        1f to FixedColours.photoScrim.copy(alpha = Alphas.scrimFoot),
    )

// Smoothstep: 3t² − 2t³, flat where the scrim begins and where it reaches its text strength.
private const val EASE_STEPS = 8
private const val EASE_CURVE = 3

/** The text colours over a room's picture or tone; text on a picture carries a faint shadow. */
internal class RoomInk(val strong: Color, val muted: Color, private val shadow: Shadow?) {
    fun style(style: TextStyle): TextStyle = if (shadow == null) style else style.merge(TextStyle(shadow = shadow))
}

@Composable
internal fun roomInk(onPicture: Boolean): RoomInk {
    val colours = Zuhause.colours
    if (!onPicture) return RoomInk(strong = colours.ink, muted = colours.inkMuted, shadow = null)
    val shadow =
        with(LocalDensity.current) {
            Shadow(
                color = FixedColours.textShadow,
                offset = Offset(x = 0f, y = Sizes.textShadowOffset.toPx()),
                blurRadius = Sizes.textShadowRadius.toPx(),
            )
        }
    return RoomInk(strong = FixedColours.onPhoto, muted = FixedColours.onPhoto, shadow = shadow)
}
