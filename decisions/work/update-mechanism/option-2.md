# Update mechanism, option 2: one manifest asset, streamed into a self-update session

Proposer 2 of 3, 2026-12-01. Angle: the smallest approach with the fewest moving parts and the least code that still meets every rule of the brief.
Evidence: `evidence/update-mechanism/option-2/` (`sources.txt` with the exact lines relied on as [S1] to [S16], `check.py` and `check.log` for the Python prototype, `github-redirect.log`, `aosp-lines.txt`, `update_manifest.example.json`). No Gradle was run. The Kotlin below has not been compiled. It is a sketch with exact API names, not tested code.

## 0. In one paragraph

The release workflow publishes a second asset next to the signed APK: `update_manifest.json`, four fields (`versionCode`, `versionName`, `apk`, `sha256`). The app holds one update address, a build constant. By default it is `https://github.com/hazymorning/Eule/releases/latest/download/update_manifest.json`, which GitHub redirects to the newest published, non-draft, non-prerelease release [S13, S14]. The app fetches it once per cold start and again when Settings opens. If `versionCode` is higher than its own, Settings says so in one calm line with one action. A tap streams the APK straight from OkHttp into a `PackageInstaller.Session`, hashing it on the way. On a mismatch the session is abandoned. On a match it is committed with `USER_ACTION_NOT_REQUIRED`. Android 12 and later install a self-update without any dialog once the user has allowed "Install unknown apps" for Zuhause [S1, S8]. Android 10 and 11 show the system's update dialog. No file is written by the app, nothing is persisted, and no service, worker, receiver in the manifest, notification or new library is added. The local scenario builds the emulator run's release APK with the address set to `http://10.0.2.2:8765/update_manifest.json`. The runner serves that file and the APK itself, with `versionCode` one higher.

## 1. What "smallest" means here, counted

| Part | This option | What it does without |
|---|---|---|
| Publishing | about 10 lines added to the `sign-and-publish` job: `sha256sum`, one `printf`, one more file on `gh release create` | GitHub API calls from the app, a hosted page, a second repository, a signed manifest |
| Discovery | one GET of a fixed URL, `versionCode` compared with `BuildConfig.VERSION_CODE` | `getPackageInfo`, semantic-version parsing, the GitHub REST API and its rate limit |
| Download | OkHttp body → `DigestInputStream` → `Session.openWrite` | a file in `cacheDir`, `DownloadManager`, a FileProvider, WorkManager, a foreground service |
| Verify | SHA-256 over the streamed bytes. The platform then checks the signing certificate and the package name | an in-app certificate pin, a manifest signature |
| Install | one session, `setRequireUserAction(USER_ACTION_NOT_REQUIRED)`, one status `PendingIntent` to a receiver registered in code for the duration of the call | a manifest `<receiver>`, `ACTION_INSTALL_PACKAGE` (deprecated route), `requestUserPreapproval` |
| State | one sealed value `Update` in `AppState`, in memory | a store, a file, a schedule |
| Permissions | `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION` (normal [S5]) | `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE*`, storage permissions |
| New dependencies | none: OkHttp and kotlinx.serialization are already chosen. `:app` adds `implementation(libs.okhttp)`, the same artifact `:ha-client` already pulls in, so the APK does not grow | – |
| Code, estimated | about 140 lines of Kotlin in `:app/update` plus the Settings row the design specifies; about 10 lines of workflow; one scenario of about 60 lines plus about 15 lines of workflow | – |

## 2. Mechanism

### 2.1 The update manifest

```json
{"versionCode":2,"versionName":"0.2.0","apk":"https://github.com/hazymorning/Eule/releases/download/v0.2.0/Zuhause-0.2.0.apk","sha256":"32b1…8922"}
```

- `versionCode` (Long) decides. `versionName` is only shown. `sha256` is 64 lowercase hex characters, checked by format before use.
- `apk` is resolved against the update address (`HttpUrl.resolve`). The workflow writes an absolute URL pinned to the tag. If it were relative to `latest/download/`, a release published between the manifest fetch and the APK fetch would deliver another APK, and the checksum would fail. The local scenario uses a relative name (`Zuhause.apk`), so the same format works on any host without knowing its address (prototype: both forms, `check.log`).
- Unknown keys are ignored (`Json { ignoreUnknownKeys = true }`), so the format can grow without breaking installed copies.
- One file name, `update_manifest.json`. It follows the glossary's file rule and names the glossary term "update manifest".

### 2.2 The update address

