# Option 1: HCT tonal ramps from a Celebi seed, a soft backdrop baked once, contrast solved on the baked pixels

Decision: **Palette algorithm, generated backdrops, legibility and blur**. Proposer 1 of 3. Angle: the conventional, proven approach that mature Android apps and the Android team recommend today. Seed: HCT as in Material Color Utilities (Celebi quantiser, scoring, tonal palettes); decide between a library and own code for the small part needed.
Written 2026-11-30. Evidence: `evidence/decisions/palette/option-1/`. It holds the prototype (`prototype/`), its logs and `report-*.json`, renders of our own instance pictures, synthetic stress images and generated backdrops (`renders/`), a JVM timing and a DEX size of the ported code, and `sources.txt` with every line relied on. Renders made from the eleven downloaded photos stay in the ignored `photos/` folder. They are third-party material, so only their numbers (`report-photos.json`) and their licences (`photos.tsv`) are committed.

## In one paragraph

This is what Android itself does with a wallpaper, applied to a room. When a backdrop image arrives (the area picture, or a photo the user picked and cropped), one background job runs once. It downscales the image to an area of 112×112 px, quantises it with Celebi into 128 clusters, and scores the clusters with MCU's `Score` to pick one seed colour. From the seed's HCT hue it builds three low-chroma tonal ramps: neutral, neutral variant and tint. Chroma is capped at 6, 10 and 12. These ramps give the room its surfaces, its neutrals and the tone of its backdrop. The image never supplies an accent or a "primary". The same job bakes the soft backdrop into a small bitmap, one per theme: screen size / 8, Gaussian blur σ = 4 px (≈ 12 dp on screen), saturation 0.75, then a scrim in the room's tint. The scrim alpha is the smallest one at which the theme's on-backdrop text reaches 4.6:1 against the worst pixel of that bitmap. The job also solves the alpha of the dark image scrim behind the light text on the sharp image (room card name, room title). Everything is stored with the image. At run time nothing is blurred or measured: the app draws one bitmap scaled up with bilinear filtering, plus the sharp image where it must be sharp. Without an image, a generated backdrop is computed into the same small bitmap: a calm field in one of eight natural hues, light falling from the top, one soft pool of light, dithered. It goes through the same pipeline and the same contrast check. The accent (five user choices) and the warning colour are fixed tonal ramps. Every pair that does not involve the backdrop meets its ratio by tone arithmetic alone, the property HCT is built for. Measured on 4 instance pictures, 5 synthetic stress images and 11 real photos: the worst text spot on every rendered backdrop is ≥ 4.60:1, and ≥ 4.59:1 halfway through any cross-fade. The cost is a port of about 2,000 lines of MCU Kotlin (≈ 25 KB DEX after R8) and 85 ms of JVM time per image, spent once.

## 1. Data flow

```
 area picture (HA, REST)          photo picker (PickVisualMedia)         no image
 /api/image/serve/<id>/original   copy to app storage at once            |
         |                         user crops to screen aspect           |
         +------------+--------------+                                   |
                      v                                                  v
        :app BackdropStore.add(roomId, bytes)                  generatedBackdrop(index, screen)
          ImageDecoder: decode, crop, store sharp JPEG                    | (cheap, not stored)
                      |                                                   |
                      v   Dispatchers.Default, once per image             |
        :design prepareBackdrop(pixels, w, h): PreparedBackdrop           |
          1 analysis pixels (area 112²) -> Celebi(128) -> Score -> seed   |
          2 soft bitmap per theme: /8, blur σ4, saturation .75, scrim α*  |
          3 image scrim α* for the title band and the room-card band      |
                      |                                                   |
                      v                                                   |
        backdrops.json (BackdropRecord) + backdrop_<n>_soft_{light,dark}.png
                      |                                                   |
          ------------+-------------- run time ----------------------------+
                      v
        paletteOf(seed, theme, accent): Palette     (sub-millisecond, on any thread)
        Backdrop(...) composable: drawImage(soft, bilinear) [+ sharp image, + image scrim brush]
```

- **When it runs.** When a picked image is confirmed. When an area picture is first seen or its `picture` path changes. When the algorithm version in the record differs from the app's. Never on the first frame, never per frame, never on a theme or accent change. Both themes are baked up front, so switching the system theme is instant.
- **Cold start.** The record holds the seed and the solved alphas. The palette is rebuilt from the seed, a few `TonalRamp.tone()` calls. The soft bitmap is a 135×300 PNG of about 30–60 KB and decodes in a few milliseconds next to the last known state. Nothing waits for quantisation.
- **First sign-in.** Rooms appear at once with generated backdrops. Each area picture is fetched, prepared and swapped in, its palette and backdrop cross-fading with the room-transition easing. This is the only time a palette changes by itself. It is a cost of keeping the first frame instant.
- **Reset and remove** (brief 3.2, acceptance 5). "Remove image" is a user change that sets the generated backdrop. "Reset" drops the change, so the area picture, if any, comes back. Removing deletes the files and the record.

## 2. The palette algorithm

### 2.1 Analysis input

The stored sharp image is decoded with `ImageDecoder.setTargetSize` (API 28) to an area of at most 112×112 px, keeping its aspect: 75×167 for a 20:9 crop. The allocator is `ALLOCATOR_SOFTWARE`, so the pixels can be read. 112² is `WallpaperColors.MAX_WALLPAPER_EXTRACTION_AREA`, the size Android uses for the same job (`WallpaperColors.java:93,97`).

### 2.2 Quantisation: Celebi, 128 clusters

