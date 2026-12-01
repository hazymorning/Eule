package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.round
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.AppText
import io.github.hazymorning.zuhause.design.component.roomNameVeil
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import kotlin.math.pow
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.lerp as lerpOffset
import androidx.compose.ui.graphics.lerp as lerpColour
import androidx.compose.ui.util.lerp as lerpFloat

/**
 * The room header's own name travelling (foundations 12.4.3): moved from the card name's first
 * line to the header and scaled from the card's size to its own, in its colour at this frame, over
 * its veil in an image room. Where the card breaks the name into other lines, a card-style copy
 * travels the same path and cross-fades over `Motion.roomNameCrossfade`.
 */
@Composable
internal fun TravellingName(frame: StillFrame, name: String, backdrop: Backdrop, places: StillPlaces) {
    val header = places.headerName
    val lines = places.headerLines
    if (header == Rect.Zero || lines == null) return
    val density = LocalDensity.current
    val progress = frame.progress
    val cardStyle = TextStyles.headingS
    val cardScale = cardStyle.fontSize.value / TextStyles.headingL.fontSize.value
    val start = with(density) { Spacing.s6.toPx() }
    val cardInner = frame.card.width - with(density) { (Spacing.s6 + Spacing.s5).toPx() }
    val cardOrigin = Offset(x = frame.card.left + start, y = frame.card.top + places.textTop)
    val origin = lerpOffset(start = cardOrigin, stop = header.topLeft, fraction = progress)
    val scale = lerpFloat(start = cardScale, stop = 1f, fraction = progress)
    val measurer = rememberTextMeasurer()
    val cardLines =
        remember(name, cardInner, cardStyle, measurer) {
            val width = Constraints(maxWidth = cardInner.roundToInt())
            measurer.measure(text = name, style = cardStyle, maxLines = 2, constraints = width)
        }
    val differs =
        cardLines.lineCount != lines.lineCount ||
            (0 until lines.lineCount).any { cardLines.getLineEnd(it) != lines.getLineEnd(it) }
    val headerAlpha = if (differs) Motion.roomNameCrossfade.valueAt(progress) else 1f
    val colour = nameColour(isOnImage = backdrop is BackdropImage, progress = progress)
    if (backdrop is BackdropImage) {
        val zone = Rect(offset = origin, size = Size(width = header.width * scale, height = lines.size.height * scale))
        NameVeil(image = backdrop, frame = frame, zone = zone, text = colour, textTop = places.textTop)
    }
    val headerWidth = with(density) { header.width.toDp() }
    Box(Modifier.offset { origin.round() }.width(headerWidth).travelling(scale = scale, alpha = headerAlpha)) {
        AppText(text = name, style = TextStyles.headingL, colour = { colour }, maxLines = 3)
    }
    if (differs) {
        val copyWidth = with(density) { cardInner.toDp() }
        val copy = Modifier.travelling(scale = scale / cardScale, alpha = 1 - headerAlpha)
        Box(Modifier.offset { origin.round() }.width(copyWidth).then(copy)) {
            AppText(text = name, style = cardStyle, colour = { colour }, maxLines = 2)
        }
    }
}

private fun Modifier.travelling(scale: Float, alpha: Float): Modifier =
    graphicsLayer {
        transformOrigin = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0f)
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }

// The card's name colour to the header's: an Oklab lerp at the same polarity, else a hard switch at
// Motion.roomNameFlip (an image room in light theme: onImage on the card, onSurface in the header).
@Composable
private fun nameColour(isOnImage: Boolean, progress: Float): Color {
    val header = AppTheme.palette.onSurface
    val card = if (isOnImage) FixedColours.onImage else header
    val isSamePolarity = card.luminance() > LIGHT == header.luminance() > LIGHT
    return when {
        isSamePolarity -> lerpColour(start = card, stop = header, fraction = progress)
        progress < Motion.roomNameFlip -> card
        else -> header
    }
}

// The veil behind the name's text zone, solved against the picture under it at this frame (the
// sharp image under what still shows of the card's scrim) and feathered by Scrims.nameVeilFeather.
@Composable
private fun NameVeil(image: BackdropImage, frame: StillFrame, zone: Rect, text: Color, textTop: Float) {
    val density = LocalDensity.current
    val padded = zone.inflate(with(density) { Scrims.nameVeilPadding.toPx() })
    val scrim = Scrims.roomCardImage
    val ramp = with(density) { scrim.ramp.toPx() }
    val covered = scrimCover(frame = frame, zoneTop = padded.top, textTop = textTop, ramp = ramp)
    val settled = 1 - Motion.roomImageSettle.valueAt(frame.progress)
    val sharp = image.bounds.worstFor(sharpRect(image = image, frame = frame, zone = padded))
    val under = sharp.under(scrim.colour.copy(alpha = scrim.alpha * covered * settled))
    val veil = roomNameVeil(zone = under, text = text, backdropTop = AppTheme.palette.backdropTop)
    if (veil.alpha <= 0f) return
    val feather = with(density) { Scrims.nameVeilFeather.toPx() }
    // Steps that together reach the veil's alpha inside and fall off over the feather outside.
    val step = 1 - (1 - veil.alpha).pow(1f / FEATHER_STEPS)
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            repeat(FEATHER_STEPS) { index ->
                val grow = feather * (FEATHER_STEPS - 1 - index) / FEATHER_STEPS
                val rect = padded.inflate(grow)
                drawRoundRect(
                    color = veil.colour.copy(alpha = step),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = CornerRadius(grow),
                )
            }
        },
    )
}

// Text above this relative luminance is light.
private const val LIGHT = 0.5f
private const val FEATHER_STEPS = 4
