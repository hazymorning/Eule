# Project skeleton

Written 2026-11-30. The code is on `dev`, commits `244a32d`..`cad33d1`. Versions come from `evidence/toolchain/versions.md`.
Evidence: `evidence/skeleton/`.

## 1. How the build logic is shaped

**Decision.** Each module's build file states its whole configuration. There is no `buildSrc`, no `build-logic` and no `subprojects {}` block. Shared values (versions, SDK levels) live in `gradle/libs.versions.toml`, and detekt reads one shared file, `config/detekt/detekt.yml`. detekt finds that file by its own convention.

**Reason.** There are four modules: two pure Kotlin, one Android library and one app. Convention plugins would save about as many lines as they add. They would also move plugin versions from the catalog into a build-logic classpath and hide the settings a reviewer wants to read next to the module. `subprojects {}` is cross-project configuration, which Gradle discourages and which isolated projects rules out. What repeats now: `allWarningsAsErrors`, the lint options, `detekt { allRules }` and the hook that adds detekt to `check`. That is about ten lines per module.

**Revisit when** a fifth module of an existing kind appears. The `:baselineprofile` generator is a third kind (`com.android.test`), so it does not count.

Other build facts:
- Repositories are `google()` (filtered by content) and `mavenCentral()`, and nothing else. No plugin comes from the Plugin Portal.
- `rootProject.name = "Eule"`, the repository's name. The product name stays out of it.
- The wrapper is `gradlew`, the jar and the properties, without `gradlew.bat`, because the sandbox and CI are Linux and Android Studio uses the tooling API. Adding it later takes one commit.
- Bytecode targets: the Android modules use Java 17, which the toolchain probe proved. The pure Kotlin modules use 1.8 with the JDK 8 API (see 3).
- `gradle.properties`: configuration cache, build cache, parallel, 4 GB heap.

## 2. Modules and the Home Assistant boundary

```
:app ──► :design
  ├────► :layout ──api──► :ha-client
  └────► :ha-client
```

- `:ha-client` and `:layout` are pure Kotlin/JVM. `:design` is an Android library. `:app` is the application. Explicit API mode is on in all three libraries.
- **`:layout` depends on `:ha-client`, with `api`.** Self-setup reads what Home Assistant knows. It reads it as `:ha-client`'s public `Home` (rooms, levels, devices, controls, capabilities), already in app terms. `HomeLayout` will refer to `:ha-client`'s ids (`RoomId`, `ControlId`), so the dependency is `api`.
- **The boundary** is the one the glossary fixes, and it lies inside `:ha-client`. Home Assistant terms live only in `internal` types in `haclient.protocol`. The one file `haclient/HomeMapping.kt` turns them into app terms, and a `Command` into `call_service`. Explicit API mode makes every public declaration of `:ha-client` a deliberate act, so a protocol type cannot leak by default. `:layout`, `:design` and `:app` never see a Home Assistant word.
- Rejected alternatives:
  - Domain types in `:layout`, with `:ha-client` depending on it. That turns the brief's order around, and the client would depend on self-setup.
  - A separate model module. The brief fixes four modules.
  - `:layout` independent of `:ha-client`, with `:app` mapping between them. That gives a second boundary and duplicate types.
- `:design` depends on nothing of ours. `:app` declares every module it uses directly.

## 3. Static analysis and the one check task

**The check task is Gradle's own `check`:** `flock /tmp/zuhause-gradle.lock ./gradlew check`. It is the standard name, so nobody has to learn a new one. Run from the root, it runs:

| Part | Where | Setting |
|---|---|---|
| Token check | root `tokenCheck` | see 4 |
| Kotlin compiler | all modules | `allWarningsAsErrors = true`; explicit API mode in `:ha-client`, `:layout`, `:design`. The warning text shows only with `--info` |
| detekt 2.0.0-alpha.7 with type resolution | `detektMain`/`detektTest` in the JVM modules, `detektDebug`/`detektDebugUnitTest` in the Android modules, added to `check` | `allRules = true` on top of the defaults, `warningsAsErrors: true`, plus the ktlint formatting rules (`dev.detekt:detekt-rules-ktlint-wrapper`, the same version) |
| Android Lint | every module (JVM modules through `com.android.lint`) | `warningsAsErrors = true`, `checkAllWarnings = true`; `:app` has `checkDependencies = true`, so its run covers every module |
| Unit tests | `test` (the debug variant on Android) | none exist yet |

