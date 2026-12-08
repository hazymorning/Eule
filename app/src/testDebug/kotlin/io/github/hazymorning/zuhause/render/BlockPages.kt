package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.feature.Page
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.features
import io.github.hazymorning.zuhause.layout.CardKey

// The pages and sheets as a render reaches them: none opens or closes.
internal val noPages: Pages =
    object : Pages {
        override fun open(key: NavKey) = Unit

        override fun close(key: NavKey) = Unit

        override fun details(card: CardKey) = Unit

        override fun weather() = Unit

        override fun sheet(key: NavKey) = Unit
    }

// The page a block adds for [key], as the app's navigation shows it.
@Composable
internal fun BlockPage(key: NavKey, host: Host) {
    features.flatMap { it.pages }.first { it.type.isInstance(key) }.Show(key, host)
}

@Suppress("UNCHECKED_CAST") // The page was found by the type of the key.
@Composable
private fun <K : NavKey> Page<K>.Show(key: NavKey, host: Host) {
    content(key as K, host, noPages) {}
}
