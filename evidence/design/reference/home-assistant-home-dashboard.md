# Home Assistant's generated Home dashboard ("Overview"): reference study

Studied 30 November 2026 from public material only. Source numbers [Sn] refer to the list at the end. Screenshots are in `home-assistant-home-dashboard/` next to this file (internal study only) and were looked at.

**What was read.** The generation rules come from the home-assistant/frontend source on GitHub, branch `dev` at commit `9dd88a2` (29 Nov 2026, frontend 20261125.0, the 2026.12 beta line) [S1]. I compared it with tag `20261028.8`, the frontend that core 2026.11.3, the current stable release, pins. The rules are the same except for three small changes, which are named where they matter: favourites count a camera as two slots, the light count drops groups whose members are listed, and security and maintenance detection was refactored. Sizes are CSS px from the source. In the Android WebView 1 CSS px = 1 dp. Phone examples assume a 412 dp wide screen.

**Version history.**

| release | change |
|---|---|
| 2025.3 | The tile icon gets a filled disc only when tapping it does something. Tile features can sit inline next to the name [S33] |
| 2025.4 | Experimental "Areas" dashboard: one generated page per area, entities grouped by domain, areas and entities can be hidden and reordered [S34] |
| 2025.6–2025.8 | Areas dashboard gets "Actions" and "Others" groups [S35]. A redesigned area card carries per-room light, fan and cover buttons [S36]. Area cards can show a camera, picture or icon [S37] |
| 2025.9 | **Home dashboard** introduced, experimental: summaries, areas, favourites, weather, energy [S38] |
| 2025.10 | Suggested entities from usage prediction [S39] |
| 2025.11 | Favourites and suggestions merge into one section. Areas are grouped by floor. Lights, Climate and Security become their own built-in dashboards [S40] |
| 2025.12 | Home becomes a built-in dashboard with a sidebar. Floors and areas can be reordered by drag and drop. The Areas dashboard is retired [S41] |
| 2026.1 | Phone layout: summaries move from tabs into the page. A "Devices" page collects devices that have no area [S42] |
| 2026.2 | Home becomes **"Overview"**, the default for new instances. Adds a "Devices discovered" card and "Assign area" prompts. The blue top bar is removed [S43] |
| 2026.3 | Built-in dashboards can be made admin-only, after complaints about access [S50] |
| 2026.4–2026.11 | Favourite colours and positions as tile features [S44]. Maintenance summary [S45]. Security alerts [S46]. Hue strip on light tiles, device-context names, child devices [S48] |

---

## 1. Structure of the main screens

### Shell
- The Home panel at `/home` shows in the sidebar as "Overview". It renders the dashboard with editing turned off (`no-edit`) [S21]. The top bar holds the title, search, Assist and a pencil. Since 2026.2 there is no coloured top bar in the default theme [S43].
- Views, from `home-dashboard-strategy.ts` [S2]: `overview`, one hidden subview per area (`areas-<area_id>`), `media-players`, and `other-devices`, titled "Devices". Lights, Climate, Security, Maintenance and Energy are separate built-in dashboards. Summary tiles link to them [S3, S40].
- Depth: Overview → area → details sheet (more-info) → settings. Summaries lead sideways into other dashboards.

### Overview on a phone, top to bottom (exact order from `home-overview-view-strategy.ts` [S3])
1. **Header.** A markdown line, `## Welcome {user}`. It can be switched off [S3, S21]. There is no time of day and no status line.
2. **Alerts.** Shown only when security alert entities are configured and active. A red tile reads "Alerts · N active alerts" [S3, S7, S46].
3. **Favourites.** No heading on phones, because the "Favorites" heading only shows at two or more view columns. Pinned entities come first, then usage-predicted ones, up to max(8, slots the pins use) tile slots [S3, S8]. The 2026.1 phone screenshot shows four unheaded favourite tiles at the top (`blog-2026-01-home-mobile.png`). The 2026.1 release text says summaries come first [S42], but the screenshot and the current code put favourites first.
4. **Summaries.** Heading "Summaries", then half-width tiles, two per row. First come Repairs, Updates and Devices discovered: admin only, and hidden when empty. Then the user-ordered list, by default Lights, Climate, Security, Media players, Maintenance, Weather, Today's energy [S3, S21]. A summary is shown only if matching entities exist. Weather appears only with a weather entity, and Energy only with a grid source [S3].
5. **Areas by floor.** One section per floor in registry order, headed by the floor's name and icon. With a single floor the heading is just "Areas". Area cards sit three per row. Areas without a floor follow under "Other areas", together with a "Devices" tile when some devices have no area [S3]. See `blog-2026-02-new-overview-desktop.png` and `blog-2026-01-other-areas-devices-tile.png`.
- On wide screens the summaries move into a right sidebar, and the view has at most 3 columns [S3].

### Area view (`home-area-view-strategy.ts` [S4])
- Subview header: a back arrow and the area name. The pencil opens the area's settings: name, icon, picture, floor, temperature and humidity sensor [S21, S43].
- At the top: header badges for the area's temperature sensor (red) and humidity sensor (indigo), centred and shown only if set.
- Sections in fixed order, each only if not empty: **Lights**, **Climate**, **Security**, **Media players**, **Scenes**. After a blank spacer comes **one section per device**: heading = device name, a battery badge, tiles named by entity only. Next come **"Others"**, for entities in the area without a device, and **Automations** last [S4]. Headings link to the matching dashboard or to the device page (the device page for admins only).
- The Lights heading carries one button. It reads "Off" or "On" and runs `light.turn_on` or `light.turn_off` with `target: {area_id}`. Its label says what it does: "Off, turn on all lights in {area}" [S4, S24].
- On a phone all sections stack in one column (`blog-2025-09-home-area-living-room.png`).

