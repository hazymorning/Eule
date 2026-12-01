package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.backdrop.BackdropImages
import io.github.hazymorning.zuhause.backdrop.BackdropRecord
import io.github.hazymorning.zuhause.backdrop.backdropKey
import io.github.hazymorning.zuhause.backdrop.backdropOf
import io.github.hazymorning.zuhause.backdrop.generatedRoomSeeds
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.GeneratedBackdrop
import io.github.hazymorning.zuhause.design.component.RoomBackdrop
import io.github.hazymorning.zuhause.design.component.RoomCard
import io.github.hazymorning.zuhause.design.component.RoomTile
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.loadBackdropImage
import io.github.hazymorning.zuhause.design.palette.windowOf
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.Room
import io.github.hazymorning.zuhause.haclient.signedInClient
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// The backdrop pipeline on the tidy instance's area pictures. `backdrops.pipeline` prepares them from
// nothing through the live server, measures, and runs a second instance on the same files;
// `backdrops.room` draws one room from the stored files alone, with every fetch refused.
private val tidyRooms = listOf("living_room", "kitchen", "bedroom", "garden", "dining_room")

val backdropSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "backdrops.pipeline",
            states = mapOf("tidy" to { home: Home? -> Pipeline(checkNotNull(home)) }),
        ),
        Specimen(
            name = "backdrops.room",
            states =
            tidyRooms.associateWith { id ->
                @Composable { home: Home? -> StoredRoom(home = checkNotNull(home), id = id, isLoaded = true) }
            } +
                (
                    "coldStart" to
                        @Composable { home: Home? ->
                            StoredRoom(home = checkNotNull(home), id = "living_room", isLoaded = false)
                        }
                    ),
        ),
    )

@Composable
private fun Pipeline(home: Home) {
    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val name = "${window.width}x${window.height}-${if (isSystemInDarkTheme()) "dark" else "light"}"
    val images = remember { runBlocking { measure(home = home, window = window, density = density, name = name) } }
    val seeds = generatedRoomSeeds(home.rooms, LayoutChangeRecord())
    Box {
        GeneratedBackdrop()
        Column(Modifier.fillMaxWidth().padding(Spacing.s4)) {
            (home.rooms.filter { it.image != null } + home.rooms.first { it.image == null }).forEach { room ->
                val record = recordOf(room, home, images)
                val image = record?.let { remember(it) { runBlocking { images.backdropImage(it).first() } } }
                val backdrop = backdropOf(record = record, image = image, generated = seeds.getValue(room.id))
                AppTheme(backdrop = backdrop) {
                    RoomTile(
                        name = room.name,
                        backdrop = backdrop,
                        temperature = null,
                        light = null,
                        onOpen = {},
                        onToggleLight = {},
                        onEdit = null,
                        modifier = Modifier.padding(bottom = Spacing.s2),
                    )
                }
            }
        }
    }
}

@Composable
private fun StoredRoom(home: Home, id: String, isLoaded: Boolean) {
    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val images =
        remember {
            runBlocking {
                BackdropImages(
                    directory = directoryFor(window),
                    image = { error("Fetched $it") },
                    windowPixels = window,
                    density = density,
                    scope = toolScope(),
                ).apply { restore() }
            }
        }
    val room = home.rooms.first { it.id.value == id }
    val record = recordOf(room, home, images)
    val image = record?.takeIf { isLoaded }?.let { remember { runBlocking { images.backdropImage(it).first() } } }
    val generated = generatedRoomSeeds(home.rooms, LayoutChangeRecord()).getValue(room.id)
    val backdrop = backdropOf(record = record, image = image, generated = generated)
    AppTheme(backdrop = backdrop) {
        Box(Modifier.fillMaxSize()) {
            if (backdrop is BackdropImage) RoomBackdrop(backdrop, isTopBarFilled = { false }) else GeneratedBackdrop()
            RoomCard(
                name = room.name,
                backdrop = backdrop,
                temperature = null,
                light = null,
                onOpen = {},
                onToggleLight = {},
                onEdit = null,
                modifier = Modifier.align(Alignment.BottomCenter).padding(Spacing.s4),
            )
        }
    }
}

private fun recordOf(room: Room, home: Home, images: BackdropImages): BackdropRecord? =
    backdropKey(room.id, home.rooms, emptyList())?.let { images.state.value.records[it] }

private fun directoryFor(window: IntSize) = File("/tmp/zuhause/backdrops/files/${window.width}x${window.height}")

@Suppress("InjectDispatcher") // A tool's own scope.
private fun toolScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private fun since(start: Long) = "%.1f ms".format(Locale.ROOT, (System.nanoTime() - start) / NANOS_PER_MILLI)

private const val NANOS_PER_MILLI = 1e6

