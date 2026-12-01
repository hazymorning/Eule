# Architecture and state model

Decided 2026-12-01. Inputs: `work/architecture-and-state/option-1.md`, `option-2.md`, `option-3.md`, `comparison.md`, `challenge.md`, their evidence under `evidence/architecture-and-state/`, and the re-checks in section 7. It binds `:ha-client`, `:layout` and `:app`. The sign-in and connection, layout heuristics, brightness and edit mode, update and room transition decisions fill in their own parts, but they use the five patterns fixed here.

## 1. Decision

One app-scoped `HomeAssistantClient` in `:ha-client` holds the live home as one immutable `Home` in a `StateFlow`. Pending commands and command errors are part of that `Home`. Every input goes through one pure `Home.apply`. The client merges and never removes anything until Home Assistant reports `RUNNING`. It attributes changes to commands by context id. It writes a command as soon as the socket is authenticated and the state subscription is written, never later than 5 s after the tap. In `:app`, the Application class `App` is the only holder of state that more than one screen reads. That state is one immutable `AppState` in a `StateFlow`, changed only by pure reducers on the main thread, with self-setup rerun inside the same funnel. Each concern with its own asynchronous work (Connect, update, backdrop images) is one plain class built by `App`, following the same shape. Each screen derives its `<Screen>UiState` with one pure function. Verbs never suspend: they reduce, then launch in the app scope. Navigation is one Navigation 3 back stack, restored through an explicit serializers module. Errors are values in the state of whoever owns them. Persistence is one `Store<T>`: one JSON file over `AtomicFile`, read before the first frame, which a pre-draw listener holds back until then. Wiring is plain constructor calls in `App.onCreate`, with no ViewModel and no DI framework.

## 2. Reason

- **It is the only combination that keeps the screen through a Home Assistant restart.** While Home Assistant starts, it accepts the socket with a partial state set and an empty device list (option 1 `reconnect.log`; challenge probe: 0 devices during `NOT_RUNNING`). Merge until `RUNNING` is option 1's, and nothing else in the three options survives acceptance 8.
- **Attribution by context id is exact.** Home Assistant gives every state change a call causes the call's context `id`, or `parent_id` further down a chain (option 1 `probe.log`; `helpers/entity.py` `CONTEXT_RECENT_TIME_SECONDS = 5`). Comparing states alone cannot tell our effect from someone else's.
- **The app shell is the smallest that meets the brief.** It is one value, one funnel, one writer, and one store type, with no artifact beyond the fixed stack and Navigation 3. The brief asks for "small surface, no speculative abstraction, no manager, helper or wrapper layers without need". A ViewModel per destination would only forward a derivation for Home, Room, All rooms and Settings (section 4).
- **Pending lives in the client, so a command outlives its screen.** The favourite on Home and the card in the room show the same state in the same frame, and popping a room never loses a command's error.
- **The first frame is the real home.** The stored files are read in parallel with activity creation, and the frame is held only until they are decoded. Every derivation runs synchronously on the current value, so there is no `Loading` state.

## 3. The challenge, weighed

The challenge is right on every point. It does not overturn the favourite, but it changes six rules, and all six are taken.

| Point | Verdict | What changed |
|---|---|---|
| Scores (C2 compared line counts of different scope) | **Right.** Corrected totals: option 1 **3.80**, option 2 **3.80**, option 3 2.80. The shell is chosen on the arguments in section 4, not on the totals | Recorded here |
| D1: a held tap waited for `RUNNING` and failed as "no connection" for about 12 s while the socket was up | **Right.** Re-read in core 2026.11.3: `ActiveConnection.async_handle` calls handlers in order; `handle_subscribe_entities` registers its listener before it returns ("We must never await between sending the states and listening"); `call_service` is an `async_response` scheduled with `eager_start=True` | **A1:** a command is written once the socket is authenticated and `subscribe_entities` has been written on it (5.2.2 step 4, 5.2.4 R3) |
| D2: the 10 s background grace races the cached-apps freezer | **Right.** AOSP: cached apps "are frozen 10 seconds after entering the cached state", and then "the system terminates any active TCP sockets" | **A2:** the last known state is flushed at `Activity.onStop` and use is written on every use; the grace is 5 s and lives in the client; a socket closed by the system is an ordinary reconnect (5.2.2, 5.6.3) |
| D3: `suspend` verbs called from composition are cancelled by recreation | **Right.** Dark theme at sunset, font scale and locale changes all recreate the activity | **A3:** no verb suspends (5.3.4) |
| D4: `App` will become a hub | **Right.** About twenty members follow from the feature list alone | **A4:** the split is fixed now. `AppState` holds only state that more than one screen reads, and Connect, update and backdrop images are plain classes of the same shape (5.3.6) |
| D5: frame evidence comes from a lab that does not churn | **Right** | **A5:** the room transition and scrolling scenarios run with a stated churn rate (section 8) |
| D6: two funnels need a one-writer rule | **Right** | **A6:** only `App` collects the client's flows, and no screen sees the client. The two-hop latency is removed: `App.send` pulls `client.home.value` synchronously after `send` (5.3.4) |
| Switch trigger: per-entry ViewModels if Connect needs in-flight state that must outlive process death | **Not met.** The sign-in favourite is an in-app web view (`work/sign-in-and-connection/comparison.md` 5.1). What must survive (the chosen server and the step) fits in `rememberSerializable`. The web view's own page is restarted after process death with a fresh PKCE verifier and `state`, so a half-typed password is lost. A ViewModel would not save it either: its `SavedStateHandle` holds the same small values, and `WebView.saveState` "no longer stores the display data" (WebView reference) | Shell kept |

Four refinements of my own, found while writing the specification:
1. **The back stack is restored without reflection.** `rememberNavBackStack(configuration, …)` takes a `SavedStateConfiguration` with an explicit `SerializersModule` (Navigation 3 1.2.2 source). This removes the R8 risk the comparison left open (its point 6): the Android-only overload looks up keys with `Class.forName(className).kotlin.serializer()`.
2. **Edit mode is one app-wide value.** The brightness and edit-mode favourite fixes "one app-wide edit mode (`isEditing`, saved with the back stack)". It is therefore saveable state next to the back stack in `AppNavigation`, not per-entry state.
3. **`Connection.Starting` is a fourth value.** It means the socket is authenticated, commands go through, and Home Assistant is still starting. During a restart the notice can then say what is true, instead of "reconnecting" for about 12 s while taps work (glossary addition proposed).
4. **The undo snapshots and the room proposal answer share `layout_changes.json` with the changes.** The edit-mode decision puts undo "in the same atomic write". The layout decision says the proposal answer "is stored beside the changes" and survives every reset. One record in one file keeps all three atomic.

## 4. Alternatives and why not

- **Option 1 whole** (ViewModel per destination, `AppContainer`, DataStore, `core-splashscreen`, `lifecycle-process`). Its client is kept whole. Its shell is not, for three reasons:
  - Four of six ViewModels would only forward a derivation, which is the wrapper layer the brief forbids.
  - Everything that must outlive recreation already lives in `App` or a concern class.
  - Three of its four artifacts do jobs that 10 to 40 lines do here. `AtomicFile` gives the atomic replace. A pre-draw listener is exactly what `setKeepOnScreenCondition` does (`SplashScreen.kt` lines 283–289). The `Activity.onStop` flush makes `ProcessLifecycleOwner` unnecessary.
