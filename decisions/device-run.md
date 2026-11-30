# Emulator run and release route

Written 2026-11-30, revised the same day after the review findings (release job split, publishing policy,
`ScenarioRule`). "Emulator run" is the glossary's word for the brief's "device run".
Code on `dev`: the commits below, not pushed. Evidence: `evidence/emulator-run/`.

| Commit | What |
|---|---|
| `ca3c0ac` Move version to its own file | `app/version.properties` holds `versionCode` and `versionName`; `app/build.gradle.kts` reads it |
| `4638f88` Add emulator-run module with cold start scenario | `:emulator-run` (`com.android.test`) |
| `082ec3e` Add startup profile generator to app build | `baselineProfile(project(":emulator-run"))` in `:app` |
| `cdb8454` Add check workflow | `.github/workflows/check.yml` |
| `4063dff` Add emulator run workflow | `.github/workflows/emulator-run.yml` |
| `7783295` Add release workflow | `.github/workflows/release.yml` |
| `e9639ce` Add installed packages to emulator run results | `packages.txt` in the results (answers the browser question in section 3) |
| `09fa66a` Simplify ScenarioRule parameters | `run` loses the unused `setup` block; `startupMode` is required |
| `505d783` Add grown instance to cold start scenario | `ColdStartScenario.grown`: both instances run in every emulator run |
| `b353a66` Split release workflow into build and signing jobs | Gradle runs with read access only; the keystore and the write token live in a job without Gradle |
| `49a6942` Remove pre-releases from release workflow | Only a plain `MAJOR.MINOR.PATCH` is published (decision "Release publishing policy") |
| `Set version to 0.1.0-gate0` (the last of these commits) | `versionName=0.1.0-gate0`, `versionCode=1`: the phase-0 gate build, never published |

## 1. How to start an emulator run and a release

Everything starts with a push to `dev`. There is no other trigger.

| Workflow | Starts on a push to `dev` that changes | Does |
|---|---|---|
| Check (`check.yml`) | anything outside `home-assistant-instances/` | `./gradlew check :app:assembleRelease` |
| Emulator run (`emulator-run.yml`) | `app/version.properties` or the workflow file | both instances, emulator, release APK, scenarios, startup profile, artifacts |
| Release (`release.yml`) | `app/version.properties` or the workflow file | job `build`: check and the unsigned release APK. Job `sign-and-publish`: signs it with the release keystore, uploads the signed APK as a workflow artifact, and publishes the release `v<versionName>` only for a plain `MAJOR.MINOR.PATCH` without a release |

**At a phase gate or for an acceptance candidate:**

