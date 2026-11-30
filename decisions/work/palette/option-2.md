# Palette, backdrops, legibility and blur, option 2: one seed, one lightness band, a pre-blurred soft image

Decision: palette algorithm, generated backdrops, legibility and blur.
Proposer 2 of 3. Angle: the smallest approach with the fewest moving parts and the least code that still meets every rule of the brief. Seed: OKLab/OKLCH, k-means in OKLab, tonal ramps by OKLCH lightness, chroma capped in OKLCH, WCAG contrast from relative luminance.
Written 2026-11-30 against Compose BOM 2026.11.01 (ui 1.13.0), minSdk 29.

Evidence lives in `evidence/decisions/palette/option-2/`:
- `prototype/palette2.py` holds the whole mechanism in about 240 lines of Python, one function per proposed Kotlin function. `prototype/run.py` runs it. `prototype/SoftBench.java` is a plain-Java port of the hot loops, used for timing.
- Renders: `generated-light.png` and `generated-dark.png` show all eight generated backdrops with a mock room and their measured ratios. `swatches.png` shows clusters, seeds and roles for eight photos.
- Logs: `sweep.log` (the contrast guarantee over every seed), `checks.log` (generated backdrops, bilinear bound, transition, banding levels), `metrics.log` (per photo: clusters, seed, roles, measured ratios, scrims), `run.log` and `jvm-timing.log`.
- `sources.txt` quotes every documentation line relied on, with its URL.
- `local/` holds the renders that contain photo pixels: eight photo panels and a before/after sheet of the light soft image. It is git-ignored, because downloaded photos are never committed (rules-for-agents). The photos are CC0, from the WordPress Photo Directory; URLs are in `sources.txt`.

## In short

Every backdrop is reduced to one **seed**: a hue and a chroma in OKLCH. A backdrop image gets its seed from k-means in OKLab. A room without an image gets its seed from a fixed table of eight calm hues, picked by its room id. Every colour role is then a **tone** of that seed: a fixed OKLab lightness per role and theme, with a chroma cap per role, gamut-mapped by bisecting chroma. Text that sits on something not known in advance (the backdrop, a photo) is not taken from the table. Its tone or scrim is solved against the measured worst pixel.

The backdrop behind controls is a **soft image**, one pixel per 8 dp, made once on the CPU:
1. Decode the image very small.
2. Blur it with three box passes (σ ≈ 36 dp).
3. Map its OKLab lightness into a narrow **band** per theme (light 0.74–0.94, dark 0.13–0.26) and cap its chroma at 0.05.

The result is drawn full-screen with bilinear filtering: one textured quad per frame, the same on API 29 and 37, and no blur at draw time. Because every soft pixel lies in the band, text on it is legible by construction. The worst spot is still measured on the very pixels that are drawn. The upscale cannot exceed their maximum, and the prototype measured a drop of 0.00000 below their minimum.

A generated backdrop is the same soft image, computed from a formula instead of a photo: a vertical fall of lightness, one soft pool of light and a 12° hue drift. It uses the same drawing path and the same legibility check. The sharp image appears only on the room card and at the top of the room. Text over it gets a scrim: the smallest of five alpha steps that holds 4.6:1 against the brightest pixel of the text band.

Cost: about 500 lines of Kotlin in `:design` (palette maths, k-means, soft image, generated field, contrast, two backdrop composables) and about 50 in `:app` (a small store), plus one test class of about 80 lines. No new dependency. Measured on this sandbox's JVM, not a phone: 4.6 ms per image for the soft image plus seed (decode excluded), and 11.6 ms for the scrim of a 1080 × 720 px band. That work runs once per image, off the main thread.

The main weaknesses:
- On real photos the per-pixel worst spot is almost always a clipped white pixel. The scrim therefore comes out at 0.64 in 14 of 16 photo bands, and the sharp parts are always noticeably dimmed.
- In light theme the scrimmed sharp top meets the pale soft image in a visible light seam.

---

## 1. Shape

```
                 :app                                    :design.palette (pure functions on IntArray / FloatArray)
photo picker ─► BackdropStore ── file ──► decodeBackdrop(file, screen, dark) ─┬─► seedOf(small pixels)      k-means in OKLab
area picture ─►  (files/backdrops/,                                         ├─► softImage(small, dark)   blur + band + cap
                  backdrops.json)                                           └─► scrimFor(sharp, bands)   worst pixel per band
room id ───────────────────────────────► generatedBackdrop(key, screen, dark) ── generatedSeed(key) + generatedImage(seed, dark)
                                                     │
                                                     ▼
                                     Backdrop(seed, soft, softFade, sharp?, headerScrim, cardScrim, softRange)
                                                     │
                                  paletteOf(seed, accent, dark, softRange) ─► Palette (14 colour roles)
                                                     │
       :design.component   HomeBackdrop (soft) · RoomBackdrop (sharp top + scrim + softFade) · RoomCard image band + scrim
```

