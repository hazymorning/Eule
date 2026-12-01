# Architecture and state model

Decided 2026-12-01; amended 2026-12-01 against the built `:ha-client` and `:layout` and the later decisions (see Amendments at the end). Inputs: `work/architecture-and-state/option-1.md`, `option-2.md`, `option-3.md`, `comparison.md`, `challenge.md`, their evidence under `evidence/architecture-and-state/`, and the re-checks in section 7. It binds `:ha-client`, `:layout` and `:app`. The sign-in and connection, layout heuristics, brightness and edit mode, palette, update and room transition decisions fill in their own parts, but they use the five patterns fixed here. Where this decision describes `:ha-client` or `:layout`, it describes them as built (dev afed816); the `:app` parts are the specification the app core is built from.

## 1. Decision

One app-scoped `HomeAssistantClient` in `:ha-client` holds the live home as one immutable `Home` in a `StateFlow`. Pending commands and command errors are part of that `Home`. Every input goes through one pure `Home.apply`. The client merges and never removes anything until Home Assistant reports `RUNNING`. It attributes changes to commands by context id. It writes a command as soon as the socket is authenticated and the state subscription is written, never later than 5 s after the tap. The client also owns the sign-in: it emits the sign-in and the revocations for `:app` to store, and takes them back once at start. In `:app`, the Application class `App` is the only holder of state that more than one screen reads, and the only reader of the client. That state is one immutable `AppState` in a `StateFlow`, changed only by pure reducers on the main thread, with self-setup rerun inside the same funnel. Each concern with its own asynchronous work (Connect, update, backdrop images) is one plain class built by `App`, following the same shape. Each screen derives its `<Screen>UiState` with one pure function. Verbs never suspend: they reduce, then launch in the app scope. Navigation is one Navigation 3 back stack, restored through an explicit serializers module. Errors are values in the state of whoever owns them. Persistence is one `Store<T>`: one value as bytes in one file over `AtomicFile`, JSON through kotlinx.serialization, or the client's own bytes sealed by `Encryption` for the two sign-in files. The unencrypted files are read before the first frame, which a pre-draw listener holds back until then; the encrypted ones are decrypted in parallel and never hold it. Wiring is plain constructor calls in `App.onCreate`, with no ViewModel and no DI framework.

## 2. Reason

- **It is the only combination that keeps the screen through a Home Assistant restart.** While Home Assistant starts, it accepts the socket with a partial state set and an empty device list (option 1 `reconnect.log`; challenge probe: 0 devices during `NOT_RUNNING`). Merge until `RUNNING` is option 1's, and nothing else in the three options survives acceptance 8.
- **Attribution by context id is exact.** Home Assistant gives every state change a call causes the call's context `id`, or `parent_id` further down a chain (option 1 `probe.log`; `helpers/entity.py` `CONTEXT_RECENT_TIME_SECONDS = 5`). Comparing states alone cannot tell our effect from someone else's.
- **The app shell is the smallest that meets the brief.** It is one value, one funnel, one writer, and one store type, with no artifact beyond the fixed stack and Navigation 3. The brief asks for "small surface, no speculative abstraction, no manager, helper or wrapper layers without need". A ViewModel per destination would only forward a derivation for Home, Room, All rooms and Settings (section 4).
- **Pending lives in the client, so a command outlives its screen.** The favourite on Home and the card in the room show the same state in the same frame, and popping a room never loses a command's error.
- **The first frame is the real home.** The unencrypted stored files are read in parallel with activity creation, and the frame is held only until they are decoded; the sign-in is decrypted alongside and never holds it. Every derivation runs synchronously on the current value, so there is no `Loading` state.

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
| Switch trigger: per-entry ViewModels if Connect needs in-flight state that must outlive process death | **Not met.** The sign-in favourite is an in-app web view (`work/sign-in-and-connection/comparison.md` 5.1). What must survive is small: Connect's state lives in `App` across recreation, and the one server that must outlive process death (a sign-in Home Assistant ended) sits in `ConnectKey` (5.4; amended 2026-12-01, was `rememberSerializable`). The web view's own page is restarted after process death with a fresh PKCE verifier and `state`, so a half-typed password is lost. A ViewModel would not save it either: its `SavedStateHandle` holds the same small values, and `WebView.saveState` "no longer stores the display data" (WebView reference) | Shell kept |

Four refinements of my own, found while writing the specification:
1. **The back stack is restored without reflection.** `rememberNavBackStack(configuration, …)` takes a `SavedStateConfiguration` with an explicit `SerializersModule` (Navigation 3 1.2.2 source). This removes the R8 risk the comparison left open (its point 6): the Android-only overload looks up keys with `Class.forName(className).kotlin.serializer()`.
2. **Edit mode is one app-wide value.** The brightness and edit-mode favourite fixes "one app-wide edit mode (`isEditing`, saved with the back stack)". It is therefore saveable state next to the back stack in `AppNavigation`, not per-entry state.
3. **`Connection.Starting` is a fourth value.** It means the socket is authenticated, commands go through, and Home Assistant is still starting. During a restart the notice can then say what is true, instead of "reconnecting" for about 12 s while taps work (glossary addition proposed).
4. **The undo steps and the room proposal answer share `layout_changes.json` with the changes.** The edit-mode decision puts undo "in the same atomic write". The layout decision says the proposal answer "is stored beside the changes" and survives every reset. One record in one file keeps all three atomic.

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

Names follow `glossary.md`. Home Assistant words appear only where `:ha-client` internals are specified. New names are listed at the end and must enter the glossary before code uses them. `:app` holds no number other than 0 and 1 outside the render harness (token check, `state.md`): every duration and count it uses is a `:design` token (`Timing`, `Counts`) or a constant of `:ha-client` or `:layout`.

### 5.1 Data flow

```
Home Assistant ══ one WebSocket ══► :ha-client  HomeAssistantClient (app scope + Dispatchers.Default)
   ▲                                   home, connection, signIn, revocations, activeAddress, homeOnlyAway, servers
   │                                   every input: home.update { it.apply(input) }   (pure, tested)
   └── call_service (target.entity_id) ◄── send(command) ◄──────────────────────────────────────┐
                                        │                                                       │
filesDir/*.json ── Store<T>.read ──► App.restore ──► App.reduce { pure AppState -> AppState }  (main thread)
noBackupFilesDir/*.json (decrypted) ─► client.restore(signIn, revocations)                      │
                                        │   reruns SelfSetup (:layout) when the structure or the setup input changes
                                        ▼                                                       │
                                MutableStateFlow<AppState> ──► Store<T>.write (IO, conflated)   │
                                        │                                                       │
                AppNavigation: collectUiState(app.state, ::homeUiState) …                       │
                                        ▼                                                       │
                HomeScreen(uiState, onSend = app::send, onChange = app::change, …) ─── taps ────┘
```

Dependencies run `:app` → `:layout` → `:ha-client`, and `:app` → `:design`. No screen and no composable below `AppNavigation` sees `HomeAssistantClient`, a `Store` or `App`. `Connect` and `BackdropImages` receive the client functions they call, as constructor parameters; they are concern classes, not screens.

### 5.2 State in `:ha-client`

#### 5.2.1 Public API (as built)

```kotlin
public class HomeAssistantClient(
    lastKnown: HomeRecord?,                        // read from home.json before the client is built (5.7)
    routes: StateFlow<Routes>,                     // PhoneRoutes (sign-in S11); no route = Offline
    announcements: StateFlow<List<Announcement>>,  // discovery (sign-in S3; here 5.3.7)
    localNetworkAllowed: StateFlow<Boolean>,       // ACCESS_LOCAL_NETWORK held, or API below 37
    isStarted: StateFlow<Boolean>,                 // true while MainActivity is started
    packageName: String,
    errorDuration: Duration,                       // Timing.errorDwell: how long a command error shows
    scope: CoroutineScope,                         // App's scope plus Dispatchers.Default
) {
    public val home: StateFlow<Home?>                       // null with no last known state and no load yet, or signed out
    public val connection: StateFlow<Connection>            // Connected, Starting, Reconnecting, Offline
    public val signIn: StateFlow<SignIn?>                   // the sign-in to store; null = signed out
    public val revocations: StateFlow<List<Revocation>>     // to store until they reach the server
    public val activeAddress: StateFlow<ActiveAddress?>
    public val homeOnlyAway: StateFlow<Boolean>             // the notice shows connection_notice_home_only
    public val servers: StateFlow<List<Server>>             // what discovery sees, one per server id
    public fun send(command: Command)                       // returns at once; the effect is in `home` when it returns
    public fun lastKnown(): HomeRecord?                     // reported states only, never pending expectations
    public fun restore(signIn: SignIn?, revocations: List<Revocation>)   // once, after decryption (5.7)
    public suspend fun check(parsed: ParsedAddress.Valid): CheckResult
    public suspend fun signInRequest(server: Server): SignInRequest?    // null: no reachable address
    public suspend fun signInRequest(address: Address): SignInRequest?  // null: NotFound
    public suspend fun completeSignIn(request: SignInRequest, code: RedirectMatch.Code): SignInError?
    public fun signOut()                                    // forgets at once; revokes now or later
    public suspend fun image(path: String): ByteArray?      // a server image such as Room.image; null when not now
    public suspend fun still(control: ControlId): ByteArray?
}
```

- The client builds `home` from `lastKnown` at once. It connects by itself once `restore` (or `completeSignIn`) has given it a sign-in. It retries revocations by itself after `restore`, on every route change and when discovery sees a revocation's server (sign-in S8 step 5, amendments), and drops one 90 days after its last use. `:app` only stores what `signIn` and `revocations` emit.
- **Sign-in gone.** A refusal that means the sign-in is gone (sign-in S7, 400 row) forgets the server inside the client: `signIn` and `home` turn null. `signOut()` does the same, after appending a `Revocation`. `:app` tells the two apart by whether it called `signOut()` (5.3.4).
- **The suspend functions** (`check`, `signInRequest`, `completeSignIn`, `image`, `still`) are called only from concern classes, which launch them in the app scope (5.3.6). `completeSignIn` exchanges the code, signs a socket in on the same address, which the connection loop then serves first, and returns once the first authoritative `Home` is loaded.
- `Home` is a plain class with a `public` getter per field and an `internal` constructor. It is not a data class: equality is identity, so a `StateFlow` emission never compares hundreds of states.
- Public fields of `Home`:
  - `name: String` (home name), `language: String` (server language)
  - `levels: List<Level>`
  - `rooms: List<Room>`, one per area; `:layout` decides which are shown. `Room.image` is the area picture's path for `image(path)`
  - `devices: List<Device>`
  - `controls: Map<ControlId, Control>`
  - `weatherControls: List<ControlId>`, in the server's order; the first feeds `weather`
  - `weather: Weather?`
  - `prior: List<ControlId>`: the usage prediction, asked for once during the first connection after `completeSignIn`; empty before it returns, when the server has none, and after any cold start
  - `states: Map<ControlId, ControlState>`: the reported states, with pending expectations laid over them
  - `pending: Set<ControlId>`
  - `errors: Map<ControlId, CommandError>`
