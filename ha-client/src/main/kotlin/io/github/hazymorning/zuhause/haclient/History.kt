package io.github.hazymorning.zuhause.haclient

import java.time.Instant

/**
 * What [control] measured from [from] until now, oldest first: a sensor's number, a thermostat's current temperature,
 * and null where it had none, such as while it could not be reached. Null when the history cannot be had now.
 */
public suspend fun HomeAssistantClient.history(control: ControlId, from: Instant): List<Reading>? =
    loop.ask { id -> historyMessage(id, control, from) }?.toReadings(control)
