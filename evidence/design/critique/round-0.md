# Round 0: closing the known issues

Before critique round 1, 2026-12-01. Input: `known-issues.md` (63 items from the glossary update, spec pass 2 and the four `:design` builds). For each item: the decision, where the specification or glossary changed, and the code change it needs. Code was checked against `/home/user/Eule` `dev` at `c61e9cd`.

Outcomes: **spec** (the specification or glossary changes; code follows), **code** (the specification stands; code must follow it), **no change** (with the reason). Accepted: 51 (spec or code). Rejected: 12 (no change, each with its reason; 3 of them were already closed before this round).

Numbers checked with `/tmp/zuhause/round0/check.py` (scratch; OKLab, sRGB gamut bisection and WCAG contrast as foundations 9.6.1): name veil against pure white 0.443 (`#0C0A08`) and 0.426 (`#000000`); `accentOnLitDisabled` chroma after mapping at least 0.0567 (Lagoon, dark) against `onSurfaceMuted` at most 0.02 (dark) / 0.03 (light); `surfacePressed` against `lit`: worst 1.61:1 (light), 4.90:1 (dark) over 72 hues × 6 seed chromas × 6 accents.

## Glossary update 2

**G1. Scrims tone names should move to `Washes`.** No change: already closed. `Washes.kt` exists with `roomTop`, `roomBottom`, `homeTop`, `homeBottom`, `roomTopRampStart`, `roomTopRampEnd`; no `roomTone*`/`homeTone*` name is left in `:design`.

**G2. Spec says no edit mode in All rooms; the decision adds it.** No change: pass 2 already follows the decision (screens 0.1, 2; components 0.3.7, 4.4).

**G3. `decisions/update-mechanism.md` missing; glossary open point 6.** Spec (glossary): the decision exists now. Open point 6 is settled; its terms are added (Update phase, update error, Install path, allow, Leave, update file and receiver, update notice, manifest file and address property). Code: none.

**G4. Spec should adopt the brightness decision's glossary changes.** No change: pass 2 has them (undo kept across Done and restarts, components 0.3.7; the edit header with Undo, 8.19; `HoldConfirmSheet` for services and codes, 7.13).

## Spec pass 2

**P1. Glossary out of step (catalog place, update row, hold roles on lit, open point 6, new names).** Spec (glossary): Catalog row and the packages row put the catalog in `:design`'s debug source set; the Update row has the update notice on Home and the update row in Settings; the Notice row covers the connection and the update notice; the hold-track row names `holdTrackOnLit`/`holdProgressOnLit`; open point 6 settled; rows for the update notice, the token objects (`Counts`, `Easings`, `Gradients`, `Steps`, `Seeds`, `Contrast`, `Formats`), `AppMotionScheme`, `rememberPressFraction`, the Starting notice. Code: none.

**P2. Decisions taken in pass 2 that a critic should check.** No change: they stay listed in `spec/README.md` for critique round 1, which is their purpose.

**P3. German drafts need the native copy pass.** No change: the native German copy pass is phase 4 (brief 10, phase 4; glossary open point 4). The drafts stay marked in `copy.md`.

**P4. `:design` code did not match pass 2 (system-bar scrim, washes, blurs, strokes, sizes, notice delay, PNG soft layer).** Code. Checked at `c61e9cd`: `Scrims.systemBar` is 0.43 over the inset then 40 dp; `Washes` exists; `Blurs` has `softCell`, `boxPasses`, `storedLongSide`, `boundsCell` and no `workScale`/`bleed`; `Strokes.holdTick`, `Strokes.cropFrame`, `Sizes.sheetGripArea` and `Timing.noticeDelay` (1 s) are in. Still missing: `Sizes.rowTurnZone`, `Sizes.dragScrollZone`, `Sizes.dragScrollSpeed` (they come with Move, S1). The soft layer's PNG storage belongs to `BackdropStore` in `:app` (B9).

**P5. The hold-role sweep script sits only in scratch.** Spec: foundations 9.6.5 no longer cites the scratch path; the pass-2 result is kept as numbers and `ContrastTest` test 1 carries the rule. Code (a): test 1 must cover the four hold roles against their fills.

