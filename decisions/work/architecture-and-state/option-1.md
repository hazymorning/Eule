# Option 1: Screen view models over one app-scoped live home

Decision: **Architecture and state model**. Proposer 1 of 3. Angle: the conventional, proven approach that mature Android apps and the Android team recommend today. Seed: screen-scoped view models over repositories exposing Flows.
Written 2026-11-30. Evidence: `evidence/architecture-and-state/option-1/` (prototype scripts and logs, `sources.txt` with the exact source lines relied on).

## In one paragraph

Android's recommended architecture, used as written where it fits and amended in four places where the brief would otherwise be broken. One app-scoped `HomeAssistantClient` in `:ha-client` holds the live `Home` (registries, states, weather, pending commands and command errors) as a single `StateFlow`. It is seeded from the last known state on disk and kept current over the one WebSocket. Pending state lives there, not in a screen, so a command outlives the screen it came from and every screen shows the same truth. `:layout` turns `Home` plus the stored changes into a `HomeLayout`, again as an app-scoped `StateFlow`. Each of the six destinations has one `ViewModel`, scoped to its Navigation 3 entry. It `combine`s those flows into an immutable `<Screen>UiState`, and its initial value is computed synchronously from data already in memory, so the first frame is real content and never `Loading`. Persistence is one typed DataStore per stored concept, as JSON through kotlinx.serialization, loaded before the first frame. Wiring is manual constructor injection from one `AppContainer`, the official no-framework pattern.

## The five patterns

| Concern | The one pattern |
|---|---|
| **State** | Unidirectional. Server → `HomeAssistantClient.home: StateFlow<Home>` and the stores' `StateFlow`s → app-scoped `layout: StateFlow<HomeLayout>` → `<Screen>ViewModel.uiState: StateFlow<<Screen>UiState>`, built with `combine(…).stateIn(viewModelScope, WhileSubscribed(5_000), initialValue = reduce(current values))` → stateless screen composables, collected with `collectAsStateWithLifecycle()`. User input flows back only as ViewModel calls, which call `client.send(Command)` or a store writer. |
| **Navigation** | One Navigation 3 back stack of the six `@Serializable` `<Screen>Key`s, from `rememberNavBackStack`, owned by one composable in `Navigation.kt`. Screens get navigation as lambdas. Navigation caused by state (sign-in gone, room gone, first sync done) is a `LaunchedEffect` on that state in the same file. Details sheets and edit mode are screen state in the entry's `SavedStateHandle`, not destinations. |
| **Errors** | Errors are values, never events. Long-lived errors are fields in the flows that already carry state (`Connection`, `Home.errors`). One-shot operations return a sealed result with a typed error branch. The UI shows only what its `UiState` says. No Channel or SharedFlow events, and no exception crosses a module API for an expected error. |
| **Persistence** | One `<Concept>Store` per stored concept. Each holds one immutable `@Serializable` value in one JSON file, through `DataStore<T>` with a kotlinx.serialization `Serializer`, and is loaded before the first frame. In memory it is a `StateFlow<T>` that changes synchronously; writes behind it are serialised. UI state that must survive process death goes in `SavedStateHandle` and `rememberSaveable`. Backdrop images are plain files referenced from a stored change. |
| **Wiring** | Manual constructor injection. `App` builds one `AppContainer` after the stores are loaded. Only `Navigation.kt` reads the container: it creates each ViewModel with the `viewModel { … }` initializer inside its `NavEntry`, scoped by `rememberViewModelStoreNavEntryDecorator()`. |

## 1. The seed, and where it has to change

"Screen-scoped view models over repositories exposing Flows" is the Android team's own recommendation. These are all marked *Strongly recommended* on <https://developer.android.com/topic/architecture/recommendations>: a data layer of repositories, ViewModels at screen level, `uiState` as a `StateFlow` made with `stateIn(WhileSubscribed(5000))`, lifecycle-aware collection, no events from ViewModel to UI, and one activity with Navigation 3. I keep all of that. Taken literally, though, the seed breaks the brief in four places. Each amendment below stays inside the guide's own allowances.

1. **Pending state cannot live in a screen's ViewModel.** If the Room screen held the pending state of a light, two things would go wrong. Popping Room cancels `viewModelScope`, so the command's answer and any error are lost ("Actions fail visibly" breaks). And the favourite for the same light on Home would show the old state until the server confirms ("Every tap shows effect" holds on one screen only). The guide covers this case under "Make an operation live longer than the screen": use an app-scoped `CoroutineScope` in the data layer. It also says "Don't use the `viewModelScope` to run requests that last for 5 seconds or more", and a lock answers after 2 s in the prototype, on real hardware possibly longer. So pending state and reconciliation belong to `HomeAssistantClient` (§3.3).
2. **The first `UiState` cannot be `Loading`.** Every sample in the guide uses `initialValue = …Loading`, which is exactly the spinner the brief forbids. The amendment: the data the first frame needs is in memory before the first frame (§3.6), and every ViewModel computes its `initialValue` by running its reduce function on the current `.value`s. `collectAsStateWithLifecycle` on a `StateFlow` uses "`StateFlow.value` … as an initial value", so the first composition already has content.
3. **"Repositories" are not a separate layer here.** The glossary forbids the word `Repository`, and the brief forbids wrapper layers without need. The guide allows merging a repository with its only data source ("developers merge the responsibilities of repositories and data sources into the repository class"). So the repository roles go to glossary-named classes: `HomeAssistantClient` for the network source and the in-memory source of truth for live data (the guide: "The source of truth can be … an in-memory cache that the repository might contain"), plus the four `<Concept>Store`s for local sources. No interfaces with `Default…` implementations: ViewModels are not unit-tested (brief §8), so fakes buy nothing.
4. **Startup must merge, never prune.** The prototype shows a problem no textbook covers (§7.1). While Home Assistant restarts it accepts the WebSocket with `state = NOT_RUNNING`, only 6 of 130 entities in the initial `subscribe_entities` set, and an empty device registry. A client that treats the first answer as the truth would wipe rooms and cards for 2 s, and self-setup would drop rooms. The client therefore merges without removing anything until the server reports `RUNNING` (§3.2).

