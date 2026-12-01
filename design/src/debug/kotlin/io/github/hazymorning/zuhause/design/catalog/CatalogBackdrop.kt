package io.github.hazymorning.zuhause.design.catalog

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.core.graphics.createBitmap
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.Seed
import io.github.hazymorning.zuhause.design.palette.Seeds
import io.github.hazymorning.zuhause.design.palette.prepareBackdropImage
import io.github.hazymorning.zuhause.design.palette.toBackdropImage
import java.io.File
import kotlin.math.roundToInt

/**
 * A backdrop every component is shown on (foundations 15): a generated backdrop of one hue slot, or
 * an image that runs through the real prepare step. The catalog's own images are drawn here in code;
 * photos come from outside the repository, from where the render harness is told they are.
 */
public class CatalogBackdrop private constructor(public val key: String, private val source: Source) {
    private sealed interface Source {
        class Generated(val seed: Seed) : Source

        class Drawn(val draw: DrawScope.() -> Unit) : Source

        class Photo(val file: File) : Source
    }

    /**
     * The backdrop of a window of [window] for [place], an image at [pixelsPerDp] pixels per dp,
     * with the prepare step's result, which the catalog prints.
     */
    internal fun prepare(window: DpSize, pixelsPerDp: Float, place: BackdropPlace): PreparedBackdrop {
        val width = (window.width.value * pixelsPerDp).roundToInt()
        val height = (window.height.value * pixelsPerDp).roundToInt()
        val pixelSize = IntSize(width = width, height = height)
        val bitmap =
            when (source) {
                is Source.Generated -> return PreparedBackdrop(Backdrop.Generated(source.seed), image = null)
                is Source.Drawn -> drawnBitmap(draw = source.draw, size = pixelSize, pixelsPerDp = pixelsPerDp)
                is Source.Photo -> photoBitmap(file = source.file, size = pixelSize)
            }
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val prepared =
            prepareBackdropImage(pixels = pixels, width = width, height = height, window = window, place = place)
        return PreparedBackdrop(prepared.toBackdropImage(bitmap), prepared)
    }

    public companion object {
        public val GeneratedSage: CatalogBackdrop = generated("generatedSage", hue = 105f)
        public val GeneratedSlate: CatalogBackdrop = generated("generatedSlate", hue = 225f)
        public val GeneratedRose: CatalogBackdrop = generated("generatedRose", hue = 345f)
        public val GeneratedClay: CatalogBackdrop = generated("generatedClay", hue = 45f)
        public val GeneratedHome: CatalogBackdrop = CatalogBackdrop("generatedHome", Source.Generated(Seed.Home))
        public val GeneratedHeather: CatalogBackdrop = generated("generatedHeather", hue = 285f)
        public val GeneratedNeutral: CatalogBackdrop =
            CatalogBackdrop("generatedNeutral", Source.Generated(Seed(hue = Seed.Home.hue, chroma = 0f)))
        public val ImageBright: CatalogBackdrop = CatalogBackdrop("imageBright", Source.Drawn { drawImageBright() })
        public val ImageDark: CatalogBackdrop = CatalogBackdrop("imageDark", Source.Drawn { drawImageDark() })
        public val ImageSaturated: CatalogBackdrop =
            CatalogBackdrop("imageSaturated", Source.Drawn { drawImageSaturated() })

        /** Every backdrop of foundations 15, in its order. */
        public val entries: List<CatalogBackdrop> =
            listOf(
                GeneratedSage,
                GeneratedSlate,
                GeneratedRose,
                GeneratedClay,
                GeneratedHome,
                GeneratedHeather,
                GeneratedNeutral,
                ImageBright,
                ImageDark,
                ImageSaturated,
            )

        /** A photo backdrop, keyed `photo<Name>`. */
        public fun photo(name: String, file: File): CatalogBackdrop =
            CatalogBackdrop("photo" + name.replaceFirstChar(Char::uppercase), Source.Photo(file))

        internal fun generated(key: String, hue: Float): CatalogBackdrop {
            val chroma = minOf(a = Seeds.generatedChroma, b = Seeds.chromaCap(hue))
            return CatalogBackdrop(key = key, source = Source.Generated(Seed(hue = hue, chroma = chroma)))
        }
    }
}

