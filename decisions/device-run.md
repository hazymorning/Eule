# Emulator run and release route

Written 2026-11-30. "Emulator run" is the glossary's word for the brief's "device run".
Code on `dev`: seven commits `ca3c0ac`..`e9639ce`, not pushed. Evidence: `evidence/emulator-run/`.

| Commit | What |
|---|---|
| `ca3c0ac` Move version to its own file | `app/version.properties` holds `versionCode` and `versionName`; `app/build.gradle.kts` reads it |
| `4638f88` Add emulator-run module with cold start scenario | `:emulator-run` (`com.android.test`) |
| `082ec3e` Add startup profile generator to app build | `baselineProfile(project(":emulator-run"))` in `:app` |
| `cdb8454` Add check workflow | `.github/workflows/check.yml` |
| `4063dff` Add emulator run workflow | `.github/workflows/emulator-run.yml` |
| `7783295` Add release workflow | `.github/workflows/release.yml` |
| `e9639ce` Add installed packages to emulator run results | `packages.txt` in the results (answers the browser question in section 3) |

## 1. How to start an emulator run and a release

Everything starts with a push to `dev`. There is no other trigger.

| Workflow | Starts on a push to `dev` that changes | Does |
|---|---|---|
| Check (`check.yml`) | anything outside `home-assistant-instances/` | `./gradlew check :app:assembleRelease` |
| Emulator run (`emulator-run.yml`) | `app/version.properties` or the workflow file | both instances, emulator, release APK, scenarios, startup profile, artifacts |
| Release (`release.yml`) | `app/version.properties` or the workflow file | check, release APK signed with the release keystore, GitHub release `v<versionName>` if none is published |

**At a phase gate or for an acceptance candidate:**

1. Edit `app/version.properties`: `versionCode` + 1, a new `versionName`. A name with a hyphen is published as a
   pre-release: use `0.N.0` for gates you want downloadable as releases, `1.0.0-rc.N` for acceptance candidates,
   and the plain name only for the accepted build. Which scheme the update check needs is the update owner's
   decision; the workflows only need the name to be new and the code to grow.
2. Commit `Bump version to <name>` (glossary verb), rebase, push `dev`. The emulator run and the release start
   together, independently.
3. Read the results:
   - Runs: `actions_list` `list_workflow_runs` with `resource_id: emulator-run.yml` (or `release.yml`).
   - Numbers: `get_job_logs` of the job, step "Summarise the frame statistics". It prints one table row per
     scenario: time to first frame (median), frame CPU time P50/P90/P99, and frames over deadline (dropped
     frames) as "N of M".
   - Artifact `emulator-run`: `scenarios/<Class>_<function>.png` (screenshot) and `.mp4` (recording),
     `scenarios/io.github.hazymorning.zuhause.emulatorrun-benchmarkData.json` (all metrics, per iteration), one
     Perfetto trace per iteration, `scenarios.txt` (instrumentation output), `packages.txt`, `logcat.txt`,
     `emulator.log`.
     `download_workflow_run_artifact` gives a URL that curl can fetch here (lead's probe).
   - Artifact `startup-profile`: `baseline-prof.txt` and `startup-prof.txt`.
   - Release: https://github.com/hazymorning/Eule/releases, asset `Zuhause-<versionName>.apk` (the title is read
     from `app_name`). The same APK is also a workflow artifact of the release run.
4. Commit the startup profile: copy both files from the `startup-profile` artifact to
   `app/src/release/generated/baselineProfiles/` on `dev` (`Add startup profile`, later `Replace startup
   profile`). The next release build carries it; until then the APK has only the libraries' profiles.

**A second run of the same build** (acceptance needs two clean runs in a row): re-run the emulator run's workflow
run with `actions_run_trigger` `rerun_workflow_run` and its run id. Untested, including whether a re-run of
a run on `dev` is accepted.
If the API refuses, bump to the next candidate name (same code, new version).

**Changing a workflow:** a push that changes `emulator-run.yml` runs the emulator run on the current commit; that
is how its first runs get debugged. A push that changes `release.yml` builds and signs; it publishes only if the
current version has no published release.