- A build constant: `buildFeatures { buildConfig = true }` (off by default [S15]) and `buildConfigField("String", "UPDATE_ADDRESS", …)` from the Gradle property `update.address`, which defaults to the GitHub URL above. It is three lines in `app/build.gradle.kts`.
- Why a build constant, not a field in Settings: "Settings: connection, sign out, version, update. Nothing else." An address field would be a fifth thing. The brief's "else a configurable address" applies only if the repository were private. It is public, so the default is the releases. Whoever builds from a private fork sets `-Pupdate.address=…`.
- GitHub's `latest` skips drafts and pre-releases [S14]. So the draft `release-keystore` and the suffixed gate and candidate builds, which are never published (decision "Release publishing policy"), are never offered as updates.

### 2.3 Publishing (release workflow, job `sign-and-publish`)

The build job adds one output, `code` (`sed -n 's/^versionCode=//p' app/version.properties`). In "Publish the release", before `gh release create`:

```bash
sha="$(sha256sum "$APK" | cut -d' ' -f1)"
url="https://github.com/$GITHUB_REPOSITORY/releases/download/v$NAME/$(basename "$APK")"
printf '{"versionCode":%s,"versionName":"%s","apk":"%s","sha256":"%s"}\n' "$CODE" "$NAME" "$url" "$sha" \
  > "$RUNNER_TEMP/update_manifest.json"
gh release create "v$NAME" … "$APK" "$RUNNER_TEMP/update_manifest.json"
```

No jq and no checkout are needed, so the job keeps running no repository code. The release is created with both assets in one call, so `latest` never points at a release without a manifest. (Within the call, GitHub may create the release before the uploads finish. The app treats a 404 then as "no information", section 4.)

### 2.4 Types (package `io.github.hazymorning.zuhause.update`)

```kotlin
@Serializable
internal data class UpdateManifest(val versionCode: Long, val versionName: String, val apk: String, val sha256: String)

sealed interface Update {                       // field AppState.update
    data object None : Update                   // up to date, or not known
    data class Available(val versionName: String) : Update
    data class AwaitingPermission(val versionName: String) : Update   // "Install unknown apps" is open
    data class Downloading(val versionName: String, val fraction: Float) : Update
    data class Installing(val versionName: String) : Update
    data class Failed(val versionName: String, val failure: UpdateFailure) : Update
}

enum class UpdateFailure { Unreachable, Mismatch, Storage, Declined, Rejected }
```

`Update` and `UpdateManifest` are glossary terms. `UpdateFailure` needs a glossary row before use (glossary rule "Adding a term"). A failed *check* is not shown: it stays `None`, because not knowing about an update is not an error the user can act on.

### 2.5 Check

`App` owns the verb, per the architecture decision (verbs on `App`, errors as fields of `AppState`):

```kotlin
suspend fun checkUpdate() {                                   // App: on cold start after the first frame, and when Settings opens
    val manifest = runCatching { fetchManifest(http, BuildConfig.UPDATE_ADDRESS.toHttpUrl()) }.getOrNull()
    if (manifest != null && manifest.versionCode > BuildConfig.VERSION_CODE) reduce { it.copy(update = Update.Available(manifest.versionName)) }
}

private suspend fun fetchManifest(http: OkHttpClient, address: HttpUrl): UpdateManifest = withContext(Dispatchers.IO) {
    http.newCall(Request.Builder().url(address).build()).execute().use { response ->
        if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
        json.decodeFromString<UpdateManifest>(response.body.string())
            .also { require(SHA256.matches(it.sha256)) }
    }
}
```

- Once per cold start, plus on opening Settings while not in progress. That is at most a few small requests a day, and never a schedule or a loop. OkHttp follows the two https redirects (github.com → release-assets.githubusercontent.com, `github-redirect.log`).
- The manifest held in `App` (not in `AppState`) carries `apk` and `sha256` for the install.

### 2.6 Download, verify, install

