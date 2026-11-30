# Architecture and state model, option 2: one app state, no state holders

Proposer 2 of 3. Angle: the smallest approach, with the fewest moving parts and the least code, that still meets every rule of the brief.

## Summary

One immutable `AppState` value describes everything the app knows: sign-in presence, the home (last known, then live), the layout changes, the use counts, the derived layout, pending commands, errors and the connection. It lives in one `MutableStateFlow` owned by `App`, the Application class. It changes only through pure functions `AppState -> AppState`, applied on the main thread. `:ha-client` reduces the WebSocket protocol into whole `Home` values. The app copies each one in and reconciles its pending commands against it. Each screen derives its `<Screen>UiState` with one pure function and gets plain values and `on<Verb>` lambdas. There is no ViewModel, no repository or use-case layer, no DI framework and no event bus. The one dependency the stack does not already bring is the WebSocket and HTTP library inside `:ha-client`.

The five patterns, one per concern:

| Concern | The one pattern |
|---|---|
| State | `App.state: StateFlow<AppState>`, changed only by pure reducer functions through `App.reduce`. A composable keeps only what nothing else touches (scroll position, drag offset, open sheet, edit mode, typed text) in `rememberSaveable`. |
| Navigation | One Navigation 3 back stack from `rememberNavBackStack`, in the one file `AppNavigation.kt`. It changes by `add`, `removeLast` and one `setAll`. |
| Errors | Errors are values in `AppState`, attached to what they concern, shown in place and cleared by the next attempt or a timer. Exceptions never cross a module boundary. |
| Persistence | `Store<T>`: one value of one type as one JSON file, read once at start and written whole and atomically, off the main thread. |
| Wiring | Manual constructor wiring in `App.onCreate`. Only `MainActivity` and `AppNavigation` read `App`, and composables below them get values and lambdas. |

## 1. Data flow at a glance

```
            ┌──────────────── :ha-client (pure Kotlin) ────────────────┐
WebSocket ─►│ decode frames ─► raw entity map ─► map ─► Home (StateFlow)│──┐
            │ registries refetched on *_registry_updated               │  │ home, connection
            │ Connection (StateFlow), run(command): CommandError?      │  │
            └───────────────────────────────────────────────────────────┘  ▼
 files ──restore──►  App.reduce { pure AppState -> AppState } ◄── run / change / reset / signIn …
                          │   (main thread; layout recomputed here when its inputs changed)
                          ▼
                MutableStateFlow<AppState>  ──► Store writers (throttled, atomic)
                          │
           AppNavigation: collectUiState(::homeUiState) etc.
                          ▼
     HomeScreen(ui: HomeUiState, onRun, onChange, onOpenRoom …)  ── taps ──► App verbs
```

## 2. Types

### 2.1 What `:app` holds (root package, `AppState.kt`)

```kotlin
data class AppState(
    val isRestored: Boolean = false,                 // stored files have been read
    val isSignedIn: Boolean = false,                 // tokens never enter AppState
    val home: Home? = null,                          // last known state, then live
    val connection: Connection = Connection.Reconnecting,
    val changes: List<LayoutChange> = emptyList(),
    val useCounts: Map<ControlId, Int> = emptyMap(), // counted live, persisted
    val useCountsAtStart: Map<ControlId, Int> = emptyMap(), // what self-setup ranks by
    val layout: HomeLayout? = null,                  // always SelfSetup(home, changes, useCountsAtStart)
    val pending: Map<ControlId, PendingCommand> = emptyMap(),
    val errors: Map<ControlId, ShownError> = emptyMap(),
    val nextSeq: Int = 1,
    val found: List<Server> = emptyList(),           // discovery results while Connect is shown
    val signInError: SignInError? = null,
    val update: UpdateState? = null,                 // owned by the update decision
)

data class PendingCommand(val command: Command, val seq: Int, val sentAt: Long, val before: ControlState)
data class ShownError(val error: CommandError, val since: Long)
```

`useCountsAtStart` is a snapshot taken whenever the app comes to the foreground. Favourites "fill from use", but they must not reorder under the finger at every tap. Self-setup therefore ranks by the snapshot, while every tap still counts in `useCounts`.

### 2.2 What `:app` needs from `:ha-client` (contract for its owner)

```kotlin
public class HomeAssistantClient(signIn: SignIn /*, WebSocket and HTTP deps */) {
    public val home: StateFlow<Home?>             // null until the first complete load
    public val connection: StateFlow<Connection>  // Connected only once `home` reflects the live server
    public suspend fun connect()                  // runs the socket, reconnects by itself; returns only
                                                  // when Home Assistant rejects the refresh token
    public suspend fun run(command: Command): CommandError?  // null: accepted. Waits while Reconnecting.
    public fun networkChanged(isAvailable: Boolean)  // from the phone; Offline while false, retry at once on true
}

public sealed interface CommandError {
    public data class Refused(val reason: String?) : CommandError   // HA answered with an error
    public data object NoEffect : CommandError                      // accepted, state never followed
    public data object NotConnected : CommandError
}

// Pure command semantics, next to Command and ControlState:
public fun Command.appliedTo(state: ControlState): ControlState     // the optimistic projection
public fun Command.isReflectedIn(state: ControlState, before: ControlState): Boolean  // the real state shows it took effect
```

