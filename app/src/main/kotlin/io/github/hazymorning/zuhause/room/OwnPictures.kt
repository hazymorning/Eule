package io.github.hazymorning.zuhause.room

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import io.github.hazymorning.zuhause.design.theme.Pictures
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.roundToInt

/**
 * The room pictures the user chose that stay on this phone, each the part of a photo from the phone that a room card
 * shows, scaled down and kept in [directory] under a name of its own, which a layout change names. Storing one deletes
 * those that no change and no undo step names any more. A picture shared with everyone goes to Home Assistant instead.
 */
class OwnPictures(private val directory: File, private val worker: CoroutineDispatcher = Dispatchers.IO) {
    /** The picture at [uri], picked on the phone, decoded no larger than a part of it needs; null when it cannot be. */
    suspend fun open(resolver: ContentResolver, uri: Uri): Bitmap? =
        withContext(worker) {
            try {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                    val longSide = maxOf(a = info.size.width, b = info.size.height)
                    val scale = minOf(a = 1f, b = Pictures.pickedLongSide.toFloat() / longSide)
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt(),
                        (info.size.height * scale).roundToInt(),
                    )
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                }
            } catch (_: IOException) {
                null
            }
        }

    /** The part [crop] of [picture], scaled down to the stored size, as JPEG; null when it cannot be encoded. */
    suspend fun jpeg(picture: Bitmap, crop: Rect): ByteArray? =
        withContext(worker) {
            val bytes = ByteArrayOutputStream()
            val isEncoded = scaledPart(picture, crop).compress(Bitmap.CompressFormat.JPEG, Pictures.storedQuality, bytes)
            bytes.toByteArray().takeIf { isEncoded }
        }

    /**
     * Stores [jpeg] under a name of its own and deletes every picture but it and those in [kept]; its name, or null
     * when it could not be written.
     */
    suspend fun store(jpeg: ByteArray, kept: Set<String>): String? =
        withContext(worker) {
            val name = "${UUID.randomUUID()}$SUFFIX"
            val written = write(jpeg, File(directory, name))
            directory
                .listFiles()
                .orEmpty()
                .filter { it.name != name && it.name !in kept }
                .forEach(File::delete)
            name.takeIf { written }
        }

    /** The picture named [name] as stored, to share it; null when it is gone. */
    suspend fun read(name: String): ByteArray? =
        withContext(worker) {
            try {
                File(directory, name).readBytes()
            } catch (_: IOException) {
                null
            }
        }

    /**
     * The picture named [name], decoded off the main thread, whole for a room's head ([isLarge]) and smaller for its
     * card; null when it is gone.
     */
    suspend fun load(name: String, isLarge: Boolean): ImageBitmap? =
        withContext(worker) {
            try {
                val bitmap =
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(directory, name))) { decoder, _, _ ->
                        if (!isLarge) decoder.setTargetSampleSize(Pictures.cardSample)
                        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                    }
                bitmap.prepareToDraw()
                bitmap.asImageBitmap()
            } catch (_: IOException) {
                null
            }
        }

    private fun write(jpeg: ByteArray, file: File): Boolean {
        directory.mkdirs()
        val atomic = AtomicFile(file)
        return try {
            val stream = atomic.startWrite()
            try {
                stream.write(jpeg)
                atomic.finishWrite(stream)
                true
            } catch (failure: IOException) {
                atomic.failWrite(stream)
                throw failure
            }
        } catch (_: IOException) {
            false
        }
    }
}

/** Where the room cards, the hero and the crop find the own pictures; absent where no app runs, such as in a render. */
val LocalOwnPictures = staticCompositionLocalOf<OwnPictures?> { null }

// The part [crop] of [picture], its long side at most the stored one.
private fun scaledPart(picture: Bitmap, crop: Rect): Bitmap {
    val part = Bitmap.createBitmap(picture, crop.left, crop.top, crop.width(), crop.height())
    val scale = minOf(a = 1f, b = Pictures.storedLongSide.toFloat() / maxOf(a = part.width, b = part.height))
    if (scale >= 1f) return part
    return part.scale(width = (part.width * scale).roundToInt(), height = (part.height * scale).roundToInt())
}

private const val SUFFIX = ".jpg"
