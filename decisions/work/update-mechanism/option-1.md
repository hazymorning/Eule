# Update mechanism, option 1: the GitHub release as the update manifest, a PackageInstaller self-update

Proposer 1 of 3, angle "the conventional, proven approach". Written 2026-12-01. Evidence:
`evidence/update-mechanism/option-1/` (Python prototype and its log). Sources are listed in section 12; every
API named here was read there, not recalled.

## 0. In one paragraph

The update manifest is the JSON that GitHub's REST API already serves for the latest release
(`GET https://api.github.com/repos/hazymorning/Eule/releases/latest`). A configured update address serves a file
in the same shape, so there is one format, and the local manifest of acceptance 10 is a file of that shape on a
local server. The checksum is the asset's `digest` field, which GitHub computes at upload (`sha256:<hex>`), so
the release needs no separate checksum asset and the release workflow stays as it is. The app downloads the
one `.apk` asset with the OkHttp it already ships, into the cache directory, resuming with `Range`. It checks
size and SHA-256, then package name, `versionCode` and signing certificate from the archive. It installs
through a `PackageInstaller` session with `USER_ACTION_NOT_REQUIRED`, declaring `REQUEST_INSTALL_PACKAGES` and
`UPDATE_PACKAGES_WITHOUT_USER_ACTION`. On Android 12 and later, once the user has allowed "Install unknown
apps" for Zuhause, every later update installs with no confirmation at all. Android 10 and 11 always ask once
per update. That is the floor Android sets. Signal's website build does the same: digest check,
`PackageInstaller` session, `USER_ACTION_NOT_REQUIRED`, both permissions.

Deviation from the seed: no checksum asset. A checksum file from the same release, fetched over the same TLS
connection to the same host, proves nothing the `digest` field does not. It would only add a release step and
a second download. Section 3.3 argues this.

## 1. Data flow

```
 MainActivity.onStart ──(last check > 12 h)──┐        Settings "Update" row tap ──┐
                                            ▼                                    ▼
                     UpdateManifest.fetch(updateAddress)  GET, Accept: application/vnd.github+json
                                            │            X-GitHub-Api-Version: 2026-03-10
                         404 ─► UpToDate    │            User-Agent: Zuhause/<versionName>
                         403/429/5xx/IO ─► UpToDate(kept), retry at next start, nothing shown
                                            ▼
             parse: tag vMAJOR.MINOR.PATCH, not draft, not prerelease, exactly one *.apk,
                    digest sha256:<64 hex>, download URL https (or http to a local address)
                                            │
             isNewer(tag, installed versionName)? no ─► UpToDate
                                            ▼ yes
                        Available(version, size) ── metered network and not tapped ─► wait
                                            ▼
     UpdateDownload: cacheDir/update/<sha256>.part, Range: bytes=<have>-, 302 followed over https only
                                            ▼
     verify: size == asset.size, SHA-256 == digest  ─ no ─► delete, Failed(NotVerified)
             getPackageArchiveInfo: packageName, versionCode > installed, same signing certificate
                                            ▼
                                Ready(version)  (Settings: "Update to 1.2.0 ready")
                                            │
        MainActivity.onStop and silent install possible ──┐   Settings tap "Install" ──┐
                                            ▼                                         ▼
     PackageInstaller session: MODE_FULL_INSTALL, setAppPackageName, setSize,
     setRequireUserAction(USER_ACTION_NOT_REQUIRED) on API 31+, write APK, fsync, commit(IntentSender)
                                            ▼
     UpdateInstallReceiver: STATUS_PENDING_USER_ACTION ─► startActivity(EXTRA_INTENT) if started,
                                                          else Confirm(version) in Settings
                            STATUS_SUCCESS ─► process is replaced; next start shows the new version
                            STATUS_FAILURE_* ─► Failed(reason), file kept if still valid
```

## 2. The update manifest and the update address

### 2.1 Endpoint and shape

