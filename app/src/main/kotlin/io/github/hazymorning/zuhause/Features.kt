package io.github.hazymorning.zuhause

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.feature.Feature
import io.github.hazymorning.zuhause.feature.HomeView
import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.feature.Page
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.feature.bundles.Bundles
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.sheet.Sheets
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** The app's building blocks, in the order their parts show where several have one in a place. */
internal val features: List<Feature> = listOf(Bundles)

/** [home] as the blocks show it everywhere, as the user's [changes] say. */
internal fun List<Feature>.shown(home: Home, changes: List<LayoutChange>): Home =
    fold(home) { shown, feature -> feature.view(changes)?.show(shown) ?: shown }

/** How the blocks show the home for [changes]: the same as long as they show it the same way. */
internal fun List<Feature>.views(changes: List<LayoutChange>): List<HomeView?> = map { it.view(changes) }

/** The blocks' rows among those of Settings that set the app up, in their order. */
internal fun List<Feature>.setUpRows(host: Host, pages: Pages): List<@Composable () -> Unit> =
    mapNotNull { feature -> feature.setUp?.let { slot -> @Composable { slot(host, pages) } } }

/** The blocks' rows in [player]'s edit sheet, among those that hold everywhere, in the blocks' order. */
@Composable
internal fun List<Feature>.playerRows(host: Host, pages: Pages, player: ControlId): List<@Composable () -> Unit> =
    flatMap { feature -> feature.playerRows?.invoke(host, pages, player).orEmpty() }

/** Whether this is the key of one of the blocks' pages. */
internal fun NavKey.isFeaturePage(): Boolean =
    features.any { feature -> feature.pages.any { it.type.isInstance(this) } }

/** The keys of the blocks' pages, so that the back stack keeps them across the process's death. */
internal fun PolymorphicModuleBuilder<NavKey>.featureKeys() {
    features.forEach { feature -> feature.pages.forEach { subclass(it.type, it.serializer) } }
}

/**
 * The blocks' pages a step down, each sliding in over its tab like the app's own ([metadata]) and going back on a pull
 * down as they do.
 */
internal fun EntryProviderScope<NavKey>.featurePages(
    app: App,
    backStack: NavBackStack<NavKey>,
    metadata: Map<String, Any>,
) {
    features.forEach { feature -> feature.pages.forEach { entry(it, app, backStack, metadata) } }
}

/**
 * The pages as a block reaches them from a screen: a page opens on top only while the screen that asks is resumed, so
 * a double tap during a transition cannot open it twice ([rememberAdd]); one closes wherever it lies.
 */
@Composable
internal fun rememberPages(backStack: NavBackStack<NavKey>): Pages {
    val add = rememberAdd(backStack)
    return remember(backStack, add) { BlockPages(backStack, add) }
}

/**
 * The pages as a block reaches them from a sheet: the sheet closes as a page opens over the screen it covered, which
 * Back leads to again.
 */
@Composable
internal fun rememberSheetPages(backStack: NavBackStack<NavKey>, sheets: Sheets): Pages =
    remember(backStack, sheets) {
        BlockPages(backStack) { key ->
            sheets.close()
            backStack += key
        }
    }

private class BlockPages(private val backStack: NavBackStack<NavKey>, private val add: (NavKey) -> Unit) : Pages {
    override fun open(key: NavKey) = add(key)

    override fun close(key: NavKey) {
        backStack.remove(key)
    }
}

private fun <K : NavKey> EntryProviderScope<NavKey>.entry(
    page: Page<K>,
    app: App,
    backStack: NavBackStack<NavKey>,
    metadata: Map<String, Any>,
) {
    addEntryProvider(page.type, metadata = metadata) { key -> page.content(key, app, rememberPages(backStack)) }
}
