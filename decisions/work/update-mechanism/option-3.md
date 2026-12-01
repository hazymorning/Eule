# Update mechanism, option 3: silent self-update when the user leaves the app

Proposer 3 of 3, angle "best result for the user, even at higher complexity". Written 2026-12-01.
Evidence: `evidence/update-mechanism-3/` (prototype scripts and `scenarios.log`). Scratch and fetched
sources: `/tmp/zuhause/update-mechanism-3/`.

## 0. In one paragraph

The app does not ask Android to *show* an installer. It installs its own update through a
`PackageInstaller` session with `setRequireUserAction(USER_ACTION_NOT_REQUIRED)`. Since Android 12 the
platform skips every confirmation for an app that **updates itself**, whoever installed it first, as
long as the user has once allowed the app to "install unknown apps". So the shape is: check a small
`update.json` attached to every GitHub release, download the APK on unmetered networks, verify size,
SHA-256, package, version and signing certificate, and then install it **at the next moment the user
leaves the app by their own choice** (Home, Recents, back out). The user never sees the app close under
their finger and never taps a confirmation. Settings shows calmly what happened and offers "Update now".
Android 10 and 11 cannot do silent installs; there the same flow ends in the system's own install
dialog, started from Settings.

Confirmations per Android version (after the one-time "Allow" for unknown apps):

| Android | API | First update | Every later update | Source of the limit |
|---|---|---|---|---|
| 10, 11 | 29, 30 | "Allow" toggle + system install dialog | system install dialog (1 tap) | `setRequireUserAction` exists only from API 31 |
| 12 to 17 | 31 to 37 | "Allow" toggle, then nothing | **nothing** | self-update rule in `computeUserActionRequirement` |
| 17 with developer verification enforced (2027, global) | 37 | as above if the package is registered; otherwise a system confirmation or a block | same | developer verification FAQ |

## 1. What Android allows: the facts this option is built on

All of these were read in the source, not recalled.

1. **`setRequireUserAction`** (API 31). The reference says user action is not required when (a) it is
   set to `USER_ACTION_NOT_REQUIRED`, (b) the app being installed targets at least: Q on Android 12,
   R on 13, S on 14, Tiramisu on 15, Upside Down Cake on 16, Vanilla Ice Cream on 17 ("Android C"),
   (c) the installer is the update owner, or the installer of record, **or "Updating itself"**, and
   (d) the installer declares `UPDATE_PACKAGES_WITHOUT_USER_ACTION`. "The target API level requirement
   will advance in future Android versions. Session owners should always be prepared to handle
   `STATUS_PENDING_USER_ACTION`."
   https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams#setRequireUserAction(int)
   We target 37 (`gradle/libs.versions.toml`), so (b) holds with a margin of two releases.

2. **The platform code agrees and adds two conditions the reference leaves implicit.**
   `PackageInstallerSession.computeUserActionRequirement()`, read at tags `android-12.0.0_r1`,
   `android-14.0.0_r1`, `android-16.0.0_r1` and `android-17.0.0_r1`
   (https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-17.0.0_r1/services/core/java/com/android/server/pm/PackageInstallerSession.java):
   - `isSelfUpdate = targetPackageUid == mInstallerUid`, and the silent branch is
     `requireUserAction == USER_ACTION_NOT_REQUIRED && isUpdateWithoutUserActionPermissionGranted &&
     ((isUpdateOwnershipEnforcementEnabled ? isUpdateOwner : isInstallerOfRecord) || isSelfUpdate)`.
     Identical in all four tags (Android 12 lacks only the update-owner half). So **a sideloaded app
     whose installer of record is the system Package Installer can still update itself silently**,
     from the very first update.
   - Before that branch, `isInstallDisabledForPackage(installer)` returns `USER_ACTION_REQUIRED` unless
     the installer is `USER_TRUSTED` for external sources (`ComputerEngine.isInstallDisabledForPackage`).
     In plain words: **the user must once switch on "Install unknown apps" for Zuhause itself.** This is
     the one confirmation Android never waives. `REQUEST_INSTALL_PACKAGES` is `signature|appop`;
     `UPDATE_PACKAGES_WITHOUT_USER_ACTION` is `normal` (granted at install)
     (`core/res/AndroidManifest.xml`, same repository).
   - If another installer holds **update ownership** (Android 14+), the result is
     `USER_ACTION_REQUIRED_UPDATE_OWNER_REMINDER`, a dialog on every update. The system Package
     Installer used for browser sideloads never requests ownership: neither
     `packages/PackageInstaller/.../InstallInstalling.java` nor `v2/model/InstallRepository.kt` calls
     `setRequestUpdateOwnership`. A store client that does (some third-party stores) would cost one tap
     per update; the reference says ownership "can only be enabled on initial installation", so we
     cannot take it over later.
   - A silent self-update is throttled: `SilentUpdatePolicy` falls back to a dialog if the same
     installer silently updates the same package again within **30 s**
     (`SILENT_UPDATE_THROTTLE_TIME_MS`). Irrelevant for users; relevant for the emulator scenario order.

