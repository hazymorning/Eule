# Build brief: Home Assistant app, to beta

Build a native Android app that controls a Home Assistant home. I am unavailable until it is done. This brief binds every agent and every thread.

## Parameters

- Working title **Zuhause**, changeable in one place. Package `io.github.<repository owner>.zuhause`.
- Android phone, portrait first. minSdk 29, target current.
- UI in English (default) and German.
- Write to me in German. Everything in the repository is English.
- Result: a signed release APK I can download on my phone, and one handover message.

## 1. Goal

The best of today's smart-home apps (the calm of IKEA Home smart, the room model of Apple Home, the light control of Philips Hue), simpler than any of them. After sign-in a finished, beautiful home is on screen with no setup, in Home Assistant or in the app. A six-year-old can use it. Everything automatic can be changed by touch and reset.

## 2. Working without me

- Running as a project: first save sections 2 and 4 to 10 verbatim as the project instructions and sections 1, 3, 11 and 12 in project memory, so every thread starts with them.
- Never ask me. Take the most reasonable reading, decide, record decision and reason in the notes.
- An unsolvable blocker goes into the notes with exactly what I must do; continue elsewhere. If the permission system rejects an action, take another route instead of trying variants.
- Notes (state, decisions, glossary, evidence) stay out of the history I keep: project memory and project files when running as a project, otherwise a never-merged branch `workspace`.
- Verify, do not recall. Kotlin, Compose, Navigation, the Android Gradle Plugin, SDK tooling and Home Assistant move faster than your knowledge. Read the official source before fixing a version or an API.
- Short of time or usage, cut scope from 3.9, never quality.
- Message me only at a passed phase gate or a blocker.

## 3. Product

### 3.1 Principles, in priority order

1. **Usable at once.** The app sets itself up from what Home Assistant already knows.
2. **Reduced.** Only what a household uses daily. When in doubt, leave it out.
3. **Child-proof.** One tile, one action. Large targets, image and icon before text, immediate feedback, nothing dangerous behind a casual tap.
4. **Flexible on demand.** One edit mode changes everything automatic and can undo it.
5. **Lightweight.** Home Assistant is the source of truth and executes. The app shows and triggers; it holds no automation, schedules or rules.

### 3.2 Structure

- **Home**, top to bottom: a header with a small time-of-day greeting and a useful status line ("All quiet" / "4 lights on · Patio door open"), tappable to the devices concerned; favourites, switchable in place; weather now and ahead, absent without a gap if no weather entity exists; rooms as large cards sliding sideways with the next one showing, each with backdrop, name, temperature if known, lights-on count and a room-light switch. From about six rooms, an "All rooms" grid one tap away.
- **Room** opens from its card as a full-screen view: name and room controls (lights, brightness) on top, then its cards in calm groups.
- **Details** are a sheet over the room. There is no third level.
- **Edit mode**, by long press anywhere: move, resize (small, wide, large), hide, rename, change icon and image, add a card (search over every entity), create a room or group, pin a favourite, choose backdrop and accent, reset to automatic per room and overall.
- **Settings**: connection, sign out, version, update. Nothing else.

### 3.3 Self-setup

The layout is always "generated plus the user's changes". Only changes are stored, so new devices appear in place and removed ones vanish.

- Rooms come from areas, ordered by floor, then use. Rooms without controllable devices stay out. Devices without an area are pre-sorted by name; the rest go to "More". Without any areas, the app proposes rooms from device names on one confirmable, skippable screen.
- One device is one card showing its main function. Diagnostic, configuration, hidden and disabled entities stay out. Duplicates (a group and its members, a light and the switch behind it) merge.
- Card type follows from domain and capabilities, never from a choice.
- Favourites fill from use, pinned first; before any use, the most plausible candidates.
- The measure: a grown, untidy instance yields a sensible home.

### 3.4 Cards

Light (tap toggles, brightness on the card, colour and temperature in the sheet), switch, climate, cover, media, scene and script, sensor value, door/window/motion status, lock (press and hold only), camera still, and a generic card for everything else. A card shows its state with its whole surface.

### 3.5 Backdrops and colour

