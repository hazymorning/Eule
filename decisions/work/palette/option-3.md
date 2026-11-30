# Palette option 3: tone-bounded backdrops (legibility by construction)

Proposer 3 of 3, written 2026-11-30. Angle: the best result for the user against the brief's principles and quality bar, even at higher complexity.
Seed: start from the legibility guarantee and derive the backdrop treatment and the palette from it.
Evidence: `evidence/decisions/palette/option-3/` (committed: generated-backdrop renders, logs, prototype code, sources). Renders of the downloaded photos are in `evidence/design/reference/palette-option-3/`, which is git-ignored because it holds third-party photos.

## 0. Summary

- **One axis for lightness and legibility.** A colour's *tone* is CIE L* of its WCAG relative luminance Y. Contrast ratio is a function of Y alone, so a bound on tone is a bound on contrast. Every image operation in this option keeps Y exact: it scales linear RGB, or mixes with a colour of the same Y. So the treatment can set an exact tone ceiling or floor wherever text sits, and the guarantee holds *by construction*. A luminance map of the finished bitmap then checks it, as the brief asks ("computed ... at its worst spot").
- **Hue and chroma come from OKLab/OKLCH.** It is the space Compose already uses to animate and lerp colours. Quantisation is weighted k-means in OKLab on the blurred image, and tonal ramps are OKLCH hue + chroma at an exact tone. Chroma is capped per role and tapered toward white and black.
- **Three layers, all precomputed bitmaps, so blur costs nothing per frame on minSdk 29.**
  - The *soft* layer is blurred at 1/4 scale in linear light and tone-mapped into a theme *tone band*.
  - The *room card* image and the *top of the room* stay sharp. In their text zone a graduated gain plus a highlight knee (or, for dark text, a haze plus a shadow knee) is baked into the pixels.
  - Text polarity (light or dark) is chosen per zone by least change.
  - Nothing is blurred live; no `RenderEffect` (API 31+) and no offscreen layers.
- **The generated backdrop goes through the same pipeline.** A calm, one-hue field "lit from one side" is built at analysis scale and treated like a photo. Its hue comes from a curated natural set: no purple, magenta or neon. Hues are assigned in room creation order, so neighbours differ and a new room never repaints an old one.
- **Prototype:** Python, on 9 freely licensed photos (interiors, gardens, black-and-white, snow, a dark busy room) and 8 generated rooms, light and dark. Every text, large-text and icon rectangle was measured on the composite at its worst pixel: **374 rectangles, 0 below their ratio** (lowest 4.59:1 where 4.5 is required, lowest 4.68:1 where 3 is required). A JVM timing of the per-pixel work is in section 10.

## 1. The principle: tone is the contract

```
Y      = WCAG relative luminance of the sRGB colour (0.04045 threshold, Rec. 709 weights)
tone   = L*(Y) = 116·cbrt(Y) − 16   (Y > 216/24389), else Y·24389/27
ratio  = (Y_hi + 0.05) / (Y_lo + 0.05)
```

- Two colours' contrast depends only on their two tones. Material's HCT uses the same tone axis for the same reason: "A difference of 40 in HCT tone guarantees a contrast ratio >= 3.0, and a difference of 50 ... >= 4.5" (`Hct.java`). Hue and chroma are free once the tones are fixed.
- **Fixed role tones per theme.** Surfaces, text on surfaces, accent and warning have fixed tones per theme (table in 5). Only their hue and chroma change per room. Every surface pair is therefore room-independent and proven once by a unit test over all hues, not per room.
- **Bounded backdrop zones.** Wherever text sits directly on a backdrop, the treatment bounds the tone of every pixel under it:
  - Light text: tone ≤ `bound`, where `bound = L*((Y_text + 0.05)/(ratio + margin) − 0.05)`.
  - Dark text: tone ≥ `bound`, where `bound = L*((ratio + margin)(Y_text + 0.05) − 0.05)`.
  - With text at tone 96 (light) or 12 (dark), ratio 4.5 and margin 0.15, the bounds are 46 and 57.
- **Luminance-exact colour operations** (each keeps Y of the pixel exactly):
  - Scale linear RGB by `Y'/Y`. Chromaticity is kept, so the sky stays the same blue, just darker.
  - Mix toward grey of the same Y. This is the gamut and chroma cap.
  - Mix with a room-neutral colour scaled to the same Y. This is the toning.
  - Haze toward white with `s = (Y' − Y)/(1 − Y)`. This is the lift for dark text, and it is exact even for black.

## 2. Data flow

```
backdrop source ──► crop (screen aspect, card aspect) ──► decode (ImageDecoder, sRGB, target size)
  photo picker crop / area picture /original / generated field
        │
        ├─► analysis image (1/4 screen) ─► blur in linear light (3 box passes ≈ Gaussian σ 22 dp)
        │        ├─► quantise in OKLab (k-means k=6) ─► SourceColour(hue, chroma) ─► neutral ramp, room ramp
        │        └─► per theme: tone map into ToneBand (luminance exact, chroma cap, toning) ─► soft layer
        │                 └─► LuminanceMap(soft) ─► onBackdrop roles at the worst spot (variant at softest passing tone)
        ├─► room card crop (card px) ─► per theme: polarity by least change ─► gain+knee or haze+knee in TextZone ─► room card layer
        └─► room top crop (screen px, top zone) ─► per theme: same ─► room top layer (alpha fade baked in)
                  each sharp layer ─► LuminanceMap ─► verify every TextZone at its worst cell; else fall back (section 8)
        ──► BackdropLook(light), BackdropLook(dark): Palette + 3 bitmaps + polarities + status-bar appearance
        ──► BackdropStore cache on disk (bitmaps + backdrop_looks.json with a 9×20 soft preview)
```

