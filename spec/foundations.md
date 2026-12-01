# Foundations

Pass 2 with the round-0 and round-1 revisions (marked "round 0" and "round 1"). Every value below has a token name. Components (`components.md`) and screens (`screens.md`) use these names and nothing else.

## 1. Tokens in code

### 1.1 Where tokens live
All tokens are Kotlin values in `:design`, package `io.github.hazymorning.zuhause.design`. One object per kind:

| Object | Kind | File |
|---|---|---|
| `TextStyles` | text styles | `TextStyles.kt` |
| `Spacing` | spacing scale and named gaps | `Spacing.kt` |
| `Radii` | corner radii | `Radii.kt` |
| `Strokes` | stroke widths and dash patterns | `Strokes.kt` |
| `IconSizes` | icon sizes | `IconSizes.kt` |
| `Sizes` | fixed component measurements (heights, widths, discs) | `Sizes.kt` |
| `TouchTargets` | touch target sizes | `TouchTargets.kt` |
| `Elevations` | the one elevation | `Elevations.kt` |
| `Blurs` | blur radii and image treatment | `Blurs.kt` |
| `Scrims` | scrim colours and alpha stops | `Scrims.kt` |
| `Washes` | wash floors over a backdrop image and the wash ramp at the room top | `Washes.kt` |
| `Alphas` | opacity values | `Alphas.kt` |
| `Palette` | colour roles, one instance per backdrop and theme, provided through `LocalPalette` | `palette/Palette.kt` |
| `FixedColours` | colours that are never derived (light swatches, image text) | `FixedColours.kt` |
| `Haptics` | haptic per interaction | `Haptics.kt` |
| `Timing` | behaviour timings that are not motion (components 0.2, 0.3) | `Timing.kt` |
| `Steps` | value steps: brightness detents, hold ticks | `Steps.kt` |
| `Motion` | durations, easings and springs of every transition (section 12) | `Motion.kt` |
| `Easings` | the cubic Bézier curves `Motion` uses | `Easings.kt` |
| `Gradients` | gradient angles | `Gradients.kt` |
| `Counts` | counts the layout and screens use (favourite slots, grouping threshold, status parts) | `Counts.kt` |
| `Seeds` | seed extraction and generated hues (9.6) | `palette/Seeds.kt` |
| `Contrast` | contrast targets, the solver step and the solve and test tolerances (9.6) | `palette/Contrast.kt` |
| `Formats` | number, unit and time formats and the part separator `Formats.SEPARATOR` (" · ") (10) | `Formats.kt` |

**Value types** (in `:design`, package `….design`):
- `DashedStroke(width: Dp, dash: Dp, gap: Dp)`, `@Immutable`: a dashed stroke drawn inside its shape, starting at the top-left corner after the radius and running clockwise, with `PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f)`. `Strokes.unavailable`, `Strokes.hidden` and `Strokes.dropSlot` are of this type.
- `ScrimFade(colour: Color, length: Dp)`, `@Immutable`: `colour` flat from the top edge over the status-bar inset, then linear to transparent over `length` below the inset. `Scrims.systemBar` is of this type.
- `TextScrim(colour: Color, alpha: Float, ramp: Dp)`, `@Immutable`: a vertical scrim anchored to the top edge of the text block it protects (round 0). Transparent from the top of the image down to `ramp` above the text block's top edge, then linear to `alpha` at that edge, then flat at `alpha` to the bottom of the image. Because it moves with the text block, it holds at every font scale and name length. `Scrims.roomCardImage`, `Scrims.roomCardImageWarning` and `Scrims.cameraStill` are of this type (8.6).
- **Per-theme tokens.** A token with a light and a dark value (`Scrims.sheet`, the `Washes` floors) is a `@Composable @ReadOnlyComposable` getter that returns the current theme's value; the two values are `internal` and named `<token>Light` and `<token>Dark`, so the catalog and the contrast test can read both. Tables below give both values.

`AppTheme` provides `LocalPalette`, the text styles scaled for the current font scale (2.4), a `Density` whose `fontScale` is 1 (2.4), `LocalIndication` = `PressIndication` (1.3) and the motion scheme of 12.3.