Requirements on `Home` that this option relies on. All are cheap for `:ha-client` and are listed so its owner can agree or object:

- **Structural sharing.** When a frame only changes states, the new `Home` reuses every other field instance, and the `states` map reuses the `ControlState` instances of unchanged controls. Change detection is then an identity check (`!==`). Compose skips unchanged cards by identity as well (section 3.9).
- **`@Serializable`.** The last known state is the `Home` itself, so there is no second record type.
- **Replace on reconnect.** The first `subscribe_entities` event after a (re)connect is a full snapshot. `:ha-client` replaces its map with it, as Home Assistant's own client library does (`processEvent(store, ev, replace)` with `replace = true` after `ready`, `lib/states.ts` lines 47–53 and 134–154).
- **Connected after load.** `connection` becomes `Connected` only after the registries have been refetched and the snapshot applied. "Connected" then means "the home on screen is live".
- **One writer of `connection`.** `:ha-client` alone sets it: `Reconnecting` whenever the socket is not up, including after `connect()` was cancelled, and `Offline` while `networkChanged(false)` holds. `App` never writes it, so it is never stale on return from background.

## 3. Mechanism per concern

### 3.1 Home Assistant connection

- **Lifecycle.** The socket is open while `MainActivity` is started. `onStart` calls `App.start()`. `onStop` calls `App.stop()` unless `isChangingConfigurations`, which the Activity reference describes as "often used in onStop() to determine whether the state needs to be cleaned up". Rotation therefore never closes the socket. I considered `ProcessLifecycleOwner` and rejected it: it adds `lifecycle-process` and an App Startup provider, and does the same job (its 700 ms delayed `ON_STOP` exists to survive configuration changes) for a single-activity app.
- **Connect sequence (inside `:ha-client`, verified against 2026.11.3):** `auth`; `supported_features {coalesce_messages: 1}`, so Home Assistant batches frames (`FEATURE_COALESCE_MESSAGES` in `websocket_api/const.py`, used by the writer in `http.py`); the four registry lists; `subscribe_events` for `area_registry_updated`, `floor_registry_updated`, `device_registry_updated` and `entity_registry_updated`; `subscribe_entities`; `weather/subscribe_forecast` per weather control (`daily` and `hourly`). All four registry events are in `SUBSCRIBE_ALLOWLIST`, so non-admin users can subscribe too (`auth/permissions/events.py`). On a registry event, refetch that list after a 500 ms debounce. That is exactly what the frontend does (`ws-entity_registry_display.ts`). The frontend also subscribes to these same four registries plus `subscribeEntities` on connect (`connection-mixin.ts` lines 269–332).
- **Liveness.** Send a `ping` every 30 s and reconnect if no `pong` arrives within 15 s, as the frontend does (`connection-mixin.ts` lines 372–385; `handle_ping` in `commands.py` line 779). Reconnect with backoff (1, 2, 4 … 30 s). `App` registers `ConnectivityManager.registerDefaultNetworkCallback` and forwards it as `client.networkChanged(…)`. `:ha-client` then reports `Offline` and retries at once when the network returns.
- **Backlog.** Home Assistant drops a client that reads too slowly: more than 4096 queued messages, or more than 1024 for 10 s (`websocket_api/const.py`). Reducing takes microseconds on the main thread, and `:ha-client` decodes on its own dispatcher, so the reader never waits for the UI.
- **Sign-in lost.** `client.connect()` returns when Home Assistant rejects the refresh token. `App` then clears the sign-in, `isSignedIn` becomes false, and navigation goes to Connect (3.6). The refresh grant returns only `access_token`, `expires_in` and `token_type`; the probe confirms it (`auth/__init__.py` lines 484–492). The stored refresh token therefore never changes and only the sign-in step writes `sign_in.json`.

### 3.2 Registries and live states

`:ha-client` owns the protocol state: the raw compressed entity map that diffs apply to (`messages.py`, `_state_diff_event`: `a`, `c` with `+`/`-`, `r`), plus the registry lists. After each frame it maps them to one new `Home`. Only that `Home`, in section 1 vocabulary, crosses the boundary. `App` collects two flows:

```kotlin
launch { client.home.filterNotNull().collect { home -> reduce { it.live(home) } } }
launch { client.connection.collect { c -> reduce { it.copy(connection = c) } } }
```

The app's own reducer for live data is a single function, because the protocol knowledge (diffs, replace on reconnect) stays where the glossary puts it. This departs from the seed, which reduces Home Assistant events in the app store. The seed would move the `a`/`c`/`r` semantics into `:app`, and the boundary rule forbids that.

### 3.3 Layout: generated plus changes

`App.reduce` is the single funnel for every state change. It recomputes the layout when, and only when, one of its inputs changed by identity:

```kotlin
private fun reduce(f: (AppState) -> AppState) {
    val old = mutableState.value
    var new = f(old)
    if (new.home?.structure !== old.home?.structure || new.changes !== old.changes ||
        new.useCountsAtStart !== old.useCountsAtStart
    ) new = new.copy(layout = new.home?.let { SelfSetup.layout(it, new.changes, new.useCountsAtStart) })
    mutableState.value = new
}
```