- Time: about 50 s from a clean tree with no build cache (186 tasks). An incremental run takes a few seconds.
- detekt's own hook adds only its analysis *without* type resolution (`detekt`, `src/main` and `src/test` only) to `check`. I read this in `DetektPlain.kt` at tag v2.0.0-alpha.7. That is why the typed tasks are wired in. In the Android modules the debug variant covers every source set (`src/debug` included, where the catalog will live). The release, `nonMinifiedRelease` and `benchmarkRelease` variants hold the same sources.
- Rules turned off, each with its reason in `config/detekt/detekt.yml`:
  - `AbsentOrWrongFileLicense`.
  - The three `Undocumented*` rules: comments are rare.
  - `BooleanPropertyNaming`: Compose's `enabled`/`selected`.
  - ktlint's `FunctionName`: it duplicates `FunctionNaming`, which ignores composables.
  - `RedundantVisibilityModifier`: detekt's Android variant tasks are not told about explicit API mode. Only JVM `main` compilations get it (`SharedTasks.kt`, `if (compilation.name == "main")`).
- Rules tightened: `ForbiddenClassName` carries the glossary's banned name words as globs. `Model` is left to review because `ViewModel` is allowed.
- Rule loosened: `MagicNumber` ignores property declarations, because a named property is a named number.
- Duplicate work accepted: library lint runs on its own and again inside `:app`'s lint, and detekt's plain task runs next to the typed ones. Each costs seconds. Removing them would mean fighting the plugins' wiring.
- **The pure Kotlin modules compile against the JDK 8 API** (`jvmTarget = 1.8`, `-Xjdk-release=1.8`). Measured: against the JDK 21 API, Kotlin compiles `list.removeFirst()` to `java.util.List.removeFirst`. That method does not exist below Android 35, so the app crashes there. Lint (both runs, with checkDependencies) does not report it, because NewApi is not applied to JVM modules, although lint does analyse their sources. With `-Xjdk-release=1.8` the same call goes to the Kotlin stdlib, and a JDK 17 API (`HexFormat`) no longer compiles. JDK 8 is the closest JDK API to what minSdk 29 offers. Evidence: `evidence/skeleton/jdk-api.log`.
- Verified on planted violations, each removed afterwards:
  - a raw colour → token check and detekt `MagicNumber` (`check-fails-on-planted-colour.log`)
  - `println` in `:layout` → detekt `ForbiddenMethodCall` (`detekt-planted.log`)
  - a deprecated call → `-Werror` (`werror-planted.log`)
  - `SimpleDateFormat` in `:ha-client` → lint in `:ha-client` and in `:app` (`jdk-api.log`)
  - the portrait lock → lint, see 6

## 4. Token check

**Mechanism.** One small task, `tokenCheck`, sits in the root `build.gradle.kts`, and the root `check` depends on it. Without a type of its own it needs no `buildSrc`. It scans every module except `:design`: Kotlin under `*/src/**` and resource XML under `*/src/**/res/**`. It skips comment lines, `//` tails and `<!-- -->`. It fails with `file:line: kind: code` for each finding:

- **raw colour:** `Color(`, `Color.<anything>` (`Color.Red`, `Color.Transparent`, `android.graphics.Color.parseColor`), hex literals of 6 or 8 digits (`0xFF112233`), `#rgb`… up to `#aarrggbb`
- **raw dimension:** any `.dp`, `.sp` or `.em`, `Dp(`, `DpSize(`, `DpOffset(`, `TextUnit(`, `Dp.<anything>`, XML `16dp`/`sp`/`px`
- **raw text style:** `TextStyle(`, `TextStyle.<anything>`, `Font`, `FontWeight`, `FontFamily`, `FontStyle`, and named arguments `fontSize=`, `fontWeight=`, `fontFamily=`, `fontStyle=`, `lineHeight=`, `letterSpacing=`

**Compile-time enforcement next to it.** `:app` does not depend on Material 3, so `MaterialTheme.colorScheme` and `typography` cannot be used outside `:design`. When `:design` adds Material 3, it must add it as `implementation`, never `api`, to keep it that way.

**Proof.** A planted file with fourteen forms (twelve in Kotlin, two in XML) gave fourteen findings. The comment line and the two token uses (`AppTheme.palette.surface`, `animateColorAsState(...)`) gave none (`token-check-all-forms.log`). `check` failed on `Color(0xFF3366CC)` in `HomeScreen` and passed again once it was removed.

**Limits.** It is a text match. It does not see through aliases (`import …Color as C`) or values built through a non-colour API. A `#123` in a string would be a false positive, but copy lives in string resources and is calm. Code review covers the rest.

**Rejected alternatives:**
- detekt `ForbiddenMethodCall` with type resolution. It is precise, but it needs about sixty signatures (one for each `Color`/`FontWeight` companion constant), and it cannot see XML.
- `ForbiddenImport` of `Color`/`Dp`/`TextStyle`. It would also ban these as types, which is broader than raw values.
- A custom detekt or lint rule module. That means more code, on detekt's alpha API.

