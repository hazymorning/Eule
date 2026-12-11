# Status

Code under `app/src/main/kotlin/io/github/hazymorning/balm/` is named by its path below that folder.

Checks in the repository: `format.test.mjs` (Node with jsdom), `HomeAssistantTest` a–d (a real Home Assistant in a container), `FlowTest` a–g (emulator against the same instance), lint, and `testing/install-over.py` (the signed release over the old app and the previous own version).

One-off checks ran on an emulator in CI (job "One-off feature checks") and left the repository afterwards: c01–c07 in run 48745495540, c08, `death.sh` and `states.sh` in run 48759741072, c09 and c10 in run 48772457561, c11 to c15 and `draft.sh` in run 48793563043. Checks in jsdom against `runtime.js` ran once as well (inputs, taps, unavailable entities, an element added to the body, the examples' Home script), and one against the Home Assistant container (a restart).

## Format

- [x] `{{ entity }}` and `{{ entity.attribute }}` in text and attribute values, live — `assets/web/runtime.js` (parse, bindText, bindElement, update, start), `web/PageBuilder.kt` (forLoad) and `web/PageHost.kt` (serve) for a reload or a link within the page; format.test.mjs, FlowTest b, one-off check c09, one-off jsdom check: an element a script adds to the body
- [x] `data-action` calls the action for `data-entity` on a tap, `data-params` as JSON, `$value` as the value of an input — `runtime.js` (invoke, readParams); format.test.mjs, FlowTest c
- [x] `data-state` on every element with `data-entity` — `runtime.js` (update, rebindEntity); FlowTest b
- [x] `window.ha` reads states, calls actions, listens to changes — `runtime.js` (window.ha); FlowTest d
- [x] A change touches only the affected text and attributes; popups, focus, scrolling and transitions stay — `runtime.js` (changed, update); format.test.mjs, FlowTest e
- [x] Inputs show the state and are not overwritten while in use — `runtime.js` (lock, resyncValue); one-off jsdom check: range and select show the state, a typed text and a held slider keep their value while states arrive
- [x] Sliders send on release and throttled while dragging — `runtime.js` (slide, settleSlider); FlowTest c, one-off jsdom check: 20, 30, 40 dragged within the interval send 20 and 40, the release sends 50
- [x] `popover` works without own JavaScript — native, with a fallback for older WebViews in `runtime.js` (popoverTarget, linkPopover) and `base.css`; FlowTest e
- [x] Unknown entities, `unavailable` and broken parameters behave in a defined, visible way — `runtime.js` (absent, problem), `base.css`, `ui/dashboard/DashboardScreen.kt` (rememberProblemText), `ha/EntityStore.kt` (replace, settle), `data/StateCache.kt`; format.test.mjs, one-off check c04 (messages for a missing entity, broken JSON and a failed action, `⚠` for a broken ID), one-off jsdom check (unavailable)
- [x] Images and other relative paths from Home Assistant work — `web/PageHost.kt` (shouldInterceptRequest, forward); one-off check c04 (an icon under `/static`, a camera's `entity_picture`)

## Setup and connection

- [x] Find Home Assistant in the network (mDNS) or enter its address — `ui/onboarding/Discovery.kt`, `ui/onboarding/WelcomeScreen.kt`; address: FlowTest a; discovery of a server announced before and during the search, opening a found server and address errors: one-off check c08
- [x] Login through the Home Assistant login page, refresh token, redirect on the client-id host — `ha/HaAuth.kt`, `ui/onboarding/LoginScreen.kt` (signing in again through the address that answers now); HomeAssistantTest a, FlowTest a, one-off check c10
- [x] Internal and external address, the reachable one wins; http at home, https outside — `ui/settings/ConnectionScreen.kt`, `ha/HaConnection.kt` (connect), `ha/HomeNetwork.kt` (AddressPolicy: candidates, refreshBases; HomeProbe), `ha/LocalAddress.kt`, `AppGraph.kt` (refreshTargets); one-off check c07
- [x] Log out and switch servers, keeping stylesheets, modules and scripts — `AppGraph.kt` (signOut, signIn), `ui/settings/ConnectionScreen.kt`, `ui/BalmUi.kt`; one-off check c08

## Dashboard

- [x] Start screen, edge to edge, no app bar, settings easy to find — `ui/dashboard/DashboardScreen.kt`, `ui/BalmUi.kt`, `ui/dashboard/SettingsPull.kt` (the band behind the dashboard, a pull at the page's top opens it; a hint until it was used once; open with TalkBack); FlowTest a, f, one-off check c11
- [x] Visible at once with the last known states, then live; no network wait before the first frame — `MainActivity.kt` (holdFirstFrame, fadeIn), `res/values-v31/themes.xml` (a start without logo), `data/StateCache.kt`, `ui/dashboard/DashboardScreen.kt`; FlowTest g, one-off check c15
- [x] A tap gives visible feedback at once — `runtime.js` (busy, predict), `base.css` (`[data-pending]`), `web/PageHost.kt` (haptics); one-off jsdom check: pending mark, expected state and haptics before any answer
- [x] Connection loss is shown quietly and heals by itself (network change, restart, long background) — `ha/HaConnection.kt` (run, running), `ha/EntityStore.kt` (settle), `AppGraph.kt` (watchNetwork, lifecycle), `ui/dashboard/DashboardScreen.kt` (ConnectionHint); HomeAssistantTest d, one-off check c07, one-off check against the container: while Home Assistant started after a restart, 106 of 128 entities were not there yet and none counted as missing

## Workshop

- [x] Three lists: create, name, reorder by dragging, enable and disable, duplicate, delete with undo — `ui/blocks/BlocksScreen.kt`, `ui/blocks/Reorder.kt`, `data/LibraryStore.kt`; FlowTest f, one-off check c02
- [x] Editor with highlighting, undo and redo, completion for real entities and actions, error marks, live preview with real data — `ui/editor/`, `ui/Components.kt` (SaveBar, DiscardDialog: a change applies only when saved); FlowTest f, one-off checks c03 and `draft.sh`
- [x] Import and export as files, single entries and full backup; sharing through the share sheet — `content/Transfer.kt`, `ui/settings/TransferUi.kt`, `ui/settings/SettingsScreen.kt`, `ui/blocks/BlocksScreen.kt`; one-off check c05
- [x] "Copy AI template": format rules and entity list to the clipboard — `content/AiTemplate.kt`, `res/raw/ai_template.md`, `ui/settings/SettingsScreen.kt`; one-off check c05
- [x] After the first login: an example stylesheet and modules from the user's entities, with a switch, a slider and a popup — `content/Examples.kt` (Home style: tiles, level cards, a media card, section headers, a sheet and a menu bar, with the Home script), `AppGraph.kt` (createExamples, useExamples), `ui/settings/SettingsScreen.kt` (the example dashboard again); FlowTest a, c, one-off checks c13 and c14, one-off jsdom check of the Home script

## Throughout

- [x] Every view has an empty, loading and error state with clear text and a next step — `ui/Components.kt` (StateMessage) and its uses in the dashboard, workshop, editor, setup and login; one-off checks c01 and `states.sh`
- [x] German and English by system language (English first: `res/resources.properties`, the app's own language from Android 13 on), light and dark design, large text, screen reader labels — `res/values`, `res/values-de`, `res/raw-de`, `ui/theme/Theme.kt`, content descriptions in `ui/`; lint (MissingTranslation, HardcodedText, ComposeHardcodedText as errors; the last one also for subtitles, error texts and action labels), one-off check c06
- [x] Rotation, background and process death lose no input — `AndroidManifest.xml` (configChanges), saveable state in `ui/`, `ui/BalmUi.kt` (screenKey), `ui/settings/TransferUi.kt` (WaitingBackup), `ui/editor/EditorScreen.kt` and `data/DraftStore.kt` (what is not saved yet waits on disk); one-off checks `death.sh` and `draft.sh`
- [x] Own design instead of the template look — `ui/theme/Theme.kt`, `ui/Components.kt`
