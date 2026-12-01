# Comparison: palette algorithm, generated backdrops, legibility and blur

Written 2026-12-01. Inputs:
- `option-1.md` (HCT and Celebi, a soft backdrop baked once with a solved tint scrim, a solved image scrim);
- `option-2.md` (OKLab k-means, a lightness band for the soft image, stepped image scrim, smallest code);
- `option-3.md` (L\* tone as the contract, a luminance-exact tone band, gain plus knee on the sharp image, per-zone polarity, a luminance map);
- the jury verdict (`evidence/design/jury-verdict.md`, Direction E as base);
- E's colour section (`evidence/design/directions/e/direction.md`, "Colour").

Evidence for this comparison:
- `evidence/decisions/palette/compare/`: `proto.py`, `run.log`, `compare-report.json`, `sources.txt`. The scripts and logs are not committed with this file.
- Photo renders are under `compare/local/` (git-ignored, third-party photos): `sharp-card.jpg`, `sharp-room-top.jpg`, `soft-layer.jpg`.

## 1. Verdict

**Favourite: a combination. Option 2 is the base, with option 1's solved overlay for the soft layer and E's values throughout.**

- **Colour maths and quantisation (option 2, as E specifies):**
  - All colour maths is OKLab/OKLCH.
  - Seeds come from k-means (k = 6) in OKLab.
  - Roles are fixed OKLCH L values per theme, taken from E's role table verbatim, with chroma capped. A sweep test proves every pair over all hues and every chroma up to the cap.