3. **Android 10 and 11** have no `setRequireUserAction`; every session from a non-privileged installer
   ends in `STATUS_PENDING_USER_ACTION`, and the app must start the `Intent.EXTRA_INTENT` it receives.
   That dialog needs the app in the foreground, so on these versions installation starts only from a
   tap in Settings.

4. **Gentle-update constraints do not help a sideloaded self-updater.**
   `commitSessionAfterInstallConstraintsAreMet` (API 34) is implemented in the *client*: it registers a
   receiver in the app's own process and commits when the system calls back
   (`core/java/android/content/pm/PackageInstaller.java`, `LocalIntentSender`). If the cached process is
   killed while waiting, nothing commits. And the service throws `SecurityException` unless the caller
   is the installer of record, the update owner, or holds the privileged `INSTALL_SELF_UPDATES`
   (`PackageInstallerService.isValidForInstallConstraints`). Before our first self-update the installer
   of record is the Package Installer, so the call would fail. `GENTLE_UPDATE` is only
   `setAppNotInteractingRequired()`. This is why this option chooses its own install moment (section 3.5)
   instead of the platform's.

5. **Developer verification.** From 30 September 2026 in four countries, globally "in 2027", certified
   devices block apps from unregistered developers. "Unregistered apps can only be installed or updated
   when the advanced flow is enabled or by using ADB so if the advanced flow is disabled updates to
   unregistered apps will fail." Limited distribution accounts are free, need no ID, and cover up to
   50 devices. https://developer.android.com/developer-verification and
   https://developer.android.com/developer-verification/guides/faq.md.txt. The Android 17 session code
   turns a verification problem into a user action (`DEVELOPER_VERIFICATION_USER_ACTION_NEEDED_REASON_*`)
   or a failure. **This is outside the app's control; the handover must tell the owner to register the
   package** (section 7, risk R1).

6. **Same key.** "When the system is installing an update to an app, it compares the certificate(s) in
   the new version with those in the existing version. The system allows the update if the certificates
   match." https://developer.android.com/studio/publish/app-signing#considerations. Our own pre-check
   (3.4) only turns that platform guarantee into a calm error before a session is opened.

7. **GitHub.** `releases/latest` is "the most recent non-prerelease, non-draft release, sorted by the
   created_at attribute" (https://docs.github.com/en/rest/releases/releases#get-the-latest-release);
   an asset of it is reachable as `/releases/latest/download/<asset-name>`
   (https://docs.github.com/en/repositories/releasing-projects-on-github/linking-to-releases).
   Unauthenticated REST calls are limited to 60 per hour
   (https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api), a limit the
   download URL does not have. Probed on 2026-12-01 with a public repository:
   `github.com/.../releases/latest/download/checksums` answers `302` to `releases/download/v4.54.3/…`,
   then to `release-assets.githubusercontent.com`; two hops, final `200`; a `Range` request answers
   `206`. Our own repository's assets already carry a `digest: sha256:…` field (seen on the draft
   `release-keystore` via `gh api`), but this option does not need it.

## 2. Data flow