Inputs per run:
- the source;
- the room's `SourceColour`, or the generated hue;
- screen size in px and density;
- the text zones, computed from layout tokens × font scale (section 7).

Outputs per theme: a `Palette` and three bitmaps. Recomputation triggers:
- a new source (both themes are always prepared together);
- a font-scale or screen-size change: the zones change, and only the two sharp layers are redone;
- a new algorithm version, which is part of the cache key.

## 3. Colour space and math

- **OKLab:** the linear sRGB ↔ OKLab matrices are Ottosson's 2021-01-25 set, used verbatim from https://bottosson.github.io/posts/oklab/. OKLCH is polar OKLab (CSS Color 4 sample code).
- **Why OKLab:**
  - Compose interpolates `lerp(Color, Color, f)` and `animateColorAsState` (`Color.VectorConverter`) in `ColorSpaces.Oklab` (AndroidX source, `Color.kt` and `ColorVectorConverter.kt`). The palette shift of the room transition therefore runs in the same space the palette is built in.
  - OKLab keeps blue hue constant as lightness changes. CIELAB bends blue toward purple, which is the brief's banned look.
  - CAM16 (HCT) would also work, but its solver is several hundred lines (`HctSolver` in MCU). The per-pixel work here needs a cheap forward transform: three `cbrt` per pixel.
- **Tone-exact colour** (`TonalRamp.colour(tone)`):
  - For hue h and chroma c, bisect OKLab L (24 steps on Float) until `Y(L, a, b)` equals `Y(tone)`. Y rises monotonically with L for fixed a and b inside the gamut.
  - If the result leaves the sRGB gamut, bisect chroma down (16 steps) and keep Y exact. This is the CSS Color 4 idea: reduce chroma in OKLCh, keep lightness.
  - The result is a Compose `Color` in sRGB.
  - Cost: about 1 µs per colour. A palette has about 20 roles; ramps are evaluated, not stored.
- **Chroma taper by tone:** chroma × 1 for tones 25..80, falling linearly to × 0.45 at tone 100 and × 0.6 at tone 0. Without it a warm hue (OKLCH 50) at tone 98 reads pink; this was seen in the prototype on the Christmas room and fixed by the taper.

## 4. Quantisation and the room colour

1. **Analysis image:** the screen crop decoded at 1/4 of the screen's pixel size (336 × 748 on a 1344 × 2992 phone). It comes from `ImageDecoder.setTargetSize`, done by the decoder, and is converted to linear float.
2. **Blur first:** σ = 22 dp (5.5 px at 1/4 scale), three box passes per axis, in linear light. Small saturated objects (a red cushion, a yellow canister) then stop dominating. The palette describes what the user actually sees behind the controls, the atmosphere.
3. **Weighted k-means in OKLab:**
   - k = 6 and 12 iterations.
   - Weights are 1, and 1.5 in the top 35 % of the screen, where the header sits.
   - Initialisation is deterministic maximin from the weighted mean, so the same image always gives the same palette.
   - MCU seeds its k-means with a Wu quantiser (`QuantizerCelebi.java`). That is a valid alternative; maximin is about 20 lines.
4. **Score:** clusters with share ≥ 5 %, OKLCH C ≥ 0.012 and 0.20 ≤ L ≤ 0.95 score `share^0.6 · min(C, 0.10)^0.7`, and the best wins.
   - Muted images fall back to the biggest cluster with share ≥ 10 % and C ≥ 0.004. The blue-grey kitchen (C 0.007) otherwise came out grey, because averaging blue against warm cancelled out.
   - With no such cluster (a black-and-white photo) the palette is truly neutral: C = 0, hue irrelevant.
5. **Caps:**
   - neutral chroma = clamp(0.25 · C_src, 0.004, 0.016);
   - room chroma = min(C_src, 0.065), and 0.040 for OKLCH hues 250..330, so blue-violet cannot drift purple;
   - pixels of the soft layer are capped at C ≤ 0.026 (light) and 0.032 (dark), × taper.

Prototype results (`photo-checks.log`). Polarity is card/top, light theme then dark; gain is card/top in Y.

