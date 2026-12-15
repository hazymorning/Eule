package io.github.hazymorning.malu

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import io.github.hazymorning.malu.appupdate.ApkInstaller
import io.github.hazymorning.malu.appupdate.UpdateController
import io.github.hazymorning.malu.content.Cards
import io.github.hazymorning.malu.content.Examples
import io.github.hazymorning.malu.content.MaluStyle
import io.github.hazymorning.malu.content.Transfer
import io.github.hazymorning.malu.content.cards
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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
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
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.time.Duration
import java.util.concurrent.TimeUnit

/** How the dashboard starts, asked once after the first login. */
sealed interface Setup {
    /** Nothing to ask: the dashboard shows. */
    data object Done : Setup

    /** Signed in for the first time with an empty library: the person chooses how to start. */
    data object Choose : Setup

    /** The Malu dashboard is being built; [connecting] while Home Assistant is not connected yet. */
    data class Building(val connecting: Boolean) : Setup

    /** Building failed; the choice stays open. */
    data object Failed : Setup
}

/** What the dashboard says once, right after the start was chosen. */
sealed interface StartNotice {
    data object Built : StartNotice

    /** The library was there before the first login, as Android restores it on a new phone. */
    data object Restored : StartNotice

    data class Imported(val count: Int) : StartNotice
}

