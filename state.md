# State

Lead-maintained. Facts other agents need. Details live in the linked notes.

## Environment
- Sandbox: 4 CPUs, 15 GB RAM. Workflow agents: 2 concurrent. One Gradle build at a time: `flock /tmp/zuhause-gradle.lock ./gradlew ...` (always the wrapper; system Gradle 8.14 cannot configure this build).
- Repair after a sandbox reset: `bash /home/user/Eule-workspace/evidence/toolchain/setup-sandbox.sh` (SDK at /opt/android-sdk, Maven Central mirror in /root/.gradle/init.d/maven-central-mirror.gradle). Then start Docker (`dockerd &`) and the instances (`python3 home-assistant-instances/instances.py start all`). Python check: `/tmp/zuhause/instance-tooling/venv/bin/ruff check home-assistant-instances` (ruff 0.17.6; recreate the venv with `python3 -m venv /tmp/zuhause/instance-tooling/venv && /tmp/zuhause/instance-tooling/venv/bin/pip install ruff==0.17.6`). actionlint: `docker run --rm -v /home/user/Eule:/repo:ro -w /repo rhysd/actionlint:1.7.12`.
- GitHub: `hazymorning/Eule` is public; push works for `dev` and `workspace`. Only the lead pushes. Workflow runs, logs and artifacts are readable through the GitHub tools (artifacts via a temporary download URL fetched with curl).
- Commit identity: hazymorning <302314336+hazymorning@users.noreply.github.com>, unsigned, set in both checkouts.

## Build
- Token check: outside :design, raw colours, dimensions, text styles and (in :app outside the harness) any number other than 0 and 1 are rejected. Test plants in the scratch build /tmp/zuhause/review-fixes/tokencheck, never in the checkout.
- Check before every commit: `cd /home/user/Eule && flock /tmp/zuhause-gradle.lock ./gradlew check` (token check, Kotlin -Werror, detekt 2.0.0-alpha.7 + ktlint rules, Android Lint warnings-as-errors, unit tests).
- Release APK: `./gradlew assembleRelease` -> app/build/outputs/apk/release/app-release-unsigned.apk (R8, resource shrinking, no logging).
- Versions (verified 2026-11-30, table in evidence/toolchain/versions.md): Gradle 9.9.3, AGP 9.5.3 (built-in Kotlin), Kotlin 2.4.21, Compose BOM 2026.11.01 (M3 1.5.0), Navigation 3 1.2.2, lifecycle 2.11.1, activity-compose 1.13.0, coroutines 1.11.0, serialization 1.13.0, OkHttp 5.5.1, Robolectric 4.18.1, detekt 2.0.0-alpha.7. compileSdk 37.2 (`release(37) { minorApiLevel = 2 }`), targetSdk 37, minSdk 29.
- Modules: :ha-client, :layout (Kotlin/JVM, explicit API, JDK 8 API), :design (Android library, explicit API), :app, :emulator-run (com.android.test: device scenarios and startup profile generator).
- Title: `app_name` (untranslatable) in app/src/main/res/values/strings.xml. German strings: app/src/main/res/values-de/strings.xml.

## Home Assistant instances
- HA 2026.11.3 in Docker: tidy http://127.0.0.1:8123 ("Maple House", English, 10 areas on 3 floors, every card type, weather), grown http://127.0.0.1:8124 ("Haus Berger", German, 3 areas, no floors, 89 devices, 329 states, 13 unavailable, duplicates, groups). Emulator reaches them at 10.0.2.2:<port>.
- `python3 home-assistant-instances/instances.py reset|start|stop|show|add-device|remove-device|set-state|set-available|call|export|ws ...` (run from /home/user/Eule). Reset rebuilds from nothing (~15 s tidy, ~50 s grown).
- Access tokens: /tmp/home-assistant-instances/<instance>.access_token (renewed on reset; override HOME_ASSISTANT_INSTANCES_DIR). Test owner: `owner` / `owner-test-password`.
- Fixtures: /home/user/Eule-workspace/evidence/ha-lab/fixtures/{tidy,grown}/<command>.json.