There is also one deviation from the guide's dependency injection advice. It recommends Hilt for exactly this profile ("Multiple screens with ViewModels … ViewModels scoped to the navigation back stack"), but the brief says "no DI framework while it works without". The guide's own manual-DI page gives the no-framework pattern (`AppContainer` in the `Application`), and with six ViewModels the boilerplate amounts to six initializer lambdas in one file.

Other variants in the family that I considered and rejected:
- An activity-scoped ViewModel shared by all screens. It becomes a single object that knows everything, and it contradicts "ViewModels at screen level".
- A domain layer of use cases. The guide calls it "Recommended in big apps", and here it would be speculative.
- Exceptions for expected errors. The guide's default is custom exceptions, but it allows a `Result` class "making the UI aware of *known* errors". Values give one error pattern and make "No crash" easier to hold (§3.9).

## 2. Data flow

```
 Home Assistant ──one WebSocket──►  :ha-client  HomeAssistantClient (app scope)
   ▲   registries, subscribe_entities,            home: StateFlow<Home>   connection: StateFlow<Connection>
   │   weather/subscribe_forecast, results        │  reducer: Home.apply(input) — pure, tested
   │                                              │
   └──── call_service (target.entity_id) ◄────────┤ send(Command)  ◄───────────────────────────────┐
                                                  ▼                                                │
 disk (DataStore, JSON) ──load before frame 1──►  :layout  SelfSetup.layout(home, changes, uses)    │
   home.json  layout_changes.json  uses.json        app-scoped layout: StateFlow<HomeLayout>        │
   sign_in.json                                   │                                                │
                                                  ▼                                                │
                                  :app  <Screen>ViewModel (one per NavEntry)                       │
                                        uiState = combine(layout, home, notice, saved state)       │
                                                  .stateIn(WhileSubscribed(5_000), reduce(now))    │
                                                  │                                                │
                                                  ▼                                                │
                                        <Screen>Screen(uiState, onToggle = …, onOpenRoom = …) ─────┘
                                        stateless composables, collectAsStateWithLifecycle()
```

## 3. Mechanism

### 3.1 `:ha-client`: the live home

Public API (explicit API mode; app terms only, Home Assistant terms stay `internal` in `haclient.protocol`):

```kotlin
public class HomeAssistantClient(
    signIn: StateFlow<SignIn?>,            // from SignInStore; null = signed out
    saveSignIn: suspend (SignIn?) -> Unit, // called after an access token refresh, or with null when the sign-in is gone
    lastKnown: HomeRecord?,                // from HomeStore, already loaded
    phoneHasNetwork: Flow<Boolean>,        // from ConnectivityManager in :app
    errorDuration: Duration,               // a :design duration token, passed in by :app
    scope: CoroutineScope,                 // app scope, SupervisorJob + Dispatchers.Default
) {
    public val connection: StateFlow<Connection>   // Connected, Reconnecting, Offline
    public val home: StateFlow<Home>
    public fun send(command: Command)               // returns at once; the effect is visible in `home`
    public suspend fun run(): Nothing               // holds the one connection while it runs; cancel to close it
    public fun lastKnown(): HomeRecord              // reported states only, never pending expectations
}

public class Home internal constructor(
    public val name: String,                               // home name
    public val levels: List<Level>,
    public val rooms: List<Room>,                          // one per area; :layout decides which are shown
    public val devices: List<Device>,
    public val controls: Map<ControlId, Control>,          // includes Control.includes, isAuxiliary, Capabilities, Kind
    public val weather: Weather?,
    public val states: Map<ControlId, ControlState>,       // as reported, with pending expectations laid over
    public val pending: Set<ControlId>,
    public val errors: Map<ControlId, CommandError>,
    /* internal: reported states, each control's current context id and parent id, commands in flight */
)
```

- **One immutable value.** `home` is a `MutableStateFlow<Home>` inside the client. Every input goes through one pure internal function `Home.apply(input): Home`, called as `home.update { it.apply(input) }`. The inputs are: registry list, initial states, state diff, forecast, command sent, command answered, confirmation window over, error expired, connection lost, server running. `update` "updates the value atomically", so inputs from the socket reader and from `send` on the main thread are serialised without a thread hop. Its function "may be evaluated multiple times, if value is being concurrently updated" (kotlinx.coroutines docs), which is one more reason `apply` must be pure. Side effects happen after the `update`, derived from the input, never inside `apply`: handing a message to the socket writer, starting the 5 s and 10 s timers, sending a queued command. Because `apply` is pure, it is where the brief's protocol tests go, fed by fixtures recorded from the tidy and grown instances and run on virtual time.
- **Structure versus state.** `apply` keeps `levels`, `rooms`, `devices` and `controls` as the *same instances* unless a registry list or a structural attribute changed (group members, supported features, device class, unit). Consumers can therefore detect a structural change by identity in O(1). An ordinary state change creates only a new `states` map, which for 300 controls is a copy of microseconds.
- **Pending is laid over `states`.** A consumer reading `states[id]` always gets what should be shown, so the room card's lights-on count, the status line and the favourite all agree within the same frame. `pending` and `errors` add the `isPending` and `error` flags.

### 3.2 The connection

`run()` is a loop. `:app` calls it while the process is in the foreground (§3.6). One pass:

1. Wait until `signIn != null` and the phone has a network. The connection is `Offline` while it has none.
2. If the access token expires within 60 s, refresh it over REST (`/auth/token`, `grant_type=refresh_token`; access tokens last 30 minutes, `auth/const.py`) and call `saveSignIn`. If the refresh is refused, call `saveSignIn(null)`. The sign-in is gone, and navigation reacts (§3.8).
3. Open the one WebSocket to the chosen address. Choosing between internal and external address belongs to the connecting decision. Send `auth`. On `auth_invalid`, refresh once and retry, then continue as in step 2.
4. Send `supported_features {coalesce_messages: 1}`, as the frontend's client library does (`messages.ts`). From then on a frame can be a JSON array of messages (`http.py`).
5. Send `subscribe_events` for `core_config_updated`, `area_registry_updated`, `floor_registry_updated`, `device_registry_updated` and `entity_registry_updated`. All five are on the allowlist for non-admin users (`auth/permissions/events.py`).
6. Send `get_config`, `config/area_registry/list`, `config/floor_registry/list`, `config/device_registry/list`, `config/entity_registry/list_for_display`, then `subscribe_entities`. This is the state subscription the frontend uses (`home-assistant-js-websocket` `lib/states.ts`). If a weather control exists, also send `weather/subscribe_forecast` with `forecast_type` `daily` and `hourly`.
7. Merge into `Home`, then report `Connection.Connected` and reset the backoff.
8. Process events. A state diff updates `states`. A registry change event refetches that one list, debounced by 500 ms, which is what the frontend does (`ws-area_registry.ts` and its siblings). `core_config_updated` refetches `get_config`. No data is polled, ever.

