# Foundations

Pass 1. Every value below has a token name. Components (`components.md`) and screens (`screens.md`) use these names and nothing else.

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
| `Washes` | wash alphas over a backdrop image and the wash ramp at the room top | `Washes.kt` |
| `Alphas` | opacity values | `Alphas.kt` |
| `Palette` | colour roles, one instance per backdrop and theme, provided through `LocalPalette` | `palette/Palette.kt` |
| `FixedColours` | colours that are never derived (light swatches, image text) | `FixedColours.kt` |
| `Haptics` | haptic per interaction | `Haptics.kt` |
| `Timing` | behaviour timings that are not motion (components 0.2) | `Timing.kt` |
| `Motion` | reserved for pass 2 (section 12) | `Motion.kt` |

`AppTheme` provides `LocalPalette`, the text styles scaled for the current font scale (2.4) and a `Density` whose `fontScale` is 1 (2.4).

### 1.2 The token check
- Outside `:design`, the build rejects colour literals, `dp`/`sp` literals, `TextStyle(...)` constructors and any number other than 0 and 1 (state.md, Build). This specification adds nothing to the check. It only names the values that code inside `:design` holds.
- Feature code reads `Palette` roles, never a colour. It uses components from `….design.component` and never draws a card, button or sheet itself.

### 1.3 Material 3 foundations
The app runs on Material 3 for what the platform provides: `MaterialTheme` (so text selection, cursors and platform widgets pick up our roles), `ModalBottomSheet` for sheets, `BasicTextField` for fields, `LazyColumn`/`LazyRow`/`LazyVerticalGrid` for lists.

No stock Material component is shown as is. Buttons, switches, segmented buttons, sliders, chips, cards, top app bars, snackbars, navigation bars and FABs from Material are not used. Every visible control is one of our components. Ripples are off: `LocalIndication` is our `PressIndication` (components 1.2), which only applies the pressed state.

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
| `scrim` | `Scrims.sheet` (8.4) |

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

`FontFamily` in `TextStyles.kt` declares the one file six times, each with `FontVariation.Settings(FontVariation.weight(w))` and `FontWeight(w)` for w = 400, 500, 600, 700, 800, 900. Text styles use only 400, 500 and 600. The three heavier entries exist for Android's "Bold text" setting, which adds 300 to every weight (`Configuration.fontWeightAdjustment`); `AppTheme` applies that adjustment and caps it at 900.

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
- `TextStyles.scaleOneColumn = 1.5`: from this scale on, every card grid has one column (screens 0.4).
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
| `Radii.full` | 50 % | buttons, discs, swatches, search field, pending ring, grips |

## 5. Strokes

| Token | Value | Used by |
|---|---|---|
| `Strokes.icon` | 1.75 dp at every icon size | every icon |
| `Strokes.error` | 2 dp, inside the shape | error outline on cards, room-light disc and bar; jammed lock |
| `Strokes.unavailable` | 1.5 dp, inside, dashed: dash 6 dp, gap 4 dp | unavailable cards, room-light disc when every room light is unavailable |
| `Strokes.hidden` | 1.5 dp, inside, dashed: dash 6 dp, gap 4 dp | hidden cards and rooms in edit mode (same look as unavailable, different role, see components 3.4) |
| `Strokes.dropSlot` | 2 dp, inside, dashed: dash 8 dp, gap 6 dp | drop slot while dragging; an empty group in edit mode |
| `Strokes.selectionGap` | 3 dp | the ring of `surfaceSheet` between a selected swatch or tile and its selection ring |
| `Strokes.selection` | 3 dp | selection ring outside the gap |
| `Strokes.focus` | 3 dp, outside, 2 dp offset | keyboard focus ring (hardware keyboard only) in `selection` |
| `Strokes.hairline` | 1 dp | row dividers in lists (Add card, Settings) |
| `Strokes.ring` | 2 dp | pending ring track and arc |
| `Strokes.coverEdge` | 2 dp | the lower edge of a cover band on a card |
| `Strokes.coverEdgeSheet` | 3 dp | the same edge on the cover slab in the cover sheet |
| `Strokes.hold` | 4 dp, inside the shape | the lock's hold track and progress (components 3.13) |
| `Strokes.fieldFocus` | 2 dp, inside the shape | a focused text field, in `selection` |
| `Strokes.imageRing` | 1 dp | ring around a card image thumbnail, in `hairline` |