| Piece | File (`:design`, package `design.palette` unless noted) | Does |
|---|---|---|
| OKLab maths | `Oklab.kt` | sRGB ↔ OKLab with Ottosson's matrices; OKLCH; gamut mapping by chroma bisection; a 256-entry sRGB-to-linear table |
| Contrast | `Contrast.kt` | WCAG relative luminance, ratio, worst pixel of a region, `scrimFor` |
| Seed | `Seed.kt` | `Seed(hue, chroma)`, `seedOf(pixels)` (k-means), `generatedSeed(key)` (table) |
| Palette | `Palette.kt` | `Palette` (colour roles), the tone table, `paletteOf`, `lerp(Palette, Palette, t)`, `Accent` |
| Backdrop | `Backdrop.kt` | `Backdrop`, `decodeBackdrop`, `generatedBackdrop`, `softImage`, `generatedImage` |
| Drawing | `design.component.HomeBackdrop`, `RoomBackdrop` | Draw the bitmaps and scrims. Nothing is computed at draw time |
| Store | `:app` `BackdropStore` | Image files and one `BackdropRecord` per image (seed, scrims and the soft image's luminance range per theme), so the first frame has the right palette |

Every number below is a named token in `:design` (section 2.10).

## 2. Mechanism

### 2.1 Colour maths

- **Space.** OKLab, with OKLCH as its polar form (CSS Color 4 §9.2: L in [0, 1], C "ranges to 0.5 or so", D65). The matrices are Ottosson's linear-sRGB ones, which CSS Color 4 cites as its [Oklab] reference. That is about 30 lines.
  - Compose has `ColorSpaces.Oklab` and `Color.convert`. Going through it would create a `Color` per pixel, though, and gamut mapping needs the linear RGB before any clamping. Our own 30 lines give both directly; Compose's `Color` appears only at the end, and Compose's `lerp` is used for the transition (2.9).
- **Gamut mapping.** Keep L and h and bisect C (16 steps) until linear RGB lies in [0, 1]. This is CSS Color 4 §14.2.1 without the local-MINDE refinement. With chroma capped at 0.05 for every derived role except accent (0.12) and warning (0.15), the mapping almost never runs. Where it does, a C shift below the 0.02 JND that CSS Color 4 names is invisible anyway.
- **Luminance and contrast.** WCAG 2.2 relative luminance (threshold 0.04045) and ratio `(L1 + 0.05) / (L2 + 0.05)`. For pixels, sRGB-to-linear is a 256-entry `FloatArray`, which is exact for 8-bit values. Compose's `Color.luminance()` uses the same formula (`Color.kt`); the test cross-checks one value.
- **Targets.** 4.6:1 for every text role computed against a backdrop or image, which is the brief's 4.5 plus 0.1 for 8-bit rounding and GPU blending. 3:1 for the outline role. Large text and essential icons use the same colours as body text, so they get at least 4.6:1. One threshold for all text keeps text styles and the palette independent. WCAG's "large scale" is the authored size, not the user's scaling (WCAG 2.2 glossary, note 2), so nothing changes at 200 % font size.

### 2.2 Quantisation and the seed

Input: the image decoded at soft size, `ceil(screenWidthDp / 8) × ceil(screenHeightDp / 8)` pixels. That is 52 × 115 on a 412 × 915 dp phone, about 6 000 pixels. It is decoded with `ImageDecoder.setTargetSize` inside `OnHeaderDecodedListener` and `ALLOCATOR_SOFTWARE`, so `getPixels` works; hardware bitmaps throw there (`Bitmap.getPixels` docs). `getPixels` returns sRGB, so wide-gamut photos are converted for us.

- **k-means in OKLab:** k = 5, at most 10 iterations, squared Euclidean distance.
  - The start is deterministic: sort the pixels by L, cut them into 5 equal slices, and take the middle pixel of each slice. The same image always gives the same seed. (The Python prototype takes each slice's component-wise median, the Java port its middle pixel. Both are deterministic.)
  - An empty cluster keeps its centre.
- **Seed choice.** Take the heaviest cluster whose chroma is at least 0.03 (`SeedMinChroma`). If every cluster is greyer than that, take the heaviest cluster as it is, which gives a grey seed and so grey surfaces. The weight rule prefers the room's large surfaces (walls, floor, foliage) over small vivid objects. That is the "atmosphere" reading of the brief.
- **Prototype seeds** (hue °, chroma):

  | Photo | Seed | Character |
  |---|---|---|
  | bedroom | 92°, 0.011 | grey |
  | blue room | 213°, 0.077 | blue |
  | garden | 115°, 0.060 | olive |
  | lawn | 120°, 0.075 | green |
  | kitchen | 64°, 0.030 | warm brown |
  | lamps | 54°, 0.031 | warm |
  | living room | 32°, 0.034 | rose brown |
  | lounge | 28°, 0.032 | rose brown |

  `swatches.png` shows all of them.

### 2.3 Tonal palettes and colour roles

A tonal palette here is the function `tone(L) = gamutMapped(L, min(seed.chroma, cap), seed.hue)`. It is evaluated only at the tones the roles need, not as a 13-step table. There are two caps, which give two ramps per room:
- surfaces: `SurfaceChroma` = 0.03
- neutrals (text, outline, scrim): `NeutralChroma` = 0.012

So surfaces and neutrals change per room but stay natural. A vivid seed is capped, and a grey seed stays grey.

| Role | Light L | Dark L | Chroma cap | Rule |
|---|---|---|---|---|
| `backdrop` | 0.84 | 0.195 | 0.05 | Middle of the band. A flat placeholder until the soft image is ready |
| `surface` | 0.975 | 0.31 | 0.03 | Cards. Lighter than every backdrop pixel in both themes, so cards lift off the backdrop |
| `surfaceRaised` | 0.99 | 0.35 | 0.03 | Details sheet |
| `text` | 0.24 | 0.96 | 0.012 | On surfaces |
| `textMuted` | 0.44 | 0.80 | 0.012 | On surfaces, still ≥ 4.5:1 |
| `outline` | 0.60 | 0.64 | 0.012 | Essential icons and boundaries on surfaces, ≥ 3:1 |
| `onBackdrop` | from 0.24 | from 0.97 | 0.012 | Solved: moved by 0.01 steps of L until 4.6:1 holds against the soft image's worst pixel (lowest Y in light, highest in dark) |
| `onBackdropMuted` | from 0.36 | from 0.86 | 0.012 | Solved the same way |
| `scrim` | 0.18 | 0.18 | 0.012 | Scrim colour over sharp images; its alpha comes from 2.6 |
| `onImage` | 0.985 | 0.985 | 0 | Text over sharp images, in both themes |
| `accent`, `onAccent` | solved | solved | 0.12 | 2.3.1 |
| `warning`, `onWarning` | solved | solved | 0.15 | Fixed hue 29°, solved like the accent. Never derived from the backdrop |

Example: the garden photo (seed 115°, 0.060) gives, in light / dark:
- `surface` `#f6fae3` / `#303221`
- `text` `#1f201a` / `#f1f3ea`
- `onImage` `#fafafa`

`metrics.log` holds every role for every photo.

**2.3.1 Accent.** Exactly one accent app-wide, chosen by the user from five presets in OKLCH, hue and chroma 0.12:

| Preset | Hue | Light tone | Dark tone |
|---|---|---|---|
| ochre | 80° | `#986b00` | `#a4750d` |
| moss | 140° | `#47813a` | `#518b44` |
| teal | 195° | `#008181` | `#008c8c` |
| slate | 250° | `#3476b6` | `#3f81c1` |
| graphite | 250°, C 0.02 | `#6a747f` | `#757e89` |

Names and the final set belong to the design specification. No preset lies within 50° of the warning hue, so the accent is never mistaken for a warning.

The tone per theme is solved:
- Light: the highest L at which white `onAccent` holds 4.55:1.
- Dark: the lowest L at which near-black `onAccent` (L 0.18) holds.

Results (`sweep.log`): `onAccent` 4.57–4.64:1. Accent against any surface of any seed: ≥ 4.33:1 in light, ≥ 3.15:1 in dark. So the accent may fill a control or mark an essential icon. It must never be a text colour on a surface, because in dark it reaches only 3.15:1. The accent marks the on state and the main action only; that is component policy, which the specification enforces.

The reference study's conflict C4 (light colour against the one accent) is settled here as its option (a): "on" is the accent. A light's own colour appears only as a small swatch and in the light sheet. The light's colour is never a surface, so it needs no extra contrast computation.

### 2.4 The soft image: blur without frame cost

Made once per backdrop and theme, on a worker thread (`decodeBitmap` "should only be called from a worker thread"):

1. **Decode small.** Decode at soft size, as in 2.2; the same pixels feed the seed. ImageDecoder samples or scales to the target size itself ("This will sample or scale the output to an arbitrary size").
2. **To OKLab.** Convert into three `FloatArray`s.
3. **Blur.** Three passes of a separable box blur, radius 4 soft pixels, with clamped edges. That gives σ ≈ √20 ≈ 4.5 soft pixels ≈ 36 dp (`BackdropBlur`). It costs about 6 000 × 3 channels × 6 passes of additions.
4. **Tone into the band.**
   - Take the image's own 2nd and 98th L percentiles (`SoftSpread`) and map that range affinely onto the theme's band (`SoftLightness`: light 0.74–0.94, dark 0.13–0.26), clamping outside it. The range is at least 0.05, so a flat image does not divide by zero.
   - Scale chroma by 0.6 and cap it at 0.05 (`SoftChroma`). Hue is kept, so the room's colours stay recognisable.
   - Every output pixel is inside the band. That is what makes text on the soft image legible by construction.
5. **To sRGB.** Encode to an ARGB `IntArray`; a channel outside 0..1 is clamped, which at chroma ≤ 0.05 changes nothing visible, and the worst spot is measured after this step anyway. Then `Bitmap.createBitmap(colors, w, h, ARGB_8888)` (sRGB, immutable), `asImageBitmap()`, then `prepareToDraw()`. The docs: "this call initiates an asynchronous upload to the GPU on RenderThread".
6. **`softFade`.** A second bitmap with the same pixels and the alpha ramp of the room screen baked in: alpha 0 down to 30 % of the height, a smoothstep to 1 at 46 %. These fractions are layout tokens of the specification. Two bitmaps of about 24 KB each.

**Drawing.**
- `HomeBackdrop` draws `soft` stretched over the screen: `drawImage(image, dstSize = size, filterQuality = FilterQuality.Low)`. The docs say Low "scales using a bilinear sampling algorithm". `High` (bicubic) is excluded on purpose, because bicubic can overshoot past the source extremes and would break the worst-spot bound below.
- `RoomBackdrop` draws three things:
  1. The sharp image, clipped to the top 46 %.
  2. The header scrim as a vertical gradient rectangle (2.6).
  3. `softFade` over the whole screen.

  There is no offscreen layer and no mask. The fade lives in the alpha of a 115-pixel-tall bitmap.

Per frame that is two or three textured quads and one gradient rectangle. Nothing is blurred at draw time, and API 29 and 37 take the same path.

**Why the "rendered backdrop" is what is measured.** The text check runs on exactly the pixels of `soft` that are drawn. Bilinear filtering yields convex combinations of neighbouring texels.
- If the GPU blends linear values, the blended luminance lies between the texels' luminances.
- If it blends encoded values, then because sRGB-to-linear is convex, `Y(Σαᵢvᵢ) ≤ Σαᵢ·Y(vᵢ)`. The maximum cannot rise. The minimum can drop only when neighbouring texels differ in hue, and soft chroma is at most 0.05 after a 36 dp blur.
- Measured on the eight photos upscaled to 1080 × 2400: the minimum dropped by 0.00000 and the maximum rose by 0.00000 (`checks.log`). The 0.1 margin covers what remains.

**Rejected for the blur:**
- `Modifier.blur`. The docs: "only supported on Android 12 and above. Attempts to use this Modifier on older Android versions will be ignored". The new progressive variant (ui 1.13.0) needs API 33 for gradients and is "ignored" below. It would need a second path for API 29–30 (29–32 for the gradient), and it adds a GPU blur pass to a layer whose cost we would have to measure.
- `RenderEffect.createBlurEffect` (API 31): the same reasons.

### 2.5 The generated backdrop (the normal case, designed first)

`generatedSeed(key)`: `GeneratedSeeds[key.hashCode().mod(8)]`, where `key` is the room id's string. It is stable across reorder and rename. The table:

| Seed | Hue | Chroma |
|---|---|---|
| rose clay | 30° | 0.028 |
| clay | 55° | 0.028 |
| sand | 75° | 0.028 |
| ochre | 95° | 0.028 |
| olive | 125° | 0.028 |
| sage | 150° | 0.028 |
| teal grey | 185° | 0.022 |
| stone | 75° | 0.010 |

No hue between 200° and 330° appears, so there is no blue or purple field. A first table had 215° (slate), and in light it read as sky blue. Home's own generated backdrop is `generatedSeed("home")`.

`generatedImage(seed, dark)` fills the soft-size arrays from a formula and then runs step 5 of 2.4:
- `L(y) = top + (bottom − top)·y^1.2 + pool·exp(−d² / (2·0.22²))`
  - y is in 0..1 down the screen.
  - d is the distance from the point (0.78 W, 0.08 H), measured in screen heights.
  - top / bottom: light 0.925 / 0.845, dark 0.24 / 0.16.
  - pool: 0.03.
- `hue(y) = seed.hue − 6° + 12°·y`, and C = seed chroma.

There is no image, no blur pass and no decode: one loop over about 6 000 pixels, less work than a photo's soft image. The palette, the drawing (`HomeBackdrop`, and `RoomBackdrop` without the sharp layer), the worst-spot check and the transition are the same code as for images. The room card shows the generated image too, because it has no detail to be sharp about.

What it looks like: `generated-light.png` and `generated-dark.png`. These are calm fields: a slight fall from light to deeper, a faint glow at the upper right, and cards that lift off. Measured: `onBackdrop` 10.2–10.3:1 light and 13.8–14.0:1 dark, `onBackdropMuted` at least 6.7:1, card text 11.6–15.4:1. That is the IKEA lesson (flat room colours look finished) in natural tones, per the reference study's C5.

### 2.6 Sharp image, scrim and the worst spot

Sharp image: decoded at screen width with `ALLOCATOR_SOFTWARE`, analysed, then `copy(Bitmap.Config.HARDWARE, false)` (API 26), and the software copy is dropped. This is a second decode of the same file. The small one of 2.2 comes from ImageDecoder's own sampling, which is more faithful than shrinking the sharp bitmap 21-fold with a bilinear filter. HARDWARE is "optimal for cases, when the only operation with the bitmap is to draw it on a screen". One bitmap serves:
- the room card (a centre crop through `drawImage`'s `srcOffset` / `srcSize`)
- the room top
- the room transition

Bands (the specification fixes them as layout tokens):
- **header band**: the top 30 % of the room screen, the most the room header can take at 200 % font size with a 40-character name;
- **card band**: the bottom 42 % of the room card.

The band is used instead of the text bounds, so the result does not depend on layout or scroll position, and it is computed once.

`scrimFor(pixels, band)`:
- `ScrimSteps` = 0, 0.16, 0.32, 0.48, 0.64.
- For each step there is a precomputed table per channel: `weight_c · LIN[round(v·(1−a) + scrim_c·a)]`, 5 × 3 × 256 floats.
- One pass over the band finds, for every step, the highest luminance after compositing. Compositing is source-over in encoded sRGB, like Compose's `compositeOver` and the GPU blend.
- The first step at which `onImage` holds 4.6:1 is the scrim.
- Against pure white the needed alpha is about 0.59, so 0.64 always suffices. There is no failure path, and no step above 0.64 is needed.

The scrim is drawn as a gradient: the full alpha over the band, fading to 0 over the next 8 % (room) or 12 % (card).

Polarity: light text on a dark scrim in both themes. The measured alternative, dark text on a light scrim, needs about 0.52 on the same photos (`metrics.log`, `scrim_alternatives`). That gives no real gain for a second code path.

Measured on eight photos: 14 of 16 bands need the 0.64 step (the continuous minimum is about 0.59). The dark kitchen and lamps headers need 0.48 (continuous 0.35 and 0.40). Ratios after the scrim: 5.41–6.96:1.

**Status bar.** The app is edge-to-edge, so the status bar sits over the backdrop. Its icons follow the header text: light icons whenever the header text is light (any image header, or dark theme), dark icons otherwise, set through `WindowInsetsControllerCompat.setAppearanceLightStatusBars`. Which boolean gives which icon colour goes on the "check on a real phone" list; the doc's wording is ambiguous.

### 2.7 Legibility: every place text or an essential icon can sit

| Sits on | Computed how | Prototype worst (light / dark) |
|---|---|---|
| Card surface, details sheet | Fixed tones, checked for every seed by the test | text 15.2 / 11.6, muted 7.2 / 5.9, outline 3.6 / 3.9 |
| Soft image (Home header, status line, group titles in a room) | `onBackdrop*` solved against the worst pixel of the drawn soft image | 6.9 / 13.9 for text, 4.60 / 9.9 for muted |
| Generated backdrop | The same function on the generated pixels | 10.2 / 13.8, muted 6.7 / 9.8 |
| Sharp image (room card band, room header band) | Smallest scrim step against the brightest pixel at decode resolution | 5.41 |
| Accent fill | Solved accent tone | 4.57 |
| Accent as an icon on any surface | Sweep | 4.33 / 3.15 (never text) |
| Warning fill | Solved | 4.60 |

Light and dark are each computed. The sweep covers 72 hues × 6 seed chromas × 2 themes, with the soft image's band extremes at every hue. It found 0 failures (`sweep.log`).

### 2.8 Storage, cold start, caching

- `BackdropStore` (`:app`) keeps the image file (`files/backdrops/<room key>.jpg`, as cropped by the picker step) and `backdrops.json`.
  - The JSON holds one `BackdropRecord(seedHue, seedChroma, headerScrim, cardScrim, softRangeLight, softRangeDark)` per file. A soft range is the lowest and highest luminance of that theme's soft image, two floats.
  - Scrims do not depend on the theme, because scrim and `onImage` have the same tones in both.
  - The record is written once when an image is set, or when the area picture is first fetched.
  - When the area's `picture` is an image Home Assistant serves itself (`/api/image/serve/<id>/<size>`), `:ha-client` asks for `original`. The serve view's other sizes are only square 256 or 512 px, too small for a full-screen backdrop. What the field holds for other pictures is for the owner of `:ha-client` to check.
- **Cold start.** The palette comes from the record at once: `paletteOf(seed, accent, dark, softRange)` with the stored range. It is pure and cheap (about twenty tone evaluations), so the first frame has the same colours as every later one. The soft image and the sharp decode follow on a worker thread. Until they are ready, the backdrop shows the flat `backdrop` role, which is the band's middle tone in the seed's hue, then fades to the image over the motion token for fades. Generated backdrops need no decode and come from the same path.
- **In memory.** One `Backdrop` per (room, theme) for the rooms in view: two 24 KB soft bitmaps plus, for images, one hardware sharp bitmap. A theme change rebuilds only the soft bitmaps; the seed and scrims stay.
- **Failure.** A failed decode (corrupt or unsupported file, `IOException`) or fetch gives the generated backdrop for that room. Removing the image does the same (acceptance item 5).

### 2.9 Hooks for the room transition (that decision owns it)

- `lerp(Palette, Palette, t)` applies Compose's `lerp(Color, Color, Float)` to each role. Compose interpolates "in the ColorSpaces.Oklab color space". Measured over every pair of photo palettes at t = 0.25, 0.5 and 0.75: text and muted text on surface never drop below 6.99:1 (`checks.log`).
- The palette during the transition is a `State` read in the draw phase (`drawBehind { drawRect(palette().surface) }`). Compose's performance guide says this lets it "skip the composition and layout phases entirely".
- The card's sharp bitmap is the room's sharp bitmap. The transition scales it, and fades `softFade` from 0 to 1. No blur radius is animated.

### 2.10 Tokens

All in `:design`. Names are British-spelt glossary terms.

| Token | Value |
|---|---|
| `BackdropBlur` | 36 dp (σ); realised as `SoftScale` 8 dp per soft pixel, box radius 4, 3 passes |
| `SoftLightness` | light 0.74–0.94, dark 0.13–0.26 |
| `SoftSpread` | 2nd–98th percentile, minimum range 0.05 |
| `SoftChroma` | × 0.6, cap 0.05 |
| `SurfaceChroma` / `NeutralChroma` | 0.03 / 0.012 |
| `SeedClusters` / `SeedIterations` / `SeedMinChroma` | 5 / 10 / 0.03 |
| `GeneratedSeeds` | the 8 (hue, chroma) pairs of 2.5 |
| `GeneratedLightness` | light 0.925 → 0.845, dark 0.24 → 0.16, pool 0.03, pool radius 0.22, pool centre (0.78, 0.08) |
| `GeneratedHueDrift` | 12° |
| Tones | the table in 2.3 (two values per role) |
| `Accents` | 5 × (hue, chroma); `AccentChroma` 0.12 |
| `Warning` | hue 29°, chroma 0.15 |
| `ContrastText` / `ContrastNonText` | 4.6 / 3.0 (the brief's 4.5 plus margin, and 3) |
| `ScrimSteps` | 0, 0.16, 0.32, 0.48, 0.64 |
| Bands and fades | header band 30 %, card band 42 %, sharp fade 30–46 %, scrim fade 8 % / 12 % (layout values the specification may move) |

### 2.11 Types and APIs (sketch)

```kotlin
package io.github.hazymorning.zuhause.design.palette

public data class Seed(val hue: Float, val chroma: Float)                  // OKLCH, degrees and C

public fun seedOf(pixels: IntArray): Seed                                   // k-means in OKLab
public fun generatedSeed(key: String): Seed

public enum class Accent { Ochre, Moss, Teal, Slate, Graphite }             // names: design specification

@Immutable public data class Palette(
    val backdrop: Color, val surface: Color, val surfaceRaised: Color,
    val text: Color, val textMuted: Color, val outline: Color,
    val onBackdrop: Color, val onBackdropMuted: Color,
    val scrim: Color, val onImage: Color,
    val accent: Color, val onAccent: Color, val warning: Color, val onWarning: Color,
)
public fun paletteOf(seed: Seed, accent: Accent, dark: Boolean, softRange: LuminanceRange): Palette
public fun lerp(start: Palette, stop: Palette, fraction: Float): Palette

public class Backdrop internal constructor(
    public val seed: Seed,
    public val soft: ImageBitmap, public val softFade: ImageBitmap,
    public val sharp: ImageBitmap?,                                         // null for a generated backdrop
    public val headerScrim: Float, public val cardScrim: Float,
    internal val softRange: LuminanceRange,
)
/** Blocking; call off the main thread. Throws IOException if the file cannot be decoded. */
public fun decodeBackdrop(file: File, screen: DpSize, density: Density, dark: Boolean): Backdrop
public fun generatedBackdrop(key: String, screen: DpSize, dark: Boolean): Backdrop
```

`LuminanceRange` is an internal value class (two floats). Android APIs used:
- `ImageDecoder` (API 28): `createSource(File)`, `decodeBitmap(source) { d, _, _ -> d.setTargetSize(..); d.allocator = ALLOCATOR_SOFTWARE }`
- `Bitmap`: `getPixels`, `createBitmap(int[], w, h, ARGB_8888)`, `copy(HARDWARE, false)` (API 26), `prepareToDraw()`
- Compose: `asImageBitmap()`, `DrawScope.drawImage(..., filterQuality = FilterQuality.Low)`, `Brush.verticalGradient`, `lerp(Color, Color, Float)`, `isSystemInDarkTheme()`

Nothing needs more than API 28. `:design` gains no dependency.

### 2.12 The test

One class, `ContrastTest` in `:design/src/test/kotlin`, where the glossary puts the contrast guarantee. Plain JVM, no Robolectric, because everything tested works on arrays and Compose's `Color` value class. About 80 lines:
- `every role pair holds for every seed in light and dark`: the sweep of `sweep.log`.
- `every accent holds against every surface`.
- `a soft image never leaves its band`: random pixel arrays through `softImage`.
- `the highest scrim step holds against pure white`.
- `generated backdrops hold for every table seed`.

Each real defect found adds one regression case here.

## 3. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "Home and every room can take a full-screen backdrop from the system photo picker, cropped, stored locally. An area picture from Home Assistant is the starting value." | `BackdropStore` holds the cropped file. Picking and cropping belong to edit mode. The area picture is fetched once as `original` and treated like a picked image. Both go through `decodeBackdrop` |
| "The image is atmosphere: soft, toned and recessive behind controls, sharp only on the room card and at the top of the room. Blur must not cost frame rate." | Soft: a 36 dp blur. Toned: L mapped into a band, chroma × 0.6 capped at 0.05. Recessive: cards are always lighter than the band. Sharp only in `RoomCard` and the top of `RoomBackdrop`. The blur happens once on about 6 000 pixels; per frame it is one bilinear quad, on every API level |
| "Without an image the app looks just as finished, with a calm generated backdrop per room. This is the normal case and is designed first." | `generatedBackdrop`: eight natural seeds chosen by room id, a soft fall of light with one pool, the same drawing and checks as images. Renders in `generated-*.png` |
| "Colours derive from the backdrop through quantisation and tonal palettes in a perceptual colour space, chroma capped so tones stay natural. Surfaces and neutrals change per room." | k-means in OKLab gives the seed; roles are tones by OKLab L; chroma caps of 0.03 (surfaces), 0.012 (neutrals) and 0.05 (soft image); the seed is per room |
| "Exactly one accent colour app-wide, user-selectable, marking active state and the primary action only. Warning colours are fixed." | One `Accent` preset app-wide, with a solved tone per theme. Warning is a fixed hue and chroma, at least 50° from every preset, never derived |
| "Legibility is computed: text 4.5:1, large text and essential icons 3:1, against the rendered backdrop at its worst spot, light and dark." | Text on a backdrop is solved against the worst pixel of the drawn bitmap; text on images gets a scrim solved against the brightest pixel of its band; surface roles are checked for every seed by the test. Both themes, with a 4.6 target. Essential icons use text colours (≥ 4.6) or the outline (≥ 3) |
| "No stock Material look, no purple-blue gradients, no decorative glass" | No Material tonal scheme or HCT, no `dynamicColorScheme`. No generated hue between 200° and 330°. Cards and controls are opaque; the soft image is a backdrop, not a translucent panel; the scrim has a function (contrast) |
| "minSdk 29" | Highest API used: `ImageDecoder` (28). One path for every API level |

## 4. Cost

- **Code** (estimated from the prototype; Kotlin is a little longer than numpy):

  | File | Lines |
  |---|---|
  | `Oklab.kt` | 60 |
  | `Contrast.kt` | 50 |
  | `Seed.kt` | 60 |
  | `Palette.kt` | 100 |
  | `Backdrop.kt` | 110 |
  | Backdrop composables | 60 |
  | Tokens | 40 |
  | `BackdropStore` | 50 |
  | **Total** | **≈ 530** |
  | `ContrastTest` | 80 |

- **Dependencies:** none new.
- **Runtime.** Measured in `jvm-timing.log` on the sandbox JVM (Xeon, 2.1 GHz), not on a phone:
  - soft image and seed: 3.2–5.8 ms per image (mean 4.6)
  - header-band scrim over 1080 × 720 px: 11.2–13.0 ms (mean 11.6)
  - a phone will be several times slower

  The work runs once per image change, on a worker thread, and its result is stored. Per frame: two or three bitmap draws and a gradient rectangle, no `RenderEffect`, no offscreen layer.
- **Memory:** two soft bitmaps of about 24 KB per backdrop and theme. One hardware sharp bitmap per image in view, about 10 MB of graphics memory at 1080 × 2400.
- **Complexity:** five pure functions and two composables. The one iterative algorithm (k-means) has a fixed start and a fixed number of iterations.

## 5. How it fails, and its weaknesses

1. **The worst spot is nearly always white.** A per-pixel maximum over a band of a real photo almost always finds a clipped highlight (window, lamp, sky). 14 of 16 bands needed the 0.64 step, and the continuous minimum was about 0.59, which is the bound against pure white. The room top and the card's text band are therefore always clearly dimmed. Measuring only under the text bounds saves little: the lamps header goes from 0.40 to 0.16, and most bands do not change. Softening the definition (a "spot" of several dp averaged) would lower the scrim, but that is a reading of the brief the lead should decide, not one this option makes silently.
2. **The light-theme seam.** In light theme the dark-scrimmed sharp top fades into the pale soft image (L ≥ 0.74). Mid-fade this shows as a light haze band (`local/photo-garden.png`, third panel). Dark theme has no seam. The fade length and position are layout tokens the specification can tune; the seam does not go away completely.
3. **The soft image is not faithful in light theme.** Percentile normalisation into a narrow light band turns a night photo into a pale wash, and the photo's own brightness is lost. Its colours and large shapes remain (`local/soft-light-before-after.png`: the first version with a narrower band and no normalisation lost even those).
4. **The seed choice is an argmax.** Near a tie it can flip between two clusters. The kitchen's seed was 64°, 0.030 (wood) in the Python prototype at 45 × 100 px and 51°, 0.076 (fire) in the Java port at 51 × 114 px, which also differ in their start. One image on one phone always gives the same seed, but a re-crop can change it visibly.
5. **Generated hue collisions.** Eight seeds picked by hash give two neighbouring rooms the same seed with a 1 in 8 chance per pair. Choosing by room order would avoid that, but then colours change when the user reorders rooms. This option keeps stability.
6. **Banding is unverified.** Generated and soft fields span only 27–40 distinct 8-bit levels down a screen (`checks.log`). The renders look smooth at 1 px per dp, and there is no dithering in this approach. Check on a real phone, especially in dark theme on OLED.
7. **Magnification ×21.** The soft image is magnified about 21 times. It is smooth in the renders because the 36 dp blur comes first. Bilinear interpolation is piecewise linear, so a trained eye may see faint diagonal structure on a large phone. Check on a real phone.
8. **The accent in dark is only 3.15:1 against surfaces.** It can fill and mark, but never be a text colour. That is a rule the specification and code review must hold.
9. **Hand-picked tones.** Roles are fixed tones, not derived from a contrast curve. A new role needs a tone and a line in the test. The sweep test is the safety net, not the algorithm.
10. **Surfaces differ only subtly between rooms** (chroma ≤ 0.03). Rooms are told apart mainly by their backdrops. A critic may find the surfaces too alike; raising `SurfaceChroma` to 0.04 still passes the sweep (tightest pair: outline 3.64:1 light, 3.83:1 dark), but was not rendered.
11. **Not measured on a phone:** timing, the GPU blend mode (the bound holds either way), status-bar icon polarity, Ultra HDR photos (whether the sharp image can render brighter than the SDR pixels analysed), and transparent PNGs (composited over the `backdrop` tone before analysis; not prototyped).
12. **A failure is a quiet fallback.** A decode failure shows the generated backdrop without telling the user. Whether edit mode should say "this image could not be read" is the specification's call.

## 6. Evidence

- **Prototype:** eight CC0 photos (bright windows, a saturated blue room, dark rooms with lamps and fire, gardens with sky) and all eight generated seeds, in light and dark, through the full mechanism. I looked at every render:
  - Generated backdrops read as calm, finished fields in both themes (`generated-*.png`).
  - Photos keep their atmosphere in dark and become a pale, recognisable wash in light.
  - Weaknesses 1–3 are visible in the `local/` panels.
- **Numbers:**
  - Sweep: 0 failures.
  - Measured on photos: `onBackdrop` ≥ 7.05 (light) and ≥ 14.07 (dark); `onBackdropMuted` ≥ 4.66 (light) and ≥ 10.04 (dark); sharp bands ≥ 5.41 after the scrim.
  - Bilinear bound: drift 0.00000.
  - Palette interpolation: ≥ 6.99:1 throughout.
- **Iteration recorded:**
  - First run: light band 0.80–0.93, generated chroma 0.035 with a 215° hue, an accent tone per theme, dark surface 0.25. Too pale; one sky-blue field.
  - Second: wider light band with normalisation; 215° replaced by stone; generated chroma lowered; one accent tone for both themes; dark surface 0.24.
  - Third: dark surfaces moved above the band (at 0.24 they sat inside it, and cards did not lift). That made the single accent tone fail 3:1 against the lighter dark surfaces (2.33–2.36:1), so the accent went back to a solved tone per theme.
- **Sources:** `sources.txt` (Android, Compose and AndroidX sources, WCAG 2.2, CSS Color 4, Home Assistant core).

## 7. Alternatives considered within this option, and why not

- **`Modifier.blur` / `RenderEffect`.** API 31+ (progressive blur 33+) and ignored below, so a second path for API 29–30 is unavoidable, and every frame gets a GPU blur pass. The CPU soft image is one path and free per frame.
- **Material colour utilities (HCT, `QuantizerCelebi`, `DynamicScheme`).** They are `@RestrictTo(LIBRARY_GROUP)` inside Material Components. Using them means vendoring thousands of lines, and their tonal schemes are the stock Material look the brief forbids.
- **`androidx.palette`.** It uses median cut on an RGB 5-5-5 histogram, not a perceptual space, and adds a dependency.
- **A full 13-tone ramp per hue, like Material.** Only about ten tones are used, so ten numbers in a table are less code than a ramp generator plus a lookup.
- **Solving every role against contrast curves.** Only the roles whose background is unknown in advance (on the backdrop, over images) are solved. The rest are fixed and proven by the sweep.
- **Dark text on a light scrim, or choosing polarity per image.** It saves about 0.07 of alpha (0.52 instead of 0.59) and adds a code path.
- **Text-bounds regions instead of bands.** These depend on layout, font scale and scroll, so they would need recomputing on the fly. They save little (weakness 1).
- **Dithering.** Not needed unless the phone check shows banding. Dithering the 52-pixel soft image itself would not help, because it is magnified 21 times, and a higher-precision bitmap (`RGBA_F16`) would still be quantised to 8 bits on output. The fix would be a small tiled noise texture drawn over the backdrop at full resolution, at about one code value: one more draw per frame. Not prototyped.

## 8. Open points for others

- **Glossary:** this option needs one new term. **Seed** (`Seed`): "the one hue and chroma a backdrop is reduced to; the palette follows from it". Forbidden: source colour, key colour, dominant colour, base colour. "Band", "soft image" and the scrim steps stay token names.
- **Design specification:**
  - accent preset names and the final set (German and English copy);
  - the band and fade fractions;
  - whether the room card shows the same region as the room top (smoothest transition) or a centre crop;
  - edit-mode copy for an unreadable image.
- **Lead:** whether "worst spot" means the worst pixel (this option, which in practice means a scrim of about 0.6 on photos) or the worst area of a few dp.
- **Check on a real phone:** banding of the soft and generated fields; bilinear magnification; status-bar icon polarity; timings; Ultra HDR photos.
