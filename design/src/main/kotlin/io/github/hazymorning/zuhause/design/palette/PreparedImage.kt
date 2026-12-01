package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.Blurs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Everything the prepare step computes from the pixels, before any bitmap exists. */
@Suppress("UseDataClass") // It holds an IntArray, which a data class would compare by identity.
public class PreparedImage(
    public val seed: Seed,
    public val soft: IntArray,
    public val softSize: IntSize,
    public val fit: Map<Theme, ImageFit>,
    public val bounds: LuminanceBounds,
)

/** The version of the prepare step: a stored image prepared by another version is prepared again. */
public const val PREPARE_ALGORITHM: Int = 1

/**
 * The prepare step (foundations 8.2), pure: [pixels] are the decoded sRGB pixels of the crop,
 * [width] × [height], covering [window].
 */
public fun prepareBackdropImage(
    pixels: IntArray,
    width: Int,
    height: Int,
    window: DpSize,
    place: BackdropPlace,
): PreparedImage {
    val size = IntSize(width = width, height = height)
    val pixelsPerDp = width / window.width.value
    val cells =
        IntSize(
            width = ceil(window.width / Blurs.softCell).toInt(),
            height = ceil(window.height / Blurs.softCell).toInt(),
        )
    val home = place == BackdropPlace.Home
    val spec =
        SoftLayerSpec(
            cells = cells,
            sigma = (if (home) Blurs.home else Blurs.room) / Blurs.softCell,
            passes = Blurs.boxPasses,
            saturation = if (home) Blurs.homeSaturation else Blurs.roomSaturation,
        )
    val soft = softLayer(pixels = pixels, size = size, spec = spec)
    val seed = seedOf(pixels = pixels, width = width, height = height)
    val zone =
        if (home) {
            null
        } else {
            RoomTopZone(sharp = pixels, size = size, soft = soft, softSize = cells, pixelsPerDp = pixelsPerDp)
        }
    val fit =
        Theme.entries.associateWith { theme ->
            ImageSolve(seed = seed, theme = theme, place = place, soft = soft, softSize = cells).fit(zone)
        }
    val cell = (Blurs.boundsCell.value * pixelsPerDp).roundToInt().coerceAtLeast(1)
    return PreparedImage(
        seed = seed,
        soft = soft,
        softSize = cells,
        fit = fit,
        bounds = LuminanceBounds.from(pixels = pixels, size = size, cell = cell),
    )
}
