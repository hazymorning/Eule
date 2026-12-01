# Screens

Pass 2 with the round-0 and round-1 revisions (marked "round 0" and "round 1"). Layout uses the tokens in `foundations.md` and the components in `components.md`. Examples are on the 412 dp reference phone unless a width is named. Motion between and inside screens is in foundations 12; gestures in components 0.3. Behaviour of self-setup (which rooms, groups, favourites and cards exist, and their order) is `decisions/layout-heuristics.md`; this file governs how it is presented.

## 0. Structure

### 0.1 Destinations
Exactly six screens (glossary): `ConnectScreen`, `RoomProposalScreen`, `HomeScreen`, `RoomScreen`, `AllRoomsScreen`, `SettingsScreen`. Everything else is a sheet over one of them (components 7). Edit mode is one app-wide mode of `HomeScreen`, `RoomScreen` and `AllRoomsScreen` (components 0.3.6).

| From | To | How |
|---|---|---|
| app icon, signed in | Home | at once, last known state (11.1) |
| app icon, not signed in | Connect | at once |
| Connect | Room proposal | after the first load, only when no area holds a controllable device (8) |
| Connect, Room proposal | Home | after the first load / Use these rooms / Skip |
| Home | Room | tap on a room card (the room transition, foundations 12.4) |
| Home | All rooms | "All rooms ›" |
| All rooms | Room | tap on a room tile (the room transition grows from the tile) |
| Home (edit), update notice, error screen | Settings | edit bar Settings; the update notice (components 5.5); error screen "Settings" |
| Edit Home or All rooms | Room, still editing | "Open room" in `RoomEditSheet` |
| any | Connect | sign-out, or the sign-in is gone |

Back: Room → where it came from (Home or All rooms); All rooms → Home; Settings → where it came from; Home → leaves the app; Connect (first run) → leaves the app. An open sheet closes first. In edit mode, back on Home leaves edit mode; in a room or All rooms it pops the screen and edit mode stays (components 0.3.6). Destinations other than a room cross-fade (foundations 12.5).

### 0.2 Scrolling
- Home, Room, All rooms, Settings and Room proposal scroll vertically as one list (`LazyColumn` or `LazyVerticalGrid` with full-span headings). No header is sticky except the top bar of 0.3.
- Scroll positions survive rotation, process death and returning from the background (`rememberSaveable` list state per screen and per room).
- Overscroll is the platform's.

### 0.3 Pinned top bar
Room, All rooms and Settings have a top bar (`Sizes.topBarHeight` 56) holding the back button and, when the connection is not Connected, the notice. At scroll position 0 it has no fill. As soon as content scrolls under it, it gets an opaque `backdropTop` fill and a `Strokes.hairline` bottom edge in `hairline`, so content never shows through it.
Home has no top bar. When Home is scrolled so that the greeting slot is off screen and the connection is not Connected, the same bar appears pinned at the top with the notice and no back button. The fill and the bar fade in and out with `Motion.fade`.

### 0.4 Grid
- Margin `Spacing.screenMargin` (20) left and right on every screen and sheet, at every width.
- Card grids have two columns with `Spacing.cardGap` (12) between, and one column at f ≥ `TextStyles.scaleOneColumn` (1.5) (components 3.2).
- Cards keep their order; a Small card followed by a Wide one leaves the half row empty. There is no dense packing, so nothing moves when a card changes size elsewhere.

### 0.5 Extremes (brief 5)

