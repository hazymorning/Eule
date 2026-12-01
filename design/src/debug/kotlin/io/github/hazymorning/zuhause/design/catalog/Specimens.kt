package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.LocalShowsPressed
import io.github.hazymorning.zuhause.design.component.LocalShowsTouchTargets

/** Specimens under their labels, one under the other, touch targets outlined. */
@Composable
internal fun Specimens(vararg specimens: Pair<String, @Composable () -> Unit>) {
    CompositionLocalProvider(LocalShowsTouchTargets provides true) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            specimens.forEach { (label, specimen) ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                    Note(label)
                    specimen()
                }
            }
        }
    }
}

/** A catalog entry of states, each a composable. */
internal fun entry(name: String, vararg states: Pair<String, @Composable () -> Unit>): CatalogEntry =
    CatalogEntry(name = name, states = states.toMap())

/** [content] held pressed. */
@Composable
internal fun PressedHost(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalShowsPressed provides true, content = content)
}

// State names and labels the catalog pages share.
internal const val STATES = "states"
internal const val IN_SHEET = "inSheet"
internal const val DISABLED = "disabled"
internal const val ERROR = "error"
internal const val UNAVAILABLE = "unavailable"
internal const val PRESSED_STATE = "pressed"
internal const val FORTY_TWO = "42 characters"
internal const val FLOOR_LAMP = "Floor Lamp"
internal const val FRONT_DOOR = "Front Door"
internal const val DOOR_LOCK = "Front Door Lock"
internal const val KITCHEN = "Kitchen"
internal const val ADDRESS = "homeassistant.local:8123"
internal const val PIN = "Pin to favourites"
