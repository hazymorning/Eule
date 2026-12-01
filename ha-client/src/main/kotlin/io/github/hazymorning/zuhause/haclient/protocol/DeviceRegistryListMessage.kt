package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("config/device_registry/list")
internal data class DeviceRegistryListMessage(val id: Int) : ClientMessage
