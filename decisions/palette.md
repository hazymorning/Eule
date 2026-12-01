# Palette algorithm, generated backdrops, legibility and blur

Written 2026-12-01. It closes the shaping decision of brief §6 for the palette algorithm. It is the input for the design specification's pass 2 (`spec/foundations.md` §8 and §9.6), and for `:design` in phase 2.

**Inputs:**
- `decisions/work/palette/`: `option-1.md`, `option-2.md`, `option-3.md`, `comparison.md` and `challenge.md`;
- the jury verdict (`evidence/design/jury-verdict.md`, Direction E as base);
- E's "Colour" section and its render source (`evidence/design/directions/e/src/lib/color.js`, `ui.js`);
- pass 1 of the specification (`spec/foundations.md` §8–9), whose token and role names this text uses.

**Evidence:** `evidence/decisions/palette/decision/`. It holds:
- the scripts, the reports, `generated-slots.png` and `sources.txt`;
- renders that contain third-party photos, in `local/`, which is git-ignored.

The workspace commit holds only this file.

## 1. Decision

All colour work happens in OKLab/OKLCH, with Direction E's role table as the tonal palettes.

**Seeds:**
- A photo's seed comes from k-means (k = 6) on 64 × 48 OKLab pixels, by E's rule.
- A generated backdrop's seed comes from E's 12 hue slots at C 0.032. The key is the area id. Collisions are resolved over all areas in creation order.
- One hue-dependent chroma cap applies to every seed: 0.05, tapering to 0.018 at 290–310°.

**Generated backdrop (the normal case):**
- It is not a bitmap. It is E's two-stop vertical wash, drawn live through Compose's own paint, which carries `DITHER_FLAG`.
- Its legibility is proven once, analytically, in the sweep test.

**Backdrop image:**
- It is decoded once, off the main thread, into two things:
  - a theme-independent **soft layer**: 4 dp cells, Gaussian σ 30 dp (Home 22 dp), saturation 0.85 (Home 0.95), stored as lossless PNG;
  - one sharp `HARDWARE` bitmap.
