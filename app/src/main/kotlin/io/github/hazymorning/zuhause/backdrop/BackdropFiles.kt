package io.github.hazymorning.zuhause.backdrop

import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.util.AtomicFile
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.Blurs
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.LuminanceBounds
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.roundToInt

// The files of one backdrop image in the backdrop directory (palette decision 6.8): the crop, the
// soft layer and the luminance bounds. Each is written to a temporary file and renamed.

internal fun File.cropOf(key: String) = File(this, "$key.jpg")

internal fun File.softOf(key: String) = File(this, "$key-soft.png")

internal fun File.boundsOf(key: String) = File(this, "$key-bounds.bin")

internal fun File.filesOf(key: String) = listOf(cropOf(key), softOf(key), boundsOf(key))

/** The key of a file in the backdrop directory; null for the record file and anything else. */
internal fun keyOf(file: File): String? =
    listOf(".jpg", "-soft.png", "-bounds.bin").firstNotNullOfOrNull { suffix ->
        file.name.removeSuffix(suffix).takeIf { it != file.name }
    }

/**
 * Decodes [bytes], an image the server serves, centre-crops it to the aspect of [window] in px and
 * stores it in [file] at that size, its long side at most `Blurs.storedLongSide`. Throws an
 * [IOException] when the bytes are no image.
 */
internal fun storeCrop(bytes: ByteArray, file: File, window: IntSize) {
    val scale = minOf(a = 1f, b = Blurs.storedLongSide.toFloat() / maxOf(a = window.width, b = window.height))
    val crop = IntSize(width = (window.width * scale).roundToInt(), height = (window.height * scale).roundToInt())
    val bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
            val cover = maxOf(a = crop.width.toFloat() / info.size.width, b = crop.height.toFloat() / info.size.height)
            val scaled =
                IntSize(width = ceil(info.size.width * cover).toInt(), height = ceil(info.size.height * cover).toInt())
            val offset = Alignment.Center.align(size = crop, space = scaled, layoutDirection = LayoutDirection.Ltr)
            decoder.setTargetSize(scaled.width, scaled.height)
            decoder.crop = Rect(offset.x, offset.y, offset.x + crop.width, offset.y + crop.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }
    file.writeAtomically { bitmap.compressTo(it, Bitmap.CompressFormat.JPEG, Blurs.storedQuality) }
    bitmap.recycle()
}

/** Stores the soft layer and the luminance bounds of [image] beside its crop. */
internal fun File.storePrepared(key: String, image: BackdropImage) {
    // PNG is lossless; Bitmap.compress ignores the quality for it.
    softOf(key).writeAtomically { image.soft.asAndroidBitmap().compressTo(it, Bitmap.CompressFormat.PNG, 0) }
    boundsOf(key).writeAtomically { it.write(image.bounds.encode()) }
}

/**
 * The stored image of [record], ready to draw, the sharp image decoded at [window] in px as the
 * prepare step decodes it; null when a file is missing or unreadable.
 */
internal fun File.loadStored(record: BackdropRecord, window: IntSize): BackdropImage? =
    try {
        val bounds = LuminanceBounds.decode(boundsOf(record.key).readBytes())
        val soft = ImageDecoder.decodeBitmap(ImageDecoder.createSource(softOf(record.key)))
        val sharp =
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(cropOf(record.key))) { decoder, _, _ ->
                decoder.setTargetSize(window.width, window.height)
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
            }
        sharp.prepareToDraw()
        bounds?.let { decoded ->
            BackdropImage(
                seed = record.seed,
                soft = soft.asImageBitmap(),
                sharp = sharp.asImageBitmap(),
                fit = record.fits.mapValues { (_, fit) -> fit.toImageFit() },
                bounds = decoded,
            )
        }
    } catch (_: IOException) {
        null
    }

private fun Bitmap.compressTo(stream: OutputStream, format: Bitmap.CompressFormat, quality: Int) {
    if (!compress(format, quality, stream)) throw IOException("Cannot encode the bitmap as $format")
}

private fun File.writeAtomically(write: (OutputStream) -> Unit) {
    val file = AtomicFile(this)
    val stream = file.startWrite()
    try {
        write(stream)
        file.finishWrite(stream)
    } catch (failure: IOException) {
        file.failWrite(stream)
        throw failure
    }
}
