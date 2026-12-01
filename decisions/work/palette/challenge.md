# Challenge: palette algorithm, generated backdrops, legibility and blur

Written 2026-12-01 by a fresh agent that wrote none of the options. It argues against the favourite in `comparison.md` §1 and §8:
- option 2 as the base;
- option 1's solved overlay for the soft layer;
- Direction E's values;
- one sharp bitmap with a solved gradient scrim;
- E's generated field run through the soft-layer pipeline.

Inputs: brief §3.5 and §4–6, `option-1..3.md`, `comparison.md`, `jury-verdict.md` (colour, transition and spec sections), E's `direction.md` "Colour" and its render source `evidence/design/directions/e/src/lib/ui.js`.

Evidence is in `evidence/decisions/palette/challenge/`:
- `roomtop.py` and `room-top-report.json`. The render is `local/room-top-E-geometry.jpg`. It is git-ignored because it contains third-party photos.
- `banding.py`, `banding-report.json`, `banding-dark-x40.png` and `banding-light-x40.png`.
- `slots.py`. Its output is quoted in §4.

None of these files is committed; only this file is.

## 0. Verdict of the challenge

**Keep the base.** Keep OKLab k-means seeds, E's role table, a soft layer baked once and one HARDWARE sharp bitmap. The case against options 1 and 3 holds, and the challenge below strengthens it.

**Do not adopt the favourite as written.** Four of its specific rules are wrong. They must change before the specification is written:

1. **The room-top rule contradicts Direction E.** It also breaks the light theme. E puts the room title on its own tone ramp in the theme's ink. The favourite puts the title in a "text zone" with light text and a black scrim. In the light theme that paints a grey band across a light page (§1, render). This also means the comparison's room-top evidence was measured on a geometry that E does not have.
2. **"Dithered" at screen/8 does not dither the screen.** A ±½ LSB dither applied before an 8× bilinear upscale comes out as 8-pixel blotches. Against the ideal gradient they are slightly worse than no dither at all (§2, measured). The generated backdrop is the normal case and should not be baked at all: it is a two-stop gradient and should be drawn live with output-resolution dithering.
3. **The generated-hue collision rule repaints rooms.** A room that is hidden, emptied or deleted repaints another room in 64 % of nine-room homes (§4, simulated). The comparison held this flaw against option 3 but did not apply it to the favourite.
4. **The "no purple-blue" fix is applied to generated rooms only.** Photo seeds may still land at 260–330° (§5).

Three further gaps must be stated in the specification:
- light-to-ink polarity of the travelling name mid-transition (§3);
- solving before the HARDWARE copy (§6);
- the soft layer's solve, which never runs above E's floor (§7).

With these amendments the favourite is the right decision. No rejected option is better. Option 3's one measured advantage, the knee in dark room tops, disappears once the room top follows E's geometry (§1).

## 1. The room top: the favourite departs from E without saying so

**What E specifies and renders** (`ui.js` lines 111–118; `direction.md` "Backdrop images"; render e/07):
- The sharp image fills the top 360 dp.
- Inside that block, a tone ramp toward `wallTopA` (the wall tone at 76 % in light, 80 % in dark) runs from 28 % to 62 % of the height.
- The block is masked from 1 at 42 % down to 0 at 100 %. Below it lies the soft layer.
- The title block sits at 0.64–0.86 of 360 dp, which is below the end of the tone ramp. In e/07 the title baseline is at about 0.72.
- The title uses the theme's ink. Only the status-bar strip has a scrim (`bd-topscrim`, 72 dp, black 0.34 → 0).

**What the favourite says** (comparison §8 "Sharp image", §5.1, §9.2):
- "Image text is light in both themes."
- The room title block is a text zone with E's black gradient scrim, its alpha solved against the brightest sharp pixel.
- The prototype in §5.1 measured the "room top" as the raw sharp image at 0.64–0.86 with white text, without E's tone ramp and mask.

**Prototype** (`roomtop.py`). It reproduces E's layer stack exactly from `ui.js`, on six of the proposers' real photos, in light and dark. The seed is E's k-means rule.

| Photo | E, light: theme ink, worst | E, dark: theme ink, worst | Light, white text, no scrim | Favourite light: solved scrim α |
|---|---|---|---|---|
| living-brick | 9.21 | 10.01 | 1.38 | 0.47 |
| kitchen-white | 10.24 | 7.84 | 1.17 | 0.51 |
| hallway-dark | 8.82 | 8.46 | 1.23 | 0.50 |
| garden-lawn | 8.92 | 8.83 | 1.26 | 0.49 |
| bedroom-neutral | 9.50 | 8.50 | 1.23 | 0.50 |
| living-colourful | 10.16 | 7.81 | 1.16 | 0.51 |

