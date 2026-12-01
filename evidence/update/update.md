# Update mechanism: build without screens (S1 to S6, S9, S10, S12 to S14)

Built 2026-12-01 on dev 13fff5b, faac1df, b8903f7 (`decisions/update-mechanism.md`; deviations in its "Amendments").

## What is on dev

| Part | Where |
|---|---|
| S1 types | `app/src/main/kotlin/…/update/`: `UpdateState.kt` (state and its pure reducers), `UpdatePhase.kt`, `InstallPath.kt`, `UpdateError.kt`, `UpdateManifest.kt` (manifest and `fetchManifest`), `UpdateFiles.kt` (update directory, download, S5 verification, staging), `Update.kt`, `UpdateReceiver.kt` |
| `App.update` | `val update: Update by lazy { Update(this, scope, isStarted) }`, touched as the first statement of `onCreate` after `super.onCreate()` (decisions.md "App core follow-ups"; architecture amendment 36). `App.kt` 269 lines, 10 functions |
| S2 address | `app/build.gradle.kts` (`zuhause.updateAddress`, default `https://github.com/hazymorning/Eule/releases/latest/download/update.json`) → manifest meta-data `io.github.hazymorning.zuhause.update.ADDRESS` |
| S9 | `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION`, `<receiver .update.UpdateReceiver exported=false>`, the meta-data; `domain-config` for `github.com` and `release-assets.githubusercontent.com` (https only, system anchors only); `implementation(libs.okhttp)` in `:app` (the OkHttp 5.5.1 `:ha-client` already ships) |
| S12 | `app/src/main/res/values/update.xml` (12 h, 30 s, 16384, 67108864) |
| S10 | `.github/workflows/release.yml`, "Publish the release": the S10 lines, then one `gh release create` with the APK and `update.json` |
| Verification tool | Since 44d227f out of the repository: `live-check/UpdateLiveCheck.kt`, `live-check/ArchiveReading.kt` (amendment 13). Copy into `app/src/testDebug/kotlin/…/live/` to run |
| S14 | No unit tests, as S14 says |

What S7 and S8 will read, and nothing more: `Update.state: StateFlow<UpdateState>` (`version`, `phase`), the verbs `download()`, `install()`, `leave()`, `acknowledge()`, `receive(status)`. `leave()`, `install()`, `download()` and `acknowledge()` have no caller until `LeaveEffect` (AppNavigation, a composable) and the Settings and Home entries exist.

## Verification

| What | Result |
|---|---|
| `flock /tmp/zuhause-gradle.lock ./gradlew check` at 13fff5b and at b8903f7 | passed (token check, Kotlin -Werror, detekt, Lint warnings-as-errors, unit tests) |
| `./gradlew :app:assembleRelease -Pzuhause.updateAddress=http://127.0.0.1:8765/update.json` | built, 2 266 533 bytes unsigned; `aapt2 dump xmltree` shows both permissions, the receiver `exported=false` and the meta-data with the given address |
| `./gradlew :app:liveCheck -Pupdate.served=/tmp/zuhause/update/served` | `LiveCheck` 2/2 (App with `update` touched first, both instances), `UpdateLiveCheck` 1/1, 25 outcomes, all as specified: `live-check.log` |
| actionlint 1.7.12 on dev b8903f7 | exit 0 |
| S10 lines run locally on a signed release APK | `release-step.log`: the manifest matches `sha256sum` and `stat`; a name mismatch and a `versionCode` not above the latest are refused |

### The end-to-end run (`live-check.log`)

