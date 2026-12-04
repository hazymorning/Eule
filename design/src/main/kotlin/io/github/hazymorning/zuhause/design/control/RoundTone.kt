package io.github.hazymorning.zuhause.design.control

/** How a round button reads: its disc and the colour of its symbol. */
public enum class RoundTone {
    /** The accent, the symbol on it: a device that is on, a scene or a device that runs, a room whose light is on. */
    On,

    /**
     * A control's disc where it lies ([io.github.hazymorning.zuhause.design.theme.Zuhause.controlFace]), its symbol
     * receding: the switch of a device that is off, a lock.
     */
    Off,

    /**
     * A control's disc where it lies, its symbol in the primary ink: an action ready to run, such as play, search or
     * back, or a thermostat's minus and plus while it is off.
     */
    Quiet,

    /**
     * A control's disc on a face that is on, its symbol in the primary ink: a thermostat's minus and plus, a stepper.
     */
    Raised,

    /** White, faint, on a room card's picture, over the darkening at its foot, its symbol white. */
    Photo,

    /** A dark disc at the top of a room's picture, where the picture shows bright, its symbol white. */
    PhotoDark,

    /** The primary ink on the page: the one button that ends a mode, such as closing search. */
    Inverted,

    /** No disc, the symbol in the primary ink: a second transport button beside play. */
    Clear,

    /** No disc, the symbol in the third ink: a second transport button while nothing plays. */
    Faint,
}