**What this shows:**
- **E's geometry holds without any scrim.** The worst pixel of the title zone gives 7.8–10.2:1 for the theme ink in both themes. The tone ramp at the wall's 76–80 % does the work, even over sharp highlights.
- **The favourite's rule cannot hold in light theme without a ~0.5 black scrim.** In `local/room-top-E-geometry.jpg` (middle column), that scrim is a grey slab across a light, toned page on every photo. E's light rooms are tone on tone. The jury picked E for this calm, and the slab reads as a stock-Material header band.

**Consequences:**
- **Room top:**
  - The room title is *not* a sharp-image text zone. It is checked like any text on the soft layer: worst pixel of the composite (sharp × tone ramp × mask, over the soft layer) against the theme ink.
  - E's ramp start (28 %) and the 76 % / 80 % floors become the guarantee. A solve may raise the ramp's end alpha if a check ever fails. On these photos it never would: the minimum is 7.8.
- **Sharp-image text zones:**
  - Only two remain: the room card's bottom block and the status-bar strip.
  - "Light text in both themes" stays true for the room card only.
- **Comparison §5.1 and §9.2:**
  - The room-top rows and open point 2 (a knee for dark rooms with a lamp in the title zone) measure a geometry E does not have. Drop both.
  - Option 3's only measured advantage over a scrim was on room tops (living-brick, hallway-dark). Under E it does not arise. That strengthens the rejection of option 3.

## 2. Generated backdrop and dithering: the normal case should not be baked

**The favourite's text** (§1 and §8 "Generated backdrop"): "E's field at screen/8 … Dithered, then the same soft-layer path, palette and check." Its soft layer is "Dither ±½ LSB, then store as PNG per theme".

**The prototype** (`banding.py`) uses E's dark wash: L 0.275 → 0.215 at C ≈ 0.017, hue 105°, on a 1080 × 2400 screen. That wash spans only 15 green code values over the whole height. The prototype compares three paths:
- **A, the favourite:** bake at /8, add ±½ LSB dither, store 8-bit, upscale 8× bilinear, output 8-bit.
- **B:** a live gradient without dither.
- **C:** output-resolution dither.

An eye model (1 dp box filter) measures the error against the ideal gradient:

| Path | Dark: p99 error, LSB | Dark: RMS | Light: p99 | Light: RMS |
|---|---|---|---|---|
| A, bake /8 + dither | 0.66 | 0.26 | 0.66 | 0.26 |
| B, live, no dither | 0.47 | 0.27 | 0.48 | 0.28 |
| C, output-res dither | 0.13 | 0.045 | 0.13 | 0.046 |

`banding-dark-x40.png` shows the cause at 40× contrast:
- The /8 dither is spread into 8-px blobs, about 3 dp, by the bilinear upscale, and is then requantised.
- The output is low-frequency mottling on top of the same steps, not a dither.

On a dark OLED panel this is the "banding of dark soft layers" that comparison §9.4 leaves as a device check. The favourite's stated remedy does not fix it.

**Platform facts:**
- AOSP commit `eb5a3553` (9 Aug 2021) is titled "Do not turn on dithering by default". It reverts forced dithering because Skia then dithered bitmaps too and this cost frame time on some GPUs.
- Commit `b026f353` (7 Apr 2023, "Use SkSurfaceProps forcedither") forces dithering at surface level again. That is the Android 14 timeframe.
- So on API 29–33, output dithering cannot be assumed.
- `Paint.setDither` / `DITHER_FLAG`, from API 1, "affects how colors that are higher precision than the device are down-sampled".
- Whether Compose's own `Paint` sets this flag was not verified here.

