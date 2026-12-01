package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.catalog.CatalogEntry
import io.github.hazymorning.zuhause.design.catalog.CatalogPage
import io.github.hazymorning.zuhause.design.catalog.catalog
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen

val specimens: List<Specimen> =
    listOf(
        Specimen(
            name = "home",
            states = mapOf("connected" to @Composable { home: Home? -> HomeScreen(homeName = home?.name) }),
        ),
    ) +
        catalogSpecimens()

// Each catalog entry is the specimen catalog.<entry>, with a state per entry state and backdrop.
private fun catalogSpecimens(): List<Specimen> = catalog.map(::catalogSpecimen)

private fun catalogSpecimen(entry: CatalogEntry): Specimen {
    val states =
        entry.states.keys.flatMap { state ->
            entry.backdrops.map { backdrop ->
                "$state-${backdrop.key}" to @Composable { _: Home? -> CatalogPage(entry, state, backdrop) }
            }
        }
    return Specimen(name = "catalog.${entry.name}", states = states.toMap(), needHome = false, tall = true)
}