`home.structure` stands for "everything in `Home` except states". The `:ha-client` owner either exposes it as one value or `reduce` compares the few fields; the name goes through the glossary first. The layout therefore never lags the home. State ticks never rerun self-setup. Edits (`change`, `reset`) rerun it once.

```kotlin
fun change(change: LayoutChange) = reduce { it.copy(changes = it.changes + change) }   // :layout may fold
fun reset(room: RoomId?) = reduce { it.copy(changes = if (room == null) emptyList() else it.changes.withoutRoom(room)) }
```

New devices appear in place because only changes are stored. A registry event makes `:ha-client` emit a new structure, `reduce` reruns self-setup, and the card appears in its room. That covers acceptance 7.

### 3.4 Optimistic updates and reconciliation

The rules, all pure reducers in `AppState.kt`:

| When | Reducer | Effect |
|---|---|---|
| Tap | `sent(command, now)` | Counts a use and clears that control's error. If `connection == Offline`: no flip, error `NotConnected` at once. Otherwise a `PendingCommand` (with the real state `before`) for every target control; a newer command on the same control replaces the older one. |
| Any new `Home` | `live(home)` then `reconciled()` | A pending command ends silently once `isReflectedIn(real, before)`, or when the control turns `Unavailable` (the card then says so itself). Any other state change leaves it pending, so the card never flips back mid-flight. |
| `run` returns `Refused` | `refused(seq, reason, now)` | Pending ends and the error shows. The card shows the real state again with the reason. |
| `PendingTimeout` (5 s) after sending | `expired(seq, now)` | No-op if already reconciled. Otherwise pending ends with `NoEffect` (connected) or `NotConnected` (not connected). |
| `ErrorShown` after the oldest error | `errorsShownBefore(cutoff)` | Clears errors older than the display time (a `:design` duration token). |

Scenes and scripts have no lasting state. A scene's state is the time of its last activation (`scene/entity.py` lines 22–36), so for them `isReflectedIn` is "any change from `before`", and the projection shows the card as just run.

What a card shows is derived, never stored: `pending[id]?.command?.appliedTo(real) ?: real`. The status line counts from the same shown states, so "4 lights on" moves with the tap.

The verb in `App`:

```kotlin
fun run(command: Command) {
    val seq = state.value.nextSeq
    val sentAt = now()
    reduce { it.sent(command, sentAt) }
    if (state.value.pending.values.none { it.seq == seq }) return          // offline: error shown already
    scope.launch {
        val error = withTimeoutOrNull(PendingTimeout) { client?.run(command) }
        if (error is CommandError.Refused) return@launch reduce { it.refused(seq, error, now()) }
        delay(PendingTimeout - (now() - sentAt))
        reduce { it.expired(seq, now()) }
    }
}
```

One timer clears errors. It is armed when an error appears, not at the tap; the prototype caught that bug in my first draft:

```kotlin
scope.launch {
    state.map { s -> s.errors.values.minOfOrNull { it.since } }.distinctUntilChanged().collectLatest { first ->
        if (first != null) { delay(first + ErrorShown - now()); reduce { it.errorsShownBefore(now() - ErrorShown) } }
    }
}
```

Why these rules, from the probe on a private Home Assistant 2026.11.3 (`evidence/architecture-and-state/option-2/probe.log`):

| Case | Observed | Consequence |
|---|---|---|
| A `input_boolean.toggle` | State event and result in the same frame at 2.0 ms, event first | A pending command ends on the state, not on the result. |
| B light whose `turn_on` takes 1.5 s inside the call | Nothing for 1.5 s, then event, then result at 1505 ms | The tap must show at once. The timeout runs from sending, not from the result. |
| B2 light that confirms 0.8 s after the call returned | Result at 2 ms, state at 804 ms | A success result is not a confirmation, so it changes nothing. |
| C `light.turn_on` on a missing entity | `success: true`, no state ever. The server only logs "Referenced entities … are missing or not currently available" | Only the timeout catches it, so the card returns with `NoEffect`. |
| D invalid `service_data` | Error `invalid_format` at 1 ms | `Refused`, the card returns at once. |
| E unknown service | Error `not_found` with `translation_key` | `Refused`. The copy pass decides whether HA's message is shown. |
| H new connection | The first `subscribe_entities` event is a full `a` snapshot | Replace, never merge (the reconnect rule in 2.2). |

The source agrees: `call_service` runs with `blocking=True` and answers `{"context": …}` only after the handler returns (`commands.py` lines 326–344). `subscribe_entities` starts listening before it sends the snapshot, so nothing is missed (lines 502–504).

Prototype (`reducer_proto.py`, Python standing in for Kotlin, same shapes): 17 of 17 scenarios pass. They cover cases A to E from the probe, a slider burst (ten values 50 ms apart, echoed 120 ms later: the shown value never moves backwards), rounding (49 reported for a requested 50, within ±1), an unrelated event mid-flight, loss with the snapshot confirming, loss without reconnect, a tap while reconnecting (shown at once, delivered after reconnect, confirmed), a tap while offline, a scene run, a control removed while away, and unavailable mid-flight.

