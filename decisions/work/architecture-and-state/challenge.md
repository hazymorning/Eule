# Architecture and state model: the case against the favourite

Written 2026-12-01 by a fresh agent who wrote none of the options. Target: the favourite in `comparison.md` section 5 (option 2's app shell, `App` + `AppState` + pure reducers, over option 1's `HomeAssistantClient`, plus three parts from option 3). Inputs: the three options, the comparison, the sources below, and two small probes against the lab instances (section 5).

## Verdict

The favourite's core holds up: option 1's client rules (merge until `RUNNING`, attribution by context id), the `Store<T>` over `AtomicFile`, and holding the first frame with a pre-draw listener. No rejected option beats it as a whole. But the record it would leave has four problems:

1. **Its lead is an artefact of the scoring.** The comparison compares line counts that measure different things (section 1). Scored fairly, option 1 and option 2 tie at 3.80. The container choice is still open and has to be argued, not taken from the scores.
2. **Two of its own rules work against the brief.** Rule 3 holds a tap until an *authoritative* `Home` exists, which needs `RUNNING`. During a Home Assistant restart this makes every tap fail as "no connection" for about 12 s while the socket is up (D1). Rule 4's 10 s background grace matches the 10 s after which Android 14+ freezes a cached app and the system kills its TCP sockets (D2).
3. **Its wiring sketch breaks "rotation … loses nothing".** It contradicts its own "reduce, then launch" rule with `suspend` verbs called from composition (D3).
4. **"`App` as a hub" is not a risk to watch at 300 lines.** The feature list makes it certain, so the split has to be decided now (D4).

Recommendation: **keep the favourite, with amendments A1 to A6 (section 4) made part of the decision.** Do not switch to per-entry ViewModels (section 3), unless the A4 split cannot hold the Connect screen. In that case switch the whole shell now, never in the middle of phase 3.

## 1. The margin over option 1 is not real

The comparison gives option 2 a 5 and option 1 a 2 on C2 (small surface, weight 20). That difference is 0.6 of the total, and the total gap is only 0.4 (4.00 against 3.60). The scores rest on these two estimates:

| | Option 1 "2 000–2 500 lines" (its section 5) | Option 2 "650–900 lines" (its section 5) |
|---|---|---|
| `:ha-client` reducer, reconciliation R1–R9, merge-only | 350–450 **included** | **excluded** ("`:ha-client` internals … excluded") |
| Connection loop | 250–300 **included** | **excluded** |
| Screen UiState types and derivations | 900–1 200 ("six ViewModels with their UiState types and reduce functions") | 150–250 ("six screen derivations") |
| Stores, App, Activity, navigation | about 450 | about 300–400 |

- **Two rows are not comparable.** About 600–750 of option 1's lines are `:ha-client` internals, which the favourite keeps anyway.
- **The UiState row counts the same work twice over.** Both rows build the same `HomeUiState` and `RoomUiState` from the same inputs: cards, status line, favourites, weather and room cards. The ViewModel class shells themselves are about 20–40 lines each, so 120–240 lines in all.
- **The fair gap is small.** At equal scope it is roughly 200–400 lines, plus four artifacts in option 1. Two of those artifacts (`core-splashscreen`, DataStore) the comparison itself shows to be replaceable (F4, `AtomicFile`). A third, `lifecycle-process`, is also dropped by the favourite.

A fair C2 is **4 for option 2 and 3 for option 1**. Then option 1 = 3.60 + 0.20 = **3.80**, and option 2 = 4.00 − 0.20 = **3.80**. The C1 and C3 arguments do not decide between the two shells either, because the favourite takes option 1's client and with it every C1/C3 point that separated them (F1, F8). What is left to decide is the shell alone: **`App` with derivation functions, or a thin ViewModel per entry.** Section 3 argues it on the merits.

## 2. Defects in the favourite as written

### D1. Rule 3 waits for the wrong moment, and says the wrong reason

