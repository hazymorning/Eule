# Decision: update mechanism

Recorded 2026-12-01. Inputs: `work/update-mechanism/option-1.md` (GitHub REST release JSON, install on `onStop`), `option-2.md` (own manifest asset, streamed into a session, one tap per update), `option-3.md` (own manifest asset, file download, silent install at a "quiet exit"), `comparison.md` (favourite: option 3, trimmed), `challenge.md` (the case against it), their evidence under `evidence/update-mechanism/option-1/`, `evidence/update-mechanism/option-2/` and `evidence/update-mechanism-3/`, and the re-checks and the prototype in "Evidence" below. Binding for the `update`, `settings` and `home` packages and the root package of `:app`, for `app/build.gradle.kts`, the app manifest and network security configuration, `release.yml`, `emulator-run.yml` and `:emulator-run`.

## Decision

Every release carries, next to its one signed APK, a small **update manifest** `update.json` (`versionCode`, `versionName`, `apk`, `size`, `sha256`) that the release job writes from the signed APK itself. The app reads it from the **update address**, by default `https://github.com/hazymorning/Eule/releases/latest/download/update.json`, set at build time by the Gradle property `zuhause.updateAddress`. It checks when `MainActivity` starts and the last settled check is older than 12 h. A higher `versionCode` is downloaded on an unmetered network (on a metered one after a "Download" tap) into `update/<versionCode>.part`. It is verified (size, SHA-256, package, `versionCode`, signer) and only then renamed to `update/<versionCode>.apk`, so that directory is the update's only stored state. A `PackageInstaller` session is staged from the file. On Android 12 and later, once the user has allowed "Install unknown apps" for Zuhause, the session is committed **with no confirmation at the moment the user leaves the app of their own choice**: `onUserLeaveHint` followed by `onStop`, outside edit mode and outside Connect. Locking the screen, a call or an alarm never installs. Settings shows the state in one calm row and offers "Update now". Where Android needs the user (the one-time grant, Android 10 and 11, or a platform fallback), the app says so once per process with the update notice on Home, and the install starts from Settings.

## Why

1. **It meets §3.8 literally.** "As few confirmations as Android allows" is zero on API 31–37 after the one-time grant. The `setRequireUserAction` reference lists the conditions: `USER_ACTION_NOT_REQUIRED`, a target at or above the floor ("VANILLA_ICE_CREAM or higher on Android C"), an installer that is "Updating itself", and `UPDATE_PACKAGES_WITHOUT_USER_ACTION`. We target 37. On API 29–30 the system dialog is the floor. Option 2's tap on every update is one more than Android requires.
2. **Silent, and harmless.** The challenge was right (A1). The favourite's "quiet exit" was `onStop` minus rotation, own launches and unsaved text, so it also fired when the screen turned off, which is the most common way a home-control app stops. The user unlocked the phone and the app was gone. Android documents a signal for exactly "left by the user's choice": `onUserLeaveHint` is "called … when an activity is about to go into the background as the result of user choice … but when an incoming phone call causes the in-call Activity to be automatically brought to the foreground, onUserLeaveHint() will not be called". A package replace finishes the task (challenge A2), so it may only happen when the user really went elsewhere.
3. **A static manifest beats the REST API on the brief's own terms.** "Else a configurable address" is then any static file host. The local manifest of acceptance 10 is the same file served by `python3 -m http.server`. It also avoids `api.github.com`, its 60 requests per hour per IP, an API version header and the parsing of tag strings. `versionCode` is an integer that only grows.
4. **A file, not a stream.** A silent install at a later moment needs a verified APK that outlives the process. The platform abandons an uncommitted session after three days (`PackageInstallerService.MAX_AGE_MILLIS`), so the file is the source and the session is restaged from it.
5. **Small.** The challenge's trims hold. There is no `UpdateStore`, because the file name carries the verified version, and no Range resume, because a cut download of about 10 MB on Wi-Fi simply starts over. There is no deprecated `startActivityForResult` override and no suppression. No new dependency is added: OkHttp is already in the APK.

## What the challenge changed

| Challenge point | Verdict | Change |
|---|---|---|
| A1: the quiet exit fires on screen-off, timeout, calls and alarms | **Right.** Confirmed in the `Activity` and `Intent` references (quoted in Evidence) and in AOSP (`ActivityStarter.java` 2719, `TaskFragment.java` 1713–1714, `Transition.java` 1248–1252, read by the challenger) | The trigger is the user leave hint, then `ON_STOP` (S6). Own launches are excluded by screen and mode, plus `FLAG_ACTIVITY_NO_USER_ACTION` on every intent the app builds itself. The `startActivityForResult` override is dropped |
| A2: a swap removes the task and its saved state | **Right** (`PackageFreezer` → `forceStopPackageLocked` → `onForceStopPackage`) | Recorded as the cost (Risks R4). Edit mode and Connect are guards |
| A3: an update that needs the user waits silently in Settings | **Right.** "Says so calmly" means saying it where the household looks | The update notice: once per process on Home, while an update is `Ready` and needs the user (S8). The handover also tells the owner to open Settings once and allow |
| A4: `UpdateStore` and Range resume are hidden cost; a check only at cold start misses long-lived processes | **Right** | Both dropped. The directory is the state (S4). The check runs at every `MainActivity` start once 12 h have passed since the last settled check (S3) |
| A5: the scenario may not survive the replace | **Settled differently.** `:emulator-run` applies the baseline profile producer plugin, which "sets `android.experimental.self-instrumenting`" (`evidence/emulator-run/sources.md`), so the test process is not the app's | The update scenario runs in its own `am instrument` call after the main scenarios, against its own local manifest server (S11) |
| A6: re-score | Accepted: amended favourite 445 of 500 (460 with the notice), option 1 380, option 2 350 | – |

Also changed here, beyond the challenge:
- **No "Check" action and no re-check when Settings opens.** A failed check is retried at the next start, and the household has nothing to act on.
- **The error set is what the user can tell apart.** `Unreachable` replaces `Offline`, which is already a `Connection` value in the glossary. A manifest that lies about the archive counts as `Foreign`, like a foreign signer.
- **No `setInstallScenario(INSTALL_SCENARIO_FAST)`.** The scenario "describes the expected user journey". A fast install risks less ahead-of-time compilation, which works against the startup profile. The default is kept.
- **The PENDING_USER_ACTION intent is started only after the user's own tap and while the app is started.** Otherwise the path falls back to `SystemDialog`. The `STATUS_PENDING_USER_ACTION` reference says "You may choose to immediately launch the intent if the user is actively using your app", and starting activities from the background is restricted.
- **`Update` is built synchronously in `App.onCreate`, before `restore()`.** The status receiver can wake a fresh process, and `Update` reads none of the restored files.
- **The update's numbers live in integer resources** (S12), because the token check rejects every number other than 0 and 1 in `:app` Kotlin.

## Alternatives and why not

