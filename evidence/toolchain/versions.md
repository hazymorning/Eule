# Toolchain and verified versions

Verified on 2026-11-30 in the cloud sandbox. Every version below was read from the official
source named in the same row (maven-metadata.xml, release notes, or the project's own repository
at the release tag), not recalled. Proven together in a throwaway project (`probe/` next to this
file; built in `/tmp/zuhause/toolchain/proj`): minified release APK, Robolectric native-graphics
render, detekt with type resolution, Android Lint with warnings as errors, baseline profile module.

## Build toolchain

| Component | Version | Official source read | Notes |
|---|---|---|---|
| JDK | 21 (sandbox: OpenJDK 21.0.13.1) | https://docs.gradle.org/current/userguide/compatibility.html (Java table: 21 runs Gradle 8.5+) | JDK 21 is required anyway: Robolectric needs Java 21 for SDK 36/37 (see Robolectric row). AGP 9.5 minimum is JDK 17. |
| Gradle (wrapper) | 9.9.3 | https://services.gradle.org/versions/current ; https://docs.gradle.org/current/release-notes.html | Released 2026-11-27. 9.9.2/9.9.3 fix four security issues. Distribution sha256 `4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b`, wrapper jar sha256 `621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8` (verified locally). Embedded Kotlin 2.4.21. |
| Android Gradle Plugin | 9.5.3 | https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/maven-metadata.xml ; https://developer.android.com/build/releases/gradle-plugin | Latest stable (9.6.0-alpha07 is preview). AGP 9.5: min/default Gradle 9.6.0, SDK Build Tools 36.0.0, JDK 17, max API level 37. |
| Kotlin (KGP, stdlib) | 2.4.21 | https://kotlinlang.org/docs/releases.html ; https://repo1.maven.org/maven2/org/jetbrains/kotlin/kotlin-gradle-plugin/maven-metadata.xml | 2.5.0 is planned for December 2026 (RC2 published): re-check before release. |
| Kotlin integration | AGP built-in Kotlin (no `org.jetbrains.kotlin.android` plugin) | https://developer.android.com/build/migrate-to-built-in-kotlin | AGP 9.0 to 9.5 depend on KGP 2.2.10; applying `org.jetbrains.kotlin.plugin.compose` 2.4.21 aligns KGP to 2.4.21 (verified: `buildEnvironment` shows `kotlin-gradle-plugin:2.2.10 -> 2.4.21`). |
| Compose compiler plugin | `org.jetbrains.kotlin.plugin.compose` 2.4.21 | https://developer.android.com/develop/ui/compose/compiler ; https://repo1.maven.org/maven2/org/jetbrains/kotlin/compose-compiler-gradle-plugin/maven-metadata.xml | Always the Kotlin version. |
| kotlinx.serialization plugin | `org.jetbrains.kotlin.plugin.serialization` 2.4.21 | https://repo1.maven.org/maven2/org/jetbrains/kotlin/kotlin-serialization/maven-metadata.xml | Always the Kotlin version. |

## Android SDK

| Package | Version | Official source read | Notes |
|---|---|---|---|
| Command-line tools (bootstrap zip) | `commandlinetools-linux-15859902_latest.zip` (cmdline-tools 22.0), sha256 `4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583` | https://developer.android.com/studio#command-tools | Checksum matched. |
| `cmdline-tools/latest` | 23.0 | https://dl.google.com/android/repository/repository2-4.xml (channel stable) | 23.0 deprecates `sdkmanager` in favour of the Android CLI: `android sdk install platforms/android-37.2` (package paths with `/`). `sdkmanager` still works and accepts `;`. |
| Platform (compileSdk) | `platforms/android-37.2` rev 2 (API 37.2, extension 24) | repository2-4.xml (channel-0 stable, no codename); https://developer.android.com/studio/releases ("Minimum versions of tools for Android API level": 37.2 needs AGP 9.4.0); https://developer.android.com/about/versions/17/qpr2/release-notes (minor SDK, "no planned behavior changes") | Newest final platform. 37.2-beta* packages are previews. The Android 17 QPR2 OS itself was still listed as Beta 7.1 (2026-10-16) on the release-notes page; the SDK is final. |
| Build tools | 37.0.0 installed; AGP 9.5 uses its default 36.0.0 | repository2-4.xml ; AGP 9.5 release notes | Without `buildToolsVersion` AGP auto-installs 36.0.0 on first build (licenses are accepted). Setup installs both. |
| Platform tools | 37.0.3 | repository2-4.xml | |

