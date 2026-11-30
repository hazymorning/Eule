# Direction C: light as material

## The idea

A card is lit by its device. When a light is on, its card glows in the light's own colour, and its brightness is a level of light inside the card: the lit part reaches as far across the card as the brightness goes, with a soft edge, and the rest of the card stays faintly lit. Dragging sideways moves that edge, so the gesture and the picture are the same thing. Everything else stays quiet: cards that are off are matte paper (light theme) or matte charcoal (dark theme), active non-light devices take a low-chroma accent surface, and nothing else glows. On Home a room card is lit from its room-light switch: the switch is the lamp, and its light pools into the card in the colour mix of the room's lights, so a glance at the room row shows where light is on (the Kids Room glows blue from its night light). Without any image the app is already finished: every room has a calm generated tonal backdrop whose hue comes from what kind of room it is.

## Renders

All in this folder, 412 x 915 CSS px at scale 2 (card sheets are full height). Data is from the fixtures: tidy "Maple House" (English) and grown "Haus Berger" (German), real names, values and units; time of day set to 19:40.

| file | what |
|---|---|
| 01-home-light, 02-home-dark | Home, tidy, generated backdrops only |
| 03-home-photo | Home backdrop image plus image room cards (Living Room, Kitchen) |
| 04-home-grown | Haus Berger, German UI, untidy names as Home Assistant has them |
| 05-all-rooms | All rooms grid (9 rooms) |
| 06-room-light | Living Room, light, generated backdrop |
| 07-room-dark-photo | Kitchen, dark, image backdrop: sharp at the top, blurred and toned below |
| 08-cards-01 … 11 | one sheet per card type: small, wide, large, then rest, pressed, on, off, disabled, unavailable, pending, error |
| 08-cards-12-dark | every card type on and off in dark |
| 09-light-sheet | light sheet over the room: brightness, white, colour |
| 10-sheet-climate / -cover / -media | the other details sheets |
| 11-edit-home, -backdrop, -reset | edit mode on Home; backdrop and accent; reset everything |
| 12-edit-room, -card | edit mode in a room (move, resize, hide, groups); card editor (rename, symbol, size, pin, hide, back to automatic) |
| 13-add-card | search over every control, auxiliary ones included |
| 14-transition | storyboard: room card grows into the room |
| 15-states-1 … 7 | reconnecting, offline, error after a failed command, unavailable (German), unavailable sheet, empty room, first start |
| 16-home-font-200 | Home at 200 % font size |
| 17-lock-hold | the lock card during press and hold |

`contrast.json` holds the measured contrast for every render (see Legibility).

## Type: Instrument Sans

- Licence: SIL Open Font License 1.1 (Google Fonts, `ofl/instrumentsans`, copyright 2022 The Instrument Sans Project Authors). Source: https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/METADATA.pb (read 2026-11-30). Bundled as the variable `InstrumentSans[wdth,wght].ttf`.
- Axes: weight 400–700, width 75–100. The width axis has a job: a card name longer than 15 characters (small card) or 30 (wide) is first set at width 85, then wraps to two lines, then truncates. "Under Cabinet Lights", "Nuki Smart Lock 3.0 Pro" and "Steckdose Weihnachtsbaum" stay whole.
- Figures are tabular wherever values change.

| style | size / line (sp) | weight | tracking |
|---|---|---|---|
| display (room title) | 34 / 40 | 600 | −0.4 |
| roomname (room card) | 26 / 32 | 600 | −0.3 |
| status (Home status line) | 22 / 28 | 600 | −0.2 |
| sheet (sheet title) | 22 / 28 | 600 | −0.2 |
| value-l | 44 / 48 | 500 | −0.8 |
| value | 28 / 32 | 500 | −0.4 |
| name (card name), button | 16 / 20 | 600 | 0 |
| body | 16 / 22 | 400 | 0 |
| section, greeting | 15 / 20 | 600 / 500 | 0.1 |
| state | 14 / 18 | 500 | 0.1 |
| caption (smallest) | 13 / 16 | 500 | 0.1 |

