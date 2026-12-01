# First emulator runs on GitHub (2026-11-30 to 2026-12-01)

The first emulator run that worked end to end is run **46619004424** (job 142543480061) on `dev` at `c7fcd90`,
version `0.1.0-gate0`. It booted the emulator, reached both instances from it, ran `ColdStartScenario.tidy` and
`.grown` against the release APK (`OK (3 tests)`; the generator's test is skipped by `enabledRules=Macrobenchmark`),
printed the frame statistics, generated the startup profile and uploaded both artifacts. Screenshots of that run
are next to this note.

## Frame statistics (run 46619004424, release APK with the startup profile)

| Scenario | First frame, median ms | Frame CPU time P50 / P90 / P99 ms | Frames over deadline |
|---|---|---|---|
| ColdStartScenario.tidy | 975.6 | 128.7 / 145.8 / 154.8 | 5 of 5 |
| ColdStartScenario.grown | 988.5 | 97.6 / 111.8 / 113.7 | 5 of 5 |

- Time to first frame per iteration, ms: tidy 1072.8, 970.8, 1069.0, 916.4, 975.6; grown 986.0, 970.1, 1071.3,
  1085.6, 988.5.
- Today's app draws one frame per cold start (`frameCount` 1 in every iteration), so "5 of 5" means the single
  first frame missed its deadline in each of the five iterations. It shows the empty Home: no sign-in exists yet,
  so no home name is expected.
- Same scenarios before the startup profile was in the APK: run 46615159840 at `94e1922`: tidy 1832.5 ms,
  194.9 / 303.4 / 328.4 ms; grown 1491.2 ms, 165.6 / 230 / 240.2 ms; 5 of 5 each. Run 46617694524 at `77c3b61`
  (profile in): tidy 1205.3 ms, 118.5 / 172.1 / 199.5; grown 1180.3 ms, 143.2 / 160.1 / 168.7. These are
  swiftshader numbers on a shared 4-CPU runner and vary from run to run; real performance stays a phone check.

## Times (run 46619004424)

Job 09:41:26 to 09:48:05 UTC, 6 min 39 s. Steps: set-up and checkout 16 s, KVM 1 s, install the emulator and
system image and start it 61 s, tidy and grown instances 90 s, Gradle build 56 s, signing 1 s, wait for the
emulator 1 s, scenarios 69 s, collect 0 s, startup profile generator 98 s, uploads 3 s.

The emulator boots while the instances start and Gradle builds: it booted 147 s after its start (other runs:
154 s, 169 s, 147 s), so the wait step finds it ready.

## Environment as the runs report it

- Runner image `ubuntu-26.04` 20261122.9.1, 4 CPUs, 15983 MB RAM, 3 GB swap, 76 GB free on `/`.
- `/dev/kvm` `crw-rw-rw- root kvm` after the udev rule; `emulator -accel-check`: "KVM (version 12) is installed
  and usable."
- Emulator 37.3.10 (build 16970787), system image `android-37.0;google_apis;x86_64` revision 7 (cmdline-tools 20.0
  on the runner installs 7; cmdline-tools 23.0 here lists 8). Fingerprint
  `google/sdk_gphone64_x86_64/emu64xa:17/CE2A.260420.051.A3/16571990:userdebug/dev-keys`.
- Guest networks: Wi-Fi (netsim, `10.0.2.16`, default network, validated) and `eth0` (`10.0.2.15`, mobile data).
  The test app reached the instances at `10.0.2.2` over Wi-Fi once it held `ACCESS_LOCAL_NETWORK`.

## Artifacts (run 46619004424)

- `emulator-run`, 14.4 MB: `scenarios/ColdStartScenario_{tidy,grown}.png` and `.mp4` (540x1200, 37 frames,
  2.1 s and 3.4 s: launcher, launch, splash, empty Home), five Perfetto traces per scenario,
  `scenarios/io.github.hazymorning.zuhause.emulatorrun-benchmarkData.json`, `scenarios.txt`, `packages.txt`
  (263 packages), `logcat.txt`, `logcat-buffer.txt`, `emulator.log`.
- `startup-profile`, 113 KB: `baseline-prof.txt` and `startup-prof.txt`, 6630 rules each, 38 of them in the app's
  own classes. The files from run 46615159840 are committed on `dev` as `04f4b0b Add startup profile`; run
  46619004424 generated identical files, so nothing needs replacing. The merged release profile has 9613 lines.

## Browser for the sign-in (decision, section 3)

`packages.txt` lists `com.android.chrome`, `com.google.android.webview`, `com.google.android.gms` and
`com.android.vending`. The `google_apis` 37.0 image therefore has Chrome, which serves Custom Tabs; no Play Store
image or extra browser APK is needed. Not yet tried: whether Chrome's first-run screens appear in a Custom Tab on
this fresh image and need to be driven or turned off.

## What went wrong, run by run

| Run | Commit | Result | Cause and fix |
|---|---|---|---|
| 46363109802 | `db3e1c6` | Wait step failed after 10 min; "Collect" then hung until the server ended the cancelled run; no log, no artifacts | The emulator never started (cause found in the next run). `adb logcat -d` waits without end when no device is attached, and an `if: always()` step keeps running after a cancel. Fixed in `a989257`: every adb call bounded, step timeouts, early exit when the emulator process is gone, and a state report (adb, boot properties, logcat, memory, disk, dmesg, `emulator.log`) printed into the job log |
| 46611641535 | `60368b6` | Emulator exited 101 s after its start | `emulator.log`: "Unknown AVD name [run] ... HOME is defined but there is no file run.ini in $HOME/.android/avd". avdmanager uses `$XDG_CONFIG_HOME/.android` when that folder exists (lookup order in cmdline-tools' `AbstractAndroidLocations`), and the image sets `XDG_CONFIG_HOME=$HOME/.config`; the emulator never looks there. Fixed in `1b8596f`: `ANDROID_AVD_HOME=$HOME/.android/avd`, which both read first. Collect took exactly its 60 s bound here, which confirms the logcat wait |
| 46612797298 | `1b8596f` | Booted in 147 s; both scenarios failed: `SocketTimeoutException` connecting from `10.0.2.16` to `10.0.2.2:8123` and `:8124`. The generator succeeded | Android 17 local network protection: an app that targets API 37 is blocked from local network addresses until it holds the runtime permission `ACCESS_LOCAL_NETWORK`, and blocked TCP connections time out. Fixed in `94e1922`: the test APK declares it, the workflow grants it after install |
| 46615159840 | `94e1922` | First green run | The recordings held only 3 and 6 launcher frames: screenrecord leaves its encode loop on SIGINT without draining, and its software encoder fell behind at 1080x2400 and 20 Mbps while the app started. Fixed in `efb8888`: half the display size, 4 Mbps, recording runs 3 s past the path. Also `77c3b61`: `-no-metrics`, because the emulator warns that a later version will block on a metrics prompt and sdkmanager always installs the latest |
| 46617694524 | `77c3b61` | Scenarios and recordings fine; generator failed | Maven Central answered 429 while Gradle resolved the test platform's libraries (`com.android.tools.utp:gradle-work-action` 32.5.3), which the restored Gradle cache lacks. Fixed in `c7fcd90`: one retry after 60 s |
| 46619004424 | `c7fcd90` | Green, generator on its first attempt | Evidence above |

Also in `a989257`/`60368b6`: the adb server starts before the emulator, `udevadm settle` after the KVM rule,
`emulator -accel-check` fails the step without KVM, and the startup profile generator runs (and its profile is
uploaded) even when a scenario failed, results being pulled before the generator's connected test uninstalls the
test APK.

## Open points

- **The app needs `ACCESS_LOCAL_NETWORK`.** Zuhause targets API 37 and talks to Home Assistant on the local
  network, so it must declare the permission and request it at runtime (NEARBY_DEVICES group), or connections time
  out silently. This affects sign-in and connection (phase 3). The emulator run will then grant it to the app
  package too (`pm grant io.github.hazymorning.zuhause android.permission.ACCESS_LOCAL_NETWORK`).
- The commit `60368b6 Run startup profile generator after a failed scenario` uses a verb outside the glossary's
  commit verbs; it is pushed, so it stays.
- The setup-java Gradle cache is saved only under a new key, so every emulator run downloads the test platform's
  libraries from Maven Central; the retry covers a short 429, not a long outage.
- The re-run through the API (`POST /actions/runs/<id>/rerun`) for the second clean acceptance run is still
  untried.

## Sources

- https://developer.android.com/privacy-and-security/local-network-permission (Android 17 enforcement; "TCP
  Connections will typically result in a timeout error")
- https://developer.android.com/studio/run/emulator-networking-address (10.0.2.2 host loopback alias; 10.0.2.15
  Ethernet, 10.0.2.16 Wi-Fi)
- https://developer.android.com/studio/run/emulator-commandline and `emulator -help` of 37.3.10 (`-no-window`,
  `-no-audio`, `-no-boot-anim`, `-no-snapshot`, `-no-metrics`, `-gpu`, `-memory`, `-port`, `-accel-check`)