| Photo | hue | C src | C neutral | C room | light: polarity, gain | dark: polarity, gain | variant tone L/D | lowest ratio (req 3 / req 4.5) |
|---|---|---|---|---|---|---|---|---|
| p01 black-and-white living room | – | 0.000 | 0.000 | 0.000 | light/dark, 0.12/0.71 | light/light, 0.17/0.22 | 35 / 78 | 5.54 / 4.79 |
| p02 white kitchen, spots | 65 | 0.045 | 0.011 | 0.045 | light/light, 0.21/0.27 | light/light, 0.30/0.38 | 37 / 78.5 | 4.70 / 4.67 |
| p03 cabin kitchen, fireplace | 61 | 0.056 | 0.014 | 0.056 | light/light, 0.54/0.23 | light/light, 0.77/0.33 | 37 / 79 | 4.82 / 5.09 |
| p04 bedroom, bright window | 59 | 0.046 | 0.011 | 0.046 | light/light, 0.28/0.41 | light/light, 0.39/0.58 | 35 / 78 | 4.68 / 4.81 |
| p05 garden, white sky on top | 104 | 0.044 | 0.011 | 0.044 | light/dark, 0.12/0.66 | light/dark, 0.17/0.65 | 37 / 78.5 | 5.69 / 5.22 |
| p07 blossom and forsythia | 85 | 0.093 | 0.016 | 0.065 (capped) | light/light, 0.20/0.13 | light/light, 0.28/0.19 | 34 / 78 | 4.79 / 4.82 |
| p08 blue-grey kitchen, busy | 236 | 0.007 | 0.004 | 0.007 | light/light, 0.13/0.37 | light/light, 0.19/0.54 | 36 / 78.5 | 4.73 / 5.37 |
| p09 Christmas room, dark, busy | 50 | 0.067 | 0.016 | 0.065 (capped) | light/light, 0.17/0.34 | light/light, 0.24/0.48 | 34 / 78 | 4.96 / 5.74 |
| p10 snowy garden | 275 | 0.014 | 0.004 | 0.014 | light/dark, 0.25/0.72 | light/dark, 0.36/0.69 | 36 / 78.5 | 5.35 / 5.34 |

## 5. Palette roles

Fixed tones per theme. The hue is the room's; the chroma is the neutral chroma × taper unless stated. Contrast is computed on Y; the ratios below are exact for any hue because the tones are exact (recomputed with `colour.py`).

| Role | Light tone | Dark tone | Proven pair (min ratio over all hues and chroma ≤ cap) |
|---|---|---|---|
| `surface` (card at rest) | 98 | 23 | – |
| `surfaceVariant` | 94 | 28 | – |
| `onSurface` | 13 | 94 | vs surface: 15.2 / 10.3 |
| `onSurfaceVariant` | 38 | 74 | vs surface: 6.6 / 5.9 |
| `outline` (essential edges) | 56 | 56 | vs surface: 3.5 / 3.3 |
| `onBackdrop` (text on soft layer) | 12 | 95 | vs soft band edge: ≥ 9.1 (light, band ≥ 78), ≥ 11.6 (dark, band ≤ 20) |
| `onBackdropVariant` (secondary text on soft layer) | solved: softest tone with ≥ 4.6:1 at the measured worst spot, at most 30 tones from `onBackdrop` (34..37 light, 78..79 dark in the prototype) | same | measured |
| `onRoomCard`, `onRoomTop` | 12 or 96 by the zone's polarity | 12 or 96 | bounded by the knee (section 7) |
| `scrim` (fallback only) | 98 | 7 | – |
| `accent` | user hue, tone 40, chroma ≤ 0.13 | tone 76 | vs surface 6.1 / 6.2; `onAccent` (tone 98 / 10) vs accent 6.1 / 9.0 |
| `warning`, `onWarning` | fixed hue 28, tone 44, C 0.14; on 98 | tone 72, C 0.12; on 10 | vs surface 5.3 / 5.5; `onWarning` vs warning 5.3 / 7.9 |

- **Exactly one accent.** The accent is not derived from the backdrop. The user picks its hue from a short curated set (the specification fixes the set); its tone is fixed per theme. It is the same colour in every room.
- **Warnings are fixed.** They are not derived, and they are never the accent.
- **Accent on an image is an open point for the specification.** If the accent sits directly on a backdrop zone, it needs 3:1 against that zone's worst spot, which tone 40 cannot give over a light-text zone (bound 46). The rule proposed here:
  - The accent appears only on surfaces, or inside a control whose plate is the zone's text colour.
  - accent T40 vs onRoomTop T96 is 5.9:1; for dark-text zones the plate must be T96 (accent T40 vs T12 is only 2.5:1).
  - The token check gets these pairs as unit-test rows.
- **Status bar:** `WindowInsetsControllerCompat.setAppearanceLightStatusBars(...)` is set from the zone under it. The top of the room's polarity decides it while the room top is on screen; the theme decides it once the room top has scrolled away.

## 6. The soft layer (behind controls)

- **Blur:** three box passes per axis, which approximates a Gaussian (σ 22 dp), in linear light at 1/4 scale, edges clamped. This is the analysis image from 4, reused.
- **Tone band per theme** (lo, hi, aim): light (78, 93, 87), dark (6, 20, 13).
  - The band keeps the image recessive. In light theme it sits below the surface (98); in dark theme below the surface (23), so cards separate by tone alone (the brief: "no shadow without function").
  - With dark the first prototype pass used (7, 24) and surface 19. Cards then sank into bright parts of the backdrop, seen on the garden photo, and were fixed.