**P6. Phone checks inherited from the decisions.** No change: they cannot be closed in the sandbox and stay on the handover list "check on a real phone" (brief 9.3). Components 9 now names shadows and haptics there too.

## :design build: palette and backdrops

**B1. `Scrims.nameVeilMax` 0.43 fails in dark theme against pure white.** Spec: foundations 8.6 sets `Scrims.nameVeilMax` = 0.45 (0.443 needed with `#0C0A08`, because in dark theme both polarities are light text); 9.7 test 6 runs in light and dark; 12.4.3 corrects "in dark theme the name needs no veil" (true only on a generated backdrop). Code (a).

**B2. `litDisabled` chroma ≤ 0.5 × `lit` fails for Delft in light (gamut cuts `lit` near white).** Spec: foundations 9.3 compares requested chroma (0.012k ≤ 0.5 × 0.03k) and requires mapped `litDisabled` chroma never above mapped `lit` chroma, with `Contrast.chromaRounding`. Code (a): test as stated.

**B3. `surfacePressed` closer to `lit` than `surface` in dark.** Spec: foundations 9.1 replaces "never closer to the accent than `surface`" with "room hue, never the accent hue; separation from `lit` ≥ 1.5:1" (worst 1.61 light, 4.90 dark). Jury 13's aim (pressed never reads as lit) holds. Code (a): test.

**B4. `accentOnLitDisabled` cannot differ in hue from `onSurfaceMuted` for every seed.** Spec: foundations 9.3: for k = 1 accents its mapped chroma is at least 0.025 above `onSurfaceMuted`'s (worst measured margin 0.037); Graphite has no chroma rule (9.6.9). Code (a): test.

**B5. Values without token names (veil steps, room-card text-zone top, gamut tolerance, test chroma allowance, ramp-end step).** Spec: `Contrast.veilSteps` (10, 12.4.3), `Contrast.gamutTolerance` (1e-4) and `Contrast.chromaRounding` (0.002, 9.6.1), `Washes.roomTopRampStep` (0.01, 8.5). The text-zone top 0.70 is withdrawn: the room-card scrim is now a `TextScrim` whose flat alpha is the whole proof (C8, H1). Code (a).

**B6. No provider for a per-room palette.** Spec: foundations 1.1 names nested `AppTheme(backdrop = …)` with the accent inherited as the one provider, and says where `:app` nests it. Code: none in `:design` (it already works so); `:app` follows.

**B7. Status-bar strip and icon polarity when the sharp room top scrolls under the status bar.** Spec: foundations 8.5 and 14: `Scrims.systemBar` only while the top bar has no fill, clipped to the sharp region on screen; the top bar's fill covers the status-bar inset; icons light exactly then; polarity is `:app`'s. Code (a): the room-top drawing takes whether the top bar is filled.

**B8. Which soft layer component pages show on an image backdrop.** Spec: foundations 15: component pages use Home's (`Blurs.home`, Home's floors: the worst case), room frames the room's. Code (a): catalog pages.

**B9. Backdrop cross-fade wiring, `BackdropStore`/`BackdropRecord`, `bounds.bin` not built.** No change: these are `:app`'s palette and backdrop pipeline (phase 2, state.md); the specification already fixes them (foundations 8.2). Nothing for `:design`.

**B10. Ramp-end search is linear in 0.01 steps (up to 24 passes); budget unmeasured.** No change: kept linear and now stated as such (8.5). Bisection is not safe: the blend moves the sRGB channels in different directions, so luminance need not be monotonic in the ramp alpha. The emulator run measures the 150 ms budget; a miss is a finding then.

**B11. Accents on `generatedHome` only; f 1.3 and 1.5 not rendered; frames are W × 584 dp.** Spec: components 9 fixes the catalog matrix (accents on `generatedHome` is the rule; font scales 1.0, 1.3, 2.0; 1.5 dropped with the reason); foundations 15 states the palette frame size and that whole windows are `:app` specimens. Code (a): catalog.

