package io.github.hazymorning.zuhause.design.navigation

import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.icon.Glyph

/** The five places of the bottom navigation. */
public enum class Tab(
    internal val glyph: Glyph,
    @param:StringRes internal val label: Int,
    internal val testTag: String,
) {
    Home(glyph = Glyph.Home, label = R.string.navigation_home, testTag = TestTags.TAB_HOME),
    Music(glyph = Glyph.Music, label = R.string.navigation_music, testTag = TestTags.TAB_MUSIC),
    Remote(glyph = Glyph.Remote, label = R.string.navigation_remote, testTag = TestTags.TAB_REMOTE),
    Lights(glyph = Glyph.Lights, label = R.string.navigation_lights, testTag = TestTags.TAB_LIGHTS),
    Favourites(glyph = Glyph.Star, label = R.string.navigation_favourites, testTag = TestTags.TAB_FAVOURITES),
}
