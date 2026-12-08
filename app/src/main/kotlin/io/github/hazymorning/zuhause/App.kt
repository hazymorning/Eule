package io.github.hazymorning.zuhause

import android.app.Application
import android.os.SystemClock
import io.github.hazymorning.zuhause.connect.Connect
import io.github.hazymorning.zuhause.connect.announcements
import io.github.hazymorning.zuhause.connect.isLocalNetworkAllowed
import io.github.hazymorning.zuhause.connect.routes
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.edit.EditMode
import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.feature.Stored
import io.github.hazymorning.zuhause.haclient.Announcement
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.HomeAssistantClient
import io.github.hazymorning.zuhause.haclient.Reading
import io.github.hazymorning.zuhause.haclient.Revocation
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.haclient.Routes
import io.github.hazymorning.zuhause.haclient.SignIn
import io.github.hazymorning.zuhause.haclient.canChangeRooms
import io.github.hazymorning.zuhause.haclient.hasSameStructure
import io.github.hazymorning.zuhause.haclient.history
import io.github.hazymorning.zuhause.haclient.routed
import io.github.hazymorning.zuhause.haclient.setRoomPicture
import io.github.hazymorning.zuhause.haclient.storePicture
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.RERANK_BACKGROUND_MINUTES
import io.github.hazymorning.zuhause.layout.SelfSetup
import io.github.hazymorning.zuhause.layout.SetupInput
import io.github.hazymorning.zuhause.layout.counted
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.media.Covers
import io.github.hazymorning.zuhause.room.OwnPictures
import io.github.hazymorning.zuhause.room.RoomPictures
import io.github.hazymorning.zuhause.room.preload
import io.github.hazymorning.zuhause.shortcut.LauncherShortcuts
import io.github.hazymorning.zuhause.shortcut.Shortcuts
import io.github.hazymorning.zuhause.update.Update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.KSerializer
import java.io.File
import java.time.Instant
import kotlin.reflect.KClass
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The one holder of what more than one screen reads, and the one reader of the client. Every change of [state] runs
 * through [reduce] on the main thread; self-setup runs off it and comes back through the same funnel. The app's blocks
 * know it as their [Host].
 */
