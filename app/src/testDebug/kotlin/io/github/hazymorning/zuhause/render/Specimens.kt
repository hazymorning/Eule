package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.catalog.CatalogBackdrop
import io.github.hazymorning.zuhause.design.catalog.CatalogEntry
import io.github.hazymorning.zuhause.design.catalog.CatalogPage
import io.github.hazymorning.zuhause.design.catalog.catalog
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen
import java.io.File

val specimens: List<Specimen> =
    listOf(
        Specimen(
            name = "home",
            states = mapOf("connected" to @Composable { home: Home? -> HomeScreen(homeName = home?.name) }),
        ),
    ) +
        backdropSpecimens +
        connectSpecimens +
        catalogSpecimens()

// Each catalog entry is the specimen catalog.<entry>, with a state per entry state and backdrop.
private fun catalogSpecimens(): List<Specimen> {
    val photos = photoBackdrops()
    return catalog.map { catalogSpecimen(it, photos) }
}

// The area pictures of an instance, from the directory the render task is given (render.photos):
// they are not in the repository.
private fun photoBackdrops(): List<CatalogBackdrop> {
    val directory = System.getProperty("render.photos") ?: return emptyList()
    val files = File(directory).listFiles { file -> file.name.endsWith(PHOTO_SUFFIX) }.orEmpty()
    return files.sortedBy { it.name }.map { file ->
        val name = file.name.removePrefix(PHOTO_PREFIX).removeSuffix(PHOTO_SUFFIX)
        CatalogBackdrop.photo(name = name.camelCase(), file = file)
    }
}

private const val PHOTO_PREFIX = "area-"
private const val PHOTO_SUFFIX = "-original.jpg"

private fun String.camelCase(): String = split('_').joinToString("") { it.replaceFirstChar(Char::uppercase) }

private fun catalogSpecimen(entry: CatalogEntry, photos: List<CatalogBackdrop>): Specimen {
    val states =
        entry.states.keys.flatMap { state ->
            (entry.backdrops + if (entry.photos) photos else emptyList()).map { backdrop ->
                "$state-${backdrop.key}" to @Composable { _: Home? -> CatalogPage(entry, state, backdrop) }
            }
        }
    return Specimen(name = "catalog.${entry.name}", states = states.toMap(), needHome = false, tall = true)
}
