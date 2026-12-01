package io.github.hazymorning.zuhause.design.palette

/** A role the solver finds: its start, chroma and hue, and the lightness it stops at whether or not it holds. */
internal data class Solve(val start: Float, val chroma: Float, val hue: Float, val bound: Float)