## Test budget (brief 8: well under a tenth of app code)
- 2026-12-01, dev 44d227f, Kotlin lines: main 26 141. Test sources (src/test*, src/testFixtures) 2 880 = 11.0 %; of these the render harness (app/src/testDebug/**/render/) 530 and the live checks with their sign-in stand-in (app live/, ha-client testFixtures) 754. Without the harness 9.0 %; tests proper 1 596 = 6.1 %. Count: `find . \( -path '*/src/test*' -o -path '*/src/testFixtures*' \) -name '*.kt' -not -path '*/build/*' | xargs cat | wc -l` against `-path '*/src/main/*'`.

## Render harness
- `flock /tmp/zuhause-gradle.lock ./gradlew :app:render [-Prender.specimen=home] [-Prender.state=connected] [-Prender.instance=tidy,grown] [-Prender.theme=light,dark] [-Prender.fontScale=1.0,2.0] [-Prender.phone=small,large] [-Prender.dir=...]`. Output <dir>/<specimen>-<state>-<instance>-<theme>-<fontScale>-<phone>.png; default dir /tmp/renders (agents pass `-Prender.dir=/tmp/zuhause/<topic>/renders`). Register specimens and their states in app/src/testDebug/kotlin/.../render/Specimens.kt. Phones: small 360x640 dp, large 448x997 dp.

## :ha-client (package io.github.hazymorning.zuhause.haclient)
- Entry: `HomeAssistantClient(lastKnown, routes, announcements, localNetworkAllowed, isStarted, packageName, errorDuration, scope)`. Outputs (StateFlow): home, connection, signIn, revocations, activeAddress, servers, homeOnlyAway. Calls: send(Command), restore(signIn, revocations), suspend check(address), suspend signInRequest(server | address) (null = NotFound), suspend completeSignIn(request, code), signOut(), suspend image(path), suspend still(ControlId).
- Home fields: name, language, levels, rooms, devices, controls, weatherControls, weather, prior (asked once after sign-in, then kept), states, pending, errors. ControlId holds the entity id. Reconnect: 1, 2, 4, 8, 16, then 30 s, each ±20 %.
- Test seams: `recordedHome { command -> json }` (public in :ha-client main, by the layout decision 8.10) maps recorded command results to a Home; in testFixtures (never shipped): `signedInClient`, `liveHome`, `machineClient` sign in as the instances' owner. Recorded tidy frames: ha-client/src/test/resources/tidy/.
- Live check (not in check, about 40 s, stops and starts tidy): `flock /tmp/zuhause-gradle.lock ./gradlew :ha-client:liveCheck`. Evidence: evidence/ha-client/.
- Open for :app: Capabilities.needsCode (brightness-and-edit-mode §9) is not in :ha-client yet; the architecture decision still needs the brightness §9 amendments (finishEditing/withoutUndo removed, App.change(step), send(…, isUse), undo kept across Done) before the :app shell is built.

