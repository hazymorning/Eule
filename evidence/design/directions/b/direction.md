# Direction B: atmosphere first

## The idea

Every room is a place with its own light. Its backdrop, a photo or a generated "empty room in soft focus", fills the screen and carries the mood. It is sharp at the top of the room and on the room card, and soft and toned everywhere controls sit. Controls rest on opaque, toned surfaces taken from the room's own palette. Off, they sink a step into the room. On, they light up to a near-white "lit" surface, and the one accent marks the icon. So a glance across a room reads like a glance at the room itself: what is lit is light.

Nothing floats on glass. Surfaces are opaque and carry no blur or highlights. The room shows through the gaps, the top of the room and the generated backdrop. A card never shows the photo through it.

Home is the household's own backdrop. It has a calm header with the status line as its headline, then favourites, weather, and room cards that slide sideways. Each room card is a sharp window into that room.

## Type: Figtree

- Figtree, variable weight 300–900, by Erik Kennedy. SIL Open Font License 1.1, so it can be bundled in the APK. Source: npm `@fontsource-variable/figtree@5.3.0` (Google Fonts build v9), latin and latin-ext (ä ö ü ß, the narrow no-break space).
- Why: a warm geometric sans with open apertures and a single-storey g. It is clear at 14 sp and calm at 34 sp, and it has tabular figures for values.
- Text styles (sp / line height / weight / tracking):
  - display 34/40/620/−0.018em: room name
  - headline 26/32/600/−0.012em: status line, room card name
  - title 20/26/600: sheet titles, names on large cards
  - figure 30/34/520 and figureXL 56/60/480, tabular: temperatures, values
  - name 16/21/600: card names
  - body 16/22/430
  - section 15/20/620: group headings, in sentence case and never in capitals
  - label 14/19/520: state lines
  - greeting 16/22/520
- Nothing is smaller than 14 sp. Names clamp at two lines (one in favourites, where the room is shown above them) and end in an ellipsis.

## Icons: Lucide

- Lucide (`lucide-static@1.84.0`), ISC licence, used as vectors. It is one family at one stroke weight: **1.75 dp at every size** (20, 24, 28, 36 dp). The SVG stroke is scaled by 24 / size so the drawn line stays the same.
- It has the home vocabulary: lamp-ceiling, lamp-floor, lamp-desk, blinds, heater, thermometer, door-open, app-window, footprints, cctv, washing-machine. Home Assistant's mdi icons are never shown. Sparkle icons are not used.

## Colour

**Palette algorithm.** One key colour per backdrop gives every role, light and dark. Steps:

1. **Find the key colour.** For an image, the image is resampled to 64 × 64 and quantised by k-means (k = 6) in OKLab. The cluster with the largest population × (0.5 + chroma / 0.1) wins, so a large calm wall beats a small saturated cushion (`src/photo_palette.py`). For a generated backdrop, the room's name picks one of twelve natural hues: 20, 45, 65, 80, 95, 110, 128, 146, 165, 185, 205 and 225. The purple-blue band (250–330) is left out. A hue already used on this Home moves on five places, so neighbouring rooms differ. Seed chroma is 0.032, or 0.024 at hue 185 and above. "More" is a fixed neutral (h 70, c 0.010).
2. **Cap the chroma.** Key chroma is capped at 0.06. Neutrals (surfaces, text) are capped at 0.022.
3. **Assign roles.** Every role is a fixed OKLCH lightness per theme; only hue and chroma follow the backdrop. Contrast is therefore a property of the ramp, and the image only has to be tamed under text.