### 3.5 Persistence and the first frame

| File (`filesDir`) | Value | Written | Read |
|---|---|---|---|
| `sign_in.json` | `SignIn`, encrypted (mechanism owned by the sign-in decision) | At sign-in; deleted at sign-out | At start |
| `home.json` | `Home`: the last known state, weather and forecast included | At most every 30 s while it changes, and at `stop()` | At start |
| `layout_changes.json` | `List<LayoutChange>` | At once on every change (conflated) | At start |
| `use_counts.json` | `Map<ControlId, Int>` | At most every 10 s, and at `stop()` | At start |

One class covers all four:

```kotlin
class Store<T : Any>(file: File, private val serializer: KSerializer<T>) {
    private val file = AtomicFile(file)                       // android.util.AtomicFile, API 17
    private val lock = Mutex()
    suspend fun read(): T? = withContext(Dispatchers.IO) { /* readFully, decode; null if missing or undecodable */ }
    suspend fun write(value: T) = withContext(Dispatchers.IO) {
        lock.withLock { val out = file.startWrite(); /* encode, write */ file.finishWrite(out) /* failWrite on IOException */ }
    }
    fun delete() = file.delete()
}
// Json { ignoreUnknownKeys = true; coerceInputValues = true }
```

`AtomicFile` writes to a new file and renames it over the original, so a file is either complete or the previous version ("Atomic file guarantees file integrity by ensuring that a file has been completely written and sync'd to disk before renaming it"). Each store has one writer:

```kotlin
private fun <T : Any> persist(store: Store<T>, every: Duration, slice: (AppState) -> T?) = scope.launch {
    state.filter { it.isRestored }.map(slice).distinctUntilChanged().drop(1).filterNotNull()
        .conflate().collect { store.write(it); delay(every) }
}
```

`stop()` flushes `home` and `useCounts` once more in a `NonCancellable` launch. Android normally kills a process for memory only in the background, after `onStop`, and `stop()` has started the flush by then. Process death therefore loses no data. Only in-flight pending flags and transient errors are lost, and after restart the real state shows.

`LayoutChange` must survive app updates. It is the one store that may never be lost, so:

- Every subtype carries a fixed `@SerialName`.
- The list decodes element by element, so an unreadable element is skipped instead of failing the file.
- The file carries the server's id, so signing into another server starts clean.

`Home` may change shape between versions. If decoding fails, the app starts once without a last known state.

Only serializers generated by the plugin are used, never hand-written ones. kotlinx.serialization omits a property only when it equals its default and restores the same default, so encoding then decoding gives back the same value. The prototype's hand-written encoder broke exactly this, by dropping `false` and `0`.

**Cold start.** `App.onCreate` launches the restore: `Store.read` on IO for all four files, then one `reduce { it.restored(…) }`, which also runs self-setup. `MainActivity` holds the first frame until `state.value.isRestored` with a `ViewTreeObserver.OnPreDrawListener` returning false ("Return true to proceed with the current drawing pass, or false to cancel"). This is exactly how `core-splashscreen` implements `setKeepOnScreenCondition` (its `SplashScreen.kt` lines 278–292), so it needs no extra dependency. On API 31+ the system splash stays until then. On API 29–30 the window background shows, and the window theme must match the generated backdrop. `AppNavigation` composes nothing until restored, so the start key is chosen from real data. The first frame drawn is the home as last seen, never a spinner and never an empty frame. Reading and decoding run in parallel with Activity creation and the first composition. If the decode is fast enough (to be measured, see 7), no wait is added.

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val content = findViewById<View>(android.R.id.content)
    content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean = app.state.value.isRestored.also { ready ->
            if (ready) content.viewTreeObserver.removeOnPreDrawListener(this)
        }
    })
    setContent { AppTheme { AppNavigation(app) } }
}
```

Restore ends with `isRestored = true` in a `finally`, so a bad file can never hold the frame forever.

### 3.6 Navigation

```kotlin
@Serializable data object ConnectKey : NavKey
@Serializable data object RoomProposalKey : NavKey
@Serializable data object HomeKey : NavKey
@Serializable data class RoomKey(val roomId: RoomId) : NavKey
@Serializable data object AllRoomsKey : NavKey
@Serializable data object SettingsKey : NavKey

@Composable
fun AppNavigation(app: App) {
    val isRestored by app.collectUiState { it.isRestored }
    if (!isRestored) return
    val backStack = rememberNavBackStack(startKey(app.state.value))
    val isSignedIn by app.collectUiState { it.isSignedIn }
    LaunchedEffect(isSignedIn) {                       // the only state-driven navigation
        val top = backStack.last()
        if (!isSignedIn && top != ConnectKey) backStack.setAll(ConnectKey)
        if (isSignedIn && top == ConnectKey) backStack.setAll(HomeKey)
    }                                                  // RoomProposalKey alike, from layout once loaded
    NavDisplay(
        backStack = backStack,
        entryProvider = entryProvider {
            entry<HomeKey> {
                val ui by app.collectUiState(::homeUiState)
                HomeScreen(ui, onRun = app::run, onChange = app::change,
                    onOpenRoom = { backStack.add(RoomKey(it)) }, onOpenAllRooms = { backStack.add(AllRoomsKey) },
                    onOpenSettings = { backStack.add(SettingsKey) })
            }
            entry<RoomKey> { key ->
                val ui = app.collectUiState { roomUiState(it, key.roomId) }.value
                if (ui == null) LaunchedEffect(Unit) { backStack.removeLastOrNull() }   // the room vanished
                else RoomScreen(ui, onRun = app::run, onChange = app::change, onReset = app::reset)
            }
            // ConnectKey, RoomProposalKey, AllRoomsKey, SettingsKey alike
        },
    )
}

