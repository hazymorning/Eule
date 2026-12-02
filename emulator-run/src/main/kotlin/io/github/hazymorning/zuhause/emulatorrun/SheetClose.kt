package io.github.hazymorning.zuhause.emulatorrun

/** The ways a sheet closes, as the failures name them. */
internal enum class SheetClose(val done: String) {
    Button("with its close button"),
    Back("with Back"),
    Scrim("by a tap above it"),
    Pull("by a pull down"),
}