- Over the soft layer, E's wash is drawn live at alpha `max(E's floor(y), α*)`.
- **Legibility is solved at the soft layer's worst pixel with two levers:**
  1. First, `onSurfaceMuted` moves away from the backdrop, bounded at L 0.34 (light) / 0.88 (dark).
  2. Then α\* rises.
- The room top keeps E's geometry. The room name is in the theme ink on E's wash ramp, and the ramp's end alpha is solved the same way.
- **Fixed overlays, proven against pure white instead of solved per image:**
  - the room card keeps E's fixed scrim;
  - the status-bar strip gets a fixed 0.43 scrim.
- **The travelling name in the room transition:**
  - per frame, it takes the polarity that needs the smaller veil;
  - the veil's alpha is solved from per-cell luminance bounds, so the name holds 3:1 on every frame.

**Platform:** nothing is blurred at draw time, and API 29 and API 37 take the same path.

## 2. Reason

- **The brief's 3.5 is met literally:**
  - Quantisation and tonal palettes in a perceptual space: k-means in OKLab, and role tones as OKLCH lightness rules.
  - The chroma is capped.
  - Surfaces and neutrals follow each room's seed.
  - The accent is one, and the warning colour is fixed.
  - Legibility is computed on the pixels that are drawn, light and dark.
- **Frame rate is decided by construction.** The only per-frame work is two or three textured or gradient draws. No blur, offscreen layer or allocation happens per frame.
- **It is Direction E, which the jury chose.** E's own colour space, seed rule, role table and blur values are used. Every departure is listed in §5 with its reason.
- **It is the smallest design that keeps "computed" true everywhere.**
  - The runtime solves exist only where they bind: the soft layer, Home in particular, and the room-top zone.
  - Where a solve would always land on the same value (room card, status bar), the value is fixed and proven against pure white, the worst possible pixel. The solve code is not written there.

### 2.1 How the challenge was weighed

The challenge (`challenge.md`) argued against the comparison's favourite. Each point was checked against a new prototype (§4).

| Challenge point | Verdict | Why |
|---|---|---|
| 1. The room top must follow E's geometry, with the title in the theme ink on the wash ramp and no title scrim | **Accepted** | Confirmed: `onSurface` holds 7.45–10.3:1 in the title zone with no scrim. The challenge measured only `onSurface`, though. With E's wash alphas, `onSurfaceMuted` (the meta line) lands at 4.45–4.6:1 on three photos. So after the muted lever, the ramp's end alpha is solved: 0.76 → at most 0.77 in light, 0.80 → at most 0.81 in dark. |
| 2. Draw the generated backdrop live; a dither at /8 is no dither | **Accepted, and its open question closed** | Compose's paint is created as `Paint(7)` = anti-alias + filter-bitmap + **dither** (javap of `ui-graphics-android` 1.13.0, which BOM 2026.11.01 resolves; source `AndroidPaint.android.kt` 160–165). Every Compose gradient therefore asks the platform to dither. Whether HWUI on API 29–33 honours the flag on the GPU remains a phone check; the pre-dithered strip stays as the fallback. |
| 3. Travelling name: a hard polarity switch at about 4.15:1 | **Aim accepted, mechanism rejected** | 4.15:1 holds only over a uniform background. On real photos the better of the two colours fell to **1.81–2.67:1 on 12 of 13 photos** mid-transition (`name-transition.json`). Replaced by a per-frame veil in the chosen polarity: at most 0.22 alpha was needed on any photo, and 0.43 holds against pure white (§6.7). |
| 4. Resolve generated-hue collisions over all areas, not only shown rooms | **Accepted** | Hiding or emptying a room must not repaint another. |
| 5. One hue-dependent chroma cap for all seeds instead of deleting slots 285° and 315° | **Accepted** | Rendered (`generated-slots.png`): 285° at C 0.023 reads as a greyed lavender and 315° at C 0.026 as a greyed mauve. Both are calm, and E's 12 slots and step 5 stay. It also covers violet photo seeds. |
| 6. Solve before the HARDWARE copy; name the window-resize behaviour | **Accepted** | `getPixels` throws on `HARDWARE` (Bitmap reference). Also added: decode to sRGB, so the measured pixels are the drawn ones. |
| 7. "The soft-layer solve never runs" | **Refuted in part** | True for `onSurface`, false for `onSurfaceMuted`. With E's wash alphas alone, E's room floor fails the 4.6:1 for `onSurfaceMuted` on 3 of 13 photos in light and 1 of 13 in dark. Home's floor (0.60–0.70) fails on 13 of 13 in both themes (`report-ink2-fixed.json`). With the muted lever first, rooms never need an uplift, and Home needs one on 5 of 13 photos in light (α\* at most 0.72) and 10 of 13 in dark (at most 0.75) (`report.json`). |
| §6 "The card-zone solve is nearly constant" | **Taken further** | Under the specification's scrim shape and with `onImageMuted` (white at 0.94), the solved strength is the white-proof 0.699 on 9 of 13 photos (`zones.json`). E's fixed 0.78 is above that bound. So the card keeps E's scrim with no runtime solve, and the test proves it against pure white. |

The challenge also found a gap the comparison missed: E's `ink2` was never checked on photo backdrops.

## 3. Alternatives, and why not

| Alternative | Why not |
|---|---|
| **Option 1:** HCT/CAM16 with Celebi and Score, the washed soft layer baked per theme | About 2,000 ported lines plus an Apache-2.0 notice file, which brief §7 ("no prose files") makes doubtful. E is specified in OKLCH, and Compose's `lerp` works in Oklab. Its solved overlay survives here as α\*. |
| **Option 2 as written:** its own lightness band for the soft layer, a stepped image scrim, 8 hues with a light pool and hue drift | The band throws away the photo's structure (spread of 5–9 tones whatever the photo). The pool and the 12° drift are what the jury rejected in C. It drops E's slate and blue slots. Its base (OKLab, a pure `paletteOf`, one `HARDWARE` bitmap) is kept. |
| **Option 3:** an L\* tone band, gain plus knee, polarity per zone | It over-guarantees (≥ 9.4:1 where 4.6 is needed) and flattens the photo. The knee's one measured advantage was a geometry E does not have (challenge §1). It needs extra baked bitmaps per theme, a recompute on font-scale change and seven glossary terms. |
| **The comparison's favourite unchanged** | It has four defects (challenge §1, 2, 4, 5). It also has the gap above (§2.1, point 7). |
| **Live blur** (`Modifier.blur`, `RenderEffect`) | "Only supported on Android 12 and above … ignored" on older versions; progressive radii need API 33 (`Blur.kt` 92–93, 167–169). That gives two looks across minSdk 29–37, plus a GPU pass per invalidation for a still image. |
| **RenderScript or its replacement toolkit** | Deprecated; the toolkit is a native module that is not on Maven. Option 1 §4.3 has the details. |
| **Baking the washed soft layer per theme**, as in options 1 and 2 and the specification's pass 1 | Two bitmaps per image, a rebake on theme change, and a wash colour that cannot follow the palette mix during the room transition. Drawing the wash live costs one gradient rect. |
| **A per-image solve for the room-card scrim** | It lands on the white-proof value almost always (§2.1). A fixed value proven against pure white is the same guarantee with no code. |
| **Persisting assigned generated hues** | It stores generated state, against 3.3 ("Only changes are stored"). |
| **WebP (quality 90) for the soft layer**, as in pass 1 §8.2 | It is lossy, so the stored pixels would no longer be the pixels the solve measured. PNG is lossless, and the file is about 30–60 KB. |

## 4. Evidence

**Sources** (read 2026-12-01; exact lines in `sources.txt`):
- Compose `ui-graphics` 1.13.0 bytecode (`makeNativePaint` flags 7; `CompositeShader` public);
- AndroidX `Blur.kt`, `Color.kt` (`lerp` in Oklab) and `AndroidShader.android.kt` (`ComposeShader(…, BlendMode)` on API ≥ 29);
- the Android references for `Bitmap` (`getPixels` sRGB, `HARDWARE` throws, `createBitmap(int[])` sRGB, `prepareToDraw`, `copy` keeps the colour space), `ImageDecoder`, `Paint.DITHER_FLAG` and `ComposeShader` ("Added in API level 29");
- AOSP `eb5a3553` and `b026f353` on platform dithering;
- Home Assistant core `area_registry.py`: the id is generated at creation, a rename keeps it, and `created_at` is 0 before 1.7;
- Home Assistant core `image_upload/__init__.py`: 256/512 thumbnails, `original` served without auth, no EXIF transpose on `original`;
- CSS Color 4 (OKLab, gamut mapping) and WCAG 2.2 (relative luminance).

**Prototypes** (Python, on 13 freely licensed Wikimedia Commons photos from the proposers' downloads, interiors and gardens; phone 412 × 915 dp at density 2.625):

| Script | What it shows | Result |
|---|---|---|
| `proto.py` (shared maths in `colour.py`) | E's seed and roles with the hue cap. The soft layer at 4 dp, σ 30/22 dp. The two-lever solve. The room top in E's geometry at device resolution. Renders in `local/<photo>.jpg`: Home light, room light, Home dark, room dark, room card | Rooms: no uplift needed. Home: uplift on 5/13 light (≤ 0.72) and 10/13 dark (≤ 0.75). Worst `onSurface` 6.05:1. Worst `onSurfaceMuted` exactly at its 4.6 target after the solve. A ×5 bilinear upscale of the stored bitmap has the same worst value to two decimals. Room top: `onSurface` ≥ 7.45; ramp end solved to ≤ 0.77 / 0.81 |
| `proto.py` without the lever (`report-ink2-fixed.json`) | E's wash alphas unchanged on photos | Home floor insufficient on 13/13 photos in both themes (`onSurfaceMuted` down to 2.37:1 at the floor) |
| `generated-slots.png` | All 12 slots, light and dark, drawn with an output-resolution dither: wash, room face, surface and text bars | Calm. 285° and 315° are greyed and not violet. Worst over 33 sRGB-lerp samples of the wash: `onSurface` 13.35, `onSurfaceMuted` 6.65, `outline` 3.37. Room face: `onSurface` ≥ 7.32 |
| `sweep.py` (`sweep.json`) | The role rules of §6.4 against every "must meet" of spec §9.1–9.4: 72 hues × 6 seed chromas × 6 accents × 2 themes | 334,368 pairs, **0 failures**. This needed three changes from E (§5, items 1–3) |
| `zones.py` (`zones.json`) | The room-card scrim in the specification's shape, the warning text on the image, the status-bar strip | White-proof strengths: card 0.699 (E has 0.78), card with warning text 0.84, status bar 0.426. Per photo the card needs 0.18–0.699 |
| `name_transition.py` (`name-transition.json`) | The travelling name in light theme over 17 frames of a simplified choreography | Hard switch: 1.81–3.41:1. Two-sided veil needed: 0–0.216 |

## 5. Fit with the jury's Direction E, and every departure

Kept from E:
- OKLCH everywhere;
- the seed rule (64 × 48, k = 6, C > 0.02 and 0.25 < L < 0.92, neutral fallback C 0.01, cap 0.05);
- 12 slots at C 0.032 and step 5;
- the role table, and the solved `ink2`, `outline`, `accentOnLit`, `action` and `warning`;
- six accents and warning hue 27°;
- blur 30 / 22 dp and saturation 0.85 / 0.95;
- wash floors 0.76–0.82 (Home 0.60–0.70);
- the room-top geometry (360 dp, mask from 0.42, wash ramp 0.28–0.62);
- the room-card scrim;
- opaque controls;
- the Oklab palette mix in the transition.

Departures:

1. **Light `surface` L 0.865 → 0.85, `surfacePressed` 0.82 → 0.805.** E's panel is 1.12:1 from `backdropBottom`, and spec §9.1 requires 1.15:1. A ΔL of 0.015 is invisible as a change of look.
2. **Dark accent containers (`lit` L 0.93 → 0.78, C 0.04 → 0.06; `litFill` 0.83 → 0.70; `litPressed` 0.79 → 0.74).** The jury and spec §9.6 require that dark lit "must not read as a near-white slab at night" (E's cream in e/02 and e/07). It still holds 6.0:1 from `surface`.
3. **Dark `warningSurface` L 0.52 with white text → L 0.64 with dark text** (`onWarningSurface` solved). With white text, spec §9.4's 3:1 from `surface` is impossible in dark (2.44:1).
4. **Generated hue keyed by area id, collisions over all areas in creation order, and Home fixed at 75°.** E keys by name and resolves collisions over the shown rooms, so a rename or a hidden room would repaint. 75° is E's rendered Home hue (FNV-1a of "maple house").
5. **Hue-dependent chroma cap** (taper to 0.018 at 290–310°) for every seed. E caps at a flat 0.05; this enforces "no purple-blue gradients" for photos too.
6. **`onSurfaceMuted` per image backdrop** may move to L 0.34 (light) / 0.88 (dark), and Home's wash may rise above E's 0.60–0.70. E's measured 4.64:1 for the Home photo label was one photo. On 13 photos E's values fail (§2.1, point 7). On Home this makes a photo up to about 12 points more veiled than E's e/03 on some photos (the light α\* reaches 0.72 at most).
7. **Status-bar strip: `#000000` at 0.43, flat over the inset, fading to 0 over 40 dp below, with light icons.** This replaces E's 0.34 → 0 over 72 dp, which fails 3:1 over bright tops (white icons on brick in e/07). It fixes a defect, not the look.
8. **A warning variant of the room-card scrim (strength 0.86)** while a room card shows `warningOnImage`. E has no error text on images.
9. **Technical:**
   - soft layer at 4 dp cells instead of pass 1's `workScale` 0.25;
   - clamped edges instead of a 60 dp bleed, which is the same result with no extra pixels;
   - lossless PNG instead of WebP;
   - wash drawn live instead of baked.