### Devices page (`home-other-devices-view-strategy.ts` [S5])
- Devices without an area, one section each. Each section has the device name, an "Assign area" button (admin only) and an entities list card instead of tiles [S5, S43] (`blog-2026-02-devices-page-assign-area.png`).

### Details
- The more-info dialog. At up to 870 px wide or 500 px high it opens as a bottom sheet: at most 90 % of the height, 20 px top radius, drag down to close [S22]. A light shows one big vertical brightness slider: 130 px wide, 45 % of the viewport high (200–320 px), 36 px radius. Below it sit toggle, colour temperature, colour and favourite colours [S22].

---

## 2. How it generates a home (exact rules in the source)

### 2.1 Inputs and refresh
- The registries for areas, floors, devices and entities, plus states, panels and energy preferences. Two stored frontend records are also read: `home` (favourites, shortcuts, two toggles) and `security` (alert entities) [S2, S3, S21].
- The layout is regenerated when a registry changes (200 ms debounce) or when the user's language changes. A state change does not regenerate it: cards update in place. If an open area is deleted, the panel returns to the Overview [S21].
- The `home` record is **system data, shared by all users**. It is not stored per person [S21].

### 2.2 Which entities count (`entity_filter.ts`, `get_entity_context.ts` [S10])
- The entity must have a state, so disabled entities drop out. It must not be hidden.
- Its category must be `none`. Diagnostic and config entities drop out. The one exception is tamper sensors on the Security dashboard [S12].
- Its area is the entity's own area, else its device's area, else the parent device's area [S10]. Its floor is the area's floor.
- Order: floors and areas keep **registry order** [S11]. Since 2025.12 users can drag them in Settings › Areas › "Reorder floors and areas". Before that, areas were alphabetical and floors sorted by level [S41]. Entities inside a section keep the order of the state list, which the user cannot control.

### 2.3 Overview rules
- **Every area gets a card**, including areas with no entities. Areas are not filtered by content [S3]. The card shows the area icon (a generic square if none), the name in up to two lines, and the temperature. The temperature appears only if the area has a **temperature sensor assigned in its settings** [S3, S16]. The card shows no picture, no light state, no control and no alert badge. A tap opens the area view [S3].
- Floor headings take one of four forms: the floor name when there is more than one floor group. "Areas" when there is no floor. "Devices" when there are floors but no unfloored areas. "Other areas" when both exist [S3].
- The "Devices" tile appears only if an entity passes all of these tests [S3, S5]: it belongs to a device, has no area, has category `none`, and is not from the hidden platforms and domains. Those are automation, script, backup, mobile_app, zone, person, device_tracker, event, notify, sun, tag, todo, AI task and Assist entities.
- **Area-less entities without a device are shown nowhere on Home.** Template sensors and helpers with no area are examples [S5].

### 2.4 Summaries (`hui-home-summary-card.ts`, strings from `en.json` [S7, S24])
| summary | shown when | text |
|---|---|---|
| Lights | any primary light exists | "{n} on" / "All off". On dev, groups whose members are also listed are dropped first. Stable 2026.11 counts a group and its bulbs both [S7, S13] |
| Climate | any climate, humidifier, fan, water heater, shading cover or window sensor, or any area with a temperature or humidity sensor | min–max of the **area temperature sensors**: "21.2 - 25.0°". Blank if no area has one |
| Security | any camera, lock, alarm, door or window cover, or opening or safety sensor | "{n} unlocked" (also counts jammed or open locks) / "{n} disarmed" / "All secure". Plus "{n} warnings" from configured alerts. **Blank if there are no locks or alarms; open doors and windows are not counted** |
| Media players | any media player | "{n} playing" / "No media playing" |
| Maintenance | battery sensors, or battery or problem binary sensors (no category restriction) | "{n} low batteries" (at most 20 % or a low-battery binary sensor), "{n} problems", "{n} unavailable devices" / "All good" |
| Weather | a weather entity exists (the first by entity id) | tile with "temperature · condition" |
| Today's energy | an energy grid source exists | today's consumption in kWh |
Each summary tile has its own colour: amber, deep orange, blue grey, blue, grey, amber, plus red for alerts [S6].

### 2.5 Favourites and suggestions (`common-controls-section-strategy.ts` [S8], core `usage_prediction` [S26])
- Pinned entities always show and are never cut. Predictions only fill the free slots. A camera takes two slots as a 6×2 picture tile. The limit is max(8, slots the pins use). If nothing is pinned and the prediction returns nothing, the section would read "This place will soon fill up with the entities you use most often…". On Home it is hidden instead [S3, S8, S24].
- The predictions come from the WebSocket command `usage_prediction/common_control` (default limit 8). It is part of `default_config` [S26, S27]. The backend counts the requesting user's own service calls from the last 30 days. It keeps only the first call per context and only calls that name `entity_id`, so area-targeted calls do not count. It sorts them into four buckets: morning 6–12, afternoon 12–18, evening 18–22 and night. It answers with the list for the current bucket and caches it for 24 h [S26]. Lights, switches, covers, climate, media, scenes, sensors and helpers are among the allowed domains.
- Favourite tiles show "state · area name" and the entity picture if one exists [S8].

