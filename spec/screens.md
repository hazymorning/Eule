# Screens

Pass 1. Layout uses the tokens in `foundations.md` and the components in `components.md`. Examples are on the 412 dp reference phone unless a width is named. Motion between and inside screens is pass 2 (foundations 12); gestures named in components 0.3 are pass 2.

## 0. Structure

### 0.1 Destinations
Exactly six screens (glossary): `ConnectScreen`, `RoomProposalScreen`, `HomeScreen`, `RoomScreen`, `AllRoomsScreen`, `SettingsScreen`. Everything else is a sheet over one of them (components 7). Edit mode is a mode of `HomeScreen` and `RoomScreen` (the brightness and edit-mode decision adds `AllRoomsScreen`; pass 2).

| From | To | How |
|---|---|---|
| app icon, signed in | Home | at once, last known state (11.1) |
| app icon, not signed in | Connect | at once |
| Connect | Room proposal | after the first load, only if the server has no areas |
| Connect, Room proposal | Home | after the first load / Use these rooms / Skip |
| Home | Room | tap on a room card or room tile (room transition, pass 2) |
| Home | All rooms | "All rooms ›" |
| All rooms | Room | tap on a room tile |
| Home (edit), update row, error screen | Settings | edit bar Settings; update row; error screen "Settings" |
| any | Connect | sign-out, or the sign-in is gone |

Back: Room → where it came from (Home or All rooms); All rooms → Home; Settings → where it came from; Home → leaves the app; Connect (first run) → leaves the app. An open sheet closes first; edit mode is left (as Done) before the back gesture leaves the screen.

### 0.2 Scrolling
- Home, Room, All rooms, Settings and Room proposal scroll vertically as one list (`LazyColumn` or `LazyVerticalGrid` with full-span headings). No header is sticky except the top bar of 0.3.
- Scroll positions survive rotation, process death and returning from the background (`rememberSaveable` list state per screen and per room).
- Overscroll is the platform's.

### 0.3 Pinned top bar
Room, All rooms and Settings have a top bar (`Sizes.topBarHeight` 56) holding the back button and, when the connection is not Connected, the notice. At scroll position 0 it has no fill. As soon as content scrolls under it, it gets an opaque `backdropTop` fill and a `Strokes.hairline` bottom edge in `hairline`, so content never shows through it.
Home has no top bar. When Home is scrolled so that the greeting slot is off screen and the connection is not Connected, the same bar appears pinned at the top with the notice and no back button.

### 0.4 Grid
- Margin `Spacing.screenMargin` (20) left and right on every screen and sheet, at every width.
- Card grids have two columns with `Spacing.cardGap` (12) between, and one column at f ≥ `TextStyles.scaleOneColumn` (1.5) (components 3.2).
- Cards keep their order; a Small card followed by a Wide one leaves the half row empty. There is no dense packing, so nothing moves when a card changes size elsewhere.

### 0.5 Extremes (brief 5)

| Extreme | How it holds |
|---|---|
| One room | Home shows one room card in the row (width as always, the peek area stays backdrop); no All rooms link |
| Thirty rooms | The row is lazy and snaps card by card; "All rooms ›" is offered from 6 visible rooms (`HomeLayout.offersAllRooms`, computed in `:layout`) and shows the 30 in a grid by level |
| Three entities | Home shows header, the favourites there are (at least one row), weather if any, one room |
| Three hundred entities | Lazy grids in rooms; Add card lists 300 rows lazily with section headings; status counts aggregate (2.3) |
| 40-character names | Card names 2 lines then "…"; room card names 2 lines; room header name 3 lines; sheet head names 2 lines; status parts 2 lines; room part of a favourite's state cut first (components 0.4). The catalog renders "Deckenleuchte Kinderzimmer mit Sternhimmel" everywhere |
| 200 % font | One column; status line at most 2 parts; no forecast days; room cards 377.6 dp high; headings capped (foundations 2.4) |
| Dark | Every screen in both themes from the same roles |
| Small phone 360 dp | Small cards 154 dp wide; room card 248 dp with 80 dp peek; accent swatches in two rows; forecast 3 days or fewer by 6.2 |
| Large phone 448 dp | Small cards 198 dp; room card 336 dp; forecast up to 5 days |