@Composable
private fun <T> App.collectUiState(derive: (AppState) -> T): State<T> =
    remember(this) { state.map(derive).distinctUntilChanged() }
        .collectAsStateWithLifecycle(remember(this) { derive(state.value) })
```

- `rememberNavBackStack(vararg NavKey)` (navigation3-runtime-android 1.2.2) "survives process death and configuration changes on Android", using a reflection-based serializer (`Class.forName(className).kotlin.serializer()`).
- `NavDisplay`'s default `entryDecorators` is `listOf(rememberSaveableStateHolderNavEntryDecorator())`, so each entry's `rememberSaveable` state (scroll, edit mode, open sheet) is kept per entry across rotation and process death. No ViewModel decorator is needed because there are no ViewModels.
- `setAll(key)` is a two-line extension in `AppNavigation.kt`: `add(key)`, then clear everything below it, so the stack is never empty. NavDisplay requires a non-empty stack.
- The details sheet and edit mode are not destinations (glossary: exactly six `Screen`s). They are `rememberSaveable` state of `RoomScreen` and `HomeScreen`. Back closes them first through `NavigationBackHandler` (androidx.navigationevent.compose), the API NavDisplay itself uses.
- The room transition decision gets what it needs from this one NavDisplay: `sharedTransitionScope`, `transitionSpec`, `popTransitionSpec` and `predictivePopTransitionSpec` are parameters of the 1.2.2 `NavDisplay`, and `LocalNavAnimatedContentScope` exists.

### 3.7 Errors

| Error | Where it lives | Shown as |
|---|---|---|
| A command did not take effect | `AppState.errors[controlId]` (`Refused(reason)`, `NoEffect`, `NotConnected`) | The card in its real state, saying why. Cleared after `ErrorShown` or by the next tap. |
| The link is down | `AppState.connection` | The notice, after a grace delay (a design token), so a 300 ms reconnect on return from background never flashes it. |
| Sign-in failed or nothing found | `AppState.signInError`, `found` | On the Connect screen. |
| Update failed | `AppState.update` | In Settings (update decision). |
| A room or screen can no longer show its content | Derivation returns null | The entry pops itself (3.6). |

Rules: `:ha-client` and `Store` turn I/O and parse failures into values (`Connection`, `CommandError`, `null`), and nothing throws across a module boundary. Decoding is tolerant per element: an entity Home Assistant reports in an unknown shape becomes a generic control or is skipped, and never breaks the snapshot. There is deliberately no catch-all: reducers are pure and total, and a bug crashes in debug, where it is found.

### 3.8 Wiring

```kotlin
class App : Application() {
    private val mutableState = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = mutableState
    private val scope = MainScope()                    // every reduce runs on the main thread
    private lateinit var homeStore: Store<Home>        // and layoutChangeStore, useStore, signInStore
    private var client: HomeAssistantClient? = null
    private var connection: Job? = null

