# Jury verdict: design direction for Zuhause

Chair's ruling after reading the three jurors' verdicts and checking every disputed point against the renders in `evidence/design/directions/{a..e}/*.png`. Binding reference: brief sections 3 to 5. Render paths below are relative to `evidence/design/directions/`.

## 1. Pick

**Direction E is the base. Five named parts come in from A and B, listed below. Nothing comes from C or D.**

| Part of the specification | Source | Renders it is taken from |
|---|---|---|
| Home: greeting, two-line tappable status with chevrons and German aggregation ("Terrassentür und 1 Fenster offen"), favourites, weather card, room carousel with the next card showing, "All rooms" | E | e/01, e/02, e/03, e/04 |
| All rooms grid by floor | E | e/05 |
| Room: title, room-light bar (brightness fill), calm groups | E | e/06, e/06-room-light-full, e/07 |
| Card set: anatomy, sizes (small 1×1, wide 2×1, large 2×2), the 12-type × 8-state matrix, light and dark | E | e/08-cards-sizes-*, e/08-cards-states-* |
| Detail sheets: light, climate, cover, media | E (climate controls redrawn, see 3.6) | e/09, e/10-sheets-* |
| Edit mode: Edit Home and Edit Room bars, New room, New group, group rename, backdrop sheet (Automatic / From Home Assistant / Choose image), app-wide accent picker, reset sheet with change counts and undo | E | e/11-edit-home*, e/12-edit-room*, e/13 |
| States: reconnecting, offline, failed command, unavailable, empty room, first-start hint | E | e/15-states-* |
| Lock: press and hold on the whole card for 1.2 s, three ticks, drain-back with reject haptic, long-press-edit conflict resolved | E (progress drawing changed, see 3.12) | e/17 |
| 200 % font, one column | E (fixes in 3.13) | e/16 |
| **Card editor rows**: Name, Icon and Image, each with its "Automatic: …" value; Image = Choose photo / Automatic | **A**, merged into E's card sheet (e/12-edit-room-card), which keeps Size, Pin, Room, Hide and Reset card. Changes apply live with undo. A's Cancel/Save buttons are dropped. | a/12-edit-card-name-icon-image |
| **Unavailable reason sheet**: a tap on an unreachable card opens one sheet with the reason in plain German ("Meist hilft eine neue Batterie oder ein kürzerer Funkweg") and one button | **A** | a/15-states, panel 4 |
| **Leak/smoke status card** in the fixed warning colour, and the lock **"Jammed"** error state | **A** | a/08-cards-small-light (rows Leak, smoke and Lock) |
| **Room transition parameters and the image case** | **B** | b/14-transition (see the motion row) |
| **Connect screen structure**: "Found on this network" shows the server by name, then one primary Connect button and "Enter an address" | **B**, re-skinned in E's tokens and accent | b/15-states-first-start |

**Colour treatment: E.** Every room gets a generated tone at low chroma: about 0.031–0.034 OKLCH C, measured on e/01 and e/05. The hue stays constant and the tone ramps gently on the diagonal (OKLCH L 0.846 → 0.799 across the Living Room card in e/01). Surfaces and neutrals shift per room. There is one accent ("Lamp" amber by default), used in three roles:
- the brightness fill on light cards and the room-light bar;
- the pale "lit" container for every other active state;
- the deep tone of the primary button ("Done", "Add card").

Error red is fixed. The user picks the accent once for the whole app (e/11-edit-home-backdrop).

**Type: E's family and scale** as rendered. **Icon family: E's** outline set at one stroke weight. A's image-row glyphs and B's connect-screen glyphs are redrawn in E's family.

**Motion idea: E's, with B's numbers.**
- **What moves (E):** the room card's colour field becomes the full-screen backdrop, the name travels to the title, the round room-light button widens into the room-light bar, and the room's cards rise 24 dp into place (e/14).
- **The spring and the image case (B):** one spring, damping ratio 0.9 and stiffness 200 (about 380 ms to rest), drives these together:
  - the bounds;
  - the corner radius, from E's room-card radius to 0;
  - the name's position and size, ending at E's room title style;
  - the palette mix in OKLCH;
  - the settling of the image, which becomes the backdrop sharp at the top and softens and tones below.
- **Touch response:** the card scales to 0.97 within 90 ms, with a light haptic tick. This matches E's own pressed rule of 97 %.
- **Behind and after:** Home recedes to 98 % and dims. The room's controls fade in over the last 45 % of the progress.
- **Rules:** the motion can be caught at any frame, input is never blocked, and the back gesture runs the same progress in reverse under the finger. With "Remove animations" the room cross-fades in 150 ms (b/14).

B's translucent cards in that storyboard are **not** taken. E's opaque cards are kept.