```
                   App.onCreate (after first frame)         Activity ON_START, last check > 12 h
                                   \                         /
                                    v                       v
  update address ──GET──> update.json ──parse, compare──> Available
  (https, ≤16 KiB)                                        │ unmetered or user tapped "Download"
                                                          v
  APK URL (absolute) ──GET, Range resume──> noBackupFilesDir/update/<versionName>.apk ──> Downloading(f)
                                                          │ size = manifest.size, SHA-256 = manifest.sha256
                                                          │ archive: package, versionCode, minSdk, signer
                                                          v
                                                        Ready
                         ┌────────────────────────────────┼───────────────────────────────┐
         API ≥ 31 and allowed                    not allowed (any API)              API 29–30, allowed
  quiet exit (3.5) or "Update now"         "Allow" → system "Install unknown   "Install" → session commit →
  → session commit, silent                  apps" page → back → as left          STATUS_PENDING_USER_ACTION →
  → process killed, new version                                                   start EXTRA_INTENT (system dialog)
  next start: "Updated to 0.3.0"
```

Nothing runs while the app is not running: no WorkManager, no JobScheduler, no alarm, no notification
(notifications are excluded from the beta). The phone checks when the household opens the app, which
for a home-control app is daily.

## 3. Mechanism in detail

### 3.1 The update manifest (`update.json`, one per release)

```json
{
  "versionCode": 7,
  "versionName": "0.3.0",
  "apk": "https://github.com/hazymorning/Eule/releases/download/v0.3.0/Zuhause-0.3.0.apk",
  "size": 9123456,
  "sha256": "8b10c8a7…",
  "minSdk": 29
}
```

- `apk` is resolved against the manifest's final URL, so a local manifest may say `Zuhause-0.3.0.apk`.
  The release writes an absolute, version-pinned URL: if a newer release appears between reading the
  manifest and downloading, the pinned URL still serves the APK the hash belongs to.
- No signing certificate in the manifest: a manifest that can be replaced cannot vouch for a key. The
  app compares against **its own** installed certificate.
- Default update address, compiled in:
  `https://github.com/hazymorning/Eule/releases/latest/download/update.json`.
  "Else a configurable address" is the Gradle property `zuhause.updateAddress`, written as a manifest
  `<meta-data android:name="io.github.hazymorning.zuhause.update_address">` through
  `manifestPlaceholders`, read once with `PackageManager.getApplicationInfo(…, GET_META_DATA)`. A
  manifest value instead of a `BuildConfig` field keeps the dex unchanged when only the address
  differs (the emulator run builds such a variant; see 5). It is not a user setting: "Settings:
  connection, sign out, version, update. Nothing else."

Release workflow change (`release.yml`, job `sign-and-publish`, after "Sign the release APK"):
`aapt2 dump badging` gives `versionCode`, `versionName` and `minSdkVersion` from the signed APK itself
(no second source of truth), `stat` and `sha256sum` give size and hash, and `gh release create` uploads
`update.json` next to the APK. About 15 lines of bash. The prototype `make_manifest.py` does exactly
this with build-tools 37.0.0 and parses the badging of a real Zuhause APK
(`versionCode='1' … minSdkVersion:'29'`).

### 3.2 Types (package `io.github.hazymorning.zuhause.update`, all in `:app`)

Following the architecture challenge's rule "each other concern with its own asynchronous state is one
plain class, built in `App.onCreate` … one `StateFlow` of its own immutable state plus non-suspending
verbs" (`decisions/work/architecture-and-state/challenge.md`, line 91).

```kotlin
@Serializable
internal data class UpdateManifest(
    val versionCode: Long, val versionName: String, val apk: String,
    val size: Long, val sha256: String, val minSdk: Int,
)

internal sealed interface UpdateState {
    data object UpToDate : UpdateState                       // also the state before the first check
    data class Available(val versionName: String, val size: Long) : UpdateState   // waits for "Download"
    data class Downloading(val versionName: String, val fraction: Float) : UpdateState
    data class Ready(val versionName: String, val installPath: InstallPath) : UpdateState
    data class Installed(val versionName: String) : UpdateState    // shown once after the new version starts
    data class Failed(val error: UpdateError) : UpdateState
}
internal enum class InstallPath { Silent, NeedsAllow, SystemDialog }
internal enum class UpdateError { Offline, AddressUnreachable, ManifestInvalid, DownloadBroken,
    ChecksumMismatch, NotSignedByUs, NotForThisPhone, InstallFailed, VerificationBlocked }

class Update(context: Context, scope: CoroutineScope, http: OkHttpClient, store: UpdateStore) {
    val state: StateFlow<UpdateState>
    fun check()          // no-op if a check ran in the last 12 h, unless called from Settings
    fun download()       // the "Download" tap on a metered network
    fun install()        // "Update now" / "Install"; "Allow" opens the system page first
    fun leave()          // called by MainActivity at a quiet exit (3.5)
}
```

