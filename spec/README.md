# Design specification

Status: pass 1, 2026-12-01. Base: direction E ("Lamplight") with the parts from A and B named in `evidence/design/jury-verdict.md`. Binding: brief sections 3 to 5, the glossary, the jury verdict.

| File | Holds |
|---|---|
| `foundations.md` | Type, spacing, radii, strokes, icons, elevation, blur, scrims, touch targets, alpha values, colour roles, number formats, haptics, the token rules for code |
| `components.md` | Every component: anatomy, measurements per size, every state, text styles and roles, truncation, TalkBack |
| `screens.md` | Every screen and sheet, its layout, scroll and snap, and every screen state |
| `copy.md` | Every user-facing string, English and German, with its key |

## How to read it
- Every value is a token. A token is written in code font as `Object.name` (for example `Spacing.screenMargin`, `TextStyles.strong`, `Palette.surface`). The Kotlin objects live in `:design`, package `io.github.hazymorning.zuhause.design`. Components live in `….design.component`, palette code in `….design.palette`.
- dp means density-independent pixels. Text sizes are given in sp and scaled by the rule in foundations 2.4, not by the platform.
- "W" is the window width in dp. "Margin" is `Spacing.screenMargin`.
- Where this text says "must", the catalog shows it and a critic can check it on a render.

## Deferred to pass 2
Three areas wait for shaping decisions. Each has a placeholder that names what pass 2 adds:
1. Palette algorithm and its numeric parameters: `decisions/palette.md` (foundations 9.6).
2. Motion and transitions: `decisions/room-transition.md` (foundations 12).
3. Gesture model of brightness, lock hold and edit-mode entry: `decisions/brightness-and-edit-mode.md` (components 0.3).

Everything else is final for critique round 1.

## Decisions taken here that the jury left open
Listed with reasons in each file where they occur, marked **Decision**. A summary of the ones a critic should look at first:
- Text style names avoid "title" and "label", which the glossary forbids as names for the Name concept (foundations 2.3).
- German uses U+00A0 (no-break space) before % and units, not U+202F, because Figtree has no U+202F glyph (foundations 10).
- Card heights moved to the 4 dp grid: small and wide 112 dp, large 224 dp (E had 104 and 220, with 14 dp padding off the grid).
- Large size only for Light, Climate, Media and Camera (components 3.1).
- Offline ("disabled") keeps the accent hue on lit cards at reduced emphasis (foundations 9.3).
- Settings is reached from the Edit Home bar, from the update row on Home, and from the error screen (screens 6 and 11.4).
- The status line shows at most three parts, the last overflowing into "And N more" (screens 1.3).