- Later outputs and commands: `discoveryDue: StateFlow<Boolean>` (when :app runs network discovery; the 10 s window after a local route change or a return to the screen is private); `Capabilities.needsCode` (lock with code_format and no default code); `Command.Lock/Unlock(controls, code = null)`. `image`/`still` answer null for any address OkHttp cannot parse.
## :layout (package io.github.hazymorning.zuhause.layout)
- `SelfSetup.generate(home, SetupInput): GeneratedLayout`; `GeneratedLayout.proposal` (non-null only when the room proposal is due); `GeneratedLayout.with(changes): HomeLayout` (rooms, favourites, weather, statusCards); `GeneratedLayout.move(changes, subject, into, before)` and `addCard(changes, control, into)` return the edit step; `List<LayoutChange>.compact/reset(scope)/count(scope)(generated)`.
- `LayoutChangeRecord(version, serverId, changes, undo, proposalAnswer)` (layout_changes.json; its Json needs `allowStructuredMapKeys = true`): `with(change|step, generated)`, `reset(scope, generated)`, `undone()`, `canUndo` (20 steps). `UseRecord` (use.json): `counted(keys, now)` per use; at cold start or after 30 min in the background `rerank(generated, unavailable, now)`, then generate again; copy Home.prior into it once.
- `SetupInput(createdRooms, proposal, use, roomWords, leftOutWords, sizeRules, groupingMinCards = 7, favouriteSlots = 4)`. Words: app/src/main/res/values{,-de}/room_words.xml (17 room classes, left-out words and phrases); :app reads both languages with createConfigurationContext. `RoomId.More` = "@more".
- Tests: 17 cases in layout/src/test on fixtures in layout/src/test/resources/{tidy,grown}/ (exported live with instances.py export); rewrites (withoutDevice, devicesLinked, withoutRooms, …) in :ha-client testFixtures. Evidence: evidence/layout/generated.md.
- Open for :app: the architecture decision still describes the old surface (`generate(home, useAtStart, now())`, undo "cleared on Done") and needs the layout 8.8 surface and the brightness §9 amendments before the :app shell is built. `CardSize` is declared in :layout and :design (see decisions.md); :app maps them in one place.

## :app core (package io.github.hazymorning.zuhause; architecture decision with amendments 1 to 35)
- App.kt: `state: StateFlow<AppState>`, `backdropImages`, `start()`, `stop()`, `send(command, subjects, isUse = true)`, `signOut()`. App.kt is at 300 lines and 11 functions (detekt maximum); edit verbs are added with edit mode. Reducers in AppState.kt (`isRestored`, `isReranking`, `server`, `homeOnlyAway`, `isUnreachable`, `lastKnownAt`, `setupInput`, `backdrops`).
- Stores (StoredFiles.kt): sign_in.json and revocations.json in noBackupFilesDir, sealed with a Keystore AES-GCM key (Encryption.kt, alias sign_in); home.json, layout_changes.json, use.json in filesDir; backdrops/backdrops.json owned by BackdropImages. `Store(file, serializer)` or `Store(file, encode, decode, encryption)`; `write` returns Boolean. Backup rules back up only layout_changes.json and use.json.
- Cold start: MainActivity holds frames with a pre-draw listener while `!isRestored || isReranking`; self-setup runs on Dispatchers.Default (amendment, generate takes 4 to 11 ms on a desktop JVM).
- Phone inputs: connect/PhoneRoutes.kt (`routes()`, `isLocalNetworkAllowed()`), connect/Discovery.kt (`announcements(...)`, NSD on three platform paths). Words: SetupWords.kt. Card size rules: card/CardSizes.kt (to hold the one CardSize mapping when a card is first drawn).
- Room pictures: room/RoomPictures.kt fetches each room picture once, scales it down and keeps it in filesDir/pictures (replaced BackdropImages and the backdrop palette in draft 2).
- Manifest: INTERNET, ACCESS_NETWORK_STATE, ACCESS_LOCAL_NETWORK, CHANGE_WIFI_MULTICAST_STATE; cleartext and user CAs allowed in the base config; WebView Safe Browsing off and metrics opt-out.
- Live check (not in check, about 45 s, both instances running): `flock /tmp/zuhause-gradle.lock ./gradlew :app:liveCheck`. Evidence: evidence/app-core/live-check.md.
- Open for later phases: emulator check of the held frame after 30 min in the background and of a busy Keystore; a failed sign-in write is not retried.
- Update (package update, decisions/update-mechanism.md with amendments 1 to 13): checks, downloads, verifies and stages; `leave()`, `install()`, `download()`, `acknowledge()` wait for LeaveEffect and the Settings rows. `UpdateError.NoSpace` needs Settings copy (S7). Its live check is not in the repository: evidence/update/live-check/ (copy in, run `:app:liveCheck --tests '*UpdateLiveCheck'`, delete; serves /tmp/zuhause/update/served).

