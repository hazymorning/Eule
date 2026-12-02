package io.github.hazymorning.zuhause.design.card

/** The control a device card shows under its name, as Home Assistant's tile card shows its features. */
public sealed interface CardControl {
    /** A dimmable light's brightness: a bar, empty while the light is off, that turns it on where it is set. */
    public data class Brightness(public val level: CardLevel) : CardControl

    /** A blind's position: a bar from closed to open. */
    public data class Position(public val level: CardLevel) : CardControl

    /** A thermostat's target [value] between − and +, each of which can be at the end of the range. */
    public data class Target(
        public val value: String,
        public val onLower: () -> Unit,
        public val onRaise: () -> Unit,
        public val canLower: Boolean,
        public val canRaise: Boolean,
    ) : CardControl

    /** A blind's Open, Stop and Close, for a blind that takes no position. */
    public data class Travel(
        public val onOpen: () -> Unit,
        public val onStop: () -> Unit,
        public val onClose: () -> Unit,
    ) : CardControl
}
