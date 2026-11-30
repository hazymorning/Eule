# Direction D: Picture book

## The idea

Every screen is a page of a picture book: a few very large pictures that a six-year-old understands without reading. A room is a photograph-sized card; without a photo it is a coloured field with the room's object drawn large (a sofa, a pot, a bed), so Living Room is "the pink one with the sofa" and Kitchen "the green one with the pot". A device is a big tile with its icon first and its name second. On and off are told by the whole surface: an off tile is a quiet near-white (near-charcoal in dark), an on tile is lit with the accent, like a lamp. In the dark theme lit tiles stay bright, so the home at night looks like a house with lights on. Text exists for the adult and for TalkBack, but nothing needs to be read: the number of lights on is a bulb and a digit, the temperature a thermometer and a number, an open door a door that is open.

The whole of Home fits on the first screen of a 412 × 915 dp phone: greeting, status line, four favourites, weather now and ahead, and the room row with the next room showing (01). Rooms open full screen (06); details are a sheet over the room (09, 10); edit mode steps the canvas back and puts handles on everything (11, 12).

## Type

**Atkinson Hyperlegible Next** (Braille Institute, Applied Design Works, Elliott Scott, Megan Eiswerth, Letters From Sweden), SIL Open Font License 1.1, variable weight 200–800, Latin and Latin Extended (German complete). Source: Google Fonts, `ofl/atkinsonhyperlegiblenext`. It was drawn for low-vision readers: every letter is distinct (l, I, 1; 0 and O, whose zero carries a slash), which is the right voice for "nothing needs reading, and what must be read cannot be misread". One family, these text styles (size / line height / weight / tracking, sp):

| style | use | values |
|---|---|---|
| display | room name in the room header | 36 / 40 / 700 / −0.4 |
| room | room name on a room card | 28 / 32 / 700 / −0.2 |
| title | headings, sheet titles, large card names | 22 / 28 / 700 / 0 |
| value-xl | values on wide and large cards, sheets | 56 / 60 / 700 / −1, tabular |
| value | values on small cards, weather now | 28 / 32 / 700 / −0.3, tabular |
| name | card names, chips, buttons | 17 / 22 / 600 / 0 |
| state | card state line | 16 / 20 / 500 / 0 |
| greeting | greeting, notices | 17 / 22 / 500 / 0 |
| body | sentences | 16 / 22 / 400 / 0 |
| label | group heads, small labels (the smallest text) | 14 / 20 / 600 / 0.1 |

No uppercase, no text under 14 sp. At large font sizes (from 130 %) cards and room cards grow, names take up to four lines instead of being cut, the weather row reflows into two lines and the status chips wrap (16).

## Icons

**Lucide** (`lucide-static` 1.84.0, ISC licence), outline set, 24-unit grid, round caps and joins. One stroke weight everywhere: every icon is drawn with a **2 dp line at every size** (`vector-effect: non-scaling-stroke` in the mockups; on Android each `icon_*` drawable is emitted per size with `strokeWidth = 2 × 24 / size`). So the 128 dp sofa in a room header and the 24 dp chevron share the same line. Sizes: 20, 24, 28, 32 (card), 48 / 96 (large card), 96 (room card), 128 (room header). Lucide was chosen over Tabler because it draws the household as objects (lamp-ceiling, lamp-floor, lamp-desk, blinds, heater, robot-vacuum, cloud-sun), which is what a child recognises. Home Assistant's `mdi:` icons are never shown.

## Colour

Everything is defined in OKLCH and converted in `src/palette.js`, so contrast is computed on the same numbers the screens use.