`quantise(pixels, maxColours = 128): Map<Int, Int>` is MCU's `QuantizerCelebi`. A Wu quantiser in RGB seeds a weighted k-means (WSMeans) that runs in CIE L\*a\*b\*: at most 10 iterations, stopping below a movement of 3.0 (`QuantizerWsmeans.kt:36-37`). The random generator has a fixed seed (`:55`), so the same pixels always give the same clusters. 128 is what both Android (`WallpaperColors.java:219-231`) and MDC (`DynamicColorsOptions.java:165`) use. L\*a\*b\* is a perceptual colour space, which meets the brief's "quantisation ... in a perceptual colour space".

### 2.3 Seed: `Score`, with our own fallback

`seed = score(counts, desired = 4, fallback = mostPopulousCluster, filter = true).first()`. This is MCU's `Score` unchanged (`Score.kt:33-38`, 71). It drops clusters below chroma 5 or whose hue neighbourhood holds less than 1 % of the image. It ranks the rest by 0.7 × hue-neighbourhood proportion plus a chroma term towards 48. Two deviations from the library defaults:
- **Fallback.** MCU falls back to Google Blue `#4285F4` (`Score.kt:42`), SystemUI to `#1B6EF3` (`ColorScheme.java:49`). For a home that blue is exactly the "purple-blue" look the brief forbids. Ours falls back to the most populous cluster. A black-and-white photo therefore yields a grey palette, as `living-mono` does (C 2.8 → neutral chroma 0.35).
- **Not the dominant colour.** I tried the most populous cluster as the seed for every image. It is often a shadow or a white wall: the dominant cluster of `garden-lawn` is `#0C0C0A`, that of `kitchen-white` `#F0F0F0`. `Score` chose the wall beige `#C9B9A6` over the terracotta sofa in `living`, and the olive column over the red cushions in `living-colourful`. That is the room's atmosphere, not its loudest object.

Only the seed's **hue** and **chroma** are used, never its tone.

### 2.4 Tonal ramps and the chroma cap

From the seed `(h, c)`, with `TonalRamp` the port of MCU's `TonalPalette`:

| Ramp | Hue | Chroma | Basis |
|---|---|---|---|
| neutral | h | min(c / 8, **6**) | MCU CONTENT/FIDELITY neutral is c / 8 (`ColorSpec2021.kt:1203-1205`); TONAL_SPOT uses 6 (2021) or 5 on phones (2025) |
| neutral variant | h | min(c / 8 + 4, **10**) | MCU CONTENT neutral variant is c / 8 + 4 (`:1226-1228`) |
| tint | h | min(c / 3, **12**) | ours: the scrim baked into the soft backdrop, and the image scrim |
| accent | fixed per choice (2.6) | ≤ 40 | user's choice, app-wide |
| warning | 28 | 60 | fixed |

The caps are the brief's "chroma capped so tones stay natural". A lime-green lawn (`garden-lawn`, C 53) gets neutrals at C 6 and a tint at C 12: cream and pale sage, not green. Of the 20 test images only two reach the neutral cap (`garden-lawn` and the synthetic purple-blue); the real rooms land between C 0.35 and 4.6. MCU's `DislikeAnalyzer` (dark yellow-greens) is not applied: it acts on accent-like colours at tone < 65, and our ramps run below chroma 12.

### 2.5 Colour roles and tones

A room's `Palette` holds these roles, one set per theme. Tones are fixed, so the ratios below hold for **every** room and every accent. In HCT, WCAG contrast depends only on tone (`Contrast.ratioOfTones`, `Contrast.kt:116`). Ratios were computed with the MCU port and checked on the rendered colours (`report-instances-synthetic.json`, `pairs`).

| Role | Ramp | Light | Dark | Guaranteed pairs (light / dark) |
|---|---|---|---|---|
| `backdropScrim` | tint | 94 | 8 | baked into the soft backdrop, alpha solved (§5) |
| `onBackdrop` | neutral | 10 | 94 | ≥ 4.6 against the worst pixel of the soft backdrop (§5) |
| `surface` (card at rest) | neutral | 98 | 18 | – |
| `surfaceRaised` (sheet) | neutral | 100 | 24 | – |
| `onSurface` | neutral | 10 | 94 | 16.3 / 12.0 on surface; 17.1 / 9.9 on raised |
| `onSurfaceVariant` | variant | 30 | 80 | 8.9 / 8.2 on surface; 6.8 on dark raised |
| `outline` (essential non-text) | variant | 50 | 60 | 4.3 / 4.4 on surface; 3.6 on dark raised |
| `accent` | accent | 40 | 80 | 6.2 / 8.2 on surface; 6.5 / 6.8 on raised |
| `onAccent` | accent | 100 | 20 | 6.5 / 7.7 on accent |
| `accentContainer` | accent | 90 | 30 | carries an `accent` mark at 5.0 / 5.5 |
| `onAccentContainer` | accent | 10 | 90 | 13.3 / 7.2 |
| `warning`, `onWarning` | warning | 40, 100 | 80, 20 | 6.2 / 8.2 on surface; 6.5 / 7.7 |
| `imageScrim` | tint | 6 | 6 | under `onImage` on sharp images, alpha solved (§5) |
| `onImage` | neutral | 99 | 99 | 18.1 on the scrim colour itself; ≥ 4.6 at the worst pixel (§5) |

`accentContainer` against `surface` is only 1.2 / 1.5. A state shown by the container fill alone would fail WCAG 1.4.11. The on state therefore always carries an `accent` element (an icon fill or a track), at 5.0 / 5.5 against the container. This is a rule for the component specification.

### 2.6 Accent and warning

There is exactly one accent, app-wide, chosen by the user from five ramps. None is purple, and no chromatic one lies within 40° of hue of the warning colour (graphite is near-grey), so an active state never reads as a warning. Prototype: `renders/accents.png`.

| Accent | Hue | Chroma |
|---|---|---|
| amber | 70 | 40 |
| moss | 130 | 36 |
| teal | 190 | 32 |
| ocean | 235 | 36 |
| graphite | 60 | 4 |