**Amendment:**
- **The generated backdrop is not a bitmap.**
  - It is drawn live: one vertical gradient (wallTop → wallBottom, E's role table) through a native `Paint` with `isDither = true`.
  - This costs no bake, no PNG per room and theme, no prepare step at first sign-in for 30 rooms, and no memory.
  - The palette shift in the room transition becomes a plain OKLab lerp of the stops. The card face (E's 160° gradient) is already live.
  - Legibility is checked analytically in the `:design` sweep test at the two stops and at sampled midpoints, since an sRGB-space lerp can dip slightly below the darker stop. No per-room runtime check is needed.
  - If the device run shows the dither flag ignored on API 29–33: draw a pre-dithered strip, 64 px wide × screen height (≈ 0.6 MB ARGB), with `BitmapShader` set to REPEAT in x and CLAMP in y. It gives output-resolution dither on every API level.
- **The photo soft layer:**
  - It stays baked at /8.
  - It is drawn with the same dithering paint.
  - It does not claim a /8 dither as the fix.
  - Dark-layer banding stays on the "check on a real phone" list. It now has a concrete fallback: bake at /4 with the strip-noise trick.
- **Why this matters beyond banding:** brief 3.5 says the no-image case "is designed first". The favourite routes it through a photo pipeline built for the exception. Drawing it live also makes the first start finished at once (brief 5: "The first screen is never a spinner"), with no bake queue for every room.

## 3. The travelling name changes polarity in light theme

In light theme with a photo:
- the room card's name is light, on the card's scrim;
- the room title is the dark ink, on the tone ramp (§1).

During B's transition the name travels from one to the other while the backdrop under it changes from scrim to wall. A colour lerp from white to ink in the same movement must pass about 1:1 on some frame.

Neither the favourite nor any option specifies this. The comparison (§9.3) notes only that mid-motion legibility on the sharp image is unproven.

**A computable rule:**
- On each frame, the name takes whichever of white (T98) or ink (L 0.20) has the higher contrast against the composite under its glyph box. It is a hard switch, not a lerp.
- At the crossover, both colours give √((0.949 + 0.05) / (0.008 + 0.05)) ≈ 4.15:1. That clears the large-text 3:1 with margin on every frame. The name is ≥ 24 dp in E (`t-headline` / `t-display`).
- The meta line ("21.3° · 46 %") is small text and does not travel; it fades. The same applies to dark theme, but there no switch occurs.

The specification must state this rule, or state that motion frames are exempt and why. "Checked crossfades ≥ 4.59" (option 1) covers surfaces, not the name.

## 4. Generated hues: the collision rule repaints rooms

**Favourite:**
- 10 slots (E's 12 minus 285° and 315°).
- The key is the area id.
- On a collision, the room steps 3 slots, in area creation order, ties broken by id.

The key is right:
- HA's `area_registry.py` generates the id from the name at creation;
- `_async_update` keeps the id on rename (`dataclasses.replace(old, **new_values)`);
- pre-1.7 areas get `created_at` = epoch 0 (re-read today).

The collision set is the problem. `slots.py` simulates it: the room count, a random hash slot per room, and one random room removed.

| Rooms | P(removing one room repaints another room) |
|---|---|
| 5 | 0.24 |
| 9 | 0.64 |
| 14 | 0.75 |

**Why it matters:** "Removing" includes cases that happen in normal use:
- hiding a room in edit mode;
- a room dropping out because it lost its last controllable device (3.3);
- the user resetting.

A room that changes colour because a different room was hidden contradicts 3.1.4 ("can undo") and the calm 3.5 asks for. The comparison docked option 3 for "hue order repaints on removal" (C6) and did not apply the same test to the favourite.

**Amendment:**
- The collision set is **every area in the registry**, shown or not, empty or not, plus app-created rooms, in creation order.
- Hiding, emptying and filtering then never repaint anything.
- Only deleting an area in HA can repaint a later room. That is rare, and it is the user's own structural change.
- Persisting assigned hues was considered and rejected. It would store generated state, against 3.3 ("Only changes are stored").

## 5. "No purple-blue": one rule for all seeds, not a slot deletion

The favourite removes 285° and 315° from the generated slots, citing "no purple-blue gradients". But photo seeds are not constrained:
- k-means on a blue-hour garden or an LED-lit room can return a seed at 270–310°;
- the seed is then capped only at C 0.05;
- the result is a violet wall wash (wallTop → wallBottom is a gradient) and a violet room-card face.

The jury rejected C partly for drifting "towards lilac and blue".

**Amendment:** a single hue-dependent chroma cap, applied to every seed (generated and photo):
- C ≤ 0.05 outside 260–330°;
- tapering linearly to C ≤ 0.018 at 290–310°.

The generated slots can then stay E's 12, keeping E's step of 5, which is coprime with 12. Slots 285° and 315° are then held to C ≈ 0.023 and 0.026 (against 0.032 elsewhere), a greyed lilac and a greyed mauve, so no special slot table is needed. If the catalog look still reads as purple, steepen the taper rather than deleting slots.

The 0.018 value is a proposal: in light at L 0.90 it is about one JND of chroma over grey. The specification fixes it after a catalog look.

## 6. Smaller defects in the favourite's text

- **Solve before the HARDWARE copy.** `Bitmap.getPixels` throws `IllegalStateException` on `Config.HARDWARE` (Android reference, `Bitmap`). The order must be:
  1. decode `ALLOCATOR_SOFTWARE`;
  2. solve the card zone and the status-bar strip on that crop;
  3. `copy(HARDWARE)`;
  4. release the software bitmap.

  `getPixels` returns sRGB values even for Display P3 photos (same reference), so the solve needs no colour-space handling. The draw path is colour-managed by the platform.
- **The card-zone solve is nearly a constant.** Comparison §5.1 reports α 0.47–0.60 on every photo, because almost every text zone holds a near-white pixel. It is cheap and keeps "computed" literal, so keep it. But it is not a design lever, and the specification should not promise visible per-photo dimming differences.
- **Window-size changes.** The /8 soft layer is baked per screen size. Split-screen, display-size changes and foldables need a rebake or an aspect-cover draw of the stored bake. The specification should name which: an aspect-cover draw of the stored bake costs nothing.

## 7. The soft-layer solve never runs; say so

Across the comparison's 16 photo × theme runs, E's floor (0.76 → 0.82) was always above the solved α (0.55–0.66). The worst case under the floor was 6.27:1. So in rooms, `max(floor, α*)` is the floor.

That is acceptable as a guard: it makes the guarantee "computed" (3.5) rather than assumed. But the favourite's reasoning credits option 1's solved overlay for mechanism and look. The look is entirely E's fixed floor, and the solve is a safety net.

The real lever is the Home floor (0.60 → 0.70), where the solve can bind. The specification should test it there, with Home's blur of 22 dp and saturation 0.95.

There is a related scoring inconsistency in `comparison.md` §7. Option 1 lost a point on C1 for "milky taupe" dark photos in light theme. The favourite overlays the same mechanism at a higher alpha (0.76 instead of 0.40 or more) and scored 5. In my renders the seed-toned wall keeps it warm rather than grey (`local/room-top-E-geometry.jpg`, hallway-dark, light). So the look is acceptable, but the favourite's 93.5 is inflated by that point, and the comparison already admits the score is "not independent".

## 8. What the decision should read after the challenge

**Kept from the favourite:**
- OKLab k-means seed per E;
- E's role table with chroma cap and the sweep test;
- the soft layer at /8 with blur, saturation and E's overlay floor, plus the solve as a guard;
- one sharp bitmap with a solved gradient scrim on the room card;
- the status-bar strip solved for 3:1 icons;
- Oklab lerp in the transition;
- area-id key.

**Changed:**
1. **Room top in E's geometry:** the title is in the theme ink on E's tone ramp, checked against the composite. There is no title scrim and no knee (§1).
2. **Generated backdrop:** drawn live with a dithering paint, no bake. A pre-dithered 64-px strip is the fallback. The /8 dither claim is withdrawn (§2).
3. **Travelling name:** per-frame polarity by higher contrast, a hard switch, ≥ 4.15:1. The meta line fades (§3).
4. **Hue collisions:** resolved over all registry areas and app rooms, not over shown rooms (§4).
5. **Hues:** one hue-dependent chroma cap for all seeds, and E's 12 slots kept (§5).
6. **Prepare step:** solve before the HARDWARE copy. Name the window-resize behaviour (§6).

**Device checks** (unchanged, plus):
- Does the dither flag reach the screen on API 29–33 for the gradient and for the upscaled soft-layer bitmap?
- Is the polarity switch of the travelling name visible as a pop?

## Sources (read 2026-12-01)

- Direction E source: `evidence/design/directions/e/src/lib/ui.js` lines 75–118 (layers, alphas, mask, tone ramp, scrims); `direction.md` "Colour"; render `e/07-room-dark-photo.png`.
- Android reference, `Bitmap`: getPixel/getPixels return "non-premultiplied ARGB values in the sRGB color space" and throw `IllegalStateException` for `Config.HARDWARE`. https://developer.android.com/reference/android/graphics/Bitmap
- Android reference, `Paint.setDither` / `DITHER_FLAG`. https://developer.android.com/reference/android/graphics/Paint#setDither(boolean)
- AOSP frameworks/base `eb5a3553dcae07481b15b93dd7223e29611a36b4`, "Do not turn on dithering by default" (2021-08-09). https://android.googlesource.com/platform/frameworks/base/+/eb5a3553dcae07481b15b93dd7223e29611a36b4
- AOSP frameworks/base `b026f353bafc592e8d380edeb6c2da3de3374a51`, "Use SkSurfaceProps forcedither" (2023-04-07). https://android.googlesource.com/platform/frameworks/base/+/b026f353bafc592e8d380edeb6c2da3de3374a51
- Home Assistant core `homeassistant/helpers/area_registry.py` (dev): `id=self._generate_id(name)`, rename keeps the id, `created_at` epoch 0 for pre-1.7 areas. https://github.com/home-assistant/core/blob/dev/homeassistant/helpers/area_registry.py
- Photos: the proposers' freely licensed Wikimedia Commons downloads under `/tmp/zuhause/palette/photos/`, with licences in `licenses.txt` (CC BY, CC BY-SA, CC0, public domain). They are not committed.