- `public fun Home.hasSameStructure(other: Home?): Boolean` is true when both homes share the one internal structure instance (name, language, levels, rooms, devices, controls, weather controls) and `weather`'s control is the same. `apply` keeps that instance unless a registry list or a structural attribute changed (group members, capabilities, kind, unit), so the check costs O(1). A state change creates only a new `states` map.
- `apply` returns `this` when an input changes nothing.
- `HomeRecord` is a `@Serializable` data class with an internal constructor, internal fields and one public field, `savedAt` (wall-clock epoch milliseconds). It holds the structure, the reported `states` and the weather in app terms; no raw attributes, no pending, no errors. Only the client writes (`lastKnown()`) and reads (its constructor) one; a record of another version gives no last known state.
- `SignIn` and `Revocation` are not data classes, so no token ever appears in a string. `:app` stores them as the bytes the client makes: `SignIn.encode(): ByteArray` and `SignIn.decode(bytes): SignIn?`, `Revocation.encode(list): ByteArray` and `Revocation.decode(bytes): List<Revocation>?` (companion functions). `decode` returns null for bytes it cannot read, and `SignIn.decode` also for another version. `SignIn.server` and `SignIn.isHomeOnly` are the only public fields.
- `Server` and `Address` are `@Serializable` data classes, so a `Server` can sit in a navigation key (5.4).
- `Connection` is an enum: `Connected` (the home on screen is live and authoritative), `Starting` (authenticated; Home Assistant is not yet `RUNNING`; commands are written), `Reconnecting` (the link is down and the client is retrying, or the sign-in is not restored yet), `Offline` (the phone has no route).
- `CommandError` is sealed: `NotConnected`, `ConnectionLost`, `TimedOut`, `NoEffect`, `Rejected(reason: String?)`. `reason` is Home Assistant's `message`, and the copy pass decides whether it is shown.
- `Command` is sealed, with one subtype per thing a tap asks: `TurnOn`, `TurnOff`, `SetBrightness`, `SetColour`, `SetColourTemperature`, `SetPosition`, `Open`, `Close`, `Stop`, `Lock`, `Unlock`, `SetTemperature`, `Play`, `Pause`, `Run`, each with `controls: List<ControlId>`. The card family owners add subtypes through the glossary. There is no `Toggle`: the card sends `TurnOn` or `TurnOff` from the state it shows, because Home Assistant's `toggle` flips whatever the device is at when the call arrives.
- **One writer.** Every state flow is a `MutableStateFlow` private to the client. Every change of `home` is `home.update { it.apply(input) }`. Kotlin's documentation says `update` "updates the value atomically" and its function "may be evaluated multiple times", which is one more reason `apply` must be pure. Side effects follow the `update` and never happen inside `apply`: writing to the socket, arming a timer, writing a held command.
- **Inputs to `apply`** (`HomeInput`, internal): `Loaded` (the config, the lists, the state snapshot and, once, the prior of one pass; merge-only or authoritative), `Fetched` (one list or the config fetched again), `StatesChanged` (a state diff), `ForecastReceived`, and the command inputs `Sent`, `Written`, `Answered`, `WindowOver`, `TimedOut`, `LateAnswerOver`, `HoldOver`, `ErrorExpired`, `ConnectionLost`. The tests the brief asks for go here: `HomeTest`, `ConnectionTest` and `RefreshTest` in `:ha-client` feed recorded frames from the tidy and grown instances on virtual time.

#### 5.2.2 Connection sequence

The client starts its connection loop in `scope` when it is built and runs it for the life of the process. The socket is wanted while its `signIn` is not null and `isStarted` is true or turned false less than the background grace (5 s) ago. The grace lives here, as the private constant `BACKGROUND_GRACE` in `ConnectionLoop.kt`, not in `:app`: `:app` may hold no numbers outside `:design` tokens. When the socket is no longer wanted, the client closes it with code 1000 and handles open commands by R9. When `signIn` turns null (sign-out, or the sign-in is gone), it also ends held commands and sets `home` to null, because the server is forgotten. After `completeSignIn`, the socket it signed in is served first. Each pass does this:

1. Wait until the socket is wanted and a route exists. Meanwhile `connection = Offline` without a route, else `Reconnecting`.
2. Refresh the access token when it expires within 60 s. The sign-in decision's refresh table governs, including "never retry a refusal". A refusal that means the sign-in is gone forgets the server (5.2.1).
3. Open the one WebSocket at the address the connection decision chooses. Use OkHttp `pingInterval(10 s)`: "If the server does not respond to each ping with a pong within interval, this client will assume that connectivity has been lost … the connection is canceled" (OkHttp 5.5.1 `OkHttpClient.kt`). Then send `auth`. On `auth_invalid`, refresh once and retry; then proceed as in step 2.
4. On `auth_ok`, send `supported_features {coalesce_messages: 1}`, then `subscribe_entities`. From here the socket is **ready to send** (5.2.4). `connection` stays `Reconnecting` until step 6 decides, so a slow load over mobile data is never called "starting".
5. Send `subscribe_events` for `core_config_updated`, `area_registry_updated`, `floor_registry_updated`, `device_registry_updated` and `entity_registry_updated`. All five are on the non-admin allowlist (`auth/permissions/events.py`). Then send `get_config`, `config/area_registry/list`, `config/floor_registry/list`, `config/device_registry/list` and `config/entity_registry/list` (the layout decision, its D1, needs the full list, because only it separates the user's entity name from the integration's), plus the layout decision's `usage_prediction/common_control` once, at the first load of a running server after sign-in (that decision's rule: fetched once and frozen). For the weather control that feeds `Weather` (the first one), send `weather/subscribe_forecast` with `forecast_type` `daily` and with `hourly`; again after every load and whenever that weather control changes, because a subscription sent while the server starts may reach a weather control that is not loaded yet.
6. If `get_config.state == "RUNNING"`, apply the lists, the snapshot and the config **authoritatively**: anything missing is removed. Then set `connection = Connected` and reset the backoff. Otherwise apply them **merge-only** (5.2.3) and set `connection = Starting`.
7. Process frames. A diff updates `states`. A registry event refetches that one list after 500 ms of quiet (the frontend's `ws-*_registry.ts`). `core_config_updated` refetches `get_config`. Nothing is polled.

On close or failure, set `Reconnecting`, or `Offline` without a route. Commands in flight follow R9. Wait by the sign-in decision's schedule (S9.3: 1, 2, 4, 8, 16 s, then every 30 s, each with ±20 % jitter). The schedule starts again once a pass has loaded the home (not merely reached `auth_ok`, so a failure after the load that repeats every time still backs off), and the wait ends at once, starting the schedule again, when a route changes, when `isStarted` turns true, or when discovery sees the server. Any exception inside a pass ends that pass and counts as a close. Nothing escapes the loop. A socket the system closed while the process was frozen is detected by the ping or the close and handled as an ordinary close.

#### 5.2.3 Merge until `RUNNING`

- While Home Assistant's state is not `RUNNING`, `apply` adds and replaces but never removes rooms, devices, controls or states that are missing from a list or from the snapshot.
- When `core_config_updated` reports `RUNNING` (`core.py` lines 622–623 fire it right after `set_state(CoreState.running)`), the client refetches `get_config` and the four lists, sends `unsubscribe_events` for the old state subscription and then `subscribe_entities` again. It applies the lists and the new snapshot authoritatively, and sets `Connected`. The new snapshot holds every state at that moment, so nothing that changed between the two subscriptions is missed. Attribution keeps working across the swap, because each control's context comes with its state in the snapshot.
- The first sign-in finishes only on an authoritative `Home` (`completeSignIn` returns then), so self-setup never sees a half-started server.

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
| Reconnect delay | 1, 2, 4, 8, 16 s, then 30 s, ±20 % jitter; reset after a load; at once on a route change, when `isStarted` turns true, or when discovery sees the server | sign-in decision S9.3 |
| Background grace (`BACKGROUND_GRACE`, private in `ConnectionLoop.kt`) | 5 s after `isStarted` turns false, then the socket closes | challenge A2: below the 10 s freezer delay (AOSP cached-apps freezer) |
| Registry refetch debounce | 500 ms | frontend `ws-*_registry.ts` |
| Access token refresh margin | 60 s before expiry; access tokens last 30 min | `auth/const.py` `ACCESS_TOKEN_EXPIRATION = timedelta(minutes=30)` |
| Command error display | `errorDuration`, which `:app` passes as `Timing.errorDwell` (8 s) | design specification (components 0.2) |

### 5.3 State in `:app`

#### 5.3.1 `AppState` (root package, `AppState.kt`)

```kotlin
data class AppState(
    val isRestored: Boolean = false,            // the unencrypted files are read; the first frame may draw
    val isSignedIn: Boolean = false,            // sign_in.json exists, until decrypted; then client.signIn != null
    val server: Server? = null,                 // the signed-in server; kept when the sign-in is gone, null after signOut()
    val home: Home? = null,                     // client.home while isSignedIn, else null; never changed here
    val connection: Connection = Connection.Reconnecting,
    val activeAddress: ActiveAddress? = null,   // for Settings
    val homeOnlyAway: Boolean = false,
    val isNoticeShown: Boolean = false,         // not Connected for Timing.noticeDelay
    val isUnreachable: Boolean = false,         // Reconnecting for Timing.unreachableAfter
    val lastKnownAt: Long? = null,              // wall time the home was last live: the notice's "as of"
    val changes: LayoutChangeRecord = LayoutChangeRecord(),  // changes, undo steps, proposal answer
    val use: UseRecord = UseRecord(),           // counted live, persisted
    val setupInput: SetupInput? = null,         // what self-setup reads besides the home; its use is as of the last re-rank
    val generated: GeneratedLayout? = null,     // SelfSetup.generate(home, setupInput)
    val layout: HomeLayout? = null,             // generated.with(changes.changes)
    val backdrops: Map<String, BackdropRecord> = emptyMap(),  // from BackdropImages, by key (palette 6.8)
)
```

- It holds what more than one screen reads, what navigation reads, and what only `App` can read for a screen (the client's outputs, because no screen sees the client).
- `UseRecord`, `SetupInput`, `GeneratedLayout`, `HomeLayout`, `LayoutChange`, `LayoutChangeRecord` and `SelfSetup` are `:layout`'s types. Their content is the layout heuristics decision's (§8.8 and its amendments). This decision fixes only when they are computed and stored.
- `LayoutChangeRecord` (in `:layout`) is `@Serializable`: `version: Int`, `serverId: String`, `changes: List<LayoutChange>`, `undo: List<List<LayoutChange>>` (compacted steps, newest last, at most 20, kept across Done and restarts; the brightness and edit-mode decision §7.3), and `proposalAnswer`, which no reset and no undo touches. `canUndo` is true while `undo` holds a step.
- `SetupInput` holds the created rooms and the proposal answer (both read from `changes`), `use` (the `UseRecord` as of the last re-rank or prior copy, never the live one), the room words, the left-out words, `sizeRules`, `groupingMinCards = Counts.groupingMinCards` and `favouriteSlots = Counts.favouriteSlots`. `:app` builds the words from `res/values{,-de}/room_words.xml` through `createConfigurationContext`, one `RoomWord` per class with both languages merged and `name` in the server language when that is English or German, else the UI language (layout amendments), and the size rules from `:design`'s card sizes. The words are built again when `home.language` changes.
- `CardSize` exists in `:layout` and in `:design`. `:app` maps one to the other in one function, `card/CardSizes.kt`, by name; nothing else converts them.

#### 5.3.2 Reducers

All are pure top-level functions `AppState.<verb>(…): AppState` in `AppState.kt`, except those `:layout` owns (`LayoutChangeRecord.with(change, generated)`, `.with(step, generated)`, `.reset(scope, generated)`, `.undone()`; `GeneratedLayout.move(…)`, `.addCard(…)`; `UseRecord.counted(…)`, `.rerank(…)`). They are total: no exceptions, unknown ids are ignored, and a verb that needs `generated` while it is null returns the state unchanged.

`App.reduce` is the single funnel:

```kotlin
private fun reduce(transform: (AppState) -> AppState) {
    val old = mutableState.value
    var new = transform(old).withSetupInput(old)      // new SetupInput only when created rooms, proposal answer or words changed
    val home = new.home
    val input = new.setupInput
    if (home != null && input != null &&
        (!home.hasSameStructure(old.home) || input !== old.setupInput || new.generated == null)
    ) {
        new = new.copy(generated = SelfSetup.generate(home, input))
    }
    if (new.generated !== old.generated || new.changes !== old.changes) {
        new = new.copy(layout = new.generated?.with(new.changes.changes))
    }
    mutableState.value = new
}
```

- `withSetupInput(old)` returns the same `setupInput` instance unless `changes` changed and its `CreateRoom` changes or proposal answer differ from the input's, or the home's language changed. A re-rank and the prior copy replace `setupInput.use` themselves.
- Self-setup reruns on a new structure (a new device, a registry change), a created room or proposal answer (including their undo), a re-rank, the prior copy, and nothing else. A state change and a use never rerun it. A change reruns only `with(changes)`.
- **Self-setup gate.** `SelfSetup.generate` runs inside `reduce` on the main thread. If the first emulator run measures it above **4 ms** on the grown instance, it moves to `Dispatchers.Default`: `reduce` then keeps the old `generated` and launches the generation, and a reducer `generated(result, forStructure)` applies the result if the structure and the setup input are still the same. The order of the funnel does not change.
- **Re-rank** (`AppState.reranked(now: Instant)`): `use = use.rerank(generated, unavailable, now)`, where `unavailable` is every control whose `home.states` value is `ControlState.Unavailable`, and `setupInput = setupInput.copy(use = use)`. The funnel then generates again. It runs only when a re-rank is due and `generated` exists: at a cold start, after `restored` and before `isRestored` turns true (so before the first frame), and at `start()` after at least `RERANK_BACKGROUND_MINUTES` (`:layout`) since `stop()`, measured with `SystemClock.elapsedRealtime`. A re-rank that is due while there is no home yet runs when the first home arrives. It never runs while a screen shows the result of the previous one.
- **Prior copy** (in `withHome`): when `use.isPriorFetched` is false and `home.prior` is not empty, `use = use.copy(prior = home.prior, isPriorFetched = true)` and `setupInput.use` gets the same prior. This happens once per sign-in, during Connect's wait or in the first seconds on Home after the first sign-in.

#### 5.3.3 Collecting the client (A6)

`App` alone collects the client. Each collector reduces on the main thread:

```kotlin
scope.launch { client.home.collect { home -> reduce { it.withHome(home) } } }            // home while signed in; prior copy; due re-rank
scope.launch { client.connection.collect { c -> reduce { it.withConnection(c, now) } } } // lastKnownAt = now when leaving Connected
scope.launch { client.activeAddress.collect { a -> reduce { it.copy(activeAddress = a) } } }
scope.launch { client.homeOnlyAway.collect { h -> reduce { it.copy(homeOnlyAway = h) } } }
scope.launch {
    client.connection.map { it == Connection.Connected }.distinctUntilChanged()
        .transformLatest { connected -> if (connected) emit(false) else { delay(Timing.noticeDelay); emit(true) } }
        .collect { shown -> reduce { it.copy(isNoticeShown = shown) } }
}
scope.launch {
    client.connection.map { it == Connection.Reconnecting }.distinctUntilChanged()
        .transformLatest { lost -> if (!lost) emit(false) else { delay(Timing.unreachableAfter); emit(true) } }
        .collect { unreachable -> reduce { it.copy(isUnreachable = unreachable) } }
}
// started only after client.restore (5.7), so its first value is the decrypted sign-in:
scope.launch { client.signIn.collect { signIn -> reduce { it.withSignIn(signIn) } } }
scope.launch { backdropImages.state.map { it.records }.distinctUntilChanged().collect { r -> reduce { it.copy(backdrops = r) } } }
```

- `Timing.noticeDelay` is 1 s: the frontend shows its "connection lost" toast after 1000 ms (`disconnect-toast-mixin.ts`). While the notice is visible it follows `connection`, `isUnreachable` and `homeOnlyAway`: the screen derivations map them to the design system's `ConnectionNotice` (components 5.5), with `lastKnownAt` as its "as of".
- `withSignIn(signIn)`:
  1. `isSignedIn = signIn != null`. `server = signIn?.server`, except that a null sign-in keeps `server` (the sign-in is gone; `signOut()` has already set it to null).
  2. With a sign-in, it compares the stored `changes.serverId` with `signIn.server.id?.value.orEmpty()`. Equal, or the new id empty (the server has not announced itself yet): nothing. Stored id empty: the record adopts the new id. Both known and different (a new server): `changes = LayoutChangeRecord(serverId = id)` and `use = UseRecord()`, so the undo steps go with the changes (glossary: Undo).
  3. Without a home (the first sign-in), the re-rank is due for the first home.

#### 5.3.4 `App` verbs

There are no `suspend` verbs (A3). Each verb reduces and then launches its effect in `scope`. Its outcome is a value in state.

| Verb | Body |
|---|---|
| `start()` | `isStarted.value = true` (the client connects); re-reads `localNetworkAllowed`; when `RERANK_BACKGROUND_MINUTES` have passed since `stop()`, `reduce { it.reranked(now) }` |
| `stop()` | `isStarted.value = false` (the client closes after its grace); records the stop time; flushes `home.json` (5.6.3) |
| `send(command: Command, subjects: List<LayoutKey>, isUse: Boolean = true)` | `client.send(command)`, then `reduce { it.copy(home = client.home.value, use = if (isUse) it.use.counted(subjects, now) else it.use) }`. The synchronous pull puts the expectation into the next frame, without waiting for a collector hop. `subjects` is where the command came from: the card's `LayoutKey.Card` and `LayoutKey.Room` of the room it is shown in (`CardLayout.room`, also for a favourite on Home), or the room alone for a room-light command (layout §8.6). A brightness drag sends its intermediate commands with `isUse = false` and its final one with `true`, so one drag counts as one use |
| `countUse(room: RoomId)` | `reduce { it.copy(use = it.use.counted(listOf(LayoutKey.Room(room)), now)) }`; called when a room transition completes opening (layout §8.6) |
| `change(change: LayoutChange)` | `reduce { it.copy(changes = it.changes.with(change, generated)) }`: one edit step, one undo step |
| `change(step: List<LayoutChange>)` | the same with `with(step, generated)`: one edit step that writes several changes, undone as one |
| `move(subject: LayoutKey, into: Container, before: LayoutKey?)` | `change(generated.move(changes.changes, subject, into, before))` inside one reduce; an empty step records nothing |
| `addCard(control: ControlId, into: Container)` | `change(generated.addCard(changes.changes, control, into))` inside one reduce |
| `undo()` | `reduce { it.copy(changes = it.changes.undone()) }` |
| `reset(scope: ResetScope)` | `reduce { it.copy(changes = it.changes.reset(scope, generated)) }`: one undo step; scopes Card, Room, Home, Everything |
| `confirmProposal(rooms: List<ProposalRoom>)` / `skipProposal()` | `reduce { it.copy(changes = it.changes.copy(proposalAnswer = ProposalAnswer.Confirmed(rooms) or ProposalAnswer.Skipped)) }`; not an edit step, so no undo step |
| `signOut()` | `reduce { AppState(isRestored = true) }` (signed out, no server, no changes, no use), then `client.signOut()`. The client appends the `Revocation` and forgets the server; the sign-in writer then stores the revocation before it deletes `sign_in.json` (5.6.2). The changes and use writers write the empty records, and `home.json` is deleted. `BackdropImages` deletes the then unreferenced image files at the next start |

- Done is not a verb: it only sets `isEditing = false` (5.4). The undo steps stay.
- Commands run in the client's scope, store writes in `scope`. Neither is tied to a screen.
- `App` exposes `state: StateFlow<AppState>`, the verbs, and the concern classes. Nothing else is public. Its review limit is 300 lines. Crossing it means a new concern class (5.3.6), never a ViewModel.

#### 5.3.5 Screens

- Each screen file holds one pure function: `fun homeUiState(state: AppState, update: UpdateState): HomeUiState` (the update notice, update decision S8), `fun roomUiState(state: AppState, room: RoomId): RoomUiState?`, `allRoomsUiState(state)`, `settingsUiState(state, update: UpdateState)`, `connectUiState(state, connect: ConnectState)`, `roomProposalUiState(state)`.
  - A `null` result means the subject is gone (5.4).
  - `cardUiState(card: CardLayout, home: Home)` in package `card` is shared by Home's favourites and the room. A card shows `home.states[id]`, `isPending = id in home.pending` and `error = home.errors[id]`, and carries its `CardKey` and room for `send`'s subjects.
  - The status line and the lights-on count read the same `home.states`, so they move with the tap.
  - The connection notice is derived from `isNoticeShown`, `connection`, `isUnreachable`, `homeOnlyAway` and `lastKnownAt`; Home shows the update notice only while the connection notice is not shown.
  - The edit header's Undo reads `state.changes.canUndo`; the reset sheet's counts read `List<LayoutChange>.count(scope, generated)`.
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
- **Screen-local state.** Scroll positions, drag offsets, typed text, the open details sheet (`ControlId?`) and the edit-mode sheet state (`EditState`, `@Serializable`; brightness §7.3) use `rememberSaveable`, or `rememberSerializable` for serializable types (compose runtime-saveable 1.13.0). Each stays below a few kilobytes, well under the 50 KB guidance for saved state.
- Screens are stateless functions of `UiState` plus `on<Verb>` lambdas. The render harness and the catalog call the same derivations on an `AppState` built from a live `Home`, or pass `UiState` values directly for component states.

#### 5.3.6 Concern classes (A4)

Each is a plain class built in `App.onCreate` from constructor parameters. It never receives `App`; it receives the client functions it calls and the `App` verbs it triggers as lambdas. It exposes one `state: StateFlow<<Concern>State>` of an immutable value, changed only through pure reducers under `MutableStateFlow.update`. Its verbs do not suspend and launch in the app scope. The screen that shows it derives its UiState from `app.state` and the class's state through the two-flow `collectUiState`.

| Class | Owner decision | Built | Holds (`<Concern>State`) | Verbs |
|---|---|---|---|---|
| `Connect` | sign-in and connection (S2–S5) | in `restore()`, after the client | the servers found (`client.servers`), the server chosen or entered, the `SignInRequest` and step, `error: SignInError?` | `startDiscovery()`, `stopDiscovery()` (Connect is shown: 5.3.7), `choose(server)` (`signInRequest(server)`), `enter(text)` (`Address.parse`, `check`, then `signInRequest(address)`, again for every page load: sign-in amendments), `signIn(match: RedirectMatch)` (`completeSignIn` for a `Code`, else the error), `allowLocalNetwork(isGranted)` (the permission result, handed to `App`'s `localNetworkAllowed` through a lambda) |
| `Update` | update mechanism (S1) | synchronously, first in `onCreate`, before `restore()` is launched: `UpdateReceiver` can wake a fresh process, and `Update` reads no restored file | `UpdateState(version, phase)`; the error is `UpdatePhase.Failed(error)` | `download()`, `install()`, `leave()`, `acknowledge()`, `receive(status)`; the check is driven by `isStarted`, not a verb |
| `BackdropImages` | palette (6.8) and brightness and edit mode (§7.7.5) | in `restore()`, after the client | the backdrop records by key (`backdrops.json`), the copy in progress, `error` | `copy(uri, target)`, where the target is Home, a room (a backdrop) or a card (a card image): crop, store, prepare, record under a new key, then `App.change(SetBackdrop(room, key))` or `SetImage(card, key)` through a lambda |

- **Connect** takes the client's `servers`, `check`, `signInRequest` and `completeSignIn`. A successful `completeSignIn` makes the client emit its sign-in; `App` sees it through its `signIn` collector (5.3.3), so Connect has no callback into `App`. Connect's state lives in `App`, so rotation keeps the step; process death restarts the page with a fresh PKCE verifier and `state` (section 3). The exact copy, steps and errors are the sign-in decision's.
- **BackdropImages** owns `filesDir/backdrops/`: the image files (written to a temporary name and renamed, palette 6.8) and `backdropStore`, a `Store<List<BackdropRecord>>` for `backdrops/backdrops.json`, written last. It fetches the area picture of a room without a backdrop change through `client::image` with `Room.image` (palette 6.8 "area picture"). A picked image is stored under a key it never reuses, so an undo step that names an older file still finds it. Once at start it deletes every image file and record that neither `changes`, nor any undo step (`SetBackdrop.image`, `SetImage.image`), nor a room of the restored home refers to.
- **Update** takes the application context, `scope` and `isStarted`. `LeaveEffect` and the Settings and Home wiring are the update decision's (S6–S8).

#### 5.3.7 Inputs of the client

`App` builds the client's inputs before the client:
- `routes`: `PhoneRoutes` (`connect/PhoneRoutes.kt`, sign-in S11) as a `StateFlow` in `scope`.
- `localNetworkAllowed`: a `MutableStateFlow<Boolean>`; true below API 37 (compared with a `Build.VERSION_CODES` constant, never a literal), else whether `ACCESS_LOCAL_NETWORK` is granted, read in `onCreate`, at every `start()` and when Connect reports the permission result.
- `isStarted`: a `MutableStateFlow<Boolean>`, true between `MainActivity.onStart` and `onStop`.
- `announcements`: the one `Discovery` (`connect/Discovery.kt`, sign-in S3) as a `StateFlow`, collected only while it should run: `isStarted` is true, `localNetworkAllowed` is true, and Connect is shown (between `startDiscovery()` and `stopDiscovery()`, which Connect's entry calls from `LifecycleStartEffect`), or a local route appeared or changed within the sign-in decision's 10 s (S12; this duration has no token yet, see section 6), or `connection` is not Connected while a local route exists (S3 "When it runs"). Discovery therefore never runs in the background, and its last list stays in the flow while it pauses.
- `packageName`, `Timing.errorDwell` and `scope + Dispatchers.Default`.

### 5.4 Navigation

- **Keys** in `AppNavigation.kt`, each `@Serializable` and implementing `NavKey`: `RoomProposalKey`, `HomeKey`, `AllRoomsKey` and `SettingsKey` are `data object`s; `RoomKey(val roomId: RoomId)` and `ConnectKey(val server: Server? = null)` are `data class`es. `RoomId`, `Server` and `Address` are `@Serializable` in `:ha-client`. `ConnectKey.server` is set only when Home Assistant ended the sign-in: Connect then opens on that server and shows `connect_signed_out_by_server` (sign-in S7, 400 row). It is in the key because `sign_in.json` is already deleted then, and the key is what survives process death.
- **One back stack**, from `rememberNavBackStack(navKeyConfiguration, startKey)`. The configuration is `SavedStateConfiguration { serializersModule = SerializersModule { polymorphic(NavKey::class) { subclass(…) /* all six */ } } }`. That overload "survives process death and configuration changes" without reflection (navigation3-runtime 1.2.2 `RememberNavBackStack.kt`).
- **Start key**, computed once restored: `ConnectKey()` if not signed in; else `RoomProposalKey` when `generated?.proposal != null`; else `HomeKey`. `AppNavigation` composes nothing until `isRestored`, which is also when the first frame is released (5.7).
- **`NavDisplay`** uses only its default `rememberSaveableStateHolderNavEntryDecorator()`. `onBack = { backStack.removeLastOrNull() }`. Its scene strategies (`RoomOverlayStrategy`, `SinglePaneSceneStrategy`) and everything about the room overlay belong to the room transition decision (its 5.2).
- **Edit mode** is `var isEditing by rememberSaveable { mutableStateOf(false) }` next to the back stack in `AppNavigation`. It is passed to the Home, Room and All rooms entries with `onEdit = { isEditing = true }` and `onDone = { isEditing = false }`. Done changes nothing else: the undo steps stay in `layout_changes.json` (brightness §7.3). Rotation and process death keep `isEditing`.
- **User navigation** goes through lambdas created in `AppNavigation`, such as `onOpenSettings = { backStack.addIfResumed(SettingsKey) }`. `addIfResumed` is a private extension that adds only while the calling entry's lifecycle is `RESUMED`, so a double tap during a transition cannot push twice. Rooms are the exception: they open through `RoomTransitions.open(roomId)`, which replaces a `RoomKey` on top or adds one (room transition 5.2), because Home is only STARTED while a room overlay exists.
- **State-driven navigation** is one `LaunchedEffect` in `AppNavigation`, keyed by `isSignedIn` and `connection == Connected`, plus the per-entry rule below:
  1. Not signed in and the top is not a `ConnectKey`: `setAll(ConnectKey(server))`, with `AppState.server`, which is null after `signOut()` and after a sign-in that could not be decrypted, and the server when Home Assistant ended the sign-in.
  2. The top is a `ConnectKey`, signed in, and `connection == Connected` (the first authoritative load is done, which is also when `completeSignIn` returns): `setAll(RoomProposalKey)` when `generated.proposal != null`, else `setAll(HomeKey)`.
  3. A `RoomKey` entry whose `roomUiState` returns `null` (the room vanished) removes its own key in a `LaunchedEffect(Unit)` and draws nothing.
  4. Confirming or skipping the proposal calls the verb and then `setAll(HomeKey)` from the lambda.

  `setAll(key)` adds the key, then removes everything below it, so the stack is never empty.
- **Back order.** Handlers are `NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = …, onBackCompleted = …)` from navigationevent-compose 1.2.0. They are called unconditionally, because "the one that is composed *last* among all enabled handlers will be invoked". Inside an entry the edit-mode handler is composed first and the sheet handler last. So back closes the sheet, then on Home leaves edit mode, then pops through `NavDisplay`. In a room or All rooms, back pops and edit mode stays (brightness §7.7.2). The room's own handler is the room transition decision's (its 5.4).
- **The leave rule** for the update (`LeaveEffect`, update S6) is called once in `AppNavigation` with `isSafe = !isEditing && top is HomeKey, RoomKey, AllRoomsKey or SettingsKey` and `onLeave = app.update::leave`.
- Details sheets and edit mode are never destinations. The glossary fixes six screens.

### 5.5 Errors

Errors are values, never events, and never exceptions across a module boundary. There is no `Channel`, no `SharedFlow` and no callback carrying an error to the UI. Each error lives in the state of whoever owns it, and the next attempt or a timer clears it.

| Error | Where | Shown as |
|---|---|---|
| A command did not take effect | `Home.errors[ControlId]: CommandError` (R1, R3, R7–R10), cleared by R11 | The card returns to its real state and says why (`card_error_<variant>` copy) |
| The connection is not Connected | `AppState.isNoticeShown` after `Timing.noticeDelay`, with `connection`, `isUnreachable`, `homeOnlyAway` and `lastKnownAt` | The connection notice; the screen stays |
| The sign-in is gone | `client.signIn == null` without `signOut()` → `isSignedIn = false`, `server` kept | Navigation to `ConnectKey(server)` (5.4 rule 1); Connect opens on the server with `connect_signed_out_by_server` |
| A stored sign-in cannot be decrypted | `signIn` restored as null (5.6.2) | Navigation to `ConnectKey()`, no message (sign-in S6) |
| Discovery, address check, sign-in | `ConnectState.error` | On Connect |
| Update | `UpdatePhase.Failed(error)` in `UpdateState` | In Settings |
| Backdrop image copy | `BackdropImagesState.error` | In the edit sheet |
| A screen's subject is gone | Derivation returns `null` | The entry pops itself |
| A stored file is unreadable | `Store.read` returns `null` after setting the file aside (5.6.2) | Nothing; the app starts from the default for that file |
| Unexpected server data | Mapping is total: unknown becomes `ControlState.Unknown` or a generic card; an unknown frame type is ignored | Nothing, or the notice if a pass breaks for longer than the notice delay |

- There is no catch-all handler. Reducers, derivations and mappers are total. The boundaries that catch are one connection pass (5.2.2) and `Store` I/O, because I/O fails by nature.
- A programming defect crashes in debug and is found by the acceptance runs, not hidden.

### 5.6 Persistence

#### 5.6.1 `Store<T>` (root package, `Store.kt`)

```kotlin
class Store<T : Any>(
    file: File,
    private val encode: (T) -> ByteArray,
    private val decode: (ByteArray) -> T?,        // null: unreadable
    private val encryption: Encryption? = null,   // only for sign_in.json and revocations.json
) {
    constructor(file: File, serializer: KSerializer<T>) :
        this(file, { StoreJson.encodeToString(serializer, it).encodeToByteArray() }, { StoreJson.decodeOrNull(serializer, it) })
    private val atomicFile = AtomicFile(file)     // android.util.AtomicFile
    private val lock = Mutex()
    suspend fun read(): T?                        // Dispatchers.IO; null if missing or unreadable
    suspend fun write(value: T)                   // Dispatchers.IO, under lock: startWrite, encode (and seal), finishWrite; failWrite on IOException
    suspend fun delete()
}
private val StoreJson = Json { ignoreUnknownKeys = true; coerceInputValues = true; allowStructuredMapKeys = true }
```

- One type for every stored value: JSON through a `KSerializer` for `:app`'s and `:layout`'s records, and the client's own bytes for `SignIn` and the revocations, whose fields are internal to `:ha-client` (`SignIn.encode`/`decode`, `Revocation.encode`/`decode`). `decodeOrNull` is the one private function that turns a `SerializationException` or `IllegalArgumentException` into null.
- `AtomicFile` "guarantees file integrity by ensuring that a file has been completely written and sync'd to disk before renaming it" (Android reference). A file is therefore whole or the previous version.
- `allowStructuredMapKeys` is needed by `LayoutChange.Move.placed`, a map with structured keys (layout amendments). `LayoutChangeRecord` decodes `changes` and each undo step element by element through `:layout`'s own `TolerantListSerializer`, so one bad change never loses the others; `:app` adds nothing for it.
- **Versions.** `layout_changes.json` and `use.json` decode a record whose `version` differs from the default record's (`LayoutChangeRecord().version`, `UseRecord().version`) as unreadable; `:app` writes no version number of its own. `HomeRecord`'s version is checked by the client (5.2.1). `SignIn.decode` checks its own. The encrypted envelope carries the sign-in decision's version (S6). A `BackdropRecord` carries the palette decision's `algorithm`: a bump re-prepares, it is not unreadable.
- **`Encryption`** (root package, `Encryption.kt`; sign-in S6): `seal(bytes): ByteArray` writes the envelope `{"version":1,"iv":…,"ciphertext":…}`, `open(bytes): ByteArray?` returns null on any failure, `deleteKey()` removes the Keystore key. Keystore calls run on IO only.

#### 5.6.2 Files

| File | Directory | Store | Value | Written | Unreadable |
|---|---|---|---|---|---|
| `sign_in.json` | `noBackupFilesDir` | `signInStore` | `SignIn`, encrypted | by the sign-in writer whenever `client.signIn` changes; deleted when it turns null | Signed out: both encrypted files and the key are deleted, `home.json` is deleted, `ConnectKey()` without a message (sign-in S6) |
| `revocations.json` | `noBackupFilesDir` | `revocationStore` | `List<Revocation>`, encrypted | by the sign-in writer whenever `client.revocations` changes; deleted when it is empty | as `sign_in.json` |
| `home.json` | `filesDir` | `homeStore` | `HomeRecord` from `client.lastKnown()` | when `connection` becomes `Connected` (an authoritative load), on every structural change, and at `stop()`; never on a plain state change; deleted when signed out | set aside; start without a last known state |
| `layout_changes.json` | `filesDir` | `layoutChangeStore` | `LayoutChangeRecord` | on every edit step, undo, reset and proposal answer, conflated | set aside; start with no changes |
| `use.json` | `filesDir` | `useStore` | `UseRecord` | on every use, re-rank and prior copy, conflated (a few hundred bytes to a few kilobytes) | set aside; start with no use |
| `backdrops/backdrops.json` | `filesDir` | `backdropStore` (in `BackdropImages`) | `List<BackdropRecord>` | palette 6.8: after the image files of a backdrop | set aside; every room shows its generated backdrop |

Next to these, `filesDir/backdrops/` holds the backdrop and card image files (palette 6.8, written by `BackdropImages`) and `noBackupFilesDir/update/` the update file (update S4, written by `Update`). Neither is a `Store`: they are images and an APK, not one value.

- **Setting aside.** An unreadable unencrypted file is renamed to `<name>.unreadable-<epochMillis>.json`, never overwritten, and `read` returns `null`. This is rare enough that no cleanup is needed. An unreadable encrypted file is not set aside: it means signed out (table). `App` tells it from a missing file by the file's existence, checked before the read.
- **Writers.** There is one writer per file, a collector in `App`:

```kotlin
private fun <T : Any> persist(store: Store<T>, slice: (AppState) -> T) = scope.launch {
    state.filter { it.isRestored }.map(slice).distinctUntilChanged().drop(1)
        .conflate().collect { value -> store.write(value) }
}
// persist(layoutChangeStore) { it.changes }; persist(useStore) { it.use }
```

  - `home.json` has its own trigger: `state.filter { it.isRestored }.map { it.home?.takeIf { _ -> it.connection == Connection.Connected } to it.isSignedIn }`, distinct when the home is the same instance or has the same structure, then `conflate()`. Signed in with a home: write `client.lastKnown()`. Not signed in: delete. It contains no numbers: the registry refetch is already debounced in the client, and `:app` may hold none.
  - **The sign-in writer** is one collector for both encrypted files, started after `client.restore` (5.7): `combine(client.signIn, client.revocations, ::Pair).drop(1).conflate()`. For each pair it first writes `revocations.json` (or deletes it when empty), then writes or deletes `sign_in.json`, and when both are gone calls `encryption.deleteKey()` (crypto-shredding, sign-in S6). The order means a sign-out's refresh token is stored as a revocation before the sign-in that held it is deleted.
  - `backdrops.json` is written by `BackdropImages` itself, the one writer of its directory.

  Encoding and writing run on IO. The main thread only hands over the reference. `layout_changes.json` can reach about 620 KiB with 20 undo steps (edit-mode comparison), which is why encoding never runs on the main thread.
- **Auto Backup.** `layout_changes.json` and `use.json` are included. `home.json` is excluded (rebuilt on the next connection). `backdrops/` is excluded: picked images at window size can pass Auto Backup's 25 MB quota, which fails the whole backup; a change whose image is missing shows the generated backdrop (palette 6.8). `noBackupFilesDir` is never backed up, so a restored phone shows Connect. The backup rules file lists these.
- **Survives process death:** the files above, the back stack (with `ConnectKey.server`), `isEditing` and every entry's saveable state.
- **Lost by design:** pending expectations and command errors (Home Assistant executes anyway, and the next sync shows the result), live states newer than the last `home.json` write (replaced by the next sync), and Connect's step (section 3).
- **Sign-out and a new server** drop `layout_changes.json` (with its undo steps and proposal answer) and `use.json` (5.3.3, 5.3.4; glossary: Undo). A sign-in that Home Assistant ended keeps them: the same server is the likely next sign-in.

#### 5.6.3 Flush

`App.stop()`, called from `MainActivity.onStop`, launches `withContext(NonCancellable)` on IO and writes `client.lastKnown()` to `home.json` while signed in, so the states seen last are the ones a cold start shows. The other files are already written on each change.

This happens at `onStop` itself, not when the socket grace ends (A2). Android 14 says work after `onStop` while cached "is unreliable", and the freezer acts 10 s later. A write of about 200 KB takes milliseconds.

### 5.7 Wiring and startup

```kotlin
class App : Application() {
    private val mutableState = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = mutableState
    private val scope = MainScope()                 // every reduce runs on the main thread
    private val isStarted = MutableStateFlow(false)
    lateinit var update: Update                      // assigned first in onCreate (update decision S1)
    lateinit var connect: Connect; lateinit var backdropImages: BackdropImages  // read only after isRestored
    private lateinit var client: HomeAssistantClient

    override fun onCreate() {
        super.onCreate()
        // 1. update = Update(this, scope, isStarted). Not a constructor-initialised val: the Application's context is
        //    attached only after its constructor. onCreate runs before any receiver, so UpdateReceiver always finds it.
        // 2. Build the stores, routes, localNetworkAllowed and announcements (5.3.7).
        // 3. scope.launch { restore() }:
        //    a. On IO, in parallel (async/awaitAll): read home.json, layout_changes.json, use.json and
        //       backdrops.json; check whether sign_in.json exists (no decryption).
        //    b. client = HomeAssistantClient(homeRecord, routes, announcements, localNetworkAllowed, isStarted,
        //       packageName, Timing.errorDwell, scope + Dispatchers.Default); build Connect and BackdropImages.
        //    c. reduce { restored(…) }: isSignedIn = the file exists; home = client.home.value; changes; use;
        //       setupInput (words for home.language); lastKnownAt = homeRecord?.savedAt. The funnel runs self-setup.
        //       Then reduce { it.reranked(now).copy(isRestored = true) }. isRestored is set in a finally, so a bad
        //       file never holds the first frame.
        //    d. Start the collectors (5.3.3, except signIn) and the writers (5.6.2, except the sign-in writer).
        //    e. In parallel with a to d (its own IO job, started with a): decrypt sign_in.json and revocations.json
        //       (signInStore.read, revocationStore.read). On any failure of an existing file: delete both and the key
        //       (sign-in S6; the home writer then deletes home.json). Once the client exists and c has run:
        //       client.restore(signIn, revocations), then start the signIn collector and the sign-in writer.
        //       The client connects by itself (5.2.2) and retries the revocations by itself.
    }
}
```

- **Before the first frame** only the four unencrypted files are decoded, `sign_in.json`'s existence is checked, and self-setup and the re-rank run on the last known `Home`. Decryption never holds the frame (sign-in S6). Until `client.restore` runs, the client holds the last known home but no sign-in, so `connection` is `Reconnecting` (or `Offline`) and the notice delay covers the few milliseconds the Keystore takes.
- **The connection** follows `isStarted` and the client's sign-in inside the client (5.2.2). Rotation and a switch shorter than the background grace keep the socket.
- **`MainActivity`**

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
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
- **Only `MainActivity`, `AppNavigation` and `UpdateReceiver` read `App`.** Composables below `AppNavigation` receive `UiState` values and `on<Verb>` lambdas.
- **Dependencies `:app` adds:** `androidx.navigation3:navigation3-runtime` and `navigation3-ui` 1.2.2; `androidx.lifecycle:lifecycle-runtime-compose` 2.11.1 (already transitive at 2.9.4 through activity-compose; pinned for `LifecycleStartEffect` and `collectAsStateWithLifecycle`); `androidx.navigationevent:navigationevent-compose` 1.2.0 (transitive at 1.1.1 through navigation3-ui; pinned for `NavigationBackHandler`); OkHttp 5.5.1 (update decision S9; already in the APK through `:ha-client`). There is no ViewModel artifact, no DataStore, no `core-splashscreen`, no `lifecycle-process` and no DI framework. Versions were checked in `maven-metadata.xml` on 2026-12-01: 1.2.2 is Navigation 3's newest stable (1.3.0 is alpha); lifecycle 2.11.1 is stable (2.12 is alpha); navigationevent 1.2.0 is stable.

### 5.8 What happens when

| Moment | What happens |
|---|---|
| **Cold start, signed in** | `App.onCreate` reads the four unencrypted files on IO while the activity is created, and sees that `sign_in.json` exists. The client is built on the `HomeRecord`, self-setup runs, the re-rank runs, self-setup runs again, `isRestored` turns true, and the first frame draws the home as last seen. In parallel the sign-in is decrypted and handed to the client. `onStart` → `start()`; the client connects once it has the sign-in. On the LAN the sync replaces states in place within milliseconds, and the notice never shows unless the link takes longer than the notice delay |
| **Cold start, first run** | No files: `ConnectKey()`, first frame is Connect (designed, no spinner). After sign-in, Connect shows its own waiting step until `completeSignIn` returns on the first authoritative `Home`, then rule 2 of 5.4 |
| **Cold start, sign-in unreadable** | The first frame draws the last known home (the file exists). Decryption fails: both encrypted files, the key and `home.json` are deleted, `restore(null, emptyList())`, `isSignedIn = false`, and rule 1 shows `ConnectKey()` without a message (sign-in S6) |
| **Tap** | `App.send` → `client.send` (R2 shows the expectation) → synchronous pull into `AppState` → one `collectUiState` emission → recomposition in the next frame. Then R5 to R7 reconcile, within milliseconds or within 2 s for a chain |
| **Tap while reconnecting or starting** | The expectation shows at once. The command is written when the socket is ready, or dropped with `NotConnected` after 5 s |
| **Tap while offline** | `NotConnected` at once; the card says why |
| **Connection loss** | `Reconnecting` or `Offline`; the notice after the notice delay; "not reachable" after `Timing.unreachableAfter`; the screen keeps the last state; reconnect after 1, 2, 4 … s (5.2.5), at once when a route changes |
| **Home Assistant restart** (acceptance 8) | Close within 0.05 s, `Reconnecting`. Socket back after about 13 s → `Starting`: merge-only, commands work. `RUNNING` after about 25 s → authoritative → `Connected`, notice gone. Nothing vanishes in between |
| **Device added in Home Assistant** (acceptance 7) | `device_registry_updated` / `entity_registry_updated` → refetch after 500 ms → new structure → `reduce` reruns self-setup → the card appears in its room |
| **Edit step, undo, reset** | One reduce: the record gains or pops an undo step, `with(changes)` runs, the writer stores `layout_changes.json` with its undo steps in one atomic write. A created room or its undo also reruns self-setup |
| **Done** | `isEditing = false`. Nothing is written; Undo is offered again the next time edit mode opens |
| **Return from background within 5 s** | Socket still open; nothing reloads |
| **Return later** | `App` and `Home` are still in memory, so the screen never changes. `start()` reconnects. After `RERANK_BACKGROUND_MINUTES` (30 min) it re-ranks before the first frame of the return |
| **Process death** | As a cold start, plus the restored back stack, `isEditing`, the open sheet and the edit sheet state. Pending and errors are gone; the undo steps are not |
| **Rotation, dark theme, font scale, locale** | The activity is recreated; `App` keeps everything; the socket stays (grace); `rememberSaveable` restores screen-local state. No verb is cancelled, because none runs in a composition scope |
| **Sign-in gone** | The client forgets the server (`signIn` and `home` null) → `isSignedIn = false`, `server` kept → `setAll(ConnectKey(server))`; the sign-in writer deletes `sign_in.json`, the home writer `home.json`. Changes and use stay |
| **Sign-out** | `signOut()` → `AppState(isRestored = true)` → `client.signOut()` → the revocation is stored, then `sign_in.json` deleted; `home.json` deleted; empty changes and use written → `setAll(ConnectKey())`. The client revokes now if it can, else on later starts, route changes and announcements |
| **Room removed while open** | `roomUiState` returns `null` → the entry pops |

### 5.9 Edge cases

- **Two commands to one control in quick succession** (brightness drag): R4. One is in flight plus the latest; the latest expectation is shown. Only the final command of the drag counts as a use.
- **A command to several controls** (room light): one `call_service` with all targets; each target is pending and reconciled on its own; a partial `NoEffect` marks only the controls that did not follow.
- **A control turns unavailable mid-flight:** the reported state is `Unavailable` ≠ the expectation. R7 then gives `NoEffect`, but the card shows Unavailable, which outranks an error. The card derivation shows Unavailable and not the error.
- **A control vanishes while pending:** authoritative removal drops its pending and error entries with it.
- **An old answer after a reconnect:** message ids are per connection. Answers are matched to commands written on the same socket only; a socket's unanswered commands end by R9 at its close.
- **A held command and sign-out:** `signIn` turns null, the client closes the socket, held commands end with `NotConnected`, and their errors vanish with the `Home`.
- **The server id is learned after sign-in** (a server first reached by an entered address announces itself later): `changes.serverId` was empty and adopts the id; nothing is dropped. A new server that never announces itself cannot be told from the old one, so the changes stay and those that do not match go dormant (layout §8.7).
- **An undo step names an image file:** the file stays until no change and no undo step names it (5.3.6), so undoing a backdrop change shows the earlier image.
- **A clock change:** all timers use the monotonic clock (`TimeSource.Monotonic` in `:ha-client`, `SystemClock.elapsedRealtime` in `:app`). `savedAt`, `lastKnownAt` and use days use wall time, as the layout decision specifies.
- **A frozen process thawed with a due timer:** a timer that fires after the thaw acts on the current `Home`. A closed socket is already R9 territory, and timers check that their command still exists before acting.
- **A home with no last known state but signed in** (`home.json` set aside): the first frame is Home's designed loading state (glossary "loading"), never a spinner. It ends at the first `Home`; the due re-rank runs then.
- **Coalesced frames:** one frame can carry many messages. `apply` is called per message and the `StateFlow` conflates, so one frame costs one derivation per visible screen.
- **Slow reader:** Home Assistant drops a client with more than 4096 queued messages (`websocket_api/const.py`). The client decodes on `Dispatchers.Default` and never waits for the main thread.

### 5.10 What other decisions own

- **Sign-in and connection:** `SignIn` and `Revocation` contents, `Encryption`'s envelope and key, discovery and `PhoneRoutes`, address candidates and switching, the cleartext policy, refresh and revocation tables, `Connect`'s steps and copy.
- **Layout heuristics:** `SelfSetup`, `SetupInput`, `GeneratedLayout`, `HomeLayout`, `LayoutChange` and its subtypes, `LayoutChangeRecord` with undo, `UseRecord` with `counted` and `rerank`, reset scopes, the proposal rule.
- **Brightness and edit mode:** `EditState`, the input modifiers, which screens leave edit mode on back, and the undo semantics.
- **Palette:** `BackdropRecord`, the image files, preparing and drawing a backdrop, `Accent` (which `SetAccent` names).
- **Room transition:** `NavDisplay`'s scene strategies, `RoomTransitions` and the room's back handler.
- **Update mechanism:** `Update`, `UpdateState`, `UpdateReceiver` and `LeaveEffect`.
- **Design specification:** `Timing.noticeDelay`, `Timing.unreachableAfter`, `Timing.errorDwell`, `Counts`, `ConnectionNotice`, the window theme colour, and the copy of each error variant.

## 6. Risks and mitigations

| Risk | Mitigation |
|---|---|
| Derivation on the main thread costs frames during the room transition in a busy home | Scenario with churn (section 8). The remedy is fixed: `flowOn(Dispatchers.Default)` inside `collectUiState`, applied once for all screens. A finer state model only if that fails |
| `SelfSetup` is slow on the grown instance, and a cold start now runs it twice (before and after the re-rank) | The 4 ms gate (5.3.2), measured in the first emulator run for both runs together |
| `App` grows into a hub | A4 split now; review limit 300 lines; growth goes into a new concern class |
| Merge-only keeps controls deleted while Home Assistant was down until `RUNNING` (17–25 s measured) | Accepted: a control that is briefly too many is calmer than a home that empties. A command to it ends as `Rejected` or `NoEffect` |
| A command written during `Starting` reaches a component that has not loaded | R8 `Rejected` with Home Assistant's reason; the copy pass words "Home Assistant is starting" |
| Attribution by matching expectation credits someone else's identical change | Harmless: the state is what the user asked for |
| Process death during web view sign-in loses the typed password | Accepted and stated. The page restarts with fresh PKCE |
| Back stack restore under R8 | Explicit `SerializersModule`, so no reflection. One emulator scenario kills the process in a room and checks the restore |
| The photo picker takes longer than the background grace | The socket closes and reconnects on return; the screen stays; the notice shows only if the reconnect takes longer than the notice delay. Measured in the emulator run, not assumed |
| `layout_changes.json` grows with undo | At most 20 compacted steps, kept across Done and restarts; encoding on IO; conflated writes |
| After a sign-in that cannot be decrypted, the client still holds the last known home in memory | `AppState.home` is null while not signed in, and `home.json` is deleted, so nothing shows it; a new sign-in loads authoritatively before Connect ends. `restore(null, …)` dropping it is a small `:ha-client` change, left open |
| `:app` needs the sign-in decision's 10 s discovery window after a route change but may hold no number | Open: a `:design` `Timing` token or a public `:ha-client` constant, decided by their owners before discovery is wired |
| Glossary drift: new names | The additions below and in the Amendments enter the glossary before code |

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

**Read for the amendments of 2026-12-01** (no network source needed): the public API of `:ha-client` (`ha-client/src/main`, dev afed816: `HomeAssistantClient.kt`, `Home.kt`, `HomeRecord.kt`, `SignIn.kt`, `Revocation.kt`, `Server.kt`, `Address.kt`, `ConnectionLoop.kt` for `BACKGROUND_GRACE`, `ClientState.kt` for `forget()`), the public API of `:layout` (`layout/src/main`: `SelfSetup.kt`, `SetupInput.kt`, `GeneratedLayout.kt`, `HomeLayout.kt`, `LayoutChange.kt`, `LayoutChangeRecord.kt`, `UseRecord.kt`), `:design`'s `Timing.kt`, `Counts.kt` and `component/ConnectionNotice.kt`, and the decisions named in the Amendments.

No Gradle was run for this decision. No new prototype was needed: every rule above is either measured in the options' prototypes or read in the source cited.

## 8. Measured in the first emulator run

1. Cold start: time from process start to first frame, the decode time of `home.json`, `layout_changes.json` (with 20 undo steps) and `use.json` on the grown instance, and the time from first frame to `client.restore` (decryption).
2. `SelfSetup.generate` time on the grown instance (gate 4 ms), once and for the two runs of a cold start.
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

## Amendments

### 2026-12-01 (second): the built `:ha-client` and `:layout`, brightness §9, palette, update

The decision was written before `:ha-client` and `:layout` were built and before the brightness and edit-mode, palette and update decisions. The sections above now read as the current specification; each change and its reason is listed here. Conflicts were settled in favour of the built code unless the code broke a brief rule; none did.

**Against the built `:ha-client` (and the sign-in decision's Amendments)**
1. **The sign-in is an output, not an input** (1, 5.1, 5.2.1, 5.2.2, 5.3.3, 5.7). Was: the constructor took `signIn: StateFlow<SignIn?>` and a `saveSignIn` callback. Built: the client emits `signIn` and `revocations` and takes them back once through `restore(signIn, revocations)`; its constructor takes `lastKnown`, `routes`, `announcements`, `localNetworkAllowed`, `isStarted`, `packageName`, `errorDuration`, `scope`. Reason: the client is the only place that refreshes, learns addresses and revokes, so it owns the value; `:app` only stores bytes. 5.2.1 lists the whole built API (`activeAddress`, `homeOnlyAway`, `servers`, `check`, both `signInRequest`s, `completeSignIn`, `signOut`, `image`, `still`).
2. **Five files, not four** (5.6.2). `revocations.json` joins `sign_in.json` in `noBackupFilesDir`, encrypted the same way (sign-in S6), store `revocationStore`. `backdrops/backdrops.json` (palette) is a sixth store, owned by `BackdropImages`. Reason: the sign-in decision and the built client keep revocations until they reach the server, and they hold a refresh token.
3. **`Store<T>` stores bytes** (1, 5.6.1). Was: `Store<T>(file, KSerializer<T>, Encryption?)`. Now: the primary constructor takes `encode`/`decode` functions, and a second constructor takes a `KSerializer` for JSON. Reason: `SignIn` and `Revocation` keep their fields internal to `:ha-client` (so no token leaks through a public field or `toString`) and offer only `encode()`/`decode()` as bytes; one store type still covers every file. `StoreJson` gains `allowStructuredMapKeys` for `Move.placed`, and `TolerantListSerializer` moved into `:layout` as built.
4. **`ConnectKey` carries the server** (5.4, 5.5, 5.8). Was: `data object ConnectKey`. Now: `data class ConnectKey(val server: Server? = null)`, set only when Home Assistant ended the sign-in. Reason: the sign-in decision's S7 400 row puts the server in the key so Connect can open on it with `connect_signed_out_by_server`; `sign_in.json` is already deleted then, and only the back stack survives process death. `Server` is `@Serializable` as built. `AppState.server` (kept on a sign-in gone, null after `signOut()`) gives the value.
5. **Cold start reads only the unencrypted files before the first frame** (1, 2, 5.7, 5.8). Was: "the four files", the sign-in included. Now: `home.json`, `layout_changes.json`, `use.json` and `backdrops.json` are decoded and `sign_in.json`'s existence is checked; decryption runs in parallel and ends in `client.restore`. Reason: sign-in S6 ("a file check, with no decryption before the first frame") and the built client, which needs `lastKnown` in its constructor but the sign-in only in `restore`. A decryption failure follows S6 (both files and the key deleted, last known state dropped, Connect without a message).
6. **Settings verbs** (5.3.4, 5.6.2). Was: `signOut()` revoked through the client, deleted the files itself and set the sign-in flow. Now: `signOut()` resets `AppState` and calls `client.signOut()`; the writers do the rest, and one sign-in writer stores the revocation before it deletes `sign_in.json`. Revocation retries on start, route change and discovery are the client's (built; sign-in amendments), so `:app` has no retry verb. Settings reads `server` and `activeAddress` from `AppState`.
7. **The background grace** (5.2.2, 5.2.5, 6). It stays 5 s and in the client, as built: the private constant `BACKGROUND_GRACE` in `ConnectionLoop.kt`. The name `BackgroundGrace` the glossary gives as a code form does not exist in code; `:app` never names the grace and passes no value for it. The photo picker risk row now says "longer than the background grace".
8. **`Home` fields as built** (5.2.1): `language`, `weatherControls` and `prior` added; `hasSameStructure` compares the one internal structure instance and the weather control. `HomeRecord` is opaque to `:app` except `savedAt`, which gives the notice's "as of" at a cold start (`lastKnownAt`). The `apply` inputs and the test names are the built ones (`HomeTest`, `ConnectionTest`, `RefreshTest`).
9. **Discovery belongs to `App`, not to Connect** (5.3.6, 5.3.7). Was: Connect's entry started and stopped NSD. Now: `App` feeds `announcements` to the client while Connect is shown, after a route change and while not Connected (sign-in S3 "When it runs"), because the built client also proves home addresses and retries revocations from announcements. Connect's `startDiscovery()`/`stopDiscovery()` now only say that Connect is shown.

**Against the built `:layout` (layout §8.8 and its Amendments)**
10. **Self-setup input** (5.3.1, 5.3.2). Was: `SelfSetup.generate(home, useAtStart, now())` with a `useAtStart` snapshot in `AppState`. Now: `generate(home, setupInput)`; `AppState.setupInput` holds created rooms, proposal answer, words, sizes, `Counts.groupingMinCards`, `Counts.favouriteSlots` and the `UseRecord` as of the last re-rank. The funnel reruns self-setup when the structure or the setup input changes.
11. **Re-rank** (5.3.2, 5.3.4, 5.8). `UseRecord.rerank(generated, unavailable, now)` runs at a cold start before the first frame and at a return after `RERANK_BACKGROUND_MINUTES`; the prior is copied from `Home.prior` once. Reason: layout §8.6 and the built `UseRecord`; the snapshot lives in the record (`rankedCounts`), so `useAtStart` is gone.
12. **Edit verbs** (5.3.4). `change(change)` and `reset(scope)` pass `generated` (`with(change, generated)`, `reset(scope, generated)`); `move(subject, into, before)` and `addCard(control, into)` are new verbs that record `GeneratedLayout.move`/`addCard`'s step inside one reduce, because only `:layout` knows generated containers and the step must be computed against the state it is applied to. `confirmProposal(rooms)` takes the proposal's rooms.
13. **Use counting** (5.3.4). `UseRecord.counted(subjects: Collection<LayoutKey>, now)` counts a card with its room, or a room alone, so `send` takes the subjects, and `countUse(room)` counts a room opening (layout §8.6 table). A favourite counts toward its own room (`CardLayout.room`): the reading of "the room the card is shown in" for Home.
14. **`CardSize`** is declared in both `:layout` and `:design`; `:app` maps it in one place (`card/CardSizes.kt`), as `state.md` asks.

**Brightness and edit mode §9 ("Architecture decision" bullet)**
15. `finishEditing()` and `withoutUndo()` are removed; Done only sets `isEditing = false` (5.3.4, 5.4: `onFinishEditing` became `onDone`).
16. `App.change(step: List<LayoutChange>)` and `send(command, …, isUse: Boolean = true)` are added (5.3.4). A drag's intermediate commands pass `isUse = false`.
17. The `LayoutChangeRecord` undo row reads "at most 20, kept across Done and restarts" (5.3.1); the risk row "cleared on Done" is replaced (6).
18. `BackdropImages` keeps every image file an undo step refers to, and stores each picked image under a new key so an older step's file is never overwritten (5.3.6, 5.9).

**Palette and update**
19. **Palette 6.1/6.8's `BackdropStore` is `backdropStore`**, a `Store<List<BackdropRecord>>` property of `BackdropImages` (5.3.6, 5.6.2), not a class: the glossary's Persistence row allows one persistence type, and `<concept>Store` names its instances. `BackdropImages` owns `filesDir/backdrops/`, fetches area pictures through `client::image(Room.image)` (palette 6.8 asked for a `backdropImage(roomId)` in the client; the built `image(path)` with `Room.image` does that job), and its records reach `AppState.backdrops`, because Home, Room and All rooms all read them. `backdrops/` is excluded from Auto Backup (25 MB quota).
20. **`Update`** is built synchronously, first in `onCreate`, before `restore()`, as `Update(context, scope, isStarted)` (a `lateinit var` assigned there: update S1 asks for a `val`, but an Application's context is attached only after its constructor, and `Application.onCreate` still runs before any receiver); its verbs are `download()`, `install()`, `leave()`, `acknowledge()`, `receive(status)`; its error is `UpdatePhase.Failed`; `homeUiState` takes `UpdateState` for the update notice; `LeaveEffect` sits in `AppNavigation` (update S1, S6, S8; 5.3.5, 5.3.6, 5.4, 5.5, 5.7). OkHttp is listed among `:app`'s dependencies.

**Other decisions and the design specification**
21. **Sign-out drops the changes and use** (5.3.4, 5.6.2). Was: "changes and use are kept" at sign-out. Now dropped, as layout §8.6 ("Sign-out deletes `use.json` together with `layout_changes.json`"), brightness §7.3 and the glossary's Undo row ("dropped with the changes at sign-out or for a new server") say; this decision was the only one keeping them. A sign-in that Home Assistant ended still keeps them.
22. **A new server** is detected by comparing `changes.serverId` with the sign-in's server id only when both are known; an empty stored id adopts the new one (5.3.3, 5.9). Reason: the built `Server.id` is null until the server announces itself, and is learned later; the old rule would have dropped every change at that moment.
23. **Notice inputs** (5.3.1, 5.3.3, 5.3.5). `NoticeDelay` is the built token `Timing.noticeDelay`; `AppState` gains `isUnreachable` (`Timing.unreachableAfter`), `homeOnlyAway` (client) and `lastKnownAt`, because components 5.5's `ConnectionNotice` has `Unreachable(asOf)` and `Offline(asOf)` and the sign-in amendments add the home-only notice. `errorDuration` is `Timing.errorDwell` (8 s), no longer "5 s until the specification sets it".
24. **Rooms open through `RoomTransitions.open`**, not `addIfResumed` (5.4), and `NavDisplay`'s scene strategies are the room transition decision's (5.10), as that decision's 5.2 fixed.
25. **No numbers in `:app`** (5, 5.2.2): every duration and count `:app` uses is named (`Timing`, `Counts`, `RERANK_BACKGROUND_MINUTES`); the one exception still open is discovery's 10 s after a route change (6).
26. **Kept against the layout decision's §8.1 and §8.6** (unchanged here, recorded so that nobody builds the other reading): self-setup runs inside `reduce` on the main thread behind the 4 ms gate, not "on `Dispatchers.Default`, debounced 500 ms", because the client already debounces registry refetches and the first frame needs the generated layout synchronously; and `use.json` is written on every use, conflated, not "at most one per 10 s, plus on `ON_STOP`", because of challenge A2 (the freezer) and because `:app` may hold no such number. This decision owns when these run and are stored (5.10).

**Names for the glossary owner** (not used in code before they are added): `AppState.server`, `homeOnlyAway` (field), `isUnreachable`, `lastKnownAt`, `setupInput`, `backdrops`; `App.countUse`, `App.move`, `App.addCard` (edit verbs), `App.send`'s `subjects` and `isUse`; `Connect.choose`, `enter`, `signIn`, `allowLocalNetwork`; `ConnectKey.server`; `backdropStore`; `Encryption.seal`, `open`, `deleteKey`; `card/CardSizes.kt`. The Connection row's code form `BackgroundGrace` should read `BACKGROUND_GRACE` (private in `:ha-client`), and the Notice row's `NoticeDelay` should read `Timing.noticeDelay`.

### 2026-12-01 (third): review of the `:app` core

Recorded with the fixes of the `:app` core review (dev 691c852..9a4cdf5; evidence/app-core/live-check.md, "Review fixes"). The sections above still read as written; where this list differs, this list holds.

27. **The re-rank holds the frames** (5.3.1, 5.3.2, 5.7, 5.8). Self-setup runs on `Dispatchers.Default` (the 4 ms gate's remedy, built; live-check note 1). `AppState.isReranking` is true from the re-rank until the generation on its use is applied, and `MainActivity`'s pre-draw listener stays registered for the activity's life and draws only while `isRestored && !isReranking`. So a return after `RERANK_BACKGROUND_MINUTES` never draws the old order, and when the re-rank is due for the first home, the layout generated before it is never drawn either (the loading state stays until the re-ranked one is ready). Reason: 5.3.2 "never while a screen shows the result of the previous one" and layout 8.6.
28. **The client is built on `Dispatchers.Default`** (5.7 b): its OkHttp client sets up TLS and loads the certificate stores; nothing in it needs the main thread, which is creating the activity then.
29. **Sign-in files: permanent and passing read failures** (5.6.1, 5.6.2, 5.8). `Encryption.open` returns null only for sign-in S6's permanent failures (bad tag, invalidated or unrecoverable key, missing key, unknown version, malformed envelope); any other Keystore failure, and a read error of an encrypted file, makes `Store.read` throw `IOException`. `readSignIn` then keeps both files and the key, and reads again at the next return to the foreground (`isStarted` false, then true); until then the client has no sign-in and the screen shows the last known home with the connection notice.
30. **The sign-in writer** (5.6.2). `Store.write` returns whether it wrote. `sign_in.json` is deleted only after the revocation was stored (or there is none), so a sign-out whose revocation cannot be sealed keeps the sign-in for a later start to revoke. The writer skips the values identical to the restored pair instead of `drop(1)`, so a refresh or a sign-in gone that the client emits before the writer subscribes is stored.
31. **`home.json`'s time is the time the home was last live** (5.6.2, 5.6.3). The home writer also writes when the home stops being live (Connected to anything else, still signed in); `stop()` writes only while Connected. `HomeRecord.savedAt`, and so `lastKnownAt` after a cold start, is then never later than the home was live.
32. **A failing area picture** (5.5, palette 6.8). Besides `Store` I/O and a connection pass, `BackdropImages` catches per picture: an `IOException`, `IllegalArgumentException` or `IllegalStateException` from fetching (a `Room.image` that is no URL path), decoding or storing keeps the generated backdrop for that room, instead of ending the process at every start.
33. **Edit verbs land with their callers** (5.3.4). `change(step)` and `undo()` were removed: nothing called them (brief section 6, no unused code). The edit verbs of 5.3.4 stay specified and are added together with edit mode.
34. **`card/CardSizes.kt` holds the size rules** (5.3.1, amendment 14). `:design` has no per-type or per-component size rule to read (it does not know `CardType`), so `sizeRules` holds layout S5's starting values ("until it exists") in `:app`. When `:design` exposes the sizes each card component allows, `sizeRules` reads them; the `:layout`↔`:design` `CardSize` mapping joins this file when a card is first drawn.
35. **Discovery's due rule** (5.3.7) lives in `connect/Discovery.kt` as `Context.announcements(isStarted, isAllowed, routes, connection, scope)`. Still missing: Connect shown (no Connect yet) and the 10 s after a local route appears (no token; risk table). Without the second, a Connected phone that comes home does not see the announcement that proves and switches to the home address (sign-in S9.4 trigger 2) until the connection drops.

### 2026-12-01 (fourth): room in `App` for the phase 3 verbs

Recorded with dev dd4cd63..b688de9 (evidence/app-core/follow-ups.md, "App shape"). Where this list differs from the sections above or from earlier amendments, this list holds.

36. **`App`'s shape** (5.3.3, 5.3.4, 5.7). Was: every verb a member of `App`, all collectors in `App`, and "crossing [the 300-line limit] means a new concern class". Now three places, and no new type:
    - **`App.kt`**, the class: its state and the funnel (`reduce`, `generateWhenDue`), the lifecycle (`onCreate`, `start`, `stop`), the restore sequence (`restore`, `restoreSignIn`, `follow`), the client's inputs (`isStarted`, `localNetworkAllowed`, `discoveryDue`), the stores, the client, the concern classes as properties, and the verbs that call the client or one of `App`'s private fields (`send`, `signOut`). The sign-in's collector stays here (it starts after `client.restore` and marks a re-rank due), and so does the line that feeds discovery (it sets an input, not `AppState`).
    - **`ClientCollectors.kt`**: `CoroutineScope.collectClient(client, reduce)`, every collector of a client output that reduces into `AppState` (home, connection, active address, home only away, notice, unreachable), with its private `held`. `follow()` calls it with `::reduce`, so `App` is still the only reader of the client (A6) and `reduce` stays private.
    - **`LayoutVerbs.kt`** (root package, not yet created): a verb whose whole body is one `reduce` over `:layout`'s reducers is an extension function `fun App.<verb>(…)` here, its body as in 5.3.4's table. The first verb to land changes `reduce` from `private` to `internal`; nothing but these verbs calls it from outside `App`. Call sites read as for a member (`app.undo()`, `app::undo`).

    Reason. Detekt allows 11 functions in a class (`TooManyFunctions`, `allowedFunctionsPerClass` 11 in 2.0.0-alpha.7, reported only above it); `App` has 10 of its own, which restore, the funnel and the lifecycle need, and phase 3 brings nine verbs. A concern class (5.3.6) owns asynchronous work and a state of its own; the nine verbs own neither, so a class for them would only forward to `App.reduce`, the wrapper layer the brief forbids. Extension functions add no type, keep each verb a line beside its siblings, and give the parallel phase 3 engineers a file in which each only appends. The collectors were the largest block that needs nothing private of `App` but the funnel. Rejected: raising detekt's threshold for `App` (a suppression by configuration); a state holder split out of `App` (a second holder and a new abstraction); a `StoredFiles` class gathering the stores (a grouping without a need: the writers and the sign-in reading are already top-level functions beside the stores).

    Where each phase 3 addition goes:

    | Addition | Place |
    |---|---|
    | `countUse(room)`, `change(change)`, `change(step)`, `move(subject, into, before)`, `addCard(control, into)`, `undo()`, `reset(scope)`, `confirmProposal(rooms)`, `skipProposal()` | `LayoutVerbs.kt`, one `fun App.<verb>` each, added with its caller; the bodies are 5.3.4's (`move` and `addCard` compute their step inside the same `reduce`, against the state they apply to) |
    | `update` | `App`, first among the concern-class properties: `val update: Update by lazy { Update(this, scope, isStarted) }`, touched as the first statement of `onCreate` after `super.onCreate()` (decisions.md, "App core follow-ups"; replaces 5.7's and amendment 20's `lateinit var`) |
    | `connect` | `App`, beside `backdropImages` and like it read only once the state is restored: `val connect: Connect by lazy { Connect(…) }` with the client functions of 5.3.6 and, for `allowLocalNetwork`, a lambda that sets `localNetworkAllowed` |
    | Connect's trigger for discovery | `App`: `isConnectShown = MutableStateFlow(false)` beside `discoveryDue`, handed to `Connect` for `startDiscovery()`/`stopDiscovery()`; the last line of `follow()` becomes `combine(client.discoveryDue, isConnectShown, Boolean::or).collect { discoveryDue.value = it }` |

    Size. `App.kt` was 295 lines and 10 functions; it is 264 and 10. With `update`, `connect` and Connect's trigger about 282 and 10, under the 300-line review limit and detekt's 11. A member function or about 15 lines beyond that means moving the next part the decision names first: the sign-in restore (`restoreSignIn`'s writer and `restore`'s decryption) beside the stores in `StoredFiles.kt`.
