package io.github.hazymorning.malu.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File

@Serializable
data class Server(
    /** The address the user entered or picked when logging in. */
    val url: String,
    val internalUrl: String? = null,
    val externalUrl: String? = null,
    val name: String? = null,
    /** The address that answered last time, tried first. */
    val lastUrl: String? = null,
    /** Networks the user named as this server's home, where its http addresses are used; see AddressPolicy. */
    val homeNetworks: List<String> = emptyList(),
    /** The user set the addresses; the server's own idea of them no longer replaces them. */
    val addressesSet: Boolean = false,
) {
    /** Every address of the server, the local ones first. */
    fun candidates(): List<HttpUrl> =
        listOfNotNull(internalUrl, url, externalUrl).mapNotNull { it.toHttpUrlOrNull() }.distinct()

    fun withHomeNetwork(id: String): Server = copy(homeNetworks = (listOf(id) + (homeNetworks - id)).take(MAX_HOME_NETWORKS))
}

private const val MAX_HOME_NETWORKS = 8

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
        json.writeInBackground { state.value }
    }

    companion object {
        const val FILE = "server.json"
    }
}
