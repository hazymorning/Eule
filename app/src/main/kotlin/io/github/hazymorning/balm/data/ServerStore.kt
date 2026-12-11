package io.github.hazymorning.balm.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File

/** The Home Assistant this app talks to. */
@Serializable
data class Server(
    /** The address the user entered or picked when logging in. */
    val url: String,
    val internalUrl: String? = null,
    val externalUrl: String? = null,
    val name: String? = null,
    /** The address that answered last time, tried first. */
    val lastUrl: String? = null,
) {
    /** Every address of the server, the local ones first, the one that worked last at the front. */
    fun candidates(): List<HttpUrl> {
        val all = listOfNotNull(internalUrl, url, externalUrl).mapNotNull { it.toHttpUrlOrNull() }.distinct()
        val last = lastUrl?.toHttpUrlOrNull()
        return if (last != null && last in all) listOf(last) + (all - last) else all
    }
}

class ServerStore(file: File) {
    private val json = JsonFile(file, Server.serializer())
    private val state = MutableStateFlow<Server?>(null)

    val server: StateFlow<Server?> = state.asStateFlow()

    fun load() {
        state.value = json.read()
    }

    @Synchronized
    fun update(transform: (Server?) -> Server?) {
        val next = transform(state.value)
        if (next == state.value) return
        state.value = next
        if (next == null) json.delete() else json.write(next)
    }
}