On close or failure: report `Reconnecting`, or `Offline` without a network. Handle commands in flight by rule R7 (§3.3). Wait `min(attempt, 5)` seconds, the frontend client's backoff (`connection.ts`: `Math.min(tries, 5) * 1000`), but retry at once when the phone regains a network or the app returns to the foreground. Then repeat. A dead link that sends no close frame is detected by WebSocket pings from the transport. OkHttp's `pingInterval`: "If the server does not respond to each ping with a pong within `interval` … the connection is canceled". I propose 10 s; the server's own heartbeat is 55 s (`http.py`). The transport library is the `:ha-client` owner's choice. OkHttp is what the toolchain prototype uses.

**Merge-only until RUNNING.** While `get_config.state != "RUNNING"`, `apply` adds and replaces but never removes controls, devices, rooms or states that are missing from a list or from the initial `subscribe_entities` set. When `core_config_updated` reports `RUNNING` (`core.py` fires that event when it sets `CoreState.running`), the client refetches the four lists and applies them authoritatively. If the server is already `RUNNING` at connect, which is the usual case, the first answers are authoritative at once. The first sign-in (Connect) finishes only on an authoritative `Home`, so self-setup never sees a half-started server.

| Parameter | Value | Source |
|---|---|---|
| Notice delay (connection not Connected before the notice shows) | 1 s | frontend `disconnect-toast-mixin.ts` shows "connection lost" after 1000 ms |
| Reconnect delay | `min(attempt, 5)` s; at once on network regained or app start | `home-assistant-js-websocket` `connection.ts` |
| Ping interval and pong timeout | 10 s | OkHttp `pingInterval` semantics; server heartbeat 55 s |
| Registry refetch debounce | 500 ms | frontend `ws-*_registry.ts` |
| Access token refresh margin | 60 s before expiry; once more on `auth_invalid` | `auth/const.py` 30 min |
| Confirmation window | 5 s after the answer | `helpers/entity.py` `CONTEXT_RECENT_TIME_SECONDS = 5` |
| Command answer timeout | 10 s for the pending overlay; a later answer is still applied up to 30 s | own choice; demo locks answer after 2 s |

### 3.3 Commands: pending, reconciliation, error

What the server does, measured on 2026.11.3 (§7.1, `probe.log`) and confirmed in its source:
- `call_service` is executed with `blocking=True`, and its answer carries `{"context": {"id", "parent_id", "user_id"}}` (`commands.py`).
- A device that writes its state during the call produces the state change *before the answer, in the same frame*, carrying that context id. A group and its members carry it too.
- An entity keeps the call's context for 5 s (`CONTEXT_RECENT_TIME_SECONDS`). A change triggered further down a chain carries the call's id as `parent_id`: in the prototype the automation-driven lamp changed 2 s after the answer with `{"parent_id": <ours>}`.
- A diff contains `c` only when the context changed. It is a string id, or an object when `user_id` or `parent_id` also changed (`messages.py`). An absent `c` means the context is unchanged. That is how the lock's final `unlocked` arrived under our context at +2 s.
- No state change is sent when state and attributes are unchanged (`core.py`), so turning on a light that is already on produces only the answer.
- Unavailable and missing targets are skipped silently and the call still succeeds (`helpers/service.py`; prototype: `light.gone_lamp` and `light.nope`).
- Real errors come back as `success: false` with `code` (`not_found`, `service_validation_error`, `home_assistant_error`, `unknown_error`, …), `message`, `translation_key` and `translation_placeholders`.

The rules, all inside `Home.apply`:

| Rule | When | Effect |
|---|---|---|
| **R1 Send** | `send(command)` on the caller's thread | If not `Connected`, set `errors[c] = NotConnected` for each target and send nothing (fail at once, no queue). Otherwise, for each target `c` that has an expectation `expect(command, reported[c])`: `pending += c`, `states[c] = expected`, then write `call_service` with `target.entity_id` listing all targets. The overlay is visible in the same main-thread call. |
| **R2 Latest wins** | A target already has an unanswered command | The new command waits as the single queued one, replacing any earlier queued one, and its expectation replaces the overlay at once. When the earlier command is answered, the queued one is sent. A brightness drag therefore sends at most one message per round trip. |
| **R3 Attribution** | Each state change and each answer | The client keeps every control's current context `(id, parentId)`. A change is attributed to an answered command with context `X` when `id == X` or `parentId == X`. This is checked when the answer arrives (the change may already be there) and on every later change. |
| **R4 Confirmed** | First attributed change for `c` | The overlay for `c` ends and the card shows the reported state, which may be transitional (`locking`) or differ from the expectation (clamped brightness). That is the server's truth. |
| **R5 Window** | Answer was success, nothing attributed within 5 s | The overlay ends. If `reported[c] != expected`, set `errors[c] = NoEffect` (this covers the silent skip of an unavailable or missing target). If it matches (the light was already on), nothing else happens. |
| **R6 Rejected** | Answer `success: false` | The overlay ends and `errors[c] = Rejected(message)`, even if a change was already attributed. |
| **R7 Lost** | Connection closes with the command unanswered | The overlay ends and `errors[c] = ConnectionLost`, because the command may or may not have happened. If it was answered but not yet attributed, the overlay ends silently and the reconnect sync shows the truth. |
| **R8 Timeout** | No answer and no attributed change within 10 s | The overlay ends and `errors[c] = TimedOut`. A later answer up to 30 s still applies R6. |
| **R9 Error clears** | Next command to `c`, the reported state reaching the failed command's expectation (the device got there late), or `errorDuration` elapsed | The error is removed. |