## 2. Where the jurors disagreed, and the ruling

1. **Base: A (juror 1) or E (jurors 2 and 3).** The ruling is E. In the renders, A's faults are systemic and E's are local:
   - **A's systemic faults:**
     - a/06 and a/07 turn a room into a wall of solid brass (Ceiling, the media card and TV), so the accent stops marking anything.
     - a/04 lists every open window as its own underlined line ("Fenster WZ rechts offen"). This grows without limit, and the same screen drops "Alle Räume" even though it has more rooms than a/01.
     - a/01 to a/04 style the status lines as underlined web links.
     - a/01: Kitchen Ceiling lacks the details button its neighbour has.
     - A's transition (a/14) grows the card into a header band, not into a full-screen backdrop.
   - **E's faults** are narrow (section 3). The parts where A is better are the card-image row, the unavailable copy, leak and Jammed. Each is a single component that fits into E's sheets and matrix without a seam, so they come in as parts.
2. **Motion numbers: B (juror 2) or A (juror 3).** The ruling is B. Two reasons:
   - B's geometry is E's geometry: card to full screen, radius to 0, image to backdrop. A's numbers (corners 28 → 18, Home receding to 0.94) belong to A's header-band room, which E does not have.
   - Taking the whole transition from one source avoids mixing two springs.

   The reduced-motion cross-fade therefore is B's 150 ms, not A's 120 ms.
3. **C's tonal-ramp backdrop (juror 3).** Rejected on measurement:
   - E's room cards already have a same-hue two-stop ramp (L 0.846 → 0.799 at h 105° constant, e/01).
   - C's ramps drift in hue (c/05 Dining Room from h 54° to h 20°), drift towards lilac and blue (c/05 Bedroom, Hallway), and come with glow halos (c/01, c/05).

   The specification turns E's existing ramp into named tokens. It does not import C's.
4. **Edit-mode badges: thin them (juror 2) or replace them (juror 3).** Replace them. E's card sheet (e/12-edit-room-card) already holds Size, Pin and Hide, so the three badges per card are redundant. In edit mode:
   - a card carries no overlay control;
   - the whole card is the drag target, and a tap opens the card sheet;
   - a hidden card stays as E's dashed ghost, and its sheet offers Show.
5. **Juror 2's "A has no Settings entry".** Correct for A. E puts Settings in the Edit Home bar (e/11-edit-home), which settles where it lives inside edit mode. That it is reachable only through a long press stays open (section 4).

## 3. Why E fits the brief

- **Usable at once (3.1.1, 3.3).** E 04 shows that a grown, untidy instance still reads well:
  - the header aggregates in German;
  - long manufacturer names wrap cleanly ("TRADFRI bulb E27 WS opal 980lm", e/15-states-unavailable);
  - favourites drop the room prefix and move the room to the second line ("Lichter / Wohnzimmer · 55 %").

  The first start finishes at once, with one dismissible hint about press-and-hold (e/15-states-first-start).
- **Reduced (3.1.2).** Home holds exactly the brief's five blocks and nothing else (e/01). The room shows the title, the room-light bar and the groups (e/06-room-light-full).
- **Child-proof (3.1.3, 3.4).**
  - Every card shows its state with its whole surface: brightness as fill width, the blind position as a band, and every other active state as the lit container (e/08-cards-states-light).
  - The lock needs a 1.2 s hold on the whole card. A tap only explains, and releasing early drains the fill and sends nothing (e/17).
  - The error state returns to the real state and says so ("Light didn't respond", e/15-states-error).
- **Flexible on demand (3.1.4, 3.2).** E's edit mode is the only one that shows all of these:
  - move, resize, hide, rename (card, group, room) and pin;
  - New room and New group;
  - room backdrop from Home Assistant, a photo, or Automatic;
  - one app-wide accent;
  - search over all 175 controls, including those not shown automatically;
  - reset per card, per room, for Home and for everything, with change counts and "You can undo a reset right after it" (e/11-edit-home-reset, e/12-edit-room-backdrop, e/13).

  A's image row closes the one gap ("change icon and image").
- **No-image case designed first (3.5).** E's generated rooms are calm and finished in light and dark (e/01, e/02, e/05). The off cards stay opaque over a photo (e/03: uniform card pixels, no show-through). Over a photo, the room card is sharp with a bottom scrim (e/03), and the room top is sharp and fades to the surface (e/07).
- **One accent (3.5).** One hue family carries brightness, lit state and the primary button. Warnings are a fixed red. No second active colour appears anywhere in E. C uses mint and D uses marigold for the same jobs.
- **Quality bar (5).**
  - E has the most complete state matrix of the five, in light and dark.
  - Connection loss keeps the screen and adds one line (e/15-states-reconnecting, e/15-states-offline).
  - 200 % font drops to one column.
  - The German reads as German.
  - None of these appear: glass, gradients beyond the same-hue ramp, illustration, emoji, condensed type.