## 5. `:app`, `:design` and resources

- **The title lives in one place:** `app_name` in `app/src/main/res/values/strings.xml`, with `translatable="false"`. It is used only as the manifest label.
- **Languages.** `androidResources { generateLocaleConfig = true; localeFilters += en, de }`, and `res/resources.properties` sets `unqualifiedResLocale=en`. The system's per-app language setting follows the `values-*` folders, and the APK keeps only English and German resources from libraries. There is **no `values-de` yet**: the only string is the title, which is the same in both languages and must stay in one place. An empty file would be a placeholder. The first translatable string creates `values-de/strings.xml`.
- **Single activity:** `MainActivity` (`ComponentActivity`, `enableEdgeToEdge()`, `setContent { AppTheme { HomeScreen() } }`). `home/HomeScreen.kt` fills the screen with `AppTheme.palette.surface`. No navigation yet: one destination needs no back stack, and Navigation 3 comes with the architecture decision.
- **Portrait first:** `screenOrientation="portrait"`, with `tools:ignore="DiscouragedApi,LockedOrientationActivity"` and the reason in the manifest. Landscape is not designed for the beta (brief 3.9), and from Android 16 on large screens ignore the lock, so rotation still has to lose nothing there. *Revisit with the tablet and landscape scope.*
- **Stub tokens, in their final place:** `design.palette.Palette` (a colour-role data class, so far only `surface`), with internal `lightPalette`/`darkPalette`. The provider is `AppTheme(content)` with `AppTheme.palette`, and `LocalPalette` is private. The palette algorithm will replace the two fixed palettes, and the specification will add the colour roles and the other token groups.
- **Platform resources sit in `:design`, so raw values exist nowhere else:** the launcher icon (`mipmap-anydpi/icon_launcher`, with vector layers `icon_launcher_background` and `icon_launcher_foreground`) and the window theme `Theme.App`. The theme has light and night variants, and its `window_surface` equals the palette's surface, so the window and the first frame match. The icon glyph is a stub for the specification to replace.
- **Release:**
  - R8 with `isMinifyEnabled` and `isShrinkResources`, using `proguard-android-optimize.txt`.
  - `proguard-rules.pro` strips every `android.util.Log` call (`-assumenosideeffects`) and makes `isLoggable` false (`-assumevalues`). Measured in the release dex: **0 `android.util.Log` call sites**. Six `System.out.println` sites remain inside Compose UI (`FocusOwnerImpl`, `AndroidComposeView`, `OwnerSnapshotObserver`), on debug paths behind flags that are off by default. Our own code cannot call `println` (detekt).
  - The release APK is **unsigned**. Signing belongs to the delivery route and its keystore.
- **Startup profile wiring:**
  - `profileinstaller`, which installs profiles from sideloaded APKs too.
  - The `androidx.baselineprofile` plugin in `:app` with `dexLayoutOptimization = true`. This is the startup profile: R8 puts startup code first in the DEX.
  - Still to come, with the emulator run: a `:baselineprofile` module (`com.android.test` + `androidx.baselineprofile`, `targetProjectPath = ":app"`), whose generator rule sets `includeInStartupProfile = true`, and `baselineProfile(project(":baselineprofile"))` in `:app`'s dependencies.
  - Until then the APK carries the library profiles (`assets/dexopt/baseline.prof`, 2 903 bytes), and DEX layout has no startup rules to use.
- **Dependencies and why each is there:**
  - Compose BOM: one version set. `:design` exports it with `api` because its `api` artifacts have no version.
  - `compose-runtime` and `compose-ui-graphics` (`api` in `:design`): its public API uses `@Composable` and `Color`.
  - `compose-foundation`: `isSystemInDarkTheme`, and `Box`/`background` in `:app`.
  - `activity-compose`: `setContent`, `enableEdgeToEdge`.
  - `profileinstaller`: see the startup profile above.
  - Build-only: detekt and its ktlint rules.
  - Nothing else. Coroutines, serialization, Navigation 3, lifecycle and Material 3 get catalog entries when the first code uses them, with the versions from `versions.md`.
- `versionCode = 1`, `versionName = "0.1.0"`. The update mechanism's owner decides the scheme.

## 6. Open points

- detekt 2.0.0-alpha.7 is an alpha, and the only line that reads Kotlin 2.4. When Kotlin 2.5 lands (December 2026), detekt may lag behind, and then Kotlin stays on 2.4.
- K2 no longer warns about an unused local variable, so `-Werror` does not catch it. detekt's `UnusedVariable` (active) covers it.
- AGP prints "Unable to strip … libandroidx.graphics.path.so" because no NDK is installed. It is harmless: the library is packaged as shipped.