| Alternative | Why not |
|---|---|
| Option 1: the REST JSON of `releases/latest` as manifest, GitHub's computed `digest`, commit in `onStop` | Three hosts and a 60/h rate limit per IP. The "configurable address" and the local manifest must imitate GitHub's API, and versions come from tag strings. Its install moment has the same screen-off flaw in a worse form (no guard at all: the photo picker kills the process). GitHub's `digest` adds no trust over a hash written by the same workflow; the signing key is what protects installed copies |
| Option 2: one tap per update, streamed into the session | One confirmation more than Android requires on every update on API 31+. No archive check: a manifest claiming N+1 over an APK of N reinstalls N and offers "N+1" forever. The user must open Settings to learn that an update exists. Its real merit, never closing the app in front of the user, is kept here by the leave rule |
| Option 3 as written (quiet exit on `onStop`) | Installs behind the lock screen (A1). Carries a store, resume, a `minSdk` field the brief fixes, and a deprecated override with a suppression |
| `ACTION_INSTALL_PACKAGE` / `ACTION_VIEW` | "This constant was deprecated in API level 29. use PackageInstaller instead" (Intent reference). It always shows the installer |
| `commitSessionAfterInstallConstraintsAreMet` (API 34) | Implemented in the client process. The service refuses a caller that is not the installer of record or the update owner, and before the first self-update the installer of record is the system Package Installer (option 3 §1.4, AOSP) |
| Background check with WorkManager or a job | Nothing of Zuhause runs while it is not open. It would add a dependency, and the brief allows no notifications in the beta |
| Persisting "notice shown" per version | That needs persistence for one line. Once per process is calm enough, because a home app's process lives for days |
| A permanent notice until resolved | That is nagging, and it is wrong if the household chooses not to allow |
| Restarting the app after the swap | A background activity start is blocked, and the new process may not start an activity unasked |

## Evidence