- Default update address: `https://api.github.com/repos/hazymorning/Eule/releases/latest`. The endpoint
  returns "the most recent non-prerelease, non-draft release, sorted by the created_at attribute", and "can be
  used without authentication … if only public resources are requested" (Releases REST API, section 12). It
  answers 404 while no release exists (seen live: `probe/latest.json`, and again today through `gh api`).
- Fields read, nothing else (unknown keys are ignored, `Json { ignoreUnknownKeys = true }`):

```kotlin
@Serializable
internal data class ReleaseJson(
    @SerialName("tag_name") val tagName: String,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<AssetJson> = emptyList(),
)

@Serializable
internal data class AssetJson(
    val name: String,
    val size: Long,
    val digest: String? = null,
    @SerialName("browser_download_url") val downloadUrl: String,
)
```

- Accepted only when: `tagName` matches `^v(\d+)\.(\d+)\.(\d+)$`, `draft` and `prerelease` are false, exactly
  one asset ends in `.apk`, its `digest` matches `^sha256:([0-9a-f]{64})$`, and its download URL is allowed
  (2.3). Anything else is treated as "no usable update" and is not shown. This matches the publishing policy in
  `decisions/device-run.md`: only plain `MAJOR.MINOR.PATCH` versions are published, with one APK asset each.
- Result type:

```kotlin
internal data class UpdateManifest(
    val version: String,          // "1.2.0", from the tag
    val downloadUrl: HttpUrl,
    val sizeBytes: Long,
    val sha256: ByteString,       // okio, already in the APK through OkHttp
)
```

### 2.2 The configurable address

The brief says "the repository's releases if public, else a configurable address". Settings may hold only
"connection, sign out, version, update", so the address is configured at build time, not in the UI:

- `app/build.gradle.kts`:
  `resValue("string", "update_address", providers.gradleProperty("zuhause.updateAddress").getOrElse("https://api.github.com/repos/hazymorning/Eule/releases/latest"))`.
  The key follows the glossary's string-key rule (scope `update`) and is marked untranslatable.
  `resValue` needs no `buildConfig` feature.
- A private repository or another host: build with `-Pzuhause.updateAddress=https://example.org/zuhause/latest.json`
  and serve a file in the shape of 2.1. Any static host works; the `digest` must be written by whoever
  publishes (one `sha256sum`).
- The emulator run builds with `http://10.0.2.2:8300/repos/hazymorning/Eule/releases/latest` (section 8).

### 2.3 Which addresses are allowed

`https` to any host; `http` only to a literal loopback or private address (`127.0.0.0/8`, `10/8`,
`172.16/12`, `192.168/16`, `::1`, `fc00::/7`). This rule applies to the update address, to the download URL
and to every redirect. OkHttp is built with `followSslRedirects(false)`, so a redirect from https to http
fails. `followRedirects` stays on: GitHub answers the download URL with `302` to
`https://release-assets.githubusercontent.com/...` (probe `dl.headers`, `range.headers`). Prototype S7 shows
the refusals.

Hosts actually contacted in production: `api.github.com`, `github.com` and
`release-assets.githubusercontent.com`. The network security config gets one `domain-config` for those three
names, with `cleartextTrafficPermitted="false"` and system trust anchors only. This is the domain-config the
sign-in comparison already reserves for the update host (`sign-in-and-connection/comparison.md` §5.4).

### 2.4 Version comparison

The release side has only `tag_name`; the GitHub JSON has no `versionCode`. So the check compares the tag with
the installed `versionName` (`PackageManager.getPackageInfo(packageName, 0).versionName`):

- numeric triple compare: `1.10.0 > 1.9.3`;
- an installed suffixed build (`0.1.0-gate0`, `1.0.0-rc.2`) sorts below the plain release with the same
  numbers, so a gate or candidate build is offered the final release;
- an installed name that is not `MAJOR.MINOR.PATCH[-suffix]` is never offered anything.