- **Seed.** Each room has a seed (hue, chroma). With an image it is quantised from the image (`src/seeds.py`: 48 × 48 downsample, k-means k = 6 in OKLab, best cluster by population × (0.02 + chroma), ignoring L < 0.15 and > 0.95). Without an image the hue comes from the room's kind (living 42, kitchen 120, dining 78, bedroom 222, kids 18, bath 192, office 100, garden 142), else from a hash of the name that skips hues 250–330 (no purple-blue). Home's own seed is a warm stone at chroma 0.018.
- **Tonal roles** (OKLCH lightness light / dark): backdrop top 0.925 / 0.255, backdrop bottom 0.885 / 0.205 (a calm vertical tone step, nothing else), room field 0.80 / 0.40, field icon 0.40 / 0.80, surface 0.985 / 0.315, surface pressed 0.935 / 0.37, surface sunken 0.955 / 0.27, outline 0.78 / 0.48, on-surface 0.23 / 0.97, on-surface variant 0.43 / 0.83, on-image variant 0.30 / 0.92.
- **Chroma caps** keep tones natural: backdrop ≤ 0.040, field ≤ 0.065 (× 0.72 for hues 160–260, which read more saturated), neutrals ≤ 0.012. Surfaces and neutrals take the room's hue, so each room's page is quietly its own colour.
- **One accent**, user-selectable from five (marigold default, coral, leaf, lagoon, sky; no purple-blue): container 0.885 / 0.80 fills every card that is on, open, running or playing; strong 0.80 / 0.72 draws the level band (brightness, position, volume), the room-light switch and the single main action of a screen (Done, Sign in, Add card). On-accent 0.24 / 0.21. Nothing else is ever in the accent.
- **Warning colour, fixed:** light `#b63328`, dark `#fda295` (also used on camera captions, which always sit on a dark scrim). It marks errors only. Unavailable is not a warning: it is a dashed outline and an unplug icon.
- **Legibility is computed**, not assumed. Token pairs (Home seed): on-surface on surface 16.2 / 11.9, variant on backdrop 5.7 / 10.6, on-accent on accent 8.7 / 7.0, field icon on field 4.9 / 4.9, warning on surface 5.7 / 6.6. On every rendered screen, `src/audit.py` compares every text run and icon with every backdrop pixel behind it (text and icons removed, elements covered by a sheet skipped) and the worst pixel decides: **0 elements below threshold across the 37 audited renders** (the storyboard composite and its two in-between frames are not audited) (`contrast.md`). The tone of an image backdrop is also computed: the blurred photo is toned with the palette's backdrop colours, starting at 50 % at the top and 66 % at the bottom and raised in steps of 4 points until the audit passes; for the garden photo the greeting measured 4.02, 4.46 and 4.86 : 1, so the tone is 58 % / 74 % (03).

## Backdrops

Without an image (the normal case, 01, 02, 06): a two-tone vertical step in the room's hue. With an image (03, 07): the image is sharp on the room card and at the top of the room (296 dp, with a 62–78 % bottom scrim for the name and a 60 % top scrim for the status bar); behind controls it is blurred 28 dp and toned as above. Blur is a static, pre-blurred bitmap per room (rendered once when the image is picked), so it costs no frame time.

## Shape and spacing

4 dp grid: 4, 8, 12, 16, 20, 24, 32, 40, 48, 64. Screen margin 16, card gap 12, card padding 16.

| element | size | radius |
|---|---|---|
| small card | 184 × 144 (grows with text) | 24 |
| wide card | 380 × 144 | 24 |
| large card | 380 × 300 | 24 |
| room card (Home) | 316 × 264, next card shows 68 dp | 32 |
| room tile (All rooms) | 184 × 212 | 28 |
| room header | full width × 296 | 0 |
| sheet | full width | 32 top |
| chips, buttons, sliders | pill | full |

Targets: 48 dp minimum (details button, back, chips, handles), 64 dp for whatever operates a card, the room light or a sheet (room-light switch, sliders 64–72 tall, steppers 80, play 96, lock hold control 72). Strokes: icons 2 dp, outlines 2 dp (dashed for unavailable and edit mode), selection and error 3 dp. Elevation: none. The only shadow is under a card while it is being dragged in edit mode, because it is then above the canvas. Scrim under sheets: on-surface tone 0.18 at 55 %.

## Cards

One tile, one action. Tap toggles (light, switch, media play/pause, cover open/close, generic on/off) or runs (scene, script); climate, sensor, detector and camera open their sheet. A light can also be dragged sideways on the card to set brightness (after an 8 dp slop, works from off, haptic ticks at 1 % and 100 %). A second target exists only where there is more to set (light colour and white, cover position, media volume): a visible 48 dp "…" disc in the top-right corner. Locks, garage doors and gates act on **press and hold only**, on their own 72 dp round control; the ring fills from touch-down and completes at 1.2 s (17). A long press anywhere else, the lock card included, opens edit mode.

