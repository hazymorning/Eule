package io.github.hazymorning.zuhause.design.card

/** The control a device card shows under its name, as Home Assistant's tile card shows its features. */
public sealed interface CardControl {
    /** A dimmable light's brightness: a bar, empty while the light is off, that turns it on where it is set. */
    public data class Brightness(public val level: CardLevel) : CardControl
}