- Home and every room can take a full-screen backdrop from the system photo picker, cropped, stored locally. An area picture from Home Assistant is the starting value.
- The image is atmosphere: soft, toned and recessive behind controls, sharp only on the room card and at the top of the room. Blur must not cost frame rate.
- Without an image the app looks just as finished, with a calm generated backdrop per room. This is the normal case and is designed first.
- Colours derive from the backdrop through quantisation and tonal palettes in a perceptual colour space, chroma capped so tones stay natural. Surfaces and neutrals change per room.
- Exactly one accent colour app-wide, user-selectable, marking active state and the primary action only. Warning colours are fixed.
- Legibility is computed: text 4.5:1, large text and essential icons 3:1, against the rendered backdrop at its worst spot, light and dark.

### 3.6 Motion

The room card grows into the room: its image becomes the backdrop, the name travels, the palette shifts in the same movement, and the back gesture reverses it under the finger. Interruptible, never blocking input. Everything else is restrained: state changes are visible, switching gives haptics, decoration does not move. "Remove animations" is respected.

### 3.7 Connecting

- The app finds Home Assistant on the local network and shows it by name. Entering an address always works. Internal and external address switch by themselves.
- Sign-in uses Home Assistant's own flow. Tokens are encrypted, refreshed, and revoked on sign-out.
- No infrastructure from me. Verified on 2026.11.3: client id and redirect on the same host are accepted without a hosted page, loopback included (`http://127.0.0.1:<port>/`); a custom-scheme redirect is rejected unless the client-id page publishes it. Never use the official app's client id.
- Plain-http local instances must work, in the safest workable way.
- Cold start shows the last known state at once. On connection loss the screen stays, a discreet note appears, the app reconnects by itself. Actions fail visibly and kindly.

### 3.8 Update