## 4. Brief violations in the chosen material that the specification must fix

| # | Where | Violation (brief clause) | Required fix |
|---|---|---|---|
| 1 | e/11-edit-home, e/12-edit-room | Three badges per card (hide, pin, resize) of about 30 dp, under the 48 dp minimum. They overlap neighbouring cards, and the Front Door Lock hide badge is clipped under the lifted card (4: touch targets; 3.1.3) | Remove the badges as ruled in 2.4. In edit mode the whole card drags and a tap opens the sheet. |
| 2 | e/11-edit-home | The line "Drag to move. Tap a card to change it." (5: no explaining the obvious) | Delete it. Keep the one-time first-start hint (e/15-states-first-start), which explains something that is not obvious. |
| 3 | e/01, e/06, e/08 | Details (tune) buttons are about 36 dp visually with no larger hit area shown (4: 48 dp minimum) | Specify a 48 dp hit area for every secondary control, with the visual size as its own token. |
| 4 | e/12-edit-room-card | The card editor has an icon but no image (3.2: "change icon and image") | Add A's Image row and "Automatic: …" values (section 1). |
| 5 | e/12-edit-room-card, e/12-edit-room, e/10-sheets-climate | Stock Material controls: the "Pin to favourites" switch, the Small/Wide/Large and Heat/Auto/Off segmented bars, and the ± discs (5: no stock Material look) | Draw these in E's own language: a toggle row in the lit-container style, size as three card-shaped choices, and mode choices as large tiles. Each gets a named component and its states. |
| 6 | e/04, e/06, e/07, e/08 | Every scene uses the same artist-palette icon (Movie Night, Relax, Alles aus, Dinner differs only on Home). The metaphor is wrong and the scenes cannot be told apart (3.1.3: icon before text; 5) | Map the Home Assistant scene and script icon into E's family. Fall back to one neutral scene glyph, not a palette. |
| 7 | e/14-transition | No spring parameters ("Spring 44 %" only), no image case, no "Remove animations", no haptic, interruptibility not stated (3.6; 4: every transition with parameters and haptics) | Use B's specification as merged in section 1. |
| 8 | e/06, e/07, e/09, e/10 | "21.3° · 46%": the humidity is unlabelled (5: copy concrete) | Write "21.3° · 46 % humidity" / "21,3° · 46 % Luftfeuchte". A's room header (a/06) already does this. |
| 9 | e/08-cards-sizes-2-light, e/08-cards-states-light | The Motion card reads "Motion / Motion" (5: copy concrete) | State text "Detected" / "No motion" (German "Bewegung" / "Keine Bewegung"). A name that repeats the state is shown as the room name instead. |
| 10 | e/08-cards-states-dark | Dark disabled cards are light-grey slabs (measured rgb 156,156,150) brighter than both off (53,53,41) and on. The hierarchy is inverted (3.4; 5: every state designed, dark mode) | Show disabled as the last known state at reduced emphasis in its own role: never lighter than off in dark mode, and never more prominent than on. |
| 11 | e/15-states-offline, e/08-cards-states-light (disabled) | Offline turns the lit Ceiling neutral grey, so the last known on/off state can no longer be read from the surface (3.4: state with its whole surface; 3.7: the screen stays) | Dim the lit role, do not neutralise it. On/off must stay distinguishable at 3:1 while offline. |
| 12 | e/17, e/08-cards-states-light (lock, pressed) | The lock's hold progress is the same amber fill from the left as a light's brightness, so a child reads the lock like a light (3.1.3: nothing dangerous behind a casual tap) | Give the hold progress its own form: ticks visible from touch-down and a distinct geometry or tone. Its rest state must differ from a lit light card. |
| 13 | e/08-cards-states-light (cover, pressed) | A pressed lit cover deepens to the amber brightness-fill tone. Pressed then reads as "on" or as a brightness level (3.5: the accent marks active state only) | Pressed deepens within the card's current surface role and never reaches the accent fill tone. |
| 14 | e/16-home-font-200 | The chevrons do not scale. The two-line header takes about 40 % of the screen. At 200 % the light card moves its percentage into a large numeral that crosses the fill edge (5: 200 % holds) | Scale display styles nonlinearly, scale chevrons with their text, and specify card anatomy at 200 %. |
| 15 | e/08-cards-sizes-1-light, e/08-cards-sizes-2-light | Large cards add only empty space (switch, scene, door, motion, lock, generic). This is a size without a purpose (3.1.2: reduced) | Offer Large only for types where it shows more (light value, climate target, media art, camera still). It still has one action, and the allowed sizes per type are fixed in the specification. |
| 16 | e/15-states-offline | The status bar shows Wi-Fi while the note says "No network" (5: copy concrete and true) | Copy and icon must separate "no network" from "Home Assistant not reachable". |
| 17 | b/14-transition (imported part) | Frosted translucent room cards over the photo at 200 ms (5: no decorative glass) | Keep E's opaque cards fading in. Take only B's spring, image treatment and reduced-motion rule. |
| 18 | a/12-edit-card-name-icon-image (imported part) | A Cancel/Save modal adds a step that edit mode with undo does not need (3.1.4) | Apply changes live with undo, as E's sheets do. |
| 19 | b/15-states-first-start (imported part) | Green accent and B's surface style | Re-skin in E's tokens and the user's accent. Keep only the structure: server found by name, Connect, Enter an address. |

