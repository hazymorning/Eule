# Status

Code under `app/src/main/kotlin/io/github/hazymorning/balm/` is named by its path below that folder. Checks: `format.test.mjs` (Node), `HomeAssistantTest` (real Home Assistant), `FlowTest` (emulator against the same instance).

## Format

- [x] `{{ entity }}` and `{{ entity.attribute }}` in text and attribute values, live — `assets/web/runtime.js` (parse, bindText, bindElement); format.test.mjs, FlowTest b
- [x] `data-action` calls the action for `data-entity` on a tap — `runtime.js` (invoke); FlowTest c
- [x] `data-params` as JSON, `$value` as the value of the input — `runtime.js` (readParams); format.test.mjs, FlowTest c
- [x] `data-state` on every element with `data-entity` — `runtime.js` (update); FlowTest b
- [x] `window.ha` reads states, calls actions, listens to changes — `runtime.js` (window.ha); FlowTest d
- [x] A change touches only the affected text and attributes; popups, focus, scrolling and transitions stay — `runtime.js` (changed, update); FlowTest e
- [ ] Inputs show the state and are not overwritten while in use; sliders send on release and throttled while dragging — `runtime.js` (lock, slide, settleSlider); FlowTest c — open: the throttle while dragging is not checked yet
- [x] `popover` works without own JavaScript — native, with a fallback for older WebViews in `runtime.js` and `base.css`; FlowTest e
- [ ] Unknown entities, `unavailable` and broken parameters behave in a defined, visible way — `runtime.js` (missing, problem), `base.css`, `ui/dashboard/DashboardScreen.kt` (rememberProblemText); format.test.mjs — open: the messages in the app are not checked yet
- [ ] Images and other relative paths from Home Assistant work — `web/PageHost.kt` (intercept, forward) — open: not checked yet

## Setup and connection

- [ ] Find Home Assistant in the network (mDNS) or enter its address — `ui/onboarding/Discovery.kt`, `ui/onboarding/WelcomeScreen.kt`; address: FlowTest a — open: discovery not checked
- [x] Login through the Home Assistant login page, refresh token, redirect on the client-id host — `ha/HaAuth.kt`, `ui/onboarding/LoginScreen.kt`; HomeAssistantTest a, FlowTest a
- [ ] Internal and external address, the reachable one wins; http at home, https outside — `ui/settings/ConnectionScreen.kt`, `ha/HaConnection.kt` (connect), `ha/LocalAddress.kt` — open: not checked yet
- [ ] Log out and switch servers, keeping stylesheets, modules and scripts — `AppGraph.kt` (signOut, signIn), `ui/settings/ConnectionScreen.kt` — open: not checked yet

## Dashboard

- [x] Start screen, edge to edge, no app bar, settings easy to find — `ui/dashboard/DashboardScreen.kt`, `ui/BalmUi.kt`; FlowTest a, f1
- [x] Visible at once with the last known states, then live; no network wait before the first frame — `MainActivity.kt` (holdFirstFrame), `data/StateCache.kt`, `ui/dashboard/DashboardScreen.kt`; FlowTest g
- [ ] A tap gives visible feedback at once — `runtime.js` (data-pending, predict), `base.css`, `web/PageHost.kt` (haptics) — open: not checked yet
- [ ] Connection loss is shown quietly and heals by itself (network change, restart, long background) — `ha/HaConnection.kt`, `AppGraph.kt` (watchNetwork, lifecycle), `ui/dashboard/DashboardScreen.kt` (ConnectionHint); HomeAssistantTest d, FlowTest g — open: network change and long background not checked

## Workshop

- [ ] Three lists: create, name, reorder by dragging, enable and disable, duplicate, delete with undo — `ui/blocks/BlocksScreen.kt`, `ui/blocks/Reorder.kt`, `data/LibraryStore.kt`; create and name: FlowTest f1 — open: the rest not checked
- [ ] Editor with highlighting, undo and redo, completion for real entities and actions, error marks, live preview with real data — `ui/editor/` — open: not checked yet
- [ ] Import and export as files, single entries and full backup; sharing through the share sheet — `content/Transfer.kt`, `ui/settings/TransferUi.kt`, `ui/settings/SettingsScreen.kt`, `ui/blocks/BlocksScreen.kt` — open: not checked yet
- [ ] "Copy AI template": format rules and entity list to the clipboard — `content/AiTemplate.kt`, `res/raw/ai_template.md`, `ui/settings/SettingsScreen.kt` — open: not checked yet
- [x] After the first login: an example stylesheet and modules from the user's entities, with a switch, a slider and a popup — `content/Examples.kt`, `AppGraph.kt` (createExamples); FlowTest a

## Throughout

- [ ] Every view has an empty, loading and error state with clear text and a next step — `ui/Components.kt` (StateMessage) and its uses — open: not checked yet
- [x] German and English by system language — `res/values`, `res/values-de`, `res/raw-de`; lint (MissingTranslation, HardcodedText, ComposeHardcodedText as errors)
- [ ] Light and dark design, large text, screen reader labels — `ui/theme/Theme.kt`, content descriptions in `ui/` — open: not checked yet
- [ ] Rotation, background and process death lose no input — `AndroidManifest.xml` (configChanges), saveable state in `ui/`, `ui/editor/EditorScreen.kt` (autosave) — open: not checked yet
- [x] Own design instead of the template look — `ui/theme/Theme.kt`, `ui/Components.kt`