The comparison stated the blur as "σ 4 px at screen/8 (about 30 dp)". That is about 12 dp: E's CSS `blur(30px)` is a standard deviation of 30 dp. This decision uses 30 dp.

## 6. Specification

Every value below becomes a named token in `:design` (spec pass 2 writes them into foundations §8–9). Names follow the glossary and the specification's role names. "cs" is the seed chroma after the cap, and "h" is the seed hue. Ratios are WCAG 2.2.

### 6.1 Types and files

Module `:design`, package `io.github.hazymorning.zuhause.design.palette`. Pure Kotlin on `IntArray`/`FloatArray` except where marked, so that `ContrastTest` runs on the JVM.

| File | Type or function | Responsibility |
|---|---|---|
| `Oklab.kt` (internal) | `oklabOf(argb)`, `oklch(l, c, h): Int` | Ottosson's matrices (CSS Color 4). `oklch` gamut-maps by bisecting C in 24 steps at constant L and h, then rounds to 8-bit ARGB. A 256-entry sRGB-to-linear table |
| `Contrast.kt` (internal) | `luminance(argb)`, `contrast(a, b)`, `solveLightness(start, chroma, hue, backgrounds, target, step, bound)` | WCAG luminance (threshold 0.04045). The role solver moves L by ±0.005 from `start` until every background reaches `target`, and stops at `bound` |
| `Seed.kt` | `data class Seed(hue: Float, chroma: Float)`, `seedOf(pixels, width, height): Seed`, `generatedSeeds(keys: List<String>): Map<String, Seed>`, `Seed.Home` | §6.2 and §6.3 |
| `Palette.kt` | `@Immutable class Palette` (every role of spec §9.1–9.5), `enum class Accent { Lamp, Moss, Lagoon, Delft, Heather, Graphite }`, `enum class Theme { Light, Dark }`, `paletteOf(seed, theme, accent, imageRange: LuminanceRange?)`, `lerp(start: Palette, stop: Palette, fraction)` | §6.4. Pure and cheap (about 30 role evaluations), so it may run on the main thread. `imageRange` is null for a generated backdrop |
| `BackdropImage.kt` | `class BackdropImage` (seed, soft `ImageBitmap`, sharp `ImageBitmap`, `fit: Map<Theme, ImageFit>`, `bounds: LuminanceBounds`), `data class ImageFit(washAlpha, roomTopRampEnd, imageRange)`, `prepareBackdropImage(pixels, width, height, window: DpSize, place: BackdropPlace): PreparedImage` (pure), `enum class BackdropPlace { Home, Room }` | §6.5 and §6.6. The pure part computes the seed, the soft pixels, the fits and the bounds from an `IntArray`. A thin Android part decodes, creates the bitmaps and copies to `HARDWARE` |
| `LuminanceBounds.kt` | `class LuminanceBounds` (per 8 dp cell of the sharp image: minimum and maximum of each sRGB channel, 6 bytes), `worstFor(rect, layers): ClosedFloatingPointRange<Float>` | §6.7 (travelling name) |
| `….design.component` | `GeneratedBackdrop`, `HomeBackdrop`, `RoomBackdrop` | Drawing only (§6.6). They read the palette in the draw phase |
| `:app`, `….home`/`….room` wiring | `BackdropStore`, `BackdropRecord` | Files and record (§6.8) |

