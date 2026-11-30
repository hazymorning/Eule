# Architecture and state model, option 3: live snapshot home with composable presenters

Proposer 3 of 3, written 2026-11-30 without seeing options 1 and 2. Angle: the best result for the user against the brief, accepting more complexity. Seed: state produced by composable presenter functions, with Home Assistant state held as observable snapshots, using the Compose runtime and no third-party library.

Evidence for every claim is under `evidence/architecture-and-state/option-3/`: a protocol probe against both lab instances (`probe/`), a JVM prototype on the bare Compose runtime 1.13.0 fed with the grown instance's real registries and states (`prototype/`, output in `prototype/run.log`), and the sources with the lines relied on (`sources.txt`).

## 1. Summary

The app has a few long-lived **owners** that hold everything the user sees as Compose snapshot state: `HomeAssistantClient` in `:ha-client` (connection, home structure, one live cell per control, weather), and in `:app` the stores for layout changes, use counts and sign-in. Each owner is changed by exactly one writer, and every batch of changes is applied atomically with `Snapshot.withMutableSnapshot`. Screens get their state from a **presenter**: a `@Composable` function per screen, called inside the screen's navigation entry, that reads the owners and returns a `<Screen>UiState`. That UiState holds the structure as plain values and the live parts as stable handles, which only the card or line that shows them reads. A sensor that changes four times a second recomposes one card. It does not recompose the screen, the presenter or the status line.

One pattern per concern:

| Concern | The one pattern |
|---|---|
| State | Snapshot state in app-scoped owners, one writer each, atomic batches. Screens get it through a presenter `@Composable fun <screen>UiState(...)`. Live values are read where they are shown. |
| Navigation | One Navigation 3 back stack of `@Serializable` screen keys (`rememberNavBackStack`). Sheets and edit mode are saveable screen state, closed by back before the screen is. |
| Errors | Errors are state, never exceptions across a module boundary and never one-off events. A command error sits on the card. A connection problem is `Connection` plus the notice. A screen that cannot show its content says so in its UiState. |
| Persistence | `<Concept>Store` = one JSON file through `AtomicFile` and kotlinx.serialization. It is read once at process start into snapshot state and written from snapshot state by a conflated writer. |
| Wiring | `App : Application` builds the owners once. They are passed as plain parameters from `MainActivity` through the one navigation file into presenters. No DI framework, no `ViewModel`, no CompositionLocal for dependencies. |

```
             Home Assistant (one WebSocket)
                 |  frames (parsed off the writer)
                 v
:ha-client  HomeAssistantClient  --- the writer coroutine applies each frame in one snapshot ---
              connection: Connection        home: Home (structure)        weather: Weather?
              control(id) -> LiveControl { state, pending, error, shown }      send(Command)
                 |                                    ^
:layout          |   HomeLayout.of(home, changes, uses)  (pure, no Compose)
                 v                                    |
:app        App: layout (derived), LayoutChangeStore, UseStore, SignInStore, HomeStore
                 |                                    ^ Command / LayoutChange values
                 v                                    |
            presenter  roomUiState(roomId, ...)  ->  RoomUiState (values + LiveControl handles)
                 v
            RoomScreen -> LightCard reads control.shown  (only this card recomposes)
```

## 2. State

### 2.1 Owners and the single-writer rule

Everything the user sees lives in a handful of owners for the life of the process. All of them are snapshot state:

| Owner | Module | Holds (snapshot state) | Changed by |
|---|---|---|---|
| `HomeAssistantClient` | `:ha-client` | `connection`, `isSignedIn`, `home`, the `LiveControl` cells, `weather` | its single writer coroutine |
| `LayoutChangeStore` | `:app` | `changes: List<LayoutChange>` | the main thread (edit-mode events) |
| `UseStore` | `:app` | `counts`, and `countsAtStart` frozen once per process | the main thread (taps) |
| `SignInStore` | `:app` | `signIn: SignIn?` | the main thread (Connect, sign-out) |
| `App` | `:app` | `client: HomeAssistantClient?`, `layout` (derived), `isRestored` | the main thread |

**One writer per owner** is a hard rule, not a style. Snapshot state is multi-version: a reader always sees a consistent version. Two writers to the same object, though, either throw `SnapshotApplyConflictException` or lose writes silently. In the prototype, two threads incrementing one counter 40 000 times threw 7 469 conflicts and also lost 9 104 increments without any error, ending at 23 427 (S3b in `run.log`). The structural guard is that every mutator is `internal` or `private` to its owner, and the only public ways in are verbs (`send`, `add`, `reset`) that hand work to the writer.

**Atomic batches.** Each WebSocket frame, and each full resync, is applied in one `Snapshot.withMutableSnapshot { }`. The runtime documents that "prior to returning, any changes made to snapshot state ... are not visible to other threads. When withMutableSnapshot returns successfully those changes will be made visible to other threads and any snapshot observers ... will be notified" (`Snapshot.kt`, runtime 1.13.0). In the prototype, a reader taking snapshots while a writer rewrote 370 cells 3 000 times saw a half-written home 0 times in 16 701 reads with batches, and 26 028 times in 26 522 reads with plain writes (S3). For the user this means a reconnect, an integration reload or a registry change never shows a half-updated home: no room without its cards, no card with an old name and a new state.

### 2.2 `:ha-client`: the live model