As written, rule 1 makes `connection` `Connected` "only after an authoritative `Home`", and authoritative means after `RUNNING`. Rule 3 sends a held tap "as soon as it is `Connected`", or fails it with `NotConnected` after 5 s. Together:

- **Home Assistant restart.** In option 1's own `reconnect.log`, `auth_ok` comes at +13.11 s and `RUNNING` at +24.87 s. For those **11.8 s the socket is authenticated, yet every tap is held for 5 s and then fails with `NotConnected`.** The copy says "no connection", which is false. The brief asks that actions "fail visibly and kindly", and the copy rules ask for "short, concrete". Meanwhile Home Assistant would execute the call for every integration already loaded. "Home Assistant … executes" argues for letting it.
- **Every cold start after 30 minutes.** The access token lasts 30 minutes (`auth/const.py`: `ACCESS_TOKEN_EXPIRATION = timedelta(minutes=30)`). So the usual cold start begins with a REST refresh, then the socket, then the authoritative load. The held tap waits for all of it.
  - On the grown lab instance, `auth_ok` costs one round trip and 92 bytes. The authoritative `Home` (`get_config`, four registry lists, the `subscribe_entities` snapshot) costs another round trip and **200 350 bytes** uncompressed (probe, section 5).
  - On a remote connection over mobile data, that transfer is what eats the 5 s budget, and it is not needed to execute a command.
- **Waiting is unnecessary for correct attribution.** Home Assistant handles the messages of one connection in order:
  - `ActiveConnection.async_handle` calls each handler directly (`websocket_api/connection.py`, lines 272–329).
  - `handle_subscribe_entities` is a plain callback that registers its `state_changed` listener before it returns (`commands.py`, lines 495–520).
  - `call_service` is an `async_response` handler, scheduled as a background task with `eager_start=True` (`decorators.py`, lines 31–50).
  - So with `subscribe_entities` written before `call_service` on the same socket, the listener exists before the service runs, and the attributed change (context `id` or `parent_id`) reaches the client either in the snapshot or as a diff.

**Fix (A1).** A held or new command is written as soon as the socket is authenticated and `subscribe_entities` has been written ahead of it. It does not wait for the registry lists, the snapshot or `RUNNING`.

- `Connected`, the value that drives the notice, keeps its meaning: "the home on screen is live".
- Rule 3's 5 s bound and "never sent later" stay.
- A call to an integration that has not loaded yet returns `not_found` and becomes `Rejected`. The copy pass decides its wording ("Home Assistant is starting").

### D2. The 10 s background grace races Android's freezer

Facts:
- **The process lifecycle.** "Any work that `Activity` instances perform after the `onStop()` method has been called and returned, while in this state [cached], is unreliable and strongly discouraged … Shortly after an app process enters a cached state, background work is disallowed" (Android 14 behaviour changes for all apps).
- **The freezer.** AOSP's cached-apps freezer page says that from Android 14 "app processes in the cached state are frozen 10 seconds after entering the cached state". It also says: "If all processes for a particular app are frozen, the system terminates any active TCP sockets maintained by the app."

Consequences for rule 4 ("`App.stop()` closes the socket after 10 s unless `start()` comes first"):
- **The grace is about the same length as the freeze delay.** Whichever fires first decides who closes the socket. Either way it is closed after about 10 s, so the grace buys rotation and very short app switches, nothing more.
- **The photo picker case depends on timing.** "The photo picker … keep[s] the connection" holds only if the user picks within about 10 s, and only if the process is not counted as cached while the picker is on top. That is unverified.
- **Anything tied to the end of the grace is unreliable.** The favourite writes the last known state "at `stop()`", and rule 4 makes the moment of `stop()` ambiguous. If the flush runs when the grace ends, it can be frozen or killed before it writes. Acceptance 8 ("App killed and cold-started: last state at once") would then show an older state.
- **The timer can fire late, after a thaw.** A `delay` that falls due while the process is frozen fires after the thaw, possibly before `start()` runs. The reconnect path must treat a socket the system closed as the normal case.