The warning ramp is fixed: H 28, C 60, red-orange. It is never derived and never the accent. Because accent and warning tones are fixed against surfaces whose tones are fixed, room changes cannot break them.

### 2.7 What keeps it from looking like stock Material

The image only tints neutrals (C ≤ 6–12). There is no seed-hued "primary", no secondary or tertiary ramp, no tonal "container" in the room's colour, and none of Material's 40-odd dynamic roles. Surfaces are near-white or near-black in the room's hue, the only saturated colour on screen is the user's accent, and the image itself carries the room's colour. A purple-blue photo (`synthetic/purple-blue`) gives faintly lavender neutrals (`#FCF8FF`). That is the user's own image showing through, not a gradient the app invents.

## 3. The generated backdrop

This is the normal case, and it is designed first. It is computed straight into the soft-bitmap format (screen / 8) and drawn by exactly the same code as an image's soft bitmap. The room card shows it too, since it has no detail to be sharp about.

- **Hues.** Eight natural seeds (HCT hue, tint chroma). Nothing lies between hue 250 and 330, the blue-violet-to-magenta band:

  | stone | sand | linen | olive | sage | eucalyptus | slate | clay |
  |---|---|---|---|---|---|---|---|
  | 60, 3 | 75, 8 | 90, 5 | 105, 8 | 140, 7 | 175, 6 | 220, 5 | 50, 8 |

  Each seed's neutral and variant ramps follow §2.4 with seed chroma = 3 × tint chroma. Home always uses *stone*.
- **Which room gets which.** `index = floorMod(roomId.hashCode(), 8)`, where `String.hashCode` is specified and stable across runs. If the room before it in the current room order has the same index, the room takes the next index. A room keeps its colour for life unless such a collision appears or disappears. It is not tied to the room's position, which changes with use.
- **The field.** Tone at a soft-bitmap pixel (u, v ∈ 0..1): `t = base + span·(0.5 − v) + pool·exp(−(d / 0.35)²)`. Here d is the aspect-corrected distance to a pool centre at u₀ = 0.2 + 0.6·(k & 0xFF)/255 and v₀ = 0.08 + 0.22·((k >> 8) & 0xFF)/255, where k = CRC32 of the room's key. Light theme: base 88, span 6, pool 4, giving tones of about 85–95. Dark theme: base 10, span 4, pool 3, about 8–15. The colour at tone t is the tint ramp, interpolated in linear sRGB between steps of 0.25 tone. It is dithered by ±½ LSB of deterministic noise when quantised to 8 bits, so it does not band.
- **Why this shape.** It reads as a softly lit wall, which suits "calm" and "atmosphere". There is no illustration, no shape, and no second hue that could turn into a two-colour gradient.
- **Cost.** One pass over 40k pixels with a ramp lookup each, plus 401 `tone()` calls for the lookup table. Not timed; it is lighter than the soft-bitmap pass over the same size (about 16 ms per theme on the JVM, blur included). It is not stored, but recomputed when needed and cached in memory.
- **Legibility.** The same measurement as §5. The worst `onBackdrop` ratio is 11.5 (light) and 13.1 (dark) across all 16 renders (`renders/generated-light.png`, `generated-dark.png`).

## 4. The soft, toned backdrop, and why blur costs no frames

### 4.1 Baked once

`prepareBackdrop` produces one soft bitmap per theme from the stored sharp image:
1. **Downscale** to screen / 8 (135×300 on 1080×2400) with `ImageDecoder.setTargetSize`.
2. **Blur**: separable Gaussian, σ = 4 px at that size (radius 12), clamped at the edges. On screen that is σ ≈ 32 px ≈ 12 dp. It is plain Kotlin on three `FloatArray`s.
3. **Desaturate**: `ColorMatrix.setSaturation(0.75)` semantics (luma 0.213 / 0.715 / 0.072), applied to the float arrays.
4. **Tone**: `out = (1 − α)·pixel + α·backdropScrim`, with α solved as in §5, at least 0.40 (light) or 0.50 (dark), the token that keeps the image recessive.
5. **Store** as 8-bit ARGB PNG (`backdrop_<n>_soft_light.png`, `..._dark.png`).

### 4.2 Drawn every frame: nothing but bitmaps

- **Soft region.** `drawImage(soft, dstSize = screen, filterQuality = FilterQuality.Low)`, which is bilinear: the only filter the framework does (`AndroidPaint.android.kt:278`). The soft layer is fixed to the window; content scrolls over it.
- **Sharp regions.**
  - *Room card*: `drawImage` of the card's source rect of the sharp bitmap.
  - *Room top*: the sharp bitmap through a `ShaderBrush` of `ComposeShader(BitmapShader(sharp), LinearGradient(alpha mask), BlendMode.DST_IN)`. That constructor is API 29, our minSdk (`ComposeShader` reference). The mask is 1 down to `sharpEnd` (token, 0.26 H), then a smoothstep to 0 at `softStart` (0.40 H). One draw, no offscreen layer. The sharp layer belongs to the room header and scrolls with it, so scrolling content never lies under the sharp region's fade.
- **Image scrim** (§5). A vertical `Brush.verticalGradient` with 16 stops: flat across the text band, then a smoothstep fade over 0.12 H (room title) or 0.30 × card height (room card). One rect draw. A hard band edge showed as a visible stripe in the first prototype round; the eased fade removed it.
- **Room transition.** Per frame:
  - the Home and room soft bitmaps cross-fade (two bitmap draws, alpha);
  - the sharp image's destination rect grows from the card rect to the screen (one draw, source rect from card crop to full);
  - the image scrim follows;
  - colour roles `lerp` from the Home palette to the room palette. Compose `lerp` interpolates in Oklab (`Color.kt:542-546`).
  Colours are read in the draw phase (`drawBehind`, `BasicText(color = ColorProducer)`, `BasicText.kt:100`), so a moving palette invalidates drawing, not composition. Peak cost is three textured full-screen draws, with no blur, layer or allocation per frame.