States are drawn on every type (08-cards-6 to 10): rest; pressed (scale 0.96, surface one tone deeper); on (accent fill, level band); off (surface); disabled while offline or in edit mode (fill removed, 2 dp outline, a small accent dot keeps "on" visible); unavailable ("Not reachable", unplug icon, dashed outline, no actions); pending (the new state at once, plus a 4 dp sweep line at the bottom); error (back to the real state, 3 dp warning outline, "Didn’t respond" with an alert icon, for 6 s). Card types without commands say so in the sheet instead of inventing states.

## Motion

One spring drives the room transition: stiffness 380, damping ratio 0.9, settling in about 340 ms (14). Finger down sinks the room card to 97 % with a haptic tick; the card grows from where it is into the room header, the sofa moves to the header's corner and grows from 96 to 128 dp, the name travels and grows from 28 to 36 sp, Home fades and steps back to 95 %, the backdrop mixes from Home's palette to the room's in the same spring, and the room's cards rise 32 dp into place from 55 % progress. The back gesture drives the same spring backwards under the finger and can be released anywhere. Everything else only changes state: tiles flip colour in 120 ms with a haptic tick, nothing decorative moves. With "Remove animations" the transition is a 120 ms cross-fade and state changes are instant.

## Brightness

On a light card the brightness is the card itself: the lit card carries a stronger band whose width is the brightness, with the number large on wide and large cards. Drag sideways on the card to change it; tap to switch. At the top of a room, a 64 dp switch and a 64 dp brightness slider act on all the room's lights; on Home, the room card carries only the switch (no sideways drag inside the sideways room row). Colour and white live in the light sheet: whites as five named swatches (Candle, Warm, Soft, Neutral, Daylight, no Kelvin), colours as ten 64 dp swatches, brightness as a 72 dp slider (09).

## Edit mode

A long press anywhere opens it. The canvas steps back to 80 % so every card has room for its handles (60 dp in the canvas, 48 dp on screen): hide (eye) top-right, resize (diagonal arrows) bottom-right, drag anywhere to move; on Home, favourites carry a pin instead of hide (accent when pinned), the weather can be hidden, rooms have hide and rename. Tapping a card opens its edit sheet: name, icon (others of the same kind), size as three pictured choices, pin to Home, hide (12b). The bar on top holds Settings (the only way to reach it, so a child cannot sign out by accident), the title and Done, the one main action. The bottom bar holds Backdrop, Accent and Reset on Home (11, 11b); Add card, New group, New room and Reset in a room (12). Add card searches every control, auxiliary ones included, and says which already have a card (13).

## States

Reconnecting and offline replace the greeting with a calm line ("Reconnecting to Home Assistant", "No network. Showing the last known state."); the screen stays, cards keep the last known state and are disabled when offline (15a, 15b). A failed command shows on its card (15c). Unavailable devices stay where they are, marked and inert (15d, grown instance, German). An empty room offers one action (15e). First start shows the server found on the network by name and two choices (15f).

## Files

- Renders: `01`–`17` PNGs in this folder (412 × 915 dp at 2×; sheets of cards and the lock storyboard are full-length).
- Sources: `src/` (`palette.js` palette algorithm and contrast, `seeds.py` image quantisation, `icons.js`, `components.js`, `screens.js`, `screens-more.js`, `style.css` tokens and components, `render.js`, `audit.py`, `fetch-assets.sh` to fetch the font, icons and photos into `/tmp/zuhause` and re-render).
- Contrast results: `contrast.md`.
- Data: names, values and units from `evidence/ha-lab/fixtures/tidy` (Maple House) and `grown` (Haus Berger); media artwork and camera stills from the fixtures.
- Photos (rendered into 03, 07, never committed), Wikimedia Commons: "Cozy living room setting with a yellow sofa and a coffee table adorned with cups and a flower pot" (CC BY 2.0), "Cozy wooden cabin interior with kitchen" (CC BY 2.0), "Bed under skylight" (CC BY-SA 4.0), "Cottage garden at Boreham, Essex, England 1" (CC BY-SA 4.0).

## Open points

- The slashed zero of Atkinson Hyperlegible Next cannot be switched off in the Google Fonts build; it is kept as a legibility feature.
- Grown instance: with only three areas, every device that matches no area by name goes to "Weitere". The direction shows it as one room; splitting it is a self-setup question, not a design one.
- The lifted-card shadow is the one shadow in the system; if the critique rejects it, a 3 dp on-surface outline replaces it.
