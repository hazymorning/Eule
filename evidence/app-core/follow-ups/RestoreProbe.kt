package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RestoreProbe {
    @Test
    fun probe() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val record = Home().toRecord(savedAt = 1)
        val client = machineClient(scope, lastKnown = record)
        println("PROBE before restore: home present ${client.home.value != null}")
        client.restore(null, emptyList())
        println("PROBE after restore(null): home ${client.home.value}; lastKnown() ${client.lastKnown()}")
        val image = client.image("/api/image/serve/x/original")
        println("PROBE image while not connected: $image")
        scope.cancel()
    }
}