**B12. 283 MB of PNGs in the workspace.** No change: catalog renders are ignored (`.gitignore`: `evidence/design/catalog/**/*.png`, since `b742aa9`); nothing in git to prune. Not a specification matter.

**B13. A full catalog render lost its Gradle daemon.** No change: rendering in batches (one page per invocation) is the procedure; the fixed matrix (components 9) keeps the set finite.

## :design build: control cards

**C1. Generic has no section.** Spec: components 3.16 `GenericCard`: toggles only for fan, humidifier and remote (as `SwitchCard`); every other Generic (alarm panel, siren, vacuum, button …) opens `GenericSheet` and sends nothing, as the layout decision asks; lit only while on; glossary row. Code (a).

**C2. Media art 64 and 120 dp have no tokens.** Spec: foundations 11.2 adopts `Sizes.artSmall` (64) and `Sizes.artLarge` (120, also the media sheet's art and its art disc); components 3.9 names them. Code: none (exists).

**C3. Media pending "Playing" vs copy "Starting".** Spec: components 3.9 uses "Starting" (`card_media_starting`). Code: none.

**C4. Spoken-unit keys for µg/m³ and hPa.** Spec: copy adopts `card_unit_ugm3_description` and `card_unit_hpa_description` in a key table. Code: none.

**C5. Where card strings live.** Spec: components 0.6: a key lives where `stringResource` is called (a component's own lines in `:design`, what `:app` passes in `:app`); each key in one module; no separator string (`Formats.SEPARATOR`); `card_room_state` removed from copy. Code: none for the control cards.

**C6. Warning-surface detector while disconnected.** Spec: components 3.12: a detected water, smoke, gas or carbon monoxide state keeps `warningSurface` when not Connected; a warning is never muted. Code: none (the build already does this).

**C7. Content over the cover band unreadable in dark theme.** Spec: foundations 9.1: everything on `coverBand` uses the lit content roles; `onLit`, `onLitDisabled`, `warningOnLit` text 4.5:1 and `accentOnLit`, `accentOnLitDisabled` 3:1 on it; 9.6.5 adds `coverBand` to their solve sets. The renders in `evidence/design/catalog/cards` show a dark band because they were made under the placeholder palette; with the real palette the band is light (L 0.84) and `onLit` dark (L 0.19). Code (a).

**C8. `Scrims.cameraStill` clear above 30 %: two-line or 200 % names over a bright still.** Spec: foundations 1.1 adds the value type `TextScrim` (anchored to the top of the text block); 8.6 makes `Scrims.cameraStill` = `TextScrim(#0A0A0A, 0.72, 24 dp)` (0.699 needed), and the room card's two scrims `TextScrim`s too (H1); 9.7 test 4 proves the flat alphas. Code (a).

**C9. On a 154 dp card the name before "· Not reachable" is cut to "…".** Spec: components 0.4 "lead and value": both on one line when they fit, else the value on its own second line and the lead cut on the first; implemented once as `LeadAndValue`; 3.11 uses it. Code (a).

**C10. Hold ticks drawn inward from the edge; Locking unlit, Unlocking lit.** Spec: components 3.13 states the tick geometry as built (from the outer edge inward, 12 dp, covering the 4 dp track). The lock placement is already the spec (target state's fill). Code: none.

**C11. TalkBack for Switch-role cards: state only in `stateDescription`.** Spec: components 0.5 adopts it; `card_description_room` with the state only for Button-role cards. Code: none.

**C12. Catalog image backdrops draw the raw sharp image behind cards.** Code: foundations 15 already implied the soft layer; it now says so (B8). The catalog must draw the soft layer under the solved wash. Code (a).

**C13. Font scales 1.3 and 1.5 not rendered; image backdrops only at 1.0 small; haptics untested.** Spec: components 9 matrix (image backdrops at 1.0, small phone, light and dark is the rule; `generatedSage` at 1.0, 1.3 and 2.0); haptics on the phone list. Code (a): catalog renders 1.3.

**C14. Cards do not expose `isEditing`.** Code: components 3.15 now gives the API: every card takes `isEditing`, `isHidden` and the edit lambdas and draws `Modifier.editAppearance` itself. Code (a).

**C15. `:design` has its own `CardSize`.** Spec (glossary): the Card size row allows the two enums with the same entries and one mapping in `:app`, because `:design` cannot depend on `:layout`. Code: none.

**C16. detekt `LongParameterList`/`LongMethod` ignore `@Composable`; lint `DuplicateStrings` disabled.** No change: configuration with stated reasons is a code-review matter (brief 6, "no suppression without a stated reason"), not the specification's.

## :design build: Home and room parts

**H1. Room tile: name in the clear part of the scrim; lights text has 46 dp.** Spec: components 4.4 new layout: disc at the top end; text block (name, then temperature and lights as lead and value) at the bottom, full width, under `Scrims.roomCardImage` anchored to its top; one fixed height per font scale (188 dp at 1.0, 272 at 2.0) so the grid needs no measuring; `Sizes.roomTileHeight` withdrawn. Code (b).

**H2. Room card at f 2.0 on 360 dp: 128 dp column, names break mid-word.** Spec: components 4.1: from `TextStyles.scaleOneColumn` the disc moves to the top end and the info column takes the full width; the meta line follows lead and value; foundations 2.3: words break only with a hyphen (`Hyphens.Auto`). Code (b), and (a) for the text styles.

**H3. Room transition stills need `:app`'s `RoomTransitionState`.** Spec: foundations 15: the stills are the `:app` specimen `roomTransition`; the catalog renders `roomTransitionParts`. Code (b) for the catalog entry; the specimen is the app-shell owner's.

**H4. `Motion.roomFallbackInset` carried two values.** Spec: foundations 12.2 and 12.4.2 adopt `Motion.roomFallbackInset` (0.04 of width at the sides, of height at top and bottom) and `Motion.roomFallbackFade` (0 → 0.3, smoothstep). Code: none.

**H5. `room_card_description` without temperature and lights.** Spec: copy adds `room_card_description_name_only` ("More. Opens the room."); components 4.1 uses it. Code (b).

**H6. One-line notices cut "as of 18:32".** Spec: components 5.5: the time is a value under the lead-and-value rule; the slot and top bar grow by a line; copy splits `connection_notice_unreachable`/`_offline` and adds `connection_notice_as_of`. Code (b).

**H7. Weather condition text and icon come from `:app`.** Spec: components 6.1 and 0.6 make this the rule (`WeatherCondition` is `:ha-client`'s; `weather_*` keys live in `:app`). Code: none in `:design`.

**H8. `Scrims.roomTransition` is a function plus an alpha.** Spec: foundations 8.6 adopts `Scrims.roomTransitionAlpha` (0.72) and `Scrims.roomTransition(backdropTop, progress)`. Code: none.

**H9. `GroupHeading` needs the grip and field from outside; edit TalkBack actions missing.** Spec: components 4.7 gives the API: the component owns its `Field` and applies `Modifier.groupGrip`; lambdas for rename, pick-up, move and drop, and Move up/down. Code (b).

**H10. `AllRoomsGrid` is a column of two-tile rows; two-dimensional Move needs a grid.** Spec: screens 2 and components 4.4: one `LazyVerticalGrid` with full-span level headings; equal tile heights make the rows line up. Code (b).

**H11. Glossary terms to add.** Spec (glossary): `ConnectionNotice`, `UpdateNotice`, `ProgressRamp`, `RoomLight`, `ForecastDay`, `HomeEmpty`/`RoomEmpty`, `LabelledState` (catalog-internal). The two `Notice` overloads become `Notice(connection)` and `UpdateNotice(…)` (components 5.5), one name per concept. Code (b).

## :design build: sheets, edit mode and form pieces

**S1. `Move.kt` not built; nobody owns it.** Spec: components 0.3.3 gives Move's API and names its owner: the owner of `:design`'s Home and room parts, who builds it with the containers it moves (card grids, `RoomRow`, `AllRoomsGrid`), using the edit part's `editAppearance`, `DropSlot` and `groupGrip`. Code (b).

**S2. No component for the proposal's room block, Connect's first-load steps, the cleartext line.** Spec: components 8.20 `ProposedRoomRow`, 8.21 `FirstLoadStep`, 8.22 `CleartextLine`; screens 6, 7.3, 7.5 and 8 use them; copy adds `connect_step_done_description`; glossary rows. Code (b).

**S3. New public names not in the glossary.** Spec (glossary): accepted `IncludedLight`, `HoldCommand`, `ClimateMode` (new row, distinct from climate activity), `AutomaticImage` (card image row), `AddCardResult`, `DropSlot`, `Modifier.editAppearance`; renamed `BackdropOrigin.Automatic` → `Generated` (glossary: generated backdrop; "Automatic" is copy) and `editAppearance`'s `isLifted` → `isPickedUp` (the glossary forbids "lift" for picking up in code). Code (b).

**S4. 200 % on a small phone: fixed widths break words.** Spec: components 0.7 states the reflow rule from f 1.5 (pairs and step tiles stack; mode tiles two per row; swatch, accent and backdrop rows wrap with columns widened to the longest word; end buttons go under the text; the edit bar two per row; cover buttons under the slab; a slab drops its name); foundations 2.3 adds hyphenation as the last resort. It differs from the build's reading for mode tiles, the edit bar and the cover sheet. Code (b).

**S5. Cover slab value "on the band: `onSurface`" unreadable in dark.** Spec: components 8.2 uses `onLit` everywhere; foundations 9.1 guarantees it on `coverBand` (C7). Code: none (the build already uses `onLit`).

**S6. Buttons use half their height as radius instead of `Radii.full`.** Spec: the deviation is right (a wrapped button would round over its text). Foundations 4 adds `Radii.button` (24) and `Radii.buttonLarge` (32); components 2.1 and 2.2 use them; `Radii.full` no longer names buttons. Code (a) adds the tokens, (b) uses them.

**S7. `StatusSheet` is a normal sheet, not full height.** Spec: components 7.11 and 7.2: always a `Sheet` that scrolls inside; `FullHeightSheet` is Add card and crop only. Code: none.

**S8. Update row phase text and backdrop tile names not cut at 2 lines.** Spec: components 5.6 and 8.12: neither is cut (fixed copy; the row grows). Code: none.

**S9. Minimal readings: picker icon and chevrons, cover sheet error, swatch TalkBack, no icon on Turn off and weather Hide/Show.** Spec: adopted for the picker (7.19, 8.11 leading icon, no chevron when a tap chooses), the cover sheet error (7.6: `ErrorLine` `card_error` for `Timing.errorDwell` with `Haptics.error`), swatch TalkBack name only (8.3) and Turn off without icon (7.7). Changed for the weather sheet: Hide/Show carry `icon_hide`/`icon_show` like the card sheet (7.20). Code (b).

**S10. "9 changes in Home and 0 rooms".** Spec: components 7.17 and copy: three forms (`edit_reset_everything_summary`, `_home`, `_rooms`) and "No changes". Code (b).

**S11. Shadows do not show in Robolectric renders.** No change: a renderer limit; `Elevations.dragLift` is checked on the phone (components 9 names it).

**S12. Sheet modal behaviour cannot be rendered.** Spec: components 9 states that sheets render as their panel in place (`SheetFrame`) and that rise, dismissal and focus are checked in the emulator run. Code: none.

**S13. Feature code must not redefine `:design`'s string keys.** Spec: components 0.6 makes it a rule (one module per key, checked by the phase-end sweep). Code: none in `:design`.

## Also decided in this round

- **Font-scale coverage** (task): the catalog renders f 1.0, 1.3 and 2.0, `StatusLine` also 1.15 (components 9). 1.3 is the largest platform step below the one-column threshold, so the widest text two-column layouts must hold; 2.0 is the brief's 200 %; 1.5 has the same layout as 2.0 with smaller text and is bounded by it.
- **Owner of Move**: S1. **Missing components**: S2.
- **Glossary rows** for the builds' public names: P1, H11, S3, C1, C15, plus `TextScrim`, `LeadAndValue`, `GenericCard`, `CleartextLine`, `FirstLoadStep`, `ProposedRoomRow`.
- `spec/README.md` lists what a critic should look at first in round 0.
