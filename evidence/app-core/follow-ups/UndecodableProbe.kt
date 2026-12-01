package io.github.hazymorning.zuhause.scratch

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.backdrop.BackdropImages
import io.github.hazymorning.zuhause.haclient.Room
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UndecodableProbe {
    @Test
    fun probe() = runBlocking {
        val dir = Files.createTempDirectory("undecodable").toFile()
        val fetches = AtomicInteger()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val images = BackdropImages(
            directory = dir,
            image = { fetches.incrementAndGet(); "<html>not an image</html>".toByteArray() },
            windowPixels = IntSize(1080, 2400),
            density = Density(2.625f),
            scope = scope,
        )
        images.restore()
        val room = Room(RoomId("kitchen"), "Kitchen", null, emptyList(), null, null, "/api/image/serve/x/original")
        repeat(3) {
            images.prepare(listOf(room), LayoutChangeRecord())
            delay(1500)
        }
        println("PROBE fetches after 3 prepare calls: ${fetches.get()}; records ${images.state.value.records.size}; files ${dir.list()?.toList()}")
        scope.cancel()
    }
}