compileSdk / targetSdk form (AGP DSL `CompileSdkSpec`, added in 8.13.0;
https://developer.android.com/reference/tools/gradle-api/9.5/com/android/build/api/dsl/CompileSdkSpec):

```kotlin
android {
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    defaultConfig {
        minSdk = 29
        targetSdk = 37
    }
}
```

targetSdk stays the major level 37 (minor SDKs carry no behavior changes). The merged manifest shows
`compileSdkVersion="37"`, `targetSdkVersion="37"`.

## Libraries

| Library | Version | Official source read | Notes |
|---|---|---|---|
| Compose BOM | 2026.11.01 | https://developer.android.com/develop/ui/compose/bom/bom-mapping ; https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/maven-metadata.xml | Maps ui/foundation/runtime 1.13.0, material3 1.5.0, ui-test-junit4/ui-test-manifest 1.13.0. |
| Compose UI / foundation / runtime | 1.13.0 (from BOM) | https://developer.android.com/jetpack/androidx/releases/compose | 1.14.0-alpha01 is preview. |
| Material 3 | 1.5.0 (from BOM) | https://developer.android.com/jetpack/androidx/releases/compose-material3 | 1.6.0-alpha01 is preview. |
| Navigation 3 runtime / ui | 1.2.2 (`androidx.navigation3:navigation3-runtime`, `navigation3-ui`) | https://developer.android.com/jetpack/androidx/releases/navigation3 | API checked in the 1.2.2 sources jar: `NavDisplay(backStack, onBack, entryDecorators, sceneStrategies, ..., entryProvider)`, `rememberNavBackStack(vararg NavKey)` (keys `@Serializable`), `entryProvider { entry<K> { } }`, `rememberSaveableStateHolderNavEntryDecorator()`. |
| Lifecycle ViewModel for Navigation 3 | 2.11.1 (`androidx.lifecycle:lifecycle-viewmodel-navigation3`) | https://developer.android.com/jetpack/androidx/releases/lifecycle | Provides `rememberViewModelStoreNavEntryDecorator()`. |
| Lifecycle (runtime-compose, viewmodel-compose) | 2.11.1 | same page | 2.12.0-alpha06 is preview. |
| activity-compose | 1.13.0 | https://developer.android.com/jetpack/androidx/releases/activity | |
| core-ktx | 1.19.1 | https://developer.android.com/jetpack/androidx/releases/core | |
| kotlinx-coroutines | 1.11.0 | https://repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-core/maven-metadata.xml ; CHANGES.md at tag 1.11.0 of https://github.com/Kotlin/kotlinx.coroutines | Built with Kotlin 2.2.20; fine on 2.4.21. |
| kotlinx-serialization-json | 1.13.0 | https://repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-serialization-json/maven-metadata.xml ; CHANGELOG.md at tag v1.13.0 of https://github.com/Kotlin/kotlinx.serialization | "Based on Kotlin 2.4.10" (2026-11-10): needs a 2.4.x compiler. |
| OkHttp | 5.5.1 | https://repo1.maven.org/maven2/com/squareup/okhttp3/okhttp/maven-metadata.xml ; CHANGELOG.md at tag parent-5.5.1 of https://github.com/square/okhttp | 2026-10-22. Candidate for the one WebSocket and REST sign-in; whether it is justified over a hand-written client is a separate decision. |
| profileinstaller | 1.4.1 | https://developer.android.com/jetpack/androidx/releases/profileinstaller | Still the latest stable (2024-10-02). |
| Baseline profile Gradle plugin | `androidx.baselineprofile` 1.5.0 | https://dl.google.com/dl/android/maven2/androidx/baselineprofile/androidx.baselineprofile.gradle.plugin/maven-metadata.xml ; https://developer.android.com/topic/performance/baselineprofiles/create-baselineprofile | Released with benchmark 1.5.0. Generator module: `com.android.test` + `androidx.baselineprofile`; app: `baselineProfile(project(":baselineprofile"))`. |
| benchmark-macro-junit4 | 1.5.0 | https://developer.android.com/jetpack/androidx/releases/benchmark | 2026-11-18. |
| uiautomator | 2.4.1 | https://developer.android.com/jetpack/androidx/releases/test-uiautomator | 2026-11-04. |
| androidx.test.ext:junit / androidx.test:runner | 1.3.0 / 1.7.0 | https://dl.google.com/dl/android/maven2/androidx/test/ext/junit/maven-metadata.xml ; .../androidx/test/runner/maven-metadata.xml | Only in the baseline profile module. |
| JUnit | 4.13.2 (`junit:junit`) | https://repo1.maven.org/maven2/junit/junit/maven-metadata.xml | Robolectric and androidx.test run on JUnit 4. Newest JUnit overall is Jupiter 6.1.3 (https://repo1.maven.org/maven2/org/junit/jupiter/junit-jupiter/maven-metadata.xml), usable for the pure Kotlin modules; one framework for all is simpler. |
| Robolectric | 4.18.1; highest SDK 37 (Android 17, `android-all-instrumented:17-robolectric-16653203-i7`) | https://repo1.maven.org/maven2/org/robolectric/robolectric/maven-metadata.xml ; `DefaultSdkProvider.java` at tag robolectric-4.18.1 of https://github.com/robolectric/robolectric | SDK 36 and 37 require Java 21. No minor-SDK (37.2) runtime; it runs 37. 4.19-beta-1 is preview. |
| Compose UI test (for renders) | ui-test-junit4 1.13.0, ui-test-manifest 1.13.0 (BOM) | BOM mapping above | `androidx.compose.ui.test.junit4.createComposeRule` is deprecated in 1.13: use `androidx.compose.ui.test.junit4.v2.createComposeRule` (otherwise `-Werror` fails the test compile). |

## Static analysis

| Tool | Version | Official source read | Kotlin support |
|---|---|---|---|
| detekt | 2.0.0-alpha.7 (plugin id `dev.detekt`, group `dev.detekt`) | https://repo1.maven.org/maven2/dev/detekt/detekt-gradle-plugin/maven-metadata.xml ; `website/docs/introduction/compatibility.mdx` and `gradle/libs.versions.toml` at tag v2.0.0-alpha.7 of https://github.com/detekt/detekt | Only detekt line that analyses current Kotlin: alpha.7 is built with Kotlin analysis API 2.4.10, KGP 2.4.21, AGP 9.5.3, Gradle 9.9.3 (exactly this stack). Published 2026-11-29. Still alpha ("expect further breaking changes"). Verified: `detektRelease` / `detektDebugUnitTest` with type resolution run clean, configuration cache stored, no Gradle deprecation. alpha.6 also runs but triggers a Gradle deprecation (`Configuration.setVisible`, removed in Gradle 11). |
| detekt 1.x | 1.23.8 (last stable, 2025-02-21) | same compatibility table | Built for Kotlin 2.0.21. Not suitable for Kotlin 2.4 sources. |
| Android Lint | bundled with AGP 9.5.3 | AGP release notes | Verified: `lintRelease` with `warningsAsErrors = true`, `abortOnError = true` runs on the Kotlin 2.4.21 code (found a real issue, `MissingApplicationIcon`, then clean). |
| Kotlin compiler | `allWarningsAsErrors = true` | | Verified: fails the build on a deprecation. Note: the warning text is printed only with `--info` (default output says only "warnings found and -Werror specified"). |
| ktlint | 1.8.0 (2025-12-15); 2.0.0-ALPHA-5 | https://repo1.maven.org/maven2/com/pinterest/ktlint/ktlint-cli/maven-metadata.xml | Formatting only; detekt 2 bundles ktlint rules as an optional plugin. Not tested. |

## GitHub Actions

Read from each repository's tags (`git ls-remote --tags`) and its `action.yml` at the newest tag
(GitHub web pages and API for these repositories are blocked in this sandbox; git reads work).

| Action | Current major (newest tag) | Runtime |
|---|---|---|
| `actions/checkout` | v7 (v7.0.1) | node24 |
| `actions/setup-java` | v6 (v6.3.0) | node24 |
| `gradle/actions/setup-gradle` | v6 (v6.4.1) | node24 |
| `reactivecircus/android-emulator-runner` | v2 (v2.38.0) | node24 |
| `actions/upload-artifact` | v7 (v7.0.2) | node24 |

KVM on standard runners: yes. GitHub-hosted Linux runners with 2 or more vCPUs support hardware
accelerated Android emulation since 2024-04-02
(https://github.blog/changelog/2024-04-02-github-actions-hardware-accelerated-android-virtualization-now-available/).
The runner user must be given `/dev/kvm` first; the emulator runner README (tag v2.38.0) gives the step:

```yaml
- name: Enable KVM
  run: |
    echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
    sudo udevadm control --reload-rules
    sudo udevadm trigger --name-match=kvm
```

Not run here: GitHub writes are blocked (state.md), so no workflow was pushed.

## Compatibility constraints

- AGP 9.5.x requires Gradle >= 9.6.0, JDK >= 17, build tools >= 36.0.0; supports API level up to 37 (37.2 included: minimum AGP for 37.2 is 9.4.0).
- Gradle 9.9 is tested with AGP 9.0 through 9.5.0-alpha10 and Kotlin 2.0.0 through 2.5.0-Beta1 (Gradle compatibility page).
- KGP 2.4.20 to 2.4.21 list Gradle 7.6.3 to 9.7.0 and AGP 8.5.2 to 9.3.1 as "fully supported"; newer Gradle/AGP are allowed ("you might encounter deprecation warnings or some new features might not work"). Chosen anyway: Gradle 9.9.3 carries security fixes and is tested by Gradle with KGP 2.4/AGP 9.5; AGP 9.5.3 is the only line with a final 37.2 in its tested range. Verified empirically: `--warning-mode all` shows no deprecation from KGP, AGP or Gradle on configure, assembleRelease, tests, lint, detekt.
- kotlinx.serialization 1.13.0 is compiled with Kotlin 2.4.10, so the Kotlin compiler must stay >= 2.4.
- Robolectric 4.18.1: highest SDK 37; SDK 37 needs Java 21. The app's targetSdk must stay <= 37 for Robolectric renders.
- detekt must match the Kotlin minor: 2.0.0-alpha.7 for Kotlin 2.4. When Kotlin 2.5.0 lands (December 2026), detekt may lag.
- Unit tests for Robolectric need `testOptions.unitTests.isIncludeAndroidResources = true`. For shadows/elevation in renders set `robolectric.pixelCopyRenderMode=hardware` (system property on the test task; used in the probe).
- `libandroidx.graphics.path.so` (from Compose) cannot be stripped without an NDK; AGP prints "Unable to strip". Either install an NDK or declare `packaging { jniLibs.keepDebugSymbols += "**/libandroidx.graphics.path.so" }` (verified: message gone for the app).

## Proof in the throwaway project

`/tmp/zuhause/toolchain/proj` (copy of sources in `probe/`): `:app` (Compose, Material 3, Navigation 3
with ViewModel decorator, coroutines/Flow, kotlinx.serialization, OkHttp, profileinstaller, minSdk 29,
compileSdk 37.2, targetSdk 37, R8 with resource shrinking) and `:baselineprofile` (`com.android.test`).

```
flock /tmp/zuhause-gradle.lock ./gradlew --warning-mode all clean :app:assembleRelease :app:testDebugUnitTest \
  :app:detektRelease :app:detektDebugUnitTest :app:lintRelease :baselineprofile:assemble
BUILD SUCCESSFUL in 1m 13s   (log: full-run.log)
```

- Release APK: `/tmp/zuhause/toolchain/proj/app/build/outputs/apk/release/app-release.apk`, 1 845 184 bytes,
  sha256 `2ae22e93ecf5e6e3dd764d9b8e47e922acc3c6995cf10350e8879584dd001b55`. R8 ran (`mapping.txt`, one
  `classes.dex` of 1.6 MB, obfuscated names), `assets/dexopt/baseline.prof` present. Signed with the debug key
  for the probe only. `apksigner verify -v` passes (v2 scheme).
- Render: `probe-card.png` (1233 x 612 px, xxhdpi, `w411dp`), rendered by Robolectric 4.18.1 native graphics on
  SDK 37 through `onRoot().captureToImage()`. Viewed: rounded card, "Wohnzimmer" headline, body line
  "Robolectric SDK 37", an on-state switch in the accent colour; text rendered with real glyphs.
- Mirror: with `--info`, Maven Central dependencies download from `maven-central.storage-download.googleapis.com`
  (for example `kotlin-compiler-2.4.10.pom` in the detekt run, `commons-text-1.12.0.jar` in a separate check
  build); `dev.detekt:*:2.0.0-alpha.7` was missing on the mirror and fell back to Maven Central as designed.
- Signature check: `$ANDROID_HOME/build-tools/37.0.0/apksigner verify -v <apk>` (apksigner is not on PATH).
  The test JVM received `robolectric.dependency.repo.url=https://maven-central.storage-download.googleapis.com/maven2/`.

## Sandbox setup (repair after a reset)

One command, idempotent, about 15 s for the SDK (tested into a scratch SDK directory and on the live one):

```
bash /home/user/Eule-workspace/evidence/toolchain/setup-sandbox.sh
```

It does exactly this:

1. Downloads `https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip`, checks the
   sha256 above, accepts licenses and installs `cmdline-tools;latest platform-tools platforms;android-37.2
   build-tools;37.0.0 build-tools;36.0.0` into `/opt/android-sdk` (outside every repository).
2. Writes `/etc/profile.d/android-sdk.sh` (`ANDROID_HOME=/opt/android-sdk`, `ANDROID_SDK_ROOT`, PATH with
   `cmdline-tools/latest/bin` and `platform-tools`), sources it from the first line of `/root/.bashrc` (before
   the non-interactive early return) and adds `ANDROID_HOME` to `/etc/environment`.
3. Writes `/root/.gradle/init.d/maven-central-mirror.gradle`: wherever a build declares Maven Central
   (plugin management, dependency resolution management, project repositories), it inserts
   `https://maven-central.storage-download.googleapis.com/maven2/` directly before it, keeping Central as
   fallback; every `Test` task gets `robolectric.dependency.repo.url` set to the mirror.
4. Appends to `/root/.gradle/gradle.properties`:
   `systemProp.org.gradle.internal.repository.max.tentatives=8` and
   `systemProp.org.gradle.internal.repository.initial.backoff=1000` (Gradle internal properties, read from
   `ErrorHandlingModuleComponentRepository` in gradle-dependency-management-9.9.3.jar; default is 3 tries).

Agent shells started before step 2 do not see `ANDROID_HOME`; prefix commands with
`. /etc/profile.d/android-sdk.sh;` when in doubt.

## Known sandbox behaviour

- Maven Central (Cloudflare) answered 429 for most requests for several minutes, then recovered. The mirror
  lags fresh releases: detekt 2.0.0-alpha.7 (published 2026-11-29) was not on it on 2026-11-30; it resolved
  from Central after a retry. A build that needs an artifact only Central has can fail until Central answers.
- The Gradle 8.14.3 in `/opt/gradle` cannot configure this project (AGP 9.5 needs Gradle >= 9.6); always use
  the wrapper.
