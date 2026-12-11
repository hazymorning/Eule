# Status

## Format

- [x] `{{ entity }}` and `{{ entity.attribute }}` in text and attribute values, live — `app/src/main/assets/web/runtime.js` (parse, bindText, bindElement)
- [x] `data-action` calls the action for `data-entity`, `data-params` as JSON, `$value` — `runtime.js` (invoke, readParams, substituteValue)
- [x] `data-state` on every element with `data-entity` — `runtime.js` (update, kind "entity")
- [x] `window.ha`: read states, call actions, listen to changes — `runtime.js` (window.ha)
- [x] A state change touches only the affected text nodes and attributes — `runtime.js` (changed, update)
- [x] Inputs show the state; no overwrite while in use — `runtime.js` (syncFromState, syncControl, lock)
- [x] Sliders send on release and throttled while dragging — `runtime.js` (slide, settleSlider)
- [ ] `popover` works without own JavaScript — open
- [ ] Unknown entities, `unavailable`, broken parameters: defined, visible behaviour — open (runtime done, app messages open)
- [ ] Images and other relative paths from Home Assistant work — open

## Setup and connection

- [ ] Find Home Assistant in the local network, or enter a URL — open
- [ ] Login through the Home Assistant login page, refresh token — open (client: `ha/HaAuth.kt`)
- [ ] Internal and external URL, the app uses the reachable one; http locally, https outside — open (racing: `ha/HaConnection.kt` open)
- [ ] Log out and switch server, keeping stylesheets, modules and scripts — open

## Dashboard

- [ ] Start screen, edge to edge, no app bar, settings easy to find — open
- [ ] Shows the last known states at once, then live; no network wait before the first frame — open
- [ ] A tap gives visible feedback at once — open (runtime: data-pending, prediction)
- [ ] Connection loss shown quietly, heals by itself (network change, restart, long background) — open (reconnect: `ha/HaConnection.kt`)

## Workshop

- [ ] Three lists: create, name, reorder by dragging, enable and disable, duplicate, delete with undo — open
- [ ] Editor: highlighting, undo and redo, completion for real entities and actions, error marks, live preview with real data — open
- [ ] Import and export as files: single entries and full backup; sharing through the Android share sheet — open
- [ ] "Copy AI template": format rules and entity list for the clipboard — open
- [ ] After the first login: example stylesheet and modules from the user's entities, with a switch, a slider and a popup — open

## Throughout

- [ ] Every view has an empty, loading and error state with clear text and a next step — open
- [ ] German and English by system language, light and dark design, large text, screen reader labels — open
- [ ] Rotation, background and process death lose no input — open
- [ ] Own design instead of the template look — open