`UpdateStore` (the persistence pattern of the architecture decision, file `update_download.json`)
holds: last check time, the verified `UpdateManifest` of the file on disk, and the version that was
being installed. Names are proposals for the glossary owner; they reuse "update", "update manifest"
and "update address" as the glossary defines them.

### 3.3 Check and download

- HTTP: the same OkHttp 5.5.1 the project already ships in `:ha-client`, added to `:app` as a direct
  dependency (no new library, no APK growth). A separate client instance with
  `callTimeout(30 s)` for the manifest; the download streams with a 64 KiB buffer on `Dispatchers.IO`.
- Manifest body capped at 16 KiB; parsed with kotlinx.serialization (`ignoreUnknownKeys = true` so the
  format can grow). If the configured address is https, any redirect that ends on http is refused.
- Decision: `versionCode > own longVersionCode` and `minSdk ≤ Build.VERSION.SDK_INT`, otherwise
  `UpToDate` (or `Failed(NotForThisPhone)`, which Settings words calmly).
- Auto-download only when `ConnectivityManager.isActiveNetworkMetered()` is false and `size ≤ 64 MiB`;
  else `Available` with a "Download" action. Partial files resume with `Range: bytes=<n>-`; a `200`
  instead of `206` restarts. Bytes beyond `size` abort. The file lives in `noBackupFilesDir/update/`;
  an older candidate is deleted when a newer manifest appears.
- Hosts contacted: the update address and whatever it redirects to (for GitHub, `github.com` and
  `release-assets.githubusercontent.com`). Nothing else.

### 3.4 Verification (all before a session is opened)

1. `size` equals the manifest; SHA-256 of the file equals `sha256` (`MessageDigest`).
2. `PackageManager.getPackageArchiveInfo(path, PackageInfoFlags.of(GET_SIGNING_CERTIFICATES))`
   (int overload below API 33): `packageName` is ours, `longVersionCode == manifest.versionCode`,
   `applicationInfo.minSdkVersion ≤ SDK_INT`.
3. Exactly one signer in `signingInfo.apkContentsSigners`; its SHA-256 passes
   `packageManager.hasSigningCertificate(ownPackage, sha256, CERT_INPUT_SHA256)` (API 28).
4. Then the platform itself verifies the APK signature and the certificate match (1.6).

A failed check deletes the file and becomes `Failed(ChecksumMismatch)` or `Failed(NotSignedByUs)`.
The next check starts over; there is no retry loop.

### 3.5 Install, and the "quiet exit"

Session parameters (`PackageInstaller.SessionParams(MODE_FULL_INSTALL)`):
`setAppPackageName(own)`, `setSize(size)`, `setInstallReason(INSTALL_REASON_USER)`,
`setOriginatingUri(apk url)`, from API 31 `setRequireUserAction(USER_ACTION_NOT_REQUIRED)` and
`setInstallScenario(INSTALL_SCENARIO_FAST)`, from API 33 `setPackageSource(PACKAGE_SOURCE_DOWNLOADED_FILE)`.
The verified file is copied into `session.openWrite("base.apk", 0, size)` and `fsync`ed. The status
target is a `PendingIntent.getBroadcast` (`FLAG_MUTABLE`, explicit package, unique action) received by a
receiver registered on the application context with `RECEIVER_NOT_EXPORTED`, so no other app can feed
it a fake `EXTRA_INTENT` to launch. Stale sessions from `packageInstaller.mySessions` are abandoned on
start.

Status handling: `STATUS_SUCCESS` never arrives for a self-update (the process is replaced); the new
version sees `UpdateStore.installing == own versionName` on start, deletes the file, and shows
`Installed`. `STATUS_PENDING_USER_ACTION` (API 29–30, a missing grant, an update owner, the 30 s
throttle, developer verification): if the activity is started, start `EXTRA_INTENT`; otherwise stay
`Ready` and let Settings offer the tap. Any `STATUS_FAILURE*`: `Failed(InstallFailed)`, or
`Failed(VerificationBlocked)` when `EXTRA_DEVELOPER_VERIFICATION_FAILURE_REASON` is present.

