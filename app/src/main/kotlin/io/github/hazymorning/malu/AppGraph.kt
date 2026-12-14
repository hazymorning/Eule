package io.github.hazymorning.malu

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.webkit.WebStorage
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import io.github.hazymorning.malu.appupdate.ApkInstaller
import io.github.hazymorning.malu.appupdate.UpdateController
import io.github.hazymorning.malu.content.Cards
import io.github.hazymorning.malu.content.Examples
import io.github.hazymorning.malu.content.MaluStyle
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.CatalogStore
import io.github.hazymorning.malu.data.DraftStore
import io.github.hazymorning.malu.data.FontStore
import io.github.hazymorning.malu.data.LegacyData
import io.github.hazymorning.malu.data.LibraryStore
import io.github.hazymorning.malu.data.Server
import io.github.hazymorning.malu.data.ServerStore
import io.github.hazymorning.malu.data.SettingsStore
import io.github.hazymorning.malu.data.StateCache
import io.github.hazymorning.malu.data.TokenStore
import io.github.hazymorning.malu.ha.AddressPolicy
import io.github.hazymorning.malu.ha.AuthRejectedException
import io.github.hazymorning.malu.ha.ConnectionStatus
import io.github.hazymorning.malu.ha.Credentials
import io.github.hazymorning.malu.ha.EntityStore
import io.github.hazymorning.malu.ha.HaAuth
import io.github.hazymorning.malu.ha.HaConnection
import io.github.hazymorning.malu.ha.HomeProbe
import io.github.hazymorning.malu.ha.HomeReads
import io.github.hazymorning.malu.ha.LocalAddress
import io.github.hazymorning.malu.ha.NetworkFingerprint
import io.github.hazymorning.malu.ha.NotConnectedException
import io.github.hazymorning.malu.ha.Rooms
import io.github.hazymorning.malu.ha.httpClient
import io.github.hazymorning.malu.ha.normalizeServerUrl
import io.github.hazymorning.malu.ui.theme.Appearance
import io.github.hazymorning.malu.web.Following
import io.github.hazymorning.malu.web.StorageCarry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import okhttp3.Cache
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import java.time.Duration
import java.util.concurrent.TimeUnit

/** What happens right after the first login. */
sealed interface Setup {
    data object Done : Setup
    data object Running : Setup
    data object Failed : Setup
}

