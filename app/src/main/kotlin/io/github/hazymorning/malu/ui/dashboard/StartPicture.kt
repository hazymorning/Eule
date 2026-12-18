package io.github.hazymorning.malu.ui.dashboard

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.annotation.RequiresApi
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.IOException
import java.util.concurrent.CompletableFuture

/**
 * The dashboard's start view, for a cold start to show at once. A picture holds only for the window, configuration, build
 * and page it was taken with, and each night mode keeps one.
 */
class StartPicture(private val folder: File, private val build: Lazy<Long>, private val scope: CoroutineScope) {
    private val lock = Mutex()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var page: String? = null
    // Counts the times the pictures were forgotten, so that one taken before cannot be saved after.
    @Volatile private var forgotten = 0
    @Volatile private var saved: Pair<String, String>? = null

    /** The picture that fits [activity] as it is now, read away from the main thread. */
    fun load(activity: Activity): CompletableFuture<Bitmap?>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val key = keyOf(activity)
        return CompletableFuture.supplyAsync({ read(key) }, Dispatchers.IO.asExecutor()).exceptionally { null }
    }

    /** Keeps the window of [activity] as the picture of [page], unless one of it at [version] is kept already. */
    fun take(activity: Activity, page: String, version: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || page != this.page) return
        val key = keyOf(activity)
        val name = key.name(page)
        if (saved == name to version) return
        val window = activity.window
        if (window.decorView.width != key.width || window.decorView.height != key.height) return
        val bitmap = createBitmap(key.width, key.height)
        val forgotten = forgotten
        try {
            PixelCopy.request(window, bitmap, { result ->
                if (result == PixelCopy.SUCCESS) save(bitmap, name, page, version, forgotten) else bitmap.recycle()
            }, main)
        } catch (e: IllegalArgumentException) {
            // The window has no surface to copy: it is not shown yet, or no longer.
            bitmap.recycle()
        }
    }

    fun keepOnly(page: String) {
        if (page == this.page) return
        this.page = page
        saved = null
        scope.launch(Dispatchers.IO) {
            lock.withLock { otherPages(names(), page).forEach { File(folder, it).delete() } }
        }
    }

    suspend fun forget() = lock.withLock {
        forgotten++
        saved = null
        names().forEach { File(folder, it).delete() }
    }

    private fun save(bitmap: Bitmap, name: String, page: String, version: String, forgotten: Int) {
        scope.launch(Dispatchers.IO) {
            try {
                lock.withLock {
                    if (forgotten != this@StartPicture.forgotten || page != this@StartPicture.page) return@withLock
                    val part = File(folder, name + PART)
                    val kept = try {
                        folder.mkdirs()
                        part.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) } &&
                            part.renameTo(File(folder, name))
                    } catch (e: IOException) {
                        false
                    }
                    if (kept) {
                        saved = name to version
                        superseded(names(), name).forEach { File(folder, it).delete() }
                    } else {
                        part.delete()
                    }
                }
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun read(key: PictureKey): Bitmap? {
        val name = matching(names(), key) ?: return null
        val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.HARDWARE }
        return BitmapFactory.decodeFile(File(folder, name).path, options)?.takeIf { it.width == key.width && it.height == key.height }
    }

    private fun names(): List<String> = folder.list()?.toList().orEmpty()

    @RequiresApi(Build.VERSION_CODES.R)
    private fun keyOf(activity: Activity): PictureKey {
        val bounds = activity.windowManager.currentWindowMetrics.bounds
        val configuration = activity.resources.configuration
        return PictureKey(
            night = configuration.isNightModeActive,
            width = bounds.width(),
            height = bounds.height(),
            density = configuration.densityDpi,
            fontScale = configuration.fontScale,
            language = configuration.locales[0].toLanguageTag(),
            build = build.value,
        )
    }

    private companion object {
        const val PART = ".part"
        // The picture shows for moments only, and under a fade.
        const val QUALITY = 80
    }
}

internal data class PictureKey(
    val night: Boolean,
    val width: Int,
    val height: Int,
    val density: Int,
    val fontScale: Float,
    val language: String,
    val build: Long,
) {
    val prefix: String get() = "${if (night) "night" else "day"}_${width}x${height}_${density}_${fontScale}_${language}_${build}_"

    fun name(page: String): String = prefix + page + PICTURE
}

internal fun matching(names: List<String>, key: PictureKey): String? = names.firstOrNull { it.startsWith(key.prefix) && it.endsWith(PICTURE) }

/** Pictures of other pages, and anything left half written. */
internal fun otherPages(names: List<String>, page: String): List<String> = names.filterNot { it.endsWith("_$page$PICTURE") }

/** The other pictures of the night mode of [kept], and anything left half written. */
internal fun superseded(names: List<String>, kept: String): List<String> =
    names.filter { it != kept && (!it.endsWith(PICTURE) || it.substringBefore('_') == kept.substringBefore('_')) }

private const val PICTURE = ".jpg"
