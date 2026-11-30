package io.github.hazymorning.zuhause

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class EntityState(val entityId: String, val state: String)

class ProbeModel : ViewModel() {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient()

    val status: StateFlow<String> =
        flowOf("""{"entityId":"light.sofa","state":"on","extra":1}""")
            .map { json.decodeFromString<EntityState>(it) }
            .map { "${it.entityId} is ${it.state}" }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), "")

    fun request(url: String): Request = Request.Builder().url(url).build().also { client.newCall(it) }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
