package io.github.hazymorning.zuhause.design.card

/** The face of a device card, from the device's real or optimistic state. */
public enum class CardLook {
    /** On, open, playing: the face that is on, the icon in the primary ink. */
    Active,

    /** Off or idle: the face that is off, the icon receding. */
    Inactive,

    /** A real problem, such as smoke or a camera without a picture: off, with its state line in the warning red. */
    Warning,

    /**
     * Not reachable: off, with its state line in the warning red, and the action goes; a tap explains the last state.
     */
    Offline,
}