Prototype S2 runs these cases. `versionCode` is checked after the download from the archive itself (3.2), and
Android refuses a downgrade at install anyway. So a tag that lies about its version cannot install an older
build.

## 3. Download and verification

### 3.1 Download (`UpdateDownload`)

- Client: `sharedClient.newBuilder()` from the OkHttp 5 client `:ha-client` already brings
  (`gradle/libs.versions.toml`: `okhttp = "5.5.1"`), **without** `:ha-client`'s local-address `Dns`. Timeouts:
  connect 15 s, read 30 s; no call timeout, because the body may be large.
- File: `context.cacheDir/update/<sha256 hex>.part`, renamed to `<sha256 hex>.apk` when it has `sizeBytes`
  bytes. Files in that directory with another name are deleted first. So a newer manifest discards a stale
  partial file, and the name alone ties a file to its digest.
- Resume: if a `.part` exists, send `Range: bytes=<length>-`. If the answer is not `206`, truncate and start
  over. GitHub's asset host answers `206` with `Content-Range` and `Accept-Ranges: bytes` (probe
  `range.headers`). Prototype S4 resumes a cut transfer; S5 restarts when Range is ignored.
- Completeness is judged by the manifest's size, never by the end of the stream: a cut transfer can look like a
  clean end (S4).
- Runs in the app's process scope (`App` coroutine scope, `Dispatchers.IO`). No WorkManager, no foreground
  service, no new dependency. If the process dies, the `.part` stays and the next check resumes it.
- Metered network (`ConnectivityManager.isActiveNetworkMetered`): no automatic download; Settings shows the
  size and a tap downloads. On an unmetered network the download starts by itself.

### 3.2 Verification, in order

1. **Size** equals `asset.size`, and **SHA-256** of the file equals `digest`
   (`java.security.MessageDigest`, compared with `MessageDigest.isEqual`). On mismatch the file is deleted
   (prototype S6).
2. **Archive check** with `PackageManager.getPackageArchiveInfo(path, GET_SIGNING_CERTIFICATES)`
   (`PackageInfoFlags` variant on API 33+):
   - `packageName == context.packageName`;
   - `longVersionCode > installed longVersionCode`;
   - `signingInfo.apkContentsSigners` equals the installed package's. Android enforces signature continuity
     itself (APK Signature Scheme v2/v3, source.android.com), so this pre-check only turns a late
     `STATUS_FAILURE_INCOMPATIBLE` into a calm, early "not verified". Whether `getPackageArchiveInfo` fills
     `signingInfo` for an archive on every API from 29 to 37 must be confirmed in the emulator run. If it does
     not on some level, the session's own check remains.
   The prototype stands in `aapt2 dump badging` for this step (S3: refuses `versionCode 1` over an installed 1).
3. **Session**: `setAppPackageName(packageName)` makes the installer reject an APK for another package, as
   Signal's comment says ("Reject the session if the APK's declared package name doesn't match ours").

### 3.3 What the digest proves, and why no checksum asset

GitHub "automatically computes and displays SHA256 checksums (digests) for all uploaded release assets. These
digests are generated at upload time, immutable" (GitHub changelog, 2025-06-03), and the Releases API schema
carries `"digest": "sha256:…"` for every asset. So the digest binds the downloaded bytes to what the release
workflow uploaded, over a TLS connection to `api.github.com` with system anchors and certificate transparency.

A `SHA256SUMS` asset in the same release adds no trust, because whoever can replace the APK can replace that
file too. What protects against a compromised GitHub account or workflow is the signing key: Android installs
an update only when it carries the installed app's certificate. The keystore stays in the draft release,
reachable only by the workflow's sign job (`decisions/device-run.md`). Recommended to the owner, optional:
turn on **immutable releases** in the repository settings, which locks assets and tag after publication.

## 4. Installation

### 4.1 Manifest

