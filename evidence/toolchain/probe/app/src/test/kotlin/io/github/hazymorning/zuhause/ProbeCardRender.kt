package io.github.hazymorning.zuhause

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ProbeCardRender {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun render() {
        compose.setContent {
            ProbeTheme { ProbeCard(room = "Wohnzimmer", status = "Robolectric SDK ${Build.VERSION.SDK_INT}") }
        }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val out = File(System.getProperty("render.dir", "build/renders"), "probe-card.png")
        out.parentFile?.mkdirs()
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