internal fun drawnBitmap(draw: DrawScope.() -> Unit, size: IntSize, pixelsPerDp: Float): Bitmap {
    val image = ImageBitmap(width = size.width, height = size.height)
    CanvasDrawScope().draw(
        density = Density(pixelsPerDp),
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(image),
        size = size.toSize(),
    ) {
        draw()
    }
    return image.asAndroidBitmap()
}

// Centre-cropped to the window's aspect and scaled to cover it, as the stored crop is.
internal fun photoBitmap(file: File, size: IntSize): Bitmap {
    val (width, height) = size
    val bytes = file.readBytes()
    val source = checkNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) { "Cannot decode $file" }
    val scale = maxOf(a = width.toFloat() / source.width, b = height.toFloat() / source.height)
    val cropWidth = (width / scale).roundToInt()
    val cropHeight = (height / scale).roundToInt()
    val left = (source.width - cropWidth) / 2
    val top = (source.height - cropHeight) / 2
    val target = createBitmap(width = width, height = height)
    android.graphics.Canvas(target).drawBitmap(
        source,
        Rect(left, top, left + cropWidth, top + cropHeight),
        Rect(0, 0, width, height),
        Paint(Paint.FILTER_BITMAP_FLAG),
    )
    source.recycle()
    return target
}

private val brightTop = Color(0xFFF4F1EA)
private val brightBottom = Color(0xFFC9B79C)
private val brightBand = Color(0xFFFFFFFF)
private const val BRIGHT_BAND_START = 0.30f
private const val BRIGHT_BAND_END = 0.45f
private val darkTop = Color(0xFF1B1A18)
private val darkBottom = Color(0xFF3A3530)
private val darkGrid = Color(0xFFFFFFFF)
private val darkGridPitch = 64.dp
private val darkGridLine = 1.dp
private val saturatedTopStart = Color(0xFFD9442B)
private val saturatedTopEnd = Color(0xFF2F7D4F)
private val saturatedBottomStart = Color(0xFF2B5DA8)
private val saturatedBottomEnd = Color(0xFFE8C547)

internal fun DrawScope.drawImageBright() {
    drawRect(Brush.verticalGradient(listOf(brightTop, brightBottom)))
    drawRect(
        brightBand,
        topLeft = Offset(x = 0f, y = size.height * BRIGHT_BAND_START),
        size = Size(width = size.width, height = size.height * (BRIGHT_BAND_END - BRIGHT_BAND_START)),
    )
}

internal fun DrawScope.drawImageDark() {
    drawRect(Brush.verticalGradient(listOf(darkTop, darkBottom)))
    val pitch = darkGridPitch.toPx()
    val line = darkGridLine.toPx()
    generateSequence(pitch) { it + pitch }.takeWhile { it < size.width }.forEach { x ->
        drawRect(darkGrid, topLeft = Offset(x = x, y = 0f), size = Size(width = line, height = size.height))
    }
    generateSequence(pitch) { it + pitch }.takeWhile { it < size.height }.forEach { y ->
        drawRect(darkGrid, topLeft = Offset(x = 0f, y = y), size = Size(width = size.width, height = line))
    }
}

internal fun DrawScope.drawImageSaturated() {
    val quadrant = Size(width = size.width / 2, height = size.height / 2)
    drawRect(saturatedTopStart, topLeft = Offset.Zero, size = quadrant)
    drawRect(saturatedTopEnd, topLeft = Offset(x = quadrant.width, y = 0f), size = quadrant)
    drawRect(saturatedBottomStart, topLeft = Offset(x = 0f, y = quadrant.height), size = quadrant)
    drawRect(saturatedBottomEnd, topLeft = Offset(x = quadrant.width, y = quadrant.height), size = quadrant)
}