```xml
<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
<uses-permission android:name="android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION" />

<receiver android:name=".update.UpdateInstallReceiver" android:exported="false" />
```

`UPDATE_PACKAGES_WITHOUT_USER_ACTION` (API 31, protection level normal, granted at install) is **required**,
although the `setRequireUserAction` reference lists "updating itself" and "declares
UPDATE_PACKAGES_WITHOUT_USER_ACTION" as alternatives. The platform code needs both:
`PackageInstallerSession.computeUserActionRequirement()` returns "no user action" only when
`requireUserAction == USER_ACTION_NOT_REQUIRED && isUpdateWithoutUserActionPermissionGranted &&
(isUpdateOwner-or-installer-of-record || isSelfUpdate)` (AOSP `main`, lines 1163–1167 of the copy read).
Signal's `app/src/website/AndroidManifest.xml` declares exactly these two permissions.

### 4.2 The session (`UpdateInstall`)

```kotlin
val installer = context.packageManager.packageInstaller
val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
    setAppPackageName(context.packageName)
    setSize(apk.length())
    setInstallReason(PackageManager.INSTALL_REASON_USER)
    if (Build.VERSION.SDK_INT >= 31) {
        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
    }
}
val sessionId = installer.createSession(params)
installer.openSession(sessionId).use { session ->
    session.openWrite("base.apk", 0, apk.length()).use { out ->
        apk.inputStream().use { it.copyTo(out) }
        session.fsync(out)
    }
    val status = PendingIntent.getBroadcast(
        context, sessionId,
        Intent(context, UpdateInstallReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
    )
    session.commit(status.intentSender)
}
```

- `FLAG_MUTABLE` is needed because the system adds `EXTRA_STATUS`, `EXTRA_INTENT` and the session id to the
  intent. The intent is explicit, so mutability is safe (PendingIntent reference).
- Before creating a session, sessions of this app left over from an earlier attempt are abandoned
  (`installer.mySessions` → `abandonSession`).

### 4.3 The status receiver (`UpdateInstallReceiver`)

| `EXTRA_STATUS` | Action |
|---|---|
| `STATUS_PENDING_USER_ACTION` | If `MainActivity` is started: `startActivity(EXTRA_INTENT)` with `FLAG_ACTIVITY_NEW_TASK`. Otherwise store `Confirm(version)`; Settings shows it and a tap launches the intent. The reference says exactly this: launch "if the user is actively using your app. Otherwise … guide the user back into your app". Notifications are out of the beta (memory §3.9), and a launch from the background would hit the background-activity-launch rules |
| `STATUS_SUCCESS` | Nothing to do: the process is replaced. The new version starts with `UpToDate` and deletes `cacheDir/update/` |
| `STATUS_FAILURE_ABORTED` | The user said no in the system dialog: `Ready(version)` again, no error |
| `STATUS_FAILURE_INCOMPATIBLE`, `_CONFLICT`, `_INVALID`, `_STORAGE`, `_BLOCKED`, `STATUS_FAILURE` | `Failed(reason)`; for `_INVALID` and `_INCOMPATIBLE` the APK is deleted |

### 4.4 When the install starts

- **Silent path.** Android 12+ (`SDK_INT >= 31`), `canRequestPackageInstalls()` true, and no foreign update
  owner (`getInstallSourceInfo(packageName).updateOwnerPackageName` is null or ours, API 34+). If the file is
  `Ready`, the session is committed in `MainActivity.onStop` (when `!isChangingConfigurations`). The app is
  replaced while the user is elsewhere, and the next start shows the new version. Zero taps, nothing
  interrupted.
- **Every other case**, or a tap in Settings: the commit happens on the tap. If Android needs a confirmation, it
  is shown at once, since the user is in the app.

### 4.5 Confirmations, by Android version (the floor)

