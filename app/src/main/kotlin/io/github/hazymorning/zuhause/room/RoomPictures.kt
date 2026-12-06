package io.github.hazymorning.zuhause.room

import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.util.LruCache
import android.util.AtomicFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.zuhause.design.theme.Pictures
import io.github.hazymorning.zuhause.haclient.Room
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * The area pictures of the rooms, kept in [directory], which it alone writes, so that a cold start shows the pictures
 * last seen: each fetched once through [image], scaled down and stored, and deleted once no room has it any more.
 */
class RoomPictures(
    private val directory: File,
    private val image: suspend (path: String) -> ByteArray?,
    private val scope: CoroutineScope,
    private val worker: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutableStored = MutableStateFlow(emptySet<String>())

    /** The keys of the stored pictures. */
    val stored: StateFlow<Set<String>> = mutableStored

    private val requests = Channel<List<Room>>(Channel.CONFLATED)

    // Pictures that downloaded but did not decode: fetching them again would bring the same bytes. Only the store loop
    // reads and writes it.
    private val undecodable = HashSet<String>()

    // Pictures this phone has just shared, kept before their room names them, so that no store for the rooms as they
    // were deletes them meanwhile.
    private val adopted = ConcurrentHashMap.newKeySet<String>()

    /** Lists the stored pictures, once, before the first frame; storing starts after it. */
    suspend fun restore() {
        mutableStored.value = withContext(worker) { storedFiles().mapNotNull(::keyOf).toSet() }
        scope.launch(worker) {
            for (rooms in requests) storeAll(rooms)
        }
    }

    /**
     * Stores the pictures of [rooms], the rooms of the home shown, that are not stored yet, and deletes the others. A
     * picture that cannot be fetched now is tried again at the next call; a newer call replaces one that has not
     * started.
     */
    fun store(rooms: List<Room>) {
        requests.trySend(rooms)
    }

    /**
     * Keeps [jpeg], a picture this phone has just shared, as [room]'s picture at [path] before the room names it, so
     * that the room shows it at once instead of fetching it back.
     */
    suspend fun adopt(room: RoomId, path: String, jpeg: ByteArray) {
        val key = pictureKey(room, path)
        adopted += key
        withContext(worker) {
            try {
                val atomic = AtomicFile(fileOf(key))
                val stream = atomic.startWrite()
                try {
                    stream.write(jpeg)
                    atomic.finishWrite(stream)
                } catch (failure: IOException) {
                    atomic.failWrite(stream)
                    throw failure
                }
                mutableStored.update { it + key }
            } catch (_: IOException) {
                adopted -= key
            }
        }
    }

    /**
     * The stored picture of [key], decoded off the main thread, whole for a room's head ([isLarge]) and smaller for
     * its card; null when it is gone.
     */
    suspend fun load(key: String, isLarge: Boolean): ImageBitmap? =
        withContext(worker) {
            try {
                val bitmap =
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(fileOf(key))) { decoder, _, _ ->
                        if (!isLarge) decoder.setTargetSampleSize(Pictures.cardSample)
                        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                    }
                bitmap.prepareToDraw()
                bitmap.asImageBitmap()
            } catch (_: IOException) {
                null
            }
        }

    private suspend fun storeAll(rooms: List<Room>) {
        val paths = rooms.mapNotNull { room -> room.image?.let { path -> pictureKey(room.id, path) to path } }.toMap()
        adopted.removeAll(paths.keys)
        val kept = paths.keys + adopted
        mutableStored.update { it intersect kept }
        storedFiles().filter { keyOf(it) !in kept }.forEach(File::delete)
        paths.filterKeys { it !in mutableStored.value && it !in undecodable }.forEach { (key, path) ->
            val bytes = image(path)
            if (bytes != null) storeOne(key, bytes)
        }
    }

    private fun storeOne(key: String, bytes: ByteArray) {
        try {
            storeScaled(bytes, fileOf(key))
            mutableStored.update { it + key }
        } catch (_: ImageDecoder.DecodeException) {
            undecodable += key
        } catch (_: IOException) {
            // A full disk: the room shows its tone, and the picture is tried again at the next call.
        }
    }

    private fun fileOf(key: String) = File(directory, "$key$SUFFIX")

    private fun storedFiles(): List<File> = directory.listFiles().orEmpty().toList()
}

/** The places that draw room pictures load them here; absent where no app runs, such as in a render. */
val LocalRoomPictures = staticCompositionLocalOf<RoomPictures?> { null }

