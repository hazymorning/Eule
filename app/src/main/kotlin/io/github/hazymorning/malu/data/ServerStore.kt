package io.github.hazymorning.malu.data

import io.github.hazymorning.malu.ha.TrustedCertificate
import kotlinx.coroutines.CoroutineScope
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
    /** Networks the user named as this server's home, where its http addresses are used. */
    val homeNetworks: List<String> = emptyList(),
    /** The user set the addresses, so those the server names are not taken. */
    val addressesSet: Boolean = false,
    /** The server's own certificates the user trusted, as no authority vouches for them. */
    val certificates: List<TrustedCertificate> = emptyList(),
) {
    /** Every address of the server, the local ones first. */
    val addresses: List<HttpUrl> by lazy { listOfNotNull(internalUrl, url, externalUrl).mapNotNull { it.toHttpUrlOrNull() }.distinct() }

    fun withHomeNetwork(id: String): Server = copy(homeNetworks = (listOf(id) + (homeNetworks - id)).take(MAX_HOME_NETWORKS))

    /** A home confirmed under a network's [former] ID stays home under the ID it has [today]. */
    fun withHomeRenamed(former: String, today: String): Server =
        if (former !in homeNetworks) this else copy(homeNetworks = homeNetworks.map { if (it == former) today else it }.distinct())

    /** Keeps [trusted] for the addresses of this server, each in place of one trusted before at its host and port. */
    fun trusting(trusted: Collection<TrustedCertificate>): Server {
        val own = trusted.filter { certificate -> addresses.any { it.host == certificate.host && it.port == certificate.port } }
        if (own.isEmpty()) return this
        return copy(certificates = (own + certificates).distinctBy { it.host to it.port })
    }
}

private const val MAX_HOME_NETWORKS = 8

class ServerStore(file: File, scope: CoroutineScope) {
    private val json = JsonFile(file, Server.serializer())
    private val saves = Coalesced(scope)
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
        saves.launch { json.writeLatest { state.value } }
    }

    companion object {
        const val FILE = "server.json"
    }
}
