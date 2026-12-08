package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.media.Covers
import io.github.hazymorning.zuhause.room.RoomPictures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files

/**
 * The room pictures of a render: every room with an area picture gets one of the photos in `render.photos` (in turn),
 * stored and decoded at once on the render's thread so that the render shows them. Without `render.photos` the rooms
 * show their tones, as they do without pictures in the app.
 */
@Composable
internal fun renderRoomPictures(state: AppState): RoomPictures? {
    val photos =
        System.getProperty("render.photos")?.let { directory ->
            File(directory).listFiles { file -> file.extension.lowercase() in PHOTO_TYPES }?.sorted()
        }.orEmpty()
    val rooms = state.home?.rooms.orEmpty()
    return remember(rooms, photos) {
        if (photos.isEmpty()) return@remember null
        val byPath = rooms.mapNotNull { it.image }.distinct().withIndex().associate { (index, path) -> path to photos[index % photos.size] }
        val pictures =
            RoomPictures(
                directory = Files.createTempDirectory("pictures").toFile(),
                image = { path -> byPath[path]?.readBytes() },
                scope = CoroutineScope(Dispatchers.Unconfined),
                worker = Dispatchers.Unconfined,
            )
        runBlocking { pictures.restore() }
        pictures.store(rooms)
        pictures
    }
}

private val PHOTO_TYPES = setOf("jpg", "jpeg", "png")

/**
 * The covers of a render: every cover a player names gets one of the pictures in `render.covers`, the same one for the
 * same path, decoded and weighed at once on the render's thread, so that the players show them and take their colours
 * from them. Without `render.covers` the players show their note, as they do in the app until a cover has arrived.
 */
@Composable
internal fun renderCovers(): Covers =
    remember {
        val covers =
            System.getProperty("render.covers")?.let { directory ->
                File(directory).listFiles { file -> file.extension.lowercase() in PHOTO_TYPES }?.sorted()
            }.orEmpty()
        Covers(
            fetch = { path -> covers.takeIf { it.isNotEmpty() }?.let { it[path.hashCode().mod(it.size)].readBytes() } },
            worker = Dispatchers.Unconfined,
        )
    }