Feature code never computes colour. It gets a `Palette` and a `Backdrop` (glossary: a generated backdrop or a `BackdropImage`).

### 6.2 Photo seed

1. Area-average the decoded sRGB pixels to exactly 64 × 48. The aspect is ignored, as in E.
2. Convert to OKLab.
3. Run k-means with k = 6 (`Seeds.clusters`):
   - **Start:** sort the pixels lexicographically by (L, a, b). Centre i is the pixel at index ⌊(i + ½)·n / 6⌋.
   - **Iterate:** squared Euclidean distance, at most 20 iterations (`Seeds.iterations`). Stop early when no centre moves. An empty cluster keeps its centre.
4. **Choose the seed:** the most populous cluster with C > 0.02 and 0.25 < L < 0.92. If none qualifies, the hue is that of the most populous cluster and the chroma is 0.01 (`Seeds.neutralChroma`).
5. **Cap:** `cs = min(C, chromaCap(h))`.

**Chroma cap** (`Seeds.chromaCap`):

| h | Cap |
|---|---|
| 290–310° | 0.018 |
| 260–290° | falls linearly from 0.05 to 0.018 |
| 310–330° | rises linearly from 0.018 to 0.05 |
| everywhere else | 0.05 |

### 6.3 Generated seed

- **Hues:** 12 slots, `h = 30·slot + 15` (`Seeds.generatedHues`). Chroma 0.032 (`Seeds.generatedChroma`), then the cap. Slot 285° gets 0.0233 and slot 315° gets 0.026.
- **Keys, in this order:**
  1. every area in the registry (shown, hidden, empty or not), by `created_at`, ties by area id;
  2. then app-created rooms, by creation time;
  3. then rooms confirmed from the room proposal, in proposal order;
  4. then `more` for the "More" room.

  The key is the area id or the app's room id. `:app` maps `RoomId` to the key; `:design` sees strings only.
- **Assignment:**
  1. The preferred slot is FNV-1a 32-bit over the key's Unicode code points (offset 0x811C9DC5, prime 0x01000193), mod 12.
  2. Walk preferred, +5, +10, … (12 steps, mod 12).
  3. Take the first slot with the lowest number of keys assigned so far. This equals E's rule up to 12 rooms, and spreads evenly beyond.
- **Home's generated backdrop** has the fixed seed `Seed.Home` = 75°, C 0.032. It is not in the collision set.
- **Consequence:** hiding, emptying, filtering or renaming never changes a hue. Deleting an area in Home Assistant can repaint later rooms.

### 6.4 Roles (`paletteOf`)

**Targets:**
- `Contrast.text` = 4.6. This is the brief's 4.5 plus 0.1 for 8-bit rounding and blending.
- `Contrast.nonText` = 3.1, for large text, essential icons and outlines.

Every role is rounded to 8-bit after gamut mapping, and all checks use the rounded value.

**Backdrop roles** (hue h):

