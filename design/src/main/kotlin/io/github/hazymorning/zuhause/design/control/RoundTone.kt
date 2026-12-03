package io.github.hazymorning.zuhause.design.control

/** How a round button sits on its surface. */
public enum class RoundTone {
    /** The accent: a device that is on, play. */
    On,

    /** A step above a passive tile: the switch of a device that is off. */
    Off,

    /** A step above an active surface: a thermostat's minus and plus, a speaker to add to a group. */
    Raised,

    /** The quiet fill, on the canvas, a card or a sheet alike: search, settings, back, close. */
    Quiet,

    /** The soft accent: a secondary state that is on, such as a pinned favourite. */
    Soft,

    /** Amber: an unlocked lock, an open door. */
    Warning,

    /** Dark glass on a room picture. */
    Photo,

    /** White on a room picture: the light switch of a room whose lights are on. */
    PhotoOn,

    /** Ink on the canvas: the one button that ends a mode, such as closing search. */
    Inverted,

    /** No disc: a second transport button beside play. */
    Clear,

    /** No disc, receding: what dismisses something quietly, such as hiding the player. */
    Faint,
}