/** Everything the app holds while it runs; one instance per process. */
class AppGraph(private val app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val shared = File(app.filesDir, LegacyData.OWN)
    private val local = File(app.noBackupFilesDir, LegacyData.OWN)

    // Setting up TLS takes a moment: the clients are built on first use, not while the app starts.
    private val client = lazy { httpClient() }
    val http: OkHttpClient by client
    val proxyHttp: OkHttpClient by lazy {
        http.newBuilder()
            .pingInterval(0, TimeUnit.MILLISECONDS)
            .cache(Cache(File(app.cacheDir, "${LegacyData.OWN}-http"), PROXY_CACHE_SIZE))
            .build()
    }
    val auth = HaAuth(client)
    // At home, an https address that does not answer at once gives way to the http address after it.
    private val quickAuth = HaAuth(lazy { http.newBuilder().connectTimeout(QUICK_CONNECT_TIMEOUT, TimeUnit.MILLISECONDS).build() })
    val entities = EntityStore()
    val servers = ServerStore(File(local, "server.json"))
    val tokens = TokenStore(File(local, TokenStore.FILE))
    val settings = SettingsStore(File(local, "settings.json"))
    val drafts = DraftStore(File(local, "drafts.json"))
    val library = LibraryStore(File(shared, "library.json"), scope)
    val fonts = FontStore(File(shared, "fonts"))
    private val stateCache = StateCache(File(local, "states.json"), entities, scope)
    private val networks = NetworkFingerprint(app.getSystemService(ConnectivityManager::class.java))
    private val credentials = object : Credentials {
        override suspend fun accessToken(base: HttpUrl, refresh: Boolean): String = token(base, refresh)

        override fun refused(base: HttpUrl) {
            // A foreign server under the same private address; at home the token would have been accepted.
            if (!base.isHttps) refusedOverHttp(base)
        }
    }
    val connection = HaConnection(client, scope, ::candidates, credentials, entities)
    val catalog = CatalogStore(File(local, "catalog.json"), connection, scope)
    val following = Following(Following.inLibrary(library, catalog), connection::follow, scope)
    private val probe = HomeProbe(client, connection)
    private val apkInstaller = ApkInstaller(app)

    /** The version this app is, as its releases name it. */
    val version: String = installedVersion(app)

    /** No call timeout for large APKs; no https-to-http redirects. */
    val updates = UpdateController(
        lazy { http.newBuilder().callTimeout(Duration.ZERO).followSslRedirects(false).build() },
        version,
        scope,
        File(app.cacheDir, "update"),
        apkInstaller::isOurs,
        apkInstaller::install,
    )

    private val signedInState = MutableStateFlow(false)
    val signedIn: StateFlow<Boolean> = signedInState.asStateFlow()

    private val setupState = MutableStateFlow<Setup>(Setup.Done)
    val setup: StateFlow<Setup> = setupState.asStateFlow()

    private val tokenLock = Mutex()
    private var stopping: Job? = null
    @Volatile private var catalogFetchedAt = 0L
    /** An http address that refused the login, with the network it did so on. */
    @Volatile private var refusedPlain: Pair<String?, HttpUrl>? = null

    private val readyState = MutableStateFlow(false)
    /** The library and the last known states are loaded; the dashboard can be drawn. */
    val ready: StateFlow<Boolean> = readyState.asStateFlow()

    fun load() {
        servers.load()
        settings.load()
        signedInState.value = servers.server.value != null && tokens.exists()
        scope.launch(Dispatchers.IO) {
            // The catalog is large and not part of the first page: it is read alongside, and the dashboard does not wait.
            launch { catalog.load() }
            // Separate files, read side by side; the editor needs the drafts as soon as the dashboard needs the rest.
            listOf(launch { library.load() }, launch { fonts.load() }, launch { stateCache.load() }, launch { drafts.load() }).joinAll()
            following.resume(entities.snapshot.value.let { it.entities.keys + it.missing })
            // Unchanged copies of the style get its current release; dashboards from before the rename, its names.
            library.renew { block -> FormerName.rename(MaluStyle.renewal(block.content)?.let { block.copy(content = it) } ?: block) }
            if (FormerName.storagePending(app)) carryStorage()
            readyState.value = true
            // The app may have ended between the login and the examples.
            if (signedIn.value && !settings.settings.value.examplesCreated) runSetup()
        }
        scope.launch { connection.status.collect(::onStatus) }
        watchNetwork()
        ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycle)
        if (signedIn.value) {
            // The dashboard comes next; its live values need not wait for it. The login is decrypted while the
            // socket opens, and should no screen open, the connection ends as it does after one closes.
            scope.launch(Dispatchers.IO) { tokens.load() }
            connection.start()
            stopLater()
        }
    }

    /** What the dashboard's page kept under its address before the rename, until a page has taken it over. */
    @Volatile var carried: Map<String, String> = emptyMap()
        private set

    private suspend fun carryStorage() {
        // Where the WebView fails, the next start tries again.
        val read = StorageCarry.read(app, FormerName.ORIGIN) ?: return
        carried = read.mapKeys { (key, _) -> FormerName.rename(key) }
        if (carried.isEmpty()) storageTaken()
    }

    /** A page put [carried] into its storage; the old address keeps nothing. */
    fun storageTaken() {
        if (!FormerName.storagePending(app)) return
        carried = emptyMap()
        FormerName.storageMoved(app)
        scope.launch(Dispatchers.Main) { WebStorage.getInstance().deleteOrigin(FormerName.ORIGIN) }
    }

    /** The address pages fetch Home Assistant's files from. */
    fun baseUrl(): HttpUrl? {
        (connection.status.value as? ConnectionStatus.Connected)?.let { return it.baseUrl }
        val server = servers.server.value ?: return null
        return AddressPolicy.fallback((server.lastUrl ?: server.url).toHttpUrlOrNull(), server.candidates(), atHome(server))
    }

    /** The settings a scene made in Home Assistant's editor keeps, read for a page with the login it never sees. */
    suspend fun sceneSettings(configId: String): JsonObject? {
        // The login goes only where the connection already logged in.
        val live = withTimeoutOrNull(READ_WAIT) { connection.status.first { it is ConnectionStatus.Connected } }
        val base = (live as? ConnectionStatus.Connected)?.baseUrl ?: throw NotConnectedException()
        return HomeReads.scene(http, base, token(base, refresh = false), configId)
    }

    /** Completes a login through the login page and starts the connection. */
    suspend fun signIn(base: HttpUrl, code: String) {
        val received = auth.exchange(base, code)
        val switched = withContext(Dispatchers.IO) {
            tokens.save(received)
            var switched = false
            // Signing in over http on this network is the user's word that it is the server's home.
            val network = if (base.isHttps) null else networks.current()?.id
            servers.update { current ->
                val server = if (current != null && (current.url == base.toString() || base in current.candidates())) {
                    current.copy(lastUrl = base.toString())
                } else {
                    switched = current != null
                    Server(url = base.toString(), lastUrl = base.toString())
                }
                if (network != null) server.withHomeNetwork(network) else server
            }
            if (switched) {
                stateCache.clear()
                catalog.clear()
            }
            switched
        }
        if (switched) entities.clear()
        connection.stop()
        signedInState.value = true
        connection.start()
        if (!settings.settings.value.examplesCreated) runSetup()
    }

    /** Logs out and forgets the server; the stylesheets, modules and scripts stay. */
    suspend fun signOut() {
        val base = baseUrl()
        val server = servers.server.value
        connection.stop()
        withContext(Dispatchers.IO) {
            val stored = tokens.load()
            if (base != null && server != null && stored != null) {
                // Signing out on this phone must not depend on the server hearing about it.
                withTimeoutOrNull(REVOKE_TIMEOUT) {
                    for ((target, via) in refreshTargets(base, server)) {
                        try {
                            via.revoke(target, stored.refreshToken)
                            break
                        } catch (e: IOException) {
                            continue
                        }
                    }
                }
            }
            tokens.clear()
            servers.update { null }
            stateCache.clear()
            catalog.clear()
        }
        entities.clear()
        setupState.value = Setup.Done
        signedInState.value = false
    }

    fun runSetup() {
        if (setupState.value == Setup.Running) return
        setupState.value = Setup.Running
        scope.launch {
            setupState.value = try {
                createExamples()
                Setup.Done
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Setup.Failed
            }
        }
    }

    fun skipSetup() {
        settings.update { it.copy(examplesCreated = true) }
        setupState.value = Setup.Done
    }

    private suspend fun createExamples() {
        if (settings.settings.value.examplesCreated) return
        if (library.library.value.blocks.isEmpty()) {
            withTimeoutOrNull(CONNECT_WAIT) { connection.status.first { it is ConnectionStatus.Connected } }
            val known = catalog.refresh()
            catalogFetchedAt = System.currentTimeMillis()
            library.addAll(Examples.create(Cards.Texts(texts()), known, HomeReads.rooms(connection), locationName()))
            library.flush()
        }
        settings.update { it.copy(examplesCreated = true) }
    }

    /** Puts the example dashboard in place, keeping the old blocks switched off; returns them for undo. */
    suspend fun useExamples(): List<Block> = withContext(Dispatchers.Default) {
        val fresh = runCatching { catalog.refresh() }.getOrNull()
        val known = fresh ?: catalog.catalog.value ?: throw NotConnectedException()
        // Without a connection the rooms stay unknown, and the home shows as one room.
        val rooms = if (fresh != null) HomeReads.rooms(connection) else Rooms.NONE
        val examples = Examples.create(Cards.Texts(texts()), known, rooms, locationName())
        val previous = library.library.value.blocks
        library.replaceAll(previous.map { it.copy(enabled = false) } + examples)
        previous
    }

    /** Texts in the app's language, which before Android 13 may differ from the system's. */
    private fun texts(): Context = Appearance.localized(app, settings.settings.value)

    /** The name the server gives its home, for the dashboard's title. */
    private suspend fun locationName(): String? {
        val config = runCatching { connection.request(buildJsonObject { put("type", "get_config") }) as? JsonObject }.getOrNull()
        return (config?.get("location_name") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: servers.server.value?.name
    }

    private fun onStatus(status: ConnectionStatus) {
        if (status !is ConnectionStatus.Connected) return
        refusedPlain = null
        servers.update { it?.copy(lastUrl = status.baseUrl.toString()) }
        scope.launch {
            // Over http away from home the other end is unproven: its word on the server's addresses is not taken.
            val trusted = status.baseUrl.isHttps || withContext(Dispatchers.IO) { servers.server.value?.let(::atHome) } == true
            refreshServerInfo(trusted)
            if (status.baseUrl.isHttps) findHome()
        }
        val now = System.currentTimeMillis()
        if (catalog.catalog.value == null || now - catalogFetchedAt > CATALOG_INTERVAL) {
            catalogFetchedAt = now
            scope.launch {
                // The whole catalog is large; the dashboard's own states come first.
                withTimeoutOrNull(CONNECT_WAIT) { entities.snapshot.first { it.live } }
                catalog.refreshInBackground()
            }
        }
    }

    /** Takes over the server's name, and its internal and external URL where the user set none and [trusted] says so. */
    private suspend fun refreshServerInfo(trusted: Boolean) {
        val config = runCatching {
            connection.request(buildJsonObject { put("type", "get_config") }) as? JsonObject
        }.getOrNull() ?: return
        fun text(key: String) = (config[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        servers.update { server ->
            when {
                server == null -> null
                server.addressesSet || !trusted -> server.copy(name = text("location_name") ?: server.name)
                else -> server.copy(
                    name = text("location_name") ?: server.name,
                    internalUrl = server.internalUrl ?: text("internal_url")?.let(::normalizeServerUrl)?.toString(),
                    externalUrl = server.externalUrl ?: text("external_url")?.let(::normalizeServerUrl)?.toString(),
                )
            }
        }
    }

    /** Where the refresh token may go, in order, each with the client to send it with. */
    private fun refreshTargets(base: HttpUrl, server: Server): List<Pair<HttpUrl, HaAuth>> {
        val refused = refusedPlain?.takeIf { it.first == networks.current()?.id }?.second
        val bases = AddressPolicy.refreshBases(base, server.candidates().filter(LocalAddress::allowed), atHome(server), refused)
        val fallback = bases.any { !it.isHttps }
        return bases.map { it to if (fallback && it.isHttps) quickAuth else auth }
    }

    /** Whether the phone is on one of the server's home networks right now. */
    private fun atHome(server: Server): Boolean = networks.current()?.id?.let { it in server.homeNetworks } == true

    /** [base] refused the login over http: on this network it may be another server, which gets nothing more. */
    private fun refusedOverHttp(base: HttpUrl) {
        val network = networks.current()?.id
        refusedPlain = network to base
        if (network != null) servers.update { it?.copy(homeNetworks = it.homeNetworks - network) }
    }

    /** Connected over https on a network not known as home: if a local address leads to the same server, it is. */
    private suspend fun findHome() {
        val server = servers.server.value ?: return
        val network = withContext(Dispatchers.IO) { networks.current() } ?: return
        if (network.cellular || network.id in server.homeNetworks) return
        val local = withContext(Dispatchers.IO) { server.candidates().filter { !it.isHttps && LocalAddress.allowed(it) } }
        for (base in local) {
            val same = try {
                probe.sameServer(base)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (same) {
                servers.update { it?.withHomeNetwork(network.id) }
                connection.reconnect()
                return
            }
        }
    }

    /** The server's addresses in the order to try them on the network the phone is on now. */
    suspend fun candidates(): List<HttpUrl> = withContext(Dispatchers.IO) {
        val server = servers.server.value ?: return@withContext emptyList()
        AddressPolicy.candidates(
            all = server.candidates().filter(LocalAddress::allowed),
            home = atHome(server),
            last = server.lastUrl?.toHttpUrlOrNull(),
        )
    }

    private suspend fun token(base: HttpUrl, refresh: Boolean): String = tokenLock.withLock {
        val current = withContext(Dispatchers.IO) { tokens.load() } ?: throw AuthRejectedException("signed out")
        if (!refresh && current.expiresAt - System.currentTimeMillis() > TOKEN_MARGIN) return current.accessToken
        val server = servers.server.value ?: throw AuthRejectedException("signed out")
        val targets = withContext(Dispatchers.IO) { refreshTargets(base, server) }
        var failure: Exception = IOException("no address")
        for ((target, via) in targets) {
            try {
                val renewed = via.refresh(target, current)
                withContext(Dispatchers.IO) { tokens.save(renewed) }
                return renewed.accessToken
            } catch (e: AuthRejectedException) {
                if (target.isHttps) throw e
                // Over http this may be another server; the next attempt goes through https.
                refusedOverHttp(target)
                failure = IOException("refused over http")
            } catch (e: IOException) {
                failure = e
            }
        }
        throw failure
    }

    /** Connects again right away, also after the connection gave up because the login was refused. */
    fun connectNow() {
        if (!signedIn.value) return
        connection.start()
        connection.reconnect()
    }

    /** Writes the library and the last known states now; the screen calls it as soon as it is left. */
    fun save() {
        scope.launch(Dispatchers.IO) {
            library.flush()
            stateCache.flush()
        }
    }

    private val lifecycle = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            stopping?.cancel()
            if (signedIn.value) {
                connection.start()
                connection.retryNow()
            }
            updates.setInFront(true)
            updates.checkAtStart { settings.settings.value.lookForUpdates }
        }

        override fun onStop(owner: LifecycleOwner) {
            updates.setInFront(false)
            stopLater()
        }
    }

    private fun stopLater() {
        stopping?.cancel()
        stopping = scope.launch {
            delay(BACKGROUND_GRACE)
            connection.stop()
        }
    }

    private fun watchNetwork() {
        val connectivity = app.getSystemService(ConnectivityManager::class.java) ?: return
        connectivity.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            private var last: Network? = null

            override fun onAvailable(network: Network) {
                val previous = last
                last = network
                if (previous != network) refusedPlain = null
                // A socket on the old network may look alive for a while; a new one also lets the local address win.
                if (previous != null && previous != network) connection.reconnect() else connection.retryNow()
            }
        })
    }

    companion object {
        private fun installedVersion(app: Application): String = try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                app.packageManager.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                app.packageManager.getPackageInfo(app.packageName, 0)
            }
            info.versionName.orEmpty()
        } catch (e: PackageManager.NameNotFoundException) {
            ""
        }

        private const val PROXY_CACHE_SIZE = 32L * 1024 * 1024
        private const val TOKEN_MARGIN = 60_000L
        private const val REVOKE_TIMEOUT = 5_000L
        private const val QUICK_CONNECT_TIMEOUT = 2_000L
        private const val CONNECT_WAIT = 20_000L
        private const val READ_WAIT = 5_000L
        private const val CATALOG_INTERVAL = 10 * 60_000L
        private const val BACKGROUND_GRACE = 60_000L
    }
}