No uppercase labels. Font scale follows Android 14's non-linear curve (AOSP `FontScaleConverterFactory`, table for 2.0: 8→16, 10→20, 12→24, 14→26, 18→30, 20→34, 24→36, 30→38; https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/content/res/FontScaleConverterFactory.java). From 1.5 the favourites become one column of wide cards and the weather stacks (16-home-font-200).

## Icons: Tabler Icons (outline)

- Licence: MIT, © Paweł Kuna; npm `@tabler/icons` 3.54.0, https://tabler.io/icons.
- One stroke weight: 1.75 dp at every size (the SVG stroke is divided by the size, so a 20, 24 or 32 dp icon draws the same line). Sizes: 20 inline, 24 card, 28 large card and room light, 32 sheets and weather.
- Generated choice by card type and kind: light `bulb`, switch `plug` (`coffee`, `flame` by kind), climate `temperature`/`flame` when heating, cover `box-align-top` (Tabler has no window blind; this one reads as a blind half down), gate `fence`, media `device-speaker`/`device-tv`, scene `palette`, script `list-check`, door `door`/`door-enter`, window `window`, motion `walk`, water `droplet`, lock `lock`/`lock-open`, camera `device-cctv`, fan `propeller`, vacuum `vacuum-cleaner`, generic toggle `toggle-left`. Unavailable uses the `-off` variant where one exists. Home Assistant's `mdi:` icons are never shown; the area icon is read only to pick a room hue.

## Colour

All colour maths in OKLab/OKLCH (Ottosson 2020). Exactly one accent; everything else is derived.

**Generated backdrop (the normal case).** Each room gets one of ten natural hues: clay 48, ochre 72, sand 88, olive 112, sage 142, pine 172, lagoon 208, slate 242, heather 338, rose 14. The hue follows the kind of room when Home Assistant's area icon names one (sofa → clay, stove → olive, bed → heather, door → slate, teddy bear → lagoon, shower → pine, desk → sand, table → rose, garden → sage); otherwise a stable FNV hash of the RoomId picks it. Home uses "linen" (h 75, C 0.022). Seed chroma 0.045. The backdrop is a vertical tonal field (top tone to bottom tone) with one soft lighter pool at the top left, like daylight on a wall; it never moves.

**Image backdrop.** The image is downscaled to 64 x 64 and quantised with k-means (k 6, 12 iterations) in OKLab; the seed is the largest cluster with C ≥ 0.02. Behind controls the image is blurred (36 dp, computed once on a downscaled copy, never per frame) and toned with the palette's backdrop tones (light 52 % → 68 %, dark 70 % → 82 %). On a room card and at the top of a room it is sharp, under a dark scrim (0.70 → 0.60 over the top 34 %, 0.64 → 0.70 over the bottom 18 %) because white text must hold 4.5:1 over the brightest window.

**Chroma caps.** Backdrop 0.038 (0.026 for hues 190–300, which look more saturated), room card 0.042 (cool 0.028), neutrals 0.014, lit base 0.035 (dark 0.06), lit level 0.11.

**Tones (OKLCH L).**

| role | light | dark |
|---|---|---|
| backdrop top / bottom | 0.952 / 0.905 | 0.255 / 0.175 |
| card surface (off) | 0.982 | 0.30 |
| pressed / sunk | 0.948 / 0.935 | 0.355 / 0.235 |
| sheet | 0.985 | 0.27 |
| on-surface / secondary | 0.25 / 0.44 (0.36 over images) | 0.955 / 0.80 (0.86 over images) |
| outline / strong | 0.875 / 0.60 | 0.37 / 0.62 |
| room card top / bottom | 0.885 / 0.815 | 0.37 / 0.27 |
| accent / on-accent | 0.50 / 0.985 | 0.80 / 0.21 |
| accent surface / on it | 0.925 / 0.30 | 0.355 / 0.93 |
| lit base / lit level / ink | 0.962 / 0.885 / 0.25 | 0.76 / 0.875 / 0.20 |
| warning (fixed, h 28) | 0.46 on 0.935 | 0.78 on 0.33 |
| scrim | rgba(28,24,20,0.34) | rgba(0,0,0,0.50) |