**Official sources read for this record (2026-12-01):**
- `Activity#onUserLeaveHint()`: quoted in Why 2. It is "called right before the activity's onPause() callback", and the reference links `Intent.FLAG_ACTIVITY_NO_USER_ACTION`. https://developer.android.com/reference/android/app/Activity#onUserLeaveHint()
- `Intent#FLAG_ACTIVITY_NO_USER_ACTION`: "If set, this flag will prevent the normal Activity.onUserLeaveHint() callback from occurring on the current frontmost activity before it is paused as the newly-started activity is brought to the front." `ACTION_INSTALL_PACKAGE`: "deprecated in API level 29. use PackageInstaller instead". https://developer.android.com/reference/android/content/Intent
- `PackageInstaller.SessionParams#setRequireUserAction(int)`: the conditions quoted in Why 1, and "The target API level requirement will advance in future Android versions. Session owners should always be prepared to handle STATUS_PENDING_USER_ACTION". Also `setPackageSource` (API 33), `setInstallScenario` (API 31), `setInstallReason` (API 26), `setOriginatingUri`, `setSize` and `setAppPackageName`. https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams
- `PackageInstaller`: `STATUS_PENDING_USER_ACTION` ("You may choose to immediately launch the intent if the user is actively using your app"), `STATUS_FAILURE_BLOCKED` ("a package verifier may have blocked the operation"), `EXTRA_STATUS`, `EXTRA_DEVELOPER_VERIFICATION_FAILURE_REASON` (added in 36.1), `getMySessions`, `getSessionInfo`, `PACKAGE_SOURCE_DOWNLOADED_FILE`. https://developer.android.com/reference/android/content/pm/PackageInstaller
- `Manifest.permission`: `UPDATE_PACKAGES_WITHOUT_USER_ACTION` (API 31, protection level normal); `REQUEST_INSTALL_PACKAGES` (API 23). https://developer.android.com/reference/android/Manifest.permission
- `PackageManager`: `canRequestPackageInstalls` (26), `getPackageArchiveInfo` (int flags; `PackageInfoFlags` from 33), `hasSigningCertificate(String, byte[], int)` (28), `GET_SIGNING_CERTIFICATES` (28), `CERT_INPUT_SHA256` (28). https://developer.android.com/reference/android/content/pm/PackageManager
- `SigningInfo`: `getApkContentsSigners` "should not be used unless hasMultipleSigners() returns true … otherwise getSigningCertificateHistory() should be preferred". https://developer.android.com/reference/android/content/pm/SigningInfo
- `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` (26), with the data URI `package:<name>`. https://developer.android.com/reference/android/provider/Settings
- `ConnectivityManager#isActiveNetworkMetered` (16, needs `ACCESS_NETWORK_STATE`, already declared by the sign-in decision). https://developer.android.com/reference/android/net/ConnectivityManager
- `PendingIntent#FLAG_MUTABLE` (31): from S "it will be required to explicitly specify the mutability". https://developer.android.com/reference/android/app/PendingIntent
- Background activity starts, allowed when "The app has a visible window, such as an activity in the foreground". https://developer.android.com/guide/components/activities/background-starts
- Network security configuration: `domain-config` "with the most specific (longest) matching domain rule is used"; unset values inherit from `base-config`; `includeSubdomains`. https://developer.android.com/privacy-and-security/security-config
- `ComponentActivity.addOnUserLeaveHintListener` (activity 1.9.0; we use 1.13.0). https://developer.android.com/reference/kotlin/androidx/activity/ComponentActivity . `LocalActivity` (activity-compose 1.10.0). https://developer.android.com/reference/kotlin/androidx/activity/compose/package-summary . `LifecycleEventEffect` (lifecycle-runtime-compose). https://developer.android.com/reference/kotlin/androidx/lifecycle/compose/package-summary
- `AndroidJUnitRunner`, `-e class` and `-e notClass`. https://developer.android.com/reference/androidx/test/runner/AndroidJUnitRunner
- OkHttp 5.5.1 sources (`okhttp-jvm-5.5.1-sources.jar`, Maven Central): `followSslRedirects` "allow[s] protocol redirects from HTTPS to HTTP and from HTTP to HTTPS". `RetryAndFollowUpInterceptor` line 310: `if (!sameScheme && !chain.followSslRedirects) return null`, so the 3xx itself is returned.
- GitHub: `releases/latest` is "the most recent non-prerelease, non-draft release" (https://docs.github.com/en/rest/releases/releases#get-the-latest-release); `/releases/latest/download/<asset>` (https://docs.github.com/en/repositories/releasing-projects-on-github/linking-to-releases).
- `gh release download --help` (gh 2.89.0): "Without an explicit tag name argument, assets are downloaded from the latest release".

**AOSP (`frameworks/base`, `main`), read by the comparison and the challenge.** Copies are under `/tmp/zuhause/update-challenge/src/` and `/tmp/zuhause/update-comparison/src/` (with `SHA256SUMS`, not committed):
- `PackageInstallerSession.java` 1105, 1150, 1157–1167: the self-update branch and the unknown-sources gate.
- `SilentUpdatePolicy.java` 38: 30 s throttle.
- `PackageInstallerService.java` 171: `MAX_AGE_MILLIS = 3 days`.
- `ActivityStarter.java` 2719: user leaving unless `FLAG_ACTIVITY_NO_USER_ACTION`.
- `TaskFragment.java` 1022–1055 and 1713–1714: sleep pauses and stops without user leaving.
- `Transition.java` 1248–1252: Home and Recents pause with user leaving.
- `ActivityRecord.java` 3748–3751: `finish()` pauses without it.
- `PackageFreezer.java` 85–91, `ActivityManagerService.java` 1823–1834 and 4337–4348, `ActivityTaskManagerService.java` 6776–6787: a replace finishes the package's activities.

**Live probes (sandbox, 2026-12-01):**
- `https://github.com/hazymorning/Eule/releases/latest/download/update.json` answers `404`: no release yet, read as up to date.
- A public repository's `releases/latest/download/<asset>` answers `302` to `github.com/…/releases/download/<tag>/<asset>`, then `302` to `release-assets.githubusercontent.com`, and `206` to a Range request.
- `gh api repos/hazymorning/Eule/releases` lists only the draft `release-keystore`.

**Prototype (Python, this record).** `/tmp/zuhause/update-decision/proto/`:
- `release_step.sh` is the release step of S10 verbatim, run with `aapt2` 37.0.0 against a real Zuhause release APK re-signed with a throwaway key.
- `client.py` models S3–S5 (no `minSdk`, no resume, `.part` → `<versionCode>.apk`, the directory as state, scheme-preserving redirects).
- `run.py` serves a local manifest.

`scenarios.log`:
```
release step wrote: {"versionCode": 1, "versionName": "0.0.1", "apk": "https://github.com/hazymorning/Eule/releases/download/v0.0.1/Zuhause-0.0.1.apk", "size": 1851337, "sha256": "8b10c8a7…7694"}
higher version in a local manifest (unmetered)       -> ('Ready', '0.0.1')  dir=['1.apk'] apk_requests=1
same manifest again: verified file reused, no download -> ('Ready', '0.0.1')  dir=['1.apk'] apk_requests=0
process start, own versionCode 0                     -> ('Ready', 1)  dir=['1.apk']
process start after the swap, own versionCode 1      -> ('Installed', 1)  dir=[]
same version installed                               -> ('UpToDate',)  dir=[] apk_requests=0
metered network                                      -> ('Available', '0.0.1', 1851337)  dir=[] apk_requests=0
newer manifest replaces an older candidate (archive says 1) -> ('Failed', 'Foreign')  dir=[] apk_requests=1
connection cut mid-download                          -> ('Failed', 'Damaged')  dir=[] apk_requests=1
next check after the cut: starts over                -> ('Ready', '0.0.1')  dir=['1.apk'] apk_requests=1
wrong sha256                                         -> ('Failed', 'Damaged')  dir=[] apk_requests=1
more bytes than the manifest's size                  -> ('Failed', 'Damaged')  dir=[] apk_requests=1
APK signed with another key                          -> ('Failed', 'Foreign')  dir=[] apk_requests=1
cross-host redirect (github.com -> asset host)       -> ('Ready', '0.0.1')  dir=['1.apk'] apk_requests=1
no release yet (404)                                 -> ('UpToDate',)  dir=[] apk_requests=0
malformed manifest                                   -> ('Failed', 'Unreachable')  dir=[] apk_requests=0
manifest over 16 KiB                                 -> ('Failed', 'Unreachable')  dir=[] apk_requests=0
update address unreachable                           -> ('Failed', 'Unreachable')  dir=[] apk_requests=0
https address redirected to http                     -> ('Failed', 'Unreachable')
```
Also, the release step refuses an APK whose `versionName` differs from the release name (`exit=1`).

In the model, the cut connection ends as `Damaged`, because Python returns a short body. OkHttp throws on an early end of stream, which S5 maps to `Unreachable`. Both delete the `.part`, and the next check starts over. `PackageInstaller` itself was not run, because there is no emulator in the sandbox. S11 proves it on the emulator run.

## Risks and mitigations

| # | Risk | Mitigation |
|---|---|---|
| R1 | **Developer verification** (certified devices, global in 2027): updates of an unregistered package fail or need a confirmation | Out of the app's control. Handover: register `io.github.hazymorning.zuhause` with the release key (free limited-distribution account, up to 50 devices). `STATUS_FAILURE_BLOCKED` or the verification extra shows `Blocked` |
| R2 | The household never allows "Install unknown apps" | The update notice once per process, the Settings row with "Allow", and a handover line. Nothing more insistent |
| R3 | The user never leaves the app of their own choice (a phone kept on Zuhause, or locked and unlocked only) | "Update now" in Settings. It also covers a launcher that gives no user leave hint (R9) |
| R4 | A swap finishes the task: the open room, an open sheet and scroll positions are gone, and the next start is a cold start | It happens only after the user went elsewhere on purpose, never in edit mode or Connect. A cold start shows the last known state at once (§3.7). Real-phone check |
| R5 | Android raises the silent-install target floor, or another installer owns updates | `STATUS_PENDING_USER_ACTION` arrives on a leave. The path falls back to `SystemDialog`, the update notice is due again, and "Install" starts the system dialog. Keep `targetSdk` current (the brief demands it) |
| R6 | 30 s silent-update throttle | Same fallback as R5. It matters only for the scenario order: one silent update per run |
| R7 | `latest` points at a release without `update.json`, or GitHub moves its asset host | A 404 reads as up to date (silent), so the release step always uploads the manifest in the same `gh release create` call. Acceptance checks the real address once (S11.4). A new asset host is still https-only: redirects keep their scheme, and that host simply falls back to `base-config`'s anchors |
| R8 | Backing out of the root activity gives no user leave hint | No install then. The next Home press installs. This is the right way to fail |
| R9 | An OEM launcher or gesture setup that does not deliver the user leave hint | No silent install; "Update now" remains. Real-phone check |
| R10 | An uncommitted session expires after 3 days in a long-lived process | `leave()` and `install()` check `getSessionInfo(id)`. A missing session is restaged and the commit waits for the next leave or tap |
| R11 | A plain-http configured address lets an on-path attacker swap the manifest and APK | The signer pre-check and the platform's certificate match refuse any APK not signed with the release key. The worst case is a refused update |
| R12 | Whoever controls the GitHub account controls the manifest **and** the draft that holds the release keystore | Not solvable here: the delivery decision keeps the key there. Handover: keep the private copy of the keystore, use two-factor sign-in on the account |
| R13 | A cached process is frozen mid-download (the cached-apps freezer, 10 s, as the architecture decision cites) | The transfer fails as `Unreachable`, the `.part` is deleted, and the next start checks and downloads again (an `Unreachable` check is never settled) |
| R14 | Granting "Install unknown apps" may restart the process (undocumented) | All state comes back from `update/`. Real-phone check |
| R15 | The token check rejects numbers in `:app` Kotlin, and the update needs five | Integer resources in `res/values/update.xml` (S12). The check's comment calls every `:app` number a design value; these are not, so they are kept out of `:design`. If the lead prefers an exemption in the check, only S12's storage changes |
| R16 | The emulator APK differs from the published one by its update address | The default address is checked once against the first real release (S11.4) |
| R17 | `getPackageArchiveInfo` returns no `signingInfo` on some build | The signer pre-check is skipped then, and the platform's certificate match still refuses a foreign APK (`STATUS_FAILURE_CONFLICT` or `_INCOMPATIBLE` → `InstallFailed`) |

## Specification

Names follow `glossary.md`. New names are listed at the end under "Glossary additions proposed". Package `io.github.hazymorning.zuhause.update`, unless stated otherwise.

### S1 Types and responsibilities

```kotlin
@Serializable
internal data class UpdateManifest(
    val versionCode: Long,
    val versionName: String,
    val apk: String,        // absolute, or relative to the manifest's final URL
    val size: Long,         // bytes, 1..update_apk_max_bytes
    val sha256: String,     // 64 lowercase hex digits
)

data class UpdateState(
    val version: String,    // own versionName, shown in Settings
    val phase: UpdatePhase,
)

sealed interface UpdatePhase {
    data object UpToDate : UpdatePhase                                            // also before the first check
    data class Available(val versionName: String, val size: Long) : UpdatePhase   // metered: waits for "Download"
    data class Downloading(val versionName: String, val fraction: Float) : UpdatePhase
    data class Ready(val versionName: String, val path: InstallPath, val isNoticeDue: Boolean) : UpdatePhase
    data class Installed(val versionName: String) : UpdatePhase                   // this process is the new version
    data class Failed(val error: UpdateError) : UpdatePhase
}

enum class InstallPath { Silent, NeedsAllow, SystemDialog }
enum class UpdateError { Unreachable, Damaged, Foreign, InstallFailed, Blocked }

class Update(
    context: Context,                 // the application context
    scope: CoroutineScope,            // App's scope (main thread); I/O runs on Dispatchers.IO inside it
    isStarted: StateFlow<Boolean>,    // App's flow, true while MainActivity is started
) {
    val state: StateFlow<UpdateState>
    fun download()                    // the "Download" tap: Available → Downloading
    fun install()                     // "Update now" (Silent) or "Install" (SystemDialog): commit the staged session
    fun leave()                       // the user left the app of their own choice (S6)
    fun acknowledge()                 // Settings has shown the update row: isNoticeDue = false
    fun receive(status: Intent)       // a session status from UpdateReceiver
}

internal class UpdateReceiver : BroadcastReceiver()   // forwards to (context.applicationContext as App).update.receive(intent)
```

- `Update` follows the concern-class shape of the architecture decision §5.3.6. It has one `MutableStateFlow`, changed only through pure reducers under `update {}`. Its verbs never suspend and launch in `scope`. `check()` is not a verb, because `Update` drives it from `isStarted` (S3).
- `UpdateState.phase` holds the error, as the architecture decision's `UpdateState.error` row asks. Settings shows it.
- Private, in memory only:
  - `stagedSession: Int?`;
  - `isTapped` (the last commit came from `install()`);
  - `lastSettled: TimeMark?` (from `TimeSource.Monotonic`);
  - `forcedDialog: Long?` (the `versionCode` that fell back to `SystemDialog`);
  - the running check or download `Job`.
- `App.onCreate` builds `update = Update(this, scope, isStarted)` **synchronously, before** launching `restore()`. `update` is a `val`. This deviates from the architecture sketch, which builds it inside `restore()`. The reason: `UpdateReceiver` can wake a fresh process before `restore()` finishes, and `Update` reads no restored file.
- `settingsUiState(state, update)` and `homeUiState(state, update)` take `UpdateState` through the two-flow `collectUiState`. Home gains the update input for the notice only.

### S2 Update address

- `app/build.gradle.kts`:
  ```kotlin
  val updateAddress = providers.gradleProperty("zuhause.updateAddress")
      .orElse("https://github.com/hazymorning/Eule/releases/latest/download/update.json")
  android { defaultConfig { manifestPlaceholders["updateAddress"] = updateAddress.get() } }
  ```
- Manifest, inside `<application>`: `<meta-data android:name="io.github.hazymorning.zuhause.update.ADDRESS" android:value="${updateAddress}" />`.
- Read once, on `Dispatchers.IO`, with `getApplicationInfo(packageName, ApplicationInfoFlags.of(GET_META_DATA.toLong()))` from API 33 and the `int` overload below. It is a manifest value and not a `BuildConfig` field, so the dex is unchanged when only the address differs (the emulator run builds such an APK).
- It is not a setting. The brief allows only connection, sign out, version and update in Settings.
- **Scheme rule.** Every request of the update keeps the scheme of the update address: https stays https, and a local http address stays http.

### S3 Check

**When.** Each time `isStarted` turns `true`, `Update` re-reads the install path (S6) of a `Ready` phase. It then starts a check when no check or download job runs, the phase is not `Downloading`, and `lastSettled` is null or older than `update_check_interval_hours` (12 h). A check settles (sets `lastSettled`) when it ends in `UpToDate`, `Available`, `Ready`, `Damaged` or `Foreign`. It does not settle on `Unreachable`, so the next start tries again. The first check of a process runs after the first frame: `isStarted` turns true in `MainActivity.onStart`, and the work is on IO. Nothing runs while the app is not started, apart from a download already under way.

**Request.** `OkHttpClient` built once by `Update`:
- `followRedirects(true)`, `followSslRedirects(false)`;
- `connectTimeout`, `readTimeout` and `callTimeout` = `update_timeout_seconds` (30 s) for the manifest;
- for the APK, the same client with `callTimeout(Duration.ZERO)`;
- no interceptors, no cache, no cookies, OkHttp's default User-Agent.

GET the update address.

**Response.**
| Response | Result |
|---|---|
| `404` | `UpToDate`. There is no release yet, so nothing is shown |
| any other non-2xx, including a 3xx that changes the scheme | `Failed(Unreachable)` |
| I/O error or timeout | `Failed(Unreachable)` |
| body longer than `update_manifest_max_bytes` (16 384), counted while reading, not from `Content-Length` | `Failed(Unreachable)` |
| JSON that is not an `UpdateManifest` (`Json { ignoreUnknownKeys = true }`), `size` outside 1..`update_apk_max_bytes`, `sha256` not `[0-9a-f]{64}`, or an `apk` that resolves (`response.request.url.resolve(apk)`) to another scheme than the address | `Failed(Unreachable)` |

**Decision** (own `longVersionCode` = `own`):
1. `versionCode <= own`: delete everything in `update/`, abandon `stagedSession`. The phase becomes `UpToDate`, except that an `Installed` phase stays `Installed` for the life of the process.
2. `update/<versionCode>.apk` exists: keep or enter `Ready`. No download.
3. Otherwise: delete every other file in `update/` and abandon `stagedSession`.
   - `isActiveNetworkMetered()` is true: `Available(versionName, size)`.
   - Otherwise: download (S4).

### S4 Download and the update directory

- Directory: `File(noBackupFilesDir, "update")`. It is created on first use, is private to the app, and is never backed up.
- `download()` (the tap) and the unmetered path both start the same job: `Downloading(versionName, 0f)`. Then GET `apk` and stream into `update/<versionCode>.part` with a `ByteArray(DEFAULT_BUFFER_SIZE)`, feeding a `MessageDigest.getInstance("SHA-256")` and counting bytes. `fraction = bytes.toFloat() / size` is set after each read; `StateFlow` conflates. More bytes than `size`: stop, `Failed(Damaged)`.
- At the end: count `!= size` or hash `!= sha256` gives `Failed(Damaged)`. An I/O error or non-2xx gives `Failed(Unreachable)`. Either way the `.part` is deleted.
- Then the archive checks (S5). Pass: `File.renameTo` `update/<versionCode>.apk`, `Ready`, stage (S6). Fail: delete the `.part`, `Failed(Foreign)` or `Failed(Damaged)`.
- **Process start** (`Update` init, on IO, before the first check can run):
  1. Abandon every session in `packageInstaller.mySessions`.
  2. Delete every `*.part` and every file whose name is not `<digits>.apk`.
  3. For `<code>.apk`: if `code == own`, delete it and set `Installed(own versionName)`. If `code < own`, delete it. If `code > own`, set `Ready(versionName from getPackageArchiveInfo(path, 0), path, isNoticeDue = path != Silent)` and stage. If parsing fails, delete it.
- Cap: `size <= update_apk_max_bytes` (67 108 864) is enforced at the manifest.

### S5 Verification (all before any session exists)

1. `size` and SHA-256 (S4).
2. `info = getPackageArchiveInfo(file.path, PackageInfoFlags.of(GET_SIGNING_CERTIFICATES.toLong()))` from API 33, else the `int` overload. `null` gives `Damaged`.
3. `info.packageName == context.packageName` and `info.longVersionCode == manifest.versionCode`, else `Foreign`.
4. If `info.signingInfo` is not null:
   - `hasMultipleSigners()` gives `Foreign`;
   - otherwise at least one certificate in `signingCertificateHistory` must pass `packageManager.hasSigningCertificate(context.packageName, sha256(cert.toByteArray()), CERT_INPUT_SHA256)`, else `Foreign`.

   A null `signingInfo` skips this step (R17).
5. The platform then verifies the APK signature and that the certificates match the installed app (app-signing documentation, quoted in option 3 §1.6).

No signer is written into the manifest, because a manifest that can be replaced cannot vouch for a key.

### S6 Install

**Install path** (re-read when `isStarted` turns true, and at every `leave()` and `install()`):
```
!packageManager.canRequestPackageInstalls()          -> NeedsAllow
SDK_INT < S || forcedDialog == versionCode           -> SystemDialog
else                                                 -> Silent
```
Entering `Ready` sets `isNoticeDue = path != Silent`. A change from `Silent` to `SystemDialog` (S6 status) sets it again. `acknowledge()` clears it.

**Staging** (on IO, whenever `Ready` is entered and `stagedSession` is null):
```kotlin
val params = SessionParams(SessionParams.MODE_FULL_INSTALL).apply {
    setAppPackageName(context.packageName)
    setSize(file.length())
    setInstallReason(PackageManager.INSTALL_REASON_USER)
    setOriginatingUri(Uri.parse(apkUrl))          // the manifest's resolved apk; null after a process start
    if (SDK_INT >= S) setRequireUserAction(SessionParams.USER_ACTION_NOT_REQUIRED)
    if (SDK_INT >= TIRAMISU) setPackageSource(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
}
val id = installer.createSession(params)
installer.openSession(id).use { session ->
    session.openWrite("base.apk", 0, file.length()).use { out -> file.inputStream().use { it.copyTo(out) }; session.fsync(out) }
}
stagedSession = id
```
`setInstallScenario` is not called. `setRequestUpdateOwnership` is not called.

**Commit** (main thread, one binder call):
```kotlin
val id = stagedSession?.takeIf { installer.getSessionInfo(it) != null }
    ?: return restage()                                   // expired (R10): stage again, commit at the next chance
val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (SDK_INT >= S) PendingIntent.FLAG_MUTABLE else 0)
val status = PendingIntent.getBroadcast(context, id, Intent(context, UpdateReceiver::class.java), flags)
installer.openSession(id).use { it.commit(status.intentSender) }
stagedSession = null
```
The request code is the session id. The intent is explicit, and the receiver is not exported, so no other app can deliver a status or an `EXTRA_INTENT`.

**`leave()`:** commits only when the phase is `Ready` and the path is `Silent`, with `isTapped = false`. Otherwise it does nothing.

**`install()`:** in phase `Ready` with path `Silent` or `SystemDialog`, it sets `isTapped = true`, awaits a running staging job, then commits. With `Silent` the process is replaced at once and the app closes. Settings says so before the tap (S7).

**The leave rule**, in `AppNavigation.kt`, private:
```kotlin
@Composable
private fun LeaveEffect(isSafe: Boolean, onLeave: () -> Unit) {
    val activity = LocalActivity.current as ComponentActivity
    val currentIsSafe by rememberUpdatedState(isSafe)
    val currentOnLeave by rememberUpdatedState(onLeave)
    val hasLeft = remember { BooleanArray(1) }  // not state: nothing recomposes on it
    DisposableEffect(activity) {
        val hint = Runnable { hasLeft[0] = true }
        activity.addOnUserLeaveHintListener(hint)
        onDispose { activity.removeOnUserLeaveHintListener(hint) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { hasLeft[0] = false }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (hasLeft[0] && currentIsSafe) currentOnLeave() }
}
```
- It is called once in `AppNavigation` with `isSafe = !isEditing && backStack.lastOrNull().let { it is HomeKey || it is RoomKey || it is AllRoomsKey || it is SettingsKey }` and `onLeave = app.update::leave`. `hasLeft` must not be snapshot state: nothing draws from it.
- The leave hint comes before `onPause`. The commit happens only at `ON_STOP`, so opening Recents and coming back (`ON_RESUME` clears the hint) never installs. Rotation gives no hint. Screen-off, a call and an alarm give no hint (Evidence).
- **Own launches.** Every intent the app builds itself to start an activity carries `Intent.FLAG_ACTIVITY_NO_USER_ACTION`: the "Install unknown apps" page, and the installer's `EXTRA_INTENT`. The photo picker is built by its contract and is only reachable in edit mode, which `isSafe` excludes. Sign-in and the local-network permission live in Connect, which `isSafe` excludes. A code reviewer checks every `startActivity` and launcher call site against this rule.

**Status (`receive`)**, by `EXTRA_STATUS`:
| Status | Action |
|---|---|
| `STATUS_PENDING_USER_ACTION` | If `isTapped && isStarted.value`: start `IntentCompat.getParcelableExtra(status, Intent.EXTRA_INTENT, Intent::class.java)` with `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_NO_USER_ACTION`. Otherwise set `forcedDialog = versionCode`, so the path becomes `SystemDialog`, set `isNoticeDue = true` and stage again |
| `STATUS_SUCCESS` | Nothing. The new process reports `Installed` from the directory |
| `STATUS_FAILURE_ABORTED` (the user declined the dialog) | Stay `Ready`, stage again. Not an error |
| `STATUS_FAILURE_BLOCKED`, or `EXTRA_DEVELOPER_VERIFICATION_FAILURE_REASON` present with any failure | Delete the file, `Failed(Blocked)` |
| any other `STATUS_FAILURE*` | Delete the file, `Failed(InstallFailed)` |

`isTapped` is reset after each status. A failed install is retried only by the next settled check, so at most once per 12 h on Wi-Fi.

**Allow.** The Settings row's "Allow" starts `Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + packageName)).addFlags(FLAG_ACTIVITY_NO_USER_ACTION)` from the Settings entry. No verb is needed: returning to the app turns `isStarted` true, and the path is re-read.

### S7 Settings rows (`settings` package)

Two rows, built only from `:design` components and tokens. There is no spinner: the row shows the current phase while a check runs.

| Phase | Version row | Update row text (English draft, key) | Action (key) |
|---|---|---|---|
| any | "Version 0.3.0" (`settings_version`, `%1$s`) | – | – |
| `UpToDate` | | "Up to date" (`update_status_up_to_date`) | – |
| `Available` | | "0.3.0 is available · 9 MB" (`update_status_available`, `%1$s`, `%2$s` from `Formatter.formatShortFileSize`) | "Download" (`update_action_download`) |
| `Downloading` | | "Downloading 0.3.0" (`update_status_downloading`) with the specification's progress component showing `fraction` | – |
| `Ready`, `Silent` | | "0.3.0 installs when you leave the app" (`update_status_ready_on_leave`) | "Update now" (`update_action_now`), with the supporting line "Zuhause closes to install it" (`update_action_now_closes`) |
| `Ready`, `NeedsAllow` | | "0.3.0 is ready. Zuhause needs your permission to install updates" (`update_status_ready_allow`) | "Allow" (`update_action_allow`) |
| `Ready`, `SystemDialog` | | "0.3.0 is ready" (`update_status_ready`) | "Install" (`update_action_install`) |
| `Installed` | | "Updated to 0.3.0" (`update_status_installed`) | – |
| `Failed(Unreachable)` | | "Could not check for updates" (`update_error_unreachable`) | – |
| `Failed(Damaged)` | | "The download was damaged and was removed" (`update_error_damaged`) | – |
| `Failed(Foreign)` | | "This update is not from the usual source and was not installed" (`update_error_foreign`) | – |
| `Failed(InstallFailed)` | | "The update could not be installed" (`update_error_install_failed`) | – |
| `Failed(Blocked)` | | "Android blocked this update" (`update_error_blocked`) | – |

- The copy pass writes the final English and the German. Keys name slots, not words.
- The Settings entry calls `app.update.acknowledge()` once per composition of the entry (`LaunchedEffect(Unit)`).

### S8 Update notice (`home` package)

- **When.** `homeUiState(state, update)` sets `updateNotice: String?` (the `versionName`) when the phase is `Ready` with `isNoticeDue` and the path is `NeedsAllow` or `SystemDialog`.
- **Where.** Home shows it with the specification's notice component, in the notice's place, only while the connection notice is not shown. The connection notice wins.
- **Copy.** "Update 0.3.0 is ready" (`update_notice`, `%1$s`).
- **Tap.** Opens Settings (`onOpenSettings`), which acknowledges it. It is not shown on Room, All rooms or Settings. Once per process: a new process shows it again while it is still due.

### S9 Manifest and network security configuration

```xml
<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
<uses-permission android:name="android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION" />
<application …>
    <receiver android:name=".update.UpdateReceiver" android:exported="false" />
    <meta-data android:name="io.github.hazymorning.zuhause.update.ADDRESS" android:value="${updateAddress}" />
</application>
```
The update decision fills the `domain-config` slot that `decisions/sign-in-and-connection.md` S11 left open:
```xml
<domain-config cleartextTrafficPermitted="false">
    <domain includeSubdomains="false">github.com</domain>
    <domain includeSubdomains="false">release-assets.githubusercontent.com</domain>
    <trust-anchors>
        <certificates src="system" />
    </trust-anchors>
</domain-config>
```
This drops the user CAs that `base-config` trusts for Home Assistant, and keeps certificate transparency on API 37. `ACCESS_NETWORK_STATE` and `INTERNET` are already declared. `:app` adds `implementation(libs.okhttp)`, the same OkHttp 5.5.1 that `:ha-client` ships. The APK does not grow.

**Hosts contacted:** the update address and the hosts it redirects to (`github.com`, `release-assets.githubusercontent.com`). Nothing else.

### S10 Release workflow (`release.yml`, job `sign-and-publish`, step "Publish the release")

In the branch that creates the release, before `gh release create`, and with `ANDROID_HOME` from the runner image:
```bash
aapt2="$ANDROID_HOME/build-tools/37.0.0/aapt2"
badging="$("$aapt2" dump badging "$APK")"
code="$(sed -n "s/^package: .* versionCode='\([0-9]*\)'.*/\1/p" <<<"$badging")"
name="$(sed -n "s/^package: .* versionName='\([^']*\)'.*/\1/p" <<<"$badging")"
if [[ -z "$code" || "$name" != "$NAME" ]]; then
  echo "::error::The signed APK says versionCode '$code', versionName '$name', not $NAME."
  exit 1
fi
latest="$RUNNER_TEMP/latest-update.json"
status="$(curl -sSL -o "$latest" -w '%{http_code}' "https://github.com/$GITHUB_REPOSITORY/releases/latest/download/update.json")"
if [[ "$status" == 200 ]]; then
  if (( code <= $(jq -r .versionCode "$latest") )); then
    echo "::error::versionCode $code is not above the latest release's."
    exit 1
  fi
elif [[ "$status" != 404 ]]; then
  echo "::error::Could not read the latest update manifest (HTTP $status)."
  exit 1
fi
jq -n \
  --argjson versionCode "$code" \
  --arg versionName "$name" \
  --arg apk "https://github.com/$GITHUB_REPOSITORY/releases/download/v$NAME/$(basename "$APK")" \
  --argjson size "$(stat -c %s "$APK")" \
  --arg sha256 "$(sha256sum "$APK" | cut -d ' ' -f 1)" \
  '{versionCode: $versionCode, versionName: $versionName, apk: $apk, size: $size, sha256: $sha256}' \
  > "$RUNNER_TEMP/update.json"
```
- `gh release create` then takes both files in one call: `"$APK" "$RUNNER_TEMP/update.json"`. So `latest` never points at a release without a manifest.
- The job still runs no repository code: no checkout and no Gradle.
- The `apk` URL is pinned to the tag. A release made between reading the manifest and the download cannot swap the APK that the hash belongs to.
- The first ten lines are prototyped (Evidence). The `latest` guard is new and is checked on the first real release (S11.4).

### S11 End-to-end verification (acceptance 10)

1. **Build** (`emulator-run.yml`):
   - The run's release APK is built with `-Pzuhause.updateAddress=http://10.0.2.2:8765/update.json`. `10.0.2.2` is the emulator's alias for the host loopback, and the base config allows cleartext.
   - Then, in the CI checkout only, `versionCode` is raised by 1 and `-next` is appended to `versionName` in `app/version.properties`. The same command builds the newer APK.
   - Both are signed with the run's key. The newer one is `$RUNNER_TEMP/update/Zuhause-next.apk`.
   - `update.json` is written next to it with the jq expression of S10, with `apk` set to `Zuhause-next.apk` (relative).
   - `app/version.properties` is restored with `git checkout`.
   - The two workflows share those few jq lines by copy: the signing job may not check out repository code.
2. **Main scenarios.** The `am instrument` call over the test APK gains `-e notClass io.github.hazymorning.zuhause.emulatorrun.UpdateScenario`. No manifest is served then, so the app's checks end `Unreachable` and change nothing.
3. **`UpdateScenario`** (`:emulator-run`) runs in its own `am instrument -e class io.github.hazymorning.zuhause.emulatorrun.UpdateScenario`, after `python3 -m http.server 8765 --directory "$RUNNER_TEMP/update" &` and before the startup profile step. It runs once and is not measured. Each step ends with a screenshot:
   1. Read `own` from `dumpsys package io.github.hazymorning.zuhause` (`versionCode=`).
   2. Start the app and sign in with the scenario sign-in step. Open Settings.
   3. Wait up to 60 s for the Allow row (`update_status_ready_allow`). There is no grant yet, which is the state after a browser install.
   4. Tap "Allow". Assert that the foreground package is `com.android.settings` (the "Install unknown apps" page). Press back. This is "installation begins" for a phone without the grant.
   5. `appops set io.github.hazymorning.zuhause REQUEST_INSTALL_PACKAGES allow` through `UiDevice.executeShellCommand`. Bring the app to the front; it may have restarted (R14).
   6. Wait up to 30 s for `update_status_ready_on_leave`.
   7. `pressHome()`.
   8. Poll `dumpsys package` up to 60 s until `versionCode=own+1`, and assert `installerPackageName=io.github.hazymorning.zuhause` (a self-update).
   9. Start the app, open Settings, and assert `update_status_installed` with the `-next` name. This proves that a higher version in a local manifest is noticed, downloaded, verified and installed with zero taps.

   One silent update per run respects the 30 s throttle (R6).
4. **Acceptance, once, against the real address** after the first published release:
   - `curl -sSL https://github.com/hazymorning/Eule/releases/latest/download/update.json` gives the release's `versionCode`.
   - Its `sha256` equals `sha256sum` of the downloaded `Zuhause-<versionName>.apk`.
5. **Not covered by the emulator** (handover, "check on a real phone"):
   - Lock the phone with an update `Ready`, then unlock: Zuhause is still in front and still the old version.
   - Press Home with an update `Ready`, then reopen from the icon and from Recents: the new version starts, and Settings says "Updated to …".
   - Back out of the app with an update `Ready`, and note whether it installs (R8).
   - The first update on a phone without the grant: the update notice, then Settings, "Allow", the toggle, back. Note whether the app restarted (R14).
   - Android 10 or 11 if at hand: "Install" and the system dialog.

### S12 Parameters

In `app/src/main/res/values/update.xml`, read with `resources.getInteger` (R15):

| Resource | Value | Use |
|---|---|---|
| `update_check_interval_hours` | 12 | `.hours`: minimum time between settled checks |
| `update_timeout_seconds` | 30 | `.seconds`: connect, read and (manifest) call timeout |
| `update_manifest_max_bytes` | 16384 | manifest body cap |
| `update_apk_max_bytes` | 67108864 | `size` cap (64 MiB) |

Fixed by the platform, not configurable: the 30 s silent-update throttle and the 3-day session expiry. The read buffer is `DEFAULT_BUFFER_SIZE`.

### S13 Edge cases

| Case | Behaviour |
|---|---|
| No release yet (404) | `UpToDate`, nothing shown |
| A newer manifest appears while an older candidate is `Ready` | The old file is deleted and its session abandoned. The newer one is downloaded (S3.3) |
| The same version is published again under a new hash | Not possible: S10 refuses a `versionCode` that is not above the latest |
| Process dies mid-download | The `.part` is deleted at start, and the next check downloads again |
| Process dies with a `Ready` file | `Ready` again at start, staged again, notice due again if the path needs the user |
| The new version starts | `<own>.apk` is deleted, `Installed`, shown once in Settings for the life of the process |
| A downgrade in the manifest | `versionCode <= own`: `UpToDate`, files deleted |
| Edit mode, Connect or the room proposal at the moment of leaving | No commit. The next leave from a safe screen commits |
| The user is in Settings, `Ready`/`Silent`, and presses Home | Commits: Settings is a safe screen |
| `STATUS_PENDING_USER_ACTION` after a leave (throttle, target floor, update owner, verification) | `SystemDialog` for that version, notice due, "Install" in Settings |
| The user declines the system dialog | `STATUS_FAILURE_ABORTED`: stays `Ready`/`SystemDialog`, staged again |
| The grant is withdrawn later | The path is re-read at the next start: `NeedsAllow`, notice due |
| A metered network | `Available` and "Download". The tap downloads on that network |
| Signed out | The update works independently of the connection and sign-in |
| Release build logging | None: the update logs nothing |

### S14 Tests (brief section 8)

No unit tests: this is not `:ha-client`, `:layout` or the contrast guarantee, and S11 is the proof. The pure parts (S3 decision, S5) stay small and are checked by the code reviewer against this specification and the prototype log.

### S15 Cost

- About 320 lines in `update/` (`Update.kt`, `UpdateManifest.kt`, `UpdateState.kt`, `UpdateReceiver.kt`).
- About 60 lines of Settings rows and about 15 for the Home notice and `LeaveEffect`.
- 2 permissions, 1 receiver, 1 meta-data, 1 `domain-config`, 4 integer resources, about 18 string keys in two languages.
- About 25 lines in `release.yml`, and about 40 in `emulator-run.yml` plus about 80 in `UpdateScenario.kt`.
- No new library.

## Glossary additions proposed

| Term (code) | Meaning | German UI | Not |
|---|---|---|---|
| **Leave** (`Update.leave()`, `LeaveEffect`) | The user leaving the app by their own choice (Home, switching apps), signalled by the user leave hint followed by stop. Not screen-off, a call or an alarm | – | exit, quit, background (for this) |
| **Install path** (`InstallPath`: `Silent`, `NeedsAllow`, `SystemDialog`) | How a ready update gets installed on this phone: silently on leave, after the one-time allow, or through Android's own install dialog | – | install mode, flow |
| **Allow** (`update_action_allow`) | The one-time "Install unknown apps" grant for Zuhause | Erlauben | permit, authorise, enable |
| **Update phase** (`UpdatePhase`: `UpToDate`, `Available`, `Downloading`, `Ready`, `Installed`, `Failed`) | Where the update stands. `UpdateState` holds the own version and the phase | – | step, status |
| **Update error** (`UpdateError`: `Unreachable`, `Damaged`, `Foreign`, `InstallFailed`, `Blocked`) | Why an update did not go through, one value per thing the user can tell apart. `Unreachable`, not `Offline`, which is a `Connection` value | – | failure code |
| **Update file** (`update/<versionCode>.apk`, `.part` while downloading) | The verified APK of a newer version, kept until it is installed or replaced. Its name is the update's only stored state | – | cache, candidate, download (as a noun for the file) |
| **Update notice** (`update_notice`, `HomeUiState.updateNotice`, `Update.acknowledge()`) | The notice on Home, once per process, while a ready update needs the user. The **Notice** row widens to "the discreet line shown while the connection is not Connected (connection notice), or while a ready update needs the user (update notice)". The connection notice wins | – | banner, prompt, reminder |
| **Update receiver** (`UpdateReceiver`) | The not-exported receiver that hands an install session's status to `Update` | – | listener, callback |
| `update.json` | The file name of the update manifest on every release | – | – |
| `zuhause.updateAddress` | The Gradle property that sets the update address at build time | – | – |

## Amendments

### 2026-12-01: the build without screens (S1–S6, S9, S10, S12–S14)

Recorded with dev 13fff5b, faac1df, b8903f7 (`evidence/update/update.md`). Where this list differs from the Specification, this list holds.

1. **Files (S1, S15).** The types are split one per file (`UpdatePhase.kt`, `InstallPath.kt`, `UpdateError.kt`; `UpdateState.kt` keeps the state and its pure reducers), and the I/O that needs no private field of `Update` lives as top-level functions in `UpdateManifest.kt` (`fetchManifest`) and `UpdateFiles.kt` (the update directory, `fetchApk`, `verify`, `stage`). Reason: detekt's `OneTopLevelClassOrObjectPerFile` and `TooManyFunctions` (11 per class); `Update` has 11.
2. **Own version and address (S2).** `Update` reads its own `PackageInfo` once, synchronously in its constructor, with `GET_META_DATA`; the address comes from that call's `applicationInfo.metaData`. Was: the address read on IO. Reason: the own `versionName` belongs in the first `UpdateState` Settings reads, and the one call (cached by the platform for the own package) gives both, so a second read on IO would add a call, not move one.
3. **An unreachable check keeps what is ready (S3, S13).** `Failed(Unreachable)` replaces neither a `Ready` phase (its verified update file stays installable and staged) nor an `Installed` one (news for the life of the process). A 404 is read like `versionCode <= own`: the update directory is emptied and the session abandoned, `Installed` kept. Reason: the spec gave `Failed(Unreachable)` unconditionally, which would hide a ready update behind one failed check on a flaky network until the next settled check.
4. **Status order (S6).** A status that carries `EXTRA_DEVELOPER_VERIFICATION_FAILURE_REASON` is `Blocked` before `STATUS_FAILURE_ABORTED` is read as the user declining. Reason: the PackageInstaller reference (added in 36.1) says installers targeting above API 36 receive a verification failure as `STATUS_FAILURE_ABORTED` with that reason. The constant is a string key that older platforms never send; its Lint `InlinedApi` finding is suppressed on that line with this reason.
5. **A failed commit restages (S6).** An `IOException` from `openSession` or `commit` stages again, as an expired session does, instead of failing the process. A staging that fails to write leaves `Ready` unstaged; the next commit restages.
6. **Archive read (S5).** `getPackageArchiveInfo(path, GET_SIGNING_CERTIFICATES)` with the `int` flags on every level: the reference does not deprecate that overload, so no `PackageInfoFlags` branch is needed.
7. **Not yet wired.** `LeaveEffect` is a composable in `AppNavigation` and waits with the app shell; the Settings rows (S7) and the update notice (S8) wait for the phase 1 gate. Until then `leave()`, `install()`, `download()` and `acknowledge()` have no caller: the app checks, downloads, verifies and stages, and installs nothing.
8. **Verification tool (S11, S14).** Still no unit tests. `UpdateLiveCheck` (`:app` `testDebug`, package `live`, run by `:app:liveCheck -Pupdate.served=<dir>`, never by `check`) runs check, download and verification against a local server on port 8765. Robolectric parses no APK, so its `ArchiveReading` shadow reads archives with the SDK's `aapt2` and `apksigner`.

### 2026-12-01: review fixes (S1, S3, S4, S6, S11, S14)

Recorded with dev a31c1a7, f46ed9e, c420463, 44d227f (`evidence/update/live-check/`). Where this list differs from the Specification or the amendments above, this list holds.

9. **A status waits for the start restore (S1, S4, S6).** `Update` keeps the job that restores the update directory at process start; `receive(status)` returns a `Job` that first joins it, then handles the status. `UpdateReceiver` holds the broadcast with `goAsync()` until that job ends. The start's check collector also starts only after the restore. Reason: a status can wake a fresh process (the reason S1 builds `Update` synchronously); before, it was handled before the directory was read, so `PENDING_USER_ACTION` left the version `Silent` without a notice, and `FAILURE`/`BLOCKED` deleted nothing and were overwritten by the restored `Ready`, so a failed or blocked silent install was committed again at every leave. Proven in the live check by two woken-process steps that fail on the old code (`before-fix.log`).
10. **Sessions are abandoned, not left (S6).** A `PENDING_USER_ACTION` that does not open the dialog abandons the session that sent it (`EXTRA_SESSION_ID`) before staging again; a commit whose `openSession` or `commit` throws abandons that session before staging again; and every abandon of a session that may have ended or expired goes through `abandonIfOpen`, which checks `getSessionInfo` first (`abandonSession` throws for a session that no longer exists). Reason: each such session held a full copy of the APK in the platform's staging area until the next process start or the 3-day expiry.
11. **Free space and a new error (S3, S4).** Before a download, `StorageManager.getAllocatableBytes(getUuidForPath(update/))` must be at least twice the manifest's `size` (the update file and the session's copy); otherwise `Failed(NoSpace)`. A write to the `.part` that fails is `NoSpace` too, distinct from a network failure (`Unreachable`). `UpdateError` gains `NoSpace` (glossary): Settings needs copy for it when S7 is built ("not enough space for the update" in both languages). `getAllocatableBytes`, not `usableSpace`: Lint's `UsableSpace` check, and it counts cache the platform can clear.
12. **Every download outcome settles (S3).** A download that ends `Unreachable` (a connection reset mid-transfer) now sets `lastSettled` too; only the manifest check leaves an unreachable result unsettled. Reason: a download cut short started over (up to 64 MiB) at every return to the app; it now waits for the 12 h interval, like a damaged one. Was: S3 "does not settle on Unreachable" for check and download alike.
13. **The update live check leaves the repository (S11, S14; replaces amendment 8's location).** `UpdateLiveCheck.kt` and `ArchiveReading.kt` (with the new `StorageRoom` shadow) live in `evidence/update/live-check/`; the `-Pupdate.served` passthrough is gone and the probe reads `/tmp/zuhause/update/served`. To run: copy both into `app/src/testDebug/kotlin/io/github/hazymorning/zuhause/live/`, `flock /tmp/zuhause-gradle.lock ./gradlew :app:liveCheck --tests '*UpdateLiveCheck'`, delete both. Reason: brief section 8, test code well under a tenth of app code; S11.3 on the emulator is the decision's proof.