## For the next spec owner (lead decisions the specification must reflect; close them and record it in your round file)
- components 2 (card states): the pending state and the error follow the client (decisions.md 2026-12-01 App core follow-ups). Remove `Timing.commandTimeout` and the 5 s rule; say: when the client ends the command without the expected state (an error answer, no effect within 5 s of the answer, no answer within 10 s), the card returns to its real state and says why.
- components 5.5 (ConnectionNotice): add the home-only case (`connection_notice_home_only`) for `homeOnlyAway`: the saved server is reachable only at home and the phone is away (sign-in decision, amendments). Specify its copy in English and German.

## Device run and release (see decisions/device-run.md)
- check.yml runs on every dev push; when the push changes app/version.properties or release.yml it calls release.yml with the APK its Gradle job checked. A push that changes app/version.properties or emulator-run.yml starts the emulator run. Gradle download retries: gradle.properties.
- Emulator results: job log step "Summarise the frame statistics"; artifact `emulator-run` (screenshots, recordings, benchmark JSON, traces, logcat, packages.txt), artifact `startup-profile`. First green run 46619004424 (c7fcd90, 6 min 39 s): evidence/device-run/first-run.md. Rerun a run: `gh api -X POST repos/hazymorning/Eule/actions/runs/<id>/rerun` (untested).
- Android 17 (API 37): reaching local addresses (10.0.2.2, LAN) needs the ACCESS_LOCAL_NETWORK runtime permission. The test APK declares it and the workflow grants it; the app must declare and request it (phase 3), and the emulator run must grant it to the app package.
- The emulator image (google_apis 37.0 x86_64) has Chrome (Custom Tabs possible; first-run screens untested).

## Phase
- Phase 0 (foundation): gate passed 2026-12-01 (builds, renders through the harness, reaches both instances from the harness and from the emulator; delivery route and keystore draft proven; glossary and all seven shaping decisions recorded).
- Phase 1 (design): stopped after critique round 1 on the owner's word (decisions.md 2026-12-01 "drafts first, design later"). The :design kit and spec/ are the base for the screens; design improves through draft feedback.
- Phase 2 (core): :ha-client, :layout, :app core and backdrop pipeline done 2026-12-01 (each built, fresh review, fixes; live checks pass). Non-screen parts of phase 3 done 2026-12-01 (client follow-ups, App shape amendment 36, update mechanism without S7/S8; fresh review, 7 of 7 fixed; dev 44d227f). Next: the app shell with the room transition, after the phase 1 gate.

## Blockers
- none

## Handover list
- Draft releases to delete: 0.1.0-draft.2 to 0.1.0-draft.5; deleting releases is refused to this environment (HTTP 403).
- Branches to delete: `claude/apk-acceptance-report-jbh44x` (remote, created by the environment, points at the initial commit), `workspace` (notes; contains third-party screenshots in history).

## Draft 1 (dev a0664ca, 0.1.0-draft.1, versionCode 2)
- Screens on dev: shell (Navigation 3, room overlay), Home, All rooms, Room, every card sheet, Connect with sign-in and the room proposal, Settings with the update rows and notice, a settings button on Home. Evidence: evidence/main-screens/draft-1.md, evidence/connect/README.md, evidence/sheets/README.md, evidence/settings/settings.md.
- Release: versions with a suffix become draft releases v<name> with the APK alone (release.yml); plain versions publish with update.json.
- Emulator: SignInScenario.tidy signs in at 10.0.2.2:8123 and opens a room; screenshots in the emulator-run artifact under scenarios/.
- Open for later drafts: edit mode and the first-start hint; screen-level error (screens 11.4) and first load failed (7.5); the full room transition (morph channels); climate modes, kelvin range, media extras, last-changed times; Cancel on the sign-in page shows no line; copy not in copy.md (connect_search, connect_local_network_reason, connect_error_*, NoSpace); LeaveEffect.kt and the Scene files differ from the decisions because of detekt's file rules.

