# Direction E: Lamplight

## The idea

Every room is a painted wall and every card is a panel on it. A panel is either **unlit**, tone on tone with the wall, or **lit**: it turns to warm paper in the accent colour, and on a light the deeper fill shows how bright it is. That is the only state language in the app. Lit means on, open, playing, heating or unlocked. Everything else stays quiet. You can read a whole room, or the whole Home, by squinting. In the dark theme the picture is literal: what is on glows and what is off sinks into the wall.

The position, taken from the reference study:
- Keep Apple's whole-surface flip, which is the only high-contrast state in the study.
- Keep IKEA's flat room colour as identity, without its saturation.
- Keep Hue's light on the card, room switching from Home and named whites.
- Keep Home Assistant's generated layout.
- Drop split tiles, small state discs, glass chips, tab bars and every "+", "…" or pencil outside edit mode.
- The card body does one thing. A card that has more to offer shows one visible, bounded details handle.
- The status line is the headline of Home, so the first thing you read is what is on or open.

## Type: Figtree

- Licence: SIL Open Font License 1.1, which allows bundling in the APK. Source: `google/fonts` `ofl/figtree/METADATA.pb` (`license: "OFL"`, designer Erik Kennedy). It is a variable font, weights 300 to 900, Latin and Latin Extended.
- Why: friendly, open forms; plain numerals for temperatures and percentages; compact enough for "Deckenleuchte Kinderzimmer mit Sternhimmel".
- Tried first and dropped: Atkinson Hyperlegible Next. Its zero is always slashed, so "20.6°" reads like a diameter sign.

| style | size / line height (sp) | weight | tracking | used for |
|---|---|---|---|---|
| display | 30 / 36 | 600 | −0.012 em | status line |
| headline | 34 / 40 | 600 | −0.015 em | room title, weather now |
| title | 24 / 30 | 600 | −0.01 em | room card name, sheet title, large card name |
| big | 44 / 48 | 500 | −0.02 em | large card value |
| value | 28 / 32 | 500 | −0.01 em | sensor value |
| name | 17 / 22 | 600 | 0 | card name, buttons |
| body | 16 / 22 | 400 | 0 | greeting, meta lines |
| state | 15 / 20 | 400 | 0.005 em | card state line |
| label | 15 / 20 | 600 | 0.01 em | group and section labels (never upper case) |
| small | 14 / 18 | 500 | 0.01 em | weather days, swatch names (the smallest text anywhere) |

## Icons: Lucide