- **Tone map:** `u = aim + k·(t − median)`, with `k = min(0.55, (hi − lo − 2·3)/(p98 − p2))`.
  - A tanh knee 3 tones wide keeps every value strictly inside [lo, hi].
  - The image keeps up to 55 % of its own tonal contrast. Highlights and shadows roll off softly instead of clipping.
- **Colour:** scale linear RGB by Y'/Y. Mix toward grey of the same Y where out of gamut or over the chroma cap. Then mix 30 % with the room neutral (neutral chroma × 1.6 at the band's aim tone) scaled to each pixel's Y. That is the "toned" of the brief.
- **Dither:** ±0.75 code-value triangular noise is baked into the 8-bit soft bitmap, so the 4× bilinear upscale does not band.
  - WCAG Note 4: "For colors that are dithered at the source, the average values of the colors that are dithered should be used". The bound is on the undithered values, and the margin covers ±1 code value.
  - The prototype added the noise at display resolution. Whether noise at 1/4 scale is as effective must be checked in the render harness (open point).
- **On-backdrop roles from the treated image (the seed):**
  - `onBackdrop` keeps its designed tone (12/95).
  - `onBackdropVariant` and `onBackdropIcon` take the softest tone that still gives ≥ 4.6:1 (or 3.1:1) against the worst pixel of the whole soft layer. The whole screen is the scroll band: group titles can scroll anywhere.
  - So the secondary text is as quiet as this backdrop allows and never quieter.

## 7. The sharp layers: room card and top of the room

The brief: "sharp only on the room card and at the top of the room". These layers are not blurred. Text sits on them, so they are treated only in their **text zone**:

- **Room card:** the zone is the lower part that holds name, room temperature, lights-on count and the room-light switch. It is computed from the card's text-style tokens × font scale + padding (in the prototype 0.71·H to the bottom, feathered from 0.56·H).
- **Top of the room:** from the top edge, under the status bar, to the bottom of the room light row (in the prototype 0..204 dp, feathered to 236 dp). The layer's own alpha fades from 200 to 270 dp into the soft layer; the fade is baked into the bitmap's alpha.
- **Scrolling:** the top of the room scrolls away with the header. It is part of the room's scrolling column, drawn as an image, while the soft layer stays fixed. Group titles therefore never sit on the sharp layer, and no mixed state exists while scrolling.

Treatment for light text (most photos):
1. **Gain:** `g = min(1, Y(bound − 10) / Y_p95(zone))`, a graduated darkening like an ND filter. Chromaticity is kept, so the photo stays itself.
2. **Knee:** above tone `bound − 10`, a tanh knee rolls off so that no pixel exceeds `bound`. Even a lamp or a window cannot break the bound.
3. Outside the zone the change fades out over the feather.

Treatment for dark text (bright skies, snow): the mirror on darkness (1 − Y). The lift is a haze toward white per pixel, exact in Y and also for black pixels. The first prototype pass scaled RGB there; black stayed black, and 4 rectangles failed until it was changed.

- **Polarity per zone by least change:** cost = mean |tone change| in the zone. Light text wins unless dark text costs at least 10 tones less: the haze looks foggy on a card (seen on the garden card).
  - The card and the top of the room choose independently. The name travels from card to room and changes colour in the same movement as the palette shift.
  - In the prototype every card chose light text. At the top of the room the garden and snow photos chose dark text in both themes, and the black-and-white photo did so in light theme only. Every other photo chose light text everywhere.
- **Night gain:** in dark theme, sharp layers are first dimmed (Y × 0.7) so that a bright photo does not glare above dark content. The snowy garden's top of the room keeps dark text but is visibly less bright, and the black-and-white room's top of the room switches to light text in dark theme.
- **Implementation:** the factor `Y'/Y` is a function of Y alone for a given zone, gain and bound. So the treatment is one 4096-entry table q(√Y) and a multiply per pixel. Measured on the JVM: 18 ms for the full-width top of the room at xxhdpi, against 128 ms with per-pixel `tanh/cbrt` (section 10).

**Why not a scrim.** Rendered side by side on the same photos (`photo-checks-scrim.log`; images in the ignored folder, `scrim-vs-knee.jpg`):
- A solved SrcOver scrim also passes every rectangle (88/88).
- But a single bright patch of sky forces alpha 0.62 over the whole top of the room, and the photo turns into a grey veil.
- Gain plus knee darkens only what must be darker and keeps skies blue and snow white (with dark text). On dark rooms the two look alike, and gain plus knee keeps more shadow detail.

## 8. The worst spot, measured, and what happens if it fails

- **`LuminanceMap`:** per 4 × 4 px cell of a finished 8-bit layer, store the channel-wise max and channel-wise min (6 bytes per cell). The worst background under a rectangle is the channel-wise max of its cells (light text) or channel-wise min (dark text). This is conservative in both directions:
  - SrcOver, crossfades and bilinear filtering are per-channel convex combinations, so they stay inside the per-channel box.
  - Upper bound: decoding sRGB is convex, so a mix in encoded space never has a higher Y than the linear mix. The upper bound therefore also holds for Y.
  - Lower bound: mixing two different hues in encoded space can fall below both pixels' Y. The per-channel min covers that case, but the Y-based knee alone would not. This is why the map is per channel and the margin is 0.15.