    override fun onCreate() { super.onCreate(); /* build stores; restore(); persist(…) ×3; watch network; error timer */ }
    fun start() { /* useCountsAtStart = useCounts; once restored, launch connect() and the two collectors */ }
    fun stop()  { /* cancel the connection job; flush home and use counts */ }
    fun run(command: Command) { … }      fun change(change: LayoutChange) { … }   fun reset(room: RoomId?) { … }
    suspend fun discover() { … }         suspend fun signIn(address: Address) { … } fun signOut() { … }
    suspend fun setImage(room: RoomId, image: Uri) { … }   // copy and crop, then change(SetImage)
}
```

This is the manual DI pattern from the Android docs ("placed in a common place all activities can use: the Application class"), without the extra `AppContainer` class. `App` holds no logic: each verb is "reduce, then launch the effect", and the rules live in `AppState.kt`, `:layout` and `:ha-client`. Because every reduce runs on the main thread, the state has exactly one writer. `MutableStateFlow.update` would make concurrent writers safe ("function may be evaluated multiple times"), but it is not needed.

### 3.9 Screens, Compose and frame cost

- **Derivations.** Each screen file holds one pure function, for example `fun homeUiState(state: AppState): HomeUiState`. `CardUiState` is built from `state.layout`, `state.home.states`, `state.pending` and `state.errors` (shown state, `isPending`, `error`).
- **What reaches a screen.** `collectUiState` applies `distinctUntilChanged`. A tick of a sensor that no card shows produces an equal `HomeUiState` and never recomposes. `StateFlow` itself conflates by `equals` ("Values in state flow are conflated using Any.equals comparison").
- **Stability.** Under strong skipping (default since Kotlin 2.0.20), stable parameters are compared with `equals` and unstable ones with `===`. Classes from modules without the Compose compiler (all of `:ha-client` and `:layout`) count as unstable. Two consequences:
  - UiState classes in `:app` hold only primitives, strings, enums and `:app` types, so they are stable and compared by `equals`.
  - Where a `ControlState` from `:ha-client` is passed through, structural sharing keeps the instance of an unchanged control, so `===` skips it. The id value classes and `ControlState` go into a Compose stability configuration file (the documented mechanism). No `@Immutable` on collection-holding classes: the stability page warns that this "can be more expensive than recomposition itself".
- **Threads.** Derivation runs in the collector on the main thread. It is a linear pass over at most a few hundred cards, run once per Home Assistant frame (coalesced). If frame statistics show a cost, the remedy is one `flowOn(Dispatchers.Default)` inside `collectUiState`.
- **Within 100 ms.** Tap, then `reduce` (microseconds), then one emission, then recomposition in the next frame. The pressed indication is Compose's own and is immediate.

## 4. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "Lightweight. Home Assistant is the source of truth and executes. The app shows and triggers; it holds no automation, schedules or rules." | `AppState.home` is always the server's last word. Pending is only a projection that ends on the server's state or with an error. The only timers are UI timeouts (pending, error display) and liveness. |
| "Cold start shows the last known state at once. On connection loss the screen stays, a discreet note appears, the app reconnects by itself. Actions fail visibly and kindly." | `home.json` restored before the first frame (3.5). Loss changes only `connection`: the home stays, the notice shows after a grace delay, and `:ha-client` reconnects with backoff, a ping watchdog and a network callback. Taps while reconnecting show at once and are delivered on reconnect. Offline or unconfirmed taps return with a reason (3.4). |
| "No wait between tapping the icon and a usable home. The first screen is never a spinner." | The restore overlaps Activity creation; the first drawn frame is the restored home. After a first-ever sign-in, Home shows its designed loading state until the snapshot arrives. |
| "Every tap shows effect within 100 ms. Real state reconciles afterwards; on failure the card returns and says why." | `sent` runs synchronously in the click handler, and the next frame shows `appliedTo(real)`. Reconciliation as in 3.4, checked against measured message orders and 17 prototype scenarios. |
| "Rotation, process death and return from background lose nothing. No crash." | Rotation: the state lives in `App` and the socket stays open (`isChangingConfigurations`). Process death: four files plus the saveable back stack plus per-entry `rememberSaveable`; only in-flight flags are lost. Background: socket closed at `stop()` and reopened at `start()`, with the last state on screen in between. |
| "One pattern per concern: state, navigation, errors, persistence, wiring." | The table under Summary. |
| "Stack: current stable Kotlin and Jetpack Compose, an own design system on Material 3 foundations, Navigation 3, coroutines and Flow, kotlinx.serialization. No database and no DI framework while it works without." | Navigation 3 1.2.2 (stable, 18 Nov 2026), coroutines 1.11.0 and Flow, kotlinx.serialization 1.13.0 for both stores and back stack keys. No database and no DI framework. |
| "Modules, dependencies one way: :ha-client (pure Kotlin: sign-in, discovery, WebSocket, registries, state), :layout (pure Kotlin: self-setup and user changes), :design, :app." | `:ha-client` holds protocol state and yields `Home`. `:layout` holds `SelfSetup` and `LayoutChange`. `:app` holds `AppState`, `App`, `Store`, navigation and screens. Nothing in `:ha-client` or `:layout` touches Android. |
| "Home Assistant: one WebSocket; registries for areas, floors, devices, entities; a state subscription (check what the frontend uses now); actions through call_service with target; forecast through weather/subscribe_forecast. No polling. REST only for sign-in and images." | One socket per `HomeAssistantClient`. Four registry lists, refetched on their `*_registry_updated` events. `subscribe_entities`, which the frontend uses today through `subscribeEntities` (`connection-mixin.ts` line 269, `lib/states.ts` line 152). `call_service` with `target`. `weather/subscribe_forecast`. The only periodic message is the ping, which is liveness rather than polling. |

## 5. Cost

**Code (estimate, scaffolding only; `:ha-client` internals, self-setup and screen layouts excluded):**

| File | Contents | Lines |
|---|---|---|
| `AppState.kt` | AppState, PendingCommand, ShownError, reducers | 150–190 |
| `App.kt` | wiring, start/stop, verbs, persistence writers, network callback, error timer | 150–200 |
| `Store.kt` | atomic JSON file, with an encryption step for sign-in | 30–45 |
| `AppNavigation.kt` | keys, back stack, NavDisplay entries, `collectUiState`, `setAll` | 90–120 |
| `MainActivity.kt` | first-frame hold, start/stop | 25–35 |
| six screen derivations | `<screen>UiState(state)` in each screen file | 150–250 |
| `:ha-client` `Command.appliedTo` / `isReflectedIn` | per command type | 50–80 |

About 650–900 lines in total, for roughly two to three days of work once `:ha-client` exposes the contract in 2.2.

**Dependencies.**
- Used: navigation3-runtime and navigation3-ui 1.2.2, lifecycle-runtime-compose 2.11.1 for `collectAsStateWithLifecycle`, kotlinx-coroutines and kotlinx-serialization-json. `activity-compose` 1.13.0 already depends on lifecycle-runtime-compose, so this is a version pin, not a new artifact.
- Not used: lifecycle-viewmodel-compose, lifecycle-viewmodel-navigation3, lifecycle-process, DataStore, Room, core-splashscreen, any DI library.

**Glossary changes, added deliberately before any code** (this also closes glossary open point 3):

- **App state** (`AppState`): the one immutable value of everything the app knows. Forbidden: store (persistence only), model, redux, action or intent (for its inputs).
- The ViewModel row becomes: "`App` is the only state holder; there are no `<Screen>ViewModel`s. A screen's `<Screen>UiState` comes from the pure function `<screen>UiState(state: AppState, …)` in the screen's file." There is still exactly one suffix for UI state.
- `PendingCommand`, `ShownError`, and `CommandError` with `Refused`, `NoEffect` and `NotConnected`.
- `Store<T>` as the one persistence type. Its instances are `homeStore`, `layoutChangeStore`, `useStore` and `signInStore`; the files are `home.json`, `layout_changes.json`, `use_counts.json` and `sign_in.json`.
- `useCountsAtStart`.
- A name for "`Home` without states", from the `:ha-client` owner.

**Complexity.** Low: one value, one funnel, one holder. Only the reconciliation rules (3.4) are subtle, and they are small, pure and now pinned down by measured cases.

## 6. How it fails

| Failure | Behaviour |
|---|---|
| Home Assistant stops or the Wi-Fi drops | The screen stays and `connection` goes to Reconnecting (or Offline). The notice shows after a grace delay. `:ha-client` retries with backoff, and at once when the network returns. Taps are pending, then delivered or returned with `NotConnected` after 5 s. |
| Half-open socket | No `pong` within 15 s, then a reconnect. |
| Slow reader | Home Assistant would drop the socket (4096/1024 limits). The result is a reconnect and a fresh snapshot, which is correct, only slower. |
| Device accepts but never reports | `NoEffect` after 5 s, and the card returns to the real state. |
| Device slower than 5 s (some cloud or polling integrations) | False `NoEffect`, followed by the state arriving later and showing correctly. Wrong copy, correct state. |
| `home.json` unreadable after an app update | One cold start without the last known state: Home shows its loading state and the snapshot follows in about a second. |
| One `LayoutChange` element unreadable | That element is skipped and the other changes survive. |
| Disk full | `Store.write` fails, the value stays in memory, and the next change retries. A process death before that loses the newest changes. This is not shown to the user. |
| Restore throws | `finally` sets `isRestored`, and the app starts as if nothing was stored (Connect or Home without last known state). |
| Bug in a reducer | It crashes, because there is no catch-all. Reducers are pure and total and easy to read; this is accepted. |
| Process death in the browser during sign-in | Not this decision's problem: the loopback listener is gone, and Connect shows `signInError`. |

## 7. Weaknesses, honestly

1. **It departs from Android's default guidance.** The architecture guide suggests a business-logic state holder per screen, "retained through activity recreation", with ViewModel as the usual one, though it allows "a ViewModel or a plain class". This option uses one app-wide plain holder. Engineers and lint expecting `viewModelScope` and `SavedStateHandle` find neither. Process death is covered by files and the saveable back stack instead.
2. **`App` is a hub.** Every verb lives in one class, so it can grow into a god object if discipline slips. The mitigation is the rule that verbs only reduce and launch, and a review trigger at about 300 lines. The exit path is cheap: wrap a screen's verbs in a plain class without touching `AppState`.
3. **The whole tree depends on one value.** Each Home Assistant frame runs the visible screens' derivations, two of them during the room transition. That is cheap by estimate (a linear pass) but unmeasured on a phone. "Scrolling and the room transition drop no frames, proven with numbers from a device" must be checked in the first emulator run. The remedy exists (`flowOn`), but it is a second thread hop.
4. **Reconciliation is heuristic.** `isReflectedIn` per command, a ±1 % tolerance and a 5 s timeout are judgement calls. They are verified against a local probe and a simulation, not against real Zigbee, Matter or cloud devices. The optimistic "turn on" cannot know the brightness HA will restore, so the card shows "on" without a value until confirmed.
5. **The cold-start budget is unmeasured.** A synthetic home of 150 to 300 controls is 19 to 38 KiB in the prototype's format. The kotlinx.serialization decode plus self-setup on a mid-range phone is a guess (tens of ms). If it is slower than Activity creation, the first frame waits: still no spinner, but a wait. Startup profile and measurement belong in phase 2.
6. **Persisting domain types ties file formats to code.** Renaming a `LayoutChange` field breaks old files unless `@SerialName` is kept. That needs a reviewer's eye, and with no test budget for it (brief section 8), nothing automatic catches it.
7. **The back stack uses reflection.** The Android `rememberNavBackStack` overload looks serializers up by class name. Restoring after process death must be checked once on the minified release APK (`am kill` while in background, in the emulator run). If R8 breaks it, the fix is the `SavedStateConfiguration` overload with the six keys registered.
8. **Conflation can hide a rapid flip.** If a control goes on and off within one collection, the reducer may miss the reflection and show a false `NoEffect`. Rare, and harmless to state.
9. **No replay log.** Reducer functions instead of an action type mean the inputs cannot be recorded and replayed. This is deliberate: an action type costs a sealed hierarchy and a `when`, and "action" and "intent" are forbidden words. It is still a capability given up.

## 8. Evidence

All files are under `evidence/architecture-and-state/option-2/`:

- `probe.py`, `probe.log`, `probe-configuration.yaml`: a private Home Assistant 2026.11.3 container (`ghcr.io/home-assistant/home-assistant:2026.11.3`, port 8198, removed afterwards). It was onboarded by script, and its template lights simulate a slow device and a late-confirming device. It measured message order and timing for cases A to H, the registry event, and the refresh grant's keys. The probe uses a copy of the lab's stdlib WebSocket client (`ha-lab/connection.py`).
- `reducer_proto.py`, `reducer_proto.log`: 17/17 scenarios pass. It found two defects in my first draft, both fixed above:
  - The error-clear timer was armed at the tap instead of when the error appears.
  - An encoder that drops false and 0 values silently changed the restored state, which is why section 3.5 allows only generated serializers.
  - Also measured: one reducer step on 300 controls takes 10 µs in CPython. This is only an indication.
- `sources.txt`: exact lines from the sources below.

Sources read, all on 2026-11-30:
- Home Assistant core 2026.11.3: `components/websocket_api/commands.py` (call_service, subscribe_entities, subscribe_events, ping, supported_features), `messages.py` (diff format), `const.py` (backlog limits), `http.py` (coalescing), `auth/permissions/events.py` (SUBSCRIBE_ALLOWLIST), `components/weather/websocket_api.py`, `components/auth/__init__.py` (refresh grant), `components/scene/entity.py` (scene state), and `helpers/{area,device,entity,floor}_registry.py` (event names). https://github.com/home-assistant/core/tree/2026.11.3
- The frontend and its client library: https://github.com/home-assistant/home-assistant-js-websocket/blob/master/lib/states.ts, https://github.com/home-assistant/frontend/blob/dev/src/state/connection-mixin.ts, …/src/data/ws-entity_registry_display.ts, and …/src/state/hass-base-mixin.ts. The last shows that the frontend itself keeps one immutable `hass` object, replaced on every update (`this.hass = { ...this.hass, ...obj }`), from which every card derives: the same shape as this option.
- AndroidX sources jars at https://dl.google.com/android/maven2/androidx/: navigation3-runtime-android and navigation3-ui-android 1.2.2 (`rememberNavBackStack`, `NavKeySerializer`, the `NavDisplay` signature and defaults); lifecycle-runtime-compose-android 2.11.1 (`collectAsStateWithLifecycle`); lifecycle-process 2.11.1 (considered, not used); core-splashscreen 1.2.0 (`setKeepOnScreenCondition` is an `OnPreDrawListener`); the activity-compose 1.13.0 POM (it depends on lifecycle-runtime-compose). Release notes: https://developer.android.com/jetpack/androidx/releases/navigation3 and …/lifecycle.
- Android docs: https://developer.android.com/topic/libraries/architecture/saving-states, https://developer.android.com/guide/navigation/navigation-3/save-state, https://developer.android.com/develop/ui/compose/performance/stability and …/strongskipping, https://developer.android.com/topic/architecture/ui-layer/stateholders, https://developer.android.com/training/dependency-injection/manual, https://developer.android.com/reference/android/app/Activity#isChangingConfigurations(), https://developer.android.com/reference/android/view/ViewTreeObserver.OnPreDrawListener, https://developer.android.com/develop/ui/views/launch/splash-screen, https://developer.android.com/reference/android/util/AtomicFile, and https://developer.android.com/reference/android/net/ConnectivityManager
- Kotlin: https://github.com/Kotlin/kotlinx.coroutines/blob/master/kotlinx-coroutines-core/common/src/flow/StateFlow.kt (`update`, conflation) and https://github.com/Kotlin/kotlinx.serialization/blob/v1.13.0/formats/json/commonMain/src/kotlinx/serialization/json/Json.kt (`ignoreUnknownKeys`, `encodeDefaults`, `coerceInputValues`). Versions from Maven metadata: coroutines 1.11.0, serialization 1.13.0.

Not verified, and to be checked in phase 2:
- Decode and self-setup time on a phone at cold start.
- Frame cost of derivation during the room transition.
- Back stack restore under R8.
- The 5 s timeout against real slow integrations.

No Gradle was run.

## 9. Points for the comparison

- If the jury prefers per-screen ViewModels, `AppState` and its reducers carry over unchanged. Only `collectUiState` moves into ViewModels.
- The contract in 2.2 (whole `Home` values, structural sharing, "Connected after load", `run` waiting while reconnecting) is useful to any option and should go to the `:ha-client` owner whichever option wins.
- The reconciliation table (3.4) and the probe cases are independent of the state container and can be reused as they are.
