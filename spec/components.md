# Components

Pass 1. Every component lives in `:design`, package `io.github.hazymorning.zuhause.design.component`, and every measurement is a token from `foundations.md`. Feature code passes state and event lambdas; it never styles a component.

Notation: "S/W/L" are the card sizes small, wide, large. "f" is the font scale (foundations 2.4). Colour names are `Palette` roles unless written `FixedColours.…`. "Muted" means `onSurfaceMuted`.

## 0. Rules for every component

### 0.1 States
Every operable component is designed in these states. Where a state cannot occur, its table says "–" and why.

| State | Meaning |
|---|---|
| rest | Nothing happening. For cards with an on/off, rest is the off appearance unless the control is on |
| pressed | A finger is down on it and no other gesture has taken over |
| on | The control is on, open, playing, heating or cooling, unlocked, or a scene has just run: the lit appearance |
| off | The control is off, closed, paused, idle, locked |
| disabled | The connection is not Connected (foundations 9.3). Last known state at reduced emphasis; a tap sends nothing |
| unavailable | Home Assistant reports the control Unavailable. Only the outline remains; a tap opens the unavailable sheet |
| unknown | Home Assistant has no value. The state line says "Unknown"; it is operable where a command makes sense |
| pending | A command's effect is shown and not yet confirmed |
| error | A command did not take effect. The real state is back, the card says why |

Precedence when several apply: unavailable > disabled > error > pending > pressed > on/off/unknown.

### 0.2 Commands and timing
- A tap shows its effect at once (the pending appearance) and sends the command (brief 5: within 100 ms).
- When Home Assistant reports the new state, pending ends.
- If no matching state arrives within `Timing.commandTimeout`, or Home Assistant answers with an error, the card returns to the last real state and shows error, with `Haptics.error`.
- Error lasts `Timing.errorDwell` or until the next tap on the same component; a tap on a card in error retries the same command.
- A second tap while pending sends the opposite command; the last tap wins.

Behaviour timings are tokens in `:design`, object `Timing` (file `Timing.kt`), because `:app` may hold no number other than 0 and 1:

| Token | Value | Meaning |
|---|---|---|
| `Timing.commandTimeout` | 5 s | pending → error |
| `Timing.errorDwell` | 8 s | how long an error stays |
| `Timing.sceneDoneDwell` | 3 s | how long a scene card stays lit with "Done" |
| `Timing.stateLineDwell` | 2 s | a short line that replaces a state line (lock "Hold to unlock", "Not connected") |
| `Timing.undoDwell` | 8 s | how long Undo stays offered after a reset, hide or create |
| `Timing.stillRefresh` | 10 s | camera still refresh while visible |
| `Timing.stillStale` | 30 s | a still older than this shows "Refreshing" while it loads |
| `Timing.climateDebounce` | 600 ms | a climate target is sent this long after the last Warmer/Cooler tap |
| `Timing.reconnectingQuiet` | 2 s | a lost connection shows nothing for this long (no flicker on brief drops) |
| `Timing.unreachableAfter` | 30 s | after this long Reconnecting, the notice says "not reachable" |
| `Timing.discoveryWait` | 6 s | Connect shows "nothing found" after this long |

### 0.3 Gestures (pass 2)
Placeholder. `decisions/brightness-and-edit-mode.md` decides, and pass 2 writes here:
- **Brightness:** how a light card, the room-light bar, the brightness slab and the volume slab are dragged (direction, slop, start from off, command throttle, final command, detents and their haptics), and how a drag is told apart from a tap, a scroll and the room row's sideways swipe.
- **Lock hold:** the hold duration (E: 1.2 s), the tick points and haptics (E: 25, 50, 75 %), what releasing early does, and the non-gesture TalkBack path.
- **Edit-mode entry:** the long-press duration, where a long press counts ("anywhere"), how it coexists with the lock hold (glossary open point 1) and with the brightness drag, and its haptic.
- **Drag in edit mode:** how a drag starts (hold time or slop), and how it coexists with scrolling.

Until pass 2, components define what each of these looks like at every point of progress (the light fill, the hold track, the lifted card) but not when it starts.

### 0.4 Truncation
- Names: at most 2 lines, then "…" at the end, unless the component says otherwise.
- State lines: at most 2 lines. A state value is never cut: where a line holds a room name and a value ("Living Room · 75%"), the room name is cut first, to one line with "…", and the value stays whole (implemented as two texts in a row: the room text with `weight(1f, fill = false)`, `maxLines = 1`, then " · value" unbounded).
- Numbers are never cut and never wrap inside the number.
- Cards grow in height with their text; they never clip.

### 0.5 TalkBack
- Each card, room card and row is one focusable node with merged descendants. Its content description follows the pattern given per component, built from string resources in `copy.md` (keys ending in `_description`).
- Role: cards that toggle have `Role.Switch` with `stateDescription`; cards that open a sheet have `Role.Button`; read-only cards have no role.
- Custom actions are named in each table. In edit mode every card exposes the edit actions in 3.15.
- Section and group headings are `heading()`.
- The notice and pending/error changes are announced through a polite live region on the component that changed.

## 1. Primitives

### 1.1 `AppText`
A `BasicText` with a `TextStyles` token, a `Palette` role, `maxLines` and `TextOverflow.Ellipsis`. It is the only text in the app.

### 1.2 `PressIndication`
The pressed state of every pressable component, provided as `LocalIndication`:
- the component is drawn at scale `Sizes.pressedScale` (0.97) around its centre;
- its surface changes to the pressed role the component names (`surfacePressed`, `litPressed`, or `Alphas.pressedOverlay` of the content colour over a fixed fill);
- fills, bands and images do not change.
When the press ends, it returns to rest. Timing is pass 2.

### 1.3 `Icon`
Draws an `icon_<name>` drawable at one of the `IconSizes` with stroke `Strokes.icon` (foundations 6.3), tinted with a `Palette` role. Decorative icons have no content description; essential icons get one only when no text next to them says the same.

### 1.4 `PendingRing`
- Size `IconSizes.ring` (16), scaled with the text line it sits in.
- Track: full circle, `Strokes.ring` (2 dp), the line's text colour at `Alphas.ringTrack`.
- Arc: 35 % of the circle from 12 o'clock clockwise, `Strokes.ring`, round caps, the line's text colour.
- It sits before the pending text with `Spacing.inlineGap`. Its movement is pass 2; with "Remove animations" it stays still.

### 1.5 `WarningMark`
`icon_warning` at `IconSizes.card` in `warning` (or `warningOnLit` on lit surfaces, `onWarningSurface` on warning surfaces). Essential icon, no content description (the error text says it).

## 2. Buttons and links

### 2.1 `MainButton`
The one accent button of a screen or sheet (glossary: Main action).

| | Normal | Large |
|---|---|---|
| Height | `Sizes.buttonHeight` 48 | `Sizes.buttonHeightLarge` 64 |
| Padding left/right | `Spacing.s5` 20 | `Spacing.s6` 24 |
| Leading icon (optional) | `IconSizes.inline` 20, gap `Spacing.inlineGap` | same |
| Shape | `Radii.full` | same |
| Text | `TextStyles.strong`, one line, never cut (the button grows) | same |
| Width | content, or full width where the screen says | same |

| State | Fill | Content |
|---|---|---|
| rest | `action` | `onAction` |
| pressed | `action` with `onAction` at `Alphas.pressedOverlay` over it, `Sizes.pressedScale` | `onAction` |
| disabled (cannot act now, for example an empty name) | `action` at `Alphas.disabledControl` | `onAction` at `Alphas.disabledControl` |
| pending (it started something that takes time: Connect, Install) | `action` | `PendingRing` in `onAction` replaces the leading icon; not tappable |
| on, off, unavailable, error | – a button has no such state; errors show as a line under it (2.6) | |

TalkBack: the text; role Button; disabled state read as "dimmed" by the platform.

### 2.2 `QuietButton`
Every other button (Hide, Reset, Enter an address, Cancel, Add in a result row, cover Open/Stop/Close).
- Same measurements as `MainButton`.
- Fill: `surface` on a backdrop; `surfaceField` in a sheet; `surface` inside a `surfaceField` row. Content `onSurface`.
- pressed: `surfacePressed`, `Sizes.pressedScale`. disabled: `Alphas.disabledControl` on fill and content. pending: `PendingRing` in `onSurface`.
- A text-only variant (`QuietButton(fill = false)`) has no fill, padding `Spacing.s3` 12, and is used for "Enter an address" and "Skip".

