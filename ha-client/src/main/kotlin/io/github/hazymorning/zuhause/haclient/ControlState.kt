package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A control's condition as the server reports it, or as a pending command expects it. */
@Serializable
public sealed interface ControlState {
    @Serializable
    @SerialName("unavailable")
    public data object Unavailable : ControlState

    @Serializable
    @SerialName("unknown")
    public data object Unknown : ControlState

    @Serializable
    @SerialName("switch")
    public data class Switch(public val isOn: Boolean) : ControlState

    /** [brightness] is 0 to 100; [colourTemperature] is in kelvin. Each is null while the light does not use it. */
    @Serializable
    @SerialName("light")
    public data class Light(
        public val isOn: Boolean,
        public val brightness: Int? = null,
        public val colour: Colour? = null,
        public val colourTemperature: Int? = null,
    ) : ControlState

    @Serializable
    @SerialName("climate")
    public data class Climate(
        public val isOn: Boolean,
        public val temperature: Double?,
        public val targetTemperature: Double?,
    ) : ControlState

    /** [position] is 0 (closed) to 100 (open). */
    @Serializable
    @SerialName("cover")
    public data class Cover(public val phase: CoverPhase, public val position: Int?) : ControlState

    @Serializable
    @SerialName("lock")
    public data class Lock(public val phase: LockPhase) : ControlState

    @Serializable
    @SerialName("media")
    public data class Media(public val phase: MediaPhase, public val title: String?) : ControlState

    @Serializable
    @SerialName("detector")
    public data class Detector(public val isDetected: Boolean) : ControlState

    /** Any other value, such as a sensor's; [number] is set when [text] is a number. Its unit is the control's. */
    @Serializable
    @SerialName("value")
    public data class Value(public val text: String, public val number: Double?) : ControlState
}
