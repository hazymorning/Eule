package io.github.hazymorning.zuhause.design.card

/** The control a device card shows under its name, as Home Assistant's tile card shows its features. */
public sealed interface CardControl {
    /** A dimmable light's brightness, a slider [isShown] while the light is on. */
    public data class Brightness(public val level: CardLevel, public val isShown: Boolean) : CardControl

    /** A blind's position: a slider from closed to open. */
    public data class Position(public val level: CardLevel) : CardControl

    /** A playing speaker's volume, a slider [isShown] while it plays. */
    public data class Volume(public val level: CardLevel, public val isShown: Boolean) : CardControl

    /**
     * A thermostat's − and +, which stand at the top of its tile where another tile has its round button; either can be
     * at the end of the range. The tile's state line says the [target] they set, as it reads, first and in the primary
     * ink, before what the room measures.
     */
    public data class Target(
        public val onLower: () -> Unit,
        public val onRaise: () -> Unit,
        public val canLower: Boolean,
        public val canRaise: Boolean,
        public val target: String? = null,
    ) : CardControl

    /**
     * A blind's Open and Close, for a blind that takes no position, which stand at the top of its tile; the one of the
     * way it moves ([isOpening], [isClosing]) stops it instead.
     */
    public data class Travel(
        public val onOpen: () -> Unit,
        public val onStop: () -> Unit,
        public val onClose: () -> Unit,
        public val isOpening: Boolean = false,
        public val isClosing: Boolean = false,
    ) : CardControl
}
