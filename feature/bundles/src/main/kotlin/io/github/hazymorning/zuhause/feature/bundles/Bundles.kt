package io.github.hazymorning.zuhause.feature.bundles

import io.github.hazymorning.zuhause.feature.Feature
import io.github.hazymorning.zuhause.feature.HomeView
import io.github.hazymorning.zuhause.feature.Page
import io.github.hazymorning.zuhause.feature.PlayerRows
import io.github.hazymorning.zuhause.feature.Slot
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.PlayerBundle
import io.github.hazymorning.zuhause.haclient.bundled
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.bundles

/**
 * Bundles of speakers: players that are one speaker or TV, which several integrations know, or a TV with the amplifier
 * its sound plays through, each shown everywhere as one player. Their page lies a step down from Settings, and a
 * bundle's page a step down from there and from a player's edit sheet.
 */
public object Bundles : Feature {
    override fun view(changes: List<LayoutChange>): HomeView = Bundled(changes.bundles())

    override val pages: List<Page<*>> =
        listOf(
            Page(BundlesKey::class, BundlesKey.serializer()) { _, host, pages, onClose ->
                BundlesEntry(host, pages, onClose)
            },
            Page(BundleKey::class, BundleKey.serializer()) { key, host, pages, onClose ->
                BundleEntry(host, pages, key, onClose)
            },
        )

    override val setUp: Slot = { host, pages -> BundlesRow(host, pages) }

    override val playerRows: PlayerRows = { host, pages, player -> bundleRows(host, pages, player) }
}

// The user's bundles, each with its main player standing in for its members.
private data class Bundled(val bundles: List<PlayerBundle>) : HomeView {
    override fun show(home: Home): Home = home.bundled(bundles)
}