**Fix (A2).** Write `home.json` and the use counts at `Activity.onStop`, not at the end of the grace. Keep the grace below the freeze delay (5 s is enough for rotation and a quick switch). Treat a socket closed by the system on return as an ordinary reconnect. Measure the photo picker case in the emulator run before claiming it.

### D3. `suspend` verbs called from composition lose work on any configuration change

The favourite's wiring is option 2's `App` (option 2, section 3.8). It declares `suspend fun discover()`, `suspend fun signIn(address: Address)` and `suspend fun setImage(room: RoomId, image: Uri)`. A `suspend` verb has to be called from a composition scope (`rememberCoroutineScope` or `LaunchedEffect`), and that scope is cancelled when the activity is recreated.

- **Recreation happens on a portrait-first phone too.** System dark mode switching at sunset, a font scale change, a locale change, multi-window resizing and a fold all recreate the activity.
- **`setImage` would be cancelled between picking and storing.** The backdrop the user chose silently never applies. That breaks "Rotation, process death and return from background lose nothing".
- **The comparison charged option 3 with exactly this** ("A presenter that launches work is cancelled by rotation", C3). The favourite contains the same flaw and breaks its own rule that "each verb is 'reduce, then launch the effect'".

**Fix (A3).** Every `App` verb is non-suspending. It reduces, launches its work in the app scope, and its outcome is a value in state.

- Only work that should stop when its screen stops is tied to composition. Discovery is the one case: NSD should not run in the background. It starts and stops with `LifecycleStartEffect` and keeps its results in state, so a restart after recreation is harmless.

### D4. The hub is certain, so the split must be decided now

Count what `App` must hold under the favourite, from the brief's features alone:
- Verbs: `start`, `stop`, `run`, `change`, `reset`, `discover` plus stopping it, `signIn`, `signOut`, `setImage`, removing an image, confirming or skipping proposed rooms, checking for an update, downloading, installing.
- Machinery: restore, three or four persistence writers, the network callback, the error timer.

That is about twenty members before any of their bodies. The "about 300 lines" review trigger will fire in phase 3. The documented exit, "wrap a screen's verbs in a plain class", then brings in a second state-holder shape in the middle of feature work. That runs against "one pattern per concern" and churns the glossary while several agents build features in parallel.

**Fix (A4).** Decide the split now, as part of the wiring pattern:
- **`App` holds only state that more than one screen reads**: the home, the layout, changes, use counts and connection, in `AppState`. It also holds the verbs on that state (`run`, `change`, `reset`, `start`, `stop`).
- **Each other concern with its own asynchronous state is one plain class, built in `App.onCreate`**: sign-in, discovery, update and backdrop import. Each exposes one `StateFlow` of its own immutable state plus non-suspending verbs. Its owner decision names it through the glossary.
- **The screen that shows such a concern derives its UiState** from `App.state` and that class's state, with the same `collectUiState`.
- **The class takes `AppState` fields out.** `found`, `signInError` and `update` leave `AppState`, which then stops carrying fields that only one screen reads.

This is the same pattern (an immutable value in a `StateFlow`, changed by one owner, derived by a pure function), so state still has one pattern.

### D5. The frame-time evidence comes from a lab that does not churn

- **C4 and F6 rest on numbers from a quiet lab.** "Headroom stays ample" and the remedy "`flowOn` inside `collectUiState` if needed" come from a JVM measurement of 600 messages. Option 1's `churn.log` and option 3's probe both show that the lab instances have almost no idle churn.
- **Real homes are not quiet.** Power meters, signal-strength and voltage sensors report continuously. Under the favourite each frame reruns the visible screens' derivations, two of them during the room transition, on the main thread.
- **So the emulator run would not test the risk.** The emulator run is meant to prove "Scrolling and the room transition drop no frames, proven with numbers from a device". Against these instances it would pass without exercising the risk.

**Fix (A5).** The emulator scenario for the room transition and scrolling runs with a churn source on the grown instance: entities that update continuously, a mix of shown and diagnostic. Its rate is a stated parameter, so the frame numbers mean something for a busy home.

