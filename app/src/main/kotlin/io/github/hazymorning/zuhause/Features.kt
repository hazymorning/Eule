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

/** What the blocks show last in [player]'s edit sheet, in their order. */
@Composable
internal fun List<Feature>.PlayerEdit(host: Host, pages: Pages, player: ControlId) {
    forEach { feature -> feature.playerEdit?.invoke(host, pages, player) }
}

/** Whether this is the key of one of the blocks' pages. */
internal fun NavKey.isFeaturePage(): Boolean =
    features.any { feature -> feature.pages.any { it.type.isInstance(this) } }

/** The keys of the blocks' pages, so that the back stack keeps them across the process's death. */
internal fun PolymorphicModuleBuilder<NavKey>.featureKeys() {
    features.forEach { feature -> feature.pages.forEach { key(it) } }
}

/** The blocks' pages a step down, each sliding in over its tab like the app's own ([metadata]). */
internal fun EntryProviderScope<NavKey>.featurePages(
    host: Host,
    backStack: NavBackStack<NavKey>,
    metadata: Map<String, Any>,
) {
    features.forEach { feature -> feature.pages.forEach { entry(it, host, backStack, metadata) } }
}

/**
 * The pages as a block reaches them from a screen: one opens on top only while the screen that asks is resumed, so a
 * double tap during a transition cannot open it twice ([rememberAdd]); one closes wherever it lies.
 */
@Composable
internal fun rememberPages(backStack: NavBackStack<NavKey>): Pages {
    val add = rememberAdd(backStack)
    return remember(backStack, add) {
        object : Pages {
            override fun open(key: NavKey) = add(key)

            override fun close(key: NavKey) {
                backStack.remove(key)
            }
        }
    }
}

private fun <K : NavKey> PolymorphicModuleBuilder<NavKey>.key(page: Page<K>) {
    subclass(page.type, page.serializer)
}

private fun <K : NavKey> EntryProviderScope<NavKey>.entry(
    page: Page<K>,
    host: Host,
    backStack: NavBackStack<NavKey>,
    metadata: Map<String, Any>,
) {
    addEntryProvider(page.type, metadata = metadata) { key -> page.content(key, host, rememberPages(backStack)) }
}