**Light colour.** A light's colour comes from its state: colour temperature (Planckian fit) or hue/saturation; brightness-only lights glow as 3000 K. Its hue and chroma (× 0.3 base, × 0.7 level, capped) give the lit tones; ink is the same hue at L 0.25/0.20. Ink on lit tones measures 11.2–11.4 : 1 (light) and 8.4 : 1 (dark) for every light in the fixtures. In dark the lit card also casts a 28 dp glow of its colour: the one shadow in the app, and it is the state.

**Accent.** Default Moss (h 158, C 0.085); also Lagoon, Slate, Clay, Berry, Olive. It marks: an active non-light card (switch on, heating, playing, open, unlocked, running), the selected item in a picker, the hold ring of a lock, and the main action of a screen or sheet. A light's state is shown by its own light, never by the accent (reference study C4, option b).

**Legibility, computed.** `src/build.mjs` renders each screen, then renders it again with every text and icon transparent, and `src/contrast.py` compares each text run and essential icon (alpha-composited) with every backdrop pixel under it; the minimum is the worst spot. Result over all 38 checked renders: 1555 items, 0 below threshold. Lowest text 4.43 : 1 (large text over the image at the top of the Kitchen, threshold 3), next 4.67 : 1 (03-home-photo, over the toned image), lowest icon 3.25 : 1. Content under a sheet's scrim and disabled content are exempt.

## Shape and spacing

- 4 dp grid: 4, 8, 12, 16, 20, 24, 32, 40, 48, 64. Screen margin 16, card gap 12, group gap 24 (8 + a 48 dp section row).
- Cards: two columns of 184 dp on the 412 dp phone. Small 184 x 112, wide 380 x 112, large 380 x 236. Padding 16. Radius 24. Cards grow in height for longer text, never truncate a value.
- Room card 316 x 256, radius 32; the next card shows 68 dp. All-rooms grid 184 x 168. Room light (top of a room) 380 x 88, radius 24. Sheets radius 32 at the top, grabber 36 x 4.
- The room-light switch is an outline ring (1.5 dp) when the room is dark and a filled disc in the light's strongest tone when lit.
- Light theme cards at rest carry a 1 dp hairline (outline); nothing else has a border except the unavailable card (1.5 dp dashed, inset 6 dp) and the error card (2 dp warning colour).
- Touch targets: 48 minimum; 64 for whatever operates a card, the room light and sheets: room-light switch 64, lock disc 56 visible in a 64 target, sheet buttons 64, swatches 56 in 64. The details-sheet target on a card is a visible 32 dp ring in a 48 dp target at the top right; it exists only where a tap does something else (light, cover, media).

## Motion

- Room transition (14): the card's bounds grow to the screen on a spring (damping ratio 0.9, stiffness 380, about 380 ms to settle). Home fades out over progress 0–0.4 and scales to 0.94; the palette crossfades from the card's to the room's over 0–0.6; the name rides with the card's corner and grows 26 → 34 sp; the room's content fades in and rises 24 dp over 0.55–1. Predictive back drives the same progress under the finger and reverses it; input is never blocked. With "Remove animations" it is a 150 ms crossfade.
- A card press scales to 0.97 in 90 ms. State changes cross-fade surfaces in 150 ms; the level of light follows the finger with no easing. Nothing decorative moves.
- Haptics: tick on every switch, at 0 % and 100 % of a drag, on touch-down of a lock hold; a strong tick when the hold completes.

## Brightness

