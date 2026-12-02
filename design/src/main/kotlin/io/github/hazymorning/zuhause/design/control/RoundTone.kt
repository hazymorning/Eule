package io.github.hazymorning.zuhause.design.control

/** How a round button sits on its surface. */
public enum class RoundTone {
    /** Tone in tone: a device that is off, a scene to start. */
    Off,

    /** The accent: a device that is on, play. */
    On,

    /** Terracotta: an unlocked lock, an open door. */
    Warning,

    /** Muted surface with a rim: back, settings, a sheet's close button. */
    Muted,

    /** The soft accent: a secondary action that is on. */
    Soft,

    /** Dark glass on a room picture. */
    Photo,

    /** A surface disc on a muted block: a stepper's minus and plus. */
    Surface,

    /** No disc: a second transport button beside play. */
    Clear,
}
