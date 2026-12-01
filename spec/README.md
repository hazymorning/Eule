# Design specification

Status: pass 2 with the round-0 and round-1 revisions, 2026-12-01. Base: direction E ("Lamplight") with the parts from A and B named in `evidence/design/jury-verdict.md`. Binding: brief sections 3 to 5, the glossary, the jury verdict, and the recorded decisions below. Ready for critique round 2.

| File | Holds |
|---|---|
| `foundations.md` | Token objects and value types (1), type and the bold-text rule (2), spacing (3), radii (4), strokes (5), icons (6), elevation (7), backdrop images, soft layer, washes and scrims (8), colour roles and the palette algorithm with every parameter, light and dark (9), number formats (10), touch targets, sizes, opacity and counts (11), every transition with its "Remove animations" variant and the room transition in full (12), haptics per interaction (13), window (14), catalog backdrops (15) |
| `components.md` | States and timings (0.1, 0.2); gestures: brightness, hold, edit-mode entry, moving, TalkBack (0.3); every component's anatomy, measurements per size, every state, text styles and roles, truncation, TalkBack; the catalog (9) |
| `screens.md` | Every screen and sheet, its layout, scroll and snap, groups, favourites, the room proposal, edit mode, Settings and the update, and every screen state |
| `copy.md` | Every user-facing string, English and German, with its key |

## How to read it
- Every value is a token. A token is written in code font as `Object.name` (for example `Spacing.screenMargin`, `TextStyles.strong`, `Motion.sheet`). The Kotlin objects live in `:design`, package `io.github.hazymorning.zuhause.design`. Components and input modifiers live in `….design.component`, palette code in `….design.palette`, the catalog in `design/src/debug`, package `….design.catalog`.
- dp means density-independent pixels. Text sizes are given in sp and scaled by the rule in foundations 2.4, not by the platform.
- "W" is the window width in dp. "Margin" is `Spacing.screenMargin`.
- Where this text says "must", the catalog shows it and a critic can check it on a render.
- Behaviour of self-setup (which rooms, groups, cards and favourites exist, and their order) is `decisions/layout-heuristics.md`; this specification governs how it is presented.

## Decisions integrated in pass 2

| Decision | Where |
|---|---|
| `decisions/palette.md` | foundations 8 (prepare step, soft layer, washes and their per-image solve, the room top, scrims), 9.2–9.4 (relaxed requirements), 9.6 (algorithm), 9.7 (tests), 15 |
| `decisions/room-transition.md` | foundations 12.2 (tokens), 12.4 (the room transition), 13 (`Haptics.roomOpen`); components 4.6 (room-light bar parameters) |
| `decisions/brightness-and-edit-mode.md` | components 0.3 (gestures), 3.13, 3.15, 4.x, 7.13, 7.15, 7.17, 8.14, 8.19; foundations 12, 13; screens 5 |
| `decisions/layout-heuristics.md` | screens 1.3 (status line counts), 1.4 (favourites), 1.6 (room order), 3.2 (groups), 5.4 (Add card), 8 (room proposal); components 7.4 (included lights), 7.11, 7.18 |
| `decisions/update-mechanism.md` | screens 6 and 9; components 5.5 (update notice), 5.6 (update row in Settings); copy `update_*` |
| `decisions/architecture-and-state.md` | `Timing.noticeDelay` (1 s) and the Starting notice (components 5.5) |

## Round 0 (before critique round 1)
The 63 issues the builders reported (`evidence/design/critique/known-issues.md`) are closed in `evidence/design/critique/round-0.md`, one entry each with its decision. Every changed place is marked "round 0". A critic should look first at:
- `TextScrim` (foundations 1.1, 8.6): the room card, room tile and camera scrims are anchored to the text they protect, not to the card's height.
- The lead-and-value rule (components 0.4) and the reflow at large font scale (components 0.7); words break only with a hyphen (foundations 2.3).
- The room tile's new layout and fixed height (components 4.4); the room card's disc at the top end from 1.5 (4.1; round 1: at every scale).
- Colour requirements restated where pass 2's could not hold: `surfacePressed`, `litDisabled`, `accentOnLitDisabled` (foundations 9.1, 9.3); everything on a cover band uses the lit content roles (9.1); `Scrims.nameVeilMax` 0.45.
- New components: `GenericCard` (3.16), `ProposedRoomRow`, `FirstLoadStep`, `CleartextLine` (8.20 to 8.22); Move's API and owner (0.3.3); where strings live (0.6).
- The catalog's fixed matrix of backdrops, themes, font scales (1.0, 1.3, 2.0) and phones (components 9); the room transition stills move to an `:app` specimen (foundations 15).