### 2.6 Area view rules (`home-area-view-strategy.ts`, `home-summaries.ts`, filters [S4, S6, S12])
| section | contents (category `none`, in the area) |
|---|---|
| Lights | `light` |
| Climate | `climate`, `humidifier`, `fan`, `water_heater`. Also `cover` with class awning, blind, curtain, shade, shutter, window or none, and `binary_sensor` with class window |
| Security | `camera`, `alarm_control_panel`, `lock`. Also `cover` with class door, garage, gate or window, and `binary_sensor` with class lock, door, window, garage_door, opening, carbon_monoxide, gas, glass_break, moisture, safety, smoke or tamper |
| Media players | `media_player` |
| Scenes | `scene` |
| device sections | everything else, grouped by device. A battery sensor becomes the heading badge. Area entities without a device go to "Others" |
| Automations | `automation`, last |
- Card type follows from the domain alone. A camera becomes a picture tile, 6 columns × 2 rows. Everything else becomes a tile with **the first supported feature** from this list: brightness slider, cover open/close, target temperature, fan speed, alarm modes, lock commands [S9].
- **No de-duplication in the room.** Each section filters independently. So a window contact sensor or window cover shows **twice**, under Climate and under Security [S4, S6, S12]. A light group and its member lights all get tiles. The group rule from §2.4 applies to the count only [S4, S7]. Every primary entity of every device gets a tile, settings-like `number` and `select` entities included.

---

## 3. Tile and card anatomy

### Grid
- A section is a 12-column grid: rows 56 px, column and row gap 8 px. On a phone the page padding is 8 px per side, and sections are 24 px apart [S17].
- At 412 dp: small tile = 6 columns ≈ **194 × 56 dp** (≈ 3.5 : 1). A tile with a feature takes 2 rows = 120 dp. The Overview area card = 4 columns × 2 rows ≈ **127 × 120 dp**. A summary tile = 194 × 56 dp. A camera = 194 × 120 dp. At 360 dp the small tile is ≈ 168 × 56 dp.
- Measured in `blog-2026-01-home-mobile.png`: tile ≈ 204 × 54 px and area card ≈ 132 × 119 px at a ~435 px viewport. That agrees with the source.

