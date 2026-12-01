package io.github.hazymorning.zuhause.design.palette

/** The one app-wide accent, in the order of the accent picker; Graphite is neutral (foundations 9.6.5). */
public enum class Accent(internal val hue: Float, internal val chromaFactor: Float) {
    Lamp(hue = 72f, chromaFactor = 1f),
    Moss(hue = 135f, chromaFactor = 1f),
    Lagoon(hue = 200f, chromaFactor = 1f),
    Delft(hue = 258f, chromaFactor = 1f),
    Heather(hue = 335f, chromaFactor = 1f),
    Graphite(hue = 72f, chromaFactor = 0f),
}
