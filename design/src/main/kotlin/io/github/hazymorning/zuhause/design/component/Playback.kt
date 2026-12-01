package io.github.hazymorning.zuhause.design.component

/** What a media player is doing, as its card shows it (components 3.9). */
public enum class Playback {
    Playing,
    Paused,

    /** On, with nothing playing. */
    Idle,
    Off,
}
