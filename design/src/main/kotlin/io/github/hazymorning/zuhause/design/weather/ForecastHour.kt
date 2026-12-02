package io.github.hazymorning.zuhause.design.weather

import androidx.compose.runtime.Immutable
import io.github.hazymorning.zuhause.design.icon.Glyph

/** An hour of the forecast: its [hour], its condition's [glyph], read out as [condition], and its [temperature]. */
@Immutable
public data class ForecastHour(val hour: String, val glyph: Glyph, val condition: String?, val temperature: String)