**The first push of these commits starts all three workflows.** Release then creates the release keystore and
publishes `v0.1.0`, the empty app, as a full ("Latest") release. That is the signed-APK half of the phase-0
delivery proof. To make it a pre-release instead, set `versionName` to a hyphenated name (for example
`0.1.0-alpha.1`) before pushing. If the emulator run fails on its first attempts, fixes to `emulator-run.yml`
re-run it without touching the release.

### Why the version file is the trigger

| Option | Verdict |
|---|---|
| `workflow_dispatch`, `repository_dispatch`, `workflow_run` | Work only for workflow files on the default branch (`main`), which we may not touch |
| Tag pattern (`emulator-run-*`, `v*`) | No commits needed, but the brief allows pushes to `dev` only. A sandbox cannot delete remote refs, so tags would pile up. Whether the proxy lets tags through is untested. Kept as a fallback (below) |
| Keyword in the commit message | The glossary's commit rule forbids prefixes, and the job would still start a run for every push |
| Path filter on scenario sources | A run for every scenario edit costs too many minutes |
| A dedicated trigger file | A commit that exists only to start CI is noise |
| **Version file** (chosen) | A phase gate or an acceptance candidate is a version anyway. The update needs a growing `versionCode`, and the release is named after `versionName`. So one deliberate `Bump version` commit is the signal, with nothing extra in the history. The file holds nothing else, so the path filter is exact. Its name is singular because setup-java's Gradle cache key includes `**/versions.properties`: a bump keeps the cache |

The cost of the coupling: every version is published. Pre-release names keep candidates apart from the accepted
build.

Fallback if tag pushes turn out to be allowed and the lead wants runs without a version: add `tags: [emulator-run-*]`
under `on.push` in `emulator-run.yml`. Path filters do not apply to tag pushes.

## 2. The emulator run