// File modification times have a resolution of one second on some file systems.
private val mtimeResolution = 1100.milliseconds

private val secondRunWait = 3.seconds

// Prepares the area pictures from an empty directory through the live server, then runs a second
// instance on the same files, and writes what it measured beside the renders.
private suspend fun measure(home: Home, window: IntSize, density: Density, name: String): BackdropImages {
    val directory = directoryFor(window)
    directory.deleteRecursively()
    val report = StringBuilder()
    report.append("window $window px, ${density.windowOf(window)} at ${density.density} px/dp; JVM, Robolectric\n")
    val scope = toolScope()
    val client =
        signedInClient(
            address = "http://127.0.0.1:8123",
            username = "owner",
            password = "owner-test-password",
            scope = scope,
        )
    client.connection.first { it == Connection.Connected }
    val fetches = AtomicInteger()
    val first =
        BackdropImages(
            directory = directory,
            image = { path ->
                fetches.incrementAndGet()
                val start = System.nanoTime()
                client.image(path).also { report.append("fetch $path: ${since(start)}, ${it?.size ?: 0} bytes\n") }
            },
            windowPixels = window,
            density = density,
            scope = scope,
        )
    first.restore()
    firstRun(images = first, home = home, scope = scope, report = report)
    report.append("$fetches fetches\n")
    prepareAlone(images = first, directory = directory, window = window, density = density, report = report)
    val stamps = directory.listFiles().orEmpty().associate { it.name to it.lastModified() }
    delay(mtimeResolution)
    val refetches = AtomicInteger()
    val second =
        BackdropImages(
            directory = directory,
            image = { path -> client.image(path).also { refetches.incrementAndGet() } },
            windowPixels = window,
            density = density,
            scope = scope,
        )
    val restoreStart = System.nanoTime()
    second.restore()
    report.append("second run: restore (read backdrops.json) ${since(restoreStart)}\n")
    second.prepare(home.rooms, LayoutChangeRecord())
    delay(secondRunWait)
    val unchanged = directory.listFiles().orEmpty().associate { it.name to it.lastModified() } == stamps
    val equal = second.state.value.records == first.state.value.records
    report.append(
        "second run after $secondRunWait: $refetches fetches, files unchanged $unchanged, records equal $equal\n",
    )
    client.signOut()
    client.revocations.first { it.isEmpty() }
    scope.cancel()
    val out = File(checkNotNull(System.getProperty("render.dir")), "pipeline-$name.txt")
    out.parentFile?.mkdirs()
    out.writeText(report.toString())
    return second
}

// Prepares every area picture and notes when each record arrives.
private suspend fun firstRun(images: BackdropImages, home: Home, scope: CoroutineScope, report: StringBuilder) {
    val pictured = home.rooms.count { it.image != null }
    val arrivals = mutableListOf<String>()
    val start = System.nanoTime()
    val watch =
        scope.launch {
            var last = start
            images.state.collect { state ->
                val new = state.records.values.filter { record -> arrivals.none { it.startsWith(record.key) } }
                for (record in new) {
                    val room = record.room?.value.orEmpty()
                    arrivals += "${record.key} $room: ${since(last)} (fetch, crop, prepare, store)"
                    last = System.nanoTime()
                }
            }
        }
    images.prepare(home.rooms, LayoutChangeRecord())
    withTimeout(2.seconds * pictured) { images.state.first { it.records.size == pictured } }
    report.append("first run: $pictured pictures in ${since(start)}\n")
    withTimeout(1.seconds) { while (arrivals.size < pictured) delay(1.milliseconds) }
    watch.cancel()
    arrivals.forEach { report.append("  $it\n") }
}

// The prepare step alone on each stored crop, three times, and the load of its stored files.
private suspend fun prepareAlone(
    images: BackdropImages,
    directory: File,
    window: IntSize,
    density: Density,
    report: StringBuilder,
) {
    report.append("prepare step alone (decode the stored crop, prepareBackdropImage, hardware copy), 3 runs each:\n")
    for (record in images.state.value.records.values) {
        val runs =
            List(3) {
                val start = System.nanoTime()
                loadBackdropImage(
                    file = File(directory, "${record.key}.jpg"),
                    window = density.windowOf(window),
                    density = density,
                    place = BackdropPlace.Room,
                )
                since(start)
            }
        val start = System.nanoTime()
        val loaded = images.backdropImage(record).first() != null
        val room = record.room?.value.orEmpty()
        report.append("  $room: ${runs.joinToString()}; from files ${since(start)} ($loaded)\n")
    }
    for (file in directory.listFiles().orEmpty().sortedBy(File::getName)) {
        report.append("  file ${file.name} ${file.length()} bytes\n")
    }
}