### 2.3 `IconButton`
- Target `TouchTargets.min` 48. Icon `IconSizes.card` 24 in `onSurface`.
- With disc (back button on a room): disc `Sizes.backDisc` 48 in `surface`; pressed `surfacePressed`.
- Without disc (close in a full-height sheet: disc in `surfaceField`; clear in a field: no disc, icon `IconSizes.inline` in muted).
- TalkBack: `app_back_description`, `app_close_description`, `app_clear_description`.

### 2.4 `TextLink`
"All rooms ›", "New room", "Install ›".
- Text `TextStyles.section` in `onSurface`, followed by `icon_chevron` at `IconSizes.inline` in `onSurface` with no gap (the glyph has side bearing). "New room" has a leading `icon_add` 20 and no chevron.
- Target: at least 48 high; `Spacing.s3` 12 extra target on the side away from the screen edge.
- pressed: text and icon in muted. No underline, ever.

### 2.5 `DetailsHandle`
The visible way into a card's details sheet (Light with brightness or colour, Cover with position, Media).
- Target `TouchTargets.min` 48 × 48, placed at the card's top-right corner, inset `Spacing.s1` 4 from the top and right edges (jury 3).
- Visual: disc `Sizes.handleDisc` 36, fill `handle` (`onSurface` at `Alphas.handle`; on a lit card `onLit` at `Alphas.handle`), centred in the target. Glyph `icon_details` at `IconSizes.inline` 20 in `onSurface` (lit: `onLit`).
- pressed: disc at `Alphas.handlePressed` (0.20). Not shown when the card is disabled, unavailable, in error, or in edit mode.
- TalkBack: not a separate node; the card exposes the custom action "Details" (`card_details_action`).

### 2.6 `ErrorLine`
A line under a field or button that says why something failed (Connect, New room). `TextStyles.support` in `warning`, `WarningMark` at `IconSizes.inline` before it with `Spacing.inlineGap`, at most 3 lines, `Spacing.s2` 8 above it. Live region polite.

## 3. Cards

### 3.1 Types and allowed sizes
Card type follows from the control and is never chosen (glossary). Sizes per type (jury 15: Large only where it shows more):

| Card type | Small | Wide | Large | What Large adds | Details sheet |
|---|---|---|---|---|---|
| Light | yes | yes | yes | the brightness as `numeralL` | `LightSheet` if dimmable or with colour or colour temperature |
| Switch | yes | yes | – | | – |
| Climate | yes | yes | yes | current temperature as `numeralL` and the target as `numeralM` | `ClimateSheet` (the whole card opens it) |
| Cover | yes | yes | – | | `CoverSheet` if it has a position |
| Media | yes | yes | yes | album art 120 dp | `MediaSheet` |
| Scene | yes | yes | – | | – |
| Sensor | yes | yes | – | | `SensorSheet` (the whole card opens it) |
| Detector | yes | yes | – | | `DetectorSheet` (the whole card opens it) |
| Lock | yes | yes | – | | – |
| Camera | yes | yes | yes | the still at 224 dp height | `CameraSheet` (the whole card opens it) |
| Generic | yes | yes | – | | `GenericSheet` when it cannot toggle |

Edit mode offers only the allowed sizes (3.15). A stored size that a type no longer allows renders as Wide.

### 3.2 Common anatomy and measurements

| | Small | Wide | Large |
|---|---|---|---|
| Width | (W − 2 × `Spacing.screenMargin` − `Spacing.cardGap`) / 2 (154 on 360, 180 on 412, 198 on 448) | W − 2 × `Spacing.screenMargin` | W − 2 × `Spacing.screenMargin` |
| Minimum height | `Sizes.cardHeightSmall` 112 | `Sizes.cardHeightSmall` 112 | `Sizes.cardHeightLarge` 224 |
| Padding | `Spacing.cardPadding` 16 | `Spacing.cardPadding` 16 | `Spacing.cardPaddingLarge` 20 |
| Shape | `Radii.card` 20, clipped | same | same |
| Main icon | `IconSizes.card` 24 | `IconSizes.wide` 28 | `IconSizes.large` 32 |
| Top row | min height `Sizes.cardTopRow` 28; icon at its start, vertically centred; aside at its end | same | same |
| Aside value (where the type has one) | `TextStyles.numeralM` | `TextStyles.numeralM` | `TextStyles.numeralL` |
| Name | `TextStyles.strong`, 2 lines | `TextStyles.strong`, 2 lines | `TextStyles.headingS`, 2 lines |
| State line | `TextStyles.support`, 2 lines | same | same |
| Text block | name, then state line directly under it, at the bottom of the card | same | same |
| Between top row and text block | flexible, at least `Spacing.cardInnerGap` 8 | same | same |

Vertical budget of a small card at 100 %: 16 + 28 + 8 + 22 + 20 + 16 = 110 ≤ 112.

- When an aside and the details handle are both present, the aside ends `Spacing.s12` 48 + `Spacing.s1` 4 = 52 dp from the card's right edge, so the handle's target stays free.
- At f ≥ `TextStyles.scaleOneColumn` (1.5) every grid is one column and a Small card is drawn as Wide (jury 14). At that scale a Wide light card drops its aside numeral and shows the percentage in the state line instead; a Large card keeps `numeralL` (capped at 1.3, foundations 2.4) and `onLit` holds 4.5:1 on both `lit` and `litFill`, so a numeral that crosses the fill edge stays legible.
- On Home, a favourite's state line starts with its room name: "Living Room · 75%" (0.4 cuts the room first). Cards inside their own room never show the room.
- The name is the control's name with a leading room name trimmed (glossary: Name). Where the trimmed name would be empty or would repeat the state (a motion detector named "Motion"), the card shows the room name instead (jury 9).

### 3.3 Common state appearance
Type sections (3.5 to 3.14) give the content per state; this table gives the surfaces.

| State | Fill | Name | State line | Main icon | Other |
|---|---|---|---|---|---|
| off / rest | `surface` | `onSurface` | muted | `onSurface` | handle in `onSurface` |
| on | `lit` | `onLit` | `onLit` | `accentOnLit` | fills and bands per type in `litFill`, `coverBand` |
| pressed (off) | `surfacePressed` | as off | as off | as off | scale `Sizes.pressedScale` |
| pressed (on) | `litPressed` | as on | as on | as on | scale; fills and bands unchanged; never reaches `litFill` (jury 13) |
| disabled (off) | `surfaceDisabled` | `onSurface` | muted | muted | no handle |
| disabled (on) | `litDisabled`, fill `litFillDisabled` | `onLitDisabled` | `onLitDisabled` | `accentOnLitDisabled` | no handle |
| unavailable | none (the backdrop shows) | `onSurface` | muted, text "Not reachable" | muted | `Strokes.unavailable` in `outline`; images at `Alphas.unavailableImage`; no aside, no handle |
| unknown | `surface` | `onSurface` | muted, "Unknown" | `onSurface` | numbers show "–" |
| pending | the new state's fill | as the new state | `PendingRing` + pending text, in the new state's text colour | as the new state | handle stays |
| error (off) | `surface` | `onSurface` | `TextStyles.supportStrong` in `warning` | `onSurface` | `Strokes.error` in `warning`, inside the shape; `WarningMark` at the top-right in place of the handle, unless the card has an aside value (then outline and text only) |
| error (on) | `lit` | `onLit` | `supportStrong` in `warningOnLit` | `accentOnLit` | outline and mark in `warningOnLit` |

A tap on a disabled card sends nothing, plays `Haptics.notConnected`, and replaces the state line with "Not connected" (`card_not_connected`) for `Timing.stateLineDwell`.

A tap on an unavailable card opens `UnavailableSheet` (7.12).

### 3.4 Card image
Set in edit mode (Choose image). It replaces the main icon:
- a circle of `Sizes.imageThumb` 40 (S, W) or `Sizes.imageThumbLarge` 64 (L), centre-cropped, with a `Strokes.imageRing` in `hairline`;
- the top row grows to the image's height;
- the surface states are unchanged (the image never replaces the lit surface, so the state stays readable from the whole card);
- on an unavailable card the image is at `Alphas.unavailableImage`.
Media art and camera stills are automatic images; they follow their own types.

### 3.5 `LightCard`
Tap toggles. Brightness gesture: pass 2 (0.3).