| Situation | Confirmations per update |
|---|---|
| Android 12–17 (API 31–37), "Install unknown apps" already allowed for Zuhause | **0**. Conditions per the `setRequireUserAction` reference: target API ≥ 35 on API 37 (the app targets 37), self-update, `USER_ACTION_NOT_REQUIRED` |
| Same, first update ever | 1 tap "Install" in Settings, then the system's unknown-sources screen with its toggle, then back. From then on 0. `canRequestPackageInstalls()` false means "the install request will be blocked by the package installer and a dialog will be shown to the user with an option to launch settings" |
| Android 10–11 (API 29–30) | 1 system dialog per update (no `setRequireUserAction` before API 31), plus the one-time toggle |
| Two silent updates within 30 s | The second falls back to a dialog (`SilentUpdatePolicy`, 30 s throttle). Not relevant in practice |
| Installed by an installer that claimed update ownership (API 34+) | A reminder dialog every time (`USER_ACTION_REQUIRED_UPDATE_OWNER_REMINDER`). Browsers and file managers do not claim ownership |
| A future Android raising the target-SDK threshold above the installed build's target | 1 dialog, until the app's target is raised again. The reference: "The target API level requirement will advance in future Android versions" |

## 5. State and UI

In line with the architecture comparison ("Sign-in, discovery and update errors are fields of `AppState`"):

```kotlin
sealed interface UpdateState {
    data object UpToDate : UpdateState
    data class Available(val version: String, val sizeBytes: Long) : UpdateState   // metered, waits for a tap
    data class Downloading(val version: String, val fraction: Float) : UpdateState
    data class Ready(val version: String) : UpdateState
    data class Installing(val version: String) : UpdateState
    data class Confirm(val version: String) : UpdateState                          // Android asked, app was in background
    data class Failed(val version: String, val reason: UpdateFailure) : UpdateState
}
enum class UpdateFailure { NotVerified, NoSpace, Refused }
```

- Persisted: only `lastCheckedAt` (one long in the existing preferences store). The downloaded file is its own
  state: on start, a `<digest>.apk` that matches the fetched manifest means `Ready` without downloading again.
- Where it is said: **only in Settings**, in the "Update" row under "Version", which the brief names. The row
  reads, for example, "Aktuell" / "Version 1.2.0 wird geladen" / "Version 1.2.0 ist bereit · Installieren".
  No dialog, no badge, no notification, no toast. A check that fails says nothing; a download that fails says
  "Update konnte nicht geladen werden" in the row. The final wording belongs to the copy pass and the design
  specification.
- Glossary: Update, Update manifest, update address, Version; string keys `update_*`; package
  `io.github.hazymorning.zuhause.update`. New class names: `UpdateManifest`, `UpdateDownload`, `UpdateInstall`,
  `UpdateInstallReceiver`, `UpdateState`. These need the glossary owner's approval of the suffixes.

## 6. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "The app checks an update manifest (the repository's releases if public, else a configurable address)" | Default address is the public releases endpoint; `-Pzuhause.updateAddress` points a build elsewhere, with the same JSON shape (2.1, 2.2) |
| "says so calmly" | One row in Settings changes its text. No interruption; silent failures for checks (5) |
| "downloads, verifies" | Resumable download; size, SHA-256 from GitHub's digest, archive package/versionCode/certificate, platform signature check (3) |
| "installs with as few confirmations as Android allows" | `USER_ACTION_NOT_REQUIRED` plus both permissions, committed when the app goes to the background: 0 taps on Android 12+ after the one-time toggle; 1 on Android 10–11, which has no API to avoid it (4.5) |
| "Settings: connection, sign out, version, update. Nothing else." | No new setting: the address is build time, there is no auto-update switch and no channel choice |
| "The app talks only to the user's Home Assistant and the update address." | Only the update address and the download URL it names, plus GitHub's own redirect target. Honest note: that is three host names for one address (2.3). No telemetry; the User-Agent carries only the app name and version |
| "Update: a higher version in a local manifest is noticed, downloaded, and installation begins." | Section 8, a scenario in the emulator run |
| "One signed release APK, downloadable on my phone. Preferred: a release on the repository" | Uses exactly that release and its one APK asset; `release.yml` needs no change |
| "minSdk 29, target current." | Session API exists on 29; `setRequireUserAction` guarded by `SDK_INT >= 31`; silent path depends on target 37 staying current |