- **"Option 1 slimmed"** (this decision's client and stores, with a ViewModel per Navigation 3 entry instead of the screen-facing verbs on `App`). It is the strongest alternative and costs one artifact (`lifecycle-viewmodel-navigation3`). It loses because its one advantage, a lifecycle-correct home for one screen's work that survives process death, is needed only by Connect, and A4 plus `rememberSerializable` cover Connect (section 3). It remains the exit if that ever stops holding. The exit is cheap because derivations and reducers carry over unchanged. It must then replace the shell everywhere at once, never screen by screen.
- **Option 2 whole.** Its container is kept. Its client rules are not: replacing on the first snapshot wipes rooms during a Home Assistant restart (F1), and reconciling by comparing states is approximate (F8).
- **Option 3** (snapshot state cells, composable presenters):
  - It does not compile in `:ha-client` as the skeleton builds it: Compose runtime 1.13 is Java 11 bytecode against the module's `-Xjdk-release=1.8` (F2).
  - A second writer loses updates silently: 9 104 lost increments, measured by the option itself (F7).
  - Its frame saving is real, but about 1 ms per message on a slow phone (F6).
  - Its good ideas carry over without its container: the background grace, conflation per control, `turn_on`/`turn_off` instead of `toggle`, and setting an unreadable changes file aside.

## 5. Specification

Names follow `glossary.md`. Home Assistant words appear only where `:ha-client` internals are specified. New names are listed at the end and must enter the glossary before code uses them.

### 5.1 Data flow

```
Home Assistant ══ one WebSocket ══► :ha-client  HomeAssistantClient (app scope, Dispatchers.Default)
   ▲                                   home: StateFlow<Home?>   connection: StateFlow<Connection>
   │                                   every input: home.update { it.apply(input) }   (pure, tested)
   └── call_service (target.entity_id) ◄── send(command) ◄───────────────────────────────┐
                                        │                                                │
filesDir/*.json ─ Store<T>.read ─► App.restore ─► App.reduce { pure AppState -> AppState }  (main thread)
                                        │   reruns SelfSetup (:layout) when structure / use snapshot / changes change
                                        ▼                                                │
                                MutableStateFlow<AppState> ──► Store<T>.write (IO, conflated)
                                        │                                                │
                AppNavigation: collectUiState(app.state, ::homeUiState) …                │
                                        ▼                                                │
                HomeScreen(uiState, onSend = app::send, onChange = app::change, …) ─taps─┘
```

Dependencies run `:app` → `:layout` → `:ha-client`, and `:app` → `:design`. No screen and no composable below `AppNavigation` sees `HomeAssistantClient`, a `Store` or `App`.

### 5.2 State in `:ha-client`

#### 5.2.1 Public API

```kotlin
public class HomeAssistantClient(
    signIn: StateFlow<SignIn?>,             // null = signed out
    saveSignIn: (SignIn?) -> Unit,          // after an access token refresh; null when the sign-in is gone
    lastKnown: HomeRecord?,                 // already read from home.json
    routes: StateFlow<Routes>,              // from :app's PhoneRoutes (sign-in decision S1); no route = Offline
    isStarted: StateFlow<Boolean>,          // true while MainActivity is started
    errorDuration: Duration,                // :design duration token, how long a command error shows
    scope: CoroutineScope,                  // App's scope with Dispatchers.Default
    // plus what the sign-in and connection decision adds (S1): announcements, the local network permission, the package name
) {
    public val home: StateFlow<Home?>              // null only with no last known state and no load yet
    public val connection: StateFlow<Connection>   // Connected, Starting, Reconnecting, Offline
    public fun send(command: Command)              // returns at once; the effect is in `home` when it returns
    public fun lastKnown(): HomeRecord?            // reported states only, never pending expectations
}
```

- `Home` is a plain class with a `public` getter per field and an `internal` constructor. It is not a data class: equality is identity, so a `StateFlow` emission never compares hundreds of states.
- Public fields:
  - `name: String` (home name)
  - `levels: List<Level>`
  - `rooms: List<Room>`, one per area; `:layout` decides which are shown
  - `devices: List<Device>`
  - `controls: Map<ControlId, Control>`
  - `weather: Weather?`
  - `states: Map<ControlId, ControlState>`: the reported states, with pending expectations laid over them
  - `pending: Set<ControlId>`
  - `errors: Map<ControlId, CommandError>`
  - whatever further structural fields the layout heuristics decision lists (its §2.2, for example what Home Assistant's `usage_prediction/common_control` returns)
- `public fun Home.hasSameStructure(other: Home?): Boolean` returns true when `levels`, `rooms`, `devices`, `controls` and `weather`'s control are the same *objects*. `apply` keeps those instances unless a registry list or a structural attribute changed (group members, capabilities, kind, unit), so the check costs O(1). A state change creates only a new `states` map.
- `apply` returns `this` when an input changes nothing.
- `HomeRecord` is `@Serializable` and uses app terms only: `version: Int`, the structure, reported `states`, weather and forecast, and `savedAt`. It holds no raw attributes, no pending and no errors.
- `Connection` is an enum: `Connected` (the home on screen is live and authoritative), `Starting` (authenticated; Home Assistant is not yet `RUNNING`; commands are written), `Reconnecting` (the link is down and the client is retrying), `Offline` (the phone has no route).
- `CommandError` is sealed: `NotConnected`, `ConnectionLost`, `TimedOut`, `NoEffect`, `Rejected(reason: String?)`. `reason` is Home Assistant's `message`, and the copy pass decides whether it is shown.
- `Command` is sealed, with one subtype per thing a tap asks: `TurnOn`, `TurnOff`, `SetBrightness`, `SetColour`, `SetColourTemperature`, `SetPosition`, `Open`, `Close`, `Stop`, `Lock`, `Unlock`, `SetTemperature`, `Play`, `Pause`, `Run`, …, each with `controls: List<ControlId>`. The card family owners add subtypes through the glossary. There is no `Toggle`: the card sends `TurnOn` or `TurnOff` from the state it shows, because Home Assistant's `toggle` flips whatever the device is at when the call arrives.
- **One writer.** `home` and `connection` are `MutableStateFlow`s private to the client. Every change is `home.update { it.apply(input) }`. Kotlin's documentation says `update` "updates the value atomically" and its function "may be evaluated multiple times", which is one more reason `apply` must be pure. Side effects follow the `update` and never happen inside `apply`: writing to the socket, arming a timer, writing a held command.
- **Inputs to `apply`:** a registry list; the config (`get_config`, `core_config_updated`); the state snapshot; a state diff; a forecast; a command sent; a command written; a command answered; a confirmation window over; a timeout; an error expired; the socket authenticated; the subscription written; the connection lost; Home Assistant running. The tests the brief asks for go here: `HomeAssistantClientTest` feeds fixtures recorded from the tidy and grown instances on virtual time.

#### 5.2.2 Connection sequence

The client starts its connection loop in `scope` when it is built and runs it for the life of the process. The socket is wanted while `signIn != null` and `isStarted` is true or turned false less than `BackgroundGrace` (5 s) ago. The grace lives here, not in `:app`: `:app` may hold no numbers outside `:design` tokens (token check, `state.md`). When the socket is no longer wanted, the client closes it with code 1000 and handles open commands by R9. When `signIn` turns null (sign-out, or the sign-in is gone), it also ends held commands and sets `home` to null, because the server is forgotten. Each pass does this:

1. Wait until the socket is wanted and a route exists. Meanwhile `connection = Offline` without a route, else `Reconnecting`.
2. Refresh the access token when it expires within 60 s. The sign-in decision's refresh table governs, including "never retry a refusal". A refusal that means signed out calls `saveSignIn(null)`.
3. Open the one WebSocket at the address the connection decision chooses. Use OkHttp `pingInterval(10 s)`: "If the server does not respond to each ping with a pong within interval, this client will assume that connectivity has been lost … the connection is canceled" (OkHttp 5.5.1 `OkHttpClient.kt`). Then send `auth`. On `auth_invalid`, refresh once and retry; then proceed as in step 2.
4. On `auth_ok`, send `supported_features {coalesce_messages: 1}`, then `subscribe_entities`. From here the socket is **ready to send** (5.2.4). `connection` stays `Reconnecting` until step 6 decides, so a slow load over mobile data is never called "starting".
5. Send `subscribe_events` for `core_config_updated`, `area_registry_updated`, `floor_registry_updated`, `device_registry_updated` and `entity_registry_updated`. All five are on the non-admin allowlist (`auth/permissions/events.py`). Then send `get_config`, `config/area_registry/list`, `config/floor_registry/list`, `config/device_registry/list` and `config/entity_registry/list` (amended 2026-12-01: the layout decision, its D1, needs the full list, because only it separates the user's entity name from the integration's), plus the layout decision's `usage_prediction/common_control` once, at the first load of a running server after sign-in (that decision's rule: fetched once and frozen). For the weather control that feeds `Weather` (the first one), send `weather/subscribe_forecast` with `forecast_type` `daily` and with `hourly`; again after every load and whenever that weather control changes, because a subscription sent while the server starts may reach a weather control that is not loaded yet.
6. If `get_config.state == "RUNNING"`, apply the lists, the snapshot and the config **authoritatively**: anything missing is removed. Then set `connection = Connected` and reset the backoff. Otherwise apply them **merge-only** (5.2.3) and set `connection = Starting`.
7. Process frames. A diff updates `states`. A registry event refetches that one list after 500 ms of quiet (the frontend's `ws-*_registry.ts`). `core_config_updated` refetches `get_config`. Nothing is polled.

On close or failure, set `Reconnecting`, or `Offline` without a route. Commands in flight follow R9. Wait by the sign-in decision's schedule (S9.3: 1, 2, 4, 8, 16 s, then every 30 s, each with ±20 % jitter); amended 2026-12-01, because the two decisions disagreed and S9.3 is the one written for address candidates. The schedule starts again once a pass has loaded the home (not merely reached `auth_ok`, so a failure after the load that repeats every time still backs off), and the wait ends at once, starting the schedule again, when a route changes, when `isStarted` turns true, or when discovery sees the server. Any exception inside a pass ends that pass and counts as a close. Nothing escapes the loop. A socket the system closed while the process was frozen is detected by the ping or the close and handled as an ordinary close.

#### 5.2.3 Merge until `RUNNING`

- While Home Assistant's state is not `RUNNING`, `apply` adds and replaces but never removes rooms, devices, controls or states that are missing from a list or from the snapshot.
- When `core_config_updated` reports `RUNNING` (`core.py` lines 622–623 fire it right after `set_state(CoreState.running)`), the client refetches `get_config` and the four lists, sends `unsubscribe_events` for the old state subscription and then `subscribe_entities` again. It applies the lists and the new snapshot authoritatively, and sets `Connected`. The new snapshot holds every state at that moment, so nothing that changed between the two subscriptions is missed. Attribution keeps working across the swap, because each control's context comes with its state in the snapshot.
- The first sign-in finishes only on an authoritative `Home`, so self-setup never sees a half-started server.

#### 5.2.4 Commands: pending, reconciliation, error

`send(command)` runs on the caller's thread (main) and changes `home` before it returns.

| Rule | When | Effect |
|---|---|---|
| **R1 Offline** | `connection == Offline` | `errors[c] = NotConnected` for each target. Nothing is shown as pending, nothing is held |
| **R2 Show** | Otherwise | For each target `c` with an expectation `expect(command, reported[c])`: `pending += c` and `states[c] = expected`. For `Run` (scene, script) and other commands without an expectation: `pending += c` only. `errors -= c` |
| **R3 Write or hold** | Socket ready to send (5.2.2 step 4) | Write `call_service` with `target.entity_id` listing every target. Otherwise hold it. A held command is written the moment the socket becomes ready. If that has not happened 5 s after the tap, pending ends, `errors[c] = NotConnected`, and the command is dropped **unwritten**. It is never written later |
| **R4 Latest wins** | A target already has an unanswered command | The new command becomes the single queued one, replacing any earlier queued one, and its expectation replaces the earlier one at once. It is written when the earlier one is answered. A brightness drag therefore writes at most one message per round trip |
| **R5 Attribution** | Every state change and every answer | The client keeps each control's current context `(id, parentId)`. A change is attributed to a written command with context `X` when `id == X` or `parentId == X`, or when the reported state equals the command's expectation |
| **R6 Confirmed** | First attributed change for `c` | Pending ends. The card shows the reported state, which may be transitional (`locking`) or clamped |
| **R7 Window** | Answer `success: true`, nothing attributed within 5 s | Pending ends. If `reported[c] != expected`, then `errors[c] = NoEffect`; this covers Home Assistant silently skipping an unavailable or missing target |
| **R8 Rejected** | Answer `success: false` | Pending ends, `errors[c] = Rejected(message)`, even if a change was already attributed. During `Starting`, a call to a component that has not loaded yet answers `not_found` and lands here |
| **R9 Lost** | The socket closes with a *written* command unanswered | Pending ends and `errors[c] = ConnectionLost`, because it may or may not have happened. An answered but unattributed command ends silently, and the resync shows the truth. A *held* command keeps its 5 s budget across the close |
| **R10 Timeout** | Written, no answer and no attributed change within 10 s | Pending ends and `errors[c] = TimedOut`. An answer that arrives up to 30 s after writing still applies R8 |
| **R11 Error clears** | The next command to `c`, the reported state reaching the failed command's expectation, or `errorDuration` after it was set | The error is removed |

- `expect(command, reported)` is defined per card family in `:ha-client` next to `Command`. `TurnOn` gives on and keeps brightness. `SetBrightness(p)` gives on at `p`. `Lock` gives locking. `Run` gives none.
- Nothing is queued across the 5 s hold and nothing is retried. "Home Assistant … executes": a command never outlives the moment the user is watching.

#### 5.2.5 Parameters in `:ha-client`

| Parameter | Value | Source |
|---|---|---|
| Hold a command while not ready to send | 5 s from the tap | the favourite's rule 3; option 2 `reducer_proto.log` case O |
| Confirmation window | 5 s after the answer | `helpers/entity.py` `CONTEXT_RECENT_TIME_SECONDS = 5` |
| Answer timeout / late answer accepted | 10 s / 30 s after writing | option 1; demo locks answer after 2 s |
| Ping interval and pong timeout | 10 s | OkHttp `pingInterval`; server heartbeat 55 s (`http.py`) |
| Reconnect delay | 1, 2, 4, 8, 16 s, then 30 s, ±20 % jitter; reset after a load; at once on a route change, when `isStarted` turns true, or when discovery sees the server | sign-in decision S9.3 (amended 2026-12-01; was `min(attempt, 5)` s) |
| Background grace (`BackgroundGrace`) | 5 s after `isStarted` turns false, then the socket closes | challenge A2: below the 10 s freezer delay (AOSP cached-apps freezer) |
| Registry refetch debounce | 500 ms | frontend `ws-*_registry.ts` |
| Access token refresh margin | 60 s before expiry; access tokens last 30 min | `auth/const.py` `ACCESS_TOKEN_EXPIRATION = timedelta(minutes=30)` |
| Command error display | `errorDuration`, a `:design` duration token; 5 s until the design specification sets it | design specification |

### 5.3 State in `:app`

#### 5.3.1 `AppState` (root package, `AppState.kt`)

```kotlin
data class AppState(
    val isRestored: Boolean = false,            // stored files have been read
    val isSignedIn: Boolean = false,            // tokens never enter AppState
    val home: Home? = null,                     // copied from the client, never changed here
    val connection: Connection = Connection.Reconnecting,
    val isNoticeShown: Boolean = false,         // connection not Connected for NoticeDelay; the notice shows `connection`
    val changes: LayoutChangeRecord = LayoutChangeRecord(),  // changes, undo snapshots, proposal answer
    val use: UseRecord = UseRecord(),           // counted live, persisted
    val useAtStart: UseRecord = UseRecord(),    // the snapshot self-setup ranks by
    val generated: GeneratedLayout? = null,     // SelfSetup output for (home structure, useAtStart)
    val layout: HomeLayout? = null,             // generated plus changes
)
```

- It holds only what more than one screen reads, or what navigation reads.
- `UseRecord`, `GeneratedLayout`, `HomeLayout`, `LayoutChange`, `SelfSetup` and the proposal answer are `:layout`'s types. Their content is the layout heuristics decision's. This decision fixes only when they are computed.
- `LayoutChangeRecord` (in `:layout`) is `@Serializable`: `version: Int`, `serverId: String`, `changes: List<LayoutChange>`, `undo: List<List<LayoutChange>>` (at most 20, cleared on Done; the edit-mode decision), and `proposalAnswer`, which survives every reset.

#### 5.3.2 Reducers

All are pure top-level functions `AppState.<verb>(…): AppState` in `AppState.kt`, except those `:layout` owns (`LayoutChangeRecord.with(change)`, `.undone()`, `.reset(scope)`). They are total: no exceptions, and unknown ids are ignored.

`App.reduce` is the single funnel:

```kotlin
private fun reduce(transform: (AppState) -> AppState) {
    val old = mutableState.value
    var new = transform(old)
    val home = new.home
    if (home != null && (!home.hasSameStructure(old.home) || new.useAtStart !== old.useAtStart || new.generated == null)) {
        new = new.copy(generated = SelfSetup.generate(home, new.useAtStart, now()))
    }
    if (new.generated !== old.generated || new.changes !== old.changes) {
        new = new.copy(layout = new.generated?.with(new.changes.changes))
    }
    mutableState.value = new
}
```

- Self-setup reruns on a new device, a registry change, a new use snapshot (start and return), and nothing else. A state change never reruns it. A change reruns only `with(changes)`.
- **Self-setup gate.** `SelfSetup.generate` runs inside `reduce` on the main thread. If the first emulator run measures it above **4 ms** on the grown instance, it moves to `Dispatchers.Default`: `reduce` then keeps the old `generated` and launches the generation, and a reducer `generated(result, forStructure)` applies the result if the structure is still the same. The order of the funnel does not change.

#### 5.3.3 Collecting the client (A6)

`App` alone collects:

```kotlin
scope.launch { client.home.collect { home -> reduce { it.copy(home = home) } } }
scope.launch { client.connection.collect { c -> reduce { it.copy(connection = c) } } }
scope.launch {
    client.connection.map { it == Connection.Connected }.distinctUntilChanged()
        .transformLatest { connected -> if (connected) emit(false) else { delay(NoticeDelay); emit(true) } }
        .collect { shown -> reduce { it.copy(isNoticeShown = shown) } }
}
```

`NoticeDelay` is 1 s, a `:design` duration token. The frontend shows its "connection lost" toast after 1000 ms (`disconnect-toast-mixin.ts`). While the notice is visible it follows `connection` (Starting, Reconnecting or Offline).

#### 5.3.4 `App` verbs

There are no `suspend` verbs (A3). Each verb reduces and then launches its effect in `scope`. Its outcome is a value in state.

| Verb | Body |
|---|---|
| `start()` | `isStarted.value = true` (the client connects); `reduce { it.copy(useAtStart = it.use) }` once restored |
| `stop()` | `isStarted.value = false` (the client closes after its grace); flush (5.6.3) |
| `send(command: Command)` | `client.send(command)`, then `reduce { it.copy(home = client.home.value, use = it.use.counted(command.controls, it.layout, now())) }`. The synchronous pull puts the expectation into the next frame, without waiting for a collector hop |
| `change(change: LayoutChange)` | `reduce { it.copy(changes = it.changes.with(change)) }` (records an undo snapshot) |
| `undo()` | `reduce { it.copy(changes = it.changes.undone()) }` |
| `finishEditing()` | `reduce { it.copy(changes = it.changes.withoutUndo()) }` |
| `reset(scope)` | `reduce { it.copy(changes = it.changes.reset(scope)) }`; scopes as the layout decision fixes them (card, room, Home, everything) |
| `confirmProposal(answer)` / `skipProposal()` | `reduce { it.copy(changes = it.changes.copy(proposalAnswer = …)) }` |
| `signOut()` | Revoke through the client (the sign-in decision's revocation rules (S8)). Delete `sign_in.json` and `home.json`. Set `signIn` to null. `reduce { AppState(isRestored = true, changes = it.changes, use = it.use) }` |

- Commands run in the client's scope, store writes in `scope`. Neither is tied to a screen.
- `App` exposes `state: StateFlow<AppState>`, the verbs, and the concern classes. Nothing else is public. Its review limit is 300 lines. Crossing it means a new concern class (5.3.6), never a ViewModel.

#### 5.3.5 Screens

- Each screen file holds one pure function: `fun homeUiState(state: AppState): HomeUiState`, `fun roomUiState(state: AppState, room: RoomId): RoomUiState?`, `allRoomsUiState`, `settingsUiState(state, update: UpdateState)`, `connectUiState(state, connect: ConnectState)`, `roomProposalUiState(state)`.
  - A `null` result means the subject is gone (5.4).
  - `cardUiState(card, home)` in package `card` is shared by Home's favourites and the room. A card shows `home.states[id]`, `isPending = id in home.pending` and `error = home.errors[id]`.
  - The status line and the lights-on count read the same `home.states`, so they move with the tap.
- `collectUiState`, defined once in `AppNavigation.kt`:

```kotlin
@Composable
fun <S, T> StateFlow<S>.collectUiState(derive: (S) -> T): State<T> =
    remember(this) { map(derive).distinctUntilChanged() }
        .collectAsStateWithLifecycle(initialValue = remember(this) { derive(value) })
// and one overload taking two StateFlows and derive: (S1, S2) -> T, through combine
```

- The initial value is derived synchronously from `value`, so the first composition has content. `collectAsStateWithLifecycle` is from lifecycle-runtime-compose 2.11.1.
- **Stability.**
  - UiState types are immutable data classes in `:app` holding only primitives, `String`, enums, `:app` types and lists of those.
  - Per-card `CardUiState` is passed to each card on its own, so an unchanged card skips by `equals`.
  - `:ha-client` and `:layout` id value classes and enums go into `app/stability_config.conf`. No collection-holding class goes there, and none is annotated `@Immutable`. The Compose stability guide warns that under strong skipping this "can take longer than recomposing" (developer.android.com/develop/ui/compose/performance/stability/fix).
- **Thread.** Derivation runs on the main thread. The remedy, if frame statistics show a cost, is `flowOn(Dispatchers.Default)` inside `collectUiState`, keeping the synchronous initial value. It is applied once, for every screen.
- **Screen-local state.** Scroll positions, drag offsets, typed text, the open details sheet (`ControlId?`), the edit-mode sheet state (`EditState`, `@Serializable`), and Connect's step and chosen server use `rememberSaveable`, or `rememberSerializable` for serializable types (compose runtime-saveable 1.13.0). Each stays below a few kilobytes, well under the 50 KB guidance for saved state.
- Screens are stateless functions of `UiState` plus `on<Verb>` lambdas. The render harness and the catalog call the same derivations on an `AppState` built from a live `Home`, or pass `UiState` values directly for component states.

#### 5.3.6 Concern classes (A4)

Each is a plain class built in `App.onCreate` from constructor parameters. It never receives `App`. It exposes one `state: StateFlow<<Concern>State>` of an immutable value, changed only through pure reducers under `MutableStateFlow.update`. Its verbs do not suspend and launch in the app scope. The screen that shows it derives its UiState from `app.state` and the class's state through the two-flow `collectUiState`.

| Class | Owner decision | Holds | Verbs (shape) |
|---|---|---|---|
| `Connect` | sign-in and connection | servers found, the server chosen, the sign-in step, `error` | `startDiscovery()`, `stopDiscovery()`, `choose(address)`, `signIn(code)` (code exchange, then `App`'s `signedIn(signIn)` callback, passed in as a lambda) |
| `Update` | update mechanism | check, download, verify and install progress, `error` | `check()`, `download()`, `install()` |
| `BackdropImages` | backdrop and edit mode | the copy of a picked image in progress, `error` | `copy(uri)`, then `change(SetImage …)` through a lambda; deletes files no change references at start |

- Discovery is the only work tied to a screen. Connect's entry calls `LifecycleStartEffect(Unit) { connect.startDiscovery(); onStopOrDispose { connect.stopDiscovery() } }` (lifecycle-runtime-compose 2.11.1). NSD then never runs in the background, and its results stay in `ConnectState` across recreation.
- `App.signedIn(signIn)`:
  1. Writes `sign_in.json` and sets the `signIn` flow.
  2. If `changes.serverId` differs from the new server id, renames `layout_changes.json` and `use.json` aside (5.6.2) and resets them in state.
  3. Reduces `isSignedIn = true`.

  The client then connects by itself (5.2.2).

### 5.4 Navigation

- **Keys** in `AppNavigation.kt`, each `@Serializable` and implementing `NavKey`: `ConnectKey`, `RoomProposalKey`, `HomeKey`, `AllRoomsKey` and `SettingsKey` are `data object`s, and `RoomKey(val roomId: RoomId)` is a `data class`. `RoomId` is a `@Serializable` value class.
- **One back stack**, from `rememberNavBackStack(navKeyConfiguration, startKey)`. The configuration is `SavedStateConfiguration { serializersModule = SerializersModule { polymorphic(NavKey::class) { subclass(…) /* all six */ } } }`. That overload "survives process death and configuration changes" without reflection (navigation3-runtime 1.2.2 `RememberNavBackStack.kt`).
- **Start key**, computed once restored: `ConnectKey` if not signed in, else `HomeKey`. `AppNavigation` composes nothing until `isRestored`, which is also when the first frame is released (5.7).
- **`NavDisplay`** uses only its default `rememberSaveableStateHolderNavEntryDecorator()`. `onBack = { backStack.removeLastOrNull() }`. `sharedTransitionScope` and the three transition specs belong to the room transition decision.
- **Edit mode** is `var isEditing by rememberSaveable { mutableStateOf(false) }` next to the back stack in `AppNavigation`. It is passed to the Home and Room entries with `onEdit` and `onFinishEditing` (the latter also calls `app.finishEditing()`). Rotation and process death keep it, and the undo snapshots come back from `layout_changes.json`.
- **User navigation** goes through lambdas created in `AppNavigation`: `onOpenRoom = { id -> backStack.addIfResumed(RoomKey(id)) }` and so on. `addIfResumed` is a private extension that adds only while the calling entry's lifecycle is `RESUMED`, so a double tap during a transition cannot push twice.
- **State-driven navigation** is one `LaunchedEffect` in `AppNavigation`, keyed by `isSignedIn` and `home != null`, plus the per-entry rule below:
  1. Not signed in and top ≠ `ConnectKey`: `setAll(ConnectKey)`.
  2. Top = `ConnectKey`, signed in, and `home != null` (the first authoritative load is done): `setAll(RoomProposalKey)` when the layout says a proposal is due and none is answered, else `setAll(HomeKey)`.
  3. A `RoomKey` entry whose `roomUiState` returns `null` (the room vanished) removes its own key in a `LaunchedEffect(Unit)` and draws nothing.
  4. Confirming or skipping the proposal calls the verb and then `setAll(HomeKey)` from the lambda.

  `setAll(key)` adds the key, then removes everything below it, so the stack is never empty.
- **Back order.** Handlers are `NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = …, onBackCompleted = …)` from navigationevent-compose 1.2.0. They are called unconditionally, because "the one that is composed *last* among all enabled handlers will be invoked". Inside an entry the edit-mode handler is composed first and the sheet handler last. So back closes the sheet, then leaves edit mode where the edit-mode decision enables that, then pops through `NavDisplay`. With an open sheet in a room in edit mode, back closes the sheet first. The edit-mode decision fixes which screens leave edit mode on back; default: Home leaves it, Room pops and stays in edit mode.
- Details sheets and edit mode are never destinations. The glossary fixes six screens.

### 5.5 Errors

Errors are values, never events, and never exceptions across a module boundary. There is no `Channel`, no `SharedFlow` and no callback carrying an error to the UI. Each error lives in the state of whoever owns it, and the next attempt or a timer clears it.

| Error | Where | Shown as |
|---|---|---|
| A command did not take effect | `Home.errors[ControlId]: CommandError` (R1, R3, R7–R10), cleared by R11 | The card returns to its real state and says why (`card_error_<variant>` copy) |
| The connection is not Connected | `AppState.isNoticeShown` after 1 s, with `connection` | The notice; the screen stays |
| The sign-in is gone | `signIn == null` → `isSignedIn = false` | Navigation to Connect (5.4 rule 1); Connect opens with the server filled in |
| Discovery, address check, sign-in | `ConnectState.error` | On Connect |
| Update | `UpdateState.error` | In Settings |
| Backdrop image copy | `BackdropImagesState.error` | In the edit sheet |
| A screen's subject is gone | Derivation returns `null` | The entry pops itself |
| A stored file is unreadable | `Store.read` returns `null` after setting the file aside (5.6.2) | Nothing; the app starts from the default for that file |
| Unexpected server data | Mapping is total: unknown becomes `ControlState.Unknown` or a generic card; an unknown frame type is ignored | Nothing, or the notice if a pass breaks for more than 1 s |

- There is no catch-all handler. Reducers, derivations and mappers are total. The only boundary that catches is one connection pass (5.2.2), because I/O fails by nature.
- A programming defect crashes in debug and is found by the acceptance runs, not hidden.

### 5.6 Persistence

#### 5.6.1 `Store<T>` (root package, `Store.kt`)

```kotlin
class Store<T : Any>(
    file: File,
    private val serializer: KSerializer<T>,
    private val encryption: Encryption? = null,   // only for sign_in.json; the sign-in decision builds it
) {
    private val atomicFile = AtomicFile(file)     // android.util.AtomicFile
    private val lock = Mutex()
    suspend fun read(): T?                        // Dispatchers.IO; null if missing or unreadable (5.6.2)
    suspend fun write(value: T)                   // Dispatchers.IO, under lock: startWrite, encode, finishWrite; failWrite on IOException
    suspend fun delete()
}
private val StoreJson = Json { ignoreUnknownKeys = true; coerceInputValues = true }
```

- `AtomicFile` "guarantees file integrity by ensuring that a file has been completely written and sync'd to disk before renaming it" (Android reference). A file is therefore whole or the previous version.
- Stored types use plugin-generated serializers only. The one exception is `TolerantListSerializer<T>(element: KSerializer<T>)` for `LayoutChangeRecord.changes` and its undo lists. It decodes element by element and drops an unreadable element, so one bad change never loses the others. Every `LayoutChange` subtype carries a fixed `@SerialName`.
- Every record carries `version: Int`. A file with a higher version than the app knows is read as unreadable.

#### 5.6.2 Files

All files are in `Context.filesDir`, except `sign_in.json`, which the sign-in decision places in `noBackupFilesDir`.

| File | Value | Written | Unreadable |
|---|---|---|---|
| `sign_in.json` | `SignIn` (sign-in decision's record), encrypted AES-256-GCM with a Keystore key | at sign-in and after a refresh (conflated); deleted at sign-out | signed out; Connect with the server filled in |
| `home.json` | `HomeRecord` from `client.lastKnown()` | when `connection` becomes `Connected` (an authoritative load), on every structural change, and at `stop()`; never on a plain state change | start without a last known state |
| `layout_changes.json` | `LayoutChangeRecord` | on every change, conflated, no interval | set aside, start with no changes |
| `use.json` | `UseRecord` | on every use, conflated (a few hundred bytes) | set aside, start with no use |

- **Setting aside.** An unreadable file is renamed to `<name>.unreadable-<epochMillis>.json`, never overwritten, and `read` returns `null`. This is rare enough that no cleanup is needed.
- **Writers.** There is one writer per file, a collector in `App`:

```kotlin
private fun <T : Any> persist(store: Store<T>, slice: (AppState) -> T?) = scope.launch {
    state.filter { it.isRestored }.map(slice).distinctUntilChanged().drop(1).filterNotNull()
        .conflate().collect { value -> store.write(value) }
}
```

  `home.json` has its own trigger: `state.filter { it.isRestored }.map { it.home?.takeIf { _ -> it.connection == Connection.Connected } }.distinctUntilChanged { a, b -> a === b || (a != null && a.hasSameStructure(b)) }`, then `conflate()`, writing `client.lastKnown()`. It contains no numbers: the registry refetch is already debounced in the client, and `:app` may hold none.

  Encoding and writing run on IO. The main thread only hands over the reference. `layout_changes.json` can reach about 620 KiB with undo (edit-mode comparison), which is why encoding never runs on the main thread.
- **Auto Backup.** `layout_changes.json` and `use.json` are included; `home.json` is excluded (the last known state is rebuilt on the next connection); `sign_in.json` is not backed up at all, because it lives in `noBackupFilesDir`. The backup rules file lists these.
- **Survives process death:** the four files, the back stack, `isEditing` and every entry's saveable state.
- **Lost by design:** pending expectations and command errors (Home Assistant executes anyway, and the next sync shows the result), and live states newer than the last `home.json` write (replaced by the next sync).

#### 5.6.3 Flush

`App.stop()`, called from `MainActivity.onStop`, launches `withContext(NonCancellable)` on IO and writes `client.lastKnown()` to `home.json`, so the states seen last are the ones a cold start shows. The other files are already written on each change.

This happens at `onStop` itself, not when the socket grace ends (A2). Android 14 says work after `onStop` while cached "is unreliable", and the freezer acts 10 s later. A write of about 200 KB takes milliseconds.

### 5.7 Wiring and startup

```kotlin
class App : Application() {
    private val mutableState = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = mutableState
    private val scope = MainScope()                 // every reduce runs on the main thread
    private val isStarted = MutableStateFlow(false)
    private val signIn = MutableStateFlow<SignIn?>(null)
    lateinit var connect: Connect; lateinit var update: Update; lateinit var backdropImages: BackdropImages  // read only after isRestored
    private lateinit var client: HomeAssistantClient

    override fun onCreate() {
        super.onCreate()
        // 1. Build the four Store<T>s and the routes flow (PhoneRoutes, sign-in decision S11).
        // 2. scope.launch { restore() }:
        //    read the four files in parallel on IO (async/awaitAll);
        //    signIn.value = …; client = HomeAssistantClient(signIn, ::saveSignIn, homeRecord, routes, isStarted, ErrorDuration, scope + Dispatchers.Default);
        //    build Connect, Update, BackdropImages;
        //    reduce { restored(…) }  — sets home, changes, use and useAtStart = use, runs SelfSetup on the last known Home,
        //    and sets isRestored = true (in a finally, so a bad file never holds the first frame);
        //    start the collectors (5.3.3) and the writers (5.6.2). The client connects by itself (5.2.2).
    }
}
```

- **The connection** follows `isStarted` and `signIn` inside the client (5.2.2). Rotation and a switch shorter than 5 s keep the socket.
- **`MainActivity`**

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val app = application as App
    val content = findViewById<View>(android.R.id.content)
    content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean = app.state.value.isRestored.also { ready ->
            if (ready) content.viewTreeObserver.removeOnPreDrawListener(this)
        }
    })
    setContent { AppTheme { AppNavigation(app) } }
}
override fun onStart() { super.onStart(); (application as App).start() }
override fun onStop() { (application as App).stop(); super.onStop() }
```

  `onPreDraw`: "Return true to proceed with the current drawing pass, or false to cancel". This is `core-splashscreen`'s own mechanism (`SplashScreen.kt` lines 283–289), so that dependency is not added. On API 31+ the system splash stays until the first drawn frame. On API 29–30 the window background shows; the window theme's colour is the generated backdrop's base, set by `:design`.
- **Only `MainActivity` and `AppNavigation` read `App`.** Composables below receive `UiState` values and `on<Verb>` lambdas.
- **Dependencies `:app` adds:** `androidx.navigation3:navigation3-runtime` and `navigation3-ui` 1.2.2; `androidx.lifecycle:lifecycle-runtime-compose` 2.11.1 (already transitive at 2.9.4 through activity-compose; pinned for `LifecycleStartEffect` and `collectAsStateWithLifecycle`); `androidx.navigationevent:navigationevent-compose` 1.2.0 (transitive at 1.1.1 through navigation3-ui; pinned for `NavigationBackHandler`). There is no ViewModel artifact, no DataStore, no `core-splashscreen`, no `lifecycle-process` and no DI framework. Versions were checked in `maven-metadata.xml` on 2026-12-01: 1.2.2 is Navigation 3's newest stable (1.3.0 is alpha); lifecycle 2.11.1 is stable (2.12 is alpha); navigationevent 1.2.0 is stable.

### 5.8 What happens when

| Moment | What happens |
|---|---|
| **Cold start, signed in** | `App.onCreate` reads the four files on IO while the activity is created. The client is seeded from `HomeRecord`, self-setup runs once, `isRestored` turns true, and the first frame draws the home as last seen. `onStart` → `start()` → connect. On the LAN the sync replaces states in place within milliseconds, and the notice never shows unless the link takes more than 1 s |
| **Cold start, first run** | No files: `ConnectKey`, first frame is Connect (designed, no spinner). After sign-in, Connect shows its own waiting step until the first authoritative `Home`, then rule 2 of 5.4 |
| **Tap** | `App.send` → `client.send` (R2 shows the expectation) → synchronous pull into `AppState` → one `collectUiState` emission → recomposition in the next frame. Then R5 to R7 reconcile, within milliseconds or within 2 s for a chain |
| **Tap while reconnecting or starting** | The expectation shows at once. The command is written when the socket is ready, or dropped with `NotConnected` after 5 s |
| **Tap while offline** | `NotConnected` at once; the card says why |
| **Connection loss** | `Reconnecting` or `Offline`; the notice after 1 s; the screen keeps the last state; reconnect after 1, 2, 4 … s (5.2.5), at once when a route returns |
| **Home Assistant restart** (acceptance 8) | Close within 0.05 s, `Reconnecting`. Socket back after about 13 s → `Starting`: merge-only, commands work. `RUNNING` after about 25 s → authoritative → `Connected`, notice gone. Nothing vanishes in between |
| **Device added in Home Assistant** (acceptance 7) | `device_registry_updated` / `entity_registry_updated` → refetch after 500 ms → new structure → `reduce` reruns self-setup → the card appears in its room |
| **Return from background within 5 s** | Socket still open; nothing reloads |
| **Return later** | `App` and `Home` are still in memory, so the screen never changes. `start()` reconnects and takes a new use snapshot |
| **Process death** | As a cold start, plus the restored back stack, `isEditing`, the open sheet and the edit sheet state. Pending and errors are gone |
| **Rotation, dark theme, font scale, locale** | The activity is recreated; `App` keeps everything; the socket stays (grace); `rememberSaveable` restores screen-local state. No verb is cancelled, because none runs in a composition scope |
| **Sign-in gone** | `saveSignIn(null)` → `isSignedIn = false` → `setAll(ConnectKey)`. Changes and use stay for the same server |
| **Room removed while open** | `roomUiState` returns `null` → the entry pops |

### 5.9 Edge cases

- **Two commands to one control in quick succession** (brightness drag): R4. One is in flight plus the latest; the latest expectation is shown.
- **A command to several controls** (room light): one `call_service` with all targets; each target is pending and reconciled on its own; a partial `NoEffect` marks only the controls that did not follow.
- **A control turns unavailable mid-flight:** the reported state is `Unavailable` ≠ the expectation. R7 then gives `NoEffect`, but the card shows Unavailable, which outranks an error. The card derivation shows Unavailable and not the error.
- **A control vanishes while pending:** authoritative removal drops its pending and error entries with it.
- **An old answer after a reconnect:** message ids are per connection. Answers are matched to commands written on the same socket only; a socket's unanswered commands end by R9 at its close.
- **A held command and sign-out:** `signIn` turns null, the client closes the socket, held commands end with `NotConnected`, and their errors vanish with the `Home`.
- **A clock change:** all timers use the monotonic clock (`TimeSource.Monotonic` in `:ha-client`, `SystemClock.elapsedRealtime` in `:app`). `savedAt` and use decay use wall time, as the layout decision specifies.
- **A frozen process thawed with a due timer:** a timer that fires after the thaw acts on the current `Home`. A closed socket is already R9 territory, and timers check that their command still exists before acting.
- **A home with no last known state but signed in** (`home.json` set aside): the first frame is Home's designed loading state (glossary "loading"), never a spinner. It ends at the first `Home`.
- **Coalesced frames:** one frame can carry many messages. `apply` is called per message and the `StateFlow` conflates, so one frame costs one derivation per visible screen.
- **Slow reader:** Home Assistant drops a client with more than 4096 queued messages (`websocket_api/const.py`). The client decodes on `Dispatchers.Default` and never waits for the main thread.

### 5.10 What other decisions own

- **Sign-in and connection:** `SignIn` and its encryption, address candidates and switching, the cleartext policy, refresh and revocation tables, `Connect`'s state and copy.
- **Layout heuristics:** `SelfSetup`, `GeneratedLayout`, `HomeLayout`, `LayoutChange` and its subtypes, `UseRecord`, reset scopes, the proposal rule, the extra `Home` fields.
- **Brightness and edit mode:** `EditState`, which screens leave edit mode on back, and undo semantics.
- **Room transition:** `NavDisplay`'s transition parameters and `sharedTransitionScope`.
- **Update mechanism:** `Update` and `UpdateState`.
- **Design specification:** `NoticeDelay`, `errorDuration`, the window theme colour, and the copy of each error variant.

## 6. Risks and mitigations

| Risk | Mitigation |
|---|---|
| Derivation on the main thread costs frames during the room transition in a busy home | Scenario with churn (section 8). The remedy is fixed: `flowOn(Dispatchers.Default)` inside `collectUiState`, applied once for all screens. A finer state model only if that fails |
| `SelfSetup` is slow on the grown instance | The 4 ms gate (5.3.2), measured in the first emulator run |
| `App` grows into a hub | A4 split now; review limit 300 lines; growth goes into a new concern class |
| Merge-only keeps controls deleted while Home Assistant was down until `RUNNING` (17–25 s measured) | Accepted: a control that is briefly too many is calmer than a home that empties. A command to it ends as `Rejected` or `NoEffect` |
| A command written during `Starting` reaches a component that has not loaded | R8 `Rejected` with Home Assistant's reason; the copy pass words "Home Assistant is starting" |
| Attribution by matching expectation credits someone else's identical change | Harmless: the state is what the user asked for |
| Process death during web view sign-in loses the typed password | Accepted and stated. The step and the server come back; the page restarts with fresh PKCE |
| Back stack restore under R8 | Explicit `SerializersModule`, so no reflection. One emulator scenario kills the process in a room and checks the restore |
| The photo picker takes more than 5 s | The socket closes and reconnects on return; the screen stays; the notice shows only if the reconnect takes over 1 s. Measured in the emulator run, not assumed |
| `layout_changes.json` grows with undo | At most 20 snapshots, cleared on Done; encoding on IO; conflated writes |
| Glossary drift: `ViewModel` row, new types | The additions below enter the glossary before code |

## 7. Evidence

**Re-checked for this decision on 2026-12-01** (sources downloaded to `/tmp/zuhause/arch-decision/src/`, not committed):
- Home Assistant core 2026.11.3, https://github.com/home-assistant/core/tree/2026.11.3:
  - `components/websocket_api/connection.py` `async_handle`: handlers are called in order.
  - `commands.py` `handle_subscribe_entities` (lines 495–520: listener registered before return, "We must never await between sending the states and listening"); `handle_call_service` (`async_response`, `blocking=True`, answer `{"context": context}`).
  - `decorators.py` `async_response` (`eager_start=True`).
  - `auth/const.py` (`ACCESS_TOKEN_EXPIRATION = timedelta(minutes=30)`).
  - `core.py` lines 622–623 (`set_state(CoreState.running)` then `EVENT_CORE_CONFIG_UPDATE`).
  - `helpers/entity.py` line 87 (`CONTEXT_RECENT_TIME_SECONDS = 5`).
  - `auth/permissions/events.py` (`EVENT_CORE_CONFIG_UPDATE` on the allowlist).
- AOSP, https://source.android.com/docs/core/perf/cached-apps-freezer: "frozen 10 seconds after entering the cached state"; "terminates any active TCP sockets".
- Android 14 behaviour changes, https://developer.android.com/about/versions/14/behavior-changes-all (cached-state work after `onStop`).
- `android.util.AtomicFile` and `ViewTreeObserver.OnPreDrawListener` references on developer.android.com (quotes in 5.6.1 and 5.7).
- Compose stability, https://developer.android.com/develop/ui/compose/performance/stability/fix (strong skipping, collections).
- Navigation 3 1.2.2 sources (`navigation3-runtime-android`, `navigation3-ui-android`): `rememberNavBackStack(configuration, …)` and its reflective Android overload (`NavKeySerializer.android.kt` line 77), and `NavDisplay`'s parameters and default decorator.
- navigationevent-compose 1.2.0: `NavigationBackHandler` precedence ("composed last among all enabled handlers"); navigationevent 1.2.0: `NavigationEventInfo.None`.
- lifecycle-runtime-compose 2.11.1: `LifecycleStartEffect` and `collectAsStateWithLifecycle`. savedstate 1.4.0: `SavedStateConfiguration { }`. Compose runtime-saveable 1.13.0 (BOM 2026.11.01): `rememberSerializable`.
- OkHttp 5.5.1 `OkHttpClient.kt`: `pingInterval` semantics.
- `maven-metadata.xml` on dl.google.com for navigation3, lifecycle and navigationevent; POMs of `activity-compose` 1.13.0 and `navigation3-ui` 1.2.2 for transitive versions.

**From the options and the comparison** (not repeated here, files under `evidence/architecture-and-state/`):
- Option 1 `reconnect.log`: three restarts, partial `NOT_RUNNING` snapshot, 13 s to `auth_ok`, 17–25 s to `RUNNING`.
- Option 1 `probe.log`: context id and `parent_id` attribution.
- Option 2 `probe.log` and `reducer_proto.log`: 17 of 17 reducer scenarios, including a tap held while reconnecting.
- Option 3 `prototype/run.log`: frame work, coarse against fine; F7 lost updates.
- Comparison F2: `/tmp/zuhause/arch-compare/jvm8`, option 3 failing against `-Xjdk-release=1.8`.
- Challenge `load_probe.py`: the authoritative load is 200 350 B on grown, against 92 B for `auth_ok`.

No Gradle was run for this decision. No new prototype was needed: every rule above is either measured in the options' prototypes or read in the source cited.

## 8. Measured in the first emulator run

1. Cold start: time from process start to first frame, and the decode time of `home.json` and `layout_changes.json` on the grown instance.
2. `SelfSetup.generate` time on the grown instance (gate 4 ms).
3. Tap to the frame that shows the expectation: two main-thread steps, expected within one frame.
4. Room transition and Home scrolling with **churn on the grown instance: 20 state changes per second, spread over 30 controls, of which 8 are shown on the screen under test**. The rest are auxiliary or in other rooms. The churn is driven through `simulated.report`, and its rate is a scenario parameter printed with the frame statistics.
5. Process death in a room with a sheet open and edit mode on: back stack, sheet, edit mode and undo restored.
6. Photo picker held for 3 s and for 15 s: notice behaviour on return.
7. Home Assistant stopped and started (acceptance 8): no room or card vanishes during `Starting`, and a tap during `Starting` reaches the device.

## Glossary additions proposed

Settled in `glossary.md` on 2026-12-01. All accepted; the code forms below were merged into existing rows where one exists (Error, Connection, Notice, Last known state, Change, Use, Generated layout, Connect, Update, Backdrop image), and the ViewModel row became the State holders row. Two further names were fixed while doing so: the verb that hands a command over is `send` in `App` as in the client (not `run`, which is the scene command), and what a pending card shows is the **expectation** (not "overlay"). `Store` instances include `revocationStore` (sign-in decision). **Structure** and **Undo** got rows, because this specification names them in code.

| Term (code form) | Meaning | Replaces or touches |
|---|---|---|
| **App state** (`AppState`) | The one immutable value `App` holds: what more than one screen reads. Changed only through `App`'s reducers | Replaces the `<Screen>ViewModel` row (open point 3): "`App` and the concern classes are the only state holders; a screen's `<Screen>UiState` comes from the pure function `<screen>UiState(…)` in the screen's file." No `ViewModel` exists in the app |
| **`<Concern>State`** | The immutable value a state holder exposes: `AppState` (held by `App`), `ConnectState` (`Connect`), `UpdateState` (`Update`), `BackdropImagesState` (`BackdropImages`). Distinct from a composable's hoisted `<Composable>State`, because no composable carries a concern's bare name | Naming conventions, new row |
| **Concern class** (`Connect`, `Update`, `BackdropImages`) | A plain class built in `App` that owns one concern's asynchronous work and state | Connect (`ConnectScreen`) and Update rows gain a code form |
| **Store** (`Store<T>`) | The one persistence type: one value, one JSON file, written atomically. Instances are properties named `<concept>Store` (`homeStore`, `layoutChangeStore`, `useStore`, `signInStore`) | Persistence row: `<Concept>Store` becomes a property name, not a class |
| **Encryption** (`Encryption`) | Sealing a stored file with a Keystore key (only `sign_in.json`) | new |
| **Last known state record** (`HomeRecord`) | The stored shape of the last known state | Persistence row already allows `<Concept>Record` |
| `LayoutChangeRecord`, `UseRecord` | The stored shapes of the changes (with undo and proposal answer) and of use. Files `layout_changes.json`, `use.json` | Settles `use.json` / `use_counts.json` / `uses.json` to `use.json` |
| **Generated layout** (`GeneratedLayout`) | Code form for the existing term | Generated layout row |
| **Command error** (`CommandError`: `NotConnected`, `ConnectionLost`, `TimedOut`, `NoEffect`, `Rejected`) | Why a command did not take effect | Error row |
| **Starting** (`Connection.Starting`) | The link is up and commands go through, but Home Assistant is still starting; the home may be incomplete | Connection row gains a fourth value |
| `collectUiState` | The one way a screen entry turns state into its UiState | new function name |
| **Notice delay** (`NoticeDelay`, a `:design` duration token), **background grace** (`BackgroundGrace`, in `:ha-client`) | 1 s before the notice shows; 5 s before the socket closes after `MainActivity` stops | new |
