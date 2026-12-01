package io.github.hazymorning.zuhause.design.palette

/** What a role table is read with: the theme, and the chroma scale and hue of a seed or an accent. */
internal data class ToneContext(val theme: Theme, val scale: Float, val hue: Float)