Dashes start at the top-left corner after the radius and run clockwise. A dashed shape is drawn with `PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f)`.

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
The `Icon` component (components 1.3) loads the drawable with `ImageVector.vectorResource`, rebuilds it once per (icon, size) with every path's `strokeLineWidth = Strokes.icon × 24 / size`, and caches the result. The rendered stroke is therefore 1.75 dp at 20, 24, 28, 32 and 40 dp alike. Tint: the colour role the component names. Icons are never drawn at a size not in 6.5.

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
| `icon_update` | `download` | update row and Settings update section |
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

`icon_add`/`icon_warmer` and `icon_cooler`/`icon_mode_off`/`icon_scene_off` share sources on purpose: same meaning, one glyph.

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

## 8. Backdrop images, blur and scrims

### 8.1 Where an image is sharp and where it is soft
- Sharp: on the room card (Home and All rooms tiles), and at the top of a room.
- Soft: behind controls everywhere else (Home with a Home backdrop image, and a room below its top).
- Controls are always opaque. No card, sheet or bar is translucent; there is no frosted glass anywhere.

### 8.2 Blur

| Token | Value | Meaning |
|---|---|---|
| `Blurs.room` | 30 dp | Gaussian standard deviation of the soft layer behind a room |
| `Blurs.home` | 22 dp | Gaussian standard deviation of the soft layer behind Home (the picture stays recognisable) |
| `Blurs.roomSaturation` | 0.85 | saturation multiplier of the room soft layer |
| `Blurs.homeSaturation` | 0.95 | saturation multiplier of the Home soft layer |
| `Blurs.workScale` | 0.25 | the soft layer is computed at a quarter of the screen size, with the standard deviation scaled by the same factor, then drawn scaled up with bilinear filtering |
| `Blurs.bleed` | 60 dp | the soft layer is computed over the image extended by this much on every side (edge pixels repeated), so the blur has no dark rim |

The soft layer is computed once per image, off the main thread, when the image is chosen (or when the area picture first arrives), and stored as WebP (quality 90) next to the cropped image. Drawing it is a bitmap draw; it costs no frame time. `RenderEffect` is not used.

### 8.3 Wash over images (per theme)

| Token | Light | Dark | Applied to |
|---|---|---|---|
| `Washes.roomTop` | 0.76 | 0.80 | alpha of `backdropTop` over the top of a room's soft layer |
| `Washes.roomBottom` | 0.82 | 0.82 | alpha of `backdropBottom` over the bottom of a room's soft layer (linear between) |
| `Washes.homeTop` | 0.60 | 0.62 | alpha of `backdropTop` over the top of Home's soft layer |
| `Washes.homeBottom` | 0.70 | 0.70 | alpha of `backdropBottom` over the bottom of Home's soft layer |

These are the starting values from E, where they passed the contrast measurement on every render. The palette pass (9.6) may raise them per image when the contrast guarantee needs it; it never lowers them.

### 8.4 Scrims and image regions