```kotlin
suspend fun installUpdate() {                                 // App: the Settings action
    val manifest = latestManifest ?: return
    if (!context.packageManager.canRequestPackageInstalls()) {   // [S6]
        reduce { it.copy(update = Update.AwaitingPermission(manifest.versionName)) }
        context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))            // [S7]
        return                                                   // App.start() resumes when the user comes back with permission
    }
    val installer = context.packageManager.packageInstaller
    installer.mySessions.forEach { installer.abandonSession(it.sessionId) }   // leftovers of a process killed mid-download
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
        setAppPackageName(context.packageName)                     // the install fails for any other package [S2]
        if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
    }
    val sessionId = installer.createSession(params)
    val outcome = withContext(Dispatchers.IO) {
        installer.openSession(sessionId).use { session ->
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                http.newCall(Request.Builder().url(apkUrl(manifest)).build()).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    val length = response.body.contentLength()
                    session.openWrite("base.apk", 0, length).use { out ->       // [S3]
                        DigestInputStream(response.body.byteStream(), digest).use { input ->
                            copyWithProgress(input, out, length) { fraction -> reduce { … Update.Downloading(manifest.versionName, fraction) } }
                        }
                        session.fsync(out)
                    }
                }
                if (hex(digest.digest()) != manifest.sha256) { session.abandon(); return@use UpdateFailure.Mismatch }
                reduce { it.copy(update = Update.Installing(manifest.versionName)) }
                commitAndAwait(session)                                   // null on success or hand-over to the user
            } catch (e: IOException) { session.abandon(); UpdateFailure.Unreachable }
        }
    }
    outcome?.let { failure -> reduce { it.copy(update = Update.Failed(manifest.versionName, failure)) } }
}
```

`commitAndAwait` registers a receiver in code for one action, `"$packageName.UPDATE_INSTALL"`, with `ContextCompat.registerReceiver(…, RECEIVER_NOT_EXPORTED)` [S11, S12]. It commits with `PendingIntent.getBroadcast(context, sessionId, Intent(action).setPackage(packageName), FLAG_MUTABLE or FLAG_UPDATE_CURRENT)`. The intent must be mutable from target 35 [S3], and a mutable intent must name a package from target 34 [S11]. It then suspends until the first status:

| `EXTRA_STATUS` | Action |
|---|---|
| `STATUS_PENDING_USER_ACTION` | Start `EXTRA_INTENT` (`IntentCompat.getParcelableExtra`) with `FLAG_ACTIVITY_NEW_TASK`. The user is in the app, having just tapped, which is the case [S4] allows. Keep waiting |
| `STATUS_SUCCESS` | Rarely seen: the system kills the app's process before the install completes [S2] |
| `STATUS_FAILURE_ABORTED` | `Declined` (the user cancelled the system dialog) |
| `STATUS_FAILURE_STORAGE` | `Storage` |
| `STATUS_FAILURE_INVALID`, `_CONFLICT`, `_INCOMPATIBLE`, `_BLOCKED`, `STATUS_FAILURE` | `Rejected`. The platform refused the APK: another signing certificate [S9], another package, or a policy |