**When it installs by itself.** Only on the silent path (API ≥ 31, `canRequestPackageInstalls()`),
in `MainActivity.onStop()` when all hold:

- `!isChangingConfigurations` (not a rotation);
- the activity did not itself start another activity since its last `onStart`. `Activity.startActivity`
  goes through `startActivityForResult(intent, -1, options)` (`Activity.java`, android-17.0.0_r1), and
  `ActivityResultLauncher` ends there too, so one override in `MainActivity` sets a flag that covers the
  photo picker, the sign-in browser and the "Install unknown apps" page. (`ComponentActivity` marks
  that method deprecated; the override needs a suppression with this reason, which the brief allows.)
- no sheet or edit mode holds unsaved typed text (the screen state already knows).

Then `Update.leave()` commits synchronously in `onStop`, before the process is cached and frozen. The
user is on their launcher or in another app; seconds later the new version is in place. Their next
tap on the icon cold-starts it, and the cold start already shows the last known state at once (brief
3.7), so the swap is invisible. Settings says "Updated to 0.3.0" once.

"Update now" in Settings commits at once instead; the app closes, because Android kills a package that
is being replaced and does not let a background process start an activity afterwards. The copy says so
before the tap.

### 3.6 What the user sees (Settings only)

The Settings "Version" and "Update" rows; nothing on Home, no dialog, no badge, no notification.
English copy below; the German is written fresh by the copy pass.

| State | Row text | Action |
|---|---|---|
| `UpToDate` | Version 0.2.0 · Up to date | Check (only re-runs the check) |
| `Available` (metered) | 0.3.0 is available · 9 MB | Download |
| `Downloading` | Downloading 0.3.0 · 40 % | – |
| `Ready`, `Silent` | 0.3.0 installs when you leave the app | Update now (the app closes) |
| `Ready`, `NeedsAllow` | 0.3.0 is ready. Zuhause needs permission to install it | Allow |
| `Ready`, `SystemDialog` | 0.3.0 is ready | Install |
| `Installed` | Updated to 0.3.0 | – |
| `Failed(Offline / AddressUnreachable)` | Could not check for updates. Tries again later | Check |
| `Failed(ChecksumMismatch / DownloadBroken)` | The download was damaged and was removed | Check |
| `Failed(NotSignedByUs)` | This update is not from the usual source and was not installed | – |
| `Failed(VerificationBlocked)` | Android blocked this update | – |

The first check result is never a spinner: the row shows the stored state until the check returns.

## 4. How it meets the quoted rules