- **Upload.** Sharp bitmaps are decoded on a worker thread (`ALLOCATOR_SOFTWARE`, so `BitmapShader` works without a hardware-bitmap question). Each is followed by `Bitmap.prepareToDraw()`, which "initiates an asynchronous upload to the GPU on RenderThread", so the first frame of a transition does not upload 10 MB.

### 4.3 Why not live blur

| Way | minSdk 29 | Per-frame cost | Verdict |
|---|---|---|---|
| `Modifier.blur(radius)` / `RenderEffect.createBlurEffect` | API 31+; "Attempts to use this Modifier on older Android versions will be ignored" (`Blur.kt:92-93`) | GPU blur of a full-screen layer each time it is invalidated | fails 29–30; costs frames during the transition |
| Compose 1.13 progressive `Modifier.blur { }` | uniform API 31+, gradients API 33+, "Below these versions the modifier is ignored" (`Blur.kt:167-169`) | same | fails 29–32 |
| RenderScript `ScriptIntrinsicBlur` | deprecated since Android 12; "may execute only on the CPU" | – | deprecated |
| RenderScript Intrinsics Replacement Toolkit | works | none if used once | not on Maven; the guide says to download it and build the native module. We have no NDK, and it is a native dependency for a 40k-pixel job |
| **Bake once in Kotlin (this option)** | all levels, identical output | **zero** | chosen |

The backdrop is a still image, and only the user's crop changes it. Blurring it on every frame would spend GPU time to reproduce the same pixels.

### 4.4 Memory and storage

- Soft bitmap: 135×300×4 = 162 KB per theme.
- Sharp bitmap at screen size: 10.4 MB on 1080×2400, kept in an `LruCache` of three (current room and the cards beside it) = 31 MB of native heap.
- On disk per room (estimated, not measured on device): sharp JPEG (quality 90) about 0.3–0.6 MB, two soft PNGs about 30–60 KB each, and a record of under 200 bytes.

## 5. Legibility computed: the contrast guarantee