`App.start()` (already called from the activity's `onStart` in the architecture decision) gets one line. If `update` is `AwaitingPermission` and `canRequestPackageInstalls()` is now true, it calls `installUpdate()` again. If the user came back without allowing it, the value returns to `Available`.

Manifest additions:

```xml
<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
<uses-permission android:name="android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION" />
```

### 2.7 What the user sees (wording and visuals belong to the design specification)

- Settings, version row: "Version 0.1.0". When `Available`, one more line in the same row: "Version 0.2.0 is available", with one action "Update". Keys: `settings_version`, `update_available`, `update_action`, `update_downloading`, `update_installing`, `update_failed_*`.
- While `Downloading`, the action becomes progress. While `Installing`, one line "Installing. Zuhause closes and reopens from your home screen." (the copy pass decides the wording).
- Failure: one line, kindly, and the action is offered again: "Couldn't download the update", "The download was damaged", "Android didn't install the update".
- Home shows nothing. "Says so calmly" is met by one line where the version lives. Whether a second, quieter cue belongs on Home (for example a dot on the Settings entry) is a design question and outside this mechanism. The state is ready for it.

## 3. Confirmations, by Android version

Counting every tap after the user decides to update:

| | First update ever | Every later update |
|---|---|---|
| Android 12 and later (API 31+) | "Update" in Settings; the switch "Allow from this source"; back | "Update" in Settings. No system dialog [S1, S8] |
| Android 10 and 11 (API 29, 30) | "Update"; the switch; back; the system's "Update" | "Update"; the system's "Update" |

Why this is the minimum Android allows a sideloaded app: silent installs need `INSTALL_PACKAGES` (system apps), device-owner status, or the self-update rule. The self-update rule needs REQUEST_INSTALL_PACKAGES to be *granted*. For a sideloaded app that is the user's switch, and no API grants it (AOSP L1157 [S8]). The self-update rule exists only from API 31 [S1]. The one tap in the app stays on purpose. The process is killed by the install [S2], so an install the user did not ask for would close the app under their finger. Section 6 has the variant without it.

The rule depends on the installer being the app itself ("Updating itself"), not on who installed the first copy. So a first install from the browser or Files does not matter (AOSP `isSelfUpdate = targetPackageUid == mInstallerUid`, L1105). Update-ownership enforcement applies only if the first installer asked for it with `ENFORCE_UPDATE_OWNERSHIP` [S1]. Browsers and file managers are not stores that do this, but it is unverified on a real phone (section 7).

## 4. How it fails

| Situation | Result |
|---|---|
| Offline, DNS failure, GitHub down, no release yet (404, as today) | Check: `None`, silent. Download: `Failed(Unreachable)`, session abandoned, action offered again |
| Manifest malformed, wrong types or bad hash format | `None` (prototype: `broken.json`) |
| Manifest from a later release than the APK, or an altered or truncated APK | `Failed(Mismatch)`, session abandoned before commit (prototype: `badhash.json`) |
| Truncated stream | OkHttp throws on a short body with a known Content-Length → `Unreachable`. If the length is unknown, the hash catches it |
| APK signed with another key, or another package | Platform refuses: `STATUS_FAILURE_CONFLICT` / `_INVALID` [S4, S9], or `setAppPackageName` [S2] → `Rejected` |
| Manifest claims a higher code, APK is lower | Android refuses the downgrade → `Rejected` |
| Manifest claims a higher code, APK is the same | Installs as a reinstall. Harmless, and used by the scenario |
| User declines the switch | Back in the app: `Available` again |
| User cancels the system dialog (API 29, 30) | `Failed(Declined)` |
| Process killed during the download (swipe away, low memory) | The session stays staged. The next `installUpdate` abandons it first |
| Two silent updates within 30 s | The platform falls back to a dialog (SilentUpdatePolicy, 30 s [S8]). Only in tests |
| Target-SDK floor rises beyond 37 in a future Android | The platform falls back to `STATUS_PENDING_USER_ACTION`: one dialog, still handled [S1] |
| Compromised GitHub account or release | Out of reach of any checksum from the same origin. The signing key still protects installed copies, because only an APK with the same certificate installs [S9]. The key lives in a draft release (decision device-run) |

## 5. How each quoted rule is met

| Rule | How |
|---|---|
| "checks an update manifest (the repository's releases if public, else a configurable address)" | `update_manifest.json` at `releases/latest/download/`. The address is a build property for a private fork or a test |
| "says so calmly" | One line in Settings' version row. Silence on check failures. No notification, no dialog, no badge invented here |
| "downloads, verifies, and installs" | Streamed into a session, SHA-256 compared before commit, then the platform's own certificate and package checks |
| "with as few confirmations as Android allows" | Section 3: on API 31+, one in-app tap per update plus the switch once in a lifetime. On API 29 and 30, the platform's dialog cannot be removed |
| "Settings: connection, sign out, version, update. Nothing else." | The version row carries the update. No address field, no toggle, no "check now" button: opening Settings checks |
| "The app talks only to the user's Home Assistant and the update address." | One fixed address. Its redirect target (release-assets.githubusercontent.com) is GitHub's delivery of that address. Weakness 3 |
| "Update: a higher version in a local manifest is noticed, downloaded, and installation begins." | Section 8 |
| "One signed release APK, downloadable on my phone. Preferred: a release on the repository" | Unchanged. The release gains one small JSON asset. The APK stays the one signed APK |
| "minSdk 29, target current." | Every API used exists at 29, except `setRequireUserAction` (31), which is guarded. Target 37 satisfies the self-update floor of every listed Android version [S1] |
| "No analytics … no third-party SDKs", "The release build does not log" | No SDK, no logging. The scenario reads the UI and `dumpsys`, never logcat lines from the app |
| "No polling" (stated for Home Assistant) | One check per cold start and per opening of Settings |

## 6. What it costs and what it leaves out

- **Code:** about 140 lines in `:app/update`, 2 permissions, 3 build lines, about 10 workflow lines, 1 scenario. No new module, dependency, store or Android component in the manifest.
- **Complexity:** two concurrency points. The first is a coroutine that suspends on one broadcast. The second is the resume after the permission screen, one line in `App.start()`.
- **Left out on purpose:**
  - automatic background installs. A variant would install on `App.stop()` when permission is granted, for zero taps on later updates, at the cost of an install the user did not trigger.
  - Release notes.
  - Resuming a partial download (`openWrite` offsets would allow it [S3]).
  - A signed manifest. Same origin as the APK, so it would add nothing the platform's certificate check does not already give.
  - `requestUserPreapproval` (API 34). It moves the dialog, it does not remove it.

## 7. Weaknesses, honestly

1. **The app vanishes after a silent update.** The system kills the process [S2], and the user lands on the launcher. There is no supported way for the new version to bring itself back. `ACTION_MY_PACKAGE_REPLACED` arrives in the background, and starting an activity from there is restricted. The copy warns before it happens. Check on a real phone how it feels.
2. **The first update needs a trip to system Settings.** Android's "Install unknown apps" switch cannot be skipped by any API. On some versions, changing that switch is reported to restart the app (unverified). The app then comes back at `Available`, and the user taps "Update" once more.
3. **"Only the update address" is read as "the update address and the hosts it redirects to".** GitHub's delivery moves from github.com to release-assets.githubusercontent.com (`github-redirect.log`). A stricter reading would need a self-hosted mirror and the configurable address.
4. **The local scenario's APK differs from the published APK** in one constant (the address) and in its signing key. The emulator run already builds and signs its own release APK (decision device-run, step 5), so the code path is the same and only the constant differs. The published APK's own address is checked once a release exists: Settings on the published APK shows "up to date" against GitHub.
5. **The scenario's "higher version" is a claim of the manifest.** The served APK is the same build, and Android reinstalls it. That satisfies "noticed, downloaded, and installation begins" literally and proves the install completes. A truly higher APK would need a second release build in the emulator run, which costs minutes per run.
6. **API 29 and 30 keep a dialog per update.** This is a platform limit, not a choice.
7. **Developer verification.** Google enforces developer verification on certified devices from 30 September 2026 in four countries and globally from 2027 [S16]. This changes installs of every sideloaded APK, ours included, and its interaction with self-updates is not documented. It affects every option equally. The owner may need a free limited-distribution registration (up to 50 devices) [S16]. This belongs in the handover.
8. **Unverified on a device so far:**
   - the receiver registered in code receiving the commit status;
   - the silent path on the API 37 emulator image;
   - the settings-resume flow.

   All three are in the scenario below. None has been run, because no Gradle build or emulator was used for this proposal.

## 8. End-to-end verification with a local manifest

In `emulator-run.yml` (about 15 lines):

1. Build the run's release APK with `-Pupdate.address=http://10.0.2.2:8765/update_manifest.json`. That is the existing `assembleRelease` with one more property, not an extra build. Cleartext to `10.0.2.2` must be allowed by the cleartext rule chosen in sign-in (local addresses only). 10.0.2.2 is a private address, so it is.
2. After signing with the run key: `mkdir update && cp <signed apk> update/Zuhause.apk`. Write `update_manifest.json` with `versionCode` = current + 1, `apk` = `Zuhause.apk` and the APK's SHA-256. Start `python3 -m http.server 8765 --directory update` in the background.

`UpdateScenario.tidy` in `:emulator-run`. There is no `grown` function, because the update does not depend on the instance (a deliberate exception to the "one function per instance" rule):

1. Install and sign in as every scenario does. Reset the permission with `appops set <package> REQUEST_INSTALL_PACKAGES default`. Record `lastUpdateTime` from `dumpsys package <package>`.
2. Open Settings. Wait for the `update_available` text with version name `current+1`. Screenshot. **Noticed.**
3. Tap "Update". Expect `com.android.settings` in the foreground. Screenshot. Flip the switch with UiAutomator and press back.
4. Expect progress, then the installing line. Screenshot. **Downloaded and verified:** the line appears only after the hash matched.
5. Expect the process to die and `lastUpdateTime` to change, while `firstInstallTime` stays the same. **Installation began and completed, silently, on API 37.** Relaunch and screenshot Settings.
6. Optional, costs about 20 lines of server: the runner serves a manifest with a wrong `sha256` on a second request. The app shows the "damaged" line and `lastUpdateTime` does not change.

Prototype done here (Python, `check.py`, `check.log`): the check and the hashed streaming download against a local `http.server`. Results: newer → verified 3 000 000 bytes; same version → up to date; wrong checksum → rejected before the "commit"; relative and absolute `apk`; broken JSON, 404 and connection refused → check failed. It proves the manifest format, the comparison and the hash rule. It does not prove any Android API.

## 9. Evidence

- `evidence/update-mechanism/option-2/sources.txt` [S1]–[S16]: Android reference (PackageInstaller, Session, SessionParams, Manifest.permission, PackageManager, Settings, PendingIntent, ContextCompat), Android 14 behaviour changes, AOSP `PackageInstallerSession.java` and `SilentUpdatePolicy.java` (main, read 2026-12-01), app signing, GitHub release docs, AGP BuildFeatures, developer verification.
- `github-redirect.log`: the two redirects of a `latest/download` URL.
- `check.py`, `check.log`, `update_manifest.example.json`: the prototype.