- **Soft layer (option 1's mechanism with E's numbers):** baked once at screen/8, blurred 30 dp, saturation 0.85, then an overlay in the room's wall tone. The alpha is `max(E's floor, solved alpha)`. The solved alpha is the smallest at which on-backdrop text holds 4.6:1 at the worst pixel of the baked bitmap.
- **Sharp image (options 1 and 2, in E's gradient shape):**
  - One unmodified sharp bitmap serves the room card, the room top and the transition.
  - The scrim is drawn live as a gradient. Its alpha is solved at the worst pixel of the text zone.
  - Image text is light in both themes.
- **Generated backdrop (E's field):**
  - One constant hue with E's gentle wash: no light pool and no hue drift.
  - Hues come from E's slot table without the violet and magenta slots.
  - The key is the area id. Collisions step in area creation order.
  - The field is dithered and goes through the same pipeline and the same check.

Why, in one paragraph: all three options keep blur off the frame path the same way, so frame rate does not decide anything here. What decides is fit with the jury's Direction E, the size of the code, and what the prototype showed about the two disputed treatments:
- **Option 1:** its mechanisms are the right ones, but it costs a 2,000-line HCT port with a licence file that brief §7 makes doubtful, and E is specified in OKLCH.
- **Option 3's tone band:** it over-guarantees (≥ 9.4:1 where 4.6 is needed) and flattens a photo to about 7 tones of spread.
- **Option 3's gain plus knee:** it beats a solved scrim visibly only on dark photos with small highlights. It costs two extra baked bitmaps per theme, a recompute on font-scale change and a crossfade in the room transition.
- **Option 2:** it is the smallest, it is in E's colour space, and its one-bitmap sharp path is what E and B's transition need. Its own soft-layer band has the same flattening as option 3's, so that part is swapped for option 1's solved overlay, which is also E's mechanism.

## 2. Criteria and weights

Each criterion is taken from the brief: principles 3.1, rules 3.5, quality bar 5, engineering standard 6, plus risk and cost.

| # | Criterion | Weight | What counts |
|---|---|---|---|
| C1 | Brief rules of 3.5 | 20 | Quantisation and tonal palettes in a perceptual space, chroma cap, per-room surfaces and neutrals, one accent, fixed warning, no purple-blue, no glass |
| C2 | Legibility guarantee | 20 | 4.5 / 3 on the drawn pixels at the worst spot, light and dark. Robust to interpolation, font scale and transition; no silent failure path |
| C3 | Look and fit with Direction E | 20 | Calm generated rooms as E renders them (constant hue, gentle wash, panels tone on tone), photos that stay atmospheric, and no departure from the jury ruling without a reason |
| C4 | Frame rate and memory on minSdk 29 | 10 | No per-frame blur, same path on API 29 to 37, bitmap memory, transition cost |
| C5 | Engineering cost and simplicity | 15 | Lines, dependencies, licence, one pattern, glossary load, testability (brief 6 and 8) |
| C6 | Risk | 15 | Unverified claims, failure modes, what only a phone can show |

Scores run from 1 to 5. The weighted total is out of 100 (score × weight / 5).

## 3. Are the options really different?

Yes, on the parts that decide the outcome.

| Axis | Option 1 | Option 2 | Option 3 |
|---|---|---|---|
| Colour space and ramps | HCT/CAM16, MCU port | OKLab, fixed L per role | OKLCH hue/chroma at an exact L\* tone |
| Quantiser and seed | Celebi (Wu + WSMeans in L\*a\*b\*) + Score | k-means k 5, heaviest chromatic cluster | k-means k 6 on the blurred image, scored |
| Soft layer | Overlay toward a tint, alpha solved | Affine OKLab-L band, percentile-normalised | Luminance-exact tone band with a knee, toned |
| Text on the sharp image | Solved scrim over a band | Stepped scrim over a band | Gain plus knee baked into the pixels, polarity per zone |
| Verification | Solve at prepare time | Range stored, sweep test | Per-channel luminance map, prepare-time check with an opaque fallback |

Options 2 and 3 converge on two points:
- the seed space (OKLab k-means);
- the idea of a lightness band for the soft layer.

They differ in kind where the brief is hardest: text on the sharp image and how the worst spot is guaranteed. No fourth option was developed.

One axis that none of the three proposes is live blur with a baked fallback for API 29 and 30. It is dismissed on a source: `Modifier.blur` is "ignored" below API 31, and gradient radii below API 33 (`Blur.kt` lines 92–93 and 167–169, re-read on 2026-12-01). A live blur would give two looks across the supported range and a GPU pass per invalidation. That gains nothing for a still image.

## 4. Claims re-verified (only those that decide the outcome)

| Claim | Source | Result |
|---|---|---|
| Live blur is ignored below API 31 (uniform) and API 33 (progressive) | AndroidX `compose/ui/ui/.../draw/Blur.kt` (androidx-main) | True. All three bake, so all three hold the frame rate |
| Compose `lerp(Color, Color, Float)` interpolates in Oklab | AndroidX `ui-graphics/.../Color.kt`, lines 546–553 | True. An OKLab palette lerps in its own space during the room transition; HCT does not |
| The area registry carries `created_at` | HA core `helpers/area_registry.py`: stored since minor version 1.7 with epoch 0 for older areas, and emitted in the entry JSON (line 101) | True. A creation order exists, but it is 0 for all pre-1.7 areas, so ties fall back to the id |
| The area picture is a 256 or 512 thumbnail, and `original` is served without auth | HA core `image_upload/__init__.py`: `VALID_SIZES = {256, 512}`, `requires_auth = False`, `original` served, EXIF transposed only on thumbnails | True for all three options. EXIF orientation of `original` stays a device check |
| MCU is not usable as a library (`@RestrictTo` in MDC); a port needs Apache-2.0 notices | option 1's sources (`QuantizerCelebi.java:37`) | Not re-fetched. Option 1 itself rejects the library route. The licence-file conflict with brief §7 ("no prose files") is real either way and counts under C5 and C6 |

## 5. Prototype: the two disputed points

Both treatments were run on 8 real photos with the same guarantee: white text at tone 98 must reach ≥ 4.6:1 at the worst pixel. The photos are the proposers' freely licensed downloads: `living-brick`, `kitchen-white`, `bedroom-neutral`, `hallway-dark`, `garden-lawn` and `living-mono` from option 1, and `p05` (garden with sky) and `p10` (snow) from option 3. The full numbers are in `compare-report.json`.

### 5.1 Sharp image, text zone: solved scrim (options 1 and 2) vs gain plus knee (option 3) vs E's fixed card scrim

Room card 300 × 236 dp with the text zone in the bottom 30 %. Room top 412 × 360 dp with E's title block at 0.64–0.86 of the height.

| Photo | Scrim α (card) | Mean tone change, scrim / knee / E | Chroma kept, scrim / knee / E | Worst ratio, scrim / knee / E |
|---|---|---|---|---|
| living-brick | 0.57 | 14.5 / 20.5 / 18.6 | 0.48 / 0.57 / 0.32 | 4.60 / 5.35 / 5.67 |
| kitchen-white | 0.56 | 18.1 / 22.5 / 23.1 | 0.49 / 0.60 / 0.36 | 4.64 / 5.01 / 5.74 |
| hallway-dark | 0.60 | 8.1 / 7.2 / 9.5 | 0.46 / 0.78 / 0.36 | 4.64 / 4.62 / 4.93 |
| garden-lawn | 0.60 | 35.5 / 40.8 / 42.2 | 0.47 / 0.51 / 0.36 | 4.64 / 5.48 / 5.07 |
| p10 snow | 0.47 | 18.8 / 22.1 / 28.9 | 0.57 / 0.65 / 0.34 | 4.61 / 5.20 / 7.31 |

On the room top, the knee kept clearly more of the image only on the dark photos:
- living-brick: tone change 6.3 against 9.8, chroma kept 0.85 against 0.47;
- hallway-dark: chroma kept 0.75 against 0.46.

On the bright photos the knee darkened more than the scrim:
- kitchen-white: 26.6 against 19.7;
- garden-lawn: 40.0 against 34.5.

The cause is its p95 gain, which overshoots: the worst ratio lands at 5–6.5 where 4.6 is needed.

What I saw in `sharp-card.jpg` and `sharp-room-top.jpg`:
- On every card, the solved scrim and gain plus knee are hard to tell apart.
- E's fixed 62 → 78 % is visibly darker and greyer. It holds 4.9–7.3, more than needed.
- On the dark hallway and brick room tops, the knee keeps the warm gold where the scrim lays a grey veil.

**Conclusion:**
- Option 3's advantage is real but narrow: dark rooms with a lamp or a window in the text zone.
- It is not worth two extra baked bitmaps per theme, a recompute on font-scale change, and a crossfade between a card bitmap and a room-top bitmap in the transition.
- The jury took B's transition, in which the card image becomes the backdrop. One bitmap with a live gradient scrim is the natural path for it.
- E's fixed scrim values are replaced by the solved alpha. The specification may set a floor if critique wants E's darker look.

### 5.2 Soft layer: solved overlay (option 1, E's mechanism) vs tone band (options 2 and 3)

Screen/8 bitmap, blurred σ 4 px (about 30 dp) at that size, saturation 0.85. Light theme carries text at tone 12, dark theme at tone 95.

| Photo, theme | Solved overlay: α, worst, tone spread | E fixed 0.76: worst, spread | Band (option 3): worst, spread |
|---|---|---|---|
| living-brick, light | 0.55, 4.64, 17.7 | 7.75, 9.3 | 10.25, 7.9 |
| kitchen-white, dark | 0.64, 4.63, 28.2 | 6.68, 19.1 | 12.53, 7.4 |
| garden-lawn, light | 0.56, 4.60, 29.5 | 7.55, 15.7 | 10.04, 8.7 |
| p05, dark | 0.66, 4.60, 24.5 | 6.27, 17.8 | 12.05, 7.5 |

"Tone spread" is the p95 − p5 tone of the result, a measure of how much of the photo's structure stays visible.

Across all 16 photo × theme runs:
- the band never goes below 9.4:1;
- its spread is 5.4–9.1 tones whatever the photo;
- E's 0.76 never goes below 6.27:1.

So under E's floor the solve never actually moves on these photos. It is the safety net that turns "measured once" into "computed", as the brief demands.

The band's guarantee comes from narrowing, not from measuring. It throws away the image's light structure, which is the "atmosphere" the brief asks to keep.

My band render of `hallway-dark` in light theme turned peach. That is my simplified chroma step (half-way to grey), not option 3's 0.026 cap, and it is not held against option 3.

## 6. Fit with the jury's Direction E

| E fixes (direction.md "Colour", jury §1 and §2.3) | Option 1 | Option 2 | Option 3 | Favourite |
|---|---|---|---|---|
| Everything in OKLCH; Oklab lerp in the transition | no (HCT) | yes | yes (L\* tone axis) | yes |
| Photo seed: k-means k 6 in OKLab, most populous cluster with C > 0.02 and 0.25 < L < 0.92, cap 0.05 | Celebi + Score | k 5, heaviest with C ≥ 0.03 | k 6, scored | E's rule verbatim |
| Generated: 12 hue slots, C 0.032, constant hue, gentle wash | 8 hues, pool | 8 hues, pool, 12° drift | 8 hues incl. 220 and 245, pool, 6° drift | E's slots minus 285° and 315°, no pool, no drift |
| Panels tone on tone with the wall (light: panel below the wall; dark: above) | surfaces T98 above the backdrop | surfaces above the band | surfaces T98 / T23 outside the band | E's role table |
| Photo behind controls: blur 30 dp, saturation 0.85, wall-tone overlay 76–82 % (Home 60–70 %) | same mechanism, α 0.40+ | band instead | band instead | E's values as the floor, solved above |
| Room card: sharp image, bottom scrim; light text | solved scrim | stepped scrim | gain plus knee, polarity may flip | solved scrim in E's profile |
| Jury §2.3: no hue drift, no glow halos (C's ramp was rejected for them) | pool | pool + drift | pool + drift | complies |

**Where the favourite departs from E, and why:**
1. **Violet (285°) and magenta (315°) are dropped from E's 12 slots.** The brief: "no purple-blue gradients". E's Maple House renders use neither, so no rendered screen changes. E's 255° (Bedroom) stays: at C 0.032 it is a grey-blue wall, not a purple-blue gradient. With 10 slots, a taken slot steps by 3 (108°), not E's 5, because 5 is not coprime with 10.
2. **The generated hue is keyed by the area id, not E's room name.** A rename must not repaint the room (3.1.4: "can undo"). The order for collisions is the area registry's `created_at`, ties by id. App-created rooms use their own id and creation time.
3. **The card and room-top scrim alpha are solved, with E's gradient profile.** E's fixed 62 → 78 % becomes the profile's shape. Its strength is the solved minimum, so a photo is dimmed only as much as legibility needs (5.1).
4. **The status bar over a sharp room top gets its own zone.** In e/07, white system icons sit on a bright brick wall. The favourite treats the status-bar strip as a text zone for "essential icons 3:1". It chooses light or dark icons by least change and scrims only if neither holds. This fixes a defect in E's render; it is not a change of look.

## 7. Scores

| Criterion (weight) | Option 1 | Option 2 | Option 3 | Favourite |
|---|---|---|---|---|
| C1 brief 3.5 (20) | 4: all rules met, but light-theme dark photos go "milky taupe" (its §11) | 4: all rules met; the band turns a night photo into a pale wash (its weakness 3) | 5: all rules met, and toning is explicit | 5 |
| C2 legibility (20) | 5: solved on the drawn pixels, interpolation margin, crossfades checked at ≥ 4.59 | 4: by construction on the soft layer, stepped scrim; mid-transition checked for surfaces only | 5: bound by construction, per-channel map, prepare-time verification and fallback; intermediate frames unchecked | 5: option 1's solve plus option 2's one-bitmap path; option 1's crossfade check carried over |
| C3 look and fit with E (20) | 3: HCT tokens, not E's OKLCH; near-white surfaces invert E's panel-on-wall; pool | 3: pale band; 200–330° excluded drops E's slate kitchen and bedroom; 12° hue drift, which the jury rejected in C | 3.5: the knee keeps colour in dark rooms (measured); hues closest to E; but polarity flips, flattened soft layer, drift and pool | 4.5: E's values; the scrim greys dark rooms a little more than the knee (5.1) |
| C4 frames and memory (10) | 5: two bitmaps, about 160 KB soft | 5: one HARDWARE sharp bitmap, 24 KB soft | 4: 1 MB soft at 1/4, plus 4.2 + 5.1 MB baked layers per theme; a crossfade of two sharp bitmaps in the transition | 5 |
| C5 cost (15) | 2: about 2,000 ported lines plus 700; Apache-2.0 notice file against §7; detekt suppression | 5: about 530 lines plus 80 of tests, no dependency, one new glossary term | 2.5: about 1,100 plus 150; recompute on font scale; seven new glossary terms | 4.5: about 550 lines plus 100 of tests |
| C6 risk (15) | 3: licence ruling; port fidelity (`HctSolver`); seed flips (its §11) | 4: banding and ×21 magnification unverified; seed argmax flips | 3: most moving parts; hue order repaints on removal; dither at 1/4 unverified | 4: same unverified device points as option 2; solve already prototyped by option 1 |
| **Weighted total** | **73** | **81** | **78.5** | **93.5** |

The favourite's score is not independent: it is built from the parts that scored best. It is the candidate the fresh critic must argue against (brief 6), not a proven winner.

## 8. The favourite, precisely enough to specify

**Analysis (once per image, `Dispatchers.Default`):**
1. The image is decoded with `ImageDecoder`, `setTargetSize` and `ALLOCATOR_SOFTWARE`.
2. Seed: k-means (k = 6, 10 iterations, deterministic start as in option 2) in OKLab on 64 × 48 px. Take the most populous cluster with C > 0.02 and 0.25 < L < 0.92; if none qualifies, the seed is neutral (C 0.01). Cap the chroma at 0.05.
3. The seed (hue and chroma) is stored in the backdrop record.

**Palette:**
- `paletteOf(seed, theme, accent)` evaluates E's role table: OKLCH L and C as multiples of the seed chroma, gamut-mapped by chroma bisection (CSS Color 4).
- The solved roles (ink2, outline, accentInk, action, warnInk) are solved as E states.
- The accent and warning ramps are fixed per E (six accents, warning hue 27°).
- The sweep test covers every pair: 72 hues, chroma 0 to the cap, both themes (option 2's test).

**Soft layer:**
1. Screen/8, blurred σ 30 dp (three box passes), saturation 0.85.
2. Overlay with the room's wall colour (E's wallTop → wallBottom) at `α(y) = max(floor(y), α*)`:
   - floor: rooms 0.76 → 0.82, Home 0.60 → 0.70 (E);
   - α\* is the smallest uplift at which `onBackdrop` and `ink2` hold 4.6:1 at the worst pixel of the stored 8-bit bitmap.
3. Dither ±½ LSB, then store as PNG per theme.

**Sharp image:**
- One bitmap at screen size, copied to `HARDWARE` and passed through `prepareToDraw()`.
- Zones are layout tokens sized for 200 % font: the card's bottom text block, the room title block, and the status-bar strip.
- For each zone, the alpha of E's gradient scrim is solved against the brightest full-resolution pixel. Against pure white, about 0.59 always suffices, so no fallback path exists.
- At draw time: `drawImage` plus one gradient rect, whose bounds and alpha follow the transition progress.

**Generated backdrop:**
- E's field at screen/8: constant hue, the wash in E's role table, C 0.032. No pool, no drift.
- Dithered, then the same soft-layer path, palette and check.
- The room card shows E's face gradient.

**Tests (`:design`, JVM):**
- the sweep;
- worst-pixel checks on synthetic worst cases (white, black, checker, highlights on black, saturated purple-blue);
- all generated backdrops;
- cross-fade midpoints.

**New glossary terms:** seed, soft layer, text zone (scrim zone), wall tone.

## 9. Open points and what the critic should attack

1. **"Worst spot" read as the worst pixel.** All options do this. It makes any zone that contains a highlight need α ≈ 0.6 (5.1). The lead may rule that a "spot" is a few dp across. That would lower the dimming, but it is a reading of the brief, not a technical fix.
2. **Dark rooms with a lamp in the title zone.** Option 3's knee looked better there (5.1). If critique finds the grey veil objectionable, a knee can be baked for the room-top zone alone. It would cost one extra bitmap for the open room and a crossfade in the transition.
3. **Transition intermediate frames on the sharp image.** The name travels over the image between two solved zones. Contrast holds at rest; mid-motion it is not proven. This is the same as option 3.
4. **Check on a real phone:**
   - banding of dark soft layers on OLED (dithered);
   - ART time of the prepare step;
   - EXIF orientation of the HA `original`;
   - status-bar icon polarity.
5. **Prototype limits.** The scrim and knee comparison used my re-implementation of option 3's formula (p95 gain to bound − 10, a 10-tone knee), not its code. The soft band used a simplified chroma step. Text zones followed E's layout, not final tokens.