| role | L light | L dark | chroma |
|---|---|---|---|
| backdrop wall top / low | 0.935 / 0.895 | 0.300 / 0.235 | key × 0.7 / 1.0 |
| backdrop floor top / low (hue −8) | 0.850 / 0.805 | 0.185 / 0.140 | key × 1.15 / 1.2 |
| glow (daylight; light pool when the room's lights are on) | 0.975 | 0.370 | key × 0.55 |
| settle (toned layer under controls) | 0.932 | 0.178 | neutral |
| surface (off card) / pressed | 0.868 / 0.815 | 0.262 / 0.335 | neutral |
| sheet / sheet raised | 0.968 / 0.918 | 0.218 / 0.282 | neutral |
| lit (on card) / lit dim (rest of a level) / lit pressed | 0.992 / 0.958 / 0.935 | 0.940 / 0.872 / 0.860 | key × 0.3–0.45 |
| on-surface / variant | 0.215 / 0.400 | 0.955 / 0.800 | key × 0.25 / 0.35 |
| on-lit / variant (both themes) | 0.200 / 0.385 | 0.200 / 0.385 | key × 0.25 / 0.35 |
| scrim tone | 0.160 | 0.110 | key × 0.4 |

**Accent.** There is exactly one accent, chosen by the user from Moss (default, h 150), Teal (195), Fjord (245), Plum (345), Olive (118) and Graphite. It has one hue and two tones: L 0.50 on light surfaces (lit cards, light sheets) and L 0.80 on dark ones. It marks only active state (the icon of what is on, the on room-light button, a selected segment or swatch, a slider fill) and the single main action of a screen or sheet.

**Warning colours** are fixed and never derived: alert red OKLCH(0.44 0.15 27), or 0.79 / 0.115 on dark; caution amber OKLCH(0.585 0.125 70). No accent may sit within 25° of either at comparable chroma.

**Backdrops.**
- A generated backdrop is an empty room in soft focus: a wall above, a floor below a soft horizon, and daylight from one side. Hue, side and horizon are seeded from the room name. A 5 % grain avoids banding.
- Behind controls the backdrop settles under the settle tone: 55–62 % for generated backdrops, 60–80 % for photos, which are also blurred by 32 dp once and cached, so no blur runs per frame.
- On Home the photo is soft everywhere. In a room the top 300 dp is sharp, with a 120 dp ramp below it.

**Legibility is computed, not assumed.** The render harness does exactly what the app's palette step must do:

1. **Scrims are solved.** A scrim over a photo (room-card text, the room name, the status bar over a photo, a camera still) is rendered at 0 and at full strength. Then the lowest opacity is found at which every text run it serves meets its need plus 0.15 at the worst pixel.
   - Results: Living Room photo 0.60 and Kitchen photo 0.76 under white room-card text; the Bedroom header 0.42 and its status bar 0.50 in dark; camera stills 0.26–0.64.
2. **Every text run and essential icon is measured.** Each one in every render is checked against the rendered backdrop behind it (text hidden, minimum over all pixels in its box).
   - Results: 2,445 text runs and icons in 36 renders, **0 failures**. Worst normal text is 4.52:1, worst large text 3.20:1 (need 3), and worst essential icon 3.63:1.
   - The full numbers are in `src/contrast-report.json`; the method is in `src/contrast.py`.

## Shape and spacing

- **Grid.** Spacing is on a 4 dp grid: 4, 8, 12, 16, 20, 24, 28, 32, 40, 48, 64. Screen margin is 16 dp and the gap between cards 12 dp. There are 24–28 dp between groups and 10 dp from a heading to its cards.
- **Cards.**
  - Small 184 × 124 dp (two per row on a 412 dp phone), wide 380 × 124, large 380 × 260.
  - The whole card is the main touch target (at least 64 dp). The details-sheet button is a visible 36 dp disc inside a 48 dp target, top right, and only on cards that have a sheet.
- **Room card.** 304 × 320 dp, with 64 dp of the next card showing. The room-light button is a 56 dp disc in a 64 dp target. Tiles in All rooms are 184 × 200 dp.
- **Radii.** Cards 22 dp, room cards 30, sheets 32 (top), buttons fully round.
- **Strokes and outlines.** Icon stroke 1.75 dp; outlines 1.5 dp (unavailable, edit placeholders); error outline 2 dp in the alert colour.
- **Elevation.** None, except a card being dragged in edit mode (functional lift). Sheets are separated by a scrim, not a shadow.

## Card states

These states apply to every type and size (renders `08-cards-*`).

- **Off / rest:** the surface. The icon is in on-surface and the name in on-surface.
- **On:** the lit surface. A light or cover draws its level as lit against lit-dim, so 5 % still reads as on, and large cards show the level as a figure. The icon is in the accent.
- **Pressed:** one tone deeper and scaled to 0.97 within 90 ms.
- **Disabled** (no connection; last known state shown): no accent, the icon and name in the variant tone, and no sheet button.
- **Unavailable:** a sunken settle-tone surface with a 1.5 dp outline and "Unavailable" / "Nicht erreichbar"; it cannot be operated.
- **Pending:** the requested state is shown at once, with "Switching on…" and a 3 dp progress line.
- **Error:** the card is back in its real state and says why ("Didn't switch on") in the alert colour, with a 2 dp alert outline and a warning icon. A tap opens the reason and "Try again".
- **Not applicable:** sensor and detector cards take no commands, so they have no pending or error state.

## Brightness

- **Card:** a tap toggles. A horizontal drag after an 8 dp slop, horizontal-dominant, sets brightness and also works from off. The lit fill follows the finger at once. Commands are throttled during the drag with one final command on release.
- **Haptics:** a tick at every 10 % and at 1 % and 100 %.
- **No drag on room cards and no sideways row of light cards.** Room cards only switch (C3), and favourites are a wrapping grid.
- **Room light:** a 72 dp bar at the top of the room. A tap switches every light of the room in one command that lists them; a drag sets the brightness of all of them.
- **Light sheet:** brightness, named whites (Evening, Relax, Read, Focus, Day, never Kelvin), seven colour swatches and one hue strip. It shows only what the light can do.

## Lock

Hold only. The ring around the icon says "hold, don't tap".

- **A tap** shows "Hold to unlock" for 2 s with one tick.
- **A hold** fills the card with light and closes the ring from touch-down, with a tick at each quarter. Unlocking takes 1.5 s and locking 0.6 s. Letting go early runs it back in 200 ms.
- **At 100 %** the command is sent with a confirm haptic and the card is pending until Home Assistant reports the new state.
- **Edit mode:** a long press on the lock card operates the lock, so edit mode opens from a long press anywhere else (C1).

## Edit mode

- **Opening it:** a long press anywhere outside a lock card, with a long-press haptic. The backdrop dims by 12 % of the scrim tone and cards shrink to 0.965.
- **The header** becomes the screen's name ("Edit Home", "Edit room") and **Done**, the main action.
- **Every card shows its handles:** hide (eye-off) top right, and resize bottom right on room cards. Favourites also have a pin, which is accent-filled when pinned.
- **Moving and resizing:**
  - A drag anywhere on a card moves it, lifted with the only shadow in the app; its neighbours slide aside and a dashed placeholder marks where it lands.
  - Holding the resize handle previews the next size in an accent outline ("Wide") and applies it on release.
- **Hiding:** hidden cards stay in place as dashed ghosts with a show (eye) button, so hiding and showing happen in the same place.
- **Renaming and rearranging in a room:** the room name and group names carry a pencil; groups have a grip to reorder them. "Create group" sits at the end.
- **A tap on a card** opens its edit sheet: name, icon or image, size (Small / Wide / Large), pinned to favourites, hide.
- **The edit bar** has four actions:
  - Add card: search over every control, auxiliary ones included.
  - Backdrop: Automatic or Choose image (system photo picker).
  - Accent: six swatches, app-wide.
  - Reset: confirms first and lists the stored changes it removes, per room or for Home, the rest untouched.

## Motion

- **Room transition.** One spring (damping ratio 0.9, stiffness 200, about 380 ms to rest) drives everything together:
  - the card's bounds and its corner radius (30 → 0 dp)
  - the name's position and size (26 → 34 sp)
  - the palette, mixed role by role in OKLCH
  - the settling of the image (blur and tone fade in over 30–100 % of progress)
  - the room's controls, which fade in and rise 16 dp over the last 45 %
- **Behaviour.** Home recedes to 96 % and dims. While the name is still white it keeps its own computed scrim. The spring is interruptible and never blocks input. The back gesture drives the same progress in reverse under the finger.
- **Everything else:** state changes in 160 ms with cubic-bezier(0.2, 0, 0, 1); a toggle haptic on every switch; sheets on a spring (ratio 0.9, stiffness 500).
- **Remove animations:** a 150 ms cross-fade and no scaling. Decoration never moves.

## Copy

- Copy is short and concrete. English is British ("Favourites", "Colour"). German is written as German ("Guten Abend", "7 Lichter an · Terrassentür offen · 1 Fenster offen", "Nicht erreichbar", "Heizt auf 21,5°"), with a decimal comma and a narrow no-break space before % and °C.
- No exclamation marks and no marketing words. "Nuki Smart Lock 3.0 Pro" is the device's own name from the grown instance.

## Renders

| file | what |
|---|---|
| `01-home-light.png`, `02-home-dark.png` | Maple House, no images: generated backdrops |
| `03-home-photo.png`, `03b-home-photo-dark.png` | Home photo backdrop (soft, toned) and photo room cards (sharp, computed scrim) |
| `04-home-grown.png` | Haus Berger, German, untidy names, 4 rooms (no All rooms link) |
| `05-all-rooms.png` | All rooms grid by level, mixed photo and generated tiles |
| `06-room-light.png` | Living Room, generated backdrop |
| `07-room-dark-photo.png` | Bedroom, dark, photo backdrop |
| `08-cards-small-light/-dark`, `08-cards-wide-1-light`, `08-cards-wide-2-dark`, `08-cards-large-1-light`, `08-cards-large-2-dark`, `08-cards-large-3-light` | every card type × three sizes × eight states |
| `09-light-sheet.png` | brightness, whites, colour |
| `10-sheet-climate/-cover/-media.png` | details sheets |
| `11-edit-home`, `11b-edit-card`, `11c-edit-backdrop-accent`, `12-edit-room`, `12b-edit-room-reset` | edit mode: move, resize, hide, pin, rename, icon and image, backdrop, accent, reset |
| `13-add-card.png` | search over every control |
| `14-transition.png` | four frames of the room transition with palette shift |
| `15-states-*` | offline, reconnecting, error (card and sheet), unavailable (German), empty room, first start |
| `16-home-font-200.png` | Home at 200 % font size (linear scaling, the worst case below Android 14): favourites reflow to one column, the forecast to two days |
| `17-lock-hold.png`, `17b-lock-hold-sequence.png` | lock during and through a hold |

## How to rebuild

```
bash src/fetch-assets.sh   # Figtree, Lucide and the Unsplash photos into /tmp (never committed)
cd src && node build.mjs [filter]
```

- Data comes from `evidence/ha-lab/fixtures/{tidy,grown}` (`src/lib/data.mjs`). Tokens are in `src/lib/tokens.mjs`, the palette in `src/lib/color.mjs` and components in `src/lib/ui.mjs`.
- Photos are from Unsplash (Unsplash License; IDs in `fetch-assets.sh`). They appear only inside the PNGs. The tidy instance's own media art and camera stills come from the fixtures.

## Open points and limits

- **The status line wraps.** On Haus Berger it takes two lines at 100 %. The direction keeps every part rather than truncating it.
- **Disabled is subtle.** It is a drop of the accent plus variant tones on purpose, so a home without a connection still looks like the home; the notice says why.
- **Mid-transition frames.** The 200 ms frame shows controls half faded over the image, which is motion, not a resting state. Frame text is measured only where it is on top.
- **Scrims solved per render, not per device.** The computed scrims are solved per render at 2× from the drawn image. In the app the same solve runs once per backdrop and size class, on the cached blurred bitmap.
- **The 200 % render uses linear scaling.** Android 14+ scales large text non-linearly, so real devices show smaller headlines.