Tap toggles a light card. A horizontal drag on it (after an 8 dp slop, so vertical scrolling wins otherwise) sets brightness and moves the level edge with the finger; from off it starts at 1 %. Commands are throttled to one per 150 ms during the drag, plus one on release. The room light at the top of a room works the same way for all of the room's lights together (one command listing every light). A light card never sits in a sideways row; favourites wrap. Colour and white are in the light sheet: five named whites (Candle 2200, Warm 2700, Soft 3500, Neutral 4300, Daylight 6500 K, clipped to the light's range), ten colours for colour lights, both shown at the chroma the card will show.

## Lock

Only a hold on the lock's own disc operates it: the accent ring fills from touch-down over 1.2 s, the card says "Keep holding", completion gives a strong tick and sends the command. Released early, the ring runs back in 200 ms and nothing is sent. A tap anywhere on the card shows "Hold to unlock" for 2 s. A long press elsewhere on the card opens edit mode (reference study C1). When the door is open, locking is disabled and the card says "Close the door first".

## Edit mode

- A long press anywhere (500 ms) opens it; "Done" (the main action) closes it. There is no other editing place.
- On cards: a hide control at the top right and a resize control at the bottom right, both 40 dp discs in 48 dp targets; the live value moves out of the way. A drag anywhere on the card moves it; neighbours slide aside and a dashed slot shows where it lands; the lifted card has the only drag shadow. Resize cycles small → wide → large. Hidden cards stay in place as a 42 % ghost with a show control, so hide and show happen in the same place. Pinned favourites carry a small accent pin after the name.
- A tap on a card opens the card editor: name (with the automatic name underneath), symbol, size, pin, hide, back to automatic.
- On Home the room row turns into a vertical list (drag handle, backdrop thumbnail with a dot if lights are on, level name, hide). Group titles in a room get a handle, rename and hide. A tool bar holds Add card, New room / New group, Backdrop (with the accent), Reset, and on Home Settings, which is the only way to Settings.
- Reset asks once, says how many changes go and that nothing changes in Home Assistant, and uses the fixed warning colour.

## Copy

Short and calm, no exclamation marks: "All quiet", "4 lights on", "Patio door open", "No response · still off", "Connection to Maple House lost. Reconnecting.", "No network. This is the state from 19:32.", "Hold to unlock". German is written as German: "Terrassentür und 1 Fenster offen", "Heizt auf 21,5 °C", "Keine Antwort · noch aus", "Zum Aufschließen halten", "Nicht erreichbar". Numbers: "21.3 °C" / "21,3 °C", "75%" / "75 %", target temperatures without ".0".

## Open points and deviations

- Status line: openings are merged into one part when there is more than one ("Terrassentür und 1 Fenster offen"); lights are counted per light card, so a Home Assistant light group counts once.
- Wohnzimmer (grown) has no temperature sensor; the card shows the thermostat's current temperature. That goes beyond reference study C7 (sensor only) and needs a decision.
- The grown "Weitere" room collects 41 devices; this direction does not invent rooms from names when areas exist (brief 3.3).
- Scene and script share one card type; scripts are labelled "Routine" / "Ablauf".
- Tabler has no window-blind icon; `box-align-top` stands in.

## Rebuilding

`node src/build.mjs [filter]` renders everything with the preinstalled Playwright/Chromium and updates `contrast.json`. It reads, from outside the repository: the font from `/tmp/zuhause/design-c/fonts/` (Google Fonts CSS2 API), Tabler SVGs from `/tmp/zuhause/design-c/pkgs/tabler-icons-3.54.0/` (`npm pack @tabler/icons@3.54.0`), and photos from `/tmp/zuhause/photos/c/`. Photos are Wikimedia Commons, CC BY 2.0, by Shixart1985 ("Modern living room with stylish furniture and a view of the outdoors…", "Modern kitchen and dining area in a simple home setting…", "Cozy cabin living room with wooden interior", "Stylish living room features a comfortable gray sofa…"); they appear only inside the PNGs and are never committed. Camera stills and album art are the fixtures' own images.