Definitions are WCAG 2.2: contrast `(L1 + 0.05) / (L2 + 0.05)`, sRGB relative luminance with the 0.04045 threshold. Text needs 4.5:1. Large text (≥ 18 sp, or ≥ 14 sp bold, per Android's accessibility guide) and essential icons need 3:1.

**Where text can sit, and how each place is guaranteed:**

1. **On a surface** (cards, sheets): by tones (table in §2.5). This needs no measurement and is the same in every room.
2. **On the soft backdrop**: Home header, group titles, empty-state lines. The baked bitmap is what the screen shows, so the worst spot is a pixel of that bitmap. The prepare step finds the smallest α ≥ α_min for which `onBackdrop` reaches **4.6** against every pixel, by bisection (12 steps), each pixel quantised to 8 bits as stored. For dark text the darkest pixel is worst, for light text the lightest. Requiring 4.6 instead of 4.5 covers bilinear interpolation. Between two pixels the GPU blends gamma-encoded values, and because the transfer curve is convex an interpolated colour can be slightly darker than both neighbours. On all 20 images the worst ratio of the bitmap scaled ×8 equals the bitmap's to two decimals (`report-*.json`, `soft_worst_bitmap` vs `soft_worst_rendered`), and the 0.1 margin is never used up.
3. **On a sharp image** (room card name and line, room title and line): `onImage` T 99 over an `imageScrim` T 6 gradient. Its alpha is solved the same way, but over the **full-resolution** pixels of the text band, because a sharp image has small highlights that the soft bitmap averages away. The band is a token: the room header's maximum height at 200 % font size, and the card's bottom text area. The text band lies wholly inside the scrim's flat part, which the drawing guarantees. Image text is light in both themes. Darkening a photo keeps it a photo; lightening it to carry dark text turned the top of the room milky in the first prototype round (`photos/round-1/`, local only). So these alphas are theme-independent: one per band.
4. **On a generated backdrop**: the theme's `onBackdrop`, measured like 2, with α_min = 0. In practice nothing is needed: worst 11.5 / 13.1.

In tones the guarantee reads simply. At text T 10, every backdrop pixel must reach tone ≥ 55.7. At T 94, ≤ 44.7. Under `onImage` T 99, ≤ 48.2 (MCU `Contrast.lighter/darker`). That is how the specification can state it.

**Large text and icons.** Text on the backdrop is held to 4.5 regardless of size, which is stricter and keeps one rule. Essential icons on surfaces use `onSurface` (≥ 9.9) or `outline` (≥ 3.6). On the backdrop they use `onBackdrop` or `onImage` and inherit the 4.6.

**Light and dark.** Both soft bitmaps and both alphas are solved at prepare time. Image-band alphas are shared. The contrast guarantee test (below) runs both.

**Mid-transition.** In every ordered pair of the 11 photo backdrops, and of the 9 own and synthetic ones, I cross-faded the soft bitmaps and lerped the text colour in Oklab at ¼, ½ and ¾. The worst ratio was 4.596 (light) and 4.593 (dark), above 4.5 (`transition-check.log`).

**Status bar.** Over a sharp room top the status bar sits on the image scrim, so its icons are light in both themes (`WindowInsetsControllerCompat.isAppearanceLightStatusBars = false`). Elsewhere they follow the theme.

**The contrast guarantee test** (`:design`, `src/test/kotlin`, JVM, `ContrastGuaranteeTest`) runs `prepareBackdrop` on:
- synthetic worst cases built in the test: pure white, pure black, a 6-px black-and-white checker, a dark field with 10-px white highlights, and a saturated purple-blue;
- the four tidy-instance area pictures as small test resources (drawn by our own code, so committable);
- all 8 generated backdrops.

It asserts, in light and dark, `worstRatio(rendered, onBackdrop) ≥ 4.5`, where `rendered` is the bitmap scaled ×8 bilinearly as the GPU does. It asserts the same for each image band at its solved alpha, and every pair in the §2.5 table. A second, small test checks the port against MCU's own expected values (tones of blue, the `Score` scenarios, Celebi on 1R 1G 1B, `ratioOfTones` at the extremes = 21). A silent error there would break the guarantee. These vectors pass against the Python port (`verify-port.log`) and must pass against ours.

## 6. How each quoted rule is met

| Brief rule (verbatim) | How |
|---|---|
| "Home and every room can take a full-screen backdrop from the system photo picker, cropped, stored locally. An area picture from Home Assistant is the starting value." | `PickVisualMedia(ImageOnly)` (androidx.activity, already a dependency). It falls back to `ACTION_OPEN_DOCUMENT` where the picker is missing. Access lasts only "until the device is restarted or until your app stops", so the bytes are copied at once. The crop is stored at screen size. The area picture's stored path `/api/image/serve/<id>/512x512` is rewritten inside `:ha-client` to `/original`. Valid sizes are only 256 and 512, and `original` is served as uploaded (`image_upload/__init__.py:30,194-219`). |
| "The image is atmosphere: soft, toned and recessive behind controls, sharp only on the room card and at the top of the room. Blur must not cost frame rate." | §4: blur σ 12 dp, saturation 0.75, a tint scrim of at least 40 % (light) or 50 % (dark). Sharp only in the room card and the header's sharp layer. Zero blur per frame: it is baked once. |
| "Without an image the app looks just as finished, with a calm generated backdrop per room. This is the normal case and is designed first." | §3: eight natural hues, a lit-wall field, dithered. It goes through the same pipeline, the same drawing and the same guarantee as an image. Renders: `generated-*.png`, `home-*.png`. |
| "Colours derive from the backdrop through quantisation and tonal palettes in a perceptual colour space, chroma capped so tones stay natural. Surfaces and neutrals change per room." | §2: Celebi in L\*a\*b\*, Score, HCT tonal ramps; caps 6 / 10 / 12; every surface and neutral role comes from the room's ramps. |
| "Exactly one accent colour app-wide, user-selectable, marking active state and the primary action only. Warning colours are fixed." | §2.6: five fixed accent ramps, never derived from a backdrop; a fixed warning ramp. The palette exposes accent roles only for on-state and the main action; the component specification enforces where they are used. |
| "Legibility is computed: text 4.5:1, large text and essential icons 3:1, against the rendered backdrop at its worst spot, light and dark." | §5: solved and measured on the pixels that are drawn, at the worst pixel, both themes, with a margin for interpolation. A test guards it. |
| "No stock Material look, no purple-blue gradients, no decorative glass" | §2.7: no seed-coloured primary; no generated hue in 250–330; no blue fallback; cards are opaque surfaces, nothing blurs what lies behind it live. |
| "minSdk 29" | Every API used exists at 29: `ImageDecoder` 28, the `ComposeShader` BlendMode constructor 29, `Bitmap.prepareToDraw`. Blur and saturation are plain Kotlin. Nothing branches on SDK level. |

## 7. Library or own code

| Candidate | Verdict | Why |
|---|---|---|
| `com.google.android.material:material` 1.14.0 (MDC), which contains MCU's Java | no | Every class in `color.utilities` is `@RestrictTo(LIBRARY_GROUP)` (`QuantizerCelebi.java:37`, `Hct.java:44`). Lint's RestrictedApi fails our warnings-as-errors build. It would also pull in the View-based Material components for one function. |
| `DynamicColorsOptions.setContentBasedSource(Bitmap)` (MDC) | no | It produces View theme overlays on API 31+ only (`DynamicColors.java:399-401`), and the stock Material roles. |
| Compose Material 3 `dynamicLightColorScheme` | no | System wallpaper, API 31+. Not an arbitrary image. |
| `WallpaperColors.fromBitmap` (API 27) | no | The quantiser differs by device class (low-RAM devices use VariationalKMeans, `WallpaperColors.java:212-216`), I did not check older platform versions, `getAllColors()` is `@hide`, and there are no ramps. It is still the best evidence that Celebi + Score is the Android team's own pipeline. |
| `androidx.palette` 1.1.0 | no | Median cut in RGB with 5 bits per channel (`ColorCutQuantizer.java:33,50`), HSL targets, no tonal ramps: not a perceptual colour space. 1.1.0 changed only nullability annotations. |
| Third-party MCU ports on Maven Central (`com.materialkolor:material-color-utilities` 3.0.0-beta01, others alpha) | no | They are betas or alphas from single maintainers, and a dependency for about 2,000 lines we can own outright. |
| MCU has no published Kotlin or Java artifact | – | The README lists Kotlin with no location and the repository has no build files. Google Maven's `com.google.android.material` group has no colour-utilities artifact. |
| **Port the needed MCU Kotlin subset into `:design`** | **yes** | Apache-2.0; about 2,000 code lines; ours to read, test and keep warning-free |

**What is ported** (MCU commit `0f07b68`, `kotlin/`). Into `io.github.hazymorning.zuhause.design.palette`, all `internal`, with glossary names:

| MCU | Ours | Notes |
|---|---|---|
| `hct/Hct`, `Cam16`, `HctSolver`, `ViewingConditions` | `Hct`, `Cam16`, `HctSolver` | default viewing conditions only; UCS and distance functions dropped |
| `palettes/TonalPalette` | `TonalRamp` | "palette" means the room's role set in our glossary |
| `quantize/QuantizerWu`, `QuantizerWsmeans`, `QuantizerCelebi`, `PointProviderLab` | `WuQuantiser`, `KMeansQuantiser`, `quantise()`, `LabPoints` | "Provider" is a banned name word; British spelling |
| `score/Score` | `scoreSeeds()` | default fallback removed: the caller must pass one |
| `utils/ColorUtils`, `MathUtils` | `Srgb.kt`, `Degrees.kt` | "Utils" is a banned name word |
| `contrast/Contrast` | `Contrast` | `ratioOfTones`, `lighter`, `darker` |

**Obligations.** Apache-2.0 §4 requires keeping Google's copyright header in each ported file, marking each as changed, and giving recipients a copy of the licence. MCU has no NOTICE file. In the APK that is `assets/licenses/material-color-utilities.txt`; in the repository, the licence text next to the ported files. The brief bans "prose files" in the repository. A licence is a legal requirement, not prose, but this is a call for the lead to confirm. If it is refused, the fallback is our own implementation from the published maths (CAM16, Wu 1991, Celebi 2011), held to the same test vectors. Expect about a week more and more risk in `HctSolver`.

**Static analysis.** detekt `allRules` will object to the ported numeric code (MagicNumber, LongMethod, ComplexCondition in Wu and HctSolver). Constants become named properties, which `MagicNumber` ignores. HctSolver's tables stay tables, with one file-level suppression and its reason ("CAM16 inverse tables from MCU, verified by test vectors"). That is a stated-reason suppression, which the brief allows.

## 8. Types and APIs

`:design` (Android library; depends on nothing of ours):

```kotlin
package io.github.hazymorning.zuhause.design.palette

public enum class Accent { Amber, Moss, Teal, Ocean, Graphite }
public enum class Theme { Light, Dark }        // the glossary's Theme; from isSystemInDarkTheme()

@Immutable public class Palette(               // existing stub, extended to the roles of §2.5
    public val surface: Color, public val surfaceRaised: Color, public val onSurface: Color,
    public val onSurfaceVariant: Color, public val outline: Color, public val onBackdrop: Color,
    public val imageScrim: Color, public val onImage: Color, public val accent: Color, public val onAccent: Color,
    public val accentContainer: Color, public val onAccentContainer: Color, public val warning: Color, public val onWarning: Color,
)

/** What prepareBackdrop computes once per image; stored by :app, small enough to keep in memory. */
public class PreparedBackdrop(
    public val seed: Int,                       // ARGB; only its hue and chroma are used
    public val soft: Map<Theme, IntArray>,      // screen/8 pixels, ARGB
    public val softWidth: Int, public val softHeight: Int,
    public val imageScrimTitle: Float, public val imageScrimCard: Float,   // solved alphas, theme-independent
)

public fun prepareBackdrop(pixels: IntArray, width: Int, height: Int, screen: IntSize): PreparedBackdrop   // worker thread
public fun generatedBackdrop(index: Int, screen: IntSize): PreparedBackdrop                              // index 0..7
public fun paletteOf(seed: Int, theme: Theme, accent: Accent): Palette                                   // any thread
```

`design.component.Backdrop(soft: ImageBitmap, sharp: ImageBitmap?, sharpRect: Rect, imageScrim: Float, modifier)` draws §4.2. `AppTheme` provides the current `Palette` through `LocalPalette` as snapshot state read in the draw phase.

`:app`: `BackdropStore` (glossary convention `<Concept>Store`) writes `backdrop_<n>.jpg`, `backdrop_<n>_soft_light.png`, `backdrop_<n>_soft_dark.png`, and `backdrops.json` with one `BackdropRecord(roomId, source, file, seed, imageScrimTitle, imageScrimCard, version)` per room. Writes go to a temporary file and are renamed, and the record is written last, so process death leaves either the old backdrop or the new one. The generated-hue index (§3) is computed in `:app`, because `RoomId` is `:ha-client`'s type and `:design` sees only an `Int`. `:ha-client` exposes `backdropImage(roomId): ByteArray?`, so the `/original` rewrite and the area word stay behind the boundary.

## 9. Parameters (become tokens in `:design`)

| Token | Value | Source of the value |
|---|---|---|
| analysis area | 112² px | `WallpaperColors` |
| clusters | 128 | `WallpaperColors`, MDC |
| seed fallback | most populous cluster | ours (not Google Blue) |
| neutral / variant / tint chroma | min(c/8, 6) / min(c/8+4, 10) / min(c/3, 12) | MCU CONTENT; caps ours |
| soft bitmap scale | 1/8 of the screen per axis | ours; the worst spot of the bitmap equals that of its ×8 bilinear rendering (measured) |
| blur σ | 4 soft px (≈ 12 dp) | ours, by eye on 20 images |
| saturation | 0.75 | ours, by eye |
| α_min backdrop scrim | 0.40 light, 0.50 dark | ours, by eye; actual α 0.40–0.55 / 0.50–0.64 |
| scrim tones | tint T 94 / T 8; image scrim T 6 | ours |
| contrast target | 4.6 (4.5 + interpolation margin) | WCAG + measurement |
| sharp end / soft start | 0.26 H / 0.40 H | ours; with the header's 200 % height as a lower bound |
| image scrim fade | 0.12 H (room title), 0.30 × card height (card) | ours; smoothstep sampled at 16 stops |
| generated field | light 88 / 6 / 4, dark 10 / 4 / 3 (base / span / pool), pool width 0.35 | ours |
| role tones | §2.5 | MCU-like; checked by ratio |

The specification may tune every value marked "ours". The contrast guarantee test fails a value that breaks a ratio.

## 10. Cost

- **Code.** The port is about 2,000 non-comment lines (HctSolver 530, Wu 340, Cam16 212, ColorUtils 146, WSMeans 134, Score 105, TonalPalette 96, Contrast 75, the rest under 100 each). Trimming unused functions should take it to about 1,700 (estimated). Our own code is about 700 more: preparing, the generated field, drawing, the store. Tests: about 250 lines, the contrast guarantee plus the port vectors.
- **APK.** The subset is 67.7 KB of DEX unshrunk (D8, `--min-api 29`). R8 with the benchmark as the only root gives 38.2 KB, of which the benchmark harness is about 16 KB, so the ported code is about **25 KB** of DEX (`dex-size.log`).
- **CPU, once per image** (`bench-jvm.log`; HotSpot on this sandbox, so not a phone):

  | Step | Warm mean, ms |
  |---|---|
  | downscale | 2.8 |
  | Celebi | 6.5 |
  | Score | 0.2 |
  | palettes | 0.2 |
  | two soft bitmaps | 32.7 |
  | two band solves | 42.7 |
  | **total** | **85** |

  The cold first run took 214 ms. ART on a 2019 mid-range phone is unmeasured; a factor of 3–10 gives 0.3–2 s, off the main thread, once per image. The band solve is the largest part. It is exact over all pixels of the band and can be cut substantially (not measured) by first discarding pixels whose luminance cannot be the extreme. That is a later optimisation, not needed for correctness.
- **CPU per frame:** no blur, no measurement, no allocation; two or three bitmap draws.
- **Complexity.** The ported numeric code is the opaque part. It is opaque in the way a library is, but it lives in our tree and our linters see it. Everything else is ordinary drawing and file storage.

## 11. How it fails

- **Seed sensitivity.** `Score` is decided by cluster proportions, so different resampling of the same photo can pick a different cluster. The same images through Pillow (Lanczos crop, box downscale; Python) and through Java2D (bilinear crop) plus my integer box filter (Kotlin) gave `kitchen-white` H 82 C 34 against H 71 C 11, and `hallway-dark` H 64 C 36 against H 59 C 62 (`bench-jvm.log` vs `report-photos.json`). The hue moves by at most 11°, the chroma by up to 51. With the chroma divided by 8 and capped, the neutrals differ by at most 3 chroma units. The seed is computed once and stored, so a device never sees it change. The decoder's sampling is the reference, not the prototype's.
- **One highlight darkens a whole band.** A 10-px white dot in an otherwise black band forces an image-scrim alpha of 0.59 over the whole title band (`synthetic-dark-with-highlights.png`). Any band containing near-white settles at 0.59, and 16 of the 22 band solves on the real photos did. That is the brief's "worst spot" taken literally. Measuring only under the laid-out glyph bounds would need less scrim, but then the computation depends on layout and font scale. This option chooses the band.
- **Light theme over a dark photo turns grey.** α reaches 0.55 and a dark hallway becomes a milky taupe (`photos/photos-hallway-dark.png`). The rule forces it; the alternative of light text in the light theme was rejected for consistency.
- **Banding.** A soft bitmap scaled ×8 shows 8-bit steps in smooth dark areas, which an OLED in a dark room may reveal. The generated field is dithered, but blurred photos are not. If renders or a phone show bands, add the same ±½ LSB dither to the soft bitmap: one line, no frame cost. Emulator screenshots cannot show display banding, so this goes under "check on a real phone".
- **EXIF orientation.** Home Assistant serves `original` as uploaded, without `exif_transpose` (`image_upload/__init__.py:258` applies it only to thumbnails). I did not verify that `ImageDecoder` honours the EXIF orientation. The render harness must test a rotated JPEG fixture; the fallback is reading the tag and rotating.
- **Memory.** 31 MB of sharp bitmaps in the cache on a 1080×2400 phone. On a low-RAM device the cache shrinks to one entry, and the room card and room top share the one bitmap of the current room.
- **Text outside the bands.** The guarantee covers text on the soft layer, on surfaces and inside the two sharp bands. A component that puts text on the sharp image elsewhere breaks it silently. The specification must forbid it, and the catalog renders must show the bands.
- **Licence refused.** See §7: own implementation, more time, the same tests.
- **Algorithm change.** A new `version` in the record re-prepares every stored image in the background, at about 0.3–2 s each. Until then the old palette stays.

## 12. Evidence

| What | Result | Where |
|---|---|---|
| Python MCU port vs MCU's test vectors | 16/16 pass (blue ramp tones, five Score cases, Celebi, contrast) | `verify-port.log`, `prototype/verify_port.py` |
| Prototype on 4 instance pictures + 5 synthetic images | all text ≥ 4.60 on rendered backdrops; image bands ≥ 4.60 | `report-instances-synthetic.json`, `renders/` |
| Same on 11 real CC/PD photos | all ≥ 4.60 | `report-photos.json`, `photos.tsv`, `photos/` (local) |
| Bitmap vs rendered (×8 bilinear) worst spot | identical to 0.01 on all 20 images | both reports |
| Room transition cross-fades, 182 ordered pairs × 3 steps | worst 4.593 | `transition-check.log` |
| Generated backdrops, 8 hues × 2 themes | worst 11.5 / 13.1 | `renders/generated-*.png` |
| JVM cost per image | 85 ms warm, 214 ms cold | `bench-jvm.log`, `prototype/Bench.kt` |
| DEX size of the port | 67.7 KB unshrunk, ≈ 25 KB after R8 | `dex-size.log` |

Results per image (α / worst ratio; image bands are theme-independent):

| Image | Seed | Soft light α / bitmap / rendered | Soft dark α / bitmap / rendered | Title band α / worst | Card band α / worst |
|---|---|---|---|---|---|
| bedroom (own) | #8f9ba9 H248 C14 | 0.40 / 6.00 / 6.00 | 0.61 / 4.60 / 4.60 | 0.57 / 4.62 | 0.53 / 4.60 |
| garden (own) | #628448 H136 C36 | 0.40 / 4.79 / 4.79 | 0.52 / 4.65 / 4.65 | 0.44 / 4.61 | 0.36 / 4.62 |
| kitchen (own) | #85907f H143 C12 | 0.40 / 6.33 / 6.33 | 0.61 / 4.61 / 4.61 | 0.56 / 4.60 | 0.37 / 4.64 |
| living (own) | #c9b9a6 H76 C10 | 0.41 / 4.61 / 4.61 | 0.61 / 4.64 / 4.64 | 0.56 / 4.60 | 0.43 / 4.60 |
| black (synthetic) | #000000 H0 C0 | 0.55 / 4.61 / 4.61 | 0.50 / 16.86 / 16.86 | 0.00 / 20.47 | 0.00 / 20.47 |
| checker (synthetic) | #7e7e7e H210 C2 | 0.40 / 7.10 / 7.10 | 0.50 / 6.94 / 6.94 | 0.59 / 4.64 | 0.59 / 4.64 |
| dark-with-highlights (synthetic) | #141414 H210 C1 | 0.51 / 4.62 / 4.62 | 0.50 / 14.50 / 14.50 | 0.59 / 4.62 | 0.00 / 18.02 |
| purple-blue (synthetic) | #4548f0 H284 C76 | 0.40 / 4.87 / 4.87 | 0.50 / 7.92 / 7.92 | 0.00 / 6.73 | 0.00 / 4.87 |
| white (synthetic) | #ffffff H210 C3 | 0.40 / 16.21 / 16.21 | 0.64 / 4.65 / 4.65 | 0.59 / 4.64 | 0.59 / 4.64 |
| bathroom-wood (photo) | #a0805e H68 C20 | 0.50 / 4.60 / 4.60 | 0.59 / 4.63 / 4.63 | 0.59 / 4.64 | 0.59 / 4.64 |
| bedroom-neutral (photo) | #bda288 H67 C15 | 0.40 / 4.71 / 4.71 | 0.58 / 4.60 / 4.60 | 0.59 / 4.65 | 0.59 / 4.65 |
| childroom (photo) | #494a3d H118 C8 | 0.55 / 4.61 / 4.61 | 0.64 / 4.66 / 4.66 | 0.59 / 4.64 | 0.00 / 7.21 |
| garden-lawn (photo) | #a5bd47 H122 C53 | 0.54 / 4.62 / 4.62 | 0.64 / 4.64 / 4.64 | 0.59 / 4.60 | 0.59 / 4.60 |
| hallway-dark (photo) | #835116 H64 C36 | 0.55 / 4.61 / 4.61 | 0.59 / 4.62 / 4.62 | 0.53 / 4.60 | 0.59 / 4.61 |
| kitchen-white (photo) | #c9a055 H82 C34 | 0.52 / 4.61 / 4.61 | 0.61 / 4.60 / 4.60 | 0.59 / 4.61 | 0.09 / 4.60 |
| living-brick (photo) | #784516 H58 C34 | 0.53 / 4.60 / 4.60 | 0.51 / 4.62 / 4.62 | 0.59 / 4.60 | 0.37 / 4.61 |
| living-colourful (photo) | #757352 H109 C17 | 0.42 / 4.64 / 4.64 | 0.63 / 4.61 / 4.61 | 0.59 / 4.66 | 0.59 / 4.65 |
| living-kitchen (photo) | #b1743b H60 C36 | 0.54 / 4.61 / 4.61 | 0.62 / 4.60 / 4.60 | 0.59 / 4.62 | 0.54 / 4.60 |
| living-mono (photo) | #fcfcfc H210 C3 | 0.47 / 4.61 / 4.61 | 0.64 / 4.65 / 4.65 | 0.55 / 4.64 | 0.59 / 4.64 |
| roof-terrace (photo) | #8a8953 H111 C26 | 0.49 / 4.60 / 4.60 | 0.57 / 4.64 / 4.64 | 0.59 / 4.66 | 0.59 / 4.66 |

What I looked at in the renders:
- **Generated backdrops** read as calm, lit walls in light and in dark, and cards separate clearly in both. Light *clay* is close to peach; the specification may want it nearer to sand.
- **Light soft backdrops** become a warm haze in the room's colour. Dark ones become a deep, dim version of the photo.
- **The room card** with its eased dark scrim looks like a photo with a caption, not like glass.
- **The first round's mistakes:** dark text on a lightened photo, and a hard-edged band. Both were visible at once and are fixed in the second round, which the renders show.
- **Weaknesses that remain visible:** the milky light-theme hallway, and the dark band over the top of a room whose photo has a white window.

How it was run:
- The photos are 11 CC0, CC BY, CC BY-SA and public-domain interiors and gardens from Wikimedia Commons, listed in `photos.tsv`, in `/tmp/zuhause/palette/photos/`.
- The prototype uses `materialyoucolor` 3.1.0 from PyPI, a Python port of MCU whose quantiser is MCU's own C++, checked against MCU's own test vectors.
- The JVM benchmark compiles MCU's Kotlin at `0f07b68` with the Kotlin 2.4.21 compiler from the Gradle cache. No Gradle build was run.

## 13. Open points

1. **Licence file in the repository** (§7). The lead decides; the fallback is our own implementation.
2. **Glossary additions** (to add before use): *tonal ramp* (`TonalRamp`; forbidden: tonal palette, shade ramp); *seed* (the colour Score picks; forbidden: source colour, key colour); *soft backdrop* (the baked bitmap); *image scrim* and *backdrop scrim* (the two scrims; forbidden: protection, overlay, veil); *sharp region*; *prepare* (the once-per-image step; `PreparedBackdrop`).
3. **Check on a real phone:** ART time of `prepareBackdrop` on a minSdk-29-class device; banding of dark soft backdrops on OLED; EXIF orientation of Home Assistant originals.
4. **Emulator run** (brief 5, acceptance 3): frame statistics of the room transition with an image backdrop and with a generated one, using Macrobenchmark's `FrameTimingMetric`. This option predicts no blur work per frame; the numbers must show it.
5. **Component rules this option depends on:**
   - the on state carries an accent element (not only `accentContainer`);
   - no text on sharp images outside the two bands;
   - the room header fits its band at 200 %.
