package io.github.hazymorning.zuhause.connect

import android.content.Context
import android.net.nsd.DiscoveryRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES
import android.os.Build.VERSION_CODES.TIRAMISU
import android.os.ext.SdkExtensions
import androidx.annotation.RequiresExtension
import io.github.hazymorning.zuhause.haclient.Announcement
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.Routes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import kotlin.coroutines.resume

// The servers announcing themselves on the local network while collected (sign-in decision S3), through the newest way
// the phone's connectivity module offers.
private fun Context.discovery(): Flow<List<Announcement>> {
    val nsd = getSystemService(NsdManager::class.java)
    val resolving = { nsd.resolveServices(getSystemService(WifiManager::class.java)) }
    val announcements =
        when {
            SDK_INT < VERSION_CODES.R -> resolving()
            SdkExtensions.getExtensionVersion(TIRAMISU) >= DISCOVERY_REQUESTS -> nsd.requestDiscovery(mainExecutor)
            SdkExtensions.getExtensionVersion(TIRAMISU) >= SERVICE_INFO_CALLBACKS -> nsd.followServices(mainExecutor)
            else -> resolving()
        }
    return announcements.conflate()
}

/**
 * What [discovery] finds while it is due: only in the foreground, with the permission, and while a server on the local
 * route may still have to be found. Its last list stays while it pauses.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun Context.announcements(
    isStarted: Flow<Boolean>,
    isAllowed: Flow<Boolean>,
    routes: Flow<Routes>,
    connection: Flow<Connection>,
    scope: CoroutineScope,
): StateFlow<List<Announcement>> =
    combine(
        flow = isStarted,
        flow2 = isAllowed,
        flow3 = routes,
        flow4 = connection,
    ) { started, allowed, phoneRoutes, current ->
        started && allowed && phoneRoutes.local != null && current != Connection.Connected
    }.distinctUntilChanged()
        .flatMapLatest { isDue -> if (isDue) discovery() else emptyFlow() }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

@RequiresExtension(extension = TIRAMISU, version = DISCOVERY_REQUESTS)
private fun NsdManager.requestDiscovery(executor: Executor): Flow<List<Announcement>> =
    callbackFlow {
        val found = Announced(this)
        val callback =
            object : NsdManager.ServiceInfoCallback {
                override fun onServiceUpdated(serviceInfo: NsdServiceInfo) = found.put(serviceInfo)

                override fun onServiceLost(serviceInfo: NsdServiceInfo) = found.remove(serviceInfo)

                // Replaced by the variant that names the service.
                override fun onServiceLost() = Unit

                override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) = Unit

                override fun onServiceInfoCallbackUnregistered() = Unit
            }
        registerServiceInfoCallback(DiscoveryRequest.Builder(SERVICE_TYPE).build(), executor, callback)
        awaitClose { unregister(callback) }
    }

// Each service found is followed by a callback of its own until it is lost. Services are found on the discovery's own
// thread, so one found while the flow closes is not followed once it is closed.
@RequiresExtension(extension = TIRAMISU, version = SERVICE_INFO_CALLBACKS)
private fun NsdManager.followServices(executor: Executor): Flow<List<Announcement>> =
    callbackFlow {
        val found = Announced(this)
        val followed = HashMap<String, NsdManager.ServiceInfoCallback>()
        var isClosed = false
        // Stops following name, or only through callback when it is given and still the one following name.
        val stop = { name: String, callback: NsdManager.ServiceInfoCallback? ->
            val stopped =
                synchronized(followed) {
                    if (callback == null) followed.remove(name) else callback.takeIf { followed.remove(name, it) }
                }
            stopped?.let(::unregister)
        }
        val follow = { service: NsdServiceInfo ->
            val callback =
                object : NsdManager.ServiceInfoCallback {
                    override fun onServiceUpdated(serviceInfo: NsdServiceInfo) = found.put(serviceInfo)

                    override fun onServiceLost() = found.remove(service)

                    override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                        stop(service.serviceName, this)
                    }

                    override fun onServiceInfoCallbackUnregistered() = Unit
                }
            synchronized(followed) {
                if (!isClosed) {
                    followed.put(service.serviceName, callback)?.let(::unregister)
                    registerServiceInfoCallback(service, executor, callback)
                }
            }
        }
        val listener =
            discoveryListener(onFound = follow) { service ->
                stop(service.serviceName, null)
                found.remove(service)
            }
        discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose {
            stopDiscovery(listener)
            val callbacks =
                synchronized(followed) {
                    isClosed = true
                    followed.values.toList().also { followed.clear() }
                }
            callbacks.forEach(::unregister)
        }
    }

// A callback whose registration failed is not registered, and unregistering it throws; the failure may not have
// reached the executor yet.
@RequiresExtension(extension = TIRAMISU, version = SERVICE_INFO_CALLBACKS)
private fun NsdManager.unregister(callback: NsdManager.ServiceInfoCallback) {
    try {
        unregisterServiceInfoCallback(callback)
    } catch (_: IllegalArgumentException) {
    }
}

// Older stacks resolve one service at a time and answer a second request with FAILURE_ALREADY_ACTIVE, and they see
// multicast only under a lock.
private fun NsdManager.resolveServices(wifi: WifiManager): Flow<List<Announcement>> =
    callbackFlow {
        val found = Announced(this)
        val lock = wifi.createMulticastLock(SERVICE_TYPE).apply { setReferenceCounted(false) }
        lock.acquire()
        val toResolve = Channel<NsdServiceInfo>(Channel.UNLIMITED)
        val listener = discoveryListener(onFound = { toResolve.trySend(it) }, onLost = found::remove)
        launch {
            for (service in toResolve) resolve(service)?.let(found::put)
        }
        discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose {
            stopDiscovery(listener)
            lock.release()
        }
    }

@Suppress("DEPRECATION") // The path for Android 10 to 13 without T extensions 7, where nothing newer exists.
private suspend fun NsdManager.resolve(service: NsdServiceInfo): NsdServiceInfo? =
    suspendCancellableCoroutine { continuation ->
        resolveService(
            service,
            object : NsdManager.ResolveListener {
                override fun onServiceResolved(serviceInfo: NsdServiceInfo) = continuation.resume(serviceInfo)

                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = continuation.resume(null)
            },
        )
    }

// A discovery that failed to start is no longer registered, and stopping it throws.
private fun NsdManager.stopDiscovery(listener: NsdManager.DiscoveryListener) {
    try {
        stopServiceDiscovery(listener)
    } catch (_: IllegalArgumentException) {
    }
}

private fun discoveryListener(
    onFound: (NsdServiceInfo) -> Unit,
    onLost: (NsdServiceInfo) -> Unit,
): NsdManager.DiscoveryListener =
    object : NsdManager.DiscoveryListener {
        override fun onServiceFound(serviceInfo: NsdServiceInfo) = onFound(serviceInfo)

        override fun onServiceLost(serviceInfo: NsdServiceInfo) = onLost(serviceInfo)

        override fun onDiscoveryStarted(serviceType: String) = Unit

        override fun onDiscoveryStopped(serviceType: String) = Unit

        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
    }

// What is announced, by service name; callbacks arrive on several threads.
private class Announced(private val channel: ProducerScope<List<Announcement>>) {
    private val byName = LinkedHashMap<String, Announcement>()

    fun put(service: NsdServiceInfo) = update { it[service.serviceName] = service.toAnnouncement() }

    fun remove(service: NsdServiceInfo) = update { it.remove(service.serviceName) }

    private fun update(change: (MutableMap<String, Announcement>) -> Unit) {
        synchronized(byName) {
            change(byName)
            channel.trySend(byName.values.toList())
        }
    }
}

@Suppress("DEPRECATION") // getHost is the one address below Android 14.
private fun NsdServiceInfo.toAnnouncement(): Announcement =
    Announcement(
        properties = attributes,
        hostAddresses = if (SDK_INT >= VERSION_CODES.UPSIDE_DOWN_CAKE) hostAddresses else listOfNotNull(host),
        port = port,
        routeId = if (SDK_INT >= TIRAMISU) network?.networkHandle else null,
    )

private const val SERVICE_TYPE = "_home-assistant._tcp"

// The T extension levels of the connectivity module that brought each way of discovering (api-versions.xml).
private const val DISCOVERY_REQUESTS = 22
private const val SERVICE_INFO_CALLBACKS = 7
