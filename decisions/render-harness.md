# Render harness and the first Home Assistant connection

Written 2026-11-30. The code is on `dev`, commits `cd2cf78`..`54d460a`. Evidence: `evidence/phase0/renders/` and `evidence/phase0/render-harness/`.

## 1. The command

```
cd /home/user/Eule && flock /tmp/zuhause-gradle.lock ./gradlew :app:render [-Prender.<name>=<a,b,...> ...]
```

| Property | Values | Left out |
|---|---|---|
| `render.screen` | registered screens (now: `home`) | every screen |
| `render.state` | states of those screens (now: `connected`) | every state |
| `render.instance` | `tidy`, `grown` | both |
| `render.theme` | `light`, `dark` | both |
| `render.fontScale` | any number, such as `1.0`, `1.3`, `2.0` | `1.0` and `2.0` |
| `render.phone` | `small` (360 x 640 dp, xhdpi, 720 x 1280 px), `large` (448 x 997 dp, xxhdpi, 1344 x 2991 px) | both |
| `render.dir` | output directory | `/tmp/zuhause/renders` |

- Each property takes a comma-separated list, and the task renders every combination. With no properties it renders everything registered: today that is 16 PNGs in about 12 s with a warm daemon.
- Files are named `<screen>-<state>-<instance>-<theme>-<fontScale>-<phone>.png`, for example `home-connected-grown-dark-2.0-small.png`. Gradle prints one line per render and the output directory at the end.
- An unknown value fails before anything renders and lists the known ones ("Unknown phone medium. Known: small, large"; "No requested screen has the state offline"). A rejected access token fails that render with the server's message. A missing token file names the reset command.
- Access tokens are read from `$HOME_ASSISTANT_INSTANCES_DIR/<instance>.access_token` (default `/tmp/home-assistant-instances`), the same place `instances.py` writes them (renamed in `0306fd9`, see `instance-tooling.md`). Addresses: tidy `http://127.0.0.1:8123`, grown `http://127.0.0.1:8124`.
- The task never counts as up to date and is never cached (`doNotTrackState`), because each run reads the live instance.

## 2. How it is built

- **Place:** `app/src/testDebug/kotlin/io/github/hazymorning/zuhause/render/`. Robolectric runs only in an Android unit-test source set. The debug unit-test set is not shipped, and the release unit tests do not compile it.
- **It is not a test, and `check` does not run it.** `testOptions.unitTests.all` excludes the `render` package from `testDebugUnitTest` and sets `failOnNoDiscoveredTests = false`. Without that setting Gradle 9 fails a test task that has sources but runs no test. `check` still compiles the harness and runs detekt (typed) and lint on it. The `render` task is a `Test` task with the classpath and classes of `testDebugUnitTest`.
- **Live data, through the app's own code.** For each render the harness calls `HomeAssistantClient(address, accessToken).fetchHome()` from `:ha-client` on a real OkHttp WebSocket inside the Robolectric JVM. It passes the resulting `Home` to the screen's state.
- **Real configuration.** `RuntimeEnvironment.setQualifiers("<size>-<night|notnight>-<density>")` and `RuntimeEnvironment.setFontScale(...)` are set before the activity is created (`Robolectric.buildActivity(ComponentActivity)`). So `isSystemInDarkTheme()`, resources and Android's non-linear font scaling all behave as on a phone. Measured: at 2.0 the 14 sp default text grows 1.87 times (14 sp becomes 26 dp, Android 14's curve), not 2.0 times. Then `enableEdgeToEdge()`, `setContent { AppTheme { … } }`, and `captureToImage()` with native graphics and `robolectric.pixelCopyRenderMode=hardware`.
- **Plug-in point:** `RenderScreens.kt` is a list of `RenderScreen(name, states)`, where each state is a `@Composable (Home) -> Unit` that turns the live home into the screen in that state. A new screen (room, sheets, edit mode, catalog) or state (loading, offline, reconnecting, error, unavailable, unknown) is one new entry there. The harness, the task and the parameters stay as they are. A state that needs more than the live `Home`, such as a connection state, builds it from the `Home` inside its lambda.
- **Not a golden-image suite.** Nothing is compared and nothing is asserted. The PNGs are for looking at.
- **Phones** come from the SDK's own device definitions (`cmdline-tools/latest/lib/sdklib/sdklib.core.jar`, `devices.xml` and `nexus.xml`). Small is Android Studio's "Small Phone" (720 x 1280, xhdpi). Large is the "Pixel 10 Pro XL" (1344 x 2992, xxhdpi; 997 dp rounded down).
- **APIs checked in the artifacts, not recalled:**
  - `RuntimeEnvironment.setQualifiers`/`setFontScale` in `shadows-framework-4.18.1.jar`.
  - `ParameterizedRobolectricTestRunner` recomputes its parameters inside the sandbox class loader and needs a collection of arrays. Read in the bytecode of `computeParams`, `robolectric-4.18.1.jar`.
  - `androidx.compose.ui.test.junit4.v2.createEmptyComposeRule` in `ui-test-junit4` 1.13.0. The v1 rules are deprecated (`versions.md`).
  - `ActivityController` is `AutoCloseable`.

## 3. `:ha-client`: the smallest real start