/**
 * The room's picture once it is loaded: the one the user chose, else Home Assistant's; null while it loads and for a
 * room without one, which shows its tone. It is decoded for where it shows, whole for the room's head ([isLarge]) and
 * smaller for a card or tile, and what was decoded stays in memory: a picture shown before is there in the first
 * frame, and a room's head opens on its card's picture until its own is decoded.
 */
@Composable
fun rememberRoomPicture(room: RoomSummary, isLarge: Boolean = false): ImageBitmap? {
    val pictures = LocalRoomPictures.current ?: return null
    val own = LocalOwnPictures.current
    val stored by pictures.stored.collectAsStateWithLifecycle()
    val key = room.picture?.takeIf { it in stored }
    val chosen = room.ownPicture
    val picture by produceState(initialValue = keptPicture(chosen, key, isLarge), key1 = key, key2 = chosen, key3 = own) {
        value = keptPicture(chosen, key, isLarge)
        value = decoded(chosen, key, isLarge, pictures, own)
    }
    return picture
}

/**
 * Decodes the pictures of [rooms] for their cards into memory, all at once, so that the first frame of a cold start
 * shows them in place: Home's rooms, while the splash screen is up. Without it, each card would show its plain face
 * and dark words first and turn into its picture with white words a moment later, one after the other.
 */
suspend fun RoomPictures.preload(rooms: List<RoomSummary>, own: OwnPictures) {
    val keys = stored.value
    coroutineScope {
        rooms
            .map { room ->
                val key = room.picture?.takeIf { it in keys }
                async { decoded(room.ownPicture, key, isLarge = false, pictures = this@preload, own = own) }
            }.awaitAll()
    }
}

// The picture the user chose, else Home Assistant's, as kept, else decoded and kept.
private suspend fun decoded(
    chosen: String?,
    key: String?,
    isLarge: Boolean,
    pictures: RoomPictures,
    own: OwnPictures?,
): ImageBitmap? =
    chosen?.let { name -> kept(name, isLarge) { own?.load(name, isLarge) } }
        ?: key?.let { name -> kept(name, isLarge) { pictures.load(name, isLarge) } }

// The decoded pictures kept in memory, by their name and whether whole, up to Pictures.roomsKept bytes of them.
private val decoded =
    object : LruCache<String, ImageBitmap>(Pictures.roomsKept) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * BYTES_PER_PIXEL
    }

// The picture of [name] as kept, else as [load] decodes it, which is then kept.
private suspend fun kept(name: String, isLarge: Boolean, load: suspend () -> ImageBitmap?): ImageBitmap? =
    decoded[keptAs(name, isLarge)] ?: load()?.also { decoded.put(keptAs(name, isLarge), it) }

// What is in memory of the chosen picture, else of the home's: for a room's head its card's picture stands in.
private fun keptPicture(chosen: String?, key: String?, isLarge: Boolean): ImageBitmap? =
    listOfNotNull(chosen, key).firstNotNullOfOrNull { name ->
        decoded[keptAs(name, isLarge)] ?: decoded[keptAs(name, isLarge = false)].takeIf { isLarge }
    }

private fun keptAs(name: String, isLarge: Boolean): String = "$name/$isLarge"

private const val BYTES_PER_PIXEL = 4

/** The key of [room]'s picture: a new one when the server's picture changes. Null without a picture. */
fun pictureKey(room: Room): String? = room.image?.let { pictureKey(room.id, it) }

private fun pictureKey(room: RoomId, path: String): String =
    UUID.nameUUIDFromBytes("${room.value}\n$path".encodeToByteArray()).toString()

private const val SUFFIX = ".jpg"

// The key of a stored picture; null for a temporary file and anything else.
private fun keyOf(file: File): String? = file.name.removeSuffix(SUFFIX).takeIf { it != file.name }

// Decodes [bytes], scaled so that its long side is at most Pictures.storedLongSide, and stores it in [file] as JPEG.
private fun storeScaled(bytes: ByteArray, file: File) {
    val bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
            val longSide = maxOf(a = info.size.width, b = info.size.height)
            val scale = minOf(a = 1f, b = Pictures.storedLongSide.toFloat() / longSide)
            decoder.setTargetSize((info.size.width * scale).roundToInt(), (info.size.height * scale).roundToInt())
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }
    val atomic = AtomicFile(file)
    val stream = atomic.startWrite()
    try {
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, Pictures.storedQuality, stream)) {
            throw IOException("Cannot encode the picture")
        }
        atomic.finishWrite(stream)
    } catch (failure: IOException) {
        atomic.failWrite(stream)
        throw failure
    } finally {
        bitmap.recycle()
    }
}
