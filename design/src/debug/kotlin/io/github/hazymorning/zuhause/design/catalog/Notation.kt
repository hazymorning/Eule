package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.ui.unit.Dp
import java.util.Locale

/** A whole number without decimals, any other with [digits] decimals, negative with a minus sign. */
internal fun Float.notation(digits: Int = 1): String {
    val whole = toInt()
    val text = if (whole.toFloat() == this) whole.toString() else String.format(Locale.ROOT, "%.${digits}f", this)
    return text.replace(oldChar = '-', newChar = '−')
}

internal fun Dp.notation(): String = "${value.notation()} dp"
