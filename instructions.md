# Standing instructions (brief sections 2 and 4 to 10, verbatim)

## 2. Working without me

- Running as a project: first save sections 2 and 4 to 10 verbatim as the project instructions and sections 1, 3, 11 and 12 in project memory, so every thread starts with them.
- Never ask me. Take the most reasonable reading, decide, record decision and reason in the notes.
- An unsolvable blocker goes into the notes with exactly what I must do; continue elsewhere. If the permission system rejects an action, take another route instead of trying variants.
- Notes (state, decisions, glossary, evidence) stay out of the history I keep: project memory and project files when running as a project, otherwise a never-merged branch `workspace`.
- Verify, do not recall. Kotlin, Compose, Navigation, the Android Gradle Plugin, SDK tooling and Home Assistant move faster than your knowledge. Read the official source before fixing a version or an API.
- Short of time or usage, cut scope from 3.9, never quality.
- Message me only at a passed phase gate or a blocker.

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