## 5. Still missing for a complete specification

None of the renders fixes the following. The specification must close each of them before critique round 1.

**Tokens (4)**
- **Palette algorithm, light and dark:**
  - quantisation method and colour count;
  - tonal steps and roles;
  - chroma cap (E renders about 0.03 C for room tones);
  - the diagonal ramp (E renders about ΔL 0.05 at constant hue);
  - per-room surface and neutral shift.
- **Contrast:** the computation against the rendered backdrop at its worst spot, including photo blur radius and scrim values. Blur must hold frame rate.
- **The six accent choices** (Lamp, Moss, Lagoon, Delft, Heather, Graphite; e/11-edit-home-backdrop): each mapped to fill, lit container, primary button and on-colours, in light and dark. Each must be checked at 3:1 against every generated room tone.
- **Dark-mode lit container:** its tone must be set. E's cream reads as a near-white slab at night (e/02, e/07).
- **Type:** the family name and licence, every text style (size, line height, weight, tracking), and the nonlinear scaling curve up to 200 %.
- **Dimensions and effects:**
  - spacing scale on 4 dp;
  - radii, strokes, icon sizes;
  - elevation, used only for the drag lift;
  - touch targets of 48 and 64 dp.

  E's sheet states 20 dp margins, 12 dp gaps and card sizes of 180 × 104, 372 × 104 and 372 × 220 dp on a 412 dp phone. These are the starting values.

**Components and states not drawn**
- **Wide and large state matrices.** Only small has all eight states.
- **Room card:** pressed, offline, unavailable, and error of the room-light button, each in generated and photo versions.
- **Room-light bar:** drag, pending and error.
- **Header:** the "All quiet" state, the aggregation rule beyond two items, and where each line leads.
- **Weather:** the unavailable state, and Home without a weather entity, with no gap.
- **Edit mode:**
  - drag ghost and drop target;
  - New room and New group flows;
  - the undo affordance after a reset. Only the promise is rendered.
- **Add card:** empty search result and 300 entities.
- **Status values:** the unknown state, smoke, and the binary-sensor variants.
- **Lock:** Jammed in E's style.

**Screens no direction delivers in E's form**
- **Settings** (connection, sign out, version, update) and how to reach it outside edit mode.
- **Update notice and download** (3.8).
- **Connecting and sign-in** (3.7):
  - discovery (B's structure);
  - address entry;
  - hand-off to Home Assistant's own sign-in;
  - the plain-http case;
  - the internal/external switch.
- **Self-setup** (3.3):
  - the skippable room-proposal screen when there are no areas;
  - the rules for the "More" room;
  - the very first start before any state exists. It must not be a spinner (5).

**Extremes (5)**
- One room and thirty, with the "All rooms" threshold of about six.
- Three entities and three hundred.
- 40-character names on every card, room card, header and sheet title: the line count and ellipsis rule.
- Small (360 dp) and large phones.
- A photo Home in dark mode.

**Layout and formats**
- How much of the next room card shows, and the snap and scroll behaviour.
- Group order in a room.
- Number and unit formats per locale: decimal comma, narrow no-break space before %, and temperature decimals. E shows 5° for weather but 21.3° for rooms.

**Motion and haptics (3.6, 4)**
- Duration or spring parameters for every other transition:
  - sheet open and close;
  - edit mode entry and exit;
  - reorder;
  - reset and undo;
  - state fill change;
  - the pending ring.
- The "Remove animations" variant of each.
- A haptic per interaction: toggle, brightness detents, lock ticks, lock confirm and reject, edit-mode entry, drag pick-up and drop.
- The long-press timing for edit mode against the 1.2 s lock hold and the brightness drag.

**Accessibility (5)**
- TalkBack labels and custom actions per component: brightness steps, a non-gesture alternative to the lock hold, and edit actions for move, resize and hide.
- Focus order on Home and Room.

**Catalog (4)**
- Backdrop variants for the debug catalog: a set of generated room tones and photo backdrops, in light and dark.
