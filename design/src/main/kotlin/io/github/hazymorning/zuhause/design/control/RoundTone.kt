package io.github.hazymorning.zuhause.design.control

/** How a round button reads: its disc and the colour of its symbol. */
public enum class RoundTone {
    /** The accent, the symbol on it: a device that is on, a scene or a device that runs, a room whose light is on. */
    On,

    /**
     * A control's disc where it lies ([io.github.hazymorning.zuhause.design.theme.Zuhause.controlFace]), its symbol
     * receding: the switch of what is off outside a card, such as on a sheet or in a room's head.
     */
    Off,

    /**
     * A control's disc where it lies, its symbol in the primary ink: an action ready to run outside a card, such as
     * play in the docked player, search or back.
     */
    Quiet,

    /**
     * The face of a tile that is on, raised off a card that is off as a small face of its own, its symbol in the
     * primary ink: the one control of such a card, such as a switch, play or a thermostat's minus and plus, which
     * stands there in quiet focus. A shadow as small as it is lifts it in the light theme
     * ([io.github.hazymorning.zuhause.design.theme.Lift.Control]), its lighter tone alone in the dark one.
     */
    Raised,

    /**
     * A control's disc on a face that is on, its symbol in the primary ink: a stepper on a sheet, a thermostat's minus
     * and plus on a tile that is on.
     */
    OnFace,

    /** A dark disc at the top of a room's picture or a room card's, where the picture shows bright, its symbol white. */
    PhotoDark,

    /** The primary ink on the page: the one button that ends a mode, such as closing search. */
    Inverted,

    /** No disc, the symbol in the primary ink: a second transport button beside play. */
    Clear,

    /** No disc, the symbol in the third ink: a second transport button while nothing plays. */
    Faint,
}