| Role | Light: L, C | Dark: L, C |
|---|---|---|
| `backdropTop` | 0.935, 0.55cs | 0.275, 0.50cs |
| `backdropBottom` | 0.90, 0.75cs | 0.215, 0.55cs |
| `surface` | **0.85**, 0.70cs | 0.325, 0.45cs |
| `surfacePressed` | **0.805**, 0.75cs | 0.375, 0.50cs |
| `surfaceSheet` | 0.97, 0.30cs | 0.255, 0.40cs |
| `surfaceField` | 0.915, 0.45cs | 0.33, 0.40cs |
| `surfaceDisabled` | 0.875, 0.35cs | 0.30, 0.30cs |
| `roomFaceStart` → `roomFaceEnd` (160°) | 0.85, 1.0cs → 0.79, 1.1cs | 0.43, 0.85cs → 0.355, 0.85cs |
| `onSurface` | 0.20, min(0.03, 0.5cs) | 0.97, min(0.012, 0.3cs) |
| `onSurfaceMuted` | solve from 0.46, C min(0.03, 0.6cs), downward, bound 0.34 | solve from 0.80, C min(0.02, 0.4cs), upward, bound 0.88 |
| `outline` | solve from 0.60, C 0.3cs, downward, 3.1 | solve from 0.60, C 0.3cs, upward, 3.1 |
| `hairline` | `onSurface` at alpha 0.14 | `onSurface` at alpha 0.16 |
| `handle` | `onSurface` at alpha 0.10 | same |
| `coverBand` | 0.885, C 0.008 | 0.84, C 0.008 |

**What the solved backdrop roles are checked against:**
- `onSurfaceMuted` holds 4.6 against `surface`, `surfacePressed`, `surfaceSheet`, `surfaceField`, `surfaceDisabled`, `backdropTop`, `backdropBottom`, `roomFaceStart` and `roomFaceEnd`.
- For an image backdrop it also holds 4.6 against `imageRange`: the darkest (light theme) or brightest (dark theme) luminance of the soft layer under the wash floor and of the room-top text zone under E's ramp (§6.5).
- `outline` holds 3.1 against `surface`, `surfaceSheet`, `surfaceField`, `backdropTop` and `backdropBottom`.

**Accent roles** (one accent app-wide; H, k: Lamp 72°, Moss 135°, Lagoon 200°, Delft 258°, Heather 335°, Graphite 72° with k = 0, else k = 1):

| Role | Light | Dark |
|---|---|---|
| `lit` | 0.965, 0.03k, H+8 | **0.78, 0.06k**, H+8 |
| `litFill` | 0.88, 0.085k, H+4 | **0.70, 0.09k**, H+4 |
| `litPressed` | 0.84, 0.09k, H+4 | **0.74, 0.08k**, H+4 |
| `onLit` | 0.20, 0.03k, H−10 | 0.19, 0.03k, H−10 |
| `accentOnLit` | solve from 0.50, 0.13k, H−12, downward, 3.1 on `lit`, `litFill`, `litPressed` | solve from 0.48, same rule |
| `action` | solve from 0.52, 0.13k, H−10, downward, until `onAction` holds 4.6 | 0.82, 0.12k, H+2 |
| `onAction` | `#FFFFFF` | solve from 0.20, 0.03k, H, downward, 4.6 on `action` |
| `selection` | = `action` | = `action` |
| `accentSwatch` | solve from 0.60, 0.13k, H, downward, 3.1 on `surfaceSheet` | solve from 0.78, upward, same rule |
| `litDisabled` | 0.93, 0.012k, H+8 | 0.68, 0.03k, H+8 |
| `litFillDisabled` | 0.85, 0.04k, H+4 | 0.60, 0.04k, H+4 |
| `onLitDisabled` | solve from 0.30, 0.02k, H−10, downward, 4.6 on both disabled lit roles | solve from 0.15, same rule |
| `accentOnLitDisabled` | solve from 0.55, 0.08k, H−12, downward, 3.1 on both | solve from 0.40, same rule |

**Warning roles** (fixed, h 27°):

| Role | Light | Dark |
|---|---|---|
| `warning` | solve from 0.50, C 0.17, downward, 4.6 on the seven surfaces and backdrop roles of spec §9.4 | solve from 0.74, C 0.14, upward, same set |
| `warningOnLit` | solve from 0.50, C 0.17, downward, 4.6 on `lit`, `litFill`, `litPressed`, `litDisabled` | same |
| `warningSurface` | solve from 0.56, C 0.18, downward, until `#FFFFFF` holds 4.6 | **0.64, C 0.16** |
| `onWarningSurface` | `#FFFFFF` | **solve from 0.20, C 0.03, downward, 4.6** |
| `warningOnImage` | `#FFB5AC` (L 0.84, C 0.10) | same |

**Fixed image roles:** as in spec §9.5: `onImage` `#FFFFFF` and `onImageMuted` `#FFFFFF` at 0.94.

**Not set here:**
- **`holdTrack` and `holdProgress`.** Spec §9.2 asks for 3:1 against both `surface` (L 0.325) and `lit` (L 0.78) in dark. No colour can be 3:1 from both: the first needs L ≥ 0.59, the second L ≤ 0.50. The specification must relax this, for example to 3:1 against the surface the lock card is on when it is held, before pass 2 sets the roles.
- **Spec §9.4 `warningSurface` against `lit` at 3:1** is likewise impossible in dark (`lit` 0.78 against `surface` 0.325), and it was not met: 1.3:1. Hue carries the difference, and the accent is never red.

**`lerp(Palette, Palette, t)`** applies Compose's `lerp(Color, Color, Float)` to each role. It interpolates in Oklab (`Color.kt` 546–553). The room transition drives t.

### 6.5 Backdrop image: prepare step (worker thread, `Dispatchers.Default`)

Input: the stored, cropped file (§6.8), the window size in dp, the density, and the place (Home or room).

1. **Decode.**
   - `ImageDecoder.decodeBitmap(createSource(file)) { d, info, _ -> … }` with:
     - `setTargetSize` to cover the window in px;
     - `allocator = ALLOCATOR_SOFTWARE`;
     - `setTargetColorSpace(ColorSpace.get(SRGB))`.
   - This gives a software `ARGB_8888` bitmap, so the analysed pixels are the drawn pixels. The decode "should only be called from a worker thread".
   - Then `getPixels` once into an `IntArray`.