## 1. Home
`HomeScreen`, on the Home palette (Home's backdrop: generated, or the Home backdrop image soft under `Blurs.home` and `Scrims.homeTone*`).

### 1.1 Blocks, top to bottom
| Block | Spacing above it | Component |
|---|---|---|
| Greeting (or notice) | status bar inset + `Spacing.s3` 12 | `Greeting` / `Notice` (components 5.1, 5.5) |
| Status line | `Spacing.s1` 4 | `StatusLine` (2.3) |
| First-start hint (once) | `Spacing.s2` 8 | `FirstStartHint` |
| "Favourites" heading | `Spacing.s3` 12 | `SectionHeading` |
| Favourites grid | `Spacing.headingToContent` 8 (inside the heading) | cards, Small (2.4) |
| Weather | `Spacing.blockGap` 16 | `HomeWeather` |
| "Rooms" heading with "All rooms ›" | `Spacing.s3` 12 | `SectionHeading` with `TextLink` |
| Room row | `Spacing.headingToContent` 8 | `RoomRow` |
| Update row (only when an update is ready) | `Spacing.blockGap` 16 | `UpdateRow` |
| End | `Spacing.listBottom` 40 + navigation bar inset | |

A block that has nothing to show is absent together with the space above it: no favourites → no heading and no grid; no weather control → no weather block; no rooms → no heading and no row (Home is then empty, 11.3).

### 1.2 Home carries no chrome
No app bar, no tab bar, no "+", "…" or pencil. Edit mode opens from a long press anywhere (pass 2, components 0.3).

### 1.3 Status line
Parts, in this order of priority; each kind appears at most once:

| # | Kind | One | Several |
|---|---|---|---|
| 1 | Water detected (moisture detectors) | "Bathroom Leak Sensor: water detected" | "Water detected in 2 places" |
| 2 | Smoke detected | "Hallway Smoke Alarm: smoke detected" | "Smoke detected in 2 places" |
| 3 | Gas or carbon monoxide detected | "Kitchen Gas Sensor: gas detected" | "Gas detected in 2 places" |
| 4 | Lock jammed | "Front Door Lock is jammed" | "2 locks jammed" |
| 5 | Lock unlocked | "Front Door Lock unlocked" | "2 locks unlocked" |
| 6 | Doors and windows open (door and garage detectors, garage doors and gates that are open, window detectors) | "Patio Door open" | doors D, windows N: one door and windows: "Patio Door and 1 window open"; else "2 doors and 3 windows open", "3 windows open", "2 doors open" |
| 7 | Lights on (light cards that are on; a light group counts once) | "1 light on" | "4 lights on" |

- Parts 1 to 4 are warning parts, in `warning`.
- Names are shown as they are; the app never changes their case.
- Only visible, available cards count: hidden cards and auxiliary controls do not, unavailable controls do not.
- At most 3 parts show (2 at f ≥ `TextStyles.scaleFewerStatusParts`). If more exist, the last slot shows "And 2 more" (the number of parts not shown).
- Where a part leads: if every control it counts is in one room, a tap opens that room. Otherwise, and for "And N more", a tap opens `StatusSheet` with every concerned card, grouped by room.
- Nothing on: "All quiet", not tappable.

German aggregation, same rules: „Terrassentür und 1 Fenster offen“, „2 Türen und 3 Fenster offen“, „4 Lichter an“, „Haustür aufgeschlossen“, „Und 2 weitere“ (copy.md, `status_*`).

### 1.4 Favourites
- Shown as Small cards in the two-column grid (one column from f = 1.5), whatever size the card has in its room.
- At most 8 show; the order and the candidates come from `:layout` (pinned first, then by use; before any use, the most plausible candidates).
- Each state line starts with the room ("Living Room · 75%"). Scenes with no state line show the room only.
- Switchable in place: they are the same components as in rooms.

### 1.5 Weather
`HomeWeather` with the forecast days from components 6.2. Absent without a weather control.

### 1.6 Rooms
- Room cards in the row in Home's room order (`:layout`: by level, then use). Hidden rooms are not shown. The "More" room comes last.
- How much of the next card shows: `Spacing.roomCardPeek`, 80 dp, at every width; the card's width adapts (components 4.1).
- Snap: card starts snap to the margin; the last card ends at the right margin (components 4.3).
- "All rooms ›" in the Rooms heading when 6 or more rooms are visible.

### 1.7 Focus order (TalkBack)
Greeting or notice → status parts in order → first-start hint → "Favourites" → favourites row by row, left to right → weather → "Rooms" → "All rooms" → room cards in order, each followed by its room-light disc → update row.

## 2. All rooms
`AllRoomsScreen`, on the Home palette.
- Pinned top bar (0.3) with back.
- Heading "All rooms" in `headingL`, `Spacing.s2` 8 under the top bar.
- Rooms grouped by level, in level order, each group under a `SectionHeading` with the level's name. Rooms without a level come last under "Other rooms". If no room has a level, there are no headings. The "More" room is always the very last tile.
- `RoomTile`s in two columns (one at f ≥ 1.5), gap `Spacing.cardGap`.
- Each tile's face uses its room's palette; the tile text uses that palette's roles.
- Bottom: `Spacing.listBottom` + inset.
- Edit mode: not available here (rooms are arranged on Home).
- Focus order: back → heading → each level heading → its tiles, each followed by its disc.

## 3. Room
`RoomScreen`, on the room's palette.

### 3.1 Layout
| Part | Spacing above it | Spec |
|---|---|---|
| Top bar | status bar inset | pinned (0.3): back, notice |
| Name, meta | `Spacing.s2` 8, or `Sizes.roomTitleImageOffset` 152 with an image | `RoomHeader` (components 4.5) |
| Room-light bar | `Spacing.s5` 20 | `RoomLightBar`; absent without lights |
| Groups | `Spacing.sectionGap` 20 per heading | `GroupHeading` + card grid |
| End | `Spacing.listBottom` + inset | |

Backdrop:
- Generated: the room's wash `backdropTop` → `backdropBottom`, fixed behind the content.
- Image: the soft layer (`Blurs.room`, `Washes.roomTop`, `Washes.roomBottom`) fixed behind the content, and the sharp region (`Scrims.roomTopHeight`, mask and wash ramp stops, `Scrims.systemBar`) attached to the top of the content, so it scrolls away with the header.

### 3.2 Groups and their order
Generated groups (the user can rename, reorder, create and fill groups in edit mode). Order and titles:

| # | Group | Card types and kinds | Name (EN / DE) |
|---|---|---|---|
| 1 | lights | Light | Lights / Licht |
| 2 | scenes | Scene | Scenes / Szenen |
| 3 | heating | Climate | Heating / Heizung |
| 4 | blinds | Cover | Blinds / Rollos |
| 5 | media | Media | Music and TV / Musik und TV |
| 6 | devices | Switch, Generic | Devices / Geräte |
| 7 | openings | Detector door, window, garage door; Lock | Doors and windows / Türen und Fenster |
| 8 | sensors | Sensor; Detector motion, occupancy, presence, moisture, smoke, gas, carbon monoxide, other | Sensors / Sensoren |
| 9 | cameras | Camera | Cameras / Kameras |

- Inside a group, cards keep `:layout`'s order.
- Merging (E's open point, given a number here): a generated group with exactly 1 card merges into the next non-empty group in this order if that group has at most 3 cards. The merged name is "<first> and <second, inner form>" ("Heating and blinds", „Heizung und Rollos“). A merged group does not merge again. A last group with 1 card merges into the previous one under the same rule.
- A room whose cards all end up in one group shows no group heading.
- User groups keep their own name and position; generated groups that the user renamed keep the new name.

### 3.3 Focus order
Back → notice → room name → meta → room-light bar → each group heading → its cards row by row.

### 3.4 Empty room
A room with no visible cards (a new room, or one whose cards are all hidden):
- Header as usual, without the room-light bar.
- Centred under it, `Spacing.s24` 96 below the header: `icon_rooms` at `IconSizes.empty` in muted; `Spacing.s3` 12; "No cards yet" in `headingS`; `Spacing.s2` 8; `body` muted, at most 280 dp wide: "Add the lights and devices that belong in this room."; `Spacing.s5` 20; `MainButton` large "Add card" with `icon_add`, which opens edit mode with `AddCardSheet` for this room.

## 4. Details sheets and other sheets outside edit mode
A details sheet is `<CardType>Sheet` (glossary, Sheet). Opened from a card (its details handle, or the whole card where components 3.1 says so). One at a time, over the room or over Home for favourites.

| Card type | Sheet | Spec |
|---|---|---|
| Light | `LightSheet` | components 7.4 |
| Climate | `ClimateSheet` | 7.5 |
| Cover | `CoverSheet` | 7.6 |
| Media | `MediaSheet` | 7.7 |
| Camera | `CameraSheet` | 7.8 |
| Sensor, Detector | `SensorSheet`, `DetectorSheet` | 7.9 |
| Generic (cannot toggle) | `GenericSheet` | 7.10 |
| any unavailable card | `UnavailableSheet` | 7.12 |
| status part over several rooms | `StatusSheet` | 7.11 |
| lock, garage door, gate (TalkBack action) | `HoldConfirmSheet` | 7.13 |

A sheet updates live with the control's state. When the connection is lost, controls inside the sheet become disabled (components 0.1) and the sheet stays.

## 5. Edit mode
Entry gesture: pass 2. Leaving: "Done", or the back gesture (which acts as Done). Every change applies at once and is stored as a `LayoutChange`; nothing waits for Done.

### 5.1 Edit Home
`HomeScreen` with `isEditing`:
- Greeting and status line are replaced by the edit header: a row of min height `Sizes.buttonHeightLarge` 64, `Spacing.s3` 12 under the status bar: "Edit Home" in `headingS`, and `MainButton` "Done" at the end. No explanatory line (jury 2).
- Favourites: cards in edit appearance (components 3.15). Drag reorders; dropping a favourite into a new position pins it there. Tap opens `CardEditSheet` without the Size section (favourites are always Small on Home).
- Weather: tap opens `WeatherEditSheet`.
- Rooms heading: "New room" `TextLink` (with `icon_add`) in place of "All rooms". Room cards in edit appearance; drag reorders rooms; tap opens `RoomEditSheet`. Hidden rooms show as ghosts in the row.
- Edit bar (components 8.14): Add card, Backdrop, Reset, Settings.
- The first-start hint is gone for good once edit mode has opened.

### 5.2 Edit Room
`RoomScreen` with `isEditing`:
- Top bar: back (acts as Done), and `MainButton` "Done" at the end of the top bar.
- The room name becomes a `RoomNameField` (components 8.9). Clearing it returns to the automatic name.
- Room-light bar shown, not operable.
- Group headings in edit form (components 4.7): rename in place, grip to reorder.
- Cards in edit appearance; drag moves within and between groups; hidden cards as ghosts; tap opens `CardEditSheet`. Empty groups show as an empty drop slot.
- Edit bar: Add card, New group, Backdrop, Reset room.

### 5.3 Edit sheets

| Sheet | From | Spec |
|---|---|---|
| `CardEditSheet` | tap on a card | components 7.14: name, icon, image, size, pin, room, hide/show, reset card |
| `RoomPickerSheet` | Room row in the card edit sheet | 7.19 |
| `RoomEditSheet` | tap on a room card (Edit Home) | 7.15 |
| `WeatherEditSheet` | tap on weather (Edit Home) | 7.20 |
| `BackdropSheet` | edit bar Backdrop | 7.16: Home with accent; room without |
| `ResetSheet` | edit bar Reset / Reset room | 7.17 |
| `NewRoomSheet` | "New room" link; "New room" row in the room picker | 7.18 |
| `NewGroupSheet` | edit bar New group | 7.18 |
| `AddCardSheet` | edit bar Add card; empty room; empty Home | 7.21 |
| `CropSheet` | after the system photo picker | 7.22 |

### 5.4 Add card: where a card goes
- From a room: the card is placed at the end of the room's matching generated group (or the last user group if the room has no generated group for it), keeping its current room elsewhere unless it is auxiliary or has no card yet. **Decision:** adding a control that already has a visible card in another room moves that card here (one control, one card); the row says "Kitchen · Off" before, so the move is visible.
- From Home: the card is pinned to the favourites. If it had no card (auxiliary), it also gets one in its device's room, or in "More".
- Each add offers Undo in the edit bar.

### 5.5 New room and new group
- New room: `NewRoomSheet`, then the new, empty room opens in Edit Room (3.4 inside edit mode: the Add card main action is there too). It is added to the end of the room row.
- New group: `NewGroupSheet`; the group appears at the end of the room with an empty slot; cards are dragged into it. An empty group is not shown outside edit mode and is kept.

### 5.6 Reset and undo
- Reset card, room, Home or everything drops the matching changes; the generated layout shows again; Home Assistant is never touched.
- "Everything" also resets the accent to Lamp and every backdrop to Automatic.
- After a reset, hide, show, add, create or move between rooms, the edit bar offers Undo for `Timing.undoDwell` (components 8.14). Undo restores exactly the dropped changes.

### 5.7 Backdrop and accent
- Home: Automatic, or Choose image (system photo picker → `CropSheet` with the window frame). The accent picker applies app-wide at once.
- Room: Automatic, From Home Assistant (the area picture, if any), or Choose image. The starting value for a room with an area picture is From Home Assistant.
- After a new image the soft layer is computed (foundations 8.2). Until it is ready (below one second), the previous backdrop stays.

## 6. Settings
`SettingsScreen`, on the Home palette. Connection, sign-out, version and update; nothing else.

| Part | Spec |
|---|---|
| Top bar | pinned (0.3), back |
| Heading | "Settings" in `headingL`, `Spacing.s2` 8 under the top bar |
| Section "Home Assistant" | `SectionHeading`; `ValueRow`s: "Home" → home name; "Address" → the address in use with "· at home" or "· away" ("homeassistant.local:8123 · at home"); "Connection" → "Connected" / "Reconnecting" / "Not reachable" / "No network". (The row is not called "Status": the glossary keeps that word for the status line.) With a cleartext connection, a `support` muted line with `icon_cleartext` 20 under the rows: "Unencrypted. Allowed on your home network only." |
| Section "Update" | 12.2 |
| Sign out | `Spacing.sectionGap` 20 above: `QuietButton` full width, large, `icon_sign_out`, "Sign out" → `SignOutSheet` |
| End | `Spacing.listBottom` + inset |

The internal and external addresses switch by themselves; Settings only shows which one is in use. There is nothing to set.

## 7. Connect
`ConnectScreen`. B's structure (b/15-states-first-start) in E's tokens and the user's accent (default Lamp), jury 19. Palette: the generated palette of catalog backdrop `generatedClay` (hue slot 45°), until a home exists.

### 7.1 Layout
- Top block, `Spacing.s24` 96 under the status bar: the app's name (`app_name`) in `headingL`; under it, `Spacing.s2` 8, `body` muted: "Your home, from Home Assistant."
- Bottom block, anchored to the bottom with `Spacing.s10` 40 + navigation inset below: the step's content (7.2 to 7.6).
- At f ≥ 1.5 or when the keyboard is open, both blocks are in one scrolling column and the bottom block follows the top block with `Spacing.s8` 32.

### 7.2 Discovery
| State | Bottom block |
|---|---|
| Looking (up to `Timing.discoveryWait`) | `SectionHeading` "Looking for Home Assistant" with a `PendingRing` before it; `QuietButton(fill = false)` "Enter an address" |
| Found one | `SectionHeading` "Found on this network"; `ServerRow` selected; `Spacing.s4` 16; `MainButton` large, full width: "Connect to Maple House"; `Spacing.s2` 8; `QuietButton(fill = false)` "Enter an address", centred |
| Found several | as one, rows stacked with gap 12, the first selected; the main button names the selected home |
| Found none | `SectionHeading` "No Home Assistant found on this network"; `MainButton` large "Enter an address"; discovery keeps running and a server that appears is shown |
| No network | `SectionHeading` "No network"; `body` muted "Connect the phone to your home network or enter an address."; `MainButton` large "Enter an address" |

### 7.3 Address
- `SectionHeading` "Address"; `Field` with placeholder "homeassistant.local:8123", keyboard type Uri, no autocorrect, IME action Go; `Spacing.s4` 16; `MainButton` large "Connect"; `QuietButton(fill = false)` "Back to search" if discovery is available.
- What is typed is used as entered; the rules for scheme and port follow `decisions/sign-in-and-connection.md` (pending). The screen shows these outcomes as an `ErrorLine` under the field:

| Outcome | Line |
|---|---|
| nothing answers | "Nothing answers at this address." |
| something answers that is not Home Assistant | "This is not a Home Assistant." |
| plain http to an address outside the home network | "Use https for addresses outside your home network." |
| certificate not valid | "The certificate of this address is not valid." |
| plain http inside the home network | not an error: `support` muted line with `icon_cleartext`: "Unencrypted. Allowed on your home network only." |

### 7.4 Sign-in
- Connect → the main button is pending ("Connect to Maple House" with a ring) until Home Assistant's own sign-in opens in the browser (Custom Tab).
- While the browser is open, the bottom block shows: "Sign in to Maple House" in `headingS`; `body` muted "Home Assistant's sign-in is open in your browser."; `QuietButton` large "Open sign-in again"; `QuietButton(fill = false)` "Cancel".
- Cancelled or failed: back to the found or address state, with an `ErrorLine` "Sign-in did not finish. Try again."
- The sign-in is gone (refresh failed): Connect opens with the server preselected and, above the main button, `body` `onSurface`: "Sign in again to continue." (copy `connect_sign_in_again`).

### 7.5 First load (no spinner)
After sign-in, before any state exists:
- The top block shows the home name in `headingL` instead of the app's name.
- The bottom block lists three steps, `body`, each with a 20 dp leading slot: "Reading rooms", "Reading devices", "Arranging Home". The current step is `onSurface` with the slot empty; done steps are muted with `icon_check` in muted; coming steps are muted. No spinner and no ring.
- When done: Home (or Room proposal) replaces the screen. Usually this takes under two seconds.
- Fails: `ErrorLine` "Home Assistant stopped answering. Try again." and `MainButton` "Try again".

### 7.6 Focus order
App name → sub-line → section heading → server rows → main button → text button.

## 8. Room proposal
`RoomProposalScreen`, shown once when the server has no areas at all (brief 3.3). Palette as Connect.
- Top: `Spacing.s8` 32 under the status bar: "Rooms for Haus Berger" in `headingL` (3 lines); `Spacing.s2` 8; `body` muted: "Proposed from your device names. You can change them later."
- List, `Spacing.s6` 24 below: per proposed room one block on `surface`, `Radii.card`, padding 16, gap `Spacing.cardGap` between blocks: name `strong`; `support` muted: "6 devices: Deckenlampe, Stehlampe and 4 more" (at most two names, then the rest counted). Read-only; changes happen later in edit mode.
- The last block is the "More" room: "More · 23 devices that fit no room".
- Bottom, pinned, on `backdropBottom` with a hairline top edge: `MainButton` large, full width: "Use these rooms"; `QuietButton(fill = false)` "Skip" under it. Bottom padding `Spacing.s4` 16 + inset.
- Skip: every device goes into "More"; Home shows one room. Proposals can be used later through edit mode (New room, Room for a card).
- TalkBack: heading → sub-line → blocks in order → Use these rooms → Skip.

## 9. Update
### 9.1 On Home
When the update manifest names a higher version, `UpdateRow` appears at the end of Home: "Version 0.2.0 is ready · Install ›". Tap → Settings, scrolled to the Update section. Nothing pops up; there is no badge.

### 9.2 In Settings
| State | Section content |
|---|---|
| up to date | `ValueRow` "Version" → "0.1.0"; `support` muted "Up to date · checked 18:32"; `QuietButton` "Check now" |
| checking | "Checking for an update" with `PendingRing` |
| ready | `ValueRow` "Version" → "0.1.0"; `body` `onSurface` "Version 0.2.0 is ready"; `MainButton` large, full width, "Download and install" |
| downloading | `ProgressLine` with "4.2 of 18 MB"; `QuietButton(fill = false)` "Cancel" |
| verifying | "Checking the download" with `PendingRing` |
| installing | the system's installer takes over; when it returns without installing: "Installation was not finished." and the main button "Install" |
| allow installs needed | `body` "Allow this app to install updates, then come back." and `MainButton` "Open Android settings" (to the app's install-unknown-apps page) |
| failed (network) | `ErrorLine` "The download stopped. Try again." and `MainButton` "Try again" |
| failed (checksum) | `ErrorLine` "The download was damaged. Try again." and `MainButton` "Try again" |
| manifest not reachable | `support` muted "Could not check for updates · last checked 18:32" and `QuietButton` "Check now" |

## 10. Cards and screens while operating
The behaviour of every card per tap is in components 3. Screens add:
- A tap shows effect within 100 ms and plays the haptic from foundations 13.
- A status change from Home Assistant updates every place that shows it (card, room card meta, room-light bar, status line, favourites) in the same frame.

## 11. Screen states
Every state is designed (brief 5). Per screen:

### 11.1 First start, cold start, loading
| Case | What shows |
|---|---|
| Very first start, not signed in | Connect, looking (7.2). Never a spinner screen |
| First start after sign-in, before any state exists | Connect's first-load steps (7.5), then Home or Room proposal |
| First Home after the first load | Home, complete, with the first-start hint |
| Cold start, signed in | Home at once from the last known state (no wait, no placeholder); the connection starts in the background. While it is not yet Connected, nothing is shown for `Timing.reconnectingQuiet`, then the notice (Reconnecting) |
| Room opened while loading | a room is always known from the last known state; it never loads |

There is no loading state with placeholders anywhere: everything is shown from the last known state or not at all.

### 11.2 Connection states
| State | Home | Room, All rooms | Sheets | Cards |
|---|---|---|---|---|
| Connected | normal | normal | normal | normal |
| Reconnecting (< 2 s) | nothing changes | nothing changes | nothing changes | nothing changes |
| Reconnecting | notice in the greeting slot (pinned bar when scrolled, 0.3) | notice in the top bar | controls disabled | disabled (components 3.3) |
| Not reachable (Reconnecting > 30 s) | notice "Home Assistant not reachable · as of 18:32" | same | same | same |
| Offline | notice "No network · as of 18:32" | same | same | same |
| Reconnected | notice goes; cards return to live state; any state changed meanwhile updates | | | |

The status line keeps showing the last known state while not Connected.

### 11.3 Empty
| Case | What shows |
|---|---|
| Home with nothing to show (no room has a card) | greeting; "All quiet"; centred block as 3.4 with `icon_rooms`: "Nothing to show yet" (`headingS`), "Home Assistant has no lights, switches or other devices this app shows." (`body` muted), `MainButton` large "Add card" (opens edit mode and `AddCardSheet` to favourites, where auxiliary controls can be found) |
| Room without cards | 3.4 |
| No favourites | the block is absent (1.1) |
| No weather | absent (1.1) |
| Add card, no match | components 7.21 |
| All rooms with fewer than 6 rooms | not offered |

### 11.4 Error (screen level)
Home cannot be shown: there is no last known state and the first load failed (only possible right after sign-in), or stored data cannot be read.
- Home's palette (or Connect's if there is no home name), no backdrop image.
- Centred: `icon_server_unreachable` at `IconSizes.empty` in muted; "Can't reach Maple House" in `headingS`; `body` muted "Home Assistant did not answer. The app keeps trying."; `MainButton` large "Try again"; `QuietButton(fill = false)` "Settings".

Command errors are on the card (components 0.2), never a screen.

### 11.5 Unavailable and unknown
- Unavailable control: its card (components 3.3); a tap opens `UnavailableSheet`. A room whose lights are all unavailable shows the disc and bar unavailable. Unavailable controls do not count in the status line.
- Unknown state: "Unknown" on the card; numbers "–"; weather condition unknown "–" with `icon_weather_unknown`.
- Unavailable weather: components 6.3.

## 12. Number and unit formats, as they appear
Rules in foundations 10. Examples per place:

| Place | English | German |
|---|---|---|
| Room card meta | 21.3° · 1 light on | 21,3° · 1 Licht an |
| Room card meta, no lights on | 22.1° · Lights off | 22,1° · Licht aus |
| Room header meta | 21.3° · 46% humidity | 21,3° · 46 % Luftfeuchte |
| Room-light bar | 1 of 3 on · 75% | 1 von 3 an · 75 % |
| Light card (favourite) | Living Room · 75% | Wohnzimmer · 75 % |
| Climate card | 20.6° · Heating to 21° | 20,6° · Heizt auf 21° |
| Climate card, half degree | Heating to 21.5° | Heizt auf 21,5° |
| Climate sheet | Now 20.6° · Heating | Jetzt 20,6° · Heizt |
| Cover card | 60% open | 60 % offen |
| Switch card | On · 62.5 W | An · 62,5 W |
| Sensor card | 640 ppm | 640 ppm |
| Energy | 0.42 kWh · 41.7 kWh | 0,42 kWh · 41,7 kWh |
| Large power | 12.5 kW | 12,5 kW |
| Negative temperature | −4° · −0.5° | −4° · −0,5° |
| Weather now / day | 5° · Tue 8° 3° | 5° · Di 8° 3° |
| Notice | No network · as of 18:32 | Kein Netz · Stand 18:32 |
| Camera | Still · 18:38 | Standbild · 18:38 |
| Update | 4.2 of 18 MB | 4,2 von 18 MB |
| Add card count | 5 of 175 controls | 5 von 175 Einträgen |
| Reset summary | 9 changes in Home and 3 rooms | 9 Änderungen in Zuhause und 3 Räumen |
| 12-hour system setting (English) | as of 6:32 pm | – |