### D6. The hybrid has two funnels, so "one writer" needs a rule (minor)

Option 2's strength was "one value, one funnel, one writer". The hybrid has two:
- `Home.apply` inside the client, under `MutableStateFlow.update` on the client's dispatcher and on the caller's thread for `send`;
- `App.reduce` on the main thread, which copies `home` and `connection` into `AppState` one dispatch later.

A screen that read `client.home` directly would see a different value from one that reads `AppState`.

**Fix (A6).** Only `App` collects the client's flows, and no screen sees the client. Each tap has two main-thread hops before the frame (the collector, then `collectUiState`). That fits within 100 ms, but it should be among the first measurements.

## 3. Is a rejected option or another combination better?

- **Option 3: no.** The comparison's F2 (it does not compile in `:ha-client` as the skeleton builds it) and F7 (silently lost updates with two writers) stand. I did not re-run them; the comparison's evidence is specific and reproducible.
- **Option 1 whole: no.** DataStore, `core-splashscreen` and `lifecycle-process` add artifacts for jobs that 10–40 lines do.
- **"Option 1 slimmed" is the strongest alternative.** That is the favourite's client, `Store<T>` and pre-draw hold, but with one ViewModel per Navigation 3 entry in place of `App`'s screen-facing verbs.
  - It costs one artifact. ComponentActivity already brings `lifecycle-viewmodel` and `lifecycle-viewmodel-savedstate` (the `activity` 1.13.0 POM). Only `lifecycle-viewmodel-navigation3` (stable 2.11.1 per the options; 2.12 is in alpha) would be new.
  - Option 2 names it as its own fallback ("`AppState` and its reducers carry over unchanged").
  - Its advantage is a lifecycle-correct home for work scoped to one screen: it survives recreation, is cancelled on pop, and keeps `SavedStateHandle` for Connect across process death.
  - Its cost: in this app only Connect (and perhaps RoomProposal) has such work. For Home, Room, All rooms and Settings the ViewModel would only forward a derivation. That is the "wrapper layer without need" the brief forbids, and once A3 and A4 are made, the favourite already gives sign-in, discovery, update and backdrop import a lifecycle-correct home.
  - **My judgement: the amended favourite is better.** The trigger to switch is concrete: if the sign-in decision needs in-flight state that must outlive process death and cannot live in its A4 class plus `rememberSaveable`, switch the whole shell now. Switching costs little at this point because derivations and reducers carry over; in phase 3 it would not.

## 4. Amendments to record with the decision

| # | Amendment | Brief rule it protects |
|---|---|---|
| A1 | Commands are written once the socket is authenticated, after `subscribe_entities` on the same socket. They never wait for the registry lists, the snapshot or `RUNNING`. `Connected` (the notice) keeps its meaning. Rule 3's 5 s bound and "never sent later" stay | "Every tap shows effect …", "Actions fail visibly and kindly", "Home Assistant … executes" |
| A2 | `home.json` and use counts are flushed at `Activity.onStop`. The background grace is 5 s, below the 10 s freeze delay. A socket closed by the system on return is an ordinary reconnect. The photo picker claim is measured before it is relied on | "Rotation, process death and return from background lose nothing", acceptance 8 |
| A3 | No `suspend` verb on `App` or on an A4 class. Verbs reduce and launch in the app scope; outcomes are values. Only discovery is tied to the screen, through `LifecycleStartEffect` | "Rotation … lose nothing. No crash." |
| A4 | Split decided now: `AppState` holds only state more than one screen reads. Sign-in, discovery, update and backdrop import are one plain class each, built in `App`, each with one `StateFlow` and non-suspending verbs. `found`, `signInError` and `update` leave `AppState` | "One pattern per concern", "no manager, helper or wrapper layers without need" |
| A5 | The emulator frame scenario runs with a stated churn rate on the grown instance | "drop no frames, proven with numbers from a device" |
| A6 | Only `App` collects `HomeAssistantClient`'s flows; no screen sees the client | "One pattern per concern: state" |

