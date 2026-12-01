package io.github.hazymorning.zuhause.design.component

/**
 * What a detector detects (components 3.12). Water, smoke, gas and carbon monoxide warn: detected,
 * the whole card is a warning surface.
 */
public enum class DetectorKind {
    Door,
    GarageDoor,
    Window,
    Motion,
    Moisture,
    Smoke,
    Gas,
    CarbonMonoxide,
    Other,
    ;

    internal val warns: Boolean get() = this == Moisture || this == Smoke || this == Gas || this == CarbonMonoxide
}