| Extreme | How it holds |
|---|---|
| One room | Home shows one room card in the row (width as always, the peek area stays backdrop); no All rooms link |
| Thirty rooms | The row is lazy and snaps card by card; "All rooms ›" is offered from `Counts.allRoomsFrom` (6) visible rooms and shows the 30 in a grid by level; generated hues repeat at most three times (foundations 9.6.3) |
| Three entities | Home shows header, the favourites there are (at least one row), weather if any, one room |
| Three hundred entities | Lazy grids in rooms; Add card lists 300 rows lazily with section headings; status counts aggregate (2.3) |
| 40-character names | Card names 2 lines then "…"; room card names 2 lines; room header name 3 lines; sheet head names 2 lines; status parts 2 lines with only the name cut (components 5.2); room part of a favourite's state cut first, and dropped when the state needs a line of its own (components 0.4); fields one line with "…" when unfocused (components 8.9). The catalog renders "Deckenleuchte Kinderzimmer mit Sternhimmel" everywhere |
| 200 % font | One column; status line at most `Counts.statusPartsScaled` parts; no forecast days; room cards 377.6 dp high (the disc is at the top end at every scale); room tiles 272 dp high; headings capped (foundations 2.4); fixed-width rows reflow (components 0.7) and words break only with a hyphen (foundations 2.3); state values are never cut, and values on a line with a lead take their own line (components 0.4); notices wrap (components 5.5); the room name over an image stays inside the room-top text zone (3.1) |
| Dark | Every screen in both themes from the same roles |
| Small phone 360 dp | Small cards 154 dp wide; room card 248 dp with 80 dp peek; accent swatches in two rows; icon choice 4 per row; backdrop tiles 96 dp wide; forecast 3 days at 1.0 (components 6.2) |
| Large phone 448 dp | Small cards 198 dp; room card 336 dp; forecast 4 days at 1.0 (components 6.2, round 1) |

## 1. Home
`HomeScreen`, on the Home palette (Home's backdrop: generated from `Seed.Home`, or the Home backdrop image's soft layer under `Blurs.home` and the `Washes.homeTop`/`homeBottom` floors, raised per image to its solved wash alpha; foundations 8.4).

### 1.1 Blocks, top to bottom
| Block | Spacing above it | Component |
|---|---|---|
| Greeting (or a notice: the connection notice, else the update notice) | status bar inset + `Spacing.s3` 12 | `Greeting` / `Notice` (components 5.1, 5.5) |
| Status line | `Spacing.s1` 4 | `StatusLine` (2.3) |
| First-start hint (once) | `Spacing.s2` 8 | `FirstStartHint` |
| "Favourites" heading | `Spacing.s3` 12 | `SectionHeading` |
| Favourites grid | `Spacing.headingToContent` 8 (inside the heading) | cards, Small (2.4) |
| Weather | `Spacing.blockGap` 16 | `HomeWeather` |
| "Rooms" heading with "All rooms ›" | `Spacing.s3` 12 | `SectionHeading` with `TextLink` |
| Room row | `Spacing.headingToContent` 8 | `RoomRow` |
| End | `Spacing.listBottom` 40 + navigation bar inset | |

Home has no update row: a ready update that needs the user shows as the update notice in the greeting slot (9).

A block that has nothing to show is absent together with the space above it: no favourites → no heading and no grid; no weather control → no weather block; no rooms → no heading and no row (Home is then empty, 11.3).

### 1.2 Home carries no chrome
No app bar, no tab bar, no "+", "…" or pencil. Edit mode opens from a long press anywhere except on a hold surface (components 0.3.1); the first-start hint teaches it on itself.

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
- What counts is every generated card (`HomeLayout.statusCards`), hidden and left-out cards included (a window detector left in More still counts; `decisions/layout-heuristics.md` departure 4). Auxiliary controls without a card do not count; unavailable controls do not.
- At most `Counts.statusParts` (3) parts show (`Counts.statusPartsScaled` (2) at f ≥ `TextStyles.scaleFewerStatusParts`). If more exist, the last slot shows "And 2 more" (the number of parts not shown).
- Where a part leads: a tap opens `StatusSheet` (components 7.11) with every concerned card, grouped by room, hidden and left-out ones included. "And N more" opens it with the cards of every part not shown. **Decision (pass 2):** pass 1 opened the room when every counted card was in one room; a hidden or left-out card is not in its room's grid, so the sheet is the one place that always shows what the part counts.
- Nothing on: "All quiet", not tappable.

German aggregation, same rules: „Terrassentür und 1 Fenster offen“, „2 Türen und 3 Fenster offen“, „4 Lichter an“, „Haustür aufgeschlossen“, „Und 2 weitere“ (copy.md, `status_*`).

