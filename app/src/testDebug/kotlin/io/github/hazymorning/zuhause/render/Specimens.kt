package io.github.hazymorning.zuhause.render

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asImageBitmap
import io.github.hazymorning.zuhause.design.specimen.kitSpecimens
import io.github.hazymorning.zuhause.haclient.Home
import java.io.File

val specimens: List<Specimen> =
    screenSpecimens +
        editSpecimens +
        settingsSpecimens +
        sheetSpecimens +
        mediaSpecimens +
        connectSpecimens +
        kitSpecimen()

// The new kit's pages (specimen kit.<page>), its room cards on the first area picture of render.photos if given.
private fun kitSpecimen(): Specimen {
    val photo =
        System.getProperty("render.photos")?.let { directory ->
            File(directory).listFiles { file -> file.name.endsWith(PHOTO_SUFFIX) }?.minOrNull()
        }
    val states =
        kitSpecimens.mapValues { (_, page) ->
            @Composable { _: Home? -> page(photo?.let { BitmapFactory.decodeFile(it.path).asImageBitmap() }) }
        }
    return Specimen(name = "kit", states = states, needHome = false, tall = true)
}

private const val PHOTO_SUFFIX = "-original.jpg"