The record should also correct the comparison's scores to option 1: 3.80, option 2: 3.80 (section 1), and state that the shell was chosen on the arguments in section 3, not on the totals.

## 5. What I checked

| Claim | Result | Evidence |
|---|---|---|
| Comparison C2: option 2 has a third of option 1's glue | **Misleading.** The two estimates cover different scope | Option 1 section 5 table; option 2 section 5 ("`:ha-client` internals … excluded") |
| A tap can be sent before the authoritative load without losing attribution | **True.** Messages are handled in order, `subscribe_entities` registers its listener synchronously, and `call_service` starts later as an eager task | Core 2026.11.3 `websocket_api/connection.py` lines 272–329; `decorators.py` lines 18–50; `commands.py` lines 495–520 |
| The authoritative load is heavy compared with authentication | Grown: `auth_ok` after 1 round trip and 92 B; the authoritative `Home` after **200 350 B**. Tidy: 122 748 B. Uncompressed, lab on loopback | `/tmp/zuhause/arch-challenge/load_probe.py`, `load.log` (scratch, not committed) |
| Restart window between `auth_ok` and `RUNNING` | 11.8 s (13.11 s to 24.87 s). During `NOT_RUNNING` `config/device_registry/list` returned **0 entries**, which confirms the merge rule (F1) | `evidence/architecture-and-state/option-1/reconnect.log` |
| Access token lifetime | 30 minutes | Core 2026.11.3 `homeassistant/auth/const.py` line 5 |
| Android 14+ freezes cached apps after 10 s and then kills their TCP sockets | **True** | https://source.android.com/docs/core/perf/cached-apps-freezer ; https://developer.android.com/about/versions/14/behavior-changes-all ("System enforces cached-app resource usage") |
| `list_for_display` leaves out disabled entities, and some state entities have no registry entry | True: grown has 370 registry entries, 46 disabled, 324 listed. Five states have no entry (`group.alle_fenster`, `group.erdgeschoss`, `sun.sun`, `zone.home`, `conversation.home_assistant`). Not an objection to the favourite, but self-setup must take groups from states | `/tmp/zuhause/arch-challenge/registry_probe.py`, `grown.log`, `tidy.log` |
| A ViewModel shell needs only `lifecycle-viewmodel-navigation3` | True: `activity` 1.13.0 depends on `lifecycle-viewmodel` and `lifecycle-viewmodel-savedstate` | https://dl.google.com/android/maven2/androidx/activity/activity/1.13.0/activity-1.13.0.pom |

Not attacked, because the checks hold:
- **Merge until `RUNNING` (F1).** Confirmed again by the empty device list above.
- **F2, F4 and F8.** I did not re-check them; the comparison cites them line by line.

Still open and unmeasured: the cold-start decode time, `SelfSetup` time, back stack restore under R8, and whether the process is counted as cached while the photo picker is on top.

No Gradle was run. The probes only read from the lab instances: they made no service calls and changed nothing.

## Sources

- https://github.com/home-assistant/core/tree/2026.11.3: `homeassistant/components/websocket_api/{connection,decorators,commands,http}.py`, `homeassistant/auth/const.py`, `homeassistant/helpers/entity_registry.py` (unavailable states written at `EVENT_HOMEASSISTANT_START`, lines 2986–2996)
- https://developer.android.com/about/versions/14/behavior-changes-all
- https://source.android.com/docs/core/perf/cached-apps-freezer
- https://dl.google.com/android/maven2/androidx/activity/activity/1.13.0/activity-1.13.0.pom ; https://dl.google.com/android/maven2/androidx/lifecycle/lifecycle-viewmodel-navigation3/maven-metadata.xml
- `option-1.md` sections 3.2, 3.3, 5, 6 and `evidence/architecture-and-state/option-1/reconnect.log`; `option-2.md` sections 3.1, 3.4, 3.8, 5, 7; `comparison.md` sections 3 to 6