| Token | Value |
|---|---|
| `Scrims.sheet` | light `#181410` at 0.36; dark `#000000` at 0.55. Behind every sheet |
| `Scrims.roomCardImage` | vertical gradient of `#0C0A08` over the room card image: alpha 0 at 0 %, 0 at 30 %, 0.62 at 62 %, 0.78 at 100 % of the card height |
| `Scrims.cameraStill` | vertical gradient of `#0A0A0A` over the bottom 70 % of a camera card: alpha 0 at its top, 0.72 at the card's bottom |
| `Scrims.systemBar` | vertical gradient of `#000000` from alpha 0.34 at the top of the screen to 0 at 72 dp, only over a sharp image at the top of a room, so the status bar stays readable |
| `Scrims.roomTopHeight` | 360 dp: height of the sharp image region at the top of a room |
| `Scrims.roomTopMaskStart` | 0.42: the sharp image is fully visible down to 42 % of the region, then its alpha falls linearly to 0 at 100 % |
| `Washes.roomTopRampStart` | 0.28: the wash ramp, `backdropTop` at alpha `Washes.roomTop` fades in over the sharp image from 28 % … |
| `Washes.roomTopRampEnd` | 0.62: … to full at 62 %, so the sharp top melts into the soft layer without a seam |
| `Scrims.cropOutside` | `#000000` at 0.55 outside the crop frame |

## 9. Colour roles
The palette algorithm (how each role is derived from a backdrop and the accent) is pass 2 (9.6). This section fixes the roles: their names, meaning, which surfaces use them, and the contrast each must meet. The palette pass must produce every role below for every backdrop and accent, light and dark, and the contrast test in `:design` (9.7) proves the requirements.

A `Palette` exists per backdrop (Home, each room) and theme. The accent roles are the same in every palette of a theme, because the accent is app-wide. The warning and image roles are fixed.

Contrast is WCAG 2 relative-luminance contrast. "Text" needs 4.5:1. "Large text" (`headingS` and larger, and `strong` at a scale where it reaches 24 sp) and "essential icons" need 3:1. "Separation" is a minimum contrast between two surfaces that must be told apart.

### 9.1 Backdrop roles (change per room)

| Role | Meaning | Used by | Must meet |
|---|---|---|---|
| `backdropTop` | Top colour of the wash; wash over images (8.3) | screen backdrop, top | – |
| `backdropBottom` | Bottom colour of the wash | screen backdrop, bottom; window background behind the app before first frame | – |
| `roomFaceStart` | Start of the room card's diagonal ramp (160°, same hue) | room card face, room tile, Automatic backdrop choice | – |
| `roomFaceEnd` | End of that ramp | as above | – |
| `surface` | An unlit card: tone on tone with the wall | cards off/rest, weather block, room-light bar off, room-light disc off, back button disc, quiet buttons, the first-start hint | separation from `backdropTop` and `backdropBottom` ≥ 1.15:1 |
| `surfacePressed` | `surface` while pressed: deeper, same hue | pressed unlit cards, pressed quiet buttons | separation from `surface` ≥ 1.1:1; never equal to or closer to the accent than `surface` (jury 13) |
| `surfaceSheet` | Sheets and the edit bar | sheets, edit bar, gap ring around selections | – |
| `surfaceField` | Fields and choices inside sheets | text fields, search field, choice tiles off, list icon discs, toggle row off, reset rows | separation from `surfaceSheet` ≥ 1.1:1 |
| `surfaceDisabled` | An unlit card while the connection is not Connected | disabled cards that are off | light: lightness between `surface` and `backdropBottom`; dark: lightness ≤ `surface` (jury 10). Separation from `litDisabled` per 9.3 |
| `onSurface` | Text and icons on every surface above | names, values, icons, headings, status line | text 4.5:1 on `surface`, `surfacePressed`, `surfaceSheet`, `surfaceField`, `surfaceDisabled`, `backdropTop`, `backdropBottom`, `roomFaceStart`, `roomFaceEnd`, and on the toned image soft layer at its worst pixel |
| `onSurfaceMuted` | Secondary text and quiet icons | state lines, meta lines, greeting, section headings, sub-lines, forecast lows | text 4.5:1 on the same set as `onSurface` |
| `hairline` | Dividers | list row dividers, image thumbnail ring, tile outline in choosers | none (decorative) |
| `outline` | Dashed outlines | unavailable outline, hidden outline, drop slot, empty group slot | essential 3:1 on `surface`, `surfaceSheet`, `surfaceField`, `backdropTop`, `backdropBottom` |
| `coverBand` | The closed part of a cover | cover card band, cover sheet slab | separation from `lit` ≥ 1.15:1 |
| `handle` | Disc behind the details glyph | details handle | `onSurface` / `onLit` glyph on it 3:1 |