`:ha-client` stays a Kotlin/JVM module without Android. It depends on `androidx.compose.runtime:runtime`, which Google Maven publishes for the JVM (`desktopRuntimeElements-published` → `runtime-desktop` 1.13.0, which depends only on androidx.collection, kotlinx-coroutines-core and the stdlib). The prototype is exactly such a module and builds and runs. Android's guidance names this route for data-layer modules: "Enable the Compose compiler on your data layer modules, or tag your classes with @Stable or @Immutable ... This involves adding a Compose dependency to your data layer. However, it is just the dependency for the Compose runtime and not for Compose-UI" (performance/stability/fix). The APK already contains the runtime, so it adds no bytes. The Compose compiler plugin is not needed in `:ha-client`, because the module declares no composables.

Public API (sketch; names follow the glossary; new names are listed in section 12):

```kotlin
public class HomeAssistantClient(
    signIn: SignIn,
    lastKnown: LastKnownState?,          // restored by HomeStore; shown until the first sync
    scope: CoroutineScope,               // the app's scope; the client owns a child job
) {
    public val connection: Connection    // Connected, Reconnecting, Offline
    public val isSignedIn: Boolean       // false once auth_invalid follows a failed refresh
    public val home: Home                // structure from the registries; one immutable value
    public val weather: Weather?         // current weather and forecast
    public fun control(id: ControlId): LiveControl?
    public fun send(command: Command)    // returns at once; the outcome appears on the LiveControls
    public fun setForeground(isForeground: Boolean)
    public fun setNetworkAvailable(isAvailable: Boolean)
    public fun lastKnownState(): LastKnownState   // consistent copy, read in a read-only snapshot
    public fun close()                   // sign-out: closes the socket, cancels the job
}

@Stable
public class LiveControl internal constructor(public val id: ControlId, initial: ControlState) {
    public var state: ControlState by mutableStateOf(initial); internal set   // as Home Assistant reports it
    public var error: CommandError? by mutableStateOf(null); internal set
    internal var pending: Pending? by mutableStateOf(null)
    internal var lastContextId: String? = null           // writer-confined, never read by the UI
    public val isPending: Boolean get() = pending != null
    public val shown: ControlState get() = pending?.expected ?: state       // what a card displays
}
```

`Home`, `Room`, `Level`, `Device`, `Control`, `ControlState`, `Weather` and `LastKnownState` are `@Immutable` `@Serializable` values in app vocabulary. `HomeMapping.kt` is still the one place where Home Assistant terms become app terms. Structure and live values are kept apart on purpose:

- `home` and the map of cells are **one** snapshot value, swapped together when a registry changes or when the set of entity ids in the state machine changes (an entity without a registry entry appears or vanishes). A presenter that resolves `control(id)` therefore recomposes only on structure changes. (The prototype used a `SnapshotStateMap` for the cells, which invalidates the same way, because that map is written only on structure changes.)
- Each `LiveControl` has its own snapshot cells. A state message writes only the cells of the controls it names.

**The writer.** One coroutine owns every write. It consumes a channel of inputs: decoded frames from the socket reader, commands from `send`, timer ticks, connection events. It handles each input in one `withMutableSnapshot`. The socket reader parses JSON (kotlinx.serialization) on `Dispatchers.Default`, off the writer, so a large registry list never delays a tap. The writer is not the main thread. A full resync batch took 1.8 to 5 ms on this sandbox's JVM, which could be 10 to 25 ms on a phone, and the writer keeps that off the frame. The UI thread only reads, and reads are always safe under snapshot isolation. Compose on Android sends apply notifications on the main thread for global writes (`GlobalSnapshotManager.android.kt`). A mutable snapshot notifies apply observers itself when it is applied, so the Recomposer schedules the next frame.

**Sync sequence** (per connection; all on one WebSocket):

