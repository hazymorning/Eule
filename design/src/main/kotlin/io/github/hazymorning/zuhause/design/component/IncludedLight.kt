package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

/**
 * A light that a light card includes (a light group's member), as the light sheet lists it: it has
 * no card of its own. [brightness] is a whole percent, null when it cannot dim; [isOn] is null while
 * Home Assistant has no value.
 */
@Immutable
public data class IncludedLight(
    public val name: String,
    @param:DrawableRes public val icon: Int,
    public val isOn: Boolean?,
    public val brightness: Int?,
    public val isUnavailable: Boolean,
)