@Suppress("InjectDispatcher") // The application is where work is put on its dispatcher.
class App :
    Application(),
    Host {
    private val mutableState = MutableStateFlow(AppState())
    override val state: StateFlow<AppState> = mutableState.asStateFlow()
    override val scope: CoroutineScope = MainScope()

    @Suppress("NonBooleanPropertyPrefixedWithIs") // Named after the client input it is.
    private val isStarted = MutableStateFlow(false)
    private val localNetworkAllowed = MutableStateFlow(false)
    private val discoveryDue = MutableStateFlow(false)

    @Suppress("NonBooleanPropertyPrefixedWithIs") // Named after the input it is, like isStarted.
    private val isConnectShown = MutableStateFlow(false)

    private val routes by lazy {
        routes().stateIn(scope, SharingStarted.Eagerly, Routes(local = null, internet = null))
    }
    private val generationDue = MutableStateFlow<Pair<Home, SetupInput>?>(null)
    private val encryption = Encryption()
    private val homeStore by lazy { homeStoreIn(filesDir) }
    private val layoutChangeStore by lazy { layoutChangeStoreIn(filesDir) }
    private val useStore by lazy { useStoreIn(filesDir) }
    private val signInStore by lazy { signInStoreIn(noBackupFilesDir, encryption) }
    private val revocationStore by lazy { revocationStoreIn(noBackupFilesDir, encryption) }

    /** Built first in [onCreate]: its receiver can wake a fresh process, and it reads no restored file. */
    val update: Update by lazy { Update(this, scope, isStarted) }

    @Suppress("LateinitUsage") // It is built on the last known state, which is read after onCreate returns.
    override lateinit var client: HomeAssistantClient
        private set

    // What the blocks keep for as long as the app runs, by its type.
    private val keptByBlocks = mutableMapOf<KClass<*>, Any>()

    /** The area pictures of the rooms; read only once the state is restored. */
    val roomPictures: RoomPictures by lazy {
        RoomPictures(directory = File(filesDir, "pictures"), image = { path -> client.image(path) }, scope = scope)
    }

    /** The room pictures the user chose on the phone. */
    val ownPictures: OwnPictures by lazy { OwnPictures(File(filesDir, "own-pictures")) }

    /**
     * Edit mode, kept for as long as the app runs, with what it began with; a restart ends it, and what changed in it
     * stays.
     */
    val editMode: EditMode = EditMode()

    /** A camera's current still, or null when it does not load. */
    val still: suspend (ControlId) -> ByteArray? = { control -> client.still(control) }

    /** The launcher's shortcuts to the home, offered and run once the state is restored. */
    val shortcuts: Shortcuts by lazy {
        Shortcuts(
            launcher = LauncherShortcuts(this),
            state = state,
            started = isStarted,
            locale = { resources.configuration.locales[0] },
            send = { command, subjects -> send(command, subjects) },
        )
    }

    /** What a control measured since a time, or null when its history does not load. */
    val history: suspend (ControlId, Instant) -> List<Reading>? = { control, since -> client.history(control, since) }

    /** The players' covers, as the home serves them. */
    val covers: Covers = Covers(fetch = { path -> client.image(path) })

    /** Whether the signed-in user may change the home's rooms, such as their pictures; null when it cannot be asked. */
    suspend fun canChangeRooms(): Boolean? = client.canChangeRooms()

    /**
     * Makes [jpeg] [room]'s picture for everyone in the home through Home Assistant: into its image store, kept here
     * at once, then named by the room. Returns once the home shows it, so that nothing else shows between; false when
     * Home Assistant did not take it.
     */
    suspend fun shareRoomPicture(room: RoomId, jpeg: ByteArray): Boolean {
        val stored = client.storePicture(jpeg) ?: return false
        roomPictures.adopt(room, stored.image, jpeg)
        if (!client.setRoomPicture(room, stored)) return false
        withTimeoutOrNull(SHARED_PICTURE_WAIT) {
            client.home.first { home -> home?.rooms?.find { it.id == room }?.image == stored.image }
        }
        return true
    }

    /** Takes [room]'s picture away for everyone in the home; false when Home Assistant did not. */
    suspend fun removeSharedRoomPicture(room: RoomId): Boolean = client.setRoomPicture(room, picture = null)

    /** Sign-in and connection; read only once the state is restored. */
    val connect: Connect by lazy {
        Connect(
            servers = client.servers,
            routes = routes,
            localNetworkAllowed = localNetworkAllowed,
            shown = isConnectShown,
            check = client::check,
            requestFor = { server -> client.signInRequest(server) },
            requestAt = { address -> client.signInRequest(address) },
            completeSignIn = client::completeSignIn,
            scope = scope,
        )
    }

    private var words: SetupWords? = null
    private var stoppedAt: Long? = null
    private var isRerankDue = false

    override fun onCreate() {
        super.onCreate()
        update
        localNetworkAllowed.value = isLocalNetworkAllowed()
        val announcements = announcements(due = discoveryDue, scope = scope)
        scope.launch { generateWhenDue() }
        scope.launch { restore(announcements) }
    }

    /** MainActivity is started: the client connects, and after a long absence the use is re-ranked. */
    fun start() {
        isStarted.value = true
        localNetworkAllowed.value = isLocalNetworkAllowed()
        val stopped = stoppedAt ?: return
        stoppedAt = null
        if ((SystemClock.elapsedRealtime() - stopped).milliseconds < RERANK_BACKGROUND_MINUTES.minutes) return
        if (state.value.generated == null) {
            isRerankDue = true
        } else {
            reduce { it.reranked(Instant.now()).copy(isReranking = true) }
            if (generationDue.value == null) reduce { it.copy(isReranking = false) }
        }
    }

    /**
     * MainActivity is stopped: the client closes after its grace, and the states seen last are stored now while they
     * are live; otherwise the home writer stored them when the connection was lost.
     */
    fun stop() {
        isStarted.value = false
        stoppedAt = SystemClock.elapsedRealtime()
        val isLive = state.value.isSignedIn && state.value.connection == Connection.Connected
        if (isLive) client.lastKnown()?.let { scope.launch { withContext(NonCancellable) { homeStore.write(it) } } }
    }

    /** Loads the home afresh, as a pull on Home asks; returns once it has loaded, or once that takes too long. */
    suspend fun refresh() {
        if (::client.isInitialized) client.refresh()
    }

    /**
     * Sends [command], what it asks of a bundle of players to the member that takes it, and shows its expectation in
     * the next frame. [subjects] are the card and the room it is shown in, or the room alone; a command that is part
     * of a gesture still under way is no use of its own.
     */
    fun send(command: Command, subjects: List<LayoutKey>, isUse: Boolean = true) {
        client.send(state.value.home?.routed(command) ?: command)
        reduce { current ->
            val sent = current.withHome(client.home.value)
            if (isUse) sent.copy(use = sent.use.counted(subjects, Instant.now())) else sent
        }
    }

    /** Forgets the server, its changes and use at once; the client revokes the sign-in now or later. */
    fun signOut() {
        reduce { it.signedOut() }
        client.signOut()
    }

    override fun change(step: List<LayoutChange>) {
        reduce { state -> state.generated?.let { state.copy(changes = state.changes.with(step, it)) } ?: state }
    }

    // A block's files lie apart from the app's own, so that no name of a block's can stand for one of them.
    override fun <T : Any> stored(name: String, serializer: KSerializer<T>): Stored<T> =
        Store(File(File(filesDir, "blocks"), "$name.json"), serializer)

    override fun <T : Any> kept(type: KClass<T>, make: () -> T): T = type.java.cast(keptByBlocks.getOrPut(type, make))

    internal fun reduce(transform: (AppState) -> AppState) {
        val old = mutableState.value
        var new = transform(old)
        // A change of the way the blocks show the home, by an undo or a reset too, shows the client's home anew.
        val isReshown =
            new.changes !== old.changes && features.views(new.changes.changes) != features.views(old.changes.changes)
        if (isReshown && ::client.isInitialized) new = new.withHome(client.home.value)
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
    // and the latest one due runs next. A layout that is to be re-ranked at once is never drawn.
    private suspend fun generateWhenDue() {
        generationDue.filterNotNull().collect { due ->
            val (home, input) = due
            val result = withContext(Dispatchers.Default) { SelfSetup.generate(home, input) }
            generationDue.compareAndSet(due, null)
            reduce { it.generated(result, home, input).copy(isReranking = it.isReranking || isRerankDue) }
            if (isRerankDue && state.value.generated === result) {
                isRerankDue = false
                reduce { it.reranked(Instant.now()) }
            }
            if (generationDue.value == null) reduce { it.copy(isReranking = false) }
        }
    }

    // The unencrypted files and the layout they give come first and release the first frame; the sign-in is
    // decrypted meanwhile and handed to the client after. Nothing reduces before this does.
    private suspend fun restore(announcements: StateFlow<List<Announcement>>) =
        coroutineScope {
            val decrypted =
                async {
                    readSignIn(
                        signInStore = signInStore,
                        revocationStore = revocationStore,
                        encryption = encryption,
                        isStarted = isStarted,
                    )
                }
            try {
                val record = async { homeStore.read() }
                val changes = async { layoutChangeStore.read() }
                val use = async { useStore.read() }
                val signedIn = async(Dispatchers.IO) { signInStore.exists() }
                val pictures = async { roomPictures.restore() }
                val setupWords = withContext(Dispatchers.IO) { setupWords() }.also { words = it }
                // Building the client sets up TLS, which loads the certificate stores.
                client =
                    withContext(Dispatchers.Default) {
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
                    }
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
                pictures.await()
                reduce { ready }
                // Home's rooms come with their pictures in the first frame, as far as the splash screen may wait.
                withTimeoutOrNull(Timing.startPictures) {
                    roomPictures.preload(homeUiState(state.value).rooms, ownPictures)
                }
            } finally {
                reduce { it.copy(isRestored = true) }
            }
            follow()
            restoreSignIn(decrypted.await())
        }

    private fun restoreSignIn(restored: Pair<SignIn?, List<Revocation>>) {
        client.restore(signIn = restored.first, revocations = restored.second)
        scope.launch {
            client.signIn.collect { signIn ->
                reduce { it.withSignIn(signIn).withHome(client.home.value) }
                if (signIn != null && state.value.generated == null) isRerankDue = true
            }
        }
        scope.persistSignIn(
            client = client,
            restored = restored,
            signInStore = signInStore,
            revocationStore = revocationStore,
            encryption = encryption,
        )
    }

    // The writers, and the collectors, each reducing on the main thread. The room pictures are stored for the rooms of
    // the home shown, and again once it is live, because a picture can be fetched only then.
    private fun follow() {
        scope.persist(state, layoutChangeStore) { it.changes }
        scope.persist(state, useStore) { it.use }
        scope.persistHome(state, homeStore, client::lastKnown)
        scope.launch {
            state
                .filter { it.isRestored }
                .map { it.home?.rooms to (it.connection == Connection.Connected) }
                .distinctUntilChanged()
                .collect { (rooms) -> if (rooms != null) roomPictures.store(rooms) }
        }
        scope.collectClient(client, isStarted, ::reduce)
        shortcuts.follow(scope)
        // Connect shows the servers on the network, never without the permission to look for them.
        val connectLooks = combine(flow = isConnectShown, flow2 = localNetworkAllowed, transform = Boolean::and)
        scope.launch {
            combine(flow = client.discoveryDue, flow2 = connectLooks, transform = Boolean::or).collect {
                discoveryDue.value = it
            }
        }
    }
}

// How long sharing a room picture waits for the home to show it; a picture that comes later shows then.
private val SHARED_PICTURE_WAIT = 5.seconds
