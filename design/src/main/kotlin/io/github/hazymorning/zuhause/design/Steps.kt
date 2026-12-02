package io.github.hazymorning.zuhause.design

/** Value steps (components 0.3.2). */
public object Steps {
    /** Haptic detents during a value drag; the TalkBack actions Brighter and Dimmer. */
    public val brightness: Float = 0.10f

    /** A thermostat's step in degrees when Home Assistant names none (components 7.5). */
    public val temperature: Double = 0.5
}
