package io.github.hazymorning.malu.ui.onboarding

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import io.github.hazymorning.malu.ha.AddressPolicy
import io.github.hazymorning.malu.ha.LocalAddress
import io.github.hazymorning.malu.ha.await
import io.github.hazymorning.malu.ha.normalizeServerUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.Executor

class Discovery(context: Context) {
    data class Found(val key: String, val name: String, val url: String)

    private val nsd = context.getSystemService(NsdManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val executor = Executor { main.post(it) }
    private val queue = ArrayDeque<NsdServiceInfo>()
    private val callbacks = mutableListOf<Any>()
    private var resolving = false
    private var listener: NsdManager.DiscoveryListener? = null

    private val foundState = MutableStateFlow<List<Found>>(emptyList())
    val found: StateFlow<List<Found>> = foundState.asStateFlow()
    private val failedState = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = failedState.asStateFlow()

    fun start() {
        if (listener != null || nsd == null) {
            if (nsd == null) failedState.value = true
            return
        }
        val discovery = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                failedState.value = true
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                main.post { resolve(serviceInfo) }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                main.post { foundState.update { list -> list.filterNot { it.key == serviceInfo.serviceName } } }
            }
        }
        listener = discovery
        try {
            nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discovery)
        } catch (e: RuntimeException) {
            listener = null
            failedState.value = true
        }
    }

    fun stop() {
        val discovery = listener ?: return
        listener = null
        try {
            nsd?.stopServiceDiscovery(discovery)
        } catch (e: IllegalArgumentException) {
            // Discovery never started.
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            callbacks.forEach {
                try {
                    nsd?.unregisterServiceInfoCallback(it as NsdManager.ServiceInfoCallback)
                } catch (e: IllegalArgumentException) {
                    // Already gone with the service.
                }
            }
        }
        callbacks.clear()
        queue.clear()
    }

    private fun resolve(info: NsdServiceInfo) {
        if (listener == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            watch(info)
        } else {
            queue.add(info)
            resolveNext()
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun watch(info: NsdServiceInfo) {
        val callback = object : NsdManager.ServiceInfoCallback {
            override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) = Unit
            override fun onServiceUpdated(serviceInfo: NsdServiceInfo) = add(serviceInfo, serviceInfo.hostAddresses)
            override fun onServiceLost() = Unit
            override fun onServiceInfoCallbackUnregistered() = Unit
        }
        try {
            nsd?.registerServiceInfoCallback(info, executor, callback)
            callbacks += callback
        } catch (e: RuntimeException) {
            // The same service was announced twice; the first callback already watches it.
        }
    }

    /** Before Android 14 only one resolve may run at a time. */
    @Suppress("DEPRECATION")
    private fun resolveNext() {
        if (resolving || listener == null) return
        val next = queue.removeFirstOrNull() ?: return
        resolving = true
        nsd?.resolveService(next, object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                main.post {
                    resolving = false
                    resolveNext()
                }
            }

            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                main.post {
                    add(serviceInfo, listOfNotNull(serviceInfo.host))
                    resolving = false
                    resolveNext()
                }
            }
        })
    }

    private fun add(info: NsdServiceInfo, hosts: List<InetAddress>) {
        val attributes = info.attributes.mapValues { (_, value) -> value?.decodeToString() }
        val name = attributes["location_name"]?.takeIf { it.isNotBlank() } ?: info.serviceName
        val advertised = (attributes["internal_url"] ?: attributes["base_url"])?.toHttpUrlOrNull()
        val ipv4 = hosts.firstOrNull { it is Inet4Address }?.hostAddress
        val url = when {
            advertised?.isHttps == true -> advertised.toString()
            ipv4 != null && info.port > 0 -> "http://$ipv4:${info.port}/"
            advertised != null -> advertised.toString()
            else -> return
        }
        foundState.update { list ->
            // Anyone may announce the same name: one that leads elsewhere gets a row of its own instead of taking this one.
            (list.filterNot { it.key == info.serviceName && it.url == url } + Found(info.serviceName, name, url))
                .sortedBy { it.name.lowercase() }
        }
    }

    private companion object {
        const val SERVICE_TYPE = "_home-assistant._tcp"
    }
}

/** Checks an address before the login page opens, so that a typo gets a clear answer instead of a broken page. */
object ServerCheck {
    enum class Problem { INVALID, INSECURE, UNREACHABLE, NOT_HOME_ASSISTANT }

    sealed interface Result {
        data class Ok(val url: HttpUrl) : Result
        data class Failed(val problem: Problem, val host: String) : Result
    }

    suspend fun check(http: OkHttpClient, input: String): Result = withContext(Dispatchers.IO) {
        val text = input.trim()
        var url = normalizeServerUrl(text) ?: return@withContext Result.Failed(Problem.INVALID, text)
        // Without a scheme, a name outside the home network most likely means https; decided without DNS, which may lie here.
        if (!text.contains("://") && !LocalAddress.isLocalName(url.host)) {
            url = normalizeServerUrl("https://$text") ?: url
        }
        if (!LocalAddress.allowed(url)) return@withContext Result.Failed(Problem.INSECURE, url.host)
        val request = Request.Builder().url(url.newBuilder().encodedPath("/auth/providers").build()).build()
        try {
            http.newCall(request).await().use { response ->
                val body = response.body.string()
                if (response.isSuccessful && body.contains("\"providers\"")) {
                    // A server whose proxy moves http to https under the same name is signed in to over https.
                    val reached = response.request.url
                    Result.Ok(if (AddressPolicy.isUpgrade(url, reached)) reached.newBuilder().encodedPath("/").query(null).build() else url)
                } else {
                    Result.Failed(Problem.NOT_HOME_ASSISTANT, url.host)
                }
            }
        } catch (e: IOException) {
            Result.Failed(Problem.UNREACHABLE, url.host)
        }
    }
}