### 9.2 Accent roles (app-wide, one accent chosen by the user)
The accent marks active state and the main action, nothing else. It is never used for decoration, headings, links or icons at rest.

| Role | Meaning | Used by | Must meet |
|---|---|---|---|
| `lit` | The lit container: on, open, playing, heating or cooling, unlocked, a scene just run | lit cards, lit room-light disc and bar, selected climate mode tile, toggle row on, selected size tile | dark: separation from `surface` ≥ 3:1; light: separation from `surface` ≥ 1.25:1 |
| `litFill` | The deeper fill that shows an amount on a lit surface | brightness fill on light cards, room-light bar and brightness slab; volume fill | separation from `lit` ≥ 1.25:1 |
| `litPressed` | `lit` while pressed | pressed lit cards | stays in the accent hue family; never reaches `litFill` (jury 13): separation from `litFill` ≥ 1.1:1 |
| `onLit` | Text and the cover edge on lit surfaces | names, states, numerals on lit cards | text 4.5:1 on `lit`, `litFill`, `litPressed` |
| `accentOnLit` | The main icon on a lit surface | card icon, room-light icon when lit | essential 3:1 on `lit`, `litFill`, `litPressed` |
| `action` | Fill of the main action, the one accent button per screen or sheet | Done, Connect, Add card in empty states, Create, Install, play/pause in the media sheet | separation from `surfaceSheet` and `backdropTop` ≥ 3:1 |
| `onAction` | Text and icon on `action` | main action text | text 4.5:1 on `action` |
| `selection` | Selection ring, focus ring, text cursor and selection | selected swatch, icon, backdrop choice, server row on Connect | essential 3:1 on `surfaceSheet`, `surfaceField`, `surface`, `backdropTop` |
| `holdTrack` | The unfilled part of the lock's hold track, shown from touch-down (components 3.13) | lock, garage door and gate cards while held | essential 3:1 on `surface` and on `lit`; it is not a tone any light card shows (jury 12) |
| `holdProgress` | The filled part of the hold track | as above | essential 3:1 on `surface`, `lit` and `holdTrack` |

Accent choices (names and order are fixed; their colours are pass 2): **Lamp** (default), **Moss**, **Lagoon**, **Delft**, **Heather**, **Graphite**. No choice is red or near the warning hue. Each has `accentSwatch`, the colour shown in the accent picker, which must meet 3:1 on `surfaceSheet`.

### 9.3 Disabled roles (connection not Connected)
A disabled card keeps its last known state at reduced emphasis. It is not neutralised (jury 11): a lit card stays in the accent hue.

| Role | Meaning | Must meet |
|---|---|---|
| `litDisabled` | `lit` at reduced emphasis | light: lightness between `surface` and `lit`, chroma ≤ 0.5 × chroma of `lit`; dark: lightness between `surface` and `lit`, never lighter than `lit` (jury 10). Separation from `surfaceDisabled`: light ≥ 1.15:1, dark ≥ 3:1 |
| `litFillDisabled` | `litFill` at reduced emphasis | separation from `litDisabled` ≥ 1.15:1 |
| `onLitDisabled` | text on `litDisabled` and `litFillDisabled` | text 4.5:1 on both |
| `accentOnLitDisabled` | main icon on a disabled lit card | essential 3:1 on `litDisabled` and `litFillDisabled`; differs in hue from `onSurfaceMuted` |