### 1.4 Favourites
- Shown as Small cards in the two-column grid (one column from f = 1.5), whatever size the card has in its room.
- `Counts.favouriteSlots` (4, E's 2 × 2) show; when more cards are pinned, all pinned cards show. Which cards, and their order, is `:layout`'s (pinned first in pin order, then by use, then Home Assistant's frozen usage prediction while local use is low, then the most plausible cards, at most 2 per room and 2 per card type). A camera takes one slot.
- The set changes only at a re-rank (a cold start, or a return after 30 minutes), never while Home is visible, so nothing moves under the finger.
- Each card shows its trimmed name, and its state line starts with the room ("Living Room · 75%"). Scenes with no state line show the room only, as their state line ("Living Room"), in muted.
- Switchable in place: they are the same components as in rooms.
- A favourite's edit sheet hides it from the favourites only ("Hide from favourites", components 7.14).

### 1.5 Weather
`HomeWeather` with the forecast days from components 6.2. Absent without a weather control.

### 1.6 Rooms
- Room cards in the row in Home's room order (`:layout`): by level from the ground floor up (0, 1, 2, …, then −1, −2, …), levels without a number after, rooms without a level last; within a level by use, with hysteresis, recomputed only at a re-rank. The "More" room is always last; it shows only when it holds a visible card and has no room light and no temperature. Hidden rooms are not shown outside edit mode.
- How much of the next card shows: `Spacing.roomCardPeek`, 80 dp, at every width; the card's width adapts (components 4.1).
- Snap: card starts snap to the margin; the last card ends at the right margin (components 4.3).
- "All rooms ›" in the Rooms heading when `Counts.allRoomsFrom` (6) or more rooms are visible.

### 1.7 Focus order (TalkBack)
Greeting or notice (the update notice is a button) → status parts in order → first-start hint → "Favourites" → favourites row by row, left to right → weather → "Rooms" → "All rooms" → room cards in order, each followed by its room-light disc.

## 2. All rooms
`AllRoomsScreen`, on the Home palette.
- Pinned top bar (0.3) with back.
- Heading "All rooms" in `headingL`, `Spacing.s2` 8 under the top bar.
- Rooms grouped by level, in level order, each group under a `SectionHeading` with the level's name. Rooms without a level come last under "Other rooms". If no room has a level, there are no headings. The "More" room is always the very last tile.
- `RoomTile`s in two columns (one at f ≥ 1.5), gap `Spacing.cardGap`, in one `LazyVerticalGrid` (`AllRoomsGrid`) whose level headings span the full width (round 0). Every tile has the same height (components 4.4), so rows line up and a moved tile can change rows with `Motion.reorder`; pass 2's column of two-tile rows could not move a tile across rows.
- Each tile's face uses its room's palette; the tile text uses that palette's roles.
- Bottom: `Spacing.listBottom` + inset.
- Edit mode (components 0.3.6): the top bar holds back, Undo and Done (components 8.19); tiles take the edit appearance (components 4.4); a tap opens `RoomEditSheet`, a long press picks a tile up and moves it in two dimensions within its level (the level comes from Home Assistant, so the drop slot never leaves the tile's level group); the order written is Home's room order, so a move here and in the room row are the same change. Hidden rooms show as ghosts in their level. Edit bar: New room, Reset.
- Focus order: back → heading → each level heading → its tiles, each followed by its disc.

## 3. Room
`RoomScreen`, on the room's palette.

### 3.1 Layout
| Part | Spacing above it | Spec |
|---|---|---|
| Top bar | status bar inset | pinned (0.3): back, notice |
| Name, meta | `Spacing.s2` 8, or `Sizes.roomTitleImageOffset` 152 with an image; with an image the name's top is never higher than `Washes.roomTopRampEnd` × `Scrims.roomTopHeight` (223.2 dp) below the top of the sharp region, so the header stays in the room-top text zone at every font scale (foundations 8.5) | `RoomHeader` (components 4.5) |
| Room-light bar | `Spacing.s5` 20 | `RoomLightBar`; absent without lights |
| Groups | `Spacing.sectionGap` 20 per heading | `GroupHeading` + card grid |
| End | `Spacing.listBottom` + inset | |

Backdrop:
- Generated: the room's wash `backdropTop` → `backdropBottom`, fixed behind the content.
- Image: the soft layer (`Blurs.room`) under the wash at its solved alpha (floors `Washes.roomTop`, `Washes.roomBottom`; foundations 8.4) fixed behind the content, and the sharp region (`Scrims.roomTopHeight`, mask, wash ramp with its solved end alpha, `Scrims.systemBar`; foundations 8.5) attached to the top of the content, so it scrolls away with the header.
- The "More" room has a generated backdrop keyed `more`, no room light and no temperature.

### 3.2 Groups and their order
Which groups exist and the card order inside them are `:layout`'s (`decisions/layout-heuristics.md` §8.3 S11); their names and look are this file's.

- **Below the threshold:** a room with fewer than `Counts.groupingMinCards` (7) visible cards has one unnamed group and shows no group heading. Up to six cards read calmly without headings.
- **From the threshold:** one group per topic (`GroupTopic`), in this order, empty topics absent:

| # | Topic | Card types | Heading (EN / DE, key) |
|---|---|---|---|
| 1 | Light | Light | Lights / Licht (`room_group_light`) |
| 2 | Scene | Scene | Scenes / Szenen (`room_group_scene`) |
| 3 | Climate | Climate | Heating / Heizung (`room_group_climate`) |
| 4 | Cover | Cover (blinds, curtains, garage doors, gates) | Blinds / Rollos (`room_group_cover`) |
| 5 | Media | Media | Music and TV / Musik und TV (`room_group_media`) |
| 6 | Other | Switch, Generic, Sensor | Devices / Geräte (`room_group_other`) |
| 7 | Safety | Lock, Camera, Detector | Safety / Sicherheit (`room_group_safety`) |

- **The "More" room:** below the threshold as any room. From the threshold, **room-word groups** come first: one per room-word class with at least 2 visible cards, at least 1 of them controllable, in lexicon order, headed with the class's name in the server language if it is English or German, else in the UI language ("Bad", "Flur", "Kinderzimmer"; copy `room_word_<classId>_name`). Then the topic groups for the rest.
- **Card order inside a group:** by card type in the topic's order, cards that include others (a light group) first, then natural name order (digits compared as numbers: "Spot 2" before "Spot 10"); `:layout` decides it.
- **Created groups** follow the generated groups in creation order. User renames keep their name. The group order within a room is the room's own order and can be changed in edit mode (by the grip).
- Pass 1's nine groups and its merging of one-card groups are withdrawn: the threshold does that job, and the topics are `:layout`'s.

### 3.3 Focus order
Back → notice → room name → meta → room-light bar → each group heading → its cards row by row.

### 3.4 Empty room
A room with no visible cards: a created room, a confirmed proposal room that holds nothing (both always show), or a room whose cards are all hidden:
- Header as usual, without the room-light bar.
- Centred under it, `Spacing.s24` 96 below the header: `icon_rooms` at `IconSizes.empty` in muted; `Spacing.s3` 12; "No cards yet" in `headingS`; `Spacing.s2` 8; `body` muted, at most `Sizes.proseMaxWidth` (280) wide: "Add the lights and devices that belong in this room."; `Spacing.s5` 20; `MainButton` large "Add card" with `icon_add`, which opens edit mode with `AddCardSheet` for this room.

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
One app-wide mode (components 0.3.6): a long press anywhere on Home, a room or All rooms, except on a hold surface and inside sheets, opens it with `Haptics.editStart`; the screen takes its edit appearance over `Motion.editEnter`. Leaving: "Done" on any screen. Back closes an open sheet first, then on Home leaves edit mode; in a room or All rooms back pops the screen and edit mode stays. Every edit applies at once as one edit step; nothing waits for Done. Every edit step can be undone from the edit header (components 8.19), up to 20, also after Done and after a restart.

### 5.1 Edit Home
`HomeScreen` with `isEditing`:
- Greeting and status line are replaced by the edit header (components 8.19): "Edit Home", Undo, Done. No explanatory line (jury 2).
- Favourites: cards in edit appearance (components 3.15). A long press picks one up; dropping it in a new position writes the favourites' order and pins it if it was not pinned. Tap opens `CardEditSheet` without the Size section and with "Hide from favourites" (favourites are always Small on Home).
- Weather: tap opens `WeatherEditSheet`.
- Rooms heading: "New room" `TextLink` (with `icon_add`) in place of "All rooms". Room cards in edit appearance; a long press picks one up and the room row is the list (it turns by dwell at its edges, components 0.3.7); tap opens `RoomEditSheet`. Hidden rooms, and rooms left out because they hold no controllable card, show as ghosts in the row; their sheet offers Show.
- Edit bar (components 8.14): Add card, Backdrop, Reset, Settings.
- The first-start hint is gone for good once edit mode has opened.

### 5.2 Edit Room
`RoomScreen` with `isEditing`, entered by a long press in the room, by opening a room while editing, or by "Open room" in `RoomEditSheet`:
- Top bar: back, then at the end Undo and `MainButton` "Done" (components 8.19). Back pops the room and edit mode stays.
- The room name becomes a `RoomNameField` (components 8.9). Clearing it returns to the automatic name.
- Room-light bar shown, not operable.
- Group headings in edit form (components 4.7): rename in place, grip to move the group.
- Cards in edit appearance; a long press picks one up; it moves within and between groups; hidden cards as ghosts; tap opens `CardEditSheet`. Empty groups show as an empty drop slot.
- Edit bar: Add card, New group, Backdrop, Reset room.

### 5.3 Edit sheets

| Sheet | From | Spec |
|---|---|---|
| `CardEditSheet` | tap on a card | components 7.14: name, icon, image, size, pin, room, hide/show, reset card |
| `RoomPickerSheet` | Room row in the card edit sheet | 7.19 |
| `RoomEditSheet` | tap on a room card (Edit Home) or room tile (All rooms) | 7.15: Open room, name, backdrop, hide/show, reset room |
| `WeatherEditSheet` | tap on weather (Edit Home) | 7.20 |
| `BackdropSheet` | edit bar Backdrop | 7.16: Home with accent; room without |
| `ResetSheet` | edit bar Reset / Reset room | 7.17 |
| `NewRoomSheet` | "New room" link; "New room" row in the room picker; edit bar New room (All rooms) | 7.18 |
| `NewGroupSheet` | edit bar New group | 7.18 |
| `AddCardSheet` | edit bar Add card; empty room; empty Home | 7.21 |
| `CropSheet` | after the system photo picker | 7.22 |

### 5.4 Add card: what a tap on Add does
What is written is `:layout`'s (`decisions/layout-heuristics.md` §8.7); the result as the user sees it:
- **A control that already stands for a card** (the main control of a generated card, whether shown, hidden, left out or absorbed into a group card): that card is shown and moved here; no second card is made. From a room it lands at the end of the room's group for its topic (or the room's one group below the threshold, or its last created group if it has no topic group); from Home it is pinned to the favourites and stays in its room. The result row says "Kitchen · Off" before, so a move is visible.
- **Any other control** (a further control of a device, an auxiliary or device-less control): a new card for that control. From a room it lands at the end of the group as above; from Home it becomes a pinned favourite with no room.
- Each add plays `Haptics.undo`, turns the row's button to "Added" and offers Undo in the edit bar.

### 5.5 New room and new group
- New room: `NewRoomSheet`, then the new, empty room opens in Edit Room (3.4 inside edit mode: the Add card main action is there too). It is added to the end of the room row. When "More" has room-word groups, the sheet offers them as one-tap rooms ("Found in More"): the room takes the class's name and words, and the matching cards move in by themselves.
- New group: `NewGroupSheet`; the group appears at the end of the room with an empty slot; cards are dragged into it. An empty group is not shown outside edit mode and is kept.

### 5.6 Reset and undo
- Reset card, room, Home or everything drops the matching changes at once, with no confirmation, as one edit step; the generated layout shows again; Home Assistant is never touched.
- Home also resets the accent to Lamp and Home's backdrop to Automatic, and the order and pins of favourites and rooms. Everything resets every change, every backdrop included, but never the room proposal's answer and never use.
- After a reset, hide, show, add, create or a move to another room, the edit bar's undo line offers Undo for `Timing.undoDwell` (components 8.14). The edit header's Undo is always there (components 8.19). Undo restores exactly the previous state of the changes.

### 5.7 Backdrop and accent
- Home: Automatic, or Choose image (system photo picker → `CropSheet` with the window frame). The accent picker applies app-wide at once, in one frame.
- Room: Automatic, From Home Assistant (the area picture, if any), or Choose image. The starting value for a room with an area picture is From Home Assistant.
- After a new image the prepare step runs (foundations 8.2, under 150 ms). Until it is ready the previous backdrop stays; then the new one cross-fades in over `Motion.backdropCrossfade`.

## 6. Settings
`SettingsScreen`, on the Home palette. Connection, sign-out, version and update; nothing else.

| Part | Spec |
|---|---|
| Top bar | pinned (0.3), back |
| Heading | "Settings" in `headingL`, `Spacing.s2` 8 under the top bar |
| Section "Home Assistant" | `SectionHeading`; `ValueRow`s: "Home" → home name; "Address" → the address in use with "· at home" or "· away" ("homeassistant.local:8123 · at home"); "Connection" → "Connected" / "Reconnecting" / "Not reachable" / "No network". (The row is not called "Status": the glossary keeps that word for the status line.) With a cleartext connection, a `CleartextLine` (components 8.22) under the rows: "Unencrypted. Allowed on your home network only." |
| Section "Update" | `SectionHeading` "Update"; `ValueRow` "Version" → "0.3.0" (`settings_version`); `UpdateRow` (components 5.6) with the phase's text, supporting line and action (9.2) |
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
| plain http inside the home network | not an error: a `CleartextLine` (components 8.22): "Unencrypted. Allowed on your home network only." |

### 7.4 Sign-in
- Connect → the main button is pending ("Connect to Maple House" with a ring) until Home Assistant's own sign-in opens in the browser (Custom Tab).
- While the browser is open, the bottom block shows: "Sign in to Maple House" in `headingS`; `body` muted "Home Assistant's sign-in is open in your browser."; `QuietButton` large "Open sign-in again"; `QuietButton(fill = false)` "Cancel".
- Cancelled or failed: back to the found or address state, with an `ErrorLine` "Sign-in did not finish. Try again."
- The sign-in is gone (refresh failed): Connect opens with the server preselected and, above the main button, `body` `onSurface`: "Sign in again to continue." (copy `connect_sign_in_again`).

### 7.5 First load (no spinner)
After sign-in, before any state exists:
- The top block shows the home name in `headingL` instead of the app's name.
- The bottom block lists three `FirstLoadStep`s (components 8.21): "Reading rooms", "Reading devices", "Arranging Home". The current step is `onSurface` with the slot empty; done steps are muted with `icon_check` in muted; coming steps are muted. No spinner and no ring.
- When done: Home (or Room proposal) replaces the screen. Usually this takes under two seconds.
- Fails: `ErrorLine` "Home Assistant stopped answering. Try again." and `MainButton` "Try again".

### 7.6 Focus order
App name → sub-line → section heading → server rows → main button → text button.

## 8. Room proposal
`RoomProposalScreen`. When it appears is `:layout`'s (`decisions/layout-heuristics.md` §8.3 S8): once, at sign-in or at a cold start, never in the middle of a session, when no answer is stored, when no visible controllable card is placed in a room by an area, and when the proposal is not empty. This is the brief's "without any areas", read against Home Assistant's onboarding, which always creates three areas. The answer is stored beside the changes and no reset drops it. Palette as Connect.
- Top: `Spacing.s8` 32 under the status bar: "Rooms for Haus Berger" in `headingL` (3 lines); `Spacing.s2` 8; `body` muted: "Proposed from your device names. You can change them later."
- List, `Spacing.s6` 24 below: per proposed room one `ProposedRoomRow` (components 8.20), gap `Spacing.cardGap` between rows: name `strong`; `support` muted: "6 devices: Deckenlampe, Stehlampe and 4 more" (at most two names, then the rest counted). Rooms come in the room-word lexicon's order; each is named with its class's name in the server language if that is English or German, else in the UI language. A proposed room needs at least 2 devices, at least 1 of them controllable. Read-only; changes happen later in edit mode.
- The last row is the "More" room: name "More", line "23 devices that fit no room".
- Bottom, pinned, on `backdropBottom` with a `Strokes.hairline` top edge in `hairline`: `MainButton` large, full width: "Use these rooms" (the answer Confirmed); `QuietButton(fill = false)` "Skip" under it (the answer Skipped). Bottom padding `Spacing.s4` 16 + inset.
- Use these rooms: the proposed rooms become rooms (they always show, even when empty later); Home follows.
- Skip: no room is made; the devices without a room go to "More", which groups them by room word from the threshold (3.2). The room words stay useful: "New room" offers them later ("Found in More", 5.5).
- A proposed room that an area later covers yields to it: its cards follow into the area room.
- TalkBack: heading → sub-line → blocks in order → Use these rooms → Skip.

## 9. Update
Behaviour is `decisions/update-mechanism.md`: the app checks the update manifest when it starts (at most every 12 h), downloads on an unmetered network by itself (on a metered one after "Download"), verifies, and installs silently when the user leaves the app of their own choice where Android allows it. There is no "Check now" and no re-check when Settings opens: a failed check is retried at the next start.

### 9.1 On Home
Home has no update row. When an update is ready and needs the user (install path `NeedsAllow` or `SystemDialog`), the update notice shows in the greeting slot, once per process, unless a connection notice shows (components 5.5): "Update 0.3.0 is ready ›". A tap opens Settings at the Update section, which acknowledges it. Nothing pops up; there is no badge. A silent update says nothing on Home.

### 9.2 In Settings
The Update section: the version row, then the update row (components 5.6), then its action. Settings acknowledges a due notice when it opens.

| Phase | Update row text | Supporting line | Action |
|---|---|---|---|
| `UpToDate` (also before the first check) | "Up to date" | – | – |
| `Available` (metered network) | "0.3.0 is available · 9 MB" (size by `Formatter.formatShortFileSize`) | – | `MainButton` "Download" |
| `Downloading` | "Downloading 0.3.0" | `ProgressLine` (components 8.18) with "4.2 of 9 MB" | – |
| `Ready`, `Silent` | "0.3.0 installs when you leave the app" | "Zuhause closes to install it" (under the button) | `MainButton` "Update now" |
| `Ready`, `NeedsAllow` | "0.3.0 is ready. Zuhause needs your permission to install updates" | – | `MainButton` "Allow" (opens Android's "Install unknown apps" page for the app) |
| `Ready`, `SystemDialog` | "0.3.0 is ready" | – | `MainButton` "Install" (Android's own install dialog follows) |
| `Installed` (this process is the new version) | "Updated to 0.3.0" | – | – |
| `Failed(Unreachable)` | "Could not check for updates" | – | – |
| `Failed(Damaged)` | "The download was damaged and was removed" | – | – |
| `Failed(Foreign)` | "This update is not from the usual source and was not installed" | – | – |
| `Failed(InstallFailed)` | "The update could not be installed" | – | – |
| `Failed(Blocked)` | "Android blocked this update" | – | – |

- The app's name in these lines is `app_name`, inserted as an argument, never written into a translated string.
- Failed phases show the text with a `WarningMark` (components 5.6); none offers an action, because the next start tries again.
- While a check runs, the row keeps showing the current phase; there is no spinner.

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
| Cold start, signed in | Home at once from the last known state (no wait, no placeholder); the connection starts in the background. While it is not yet Connected, nothing is shown for `Timing.noticeDelay`, then the notice (Starting or Reconnecting) |
| Room opened while loading | a room is always known from the last known state; it never loads |

There is no loading state with placeholders anywhere: everything is shown from the last known state or not at all.

### 11.2 Connection states
| State | Home | Room, All rooms | Sheets | Cards |
|---|---|---|---|---|
| Connected | normal | normal | normal | normal |
| Not Connected for less than `Timing.noticeDelay` (1 s) | nothing changes | nothing changes | nothing changes | nothing changes |
| Starting (Home Assistant still starting) | notice "Home Assistant is starting" | same | normal | normal: commands go through |
| Reconnecting | notice in the greeting slot (pinned bar when scrolled, 0.3) | notice in the top bar | controls disabled | disabled (components 3.3) |
| Not reachable (Reconnecting > 30 s) | notice "Home Assistant not reachable · as of 18:32" | same | same | same |
| Offline | notice "No network · as of 18:32" | same | same | same |
| Home only (away from home, the server is reachable at home only; round 1) | notice "Home Assistant is reachable at home only · as of 18:32" | same | same | same |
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
| Update | 4.2 of 9 MB · 0.3.0 is available · 9 MB | 4,2 von 9 MB · 0.3.0 ist verfügbar · 9 MB |
| Add card count | 5 of 175 controls | 5 von 175 Einträgen |
| Reset summary | 9 changes in Home and 3 rooms · 9 changes in Home · 4 changes in 2 rooms | 9 Änderungen in Zuhause und 3 Räumen · 9 Änderungen in Zuhause · 4 Änderungen in 2 Räumen |
| 12-hour system setting | as of 6:32 PM (en-US) · as of 6:32 pm (en-GB) (foundations 10, round 1) | Stand 6:32 PM |