**Per-room palettes (round 0).** `AppTheme(backdrop: Backdrop = Backdrop.Generated(Seed.Home), accent: Accent = the enclosing accent, content)` is the one provider. `:app` calls it once at the root with Home's backdrop and the user's accent, and again, nested, around each subtree that shows another backdrop: a room (`RoomScreen`), a room card or room tile (its face and text use its room's palette), and a room's sheets. A nested call passes only `backdrop`; the accent is inherited from the enclosing `AppTheme`, so there is exactly one accent app-wide. Nothing else provides `LocalPalette`.

### 1.2 The token check
- Outside `:design`, the build rejects colour literals, `dp`/`sp` literals, `TextStyle(...)` constructors and any number other than 0 and 1 (state.md, Build). This specification names the values that code inside `:design` holds.
- Feature code reads `Palette` roles, never a colour. It uses components from `….design.component` and never draws a card, button or sheet itself.
- Input modifiers live in `:design` only (components 0.3). A detekt `ForbiddenMethodCall` rule rejects `Modifier.clickable`, `combinedClickable`, `draggable`, `pointerInput` and every `detect…Gestures` call outside `:design`, so no screen can swallow a long press unseen.
- The catalog lives in `:design`'s debug source set, `design/src/debug/kotlin/io/github/hazymorning/zuhause/design/catalog/`, package `io.github.hazymorning.zuhause.design.catalog`. It is never in `:app`, where the token check would reject its raw values. `:app`'s render harness renders it through a specimen.

### 1.3 Material 3 foundations
The app runs on Material 3 for what the platform provides: `MaterialTheme` (so text selection, cursors and platform widgets pick up our roles), `ModalBottomSheet` for sheets, `BasicTextField` for fields, `LazyColumn`/`LazyRow`/`LazyVerticalGrid` for lists.

No stock Material component is shown as is. Buttons, switches, segmented buttons, sliders, chips, cards, top app bars, snackbars, navigation bars and FABs from Material are not used. Every visible control is one of our components.

**No ripple anywhere.** `MaterialTheme` sets `LocalIndication` to Material's ripple (material3 1.5.0, `MaterialThemeKt`). `AppTheme` therefore provides, inside `MaterialTheme`:
- `LocalIndication provides PressIndication` (components 1.2), which draws only the pressed state: scale and pressed surface, no ripple, no state layer;
- `LocalRippleConfiguration provides null` (material3 1.5.0 `RippleKt`), so a Material part that draws its own ripple (the sheet's internals) draws none.

Every pressable component uses `LocalIndication.current`; none passes its own indication.

`MaterialTheme.colorScheme` is filled from the palette so that anything the platform draws matches:

| colorScheme slot | Palette role |
|---|---|
| `primary`, `surfaceTint` | `action` |
| `onPrimary` | `onAction` |
| `background` | `backdropBottom` |
| `onBackground`, `onSurface` | `onSurface` |
| `surface`, `surfaceContainerLow` … `surfaceContainerHighest` | `surfaceSheet` |
| `onSurfaceVariant` | `onSurfaceMuted` |
| `outline` | `outline` |
| `outlineVariant` | `hairline` |
| `error` | `warning` |
| `scrim` | `Scrims.sheet` (8.6) |

`MaterialTheme(colorScheme, motionScheme = AppMotionScheme, …)`: the motion scheme of 12.3, so the sheet moves with our tokens.

`LocalTextSelectionColors`: handle `selection`, background `selection` at `Alphas.textSelection` (0.30).

## 2. Type

### 2.1 Family and licence
- **Figtree**, designer Erik Kennedy, SIL Open Font License 1.1. Source: `google/fonts`, `ofl/figtree/METADATA.pb` (`license: "OFL"`, upstream https://github.com/erikdkennedy/figtree, upstream commit `032dfa7fe219ef3a02890d6d3add84eacc9aebfe`). Read on 2026-12-01.
- One variable font with one axis, `wght` 300 to 900 (default instance 300). Latin and Latin Extended.
- Checked in the file on 2026-12-01: it has U+2212 (minus), U+00A0 (no-break space), U+00B0 (°), U+00B7 (·), U+2026 (…), U+2013 (–), U+00E4/F6/FC/DF and U+1E9E (ß, ẞ), U+201E/U+201C (German quotes) and U+00D7 (×). It does **not** have U+202F (narrow no-break space), U+2009 (thin space) or U+2032 (′). The copy and number formats use none of those three (section 10).
- OpenType features present: `tnum`, `pnum`, `case`, `frac`, `ss01`, `ss02` and others. Used: `tnum` (2.3).

### 2.2 Files to bundle

| File in the repository | Source | Size | SHA-256 |
|---|---|---|---|
| `design/src/main/res/font/figtree.ttf` | `https://raw.githubusercontent.com/google/fonts/main/ofl/figtree/Figtree%5Bwght%5D.ttf`, renamed (resource names allow no brackets) | 62 712 bytes | `26ad3db9b31ff7dde67a91ff515d022d2f495cd506590699cf264f0bfe6fb714` |
| `design/src/main/assets/licences/figtree-ofl.txt` | `https://raw.githubusercontent.com/google/fonts/main/ofl/figtree/OFL.txt` | – | – |

The italic file is not bundled; no style is italic. The OFL text ships in the APK, which is what the licence requires; no screen shows it.

`FontFamily` in `TextStyles.kt` declares the one file six times, each with `FontVariation.Settings(FontVariation.weight(w))` and `FontWeight(w)` for w = 400, 500, 600, 700, 800, 900. Text styles use only 400, 500 and 600. The three heavier entries exist for Android's "Bold text" setting, which adds 300 to every weight (`Configuration.fontWeightAdjustment`).

**Decision: `AppTheme` does not apply the bold-text adjustment; Compose does.** Verified in ui-text-android 1.13.0 (the version BOM 2026.11.01 resolves), by bytecode: `createFontFamilyResolver(Context)`, which the platform view uses, installs `AndroidFontResolveInterceptor(context)`; its `interceptFontWeight` adds `fontWeightAdjustment` to every requested weight unless the adjustment is 0 or `FONT_WEIGHT_ADJUSTMENT_UNDEFINED`, and coerces the result into 1..1000. Applying it in `AppTheme` as well would add 300 twice. The cap at 900 is the font family itself: the heaviest declared entry is 900, and the font matcher resolves any heavier request to it. With the styles' weights (at most 600) the adjusted weight never passes 900. The catalog renders f = 1.0 with `fontWeightAdjustment` 300 once per text style.

### 2.3 Text styles

**Decision:** E's style names "title" and "label" are not used, because the glossary forbids both words as names for the Name concept, and these styles mostly set names. The styles are named by role in the type scale.

| Token | Size (sp) | Line height (sp) | Weight | Tracking (em) | `tnum` | Max scale | Used for |
|---|---|---|---|---|---|---|---|
| `TextStyles.numeralXl` | 64 | 68 | 500 | −0.020 | yes | 1.2 | climate sheet target |
| `TextStyles.numeralL` | 44 | 48 | 500 | −0.020 | yes | 1.3 | large card value (brightness, current temperature) |
| `TextStyles.headingL` | 34 | 40 | 600 | −0.015 | no | 1.4 | room name in the room header, current weather temperature, All rooms and Settings heading, Connect heading |
| `TextStyles.headingM` | 30 | 36 | 600 | −0.012 | no | 1.4 | status line, room-name field in edit mode |
| `TextStyles.headingS` | 24 | 30 | 600 | −0.010 | no | 1.6 | room card name, sheet head name, large card name, edit header, empty-state line |
| `TextStyles.numeralM` | 28 | 32 | 500 | −0.010 | yes | 1.5 | sensor value on a card, small/wide card aside value (temperature, percentage) |
| `TextStyles.strong` | 17 | 22 | 600 | 0 | no | 2.0 | card name, button text, row name, room-light bar name, room tile name |
| `TextStyles.body` | 16 | 22 | 400 | 0 | no | 2.0 | greeting, room meta line, notice, field text, sheet prose |
| `TextStyles.support` | 15 | 20 | 400 | 0.005 | yes | 2.0 | card state line, row sub-line, sheet sub-line |
| `TextStyles.supportStrong` | 15 | 20 | 600 | 0.005 | yes | 2.0 | error text in a card's state line or a bar ("Didn't respond", "Jammed") |
| `TextStyles.section` | 15 | 20 | 600 | 0.010 | no | 2.0 | section and group headings (never upper case) |
| `TextStyles.small` | 14 | 18 | 500 | 0.010 | no | 2.0 | weather days, swatch names, edit bar names, sizes under choices. The smallest text anywhere |

- Font: Figtree for every style. `fontFeatureSettings = "tnum"` where the table says yes, so changing numbers (brightness while dragging, temperatures) do not jitter. Prose styles keep proportional figures.
- `TextStyles.support` has `tnum` because it carries "75 %" during a drag.
- No style is upper case, italic or underlined. Links are not underlined; a following chevron marks them (components 5.4).
- Line height is applied with `LineHeightStyle(alignment = Center, trim = None)` and `includeFontPadding = false`.
- **Words are never split without a hyphen, and hyphenation is the last resort (round 0, round 1).** Every style sets `lineBreak = LineBreak.Paragraph` and `hyphens = Hyphens.None`. `AppText` (components 1.1) lays a text out once so; only when that layout breaks a line inside a word (a line ends between two letters, which happens only for a word wider than its line), it lays the text out again with `hyphens = Hyphens.Auto` and draws that second layout. So a word that fits on a line of its own is never hyphenated, and a word longer than its line breaks at a hyphenation point, with a hyphen ("Kinder-zimmer"). **Round 1:** pass 2's `Hyphens.Auto` on every style let the line breaker hyphenate words that would have fitted on the next line ("Kinderzim-mer" on a full-width card).
- **Hyphenation language (round 1).** UI copy uses the app locale as `localeList`. Names that come from Home Assistant (the home's, rooms', controls', areas' and levels' names, and every name derived from them) use the home's language (`Home.language` from `:ha-client`, mapped to a `Locale`) when it is English or German, else the app locale; `AppText` takes it as `nameLocale`. A German name on an English phone therefore breaks as "Kinder-zimmer", not "Kinderz-immer". Layouts that would otherwise give a word less than its own width reflow first (components 0.7).
- `TextStyles.sizeNumeralUnit`: the unit after a sensor value ("640 ppm") is set in `TextStyles.support` on the same baseline.

### 2.4 Scaling up to 200 %
The platform scales sp linearly on Android 10 to 13 and nonlinearly from 14. To get the same result on every version, `AppTheme` reads `Configuration.fontScale` (f, 1.0 to 2.0 on phones), provides a `Density` with `fontScale = 1` to its content, and builds every text style itself:

`factor(style) = min(f, maxScale(style))`, `size = base size × factor`, `line height = base line height × factor`. Tracking stays as given (it is relative to size).

Examples:

| Style | 100 % | 130 % | 150 % | 200 % |
|---|---|---|---|---|
| `numeralXl` | 64 / 68 | 76.8 / 81.6 | 76.8 / 81.6 | 76.8 / 81.6 |
| `numeralL` | 44 / 48 | 57.2 / 62.4 | 57.2 / 62.4 | 57.2 / 62.4 |
| `headingL` | 34 / 40 | 44.2 / 52 | 47.6 / 56 | 47.6 / 56 |
| `headingM` | 30 / 36 | 39 / 46.8 | 42 / 50.4 | 42 / 50.4 |
| `headingS` | 24 / 30 | 31.2 / 39 | 36 / 45 | 38.4 / 48 |
| `numeralM` | 28 / 32 | 36.4 / 41.6 | 42 / 48 | 42 / 48 |
| `strong` | 17 / 22 | 22.1 / 28.6 | 25.5 / 33 | 34 / 44 |
| `body` | 16 / 22 | 20.8 / 28.6 | 24 / 33 | 32 / 44 |
| `support`, `supportStrong`, `section` | 15 / 20 | 19.5 / 26 | 22.5 / 30 | 30 / 40 |
| `small` | 14 / 18 | 18.2 / 23.4 | 21 / 27 | 28 / 36 |

Icons that sit in a line of text (chevrons after status parts and links, the pending ring, the warning mark in a state line) scale with that text's factor: `size = IconSizes.x × factor(style of the line)`. Every other icon scales by `min(f, IconSizes.maxScale)` with `IconSizes.maxScale = 1.25`. The stroke stays `Strokes.icon` at every size (6.3).

Layout thresholds that depend on f are named:
- `TextStyles.scaleOneColumn = 1.5`: from this scale on, every card grid has one column (screens 0.4) and the reflows by scale apply (components 0.7); the reflows by need apply at every scale (round 1).
- `TextStyles.scaleFewerStatusParts = 1.3`: from this scale on, the status line shows at most two parts (screens 1.3).
- `TextStyles.scaleNoForecast = 1.5`: from this scale on, the weather block drops the forecast days (components 6.2).

## 3. Spacing

### 3.1 Scale (4 dp grid)

| Token | dp |
|---|---|
| `Spacing.s1` | 4 |
| `Spacing.s2` | 8 |
| `Spacing.s3` | 12 |
| `Spacing.s4` | 16 |
| `Spacing.s5` | 20 |
| `Spacing.s6` | 24 |
| `Spacing.s8` | 32 |
| `Spacing.s10` | 40 |
| `Spacing.s12` | 48 |
| `Spacing.s16` | 64 |
| `Spacing.s24` | 96 |

Every padding, gap and offset in this specification is one of these or a named alias below. **Decision:** E's off-grid values move to the grid: card padding 14 → 16, room card padding 18/22 → 20/24, room-light bar gap 14 → 16, slab padding 22 → 24, group heading bottom 10 → 8, status part padding 6 → 4, chip gaps 6 → 8, edit bar top 10 → 8.

### 3.2 Named spacing

| Token | = | Meaning |
|---|---|---|
| `Spacing.screenMargin` | `s5` (20) | left and right margin of every screen and sheet |
| `Spacing.cardGap` | `s3` (12) | gap between cards, horizontal and vertical; between room cards in the room row |
| `Spacing.cardPadding` | `s4` (16) | inner padding of small and wide cards, all sides |
| `Spacing.cardPaddingLarge` | `s5` (20) | inner padding of large cards, all sides |
| `Spacing.cardInnerGap` | `s2` (8) | minimum gap between a card's top row and its text block |
| `Spacing.inlineGap` | `s2` (8) | between an inline icon and its text; between the pending ring and its text |
| `Spacing.sectionGap` | `s5` (20) | space above a section or group heading |
| `Spacing.headingToContent` | `s2` (8) | between a section or group heading's text and the first card |
| `Spacing.blockGap` | `s4` (16) | between Home blocks (favourites grid → weather) |
| `Spacing.sheetBottom` | `s10` (40) | bottom padding of a sheet above the navigation bar inset |
| `Spacing.sheetSectionTop` | `s6` (24) | space above a section heading inside a sheet |
| `Spacing.listBottom` | `s10` (40) | bottom padding of every scrolling screen above the navigation bar inset |
| `Spacing.roomCardPeek` | `s16` + `s4` (80) | how much of the next room card shows (screens 1.6) |

## 4. Radii

| Token | dp | Used by |
|---|---|---|
| `Radii.card` | 20 | cards, weather block, room-light bar, notice-free rows that look like cards (reset rows), drop slots, choice tiles, backdrop choice tiles |
| `Radii.roomCard` | 28 | room cards on Home |
| `Radii.roomTile` | 24 | room tiles in All rooms |
| `Radii.sheet` | 28 | top corners of every sheet and of the edit bar |
| `Radii.slab` | 24 | brightness, volume and cover slabs in sheets |
| `Radii.field` | 16 | text fields, the room-name field |
| `Radii.artSmall` | 12 | media art on a wide card (64 dp) |
| `Radii.artLarge` | 16 | media art on a large card (120 dp); camera still in its sheet |
| `Radii.artSheet` | 18 | media art in the media sheet |
| `Radii.silhouette` | 4 | card silhouettes inside the size choice |
| `Radii.button` | 24 (round 0) | `MainButton` and `QuietButton` at `Sizes.buttonHeight` (half its height, so a button whose text wraps keeps the same corners) |
| `Radii.buttonLarge` | 32 | the same at `Sizes.buttonHeightLarge` |
| `Radii.full` | 50 % | discs, swatches, search field, pending ring, grips, the progress line |

## 5. Strokes

| Token | Value | Used by |
|---|---|---|
| `Strokes.icon` | 1.75 dp at every icon size | every icon |
| `Strokes.error` | 2 dp, inside the shape | error outline on cards, room-light disc and bar; jammed lock |
| `Strokes.unavailable` | `DashedStroke(width = 1.5 dp, dash = 6 dp, gap = 4 dp)` | unavailable cards, room-light disc and bar when every room light is unavailable |
| `Strokes.hidden` | `DashedStroke(width = 1.5 dp, dash = 6 dp, gap = 4 dp)` | hidden cards and rooms in edit mode (same look as unavailable, different role, see components 3.15) |
| `Strokes.dropSlot` | `DashedStroke(width = 2 dp, dash = 8 dp, gap = 6 dp)` | drop slot while moving; an empty group in edit mode |
| `Strokes.selectionGap` | 3 dp | the ring of `surfaceSheet` between a selected swatch or tile and its selection ring |
| `Strokes.selection` | 3 dp | selection ring outside the gap |
| `Strokes.focus` | 3 dp, outside the shape | keyboard focus ring (hardware keyboard only) in `selection` |
| `Strokes.focusOffset` | 2 dp | gap between a shape's edge and its focus ring |
| `Strokes.hairline` | 1 dp | row dividers in lists (Add card, Settings) |
| `Strokes.ring` | 2 dp | pending ring track and arc |
| `Strokes.coverEdge` | 2 dp | the lower edge of a cover band on a card |
| `Strokes.coverEdgeSheet` | 3 dp | the same edge on the cover slab in the cover sheet |
| `Strokes.hold` | 4 dp, inside the shape | the hold track and its progress (components 3.13) |
| `Strokes.holdTick` | 2 dp | width of a tick across the hold track (its length is `Sizes.holdTick`) |
| `Strokes.fieldFocus` | 2 dp, inside the shape | a focused text field, in `selection` |
| `Strokes.imageRing` | 1 dp | ring around a card image thumbnail, in `hairline` |
| `Strokes.cropFrame` | 2 dp | the frame edge in the crop sheet, in `FixedColours.onImage` |

Dashes start at the top-left corner after the radius and run clockwise (`DashedStroke`, 1.1).

## 6. Icons

### 6.1 Family and licence
- **Lucide**, package `lucide-static` version **1.84.0**, ISC licence (`package.json`: `"license": "ISC"`; tarball `https://registry.npmjs.org/lucide-static/-/lucide-static-1.84.0.tgz`). Drawn on a 24 × 24 grid with round caps and joins.
- The ISC notice ships as `design/src/main/assets/licences/lucide-isc.txt`, copied from the package's `LICENSE`.
- One family, one stroke weight. No filled icons, no second family, no `mdi:` icon from Home Assistant is ever shown (glossary: Icon).

### 6.2 Files
- Every icon is a vector drawable `design/src/main/res/drawable/icon_<name>.xml`, named by the glossary concept (6.4), never by the Lucide name.
- Conversion rule, the same for every icon: viewport 24 × 24, width and height 24 dp; every `<path>`, `<circle>`, `<ellipse>`, `<rect>` (with `rx`), `<line>`, `<polyline>` and `<polygon>` becomes one `<path>` with `android:fillColor="#00000000"`, `android:strokeColor="#FF000000"`, `android:strokeWidth="1.75"`, `android:strokeLineCap="round"`, `android:strokeLineJoin="round"`. Lucide's own stroke width of 2 is replaced. The colour is set by the component (6.3).
- The conversion is done once by `design/icons/convert.py` (kept in the repository, Python standard library only, run by hand, never by the build). It reads the 1.84.0 tarball and the table in 6.4 and writes the drawables. The tarball itself is not committed.

### 6.3 Rendering at one stroke weight
The `Icon` component (components 1.3) loads the drawable with `ImageVector.vectorResource`, rebuilds it once per (icon, rendered size) with every path's `strokeLineWidth = Strokes.icon × 24 / rendered size`, and caches the result. The rendered size is an `IconSizes` token (6.5) times its scale factor from 2.4 (`min(f, IconSizes.maxScale)`, or the factor of the text line it sits in), so 35 dp (`IconSizes.wide` at 1.25) is a rendered size, and the stroke is 1.75 dp at every rendered size. Tint: the colour role the component names. **Round 1:** pass 2 said "never drawn at a size not in 6.5", which the scaling of 2.4 contradicts; the rule is that every icon starts from a 6.5 token and only 2.4 scales it.

### 6.4 Icon list
Name (`icon_<name>`) → Lucide source → where it is used.

**Card types and kinds**

| Icon | Lucide | Used for |
|---|---|---|
| `icon_light_ceiling` | `lamp-ceiling` | Light card, kind ceiling (name contains a ceiling word, 6.6); room light (room-light disc and bar) |
| `icon_light_floor` | `lamp-floor` | Light, kind floor lamp |
| `icon_light_desk` | `lamp-desk` | Light, kind desk/reading lamp |
| `icon_light_table` | `lamp` | Light, kind table lamp |
| `icon_light_wall` | `lamp-wall-up` | Light, kind wall light |
| `icon_light_bulb` | `lightbulb` | Light, any other; default for Light |
| `icon_light_strip` | `blend` | Light, kind strip/backlight/LED |
| `icon_outlet` | `plug` | Switch, kind outlet (default for Switch) |
| `icon_switch` | `power` | Switch, kind switch; Generic that can toggle with no better icon |
| `icon_heating` | `flame` | Climate card while heating (any lit climate in heat mode) |
| `icon_thermostat` | `thermometer` | Climate card not heating; Sensor, kind temperature |
| `icon_cooling` | `snowflake` | Climate card while cooling |
| `icon_fan` | `fan` | Generic, kind fan; climate mode "Fan" |
| `icon_blind` | `blinds` | Cover, kinds blind, shade, shutter, awning |
| `icon_curtain` | `panel-top-open` | Cover, kind curtain |
| `icon_garage` | `warehouse` | Cover, kind garage door; Detector, kind garage door |
| `icon_gate` | `fence` | Cover, kind gate |
| `icon_speaker` | `speaker` | Media, kind speaker (default for Media) |
| `icon_tv` | `tv` | Media, kind TV |
| `icon_receiver` | `radio` | Media, kind receiver |
| `icon_scene` | `circle-play` | Scene (scene or script) fallback (6.6) |
| `icon_humidity` | `droplet` | Sensor, kind humidity |
| `icon_air` | `wind` | Sensor, kinds CO₂, VOC, PM2.5, air quality |
| `icon_power` | `zap` | Sensor, kinds power, energy, current, voltage |
| `icon_battery` | `battery-medium` | Sensor, kind battery |
| `icon_illuminance` | `sun-dim` | Sensor, kind illuminance |
| `icon_sensor` | `gauge` | Sensor, any other kind |
| `icon_door_open` | `door-open` | Detector, kind door, open |
| `icon_door_closed` | `door-closed` | Detector, kind door, closed |
| `icon_window` | `app-window` | Detector, kind window (both states; the state shows on the surface) |
| `icon_motion` | `footprints` | Detector, kinds motion, occupancy, presence |
| `icon_leak` | `droplets` | Detector, kind moisture |
| `icon_smoke` | `alarm-smoke` | Detector, kinds smoke, gas, carbon monoxide |
| `icon_detector` | `circle-dot` | Detector, any other kind |
| `icon_lock_closed` | `lock` | Lock, locked, locking, jammed |
| `icon_lock_open` | `lock-open` | Lock, unlocked, unlocking, open |
| `icon_camera` | `cctv` | Camera (shown only when there is no still) |
| `icon_generic` | `circle-dot` | Generic, any domain without a better icon |

`icon_detector` and `icon_generic` share one source. Lucide 1.84.0 has no vacuum robot; a vacuum is a Generic card with `icon_generic`, and no second family is added for it.

**Scene icons** (6.6 picks one): `icon_scene_movie` (`clapperboard`), `icon_scene_night` (`moon`), `icon_scene_morning` (`sunrise`), `icon_scene_evening` (`sunset`), `icon_scene_dinner` (`utensils`), `icon_scene_relax` (`sofa`), `icon_scene_reading` (`book-open`), `icon_scene_music` (`music`), `icon_scene_off` (`power-off`), `icon_scene_leave` (`log-out`), `icon_scene_arrive` (`house`), `icon_scene_bath` (`bath`), `icon_scene_coffee` (`coffee`), `icon_scene_sleep` (`bed-double`).

**Weather** (one per Home Assistant condition, mapped one to one in `:ha-client`; `WeatherCondition` names in brackets)

| Icon | Lucide | Condition |
|---|---|---|
| `icon_weather_clear_night` | `moon` | ClearNight |
| `icon_weather_cloudy` | `cloud` | Cloudy |
| `icon_weather_exceptional` | `triangle-alert` | Exceptional (drawn in `onSurface`, never in a warning colour) |
| `icon_weather_fog` | `cloud-fog` | Fog |
| `icon_weather_hail` | `cloud-hail` | Hail |
| `icon_weather_lightning` | `cloud-lightning` | Lightning, LightningRainy |
| `icon_weather_partly_cloudy` | `cloud-sun` | PartlyCloudy (day) |
| `icon_weather_partly_cloudy_night` | `cloud-moon` | PartlyCloudy between sunset and sunrise (from the server's sun state; else 20:00–06:00) |
| `icon_weather_pouring` | `cloud-rain-wind` | Pouring |
| `icon_weather_rainy` | `cloud-rain` | Rainy |
| `icon_weather_snowy` | `cloud-snow` | Snowy |
| `icon_weather_sleet` | `cloud-drizzle` | SnowyRainy |
| `icon_weather_sunny` | `sun` | Sunny |
| `icon_weather_windy` | `wind` | Windy, WindyVariant |
| `icon_weather_unknown` | `cloud-off` | weather unavailable or condition unknown |

**Controls, edit mode, connection, states**

| Icon | Lucide | Used for |
|---|---|---|
| `icon_details` | `sliders-horizontal` | details handle on Light, Cover, Media cards |
| `icon_chevron` | `chevron-right` | after status parts, links, row values |
| `icon_back` | `arrow-left` | back button |
| `icon_close` | `x` | close a full-height sheet; dismiss the first-start hint; clear a field |
| `icon_search` | `search` | search field |
| `icon_add` | `plus` | Add card, New room, New group, Add in search rows |
| `icon_rename` | `pencil` | room-name field and group heading in edit mode |
| `icon_move` | `grip-vertical` | group grip in edit mode |
| `icon_hide` | `eye-off` | Hide button; mark on a hidden card |
| `icon_show` | `eye` | Show button |
| `icon_pin` | `pin` | pin toggle row, pinned |
| `icon_unpin` | `pin-off` | pin toggle row, not pinned |
| `icon_reset` | `rotate-ccw` | Reset buttons and edit bar entry |
| `icon_undo` | `undo-2` | Undo in the undo row |
| `icon_backdrop` | `image` | edit bar entry Backdrop; sheet head of the backdrop sheet |
| `icon_choose_image` | `image-plus` | Choose image choice |
| `icon_settings` | `settings` | edit bar entry Settings |
| `icon_rooms` | `layout-grid` | empty room, empty Home |
| `icon_hint` | `hand` | first-start hint |
| `icon_warning` | `triangle-alert` | error mark on cards and in error lines, in a warning role |
| `icon_unavailable` | `circle-off` | unavailable sheet head |
| `icon_no_network` | `wifi-off` | notice: phone offline |
| `icon_server_unreachable` | `server-off` | notice: Home Assistant not reachable; error screen |
| `icon_server` | `house` | Connect: a found server |
| `icon_address` | `globe` | Connect: entered address; Settings external address |
| `icon_home_network` | `house-wifi` | Settings: internal address in use |
| `icon_check` | `check` | selected server on Connect; "Added" in search rows; update up to date |
| `icon_update` | `download` | update notice on Home; update row in Settings |
| `icon_sign_out` | `log-out` | Sign out |
| `icon_brightness` | `sun-medium` | brightness slab |
| `icon_volume` | `volume-1` | volume slab |
| `icon_play` | `play` | media play |
| `icon_pause` | `pause` | media pause |
| `icon_previous` | `skip-back` | media previous |
| `icon_next` | `skip-forward` | media next |
| `icon_open` | `arrow-up` | cover Open |
| `icon_stop` | `square` | cover Stop |
| `icon_close_cover` | `arrow-down` | cover Close |
| `icon_warmer` | `plus` | climate Warmer tile |
| `icon_cooler` | `minus` | climate Cooler tile |
| `icon_mode_auto` | `thermometer-sun` | climate mode Auto |
| `icon_mode_off` | `power-off` | climate mode Off |
| `icon_cleartext` | `shield-alert` | Connect: unencrypted connection note |

Shared sources, on purpose (same meaning, one glyph): `icon_add`/`icon_warmer` (`plus`); `icon_mode_off`/`icon_scene_off` (`power-off`); `icon_detector`/`icon_generic` (`circle-dot`); `icon_warning`/`icon_weather_exceptional` (`triangle-alert`); `icon_air`/`icon_weather_windy` (`wind`); `icon_scene_night`/`icon_weather_clear_night` (`moon`); `icon_scene_leave`/`icon_sign_out` (`log-out`); `icon_scene_arrive`/`icon_server` (`house`). `icon_cooler` (`minus`) shares with none (round 1: pass 2 listed it with `power-off`).

No sparkle, star, magic-wand, bot, palette or emoji-like icon exists in the list, and none may be added.

### 6.5 Sizes

| Token | dp | Used by |
|---|---|---|
| `IconSizes.ring` | 16 | pending ring |
| `IconSizes.inline` | 20 | inline icons in text lines, buttons, edit bar is not inline (uses `card`), details handle glyph, forecast days, chevrons after `section`/`strong` text |
| `IconSizes.card` | 24 | small card main icon, edit bar, top bar buttons, row icons, chevrons after `headingM` (scaled, 2.4), warning mark on cards |
| `IconSizes.wide` | 28 | wide card main icon, sheet head icon, room-light disc and bar, climate and cover sheet tile icons |
| `IconSizes.large` | 32 | large card main icon, current weather, media play/pause in the sheet |
| `IconSizes.empty` | 40 | empty Home and empty room |
| `IconSizes.maxScale` | 1.25 | upper scale for icons outside text lines (2.4) |

### 6.6 Picking a card's icon
Order, first match wins:
1. The user's icon change (edit mode).
2. Scene cards only: the Home Assistant icon of the scene or script, mapped in `:ha-client` by this table (Material Design Icons name → our icon): `mdi:movie*`, `mdi:television*`, `mdi:filmstrip*` → movie; `mdi:weather-night`, `mdi:moon*`, `mdi:sleep` → night; `mdi:bed*` → sleep; `mdi:weather-sunset-up`, `mdi:alarm*`, `mdi:coffee*` → morning (coffee → coffee); `mdi:weather-sunset*` → evening; `mdi:silverware*`, `mdi:food*` → dinner; `mdi:sofa*`, `mdi:candle*` → relax; `mdi:book*` → reading; `mdi:music*`, `mdi:speaker*` → music; `mdi:power*`, `mdi:lightbulb-off*` → off; `mdi:exit-run`, `mdi:home-export*`, `mdi:door*` → leave; `mdi:home-import*`, `mdi:home*` → arrive; `mdi:bathtub*`, `mdi:shower*` → bath. The `mdi:` string never leaves `:ha-client`.
3. Scene cards only: words in the name, case-insensitive, English or German: movie, film, kino, tv → movie; night, nacht, gute nacht → night; sleep, schlafen → sleep; morning, morgen, wake, aufstehen → morning; evening, abend → evening; dinner, essen, abendessen, lunch → dinner; relax, entspannen, gemütlich, cosy, cozy → relax; read, lesen → reading; music, musik, party → music; off, aus, all off, alles aus → off; leave, away, weg, verlassen, tschüss → leave; home, arrive, heim, ankommen, zuhause → arrive; bath, bad, baden → bath; coffee, kaffee → coffee. Whole words only ("Ausgang" does not match "aus").
4. Light cards: the name words for the kind: ceiling, decke, deckenleuchte, deckenlampe → ceiling; floor, steh, stehlampe → floor; desk, reading, schreibtisch, lese → desk; table, tisch → table; wall, wand → wall; strip, stripe, led, backlight, band → strip.
5. Card type and kind (6.4).
6. `icon_generic`.

## 7. Elevation
There is one elevation, and it has one function: it shows that a card or room card is lifted while it is dragged in edit mode. Nothing else casts a shadow. Sheets, the edit bar and cards at rest are flat.

| Token | Value |
|---|---|
| `Elevations.dragLift` | 12 dp, through `Modifier.shadow(elevation, shape, clip = false, ambientColor, spotColor)` |
| `Elevations.dragLiftAmbient` | `#000000` at alpha 0.12 |
| `Elevations.dragLiftSpot` | `#000000` at alpha 0.22 |
| `Elevations.dragLiftScale` | 1.04 (the lifted card's scale) |

## 8. Backdrop images, blur, washes and scrims
Source: `decisions/palette.md` §6.5–6.8. Nothing is blurred at draw time; API 29 and API 37 take the same path.

### 8.1 Where an image is sharp and where it is soft
- Sharp: on the room card and the room tile, and at the top of a room.
- Soft: behind controls everywhere else (Home with a Home backdrop image, and a room below its top).
- Controls are always opaque. No card, sheet or bar is translucent; there is no frosted glass anywhere.

### 8.2 Stored image and prepare step
- **Stored crop:** `<key>.jpg`, JPEG quality 90, at the window's aspect ratio and size in px, long side at most `Blurs.storedLongSide` (1440 px). The area picture from Home Assistant (`original`, never a thumbnail) is centre-cropped to the window aspect and stored the same way.
- **Prepare step** (worker thread, `Dispatchers.Default`, one image at a time; palette decision §6.5):
  1. Decode with `ImageDecoder`: target size covering the window, `ALLOCATOR_SOFTWARE`, target colour space sRGB. `getPixels` once.
  2. Seed (9.6.2).
  3. Soft layer (8.3).
  4. Per theme: the wash floor, then the two-lever solve (9.6.6), giving `ImageFit(washAlpha, roomTopRampEnd, imageRange)`.
  5. Luminance bounds for the room transition: per `Blurs.boundsCell` (8 dp) cell of the sharp pixels, the minimum and maximum of R, G and B.
  6. Sharp: `copy(Bitmap.Config.HARDWARE, false)`, `prepareToDraw()`. This one instance is drawn by the room card, the room tile, the room transition and the room.
- **Files** beside the crop: `<key>-soft.png` (lossless), `<key>-bounds.bin`, and the record in `backdrops.json` (palette decision §6.8).
- **Budget:** under 150 ms per image on the emulator, measured by the emulator run. Until an image is ready, the generated backdrop of that key shows; then the image cross-fades in over `Motion.backdropCrossfade` (12.2). The first screen is never a spinner.

### 8.3 Soft layer

| Token | Value | Meaning |
|---|---|---|
| `Blurs.softCell` | 4 dp | the image is area-averaged to cells of this size (`ceil(Wdp / 4) × ceil(Hdp / 4)`: 103 × 229 on 412 × 915) |
| `Blurs.room` | 30 dp | Gaussian standard deviation of the soft layer behind a room |
| `Blurs.home` | 22 dp | Gaussian standard deviation of the soft layer behind Home (the picture stays recognisable) |
| `Blurs.boxPasses` | 3 | box-blur passes per axis that approximate the Gaussian: radius `r = round((√(12σ²/3 + 1) − 1) / 2)` cells with σ in cells (σ dp / 4): r = 7 for a room, 5 for Home; edges clamped |
| `Blurs.roomSaturation` | 0.85 | saturation multiplier of the room soft layer, in linear light around Rec. 709 luminance |
| `Blurs.homeSaturation` | 0.95 | the same for Home |
| `Blurs.storedLongSide` | 1440 px | long side of the stored crop |
| `Blurs.boundsCell` | 8 dp | cell of the luminance bounds |

The soft layer is theme-independent, rounded to 8 bit, stored as PNG and drawn with `drawImage(soft, dstSize = window, filterQuality = FilterQuality.Low)` (bilinear), aspect-cover centre crop when the window aspect differs. Pass 1's `Blurs.workScale` and `Blurs.bleed` are removed: the 4 dp cells replace the quarter-size work bitmap, and clamped edges give the same result as the 60 dp bleed with no extra pixels.

### 8.4 Washes (per theme)
The wash is the vertical gradient `backdropTop` → `backdropBottom`. Opaque, it is the generated backdrop. Over a backdrop image it lies over the soft layer at an alpha that is never below its **floor**:

| Token | Light | Dark | Applied to |
|---|---|---|---|
| `Washes.roomTop` | 0.76 | 0.80 | floor of the wash alpha at the top of a room's soft layer |
| `Washes.roomBottom` | 0.82 | 0.82 | floor at the bottom (linear between) |
| `Washes.homeTop` | 0.60 | 0.62 | floor at the top of Home's soft layer |
| `Washes.homeBottom` | 0.70 | 0.70 | floor at the bottom of Home's soft layer |

- **Per image, per theme**, the drawn alpha is `α(y) = max(floor(y), ImageFit.washAlpha)`, where `washAlpha` (α\*) is solved at prepare time (9.6.6) and stored in the record. It is 0 when the floor already holds. Measured on 13 photos: rooms never need more than the floor; Home needs up to 0.72 (light) and 0.75 (dark).
- Drawing: one `drawRect` with a vertical gradient of `backdropTop` → `backdropBottom` whose alpha stops are `α(y)`, with one extra stop where the floor crosses α\*, so the gradient is exact. Wash colours are interpolated in encoded sRGB, as the GPU does.

### 8.5 The sharp top of a room

| Token | Value |
|---|---|
| `Scrims.roomTopHeight` | 360 dp: height of the sharp image region at the top of a room |
| `Scrims.roomTopMaskStart` | 0.42: the sharp image is fully visible down to 42 % of the region, then its alpha falls linearly to 0 at 100 % |
| `Washes.roomTopRampStart` | 0.28: the wash ramp (`backdropTop`) fades in over the sharp image from 28 % of the region … |
| `Washes.roomTopRampEnd` | 0.62: … reaching its end alpha at 62 %, flat after |
| `Washes.roomTopRampStep` | 0.01: the step of the end-alpha search (below) |

- The ramp's **end alpha** starts at the theme's `Washes.roomTop` and is solved per image and theme (`ImageFit.roomTopRampEnd`, 9.6.6): the smallest value, in steps of `Washes.roomTopRampStep` (0.01), searched upward one step at a time, at which `onSurface` and `onSurfaceMuted` hold `Contrast.text` at every pixel of the room-top text zone (0.62 to 1.0 of the region, full width minus the margins). Measured: at most 0.77 (light), 0.81 (dark).
- The room name sits in the theme ink (`onSurface`) on the ramp; there is no title scrim.
- Drawing: one `drawRect` over the top 360 dp with `CompositeShader(dst = CompositeShader(ImageShader(sharp), LinearGradientShader(ramp), SrcOver), src = LinearGradientShader(mask), DstIn)` (palette decision §6.6). The local matrix is set per draw, so the room transition and scrolling move it without re-recording.
- At 200 % font the room header must stay inside the text zone; screens 3.1 keeps it there (`Sizes.roomTitleImageOffset`).
- After a window-size change, until the zone is re-solved in the background, `roomTopRampEnd` = 1.0, which hides the sharp image in the zone and is safe by construction.
- **Scrolled under the status bar (round 0).** The sharp region scrolls with the content; the top bar does not (screens 0.3). While the top bar has no fill (scroll position 0), `Scrims.systemBar` is drawn at the window's top, clipped to the part of the sharp region still on screen, and the status-bar icons are light. As soon as the top bar takes its fill, the fill covers the status-bar inset as well, `Scrims.systemBar` is no longer drawn and the icons follow the theme (14); at scroll position 0 both return. Setting the icon polarity is `:app`'s (one call per change, never per frame).

### 8.6 Scrims

| Token | Value |
|---|---|
| `Scrims.sheet` | light `#181410` at 0.36 (`sheetLight`); dark `#000000` at 0.55 (`sheetDark`). Behind every sheet |
| `Scrims.roomCardImage` | `TextScrim(colour = #0C0A08, alpha = 0.78, ramp = 24 dp)` over the room card or room tile image, anchored to the top of its text block (name and meta). Proven against pure white for `onImage` and `onImageMuted` (0.699 needed) |
| `Scrims.roomCardImageWarning` | `TextScrim(colour = #0C0A08, alpha = 0.86, ramp = 24 dp)`, drawn instead while the card or tile shows `warningOnImage` (0.84 needed) |
| `Scrims.cameraStill` | `TextScrim(colour = #0A0A0A, alpha = 0.72, ramp = 24 dp)` over a camera card's still, anchored to the top of its text block (name and state line). Proven against pure white for `onImage` and `onImageMuted` (0.699 needed). **Round 0:** pass 2's scrim was clear above 30 % of the card, so a two-line name on a 112 dp card, or any name at 200 %, reached the clear part |
| `Scrims.systemBar` | `ScrimFade(colour = #000000 at 0.43, length = 40 dp)`: flat over the status-bar inset, then fading to 0 over 40 dp. Drawn only over a sharp image at the top of a room; status-bar icons are then light. 0.43 holds `Contrast.nonText` for white icons against pure white (0.426 needed). Without a sharp top, icons follow the theme (14) |
| `Scrims.roomTransitionAlpha` | 0.72: the alpha the scrim over the scene beneath a room reaches at progress 0.5 (12.4) |
| `Scrims.roomTransition(backdropTop, progress)` | the room palette's `backdropTop` at `Scrims.roomTransitionAlpha` × `ramp(0, 0.5, progress)` (12.4.3). A function, because its colour is the room's |
| `Scrims.nameVeilDark` | `#0C0A08`: the veil behind the travelling name when it is drawn in `FixedColours.onImage` (12.4) |
| `Scrims.nameVeilMax` | 0.45: the upper bound of the name veil's alpha, proven against pure white and pure black in light and dark. **Round 0:** pass 2's 0.43 was worked out for `#000000`; with `Scrims.nameVeilDark` (`#0C0A08`) the dark theme needs 0.443 against pure white, because there both polarities are light text |
| `Scrims.nameVeilHysteresis` | 0.05: the other polarity must need at least this much less veil before the name switches |
| `Scrims.nameVeilFeather` | 16 dp: vertical feathering of the veil rect |
| `Scrims.nameVeilPadding` | 4 dp: the name's text zone is its line box plus this on every side |
| `Scrims.cropOutside` | `#000000` at 0.55 outside the crop frame |

## 9. Colour roles
This section fixes the roles: their names, meaning, which surfaces use them, and the contrast each must meet. 9.6 derives every role from a seed and the accent, light and dark, and the contrast test in `:design` (9.7) proves the requirements for every seed, accent and theme.

A `Palette` exists per backdrop (Home, each room) and theme. The accent roles are the same in every palette of a theme, because the accent is app-wide. The warning and image roles are fixed.

Contrast is WCAG 2 relative-luminance contrast. "Text" needs 4.5:1. "Large text" (`headingS` and larger, and `strong` at a scale where it reaches 24 sp) and "essential icons" need 3:1. "Separation" is a minimum contrast between two surfaces that must be told apart. The solver aims at `Contrast.text` 4.6 and `Contrast.nonText` 3.1, a margin for 8-bit rounding (9.6.1).

### 9.1 Backdrop roles (change per room)

| Role | Meaning | Used by | Must meet |
|---|---|---|---|
| `backdropTop` | Top colour of the wash; wash over images (8.4) | screen backdrop, top | – |
| `backdropBottom` | Bottom colour of the wash | screen backdrop, bottom; window background behind the app before first frame | – |
| `roomFaceStart` | Start of the room card's diagonal ramp (160°, same hue) | room card face, room tile, Automatic backdrop choice | – |
| `roomFaceEnd` | End of that ramp | as above | – |
| `surface` | An unlit card: tone on tone with the wall | cards off/rest, weather block, room-light bar off, room-light disc off, back button disc, quiet buttons, the first-start hint | separation from `backdropTop` and `backdropBottom` ≥ 1.15:1 |
| `surfacePressed` | `surface` while pressed: deeper, same hue | pressed unlit cards, pressed quiet buttons | separation from `surface` ≥ 1.1:1; the room's hue and a multiple of the seed chroma, never the accent hue; separation from `lit` ≥ 1.5:1 (jury 13: a pressed unlit card never reads as lit). **Round 0:** pass 2's "never closer to the accent than `surface`" fails in dark theme by design (pressed lightens, 0.325 → 0.375, towards `lit` at 0.78); measured worst separation from `lit`: 1.61:1 light, 4.90:1 dark |
| `surfaceSheet` | Sheets and the edit bar | sheets, edit bar, gap ring around selections | – |
| `surfaceField` | Fields and choices inside sheets | text fields, search field, choice tiles off, list icon discs, toggle row off, reset rows | separation from `surfaceSheet` ≥ 1.1:1 |
| `surfaceDisabled` | An unlit card while the connection is not Connected | disabled cards that are off | light: lightness between `surface` and `backdropBottom`; dark: lightness ≤ `surface` (jury 10). Separation from `litDisabled` per 9.3 |
| `onSurface` | Text and icons on every surface above | names, values, icons, headings, status line | text 4.5:1 on `surface`, `surfacePressed`, `surfaceSheet`, `surfaceField`, `surfaceDisabled`, `backdropTop`, `backdropBottom`, `roomFaceStart`, `roomFaceEnd`, on the washed soft layer at its worst pixel, and in the room-top text zone at its worst pixel |
| `onSurfaceMuted` | Secondary text and quiet icons | state lines, meta lines, greeting, section headings, sub-lines, forecast lows | text 4.5:1 on the same set as `onSurface` |
| `hairline` | Dividers | list row dividers, image thumbnail ring, tile outline in choosers | none (decorative) |
| `outline` | Dashed outlines | unavailable outline, hidden outline on unlit cards, drop slot, empty group slot | essential 3:1 on `surface`, `surfaceSheet`, `surfaceField`, `backdropTop`, `backdropBottom`, and on the washed soft layer at its worst pixel (round 1: an unavailable card has no fill, so over a backdrop image its dashed outline is the only mark; pass 2 measured 2.1:1 there) |
| `coverBand` | The closed part of a cover. Everything drawn over it uses the lit content roles, as on `lit` (round 0) | cover card band, cover sheet slab | separation from `lit` ≥ 1.15:1; `onLit`, `onLitDisabled` and `warningOnLit` text 4.5:1 on it; `accentOnLit` and `accentOnLitDisabled` essential 3:1 on it |
| `handle` | Disc behind the details glyph | details handle | `onSurface` / `onLit` glyph on it 3:1 |

### 9.2 Accent roles (app-wide, one accent chosen by the user)
The accent marks active state and the main action, nothing else. It is never used for decoration, headings, links or icons at rest.

| Role | Meaning | Used by | Must meet |
|---|---|---|---|
| `lit` | The lit container: on, open, playing, heating or cooling, unlocked, a scene just run | lit cards, lit room-light disc and bar, selected climate mode tile, toggle row on, selected size tile | dark: separation from `surface` ≥ 3:1; light: separation from `surface` ≥ 1.25:1 and from `surfaceField` ≥ 1.25:1 (round 1: every choice in a sheet sits beside unselected `surfaceField` tiles; pass 2 measured 1.16:1) |
| `litFill` | The deeper fill that shows an amount on a lit surface | brightness fill on light cards, room-light bar and brightness slab; volume fill | separation from `lit` ≥ 1.25:1 |
| `litPressed` | `lit` while pressed | pressed lit cards | stays in the accent hue family; never reaches `litFill` (jury 13): separation from `litFill` ≥ 1.1:1 |
| `onLit` | Text and the cover edge on lit surfaces | names, states, numerals on lit cards and on a cover band | text 4.5:1 on `lit`, `litFill`, `litPressed`, `coverBand` |
| `accentOnLit` | The main icon on a lit surface | card icon, room-light icon when lit | essential 3:1 on `lit`, `litFill`, `litPressed`, `coverBand` |
| `action` | Fill of the main action, the one accent button per screen or sheet | Done, Connect, Add card in empty states, Create, Install, play/pause in the media sheet | separation from `surfaceSheet` and `backdropTop` ≥ 3:1 |
| `onAction` | Text and icon on `action` | main action text | text 4.5:1 on `action` |
| `selection` | Selection ring, focus ring, text cursor and selection | selected swatch, icon, backdrop choice, server row on Connect | essential 3:1 on `surfaceSheet`, `surfaceField`, `surface`, `backdropTop` |
| `holdTrack` | The unfilled hold track on a card held from `surface` (a locked lock, a closed garage door or gate), shown from `Timing.holdReveal` (components 3.13) | hold surfaces while held | separation from `surface` ≥ 1.5:1 |
| `holdProgress` | The filled part of that track | as above | essential 3:1 on `surface` and on `holdTrack` |
| `holdTrackOnLit` | The unfilled hold track on a card held from `lit` (an unlocked or open lock, an open garage door or gate) | as above | separation from `lit` ≥ 1.5:1 |
| `holdProgressOnLit` | The filled part of that track | as above | essential 3:1 on `lit` and on `holdTrackOnLit` |
| `accentSwatch(accent)` | The colour of each accent choice in the accent picker, one per `Accent` (9.6.5) | `AccentChoice` | essential 3:1 on `surfaceSheet` |

**Relaxed in pass 2 (palette decision §6.4):** pass 1 asked one `holdTrack` and one `holdProgress` to hold 3:1 against both `surface` and `lit`. In dark theme no colour can: 3:1 from `surface` (L 0.325) needs L ≥ 0.59, 3:1 from `lit` (L 0.78) needs L ≤ 0.50. The track is therefore drawn in the pair that belongs to the fill the card shows while it is held, and the requirement is 3:1 against that fill only. A held card never changes its fill (components 3.13), so the pair never switches mid-hold. The track is a 4 dp outline with ticks, never a fill, which is the distinct form jury 12 asks for.

Accent choices (names and order are fixed): **Lamp** (default), **Moss**, **Lagoon**, **Delft**, **Heather**, **Graphite** (9.6.5). No choice is red or near the warning hue.

### 9.3 Disabled roles (connection not Connected)
A disabled card keeps its last known state at reduced emphasis. It is not neutralised (jury 11): a lit card stays in the accent hue.

| Role | Meaning | Must meet |
|---|---|---|
| `litDisabled` | `lit` at reduced emphasis | light: lightness between `surface` and `lit`, requested chroma (9.6.5, before gamut mapping) ≤ 0.5 × the requested chroma of `lit` (0.012k ≤ 0.015k), and chroma after gamut mapping never above `lit`'s after gamut mapping (round 0: near white the gamut cuts Delft's `lit` to C 0.016, so a rule on mapped chroma alone fails by construction); dark: lightness between `surface` and `lit`, never lighter than `lit` (jury 10). Separation from `surfaceDisabled`: light ≥ 1.15:1, dark ≥ 3:1 |
| `litFillDisabled` | `litFill` at reduced emphasis | separation from `litDisabled` ≥ 1.15:1 |
| `onLitDisabled` | text on `litDisabled`, `litFillDisabled` and a cover band | text 4.5:1 on all three |
| `accentOnLitDisabled` | main icon on a disabled lit card | essential 3:1 on `litDisabled`, `litFillDisabled` and `coverBand`; for accents with k = 1, chroma after gamut mapping at least 0.025 above the chroma of the same palette's `onSurfaceMuted` (measured worst 0.057 against at most 0.02: Lagoon, dark). **Round 0:** pass 2's "differs in hue" cannot hold for a room whose hue lies near H − 12; chroma carries the difference. Graphite (k = 0): no chroma rule (9.6.9) |

**Decision (jury 11, "on/off distinguishable at 3:1 while offline"):** the 3:1 is carried by the main icon in `accentOnLitDisabled` (lit) against `onSurfaceMuted` (off) and by the state text at 4.5:1, plus the surface separation above. A surface pair of 3:1 is impossible in the light theme for E's tone-on-tone cards even online (E's lit against panel measures about 1.36:1), so the surface carries separation, and the icon and text carry contrast.

### 9.4 Warning roles (fixed, never derived, never the accent)

| Role | Meaning | Must meet |
|---|---|---|
| `warning` | Error text, error outline, warning mark on unlit surfaces | text 4.5:1 on `surface`, `surfacePressed`, `surfaceSheet`, `surfaceField`, `surfaceDisabled`, `backdropTop`, `backdropBottom`, `roomFaceStart`, `roomFaceEnd`, and on the washed soft layer at its worst pixel (round 1: the room card's error sits on the generated face, warning status parts and Connect's error line on the washed soft layer; pass 2 proved neither) |
| `warningOnLit` | The same on lit surfaces | text 4.5:1 on `lit`, `litFill`, `litPressed`, `litDisabled`, `coverBand` |
| `warningSurface` | A whole card that warns: water, smoke, gas or carbon monoxide detected | separation from `surface` ≥ 3:1; in light also from `lit` ≥ 3:1 |
| `onWarningSurface` | Text and icon on `warningSurface` | text 4.5:1 |
| `warningOnImage` | Error text on a room card image | text 4.5:1 on the room card image under `Scrims.roomCardImage` at its worst pixel |

Warning hue: OKLCH h 27° in light and dark (E). Tones: 9.6.5.

**Relaxed in pass 2 (palette decision §6.4):** `warningSurface` against `lit` at 3:1 is impossible in dark theme, because `lit` (L 0.78) and `surface` (L 0.325) lie on both sides of any warning tone that holds 3:1 from `surface` (measured 1.3:1 at best). In dark theme the two are told apart by hue: the warning hue is 27° and no accent lies within 40° of it (Graphite is neutral). A warning card is never lit, and a lit card is never a warning (components 3.12). Checked with the decision's maths: `warningSurface` holds ≥ 3.17:1 from `surface` and `lit` in light, ≥ 3.38:1 from `surface` in dark.

### 9.5 Fixed colours

| Token | Value | Used by |
|---|---|---|
| `FixedColours.onImage` | `#FFFFFF` | room card name and room-light icon over an image; camera card name |
| `FixedColours.onImageMuted` | `#FFFFFF` at `Alphas.onImageMuted` (0.94) | room card meta line over an image; camera card state |
| `FixedColours.imageControl` | `#2B2724` | room-light disc off, over an image |
| `FixedColours.whiteCandle` | `#FFB46B` | light sheet: Candle (2200 K) |
| `FixedColours.whiteWarm` | `#FFC58F` | Warm (2700 K) |
| `FixedColours.whiteSoft` | `#FFD9B5` | Soft (3500 K) |
| `FixedColours.whiteNeutral` | `#FFE9D6` | Neutral (4500 K) |
| `FixedColours.whiteDaylight` | `#F4F6FF` | Daylight (6500 K) |
| `FixedColours.colourRed` | `#FF8F80` | light sheet: Red |
| `FixedColours.colourYellow` | `#FFD36B` | Yellow |
| `FixedColours.colourGreen` | `#93DC93` | Green |
| `FixedColours.colourBlue` | `#86CDF2` | Blue |
| `FixedColours.colourViolet` | `#C4A3F3` | Violet |
| `FixedColours.swatchEdge` | `#000000` at 0.08 | 1 dp inner ring on white and colour swatches, so Daylight shows on a light sheet |

The light swatches show the light's colour, which is a property of the lamp, not of the interface. They appear only inside the light sheet. The light's real colour is never painted on a card (E: the accent stays the only active colour).

### 9.6 Palette algorithm
Source: `decisions/palette.md` §6.2–6.4, §6.9; every value is a token. All colour work is in OKLab/OKLCH (CSS Color 4 matrices). "cs" is the seed chroma after the cap, "h" the seed hue, "H" the accent hue. Code: `:design`, package `….design.palette` (`Oklab.kt`, `Contrast.kt`, `Seed.kt`, `Palette.kt`, `BackdropImage.kt`, `LuminanceBounds.kt`), pure Kotlin on `IntArray`/`FloatArray`, so `ContrastTest` runs on the JVM.

#### 9.6.1 Conversion, rounding and the solver
- `oklch(L, C, h)` gamut-maps by bisecting C in `Contrast.gamutSteps` (24) steps at constant L and h, then rounds to 8-bit ARGB. A colour is in gamut when each linear sRGB channel lies in [−`Contrast.gamutTolerance`, 1 + `Contrast.gamutTolerance`] (1e-4). Every role is rounded before any check, and every check uses the rounded value.
- Chroma comparisons between rounded colours (9.3) allow `Contrast.chromaRounding` (0.002), the chroma that 8-bit rounding alone can move.
- Targets: `Contrast.text` = 4.6 (the brief's 4.5 plus 0.1 for 8-bit rounding and blending); `Contrast.nonText` = 3.1 (large text, essential icons, outlines, the hold track).
- **Solver** `solveLightness(start, chroma, hue, backgrounds, target, step, bound)`: moves L from `start` by `Contrast.solverStep` (0.005) in the stated direction until the colour reaches `target` against every background, and stops at `bound`. "Solve from 0.46, downward, bound 0.34" means start at L 0.46, step −0.005, stop at 0.34.

#### 9.6.2 Seed from a backdrop image
1. Area-average the decoded sRGB pixels to exactly `Seeds.sampleSize` 64 × 48 (aspect ignored).
2. Convert to OKLab.
3. k-means, k = `Seeds.clusters` (6). Start: sort the pixels by (L, a, b); centre i is the pixel at index ⌊(i + ½)·n / 6⌋. Iterate with squared Euclidean distance, at most `Seeds.iterations` (20); stop when no centre moves; an empty cluster keeps its centre.
4. The seed is the most populous cluster with C > `Seeds.minChroma` (0.02) and `Seeds.minLightness` (0.25) < L < `Seeds.maxLightness` (0.92). If none qualifies: the hue of the most populous cluster with chroma `Seeds.neutralChroma` (0.01).
5. Cap: `cs = min(C, Seeds.chromaCap(h))`.

**`Seeds.chromaCap(h)`** (one hue-dependent cap for every seed; it keeps photos and generated hues away from purple-blue):

| h | Cap |
|---|---|
| 280–320° | 0.012 (`Seeds.violetChroma`) |
| 250–280° | falls linearly from 0.05 to 0.012 |
| 320–340° | rises linearly from 0.012 to 0.05 |
| everywhere else | 0.05 (`Seeds.maxChroma`) |

**Round 1** (the palette decision's prepared step, "steepen the taper"): pass 2's taper (0.018 at 290–310°, slopes 260–290° and 310–330°) left the 285° slot at C 0.0233, which a fresh critic read as a lavender, blue-violet wash (brief 5: no purple-blue gradients). The steeper taper puts slots 285° and 315° at 0.012, between the neutral seed (0.01) and the other slots, so they read as near-neutral greys with a trace of hue. Slots 255° and 345° keep `Seeds.generatedChroma` (their caps, 0.0437 and 0.05, lie above it).

#### 9.6.3 Generated seeds
- **Hues:** 12 slots, `h = 30 · slot + 15` (`Seeds.generatedHues`: 15, 45, 75, …, 345°), chroma `Seeds.generatedChroma` 0.032, then the cap (slots 285° and 315° get 0.012; round 1).
- **Keys, in this order:** every area in the registry (shown, hidden, empty or not) by `created_at`, ties by area id; then app-created rooms by creation time; then confirmed proposal rooms in proposal order; then `more` for the "More" room. `:app` maps `RoomId` to the key; `:design` sees strings only.
- **Assignment:** the preferred slot is FNV-1a 32-bit over the key's code points (offset 0x811C9DC5, prime 0x01000193) mod 12. Walk preferred, +`Seeds.slotStep` (5), +10, … (12 steps, mod 12) and take the first slot with the lowest number of keys assigned so far. Up to 12 rooms this is E's rule; beyond, slots spread evenly (30 rooms: each slot at most 3 times).
- **Home** has the fixed seed `Seed.Home`: h 75°, C 0.032, outside the collision set.
- Hiding, emptying, filtering or renaming never changes a hue. Deleting an area in Home Assistant can repaint rooms created after it.

#### 9.6.4 Backdrop and surface roles (per room; hue h)

| Role | Light: L, C | Dark: L, C |
|---|---|---|
| `backdropTop` | 0.935, 0.55cs | 0.275, 0.50cs |
| `backdropBottom` | 0.90, 0.75cs | 0.215, 0.55cs |
| `surface` | 0.85, 0.70cs | 0.325, 0.45cs |
| `surfacePressed` | 0.805, 0.75cs | 0.375, 0.50cs |
| `surfaceSheet` | 0.97, 0.30cs | 0.255, 0.40cs |
| `surfaceField` | 0.885, 0.45cs (round 1; pass 2: 0.915) | 0.33, 0.40cs |
| `surfaceDisabled` | 0.875, 0.35cs | 0.30, 0.30cs |
| `roomFaceStart` → `roomFaceEnd` (at `Gradients.roomFaceAngle`, 160°) | 0.85, 1.0cs → 0.79, 1.1cs | 0.43, 0.85cs → 0.355, 0.85cs |
| `onSurface` | 0.20, min(0.03, 0.5cs) | 0.97, min(0.012, 0.3cs) |
| `onSurfaceMuted` | solve from 0.46, C min(0.03, 0.6cs), downward, bound 0.34 | solve from 0.80, C min(0.02, 0.4cs), upward, bound 0.88 |
| `outline` | solve from 0.60, C 0.3cs, downward, `Contrast.nonText` | solve from 0.60, C 0.3cs, upward, `Contrast.nonText` |
| `hairline` | `onSurface` at `Alphas.hairlineLight` 0.14 | `onSurface` at `Alphas.hairlineDark` 0.16 |
| `handle` | `onSurface` at `Alphas.handle` 0.10 | same |
| `coverBand` | 0.885, C 0.008 | 0.84, C 0.008 |

- `onSurfaceMuted` is solved to `Contrast.text` against `surface`, `surfacePressed`, `surfaceSheet`, `surfaceField`, `surfaceDisabled`, `backdropTop`, `backdropBottom`, `roomFaceStart` and `roomFaceEnd`; for an image backdrop also against `imageRange` (9.6.6). `outline` is solved to `Contrast.nonText` against `surface`, `surfaceSheet`, `surfaceField`, `backdropTop` and `backdropBottom`.
- Per-room shift: every role above takes the room's hue and a fixed multiple of its chroma, so surfaces and neutrals change per room while their lightness, and so the hierarchy, stays the same.

#### 9.6.5 Accent, disabled and warning roles

**Accents** (`enum class Accent`, in this order; hue H and chroma factor k): Lamp 72°, Moss 135°, Lagoon 200°, Delft 258°, Heather 335°, all k = 1; Graphite 72° with k = 0 (neutral). Lamp is the default. No accent lies within 40° of the warning hue 27°.

| Role | Light | Dark |
|---|---|---|
| `lit` | 0.965, 0.03k, H+8 | 0.78, 0.06k, H+8 |
| `litFill` | 0.88, 0.085k, H+4 | 0.70, 0.09k, H+4 |
| `litPressed` | 0.84, 0.09k, H+4 | 0.74, 0.08k, H+4 |
| `onLit` | 0.20, 0.03k, H−10 | 0.19, 0.03k, H−10 |
| `accentOnLit` | solve from 0.50, 0.13k, H−12, downward, `Contrast.nonText` on `lit`, `litFill`, `litPressed`, `coverBand` | solve from 0.48, same rule |
| `action` | solve from 0.52, 0.13k, H−10, downward, until `onAction` holds `Contrast.text` | 0.82, 0.12k, H+2 |
| `onAction` | `#FFFFFF` | solve from 0.20, 0.03k, H, downward, `Contrast.text` on `action` |
| `selection` | = `action` | = `action` |
| `holdTrack` | 0.70, 0.06k, H | 0.55, 0.06k, H |
| `holdProgress` | solve from 0.45, 0.13k, H−12, downward, bound 0.20, `Contrast.nonText` on `surface` and `holdTrack` | solve from 0.85, 0.08k, H−12, upward, bound 0.98, same rule |
| `holdTrackOnLit` | 0.80, 0.06k, H | 0.60, 0.06k, H |
| `holdProgressOnLit` | solve from 0.45, 0.13k, H−12, downward, bound 0.15, `Contrast.nonText` on `lit` and `holdTrackOnLit` | solve from 0.35, 0.08k, H−12, downward, bound 0.10, same rule |
| `accentSwatch(accent)` | for each of the six accents: solve from 0.60, 0.13k, H, downward, `Contrast.nonText` on `surfaceSheet` | solve from 0.78, upward, same rule |
| `litDisabled` | 0.93, 0.012k, H+8 | 0.68, 0.03k, H+8 |
| `litFillDisabled` | 0.85, 0.04k, H+4 | 0.60, 0.04k, H+4 |
| `onLitDisabled` | solve from 0.30, 0.02k, H−10, downward, `Contrast.text` on both disabled lit roles and `coverBand` | solve from 0.15, same rule |
| `accentOnLitDisabled` | solve from 0.55, 0.08k, H−12, downward, `Contrast.nonText` on both and `coverBand` | solve from 0.40, same rule |

- **The dark lit container** is L 0.78, C 0.06: it holds 6.0:1 from `surface` and does not read as a near-white slab at night (jury; departure 2 of the palette decision).
- **`accentSwatch` per accent choice:** every `Palette` holds the six swatches, `accentSwatch(accent: Accent): Color`, each solved against that palette's own `surfaceSheet`, so the accent picker (components 8.13) shows every choice correctly on every sheet. The swatch of the current accent is not otherwise used.
- **Hold roles** were checked in pass 2 with the decision's maths over 72 hues × 6 seed chromas × 6 accents × 2 themes (31,104 pairs, 0 failures; worst: track 1.62:1 from `surface` and 1.67:1 from `lit` in light, progress 3.10:1 on its track). That sweep was a scratch script and is not kept; `ContrastTest` (9.7, test 1) carries the rule.
- **Cover band (round 0):** `onLit` (L 0.20 / 0.19) is fixed and dark in both themes, and `coverBand` is light in both (0.885 / 0.84), so the band adds no new solve for `onLit`; it joins the solve sets of `accentOnLit`, `onLitDisabled`, `accentOnLitDisabled` and `warningOnLit` so that `ContrastTest` proves it.

**Warning roles** (fixed hue 27°, never derived from a seed or the accent):

| Role | Light | Dark |
|---|---|---|
| `warning` | solve from 0.50, C 0.17, downward, `Contrast.text` on the nine roles of 9.4 | solve from 0.74, C 0.14, upward, same set |
| `warningOnLit` | solve from 0.50, C 0.17, downward, `Contrast.text` on `lit`, `litFill`, `litPressed`, `litDisabled`, `coverBand` | same rule |
| `warningSurface` | solve from 0.56, C 0.18, downward, until `#FFFFFF` holds `Contrast.text` | 0.64, C 0.16 |
| `onWarningSurface` | `#FFFFFF` | solve from 0.20, C 0.03, downward, `Contrast.text` on `warningSurface` |
| `warningOnImage` | `#FFB5AC` (L 0.84, C 0.10) | same |

**Image roles:** `FixedColours.onImage` and `onImageMuted` (9.5).

#### 9.6.6 Legibility over a backdrop image (the two levers)
Per image and theme, at prepare time (8.2):
1. **Wash floor** of the place (8.4), linear from top to bottom; wash colour `backdropTop` → `backdropBottom` in encoded sRGB; source-over, rounded to 8 bit.
2. **Room-top text zone** (rooms only): the composite at device px of `mask · (sharp · (1 − ramp) + backdropTop · ramp) + (1 − mask) · (soft under wash)` over 0.62 to 1.0 of `Scrims.roomTopHeight`, full width minus the margins, with `rampEnd` starting at the floor's top value.
3. **`imageRange`:** the darkest (light theme) or brightest (dark theme) luminance over the soft layer under the floor and over the text zone.
4. **Lever 1:** `paletteOf(seed, theme, accent, imageRange)`, which moves `onSurfaceMuted` away from the image down to its bound (0.34 light, 0.88 dark).
5. **Lever 2, `washAlpha` α\*:** the smallest α in [0, 1] such that, with α(y) = max(floor(y), α\*), `onSurface`, `onSurfaceMuted` and `warning` hold `Contrast.text` and `outline` holds `Contrast.nonText` at every soft pixel. 12 bisection steps (`Contrast.washSteps`); 0 if the floor holds. **Round 1:** `warning` and `outline` join; at α\* = 1 both hold by their own solves against `backdropTop` and `backdropBottom` (test 2), so the lever still always ends.
6. **`roomTopRampEnd`:** 8.5.
7. **No failure path:** α\* = 1 is the plain wash, and `rampEnd` = 1 hides the sharp image in the zone; both hold by construction. An all-white or all-black photo ends there and looks like the generated backdrop.

The room card, the room tile, the camera card and the status bar are not solved per image: `Scrims.roomCardImage`, `Scrims.roomCardImageWarning`, `Scrims.cameraStill` and `Scrims.systemBar` are fixed and proven against pure white, the worst possible pixel (8.6). The three `TextScrim`s reach their flat alpha at the top of the text they protect, so the proof covers every line of that text.

#### 9.6.7 Generated backdrop
The normal case, designed first. It is not a bitmap: `GeneratedBackdrop` draws `drawRect(Brush.verticalGradient(backdropTop, backdropBottom))` over the window, through Compose's paint, which carries `DITHER_FLAG` (ui-graphics 1.13.0 `Paint(7)`). The room card face is `Brush.linearGradient` at `Gradients.roomFaceAngle` (160°) from `roomFaceStart` to `roomFaceEnd`; the gradient function is exposed so the room transition can draw it with any angle and rect. Colours are read in the draw phase. Its legibility is proven once, analytically, by `ContrastTest` (9.7, test 2): measured worst over 33 interpolation samples of the wash: `onSurface` 13.35:1, `onSurfaceMuted` 6.65:1, `outline` 3.37:1; room face `onSurface` ≥ 7.32:1.

If the phone check finds banding on API 29–33 (dither ignored by the GPU), the fallback is a pre-dithered 64 px × window-height strip drawn with `ImageShader(TileMode.Repeated, TileMode.Clamp)`.

#### 9.6.8 Palette mix
`lerp(start: Palette, stop: Palette, fraction)` applies Compose's `lerp(Color, Color, Float)`, which interpolates in Oklab, to each role. The room transition uses it only for the colours it draws (12.4); no `CompositionLocal` changes during a transition.

#### 9.6.9 Edge cases
| Case | Result |
|---|---|
| Grey photo, or every cluster too dark or light | Neutral seed C 0.01: near-neutral surfaces |
| Saturated or violet photo | Capped at 0.05, or 0.012 at 280–320° |
| Graphite accent (C 0) | Every accent role is neutral. `accentOnLitDisabled` cannot differ in hue from `onSurfaceMuted`; on and off are carried by lightness and the state text |
| Wide-gamut photo | Decoded to sRGB, so the measured pixels are the drawn ones |

### 9.7 The contrast guarantee in code
`:design`, `src/test/kotlin/io/github/hazymorning/zuhause/design/palette/ContrastTest.kt` (JVM; glossary: Tests). Its tests (palette decision §6.10):
1. ``every role requirement holds for every seed accent and theme``: 72 hues × seed chromas 0, 0.01, 0.02, 0.032, 0.04, 0.05 × 6 accents × 2 themes, against every "Must meet" in 9.1 to 9.4 as relaxed there.
2. ``generated washes hold between their stops``: 12 slots × 2 themes; `onSurface`, `onSurfaceMuted`, `warning` and `outline` against 33 encoded-sRGB interpolation samples of the wash; `onSurface` and `warning` against the room face's two stops and 33 samples between them (round 1: `warning` added).
3. ``image backdrops hold at their worst pixel``: the prepare step on synthetic worst cases (white, black, a 6 px checker, small highlights on black, a 1 px white line on mid grey, a saturated 300° field); the 8-bit soft layer under the solved wash, upscaled ×4 bilinear, plus the room-top zone; `onSurface` and `onSurfaceMuted` at `Contrast.text` at every pixel, light and dark, Home and room; on the soft layer also `warning` at `Contrast.text` and `outline` at `Contrast.nonText` (round 1).
4. ``fixed image scrims hold against pure white``: the flat alpha of `Scrims.roomCardImage` and `Scrims.cameraStill` for `onImage` and `onImageMuted` at `Contrast.text`, of `Scrims.roomCardImageWarning` for `warningOnImage` at `Contrast.text`, and `Scrims.systemBar` for white icons at `Contrast.nonText`. A `TextScrim` puts no text over its ramp, so the flat alpha is the whole proof (round 0: pass 2's test needed a text-zone top of 0.70, which no longer exists).
5. ``palette mix holds midway``: `lerp` at 0.25, 0.5 and 0.75 between any two generated palettes and Home, each theme: `onSurface` and `onSurfaceMuted` against the lerped backdrop roles and surfaces.
6. ``the name veil never exceeds its bound``: the per-frame veil solve against a pure-white and a pure-black zone returns at most `Scrims.nameVeilMax`, in light and in dark theme (round 0: pass 2 ran it in light only).

At runtime the prepare step's solve (9.6.6) runs once per image; the app never shows a combination that fails. A real defect adds one regression case.

## 10. Numbers, units and time
Formatting lives in one file in `:design`, `Formats.kt`, as functions on `Locale`. Locale is the app locale (English or German). Every format below is exact; examples show English, then German.

| What | Rule | English | German |
|---|---|---|---|
| Decimal separator | locale | 21.3 | 21,3 |
| Grouping | locale, from 10 000 only | 1250 W · 12,500 | 1250 W · 12.500 |
| Minus | U+2212 "−", never a hyphen | −4° | −4° |
| Measured temperature (room temperature, climate current, temperature sensor) | 1 decimal, always, rounded half away from zero; unit shown as "°" only | 21.3° · 20.0° · −0.5° | 21,3° · 20,0° · −0,5° |
| Set temperature (climate target) | 0 decimals if whole, else 1 decimal | 21° · 21.5° | 21° · 21,5° |
| Weather temperature (now, highs, lows) | 0 decimals, half away from zero | 5° · −4° | 5° · −4° |
| Percentage (brightness, position, volume, humidity, battery, and every sensor value whose unit is "%") | integer; English with no space, German with U+00A0 before % | 75% | 75 % |
| Humidity in the room meta line | percentage + word | 46% humidity | 46 % Luftfeuchte |
| Value with unit (W, kWh, ppm, lx, V, A, hPa, µg/m³, km/h) | value, U+00A0, unit as Home Assistant sends it | 62.5 W · 640 ppm | 62,5 W · 640 ppm |
| Decimals of other values | Home Assistant's display precision for the control if it has one; else 0 decimals from 100, 1 decimal from 1, 2 decimals below 1 | 640 ppm · 62.5 W · 0.42 kWh | 640 ppm · 62,5 W · 0,42 kWh |
| Power above 10 000 W | in kW, 1 decimal | 12.5 kW | 12,5 kW |
| Time of day (round 1) | 24-hour when `DateFormat.is24HourFormat(context)` is true: pattern `HH:mm`. Otherwise 12-hour: pattern `h:mm` + U+0020 + the locale's day-period marker (`DateFormatSymbols.getInstance(locale).amPmStrings`). Built from these parts, never from `ofLocalizedTime`, so no U+202F (2.1) can occur and the system's 12/24-hour setting is honoured | 18:32 · 08:05 (12-hour: 6:32 PM with an en-US locale, 6:32 pm with en-GB) | 18:32 · 08:05 |
| Weekday in the forecast | short stand-alone weekday, trailing full stop removed | Tue | Di |
| "As of" time in notices | time of day | as of 18:32 | Stand 18:32 |
| Counts in copy | plurals resources | 1 light on · 4 lights on | 1 Licht an · 4 Lichter an |
| Separator between parts of one line | " · " (space, U+00B7, space) | 21.3° · 1 light on | 21,3° · 1 Licht an |
| Ellipsis | U+2026 "…" by `TextOverflow.Ellipsis` | | |
| Quotation in copy | English “…”, German „…“ | Nothing matches “coffee” | Nichts passt zu „Kaffee“ |
| Unknown value | "Unknown" in state lines; "–" (U+2013) in place of a number | – | – |

**Decision:** the jury asked for a narrow no-break space before % in German. Figtree has no U+202F glyph (2.1), so the platform would fall back to another font for it. U+00A0 is used instead; it is the CLDR German percent separator on many platforms and keeps the number and sign together.

Temperature unit: the server's unit system decides °C or °F; the app shows only "°" in every place listed above and never converts.

## 11. Touch targets, sizes and opacity

### 11.1 Touch targets

| Token | dp | Applies to |
|---|---|---|
| `TouchTargets.main` | 64 | whatever operates a card (the card body, at least 112 high), the room-light disc (64 round), the room-light bar (80 high), sheet main controls (slabs, transport, cover buttons, climate tiles), the main action button (`MainButton` large, 64 high, on every screen and sheet; round 1) |
| `TouchTargets.min` | 48 | everything else: details handle, back, close, status parts, links, Done (the edit header's `MainButton` normal: it shares a 56 dp top bar or a 64 dp header row with back and Undo, and it ends a mode rather than operating anything), edit bar entries, rows, swatches, chips, grips |

Rule (jury 3): a control whose visible shape is smaller than its target draws its visual size from a `Sizes` token and gets its target from `TouchTargets`, centred on the visual. Targets never overlap: where two would, the layout spacing in this specification already keeps them apart, and the catalog shows the targets in a debug overlay.

### 11.2 Sizes
Component measurements live in `Sizes`; `components.md` lists each one where it is used. The shared ones:

| Token | dp |
|---|---|
| `Sizes.cardHeightSmall` | 112 (minimum; small and wide cards) |
| `Sizes.cardHeightLarge` | 224 (minimum) |
| `Sizes.cardTopRow` | 28 (minimum height of a card's top row) |
| `Sizes.roomCardHeight` | 236 (minimum) |
| `Sizes.artSmall` | 64 (media art on a wide card) |
| `Sizes.artLarge` | 120 (media art on a large card and in the media sheet; the art disc without art) |
| `Sizes.roomLightDisc` | 64 |
| `Sizes.roomLightBarHeight` | 80 (minimum) |
| `Sizes.handleDisc` | 36 (visual disc of the details handle) |
| `Sizes.topBarHeight` | 56 |
| `Sizes.backDisc` | 48 |
| `Sizes.sheetGrip` | 40 × 4 (`DpSize`): the visible grip of a sheet |
| `Sizes.sheetGripArea` | 28 (height of the grip area at the top of a sheet; the grip is centred in it) |
| `Sizes.buttonHeight` | 48 (quiet and main buttons) |
| `Sizes.buttonHeightLarge` | 64 |
| `Sizes.fieldHeight` | 56 |
| `Sizes.rowHeight` | 72 (list rows) |
| `Sizes.swatch` | 52 (swatch and icon choice discs) |
| `Sizes.swatchColumn` | 60 (swatch plus its name) |
| `Sizes.weatherHeight` | 96 (minimum) |
| `Sizes.forecastDay` | 48 (width of one forecast day) |
| `Sizes.weatherNowText` | 76 (least width of the weather block's temperature and condition column; components 6.2, round 1) |
| `Sizes.editBarEntry` | 64 (minimum height of an edit bar entry) |
| `Sizes.imageThumb` | 40 (card image, small and wide) |
| `Sizes.imageThumbLarge` | 64 (card image, large) |
| `Sizes.pressedScale` | 0.97 (scale of a pressed component; a factor, kept with the sizes) |
| `Sizes.editScale` | 0.94 (scale of cards, room cards and weather in edit mode) |
| `Sizes.holdTick` | 12 (length of a tick across the hold track) |
| `Sizes.roomCardMinWidth` | 240 |
| `Sizes.roomTitleImageOffset` | 152 (space above the room name when the room has a backdrop image) |
| `Sizes.greetingHeight` | 24 (the greeting's line; the notice takes the same slot) |
| `Sizes.sectionHeadingHeight` | 40 (minimum) |
| `Sizes.groupHeadingHeight` | 40 (minimum) |
| `Sizes.updateRowHeight` | 64 (minimum; the update row in Settings) |
| `Sizes.sheetTopOffset` | 56 (a sheet never reaches higher than this below the window top) |
| `Sizes.brightnessSlabHeight` | 96 |
| `Sizes.volumeSlabHeight` | 72 |
| `Sizes.knobWidth` | 4 |
| `Sizes.coverSlabWidth` | 152 (E's 150 moved to the grid) |
| `Sizes.coverSlabHeight` | 220 |
| `Sizes.transportSmall` | 56 (previous, next) |
| `Sizes.transportMain` | 80 (play/pause) |
| `Sizes.choiceTileHeight` | 72 (climate step and mode tiles) |
| `Sizes.sizeTileHeight` | 96 |
| `Sizes.silhouetteSmall` | 20 × 20 |
| `Sizes.silhouetteWide` | 44 × 20 |
| `Sizes.silhouetteLarge` | 44 × 44 |
| `Sizes.rowHeightCompact` | 56 (value rows, room picker rows) |
| `Sizes.backdropTileWidth` | 104 |
| `Sizes.backdropTileHeight` | 136 |
| `Sizes.serverRowHeight` | 80 |
| `Sizes.progressHeight` | 8 |
| `Sizes.proseMaxWidth` | 280 (widest line of centred prose in empty and error states) |
| `Sizes.cropMaxZoom` | 4 (a factor: the crop sheet's largest zoom) |
| `Sizes.cardImagePx` | 256 px (a stored card image is this square) |
| `Sizes.rowTurnZone` | 48 (inner edge band of the room row that turns it during a move; components 0.3) |
| `Sizes.dragScrollZone` | 64 (band at the top and bottom of a vertical list that scrolls it during a move) |
| `Sizes.dragScrollSpeed` | 1200 dp/s at full depth of the band, linear in depth |
| `Sizes.updateNoticeHeight` | 48 (the greeting slot while it holds the update notice; components 5.5) |

### 11.3 Opacity

| Token | Value | Used by |
|---|---|---|
| `Alphas.ghost` | 0.55 | content of a hidden card or room in edit mode |
| `Alphas.handle` | 0.10 | `handle` role is `onSurface` (or `onLit` on lit cards) at this alpha |
| `Alphas.hairlineLight` | 0.14 | `hairline` is `onSurface` at this alpha in light |
| `Alphas.hairlineDark` | 0.16 | … in dark |
| `Alphas.ringTrack` | 0.25 | pending ring track |
| `Alphas.grip` | 0.50 | sheet grip, in `onSurfaceMuted` |
| `Alphas.coverEdge` | 0.18 | cover band edge, in `onLit` |
| `Alphas.onImageMuted` | 0.94 | 9.5 |
| `Alphas.textSelection` | 0.30 | 1.3 |
| `Alphas.disabledControl` | 0.38 | a button or row that cannot act for a reason of its own (an empty name, nothing to undo, a climate limit, no changes to reset). Never for a lost connection: a control that is disabled because the connection is not Connected uses the disabled roles of 9.3 (components 0.1, 8.4; round 1) |
| `Alphas.unavailableImage` | 0.55 | a card image or media art on an unavailable card |
| `Alphas.pressedOverlay` | 0.12 | content colour drawn over a fixed fill while pressed (main button, warning surface, image control) |
| `Alphas.handlePressed` | 0.20 | details handle disc while pressed |
| `Alphas.knob` | 0.55 | slab knob, in `onLit` |
| `Alphas.coverEdgeSheet` | 0.35 | cover slab edge in the sheet, in `onLit` |
| `Alphas.roomCardPressed` | 0.08 | `onSurface` over a generated room card face while pressed |
| `Alphas.roomCardPressedImage` | 0.12 | `#000000` over an image room card face while pressed |

### 11.4 Counts

| Token | Value | Used by |
|---|---|---|
| `Counts.favouriteSlots` | 4 | favourites on Home (E: 2 × 2); more show only when more cards are pinned (screens 1.4). Passed to `:layout` as `SetupInput.favouriteSlots` |
| `Counts.groupingMinCards` | 7 | from this many visible cards a room shows one group per topic (screens 3.2). Passed as `SetupInput.groupingMinCards` |
| `Counts.allRoomsFrom` | 6 | "All rooms ›" is offered from this many visible rooms (screens 1.6) |
| `Counts.statusParts` | 3 | parts the status line shows (screens 1.3) |
| `Counts.statusPartsScaled` | 2 | the same from `TextStyles.scaleFewerStatusParts` |
| `Counts.forecastDays` | 5 | most forecast days in the weather block (components 6.2) |

## 12. Motion and transitions
Sources: `decisions/room-transition.md` (12.4), `decisions/brightness-and-edit-mode.md` §7.2, §7.10 (hold, move, edit mode), the jury verdict (§1 "Motion idea"), and E's 160 ms state change. Everything else here is decided by this specification. Durations are in ms; easings are cubic Bézier curves; springs are a damping ratio and a stiffness.

### 12.1 Rules
- **Every animation is a `Motion` token.** No animation spec is written outside `:design`.
- **Interruptible, never blocking.** Every animation runs on `Animatable` or `animate*AsState`; a new target retargets from the current value and velocity. No animation disables input, except the room transition's content gate (12.4.6).
- **Decoration does not move** (brief 3.6). Nothing idles, loops or drifts; there is no parallax. The only repeating motion is the pending ring, which shows that something is under way.
- **What follows the finger has no easing.** Brightness and volume fills, the cover slab, a lifted card, the room transition under the back gesture and scrolling follow the finger 1:1; easing applies only after release.
- **"Remove animations".** The setting writes 0 to `ANIMATOR_DURATION_SCALE`; Compose's `MotionDurationScale` follows it and every `Motion` animation finishes in the next frame, so each becomes a cut with no code of ours. This requires every animation to run in a composition scope (`rememberCoroutineScope()`, `LaunchedEffect`), never an app scope. Exceptions, each stated where it applies: the hold progress keeps drawing (it shows time, not decoration; 12.5), the pending ring stands still at its rest angle, and finger-driven movement still follows the finger. Haptics and the status-bar icon polarity apply unchanged: they are feedback and state, not motion.

### 12.2 Tokens

**Easings**

| Token | Cubic Bézier | Compose equivalent | Used for |
|---|---|---|---|
| `Easings.standard` | (0.4, 0, 0.2, 1) | `FastOutSlowInEasing` | anything that starts and ends on screen |
| `Easings.decelerate` | (0, 0, 0.2, 1) | `LinearOutSlowInEasing` | entering: press in, pick-up |
| `Easings.accelerate` | (0.4, 0, 1, 1) | `FastOutLinearInEasing` | leaving: the outgoing screen |
| `Easings.linear` | (0, 0, 1, 1) | `LinearEasing` | time shown as progress: hold drain, pending ring |

**Motion**

| Token | Spec | Used by (12.5) |
|---|---|---|
| `Motion.pressIn` | `tween(90, Easings.decelerate)` | the pressed state's scale and surface appear |
| `Motion.pressOut` | `tween(150, Easings.standard)` | the pressed state returns to rest |
| `Motion.stateChange` | `tween(160, Easings.standard)` | a surface changes role (lit, unlit, pressed excluded, disabled, error outline, ghost), a fill or band changes extent, a disc changes colour |
| `Motion.backdropCrossfade` | `tween(160, Easings.standard)` | a backdrop image replaces the generated backdrop or another image |
| `Motion.fade` | `tween(150, Easings.standard)` | text and small parts that appear, leave or replace each other in place |
| `Motion.pendingSpin` | `infiniteRepeatable(tween(1000, Easings.linear))` | one full turn of the pending ring's arc |
| `Motion.sheet` | `spring(dampingRatio = 1f, stiffness = 500f)` | a sheet rising and settling after a drag; a sheet's height when its content changes |
| `Motion.sheetEffects` | `spring(dampingRatio = 1f, stiffness = 1600f)` | a sheet leaving; the sheet scrim |
| `Motion.editEnter` | `tween(200, Easings.standard)` | edit mode entry and exit |
| `Motion.lift` | `tween(150, Easings.decelerate)` | pick-up: scale and shadow |
| `Motion.reorder` | `spring(dampingRatio = 1f, stiffness = 400f)` (`Spring.StiffnessMediumLow`) | neighbours making room, the drop, items moved by a layout change |
| `Motion.undoLine` | `tween(200, Easings.standard)` | the undo line opening and closing in the edit bar |
| `Motion.roomRowSnap` | `spring(dampingRatio = 1f, stiffness = 400f)` | the room row's snap after a fling; its turn during a move |
| `Motion.screen` | `tween(200, Easings.standard)` | a destination other than a room fading in |
| `Motion.screenExit` | `tween(100, Easings.accelerate)` | the destination it replaces fading out |
| `Motion.holdDrain` | `tween(200, Easings.linear)` | the hold progress running back after an early release |
| `Motion.roomTransition` | `spring(dampingRatio = 0.9f, stiffness = 200f, visibilityThreshold = 0.001f)` | the room transition's progress (12.4) |
| `Motion.roomReleaseVelocityLimit` | 8 (progress per second) | the back gesture's release velocity is clamped to [−8, 0] |
| `Motion.roomContentFade` | progress 0.55 → 1, linear ramp | the room's content alpha; input passes from content alpha 0.5 |
| `Motion.roomContentRise` | 24 dp | the room's content rises by this as it fades in |
| `Motion.roomImageSettle` | progress 0.3 → 1, smoothstep | the card's sharp picture and its scrim fading out over the room's backdrop |
| `Motion.roomCardForegroundFade` | progress 0 → 0.2, smoothstep | the card's meta line fading out |
| `Motion.roomNameCrossfade` | progress 0.1 → 0.5, smoothstep | the name when the card's and the header's line breaks differ |
| `Motion.roomNameFlip` | progress 0.5 | the name's (and room-light icon's) colour switch when the polarity differs; the `:design` contrast sweep may move it (12.4.4) |
| `Motion.homeRecede` | 0.98 | the scale of the scene beneath at full progress |
| `Motion.roomFallbackInset` | 0.04: the share of the window's width inset at left and right, and of its height at top and bottom | the outline's start when there is no card to grow from |
| `Motion.roomFallbackFade` | progress 0 → 0.3, smoothstep | that outline fading in |

`Gradients.roomFaceAngle` = 160°: the room card face's gradient angle, also the colour field's start angle.

Starting values: the critique rounds tune them against renders and the phone. A change is a `Tune <subject> …` commit.

### 12.3 The motion scheme for Material
`AppTheme` passes `AppMotionScheme` (an `object` implementing material3 `MotionScheme`) to `MaterialTheme`: `defaultSpatialSpec`, `fastSpatialSpec` and `slowSpatialSpec` return `Motion.sheet`; `defaultEffectsSpec`, `fastEffectsSpec` and `slowEffectsSpec` return `Motion.sheetEffects`. Verified in material3 1.5.0 by bytecode: the bottom sheet (`BottomSheetKt`) sets its show and settle specs from `MotionScheme.defaultSpatialSpec` and its hide spec from `fastEffectsSpec`, and `ModalBottomSheetKt` animates its scrim with `MotionSchemeKeyTokens.DefaultEffects`. Nothing else Material draws is visible (1.3).

### 12.4 The room transition
Decided in `decisions/room-transition.md`; written here in full. Glossary: room transition, progress, room outline, card foreground.

#### 12.4.1 One progress
- The room is a Navigation 3 `OverlayScene` drawn in the same window above a Home (or All rooms) that stays composed. One value, the room's progress `p` (0 at the card, 1 in the room), drives every part. It is an `Animatable<Float>` bounded to [0, 1], `visibilityThreshold` 0.001, owned by `RoomTransitionState` (`:app`, package `room`).
- **Opening:** a tap on a room card or room tile calls `RoomTransitions.open(roomId)`, then `animateTo(1f, Motion.roomTransition)`. Simulated: `p` = 0.437 at 100 ms, 0.821 at 200 ms, 0.99 at 363 ms, 0.999 at 421 ms; the 0.15 % overshoot is cut by the upper bound.
- **Back gesture, API 34 and later:** the gesture moves `p` directly, `p = 1 − progress`, under the finger (`snapTo` per `InProgress` event; velocity tracked with `VelocityTracker1D`). On completion, the velocity (progress per second) is clamped to [−`Motion.roomReleaseVelocityLimit`, 0] and `close(velocity)` plays `Motion.roomTransition` to 0, starting inside the callback. On cancel, `open()` removes the residue. The system decides commit or cancel; there is no 35 % rule.
- **Back press, or API 29–33:** no progress events exist; completion plays `close(0f)`.
- **Reopen:** a tap inside a closing outline (outside the room light) reopens it from its current `p` and velocity. A tap on another card while a room closes opens that room above the closing one; both move every frame.
- **Restoration** (rotation, process death): a back stack with the room composes it at `p = 1`.

#### 12.4.2 The card's place and the outline
- The card's rect is read every frame from its `LayoutCoordinates`, unclipped and including its layer transforms, so a partly visible next card and the pressed scale 0.97 are the true start.
- The outline is `RoundRect(lerp(cardRect, windowRect, p), radius = lerp(cardRadius, 0, p))`, with `cardRadius` = `Radii.roomCard` (28) or `Radii.roomTile` (24) times the card's current scale; applied as a clipping layer shape. The card itself is invisible (alpha 0) while its room's `p` > 0.
- **No card to grow from** (a room opened while its card is disposed, or a room that vanished): the outline is the window inset by `Motion.roomFallbackInset` (4 % of the width at left and right, 4 % of the height at top and bottom), radius `Radii.roomCard`, lerped to the window; the whole outline fades in with `Motion.roomFallbackFade` (`smoothstep(0, 0.3, p)`); the name and room light do not travel but fade with the content; there is no card foreground.
- **Return to a whole card:** when a room comes to rest at `p = 1` and its card is not fully inside the room row's viewport, the row scrolls to it with `requestScrollToItem` while Home is hidden. If the room never reached 1, nothing scrolls.

#### 12.4.3 What moves and what fades

| Part | Function of `p` | Kind |
|---|---|---|
| Home (or All rooms) recedes | scale `1 − (1 − Motion.homeRecede) · p` = 1 → 0.98 about its centre; alpha 0 only while a room rests at 1 | moves |
| Scrim over Home | `Scrims.roomTransition`: the room palette's `backdropTop` at `0.72 · ramp(0, 0.5, p)` (0.63 at 100 ms); outside the outline, no input | fades in |
| Outline | 12.4.2 | moves |
| Colour field (generated backdrop) | one linear gradient over the outline rect: angle `lerp(Gradients.roomFaceAngle, 180°, p)` = 160° → 180°; stops `lerp(roomFaceStart, backdropTop, p)` and `lerp(roomFaceEnd, backdropBottom, p)` in Oklab. At `p = 1` it is exactly the room's wash | changes colour (the palette shift) |
| Picture (backdrop image) | three layers in one box transformed from the card's crop to the window's: **S** the soft layer under its wash, alpha 1; **M** the room's sharp top (mask, ramp, `Scrims.systemBar`) at the room's scroll offset; **F** the whole sharp picture with `Scrims.roomCardImage` over the card's crop band, anchored at the card's text-block top as the card drew it, at alpha `1 − smoothstep(0.3, 1, p)` (`Motion.roomImageSettle`). At `p = 0` F is exactly the card face; at `p = 1` S and M are exactly the room's backdrop. The soft layer and the sharp picture share one transform and image extent, so no seam shows | moves; F fades out |
| Card foreground (meta line: temperature, lights on) | a copy at the card's place, laid out exactly as the card lays out its meta (the card's inner width, `LeadAndValue`, the card's padding and scale, so a meta on two lines stays on two lines; round 1), alpha `1 − smoothstep(0, 0.2, p)` (`Motion.roomCardForegroundFade`) | moves with the card, fades out |
| Name | the room header's own name, translated from the header's rect to the card name's first-line origin and scaled uniformly by `cardSize / headerSize` (24/34 = 0.71 at 100 % font: `TextStyles.headingS` → `headingL`; from a tile `strong` → `headingL`), lerped to 1 | travels |
| Name colour | same polarity at both ends (generated rooms, dark theme): Oklab lerp from the card's to the header's colour. Different polarity (an image room in light theme: `FixedColours.onImage` on the card, `onSurface` in the header): a hard switch at `Motion.roomNameFlip`, never a lerp through grey | changes colour |
| Name veil (image rooms only) | per frame, a rect behind the name's text zone (line box plus `Scrims.nameVeilPadding`), feathered by `Scrims.nameVeilFeather`: `Scrims.nameVeilDark` under `onImage`, or `backdropTop` under `onSurface`, whichever polarity needs the smaller veil for `Contrast.nonText`, switching only when the other needs `Scrims.nameVeilHysteresis` less; alpha solved from the image's luminance bounds and the layers at that `p` by bisection in `Contrast.veilSteps` (10) steps, at most `Scrims.nameVeilMax`. Measured need: at most 0.22. On a generated backdrop the name needs no veil (card face ≥ 7.3:1, wash ≥ 13:1); over an image in dark theme both polarities are light text and the veil is solved like any other frame | fades with its need |
| Name, different line breaks | when the card's and the header's line count or line ranges differ (long names, 200 % font): the header text travels at alpha `smoothstep(0.1, 0.5, p)` and a card-style copy travels the same path at `1 − smoothstep(0.1, 0.5, p)` (`Motion.roomNameCrossfade`) | travels, cross-fades |
| Room light | the `RoomLightDisc` (64 dp circle) becomes the `RoomLightBar` (full width, 80 dp, `Radii.card`). Its icon centre is translated from the disc's to the bar's (icon `IconSizes.wide` at both ends, so it does not scale). Its clip runs from the disc rect to the bar's bounds, radius 32 → 20. Container off: `lerp(discOff, surface, p)` in Oklab, where `discOff` is `surface` (generated card) or `FixedColours.imageControl` (image card); on: `lit` at both ends; pressed, pending, error, unavailable and disabled keep their roles. Icon colour follows the name's polarity rule. The bar's name, state line and `litFill` fade with the content | morphs; detail fades in |
| Room content (top bar with back and notice, meta line, each group) | alpha `ramp(0.55, 1, p)` (`Motion.roomContentFade`), `translationY = Motion.roomContentRise · (1 − alpha)` = 24 dp → 0. Nothing scales. The cards are opaque and never translucent over the picture | rises and fades in |
| Status-bar icons | polarity set once when the outline's top edge crosses the status-bar inset, either way | switch |

If the room's list is scrolled so the header name lies above the window when a close starts, the name and room light do not travel: they fade as content, and the card foreground copy also holds the card's name and disc at the meta line's alpha.

**The palette shift in the same movement** is the sum of the colour field (or settling picture), the scrim in the room's colour, the name's colour and the room light's container. No `CompositionLocal` changes during a transition: the room's subtree is in the room's palette from its first frame and invisible below `p` 0.55; Home's stays in Home's.

#### 12.4.4 Contrast during the motion
At rest both ends hold the contrast guarantee. Mid-motion, the name holds 3:1 on every frame through its veil (12.4.3). `ContrastTest` checks the name over the transition's composite and sets `Motion.roomNameFlip` to the `p` that maximises the worst frame; the starting value is 0.5.

#### 12.4.5 Press and haptic
- The room card (or tile) reaches `Sizes.pressedScale` 0.97 within `Motion.pressIn` (90 ms) of touch-down through `PressIndication`, with the pressed overlay `Alphas.roomCardPressed` (generated face) or `Alphas.roomCardPressedImage` (image face). The press is cancelled when the gesture becomes a sideways scroll of the room row.
- `Haptics.roomOpen` plays when the tap is recognised (on release), not on touch-down, so a swipe through the room row never ticks. The back gesture plays no haptic of ours.

#### 12.4.6 Input during the motion
- **Outside the outline,** the scene beneath stays live in both directions: the row scrolls and another card opens.
- **Inside the outline:**
  - the room light is live at every `p`: a tap toggles it while opening and closing; a brightness drag on the bar starts only once the content gate is open;
  - opening, while content alpha < 0.5 (`p` < 0.775, 182 ms after the tap): every other touch is swallowed, because the room's controls are less than half visible;
  - from content alpha 0.5: touches reach the room;
  - closing: a tap outside the room light reopens the room; a drag is swallowed.
- **Back** is live at every `p`. A details sheet inside the room takes back first.
- At rest under a room, Home has alpha 0: TalkBack skips it and focus cannot enter it.

#### 12.4.7 "Remove animations"
Open and close are cuts (the spring finishes in the next frame). `RoomTransitionState` reads `MotionDurationScale`; at 0 it ignores the gesture's `InProgress` events, so nothing moves under the thumb, and completion cuts to the scene beneath. `Haptics.roomOpen` and the status-bar polarity still apply. **Decision kept from the transition decision:** a cut, not the jury's 150 ms cross-fade, because a fade would override the user's own animator scale, which the brief says to respect.

#### 12.4.8 Work per frame
Advancing `p`, about twelve layer property sets, and three single draw calls (the colour field, the name's colour, the room light's container; the card-style name copy only when line breaks differ). No composition, no measure, no blur, no decoding. The room's first frame (`p` ≈ 0.04) composes the room once; the shared `HARDWARE` bitmap is already on the GPU and the profile path "open a room, back" is compiled ahead of time.

### 12.5 Every other transition

| Transition | What moves | What fades or changes colour | Spec | "Remove animations" |
|---|---|---|---|---|
| **Press** (components 1.2) | the pressed component scales to `Sizes.pressedScale` about its centre | its surface to the pressed role it names; fills, bands and images do not change | in `Motion.pressIn`, appearing after Compose's tap delay (100 ms) inside scrolling containers and at once elsewhere; out `Motion.pressOut` | cut |
| **State change** on a card, disc, bar, toggle row or choice tile (tap effect, reported change, pending, return after error) | brightness fill width, cover band height | surface role (`surface` ↔ `lit`, disabled roles) in Oklab; icon and text colours; error outline and warning mark alpha 0 ↔ 1 | `Motion.stateChange`, starting in the frame of the tap, so the effect shows within 100 ms | cut |
| **Pending** (components 1.4) | the ring's arc turns clockwise, one turn per `Motion.pendingSpin` | the ring and the pending text appear with the new state and cross-fade with the settled text when it is confirmed | spin `Motion.pendingSpin`; text `Motion.fade` | the ring stands still with its arc at 12 o'clock; text changes are cuts |
| **Error** (components 0.2) | – | the card returns to the real state with `Motion.stateChange`; outline, mark and error text appear with it; when `Timing.errorDwell` ends they fade over `Motion.fade` | as stated | cut |
| **Value drag** (brightness on cards, room-light bar, slabs; volume) | the fill edge follows the finger 1:1 | the percentage text changes once per whole percent, no animation | none while dragging; after release, a reported value that differs animates with `Motion.stateChange` | unchanged (finger-driven) |
| **Cover slab drag** (components 8.2) | the band edge follows the finger | the value text, as above | as value drag | unchanged |
| **Hold** (components 3.13) | the progress runs clockwise from the top centre, computed from frame time minus touch-down time (never `animateTo`) | the track and ticks appear at once at `Timing.holdReveal`; on completion the full track fades out over `Motion.fade` while the card takes the pending appearance with `Motion.stateChange`; an early release drains the progress to 0 over `Motion.holdDrain`, then the track fades over `Motion.fade` | as stated | the progress keeps drawing (it shows time); drain and fades are cuts |
| **Sheet** (components 7.1) open, close, dismiss | rises from below the window to its height; follows a drag down; settles | the scrim `Scrims.sheet` fades in and out | open and settle `Motion.sheet`; close `Motion.sheetEffects`; scrim `Motion.sheetEffects` (12.3) | cut |
| **Sheet replaces itself** (Room → room picker, room picker → new room, unavailable text in place of controls) | the sheet's height changes (`animateContentSize`) | the old content fades out and the new fades in, in place | height `Motion.sheet`; content `Motion.fade` | cut |
| **Full-height sheet** | as a sheet, to `Sizes.sheetTopOffset` | as a sheet | as a sheet | cut |
| **Edit mode entry and exit** (components 0.3.6) | cards, room cards, room tiles and weather scale 1 → `Sizes.editScale` about their own centres; the layout does not move; the edit bar rises from below by its own height | greeting and status line cross-fade with the edit header; details handles and the first-start hint fade out; hidden ghosts and empty-group slots fade in (and their neighbours make room with `Motion.reorder`); the room name cross-fades with `RoomNameField` | `Motion.editEnter`; reverse on exit | cut |
| **Pick up** (0.3.7) | the item scales from `Sizes.editScale` to `Elevations.dragLiftScale` and its shadow rises from 0 to `Elevations.dragLift`; then it follows the finger | the drop slot appears at once at the item's own place | `Motion.lift` | cut; the item still follows the finger |
| **Making room** | after `Timing.dropSlotDwell`, the neighbours move to their new places; wide and large cards may change lines | – | `Motion.reorder` (`animateItem(placementSpec = Motion.reorder)`) | cut |
| **Drop** | the item travels from the finger to the drop slot and returns to `Sizes.editScale`; its shadow returns to 0 | the drop slot's outline is replaced by the item | `Motion.reorder` | cut |
| **Group move** (grip) | the group's heading and cards follow the finger vertically; the other groups make room | – | as pick up, making room and drop | cut |
| **Hide and show** in edit mode | – | the card's content alpha 1 ↔ `Alphas.ghost`, and the `Strokes.hidden` outline fades in or out | `Motion.stateChange` | cut |
| **Reset, undo, add card, create room or group, a layout change from Home Assistant** | items that change place move | items that arrive fade in, items that leave fade out; changed names and icons cross-fade | moves `Motion.reorder`; arrivals and departures `animateItem(fadeInSpec, fadeOutSpec = Motion.fade)` | cut |
| **Accent or theme change** | – | – | none: one frame. Animating `LocalPalette` would recompose every reader on every frame | cut |
| **Backdrop image** ready, chosen or removed | – | the new backdrop (soft layer, sharp top, card face) cross-fades over the old | `Motion.backdropCrossfade` | cut |
| **Notice** (components 5.5) appears or leaves | nothing: it takes the greeting's slot or its place in the top bar | the greeting and the notice cross-fade; a notice text change cross-fades | `Motion.fade` | cut |
| **Undo line** (components 8.14) | the edit bar grows upward by the line's height, and shrinks when it leaves | the line's content fades in and out | `Motion.undoLine` | cut |
| **Top bar fill** (screens 0.3) | – | the `backdropTop` fill and hairline fade in when content scrolls under the bar, out at scroll position 0 | `Motion.fade` | cut |
| **First-start hint dismissed** | the content below closes the gap | the hint fades out first | fade `Motion.fade`, then `Motion.reorder` | cut |
| **Status line or any text value changes** (state lines, meta lines, weather, camera "Still · 18:38") | – | old and new text cross-fade in place; numbers in `tnum` styles change without moving their neighbours | `Motion.fade` | cut |
| **Camera still refreshed** | – | the new still cross-fades over the old | `Motion.backdropCrossfade` | cut |
| **Room row** fling and snap (components 4.3) | the row decays (Compose's spline decay) and snaps a card start to the margin | – | snap `Motion.roomRowSnap` | the snap is a cut; the fling follows the platform |
| **Room row turn during a move** | the row scrolls by one card after `Timing.rowTurnDwell` | – | `animateScrollToItem` with `Motion.roomRowSnap` | cut |
| **Destinations other than a room** (Connect → Room proposal → Home, Home ↔ All rooms, → Settings) | nothing slides | the new destination fades in over the old, which fades out | `NavDisplay` `transitionSpec`, `popTransitionSpec` and `predictivePopTransitionSpec`: `fadeIn(Motion.screen) togetherWith fadeOut(Motion.screenExit)`; the predictive back seeks it under the finger | cut |
| **Room from All rooms** | the room transition grows from the tile (12.4) | | | 12.4.7 |
| **Connect steps** (screens 7) | – | the bottom block's content cross-fades between steps; a first-load step's check mark fades in | `Motion.fade` | cut |
| **Update progress** (components 8.18) | the fill grows with the download | – | `Motion.stateChange` per reported fraction | cut |
| **Scrolling, overscroll, the keyboard** | the platform's | | the platform's | the platform's |

## 13. Haptics
Played through `View.performHapticFeedback` with the constant for the API level (verified on developer.android.com, `HapticFeedbackConstants`, 2026-12-01: `CONFIRM`, `REJECT`, `GESTURE_START`, `GESTURE_END` API 30; `TOGGLE_ON`, `TOGGLE_OFF`, `DRAG_START`, `SEGMENT_TICK`, `SEGMENT_FREQUENT_TICK` API 34; `CONTEXT_CLICK` API 23; `CLOCK_TICK` API 21; `VIRTUAL_KEY`, `LONG_PRESS` API 3–5). The app respects the system's touch-feedback setting (no `FLAG_IGNORE_*` flag). Components pass `hapticFeedbackEnabled = false` to Compose's clickables and play these tokens themselves, so nothing plays twice.

### 13.1 Tokens

| Token | API 34+ | API 30–33 | API 29 |
|---|---|---|---|
| `Haptics.toggleOn` | `TOGGLE_ON` | `CONFIRM` | `VIRTUAL_KEY` |
| `Haptics.toggleOff` | `TOGGLE_OFF` | `CONFIRM` | `VIRTUAL_KEY` |
| `Haptics.run` | `CONFIRM` | `CONFIRM` | `VIRTUAL_KEY` |
| `Haptics.choose` | `SEGMENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.error` | `REJECT` | `REJECT` | `LONG_PRESS` |
| `Haptics.notConnected` | `REJECT` | `REJECT` | `LONG_PRESS` |
| `Haptics.roomOpen` | `SEGMENT_FREQUENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.brightnessStep` | `SEGMENT_FREQUENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.brightnessEnd` | `SEGMENT_TICK` | `CONTEXT_CLICK` | `CONTEXT_CLICK` |
| `Haptics.holdTick` | `SEGMENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.holdDone` | `CONFIRM` | `CONFIRM` | `LONG_PRESS` |
| `Haptics.holdCancel` | `REJECT` | `REJECT` | `CLOCK_TICK` |
| `Haptics.editStart` | `LONG_PRESS` | `LONG_PRESS` | `LONG_PRESS` |
| `Haptics.dragStart` | `DRAG_START` | `LONG_PRESS` | `LONG_PRESS` |
| `Haptics.dragSlot` | `SEGMENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.dragDrop` | `GESTURE_END` | `GESTURE_END` | `VIRTUAL_KEY` |
| `Haptics.undo` | `CONFIRM` | `CONFIRM` | `VIRTUAL_KEY` |

### 13.2 Per interaction

| Interaction | Haptic |
|---|---|
| A tap turns a card, the room light (disc or bar), a toggle row or a media sheet's play on | `Haptics.toggleOn` |
| The same turns something off, or pauses | `Haptics.toggleOff` |
| A scene or script runs; a cover command from a card or the cover sheet (Open, Stop, Close, and Stop by a tap on a moving garage door or gate); previous or next in the media sheet; "Turn off" in the media sheet; a cover slab released | `Haptics.run` |
| A choice in a sheet: white, colour, climate mode, climate Warmer or Cooler (each tap), size, icon, accent, backdrop | `Haptics.choose` |
| A command fails and the card returns (on the change to error) | `Haptics.error` |
| A tap, a value drag or a hold on a disabled card (not Connected) | `Haptics.notConnected` |
| A tap on a room card or room tile is recognised (on release) | `Haptics.roomOpen` |
| A value drag (brightness, volume) crosses a `Steps.brightness` boundary | `Haptics.brightnessStep` |
| A value drag reaches 0 % or 100 % (instead of the step) | `Haptics.brightnessEnd` |
| The hold passes a tick (`Steps.holdTicks`); a tap on a hold surface | `Haptics.holdTick` |
| A hold completes | `Haptics.holdDone` |
| A hold ends early after `Timing.holdReveal` | `Haptics.holdCancel` |
| A long press opens edit mode | `Haptics.editStart` |
| A card, room card or room tile is picked up; a group's grip passes the touch slop | `Haptics.dragStart` |
| The drop slot moves after its dwell | `Haptics.dragSlot` |
| An item is dropped | `Haptics.dragDrop` |
| Undo; a reset; Hide, Show, Create; Add in Add card; Use image in the crop sheet | `Haptics.undo` |

**No haptic** for: scrolling or flinging, a caught sideways drag, opening or closing a sheet, the back gesture, a state change that comes from Home Assistant, a tap on an unavailable card (it opens a sheet), the details handle, links, Done, Settings rows, and the update.

## 14. Window, insets and phones
- Edge to edge: the app draws behind the status and navigation bars. Content is padded by `WindowInsets.safeDrawing`; backdrops and the sharp room top extend under the bars.
- Status bar icons: dark on light themes, light on dark themes; light over a sharp room top image while the top bar has no fill, which then carries `Scrims.systemBar` (8.5, 8.6). During the room transition the polarity switches once, when the outline's top edge crosses the status-bar inset (12.4.3).
- Phones: the catalog and the render harness use small 360 × 640 dp and large 448 × 997 dp (state.md). E's 412 × 915 is the reference size in examples.
- Layout is the same at every width; widths derive from W by the formulas in `screens.md`. Nothing has a fixed width except the tokens named there.
- Orientation: the layout is designed for portrait. In landscape (beta: not optimised) the same layout runs with W = window width; columns stay at two, and the room card width formula still holds.

## 15. Catalog backdrops
The debug catalog renders every component on each of these, in light and dark, with the default accent Lamp, and once per accent for the lit states:

| Name | Backdrop |
|---|---|
| `generatedSage` | generated, hue slot 105° (E's Living Room) |
| `generatedSlate` | generated, hue slot 225° (Kitchen) |
| `generatedRose` | generated, hue slot 345° (Dining Room) |
| `generatedClay` | generated, hue slot 45° (Bathroom) |
| `generatedHome` | generated, `Seed.Home` (75°), Home's own backdrop |
| `generatedHeather` | generated, hue slot 285° (chroma capped to 0.012 by `Seeds.chromaCap`, round 1), the slot nearest violet |
| `generatedNeutral` | generated, chroma 0 |
| `imageBright` | image drawn in code: vertical gradient `#F4F1EA` → `#C9B79C`, with a `#FFFFFF` band from 30 % to 45 % of the height (the worst case for dark text) |
| `imageDark` | image drawn in code: `#1B1A18` → `#3A3530`, with a 1 dp `#FFFFFF` grid at 64 dp pitch (worst case for light text) |
| `imageSaturated` | image drawn in code: four quadrants `#D9442B`, `#2F7D4F`, `#2B5DA8`, `#E8C547` |

The image backdrops are drawn by code in `:design`'s debug source set (1.2), so no third-party photo enters the repository, and run through the real prepare step (8.2), so their washes and ramp ends are the solved ones. The generated hues are slots of `Seeds.generatedHues` (9.6.3): E's hues are kept.

**Photo backdrops (round 1).** The palette pages (`colourRoles`, `backdrops`) also render on the tidy instance's area pictures when the render harness is given their folder (`-Prender.photos=<folder>`, exported from the instance by `instances.py export` into `/tmp`), named `photo<AreaName>`. They show the prepare step on real photos; they are not part of the matrix (components 9), component pages never use them, and neither the photos nor their renders are committed (rules: third-party material). A catalog backdrop not in the table above or not named `photo…` is a defect.

**Foundation pages (round 1).** The token pages are `typeRamp` (every text style at the current scale, then every style again with `fontWeightAdjustment` 300), `spacing`, `radii`, `strokes` (every `Strokes` token, solid and dashed) and `icons` (`set`: every icon at `IconSizes.card`; `sizes`: every `IconSizes` token as rendered at the scale, so `IconSizes.maxScale` shows at 1.3 and 2.0). They render on `generatedSage` in the reference matrix (light, dark; 1.0, 1.3, 2.0; components 9). Pass 2's foundation pages ran on `generatedNeutral` only and partly at 1.0 only.

**How a page sits on its backdrop (round 0).** A component page is drawn the way the app draws that component: on a generated backdrop, over the opaque wash; on an image backdrop, over the soft layer under the solved wash, never over the raw sharp image. Component pages (cards, Home parts, weather, rows, buttons) use the image as **Home's** backdrop: `Blurs.home`, `Washes.homeTop`/`homeBottom` and Home's solved wash alpha, the lowest wash floors and so the worst case for legibility. Room frames (room header, room-light bar, a composed room, the room's sharp top) use it as a **room's** backdrop: `Blurs.room`, `Washes.roomTop`/`roomBottom` and the sharp top of 8.5. The room card and the room tile show the sharp image under `Scrims.roomCardImage` in both. A palette page's frame is W × (`Scrims.roomTopHeight` + `Sizes.cardHeightLarge`) dp: the sharp top and the first cards, where text meets the image; whole windows are the `:app` screen specimens.

The gesture stills of `decisions/brightness-and-edit-mode.md` §7.12 are catalog entries (`lockCard` holdReveal, hold50, holdDone, drain; `lightCard` dragging40, draggingFromOff; `editRoomMoving`; `editHomeUndo`). **Round 0:** the room transition's stills (`decisions/room-transition.md` §8: generated and image room at progress 0, 0.04, 0.44, 0.82 and 1; the fallback at 0.5; the 40-character name at 200 % at 0.3) need the travelling name, its veil and the disc-to-bar morph, which `RoomTransitionState` in `:app` draws. They are therefore an `:app` render specimen, `roomTransition`, with one state per still, rendered by the render harness on the tidy instance once the app shell exists. **Round 1:** so that the phase 1 gate can see every still, the `:design` catalog entry `roomTransitionParts` draws each still whole from the parts `:design` owns: outline, colour field, settling picture (S, M and F), scrim, card foreground, content rise, the name at its lerped rect, scale and colour with its veil (the veil solve is `:design`'s, 9.7 test 6), the card-style name copy where line breaks differ, and the room light's disc-to-bar morph (`RoomLightBar` with `containerColour` and `detailAlpha`, clipped from the disc rect to the bar, components 4.6). Its states are the decision's stills: a generated and an image room at progress 0, 0.04, 0.44, 0.82 and 1; the fallback at 0.5; the 42-character name at 200 % at 0.3. The frame is the whole window (W × window height), so the room's sharp top M is in the still. The `:app` specimen repeats them with `RoomTransitionState` later.