- **Verification at prepare time, in production code, not only in tests:**
  - Every `TextZone` of every prepared layer is checked against its role colour on the map.
  - Light and dark are both prepared and both checked.
  - The worst spot is strict: the worst cell, not an average.
- **If a check fails** (it should not; it did not in 374 prototype rectangles):
  1. The margin is raised by 0.25 and the layer treated again.
  2. If it still fails, the zone gets an opaque fallback band of the `scrim` role (tone 98 or 7). The role table proves that band against the text by construction.
  - The guarantee is total; the fallback only costs looks.
- **Unit tests** (the brief allows tests for "the contrast guarantee"; `:design` `src/test/kotlin`):
  - `PaletteTest`: every fixed role pair over hues 0..355 step 5 and chroma 0..cap, both themes.
  - `SoftBackdropTest`: random, all-white, all-black, checkerboard and saturated-primary images stay inside the band on the luminance map.
  - `SharpTreatmentTest`: random images, both polarities; every zone cell meets the bound.
  - About 150 lines.

## 9. The generated backdrop (the normal case, designed first)

- **Composition:** one hue, lit from one side, built at analysis scale.
  - tone = base − 4 + 9 · ramp + 7 · pool, where:
    - `ramp` falls from the lit upper corner across the screen;
    - `pool` is a broad soft light pool near that corner;
    - base is 62 (light) or 30 (dark).
  - The hue shifts up to 6° warmer on the lit side and the chroma is up to 12 % higher in the shade, as daylight on a painted wall behaves.
  - Chroma is 0.034. The lit side (left or right) comes from the room's hash.
- **One pipeline:** the same blur, quantisation, tone band and roles as a photo. Its sharp layers (card and top of the room) are the field itself at the theme's base tone, with dark text in light theme and light text in dark theme. Treatment cost there is about 0 (gain 0.88..1.0).
- **Hues:** OKLCH 40 clay, 65 sand, 90 straw, 120 olive, 150 sage, 185 sea-glass, 220 fjord, 245 slate. 270..340 (purple, magenta) are left out on purpose.
- **Assignment:**
  - Rooms in creation order take their hashed hue (FNV-1a of the room id, mod 8) unless an earlier room has it, then the next free hue.
  - With more than 8 rooms, the least-used hue that differs from the previous room.
  - Creation order is the area registry's `created_at` (in `area_registry.py`, registry version 1.7; older areas carry 0, ties broken by id), or the change's own time for rooms created in the app.
  - Adding a room never repaints another. Removing one can (see 15).
- **Home:** Home's generated backdrop is a near-neutral warm stone (hue 75, C 0.012), so the room cards carry the colour.
- **Seen in the renders:** eight calm, distinct rooms that look finished and not like a gradient wallpaper (`generated-overview.jpg`, `generated-garden-room.jpg`). Three tuning items for the specification:
  - In light theme the field-coloured top of the room fades into the pale soft layer through a slightly smudgy band (about 230..270 dp). A longer fade or a lighter base tone fixes it.
  - 220 (fjord) and 245 (slate) are close at C 0.034. Space them more, or give one a different base tone.
  - The light-theme card at base tone 62 looks a little muddy; 66..70 is worth trying.

## 10. Drawing without frame cost, minSdk 29

Per frame on a room:
- one `drawImage` of the soft layer (336 × 748 px scaled ×4, `FilterQuality.Low` = bilinear);
- one `drawImage` of the top of the room (its alpha fade baked in), scrolling with the header;
- the cards.

The room card on Home is one `drawImage`. No `Modifier.blur`, no `RenderEffect`, no `graphicsLayer` offscreen compositing, no live gradient scrim. Why:
- `Modifier.blur` is ignored below API 31, and progressive blur below API 33 (Compose 1.13 docs). minSdk 29 and 30 would otherwise look different.
- A live blur re-renders a layer whenever its content changes; ours never changes.

Room transition:
- The card's sharp bitmap is drawn into the growing bounds, crossfading into the room-top bitmap plus the soft layer by transition progress.
- The palette roles follow `lerp(from, to, progress)` (Oklab), driven by the same progress that predictive back drives.
- That is two or three textured quads plus alpha. Contrast is guaranteed at rest on both ends, not at intermediate frames: motion is not text at rest. The text colour is lerped, not stepped.

Bitmaps:
- Prepared off the main thread (`Dispatchers.Default`), converted with `Bitmap.copy(Config.HARDWARE, false)` (API 26: "optimal ... when the only operation with the bitmap is to draw it") and `prepareToDraw()`.
- Sizes on the large phone (1344 × 2992):
  - soft: 0.98 MB;
  - top of the room: 1344 × 810 px, 4.2 MB, held only for the open room;
  - room card: 1020 × 1290 px, 5.1 MB, LRU of the visible cards plus one on each side.
- "All rooms" uses a card variant decoded at its own smaller size.

Measured CPU, JVM 21 on the sandbox's 4 cores (`bench.log`; a phone is slower, assume 2..4×):

| Work (once per image and theme, background) | ms |
|---|---|
| Soft layer 336 × 748: decode table, 6 box passes, tone map, OKLab chroma cap, encode | 55 |
| Top of the room 1344 × 708: gain + knee, per-pixel math | 128 |
| Same with the q(√Y) table | 18 |
| Room card text zone 1020 × 567, with the table | 11 |

