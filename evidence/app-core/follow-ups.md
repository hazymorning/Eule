# App core follow-ups: :ha-client and the backdrop pipeline

2026-12-01. Branch `local/client-followups`, integrated on `dev` by fast-forward in two steps
(9a4cdf5..9761882, then ..e0ed273). Each commit passed `flock /tmp/zuhause-gradle.lock ./gradlew check`.

| # | Commit | What changed |
|---|---|---|
| 1 | f4e870b Move the discovery rule into the client | `HomeAssistantClient.discoveryDue: StateFlow<Boolean>` (rule in `ConnectionLoop.kt`, `ClientState.discoveryDue()`, 10 s private as `DISCOVERY_AFTER_ROUTE`); `connect/Discovery.kt` `announcements(due, scope)` runs NSD while it is true; `App` follows the output into the flow it hands to discovery. Two protocol tests in `ConnectionTest` |
| 2 | 36157a5 Fix last known home kept after a sign-in that cannot be read | `restore(null, …)` calls `forget()`: the home, the active address and the home-only flag go with the sign-in |
| 3 | 9761882 Fix crash on an image address that is no URL | `Rest.image` parses with `toHttpUrlOrNull()` and answers null; `still()` goes through it |
| 4a | 3089b36 Add whether a lock needs a code to its capabilities | `Capabilities.needsCode` (lock only); `EntityJson.options` read from `config/entity_registry/list` |
| 4b | 09b96da Add the code a lock needs to the lock and unlock commands | `Command.Lock(controls, code = null)`, `Command.Unlock(controls, code = null)`; `service_data: {"code": …}` only when a code is given |
| 5 | e0ed273 Fix refetch of an area picture that does not decode | `BackdropImages` keeps the keys whose downloaded bytes threw `ImageDecoder.DecodeException` for the life of the process and skips them; a picture that cannot be fetched is still tried at every `prepare` |

## 1. Discovery due

The rule (sign-in S3, decisions.md 2026-12-01 "App core follow-ups"): true while started, allowed on the local
network, a local route exists and the connection is not Connected; and for 10 s after the local route's id appears
or changes, still only while started and allowed. Signed out, the connection is Reconnecting with a route, so
discovery runs at home whenever the app is on screen, as before. The "while Connect is shown" trigger is not added
(phase 3, with Connect). `App` holds no duration; the old rule in `Discovery.kt` is gone.

Before, `:app` had no 10 s trigger at all (review finding, amendment 35): a phone that came home while connected
away never looked for its server, so the client could not switch to the home address until the connection dropped.

Tests (`ha-client/src/test/.../ConnectionTest.kt`, real time, no new dependency):
- `discovery is due at home while not connected, and never without the local network permission` (13 ms);
- `discovery is due when a local route appears while connected away` (33 ms): connected over a VPN route to the
  FakeServer, due is false; a local route appears, due turns true while the connection stays Connected.
- Mutation check: with the window term disabled (`isNew && false`), the second test fails; restored.
- The falling edge after 10 s is not tested: it would cost 10 s per check run, and its silent error (discovery
  runs longer) is cheap.

## 2. restore(null) drops the last known home

Probe `follow-ups/RestoreProbe.kt` (run from `ha-client/src/test`, deleted afterwards):
```
PROBE before restore: home present true
PROBE after restore(null): home null; lastKnown() null
PROBE image while not connected: null
```
`:app` already reduced `withSignIn(null)` to `home = null`; now `client.home` agrees, so `withHome(client.home.value)`,
the home collector and `client.lastKnown()` can no longer bring it back. `restore` is called once per process with a
definitive result (a passing read failure reads again before it is called), so no stored home is dropped wrongly.

## 3. Malformed image address

Probe on OkHttp 5.5.1 (`Request.Builder().url("$origin/$path")`): no path appended to a valid origin threw
(`%zz`, `a b`, `\u0000`, `\n`, `//evil.com/x`, `http://[::1`, `a\b`, `?#`, a lone surrogate, `[`, `%` were all
encoded or kept as path). What threw was an origin OkHttp cannot parse: `http://[fe80::1%wlan0]:8123`
("Invalid URL host"). `toHttpUrlOrNull()` covers both, so `image()` and `still()` answer null for any input. The
`IllegalArgumentException` catch in `BackdropImages` stays for decoder failures; its comment no longer names a path.

## 4. Capabilities.needsCode and the code on the wire