`expect(command, reported)` is defined per card family. For example: `TurnOn` gives on and keeps brightness, `SetBrightness(p)` gives on at `p`, `Lock` gives locking, and `Run` (scene or script) gives no expectation, so there is no overlay and only the press feedback plus R6. There is no retry and no queue across a disconnect. This is the guide's "online-only writes … communicate to the user that the write failed" (offline-first page), and it keeps "Home Assistant … executes".

`CommandError` (sealed, in `:ha-client`): `NotConnected`, `ConnectionLost`, `TimedOut`, `NoEffect`, `Rejected(message: String?)`. Each has its own short copy that says why. Showing a card's error is the card's job (§3.9).

### 3.4 `:layout`: generated layout plus changes

- `SelfSetup.layout(home: Home, changes: List<LayoutChange>, uses: Map<ControlId, Int>): HomeLayout` is a pure function. Its heuristics are their own decision. It reads only structure, never `states`.
- `LayoutChange` is a sealed `@Serializable` type with one subtype per edit verb. Every subtype has an explicit `@SerialName`, so renaming a class never orphans a stored file.
- The app-scoped flow, built in `AppContainer`:

```kotlin
val layout: StateFlow<HomeLayout> =
    combine(
        client.home.distinctUntilChanged { old, new -> old.hasSameStructure(new) }, // identity checks, O(1)
        layoutChangeStore.changes,
        usesForLayout,                                   // see below
        SelfSetup::layout,
    )
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.Eagerly, SelfSetup.layout(client.home.value, layoutChangeStore.changes.value, usesForLayout.value))
```

- A state change never recomputes the layout. A new device, a registry change or a stored change does, which gives acceptance item 7 ("appears in the right room unprompted").
- `usesForLayout` is a `MutableStateFlow` set from `useStore.uses` at load and on each return to the foreground, not live. A tap therefore never re-ranks favourites under the finger. When ranking refreshes is the layout heuristics decision's call; this is the safe default.

### 3.5 `:app`: persistence

| Store | Value | File (`Context.dataStoreFile`) | Written | Auto Backup |
|---|---|---|---|---|
| `SignInStore` | `SignIn?` (address, access token, refresh token) | `sign_in.json`, encrypted serializer (Keystore AES-GCM; the sign-in decision specifies it) | sign-in, refresh, sign-out | excluded (the Keystore key does not move) |
| `HomeStore` | `HomeRecord?`: version, home name, levels, rooms, devices, controls, *reported* states, weather and forecast, time saved; app terms only, no raw attributes | `home.json` | when the process stops (`ProcessLifecycleOwner` `ON_STOP`), and 2 s after a structural change; never on each state change | excluded (last known state is rebuilt on the next connection) |
| `LayoutChangeStore` | `List<LayoutChange>` | `layout_changes.json` | on every change | included |
| `UseStore` | `Map<ControlId, Int>` (`useCount`) | `uses.json` | on every use | included |

The shape of every store, about 30 lines each plus one shared `StoreSerializer<T>` (the DataStore `Serializer` over kotlinx.serialization JSON) of about 25 lines:

```kotlin
class LayoutChangeStore private constructor(
    private val dataStore: DataStore<List<LayoutChange>>,
    initial: List<LayoutChange>,
    private val scope: CoroutineScope,
) {
    private val current = MutableStateFlow(initial)
    val changes: StateFlow<List<LayoutChange>> = current.asStateFlow()

    fun add(change: LayoutChange) = write { it + change }
    fun reset(room: RoomId?) = write { changes -> if (room == null) emptyList() else changes.filterNot { it.room == room } }

    private fun write(transform: (List<LayoutChange>) -> List<LayoutChange>) {
        current.update(transform)                              // visible in this frame
        scope.launch { dataStore.updateData { current.value } } // always writes the latest value, so order cannot matter
    }

    companion object {
        suspend fun load(context: Context, scope: CoroutineScope): LayoutChangeStore { /* DataStoreFactory.create(…).data.first() */ }
    }
}
```

- DataStore's rules ("never more than one instance … for a given file", "the generic type … must be immutable") are met by construction: one store object per file, created once in `AppContainer`, holding immutable data classes.
- DataStore gives atomic file replacement, serialised writes and a `ReplaceFileCorruptionHandler`. `LayoutChangeStore` decodes each entry separately and drops unreadable ones, so one bad entry cannot lose all of the user's edits. The other stores fall back to their default.
- `Json { ignoreUnknownKeys = true }`. Every stored class carries `version: Int`.
- UI state for process death: the back stack (`rememberNavBackStack`). Per-entry `SavedStateHandle.getMutableStateFlow` holds `isEditing` and the open details sheet's `ControlId`, and for Connect the in-flight sign-in values, because the browser sign-in can outlive the process. `rememberSaveable` holds scroll positions and text fields.
- Why DataStore and not a plain file: the guide says "For small datasets … use DataStore. For chunks of data like a JSON object, use a file." `home.json` sits on that boundary. One mechanism for all four stores is the brief's "one pattern". DataStore is file-backed JSON with the atomic-replace and single-writer guarantees we would otherwise write by hand.

### 3.6 `:app`: wiring and startup

```kotlin
class App : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val loaded = MutableStateFlow<AppContainer?>(null)
    val container: StateFlow<AppContainer?> = loaded.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        scope.launch { loaded.value = AppContainer.load(this@App, scope) }
    }
}

class AppContainer private constructor(
    val client: HomeAssistantClient,
    val layout: StateFlow<HomeLayout>,
    val signInStore: SignInStore,
    val layoutChangeStore: LayoutChangeStore,
    val useStore: UseStore,
    // the update and discovery owners from their decisions join here
) {
    companion object {
        suspend fun load(context: Context, scope: CoroutineScope): AppContainer
        // 1. load the four stores in parallel (async { … }.await())
        // 2. HomeAssistantClient(signInStore.signIn, signInStore::save, homeStore.lastKnown, phoneHasNetwork(context), ErrorDuration, scope)
        // 3. layout as in §3.4 (runs SelfSetup once)
        // 4. on the main thread: ProcessLifecycleOwner.get().lifecycleScope.launch {
        //        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { client.run() } }
        //    and on ON_STOP: homeStore.save(client.lastKnown()); on ON_START: refresh usesForLayout
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        val app = application as App
        splashScreen.setKeepOnScreenCondition { app.container.value == null }
        setContent {
            val container = app.container.collectAsStateWithLifecycle().value
            if (container != null) AppTheme { AppNavigation(container) }
        }
    }
}
```

