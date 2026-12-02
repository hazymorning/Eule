package io.github.hazymorning.zuhause.design.card

/** The face of a device card, from the device's real or optimistic state. */
public enum class CardLook {
    /** On, open, playing: the raised surface with accent icon and status. */
    Active,

    /** Off or idle: the flat muted surface. */
    Inactive,

    /** Needs attention without alarm: an open door, an unlocked lock. */
    Warning,

    /** Not reachable: the face recedes and the action goes; a tap explains the last state. */
    Offline,
}