## 7. Cost

- **Code.** About 350–450 lines in `:app/update`: manifest fetch and parse ~90, version compare ~30,
  download ~90, verification ~60, session and receiver ~90, state wiring ~40. Add the Settings row, which
  belongs to the Settings feature. Plus a Gradle `resValue` line, 2 permissions, 1 receiver and 1
  `domain-config`. The Python prototype that mirrors it is 200 lines.
- **Dependencies.** None new: OkHttp/okio and kotlinx.serialization are already in the APK.
- **Tests (brief §8).** The pure parts are where a silent error is costly: manifest parsing and refusals, the
  version comparison, the "size completes, not end of stream" rule. About 80 lines of JVM tests, mirroring
  prototype S2 and S7. Nothing else.
- **Release side.** Zero changes. Optional owner action: enable immutable releases.
- **Emulator run.** One scenario (~80 lines), a second build of the release APK with another address and
  `versionCode` (~1 min of CI), and a local release server (~100 lines, from the prototype).
- **Permissions shown to the user.** "Install unknown apps" appears in the app's settings page. This is the
  price of any self-updating sideloaded app.

## 8. End-to-end verification with a local manifest (acceptance 10)

In the emulator run (`emulator-run.yml`, `decisions/device-run.md` §2), API 37 `google_apis` image:

1. Build twice from the same commit:
   - **A**: `-Pzuhause.updateAddress=http://10.0.2.2:8300/repos/hazymorning/Eule/releases/latest`, version
     from `app/version.properties` (code N, name X);
   - **B**: the same address, with a copy of the version file raised to code N+1, name `<X with patch + 1>`
     (plain, so the tag rule accepts it).
   Both are signed with the run's key, as the emulator run already does.
2. Serve B with the prototype's `local_release.py`, moved into the emulator-run tooling. It serves the GitHub
   JSON at the same path with `digest` computed from B, and the asset behind a `302`, like github.com.
3. `adb install A`; `adb shell appops set io.github.hazymorning.zuhause REQUEST_INSTALL_PACKAGES allow` (the
   toggle a user flips once).
4. `UpdateScenario`: start the app; open Settings; wait until the update row reads ready, which proves
   "noticed" and "downloaded" and that verification passed. Screenshot. Tap "Install".
5. "Installation begins": the server log shows the APK fetched, and
   `adb shell dumpsys package io.github.hazymorning.zuhause` shows `versionCode=N+1` within 60 s. Restart the
   app and screenshot Settings with version X+1.
6. Variant without step 3: the tap yields `STATUS_PENDING_USER_ACTION`; the screenshot shows the system's
   unknown-sources screen. This is "installation begins" on a device without the grant, and it is what the
   handover lists under "check on a real phone".

Already done in the sandbox (`evidence/update-mechanism/option-1/scenarios.log`, rerun 2026-12-01): a local
server in the GitHub shape; S1 404 → up to date; S3 noticed, 302 followed, downloaded, digest verified,
archive check; S4 cut and resumed with `206`; S5 Range ignored, restarted; S6 tampered bytes refused and
deleted; S7 malformed manifests refused; S8 the real `api.github.com` endpoint for hazymorning/Eule → 404 →
up to date. The prototype does not exercise `PackageInstaller`: no emulator exists in the sandbox (brief §9).

Weakness of this verification: APK A differs from the published APK in one string resource (the address) and
the signature. The published APK cannot be pointed at a local server without rebuilding, because its update
host trusts system anchors only. That is deliberate (2.3), but it means acceptance 10 tests the same code,
not the same file.

