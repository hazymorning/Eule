package io.github.hazymorning.zuhause.render

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import io.github.hazymorning.zuhause.design.AppTheme
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.time.Duration.Companion.seconds

/**
 * Renders screens of the app to PNG files with Robolectric's native graphics, each fed by a home
 * fetched live from an instance. It makes images to look at and asserts nothing; run it with
 * `./gradlew :app:render`, which passes the requested renders (see [Render.requested]).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RenderHarness(private val render: Render) {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun render() {
        val home = runBlocking { withTimeout(fetchTimeout) { render.instance.client().fetchHome() } }
        RuntimeEnvironment.setQualifiers(render.qualifiers)
        RuntimeEnvironment.setFontScale(render.fontScale)
        val image =
            Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
                val activity = controller.setup().get()
                activity.enableEdgeToEdge()
                activity.setContent { AppTheme { render.content(home) } }
                compose.onRoot().captureToImage().asAndroidBitmap()
            }
        val directory = File(checkNotNull(System.getProperty("render.dir")) { "Run ./gradlew :app:render" })
        directory.mkdirs()
        File(directory, "$render.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, LOSSLESS, it) }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun renders(): List<Array<Any>> = Render.requested().map { arrayOf(it) }
    }
}

private val fetchTimeout = 10.seconds

// PNG is lossless; Bitmap.compress ignores the quality for it.
private const val LOSSLESS = 100