Inputs, reproducible (S11.1 done locally, scratch only, never committed):
1. `assembleRelease -Pzuhause.updateAddress=http://127.0.0.1:8765/update.json` on dev (versionCode 1, `0.1.0-gate0`).
2. The same in a detached scratch worktree with `app/version.properties` raised to versionCode 2, `0.1.0-gate0-next` (the worktree was removed; the checkout's `version.properties` was never changed).
3. Both signed with a throwaway key `release`, the next APK also with a second key `other`; a manifest-only APK of `org.example.other`, versionCode 2, built with `aapt2 link` and signed with `release`. All under `/tmp/zuhause/update/apks/`.
4. `serve.sh` writes `update.json` with the S10 jq expression (apk relative, as S11.1 says) and one variant per failure into `/tmp/zuhause/update/served/`.
5. `flock /tmp/zuhause-gradle.lock ./gradlew :app:liveCheck --tests '*UpdateLiveCheck' -Pupdate.served=/tmp/zuhause/update/served`.

`UpdateLiveCheck` serves that directory on 127.0.0.1:8765 (the port S11.3 uses) from the JDK's HTTP server, installs this app (Robolectric, SDK 37) as versionCode 1 signed like the next APK, and builds a fresh `Update` per step on the files the last one left. It covers a valid update, a wrong hash, a size one byte too small and too large, a wrong package, an older version, a wrong signer, an archive of another version, no release (404), an absolute apk address, an apk of another scheme, a malformed and an oversized manifest, an unreachable address (with and without a ready update file), the process start with and without the allow, a metered network with the "Download" tap, the start of the new version, and the statuses PENDING_USER_ACTION, ABORTED and BLOCKED as the receiver hands them over.

Limits of the run:
- Robolectric parses no APK (`getPackageArchiveInfo` returns null; probed). `ArchiveReading` reads the archive with the SDK's `aapt2 dump badging` and `apksigner verify --print-certs-pem` and answers `hasSigningCertificate` from the installed package's signers. The decisions are `Update`'s; the parsing is the build tools', not the platform's.
- No session is committed: Robolectric answers a commit at once through `UpdateReceiver`, which needs `App`. Staging runs (`sessions 1` on every ready step). The commit, the platform's certificate match, the replace and `Installed` after a real swap are S11.3 on the emulator.
- Robolectric's default network is metered (TYPE_MOBILE); the run sets Wi-Fi first.

## Official sources read (2026-12-01)

- `PackageInstaller.SessionParams#setRequireUserAction`: unchanged from the decision; the floor is "VANILLA_ICE_CREAM or higher on Android C (CINNAMON_BUN)", the installer "Updating itself", and it "declares the UPDATE_PACKAGES_WITHOUT_USER_ACTION permission". `setPackageSource` (33), `setInstallReason` (26), `setOriginatingUri`, `setSize`, `setAppPackageName` (21) unchanged; `setAutoInstallDependenciesEnabled` deprecated in 37 (not used). https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams
- `PackageInstaller`: `STATUS_PENDING_USER_ACTION` (-1) "You may choose to immediately launch the intent if the user is actively using your app"; `STATUS_FAILURE_BLOCKED` (2) "a package verifier may have blocked the operation"; `getSessionInfo` "null if the session does not exist"; `PACKAGE_SOURCE_DOWNLOADED_FILE` (33). `EXTRA_DEVELOPER_VERIFICATION_FAILURE_REASON`, "Added in version 36.1": "For all installers targeting higher than API 36 … Otherwise, the install will receive the STATUS_FAILURE_ABORTED status code along with this reason code" (amendment 4). https://developer.android.com/reference/android/content/pm/PackageInstaller
- `Manifest.permission`: `REQUEST_INSTALL_PACKAGES` "Added in API level 23 … Protection level: signature" (the grant is the user's "Install unknown apps" switch, `canRequestPackageInstalls`); `UPDATE_PACKAGES_WITHOUT_USER_ACTION` "Added in API level 31 … Protection level: normal". https://developer.android.com/reference/android/Manifest.permission
- `PackageManager`: `getPackageArchiveInfo(String, int)` (1, not deprecated; "If the package could not be parsed, returns null"), `hasSigningCertificate(String, byte[], int)` (28), `canRequestPackageInstalls` (26). https://developer.android.com/reference/android/content/pm/PackageManager
- `SigningInfo`: `getSigningCertificateHistory`, `hasMultipleSigners` (28). https://developer.android.com/reference/android/content/pm/SigningInfo
- `ConnectivityManager#isActiveNetworkMetered` (16). https://developer.android.com/reference/android/net/ConnectivityManager
- Network security configuration: "if multiple domain-config elements cover a destination, the configuration with the most specific (longest) matching domain rule is used"; "values not set in a domain-config are taken … from the base-config"; `includeSubdomains` "Otherwise, the rule only applies to exact matches"; "Starting with Android 17 (API level 37), certificate transparency is enabled by default"; a `user` anchor disables CT for its config, so the update's `domain-config` keeps it. https://developer.android.com/privacy-and-security/security-config
- GitHub REST, Get the latest release: "the most recent non-prerelease, non-draft release, sorted by the created_at attribute … the date of the commit used for the release"; `make_latest` "Defaults to true for newly published releases". https://docs.github.com/en/rest/releases/releases#get-the-latest-release
- Live probes: `https://github.com/hazymorning/Eule/releases/latest/download/update.json` answers 404 (no release); a public release asset still redirects `github.com` → `release-assets.githubusercontent.com` (302, then 200).
- Robolectric 4.18.1 sources (`shadows-framework-4.18.1-sources.jar`, Maven Central): `ShadowPackageManager.getPackageArchiveInfo` falls back to the framework parser, which returns null in the sandbox; `ShadowConnectivityManager.isActiveNetworkMetered` is `activeNetworkInfo.getType() == TYPE_MOBILE`.

## What S11 still needs for acceptance

1. **After the phase 1 gate and the app shell:** the Settings rows (S7: `update_status_ready_allow` with "Allow", `update_status_ready_on_leave`, `update_status_installed`), the update notice (S8) and `LeaveEffect` in `AppNavigation` (S6). `UpdateScenario` taps and waits on those, and without `LeaveEffect` nothing commits on Home.
2. **`emulator-run.yml` (S11.1, S11.2):** build the run's APK with `-Pzuhause.updateAddress=http://10.0.2.2:8765/update.json`; raise `versionCode`/append `-next` in the CI checkout only, build again, sign both with the run's key into `$RUNNER_TEMP/update/`, write `update.json` with the jq lines of S10 (`apk` relative), restore `version.properties`; add `-e notClass …UpdateScenario` to the main `am instrument`. `serve.sh` here does the same locally.
3. **`UpdateScenario` (S11.3)** in `:emulator-run`, its own `am instrument` after `python3 -m http.server 8765 --directory "$RUNNER_TEMP/update" &`. On API 37 the app reaches 10.0.2.2 only with `ACCESS_LOCAL_NETWORK` granted (state.md, device run): the workflow must grant it to the app package before the scenario, or the check ends `Unreachable`.
4. **S11.4, once, after the first published release** (a plain MAJOR.MINOR.PATCH `versionName`): `curl -sSL https://github.com/hazymorning/Eule/releases/latest/download/update.json` gives that release's `versionCode`, and its `sha256` equals `sha256sum` of the downloaded `Zuhause-<versionName>.apk`. This is also the first run of the S10 `latest` guard against GitHub.
5. **S11.5 on a real phone:** lock and unlock with an update ready; Home and reopen; back out (R8); the first update without the grant; Android 10 or 11 if at hand.

## Notes for the lead

- The release workflow runs on a push that changes `release.yml`. Pushing dev with b8903f7 starts one release run: it builds, signs and uploads `0.1.0-gate0` as an artifact and publishes nothing (suffixed `versionName`). The new lines run only in the publishing branch.
- A curl connection failure in the `latest` guard ends the step through `bash -e` with curl's exit code, not the `::error::` line; it still publishes nothing.

## Review fixes (2026-12-01, dev a31c1a7, f46ed9e, c420463, 44d227f; amendments 9 to 13)

`flock /tmp/zuhause-gradle.lock ./gradlew :app:liveCheck` with both live-check files copied in, on the fixes: `UpdateLiveCheck` 1/1, 29 outcomes as specified (`live-check/update.log`), `LiveCheck` tidy and grown passed (`live-check/app-live-check.log`). New steps: room for the update file only (`Failed(NoSpace)`, nothing downloaded), and a status that wakes a fresh process before its update directory is read (`PENDING_USER_ACTION` gives `Ready`/`SystemDialog` with the notice due; `BLOCKED` deletes the file). The same check on the update code of b8903f7 fails at the first woken step (`live-check/before-fix.log`: still `Silent`, no notice). Not covered: abandoning the session that sent a status, and a failed commit (Robolectric commits nothing); `getAllocatableBytes` on a real phone (the live check stands in `StorageRoom`). Both go to S11.5 "check on a real phone".