### Tile (`hui-tile-card.ts`, `ha-tile-*` [S14, S15])
| part | value |
|---|---|
| card | white surface (#1c1c1c dark) on a #fafafa (#111) page, **12 px radius**, 1 px hairline border (12 % black), no shadow [S23] |
| content row | min height 56, padding 0 10 px, gap 10 px. Icon left, two text lines right |
| icon | **36 px circle, 24 px glyph**. The disc is the state colour at 20 % opacity (35 % on hover). It is drawn **only if tapping the icon does something** (2025.3) [S15, S33]. The hit area is padded to 48 px |
| name | 14 px, weight 500, line height 1.6, tracking 0.1 px, one line with ellipsis |
| state | 12 px, weight 400, line height 1.2, tracking 0.4 px, primary text colour, one line with ellipsis. Content is configurable (e.g. "state · area", "Auto · 20.9 °C") |
| badge | 16 px rounded square at the icon's top right, 12 px glyph. Shows person zone, climate or humidifier action, or **orange "!" when unavailable** [S15] |
| feature row | below the content, **42 px high**, 12 px radius, inset 12 px left, right and bottom. Inline features sit beside the name at 36 px height [S15, S18] |
| vertical variant | icon above, text centred (area card, summary on large screens) |

- **State colour** [S14, S23]. On: amber #ffc107 for lights and switches, deep orange #ff6f22 for heating, blue #2196f3 for cooling, green for locked, red for unlocked. Off: grey #9e9e9e. Unavailable: the disabled colour, and the feature is disabled.
- A light with an RGB colour uses its real colour. If saturation is below 0.4 it is raised to 0.4. A near-white light (saturation below 0.1) becomes grey at value 225 [S14].
- **Only the icon disc and the feature fill change with state. The tile surface stays white** (`docs-tile-card-tap-action.png`).
- **Overview area card** (`hui-area-card.ts`, compact vertical [S16]): 36 px icon in #44739e on a tinted disc, the name in two lines, the temperature below. It has no on/off state.
- **Section heading** [S17, S23]: 16 px regular (`title`) or 14 px medium (`subtitle`). An optional 18 px icon, a chevron when it links somewhere, and badges at the right end (battery %, "On/Off").

### Measured contrast (default light theme, my calculation from the token values)
- Light on: amber glyph on its own 20 % amber disc = **1.47 : 1**. A near-white light's grey glyph on its disc = **1.24 : 1**.
- Off: grey glyph on its disc = **2.27 : 1**.
- Area icon #44739e on white = 5.0 : 1. Name text #212121 on white = 16 : 1.
- In dark theme the amber disc reaches 6.6 : 1. In light theme the on and off states of the most common device fall below the 3 : 1 that essential icons need.

---

## 4. Interaction details

- **Tap on the tile body → details sheet** (`tap_action: more-info`) [S14, S30].
- **Tap on the icon toggles** fans, input booleans, lights, switches, groups, automations, humidifiers and valves. It presses buttons and activates scenes. In every other domain, locks included, an icon tap falls through to the details [S14]. The icon's accessible label says "Toggle {name}", "Press {name}" or "Activate {name}" [S14, S24]. On a 194 dp tile the toggle zone is the 48 dp icon area, about a quarter of the width.
- **Long press:** no default action on tiles, area cards or summaries. A hold triggers at 500 ms only when a hold action is configured. The hold indicator is a 100 px circle that grows under the finger [S20]. A tap becomes a drag after **10 px** of movement. Scrolling cancels a pending tap [S20].
- **Brightness on the tile** (`ha-control-slider` [S18]):
  - A horizontal bar with `touch-action: pan-y`, so vertical scrolling passes through. It starts panning after 10 px in any direction.
  - **A tap on the bar jumps to that level.** A drag moves the label live and sends one `light.turn_on {brightness_pct}` on release.
  - The minimum is 1 %. The handle shows only while the light is on. Keys: arrows step by 1, Page Up and Page Down by 10 %.
  - Since 2026.11 a hue strip and an optional saturation slider can join it, faded while the light is off [S48] (`blog-2026-11-light-tile-hue-strip.png`).
- **Room lights:** one button in the Lights heading switches every light in the area with a single area-targeted call [S4].
- **Locks:** the generated tile gets "Lock" and "Unlock" buttons. **One tap unlocks.** A code dialog appears only if the lock declares a code format and has no default code [S19]. Alarm panels get mode buttons the same way [S9].
- **Haptics:** "light" on toggle and action, "warning" before a confirmation, "failure" on an invalid action. The frontend forwards these to the companion apps, which map them to OS haptics and respect the OS setting [S20, S61].
- **Editing** is not on the canvas:
  - Pencil on the Overview → the "Edit Overview page" dialog. It holds: a favourites list (add, remove, reorder), "Suggested entities" on/off, "Welcome message" on/off, and "Summaries". Summaries can be dragged into order, shown or hidden, and extended with custom shortcuts that have a path, label, icon and colour [S21, S24].
  - The order of areas and floors is changed on a separate settings page [S41] (`blog-2025-12-reorder-areas-floors.png`).
  - The pencil in an area opens the area's registry settings [S21].
  - To hide a card, the user turns off the entity's global "Visible" switch in entity settings [S53].
  - Nothing can be moved, resized, renamed or hidden from the card. There is no "take control" [S51]. The escape route is a new dashboard from the "Overview (legacy)" template [S43, S29].
- **Navigation:** an area card navigates to the area subview. A summary navigates to another dashboard with `historyBack=1`, so back returns to Home [S3].

---

## 5. Colour, imagery and typography

- **Colour** [S23, S43]:
  - Neutral surfaces: white cards on #fafafa, hairline borders, primary #009ac7. Dark theme: #1c1c1c cards on #111. Themes are chosen per user since 2026.2.
  - Colour appears only in icons and feature fills, **one hue per domain**: amber lights, deep orange climate, blue media, blue grey security, green persons, red alerts. With several summaries visible, the page shows five or six hues at once (`blog-2026-02-new-overview-desktop.png`).
- **Imagery:**
  - The Overview uses **no pictures**. Area cards in the compact layout ignore the area picture. Users who ask are told that the icons "can be replaced with other icons, but not pics" [S55, S56].
  - Pictures appear only as camera stills in favourites and in an area's Security section, and as entity pictures (people, media) in favourites [S8, S9].
  - The retired Areas dashboard could show a camera or picture per area [S37] (`blog-2025-07-area-card-variants.png`).
- **Typography:**
  - Roboto (Noto fallback) everywhere [S23].
  - Tile 14/12 px. Section headings 16 px regular. The welcome line is a markdown h2 (bold, about 20–24 px in screenshots).
  - All sizes scale with `--ha-font-size-scale`, but rows stay 56 px, so large text is truncated rather than reflowed. That last point is my inference from the fixed row height. I did not see it documented.

---

## 6. Motion

No motion specification is published. Values from the source:
- **180 ms ease-in-out** for icon colour and disc, tile focus ring, slider fill and handle position. The card itself has `transition: all 0.3s ease-out` [S15, S18, S23].
- **Press feedback:** the icon scales to 1.2 while pressed. The ripple is the tile colour at 4 % on hover and 12 % on press [S15].
- The details **bottom sheet slides 300 ms ease-out**. It closes when dragged past 50 % of its height or flicked faster than 0.5 px/ms, and otherwise snaps back. With reduced motion the duration drops to 1 ms [S22].
- Attention: alarm arming, pending or triggered and a jammed lock pulse their icon (opacity 1 → 0 → 1, 1 s, infinite). A finished timer pulses red twice at 0.5 s (skipped with reduced motion) [S14]. Since 2026.9 the Security dashboard pulses active alerts [S46].
- **Overview → area is an instant view swap.** There is no shared-element or slide transition [S21]. View transitions are used only for some editor dialogs.

---

## 7. Empty and error states (as coded and documented)

- **Home Assistant starting:** a single card, "Home Assistant is starting, please wait…". Recovery mode gets its own card [S2, S24].
- **Nothing to show:** a full-page empty state, "No devices here yet" / "Add lights, switches, sensors, or other smart home devices to get started.". Admins also get "Add new device" and "Edit areas" [S3, S24].
- **Empty area:** "This is a blank canvas" / "Add your smart lights, switches, or sensors to this area to get started.", with "Add new device" and "Assign existing device" [S4, S24].
- **Nothing unassigned:** "All devices are organized" [S5, S24].
- **Missing data in a summary:** the second line is simply blank (Climate without area sensors, Security without locks or alarms) [S7] (`blog-2026-01-home-mobile.png`).
- **Unavailable entity:** an orange "!" badge, the state "Unavailable" and disabled features [S15]. **Deleted entity:** a warning card, "Entity not available: {entity}" [S24].
- **Connection:**
  - A toast, "Connection lost. Reconnecting…". A failed action shows "Failed to perform the action {service}." [S24].
  - On startup without a connection: "Unable to connect to Home Assistant." / "Retrying in 60 seconds…" / "Retry now" [S25].
  - No last-known-state cache is documented. The companion FAQ adds that a self-signed certificate leaves Android on a blank screen [S62].

### Companion app presentation
- The iOS and Android apps show this same web frontend in a WebView. Native extras sit around it [S60]:
  - status bar tinting;
  - haptics [S61];
  - "Always show first view on app start", "Keep screen on", pinch-to-zoom (off by default), video autoplay;
  - since app 2025.11, an **"Add to"** sheet in the details dialog: home-screen widget, tile, Android Auto favourite, watch favourite, shortcut [S41] (`blog-2025-12-android-add-to-widget.png`).
- Play listing (read 30 Nov 2026): **4.3★ from 12.4K phone reviews**, updated 2 Nov 2026. Its screenshots still show the pre-2026 UI: blue app bar, "Home" title, older tiles (`play-01-companion-listing-tiles.png`). A 14 Nov 2026 review: "one of the most complex apps I have EVER used" [S59].

---

## 8. What it does best (concrete, transferable to an Android app)

1. **Generated, plus a small user layer.** The page is a pure function of the registries and regenerates when they change. The stored user part is tiny: favourites, summary order and visibility, two toggles. A new device appears in its room with no action [S2, S3, S21]. This is exactly Zuhause's "generated plus the user's changes" model, and it proves that model holds up at Home Assistant's scale.
2. **It reads Home Assistant's own meaning instead of guessing.**
   - Room temperature comes from the area's assigned temperature and humidity sensors. A forum reply explains why the field exists: "My 3D printer nozzle temperature is not the best candidate for my hobby room" [S54].
   - Room and floor order is the registry order the user set in Settings [S11, S41].
   - Area falls back from entity to device to parent device [S10].
3. **The primary-entity filter is short and sound:** has a state, not hidden, category `none`, then area through the device [S10]. On a grown instance this alone removes most of the diagnostic and config noise.
4. **Usage prediction is already on the server.** Per user, four time-of-day buckets, 30 days, cached for a day, in `default_config` [S26, S27]. A new client can show plausible favourites at first start, before it has any history of its own.
5. **Calm summary grammar.** "3 on" / "All off", "2 unlocked" / "All secure", "No media playing", "All good", "21.2 - 25.0°". A summary that does not apply is left out, not shown empty [S3, S24].
6. **Group-aware counting.** On dev, a group drops out of the count when its members are listed, at any nesting depth. A group whose members are all hidden still counts, so the home never wrongly reads "All off" [S13].
7. **Honest tap affordance on the tile.** The disc is drawn only when the icon acts, and the hit area is 48 px. Real light colour is softened for legibility. Brightness commits on release and scrolls vertically through (`pan-y`, 10 px slop) [S14, S15, S18, S33].
8. **One area-targeted call for room lights**, with a label that states the action ("Off, turn on all lights in Kitchen") [S4, S24].
9. **Tidying in context.** "Devices discovered" in the summaries, and "Assign area" on every unassigned device, turn an untidy instance tidier one prompt at a time [S5, S43].
10. **Absence without gaps.** Weather, energy, alerts, the favourites heading and the Devices tile are left out, not shown empty, when they have nothing to show [S3].

---

## 9. Where it fails (concrete, with evidence)

1. **Home is navigation, not status.**
   - Area cards show icon, name and maybe a temperature. No lights-on count, no room switch, no picture, no on/off look [S3, S16].
   - Temperatures appear only for rooms with an assigned sensor, which users find confusing. Forum: "show temps and humidity only from a few rooms, about 50%". One user notes humidity "do not appear at all" on the overview tiles [S54] (`forum-959864-area-temps-missing.png`).
   - The 2025.7 area cards had per-room light buttons. Home dropped them [S36] (`blog-2025-07-areas-overview-area-cards-with-controls.png`).
2. **No single status, and the security status ignores openings.**
   - "All secure" depends only on locks and alarms. An open patio door is counted only if an admin configured it as an alert entity [S7, S46].
   - Climate and Security lines are blank when no sensors are assigned (`blog-2026-01-home-mobile.png`).
   - Stable 2026.11 still counts a light group and its bulbs separately in "N on". The fix is only on dev [S7].
3. **Split tile target.** The icon toggles, the larger body opens details [S14]. Home Assistant's own release notes admit the problem: "How would you know if tapping the icon on the tile card would trigger an action or whether it would just display more information?" The fix was a faint 20 % disc [S33]. A six-year-old will tap the name.
4. **Dangerous actions are one tap away.** Generated lock tiles carry "Unlock" as a plain button. Without a lock code there is no confirmation [S9, S19].
5. **Grown instances fill rooms with noise and duplicates.**
   - Every primary entity of every device becomes a tile, so device sections fill up with settings-like entities. Neil Turner on the Areas predecessor: "each programme on my Bosch dishwasher shows as an individual entity" [S58].
   - Window sensors appear twice in one room. Light groups appear next to their members [S4, S6].
   - A 2026.5 forum thread shows an auto-generated dashboard with dozens of Hue "Effect color" and "Effect speed" rows. Those are entity rows, so most likely the legacy generated Overview. The user adds "when I scroll on my phone over this dashboard I regularly move the sliders". The only advice given was to hide each entity by hand or remove its area [S53] (`forum-1009591-untidy-sliders-phone.png`). On the tile, a tap on the brightness bar also changes the level (§4).
6. **What does not fit disappears or clutters.**
   - Entities with neither area nor device are dropped silently. The docs' only advice is "Make sure the entity is assigned to an area" [S29].
   - Every area gets a card even when empty. A tap then leads to "This is a blank canvas" [S3, S4].
7. **Editing is thin and scattered.**
   - Only favourites and summaries can be edited in the dialog. Room order lives in Settings. Hiding a card means hiding the entity everywhere.
   - "You can't take control of the new Overview the way you could with the old one. The only thing you can control at all is the Favorites" [S51].
   - A newcomer: "Since I can't remove items from the builtin Overview dashboard, it seems I'll need to create a new dashboard" [S52].
   - The retired Areas dashboard could hide and reorder areas and entities. That was lost [S34].
8. **Shared, admin-centric, imposed.**
   - Favourites are stored once for the whole household [S21].
   - In 2026.2 non-admin users could reach every device through the new dashboards, until an admin-only option came in 2026.3 [S50].
   - The forced default angered people who manage others' homes: "I have to manage over 70 users across five cities, some of them are over 80 years old… I have a mess on my hands" [S49].
9. **The look is a settings page.**
   - White boxes with hairlines and one hue per domain. Pictures are refused [S55].
   - The most common "on" icon measures 1.47 : 1 against its disc.
   - 12 px secondary text. Instant, unanimated room changes.
   - PCWorld praises the cleanliness, "a clean, minimalist control panel", but calls the Areas section "just a grid of buttons" and praises only what lies behind it [S57].
10. **The companion app adds no resilience.** It is the same WebView, and no last-known state is documented. Without a connection it shows "Unable to connect… Retrying in 60 seconds" [S25]. The store listing still shows the old UI [S59].

---

## Lessons for Zuhause

- **Read the semantics Home Assistant already keeps.**
  - Registry order for floors and areas: users can set it in HA since 2025.12.
  - `temperature_entity_id` and `humidity_entity_id` on the area for the room value.
  - Category `none`, not hidden, not disabled.
  - Area via device and parent device.
  
  Invent a heuristic only where HA has no field.
- **Fill favourites from `usage_prediction/common_control` before there is local use.** It is per user, time-of-day aware and part of `default_config`. Pinned favourites go first. If the integration is absent, fall back to our own "most plausible" rule.
- **The room card must carry what HA's lacks:**
  - backdrop, lights-on count, temperature (area sensor only);
  - a room-light switch as one `light.turn_on` or `light.turn_off` call with `target: {area_id}`, labelled by the action it performs.
  
  Leave out areas with no controllable devices instead of showing a "blank canvas".
- **Build the status line from HA's calm grammar ("All off", "All secure"), but complete it.** Count open doors and windows and unlocked locks. Drop groups whose members are listed, using the same recursive rule as `filterGroupsWithListedMembers`.
- **De-duplicate per room, which HA does not.** One device is one card. A group absorbs its members, a light absorbs the switch behind it, and a window sensor lives in exactly one group. Settings-like `number` and `select` entities stay out of rooms unless the user adds them.
- **The whole card toggles. There is no icon-only zone.**
  - The details sheet gets its own visible target of at least 48 dp.
  - A brightness drag starts only after horizontal movement past the slop and commits on release, as HA's does.
  - **A tap on the card never jumps the brightness.** That avoids HA's tap-to-set bar and the "moved sliders while scrolling" complaint.
- **Locks and alarms act on press and hold only.** HA's generated one-tap "Unlock" is the counter-example.
- **Put every edit on the canvas, stored as a per-user diff.**
  - Hide, move, resize, rename and pin all happen in our edit mode.
  - Never touch HA's global entity visibility.
  - HA's split between a dialog, the Settings pages and an all-or-nothing "legacy" escape is what users complain about.
- **Use the light's real colour as HA does** (saturation floor 0.4, near-white made legible), **but only on that light's own fill.** Everything else stays within our single accent, and icons must reach 3 : 1. HA's amber-on-amber disc measures 1.47 : 1.
- **Beat HA where its web stack stops.**
  - Show the last known state instantly at cold start, and keep it on screen with a discreet note while reconnecting.
  - Animate the room open (HA swaps views instantly).
  - Give fixed text rows room to grow at 200 % font size instead of truncating.

---

## Evidence files (`home-assistant-home-dashboard/`)

| file | what it shows | source |
|---|---|---|
| `blog-2026-02-new-overview-desktop.png` | Overview on desktop: welcome, favourites, floors with area cards, summaries sidebar incl. "Devices discovered" | [S43] |
| `blog-2026-01-home-mobile.png` | Overview on a phone: unheaded favourites, half-width summaries (Climate and Security without status), area cards 3 per row | [S42] |
| `blog-2026-01-other-areas-devices-tile.png` | "Other areas" with the "Devices" tile | [S42] |
| `blog-2026-02-devices-page-assign-area.png` | Devices page: entity rows per device, "Assign area" | [S43] |
| `blog-2026-02-discovered-devices.png` | "What do you want to add?" dialog from the summary | [S43] |
| `blog-2025-09-home-first-iteration.png`, `blog-2025-09-home-area-living-room.png` | first Home: summaries as square tiles; area view with temperature badge, lights with brightness bars, thermostat with ± | [S38] |
| `blog-2025-10-home-suggested-entities.png` | "Commonly used" (predicted) row before favourites and suggestions merged | [S39] |
| `docs-home-dashboard-overview.png` | docs image: "For you" sidebar, weather and energy cards, floors | [S29] |
| `blog-2025-04-areas-dashboard-*.png`, `blog-2025-07-areas-overview-area-cards-with-controls.png`, `blog-2025-07-area-card-variants.png` | retired Areas dashboard; area cards with per-room light, fan and cover buttons and camera or picture variants | [S34, S36] |
| `blog-2025-03-tile-icon-disc-means-action.png`, `docs-tile-card-tap-action.png`, `blog-2025-03-tile-inline-features.png` | tile anatomy, disc only when the icon acts, inline features | [S33, S30] |
| `blog-2026-11-light-tile-hue-strip.png`, `blog-2026-04-tile-favorite-colors.png` | light tiles with hue strip and favourite colour swatches | [S48, S44] |
| `blog-2025-12-reorder-areas-floors.png` | "Reorder floors and areas" dialog | [S41] |
| `blog-2025-12-android-add-to-widget.png` | Android app: "Add to" sheet in the details dialog (widget, Auto, watch, shortcut) | [S41] |
| `blog-2026-09-security-alerts-favorites-editor.png` | Security editor: favourite entities, alert entities with severity | [S46] |
| `forum-959864-area-temps-missing.png` | Overview area cards, only one room shows a temperature | [S54] |
| `forum-1009591-untidy-sliders-phone.png` | generated dashboard on a phone filled with Hue effect sliders and "unknown" rows | [S53] |
| `play-01-companion-listing-tiles.png` | current Play listing image still showing the old blue-bar UI | [S59] |

## Sources

Frontend source, `home-assistant/frontend` at commit 9dd88a2 (base URL `https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/`):
- [S1] Repository tree: https://github.com/home-assistant/frontend/tree/9dd88a24ced7b792daaa640842a65999561e65a5. Stable comparison tag: https://github.com/home-assistant/frontend/tree/20261028.8
- [S2] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/home-dashboard-strategy.ts
- [S3] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/home-overview-view-strategy.ts
- [S4] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/home-area-view-strategy.ts
- [S5] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/home-other-devices-view-strategy.ts and …/strategies/home/helpers/other-devices-filters.ts
- [S6] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/helpers/home-summaries.ts
- [S7] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/cards/hui-home-summary-card.ts (stable version without group filtering: https://github.com/home-assistant/frontend/blob/20261028.8/src/panels/lovelace/cards/hui-home-summary-card.ts)
- [S8] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/usage_prediction/common-controls-section-strategy.ts and …/strategies/helpers/favorite-cards.ts
- [S9] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/areas/helpers/areas-strategy-helper.ts
- [S10] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/common/entity/entity_filter.ts, …/src/common/entity/context/get_entity_context.ts, …/src/common/entity/context/get_device_context.ts
- [S11] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/common/areas/areas-floor-hierarchy.ts, …/src/state/connection-mixin.ts, …/src/data/area/area_registry.ts
- [S12] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/climate/strategies/climate-view-strategy.ts, …/src/panels/security/strategies/security-view-strategy.ts, …/src/panels/light/strategies/light-view-strategy.ts
- [S13] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/data/group.ts
- [S14] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/cards/hui-tile-card.ts, …/cards/tile/tile-card-helpers.ts, …/cards/tile/badges/tile-badge.ts
- [S15] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/components/tile/ha-tile-container.ts, …/ha-tile-icon.ts, …/ha-tile-info.ts, …/ha-tile-badge.ts
- [S16] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/cards/hui-area-card.ts
- [S17] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/sections/hui-grid-section.ts, …/src/panels/lovelace/views/hui-sections-view.ts, …/src/panels/lovelace/cards/hui-heading-card.ts
- [S18] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/card-features/hui-card-features.ts, …/card-features/hui-light-brightness-card-feature.ts, …/src/components/ha-control-slider.ts
- [S19] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/card-features/hui-lock-commands-card-feature.ts, …/src/data/lock.ts
- [S20] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/common/directives/action-handler-directive.ts, …/common/handle-action.ts, …/src/data/haptics.ts
- [S21] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/home/ha-panel-home.ts, …/src/panels/home/dialogs/dialog-edit-home.ts, …/src/data/home_shortcuts.ts, …/src/data/frontend.ts
- [S22] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/components/ha-adaptive-dialog.ts, …/src/components/ha-bottom-sheet.ts, …/src/state-control/light/ha-state-control-light-brightness.ts
- [S23] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/resources/theme/core.globals.ts, …/typography.globals.ts, …/color/color.globals.ts, …/color/core.globals.ts, …/src/components/ha-card.ts
- [S24] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/translations/en.json
- [S25] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/layouts/ha-init-page.ts

Home Assistant core and documentation:
- [S26] Usage prediction source: https://github.com/home-assistant/core/blob/dev/homeassistant/components/usage_prediction/common_control.py and https://github.com/home-assistant/core/blob/dev/homeassistant/components/usage_prediction/__init__.py
- [S27] Default config manifest: https://github.com/home-assistant/core/blob/dev/homeassistant/components/default_config/manifest.json
- [S28] Usage Prediction integration docs: https://www.home-assistant.io/integrations/usage_prediction/
- [S29] "Multiple dashboards" (Home dashboard, editing, troubleshooting): https://www.home-assistant.io/dashboards/dashboards/
- [S30] Tile card docs: https://www.home-assistant.io/dashboards/tile/
- [S31] Card features docs: https://www.home-assistant.io/dashboards/features/
- [S32] Area card docs: https://www.home-assistant.io/dashboards/area/

Release blog posts (home-assistant.io):
- [S33] 2025.3 "View those headers!": https://www.home-assistant.io/blog/2025/03/05/release-20253/
- [S34] 2025.4 "Time to continue the dashboards!": https://www.home-assistant.io/blog/2025/04/02/release-20254/
- [S35] 2025.6 "Getting picky about Bluetooth": https://www.home-assistant.io/blog/2025/06/11/release-20256/
- [S36] 2025.7 "That's the question": https://www.home-assistant.io/blog/2025/07/02/release-20257/
- [S37] 2025.8 "The summer of AI": https://www.home-assistant.io/blog/2025/08/06/release-20258/
- [S38] 2025.9 "Features for tiles and automations for miles": https://www.home-assistant.io/blog/2025/09/03/release-20259/
- [S39] 2025.10 "Undo, redo, and draw me too": https://www.home-assistant.io/blog/2025/10/01/release-202510/
- [S40] 2025.11 "Pick, automate, and a slice of pie": https://www.home-assistant.io/blog/2025/11/05/release-202511/
- [S41] 2025.12 "Triggering the holidays": https://www.home-assistant.io/blog/2025/12/03/release-202512/
- [S42] 2026.1 "Home is where the dashboard is": https://www.home-assistant.io/blog/2026/01/07/release-20261/
- [S43] 2026.2 "Home, sweet overview": https://www.home-assistant.io/blog/2026/02/04/release-20262/
- [S44] 2026.4 "Infrared never left the chat": https://www.home-assistant.io/blog/2026/04/01/release-20264/
- [S45] 2026.5 "We're on the same frequency now": https://www.home-assistant.io/blog/2026/05/06/release-20265/
- [S46] 2026.9 "There's room on this bus": https://www.home-assistant.io/blog/2026/09/02/release-20269/
- [S47] 2026.10 "You are here": https://www.home-assistant.io/blog/2026/10/07/release-202610/
- [S48] 2026.11 "A lot in store!": https://www.home-assistant.io/blog/2026/11/04/release-202611/

Community forum (community.home-assistant.io):
- [S49] "How to hide the built-in "Overview" dashboard in 2026.2?" (Feb 2026): https://community.home-assistant.io/t/how-to-hide-the-built-in-overview-dashboard-in-2026-2/984001
- [S50] "New dashboard security woes" (Feb–Mar 2026): https://community.home-assistant.io/t/new-dashboard-security-woes/988356
- [S51] "How to 'take control' of new Overview dashboard" (Mar 2026): https://community.home-assistant.io/t/how-to-take-control-of-new-overview-dashboard/992483
- [S52] "Newbie to HA struggling to configure the (Overview) dashboard" (Feb 2026): https://community.home-assistant.io/t/newbie-to-ha-struggling-to-configure-the-overview-dashboard/989985
- [S53] "Lot of garbage of new sliders/entities on Default dashboard overview since update last week" (May 2026): https://community.home-assistant.io/t/lot-of-garbage-of-new-sliders-entities-on-default-dashboard-overview-since-update-last-week/1009591
- [S54] "Home dashboard doesn't show all temp & hum" (Dec 2025–Aug 2026): https://community.home-assistant.io/t/home-dashboard-doesnt-show-all-temp-hum/959864
- [S55] "Home dashboard: picture instead icon in Area/Room elements" (May 2026): https://community.home-assistant.io/t/home-dashboard-picture-instead-icon-in-area-room-elements/1009702
- [S56] "Image not displaying on Overview Area Card" (Feb 2026): https://community.home-assistant.io/t/image-not-displaying-on-overview-area-card/985614

Reviews:
- [S57] PCWorld (Ben Patterson), "Home Assistant's default dashboard got a major glow-up" (5 Feb 2026): https://www.pcworld.com/article/3053761/home-assistants-default-dashboard-got-a-major-glow-up.html
- [S58] Neil Turner, "The new Areas dashboard in Home Assistant" (10 Apr 2025): https://neilturner.me.uk/2025/04/10/the-new-areas-dashboard-in-home-assistant/

Companion app:
- [S59] Google Play listing "Home Assistant" (rating, reviews, screenshots), read 30 Nov 2026: https://play.google.com/store/apps/details?id=io.homeassistant.companion.android
- [S60] Companion docs, "Android WebView": https://companion.home-assistant.io/docs/integrations/android-webview
- [S61] Companion docs, "Haptics": https://companion.home-assistant.io/docs/integrations/haptics
- [S62] Companion docs, "Troubleshooting": https://companion.home-assistant.io/docs/troubleshooting/faqs
