package io.github.hazymorning.zuhause

import android.app.Application
import android.os.SystemClock
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.backdrop.BackdropImages
import io.github.hazymorning.zuhause.connect.discovery
import io.github.hazymorning.zuhause.connect.isDiscoveryDue
import io.github.hazymorning.zuhause.connect.isLocalNetworkAllowed
import io.github.hazymorning.zuhause.connect.routes
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.haclient.Announcement
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.HomeAssistantClient
import io.github.hazymorning.zuhause.haclient.Routes
import io.github.hazymorning.zuhause.haclient.hasSameStructure
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.RERANK_BACKGROUND_MINUTES
import io.github.hazymorning.zuhause.layout.SelfSetup
import io.github.hazymorning.zuhause.layout.SetupInput
import io.github.hazymorning.zuhause.layout.counted
import io.github.hazymorning.zuhause.layout.undone
import io.github.hazymorning.zuhause.layout.with
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/**
 * The one holder of what more than one screen reads, and the one reader of the client. Every change of [state] runs
 * through [reduce] on the main thread; self-setup runs off it and comes back through the same funnel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("InjectDispatcher") // The application is where work is put on its dispatcher.
class App : Application() {
    private val mutableState = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = mutableState.asStateFlow()
    private val scope = MainScope()

    @Suppress("NonBooleanPropertyPrefixedWithIs") // Named after the client input it is.
    private val isStarted = MutableStateFlow(false)
    private val localNetworkAllowed = MutableStateFlow(false)
    private val generationDue = MutableStateFlow<Pair<Home, SetupInput>?>(null)
    private val encryption = Encryption()
    private val homeStore by lazy { homeStoreIn(filesDir) }
    private val layoutChangeStore by lazy { layoutChangeStoreIn(filesDir) }
    private val useStore by lazy { useStoreIn(filesDir) }
    private val signInStore by lazy { signInStoreIn(noBackupFilesDir, encryption) }
    private val revocationStore by lazy { revocationStoreIn(noBackupFilesDir, encryption) }

    @Suppress("LateinitUsage") // It is built on the last known state, which is read after onCreate returns.
    private lateinit var client: HomeAssistantClient

    /** The backdrop images of the rooms; read only once the state is restored. */
    val backdropImages: BackdropImages by lazy {
        BackdropImages(
            directory = File(filesDir, "backdrops"),
            image = { path -> client.image(path) },
            windowPixels = resources.displayMetrics.run { IntSize(width = widthPixels, height = heightPixels) },
            density = Density(this),
            scope = scope,
        )
    }

    private var words: SetupWords? = null
    private var stoppedAt: Long? = null
    private var isRerankDue = false

    override fun onCreate() {
        super.onCreate()
        localNetworkAllowed.value = isLocalNetworkAllowed()
        val routes = routes().stateIn(scope, SharingStarted.Eagerly, Routes(local = null, internet = null))
        val discoveryDue =
            combine(
                flow = isStarted,
                flow2 = localNetworkAllowed,
                flow3 = routes,
                flow4 = state.map { it.connection },
                transform = ::isDiscoveryDue,
            )
        // Its last list stays while it pauses.
        val announcements =
            discoveryDue
                .distinctUntilChanged()
                .flatMapLatest { isDue -> if (isDue) discovery() else emptyFlow() }
                .stateIn(scope, SharingStarted.Eagerly, emptyList())
        scope.launch { generateWhenDue() }
        scope.launch { restore(routes, announcements) }
    }

    /** MainActivity is started: the client connects, and after a long absence the use is re-ranked. */
    fun start() {
        isStarted.value = true
        localNetworkAllowed.value = isLocalNetworkAllowed()
        val stopped = stoppedAt ?: return
        stoppedAt = null
        if ((SystemClock.elapsedRealtime() - stopped).milliseconds < RERANK_BACKGROUND_MINUTES.minutes) return
        if (state.value.generated == null) isRerankDue = true else reduce { it.reranked(Instant.now()) }
    }

    /** MainActivity is stopped: the client closes after its grace, and the states seen last are stored now. */
    fun stop() {
        isStarted.value = false
        stoppedAt = SystemClock.elapsedRealtime()
        val record = if (state.value.isRestored && state.value.isSignedIn) client.lastKnown() else null
        if (record != null) scope.launch { withContext(NonCancellable) { homeStore.write(record) } }
    }

    /**
     * Sends [command] and shows its expectation in the next frame. [subjects] are the card and the room it is shown
     * in, or the room alone; a command that is part of a gesture still under way is no use of its own.
     */
    fun send(command: Command, subjects: List<LayoutKey>, isUse: Boolean = true) {
        client.send(command)
        reduce { current ->
            val sent = current.withHome(client.home.value)
            if (isUse) sent.copy(use = sent.use.counted(subjects, Instant.now())) else sent
        }
    }

    /** Records one edit step, undone as one. */
    fun change(step: List<LayoutChange>) {
        reduce { current ->
            val generated = current.generated
            if (generated == null) current else current.copy(changes = current.changes.with(step, generated))
        }
    }

    fun undo() {
        reduce { it.copy(changes = it.changes.undone()) }
    }

    /** Forgets the server, its changes and use at once; the client revokes the sign-in now or later. */
    fun signOut() {
        reduce { it.signedOut() }
        client.signOut()
    }

    private fun reduce(transform: (AppState) -> AppState) {
        val old = mutableState.value
        var new = transform(old)
        words?.let { new = new.withSetupInput(old, it) }
        if (new.generated !== old.generated || new.changes !== old.changes) {
            new = new.copy(layout = new.generated?.with(new.changes.changes))
        }
        mutableState.value = new
        val home = new.home
        val input = new.setupInput
        val isNew = home != null && input != null && (!home.hasSameStructure(old.home) || input != old.setupInput)
        if (isNew && new.generated === old.generated) generationDue.value = home to input
    }

    // Self-setup for a structure or input not generated yet; a result that is out of date when it is done is dropped,
    // and the latest one due runs next.
    private suspend fun generateWhenDue() {
        generationDue.filterNotNull().collect { (home, input) ->
            val result = withContext(Dispatchers.Default) { SelfSetup.generate(home, input) }
            reduce { it.generated(result, home, input) }
            if (isRerankDue && state.value.generated === result) {
                isRerankDue = false
                reduce { it.reranked(Instant.now()) }
            }
        }
    }

    // The unencrypted files and the layout they give come first and release the first frame; the sign-in is
    // decrypted meanwhile and handed to the client after. Nothing reduces before this does.
    private suspend fun restore(routes: StateFlow<Routes>, announcements: StateFlow<List<Announcement>>) =
        coroutineScope {
            val decrypted = async { readSignIn(signInStore, revocationStore, encryption) }
            try {
                val record = async { homeStore.read() }
                val changes = async { layoutChangeStore.read() }
                val use = async { useStore.read() }
                val signedIn = async(Dispatchers.IO) { signInStore.exists() }
                val backdrops = async { backdropImages.restore() }
                val setupWords = withContext(Dispatchers.IO) { setupWords() }
                words = setupWords
                client =
                    HomeAssistantClient(
                        lastKnown = record.await(),
                        routes = routes,
                        announcements = announcements,
                        localNetworkAllowed = localNetworkAllowed,
                        isStarted = isStarted,
                        packageName = packageName,
                        errorDuration = Timing.errorDwell,
                        scope = scope + Dispatchers.Default,
                    )
                val restored =
                    AppState().restored(
                        home = client.home.value,
                        isSignedIn = signedIn.await(),
                        changes = changes.await(),
                        use = use.await(),
                        lastKnownAt = record.await()?.savedAt,
                    )
                val withInput = restored.withSetupInput(old = AppState(), words = setupWords)
                val ready = withContext(Dispatchers.Default) { withInput.generatedAtStart(Instant.now()) }
                isRerankDue = ready.generated == null
                backdrops.await()
                reduce { ready.copy(backdrops = backdropImages.state.value.records) }
            } finally {
                reduce { it.copy(isRestored = true) }
            }
            follow()
            scope.persist(state, layoutChangeStore) { it.changes }
            scope.persist(state, useStore) { it.use }
            scope.persistHome(state, homeStore, client::lastKnown)
            val (signIn, revocations) = decrypted.await()
            client.restore(signIn, revocations)
            scope.launch {
                client.signIn.collect { signIn ->
                    reduce { it.withSignIn(signIn).withHome(client.home.value) }
                    if (signIn != null && state.value.generated == null) isRerankDue = true
                }
            }
            scope.persistSignIn(
                client = client,
                signInStore = signInStore,
                revocationStore = revocationStore,
                encryption = encryption,
            )
        }

    // Each collector reduces on the main thread; the backdrop images are prepared for the rooms of the home shown,
    // and again once it is live, because a picture can be fetched only then.
    private fun follow() {
        scope.launch {
            backdropImages.state.map { it.records }.distinctUntilChanged().collect { records ->
                reduce { it.copy(backdrops = records) }
            }
        }
        scope.launch {
            state
                .filter { it.isRestored }
                .map { Triple(it.home?.rooms, it.changes, it.connection == Connection.Connected) }
                .distinctUntilChanged()
                .collect { (rooms, changes) -> if (rooms != null) backdropImages.prepare(rooms, changes) }
        }
        scope.launch { client.home.collect { home -> reduce { it.withHome(home) } } }
        scope.launch {
            client.connection.collect { connection ->
                reduce { it.withConnection(connection, System.currentTimeMillis()) }
            }
        }
        scope.launch { client.activeAddress.collect { address -> reduce { it.copy(activeAddress = address) } } }
        scope.launch { client.homeOnlyAway.collect { away -> reduce { it.copy(homeOnlyAway = away) } } }
        scope.launch {
            client.connection.held(Timing.noticeDelay) { it != Connection.Connected }.collect { shown ->
                reduce { it.copy(isNoticeShown = shown) }
            }
        }
        scope.launch {
            client.connection.held(Timing.unreachableAfter) { it == Connection.Reconnecting }.collect { unreachable ->
                reduce { it.copy(isUnreachable = unreachable) }
            }
        }
    }
}

// True once [condition] has held for [duration], false at once when it stops.
@OptIn(ExperimentalCoroutinesApi::class)
private fun <T> Flow<T>.held(duration: Duration, condition: (T) -> Boolean): Flow<Boolean> =
    map(condition).distinctUntilChanged().transformLatest { holds ->
        if (holds) delay(duration)
        emit(holds)
    }