1. Edit `app/version.properties`: `versionCode` + 1, a new `versionName`. Publishing policy (decision "Release
   publishing policy"): every version change builds, signs and uploads the signed APK as a workflow artifact, but
   a release is published only when `versionName` is a plain `MAJOR.MINOR.PATCH`. A suffixed name is never
   published, not even as a pre-release. So phase gates use `0.N.0-gateN` (the first is `0.1.0-gate0`),
   acceptance candidates `1.0.0-rc.N`, and only the accepted build gets a plain name. The update reads the public
   releases, so it never sees a gate build or a candidate.
2. Commit `Bump version to <name>` (glossary verb), rebase, push `dev`. The emulator run and the release start
   together, independently. The first gate build was committed as `Set version to 0.1.0-gate0` on the lead's
   instruction: it replaces the never-pushed `0.1.0`, keeps `versionCode` 1 and sorts below `0.1.0`, so it is not
   a bump.
3. Read the results:
   - Runs: `actions_list` `list_workflow_runs` with `resource_id: emulator-run.yml` (or `release.yml`).
   - Numbers: `get_job_logs` of the job, step "Summarise the frame statistics". It prints one table row per
     scenario function (`ColdStartScenario.tidy`, `ColdStartScenario.grown`): time to first frame (median), frame
     CPU time P50/P90/P99, and frames over deadline (dropped frames) as "N of M".
   - Artifact `emulator-run`: `scenarios/<Class>_<function>.png` (screenshot) and `.mp4` (recording),
     `scenarios/io.github.hazymorning.zuhause.emulatorrun-benchmarkData.json` (all metrics, per iteration), one
     Perfetto trace per iteration, `scenarios.txt` (instrumentation output), `packages.txt`, `logcat.txt`,
     `emulator.log`.
     `download_workflow_run_artifact` gives a URL that curl can fetch here (lead's probe).
   - Artifact `startup-profile`: `baseline-prof.txt` and `startup-prof.txt`.
   - Signed APK: artifact `Zuhause-<versionName>.apk` of the release run (the title is read from `app_name`),
     for every version. The run also holds `app-release-unsigned`, the build job's hand-over, kept for one day.
     For a plain version the same APK is the asset of the release at https://github.com/hazymorning/Eule/releases.
     For a suffixed one the job summary says it is not published.
4. Commit the startup profile: copy both files from the `startup-profile` artifact to
   `app/src/release/generated/baselineProfiles/` on `dev` (`Add startup profile`, later `Replace startup
   profile`). The next release build carries it; until then the APK has only the libraries' profiles.

**A second run of the same build** (acceptance needs two clean runs in a row): re-run the emulator run's workflow
run with `actions_run_trigger` `rerun_workflow_run` and its run id. Untested, including whether a re-run of
a run on `dev` is accepted.
If the API refuses, bump to the next candidate name (same code, new version).

**Changing a workflow:** a push that changes `emulator-run.yml` runs the emulator run on the current commit; that
is how its first runs get debugged. A push that changes `release.yml` builds and signs; it publishes only if the
current version is plain and has no release yet.

**The first push of these commits starts all three workflows.** With `versionName=0.1.0-gate0`, Release creates
the release keystore, signs the empty app and uploads `Zuhause-0.1.0-gate0.apk` as a workflow artifact. It
publishes nothing. That is the signed-APK half of the phase-0 delivery proof. If the emulator run fails on its
first attempts, fixes to `emulator-run.yml` re-run it without touching the release.

### Why the version file is the trigger

| Option | Verdict |
|---|---|
| `workflow_dispatch`, `repository_dispatch`, `workflow_run` | Work only for workflow files on the default branch (`main`), which we may not touch |
| Tag pattern (`emulator-run-*`, `v*`) | No commits needed, but the brief allows pushes to `dev` only. A sandbox cannot delete remote refs, so tags would pile up. Whether the proxy lets tags through is untested. Kept as a fallback (below) |
| Keyword in the commit message | The glossary's commit rule forbids prefixes, and the job would still start a run for every push |
| Path filter on scenario sources | A run for every scenario edit costs too many minutes |
| A dedicated trigger file | A commit that exists only to start CI is noise |
| **Version file** (chosen) | A phase gate or an acceptance candidate is a version anyway. The update needs a growing `versionCode`, and the release is named after `versionName`. So one deliberate `Bump version` commit is the signal, with nothing extra in the history. The file holds nothing else, so the path filter is exact. Its name is singular because setup-java's Gradle cache key includes `**/versions.properties`: a bump keeps the cache |

The coupling costs nothing in public: only a plain `MAJOR.MINOR.PATCH` is published, so gate builds and
candidates stay workflow artifacts.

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
8. A frame-statistics table goes into the log and the job summary, one row per scenario function.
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
  class ColdStartScenario {
      @get:Rule
      val scenario = ScenarioRule()

      @Test
      fun tidy() {
          coldStart(Instance.Tidy)
      }

      @Test
      fun grown() {
          coldStart(Instance.Grown)
      }

      private fun coldStart(instance: Instance) {
          scenario.run(instance, listOf(StartupTimingMetric(), FrameTimingMetric()), StartupMode.COLD) {
              pressHome()
              startActivityAndWait()
          }
      }
  }
  ```

  Adding one changes neither the workflow nor the module. Every scenario runs in the same instrumentation call:
  that is the batch. Both instances are part of every emulator run, so every scenario has both functions.
- `ScenarioRule.run(instance, metrics, startupMode, path)`. `startupMode` is required: every scenario so far starts
  the app in each iteration. There is no setup block, because no scenario needs one yet. The first scenario that
  must reach a screen unmeasured (the room transition starts at Home) adds a setup block to `run`, passed to
  `measureRepeated` and run before the recorded pass too.
- `ScenarioRule.run` checks that the instance answers from the emulator (`/manifest.json`, HTTP 200). It then
  measures five iterations through `MacrobenchmarkRule` (`CompilationMode.DEFAULT`: the APK's own profile, as
  after an install). Last, it runs the same path once more, unmeasured, while `screenrecord` records, and takes a
  screenshot at the end. Recording is a separate pass because the emulator encodes video in software on the same
  CPUs that draw the measured frames. Files are named `<Class>_<function>.mp4` and `.png`.
- First scenario: `ColdStartScenario`, functions `tidy` and `grown`. A cold start (`StartupTimingMetric` and
  `FrameTimingMetric`) of today's app, which shows the empty Home because there is no sign-in yet. Until the
  sign-in exists, the two functions differ only in the instance that must answer first.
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

- **Two jobs, so build code never meets the key.** Gradle runs third-party code (plugins and dependencies).
  - `build` (`contents: read`): checkout without stored credentials, setup-java with the Gradle cache, version and
    APK name read from `app/version.properties` and `app_name`, `./gradlew check :app:assembleRelease`, then the
    unsigned APK goes up as artifact `app-release-unsigned` (kept one day). It never sees a token that can write.
  - `sign-and-publish` (`contents: write`, `needs: build`): no checkout, no Gradle, so no repository code runs
    there. It downloads the unsigned APK (`actions/download-artifact` v8.0.2, which fails on a digest mismatch by
    default), fetches or makes the keystore, signs, uploads the signed APK, and publishes. `GH_TOKEN` is set only on
    the two steps that call `gh` (keystore, publish), not on the signing step or the artifact actions. The version
    and APK name come from the build job's outputs and reach the scripts only through `env`.
  - Java in the signing job is the image's JDK 21 (`$JAVA_HOME_21_X64/bin` put first on `GITHUB_PATH`), not
    setup-java, because setup-java takes the workflow token as its `token` input by default. The image's default
    JDK is 25. apksigner 37.0.0 works on it but prints restricted-method warnings from Conscrypt's native library
    load, which a later JDK will block, so 21 is used.
  - The split protects the key, not the APK: a compromised build can still hand over a malicious APK, which then
    gets signed. The emulator run and the check run the same build code with read access only.
- **Where the key lives:** the draft release titled "Release keystore", with pending tag `release-keystore`. It
  holds two assets: `release.p12` (PKCS12, RSA 4096, alias `release`, `CN=<owner>`, 10 000 days, since Android asks
  for at least 25 years) and `release.password` (32 random bytes, base64). Drafts are listed only for accounts with
  push access. The workflow token with `contents: write` has that access, per the GitHub REST docs. The key is
  never committed, and nothing in either branch contains it.
- **Made once:** the signing job creates it only when `gh release view release-keystore` says "release not
  found". On any other error it stops. Runs are serialised (`concurrency: release`, `cancel-in-progress: false`):
  a running release is never cancelled. GitHub keeps at most one run pending per group, though, and a newer push
  replaces the pending one, so of three version pushes in quick succession the middle one gets no signed APK.
  `queue: max` would keep every pending run, but actionlint 1.7.12 rejects the key (`actionlint.log`), so push
  one version at a time and wait for its release run. If the draft is ever published, the workflow refuses to
  sign and says the key is public. A second key would make every installed copy reject the next update. gh
  2.105.0 finds a draft by its pending tag (`FetchRelease`, source read).
- **Signing** happens in the signing job, outside Gradle, with the image's `apksigner` 37.0.0: v3 scheme for
  minSdk 29, no v4 file. The APK keeps 16 KB alignment (checked here). The build files stay unsigned, and the key
  never passes through Gradle, its caches or a job that runs Gradle. The password goes in by file and is masked
  in the log. The keystore is deleted from the runner after signing.
- **Publishing:** only when `versionName` matches `^[0-9]+\.[0-9]+\.[0-9]+$` and `v<versionName>` has no release
  yet: `gh release create v<versionName> --target <commit>`, never `--prerelease`. The asset is
  `<app_name>-<versionName>.apk`, and the notes carry the signing certificate's SHA-256. A version that is already
  published is never touched again. Any other name ends the step with "`<name>` is not a plain MAJOR.MINOR.PATCH,
  so it is not published." in the log and the job summary, and no `gh` call is made.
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

- actionlint 1.7.12, from its official image with shellcheck 0.11.0: 0 findings in all three workflows at
  `49a6942` (`actionlint.log`).
- A fresh worktree of `7783295` (`e9639ce` changes only the workflow) with `--no-build-cache`: `check :app:assembleRelease
  :emulator-run:assembleBenchmarkRelease` passed. 229 tasks, 58 s, `--warning-mode all` with no deprecation
  (`clean-tree-build.log`, checksums in `apks.sha256`).
- `check` now covers `:emulator-run`: test APK build (Kotlin `-Werror`) and typed detekt. It caught six findings
  on the first try.
- `assembleRelease` runs no `:emulator-run` task, so a release build needs no emulator. `generateBaselineProfile`
  wires `connectedNonMinifiedReleaseAndroidTest`, then collect, merge, and copy into `src/release/generated`.
- A version change reaches the APK through the configuration cache: `0.1.1-probe`/2 showed in `aapt2 dump
  badging`, then was set back. After the change to `0.1.0-gate0`, `check :app:assembleRelease` passed and the APK
  reports `versionCode='1' versionName='0.1.0-gate0'`.
- `ColdStartScenario` has both `tidy` and `grown` in the test APK (`dexdump`), after `check` passed with
  `startupMode` required and no setup block.
- The test APK instruments itself, has INTERNET, and allows cleartext to `localhost` and `10.0.2.2` only. The
  release APK is neither debuggable nor profileable.
- The release scripts of `49a6942`, run as written under bash with a stub `gh`, real keytool, apksigner 37.0.0 and
  zipalign, and each step's environment built as GitHub builds it (workflow, job and step `env`, `GITHUB_PATH`,
  job outputs). Temurin 25 stood in for the image's default JDK (`release-simulation/`):
  - `GH_TOKEN` reaches only the keystore and publish steps; the version step and the signing step run without it.
  - keytool and apksigner run on JDK 21 after the `GITHUB_PATH` step. On JDK 25, apksigner signs but prints the
    restricted-method warnings (`apksigner-jdk25.log`).
  - `0.1.0-gate0`, first run: makes the keystore draft, signs, uploads, publishes nothing, and makes no `gh api` call.
  - `0.1.0-gate0` again: downloads the draft, same certificate, publishes nothing.
  - `0.1.0`: publishes `v0.1.0` without `--prerelease`. Again: "published already", no second release.
  - `1.0.0-rc.1`: not published.
  - The signed APK verifies (v3 only), keeps `zipalign -c -P 16 4`, and has no `.idsig` file.
  - A published keystore draft is refused.
- The emulator job's signing step ran as written, and the frame-statistics `jq` program ran on a JSON in
  macrobenchmark's shape.
- Action pins: each tag resolved and its commit fetched (`sources.md`).

Not yet proven; this needs the first push:

- On the runner: installing the system image with cmdline-tools 20.0, boot time, `screenrecord` and `pkill` from
  the instrumentation, macrobenchmark and the generator on this image, reaching the instances from the emulator,
  run time (estimated 20 to 30 minutes) and artifact size.
- On GitHub: the keystore draft being created and read back with the workflow token, the hand-over of
  `app-release-unsigned` between the two jobs, `JAVA_HOME_21_X64` on the runner (read in the image README, not
  run), and a re-run through the API.
- Whether the image has a browser for the sign-in (section 3).

## 6. Open points

- Android Lint does not run on `:emulator-run`: AGP registers no lint task for `com.android.test`. Kotlin
  `-Werror` and typed detekt do run.
- The token check scans `:emulator-run` too (it scans every module except `:design`). Nothing there needs a token.
- The startup profile is not in the APK until the lead commits the first `startup-profile` artifact.
- `Set version to 0.1.0-gate0` uses a verb outside the glossary's commit verbs (lead's instruction). The glossary
  owner decides whether `Set` joins them for a version change that is not a bump.
- At most one release run waits per concurrency group (section 4): push one version at a time until actionlint
  knows `queue: max`.
- The glossary got rows for scenario, frame statistics and dropped frame, startup profile, release and release
  keystore, and the module's naming (workspace `3bddfe4`).
