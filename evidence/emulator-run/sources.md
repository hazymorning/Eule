# Sources read for the emulator run and the release route (2026-11-30)

Every fact the workflows and the test module rely on, with where it was read. Artifacts were
downloaded into `/tmp/zuhause/emulator-run/` and read there; nothing was taken from memory.

## Macrobenchmark and the baseline profile plugin (Google Maven, 1.5.0)

- `https://dl.google.com/dl/android/maven2/androidx/benchmark/benchmark-macro/1.5.0/benchmark-macro-1.5.0-sources.jar`
  - `Macrobenchmark.kt` `checkErrors`: `NOT-PROFILEABLE` is raised only when
    `DeviceInfo.profileableEnforced && Build.VERSION.SDK_INT in 29..30` ("app trace tag no longer requires
    profileable on API 31"). So the shipped, non-profileable release APK can be measured on API 37.
  - `MacrobenchmarkScope` is public with a public constructor `(packageName, launchWithClearTask)` and extends
    `UiAutomatorTestScope` (used for the unmeasured recorded pass).
  - `CompilationMode.DEFAULT = Partial(BaselineProfileMode.UseIfAvailable, warmupIterations = 0)`.
  - Each run starts with `scope.killProcess()`; app data is never cleared (relevant for the sign-in plan).
  - `FrameTimingMetric` emits `frameDurationCpuMs`, `frameOverrunMs` (API 31+) and `frameCount`;
    `StartupTimingMetric` emits `timeToInitialDisplayMs`.
- `benchmark-common-1.5.0-sources.jar`
  - `Arguments.kt`: prefix `androidx.benchmark.`; `enabledRules`, `suppressErrors`, `skipBenchmarksOnEmulator`;
    `additionalTestOutputDir` read without prefix.
  - `DeviceInfo.kt`: `EMULATOR` error (suppressible), `profileableEnforced = !eng && !userdebug`.
  - `Outputs.kt` (`@RestrictTo`): output directory is `additionalTestOutputDir`, else the target context's
    media directory, "the directory that the shell has access to".
  - `ResultWriter.kt`: results file `<package>-benchmarkData.json`. `json/BenchmarkData.kt`: `benchmarks[]` with
    `metrics.<name>.{minimum,maximum,median,runs}` and `sampledMetrics.<name>.{P50,P90,P95,P99,runs}`.
  - `benchmark-common-1.5.0.aar` manifest and `res/xml/network_security_config.xml`: the library sets
    `application@networkSecurityConfig` and allows cleartext to `localhost` only. Our module overrides the resource
    by name instead of setting the attribute (the merger rejected a second attribute).
- `benchmark-macro-junit4-1.5.0-sources.jar`: `MacrobenchmarkRule.measureRepeated(...)`,
  `BaselineProfileRule.collect(packageName, maxIterations = 15, stableIterations = 3, ..., includeInStartupProfile)`;
  both rules `assumeTrue` their rule type in `enabledRules`.
- `benchmark-baseline-profile-gradle-plugin-1.5.0-sources.jar`
  - `BaselineProfileAppTargetPlugin`: creates `nonMinifiedRelease` (no R8) and `benchmarkRelease` (R8 as release),
    both `isProfileable = true`, `isDebuggable = false`, debug signing config when release has none.
  - `BaselineProfileProducerPlugin`: sets `android.experimental.self-instrumenting`, passes `enabledRules` per
    variant and `targetPackageName`.
  - `BaselineProfileProducerExtension`: `useConnectedDevices = true`, `skipBenchmarksOnEmulator = true` by default.
- `uiautomator-2.4.1-sources.jar`: `UiDevice.takeScreenshot(File): boolean`; `UiAutomatorTestScope.device`.

## GitHub Actions

- Tags and commits via `git ls-remote` and a depth-1 fetch of each pinned commit (all lightweight tags):
  - `actions/checkout` v7.0.1 = `3d3c42e5aac5ba805825da76410c181273ba90b1` (2026-07-17), node24
  - `actions/setup-java` v6.3.0 = `d1374f8ac74474200d16ef8ecee22c7ae7a51880` (2026-11-13), node24
  - `actions/upload-artifact` v7.0.2 = `cf430e030ddbb5b0abf93d22962f4752f3646cd9` (2026-10-07), node24
  - newest tags at reading time; no newer v7/v6/v7 tag exists.
  - `actions/download-artifact` v8.0.2 = `9000827ccba6bdab643e8b6fd33ac0654aef8333` (2026-10-07), node24, newest
    tag on 2026-11-30 (read for the release job split). `action.yml`: `github-token` has no default and is needed
    only for another run or repository; `digest-mismatch` defaults to `error`.
  - `actions/setup-java` `action.yml` at the pinned commit: input `token` defaults to `github.token` on github.com.
    That is why the release signing job takes the image's JDK instead.
- `actions/runner-images` `images/ubuntu/Ubuntu2604-Readme.md` (image 20261122.9.1), Java table: 11, 17, 21
  (`JAVA_HOME_21_X64`, 21.0.13+2) and 25.0.5+2 marked default.
- https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/control-workflow-concurrency
  (2026-11-30): at most one run pending per group by default ("canceled and replaced"); `queue: max` allows up to
  100. actionlint 1.7.12 rejects `queue` (`actionlint.log`).
- apksigner 37.0.0 on Temurin 25.0.5.1+2 (from api.adoptium.net, for the simulation only): signs, and prints
  "A restricted method in java.lang.System has been called ... by org.conscrypt.NativeLibraryUtil ... will be
  blocked in a future release".
- `actions/setup-java` at that commit: `action.yml` (`cache`, `cache-read-only` default false) and `src/cache.ts`
  (Gradle key from `**/*.gradle*`, `**/gradle.properties`, `**/gradle-wrapper.properties`, `gradle/*.versions.toml`,
  `**/versions.properties`; wrapper cached separately). The version file is named `version.properties` so a
  version change does not rotate the Gradle cache.
- `actions/runner-images` main: `README.md` maps `ubuntu-latest` to Ubuntu 26.04;
  `images/ubuntu/Ubuntu2604-Readme.md` (image 20261122.9.1): JDK 21.0.13 (`JAVA_HOME_21_X64`), Docker 29.4.2,
  Python 3.14.4, jq 1.8.1, gh 2.105.0, cmdline-tools 20.0, build-tools 37.0.0 and 36.0.0, platform-tools 37.0.3,
  platform android-37.2 rev 2, no emulator and no system image preinstalled.
- The lead's probe run 46335363906 (job 141574365169, read with `get_job_logs`): image `ubuntu-26.04`
  20261122.9.1, `/dev/kvm` present as `crw-rw---- root kvm` (hence the udev rule), 4 CPUs, 15 GB RAM,
  `GITHUB_TOKEN Permissions: Contents: write`, `Cache mode: write` on the non-default branch, orphan processes
  cleaned only at job end.
- KVM udev rule: https://github.blog/changelog/2024-04-02-github-actions-hardware-accelerated-android-virtualization-now-available/
  and the README of reactivecircus/android-emulator-runner v2.38.0 (`evidence/toolchain/versions.md`).
- `cli/cli` tag v2.105.0 (`e1219499a578b69e3437adaa31cd60614e23c802`):
  - `pkg/cmd/release/shared/fetch.go`: `FetchRelease` finds "a draft release by its pending tag name";
    `ErrReleaseNotFound = "release not found"`.
  - `pkg/cmd/release/create/create.go`: with assets and no `--draft`, the release is created as a draft, assets
    are uploaded, then it is published; on failure the draft is deleted.
  - `pkg/cmd/api/api.go`: errors print `gh: <message> (HTTP <status>)`.
- Draft visibility, read on https://docs.github.com/en/rest/releases/releases?apiVersion=2022-11-28: "Only users
  with push access will receive listings for draft releases". A `GITHUB_TOKEN` with `contents: write` has push
  access.
- Key validity, read on https://developer.android.com/studio/publish/app-signing: "Your key should be valid for at
  least 25 years". The release key gets 10 000 days (27 years).
- actionlint: `rhysd/actionlint:1.7.12` (newest tag, `914e7df21a07ef503a81201c76d2b11c789d3fca`), image digest
  `sha256:b1934ee5f1c509618f2508e6eb47ee0d3520686341fec936f3b79331f9315667`, bundles shellcheck 0.11.0. Its
  runner-label list (`rule_runner_label.go`, also on main 011a6d1) has no `ubuntu-26.04`, so the workflows use
  `ubuntu-latest`.

## Android SDK

- `https://dl.google.com/android/repository/sys-img/google_apis/sys-img2-5.xml`: newest stable `google_apis`
  x86_64 images: `android-37.0` rev 8 (4 KB pages), `android-37.1`/`37.2` only as `google_apis_ps16k`. Chosen:
  `system-images;android-37.0;google_apis;x86_64`.
- `sdklib.core.jar` (`com/android/sdklib/devices/devices.xml`, cmdline-tools 23.0 here): hardware profile
  `pixel_7` exists (it predates cmdline-tools 20.0 on the runner).
- `apksigner` and `zipalign` 37.0.0, run here on the real release APK: unsigned APK passes `zipalign -c -P 16 4`,
  signing keeps it aligned, minSdk 29 gives the v3 scheme, `--v4-signing-enabled false` drops the `.idsig` file.
  Certificate line: `V3.0 Signer: certificate SHA-256 digest: <hex>`.