| Rule (verbatim) | How |
|---|---|
| "The app checks an update manifest (the repository's releases if public, else a configurable address)" | `update.json` on every release, read from `releases/latest/download/`; `zuhause.updateAddress` replaces it at build time |
| "says so calmly" | One Settings row in plain words; no dialog, notification, badge or interruption; after a silent install, one line "Updated to 0.3.0" |
| "downloads, verifies" | Resumable download; size, SHA-256, package, version, minSdk and signing certificate checked before a session exists; the platform checks the signature again |
| "installs with as few confirmations as Android allows" | API 31–37: zero after the one-time grant, which Android never waives (1.2). API 29–30: the system dialog, the minimum there. The install moment is chosen so that zero confirmations never costs an interruption |
| "Settings: connection, sign out, version, update. Nothing else." | Only the Version and Update rows; the address is not a setting |
| "The app talks only to the user's Home Assistant and the update address." | Only the manifest URL and the APK URL it names (GitHub's redirect to its asset host is part of that address) |
| "Update: a higher version in a local manifest is noticed, downloaded, and installation begins." | Section 5; the scenario goes further and checks that installation *finishes* |
| "One signed release APK, downloadable on my phone. Preferred: a release on the repository" | Unchanged; the release gets one more asset, `update.json` |
| "minSdk 29, target current." | All APIs used exist at 28 or are guarded (31, 33); targeting current is also what keeps the silent path open (1.1) |

## 5. End-to-end verification with a local manifest (acceptance 10)

`UpdateScenario` in `:emulator-run`, run by the existing emulator run on `android-37.0 google_apis x86_64`.

Build (after the main scenarios, so they keep testing the unmodified APK):

1. `./gradlew :app:assembleRelease -Pzuhause.updateAddress=http://10.0.2.2:8765/update.json` → `current.apk`.
2. In the CI checkout only, `versionCode` + 1 and `versionName` + `-next` in `app/version.properties`,
   same command → `newer.apk`. Both changes touch only the manifest, so R8 should not run again
   (to be measured on the first run; if it does, the cost is one extra minified build).
3. Sign both with the run key; `make_manifest.py` (or the release step's bash) writes `update.json`
   for `newer.apk`; `python3 -m http.server 8765` on the runner serves both. `10.0.2.2` is the
   emulator's "special alias to your host loopback interface"
   (https://developer.android.com/studio/run/emulator-networking-address). The local address is plain
   http, which the release build must allow for local Home Assistant anyway (brief 3.7); if the
   sign-in decision restricts cleartext to private ranges, `10.0.2.2` is one.

Run, each step ends with a screenshot:

- `UpdateScenario.allowed`: `adb install current.apk`; `adb shell appops set
  io.github.hazymorning.zuhause REQUEST_INSTALL_PACKAGES allow`; start the app (no sign-in needed: the
  check is independent of the connection); open Settings; wait ≤ 30 s for "installs when you leave
  the app"; press Home; poll `dumpsys package io.github.hazymorning.zuhause` until `versionCode` is
  N+1 (≤ 30 s) and `installerPackageName=io.github.hazymorning.zuhause`; start the app; Settings shows
  "Updated to …". This proves noticed → downloaded → verified → installed with **zero** taps.
- `UpdateScenario.notAllowed`: reinstall `current.apk` without the appop (uninstall first, since the
  version is lower); Settings shows "Allow"; tap it; assert the foreground package is the system
  Settings app showing the "Install unknown apps" page. This is the "installation begins" of
  acceptance 10 for a phone that has not granted the permission.
- `UpdateScenario` asserts one negative: a second `update.json` with a wrong `sha256` yields "The
  download was damaged" and no session (`dumpsys` shows no change).

The scenario module is self-instrumenting (macrobenchmark), so replacing the app does not kill the
scenario; to be confirmed on the first run. The 30 s throttle (1.2) is respected by running `allowed`
once per run. Cost: about 90 lines of scenario code and about 40 lines of workflow.

API 29 and 30 cannot be covered without a second emulator image; CI minutes are limited. Their path
(the system dialog) is source-verified only and goes into the handover under "check on a real phone",
together with the real install dialog the brief already lists there.

## 6. Cost

| Part | Estimate |
|---|---|
| `update/Update.kt` (state machine, check, download, verify, session, receiver) | ~230 lines |
| `UpdateManifest.kt`, `UpdateState.kt`, `UpdateStore.kt` | ~80 lines |
| Settings rows (`settings/SettingsUpdate.kt`) | ~80 lines, design-system components only |
| `MainActivity` quiet-exit hook and the `startActivityForResult` override | ~20 lines |
| `AndroidManifest.xml`: `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION`, the meta-data | 3 elements |
| Strings | ~12 keys × 2 languages |
| `release.yml` (write and upload `update.json`) | ~15 lines |
| `emulator-run.yml` and `UpdateScenario.kt` | ~130 lines |
| New dependencies | none (OkHttp and kotlinx.serialization are already in the build) |

About 430 lines of app code: more than a "download and hand the APK to the system installer" option
(that would be ~200), because of resume, archive and signer checks, the quiet-exit rule and the
per-version paths. No unit tests: the brief limits tests to `:ha-client`, `:layout` and the contrast
guarantee; the scenario is the proof.

## 7. How it fails, and the honest weaknesses

| # | Failure or weakness | What happens | Mitigation |
|---|---|---|---|
| R1 | **Developer verification** (global in 2027): the package is not registered | Updates fail or need the user's confirmation on certified phones; also the *first* sideload | Not solvable in the app. Handover: register `io.github.hazymorning.zuhause` (free limited distribution account, ≤ 50 devices) with the release key. `Failed(VerificationBlocked)` says it plainly |
| R2 | The user never grants "Install unknown apps" | Ready forever, "Allow" in Settings | One honest row; no nagging elsewhere |
| R3 | Whether granting the permission restarts the app's process is not documented | If it does, the user returns to a cold start | `Ready` is persisted, so the flow resumes. Check on a real phone |
| R4 | Silent install of code the user never explicitly accepted | The owner may want control | This is what "as few confirmations as Android allows" asks for. "Update now" and the Settings line keep it visible. A decision for the owner to revisit |
| R5 | Android raises the target-SDK floor for silent installs (it moves every release) | Falls back to the system dialog, still works | Keep `targetSdk` current, which the brief already demands |
| R6 | Another installer owns updates (a third-party store client) | One dialog per update | Accepted; reaching ownership after install is impossible (1.2) |
| R7 | GitHub moves `latest` to a release without `update.json` | `404` → "Could not check" | The release workflow always uploads it; acceptance checks it once |
| R8 | The quiet-exit rule misses a way to leave (a new external activity started not through the activity, e.g. from a library using the application context) | The app updates while the user is in that flow and returns to a cold start | One rule in one place; a code reviewer can check every `startActivity` call site. Cold start loses nothing by the quality bar |
| R9 | The emulator APK differs from the published one by the update address | The update scenario does not test the shipped address | The default address is checked once at acceptance against the real release (manifest reachable, APK hash matches) |
| R10 | `RECEIVER_NOT_EXPORTED` and a `PendingIntent` sent by the system | If the status broadcast does not reach a not-exported receiver, failures are silent | First emulator run shows it; fallback is a manifest receiver with `exported="false"` |
| R11 | Committing in `onStop` on the main thread | The copy into the session happened earlier, at `Ready`; `commit` is one binder call | Measured in the scenario's frame statistics |
| R12 | Plain-http configurable address | A network attacker could swap manifest and APK | The signer check (3.4) and the platform reject any APK not signed with the release key; the worst case is a refused update, not a foreign app |

## 8. Evidence

Sources read (beyond those linked in section 1):

- AOSP `frameworks/base`, tags `android-12.0.0_r1`, `android-14.0.0_r1`, `android-16.0.0_r1`,
  `android-17.0.0_r1`: `PackageInstallerSession.java` (`computeUserActionRequirement`,
  `isTargetSdkConditionSatisfied`, silent-update throttle), `SilentUpdatePolicy.java` (30 s),
  `ComputerEngine.java` (`isInstallDisabledForPackage`), `PackageInstallerService.java`
  (`isValidForInstallConstraints`, one-week maximum timeout), `PackageInstaller.java`
  (`commitSessionAfterInstallConstraintsAreMet`, `GENTLE_UPDATE`), `core/res/AndroidManifest.xml`
  (protection levels), `packages/PackageInstaller` (no ownership request), `Activity.java`
  (`startActivity` → `startActivityForResult`). Copies under `/tmp/zuhause/update-mechanism-3/src/`.
- https://developer.android.com/reference/android/content/pm/PackageInstaller.InstallConstraints
- https://developer.android.com/reference/android/content/pm/PackageManager (`canRequestPackageInstalls`,
  `getPackageArchiveInfo`, `hasSigningCertificate`, `CERT_INPUT_SHA256`)
- https://developer.android.com/develop/background-work/background-tasks/broadcasts (receiver export flags)

Prototype (`evidence/update-mechanism-3/`): `client.py` models check, decision, resumable download and
verification; `make_manifest.py` is the release step; `run.py` serves a local manifest and runs 13
scenarios against a real Zuhause release APK re-signed with two throwaway keys (`apksigner`), using
`aapt2` and `apksigner` as stand-ins for `getPackageArchiveInfo` and `hasSigningCertificate`. Result,
`scenarios.log`: a higher version is noticed, downloaded and verified; same version is up to date;
`minSdk` too high is refused; a cross-host redirect is followed; a cut download fails as incomplete and
then **resumes** with a `206`; wrong checksum, oversize body, a manifest version that does not match the
archive, an APK signed with another key, a missing manifest, a malformed manifest and an unreachable
address each end in their own error. No Gradle was run. Not prototyped: the session itself, which
needs a device; section 5 is where it is proven.
