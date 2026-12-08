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
        public val mode: ClimateMode? = null,
        public val action: ClimateAction? = null,
    ) : ControlState

    /** [position] is 0 (closed) to 100 (open). */
    @Serializable
    @SerialName("cover")
    public data class Cover(public val phase: CoverPhase, public val position: Int?) : ControlState

    @Serializable
    @SerialName("lock")
    public data class Lock(public val phase: LockPhase) : ControlState

    /**
     * [picture] is the server's path of the cover or still, for [HomeAssistantClient.image]; [volume] is 0 to 1.
     * [group] holds the players that play together with this one, the leader first; it is empty while it plays alone.
     * Every member holds the same group, whichever of them its integration reports it on. [duration] and [position]
     * are in seconds: playback stood at [position] at [positionAt], in epoch milliseconds, and moves on from there
     * while it plays ([elapsedAt]). A player that is off reports little more than its group. [app] is the name of the
     * app a TV or a cast shows, where its integration knows one; the bare id of an app, as a package name, is no name.
     */
    @Serializable
    @SerialName("media")
    public data class Media(
        public val phase: MediaPhase,
        public val title: String?,
        public val artist: String? = null,
        public val picture: String? = null,
        public val volume: Double? = null,
        public val isMuted: Boolean? = null,
        public val source: String? = null,
        public val sources: List<String> = emptyList(),
        public val group: List<ControlId> = emptyList(),
        public val duration: Double? = null,
        public val position: Double? = null,
        public val positionAt: Long? = null,
        public val app: String? = null,
    ) : ControlState

    /** A robot vacuum: what it does ([phase]), and its suction ([fanSpeed]) as its integration names it, if any. */
    @Serializable
    @SerialName("vacuum")
    public data class Vacuum(public val phase: VacuumPhase, public val fanSpeed: String? = null) : ControlState

    /** A calendar and its event under way or next to come, if any. */
    @Serializable
    @SerialName("calendar")
    public data class Calendar(public val event: CalendarEvent?) : ControlState

    @Serializable
    @SerialName("detector")
    public data class Detector(public val isDetected: Boolean) : ControlState

    /** Any other value, such as a sensor's; [number] is set when [text] is a number. Its unit is the control's. */
    @Serializable
    @SerialName("value")
    public data class Value(public val text: String, public val number: Double?) : ControlState
}
