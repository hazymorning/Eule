# Direction A: Calm surfaces

## The idea

The home is set like good paper and furniture: flat, warm, typographic. Nothing glows, floats or shines. Each room is a colour card, like a paint sample: one flat, muted field with the room's name set large. That card is the room's identity on Home, in All rooms and at the top of the room it opens into. Surfaces are paper on paper, told apart by tone, not by shadow. Colour enters in two ways only: through each room's palette, which is quiet, and through the one accent. The accent is a whole surface that flips: a lit lamp, an open door or a running script turns its card brass. In dark mode those cards glow like lamps in an evening room. Type does the rest. The status line is the headline of Home, a playing song's title is the image on a media card, and a room's name is its sign.

Designed first: the home without any image (01, 02, 04 to 06). Photos are atmosphere layered on the same system (03, 07).

## Renders

| File | What it shows |
|---|---|
| 01-home-light, 02-home-dark | Tidy Home without images: header, favourites, weather, room row with the next card showing |
| 03-home-photo | Home with a backdrop image (blurred, toned), Living Room and Kitchen cards with photos |
| 04-home-grown | Grown instance, German UI: three status parts stacked, decimal commas, rooms without temperature leave no gap |
| 05-all-rooms | All rooms grid by level (10 rooms) |
| 06-room-light | Living Room, generated backdrop |
| 07-room-dark-photo | Living Room, dark, with a photo: sharp at the top, soft and toned behind the cards |
| 08-cards-small-light, -small-dark, -wide-light, -wide-dark, -large-light-1, -large-light-2 | Every card type × every state, in all three sizes, light and dark |
| 09-light-sheet | Light sheet over the room: brightness, white (named, no Kelvin), colour |
| 10-sheet-climate, -cover, -media | The other details sheets |
| 11-edit-home | Edit mode on Home: a favourite being moved, pin, weather hide, room order, edit bar |
| 12-edit-room, -room-backdrop-accent, -card-name-icon-image | Edit mode in a room: card tray (size, rename, icon, image, pin, hide), hidden card in place, backdrop and accent, reset |
| 13-add-card | Search over every control, the left-out ones included |
| 14-transition | Four frames of the room transition |
| 15-states | Reconnecting, offline, error after a failed command, unavailable (grown, German), empty room, first start |
| 16-home-font-200 | Home at 200 % font size (Android's non-linear scaling) |
| 17-lock-hold | The lock card during press and hold, and released early |

All data are the fixtures' real names, values and units (tidy "Maple House", grown "Haus Berger"). The time is set to 18:40 so that the greeting is "Good evening".

## Type: Instrument Sans

- **Family:** Instrument Sans, variable font with weight 400–700 and width 75–100. Licence: SIL Open Font License 1.1 ("Copyright 2022 The Instrument Sans Project Authors"). Source: `github.com/google/fonts/ofl/instrumentsans`. It may be bundled in an APK.
- **Why:** it is a warm grotesque with a compact width, so long German compounds ("Bewegungsmelder Treppenhaus Obergeschoss") fit, with tabular figures for values. Its width axis is a reserve for 40-character names, not used in these renders.
- **Text styles** (size / line height in sp, weight, tracking):

| Style | Use | Size / LH | Weight | Tracking |
|---|---|---|---|---|
| display | room name at the top of a room | 40 / 44 | 520 | −2 % |
| headline | Home status line | 30 / 36 | 500 | −1.5 % |
| title | room card name, sheet title, large card name | 26 / 30 | 520 | −1.2 % |
| value | card values, current weather | 28 / 32 | 500 | −1 %, tabular |
| valueLarge | sheet value, large card value | 52 / 56 | 450 | −2.5 %, tabular |
| heading | group and section titles | 17 / 24 | 600 | 0 |
| name | card name | 16 / 20 | 560 | 0 |
| state | card state, meta lines | 15 / 20 | 450 | +0.5 %, tabular |
| body | sentences in sheets | 16 / 24 | 420 | +0.3 % |
| label | buttons | 16 / 20 | 600 | +0.5 % |
| meta | hour labels, swatch names | 14 / 18 | 520 | +1 %, tabular |
| greeting | "Good evening" | 16 / 22 | 520 | +0.5 % |

  The smallest text is 14 sp. No uppercase, no micro labels.
- **200 %:** Android 14+ scales sp non-linearly. 16 uses AOSP's table for 2.0 (14 → 26, 18 → 30, 24 → 36, 30 → 38, 100 → 100), read from `FontScaleConverterFactory.java` (https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/content/res/FontScaleConverterFactory.java). At 200 % the card grid becomes one column and every row grows. Names wrap to two lines, then end in an ellipsis.

## Icons: Lucide

- **Family:** Lucide 1.84.0 (`lucide-static` on npm). ISC licence; the icons derived from Feather are MIT. Line icons with round caps.
- **One stroke weight:** 1.75 dp at every icon size. The stroke is absolute (stroke width = 1.75 × 24 / size), so 20, 24 and 32 dp icons draw the same line.
- **Sizes:** 16 (inline in a state line), 20 (inside buttons), 24 (cards, lists), 28 (room light switch, weather now), 32 (large cards, room cards).
- **Mapping:** the icon follows card type and kind (lamp-ceiling, lamp-floor, blinds, door-open/door-closed, grid-2x2 for windows, footprints for motion, droplets for leaks, blend for scenes, play for scripts, robot-vacuum…). A room's icon follows the area's meaning (sofa, cooking-pot, bed-double, toy-brick, bath, lamp-desk, washing-machine, flower-2). Home Assistant's `mdi:` icons are never shown. No sparkles, and no bot or AI glyphs.

## Colour

**Seed.** Each backdrop yields one seed: a hue H and a chroma C (OKLCH), with C capped at 0.06.
- *Generated backdrop* (the normal case): one of ten curated natural hues. Rooms take them in order, so neighbours differ: Clay (H 55, C .044), Ochre (86, .054), Olive (112, .042), Stone (70, .022), Slate (252, .032), Rose (8, .030), Teal (205, .030), Heather (305, .027), Putty (80, .020), Fern (150, .044). Home uses Paper (75, .024).
- *Image:* downscale to 64 × 64 and quantise in OKLab (k-means, k = 5, initialised at lightness quantiles). Each cluster scores population × (0.25 + min(C, 0.10) / 0.10); the best one gives H and C. Code: `src/photo_seeds.py`. Measured: house at dusk H 141 / C .016, living room H 88 / C .050, bedroom H 65 / C .033.

**Roles** (OKLCH lightness; chroma = seed C × factor, then capped):

| Role | Light L | Dark L | Chroma (factor, ceiling) |
|---|---|---|---|
| bg (backdrop) | .930 | .205 | ×.50 / .40, ≤ .030 / .024 |
| field (room card, top of room) | .865 | .330 | ×1.0 / .85, ≤ .046 / .050 |
| surface (card off) | .980 | .270 | ≤ .009 / .012 |
| surfacePressed | .950 | .310 | ≤ .012 / .014 |
| sunk (tracks, buttons in sheets) | .945 | .235 | ≤ .014 |
| line | .850 | .370 | ≤ .016 |
| ink / inkMuted | .250 / .460 | .950 / .790 | ≤ .022 / .016 |
| fieldInk / fieldInkMuted | .235 / .395 | .960 / .840 | ≤ .045 / .020 |

Example, Living Room (Clay), light: bg `#f4e4da`, field `#eaccb8`, surface `#fef7f3`, ink `#28201b`, inkMuted `#5f5650`. Dark: bg `#1e150f`, field `#453023`, surface `#2a2522`, ink `#f2edea`.

**Accent: one, app-wide, user-selectable.** Brass (default, H 82, C .10), Sage, Lagoon, Sky, Lilac, Chalk. There is no red-orange option, so the accent never reads as a warning. The accent is always a *fill*, never text on paper:
- `accent` L .80 (dark .81) is the on surface of cards without a fill, the main action, the selected segment and the slider fill.
- `accentSoft` L .895 (dark .665) is the on surface of light and cover cards; the brighter `accent` fill shows brightness or position on top of it.
- `onAccent` L .235 (dark .20) is the ink on both.
- Brass light: `#deb870` / `#efdab4` / `#271c06`.

**What the accent marks:** on, open, unlocked, playing, heating, running, cleaning. Nothing else.

**Warning, fixed:** H 29. Light: fill `#c44134`, ink on surface `#ae2f25`. Dark: `#ed7666` and `#fe9c8e`. It appears as a 2 dp ring on a card whose command failed, as error text, and as the whole surface for a detected leak or smoke. Unavailable is not a colour: it is an outlined card with no fill.

**Light colours.** A light's own colour appears only in the light sheet: as swatches (L .76, C .095) and named whites (Candle, Warm, Soft, Neutral, Daylight; never Kelvin). Brightness on a card is shown in the accent. This is option (a) of conflict C4.

**Images.** Behind controls, an image is blurred (radius 40 dp, computed once on a downscaled bitmap, never per frame) and toned with the palette's bg. The toning alpha is the lowest value in [0.70, 0.92] at which every text box passes at its worst spot. It is found by measuring; this house photo needs 0.86 in light. On a room card the photo is sharp, with a band of `field` at 86 % over the lower 58 %. At the top of a room the photo is sharp (dimmed to 80 % brightness in dark). A legibility band of bg at 80 % in light and 84 % in dark sits behind the name, and a 40 dp disc in bg at 72 % sits behind the back arrow. Media artwork is shown only in the media sheet, in greyscale, printed onto the sheet.

**Contrast, computed.** `src/render.js` renders each screen at 2×, collects every visible text and icon box, re-renders with text and icons hidden, and measures the worst pixel inside each box (`src/contrast.py`). Thresholds: 4.5 : 1 for text, 3 : 1 for large text (≥ 24 dp) and icons. Boxes hidden under a scrim, a sheet or a lifted card are skipped, as is the 24 dp system gesture zone. Result: 0 failures in 32 checks: 24 screens and sheets, plus the 8 checked storyboard frames (`contrast-report.json`). Worst text is 4.60 : 1 (03, greeting over the toned photo); worst icon is 3.24 : 1 (a disabled card, dark). The two in-between frames of the transition are motion and are not checked.

## Shape, spacing, sizes

- **Grid:** 4 dp. Spacing scale 4, 8, 12, 16, 20, 24, 32, 40, 48, 64. Screen margin 20; gap between cards 12; between groups 32; card padding 16.
- **Cards** (412 dp phone): small 180 × 116, wide 372 × 116, large 372 × 244, in a two-column grid. Heights are minimums: content grows them.
- **Room card:** 324 × 216 on Home. The next card shows 56 dp. The row snaps to card starts. All rooms tile: 180 × ≥ 148.
- **Radii:** card 20, room card 28, sheet 28 (top), controls and buttons 16, chips 12, round buttons and switches full.
- **Strokes:** hairline 1 dp (`line`), edit outline 1.5 dp (ink at 40 %), focus and selection 2 dp.
- **Touch targets:** 48 dp minimum. 64 dp for the room light switch (a round button), the room light slider (64 high), the − and + of the climate sheet, the cover buttons, the lock hold, and play or pause (72).
- **Elevation:** none on cards and room cards. Shadow appears only where it means something: a card lifted in edit mode (0 / 14 / 28, 22 % warm black). Sheets separate by the scrim: light 32 %, dark 52 % of near black.
- **Details target** (conflict C2): only cards with further settings carry it (light with colour or white, cover, media). It is a visible 40 dp disc in a 48 dp target at the top right, with a sliders icon. The card body does one thing.

## Motion

- **Room transition** (14): one spring (stiffness 380, damping ratio 0.86, settles in about 400 ms) drives everything together:
  - the card's clip grows from its own rect, with corners 28 → 0;
  - the name travels from the card's lower left to the top and grows 26 → 40 sp;
  - the light switch travels, slightly ahead of the clip;
  - the backdrop shifts from Home's Paper to the room's colour;
  - Home recedes (0.94, fading out by 55 %);
  - the room light slider fades in after 50 %, and the groups after 55 %, rising 48 dp.
  The back gesture drives the same progress in reverse under the finger. The transition is interruptible and never blocks input. With "Remove animations" it becomes a 120 ms cross-fade.
- **Everything else is restrained.** State changes are colour changes over 150 ms. A pressed card scales to 0.97. The pending bar is the only moving element while waiting. Decoration never moves.
- **Haptics:**

| Interaction | Haptic |
|---|---|
| Switching (tap toggle) | Tick |
| Brightness drag | Ticks at 0 % and 100 % |
| Lock hold | Ticks at 1/3 and 2/3, a strong click at completion |
| Edit mode opening | Long-press click |
| Picking up a card | Light tick |

## Brightness

- A tap on a light card toggles it.
- A horizontal drag on the card sets brightness. It starts after 8 dp of horizontal slop and works from off: the lamp turns on at the finger's position. The accent fill follows the finger at once. Commands are throttled to one every 150 ms, with a final one on release (C10).
- A tap never jumps brightness.
- Room brightness lives only at the top of the room: the 64 dp slider next to the room light switch, which shows "1 of 3 on · 75%". Room cards carry only the switch.
- Light cards never sit in a sideways row: favourites are a wrapping grid (C3).

## Edit mode

- **Opening:** a long press (500 ms) anywhere opens it. The one exception is a lock card: there, pressing and holding is the lock's own gesture and progress starts at touch-down (C1). Edit mode is still one long press away anywhere else on the screen, a lock card's surroundings included.
- **What changes on screen:** the canvas stays. Cards get an outline and a grip; details buttons disappear. The main action "Done" (accent) sits top right.
- **Home** (11):
  - drag to move (the card lifts with a shadow, neighbours slide aside, a slot shows where it lands);
  - pinned favourites say "pinned";
  - weather can be hidden;
  - rooms reorder by drag;
  - edit bar: Add card, New room, Backdrop, Reset (overall, with confirmation).
- **Room** (12):
  - a tap on a card opens a docked tray with Size (Small, Wide, Large), Rename, Icon, Image, Pin and Hide;
  - hidden cards stay in place as outlined ghosts, so Show is in the same spot;
  - groups reorder by their grip;
  - the room header offers Rename and "Backdrop and accent". That sheet offers Automatic, From Home Assistant (the area picture) or Choose photo, the generated colour, the app-wide accent, and Reset for this room.
  - Rename, icon and image show their automatic value next to the choice (12-edit-card).
- **Changes:** every change is a stored layout change; reset drops them.

## Copy

Short, concrete, calm, and German as German: "8 Lichter an", "Terrassentür offen", "Heizt auf 21,0°", "Nicht erreichbar", "Keine Antwort". German uses decimal commas and "55 %" with a space; English uses "55%". The status line joins its parts with a middle dot when they fit on one line (≤ 22 characters at 100 %). Otherwise each part takes its own line, balanced. Each part is a 48 dp target. No exclamation marks, no marketing words. The only instructions are the lock's "Hold to unlock" and one note shown once at first start ("Set up from Home Assistant. Press and hold anywhere to change it."). That note is this direction's answer to C11.

## Limits and open points

- These are HTML mockups. The values above are the direction's proposal, not yet the `:design` tokens.
- 03 and 07 contain Unsplash photos (Unsplash licence), only inside the PNGs. Fonts, icons and photos are fetched to `/tmp/zuhause/` by `src/fetch-assets.sh` and never committed (`.gitignore`).
- The status bar icons in the mockups are drawn with Lucide. On a phone they belong to the system.
- Catalog cells marked "does not apply" are states that a type does not have. Examples: a sensor has no on or off; a door or window cannot be pressed.
- The "Weitere" room (15, unavailable) follows the layout-heuristics notes: three areas, with the rest grouped by room word. The final heuristics are decided elsewhere.

## Re-render

`bash src/fetch-assets.sh`, then `cd src && NODE_PATH=$(npm root -g) node render.js [filter]` (Playwright with the preinstalled Chromium, viewport 412 × 915, device scale 2).