| State | S | W | L |
|---|---|---|---|
| off | icon; name; "Off" | same | same |
| on, dimmable | `lit`; `litFill` from the left, width = brightness % of the card width, at least 3 %; state "75%" | as S, plus aside "75%" (`numeralM`); state "On" | aside "75%" (`numeralL`); state "On" |
| on, not dimmable | `lit`; state "On" | same | same (Large is still offered: it shows the name larger and keeps one action) |
| pressed | 3.3 | | |
| disabled | 3.3; the fill stays at its last width in `litFillDisabled` | | |
| unavailable | 3.3; "Not reachable" | | |
| unknown | "Unknown"; a tap turns it on | | |
| pending | new state at once (fill at the target width when turning on: the last known brightness, else 100 %); text "Switching on" / "Switching off" | | |
| error | real state; "Light didn't respond" (`card_error_light`) | | |

Favourite on Home: state "Living Room · 75%"; Wide/Large favourites keep the aside and show "Living Room" as state.
A light group (Includes) is one card; its brightness is Home Assistant's group brightness.
Handle: present when the light is dimmable or has colour or colour temperature.

TalkBack: "Ceiling, Living Room, on, 75 percent" (`card_description_room` with name, room and state; `card_description` without the room inside a room). Role Switch. Custom actions: "Brighter" and "Dimmer" (±10 %, clamped 1–100; on an off light "Brighter" turns it on at 10 %), "Details".

### 3.6 `SwitchCard`
Tap toggles. No handle.

| State | Content |
|---|---|
| off | icon (`icon_outlet` or `icon_switch`); name; "Off" |
| on | `lit`; "On", or "On · 62.5 W" when the device has a power reading |
| pending | "Switching on" / "Switching off" |
| error | "Didn't respond" (`card_error`) |
| others | 3.3 |

TalkBack: name, room, "on"/"off", power if shown. Role Switch.

### 3.7 `ClimateCard`
Tap opens `ClimateSheet`. No handle (the whole card opens it).

| Mode and action | Lit | Icon | Aside | State line |
|---|---|---|---|---|
| heating (action heating) | yes | `icon_heating` | current, e.g. "20.6°" | "Heating to 21°" |
| cooling | yes | `icon_cooling` | current | "Cooling to 24°" |
| drying, fan (action) | yes | `icon_fan` | current | "Drying" / "Fan" |
| heat or cool mode, idle | no | `icon_thermostat` | current | "Set to 21°" |
| auto with a range, idle | no | `icon_thermostat` | current | "Set to 20–24°" |
| off | no | `icon_thermostat` | current | "Off" |

