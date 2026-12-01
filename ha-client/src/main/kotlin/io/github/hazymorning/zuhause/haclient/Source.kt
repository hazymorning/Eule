package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AreaJson
import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson
import io.github.hazymorning.zuhause.haclient.protocol.DeviceJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityJson
import io.github.hazymorning.zuhause.haclient.protocol.FloorJson
import io.github.hazymorning.zuhause.haclient.protocol.ForecastJson
import io.github.hazymorning.zuhause.haclient.protocol.StateJson

/** What the server reported, in its own terms. `HomeMapping.kt` turns it into a [Structure] and states. */
internal data class Source(
    val config: ConfigJson? = null,
    val floors: List<FloorJson> = emptyList(),
    val areas: List<AreaJson> = emptyList(),
    val devices: List<DeviceJson> = emptyList(),
    val entities: List<EntityJson> = emptyList(),
    val states: Map<String, StateJson> = emptyMap(),
    val forecasts: Map<String, List<ForecastJson>> = emptyMap(),
    val prior: List<String> = emptyList(),
) {
    val isRunning: Boolean get() = config?.state == RUNNING
}

internal const val RUNNING = "RUNNING"