- https://developer.android.com/studio/run/emulator-troubleshooting (at least 5 GB free disk)
- https://raw.githubusercontent.com/actions/runner-images/main/images/ubuntu/scripts/build/configure-environment.sh
  (`XDG_CONFIG_HOME` set to `$HOME/.config`)
- cmdline-tools 23.0 `lib/common/tools.common.jar`, `com/android/prefs/AbstractAndroidLocations.class` (javap):
  user folder from `ANDROID_USER_HOME`/`ANDROID_PREFS_ROOT`/`ANDROID_SDK_HOME`, then `TEST_TMPDIR`, then
  `$XDG_CONFIG_HOME/.android` if it exists, then `$HOME/.android`; AVDs in `ANDROID_AVD_HOME`, else `<that>/avd`
- https://android.googlesource.com/platform/frameworks/av/+/refs/heads/main/cmds/screenrecord/screenrecord.cpp
  (`while (!gStopRequested)` encode loop, 20 Mbps default, only the default size rounded to even)
- https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/main/client/transport_emulator.cpp
  (the adb server scans emulator ports when it starts)
- https://android.googlesource.com/platform/tools/netsim/+/refs/heads/main/rust/libslirp-rs/src/libslirp_config.rs
  (netsim's Wi-Fi NAT: host 10.0.2.2, `disable_host_loopback: false`)
- https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-cancellation (`always()` steps keep
  running after a cancel; forced termination after 5 minutes)
- https://github.com/ReactiveCircus/android-emulator-runner v2.38.0 `src/sdk-installer.ts` (exports
  `ANDROID_AVD_HOME` the same way) and README (udev rule, default emulator options)