2. **Seed** (§6.2).
3. **Soft layer** (`Blurs.softCell` = 4 dp):
   1. Area-average to `ceil(Wdp / 4) × ceil(Hdp / 4)`, which is 103 × 229 on a 412 × 915 dp window.
   2. Blur each encoded sRGB channel with three box passes, horizontal then vertical, with clamped edges.
      - Radius r = round((√(12σ²/3 + 1) − 1) / 2) soft pixels, with σ = `Blurs.room` 30 dp or `Blurs.home` 22 dp divided by 4.
      - That gives r = 7 for a room and 5 for Home.
   3. Saturate in linear light around Rec. 709 luminance: `Blurs.roomSaturation` 0.85, `Blurs.homeSaturation` 0.95.
   4. Round to 8-bit.
   5. These pixels are the soft layer. They are theme-independent, and they are what the solve measures and the PNG stores.
4. **Wash floor:**
   - floor(y) is linear from top to bottom of the window (spec §8.3 values):

     | Place | Light | Dark |
     |---|---|---|
     | Room | 0.76 → 0.82 | 0.80 → 0.82 |
     | Home | 0.60 → 0.70 | 0.62 → 0.70 |

   - The wash colour is `backdropTop` → `backdropBottom`, interpolated in encoded sRGB as the GPU does.
   - Compositing is source-over in encoded sRGB, rounded to 8-bit.
5. **Per theme, the solves:**
   1. **Text zone:** for a room, compute the room-top text zone composite at device px over the full window width minus the screen margins. The zone runs from `Washes.roomTopRampEnd` (0.62) to 1.0 of `Scrims.roomTopHeight` (360 dp).
      - Composite = mask · (sharp·(1−ramp) + `backdropTop`·ramp) + (1−mask) · (soft under wash).
      - mask: 1 down to 0.42, then linear to 0 at 1.0.
      - ramp: 0 down to 0.28, then linear to `rampEnd` at 0.62, flat after.
      - Start with `rampEnd` at the wash floor's top value.
      - Home has no such zone.
   2. **`imageRange`:** the min and max luminance over the soft layer under the floor, and over the text zone.
   3. **Lever 1:** run `paletteOf(seed, theme, accent, imageRange)`, which moves `onSurfaceMuted` up to its bound (§6.4).
   4. **Lever 2, `washAlpha` α\*:** the smallest α in [0, 1] such that, with α(y) = max(floor(y), α\*), `onSurface` and `onSurfaceMuted` hold 4.6 at every soft pixel. Found by 12 bisection steps, or 0 if the floor holds.
   5. **`roomTopRampEnd`:** the smallest value ≥ the floor's top value, in steps of 0.01, at which `onSurface` and `onSurfaceMuted` hold 4.6 at every pixel of the text zone, with the soft layer under α\*.
   6. **No failure path:** α\* = 1 is the plain wash, and `rampEnd` = 1 hides the sharp image in the zone. Both are proven by the sweep.
6. **Luminance bounds** for the transition (§6.7): per 8 dp cell of the sharp pixels, the minimum and maximum of R, G and B.
7. **Sharp:** `copy(Bitmap.Config.HARDWARE, false)`, `prepareToDraw()`, then release the software bitmap. `getPixels` throws on `HARDWARE`, so every step above runs before this copy.

**Cost:**
- Decode plus about 23,600 soft pixels × 6 passes, plus one pass over the text zone (about 1080 × 670 px) per `rampEnd` step.
- Budget: under 150 ms per image on the emulator, measured by the emulator run.
- Images are prepared one at a time. The generated backdrop shows until an image is ready, then the backdrop cross-fades over the state-change duration (E: 160 ms). The first screen is never a spinner.

### 6.6 Drawing (per frame; no blur, no offscreen layer, no allocation)

**Generated backdrop (`GeneratedBackdrop`):**
- `drawRect(Brush.verticalGradient(backdropTop, backdropBottom))` over the window.
- Compose's paint carries `DITHER_FLAG`.
- The room card face: `Brush.linearGradient` at 160° from `roomFaceStart` to `roomFaceEnd`.
- Colours are read in the draw phase, so the palette mix invalidates drawing only.

**Image, Home (`HomeBackdrop`):**
1. `drawImage(soft, dstSize = window, filterQuality = FilterQuality.Low)`, which is bilinear. If the window aspect differs from the bake, it is an aspect-cover centre crop.
2. One `drawRect` with a vertical gradient of `backdropTop` → `backdropBottom`. Its alpha stops are floor(y) clamped from below at α\*: one stop where the floor crosses α\*, so the gradient stays exact.

**Image, room (`RoomBackdrop`):**
1. As for Home.
2. Then one `drawRect` over the top 360 dp with a `ShaderBrush` of:

   ```
   CompositeShader(
     dst = CompositeShader(dst = ImageShader(sharp) with local matrix, src = LinearGradientShader(backdropTop, alpha ramp 0→0 at 0.28→rampEnd at 0.62), SrcOver),
     src = LinearGradientShader(alpha mask 1 at 0.42 → 0 at 1.0), DstIn)
   ```

   - That is exactly the composite of §6.5.
   - `CompositeShader` is public in ui-graphics 1.13.0 and maps to `ComposeShader(…, BlendMode)` from API 29.
   - The local matrix is set per draw for the transition.
