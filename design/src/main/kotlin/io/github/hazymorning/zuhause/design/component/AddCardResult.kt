package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

/**
 * One control in Add card: its card's [icon] and [name], the [subLine] the row shows ("Kitchen ·
 * Off", "Not shown automatically · Power"), the [room] it is listed under while the search is empty,
 * and whether it [isAdded] (it has a visible card in the target).
 */
@Immutable
public data class AddCardResult(
    public val key: Any,
    @param:DrawableRes public val icon: Int,
    public val name: String,
    public val subLine: String,
    public val room: String,
    public val isAdded: Boolean,
)
