package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.feature.Feature
import io.github.hazymorning.zuhause.feature.Slot

/**
 * What is going on now in the home, at the end of Home's head: the weather now and ahead, and what asks for a look,
 * such as a window open before the rain, an alarm or an update, each for those the home's rules show it to and who keep
 * it on for themselves.
 */
public object Now : Feature {
    override val homeHead: Slot = { host, pages -> NowHead(host, pages) }
}