## Round 1
The 68 findings of critique round 1 are triaged in `evidence/design/critique/round-1.md`, one entry each, verbatim, with its decision. Every changed place is marked "round 1". A critic of round 2 should look first at:
- State values are never cut, and the lead-and-value rule's third case (components 0.4); the notice wraps (5.5); status parts cut only the name (5.2).
- Hyphenation only for a word longer than its line, with the home's language for names (foundations 2.3, components 1.1); reflow by need at every scale (components 0.7); the room card's disc at the top end at every scale (4.1).
- Colour: `outline` and `warning` hold on the washed soft layer (lever 2, foundations 9.6.6); `warning` on the room face; `lit` against `surfaceField` and `surfaceField` light at 0.885 (9.2, 9.6.4); the steeper violet chroma cap (9.6.2); sheet controls disabled by a lost connection use the disabled roles, not 0.38 alpha (components 8.4).
- Weather days from a fixed now width (components 6.2); icon choice, backdrop tiles and swatches sized for 360 dp (8.7, 8.12, 8.3); slab knob and cover slab value never cross content (8.1, 8.2).
- The room transition stills drawn whole in the `:design` catalog (foundations 15); the foundation pages and the photo backdrops named (15); the catalog's round-1 rules (components 9).
- The lead's two follow-ups from `state.md`: no command timer in `:design` (components 0.2) and the home-only connection notice (5.5).

## Changes from pass 1 a critic should look at first
- Two pass-1 requirements cannot be met in dark theme and are relaxed as the palette decision says: the hold track holds 3:1 against the fill of the card it is drawn on, with one pair of roles for a card held from `surface` and one for a card held from `lit` (foundations 9.2); `warningSurface` holds 3:1 against `lit` in light only, and hue carries it in dark (9.4).
- With "Remove animations" the room transition is a cut, not the jury's 150 ms cross-fade (foundations 12.4.7; the transition decision §9).
- Home has no update row; a ready update that needs the user shows as the update notice in the greeting slot (components 5.5).
- Groups follow `:layout`'s seven topics from seven cards; pass 1's nine groups and their merging are withdrawn (screens 3.2). Favourites are four slots (screens 1.4). Every status part opens the status sheet (screens 1.3).
- In edit mode, back in a room pops the room and keeps edit mode; Undo is always in the edit header; Reset applies at once (screens 5).
- `AppTheme` does not apply the bold-text weight adjustment: Compose already does (foundations 2.2). No ripple: `LocalIndication` is `PressIndication` and `LocalRippleConfiguration` is null (foundations 1.3).
- `Timing.reconnectingQuiet` (2 s) is renamed `Timing.noticeDelay` and set to 1 s, as the glossary and the architecture decision name it.

## Decisions taken here that the jury left open
Listed with reasons where they occur, marked **Decision**. From pass 1:
- Text style names avoid "title" and "label" (foundations 2.3).
- German uses U+00A0 before % and units (foundations 10).
- Card heights on the 4 dp grid: 112 and 224 dp.
- Large size only for Light, Climate, Media and Camera (components 3.1).
- Offline keeps the accent hue on lit cards at reduced emphasis (foundations 9.3).
- The status line shows at most three parts (screens 1.3).
- Garage doors and gates are hold surfaces (components 3.8).

From pass 2:
- Every transition outside the three decisions: duration, easing or spring, and the sheet's motion through Material's motion scheme (foundations 12.2, 12.3, 12.5).
- The accent and the theme change in one frame (foundations 12.5).
- Every status part opens the status sheet (screens 1.3).
- The group headings' names (screens 3.2).