## 9. How it fails

| Failure | Behaviour |
|---|---|
| No release yet (404), offline, DNS failure, 5xx | Treated as up to date; next check at next start after 12 h. Nothing shown |
| Rate limit: 60 unauthenticated requests per hour per IP (`403`/`429`) | Same as offline. At one check per 12 h per phone, only a shared IP with dozens of GitHub API users hits it |
| Manifest malformed, two APK assets, missing digest, prerelease, suffixed tag | Ignored as "no usable update" (S7). Note: an asset uploaded before 2025-06-03 may lack a digest; none exists here |
| Transfer cut | `.part` kept, resumed with Range on the next attempt (S4, S5) |
| Bytes differ from digest | Deleted, `Failed(NotVerified)`; next check tries once more |
| Wrong package, lower or equal `versionCode`, other certificate | `Failed(NotVerified)`, file deleted; no session created |
| Not enough space | `IOException` on write, or `STATUS_FAILURE_STORAGE` → `Failed(NoSpace)` |
| User declines the system dialog | `STATUS_FAILURE_ABORTED` → back to `Ready`; offered again only by the Settings row |
| `PENDING_USER_ACTION` while the app is in the background | `Confirm(version)` shown in Settings; no launch from the background |
| Release keystore lost and a new key used | Every installed copy refuses (`INCOMPATIBLE`); the archive check catches it first. Only reinstalling fixes it, as `device-run.md` warns |
| GitHub changes the JSON (renames `digest`) | Versioned API header `X-GitHub-Api-Version: 2026-03-10` pins the shape until GitHub retires that version (supported for 24 months after a newer version is released, per GitHub's API versions page) |

## 10. Weaknesses and risks, honestly

1. **Not truly zero confirmations everywhere.** Android 10–11 always show a dialog, and every device needs the
   one-time "Install unknown apps" toggle. No user-space app can avoid either. Only device owners, system
   apps or `INSTALL_PACKAGES` holders can.
2. **The process dies on install.** If the user taps "Install" in Settings, the app closes under their finger.
   The background-commit path avoids that for the silent case. For the confirmation case it is inherent.
3. **Three hosts for one "update address".** `api.github.com`, `github.com` (302) and
   `release-assets.githubusercontent.com`. A reader of the brief may count that as more than "the update
   address". The `asset.url` + `Accept: application/octet-stream` variant also redirects to the asset host, so
   it saves only `github.com`.
4. **Trust rests on GitHub and the signing key.** The digest proves "what the workflow uploaded", not "what
   the owner intended". A hijacked account could publish a release, but not one signed with the release key,
   unless the keystore draft is compromised too.
5. **`versionName` drives the check.** If a tag and the APK's `versionName`/`versionCode` disagree, the archive
   check refuses it, which is safe, but the Settings row would show "not verified" until the next release.
6. **Download only while the process lives.** No WorkManager means a long download on a slow network may need
   several app starts. At an expected 5–10 MB this is unlikely; WorkManager would add a dependency the brief
   asks to justify.
7. **Android developer verification.** From 2027, Google rolls out "globally for all apps on certified Android
   devices". It now applies to installs from participating stores in four countries. Unregistered developers'
   apps then need the "advanced flow" or a registered (limited distribution: up to 20 devices, no ID) account.
   This affects the first install and possibly updates on the owner's phone, whatever the update mechanism is.
   The handover should tell the owner to register the package before then.
8. **Archive `signingInfo` on all levels is unconfirmed** (3.2). The emulator run checks it on 37; 29–30 have no
   image in the run.

## 11. Alternatives considered inside this angle, and why not

- **`ACTION_INSTALL_PACKAGE` / `ACTION_VIEW` with a `FileProvider` URI.** Always shows a dialog, and gives no
  status callback; the session API is what the platform reference points installers to.
- **`DownloadManager`** (Signal's choice). It resumes and survives process death. But it runs the download in
  another process with its own network stack, outside the app's network security config. It also writes to
  storage the app must then hash anyway. OkHttp in the app keeps one HTTP stack and one trust config.
- **A separate `SHA256SUMS` asset or a signed manifest.** No added trust over `digest` (3.3); a signed
  manifest would need a second key to guard.
- **Polling or WorkManager periodic checks.** The brief says "No polling" (about Home Assistant), and a check on
  start is enough for an app opened daily.

## 12. Sources read (2026-11-30 and 2026-12-01)

- PackageInstaller.SessionParams (`setRequireUserAction`, its conditions table up to Android C / API 37,
  `setRequestUpdateOwnership`, `setPackageSource`):
  https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams
- PackageInstaller (`STATUS_PENDING_USER_ACTION` guidance, `EXTRA_STATUS`, statuses):
  https://developer.android.com/reference/android/content/pm/PackageInstaller and
  https://developer.android.com/reference/android/content/pm/PackageInstaller.Session
- PackageManager (`canRequestPackageInstalls`, `getPackageArchiveInfo`):
  https://developer.android.com/reference/android/content/pm/PackageManager
- Manifest.permission (`REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION`, API 31, normal):
  https://developer.android.com/reference/android/Manifest.permission
- AOSP `PackageInstallerSession.java` (user-action computation, lines 1052–1167; target-SDK check; silent
  update throttle) and `SilentUpdatePolicy.java` (30 s):
  https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/pm/
  (the permission line was re-fetched from `main` on 2026-12-01 and is identical)
- PendingIntent mutability: https://developer.android.com/reference/android/app/PendingIntent
- Background activity launch restrictions: https://developer.android.com/guide/components/activities/secure-bal
- APK signature schemes: https://source.android.com/docs/security/features/apksigning
- Network security config: https://developer.android.com/privacy-and-security/security-config
- Android developer verification, guides and FAQ: https://developer.android.com/developer-verification,
  https://developer.android.com/developer-verification/guides
- GitHub Releases REST API (latest release definition, unauthenticated access, `digest` and `immutable` in the
  schema): https://docs.github.com/en/rest/releases/releases; assets:
  https://docs.github.com/en/rest/releases/assets
- GitHub changelog "Releases now expose digests for release assets" (2025-06-03):
  https://github.blog/changelog/2025-06-03-releases-now-expose-digests-for-release-assets/
- GitHub rate limits (60/h unauthenticated): https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api;
  best practices (304s free only when authenticated; User-Agent required):
  https://docs.github.com/en/rest/using-the-rest-api/best-practices-for-using-the-rest-api;
  API versions: https://docs.github.com/en/rest/about-the-rest-api/api-versions
- GitHub immutable releases: https://docs.github.com/en/code-security/supply-chain-security/understanding-your-software-supply-chain/immutable-releases
- Signal for Android, website flavour (a mature self-updating APK):
  https://github.com/signalapp/Signal-Android, `app/src/main/java/org/thoughtcrime/securesms/apkupdate/`
  (`ApkUpdateInstaller.kt`, `ApkUpdatePackageInstallerReceiver.kt`, `ApkUpdateJob.kt`) and
  `app/src/website/AndroidManifest.xml` (both permissions, fetched 2026-12-01)
- Live probes (sandbox, 2026-11-30): `api.github.com/repos/hazymorning/Eule/releases/latest` → 404; a public
  release download → `302` to `release-assets.githubusercontent.com`, `206` with `Content-Range` on a Range
  request. A live release JSON with `digest` could not be fetched today: the sandbox proxy refuses other
  repositories. The field is taken from GitHub's schema and changelog.
- Product repository, read only: `.github/workflows/release.yml` (one APK asset `Zuhause-<versionName>.apk`, plain
  tags only), `app/version.properties`, `gradle/libs.versions.toml` (OkHttp 5.5.1, target 37, min 29).