Source read (Home Assistant 2026.11.3, inside the tidy container, `/usr/src/homeassistant/homeassistant/components/
lock/`; upstream https://github.com/home-assistant/core/blob/dev/homeassistant/components/lock/entity.py,
…/lock/const.py, …/lock/services.py):
- `entity.py`: `PROP_TO_ATTR = {"changed_by": …, "code_format": "code_format"}`; `state_attributes` sends
  `code_format` only when not None (a regex string). `add_default_code` takes `code` from the service data, falls
  back to the registry option `options.lock.default_code`, and raises `ServiceValidationError` when the result does
  not match `code_format`. `_async_read_entity_options` reads `registry_entry.options["lock"]["default_code"]`.
- `services.py`: `lock`, `unlock`, `open` share `LOCK_SERVICE_SCHEMA` with `Optional("code"): cv.string`.
- Frontend: https://github.com/home-assistant/frontend/blob/dev/src/data/lock.ts `callProtectedLockService` asks for
  a code only when `attributes.code_format && !options.lock.default_code`.

**Deviation from the decision's wording, recorded for the lead.** brightness-and-edit-mode §7.3 (l. 409) says
"true when the lock reports a `code_format`". Home Assistant fills in a default code set in the lock's options and its
own frontend then asks for none; with the bare rule the app would ask for a code the user chose never to type. So
`needsCode = code_format present && options.lock.default_code empty`, the frontend's rule. The other entities the
decision names: none (garage doors and gates are covers, which take no code). Amendment text proposed for the
decision: "`Capabilities.needsCode`, true when the lock reports a `code_format` and its registry entry has no
`options.lock.default_code` (as Home Assistant's frontend decides)".

Attributes on the live instances (fixtures `evidence/ha-lab/fixtures/{tidy,grown}/get_states.json`, and live):
neither lock reports a code format (`lock.front_door_lock`: `friendly_name`, `supported_features: 1`;
`lock.nuki_smart_lock_3_0_pro` the same). `config/entity_registry/list` on 2026.11.3 carries `options` per entry
(tidy's lock: `{"conversation": {"should_expose": false}}`).

Live probe against tidy (`follow-ups/LockCodeProbe.kt`, run from `ha-client/src/test`, deleted afterwards; it fakes
`code_format` through `POST /api/states`, since the simulated lock has none, and restores the registry):
```
needsCode, no code_format: false
needsCode, code_format "^\d{4}$": true
needsCode, code_format and options.lock.default_code "1234": false
frame: {"id":7,"domain":"lock","service":"unlock","service_data":{"code":"1234"},"target":{"entity_id":["lock.front_door_lock"]}}
frame without code: {"id":8,"domain":"lock","service":"lock","service_data":{},"target":{…}}
unlock with code: Lock(phase=Unlocked) errors {}
lock with code: Lock(phase=Locked) errors {}
```
Registry afterwards: `options` back to `{"conversation": {"should_expose": false}}` (an `options: {}` update leaves
`"lock": {}`; `options: null` removes the key, `entity_registry.py` `async_update_entity_options`). State back to
`locked` without `code_format`.

Not covered live: Home Assistant refusing a wrong code. It needs an entity whose `code_format` is real; the simulated
lock has none, and changing the instance tooling was out of scope. The refusal arrives as an error answer, which the
client already turns into `CommandError.Rejected`.

`needsCode` is mapped when the registries and states load. A lock that gains a code format later shows it after the
next registry change or reconnect, as every capability does.

## 5. Undecodable area picture

Probe `follow-ups/UndecodableProbe.kt` (Robolectric, native graphics, run from `app/src/testDebug`, deleted
afterwards): a fetcher that returns `<html>not an image</html>`, three `prepare` calls 1.5 s apart.
```
before (condition without the set): fetches after 3 prepare calls: 3; records 0; files []
after:                              fetches after 3 prepare calls: 1; records 0; files []
```
`ImageDecoder.decodeBitmap` throws `ImageDecoder.DecodeException` for such bytes. Only a decode failure of downloaded
bytes is remembered; a failed fetch (null), a full disk or a failed prepare of the stored crop are tried again.

## Verification

| What | Result |
|---|---|
| `./gradlew check` at each commit | passed |
| `:ha-client:test` | all pass; the two new discovery tests take 13 and 33 ms |
| `./gradlew :ha-client:liveCheck` (final) | tidy sign-in 895 ms, cold connect 48 ms, command median 3 ms, restart: Connected again after 9 s; grown sign-in 384 ms, cold connect 42 ms, median 2 ms; revocations left 0. Log: `follow-ups/ha-client-live-check.log` |
| `./gradlew :ha-client:liveCheck` (after commits 1 to 3) | passed; tidy restart reconnected only after 66 s, because tidy took 16 s to stop and was still starting its integrations 27 s after it started (container log: stop 17:23:07 to 17:23:23, start 17:23:29, still loading at 17:23:56; load average about 4) and the retry schedule then waited for its 30 s step. The final run, same code path, took 9 s |
| `./gradlew :app:liveCheck` (final) | 2 of 2 passed: tidy cold start to a layout 114 ms, network on to Connected 51 ms, 4 area pictures stored, sign-out revoked in 2.9 s; grown 149 ms, 64 ms. Log: `follow-ups/app-live-check.log` |
| `./gradlew assembleRelease` | built, app-release-unsigned.apk 2 249 501 bytes |

Reproduce a probe: copy it into the source set named above, run
`flock /tmp/zuhause-gradle.lock ./gradlew :ha-client:test --tests '*Probe*'` (or `:app:testDebugUnitTest`), read the
`PROBE` lines from the test result XML, delete the file.

# App shape: room in App for the phase 3 verbs

2026-12-01. Branch `local/app-shape`, integrated on `dev` by fast-forward (e0ed273..b688de9). Recorded as
amendment 36 of `decisions/architecture-and-state.md`, which also says where each phase 3 verb goes.

| # | Commit | What changed |
|---|---|---|
| 1 | dd4cd63 Move the client collectors out of App | `ClientCollectors.kt`: `CoroutineScope.collectClient(client, reduce)` launches the six collectors that reduce a client output into `AppState` (home, connection, active address, home only away, notice, unreachable) and holds `held`; `App.follow()` calls it with `::reduce`. The sign-in collector and the line feeding discovery stay in `App` |
| 2 | b688de9 Remove an opt-in App does not need | `@OptIn(ExperimentalCoroutinesApi::class)` on `App`: nothing in the class used an experimental API (`held` carried its own) |

Sizes: `App.kt` 295 → 264 lines, 10 → 10 functions (detekt 2.0.0-alpha.7 `TooManyFunctions` allows 11 per class:
`allowedFunctionsPerClass` default 11, `if_icmple` in `TooManyFunctions.class`, so 11 pass and 12 fail; the brief
for this task said 11 functions, the class has 10). `ClientCollectors.kt` 49 lines. No verb was added; the nine
edit, use and proposal verbs go to `LayoutVerbs.kt` with their callers (amendment 36).

Behaviour: the collectors are launched in the same order relative to each other and in the same scope as before; the
discovery line now launches after them instead of between home only away and the notice, which reduces nothing.

## Verification

| What | Result |
|---|---|
| `./gradlew check` at each commit | passed |
| `./gradlew :app:liveCheck` before (e0ed273) | 2 of 2 passed. Log: `follow-ups/app-shape-live-check-before.log` |
| `./gradlew :app:liveCheck` after (b688de9), twice | 2 of 2 passed both times. Logs: `follow-ups/app-shape-live-check-after-first.log`, `follow-ups/app-shape-live-check-after.log` |
| before and after compared | every reported line identical once milliseconds, microseconds and the "as of" time are masked: same layouts (rooms, groups, cards, sizes), favourites before and after the cold start's re-rank, command shown at once and reconciled with no error, uses 0 → 1, 4 and 0 area pictures stored, Offline with the notice and the layout kept, `home.json` written and deleted at sign-out, both sign-in files gone |
| timings (before / after) | tidy cold start to a layout 83 / 71 ms, network on to Connected 40 / 42 ms; grown 121 / 114 ms, 32 / 33 ms. The first after run's grown "connected with a layout" took 3256 ms (before 126 ms); the second took 187 ms with the same code, so it was the shared sandbox (a render of another worktree was running) |
| `./gradlew assembleRelease` | built, app-release-unsigned.apk 2 249 501 bytes (the same size as at e0ed273) |

Reproduce the comparison: run `:app:liveCheck` on both commits into two logs, then for each
`sed -n '/STANDARD_OUT/,/PASSED/p' <log> | sed -E 's/[0-9]+ (ms|us)/N \1/g; s/as of [0-9TZ:.-]+/as of T/'` and diff.
