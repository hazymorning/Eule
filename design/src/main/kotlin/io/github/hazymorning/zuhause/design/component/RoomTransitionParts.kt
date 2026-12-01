package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import io.github.hazymorning.zuhause.design.Gradients
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.palette.ChannelBounds
import io.github.hazymorning.zuhause.design.palette.Palette
import io.github.hazymorning.zuhause.design.palette.veilAlpha
import androidx.compose.ui.geometry.lerp as lerpRect
import androidx.compose.ui.util.lerp as lerpFloat

/**
 * The room outline at [progress] (foundations 12.4.2): from the [card]'s bounds with [cardRadius]
 * (the card's radius times its current scale) to the [window] with square corners.
 */
public fun roomOutline(card: Rect, window: Rect, cardRadius: Float, progress: Float): RoundRect =
    RoundRect(
        rect = lerpRect(start = card, stop = window, fraction = progress),
        cornerRadius = CornerRadius(lerpFloat(start = cardRadius, stop = 0f, fraction = progress)),
    )

/**
 * Where the room outline starts when there is no card to grow from: the [window] inset on each
 * side by `Motion.roomFallbackInset` of its width (left, right) and height (top, bottom), with
 * `Radii.roomCard`. It fades in over `Motion.roomFallbackFade`.
 */
public fun roomFallbackBounds(window: Rect): Rect {
    val x = window.width * Motion.roomFallbackInset
    val y = window.height * Motion.roomFallbackInset
    return Rect(left = window.left + x, top = window.top + y, right = window.right - x, bottom = window.bottom - y)
}

/**
 * The colour field of the room transition over [size] at [progress] (foundations 12.4.3): one linear
 * gradient that turns from the room face's `Gradients.roomFaceAngle` to the wash's vertical, its
 * stops moving in Oklab from `roomFaceStart` and `roomFaceEnd` to `backdropTop` and `backdropBottom`
 * of the [room]'s palette. At 0 it is the card's face, at 1 exactly the room's wash.
 */
public fun roomColourField(room: Palette, size: Size, progress: Float): Brush {
    val stops =
        room.copy(
            roomFaceStart = lerp(start = room.roomFaceStart, stop = room.backdropTop, fraction = progress),
            roomFaceEnd = lerp(start = room.roomFaceEnd, stop = room.backdropBottom, fraction = progress),
        )
    val angle = lerpFloat(start = Gradients.roomFaceAngle, stop = WASH_ANGLE, fraction = progress)
    return roomFaceBrush(palette = stops, size = size, angle = angle)
}

/** A veil behind the travelling name: its [colour] at [alpha]. */
public data class NameVeil(public val colour: Color, public val alpha: Float)

/**
 * The veil the travelling name of an image room needs at one frame (foundations 12.4.3), for [text]
 * over [zone], the image's channel bounds under the name's text zone: `Scrims.nameVeilDark` under
 * light text, the room's [backdropTop] under dark text, at the least alpha at which the name holds
 * `Contrast.nonText`, at most `Scrims.nameVeilMax`.
 */
public fun roomNameVeil(zone: ChannelBounds, text: Color, backdropTop: Color): NameVeil {
    val colour = if (text.luminance() > HALF) Scrims.nameVeilDark else backdropTop
    return NameVeil(colour = colour, alpha = minOf(a = veilAlpha(zone, text, colour), b = Scrims.nameVeilMax))
}

// Text above this relative luminance is light text.
private const val HALF = 0.5f

// The wash runs from top to bottom: 180° as in CSS.
private const val WASH_ANGLE = 180f