## Draft 2 (dev d6184c4, 0.1.0-draft.2, versionCode 3)
- Built to the owner's design reference (decisions.md, "The owner's design reference replaces the earlier screens"; reference in evidence/design/reference/zuhause-spec/, ignored).
- :design: `ZuhauseTheme` (`Zuhause.colours`, `Zuhause.type`; accents Moss, Bronze, Fjord, Clay), components in the packages card, control, media, weather, room, navigation, sheet, settings, remote, state; glyphs `glyph_*` from design/icons/convert.py; Plus Jakarta Sans and DM Sans with their OFL in assets/licences. Specimen `kit` (9 pages) renders through the harness (`-Prender.locale=de`). The old kit, its palette and Figtree are gone.
- :app: five tabs (Home, Music, Remote, Lights, Favourites) on one Navigation 3 back stack; Settings, Connect and the proposal outside the tabs; card/DeviceCards.kt (two per row, speakers and TVs full width); media package (players, PlayerCard, PlayerBar, `SheetKey.Player`); `App.picture`; the accent is `LayoutChange.SetAccent`; the star in a sheet pins through the layout's Pin/Unpin.
- :ha-client: media (volume, mute, source, group, `Join`/`Unjoin`, skip), `Control.remote` with `Command.PressKey` (remote.send_command, or webostv.button), `ControlState.Calendar` with `Home.nextEvent`, weather extras, climate modes, kelvin range; live check ha-client testFixtures LiveDevices.kt. tidy: 61 devices, 177 states.
- Test tags: design/TestTags.kt; the app root and every sheet set testTagsAsResourceId. SignInScenario tours every tab, Living Room, the ceiling light sheet, the weather sheet and Settings in light and dark (artifact emulator-run, scenarios/).
- Numbers before and after the CI work: evidence/ci/proof.md.
- Open: test code 13.7 % of app code (brief 8; phase 4); draft-1 installs keep filesDir/backdrops; the All rooms choice is lost on a cold start; the accent resets on sign-out; at font scale 2.0 a long address breaks mid-word; the calendar stand-in has no event after 23:45.
- Draft 2 crashed after sign-in in the emulator run 46802337746: the client read HTTP bodies on the caller's thread, and pictures loaded from the main thread hit NetworkOnMainThreadException. 462a7ca reads every answer whole on OkHttp's thread; draft 3 (004f0eb, 0.1.0-draft.3, versionCode 4) carries the fix.
- Draft 4 (ca53c8b, 0.1.0-draft.4, versionCode 5): a bar fades in behind the status bar once Home scrolls (design StatusBarScrim), the briefing breaks only between its phrases, and the tour scrolls Home to its top before tapping it. Check 46807710626 and emulator run 46807710547 green: the tour's 23 screenshots in light and dark.
- Draft 5 (cb57ab5, 0.1.0-draft.5, versionCode 6): motion, the Kamea name and icon, the in-window sheet, edit mode, room pictures, grouping. The owner's verdict: sliders that jump back, Home that will not scroll to its end, no remove in edit mode, no language choice, editing only on Home.

## Draft 6 (dev db2a510, 0.1.0-draft.6, versionCode 7)
- Causes found by the emulator checks (emulator-run UseChecks, ScrollChecks, SliderChecks; run 46932135063): NavDisplay keeps an entry's content from when its key joined the back stack, so screens kept the bar padding and the players of that moment. Home after Settings kept a padding without the navigation (its end stayed under the bars); Music kept its players (a volume fell back to the old value once the slider's hold ended). 91f1c8f passes State and reads it when the entries show.
- Slider value model rememberSliderValue: holds the value let go until Home Assistant reports, Timing.settle at most. The look stays the reference's thin track and round handle (decisions.md 2026-12-02 "The design reference binds the look").
- Edit mode in every tab with remove badges and Removed; language and appearance in Settings; search; hourly forecast; thermostat and blind buttons on cards; camera stills; seek; volume keys; touchpad swipes; predictive back for sheets; tab re-tap to top; All off undo; launcher shortcuts with a per-install token.
- Open: swipe between rooms, sensor history, haptics and TalkBack actions on cards (helpers still on them).