- Public API: `HomeAssistantClient(address: String, accessToken: String)` with `suspend fun fetchHome(): Home`, and `data class Home(name: String)`, the first field of the glossary's `Home` (its "home name").
- `fetchHome` opens the WebSocket at `<address>/api/websocket`. It waits for `auth_required`, sends `auth` with the access token, and expects `auth_ok`; `auth_invalid` throws with the server's message. It then sends `get_config` with id 1, reads the matching `result`, and closes with 1000. Protocol types are `internal` in `haclient.protocol`, named as the glossary fixes (`AuthMessage`, `AuthOkMessage`, `ResultMessage`, `ConfigJson`, …). `HomeMapping.kt` turns `location_name` into `Home.name`.
- Read in Home Assistant 2026.11.3 (`/tmp/zuhause/ha-lab/src/homeassistant`):
  - `components/websocket_api/auth.py`: the `auth_required`, `auth`, `auth_ok` and `auth_invalid` frames and their fields.
  - `messages.py`: `result_message` and `error_message` (`id`, `type`, `success`, `result`, `error.code`, `error.message`).
  - `commands.py` `handle_get_config`, and `core_config.py` `as_dict`, which carries `location_name`.
- **Why OkHttp 5.5.1** (version verified in `evidence/toolchain/versions.md`):
  - Android and the JDK 8 API offer no WebSocket client; `java.net.http` is JDK 11 and not on Android.
  - A hand-written RFC 6455 client means the upgrade handshake, masking, fragmentation, ping and pong, the close handshake and TLS: hundreds of lines to own, in the one place where silent errors are costly.
  - Ktor's client needs an engine underneath (OkHttp or CIO) plus ktor-io: more dependencies for the same job.
  - OkHttp also covers the REST that remains (the token endpoint and images), and its `pingInterval` detects a dead link.
- **What OkHttp brings to the APK, measured:**
  - The release APK grows from 1 078 386 to 1 170 236 bytes. Most of that is `assets/PublicSuffixDatabase.list` (132 737 bytes); R8 removes OkHttp's code while the app does not call it yet.
  - The `INTERNET` permission, which the app needs anyway.
  - One `androidx.startup` meta-data entry (`okhttp3.internal.platform.PlatformInitializer`) in the provider that profileinstaller and lifecycle already use.
  - `okhttp-android` is the variant Android consumers resolve. The JVM module resolves `okhttp-jvm`.
- **Two findings while building it:**
  - detekt's typed analysis does not run the serialization compiler plugin, so `ServerMessage.serializer()` was unresolved there ("2 compiler errors found during analysis"). The code uses the reified `json.decodeFromString<ServerMessage>(…)` and `encodeToString<ClientMessage>(…)`. The explicit `<ClientMessage>` keeps the `type` discriminator.
  - Lint's `SyntheticAccessor` (on through `checkAllWarnings`, run by `:app`'s `checkDependencies`) flagged private top-level helpers called from the class. They are now private members.
- **Left to the `:ha-client` owner (phase 2):**
  - One long-lived connection instead of one connection per `fetchHome`.
  - Error types: `auth_invalid` means the sign-in is gone, so the app returns to Connect.
  - Ping interval.
  - Sharing one `OkHttpClient`.
  - Whether `Address` becomes a type.
  - Ignoring unknown frame types once subscriptions exist; today an unexpected type fails decoding.

## 4. The first screen

- `HomeScreen(homeName: String?)` shows the name centred on `AppTheme.palette.surface`, in `BasicText`'s default style coloured `AppTheme.palette.onSurface`. `onSurface` is a new stub colour role in `:design`. Its values reuse the two existing stub values, swapped, so no new colour was invented.
- `MainActivity` passes `null`, because there is no sign-in yet and the shipped app cannot know any server. It shows the surface as before. The renders pass the live name. Phase 3 replaces this screen with Home.

## 5. Verified

- `check` passed on each of the four commits before they were made. `check` plus `:app:render` passed in a fresh worktree of `54d460a` with `--no-build-cache` (109 tasks, 16 renders: `clean-tree-check-and-render.log`). `assembleRelease` passed with no R8 warnings.
- All 16 renders were looked at. They show "Maple House" (tidy) and "Haus Berger" (grown) in light and dark, at 1.0 and 2.0, on the small and large phone. Text is real glyphs, dark text on light in light and light on dark in dark, and the 2.0 text is visibly larger.
- **Proof that the render is live:** tidy's `location_name` was set through `config/core/update` to "Maple House at the End of the Long Hill Road" (44 characters). Both phones were rendered at 2.0 (`renders/live-change/`), then the name was set back. `get_config` confirms "Maple House"; status is 175 and 329 states as scripted.
- Failure paths: a wrong access token gives "The server rejected the access token: Invalid access token or password". An unknown phone or state fails before rendering (`render-failures.log`).

## 6. Open points

- **The glossary's Tests row** says tests live only in `src/test/kotlin` of `:ha-client`, `:layout` and `:design`. The harness lives in `app/src/testDebug/kotlin/.../render/`: it is a tool, not a test, but it sits in a unit-test source set. Its package `render` is not in the glossary's list of `:app` packages either. Proposed glossary row: "Render harness: `app/src/testDebug/kotlin`, package `render`, run only by `./gradlew :app:render`; not a test." This is for the glossary owner.
- **Stub screen limit, seen in the live-change render:** a long name wraps left-aligned and runs to the screen edges. No spacing or text-style token exists yet, so there is no margin and no centred alignment without inventing one. Phase 1's tokens close this, and phase 3 replaces the screen.
- The harness uses Robolectric's SDK 37 runtime, while the app compiles against 37.2 (Robolectric has no minor-SDK runtime, per `versions.md`).

## Amendment (2026-12-01, with the :ha-client build)
The harness no longer reads the access-token files or opens its own WebSocket. It signs in as the instances' owner through `liveHome` from the :ha-client test fixtures (the same stand-in the live check uses), reads the home, and signs out after each render, which revokes the token. The lines above about `fetchHome`, `auth` with the access token and the token files describe the phase 0 state and no longer apply; the access-token files remain for `instances.py` and the emulator run.