- Large: aside current temperature in `numeralL`; under the name a line with the target "21°" in `numeralM` (in `onSurface` or `onLit`), then the state line ("Heating" / "Set" / "Off": `card_climate_heating_short` etc.).
- No current temperature known: no aside.
- pending: the new target or mode at once; ring + "Heating to 21.5°" (or the mode's text). error: real values; "Didn't respond"; the aside stays, so no warning mark.
- unavailable: "Not reachable", no aside. disabled: 3.3.

TalkBack: "Thermostat, 20.6 degrees, heating to 21 degrees". Role Button. Custom actions: "Warmer", "Cooler" (one step each, same as the sheet).

### 3.8 `CoverCard`
- Tap: closed or closing → open; open or opening → close; while moving (opening or closing reported) → stop.
- Kinds garage door and gate are operated by hold like the lock (3.13) and never by a tap. **Decision**, because opening a garage door or gate is as consequential as unlocking a door (brief 3.1.3).
- Lit whenever the cover is not fully closed.
- Band (position known): `coverBand` from the top, height (100 − position) % of the card height, with a `Strokes.coverEdge` line in `onLit` at `Alphas.coverEdge` along its lower edge. The open part below shows `lit`. Fully open: no band.

| State | State line |
|---|---|
| open (100 %) | "Open" |
| partly open | "60% open" |
| closed | "Closed" (unlit, no band) |
| opening / closing (reported by Home Assistant) | ring + "Opening" / "Closing" (pending appearance) |
| pending (after a tap) | new direction's text with ring; band unchanged until the position moves |
| error | real state; "Didn't respond" |
| others | 3.3 |

Handle when the position is known. TalkBack: "Blind, 60 percent open". Role Button. Custom actions: "Open", "Close", "Stop", "Details".

### 3.9 `MediaCard`
- Tap: playing → pause; paused → play; off → turn on (if it can); on but idle → opens `MediaSheet`.
- Lit while playing.

| State | S | W | L |
|---|---|---|---|
| playing | icon; name; state: track title | art 64 × 64 (`Radii.artSmall`) in place of the icon, `Spacing.s4` 16 to the text; name = track title; state "Artist · Speaker" | art 120 × 120 (`Radii.artLarge`) in the top row; name = track title (`headingS`); state "Artist · Speaker" |
| paused | unlit; "Paused" | art kept | art kept |
| idle / on | unlit; "Nothing playing", or the source ("Live TV") | | |
| off | unlit; "Off" | no art | no art |
| pending | ring + "Pausing" / "Playing" / "Switching on" | | |
| error | "Didn't respond" | | |
| unavailable | "Not reachable"; art at `Alphas.unavailableImage` | | |

Without art, Wide and Large show the icon. Track title is a name: 2 lines. Handle always (except the states in 2.5). TalkBack: "Speaker, playing Weightless by Marconi Union". Role Button. Custom actions: "Play"/"Pause", "Details".

### 3.10 `SceneCard`
Scene covers scenes and scripts. Tap runs. No off.

| State | Appearance |
|---|---|
| rest | unlit; icon (foundations 6.6); name; no state line |
| pressed | 3.3 |
| on | after a run: lit with "Done" for `Timing.sceneDoneDwell`. A script that reports running: lit with "Running" until it stops |
| off | – has no off |
| pending | lit; ring + "Starting" |
| error | unlit; "Didn't respond" |
| disabled, unavailable | 3.3 |

TalkBack: "Movie Night, scene". Role Button; action label "Run".

### 3.11 `SensorCard`
Shows a value. Tap opens `SensorSheet`. Not operable.

Layout (S and W): top row icon; text block: value in `numeralM` with the unit in `support` on the same baseline after U+00A0 ("640 ppm"), then the name as the state line in muted. Text values (not a number): `TextStyles.strong` instead of `numeralM`, 2 lines.

| State | Value |
|---|---|
| rest | the value (foundations 10) |
| unknown | "–" |
| unavailable | no value; state line "Carbon dioxide · Not reachable" (name first, 0.4 cuts the name) |
| disabled | last value; 3.3 |
| pressed | 3.3 (it opens a sheet) |
| on, off, pending, error | – not operable |

TalkBack: "Carbon dioxide, 640 parts per million" (units spoken from `copy.md` where listed, else as sent). Role Button.

### 3.12 `DetectorCard`
Shows whether something is open or detected. Tap opens `DetectorSheet`. Not operable.

| Kind | Clear | Detected | Lit when detected |
|---|---|---|---|
| door, garage door | "Closed", `icon_door_closed` / `icon_garage` | "Open", `icon_door_open` / `icon_garage` | yes |
| window | "Closed" | "Open", `icon_window` | yes |
| motion, occupancy, presence | "No motion" | "Detected" | yes |
| moisture (leak) | "Dry" | "Water detected" | no: whole card `warningSurface`, text and icon `onWarningSurface` |
| smoke | "No smoke" | "Smoke detected" | no: `warningSurface` |
| gas | "No gas" | "Gas detected" | no: `warningSurface` |
| carbon monoxide | "No carbon monoxide" | "Carbon monoxide detected" | no: `warningSurface` |
| any other | "Off" | "On" | yes |

A warning surface (A's leak and smoke card) is the only use of `warningSurface`. It is not an error: no outline, no mark. pressed on a warning surface: `onWarningSurface` at `Alphas.pressedOverlay` over it. Other states per 3.3; pending and error: – not operable.

TalkBack: "Patio Door, open"; leak and smoke detected are announced as a polite live region when they appear while the screen is visible.

### 3.13 `LockCard`
Operated by hold only (brief 3.4). A tap only explains. The hold's timing, ticks and haptics are pass 2 (0.3); this section fixes how every point of it looks (jury 12).

| State | Fill | Icon | State line |
|---|---|---|---|
| locked (rest) | `surface` | `icon_lock_closed` | "Locked" |
| unlocked (on) | `lit` | `icon_lock_open` | "Unlocked" |
| open (the lock reports open) | `lit` | `icon_lock_open` | "Open" |
| tap (short) | unchanged | unchanged | "Hold to unlock" (locked) / "Hold to lock" (unlocked) for `Timing.stateLineDwell` |
| holding | unchanged (no lit, no fill) | unchanged | "Keep holding" |
| locking / unlocking (pending or reported) | the target state's fill | target icon | ring + "Locking" / "Unlocking" |
| jammed | `surface` | `icon_lock_closed` | "Jammed" in `supportStrong` `warning`; `Strokes.error` outline and `WarningMark`; stays while Home Assistant reports jammed |
| error (command) | real state | | "Didn't respond" |
| disabled, unavailable | 3.3 | | |

**Hold track** (the lock's own form, distinct from a light's fill):
- At touch-down a track appears along the card's whole outline: a stroke of `Strokes.hold` (4 dp) inside the shape, following the rounded rectangle, in `holdTrack`.
- Three ticks are visible on the track from touch-down: marks 2 dp wide and `Sizes.holdTick` (12 dp) long, across the track, at 25 %, 50 % and 75 % of the perimeter, measured clockwise from the top centre; colour muted (`onLit` on a lit card).
- Progress draws over the track in `holdProgress`, clockwise from the top centre, as the hold advances. At 100 % the whole outline is `holdProgress` and the card shows pending.
- The card's fill never changes during the hold, so a held lock never looks like a lit light card, and a locked lock at rest looks like an unlit card with a lock icon.
- Released early: the progress returns to 0 (pass 2 timing) and nothing is sent.

TalkBack: "Front Door Lock, locked". Role Button with the action label "Unlock" (or "Lock"). Double-tap does what a tap does (explains). TalkBack's double-tap-and-hold performs the hold. A custom action "Unlock"/"Lock" opens `HoldConfirmSheet` (7.13), the non-gesture path. The same applies to garage door and gate covers (3.8) with "Open"/"Close".

### 3.14 `CameraCard`
Tap opens `CameraSheet`. Not operable.
- The still fills the card (centre crop) under `Scrims.cameraStill`. Name in `strong`, `FixedColours.onImage`; state "Still · 18:38" in `support`, `FixedColours.onImageMuted`. Text block at the bottom with the card's padding.
- Heights: S and W `Sizes.cardHeightSmall`; L `Sizes.cardHeightLarge`.
- The still refreshes every `Timing.stillRefresh` while the card is on screen.

| State | Appearance |
|---|---|
| rest | still; "Still · 18:38" |
| pressed | scale `Sizes.pressedScale` only; the image is the surface, so no colour changes |
| pending (still older than `Timing.stillStale` while loading) | old still; "Refreshing" with ring in `onImageMuted` |
| error (still did not load) | old still, or `surface` with `icon_camera` if none; "Still not loaded" in `onImageMuted` (on `surface`: `warning`) |
| unavailable | no still; dashed outline; `icon_camera`; "Not reachable" |
| disabled | last still; state "Still · 18:32" (its time shows its age) |
| on, off | – a camera has no on or off |

TalkBack: "Front Door Camera, still from 18:38". Role Button.

### 3.15 Cards in edit mode
Jury 1 and 2.4: no overlay controls on cards.

| Appearance | Spec |
|---|---|
| every card | drawn at `Sizes.editScale` (0.94) around its centre; its current state shown as outside edit mode; not operable; no details handle |
| tap | opens `CardEditSheet` (7.14) |
| hidden card | content at `Alphas.ghost`; `Strokes.hidden` outline in `outline`; `icon_hide` at `IconSizes.inline` in muted at the top-right, where the handle would be. Its sheet offers Show |
| lifted (being dragged) | scale `Elevations.dragLiftScale` (1.04), shadow `Elevations.dragLift`, drawn above everything else, follows the finger |
| drop slot | where the card will land: the dragged card's size and shape, no fill, `Strokes.dropSlot` in `outline`. Neighbours make room for it |
| empty group | a drop slot of Small size with nothing in it |

TalkBack in edit mode: description "<name>, <size>, <hidden if hidden>"; role Button ("Change"); custom actions "Move earlier", "Move later", "Small"/"Wide"/"Large" (only allowed sizes other than the current), "Hide" or "Show", "Pin to favourites" or "Unpin".

## 4. Rooms

### 4.1 `RoomCard`
A room's large card on Home (glossary).

| Part | Spec |
|---|---|
| Width | W − `Spacing.screenMargin` − `Spacing.cardGap` − `Spacing.roomCardPeek` (248 on 360, 300 on 412, 336 on 448), never below `Sizes.roomCardMinWidth` 240 |
| Height | `Sizes.roomCardHeight` × max(1, 0.8 × f): 236 up to f = 1.25, 377.6 at f = 2.0. Every room card in the row has this height |
| Shape | `Radii.roomCard` 28, clipped |
| Padding | top `Spacing.s5` 20, right `Spacing.s5` 20, bottom `Spacing.s5` 20, left `Spacing.s6` 24 |
| Face, generated | linear gradient at 160° from `roomFaceStart` (0 %) to `roomFaceEnd` (100 %), of the room's palette |
| Face, image | the backdrop image, sharp, centre-cropped, under `Scrims.roomCardImage` |
| Bottom row | at the bottom: the info column, then the room-light disc at the end, gap `Spacing.s3` 12, aligned to the bottom |
| Name | `TextStyles.headingS`, `onSurface` (image: `FixedColours.onImage`), 2 lines |
| Meta | `TextStyles.body`, muted (image: `FixedColours.onImageMuted`), 1 line, "…" at the end: "21.3° · 1 light on". Temperature only if known; lights part only if the room has lights. Neither: no meta line |
| Room-light disc | 4.2; absent if the room has no lights |

States of the card itself (its tap opens the room):

| State | Appearance |
|---|---|
| rest | as above |
| pressed | scale `Sizes.pressedScale`; generated face gets `onSurface` at `Alphas.roomCardPressed` (0.08) over it; image face gets `#000000` at `Alphas.roomCardPressedImage` (0.12) |
| disabled (offline) | unchanged face and meta; the disc is disabled (4.2). The room still opens |
| error | only the disc has an error (4.2); the meta line shows "Lights didn't respond" in `warning` (image: `warningOnImage`) for `Timing.errorDwell` |
| unavailable | a room is never unavailable; its disc can be (4.2) |
| edit mode | scale `Sizes.editScale`; tap opens `RoomEditSheet`; hidden: `Alphas.ghost` and `Strokes.hidden` outline in `outline` with `Radii.roomCard`; drag reorders the room row |

TalkBack: "Living Room, 21.3 degrees, 1 light on"; role Button ("Open"). The disc is a separate node.

### 4.2 `RoomLightDisc`
The room-light switch on a room card. All of the room's lights together (glossary: Room light).
- Size `Sizes.roomLightDisc` 64 (target = visual = `TouchTargets.main`). Icon `icon_light_ceiling` at `IconSizes.wide` 28.
- Tap: if any light in the room is on, all turn off; else all turn on (each at its last brightness).

| State | Generated face | Image face |
|---|---|---|
| off | `surface`, icon `onSurface` | `FixedColours.imageControl`, icon `FixedColours.onImage` |
| on | `lit`, icon `accentOnLit` | same |
| pressed | `surfacePressed` / `litPressed`; scale | `imageControl` with `onImage` at `Alphas.pressedOverlay`; `litPressed` |
| pending | the new state; a `PendingRing`-style arc of `Strokes.ring` drawn as a circle of diameter 68 (2 dp outside the disc), in `onSurface` (image: `onImage`) | same |
| error | the real state; `Strokes.error` outline in `warning` (image: `warningOnImage`) inside the disc edge | same |
| unavailable (every light in the room unavailable) | no fill; `Strokes.unavailable` in `outline`; icon muted; not operable (tap opens the room) | outline and icon in `onImageMuted` |
| disabled | `surfaceDisabled` / `litDisabled`; icon muted / `accentOnLitDisabled`; tap: `Haptics.notConnected`, meta says "Not connected" for `Timing.stateLineDwell` | `imageControl` / `litDisabled` |

TalkBack: "Lights in Living Room, 1 of 3 on". Role Switch.

### 4.3 `RoomRow`
Home's row of room cards (glossary).
- `LazyRow`, content padding start and end `Spacing.screenMargin`, item spacing `Spacing.cardGap`.
- Snap: `rememberSnapFlingBehavior` with `SnapPosition.Start`: each card snaps with its start at `Spacing.screenMargin`; at the end, the last card snaps with its end at W − `Spacing.screenMargin`. The next card shows `Spacing.roomCardPeek` (80 dp) minus nothing: on 412 the next card shows 80 dp, on 360 80 dp, on 448 80 dp.
- One room: a single card, width as 4.1 (the peek area stays empty backdrop, so the card does not change size with the room count).
- Thirty rooms: the row is lazy; All rooms (screens 2) shows every room.
- Vertical scroll of Home is never captured by the row: the row takes only horizontal drags.

### 4.4 `RoomTile`
A room in the All rooms grid.

| Part | Spec |
|---|---|
| Width | (W − 2 × `Spacing.screenMargin` − `Spacing.cardGap`) / 2; one column at f ≥ 1.5 |
| Height | at least `Sizes.roomTileHeight` 168; tiles in one grid row share the taller height |
| Shape, face | `Radii.roomTile` 24; face as `RoomCard` (generated ramp or sharp image with `Scrims.roomCardImage`) |
| Padding | `Spacing.s4` 16 on all sides |
| Top | name `TextStyles.strong` 2 lines; under it the temperature in `support`, muted |
| Bottom row | lights text in `support` muted ("1 light on", "Lights off"), 1 line; disc 4.2 at the end |
| States | as `RoomCard` and `RoomLightDisc` |

### 4.5 `RoomHeader`
Top of a room: back, name, meta, room-light bar.
- Top bar: height `Sizes.topBarHeight` 56. Back `IconButton` with disc, its target's left edge at `Spacing.screenMargin` − `Spacing.s2` = 12. The notice (5.5) sits in the top bar after the back button, gap `Spacing.s2` 8, vertically centred.
- Space under the top bar: `Spacing.s2` 8 (generated backdrop); with a backdrop image `Sizes.roomTitleImageOffset` 152, so the name sits in the lower part of the sharp region.
- Name: `TextStyles.headingL`, `onSurface`, 3 lines, "…" at the end.
- Meta: `TextStyles.body`, muted, `Spacing.s1` 4 under the name: "21.3° · 46% humidity". Parts only if known. 1 line, "…".
- Room-light bar (4.6): `Spacing.s5` 20 under the meta (or the name). Absent without lights.

### 4.6 `RoomLightBar`
The room light at the top of a room. Same behaviour as the disc; brightness gesture: pass 2 (0.3).

| Part | Spec |
|---|---|
| Size | full width; min height `Sizes.roomLightBarHeight` 80 |
| Shape | `Radii.card` 20 |
| Padding | left and right `Spacing.s5` 20; gap icon → text `Spacing.s4` 16 |
| Icon | `icon_light_ceiling`, `IconSizes.wide` 28 |
| Text | "Lights" (`room_light_name`) in `strong`; state in `support`: "1 of 3 on · 75%" or "Lights off" or "Light off" (one light) |
| Fill | when on: `litFill` from the left, width = the mean brightness of the lights that are on |

| State | Appearance |
|---|---|
| off | `surface`, `onSurface`, state muted |
| on | `lit`, fill, `onLit`, icon `accentOnLit` |
| pressed | `surfacePressed` / `litPressed`, scale |
| pending | new state; ring + "Switching on" / "Switching off" |
| error | real state; outline `Strokes.error`; "Lights didn't respond" in `supportStrong` `warning` (`warningOnLit` when lit) |
| unavailable | every light unavailable: no fill, dashed `outline`, "Not reachable", not operable |
| disabled | 3.3 colours; tap shows "Not connected" |

TalkBack: "Lights, 1 of 3 on, 75 percent"; role Switch; custom actions "Brighter", "Dimmer".

### 4.7 `GroupHeading`
- `TextStyles.section`, muted, 2 lines. Space above `Spacing.sectionGap` 20; space to the cards `Spacing.headingToContent` 8. Min height `Sizes.groupHeadingHeight` 40 (text bottom-aligned).
- A room whose cards fall in a single group shows no heading for it.
- Edit mode: the name is followed by `icon_rename` (`IconSizes.inline`, muted) with `Spacing.inlineGap`; a tap on the name turns it into a `Field` (8.9) in place; the grip `icon_move` (`IconSizes.card`, `onSurface`) sits at the end in a 48 target; dragging the grip moves the group with its cards.
- TalkBack: heading. Edit mode: "Lights, group"; actions "Rename", "Move up", "Move down".

## 5. Home parts

### 5.1 `Greeting`
`TextStyles.body`, muted, 1 line, min height `Sizes.greetingHeight` 24. Text by time of day (`TimeOfDay`): Morning 05:00–10:59, Afternoon 11:00–17:59, Evening 18:00–22:59, Night 23:00–04:59. Replaced by the notice (5.5) while the connection is not Connected.

### 5.2 `StatusLine` and `StatusPart`
- Each part: `TextStyles.headingM`, `onSurface`, 2 lines; followed by `icon_chevron` at `IconSizes.card` × factor(`headingM`) in muted, `Spacing.inlineGap` after the last word, on the last line (jury 14: chevrons scale with their text).
- Each part's target: full width, min height 48, padding top and bottom `Spacing.s1` 4.
- A warning part (water, smoke, gas, carbon monoxide, jammed) is in `warning`, chevron included.
- Quiet: one non-interactive line "All quiet" in `headingM` `onSurface`, min height 48, no chevron.
- Content and order: screens 1.3.
- pressed: text and chevron in muted.
- TalkBack: each part is a Button: "4 lights on, shows them". Quiet: plain text.

### 5.3 `FirstStartHint`
One dismissible line, shown after the first sign-in until dismissed or until edit mode is first opened.
- `surface`, `Radii.card`, min height 48, padding `Spacing.s3` 12 top and bottom, `Spacing.s4` 16 left; `icon_hint` 24 in `onSurface`; text `body` `onSurface`, gap 12; close `IconButton` (no disc, `icon_close` 20) at the end, target 48.
- `Spacing.s2` 8 under the status line.
- TalkBack: the text; action "Dismiss".

### 5.4 `SectionHeading`
"Favourites", "Rooms", level names, sheet sections.
- `TextStyles.section`, muted, 1 line; min height `Sizes.sectionHeadingHeight` 40, text bottom-aligned with `Spacing.headingToContent` 8 below it.
- Optional trailing `TextLink` at the end (All rooms ›, New room); then the row's min height is 48.
- TalkBack: heading.

### 5.5 `Notice`
The discreet line while the connection is not Connected (glossary). It covers nothing and moves nothing.
- Home: it takes the greeting's place, the same height (`Sizes.greetingHeight` 24, grows only with font scale like the greeting).
- Room and All rooms: in the top bar after the back button.
- Content: icon at `IconSizes.inline` (or `PendingRing` while reconnecting) in `onSurface`, gap `Spacing.inlineGap`, text `body` `onSurface`, 1 line, "…".

| Connection | Icon | Text |
|---|---|---|
| Reconnecting, first `Timing.reconnectingQuiet` | – | nothing shown |
| Reconnecting, until `Timing.unreachableAfter` | `PendingRing` | "Reconnecting to Home Assistant" |
| Reconnecting, after that | `icon_server_unreachable` | "Home Assistant not reachable · as of 18:32" |
| Offline (phone has no network) | `icon_no_network` | "No network · as of 18:32" |

"as of" is the time of the last known state (jury 16: no network and server not reachable are told apart in text and icon). Live region polite.

### 5.6 `UpdateRow`
On Home, under the room row, `Spacing.blockGap` 16 above it, only when an update is ready (screens 9).
- `surface`, `Radii.card`, min height `Sizes.updateRowHeight` 64, padding `Spacing.s4` 16; `icon_update` 24; text `strong` "Version 0.2.0 is ready"; at the end `TextLink` "Install ›".
- The whole row is the target; it opens Settings at its update section. TalkBack: "Version 0.2.0 is ready, install".

## 6. Weather

### 6.1 `HomeWeather`
| Part | Spec |
|---|---|
| Container | full width, `surface`, `Radii.card`, min height `Sizes.weatherHeight` 96, padding top/bottom `Spacing.s4` 16, left/right `Spacing.s4` 16 |
| Now | icon by condition at `IconSizes.large` 32, gap 12, then a column: temperature in `headingL` ("5°"), condition in `support` muted ("Cloudy") |
| Forecast | at the end: days of width `Sizes.forecastDay` 48, gap `Spacing.s1` 4. Each day, centred, gap `Spacing.s1` 4: weekday (`small`, `onSurface`), icon 20, high (`small`, `onSurface`), low (`small`, muted) |

### 6.2 Days shown
`days = floor((container width − 32 − now width − 12) / 52)`, at most 5, at least 0. The forecast starts tomorrow. At f ≥ `TextStyles.scaleNoForecast` (1.5): 0 days.

### 6.3 States
| State | Appearance |
|---|---|
| normal | as above |
| no forecast | now only |
| condition unknown | `icon_weather_unknown`; condition text "–" |
| unavailable | `icon_weather_unknown`; "Weather not available" in `support` muted in place of temperature and condition; no days |
| disabled | as normal, last known values |
| no weather control | the block is absent; the favourites grid is followed directly by the Rooms heading with its normal `Spacing.sectionGap` (no gap) |
| edit mode | scale `Sizes.editScale`; tap opens `WeatherEditSheet`; hidden: ghost |

Not operable; no role. TalkBack: "Weather, 5 degrees, cloudy. Tuesday 8 to 3 degrees, …".

## 7. Sheets

### 7.1 `Sheet`
Every sheet (glossary, Sheet: details sheets, edit sheets and the rest). Built on Material's `ModalBottomSheet` with `skipPartiallyExpanded = true`, restyled:
- container `surfaceSheet`; shape: top corners `Radii.sheet` 28; tonal and shadow elevation 0;
- scrim `Scrims.sheet`;
- grip area: height 28, grip `Sizes.sheetGrip` 40 × 4, `Radii.full`, muted at `Alphas.grip`;
- content padding: left and right `Spacing.screenMargin`; bottom `Spacing.sheetBottom` + navigation bar inset;
- height: its content, at most the window height minus `Sizes.sheetTopOffset` 56; longer content scrolls inside;
- dismissed by the back gesture, a swipe down or a tap on the scrim;
- nothing in a sheet opens a further screen; a sheet may replace itself with another sheet (Room → room picker) but never stacks.
TalkBack: the sheet is a pane titled with its head name; focus starts at the head.

### 7.2 `FullHeightSheet`
Add card, crop, status lists longer than the window. Top edge at `Sizes.sheetTopOffset` 56 from the window top. A head row with the title and a close `IconButton` (disc `surfaceField`) at the end. Content scrolls under a fixed head.

### 7.3 `SheetHead`
- Icon `IconSizes.wide` 28 in `onSurface`, gap `Spacing.s4` 16; column: name `headingS` (2 lines), sub-line `support` muted (1 line, usually the room).
- Optional trailing element (none in pass 1).
- `Spacing.s4` 16 below it.
- Section headings inside a sheet: `SectionHeading` with `Spacing.sheetSectionTop` 24 above, `Spacing.headingToContent` 8 below.

### 7.4 `LightSheet`
Head: light icon, name, room.
1. `Slab` (8.1), brightness: height `Sizes.brightnessSlabHeight` 96; icon `icon_brightness`; text "Brightness"; value "60%" in `headingL`.
2. Section "White" (only with colour temperature): `Swatch` row (8.3) of the whites within the lamp's range, in this order: Candle 2200 K, Warm 2700 K, Soft 3500 K, Neutral 4500 K, Daylight 6500 K. Kelvin numbers are never shown. Selected: the white whose Kelvin is within 150 K of the lamp's.
3. Section "Colour" (only with colour): five swatches: Red, Yellow, Green, Blue, Violet. Sends hue/saturation: Red (0, 85), Yellow (45, 85), Green (120, 70), Blue (210, 80), Violet (270, 65). Selected: the one within 20° hue when saturation ≥ 40.
A choice sends at once (`Haptics.choose`) and turns the light on. States of the slab: 8.1. If the light becomes unavailable while open: the sheet shows `UnavailableSheet`'s text in place of the controls.

### 7.5 `ClimateSheet`
Head: climate icon, name, room.
1. Target: `numeralXl`, `onSurface`, centred ("21°", or "20–24°" for a range). Under it `body` muted, centred: "Now 20.6° · Heating" (`sheet_climate_now`).
2. Step tiles (8.5), `Spacing.s6` 24 below: "Cooler" (`icon_cooler`) and "Warmer" (`icon_warmer`) side by side. Each tap moves the target by the control's step (Home Assistant's `target_temp_step`, else 0.5°) within its minimum and maximum; at a limit that tile is disabled. A range moves both ends. The command goes out `Timing.climateDebounce` after the last tap; the target shows pending meanwhile (ring after "Now …").
3. Section "Mode": `ModeTile`s (8.6), one per supported mode in the order Heat, Cool, Auto, Off. The selected mode is lit. A tap sends at once.
Error: an `ErrorLine` under the target: "Thermostat didn't respond", and the real values return.

### 7.6 `CoverSheet`
Head: cover icon, name, room.
- Left: `CoverSlab` (8.2), 152 × 220.
- Right, gap `Spacing.s5` 20, vertically centred, gap `Spacing.s3` 12 between: three large `QuietButton`s, full remaining width, left-aligned content: "Open" (`icon_open`), "Stop" (`icon_stop`), "Close" (`icon_close_cover`). Each sends at once with `Haptics.run`.
- Garage doors and gates have no sheet (hold only, 3.8).

### 7.7 `MediaSheet`
Head: media icon, name, room.
1. Art 120 × 120 (`Radii.artSheet`), gap `Spacing.s4` 16 (E's 18 moved to the grid), column: title `headingS` 2 lines, artist `body` muted 1 line. Without art: the media icon at `IconSizes.large` in a 120 disc of `surfaceField`.
2. Transport, `Spacing.s6` 24 below, centred, gap `Spacing.s6` 24: Previous (disc `Sizes.transportSmall` 56, `surfaceField`, icon 24), Play/Pause (disc `Sizes.transportMain` 80, `action`, icon `IconSizes.large` in `onAction`, the main action), Next (56). Previous and Next only if supported.
3. Section "Volume" (if volume is supported): `Slab` with height `Sizes.volumeSlabHeight` 72, icon `icon_volume`, value "25%" in `headingS`, no name text.
4. "Turn off" `QuietButton`, full width, `Spacing.s6` 24 below, only if it can be turned off and is on.

### 7.8 `CameraSheet`
Head: `icon_camera`, name, room. The still at full width, its own aspect ratio (16:9 if unknown), `Radii.artLarge`; under it `support` muted "Still · 18:38". Refreshes every `Timing.stillRefresh` while open. Error: last still plus "Still not loaded" in `warning`.

### 7.9 `SensorSheet` and `DetectorSheet`
Head: card icon, name, room. Then a list of the device's controls (its other sensors and detectors, auxiliary ones included, such as battery), each a `ValueRow` (8.11): name left, value right. Then `support` muted "Last changed 18:32". Read-only.

### 7.10 `GenericSheet`
For Generic cards that cannot toggle. Head: icon, name, room; `ValueRow` "State" → its state; `support` muted "Last changed 18:32".

### 7.11 `StatusSheet`
Opened by a status part that concerns more than one room (screens 1.3). Head: the part's icon is omitted; name = the part's text ("4 lights on"); no sub-line. Then per room: `SectionHeading` with the room name, then the concerned cards as a live, operable grid (Small, two columns; one column at f ≥ 1.5). Cards here are the same components as in rooms, without the room prefix.

### 7.12 `UnavailableSheet`
From A (a/15, panel 4). Opened by a tap on any unavailable card.
- Head: `icon_unavailable`, the card's name, sub-line "Not reachable".
- Text `body` `onSurface`, up to 6 lines: "Home Assistant has no contact with this device right now." plus one piece of advice:
  - the device has a battery control: "A new battery or a shorter radio path usually helps." / „Meist hilft eine neue Batterie oder ein kürzerer Funkweg.“
  - otherwise: "Check that it has power and is in range." / „Prüf, ob es Strom hat und in Reichweite ist.“
- One `MainButton` "OK", full width, `Spacing.s6` 24 below. Closes the sheet.

### 7.13 `HoldConfirmSheet`
The TalkBack path to a lock, garage door or gate (3.13). Head: the card's icon, name, room. Text `body`: "Unlock Front Door Lock?" One `MainButton` "Unlock" (or "Lock", "Open", "Close"), full width; `QuietButton(fill = false)` "Cancel" under it.

### 7.14 `CardEditSheet`
Edit mode, tap on a card (E's card edit sheet with A's rows, jury 4 and 18). Every change applies at once and is a `LayoutChange`; there is no Save or Cancel.
1. Head: the card's icon, its name, sub-line: card type and room ("Light · Living Room").
2. **Name**: `SectionHeading` "Name" with, at its end, `support` muted "Automatic: Floor Lamp" (1 line, "…"). A `Field` (8.9) with the current name and a clear button; clearing it and leaving the field returns to the automatic name. The name is stored when the field loses focus or the sheet closes.
3. **Icon**: heading "Icon" + "Automatic: floor lamp" (`edit_automatic_value` with the icon's spoken name `edit_icon_<name>`). `IconChoice` (8.7).
4. **Image**: heading "Image" + "Automatic: none" or "Automatic: album art" / "camera still". Two `QuietButton`s side by side, equal width, gap 12: "Choose image" (`icon_choose_image`) opens the system photo picker, then `CropSheet` with a circle frame; "Automatic" (`icon_reset`) is present only when an image is set.
5. **Size**: heading "Size". `SizeChoice` (8.8) with the type's allowed sizes.
6. `ToggleRow` (8.10): "Pin to favourites", sub-line "Stays on Home ahead of the others"; on = pinned.
7. `ValueRow` "Room" → "Living Room ›"; tap replaces the sheet with `RoomPickerSheet`.
8. Two `QuietButton`s side by side, equal width, gap 12, `Spacing.s6` 24 above: "Hide" (`icon_hide`) or "Show" (`icon_show`); "Reset card" (`icon_reset`), disabled when the card has no changes.
Hide, Show and Reset card close the sheet and offer Undo in the edit bar (8.14).

### 7.15 `RoomEditSheet`
Edit Home, tap on a room card. Head: `icon_backdrop`, room name, sub-line "Room".
1. **Name** row as 7.14.2 ("Automatic: Living Room").
2. **Backdrop**: `BackdropChoice` row (8.12).
3. Buttons: "Hide room" / "Show room"; "Reset room" (disabled without changes).

### 7.16 `BackdropSheet`
From the edit bar's Backdrop entry.
- Home: head `icon_backdrop`, "Backdrop and accent", sub-line "Home". `BackdropChoice` row with Automatic and Choose image. Section "Accent colour": `AccentChoice` (8.13). Under it, `support` muted: "Marks what is on and the main button."
- Room: head `icon_backdrop`, "Backdrop", sub-line the room name. `BackdropChoice` row with Automatic, From Home Assistant (only when the area has a picture) and Choose image.

### 7.17 `ResetSheet`
Head: `icon_reset`, "Reset to automatic", sub-line "Home Assistant stays as it is".
- Home: two `ResetRow`s (8.15), gap 12: "Home" with its count and summary; "Everything" with "9 changes in Home and 3 rooms".
- Room: one `ResetRow`: the room's name with its count and summary.
- Under the rows, `support` muted: "You can undo a reset right after it."
A Reset closes the sheet, applies at once, and offers Undo in the edit bar.

### 7.18 `NewRoomSheet` and `NewGroupSheet`
Head: `icon_add`, "New room" / "New group", sub-line none (room: none; group: the room's name).
- `Field` with placeholder "Name", focused on open, IME action Done.
- `MainButton` "Create", full width, `Spacing.s4` 16 below; disabled while the name is blank. A duplicate room name shows an `ErrorLine` "There is already a room with this name" and keeps the button disabled.
Create closes the sheet. A new room opens in edit mode (screens 5.5). A new group appears at the end of the room as an empty group (3.15).

### 7.19 `RoomPickerSheet`
Head: `icon_rooms`, "Room", sub-line the card's name. A list of rooms (`ValueRow`s without values, height `Sizes.rowHeightCompact` 56), the current one with `icon_check` 24 in `selection` at the end; the last row is "New room" with `icon_add`, which replaces the sheet with `NewRoomSheet` and moves the card into the new room on Create.

### 7.20 `WeatherEditSheet`
Head: `icon_weather_partly_cloudy`, "Weather". One `QuietButton` full width: "Hide weather" / "Show weather".

### 7.21 `AddCardSheet`
`FullHeightSheet`, title "Add card", sub-line "To Living Room" (Home: "To favourites").
- `SearchField` (8.9), focused on open.
- Count line `support` muted, `Spacing.s3` 12 above and `Spacing.s1` 4 below: "5 of 175 controls" (empty query: "175 controls").
- `ResultRow`s (8.16). Empty query: every control, grouped by room with a `SectionHeading` per room, rooms in Home order, the "More" room last, controls by name. With a query: matches only, in this order: name starts with the query, then a word in the name starts with it, then the room name matches; within each, by name. Matching ignores case and diacritics ("kuche" finds "Küche").
- No match: centred, `Spacing.s16` 64 below the count: `headingS` "Nothing matches “xyz”"; `body` muted "Search by name or room."
- A tap on Add places the card (screens 5.4), plays `Haptics.undo`, and changes the row's button to "Added". The sheet stays open.
- Lazy list; 300 rows scroll without layout cost per row beyond one line of text each.

### 7.22 `CropSheet`
`FullHeightSheet`, title "Choose the part to show" (backdrop and card image alike). The image fills the sheet's content area; a frame shows what is kept: for a backdrop the window's aspect ratio, as large as fits with `Spacing.screenMargin` around it; for a card image a circle of the content width minus 2 × margin. Outside the frame: `Scrims.cropOutside`. Frame edge: 2 dp `FixedColours.onImage`. Drag moves, pinch zooms (1× to 4×). Bottom: `MainButton` "Use image" full width, `QuietButton(fill = false)` "Cancel" under it. The result is stored at the window size (backdrop, long side at most 1440 px) or 256 × 256 px (card image), WebP quality 90.

### 7.23 `SignOutSheet`
Head: `icon_sign_out`, "Sign out of Maple House?", no sub-line. Text `body`: "The app forgets this home and its access. Home Assistant stays as it is." `MainButton` "Sign out" full width; `QuietButton(fill = false)` "Cancel".

## 8. Controls inside sheets

### 8.1 `Slab`
Brightness and volume.
- Full width; height `Sizes.brightnessSlabHeight` 96 or `Sizes.volumeSlabHeight` 72; `Radii.slab` 24; padding left/right `Spacing.s6` 24; gap icon → text `Spacing.s4` 16.
- Off (value 0 or the light off): `surfaceField`, content `onSurface`. On: `lit` with `litFill` from the left at the value's width; content `onLit`, icon `accentOnLit`.
- Knob: a bar `Sizes.knobWidth` 4 wide, from `Spacing.s6` 24 below the top to 24 above the bottom, at the fill's edge, `onLit` at `Alphas.knob` (0.55), `Radii.full`.
- Value at the end: `headingL` (brightness) or `headingS` (volume), `tnum`.
- pending: ring before the value. error: `Strokes.error` outline; an `ErrorLine` under the slab. disabled: 3.3 colours, not draggable. Gesture: pass 2.
- TalkBack: a slider (`progressSemantics` with range 1–100, step 1) with "Brightness, 60 percent"; volume and brightness adjustable by the TalkBack slider actions in steps of 10.

### 8.2 `CoverSlab`
- 152 × 220 (`Sizes.coverSlabWidth`, `Sizes.coverSlabHeight`), `Radii.slab`; base `lit`; band `coverBand` from the top at (100 − position) % with the `Strokes.coverEdge` line in `onLit` at `Alphas.coverEdge` (in the sheet: `Alphas.coverEdgeSheet` 0.35, 3 dp `Strokes.coverEdgeSheet`).
- Value "60%" in `headingL` `onLit` (on the band: `onSurface`), bottom-left, padding `Spacing.s4` 16 bottom, `Spacing.s5` 20 left.
- A vertical drag sets the target position (up = open), following the finger; the command is sent on release. A tap does nothing. Not a brightness gesture; its timing joins pass 2's motion work.
- TalkBack: slider "Position, 60 percent open", steps of 10.

### 8.3 `Swatch`
- Column `Sizes.swatchColumn` 60 wide: disc `Sizes.swatch` 52 in the swatch colour with a 1 dp inner ring in `FixedColours.swatchEdge`; name under it in `small`, muted (selected: `onSurface`), gap `Spacing.s2` 8, 1 line.
- Selected: ring of `Strokes.selectionGap` in `surfaceSheet` then `Strokes.selection` in `selection`, outside the disc.
- Row: swatches spread with equal space between, first and last at the content edges.
- Target 60 × 80 (≥ 48). `Haptics.choose`. TalkBack: "Warm, white, selected"; role RadioButton.

### 8.4 `ChoiceTile` (base for 8.5, 8.6, 8.8)
- `Radii.card` 20; unselected `surfaceField`, content `onSurface`; selected (or lit) `lit`, content `onLit`, icon `accentOnLit`; pressed `surfacePressed` / `litPressed` with scale; disabled at `Alphas.disabledControl`.
- Content centred: icon, then text `strong` with gap `Spacing.s1` 4 (or `small` for size names).

### 8.5 `StepTile`
Climate Warmer and Cooler. Two tiles side by side, width (content width − `Spacing.cardGap`) / 2, height `Sizes.choiceTileHeight` 72; icon `IconSizes.wide` 28 and text in a row with `Spacing.inlineGap` (not stacked). Never lit (they are actions): rest `surfaceField`. TalkBack: "Warmer, sets 21.5 degrees".

### 8.6 `ModeTile`
Climate modes. Tiles in one row, equal width, gap `Spacing.s2` 8, height `Sizes.choiceTileHeight` 72; icon 24 above, text `strong`. Selected mode lit (jury 5: no segmented bar). Icons: Heat `icon_heating`, Cool `icon_cooling`, Auto `icon_mode_auto`, Off `icon_mode_off`. TalkBack: RadioButton.

### 8.7 `IconChoice`
- Discs `Sizes.swatch` 52 in `surfaceField`, icon `IconSizes.wide` 28 `onSurface`; 6 per row, spread across the content width, row gap `Spacing.s3` 12; up to 2 rows (12 icons).
- Choices: the card type's icons from foundations 6.4 (Light: the seven light icons; Scene: the scene icons and `icon_scene`; Switch: outlet, switch; Cover: blind, curtain, garage, gate; Media: speaker, tv, receiver; Sensor and Detector: their kind icons; others: their type icon and `icon_generic`), the automatic one first.
- Selected: the swatch ring (8.3). `Haptics.choose`. TalkBack: the icon's spoken name from `copy.md` (`edit_icon_<name>`), RadioButton.

### 8.8 `SizeChoice`
Jury 5: size as three card-shaped choices.
- Up to 3 `ChoiceTile`s, equal width, gap `Spacing.cardGap`, height `Sizes.sizeTileHeight` 96.
- Inside, centred: a silhouette in `Radii.silhouette` 4, filled `onSurfaceMuted` (selected: `accentOnLit`): small 20 × 20, wide 44 × 20, large 44 × 44 (`Sizes.silhouetteSmall`, `…Wide`, `…Large`); under it, gap 8, the name in `small`: "Small", "Wide", "Large".
- Selected: lit. TalkBack: RadioButton "Wide, card size".

### 8.9 `Field` and `SearchField`
- `Field`: `surfaceField`, `Radii.field` 16, min height `Sizes.fieldHeight` 56, padding left/right `Spacing.s4` 16; text `body` `onSurface`; placeholder `body` muted; clear button (`IconButton` without disc, `icon_close` 20, muted) at the end when not empty. Focused: `Strokes.fieldFocus` 2 dp inside in `selection`. Cursor `selection`.
- `RoomNameField` (room header in edit mode): `surface`, `Radii.field`, min height `Sizes.buttonHeightLarge` 64, text `headingM`, `icon_rename` 24 at the end when not focused.
- `SearchField`: as `Field` with `Radii.full`, `icon_search` 24 leading with gap 12.
- Error: `ErrorLine` under it.

### 8.10 `ToggleRow`
Jury 5: no Material switch; the app's lit language.
- Full width, min height `Sizes.buttonHeightLarge` 64, `Radii.card`, padding `Spacing.s4` 16; icon 24 (`icon_pin` when on, `icon_unpin` when off), gap 16, column: name `strong`, sub-line `support`.
- Off: `surfaceField`, `onSurface`, sub-line muted. On: `lit`, `onLit`, icon `accentOnLit`.
- pressed: `surfacePressed` / `litPressed`, scale. `Haptics.toggleOn` / `toggleOff`.
- TalkBack: role Switch, "Pin to favourites, on".

### 8.11 `ValueRow`
- Min height `Sizes.rowHeightCompact` 56; name `strong` left (2 lines); value `body` muted right (1 line, "…"); `icon_chevron` 20 muted when it opens something; `Strokes.hairline` divider in `hairline` between rows in a list.

### 8.12 `BackdropChoice`
- Tiles `Sizes.backdropTileWidth` 104 × `Sizes.backdropTileHeight` 136, `Radii.card`, clipped, gap `Spacing.s4` 16 (Room: spread across the width); name under each in `small`, centred, 2 lines, gap 8.
- Automatic: the room face ramp of the generated palette (Home: the generated backdrop wash). From Home Assistant: the area picture. Choose image: `surfaceField` with `icon_choose_image` at `IconSizes.large`; once a chosen image exists, that tile shows it and is named "Your image"; a tap opens the picker again.
- Unselected tiles have a `Strokes.hairline` inner outline in `hairline`. Selected: the swatch ring. `Haptics.choose`.

### 8.13 `AccentChoice`
- Six `Swatch`es in `accentSwatch` colours, in the order Lamp, Moss, Lagoon, Delft, Heather, Graphite.
- One row when W − 2 × margin ≥ 6 × `Sizes.swatchColumn` (W ≥ 400); otherwise two rows of three, row gap `Spacing.s3` 12.
- A choice applies app-wide at once.

### 8.14 `EditBar` and its undo line
- At the bottom over the screen content; `surfaceSheet`; top corners `Radii.sheet`; padding top `Spacing.s2` 8, bottom `Spacing.s2` 8 + navigation bar inset.
- Entries: equal width; each min height `Sizes.editBarEntry` 64; icon `IconSizes.card` 24 `onSurface`, gap 4, name `small` `onSurface` (2 lines, centred). pressed: a `surfaceField` fill with `Radii.field` behind the entry.
- Home entries: Add card, Backdrop, Reset, Settings. Room entries: Add card, New group, Backdrop, Reset room.
- Undo line: after a hide, show, reset or create, a line appears above the entries for `Timing.undoDwell`, separated by a `Strokes.hairline` divider: text `body` `onSurface` ("Living Room reset", 1 line, "…") and at its end a `TextLink` "Undo" with a leading `icon_undo` 20 and no chevron. Min height 48. A new change replaces it. Leaving edit mode removes it. Live region polite.
- The screen content gets bottom padding equal to the bar's height so nothing ends up under it.

### 8.15 `ResetRow`
`surfaceField`, `Radii.card`, min height `Sizes.rowHeight` 72, padding `Spacing.s4` 16; column: name `strong`, summary `support` muted (2 lines); at the end a `QuietButton` "Reset" (fill `surface`). With no changes: summary "No changes" and the button disabled.

### 8.16 `ResultRow`
Add card search result.
- Min height `Sizes.rowHeight` 72; disc 48 `surfaceField` with the card's icon 24; gap 16; column: name `strong` (2 lines), sub-line `support` muted (1 line): "Kitchen · Off", or "Not shown automatically · Power" for auxiliary controls; at the end a `QuietButton` "Add" (`icon_add` 20, padding 16) — or "Added" with `icon_check`, muted, disabled, when the control already has a visible card in the target.
- Divider `Strokes.hairline` in `hairline` between rows.
- TalkBack: "Coffee Machine, Kitchen, off. Add".

### 8.17 `ServerRow`
Connect: a server found on the network.
- `surface`, `Radii.card`, min height `Sizes.serverRowHeight` 80, padding `Spacing.s4` 16; disc 48 `surfaceField` with `icon_server` 24; gap 16; column: home name `strong`, address `support` muted; `icon_check` 24 in `selection` at the end when selected.
- Selected: the swatch ring around the row (gap `surfaceSheet` → here the backdrop shows through the gap, so the gap is `backdropBottom`).
- More than one server: rows stacked, gap 12; one is selected (the first found).

### 8.18 `ProgressLine`
Update download. Height `Sizes.progressHeight` 8, `Radii.full`, track `surfaceField`, fill `onSurface` from the left at the progress. Under it `support` muted: "4.2 of 18 MB". TalkBack: progress semantics.

## 9. Catalog
The debug catalog (`app/src/debug/kotlin/…/catalog`) renders, for every component above:
- every state in 0.1 that the component's table does not mark "–";
- every allowed size;
- light and dark;
- every catalog backdrop (foundations 15); lit states also once per accent;
- f = 1.0, 1.3, 1.5 and 2.0;
- small and large phone widths;
- with a debug overlay that outlines every touch target, so 48 and 64 can be checked on the render;
- with 40-character names: "Deckenleuchte Kinderzimmer mit Sternhimmel" (42) and "Living Room Floor Lamp by the Bookshelf X" (40), and with one-word names.
