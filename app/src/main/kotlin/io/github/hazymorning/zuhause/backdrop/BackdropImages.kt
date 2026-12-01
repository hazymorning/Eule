package io.github.hazymorning.zuhause.backdrop

import android.graphics.ImageDecoder
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.Store
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.PREPARE_ALGORITHM
import io.github.hazymorning.zuhause.design.palette.loadBackdropImage
import io.github.hazymorning.zuhause.design.palette.windowOf
import io.github.hazymorning.zuhause.haclient.Room
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.io.IOException

/**
 * Prepares and stores the backdrop images in [directory] (palette decision 6.8), which it alone
 * writes: the area picture of every room without a backdrop change, fetched through [image]. One
 * image is prepared at a time on [worker], each only once for a window of [windowPixels] at
 * [density]. Until a room's image is stored and loaded, its generated backdrop shows.
 */
class BackdropImages(
    private val directory: File,
    private val image: suspend (path: String) -> ByteArray?,
    private val windowPixels: IntSize,
    private val density: Density,
    private val scope: CoroutineScope,
    // Its files are small: reading and writing them on the prepare step's thread costs little.
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    private val mutableState = MutableStateFlow(BackdropImagesState())
    val state: StateFlow<BackdropImagesState> = mutableState

    private val backdropStore =
        Store(
            file = File(directory, "backdrops.json"),
            serializer = ListSerializer(BackdropRecord.serializer()),
        )
    private val requests = Channel<Request>(Channel.CONFLATED)
    private val window = density.windowOf(windowPixels)
    private val windowRecord = WindowRecord(width = window.width.value, height = window.height.value)

    // Area pictures that downloaded but did not decode: fetching them again would bring the same bytes. Only the
    // prepare loop reads and writes it.
    private val undecodable = HashSet<String>()

    /**
     * Reads the stored records, once, before the first frame. Preparing starts after it, and its first
     * pass deletes every stored image that nothing refers to any more.
     */
    suspend fun restore() {
        val records = backdropStore.read().orEmpty()
        mutableState.update { it.copy(records = records.associateBy(BackdropRecord::key)) }
        scope.launch(worker) {
            var isStart = true
            for (request in requests) {
                prepareAll(request = request, isStart = isStart)
                isStart = false
            }
        }
    }

    /**
     * Prepares the area pictures of [rooms], the rooms of the home shown, that are not stored yet for
     * this window, and lets go of the area pictures no room has any more. A picture that cannot be
     * fetched now is tried again at the next call, one that does not decode not before the next process;
     * a newer call replaces one that has not started.
     */
    fun prepare(rooms: List<Room>, changes: LayoutChangeRecord) {
        requests.trySend(Request(rooms = rooms, changes = changes))
    }

    /** The stored image of [record], loaded off the main thread; null when its files are gone. */
    fun backdropImage(record: BackdropRecord): Flow<BackdropImage?> =
        flow { emit(directory.loadStored(record = record, window = windowPixels)) }.flowOn(worker)

    private suspend fun prepareAll(request: Request, isStart: Boolean) {
        val pictures = request.rooms.mapNotNull { room -> areaKey(room)?.let { it to room } }.toMap()
        val changes = request.changes.changes
        val chosen = (changes + request.changes.undo.flatten()).mapNotNull(::imageOf).toSet()
        forget(keep = pictures.keys + chosen, isStart = isStart)
        val backdropRooms = changes.filterIsInstance<LayoutChange.SetBackdrop>().map { it.room }.toSet()
        pictures.filterValues { it.id !in backdropRooms }.forEach { (key, room) -> prepareArea(key, room) }
    }

    private suspend fun prepareArea(key: String, room: Room) {
        val stored = mutableState.value.records[key]
        val isDue = stored == null || stored.window != windowRecord || stored.algorithm != PREPARE_ALGORITHM
        if (isDue && key !in undecodable) {
            try {
                val crop = cropFor(key = key, room = room, stored = stored)
                if (crop != null) store(key = key, room = room, crop = crop)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                keepGenerated(key)
            } catch (_: IllegalArgumentException) {
                keepGenerated(key)
            } catch (_: IllegalStateException) {
                keepGenerated(key)
            }
        }
    }

    // The picture cannot be decoded or stored as the server gives it (an image this phone does not decode, a full
    // disk): the room keeps its generated backdrop.
    private suspend fun keepGenerated(key: String) {
        forget(keep = mutableState.value.records.keys - key, isStart = false)
        withContext(worker) { directory.filesOf(key).forEach(File::delete) }
    }

    // The stored crop of the room's picture, fetched and cropped when there is none for this window;
    // null when the picture cannot be fetched now.
    private suspend fun cropFor(key: String, room: Room, stored: BackdropRecord?): File? {
        val crop = directory.cropOf(key)
        val isStored =
            withContext(worker) {
                // A crop for another window has another aspect: the server's picture is cropped again.
                if (stored != null && stored.window != windowRecord) crop.delete()
                crop.exists()
            }
        if (!isStored) {
            val bytes = room.image?.let { image(it) } ?: return null
            try {
                withContext(worker) { storeCrop(bytes = bytes, file = crop, window = windowPixels) }
            } catch (undecoded: ImageDecoder.DecodeException) {
                undecodable += key
                throw undecoded
            }
        }
        return crop
    }

    private suspend fun store(key: String, room: Room, crop: File) {
        val prepared =
            loadBackdropImage(
                file = crop,
                window = window,
                density = density,
                place = BackdropPlace.Room,
                worker = worker,
            )
        withContext(worker) { directory.storePrepared(key = key, image = prepared) }
        val record =
            BackdropRecord(
                key = key,
                place = BackdropPlace.Room,
                hue = prepared.seed.hue,
                chroma = prepared.seed.chroma,
                fits = prepared.fit.mapValues { (_, fit) -> fit.toRecord() },
                window = windowRecord,
                algorithm = PREPARE_ALGORITHM,
                room = room.id,
                picture = room.image,
            )
        write(mutableState.updateAndGet { it.copy(records = it.records + (key to record)) })
    }

    // Removes the records not in keep, then their files: at the start every one, later only area
    // pictures, because a chosen image may be stored before the change that names it exists.
    private suspend fun forget(keep: Set<String>, isStart: Boolean) {
        val gone =
            mutableState.value.records.values
                .filter { it.key !in keep && (isStart || it.picture != null) }
                .map(BackdropRecord::key)
                .toSet()
        if (gone.isNotEmpty()) write(mutableState.updateAndGet { it.copy(records = it.records - gone) })
        val records = mutableState.value.records

        fun isUnreferenced(key: String) = if (isStart) key !in records else key in gone
        withContext(worker) {
            directory
                .listFiles()
                .orEmpty()
                .filter { file -> keyOf(file)?.let(::isUnreferenced) == true }
                .forEach(File::delete)
        }
    }

    private suspend fun write(state: BackdropImagesState) {
        backdropStore.write(state.records.values.toList())
    }

    private data class Request(val rooms: List<Room>, val changes: LayoutChangeRecord)
}

private fun imageOf(change: LayoutChange): String? =
    (change as? LayoutChange.SetBackdrop)?.image ?: (change as? LayoutChange.SetImage)?.image
