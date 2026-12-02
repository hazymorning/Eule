package io.github.hazymorning.zuhause.design

import java.util.Locale
import kotlin.math.roundToInt

/** A share from 0 to 1, such as a volume, as a whole percent ("28%", German "28 %"). */
public fun Formats.share(value: Double, locale: Locale): String =
    percentage(value = (value * PERCENT).roundToInt(), locale = locale)

private const val PERCENT = 100