- Package: `lucide-static` 1.84.0, ISC licence (https://registry.npmjs.org/lucide-static), drawn on a 24 grid with round caps and joins.
- One stroke weight: the stroke is rendered at **1.75 dp at every size** (`stroke-width = 1.75 × 24 / size`). Sizes are 20 (inline), 24 (small card), 28 (wide card, sheet head), 32 (large card).
- The icon follows card type and kind: lamp-ceiling, lamp-floor, lamp-desk, lightbulb, plug, flame/thermometer (heating or not), blinds, speaker, tv, palette (scene, no sparkles), wind (CO₂), door-open/door-closed, grid-2x2 (window), footprints (motion), lock/lock-open, cctv, fan, bot.
- Weather: cloud, cloud-rain, cloud-sun, sun, cloud-snow, cloud-fog.

## Colour

All of it is computed in OKLCH. sRGB gamut mapping lowers chroma and keeps lightness and hue.

**Seed per backdrop**
- Generated (the normal case):
  - Hue: 12 slots 30° apart (offset 15°). A room takes the slot of the FNV-1a hash of its name. If an earlier room in registry order holds that slot, it steps 5 slots (150°), so neighbours in the room row never share a colour family.
  - Chroma: `0.032`.
  - Maple House gets Living Room 105° (sage), Kitchen 225° (slate blue), Dining Room 345° (rose), Hallway 165° (green-grey), Bedroom 255°, Kids Room 135°, Bathroom 45° (clay), Office 195°, Garden 15°.
- Photo:
  - The image is reduced to 64 × 48 and quantised with k-means (k = 6) in OKLab.
  - The seed is the most populous cluster with C > 0.02 and 0.25 < L < 0.92. If no cluster qualifies, the photo counts as neutral (C 0.01).
  - Chroma is capped at **0.05** (`CHROMA_CAP`).

**Room roles** (L, C as a multiple of the seed chroma `cs`, hue = seed)

| role | light | dark |
|---|---|---|
| wallTop → wallBottom (vertical wash) | 0.935, 0.55cs → 0.90, 0.75cs | 0.275, 0.5cs → 0.215, 0.55cs |
| panel (unlit card) | 0.865, 0.7cs | 0.325, 0.45cs |
| panelPressed | 0.82, 0.75cs | 0.375, 0.5cs |
| sheet | 0.97, 0.3cs | 0.255, 0.4cs |
| field | 0.915, 0.45cs | 0.33, 0.4cs |
| room card face (gradient 160°) | 0.85, 1.0cs → 0.79, 1.1cs | 0.43, 0.85cs → 0.355, 0.85cs |
| ink | 0.20 | 0.97 |
| ink2 | **solved**: from L 0.46 (dark from 0.80) until ≥ 4.6:1 on panel, panelPressed, wall, sheet, room card and field | same |
| outline (unavailable) | solved ≥ 3:1 on panel, wall, sheet | same |
| blind (closed part of a cover) | neutral 0.885 | neutral 0.84 |

**Accent** (exactly one, app-wide, user-chosen; default Lamp)
- Choices and hue: Lamp 72°, Moss 135°, Lagoon 200°, Delft 258°, Heather 335°, Graphite (C 0). No red, so it never looks like a warning.
- Roles, light / dark:
  - lit (L .965 C .03 / L .93 C .04)
  - litFill, the brightness fill (.88 C .085 / .83 C .10)
  - litPressed
  - litInk (.20)
  - accentInk, the icon on lit: solved ≥ 3.2:1 on lit, fill and pressed
  - action, the main-action fill: light, solved ≥ 4.6:1 under white text; dark, L .82 with dark text solved ≥ 4.6:1
- The accent appears only on lit cards and switches, the main action, and selection rings and switches in sheets.

**Fixed colours**
- Warning (hue 27°):
  - warnInk: solved ≥ 4.6:1 on panel, sheet and wall.
  - warnOnLit: for an error on a lit card.
  - warnSurface: L ≈ .52 under white, for leak and smoke detected.
- Disabled (offline): a neutral lit tone (L .95 / .76) with neutral fill.

**Backdrop images**
- Behind controls:
  - Blur 30 dp, saturation 0.85, then a wall-tone overlay at 76 % (top) to 82 % (bottom).
  - On Home: blur 22 dp and overlay 60–70 %, so the picture stays visible.
- At the top of a room the image is sharp for 360 dp. It is masked out from 42 % of that height, with a tone ramp from 28 % to 62 %, so it melts into the soft layer without a seam.
- Room cards show the image sharp with a bottom scrim (0 → 62 % → 78 % black). Name and meta sit in that scrim.
- Controls are always opaque.
- In the app the blur is computed once per image and stored, so it costs no frame time.

**Legibility is measured, not assumed.**
- How: `src/render.js` renders each screen, hides all text (transparent text fill) and icons, re-renders, then scans every glyph box and every essential-icon box pixel by pixel at 2x for the worst contrast.
- Result: **1360 measurements over 34 renders, 0 below 4.5:1 for text or 3:1 for text ≥ 24 dp and essential icons** (`contrast.md`).
- The lowest margins are the Home generated backdrop's secondary text (4.86:1), the Home photo backdrop's "Favourites" label (4.64:1) and the lit light icon (4.0–4.3:1).

## Shape and spacing

- Grid: 4 dp. Steps 4, 8, 12, 16, 20, 24, 32, 40, 48, 64.
- Screen: margin 20, card gap 12.
- Card sizes, two columns:
  - small 1 × 1: (W − 52) / 2 × at least 104 (180 × 104 on a 412 dp phone)
  - wide 2 × 1: 372 × 104
  - large 2 × 2: 372 × 220
- Card padding is 14 / 16. Cards grow with their text and never truncate a state.
- Room card: 300 × 236 with radius 28. The next card shows 80 dp. All rooms is a two-column grid of 168 dp room tiles, grouped by level.
- Radii: card 20, room card 28, sheet 28, buttons and switches fully round, fields 16, artwork 12–18.
- Touch:
  - The 64 dp main target covers card bodies (≥ 104 high), the room-light switch (64 round), sheet main controls (64–80) and sliders (72–96 high).
  - Everything else is at least 48: details handle (36 visual), back, edit controls (32 visual).
- Elevation: none. The only shadow is on a card being dragged, to show it is lifted.
- Sheet scrim: ink at 36 % (light) or black at 55 % (dark).
- Strokes: icon 1.75; error outline 2 (inset); unavailable outline 1.5, dashed; hairline at 14 % ink.

## Motion

**Room transition** (`14-transition.png`)
- One spring for everything shared: stiffness 200, damping ratio 0.9. Progress is 44 % at 100 ms, 82 % at 200 ms, and it settles around 420 ms.
- What moves with it:
  - The room card's bounds go from the card to the screen, corner radius 28 → 0, and its colour field becomes the room backdrop.
  - The name travels from the card's bottom left (24 sp) to the title (34 sp).
  - The 64 dp room-light switch widens into the 80 dp room-light bar.
  - All palette roles interpolate from the Home palette to the room's palette by the same progress.
  - Home fades out (opacity 1 − 1.8p) and scales 4 %.
- Room cards rise 24 dp and fade in over the last 25 % of the progress.
- Back: predictive back drives the same progress under the finger. Releasing beyond 35 % completes; otherwise it springs back.

**Elsewhere**
- Press: 97 % scale and a deeper surface within one frame; release in 120 ms.
- A state colour change takes 160 ms. Sheets use a spring of 500 / 0.9.
- Decoration never moves.
- "Remove animations": a 120 ms crossfade, no movement.

**Haptics**
- Toggle: confirm.
- Brightness drag: a tick at 0 %, at 100 % and every 10 %.
- Lock: ticks at 25, 50 and 75 % of the hold, confirm at 100 %, a soft reject on early release.
- Entering edit mode: long-press.

## Brightness

- A tap on a light card toggles it.
- A horizontal drag after an 8 dp slop sets brightness:
  - The fill follows the finger at once.
  - Commands are throttled to one per 150 ms, with a final command on release.
  - A drag works from off and starts at 1 %. A tap never jumps the brightness.
  - Light cards never sit in a sideways row; favourites are a grid.
- The room-light bar at the top of a room uses the same grammar for all of the room's lights: tap toggles all; drag sets every light that is on, or turns all on at that level. Room cards on Home carry only the switch.
- The details sheet opens from the visible handle (top right). It holds:
  - a 96 dp brightness slab
  - named whites limited to the lamp's Kelvin range: Candle 2200 K, Warm 2700, Soft 3500, Neutral 4500, Daylight 6500. Kelvin numbers are never shown.
  - five colours, shown only for lamps that support colour
- The light's real colour is never painted on the card, so the accent stays the only active colour (option a of conflict C4).

## Edit mode

**Entering and leaving**
- A long press anywhere opens it, except on a lock card: there, holding operates the lock (`17-lock-hold.png`).
- The layout does not jump. "Done" is the main action.

**On cards**
- Cards shrink to 94 %.
- One hide control sits just outside each card's top-left corner. A hidden card stays as a dashed ghost with an "eye" to show it again: hide and unhide happen in one place.
- Inside the card: a resize handle (bottom right; drag across columns or tap to cycle small → wide → large) and, on favourites, a pin (accent-filled when pinned).
- Drag moves a card; neighbours slide aside and a dashed slot shows where it lands.
- A tap on a card opens its sheet: rename, size, icon, pin to favourites, room, hide, reset card.

**On the room**
- The title becomes a rename field.
- Group titles can be renamed and reordered by their grip.
- The room's backdrop sheet offers Automatic, the area picture from Home Assistant, or Choose image (system photo picker, then crop), plus "Reset Living Room · 3 changes".

**Bottom bar**
- Home: Add card · Backdrop (backdrop and accent) · Reset · Settings.
- Room: Add card · New group · Backdrop · Reset room.
- "New room" sits beside the Rooms label.

**Reset**
- Reset offers "Home" or "Everything", names how many changes go away, and can be undone right after.

**Settings**
- Settings sits behind edit mode, so Home carries no chrome at all.

**Add card**
- A search over all 175 controls, including the ones not shown automatically. Each result shows its current room and value.

## States

| state | how it looks |
|---|---|
| rest, pressed, on, off | As described above. |
| pending | The new state shows at once, with a ring beside the state text until Home Assistant confirms. |
| error | The card returns to the real state, gets a 2 dp warning outline, and says why ("Light didn't respond"). Tapping again retries. |
| unavailable | Only a dashed outline remains: "Not reachable" / "Nicht erreichbar". |
| disabled | When the phone has no network, cards keep their last known state in neutral tones and the room switches go neutral too. |
| reconnecting, offline | One calm line in the greeting slot: "Reconnecting to Home Assistant" / "No network · as of 18:32". It covers nothing and moves nothing. |
| first start | One dismissible line: "Press and hold anywhere to change things." This settles conflict C11 as one discreet line. |
| empty room | "No cards yet" with Add card as the main action. |

## Renders

Phone screens are 412 × 915 dp at 2x. Card catalogs and the transition storyboard are wider sheets.

- Home:
  - `01-home-light`, `02-home-dark`: tidy instance, generated backdrops.
  - `03-home-photo`: Home photo plus three room photos.
  - `04-home-grown`: Haus Berger, German.
  - `16-home-font-200`: 200 % font, linear, which is the worst case on Android 10–13. Favourites switch to one column from 150 %.
- Rooms:
  - `05-all-rooms`.
  - `06-room-light`, plus `06-room-light-full` for the whole room.
  - `07-room-dark-photo`.
- Cards:
  - `08-cards-states-light` and `08-cards-states-dark`: 12 card types × 8 states, small size.
  - `08-cards-sizes-{1,2}-{light,dark}`: every type small, wide and large.
- Sheets: `09-light-sheet`, `10-sheets-climate`, `10-sheets-cover`, `10-sheets-media`.
- Edit mode:
  - `11-edit-home`, `11-edit-home-backdrop` (backdrop and accent), `11-edit-home-reset`.
  - `12-edit-room` (rename, group grip, resize, hidden ghost), `12-edit-room-card` (rename, size, icon, pin, room, hide, reset), `12-edit-room-backdrop` (image, area picture, reset room).
  - `13-add-card`.
- Motion: `14-transition` (4 frames), `17-lock-hold`.
- States: `15-states-reconnecting`, `-offline`, `-error`, `-unavailable` (grown instance, dark, German), `-empty-room`, `-first-start`.

Data comes from `evidence/ha-lab/fixtures/{tidy,grown}`:
- names, states, temperatures and weather from the fixture files
- camera stills and media art from the fixture images
- the grown layout from the layout-heuristics run (proposal confirmed)

The photos are Pexels images 1029599, 2079246, 1080721 and 271624 (Pexels licence). They are rendered into the PNGs only and never stored here.

Reproduce: `bash src/fetch-assets.sh`, then `cd src && NODE_PATH=$(npm root -g) node render.js`.

## Open points and honest limits

- **Second target on cards.** The details handle is a second, visible 48 dp target on light, cover and media cards (conflict C2). It is bounded and apart from the main action, but it is still a second target.
- **"Lit" covers heating and open covers.** An evening with every radiator heating lights every thermostat card. That is honest state, but it dilutes "lit = light on". An alternative is to keep lit for lights, switches, media and openings, and mark heating with the flame icon only.
- **Merged group titles.** Two small single-card groups merge into one titled row, such as "Heating and blinds". The rule for that needs a number in the specification.
- **Palette interpolation.** The transition mockup interpolates in sRGB; the specification should interpolate in OKLab.
- **System bars.** The status bar and gesture bar are drawn as mockups and are not measured.