- The container exists only once its data is loaded, so nothing can read a default by mistake. The splash screen API is built for exactly this: "If you need to load a small amount of data, such as loading in-app settings from a local disk asynchronously, use `setKeepOnScreenCondition` … The condition is evaluated before each frame is drawn". The system splash shows on every cold start from Android 12 anyway, and the compat library covers minSdk 29 and 30. Loading starts in `Application.onCreate`, in parallel with activity creation.
- `phoneHasNetwork(context)` is a `callbackFlow` over `ConnectivityManager.registerDefaultNetworkCallback` (`onAvailable` and `onLost`).
- The connection follows `ProcessLifecycleOwner`, whose `ON_STOP` comes "with a delay … long enough to guarantee … [no events] if activities are destroyed and recreated due to a configuration change". Rotation therefore never reconnects, and leaving the app closes the socket.
- Only `Navigation.kt` reads `AppContainer`. ViewModels get explicit constructor parameters, never the container, which keeps it from turning into a service locator. The manual-DI page: "Resolve the container once at the screen root and pass what's needed downward".

### 3.7 `:app`: screen state

```kotlin
class HomeViewModel(
    private val client: HomeAssistantClient,
    layout: StateFlow<HomeLayout>,
    private val layoutChangeStore: LayoutChangeStore,
    private val useStore: UseStore,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val isEditing = savedStateHandle.getMutableStateFlow("isEditing", false)
    private val notice = client.connection.noticeAfter(NoticeDelay)       // null while Connected; else after 1 s

    val uiState: StateFlow<HomeUiState> =
        combine(layout, client.home, notice, isEditing, ::homeUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                homeUiState(layout.value, client.home.value, null, isEditing.value), // real content in frame 1
            )

    fun toggle(id: ControlId) { useStore.count(id); client.send(Command.Toggle(listOf(id))) }
    fun pin(id: ControlId) = layoutChangeStore.add(LayoutChange.Pin(id))
    fun edit() { isEditing.value = true }
    fun finishEditing() { isEditing.value = false }
}
```

- There are six ViewModels, one per destination: `ConnectViewModel`, `RoomProposalViewModel`, `HomeViewModel`, `RoomViewModel(roomId, …)`, `AllRoomsViewModel` and `SettingsViewModel`. A details sheet's commands go through `RoomViewModel`.
- `homeUiState(…)` is a pure top-level function in `HomeUiState.kt`. It reads `home.states`, `pending` and `errors` for the cards it shows. Cards on Home (favourites) and in a room share one `cardUiState(control, home, size)` in `card/`.
- UiState types are immutable data classes annotated `@Immutable`, so Compose compares them by value. `StateFlow` drops equal values, so a sensor that is not on screen never causes a recomposition.
- Public ViewModel functions are glossary verbs. They never start work that must outlive the screen: commands run in the client's scope and store writes in the app scope.
- Screens are stateless (`HomeScreen(uiState, onToggle, onOpenRoom, …)`), so the render harness and the catalog can feed them any `UiState` without a server.
- Under Navigation 3 only the top entry is composed. `WhileSubscribed(5_000)` stops a hidden screen's pipeline 5 s after it leaves and restarts it instantly from `StateFlow`s on return.

### 3.8 `:app`: navigation

```kotlin
@Composable
fun AppNavigation(container: AppContainer) {
    val isSignedIn = container.signInStore.signIn.collectAsStateWithLifecycle().value != null
    val backStack = rememberNavBackStack(if (isSignedIn) HomeKey else ConnectKey)
    LaunchedEffect(isSignedIn) {                                  // sign-out, or the sign-in is gone
        if (!isSignedIn && backStack.lastOrNull() != ConnectKey) { backStack.clear(); backStack.add(ConnectKey) }
    }
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
        entryProvider = entryProvider {
            entry<HomeKey> {
                val viewModel = viewModel { HomeViewModel(container.client, container.layout, container.layoutChangeStore, container.useStore, createSavedStateHandle()) }
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                HomeScreen(uiState, onToggle = viewModel::toggle, onOpenRoom = { id -> backStack.addIfResumed(RoomKey(id)) }, /* … */)
            }
            entry<RoomKey> { key ->
                val viewModel = viewModel { RoomViewModel(key.roomId, /* … */, createSavedStateHandle()) }
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                if (uiState.isGone) LaunchedEffect(Unit) { backStack.remove(key) }   // room removed while open
                RoomScreen(uiState, /* … */)
            }
            // ConnectKey, RoomProposalKey, AllRoomsKey, SettingsKey alike
        },
    )
}
```

