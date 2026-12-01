package io.github.hazymorning.zuhause.design.palette

import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** A prepared backdrop image, ready to draw: its soft layer and the sharp image, one bitmap each. */
@Immutable
public class BackdropImage(
    override val seed: Seed,
    public val soft: ImageBitmap,
    public val sharp: ImageBitmap,
    public val fit: Map<Theme, ImageFit>,
    public val bounds: LuminanceBounds,
) : Backdrop

/**
 * Decodes [file], a crop at the window's aspect, and prepares it for [place] (foundations 8.2) on
 * [worker], one decode per call. The sharp image ends up as one hardware bitmap.
 */
public suspend fun loadBackdropImage(
    file: File,
    window: DpSize,
    density: Density,
    place: BackdropPlace,
    worker: CoroutineDispatcher = Dispatchers.Default,
): BackdropImage =
    withContext(worker) {
        val width = with(density) { window.width.roundToPx() }
        val height = with(density) { window.height.roundToPx() }
        val decoded =
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, _, _ ->
                decoder.setTargetSize(width, height)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
            }
        val pixels = IntArray(size = width * height)
        decoded.getPixels(pixels, 0, width, 0, 0, width, height)
        prepareBackdropImage(pixels = pixels, width = width, height = height, window = window, place = place)
            .toBackdropImage(sharp = decoded)
    }

/** The window of [pixels] at this density, in dp, as the prepare step takes it. */
public fun Density.windowOf(pixels: IntSize): DpSize = pixels.toSize().toDpSize()

/** The bitmaps of a prepared image. [sharp] holds the prepared pixels; it is released here. */
internal fun PreparedImage.toBackdropImage(sharp: Bitmap): BackdropImage {
    val softBitmap = Bitmap.createBitmap(soft, softSize.width, softSize.height, Bitmap.Config.ARGB_8888)
    // getPixels throws on a hardware bitmap, so the copy comes after every step that reads pixels.
    val hardware = sharp.copy(Bitmap.Config.HARDWARE, false)
    hardware.prepareToDraw()
    sharp.recycle()
    return BackdropImage(
        seed = seed,
        soft = softBitmap.asImageBitmap(),
        sharp = hardware.asImageBitmap(),
        fit = fit,
        bounds = bounds,
    )
}