**Decision (jury 11, "on/off distinguishable at 3:1 while offline"):** the 3:1 is carried by the main icon in `accentOnLitDisabled` (lit) against `onSurfaceMuted` (off) and by the state text at 4.5:1, plus the surface separation above. A surface pair of 3:1 is impossible in the light theme for E's tone-on-tone cards even online (E's lit against panel measures about 1.36:1), so the surface carries separation, and the icon and text carry contrast.

### 9.4 Warning roles (fixed, never derived, never the accent)

| Role | Meaning | Must meet |
|---|---|---|
| `warning` | Error text, error outline, warning mark on unlit surfaces | text 4.5:1 on `surface`, `surfacePressed`, `surfaceSheet`, `surfaceField`, `surfaceDisabled`, `backdropTop`, `backdropBottom` |
| `warningOnLit` | The same on lit surfaces | text 4.5:1 on `lit`, `litFill`, `litPressed`, `litDisabled` |
| `warningSurface` | A whole card that warns: leak or smoke detected | separation from `surface` and `lit` ≥ 3:1 |
| `onWarningSurface` | Text and icon on `warningSurface` | text 4.5:1 |
| `warningOnImage` | Error text on a room card image | text 4.5:1 on the room card image under `Scrims.roomCardImage` at its worst pixel |

Warning hue: OKLCH h 27° in light and dark (E). The exact tones are set in the palette pass under the requirements above.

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