- The keys are `@Serializable data object HomeKey : NavKey`, `@Serializable data class RoomKey(val roomId: RoomId) : NavKey` and so on. `RoomId` is a serializable value class. `rememberNavBackStack` "persists across configuration changes and process death".
- The order of decorators follows the Navigation 3 save-state page: saveable state holder first, then the ViewModel store. That order gives each entry its own `SavedStateHandle` (shared ViewModel recipe), and the passing-arguments recipe confirms the decorator yields "a new `ViewModel` instance … for each unique navigation key".
- When Connect finishes (its `UiState` says the first authoritative sync is done), the back stack becomes `[HomeKey]`, or `[RoomProposalKey]` when there are no areas. Confirming or skipping the proposal makes it `[HomeKey]`.
- The details sheet and edit mode are not destinations, because the glossary fixes six. The system back gesture closes the sheet and then leaves edit mode (`BackHandler`, or Navigation 3 1.2's `NavigationBackHandler` where predictive progress is wanted), and only then pops.
- Navigation runs only while the entry is `RESUMED`, so a double tap during a transition cannot push twice. Navigation 3 caps a transitioning entry at `STARTED`. Lifecycle's `dropUnlessResumed` takes only a block without parameters, so `addIfResumed(key)` (defined in `Navigation.kt`) is the same check, on `LocalLifecycleOwner`, for lambdas that carry an id.
- The room transition (shared elements, predictive back) is its own decision. This model gives it what it needs: Room's first composition has full content, because its `initialValue` is computed synchronously.

### 3.9 Errors

| Source | Carried as | Shown as |
|---|---|---|
| A command did not take effect | `Home.errors[ControlId]: CommandError` (R1, R5 to R8), cleared by R9 | `CardUiState.error`; the card returns to the real state and says why |
| The connection is not Connected | `client.connection` | `<Screen>UiState.notice`, after 1 s; the screen stays |
| The sign-in is gone (refresh refused) | `SignInStore.signIn == null` | Navigation back to Connect |
| One-shot operations (find the server, check an address, sign in, check, download and verify an update, sign out) | Sealed result with a typed error branch, returned by the suspend function | `<Screen>UiState.error`, cleared by the next attempt |
| A screen whose subject disappeared (room removed) | `RoomUiState.isGone` | Navigation pops |
| Unexpected server data | Never thrown out of `:ha-client`: mapping is total (unknown becomes `ControlState.Unknown` or a generic card); a failure inside a connection pass ends that pass and reconnects | The notice, if it lasts more than 1 s |

No `Channel`, `SharedFlow` or callback carries an error to the UI. This follows "ViewModel events should always result in a UI state update" and the guide's note against Channels for ViewModel events. Programming defects are not caught. They are found by the acceptance runs, not hidden.

### 3.10 What happens when

- **Cold start.** The process starts and `App.onCreate` launches the load. The four stores are read in parallel, `HomeRecord` seeds the client, and `SelfSetup` runs once. Meanwhile `MainActivity.onCreate` holds the splash. The first composition creates `HomeViewModel`, whose `initialValue` is the full Home from the last known state, so the first frame is a usable home. At the same time `ON_START` starts `client.run()`. On the LAN, auth plus sync took milliseconds in the prototype; states change in place, and the notice never appears unless this takes longer than 1 s.
- **Tap.** `toggle` → `send` → R1 changes `home` synchronously → `combine` → `uiState` → recomposition in the next frame, so the effect is about one frame after the tap. Then R3 to R5 reconcile within a few ms, or within 2 s for a chain like the automation-driven lamp.
- **Connection loss.** `Reconnecting`, or `Offline` without a network. The notice appears after 1 s and the screen keeps the last state. Taps fail at once with `NotConnected`, saying why. Reconnecting is automatic with the backoff above.
- **Home Assistant stopped and started (acceptance item 8).** Measured on a restart: the socket closes with code 1000 within 0.05 s. Retries return to `Connected` about 13 s later, merge-only. The server reaches `RUNNING` 17 to 22 s after the restart (three runs), and only then can anything be pruned. Nothing vanishes in between.
- **Process death.** The same as a cold start, plus the restored back stack and each entry's `SavedStateHandle`, so the user returns to the same room with the same sheet open. Lost: commands in flight (the server executes them anyway, and reconnecting shows their effect) and live states since the last `ON_STOP` save, which the next sync replaces.
- **Return from background.** The container and `Home` are still in memory, so the screen never changes. `ON_START` reconnects and resyncs.
- **Rotation.** ViewModels and the container survive and `ProcessLifecycleOwner` sends no events, so nothing reloads or reconnects.

## 4. How it meets the quoted rules

| Brief rule (verbatim) | How |
|---|---|
| "Lightweight. Home Assistant is the source of truth and executes. The app shows and triggers; it holds no automation, schedules or rules." | The app's only logic over live data is display: the pending overlay ends at the first attributed change or after 5 s and is never written to disk. Commands are not queued, retried or scheduled. Stored data is the user's layout changes, uses, the sign-in and the last known state. |
| "Cold start shows the last known state at once. On connection loss the screen stays, a discreet note appears, the app reconnects by itself. Actions fail visibly and kindly." | `HomeStore` is loaded before frame 1 and `initialValue` is computed synchronously (§3.6, §3.7). On loss, `Home` is kept, `Connection` drives the notice after 1 s, the loop reconnects with backoff, and the client merges without pruning until `RUNNING` (§3.2, evidence). `CommandError` with its own copy per reason (§3.3). |
| "No wait between tapping the icon and a usable home. The first screen is never a spinner." | There is no `Loading` state on Home or Room. The only hold is the system splash while about 100 KB of JSON loads, in parallel with process start. That is a risk to measure, not a certainty (§6). |
| "Every tap shows effect within 100 ms. Real state reconciles afterwards; on failure the card returns and says why." | R1 is synchronous on the main thread, about one frame. R3 to R5 reconcile by the server's own context ids. R5 to R8 return the card to the reported state with an error. |
| "Rotation, process death and return from background lose nothing. No crash." | Rotation: ViewModels, the container and the connection survive. Process death: the back stack, `SavedStateHandle`, `rememberSaveable` and the four stores (changes are written on each edit). Background: in-memory `Home` plus reconnect. No crash: mapping in `:ha-client` is total, connection failures end a pass instead of crashing, and DataStore has corruption handlers. |
| "One pattern per concern: state, navigation, errors, persistence, wiring." | The table at the top. Each concern has one mechanism used everywhere. |
| "Stack: current stable Kotlin and Jetpack Compose, an own design system on Material 3 foundations, Navigation 3, coroutines and Flow, kotlinx.serialization. No database and no DI framework while it works without." | Navigation 3 1.2.2 with lifecycle 2.11.1 (`lifecycle-viewmodel-navigation3`). Coroutines and `StateFlow` throughout, kotlinx.serialization for keys, stores and protocol. DataStore is file-backed JSON, not a database. Manual DI. |
| "Modules, dependencies one way: :ha-client (pure Kotlin: sign-in, discovery, WebSocket, registries, state), :layout (pure Kotlin: self-setup and user changes), :design, :app." | `:ha-client` owns the connection, `Home` and reconciliation, with no Android types; the network and the sign-in store come in as a `Flow` and a function. `:layout` owns `SelfSetup` and `LayoutChange`. `:app` owns stores (they need `Context` and the Keystore), ViewModels, navigation and wiring. `:app` → `:layout` → `:ha-client`; `:app` → `:design`. |
| "Home Assistant: one WebSocket; registries for areas, floors, devices, entities; a state subscription (check what the frontend uses now); actions through call_service with target; forecast through weather/subscribe_forecast. No polling. REST only for sign-in and images." | One socket (§3.2). Four registry lists, refreshed on their change events with the frontend's 500 ms debounce. `subscribe_entities`, which the frontend's client library uses. `call_service` with `target.entity_id`. `weather/subscribe_forecast` daily and hourly. `get_config` is refetched on `core_config_updated`, never polled. Pings are liveness checks, not data. REST only for `/auth/token` and images. |

## 5. Cost

**Dependencies beyond the fixed stack:**
- `androidx.datastore:datastore` 1.3.0 (its POM brings `datastore-core`, `datastore-core-okio`, `okio-jvm` 3.17.0 and `tracing-android`; okio also comes with OkHttp if the `:ha-client` owner keeps it).
- `androidx.core:core-splashscreen` 1.2.0.
- `androidx.lifecycle:lifecycle-process` 2.11.1.
- `androidx.lifecycle:lifecycle-viewmodel-navigation3` 2.11.1.

All are AndroidX. None is an SDK and none talks to the network. Without the splash library, a `ViewTreeObserver.OnPreDrawListener` that returns false until loaded does the same in about 10 lines; that is the fallback if the dependency is refused.

**Code, estimated:**

| Part | Lines |
|---|---|
| `Home.apply` reducer and reconciliation (R1 to R9), with merge-only | 350 to 450, plus protocol tests (in the brief's test scope) |
| Connection loop (`run`, access token refresh, subscriptions, backoff) | 250 to 300 |
| Four stores and `StoreSerializer` | about 150 |
| `App`, `AppContainer`, `MainActivity`, `phoneHasNetwork` | about 150 |
| `Navigation.kt` (six entries) | about 150 |
| Six ViewModels with their `UiState` types and reduce functions | 900 to 1,200, dominated by Home and Room |

The architecture glue, excluding protocol mapping and feature UI, is roughly 2,000 to 2,500 lines.

**Complexity.** Everything except §3.2 and §3.3 is textbook Android that any engineer who knows the official guide reads without explanation. The two non-standard parts are concentrated in pure, testable code inside `:ha-client`.

## 6. How it fails, and its weaknesses

1. **The splash hold can become a wait.** If `home.json` grows (grown instance, 300+ controls) or the phone's flash is slow, the first frame waits for the load. Not measured, because there is no device in the sandbox and decoding speed on the JVM here would not be representative. Mitigations: keep `HomeRecord` to app terms (no raw attributes), measure TTID in the emulator run with Macrobenchmark `StartupTimingMetric`, and cover the load path with the baseline and startup profile. If it is still too slow, split `home.json` into structure and states.
2. **The overlay and reconciliation are concurrency-sensitive.** This is the one place a subtle bug breaks the 100 ms rule or leaves a card stuck pending. It is mitigated by keeping it one pure function with timers as inputs, so it can be tested with virtual time against recorded fixtures.
3. **False `NoEffect`.** An integration that confirms more than 5 s later without a context (for example a slow cloud device) shows "did not respond" until its state arrives. R9 then clears the error, but the user has seen it briefly. The 5 s comes from the server's own context window, so few integrations should exceed it. The grown instance and real phones will tell.
4. **A silent no-op takes 5 s to say why.** A tap on a control that became unavailable in between, or that the server dropped, shows pending for up to 5 s before the card returns. Unavailable controls cannot be operated in the first place (glossary), so this is the rare race.
5. **Recomposition cost on a chattering grown instance.** Every state change rebuilds the visible screen's `UiState`. The design relies on `StateFlow` equality and `@Immutable` to stop most of it, which needs discipline: a `List` field without `@Immutable` would recompose every card. To be measured with frame statistics in the emulator run (the demo instance had no churn at all, `churn.log`).
6. **A full resync on every return from background.** The socket closes on `ON_STOP`. The demo's initial sync was about 100 KB; the grown instance's will be a few hundred KB, cheap on Wi-Fi but noticeable on mobile data. A grace period of about 30 s before disconnecting is a simple change if measurements ask for it.
7. **Startup ordering is brittle.** The `if (container != null)` gate plus `rememberNavBackStack` must compose the same way after process death. It does by construction (the gate is always there), but it is the kind of thing that breaks quietly. Acceptance item 8 and the process-death scenario in the emulator run must cover it.
8. **Manual DI drifts.** Nothing stops a later change from passing `AppContainer` into a ViewModel. The rule "only `Navigation.kt` reads the container" has to hold in review and in the phase-end consistency sweep.
9. **It goes against the guide's Hilt line.** A reviewer who knows the guide will notice. The brief overrules it, and the cost here is six lambdas.
10. **The client is a large class.** `HomeAssistantClient` is the source of truth, the network source and the command executor in one. That is intended (one place for one truth), but its internals need clear internal files: the connection loop, `HomeMapping.kt` and the reducer.
11. **No ViewModel tests (brief §8).** ViewModel and reduce-function correctness is checked only by looking at renders, as the brief requires. The guide would test ViewModels.

## 7. Evidence

### 7.1 Prototype (Python, standard library, against Home Assistant 2026.11.3 in a throwaway container)

Setup: the `demo` integration plus a light group, a template lamp whose state follows 2 s later through an automation, and an always-unavailable template lamp. Config and scripts: `evidence/architecture-and-state/option-1/prototype/`.

| Scenario | Observed (`probe.log`, `reconnect.log`) | Consequence |
|---|---|---|
| Turn on a demo light | Change with our context id at 2.1 ms, answer at 2.1 ms, same frame | Attribution by context id works. The change can precede the answer (R3) |
| Turn on again (already on) | Answer only, no change | R5 must not report an error when the reported state already matches |
| Group of two | Member and group changes both carry our context id | Room light and Includes reconcile per control |
| Lamp changed by automation 2 s later | Answer at 3.5 ms; lamp change at 2006 ms with `parent_id` = ours | Pending must outlive the answer; attribute by `parent_id` too (R3, R4) |
| Unavailable lamp / missing entity | Answer success, no change | Silent no-op: R5 `NoEffect` |
| Unknown service | `success: false`, `code: not_found`, `translation_key: service_not_found` | R6 `Rejected` |
| Demo locks | `unlocking`/`locking` at 1.3 ms with our context; final state at +2 s with unchanged context; answer after the final state; one ended `jammed` | The transitional state is the reported truth (R4). Jammed is a state, not a command error. Answers can take seconds |
| Initial sync, demo (3 areas, 62 devices, 93 registry entries, 130 states) | Registries 63 KB, states 38 KB, each answer at most 1.2 ms on loopback; ping 0.7 ms | Initial sync is cheap; size grows with the grown instance |
| Restart under a live connection (three runs) | Close code 1000 at +0.04 to 0.07 s; `auth_ok` again at about +13 s while `NOT_RUNNING`, with **6 of 130** states in the initial set and **0 devices** in the device registry (93 entity registry entries, 3 areas); 130 states by about +15 s through `a` additions; `RUNNING` at +17 to 22 s (polled with `get_config` in the prototype only) | Merge-only until `RUNNING` (§3.2). Without it rooms and cards vanish, and self-setup would drop rooms |

Not measured here: decoding time of `home.json` on a phone, startup TTID, recomposition cost under churn. These belong to the emulator run.

### 7.2 Sources read

The exact lines are in `evidence/architecture-and-state/option-1/sources.txt`.
- Android: <https://developer.android.com/topic/architecture/recommendations>, <https://developer.android.com/topic/architecture/data-layer>, <https://developer.android.com/topic/architecture/data-layer/offline-first>, <https://developer.android.com/topic/architecture/ui-layer/state-production>, <https://developer.android.com/topic/architecture/ui-layer/events>, <https://developer.android.com/training/dependency-injection/manual>, <https://developer.android.com/topic/libraries/architecture/viewmodel/viewmodel-factories>, <https://developer.android.com/reference/kotlin/androidx/lifecycle/viewmodel/compose/viewModel.composable>, <https://developer.android.com/reference/kotlin/androidx/lifecycle/SavedStateHandle>, <https://developer.android.com/reference/kotlin/androidx/lifecycle/compose/collectAsStateWithLifecycle.composable>, <https://developer.android.com/reference/androidx/lifecycle/ProcessLifecycleOwner>, <https://developer.android.com/guide/navigation/navigation-3/basics>, <https://developer.android.com/guide/navigation/navigation-3/save-state>, <https://developer.android.com/guide/navigation/navigation-3/recipes/passingarguments>, <https://developer.android.com/guide/navigation/navigation-3/recipes/sharedviewmodel>, <https://developer.android.com/jetpack/androidx/releases/navigation3>, <https://developer.android.com/topic/libraries/architecture/datastore>, <https://developer.android.com/develop/ui/views/launch/splash-screen>, <https://developer.android.com/develop/connectivity/network-ops/reading-network-state>
- Versions from `maven-metadata.xml` on dl.google.com: navigation3 1.2.2, lifecycle 2.11.1, datastore 1.3.0, core-splashscreen 1.2.0.
- Home Assistant core (`dev`): `components/websocket_api/commands.py`, `messages.py`, `const.py`, `http.py`, `connection.py`; `core.py`; `helpers/entity.py`; `helpers/service.py`; `auth/const.py`; `auth/permissions/events.py`; `components/auth/__init__.py`. <https://github.com/home-assistant/core>
- Frontend client library: `lib/connection.ts`, `lib/messages.ts`, `lib/states.ts` in <https://github.com/home-assistant/home-assistant-js-websocket>. Frontend: `src/data/ws-area_registry.ts`, `ws-floor_registry.ts`, `ws-device_registry.ts`, `ws-entity_registry_display.ts`, `src/state/disconnect-toast-mixin.ts`, `src/components/entity/ha-entity-toggle.ts` in <https://github.com/home-assistant/frontend>.
- OkHttp `OkHttpClient.Builder.pingInterval`: <https://github.com/square/okhttp/blob/parent-5.3.0/okhttp/src/commonJvmAndroid/kotlin/okhttp3/OkHttpClient.kt>

## 8. Glossary additions and open points

**Terms this option needs.** Add each before use, as the glossary requires.
- `AppContainer`: the one composition root, built in `App` once the stores are loaded. The name follows the official manual-DI page. The alternative is to put its fields on `App` and have no new term.
- `CommandError` (`NotConnected`, `ConnectionLost`, `TimedOut`, `NoEffect`, `Rejected`): why a command did not take effect. It refines the existing **Error** row.
- `HomeRecord`: already implied by the `<Concept>Record` convention. Listed so the sweep knows it.
- The glossary's open point 3 (state holder) is answered "keep `androidx.lifecycle.ViewModel`". The `<Screen>ViewModel` row stands as written.

**Points owned by other decisions:**
- How rooms are split between `:ha-client` and `:layout`: areas mapped to rooms in `Home.rooms` versus the shown rooms in `HomeLayout`. One `Room` type or two needs the owners of both modules.
- `ControlId` (glossary open point 2) keys `UseStore` and `LayoutChangeStore`. Its choice decides whether renaming an entity in the server orphans stored changes.
- When `uses` re-rank favourites (§3.4): the layout heuristics decision.
- How edit mode holds a dropped card's position until the recomputed `HomeLayout` arrives, at least one frame later: the brightness and edit-mode interaction decision.
- The sign-in decision specifies the encrypting serializer, the redirect, and what `ConnectViewModel` keeps in `SavedStateHandle` across a browser round trip.
- The connecting decision chooses between the internal and external address inside step 3 of §3.2.
- A possible grace period before disconnecting in the background (§6.6): decide after measuring on the emulator run.