- About 85 ms per image and theme on the JVM, so roughly 0.35..0.7 s per image for both themes on a phone, in the background, when an image is set or the font scale changes.
- Cold start does none of it:
  - `backdrop_looks.json` holds the palettes, polarities and a 9 × 20 px soft preview per backdrop. At σ 22 dp the preview drawn bilinear is close to the real soft layer, so the first frame shows the right colours at once.
  - The cached bitmaps replace it a few frames later (decode from the app's files: PNG/WEBP, about 100 to 300 KB each).

## 11. Where images come from

- **Photo picker:** `ActivityResultContracts.PickVisualMedia` with `ImageOnly`.
  - On API 29 the picker comes from Google Play services once the manifest declares the `ModuleDependencies` service entry.
  - Otherwise `ACTION_OPEN_DOCUMENT` opens automatically (photo-picker docs).
  - The app copies the image at once into its own files, so no persistable grant is needed.
  - The crop screen (the specification's) yields one rect for the screen aspect. The card crop is derived from it: same centre, card aspect, adjustable later.
  - Stored: `filesDir/backdrops/<key>/image.jpg`, at most 1.5 × the screen's long side, sRGB (`setTargetColorSpace(SRGB)`).
- **Area picture (the starting value):**
  - The registry stores `/api/image/serve/<id>/512x512`. The frontend uploads with `size = 512` and a free-aspect crop. That thumbnail fits inside 512 px, too small for a full-screen sharp top.
  - `ImageServeView` serves `filename = "original"` for the same id and needs no access token (`requires_auth = False`, core 2026.11.3).
  - So `:ha-client` maps a picture URL that matches `/api/image/serve/<id>/<size>` to `/original`, and uses any other URL unchanged. REST for images is allowed by the brief.
  - Downloaded once, stored like a picked photo, and refreshed when the registry's picture changes and the user has no `set backdrop` change.
- **Removing the image** (edit mode) drops the change; the room returns to its generated backdrop (acceptance 5).

## 12. Shape in code

`:design`, package `io.github.hazymorning.zuhause.design.palette` (the glossary's place for it). Pure Kotlin on `IntArray` ARGB plus Compose `Color`, so the tests run on the JVM without Robolectric.

| File | Contents | Est. lines |
|---|---|---|
| `Oklab.kt` | linear↔OKLab, `toneOf(y)`, `luminanceOf(tone)`, `contrast(y1, y2)`, sRGB decode and encode tables | 90 |
| `TonalRamp.kt` | `class TonalRamp(hue, chroma)`, `colour(tone): Color` (bisection, gamut, taper) | 60 |
| `Quantise.kt` | `quantise(pixels, w, h): SourceColour`; `data class SourceColour(hue, chroma)` | 90 |
| `SoftLayer.kt` | box blur, `ToneBand`, tone map, chroma cap, toning, dither | 120 |
| `SharpLayer.kt` | `TextZone(top, bottom, feather, ratio)`, `TextPolarity { Light, Dark }`, gain+knee and haze+knee with the q table, cost | 90 |
| `LuminanceMap.kt` | per-cell channel max and min, `worst(rect, polarity)`, role solving, verification and fallback | 80 |
| `GeneratedBackdrop.kt` | field synthesis, hue set, `assignHues(roomIdsByCreation)` | 70 |
| `Palette.kt` | the role data class (the existing stub grows), building from the ramps and the solved roles | 80 |
| `Backdrop.kt` | `@Composable Backdrop(look, roomTopOffset, modifier)` drawing the layers; transition crossfade | 100 |
| `BackdropLook.kt` | `BackdropLook(palette, soft, roomTop, roomCard, roomTopPolarity, roomCardPolarity, statusBarDarkIcons)`; `suspend fun prepareBackdrop(source, metrics): Pair<BackdropLook, BackdropLook>` | 90 |

`:app`:
- `BackdropStore`: files, cache keys, `backdrop_looks.json`, the soft preview, LRU. About 150 lines.
- Decoding with `ImageDecoder` (`setTargetSize`, `setCrop`, sRGB). About 50 lines.
- The picker launch in edit mode. About 20 lines.

`:ha-client`: the `/original` mapping. About 10 lines.

Tests: about 150 lines in `:design`.

Total: about 1 100 lines of production code and 150 of tests. No new dependency: Compose `ui-graphics` and the platform are enough.

Glossary rows this option needs, to be added before use if chosen:
- **tone band** (`ToneBand`);
- **text zone** (`TextZone`);
- **text polarity** (`TextPolarity`: Light, Dark);
- **luminance map** (`LuminanceMap`);
- **source colour** (`SourceColour`);
- **soft layer**, **room top layer**, **room card layer**: the three parts of a backdrop as drawn;
- **backdrop look** (`BackdropLook`).

None clash with a forbidden word. "Tonal ramp" is already used in the glossary's Tone row.

## 13. How each quoted rule is met

| Brief rule | How |
|---|---|
| "Home and every room can take a full-screen backdrop from the system photo picker, cropped, stored locally. An area picture from Home Assistant is the starting value." | `PickVisualMedia(ImageOnly)` with the Play services backport on API 29 and the documented `ACTION_OPEN_DOCUMENT` fallback. Crop rect, copied into app files. The area picture is fetched at `/original` (verified in core), stored the same way, and used until a `set backdrop` change exists (11). |
| "The image is atmosphere: soft, toned and recessive behind controls, sharp only on the room card and at the top of the room. Blur must not cost frame rate." | The soft layer is blurred (σ 22 dp), tone-banded (light 78..93, dark 6..20) and toned (30 % room neutral, chroma ≤ 0.026/0.032). The room card and top of the room stay sharp, treated only in their text zones. Blur is precomputed once per image; per frame it is one bitmap draw. No `RenderEffect`, identical on API 29..37 (10). |
| "Without an image the app looks just as finished, with a calm generated backdrop per room. This is the normal case and is designed first." | A one-hue field lit from one side, eight natural hues assigned in creation order, through the same pipeline. Rendered for 8 rooms × 2 themes, all checks pass (9, `generated-overview.jpg`). |
| "Colours derive from the backdrop through quantisation and tonal palettes in a perceptual colour space, chroma capped so tones stay natural. Surfaces and neutrals change per room." | k-means in OKLab on the blurred image, then tonal ramps (OKLCH hue/chroma at exact L* tone), with three chroma caps and a taper (4, 3). Surfaces and neutrals take the room's hue and neutral chroma; their tones stay fixed so contrast is room-independent (5). |
| "Exactly one accent colour app-wide, user-selectable, marking active state and the primary action only. Warning colours are fixed." | The accent is not derived: user hue, fixed tone per theme, proven against surfaces. Warnings are fixed hue, tone and chroma (5). Placement of the accent on images is an open specification rule with numbers (5). |
| "Legibility is computed: text 4.5:1, large text and essential icons 3:1, against the rendered backdrop at its worst spot, light and dark." | Bounds by construction (knee, band), then verification on a per-channel luminance map of the final 8-bit layers, at the strict worst cell, both themes, with a total fallback (8). Prototype: 374/374 rectangles measured on the composite at the worst pixel. |
| "No stock Material look, no purple-blue gradients, no decorative glass" | No dynamic colour or Material schemes; own roles. The generated hue set excludes 270..340, blue-violet chroma is capped at 0.040, and the generated field is lit, not a two-colour gradient. Cards are opaque; there is no blur behind cards and no translucency. |
| "minSdk 29" | APIs used: `ImageDecoder` (28), `Bitmap.Config.HARDWARE` (26), `PickVisualMedia` with its API 29 path, `WindowInsetsControllerCompat`, Compose `drawImage`. Nothing needs 31+. |

## 14. Costs

- **Code:** about 1 100 production lines and 150 test lines (12). A fixed-scrim approach would need roughly half of that.
- **Concepts:**
  - two treatments (soft band; sharp gain+knee or haze+knee);
  - per-zone polarity;
  - a luminance map;
  - a cache with a version key.
- **CPU:**
  - roughly 0.35..0.7 s per image for both themes on a phone (estimated from the JVM numbers ×2..4), in the background, once per image, font scale or screen size;
  - generated backdrops: about 50 ms.
- **Memory:** about 1 MB per soft layer (one per visible screen plus neighbours), 4.2 MB for the open room's top, 5.1 MB per room card in an LRU of about 4.
- **Disk:** about 0.5 MB per image (crop plus 6 cached layers).
- **Specification load:** the catalog must show cards and room tops in both polarities, and the transition with a polarity change.

## 15. How it fails, and weaknesses (honest)

1. **Polarity can differ between card and room top.** The name changes colour during the room transition (lerped). Some will find that less calm than one fixed text colour. The alternative, one polarity per image, forced a foggy white haze on the garden card in the prototype. I chose the better still image over constancy.
2. **Bright card bottoms get darkened a lot.** Light text over a bright floor needs a gain down to 0.12 in Y (p01, p05) in the text zone. The prototype shows it reads like a graduated filter, but it is strong. A designer may prefer a shorter zone (a smaller card text block) so less is darkened.
3. **The dark-text haze looks foggy on busy images.** It is avoided by the bias toward light text, not by better math.
4. **The soft band makes all photos similar.** Pastel in light theme, dim in dark: by design ("recessive"), but a vivid photo loses most of its identity behind controls. Identity remains on the card and the top of the room.
5. **Intermediate frames of the transition are not checked.** Only rest states are guaranteed.
6. **The lower bound under encoded-space filtering is only conservative because the map is per channel.** If a future change draws a sharp layer scaled by more than about 1.5×, verification should run on the scaled result.
7. **Generated hues:**
   - Removing a room can repaint later rooms.
   - With more than 8 rooms hues repeat.
   - Two blues are too close at present.
   - The light-theme top-of-room fade shows a smudge.
8. **Not measured on a device.** Frame time, the visual quality of the 1/4-scale soft layer on an OLED panel, banding with the dither at 1/4 scale, and real decode times are unmeasured. The JVM numbers are only orders of magnitude.
9. **Failure paths:**
   - Image decode fails or the file is gone: generated backdrop.
   - Area picture unreachable (offline, a 404): generated backdrop until a later attempt.
   - Cache missing on cold start: palette and 9 × 20 preview from JSON at once, layers a few frames later.
   - Verification fails: raise the margin, else the opaque fallback band (8).
   - Theme switch: both themes are always prepared, so the switch is instant.
10. **Prototype limits:**
    - Python, mock layouts (text rects are realistic sizes but not the specification's), centre crops only, 960 px photo renditions upscaled to the large phone.
    - One photo (forsythia bench) could not be downloaded because of rate limiting.
    - No Robolectric or Compose render was made: no Gradle was needed to answer the question.

## 16. Evidence

- **Prototype code:** `evidence/decisions/palette/option-3/prototype/`
  - `colour.py`: OKLab, tone, tone-exact colour;
  - `backdrop.py`: quantise, soft layer, sharp treatment, luminance map, roles, generated backdrop, hue assignment;
  - `render.py`: mock room screens and cards, strict worst-pixel measurement;
  - `BackdropBench.java`: per-pixel cost on the JVM;
  - `commons_cat.py`, `commons_fetch.py`: photo download with licence capture.
- **Logs:**
  - `photo-checks.log`: 9 photos × 2 themes, final parameters, 198/198;
  - `generated-checks.log`: 8 rooms × 2 themes, 176/176;
  - `photo-checks-scrim.log`: the scrim comparison, 88/88;
  - `bench.log`.
- **Renders to look at:**
  - `generated-overview.jpg`: 8 generated rooms, card and room in light and dark;
  - `generated-garden-room.jpg`: one generated room at full size;
  - `renders/*.jpg`: each generated room with its card on the Home soft layer, palette strip below.
- **Photo renders** (git-ignored, third-party photos): `evidence/design/reference/palette-option-3/`:
  - `renders/p01..p10.jpg`: final;
  - `scrim-comparison/`;
  - `scrim-vs-knee.jpg`: side by side; this sheet is from the pass before the final dark band, and the scrim logic is unchanged;
  - `contact.jpg`.
- **Photo licences:** `photo-sources.txt`: Public domain, CC0, CC BY 2.0/4.0, CC BY-SA 2.0/3.0/4.0, all from Wikimedia Commons.
- **Sources read, with the exact facts relied on:** `sources.txt`. They are the Compose blur docs (API 31 and 33 limits), `RenderEffect` (31), `ImageDecoder` (28), `Bitmap.Config.HARDWARE` (26), the photo picker (API 29 path), `DrawScope.drawImage` (bilinear default), `WindowInsetsControllerCompat`, the AndroidX `Color.kt` and `ColorVectorConverter.kt` (Oklab interpolation), WCAG 2.2 (luminance, ratio, large text, 1.4.3, 1.4.11, dithering note), Ottosson's OKLab, CSS Color 4 (L*, OKLCH, gamut mapping), MCU `Hct.java` and `QuantizerCelebi.java`, Home Assistant core `image_upload` and `area_registry.py`, and the frontend's area dialog and picture upload.
- **What I looked at in the renders:**
  - skies stay blue and snow stays white under dark text;
  - the bedroom window, the white kitchen and the dark Christmas room take light text with an ND-like darkening;
  - black and white gives a fully neutral palette;
  - the blue-grey kitchen keeps a faint blue-grey;
  - the blossom photo is capped to a calm sand;
  - dark cards separate from the dark band;
  - generated rooms are calm and distinct.
  - Defects seen and fixed on the way:
    - a hue/chroma argument swap that made every generated room pink;
    - black pixels not lifting;
    - a pink cast at very light warm tones (fixed by the taper);
    - dark cards sinking into the backdrop.
  - Defects seen and left for the specification: section 9.

## 17. Parameters (token candidates)

| Name | Value |
|---|---|
| analysis scale | 1/4 of screen px |
| soft blur σ | 22 dp (3 box passes per axis, linear light) |
| tone band light (lo, hi, aim) | 78, 93, 87 |
| tone band dark | 6, 20, 13 |
| band knee width / contrast kept | 3 tones / ≤ 0.55 |
| soft chroma cap light / dark | 0.026 / 0.032 (× taper) |
| toning | 0.30 toward room neutral at chroma × 1.6 |
| neutral chroma | clamp(0.25·C_src, 0.004, 0.016) |
| room chroma cap | 0.065; 0.040 for hue 250..330 |
| chroma taper | 1 at 25..80; 0.45 at 100; 0.6 at 0 |
| k-means | k 6, 12 iterations, maximin init, top 35 % weight 1.5 |
| sharp knee width / gain percentile / margin | 10 tones / p95 / +0.15 ratio |
| polarity bias toward light text | 10 tones of mean change |
| night gain (dark theme, sharp layers) | Y × 0.7 |
| card text zone / feather | 0.71·H..H / from 0.56·H (from tokens × font scale in production) |
| room top text zone / feather / alpha fade | to 204 dp / to 236 dp / 200..270 dp (same) |
| luminance map cell | 4 px |
| generated chroma / base tone light, dark | 0.034 / 62, 30 |
| generated hues | 40, 65, 90, 120, 150, 185, 220, 245 |
| dither | ±0.75 code values, triangular |