The app checks an update manifest (the repository's releases if public, else a configurable address), says so calmly, downloads, verifies, and installs with as few confirmations as Android allows.

### 3.9 Scope

- **Beta:** everything above.
- **After the beta, only once everything is accepted:** saving a room's state as a "moment", syncing layout changes through Home Assistant, landscape and tablet.
- **Not in the beta:** widgets, quick settings, notifications, watch, voice, energy, automation editors, multiple servers, camera live view, any AI feature.

## 4. Design: specified before it is built

No screen is built before the design specification exists and has passed critique.

1. Study the reference apps and Home Assistant's own Home dashboard from public material: what each does best, where each fails.
2. At least four agents each produce an independent, complete direction for Home, Room, the card set and edit mode, as rendered screens with realistic data.
3. A jury of fresh agents sees only the renders and sections 3 to 5, and picks one direction or a reasoned combination.
4. At least three critique-and-revise rounds follow, each by a critic who has not seen earlier rounds, until a round finds nothing that violates this brief.

The specification is exact and complete. Nothing is left to an implementer's taste; every value is a named token. It fixes:

- colour roles and the palette algorithm with its numeric parameters, light and dark
- one type family and every text style: size, line height, weight, tracking
- a spacing scale on a 4 dp grid; radii, strokes, icon sizes, elevation, blur and scrim values; touch targets (48 dp minimum, 64 dp for primary controls)
- every component in every size and state (rest, pressed, on, off, disabled, unavailable, pending, error), with measurements
- every screen's layout: margins, card proportions, how much of the next room card shows, snap and scroll behaviour, truncation, number and unit formats
- every transition: duration, easing or spring parameters, what moves and what fades; haptics per interaction

It lives as code: tokens and components in `:design`, and a debug-only catalog rendering every component in every state, size, theme and backdrop. Feature code uses tokens and components only; a build check rejects raw colours, dimensions and text styles outside `:design`. A deviation is a defect. A gap is closed in the specification first, then in code.

## 5. Quality bar

- No wait between tapping the icon and a usable home. The first screen is never a spinner.
- Every tap shows effect within 100 ms. Real state reconciles afterwards; on failure the card returns and says why.
- No dead control, no placeholder, no half feature. What is unfinished is not in the build.
- Every state is designed: loading, empty, offline, reconnecting, error, unavailable, unknown.
- The extremes hold: one room and thirty, three entities and three hundred, forty-character names, 200 % font size, dark mode, small and large phones.
- TalkBack reads all main paths sensibly. Rotation, process death and return from background lose nothing. No crash.
- Release build with code shrinking and a startup profile. Scrolling and the room transition drop no frames, proven with numbers from a device.
- Copy is short, concrete and calm. German is written as German, not translated.
- **Nothing looks machine-made.** No stock Material look, no purple-blue gradients, no decorative glass, no emoji, no sparkle icons, no cards inside cards, no ornamental illustration, no shadow without function; one icon family at one stroke weight. No exclamation marks, no marketing words ("smart", "seamless", "effortless"), no explaining the obvious.

## 6. Engineering standard

- **Second solution first.** For every decision that shapes the product (architecture and state model, layout heuristics, palette algorithm, sign-in variant, room transition, brightness and edit-mode interaction, update mechanism), independent agents propose at least three really different options. Compare them on stated criteria with evidence, prototyping where cheap. A fresh agent argues against the favourite. Record choice and reason. The first idea that works is a candidate, not a decision.
- **One name per concept, everywhere.** Fix a glossary in phase 0 and extend it only deliberately. The same word names a concept in classes, functions, files, resources, string keys, tests and commits. Home Assistant vocabulary (area, entity) stays inside `:ha-client`, mapped at one boundary. Suffix conventions are decided once. A consistency sweep over the whole codebase ends every phase.
- **One pattern per concern**: state, navigation, errors, persistence, wiring.
- Code reads as written by one careful engineer: small surface, no speculative abstraction, no manager, helper or wrapper layers without need, no unused or commented-out code, no TODO markers.
- Comments are rare and precise, only where the reason is not evident from the code. No banners, no narration.
- Strict static analysis, explicit API mode for library modules, warnings are errors, no suppression without a stated reason. Every dependency is justified.
- Stack: current stable Kotlin and Jetpack Compose, an own design system on Material 3 foundations, Navigation 3, coroutines and Flow, kotlinx.serialization. No database and no DI framework while it works without.
- Modules, dependencies one way: `:ha-client` (pure Kotlin: sign-in, discovery, WebSocket, registries, state), `:layout` (pure Kotlin: self-setup and user changes), `:design`, `:app`.
- Home Assistant: one WebSocket; registries for areas, floors, devices, entities; a state subscription (check what the frontend uses now); actions through `call_service` with `target`; forecast through `weather/subscribe_forecast`. No polling. REST only for sign-in and images.
- No analytics, no crash reporter, no third-party SDKs. The app talks only to the user's Home Assistant and the update address. The release build does not log.

## 7. Repository

- English only: code, comments, commit messages, branch names, CI, resource names. German exists only in the German string resources.
- The repository holds only what the product needs to build, run, verify and release. No README, no docs folder, no changelog, no prose files. No `CLAUDE.md`, `AGENTS.md`, `.claude/` or other agent configuration, and nothing that mentions an assistant, an agent or a session.
- Commits are authored and committed as me: reuse the identity of the repository's first commit. Messages are short, imperative, one concern each, with no co-author, session or "generated with" lines. Unsigned is fine. If the sandbox does not permit this, do not fight it: note it once and continue; I will squash-merge.
- Integrate on `dev` in small increments that each keep it building and starting; rebase and push to `dev` only. No pull requests, no force pushes, nothing on `main`. A sandbox cannot delete remote branches, so push no other branch unless work would otherwise be lost; then name it `wip/<topic>` and list it in the handover.

## 8. Where the effort goes

Effort belongs to the app. Tests are a tool, not a result.

- Automated tests exist only where a silent error is costly and the logic is pure: self-setup against real registry data, the Home Assistant protocol (parsing, reconnect, token refresh), the contrast guarantee. Plus one regression test per real defect found there.
- Not written: tests for composables, view models, getters and mappers, golden-image suites, tests that check their own fakes, coverage targets. Test code stays well under a tenth of app code.
- Everything else is verified by looking at the running product. Renders are for looking at, not for comparing with stored files.

## 9. Environment and verification

Checked on 30 November 2026 in a cloud sandbox; re-check when something fails:

- No emulator exists and none can be started.
- JDK 21 and Gradle are present, the Android SDK is not. The command-line tools from `dl.google.com` install it in seconds; current tools name packages with `/` (`platforms/android-37.1`).
- Maven Central intermittently answers 429. `https://maven-central.storage-download.googleapis.com/maven2/` mirrors it; configure that outside the repository. Robolectric needs it too.
- A minified release APK builds in the sandbox. Compose screens render to PNG on the JVM through Robolectric's native graphics.
- Docker works once `dockerd` is started. Home Assistant runs in a container and its onboarding can be scripted.
- Sandboxes are small and pause when idle: never two Gradle builds at once, restart services after a pause.

Verification, in this order:

1. **In the sandbox:** one harness renders any real screen in any state to an image, fed by a live Home Assistant. Agents look at the images. Two scripted, repeatable instances: *tidy* (areas, floors, a device per card type, weather) and *grown* (few or no areas, 150+ entities, inconsistent names, groups, unavailable devices, duplicates).
2. **On a device:** an emulator on GitHub Actions runs the release APK through scripted scenarios against Home Assistant and uploads screenshots, recordings and frame statistics. CI minutes are limited: batch scenarios, run at phase gates and for acceptance. Probe in phase 0 whether the session may push workflow files and read results.
3. What neither covers (discovery on Wi-Fi, haptics, real performance, the update's install dialog) goes into the handover under "check on a real phone".

## 10. Organisation: many agents, one hand

The lead plans, briefs, integrates and keeps the notes. It writes no feature code and keeps its context free.

- Run work in parallel wherever packages do not touch the same files.
- Every task brief stands alone: goal and reason, files concerned, the relevant rules of this brief verbatim, "done" as observable behaviour, and what to return (a short summary plus evidence).
- Feature agents invent no colours, spacings, text styles, components or names. What is missing comes from the owner of `:design`, of `:ha-client`, or of the glossary.
- Fresh reviewers after every phase and before visible work is integrated: a design critic who sees only renders, the specification and sections 3 to 5; a code reviewer who sees only the change and sections 6 to 8; a first-time user who gets only the app and a task. They report violations of this brief and real defects, not preferences.

Phases, each with a gate:

0. **Foundation.** Toolchain, skeleton, both Home Assistant instances, the render harness, the device run, the delivery route proven with a dummy file, the glossary, the shaping decisions. *Gate: the empty app builds, renders and reaches Home Assistant.*
1. **Design specification** as in section 4. *Gate: the catalog shows everything and the last critique round is clean.*
2. **Core**, in parallel: `:ha-client`, `:layout`, palette and backdrops, app shell with the room transition.
3. **Features**, in parallel: connecting, Home, Room, each card family with its sheet, edit mode, weather, update, settings.
4. **Refinement.** Nothing new. Separate passes for states, extremes, accessibility, performance, motion, copy (a native German editor, an English one), consistency.
5. **Acceptance and release.**

## 11. Acceptance

Fresh agents, the release APK, both instances.

1. First start to switching a light: no setup, at most two taps after sign-in.
2. Home shows header, favourites, weather and room cards on both instances, with nothing empty or broken; the grown instance yields a sensible home.
3. A room opens from its card without a dropped frame; the back gesture reverses it.
4. Every card type controls its device. A change made in Home Assistant shows in the app within a second.
5. Backdrops: the palette follows, measured contrast holds; removing the image leaves the generated backdrop.
6. Edit mode: move, resize, hide, add any entity, create a room, pin, reset. All survive a restart.
7. A device created in Home Assistant appears in the right room unprompted.
8. Home Assistant stopped and started: last state shown, discreet notice, reconnect. App killed and cold-started: last state at once.
9. Dark mode, 200 % font size, TalkBack along the main paths.
10. Update: a higher version in a local manifest is noticed, downloaded, and installation begins.
11. Sections 4 to 7 hold across every screen, every string and the whole repository, including the token check and the glossary.

Fix each finding, then rerun the affected and neighbouring scenarios. Acceptance passes when two complete runs in a row, by different fresh agents, find nothing.

## 12. Delivery

- One signed release APK, downloadable on my phone. Preferred: a release on the repository; otherwise project files; otherwise a workflow artifact.
- One release keystore, never committed. Keep it somewhere private and durable that survives a sandbox reset, tell me where, and tell me to back it up.
- A handover message in German: how to install, what the beta does, known limits, what to check on a real phone, open blockers, decisions I should revisit, branches to delete.

The work is finished only when acceptance has passed.