Runner: `ubuntu-latest`. On 2026-11-30 that is the `ubuntu-26.04` image 20261122.9.1: 4 CPUs, 15 GB RAM, and
`/dev/kvm` as `root:kvm 0660` (from the lead's probe job log). The image carries JDK 21, Docker, Python 3,
platform 37.2 and build-tools 37.0.0. The explicit label `ubuntu-26.04` is valid on GitHub, but actionlint 1.7.12
does not know it yet.

Steps, in order:

1. KVM for the runner user (udev rule, as GitHub's announcement and the emulator-runner README give it).
2. `sdkmanager` installs the emulator and `system-images;android-37.0;google_apis;x86_64`, and `avdmanager`
   creates a `pixel_7`. The emulator then boots in the background (`-gpu swiftshader_indirect`, 4 GB) while the
   next steps run. This image is the newest stable `google_apis` x86_64 image with 4 KB pages (37.1 and 37.2
   exist only as 16 KB-page images). It matches targetSdk 37, is userdebug, and is API 31 or later (no
   profileable needed) and 33 or later (profile generation without root). The emulator package itself cannot be
   pinned with sdkmanager; its version goes into `emulator.log`.
3. `python3 home-assistant-instances/instances.py reset all` builds tidy and grown on the runner, as in the
   sandbox. The emulator reaches the runner's loopback as `10.0.2.2`.
4. `./gradlew :app:assembleRelease :emulator-run:assembleBenchmarkRelease`.
5. The unsigned release APK of this commit is signed with a key made for this run, so it differs from the
   published APK only in its signature. Not `benchmarkRelease`: that variant is profileable and debug-signed, so
   it is not the APK users get. Macrobenchmark needs profileable only on API 29 and 30 (`checkErrors` in
   `Macrobenchmark.kt`). It does not use the release keystore, because that would give this job write access and
   a dependency on the release workflow's first run.
6. Wait for boot, dismiss the keyguard, keep the screen on, capture logcat.
7. Install both APKs and run **one** `am instrument` over the whole test APK. `enabledRules=Macrobenchmark` skips
   the generator. `suppressErrors=EMULATOR` is needed because macrobenchmark refuses emulators by default.
   `additionalTestOutputDir` sits in the test app's media directory, which the shell can also write. Because
   `am instrument` exits 0 even when a scenario fails, the step fails unless JUnit printed `OK (`.
8. A frame-statistics table goes into the log and the job summary.
9. The release APK is uninstalled (another key), then `./gradlew :app:generateBaselineProfile` runs on the
   connected emulator. It uses the plugin's non-minified, debug-signed copy and writes to
   `app/src/release/generated/baselineProfiles/`.
10. Results are collected and uploaded even when a step failed. The startup profile is uploaded only on success.

Hand-rolled emulator start instead of `reactivecircus/android-emulator-runner`: it needs no third-party action,
and the emulator boots while the instances and Gradle run. The action runs its script line by line inside its own
step.

### Scenarios

- A scenario is a class `<Subject>Scenario` in `emulator-run/src/main/kotlin/io/github/hazymorning/zuhause/emulatorrun/`.
  It has one function per instance:

  ```kotlin
  class RoomTransitionScenario {
      @get:Rule
      val scenario = ScenarioRule()

      @Test
      fun tidy() {
          scenario.run(Instance.Tidy, listOf(FrameTimingMetric()), startupMode = null, setup = { /* to Home */ }) {
              /* open a room and go back */
          }
      }
  }
  ```

  Adding one changes neither the workflow nor the module. Every scenario runs in the same instrumentation call:
  that is the batch.
- `ScenarioRule.run` checks that the instance answers from the emulator (`/manifest.json`, HTTP 200). It then
  measures five iterations through `MacrobenchmarkRule` (`CompilationMode.DEFAULT`: the APK's own profile, as
  after an install). Last, it runs the same path once more, unmeasured, while `screenrecord` records, and takes a
  screenshot at the end. Recording is a separate pass because the emulator encodes video in software on the same
  CPUs that draw the measured frames. Files are named `<Class>_<function>.mp4` and `.png`.
- First scenario: `ColdStartScenario.tidy`. A cold start (`StartupTimingMetric` and `FrameTimingMetric`) of
  today's app, which shows the empty Home because there is no sign-in yet.
- `StartupProfileGenerator.startup`: `BaselineProfileRule.collect(includeInStartupProfile = true)` over the cold
  start. Phase 3 extends it to the path from launch to a drawn Home.
- Numbers from swiftshader on a shared runner are worse than a phone's. They show regressions and dropped frames
  between runs, but real performance stays under "check on a real phone" (brief 9.3).

## 3. How scenarios get a signed-in app (plan for phase 3)

The release app has no way in from outside, and it must not get one. Instrumentation arguments reach only the test
APK. So the test APK signs in the way a user does:

- `ScenarioRule.run` gets a sign-in step before measuring. If the app shows Connect, enter `instance.address`,
  continue to Home Assistant's own sign-in page, enter the instance owner account, and wait for Home. The account
  is `owner` / `owner-test-password`: test-only, fixed, already public in `home-assistant-instances/instance.py`,
  and it becomes a constant next to `Instance`. The app stores the sign-in itself (encrypted tokens), and
  macrobenchmark never clears app data. Kill, cold start and recompilation keep it, so each instance needs one
  sign-in per run. To change instance, sign out in Settings, or reinstall between the tidy and grown batches.
- The generator signs in the same way in its test body, before `collect`, because `collect` has no setup block.
- Phase 3 must keep this drivable: Connect's address field and buttons need stable accessibility labels (TalkBack
  needs them anyway). Home Assistant's page must also be reachable by UiAutomator. If sign-in opens a Custom Tab,
  the system image needs a browser. Whether `google_apis` x86_64 37.0 ships one is **unverified**. The answer
  comes from the first emulator run, in `packages.txt` (`pm list packages`). If there is none, use the Play Store
  image (no root) or install a browser APK in the workflow.
- Rejected:
  - A debug intent, content provider or build flag in the release app: a back door into the shipped build.
  - Pushing a stored sign-in through `adb root`: the tokens are encrypted with phone-bound Keystore keys.
  - A field for a long-lived access token: not part of the brief's sign-in.
  - Running the scenarios on a debuggable variant: it measures the wrong build.

## 4. Release and the release keystore

- **Where the key lives:** the draft release titled "Release keystore", with pending tag `release-keystore`. It
  holds two assets: `release.p12` (PKCS12, RSA 4096, alias `release`, `CN=<owner>`, 10 000 days, since Android asks
  for at least 25 years) and `release.password` (32 random bytes, base64). Drafts are listed only for accounts with
  push access. The workflow token with `contents: write` has that access, per the GitHub REST docs. The key is
  never committed, and nothing in either branch contains it.
- **Made once:** the release workflow creates it only when `gh release view release-keystore` says "release not
  found". On any other error it stops. Runs are serialised (`concurrency: release`, never cancelled). If the draft
  is ever published, the workflow refuses to sign and says the key is public. A second key would make every
  installed copy reject the next update. gh 2.105.0 finds a draft by its pending tag (`FetchRelease`, source read).
- **Signing** happens outside Gradle with `apksigner` 37.0.0: v3 scheme for minSdk 29, no v4 file. The APK keeps
  16 KB alignment (checked here). The build files stay unsigned, and the key never passes through Gradle or its
  caches. The password goes in by file and is masked in the log. The keystore is deleted from the runner after
  signing.
- **Publishing:** `gh release create v<versionName> --target <commit>`, a pre-release when the name has a hyphen.
  The asset is `<app_name>-<versionName>.apk`, and the notes carry the signing certificate's SHA-256. A version
  that is already published is never touched again.
- **What the owner must do once it exists:** open https://github.com/hazymorning/Eule/releases while signed in,
  open the draft "Release keystore", download both files and keep them somewhere private and durable. Without
  them, no update can be signed. Never press "Publish release" on that draft.
- **Fallback (owner sets repository secrets):** `RELEASE_KEYSTORE` (base64 of `release.p12`) and
  `RELEASE_KEYSTORE_PASSWORD`. The fetch step then becomes
  `base64 -d <<< "$RELEASE_KEYSTORE" > "$keystore/release.p12"` plus the password file. The sandbox cannot set
  secrets, so this needs the owner. The draft holds the same two files, so moving costs one download.
- **Risks:** anyone with write access can download the key; today that is the owner and the GitHub App the lead
  pushes with. An accidental publish exposes it: the workflow detects that, but cannot undo it.

## 5. Proven, and not yet proven

Proven in the sandbox:

- actionlint 1.7.12, from its official image with shellcheck 0.11.0: 0 findings in all three workflows
  (`actionlint.log`).
- A fresh worktree of `7783295` (`e9639ce` changes only the workflow) with `--no-build-cache`: `check :app:assembleRelease
  :emulator-run:assembleBenchmarkRelease` passed. 229 tasks, 58 s, `--warning-mode all` with no deprecation
  (`clean-tree-build.log`, checksums in `apks.sha256`).
- `check` now covers `:emulator-run`: test APK build (Kotlin `-Werror`) and typed detekt. It caught six findings
  on the first try.
- `assembleRelease` runs no `:emulator-run` task, so a release build needs no emulator. `generateBaselineProfile`
  wires `connectedNonMinifiedReleaseAndroidTest`, then collect, merge, and copy into `src/release/generated`.
- A version change reaches the APK through the configuration cache: `0.1.1-probe`/2 showed in `aapt2 dump
  badging`, then was set back.
- The test APK instruments itself, has INTERNET, and allows cleartext to `localhost` and `10.0.2.2` only. The
  release APK is neither debuggable nor profileable.
- The release scripts, run as written under bash with a stub `gh` and real keytool and apksigner
  (`release-simulation/`):
  - First run: makes the keystore draft and publishes `v0.1.0`.
  - Second run: the same certificate, no publish.
  - A hyphenated name gets `--prerelease`.
  - A published keystore draft is refused.
- The emulator job's signing step ran as written, and the frame-statistics `jq` program ran on a JSON in
  macrobenchmark's shape.
- Action pins: each tag resolved and its commit fetched (`sources.md`).

Not yet proven; this needs the first push:

- On the runner: installing the system image with cmdline-tools 20.0, boot time, `screenrecord` and `pkill` from
  the instrumentation, macrobenchmark and the generator on this image, reaching the instances from the emulator,
  run time (estimated 20 to 30 minutes) and artifact size.
- On GitHub: the keystore draft being created and read back with the workflow token, and a re-run through the
  API.
- Whether the image has a browser for the sign-in (section 3).

## 6. Open points

- Android Lint does not run on `:emulator-run`: AGP registers no lint task for `com.android.test`. Kotlin
  `-Werror` and typed detekt do run.
- The token check scans `:emulator-run` too (it scans every module except `:design`). Nothing there needs a token.
- The startup profile is not in the APK until the lead commits the first `startup-profile` artifact.
- The glossary got rows for scenario, frame statistics and dropped frame, startup profile, release and release
  keystore, and the module's naming (workspace `3bddfe4`).