### 9.6 Palette algorithm (pass 2)
Placeholder. `decisions/palette.md` decides, and pass 2 writes here, with numbers for light and dark:
- how a generated backdrop gets its seed (E: 12 hue slots 30° apart, FNV-1a of the room name, neighbour stepping, chroma 0.032) and how a backdrop image does (E: 64 × 48, k-means k = 6 in OKLab, population and lightness filters, neutral fallback);
- the chroma cap (E: 0.05);
- every role in 9.1 to 9.4 as an OKLCH lightness and chroma rule or a solver ("move lightness until the requirement holds"), including the diagonal ramp of the room face (E: ΔL about 0.05 at constant hue) and the per-room shift of surfaces and neutrals;
- the six accents, each mapped to every accent role, light and dark, and checked at 3:1 against every generated backdrop;
- the dark-theme lit container, which must not read as a near-white slab at night (jury: E's cream in e/02, e/07);
- the disabled roles under the requirements of 9.3;
- the palette mix used by the room transition (OKLab, by progress);
- whether 8.3's wash alphas rise per image to keep the contrast guarantee, and by which rule.

### 9.7 The contrast guarantee in code
Pass 1 fixes what is checked; pass 2 fixes how the palette meets it.
- `:design` has `src/test/kotlin/…/palette/ContrastTest.kt` (glossary: Tests). For every catalog backdrop (15), both themes and all six accents, it computes each palette and asserts every "Must meet" in 9.1 to 9.4.
- For image backdrops the test renders the soft layer under its wash (8.2, 8.3) and the room card image region with `Scrims.roomCardImage`, and measures text roles against the worst pixel of the area where text sits: the status line, greeting and section heading areas on Home; the room name and meta area on the room card; the room header area on a room.
- At runtime the same check runs once per new image when its soft layer is computed. If a requirement fails, the palette pass rule (9.6) applies; the app never shows a combination that fails.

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
| Percentage (brightness, position, volume, humidity, battery) | integer; English with no space, German with U+00A0 before % | 75% | 75 % |
| Humidity in the room meta line | percentage + word | 46% humidity | 46 % Luftfeuchte |
| Value with unit (W, kWh, ppm, lx, V, A, hPa, µg/m³, km/h) | value, U+00A0, unit as Home Assistant sends it | 62.5 W · 640 ppm | 62,5 W · 640 ppm |
| Decimals of other values | Home Assistant's display precision for the control if it has one; else 0 decimals from 100, 1 decimal from 1, 2 decimals below 1 | 640 ppm · 62.5 W · 0.42 kWh | 640 ppm · 62,5 W · 0,42 kWh |
| Power above 10 000 W | in kW, 1 decimal | 12.5 kW | 12,5 kW |
| Time of day | `DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)` with the locale; 24-hour unless the system is set to 12-hour (`DateFormat.is24HourFormat`) | 18:32 (12-hour: 6:32 pm) | 18:32 |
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
| `TouchTargets.main` | 64 | whatever operates a card (the card body, at least 112 high), the room-light disc (64 round), the room-light bar (80 high), sheet main controls (slabs, transport, cover buttons, climate tiles), the main action button |
| `TouchTargets.min` | 48 | everything else: details handle, back, close, status parts, links, Done, edit bar entries, rows, swatches, chips, grips |

Rule (jury 3): a control whose visible shape is smaller than its target draws its visual size from a `Sizes` token and gets its target from `TouchTargets`, centred on the visual. Targets never overlap: where two would, the layout spacing in this specification already keeps them apart, and the catalog shows the targets in a debug overlay.

### 11.2 Sizes
Component measurements live in `Sizes`; `components.md` lists each one where it is used. The shared ones:

| Token | dp |
|---|---|
| `Sizes.cardHeightSmall` | 112 (minimum; small and wide cards) |
| `Sizes.cardHeightLarge` | 224 (minimum) |
| `Sizes.cardTopRow` | 28 (minimum height of a card's top row) |
| `Sizes.roomCardHeight` | 236 (minimum) |
| `Sizes.roomTileHeight` | 168 (minimum) |
| `Sizes.roomLightDisc` | 64 |
| `Sizes.roomLightBarHeight` | 80 (minimum) |
| `Sizes.handleDisc` | 36 (visual disc of the details handle) |
| `Sizes.topBarHeight` | 56 |
| `Sizes.backDisc` | 48 |
| `Sizes.sheetGrip` | 40 × 4, in a 28 high grip area |
| `Sizes.buttonHeight` | 48 (quiet and main buttons) |
| `Sizes.buttonHeightLarge` | 64 |
| `Sizes.fieldHeight` | 56 |
| `Sizes.rowHeight` | 72 (list rows) |
| `Sizes.swatch` | 52 (swatch and icon choice discs) |
| `Sizes.swatchColumn` | 60 (swatch plus its name) |
| `Sizes.weatherHeight` | 96 (minimum) |
| `Sizes.forecastDay` | 48 (width of one forecast day) |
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
| `Sizes.updateRowHeight` | 64 (minimum) |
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
| `Alphas.disabledControl` | 0.38 | a button or row that cannot act right now (components 4.1) |
| `Alphas.unavailableImage` | 0.55 | a card image or media art on an unavailable card |
| `Alphas.pressedOverlay` | 0.12 | content colour drawn over a fixed fill while pressed (main button, warning surface, image control) |
| `Alphas.handlePressed` | 0.20 | details handle disc while pressed |
| `Alphas.knob` | 0.55 | slab knob, in `onLit` |
| `Alphas.coverEdgeSheet` | 0.35 | cover slab edge in the sheet, in `onLit` |
| `Alphas.roomCardPressed` | 0.08 | `onSurface` over a generated room card face while pressed |
| `Alphas.roomCardPressedImage` | 0.12 | `#000000` over an image room card face while pressed |

## 12. Motion and transitions (pass 2)
Placeholder. `decisions/room-transition.md` decides, and pass 2 writes here as `Motion` tokens (durations in ms, easing curves as cubic Bézier, springs as damping ratio and stiffness), each with what moves, what fades, and its "Remove animations" variant:
- the room transition, both ways, with the back gesture driving it under the finger (jury: B's spring, damping 0.9, stiffness 200, and E's choreography, pending that decision);
- press and release (the pressed state's scale and surface, components 1.2, appear and return);
- state fill change (lit/unlit, brightness fill, cover band);
- the pending ring;
- sheet open and close; full-height sheets;
- edit mode entry and exit (cards to `Sizes` edit scale, edit bar in and out);
- drag lift, reorder of neighbours, drop;
- hide, show, reset and undo;
- the notice and the undo row appearing and leaving;
- room row snapping and the All rooms grid;
- the lock hold's track and drain (together with the gesture, components 0.3).

Until pass 2, components state only appearances; nothing in pass 1 animates.

## 13. Haptics
Haptics are played through `View.performHapticFeedback` with the constant for the API level (verified on developer.android.com, `HapticFeedbackConstants`, 2026-12-01: `CONFIRM` and `REJECT` API 30; `TOGGLE_ON`, `TOGGLE_OFF`, `DRAG_START`, `SEGMENT_TICK` API 34; `CLOCK_TICK` API 21; `VIRTUAL_KEY` API 5). The app respects the system's touch-feedback setting (no `FLAG_IGNORE_*` flag).

| Token | Interaction | API 34+ | API 30–33 | API 29 |
|---|---|---|---|---|
| `Haptics.toggleOn` | a tap turns something on (light, switch, room light, generic, media play) | `TOGGLE_ON` | `CONFIRM` | `VIRTUAL_KEY` |
| `Haptics.toggleOff` | a tap turns something off | `TOGGLE_OFF` | `CONFIRM` | `VIRTUAL_KEY` |
| `Haptics.run` | a scene runs; a cover command; a sheet button sends a command | `CONFIRM` | `CONFIRM` | `VIRTUAL_KEY` |
| `Haptics.choose` | a choice changes in a sheet (white, colour, mode tile, size tile, icon, swatch, backdrop choice) | `SEGMENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.error` | a command fails and the card returns (on the transition to error) | `REJECT` | `REJECT` | `LONG_PRESS` |
| `Haptics.dragStart` | a card, room card or group is picked up in edit mode | `DRAG_START` | `LONG_PRESS` | `LONG_PRESS` |
| `Haptics.dragDrop` | it is dropped | `GESTURE_END` | `GESTURE_END` | `VIRTUAL_KEY` |
| `Haptics.dragSlot` | the drop slot moves to a new position during a drag | `SEGMENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.undo` | Undo, Reset, Hide, Show, Create | `CONFIRM` | `CONFIRM` | `VIRTUAL_KEY` |
| `Haptics.notConnected` | a tap on a disabled card | `REJECT` | `REJECT` | `LONG_PRESS` |

Pass 2 adds, with the gesture decision (components 0.3): brightness ticks (E: 0 %, 100 % and every 10 %), lock hold ticks and confirm or reject, edit-mode entry. No haptic plays for scrolling, opening a room, opening a sheet or a status change that comes from Home Assistant.

## 14. Window, insets and phones
- Edge to edge: the app draws behind the status and navigation bars. Content is padded by `WindowInsets.safeDrawing`; backdrops and the sharp room top extend under the bars.
- Status bar icons: dark on light themes, light on dark themes; light over a sharp room top image (with `Scrims.systemBar`).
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
| `generatedNeutral` | generated, chroma 0 |
| `imageBright` | image drawn in code: vertical gradient `#F4F1EA` → `#C9B79C`, with a `#FFFFFF` band from 30 % to 45 % of the height (the worst case for dark text) |
| `imageDark` | image drawn in code: `#1B1A18` → `#3A3530`, with a 1 dp `#FFFFFF` grid at 64 dp pitch (worst case for light text) |
| `imageSaturated` | image drawn in code: four quadrants `#D9442B`, `#2F7D4F`, `#2B5DA8`, `#E8C547` |

The image backdrops are generated by code in the debug source set so that no third-party photo enters the repository. Hue slots are E's; pass 2 confirms them with the palette algorithm.
