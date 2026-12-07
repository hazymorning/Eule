package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.feature.BlockSheet
import io.github.hazymorning.zuhause.feature.Feature
import io.github.hazymorning.zuhause.feature.Page
import io.github.hazymorning.zuhause.feature.Slot

/**
 * What is going on now in the home, at the end of Home's head: the weather now and ahead, and what asks for a look,
 * such as a window open before the rain, an alarm or an update, each for those the home's rules show it to and who keep
 * it on for themselves. A tap on it opens the list of all of it; Settings sets up what it tells, and for whom.
 */
public object Now : Feature {
    override val homeHead: Slot = { host, pages -> NowHead(host, pages) }

    override val sheets: List<BlockSheet<*>> =
        listOf(
            BlockSheet(NowListKey::class, NowListKey.serializer()) { _, host, pages, onClose ->
                NowList(host, pages, onClose)
            },
        )

    override val pages: List<Page<*>> =
        listOf(
            Page(NowSettingsKey::class, NowSettingsKey.serializer()) { _, host, pages ->
                NowSettingsEntry(host, pages)
            },
            Page(NowAudienceKey::class, NowAudienceKey.serializer()) { key, host, pages ->
                NowAudienceEntry(host, pages, key)
            },
        )

    override val setUp: Slot = { host, pages -> NowSetUpRow(host, pages) }
}
