package io.github.hazymorning.zuhause.design.navigation

import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph

/** The five places of the bottom navigation. */
public enum class Tab(internal val glyph: Glyph, @param:StringRes internal val label: Int) {
    Home(glyph = Glyph.Home, label = R.string.navigation_home),
    Music(glyph = Glyph.Music, label = R.string.navigation_music),
    Remote(glyph = Glyph.Remote, label = R.string.navigation_remote),
    Lights(glyph = Glyph.Lights, label = R.string.navigation_lights),
    Favourites(glyph = Glyph.Star, label = R.string.navigation_favourites),
}