3. The status-bar strip over the sharp top: `drawRect` of `#000000` at 0.43 (`Scrims.systemBar`). It is flat from 0 to the status-bar inset, then fades to 0 over 40 dp. Icons are light (`isAppearanceLightStatusBars = false`).
   - 0.43 holds 3.1:1 for white icons against pure white (0.426 needed).
   - Without a sharp top, icons follow the theme.

**Room card over an image:**
- `drawImage` of the centre crop of `sharp`, then `Scrims.roomCardImage` unchanged: `#0C0A08` at 0 / 0 / 0.62 / 0.78 at 0 / 30 / 62 / 100 % of the card height.
- It is proven white-proof for `onImage` and `onImageMuted`: strength 0.699 is needed, 0.78 is used.
- While the card shows `warningOnImage`, the same shape is drawn at strength 0.86 (`Scrims.roomCardImageWarning`; 0.84 needed).

**Memory:**
- soft layer about 94 KB;
- sharp about 10 MB of GPU memory at 1080 × 2400, kept for at most three rooms (the current room and its neighbours in the room row);
- bounds about 36 KB.

### 6.7 Room transition hooks (the transition decision owns the choreography)

- **Palette:** `lerp(homePalette, roomPalette, progress)`. Soft layers and washes cross-fade by progress. Text that fades (meta line, Home header, room groups) is exempt while it fades, and both ends hold.
- **The travelling name**, image backdrops only:
  - Each frame, map the name's text zone (its line box at the current size, plus 4 dp) into image coordinates.
  - Read the luminance bounds of the cells it covers. Combine them with the layers at that progress (card scrim, wash ramp, mask, soft layer and wash) into the zone's minimum and maximum luminance. This is conservative, because channels are bounded separately.
  - Compute two veils for 3.1:1 (large text; the name is ≥ 24 sp at every frame):
    - `onImage` over a dark veil (`#0C0A08`);
    - `onSurface` over a light veil (`backdropTop`).
  - Draw the polarity that needs the smaller veil. Switch only when the other needs at least 0.05 less (hysteresis), so a finger held still never flickers.
  - The veil is a rect behind the zone with 16 dp vertical feathering.
- **Cost and evidence for the name:**
  - The veil costs about 100 cells and 10 bisection steps per frame.
  - Measured need: at most 0.22. The bound against pure white is 0.43, so it never fails.
  - On a generated backdrop, and in dark theme, the name keeps one colour and needs no veil: the card face is ≥ 7.3:1 and the wash ≥ 13:1.
- **Choreography target:** the transition decision should choose a choreography in which the veil stays at or below 0.1, measured with `name_transition.py`'s method on the catalog photos.

### 6.8 Storage, sources, lifecycle (`:app`)

**`BackdropStore`** writes to `filesDir/backdrops/`. Every file is written to a temp name and renamed, and the record is written last.
- `<key>.jpg`: the crop, JPEG quality 90, at window px;
- `<key>-soft.png`;
- `<key>-bounds.bin`;
- `backdrops.json`, with one `BackdropRecord` each:
  - key, source (`Picked`, `HomeAssistant`), file names;
  - seed hue and chroma;
  - `ImageFit` per theme (`washAlpha`, `roomTopRampEnd`, `imageRange`);
  - window size in dp;
  - `algorithm` (an int; a bump re-prepares).

**Sources:**
- **Photo picker:** the user crops to the window aspect. Then: store, prepare, record.
- **Area picture:** this is the starting value when the room has no backdrop change.
  - `:ha-client` exposes `backdropImage(roomId): ByteArray?`. It requests `/api/image/serve/<id>/original`, because the 256 and 512 thumbnails are square and too small.
  - `:app` centre-crops it to the window aspect and prepares it. A changed `picture` is fetched again.

**Lifecycle:**
- **Cold start:** `paletteOf` from the record at once. The generated wash in the seed's palette is drawn until the PNG and the sharp image are loaded, then they cross-fade in.
- **Theme or accent change:** recompute the palette only. The soft layer is theme-independent.
- **Window size change:**
  - The soft layer is drawn aspect-cover. α\* stays valid, because a crop's worst pixel is never worse than the whole bitmap's.
  - The room-top fit is re-solved in the background from the JPEG. Until then `rampEnd` = 1.0, which hides the sharp image in the zone and is safe by construction.
- **Decode or fetch failure, or removal:** the generated backdrop for that key (acceptance item 5). The record is deleted.

### 6.9 Edge cases

| Case | Behaviour |
|---|---|
| Grey photo, or a seed cluster too dark or light | Neutral seed C 0.01 at the most populous cluster's hue: near-neutral surfaces |
| Saturated or violet photo | Capped at 0.05, or 0.018 at 290–310° |
| All-white or all-black photo | α\* rises up to 1 (the plain wash) and `rampEnd` up to 1. Legible, and looks like the generated backdrop |
| 30 rooms | Each slot is used at most 3 times, spread by the least-used rule |
| Area renamed in Home Assistant | No repaint (the key is the id) |
| Area deleted in Home Assistant | Rooms created after it may repaint |
| Home Assistant before 1.7 (all `created_at` = 0) | Order by area id |
| 200 % font | The room header must stay inside the text zone (0.62–1.0 of 360 dp). If the specification needs it higher, `Washes.roomTopRampEnd` moves up with it. The rest of the screen is covered by the whole-window α\* |
| Wide-gamut photo | Decoded to sRGB, so the measured pixels are the drawn ones |
| Graphite accent (C 0) | All accent roles are neutral. `accentOnLitDisabled` cannot differ in hue from `onSurfaceMuted`; on and off are carried by lightness and the state text |

### 6.10 Tests (`:design`, `src/test/kotlin/…/palette/ContrastTest.kt`, JVM; brief §8: the contrast guarantee only)

