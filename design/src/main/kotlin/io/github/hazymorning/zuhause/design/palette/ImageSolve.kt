package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.Washes

/** The two levers of foundations 9.6.6 for one image, place and theme. */
internal class ImageSolve(
    private val seed: Seed,
    private val theme: Theme,
    place: BackdropPlace,
    private val soft: IntArray,
    private val softSize: IntSize,
) {
    private val plain = backdropRoles(seed = seed, theme = theme, imageRange = null)
    private val floor = washFloor(place = place, theme = theme)

    /** The fit, with [zone] the room-top text zone of a room, null for Home. */
    fun fit(zone: RoomTopZone?): ImageFit {
        val underFloor = softRange(soft = soft, size = softSize, wash = wash(alpha = 0f))
        val imageRange =
            if (zone == null) {
                underFloor
            } else {
                underFloor union zoneRange(zone = zone, washAlpha = 0f, rampEnd = floor.first)
            }
        val roles = backdropRoles(seed = seed, theme = theme, imageRange = imageRange)
        val inks = listOf(luminance(roles.onSurface), luminance(roles.onSurfaceMuted))
        val warning = luminance(warning(theme = theme, backdrop = roles))
        val outline = luminance(roles.outline)

        fun holds(range: ClosedFloatingPointRange<Float>) =
            inks.all { contrastAgainst(luminance = it, range = range) >= Contrast.text }

        // On the soft layer the warning text and the dashed outline must hold as well.
        fun softHolds(range: ClosedFloatingPointRange<Float>) =
            holds(range) &&
                contrastAgainst(luminance = warning, range = range) >= Contrast.text &&
                contrastAgainst(luminance = outline, range = range) >= Contrast.nonText

        var washAlpha = 0f
        if (!softHolds(underFloor)) {
            var failing = 0f
            washAlpha = 1f
            repeat(Contrast.washSteps) {
                val middle = (failing + washAlpha) / 2
                val raised = softRange(soft = soft, size = softSize, wash = wash(alpha = middle))
                if (softHolds(raised)) washAlpha = middle else failing = middle
            }
        }
        val rampEnd =
            if (zone == null) {
                1f
            } else {
                generateSequence(0) { it + 1 }
                    .map { step -> (floor.first + step * Washes.roomTopRampStep).coerceAtMost(1f) }
                    .first { end ->
                        end >= 1f || holds(zoneRange(zone = zone, washAlpha = washAlpha, rampEnd = end))
                    }
            }
        return ImageFit(washAlpha = washAlpha, roomTopRampEnd = rampEnd, imageRange = imageRange)
    }

    private fun zoneRange(zone: RoomTopZone, washAlpha: Float, rampEnd: Float) =
        zone.range(wash = wash(alpha = washAlpha), backdropTop = plain.backdropTop, rampEnd = rampEnd)

    private fun wash(alpha: Float) =
        Wash(top = plain.backdropTop, bottom = plain.backdropBottom, floor = floor, washAlpha = alpha)
}

private infix fun ClosedFloatingPointRange<Float>.union(other: ClosedFloatingPointRange<Float>) =
    minOf(a = start, b = other.start)..maxOf(a = endInclusive, b = other.endInclusive)
