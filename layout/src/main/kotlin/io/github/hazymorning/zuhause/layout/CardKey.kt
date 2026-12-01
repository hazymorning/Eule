package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.DeviceId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A card's stable identity: its device, or its control for a card without one. */
@Serializable
public sealed interface CardKey {
    @Serializable
    @SerialName("device")
    public data class OfDevice(public val device: DeviceId) : CardKey

    @Serializable
    @SerialName("control")
    public data class OfControl(public val control: ControlId) : CardKey
}