1. **`every role requirement holds for every seed accent and theme`:** the `sweep.py` matrix (72 hues × chromas 0, 0.01, 0.02, 0.032, 0.04, 0.05 × 6 accents × 2 themes) against every "must meet" of spec §9.1–9.4 that §6.4 does not except.
2. **`generated washes hold between their stops`:** for 12 slots × 2 themes, `onSurface`, `onSurfaceMuted` and `outline` against 33 encoded-sRGB interpolation samples of the wash. `onSurface` against the room face's two stops.
3. **`image backdrops hold at their worst pixel`:** the prepare step on synthetic worst cases:
   - white, black, a 6 px checker, small highlights on black, a 1 px white line on mid grey;
   - a saturated 300° field.

   Then render the 8-bit soft layer under the solved wash, upscaled ×4 bilinear, plus the room-top zone, and assert 4.6 at every pixel for `onSurface` and `onSurfaceMuted`, in light and dark, for Home and room.
4. **`fixed image scrims hold against pure white`:**
   - card 0.78 ≥ the solve for `onImage` and `onImageMuted`;
   - warning 0.86 ≥ the solve with `warningOnImage`;
   - status bar 0.43 ≥ the solve for 3.1.
5. **`palette mix holds midway`:** `lerp` at 0.25, 0.5 and 0.75 between any two generated palettes, and Home, in each theme: `onSurface` and `onSurfaceMuted` against the lerped backdrop roles and surfaces.
6. **`the name veil never exceeds its bound`:** the per-frame veil solve against a pure-white and a pure-black zone returns ≤ 0.43.

A real defect adds one regression case here.

### 6.11 Check on a real phone

- Does the gradient dither reach the screen on API 29–33, on a dark wash on OLED?
  - Fallback: a pre-dithered 64 px × window-height strip in `ImageShader` with `TileMode.Repeated` in x and `TileMode.Clamp` in y, about 0.6 MB.
- Does a `HARDWARE` bitmap draw inside `ImageShader` and `CompositeShader` on API 29?
  - Fallback: keep the sharp image as `ARGB_8888`, uploaded by `prepareToDraw`.
- Prepare time on ART for 10 area pictures at first start.
- EXIF orientation of Home Assistant's `original` (not transposed by Home Assistant).
- Whether the name veil reads as a moving patch.
- Status-bar icon polarity over a sharp top.

## 7. Risks and mitigations

| Risk | Mitigation |
|---|---|
| The gradient dither is ignored on older GPUs, and dark washes band | A pre-dithered strip fallback (§6.11). The wash spans only 10–15 code values, so this is the first device check |
| A `HARDWARE` bitmap in a shader fails on some API 29 drivers | Software sharp bitmap fallback. The memory is the same, and it is uploaded once |
| Home photos look more veiled than E's e/03 (α\* up to 0.72 / 0.75) | That is the cost of the brief's worst-spot rule with real secondary text. The muted lever runs first, which cuts the binding cases from 26 to 15 of 26. Critique may lower the Home blur or saturation tokens; it may not lower the targets |
| `onSurfaceMuted` at L 0.34 weakens the hierarchy against `onSurface` at 0.20 | Only on image backdrops that need it. Hierarchy is also carried by size and weight (text styles). Critique checks the catalog's image rows |
| The name veil looks like a moving patch | It is bounded, at most 0.22 measured. The transition decision is asked to keep it at or below 0.1 by choreography, and it is checked on the phone |
| "Worst spot" read as the worst single pixel is stricter than the brief may mean | Kept on purpose: it is unambiguous and testable. A lead ruling to a "spot" of a few dp would only lower α\*, and no code changes beyond a pooling step |
| Prepare time with many area pictures at first start | The generated backdrops show at once. Images are prepared one at a time and cross-fade in. The time is measured in the emulator run |
| Hue taper still reads as purple in some light | Steepen the taper (`Seeds.chromaCap`). Do not delete slots |
| Spec requirements that cannot be met (hold track in dark, `warningSurface` against `lit` in dark) | Reported in §6.4 for spec pass 2 to relax. The sweep encodes what is met |

## Glossary additions proposed

Accepted into `glossary.md` on 2026-12-01 (Seed, Wash with its wash ramp, Soft layer, Text zone and luminance bounds); the specification's tone tokens are renamed to `Washes.*` there.

| Term | Meaning | Not |
|---|---|---|
| **Seed** (`Seed`) | The hue and chroma, in OKLCH, that a palette is derived from: from a backdrop image by quantisation, or from the 12 generated hues by the room's key | source colour, key colour, base colour |
| **Wash** | The vertical gradient from `backdropTop` to `backdropBottom`. Opaque, it is the generated backdrop. Over a backdrop image, it lies at the wash alpha over the soft layer | tone (the glossary's "tone" is a lightness step), tint, overlay, veil |
| **Soft layer** | The blurred, desaturated, theme-independent bitmap of a backdrop image, computed once and drawn behind controls | blur layer, frosted, background image |
| **Text zone** | A fixed region where text sits over a sharp image or a composite, and where legibility is solved or proven: the room-top header, the room card's bottom, the status-bar strip, and the travelling name | scrim zone, band, safe area |
| **Luminance bounds** (`LuminanceBounds`) | The per-cell channel minima and maxima of a sharp image, used to keep the travelling name legible on every frame | luminance map, histogram |

Also for the glossary owner: the specification's pass 1 uses "tone" for the overlay over images (`Scrims.roomToneTop`, "tone ramp"). That clashes with the glossary's **Tone**, a lightness step. Pass 2 should rename these tokens to the wash: `Washes.roomTop`, `Washes.roomBottom`, `Washes.homeTop`, `Washes.homeBottom`, `Washes.roomTopRampStart` and `Washes.roomTopRampEnd`.