1. `auth` with the access token. The refresh is owned by the sign-in decision.
2. `supported_features` `{coalesce_messages: 1}`: Home Assistant may then batch messages into JSON arrays (`connection.py`, `http.py`).
3. Pipelined in one go: `config/area_registry/list`, `config/floor_registry/list`, `config/device_registry/list`, `config/entity_registry/list_for_display` (none needs admin), `subscribe_events` for `area_registry_updated`, `floor_registry_updated`, `device_registry_updated` and `entity_registry_updated` (all in `SUBSCRIBE_ALLOWLIST`, so a non-admin user works too), `subscribe_entities` (the state subscription the frontend's own library uses since 2022.4, `home-assistant-js-websocket/lib/states.ts`), and `weather/subscribe_forecast` for `daily` and `hourly` if a weather entity exists.
4. When the four lists and the first `subscribe_entities` event (which carries every state under `a`) have arrived, the writer builds `Home` and all `ControlState`s and applies them in **one** batch that replaces what was there. Controls that vanished while disconnected disappear in the same batch, as the frontend does with its `replace` flag on `ready`. Only then does `connection` become `Connected`. On the grown instance the whole sequence took 15 ms in the sandbox (local network; 213 KB of JSON).
5. Afterwards, each `subscribe_entities` event (`a` add, `c` diff, `r` remove) is applied in one batch. The diff is partial (`"+"` with `s`, `a`, `c`, `lc`/`lu`; `"-"` with removed attribute keys; `messages.py`), so the writer keeps each entity's last raw state internally and maps the merged result through `HomeMapping`.
6. A `*_registry_updated` event re-fetches that one list after 500 ms of quiet, the same debounce the frontend uses (`ws-entity_registry_display.ts`). The new `Home` is applied in one batch. A device created in Home Assistant appears in its room within about 0.6 s (acceptance 7).

**Connection lifecycle.** While Reconnecting, the client retries with backoff (0.5, 1, 2, 4, 8, 15, then 30 s), and at once when `setNetworkAvailable(true)` or `setForeground(true)` arrives. `:app` reports the network through `ConnectivityManager.registerDefaultNetworkCallback` (`onAvailable`, `onLost`). With no network the state is `Offline`, and the client does not retry until the network returns. `setForeground(false)` closes the socket after a 10 s grace period. Rotation, a quick app switch or the photo picker therefore never drops it, and the phone holds no socket for a backgrounded app that has no widgets or notifications. Home Assistant cancels clients that fall 4 096 messages behind (`MAX_PENDING_MSG`). Parsing off the writer and applying in 0.02 ms per message (prototype, warm) keeps far below that.

### 2.3 Commands, pending and reconciliation

The brief: "Every tap shows effect within 100 ms. Real state reconciles afterwards; on failure the card returns and says why."

A tap calls `send(Command)`. `Command` is a sealed app type (turn on, turn off, set brightness, colour, colour temperature, position, target temperature, lock, unlock, run, media verbs), always with an explicit list of `ControlId`s. The writer:

1. computes the expected state from what the card **shows** and sets `pending` on every targeted `LiveControl` in one batch. The prototype measured 0.69 ms from the tap to the applied batch; the card recomposes on the next frame (S4b: 1 card and the status line recomposed, the screen did not). The effect is on screen within one frame (16.7 ms at 60 Hz) plus draw.
2. maps it to `call_service` with `domain`, `service`, `service_data` and `target: {entity_id: [...]}` (`HomeMapping.kt`). A toggle is always sent as `turn_on` or `turn_off` and never as Home Assistant's `toggle`. `toggle` acts on Home Assistant's current state, which can differ from what the user saw, so it could do the opposite of what they meant.
3. conflates per control. While a command for a control is in flight, a newer command of the same kind (a brightness drag) replaces the queued one, so Home Assistant receives at most one in-flight command and one latest value per control. The card follows the finger anyway, because `pending` shows the latest value at once.

Facts the rules rest on, verified in source and in the lab (`probe/reconcile_probe.log`):

- `call_service` over the WebSocket runs with `blocking=True` and answers `{"context": {"id", "parent_id", "user_id"}}` (`commands.py`). Each command gets a new context (`connection.context`).
- The state change caused by the call carries that context id in the diff's `c` field. In the lab the diff arrived **before** the result: both about 1.5 ms after sending, with `c` equal to the result's context id.
- A state an entity writes within 5 s of the call keeps the call's context (`CONTEXT_RECENT_TIME_SECONDS = 5`, `helpers/entity.py`), so a slow device's later report is still attributable.
- A command that changes nothing (already on), a command to an **unavailable** entity, and a command to a **missing** entity all return success with no state message (`helpers/service.py`: `if not entity.available: continue`; missing ids are only logged).
- Bad data returns an error with a code (`invalid_format`: "expected a percentage between 0 and 100 at 'brightness_pct'"). Errors also carry `translation_key` and `translation_domain`.

Rules, all inside `LiveControl` and all run on the writer:

| Event | Rule |
|---|---|
| send | `pending = Pending(sequence, expected, sentAt)` and `error = null`. A newer send replaces an older pending entry; the older one's result is then ignored. |
| state message | `state` and `lastContextId` are updated. Pending clears if the new state confirms the expectation (brightness within 2 of 255), or if it carries the pending command's context id: Home Assistant's answer wins, for example when it clamps a value. Unavailable clears pending with `error = NotReachable`. |
| result, success | Pending clears if the state already confirms, or if `lastContextId` equals the result's context: the state-before-result order seen in the lab. If the control is unavailable, pending clears with `NotReachable`. Otherwise the context id is remembered and the writer waits. |
| result, error | Pending clears and `error` is set (`Rejected` for every error code: `invalid_format`, `service_validation_error`, `home_assistant_error`, `unknown_error`; the user needs one calm sentence, not the code). The card returns to the real state and says why, with our own copy. |
| tick | Ticks run only while some control is pending or shows an error; they never poll Home Assistant. A success with no confirming state after 5 s clears with `NoResponse`. A missing result after 10 s clears with `NoResponse`. An error is shown for 6 s or until the next tap on that card. |
| connection lost | Pending stays. The resync decides: if the fresh state confirms, pending clears silently; otherwise it clears with `NotConnected`. If there is no resync within 5 s, it clears with `NotConnected`. A command sent while not Connected fails at once with `NotConnected`. Commands are never queued or replayed later: a light should not switch on minutes after the tap. |

The prototype ran each rule as a sequence of atomic steps and printed what the card shows after each step (S4). None of them flickers back:

```
state before result (observed order): off -> on(102) -> on(102) -> on(102)
result before state (slow device):    off -> on(102) -> on(102) -> on(102)
rejected:                             off -> on(255) -> off              error Rejected
accepted, never reported:             off -> on -> on -> on -> off       error NoResponse
drag 40% then 60%, stale report:      off -> on(102) -> on(153) -> on(153) -> on(153) -> on(153) -> on(153)
clamped by Home Assistant:            off -> on(1) -> on(3) -> on(3)
no-op (already on):                   on(102) -> on(102) -> on(102)
becomes unavailable while pending:    off -> on -> Unavailable           error NotReachable
```

The room light and every other multi-control command set `pending` on all their targets in one batch and send one `call_service` with all ids in `target`. Aggregates such as "4 lights on" follow at once, because they read `shown`.

### 2.4 `:layout`: generated layout plus changes

`:layout` stays pure Kotlin with no Compose dependency: `HomeLayout.of(home: Home, changes: List<LayoutChange>, uses: UseCounts): HomeLayout` with self-setup inside. `App` exposes it as derived state:

```kotlin
val layout: HomeLayout? by derivedStateOf {
    client?.let { HomeLayout.of(it.home, layoutChangeStore.changes, useStore.countsAtStart) }
}
```

It recomputes only when the structure or the changes change, never on state messages, and then once for all readers. Self-setup reads `countsAtStart`, a copy frozen once per process, so favourites and rooms never reorder under the user's finger after a tap. `:layout` types are made stable for the Compose compiler through the stability configuration file in `:app` (`stabilityConfigurationFile`), so `:layout` needs no Compose dependency. Gate: if `HomeLayout.of` takes more than 4 ms for the grown instance on the reference phone, it moves to `Dispatchers.Default` behind `snapshotFlow`, and edit mode keeps a dropped card where it was dropped until the new layout arrives. The prototype could not measure this, because self-setup does not exist yet.

### 2.5 Screens: presenters and UiState

One presenter per screen: `@Composable fun <screen>UiState(...): <Screen>UiState`, called inside the screen's navigation entry. It reads owners and the screen's own saveable state and returns an immutable UiState. It launches nothing that must finish: anything that must survive the screen (a command, a write) is a verb on an owner. That is why rotation cannot cancel a command.

The UiState has a fixed shape: **structure as values, live parts as handles.** The rule is "read live values where they are shown", which follows the Android guidance to "defer reads as long as possible" and to use `computedStateOf` or `derivedStateOf` "to limit recompositions" (performance/bestpractices; `computedStateOf` is new and stable in runtime 1.13).

```kotlin
@Immutable data class RoomUiState(
    val name: String,
    val backdrop: Backdrop,
    val roomLight: RoomLightUiState?,            // null when the room has no lights
    val groups: List<GroupUiState>,
    val isGone: Boolean,                         // the room vanished (for example after process death)
) {
    companion object {
        val Gone = RoomUiState("", Backdrop.Generated, null, emptyList(), isGone = true)
    }
}
@Immutable data class GroupUiState(val id: GroupId, val name: String?, val cards: List<CardUiState>)
@Immutable data class CardUiState(
    val control: LiveControl, val type: CardType, val size: CardSize, val name: String, val icon: Icon,
)
@Immutable data class RoomLightUiState(val lights: List<LiveControl>, val isOn: State<Boolean>)

@Composable
fun roomUiState(roomId: RoomId, client: HomeAssistantClient, layout: HomeLayout): RoomUiState {
    val room = layout.room(roomId) ?: return RoomUiState.Gone
    return remember(room, client.home) {
        val lights = room.lights.mapNotNull(client::control)
        RoomUiState(
            name = room.name,
            backdrop = room.backdrop,
            roomLight = lights.takeIf { it.isNotEmpty() }?.let {
                RoomLightUiState(it, computedStateOf { it.any { light -> light.shown is ControlState.On } })
            },
            groups = room.groups.map { group ->
                GroupUiState(group.id, group.name, group.cards.mapNotNull { card ->
                    client.control(card.controlId)?.let { CardUiState(it, card.type, card.size, card.name, card.icon) }
                })
            },
            isGone = false,
        )
    }
}

@Composable
fun LightCard(card: CardUiState, onCommand: (Command) -> Unit, modifier: Modifier = Modifier) {
    val control = card.control
    val shown = control.shown              // the only live read: only this card recomposes
    // :design's light card component takes plain values; the catalog renders it with any state
}
```

Screens take `(uiState, screenState, onCommand: (Command) -> Unit, onChange: (LayoutChange) -> Unit, onOpen/onBack)`. **User intents are values of existing glossary types.** A tap emits a `Command`, an edit emits a `LayoutChange`, and the navigation entry forwards them to `client.send` and `layoutChangeStore.add`. No screen has its own actions type. UI-local state (edit mode on or off, the open sheet, the selected card, drag state, scroll positions) lives in a hoisted `<Screen>State` from `remember<Screen>State()`, the glossary's existing convention, saved with `rememberSaveable` and a `Saver`.

Measured in the prototype (grown instance, 165 cards on one screen, 600 state messages, `run.log` S2, warm round):

| | presenter runs | screen runs | status line runs | card runs | writer apply total | frame work total |
|---|---|---|---|---|---|---|
| This option (cells, handles, `computedStateOf`) | 0 | 0 | 9 | 265 | 11.8 ms | 8.8 ms |
| Baseline (one immutable map replaced per message, values passed down) | – | 600 | 12 | 265 | 36.8 ms | 30.1 ms |

265 of the 600 messages changed a control that has a card, so both variants recompose exactly the cards that changed (the baseline's cards skip through equality). The difference is everything above the cards: this option never re-runs the presenter or the screen for a state message, and the status line runs only when its count changes. Honest reading: on this JVM both are far inside a frame (0.015 ms against 0.05 ms per message), so the gain shows on slow phones, during the room transition (two screens composed at once) and in homes with very chatty sensors, not as a visible difference in a quiet home. The prototype used recorded registries and states with a synthetic churn of 10 messages per second built from the instance's own sensors and lights. The lab itself has almost no idle churn: 0 messages on tidy in 15 s and 2 on grown in 20 s, both camera token rotations; the 193 messages seen once were another agent's verification run.

## 3. Navigation

- **One back stack of screen keys.** `rememberNavBackStack(...)` with `@Serializable` keys implementing `NavKey`: `ConnectKey`, `RoomProposalKey`, `HomeKey`, `RoomKey(roomId)`, `AllRoomsKey`, `SettingsKey` (exactly the glossary's six destinations). Navigation 3 documents that it "persists across configuration changes and process death" (navigation-3/save-state).
- **One navigation file** (`Navigation.kt`, root package) holds `NavDisplay`, the `entryProvider`, the transition specs and all Navigation 3 `Scene` APIs:

```kotlin
@Composable
fun Navigation(app: App) {
    val backStack = rememberNavBackStack(if (app.client != null) HomeKey else ConnectKey)
    SharedTransitionLayout {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            sharedTransitionScope = this,
            entryProvider = entryProvider {
                entry<RoomKey> { key ->
                    val client = app.client ?: return@entry
                    val layout = app.layout ?: return@entry
                    val uiState = roomUiState(key.roomId, client, layout)
                    RoomScreen(
                        uiState = uiState,
                        screenState = rememberRoomScreenState(),
                        onCommand = client::send,
                        onChange = app.layoutChangeStore::add,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                // ConnectKey, RoomProposalKey, HomeKey, AllRoomsKey, SettingsKey alike: presenter, then screen
            },
        )
    }
    LaunchedEffect(app.client == null) {        // signed out, or the sign-in is gone
        if (app.client == null) { backStack.clear(); backStack.add(ConnectKey) }
    }
}
```

- `rememberSaveableStateHolderNavEntryDecorator()` gives every entry its own saveable state, so screen state survives rotation and process death per entry. No `rememberViewModelStoreNavEntryDecorator`: there are no ViewModels.
- **Sheets and edit mode are screen state, not destinations** (glossary: edit mode "is a mode of HomeScreen and RoomScreen"). Back closes the innermost thing first: sheet, then edit mode, then the screen. Both register `NavigationBackHandler` (navigationevent-compose, which Navigation 3 1.2 builds on, with `onBackCompleted` and `onBackCancelled` for predictive back) while they are open, so in-screen back has one mechanism too.
- **The room transition starts in the tap's frame.** Both entries' presenters read in-memory owners, so the room's UiState exists before the transition begins: there is never an empty or loading room during the transition. `NavDisplay` takes the `SharedTransitionScope` and predictive-back specs (`predictivePopTransitionSpec`). The transition itself is a separate decision. One dependency to note there: Navigation 3 1.3.0-alpha lists "Shared elements don't seek during the deferred (gesture) phase" as a known issue; 1.2.2 is what the toolchain fixed.
- A `RoomKey` whose room has vanished (restored after process death, or removed in Home Assistant) gets `RoomUiState.isGone`, and the entry pops itself in a `LaunchedEffect`. No error screen and no crash.

## 4. Errors

Errors are state, shown where they happen, in our own calm copy. Home Assistant's message text is English and technical (`expected int at 'brightness'`), so it is never shown.

| Kind | Where it lives | What the user sees |
|---|---|---|
| A command did not take effect | `LiveControl.error: CommandError` (`NotConnected`, `NotReachable`, `Rejected`, `NoResponse`), written only by the writer | The card shows the real state and a short reason for 6 s or until the next tap (`card_error_<variant>` strings) |
| The link is down | `HomeAssistantClient.connection` | The screen stays as it is. The notice appears only after 2 s of not being Connected, so a resume from the background never flashes it |
| The sign-in is gone | `isSignedIn == false` after `auth_invalid` follows a failed refresh | `App` closes the client, and the back stack becomes `[ConnectKey]`, which says why |
| A screen cannot show its content | a field of its UiState (`isGone`, `Empty`) | The designed empty or gone state |
| A defect | the writer runs under a `SupervisorJob` with a `CoroutineExceptionHandler` that drops the connection and resyncs. A malformed state for one entity maps to `ControlState.Unknown`. Decoding uses `ignoreUnknownKeys` and `coerceInputValues` | One stale moment, then a resync. Nothing is logged in release |

There are no snackbars or toasts and no event channel for errors. Every error has a place on screen, which is why "every state is designed" stays checkable.

## 5. Persistence

No database. One primitive and one pattern:

```kotlin
class JsonFile<T>(private val file: AtomicFile, private val serializer: KSerializer<T>) {
    fun read(): T? = try {
        file.openRead().use { json.decodeFromStream(serializer, it) }
    } catch (_: FileNotFoundException) { null } catch (_: SerializationException) { null }

    fun write(value: T) {
        val out = file.startWrite()
        try { json.encodeToStream(serializer, value, out); file.finishWrite(out) }
        catch (e: IOException) { file.failWrite(out) }
    }
}
```

`AtomicFile` writes to a new file and renames it into place only after the write has completed and synced (android.util.AtomicFile), so a crash or kill mid-write leaves the old file. Each `<Concept>Store` owns one `JsonFile`. It is read once at process start into snapshot state and written from snapshot state by `snapshotFlow { state }.drop(1).conflate().collect { withContext(IO) { file.write(it) } }`:

| Store | File | Written |
|---|---|---|
| `SignInStore` | `sign_in.json` (address plus the access and refresh tokens, encrypted with an Android Keystore key; the scheme belongs to the sign-in decision) | on sign-in, refresh, sign-out |
| `LayoutChangeStore` | `layout_changes.json` | on every change (conflated) |
| `UseStore` | `use.json` | conflated, at most every 10 s |
| `HomeStore` | `home.json`: `LastKnownState(home, states, weather, savedAt)` | when the activity stops, and 2 s after each resync or structure change. Its live copy is the client, so it only reads at start |

Backdrop images are files next to these (`backdrops/<room>.webp`), written the same way and referenced by `LayoutChange`. Camera stills and their rotating access tokens are never persisted: the recorded churn showed `entity_picture` tokens rotating, and `HomeMapping` keeps them out of `ControlState`.

**Cold start without a wait.** `App.onCreate` starts reading all four files in parallel on `Dispatchers.IO`. `MainActivity` calls `setContent` and installs a pre-draw listener on the content view that returns `app.isRestored` ("Return true to proceed with the current drawing pass, or false to cancel", `ViewTreeObserver.OnPreDrawListener`). What shows meanwhile (from Android 12 the system splash, which is dismissed "as soon as your app draws its first frame"; on API 29 and 30 the window background) stays until the first frame is the real Home with the last known state. The root composable renders nothing until `isRestored`, so the back stack is created with the right first key. For the grown instance the prototype measured `home.json` at 68 223 bytes, with a cold decode of 17.2 ms and a warm decode of 2.6 ms on this JVM (S5). A phone is slower; the decode path goes into the startup profile, and the read overlaps process and activity creation. On the very first start after sign-in there is no file, so Home shows its designed loading state (never a spinner) for the length of one sync: 15 ms locally.

A file that fails to decode is treated as absent. For `layout_changes.json` the unreadable file is first renamed to `layout_changes.json.unreadable` rather than overwritten, so a format mistake in a later version cannot silently erase a user's changes.

## 6. Wiring

Manual wiring as Android's own guide describes it, an instance shared through a custom `Application` (training/dependency-injection/manual). The guide's `AppContainer` is folded into `App`, because a container class would only forward.

```kotlin
class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var signInStore: SignInStore; private set
    lateinit var layoutChangeStore: LayoutChangeStore; private set
    lateinit var useStore: UseStore; private set
    lateinit var homeStore: HomeStore; private set
    var client: HomeAssistantClient? by mutableStateOf(null); private set
    var isRestored by mutableStateOf(false); private set
    val layout: HomeLayout? by derivedStateOf { /* section 2.4 */ }

    override fun onCreate() {
        super.onCreate()
        signInStore = SignInStore(filesDir); layoutChangeStore = LayoutChangeStore(filesDir)
        useStore = UseStore(filesDir); homeStore = HomeStore(filesDir)
        scope.launch {
            val signIn = async(Dispatchers.IO) { signInStore.restore() }
            val lastKnown = async(Dispatchers.IO) { homeStore.read() }
            awaitAll(async(Dispatchers.IO) { layoutChangeStore.restore() }, async(Dispatchers.IO) { useStore.restore() })
            client = signIn.await()?.let { HomeAssistantClient(it, lastKnown.await(), scope) }
            isRestored = true
        }
        // network callback -> client?.setNetworkAvailable(..); sign-in loss -> close client, clear sign-in
    }

    fun signIn(signIn: SignIn) { /* store it, create the client */ }
    fun signOut() { /* revoke tokens through the client, close it, clear stores */ }
}
```

`MainActivity` reports `onStart` and `onStop` to `client?.setForeground(...)`, writes `homeStore` on stop, and calls `setContent { AppTheme { Navigation(application as App) } }`. Dependencies travel as parameters: `App` → `Navigation` → each entry's presenter and screen. CompositionLocals carry only design tokens (`LocalPalette`) and what Navigation 3 provides. Every dependency is visible in a signature.

Libraries used: Compose (runtime, UI, foundation, Material 3), Navigation 3 runtime and UI, kotlinx.coroutines, kotlinx.serialization. Not needed: `lifecycle-viewmodel-compose`, `lifecycle-viewmodel-navigation3`, `lifecycle-process`, `core-splashscreen`, `runtime-retain`, Molecule, any DI library.

## 7. How the quoted rules are met

| Rule (verbatim) | How |
|---|---|
| "Lightweight. Home Assistant is the source of truth and executes. The app shows and triggers; it holds no automation, schedules or rules." | The live model mirrors Home Assistant and is replaced on every resync. `pending` is display only and always ends within 5 to 10 s. Commands are never queued or replayed. Layout changes are presentation only. |
| "Cold start shows the last known state at once. On connection loss the screen stays, a discreet note appears, the app reconnects by itself. Actions fail visibly and kindly." | `HomeStore` is restored before the first frame (section 5). On loss the owners keep their state, `connection` becomes Reconnecting, the notice appears after 2 s, and backoff, network and foreground triggers reconnect with an atomic resync. A failed command returns its card with a reason in our own copy. |
| "No wait between tapping the icon and a usable home. The first screen is never a spinner." | The first drawn frame is Home with the last known state; on the first ever start, the designed loading state for about one sync. |
| "Every tap shows effect within 100 ms. Real state reconciles afterwards; on failure the card returns and says why." | `send` sets `pending` in about 1 ms and the card shows it on the next frame. Reconciliation by expectation and Home Assistant's context id; every outcome is covered in section 2.3, without flicker. |
| "Rotation, process death and return from background lose nothing. No crash." | The owners are app-scoped, so rotation does not touch them or in-flight commands, and the socket survives through the grace period. The back stack and screen state are saveable; process death restores them, with the stores from disk. Background: after the grace period the socket closes and reconnects on return while the screen stays. Errors are values, the writer is supervised, a vanished room pops itself. |
| "One pattern per concern: state, navigation, errors, persistence, wiring." | Section 1 table; one owner pattern, one back stack, errors as state, one `JsonFile` store pattern, one composition root. |
| "Stack: current stable Kotlin and Jetpack Compose, an own design system on Material 3 foundations, Navigation 3, coroutines and Flow, kotlinx.serialization. No database and no DI framework while it works without." | Exactly those. Flow is used at the edges (socket frames, `snapshotFlow` to stores, the network callback); the UI collects no flows. No database, no DI framework, no ViewModel. |
| "Modules, dependencies one way: :ha-client (pure Kotlin: sign-in, discovery, WebSocket, registries, state), :layout (pure Kotlin: self-setup and user changes), :design, :app." | `:app` → `:layout` → `:ha-client`, and `:app` → `:design`. `:ha-client` is Kotlin/JVM with the Compose runtime and no Android (see weakness 1). `:layout` has no Compose dependency at all. |
| "Home Assistant: one WebSocket; registries for areas, floors, devices, entities; a state subscription (check what the frontend uses now); actions through call_service with target; forecast through weather/subscribe_forecast. No polling. REST only for sign-in and images." | Section 2.2 sync sequence: one socket, four registry lists plus their update events, `subscribe_entities` (checked: it is what the frontend's library uses), `call_service` with `target.entity_id`, `weather/subscribe_forecast`. The only timers are local reconciliation ticks. REST only for sign-in, area pictures and camera stills. |

## 8. What it costs

**Code**, specific to this option (protocol messages, mapping, sign-in and discovery are needed by every option and not counted):

| Part | Lines (estimate) |
|---|---|
| `LiveControl` with reconciliation | 120 |
| Client writer: sync sequence, registry refresh, resync, reconnect, ticks, conflation | 350 |
| `App`, `MainActivity`, `Navigation.kt` | 250 |
| `JsonFile` and four stores | 200 |
| Six presenters and their UiState types | 750 |
| Total | about 1 700 |

A ViewModel and StateFlow design needs about as much, with ViewModel classes and `combine` chains in place of presenters and handles.

**Dependencies:** the Compose runtime in `:ha-client` (0 bytes in the APK; a 2 MB jar for JVM tests). Two lifecycle artifacts fewer than a ViewModel design.

**Complexity**, the real price. Engineers must understand snapshot semantics: one writer per owner, atomic batches, consistent reads outside composition (`Snapshot.takeSnapshot().enter { }`, as `lastKnownState()` does). They must keep live values as handles in UiState, know that presenters run inside the UI composition, and know the reconciliation table. That is less familiar ground than ViewModel plus StateFlow for most Android engineers, and the mistakes are quiet: a value read too high up costs performance silently, and a second writer loses updates silently. The rules are few and structural (`internal set`, verbs only), but they must be kept.

**Tests** (within section 8 of the brief): protocol tests feed recorded frames into the client and read `LiveControl`s directly, with no composition and no Robolectric. The reconciliation rules are pure functions on `LiveControl`, so a short table-driven test of the section 2.3 sequences fits the "Home Assistant protocol" allowance.

## 9. How it fails

| Situation | Behaviour |
|---|---|
| Home Assistant stops | Socket closes, Reconnecting, notice after 2 s, everything shown stays, taps fail at once with "No connection". On restart: resync in one batch. Entities that integrations have not loaded yet arrive as unavailable and show as such until they load (Home Assistant's own startup behaviour) |
| Phone offline | `Offline` via the network callback, no retries until `onAvailable`, then an immediate reconnect |
| Integration reload (registry storm) | Events are debounced 500 ms, one re-fetch, one batch; self-setup runs once |
| Slow or lagging device | The result arrives and pending stays until the state confirms, at most 5 s, then `NoResponse`; a late report after that still corrects the card |
| Command to an unavailable entity | Home Assistant reports success and does nothing. The card says "Not reachable" at once, because the state is known. Normally the card is not operable while unavailable |
| Malformed message or attribute | That entity becomes `Unknown`; the rest goes on |
| Writer defect (exception) | Supervised: drop the connection, resync. The screen stays |
| Disk full, or write fails | `failWrite` keeps the previous file; the in-memory state stays right; the next change retries |
| Process killed mid-write | `AtomicFile` keeps the previous complete file |
| Room on the back stack no longer exists | `isGone`, the entry pops |
| Sign-in revoked in Home Assistant | `auth_invalid` after a refresh attempt; Connect, saying so |
| Very large home (1 000+ entities) | Structure rebuilds cost more (registry events only). State messages cost the same per message. `home.json` grows to about 200 KB; the cold decode on the critical path grows with it (weakness 4) |

## 10. Weaknesses, honestly

1. **Compose runtime inside `:ha-client`.** The brief says "pure Kotlin". The module stays free of Android and Compose UI, and Android's docs name exactly this dependency for data layers, but a strict reader may count it as a breach. It also ties `:ha-client` to the Compose BOM's runtime version. Fallback if it is rejected: `:ha-client` emits decoded batches as a `Flow`, and `:app` owns the snapshot model with the same writer and the same rules. That costs about 150 lines and a batch vocabulary across the boundary. The user-facing behaviour stays the same.
2. **Discipline over enforcement.** A second writer loses updates silently (S3b), and reading `shown` in a presenter instead of a card silently costs performance. Mitigations: mutators are `internal` or `private`, and the UiState types hold handles, which makes the right thing the easy thing. A careless change can still erode both.
3. **Presenters live in the UI composition.** They cannot hold work that must outlive the screen. The rule "verbs go to owners" covers it, but a `rememberCoroutineScope` in a presenter for a command would be cancelled by rotation. Reviewers must catch it.
4. **The cold decode is on the critical path.** 17 ms cold on this JVM for the grown instance; on a slow phone perhaps 50 to 100 ms before the first frame. It is not measured on a device yet. The sandbox has no emulator, so it is measured on the first emulator run. If it is too slow, `home.json` keeps only non-auxiliary controls (about half), and the decode path joins the startup profile.
5. **The fine-grained gain is real but modest at today's scale** (section 2.5 table). Its main value is structural: presenters and screens are untouched by state churn, and a transition or a scroll never competes with a chatty sensor. A simpler map-based model would also hold 60 fps on most phones in most homes.
6. **The lab cannot show device latency.** The simulated devices answer instantly, so "state before result" is the lab's order. Real Zigbee and cloud devices take the "result before state" path, which the rules cover with Home Assistant's 5 s context window, but no real device was observed.
7. **It departs from Android's architecture guide.** The guide's screen-level state holder is "typically implemented with a ViewModel" and should "retain their state and state processing pipelines across Activity recreation" (topic/architecture/ui-layer/stateholders). Here the presenter is recomputed after recreation from owners that never left memory, which is cheap but different, and new contributors will need the section 2 rules rather than the guide.
8. **`computedStateOf` is new in runtime 1.13** (stable API). If it misbehaves, `derivedStateOf` is the drop-in replacement.

## 11. Evidence

- **Protocol probe** (`probe/reconcile_probe.py`, `probe/reconcile_probe.log`, Home Assistant 2026.11.3, both lab instances): result and state order and context ids; no-op, missing and unavailable targets return success; the `invalid_format` error shape; the grown instance's sync time and sizes (device registry 71 654 B, entity display list 48 732 B, initial states 92 024 B, full sync 15 ms); idle churn. One light on tidy was toggled and restored to off, as found.
- **Prototype** (`prototype/`, Kotlin 2.4.21, Compose compiler plugin, `androidx.compose.runtime:runtime:1.13.0` resolved as `runtime-desktop` in a plain Kotlin/JVM module, kotlinx.serialization 1.13.0; built once under `flock /tmp/zuhause-gradle.lock`, about 45 s): a no-UI composition on the bare runtime (`Harness.kt`: Recomposer, Composition with a no-op applier, `BroadcastFrameClock`, apply notifications; about 60 lines, no third-party library), fed with the grown instance's real registries and states. Results in `prototype/run.log`: S1 and S2 recomposition counts, S3 atomicity, S3b two-writer loss, S4 reconciliation sequences, S4b tap path, S5 last known state size and decode times. The churn is synthetic (`probe/synthetic_churn.py`, seed 7), because the lab has none. Recorded lab data is not committed: it contains camera access tokens.
- **A measurement lesson from the prototype.** The first baseline showed 0 card recompositions, because the Compose compiler skips a composable whose changed parameters are unused in its body. The baseline was fixed to use them. Recomposition counts are only meaningful when every counted composable reads its inputs.
- **Sources**: `sources.txt` lists every page and source file with the lines used (Home Assistant core at 2026.11.3, home-assistant-js-websocket, the frontend, Compose runtime and UI 1.13.0 sources, Android and Navigation 3 docs and release notes).

## 12. Glossary changes this option needs

Following the glossary's own rule, these rows are added before use:

- **Presenter**: replaces the row "Type that holds and changes screen state: `<Screen>ViewModel`" (open point 3). It becomes: "`@Composable fun <screen>UiState(...)`: one per screen, returns `<Screen>UiState`; no type and no ViewModel. User intents leave a screen as `Command` and `LayoutChange` values." The word "presenter" names the role in prose only.
- **Live control** (`LiveControl`): a control's live cell in the client: its state as Home Assistant reports it, the pending expectation and the last error; `shown` is what a card displays.
- **Writer**: the one coroutine in the client that changes the live model (internal name only).
- **Command error** (`CommandError`: NotConnected, NotReachable, Rejected, NoResponse): the value behind "Error" for commands; strings `card_error_<variant>`.
- **Last known state** gets its type name, `LastKnownState`, stored by `HomeStore` in `home.json`.
- **`JsonFile`**: the one persistence primitive under the persistence row.

## 13. Variants considered inside this option, and why not

- **Presenters in their own composition, as Molecule does.** The prototype's `Harness.kt` shows that this takes about 60 lines of bare runtime, so it is cheap. Rejected: `rememberSaveable` would need a hand-made `SaveableStateRegistry`, each screen would run two compositions, UiState would cross compositions as values (losing the leaf reads), and lifecycle would be managed by hand. Its one advantage, presenter tests without UI, is something the brief excludes.
- **`retain` (runtime-retain 1.13.0) or `ViewModel` for screen state.** Not needed: whatever must survive a configuration change is app-scoped, and whatever is screen-local is saveable. `retain` stays available for UI plumbing such as a decoded backdrop cache across rotation, which Android's docs name as its use.
- **`SnapshotStateMap` of states read directly by cards.** One state object for the whole map would invalidate every card on every message. Per-control cells are the point.
- **Writing the live model on the main thread.** It saves one thread hop (under 1 ms), but puts resync batches (several ms on a phone) on the frame.