/** Everything the app holds while it runs; one instance per process. */
class AppGraph(private val app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val shared = File(app.filesDir, LegacyData.OWN)
    private val local = File(app.noBackupFilesDir, LegacyData.OWN)

    // Setting up TLS takes a moment: the clients are built on first use, not while the app starts.
    private val client = lazy { httpClient() }
    val http: OkHttpClient by client
    // What carries the login goes to the address it was meant for and nowhere else: a redirect only from http to https
    // under the same name, as a proxy in front of the server may answer.
    private val loginClient = lazy {
        http.newBuilder().followRedirects(false).followSslRedirects(false).addInterceptor(::upgradeOnly).build()
    }
    private val proxyCacheDir = File(app.cacheDir, "${LegacyData.OWN}-http")
    private val proxyCache = lazy { Cache(proxyCacheDir, PROXY_CACHE_SIZE) }
    val proxyHttp: OkHttpClient by lazy {
        http.newBuilder()
            .pingInterval(0, TimeUnit.MILLISECONDS)
            .cache(proxyCache.value)
            .addNetworkInterceptor(::keepOutOfCache)
            .build()
    }
    val auth = HaAuth(loginClient)
    // At home, an https address that does not answer at once gives way to the http address after it.
    private val quickAuth =
        HaAuth(lazy { loginClient.value.newBuilder().connectTimeout(QUICK_CONNECT_TIMEOUT, TimeUnit.MILLISECONDS).build() })
    val entities = EntityStore()
    val servers = ServerStore(File(local, ServerStore.FILE))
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
            // Perhaps another server under the same private address, on a network that only looks like home.
            if (!base.isHttps) refusedOverHttp(base)
        }
    }
    val connection = HaConnection(loginClient, scope, ::candidates, credentials, entities)
    val catalog = CatalogStore(File(local, "catalog.json"), connection, scope)
    val following = Following(Following.inLibrary(library, catalog), connection::follow, scope)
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
        apkInstaller::isUpgrade,
        apkInstaller::install,
    )

    private val signedInState = MutableStateFlow(false)
    val signedIn: StateFlow<Boolean> = signedInState.asStateFlow()

    private val setupState = MutableStateFlow<Setup>(Setup.Done)
    val setup: StateFlow<Setup> = setupState.asStateFlow()

    private val noticeState = MutableStateFlow<StartNotice?>(null)
    /** What the dashboard says once the start is chosen, until it said it. */
    val startNotice: StateFlow<StartNotice?> = noticeState.asStateFlow()

    private val examplesState = MutableStateFlow(false)
    /** Whether the Malu dashboard is being put in place, from whichever screen asked for it. */
    val buildingExamples: StateFlow<Boolean> = examplesState.asStateFlow()

    private val tokenLock = Mutex()
    private var stopping: Job? = null
    @Volatile private var catalogFetchedAt = 0L
    /** An http address that refused the login, with the network it did so on; see [refusedOverHttp]. */
    @Volatile private var refusedPlain: Pair<String?, HttpUrl>? = null
        set(value) {
            field = value
            skipsLocalState.value = value != null
        }
    private val skipsLocalState = MutableStateFlow(false)
    /** The local address refused the login on this network and is skipped here; a new login may use it again. */
    val skipsLocal: StateFlow<Boolean> = skipsLocalState.asStateFlow()

    private val networkState = MutableStateFlow(0)
    /** Counts changes of the network the phone is on, for screens that show which one it is. */
    val networkChanges: StateFlow<Int> = networkState.asStateFlow()

    private val readyState = MutableStateFlow(false)
    /** The library and the last known states are loaded; the dashboard can be drawn. */
    val ready: StateFlow<Boolean> = readyState.asStateFlow()

    private val awayState = MutableStateFlow(false)
    /**
     * The server has an http address the phone may not use on the network it is on, which leaves nothing to try, or is
     * one the user could confirm as home; see [AddressPolicy.away].
     */
    val away: StateFlow<Boolean> = awayState.asStateFlow()

    /** The http address of the connection while the network the phone is on still leads to it; see [checkPlain]. */
    @Volatile private var plainHere: HttpUrl? = null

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
            // Parts of the style the user left as they were get its current release, the style from before it came in
            // parts becomes them; dashboards from before the rename get its names.
            val texts = Cards.Texts(texts())
            library.renew { library -> MaluStyle.renewed(library, texts).let { it.copy(blocks = it.blocks.map(FormerName::rename)) } }
            if (FormerName.storagePending(app)) carryStorage()
            // The app may have ended between the login and the choice; the question comes before the dashboard.
            askStart()
            readyState.value = true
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
        val connected = (connection.status.value as? ConnectionStatus.Connected)?.baseUrl
        // The connection's own over http only while this network still leads there, as a VPN may stop to.
        if (connected != null && (connected.isHttps || connected == plainHere)) return connected
        val server = servers.server.value ?: return null
        // Not the address that refused the login here.
        val skipped = refused()
        val last = (server.lastUrl ?: server.url).toHttpUrlOrNull()?.takeIf { it != skipped }
        val home = last != null && homeHere(server)?.carries(last) == true
        return AddressPolicy.fallback(last, server.candidates().filter { it != skipped }, home)
    }

    /** The settings a scene made in Home Assistant's editor keeps, read for a page with the login it never sees. */
    suspend fun sceneSettings(configId: String): JsonObject? {
        // The login goes only where the connection already logged in.
        val live = withTimeoutOrNull(READ_WAIT) { connection.status.first { it is ConnectionStatus.Connected } }
        val base = (live as? ConnectionStatus.Connected)?.baseUrl ?: throw NotConnectedException()
        val token = token(base, refresh = false)
        // A connection over http that this network no longer allows is about to end; the login stays.
        if (!base.isHttps && base !in candidates()) throw NotConnectedException()
        return HomeReads.scene(loginClient.value, base, token, configId)
    }

    /** Completes a login through the login page and starts the connection. */
    suspend fun signIn(base: HttpUrl, code: String) {
        val received = auth.exchange(base, code)
        val switched = withContext(Dispatchers.IO) {
            tokens.save(received)
            var switched = false
            // Signing in over http on a Wi-Fi or wired network is the user's word that it is the server's home. A VPN
            // only becomes one when the user says so for it: many apps keep one up on every network.
            val network = if (base.isHttps) null else networks.current()?.takeIf { it.homeBySignIn }?.id
            servers.update { current ->
                // Also where a proxy now moves one of its addresses to https: it is still the same server.
                val same = current != null &&
                    (current.url == base.toString() || AddressPolicy.sameServer(current.candidates(), base))
                val server = if (current != null && same) {
                    val upgraded = current.url.toHttpUrlOrNull()?.let { AddressPolicy.isUpgrade(it, base) } == true
                    current.copy(url = if (upgraded) base.toString() else current.url, lastUrl = base.toString())
                } else {
                    switched = current != null
                    Server(url = base.toString(), lastUrl = base.toString())
                }
                if (network != null) server.withHomeNetwork(network) else server
            }
            if (switched) {
                stateCache.clear()
                catalog.clear()
                clearProxyCache()
                withContext(Dispatchers.Main) { forgetPages() }
            }
            switched
        }
        if (switched) entities.clear()
        refusedPlain = null
        connection.stop()
        signedInState.value = true
        connection.start()
        askStart()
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
            clearProxyCache()
            Transfer.forgetShared(app.cacheDir)
        }
        withContext(Dispatchers.Main) {
            forgetPages()
            // Whatever the sign-in page, or a proxy in front of the server, kept in cookies goes with the login.
            runCatching { CookieManager.getInstance().removeAllCookies(null) }
        }
        entities.clear()
        refusedPlain = null
        awayState.value = false
        setupState.value = Setup.Done
        noticeState.value = null
        signedInState.value = false
    }

    /**
     * Forgets what pages kept of a home: their storage, with its rooms, scene colors and favorites, and what WebView
     * cached of what they loaded. On the main thread, before the next page opens.
     */
    private fun forgetPages() {
        // What pages kept before the rename and no page has taken over yet is that home's too.
        carried = emptyMap()
        try {
            // All storage: removing that of one address leaves its localStorage, where the pages keep these.
            WebStorage.getInstance().deleteAllData()
            WebView(app).apply { clearCache(true) }.destroy()
        } catch (e: Exception) {
            // A WebView that cannot start, as while it updates, has nothing to reach its data with.
        }
    }

    /** Empties what pages fetched from Home Assistant, also where nothing opened the cache since the app started. */
    private fun clearProxyCache() {
        // The same lock the cache is opened under, so that it cannot open while its files are deleted.
        synchronized(proxyCache) {
            if (!proxyCache.isInitialized()) {
                proxyCacheDir.deleteRecursively()
                return
            }
            try {
                proxyCache.value.evictAll()
            } catch (e: IOException) {
                // What stays is replaced as the cache fills again.
            }
        }
    }

    /**
     * What a page fetches from Home Assistant can show the inside of the home under any address, such as a camera's
     * picture that an automation saved: of its answers only its own static files are kept on the disk.
     */
    private fun keepOutOfCache(chain: Interceptor.Chain): Response {
        val url = chain.request().url
        val response = chain.proceed(chain.request())
        val home = servers.server.value?.candidates().orEmpty().any { it.host == url.host && it.port == url.port }
        val kept = !home || STATIC_PATHS.any(url.encodedPath::startsWith)
        return if (kept) response else response.newBuilder().header("Cache-Control", "no-store").build()
    }

    /** Follows a redirect only where [AddressPolicy.isUpgrade] allows it, once, keeping what the request was. */
    private fun upgradeOnly(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (!response.isRedirect) return response
        val next = response.header("Location")?.let(request.url::resolve) ?: return response
        // A 301, 302 or 303 turns a POST into a GET, which the login's form would not survive.
        if (!AddressPolicy.isUpgrade(request.url, next) || request.method != "GET" && response.code !in KEEPS_METHOD) return response
        response.close()
        return chain.proceed(request.newBuilder().url(next).build())
    }

    /**
     * Asks once, after the first login, how the dashboard starts. A library that is already there, as Android restores
     * it on a new phone, stays as it is; so does one that could not be read, which the dashboard explains.
     */
    private fun askStart() {
        if (!signedIn.value || !library.loaded.value || settings.settings.value.examplesCreated || setupState.value != Setup.Done) return
        val current = library.library.value
        if (current.blocks.isEmpty() && !library.loadFailed.value) {
            setupState.value = Setup.Choose
            return
        }
        settings.update { it.copy(examplesCreated = true) }
        if (current.cards().isNotEmpty()) noticeState.value = StartNotice.Restored
    }

    /** Whether the question how to start is open: a start is taken from it once, and from nowhere else. */
    private val asking: Boolean get() = setupState.value.let { it == Setup.Choose || it == Setup.Failed }

    /** Starts with the Malu dashboard, built from the home's rooms and devices. */
    fun buildMaluDashboard() {
        if (!asking) return
        setupState.value = Setup.Building(connecting = connection.status.value !is ConnectionStatus.Connected)
        scope.launch {
            setupState.value = try {
                if (createExamples()) noticeState.value = StartNotice.Built
                Setup.Done
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Setup.Failed
            }
        }
    }

    /** Starts with an empty dashboard; the Malu dashboard stays a tap away. */
    fun startEmpty() {
        if (!asking) return
        settings.update { it.copy(examplesCreated = true) }
        setupState.value = Setup.Done
    }

    /**
     * Starts with the blocks of a backup or of a single file; false when the start was chosen already, so that a second
     * pick of the same file never puts its blocks in twice.
     */
    fun startWith(blocks: List<Block>): Boolean {
        if (!asking || blocks.isEmpty()) return false
        library.replaceAll(blocks)
        settings.update { it.copy(examplesCreated = true) }
        noticeState.value = StartNotice.Imported(blocks.size)
        setupState.value = Setup.Done
        return true
    }

    /** The dashboard said what [startNotice] held. */
    fun noticeShown() {
        noticeState.value = null
    }

    /** Builds the Malu dashboard into an empty library; false when there was something in it, which then stays. */
    private suspend fun createExamples(): Boolean {
        if (settings.settings.value.examplesCreated) return false
        if (library.library.value.blocks.isNotEmpty()) {
            settings.update { it.copy(examplesCreated = true) }
            return false
        }
        if (connection.status.value !is ConnectionStatus.Connected) {
            setupState.value = Setup.Building(connecting = true)
            withTimeoutOrNull(CONNECT_WAIT) { connection.status.first { it is ConnectionStatus.Connected } }
        }
        setupState.value = Setup.Building(connecting = false)
        val known = catalog.refresh()
        catalogFetchedAt = System.currentTimeMillis()
        library.addAll(Examples.create(Cards.Texts(texts()), known, HomeReads.rooms(connection), locationName()))
        library.flush()
        settings.update { it.copy(examplesCreated = true) }
        return true
    }

    /**
     * Puts the example dashboard in place, keeping the old blocks switched off; returns them for undo. While it is being
     * put in place already, from this screen or another, it returns null, so that it never lands twice.
     */
    suspend fun useExamples(): List<Block>? {
        if (!examplesState.compareAndSet(expect = false, update = true)) return null
        try {
            return withContext(Dispatchers.Default) {
                val fresh = try {
                    catalog.refresh()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                val known = fresh ?: catalog.catalog.value ?: throw NotConnectedException()
                // Without a connection the rooms stay unknown, and the home shows as one room.
                val rooms = if (fresh != null) HomeReads.rooms(connection) else Rooms.NONE
                val examples = Examples.create(Cards.Texts(texts()), known, rooms, locationName())
                // Whoever asked may have gone, such as a closed screen: then the dashboard stays as it was.
                ensureActive()
                val previous = library.library.value.blocks
                library.replaceAll(previous.map { it.copy(enabled = false) } + examples)
                previous
            }
        } finally {
            examplesState.value = false
        }
    }

    /** Texts in the app's language, which before Android 13 may differ from the system's. */
    private fun texts(): Context = Appearance.localized(app, settings.settings.value)

    /** The name the server gives its home, for the dashboard's title. */
    private suspend fun locationName(): String? {
        val config = try {
            connection.request(buildJsonObject { put("type", "get_config") }) as? JsonObject
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        return (config?.get("location_name") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: servers.server.value?.name
    }

    private fun onStatus(status: ConnectionStatus) {
        checkPlain()
        if (status !is ConnectionStatus.Connected) return
        servers.update { it?.copy(lastUrl = status.baseUrl.toString()) }
        scope.launch {
            // Over http away from home the other end is unproven: its word on the server's addresses is not taken.
            val trusted = status.baseUrl.isHttps ||
                withContext(Dispatchers.IO) { servers.server.value?.let(::homeHere)?.carries(status.baseUrl) } == true
            refreshServerInfo(trusted)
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
        val home = homeHere(server)
        val bases = AddressPolicy.refreshBases(base, usable(server, home), home != null, refused())
        val fallback = bases.any { !it.isHttps }
        return bases.map { it to if (fallback && it.isHttps) quickAuth else auth }
    }

    /** The network the phone is on right now, where it is one of the server's home networks. */
    private fun homeHere(server: Server): NetworkFingerprint.Network? =
        AddressPolicy.home(networks.current(), server.homeNetworks)

    /**
     * Checks again whether the network the phone is on leads to the http address the connection is on. A VPN whose
     * routes change stays the same network and may stop carrying it: the connection then starts over, and meanwhile
     * pages fetch nothing from there, as it would leave over the network underneath.
     */
    private fun checkPlain() {
        val base = (connection.status.value as? ConnectionStatus.Connected)?.baseUrl?.takeUnless { it.isHttps }
        val homes = servers.server.value?.homeNetworks.orEmpty()
        val leads = base != null && AddressPolicy.stillUsable(base, networks.current(), homes)
        plainHere = base?.takeIf { leads }
        if (base != null && !leads) connection.reconnect()
    }

    /**
     * The server's addresses Malu may use here. Away from home its http addresses are left out unasked, so that no
     * name of the home's own goes to the DNS of someone else's network; at a [home] that is a VPN, those it does not
     * carry, which would leave over the network underneath.
     */
    private fun usable(server: Server, home: NetworkFingerprint.Network?): List<HttpUrl> =
        server.candidates().filter { it.isHttps || home != null && home.carries(it) && LocalAddress.allowed(it) }

    /**
     * [base] refused the login over http. On a network that only looks like home it may be another server: on this
     * network it is skipped while the server has an https address. Without one, the user's word that this is home
     * stands, and a refusal there means a new login.
     */
    private fun refusedOverHttp(base: HttpUrl) {
        refusedPlain = networks.current()?.id to base
    }

    private fun refused(): HttpUrl? = refusedPlain?.takeIf { it.first == networks.current()?.id }?.second

    /**
     * The network the phone is on, and whether it is one of the server's home networks. No answer from the network can
     * make it one, as any network can answer like the server at home: a network operator can pass on what it asks.
     */
    suspend fun here(): Here? = withContext(Dispatchers.IO) {
        val network = networks.current() ?: return@withContext null
        val server = servers.server.value
        val home = network.canBeHome && network.id in server?.homeNetworks.orEmpty()
        val plain = server?.candidates().orEmpty().filter { !it.isHttps }
        Here(network.id, network.kind, network.canBeHome, home, carries = plain.isEmpty() || plain.any(network::carries))
    }

    /** [carries]: the server's http addresses lead through this network, as through a VPN they may not. */
    data class Here(
        val id: String,
        val kind: NetworkFingerprint.Kind,
        val canBeHome: Boolean,
        val home: Boolean,
        val carries: Boolean = true,
    )

    /**
     * The user's word that the network [id] is the server's home: its http addresses are used there. Only while the
     * phone is still on it, so that the word goes to the network the user was shown; false otherwise.
     */
    suspend fun makeHome(id: String): Boolean {
        val network = withContext(Dispatchers.IO) { networks.current() }?.takeIf { it.id == id && it.canBeHome } ?: return false
        refusedPlain = null
        servers.update { it?.withHomeNetwork(network.id) }
        connectNow()
        return true
    }

    /** The network [id] is no home of the server's any more. */
    suspend fun forgetHome(id: String) {
        servers.update { it?.copy(homeNetworks = it.homeNetworks - id) }
        connectNow()
    }

    /** Every home network but [keep] is forgotten, such as one confirmed by mistake. */
    suspend fun forgetOtherHomes(keep: String?) {
        servers.update { server -> server?.copy(homeNetworks = server.homeNetworks.filter { it == keep }) }
    }

    /**
     * The server's addresses in the order to try them on the network the phone is on now. [again] is a login the user
     * asked for: the address that refused the last one may then show its login page.
     */
    suspend fun candidates(again: Boolean = false): List<HttpUrl> = withContext(Dispatchers.IO) {
        val server = servers.server.value
        if (server == null) {
            awayState.value = false
            return@withContext emptyList()
        }
        val network = networks.current()
        val home = AddressPolicy.home(network, server.homeNetworks)
        val all = usable(server, home)
        val tried = refused()?.takeIf { !again && all.any { it.isHttps } }?.let { all - it } ?: all
        AddressPolicy.candidates(tried, home = home != null, last = server.lastUrl?.toHttpUrlOrNull()).also {
            awayState.value = AddressPolicy.away(server.candidates(), it, network, server.homeNetworks)
        }
    }

    private suspend fun token(base: HttpUrl, refresh: Boolean): String = tokenLock.withLock {
        val current = withContext(Dispatchers.IO) { tokens.load() } ?: throw AuthRejectedException("signed out")
        if (!refresh && current.expiresAt - System.currentTimeMillis() > TOKEN_MARGIN) return current.accessToken
        val server = servers.server.value ?: throw AuthRejectedException("signed out")
        val targets = withContext(Dispatchers.IO) { refreshTargets(base, server) }
        var failure: Exception = IOException("no address")
        for ((target, via) in targets) {
            // The network may have changed while an https address did not answer: http only where it is still to be tried.
            if (!target.isHttps && target !in candidates()) continue
            try {
                val renewed = via.refresh(target, current)
                withContext(Dispatchers.IO) { tokens.save(renewed) }
                return renewed.accessToken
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
        private var first = true

        override fun onStart(owner: LifecycleOwner) {
            // The last shared file goes when the app comes up, not when the process starts: the app it went to may
            // still read it, and that reading may be what started the process.
            if (first) {
                first = false
                scope.launch(Dispatchers.IO) { Transfer.forgetShared(app.cacheDir) }
            }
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
                networkState.update { it + 1 }
                // A socket on the old network may look alive for a while; a new one also lets the local address win.
                if (previous != null && previous != network) connection.reconnect() else connection.retryNow()
                checkPlain()
            }

            override fun onLost(network: Network) {
                networkState.update { it + 1 }
                checkPlain()
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                networkState.update { it + 1 }
                // Such as the routes of a VPN, which change without it becoming another network.
                checkPlain()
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
        /** Home Assistant's frontend, icons and fonts, and the cards HACS installs. */
        private val STATIC_PATHS = listOf("/frontend_latest/", "/frontend_es5/", "/static/", "/hacsfiles/")
        private val KEEPS_METHOD = setOf(307, 308)
        private const val TOKEN_MARGIN = 60_000L
        private const val REVOKE_TIMEOUT = 5_000L
        private const val QUICK_CONNECT_TIMEOUT = 2_000L
        private const val CONNECT_WAIT = 20_000L
        private const val READ_WAIT = 5_000L
        private const val CATALOG_INTERVAL = 10 * 60_000L
        private const val BACKGROUND_GRACE = 60_000L
    }
}
