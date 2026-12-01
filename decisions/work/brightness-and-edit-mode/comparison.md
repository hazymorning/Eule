# Brightness and edit-mode interaction: comparison

Written 2026-12-01 by a fresh agent that proposed none of the options. Inputs: the three option files in this folder
and their evidence (`evidence/brightness-and-edit-mode/option-{1,2,3}/`), the brief (`instructions.md`,
`memory.md`), the jury verdict (`evidence/design/jury-verdict.md`), direction E's notes and renders
(`evidence/design/directions/e/direction.md`, `01-home-light`, `11-edit-home`, `11-edit-home-reset`,
`12-edit-room-card`, `17-lock-hold`).

**Favourite: a combination built on option 1's gesture grammar**, which is also direction E's grammar. It takes the
non-light cards' sideways guard, the edit sheet, snapshot undo stored with the changes and the stored form of a move
from option 2, and the command pacing, the lock's hold durations and its ring drawing from option 3. Section 6
specifies it. It departs from the jury's
direction in two named places only (section 7).

## 1. Criteria and weights

| # | Criterion | From | Weight |
|---|---|---|---|
| C1 | **Child-proof and safe**: one tile, one action; a scroll never becomes brightness; a drifting or fling-stopping tap does nothing surprising; nothing dangerous (the lock) behind a casual or mistaken touch | 3.1.3, 3.4 | 20 |
| C2 | **Fits the jury's direction E**: whole-surface brightness fill, whole-card lock hold, in-place edit mode where the whole card drags and a tap opens the card sheet, no overlay controls on cards, E's edit bars and reset sheet | jury verdict 1, 2.4, 4 | 15 |
| C3 | **Covers the brief literally**: brightness on the card, lock by hold only, "long press anywhere", every edit verb, undo, reset per room and overall, "one edit mode" | 3.2, 3.4, 3.1.4 | 15 |
| C4 | **Feedback and directness**: effect within 100 ms, haptics on switching, direct manipulation in edit mode, discoverability | 3.6, 5 | 10 |
| C5 | **Accessibility**: TalkBack on the main paths, a non-drag path for every drag, 48/64 dp targets, 200 % font | 4, 5 | 10 |
| C6 | **Engineering quality**: small surface, platform rules over own inventions, one pattern per concern, robust across Compose upgrades | 6 | 10 |
| C7 | **State correctness**: undo exact, persisted with the changes, survives process death; the stored form of a move reproduces what the user saw | 5, acceptance 6 | 10 |
| C8 | **Risk and cost**: how much is proven by prototype, how much is unproven, lines of code | 6, 8 | 10 |

Child-proofing carries the most weight because it is the brief's highest principle that this decision can break; jury
fit is next because a deviation from the chosen direction is a defect unless argued (brief section 4).

## 2. Are the options really different?

- **Brightness and lock: options 1 and 2 are not really different.** Both use a horizontal `draggable` across the
  whole card, relative to the card width, arbitrated against the page by Compose 1.13's 30° rule. Both make the whole
  lock card a hold surface on which a long press does not open edit mode. They differ only in mechanism (option 1: a
  custom slop-aware long press; option 2: stock `combinedClickable` plus a no-op draggable on every other card, and a
  `ViewConfiguration` override that turns the long press into the lock's hold) and in hold times (600/1,500 ms against
  1,000 ms).
- **Option 3 is the genuinely different third** for this half: a drawn 48 dp brightness lane instead of the whole
  card, 2-slop tap tolerance, and a 72 dp hold disc that keeps "long press anywhere" on the rest of the lock card. No
  further option needs developing here. Two other brightness alternatives were already tested or are excluded by the
  brief, and I record them so the set is complete:
  - *vertical drag on the card* (option 2's seed): measured to make the page unscrollable from a light card
    (`option-2/logs/seed-vertical-swipe-on-light.log`: page 0 px, brightness 50 → 100 %). Rejected on evidence.
  - *brightness only in the sheet, or by tap zones*: violates "brightness on the card" and "one tile, one action".
- **Edit mode: all three are really different.** Option 1 edits in place with selection, grip, size handle and a
  selection-dependent bar. Option 2 uses a per-target edit sheet plus a separate one-dimensional move list. Option 3
  uses a framed mode with handles on every card, a room list instead of the room row, and a persisted undo journal.

## 3. Fact checks on the claims that decide the outcome

Re-verified in this comparison, from the released sources jars downloaded fresh from Google Maven
(`https://dl.google.com/android/maven2/androidx/compose/foundation/foundation-android/1.13.0/foundation-android-1.13.0-sources.jar`,
1.13.0 is the newest stable in `maven-metadata.xml`; 1.14.0-alpha01 is the next):

| Claim (options) | Verdict | Source |
|---|---|---|
| A horizontal draggable yields to a waiting vertical parent unless the gesture is within 30° of horizontal (1, 2, 3) | **True.** The angle is `atan2(|y|, |x|)` of the accumulated delta at slop; the node consumes unless it is unaligned and a waiting parent is aligned | `gestures/Draggable.kt` 976–1033, 1471–1482 (`HorizontalAngleUpperBounds = 30`, a private constant) |
| The drag's slop is read from `LocalViewConfiguration` at the node (implied by 2's `HoldScope`, relevant to 3's 2-slop rule) | **True**, so a card-local `ViewConfiguration` can change a card's drag slop without touching the page's scroll | `Draggable.kt` 950–951, `DragGestureDetector.kt` 1161–1165 |
| Compose's long-press wait is not cancelled by movement inside the bounds (1, 3) | **True.** It cancels only on consumption, leaving the bounds, or deep press | `gestures/DragGestureDetector.kt` 1071–1114 (`awaitLongPressOrCancellation`) |
| `clickable`'s tap survives any movement inside the bounds, so a sideways swipe on a switch toggles it unless something consumes (2) | **True** | `Clickable.kt` 1342–1351 |
| `combinedClickable` reads the long-press timeout from `LocalViewConfiguration` at the down, so a local override lengthens it (2) | **True** | `Clickable.kt` 1225, 1265 |
| Pressed interactions are delayed by `TapIndicationDelay` inside a scrolling parent (1, 2) | **True** | `Clickable.kt` 2021–2023, 2146–2147 |
| A moving scroller starts dragging at once, so a tap that stops a fling does nothing else (1, 2) | **True** | `gestures/Scrollable.kt` 770–771 (`shouldScrollImmediately`) |
| Per-card "after X" anchors with last-wins storage do not reproduce the screen after a sequence of moves (2) | **True, reproduced.** Rerunning `option-2/undo_prototype.py` gives the same 1,496 of 15,245 drops (9.8 %) wrong; storing the whole order is never wrong; snapshot undo always restores | rerun output, 2026-12-01 |

Taken from the option files without re-checking, because all options agree on them and none decides between them:
Home Assistant's `brightness_pct` conversion and 0 → off, blocking `call_service`, lock states; AOSP's 400 ms
long-press default and 400/1,000/1,500 ms touch-and-hold choices; the 30 dp default back-gesture inset; the 200 dp cap
on gesture exclusion. The sources and lines are in each option's `sources.txt`.

One claim needs correcting: option 1 says moves are stored as `Move(card, room, group, after)`. By the rerun above that
form is wrong for about one drop in ten, so option 1 as written fails C7 on moves; the fix is option 2's whole-order
form, which layout-heuristics option 3 already uses (`Move(subject, into, order)`).

No new prototype was needed. The disputed points were settled by source and by rerunning an existing prototype.

## 4. Fit with the jury's direction

The jury picked E and ruled on exactly the parts this decision touches:

- **Brightness**: "brightness as fill width" on the whole card surface; E's notes: a horizontal drag after the 8 dp
  slop, fill follows the finger, commands throttled to one per 150 ms with a final one on release, works from off,
  light cards never in a sideways row, room cards carry only the switch (direction.md "Brightness"; e/01).
- **Lock**: "press and hold on the whole card for 1.2 s, three ticks, drain-back with reject haptic, long-press-edit
  conflict resolved" (verdict 1), with fix 12: the hold progress needs "its own form: ticks visible from touch-down and
  a distinct geometry or tone" so a lock never reads like a light.
- **Edit mode** (verdict 2.4 and fix 1): "a card carries no overlay control; the whole card is the drag target, and a
  tap opens the card sheet; a hidden card stays as E's dashed ghost, and its sheet offers Show." The card sheet holds
  Name, Icon, Image, Size, Pin, Room, Hide, Reset card, applied live with undo (verdict 1, fixes 4, 5, 18). Bars:
  Home "Add card · Backdrop · Reset · Settings", Room "Add card · New group · Backdrop · Reset room", "New room" beside
  the Rooms label, "Done" as the main action. Reset sheet with change counts, undoable right after (e/11-edit-home-reset).

| | Option 1 | Option 2 | Option 3 |
|---|---|---|---|
| Brightness | matches E | matches E | **departs**: a drawn lane on the lower 48 dp, not the whole-surface fill; small cards ≥ 112 dp against E's 104 |
| Lock | matches E's whole-card hold; progress is the same fill as brightness (the jury's fix 12 still applies) | matches; fill starts about 100 ms late | **departs**: a 72 dp disc; its ring is, however, the distinct form fix 12 asks for |
| Tap in edit mode | **departs**: selects; size handle and grip appear on the card | matches: opens the edit sheet | **departs**: hide and resize handles on every card, the badges the jury removed |
| Move | matches: whole card drags in place | **departs**: a separate one-dimensional move list | matches for cards; **departs** for rooms (the row becomes a list) |
| Bars, reset | bar content changes with the selection; overall reset behind a dialog | Undo · Move · Done; both resets confirm in the sheet | close to E (edit bar on top, tools at the bottom, reset sheet with counts, no dialog) |

## 5. Scores

1 = poor, 5 = best among realistic designs. Weighted total out of 100 (sum of weight × score / 5).

| Criterion (weight) | Option 1 | Option 2 | Option 3 |
|---|---|---|---|
| C1 Child-proof (20) | **4.** Scroll never becomes brightness (30°, angle sweep logged); fling-stopping tap inert; unlock needs 1.5 s with progress from touch-down; tap on lock only explains. Against: a slow sideways slide on a switch card still toggles on release (its own weakness 4); a long press meant to edit a lock runs the unlock hold | **3.5.** Same brightness safety; its no-op draggable stops sideways swipes from toggling (measured). Against: unlock and lock both 1 s, the shortest; the same edit-versus-unlock risk | **4.5.** Brightness only from a drawn lane, so most stray strokes change nothing; 2-slop tap tolerance (found by its own run 2); edit mode still opens on most of a lock card. Against: "rest, then slide" opens edit mode and picks the card up (also true of 1) |
| C2 Jury fit (15) | **4.** Brightness and lock as E; edit tap-to-select, grip and size handle depart from 2.4 | **3.** Brightness, lock and edit sheet as E; move list departs from "the whole card is the drag target" | **1.5.** Lane, disc, handles and the room list all depart |
| C3 Brief coverage (15) | **4.** Every verb, each with a tap path; one app-wide edit mode; lock card is the one exception to "anywhere" | **3.5.** Every verb, but edit mode is per screen (a weaker "one edit mode"), and moving to another room is only a picker | **5.** Every verb; "anywhere" holds on the whole lock card except the disc; long press also works in sheets |
| C4 Feedback, directness (10) | **4.** Fill moves with the finger, no recomposition (logged 0 card recompositions); in-place 2-D move; brightness undiscoverable until tried (E's first-start hint covers it) | **3.** Same brightness; move list shows rows, not the layout; the sheet hides the card being edited | **4.5.** Visible lane, self-explaining disc, in-place move |
| C5 Accessibility (10) | **4.** Card as range with click; long-press "Edit"; custom actions for move and size; lock unlock as custom action | **4.** Same, measured on the node; move list rows with up/down | **4.5.** Two nodes per light card (switch, 5 % seek bar); same custom actions |
| C6 Engineering (10) | **4.** About 230 lines of pointer code, each a documented platform pattern; relies on the private 30° constant | **5.** Stock modifiers, one 12-line detector; relies on the same constant | **2.5.** A custom arbiter with a pointer-ownership object; every new control on a card must be checked against its rules |
| C7 State correctness (10) | **3.** Snapshot undo is exact, but in a separate file from the changes (not atomic); per-card anchors wrong in 9.8 % of drops (section 3) | **4.5.** Snapshots in the same file as the changes; whole-order moves, proven; the file can reach about 620 KiB | **4.5.** Exact journal, atomic with the changes, survives Done and restart, 0 mismatches in 39,498 undos; still depends on the layout decision's move form |
| C8 Risk, cost (10) | **3.** About 2,000 lines; 18 scenarios prototyped; mixed-size 2-D reorder not prototyped | **4.5.** About 1,230 lines; 14 scenarios plus the Python model; the move list follows an official demo | **2.5.** About 2,800 lines; 31 scenarios; mixed-size reorder and the room list not prototyped |
| **Weighted total** | **76** | **75.5** | **74.5** |

The totals are within two points. No option wins on its own: option 3 is best on the brief's principles but is
almost a different design from the one the jury chose; option 2 is the cheapest and most correct in storage but
abandons in-place moving; option 1 is the jury's grammar but carries two defects (anchor storage, sideways toggle) and
two departures (select-and-handles). Each weakness has a cure in another option, so a combination is justified.

## 6. Favourite: the combination

Scored on the same criteria: C1 4.5, C2 5, C3 4.5, C4 4, C5 4, C6 4, C7 4.5, C8 3.5, **weighted 86.5**. The fresh
agent who argues against it should attack C1 (the lock and "rest, then slide") and C8 (the 2-D move).

### 6.1 Outside edit mode (gesture grammar: option 1, which is E's)

| Surface | Tap | Sideways (≤ 30°) | Steeper | Still for the long-press time |
|---|---|---|---|---|
| Dimmable light card | toggles | brightness, relative to the card width, whole surface (option 1 §2.2) | page scrolls | edit mode opens; the card is picked up and the same touch moves it (option 1 §2.3) |
| Every other card except the lock | its one action | **swallowed by a no-op horizontal draggable** (option 2 §1.3, measured: no toggle) | page scrolls | as above |
| Lock card | "Hold to unlock" hint, one tick, no command | swallowed | page scrolls; hold cancelled | **the hold runs** from touch-down; no edit mode on this surface |
| Room card, its room-light switch | opens the room / toggles the room light | slides the room row | page scrolls | edit mode |
| Room-light bar at the top of a room | toggles all | brightness of the room's lights (E) | page scrolls | edit mode |
| Header, status line, weather, gaps, backdrop | as their tap, or nothing | nothing | page scrolls | edit mode (root detector, option 1 §2.3) |
| Details handle (48 dp hit area, jury fix 3) | opens the sheet | brightness (its parent's drag) | scrolls | edit mode |

- **Long press** uses option 1's `awaitLongPressWithinSlop` (Compose's wait plus the View `GestureDetector` slop
  rule), because it must continue into a move, which `combinedClickable` cannot. Sheets are not "anywhere": their own
  controls (E's 96 dp brightness slab) need still touches, so a long press inside a sheet does nothing (unlike option 3).
- **Brightness commands**: one in flight per control and at least 150 ms apart (E's number, option 3 §3.3), newest
  value wins, final value on release; 0 % is never sent mid-drag, release at 0 sends `turn_off` (option 1 §2.2).
  The fill reads the value in the draw phase only.
- **Slop**: the platform touch slop (E: 8 dp). Option 3's 2-slop tap tolerance is kept as a tunable for the phone
  check: section 3 shows it is one card-local `ViewConfiguration` away. It is not adopted now, because the platform
  defines slop as the distance "a touch can wander before we think the user is scrolling" and E fixes 8 dp.
- **Haptics**: E's list (toggle; brightness tick every 10 % and at 0 and 100 %; lock ticks at 25/50/75 %, confirm,
  reject; long press on entering edit mode; pick-up and drop).
- **Upgrade check**: the 30° bound is a private constant. The angle sweep from option 1 or 2 is rerun on every
  Compose upgrade.

### 6.2 The lock (E's whole-card hold, jury fix 12, option 3's durations)

- The whole lock card is the hold surface (E, jury). A tap explains. A long press there does not open edit mode; edit
  mode for it comes from a long press anywhere else, from TalkBack's long-press action "Edit", or once edit mode is
  open, where the hold is off and the card behaves like any card (option 1 §2.4).
- Durations: unlock 1.2 s (E), lock 0.8 s (option 3; locking is the safe direction), both scaled by the user's
  touch-and-hold setting, `× clamp(longPressTimeout / 400 ms, 1, 2.5)` (option 3 §3.4). The scaling is a reading of
  what that setting asks for, recorded as such.
- Progress has its own form, as fix 12 requires: a ring with three ticks around the lock icon, drawn at touch-down, in
  the lock's own tone, never the brightness fill. This takes option 3's ring as a drawing, not its disc as a target.
- A lock with `code_format` opens its sheet at completion; jammed shows as error (A's state, jury).
- TalkBack: double-tap explains; "Unlock"/"Lock" as a custom action in the actions menu (option 1 §2.8).

### 6.3 Edit mode (E's in-place mode, option 2's sheet, option 1's move)

- **One app-wide edit mode** (`isEditing`, saved with the back stack; options 1 and 3). The header becomes "Edit
  Home" or "Edit <room>" with **Undo** and **Done**; E did not draw an undo control (jury section 5), and the header
  is where it is always visible. E's bottom bars as ruled. The first-start hint stays; the line "Drag to move…" goes
  (jury fix 2).
- **Cards**: no overlay control (jury 2.4). A tap opens the card's edit sheet (option 2 §2.3 is the mechanism, E's
  card sheet the content: Name, Icon, Image, Size as three card-shaped choices, Pin, Room, Hide, Reset card), applied
  live. A still touch picks the card up; neighbours slide aside (`animateItem`), a dashed slot shows the target, the
  page auto-scrolls near its edges (option 1 §2.6). Hidden cards stay as dashed ghosts; their sheet offers Show.
- **Groups**: the group title is a drag target by the same still touch, and a tap opens rename and hide. No grip.
- **Rooms**: in the room row, a still touch picks a room card up and a hold at the row's edge turns to the next card
  (option 1). The All rooms grid offers the same move in two dimensions, which is the comfortable way for many rooms.
  "New room" beside the Rooms label; the room title becomes a rename field (E).
- **Add card**: search over every control, as all three options and E specify.
- **Backdrop and accent**: E's backdrop sheet (Automatic, From Home Assistant, Choose image; accent app-wide).
- **Reset**: E's reset sheet ("Home" or "Everything", or "Reset room", with change counts). Choosing in the sheet is
  the confirmation; no further dialog; one undo step (options 2 and 3).
- **Non-drag paths** for every drag: custom actions "Move earlier", "Move later", size choices, Hide (all options).
- **Undo**: snapshots of the change list, at most 20, stored in `layout_changes.json` in the same atomic write as the
  changes (option 2 §2.5), cleared on Done. Undo across Done (option 3) is not taken: reset already returns everything
  to automatic, and E promises undo "right after".
- **Stored form of a move**: the whole order of the container as the user left it (option 2 §2.4, evidence in
  section 3). This is a requirement on the layout-heuristics decision.

### 6.4 Rules met, briefly

"Child-proof … nothing dangerous behind a casual tap": the lock needs a 0.8 or 1.2 s still hold with distinct progress;
taps explain; scrolls never dim; swipes never toggle; edit mode switches nothing and is undoable. "One edit mode … can
undo it": one app-wide mode, snapshot undo, reset per room and overall. "Light (tap toggles, brightness on the card,
colour and temperature in the sheet)": as 6.1, the sheet behind the 48 dp details handle. "lock (press and hold only)":
6.2. "A card shows its state with its whole surface": whole-card fill. "Edit mode, by long press anywhere …": every
verb in 6.3; the one exception is the lock card's surface, as the jury accepted. "favourites, switchable in place":
favourites are a grid with the same gestures. "rooms as large cards sliding sideways …": room cards carry no
brightness. "Every tap shows effect within 100 ms": local state first, drawn in the next frame. "switching gives
haptics": E's table. "touch targets": cards ≥ 64 dp, details handle 48 dp hit area. "TalkBack reads all main paths
sensibly": range plus click on the light card, actions for the lock and every edit verb.

## 7. Where the favourite departs from the jury's direction

1. **Group reordering has no grip.** E draws a grip on group titles (e/12-edit-room-card). The favourite makes the
   title itself the drag target, by the jury's own reasoning in 2.4 for cards: one drag grammar, no extra overlay
   control.
2. **Undo sits in the edit header.** E promises undo after a reset but draws no control for it. This fills a gap the
   jury lists in section 5 rather than overriding a ruling.

Everything else follows E and the jury's fixes 1, 2, 3, 5, 12 and 15.

## 8. Weak points of the favourite (for the agent who argues against it)

- **The lock surface is an exception to "long press anywhere".** Someone who long-presses the front door to edit it
  sees the ring at once and unlocks it after 1.2 s if they keep holding. Option 3's disc avoids that at the cost of
  the jury's whole-card hold and a smaller target.
- **"Rest, then slide"** (Hue's habit) opens edit mode and moves the card under the finger. It is harmless and
  undoable, but surprising. Removing the continuation would cost the launcher convention.
- **The 30° bound is a private Compose constant**; the angle sweep must be repeated on upgrades.
- **Brightness is invisible until tried**; E's first-start hint mentions press-and-hold only.
- **Mixed-size 2-D reorder and the room-row edge hold are unprototyped** in all three options. They are the largest
  build risk; option 2's move list is the fallback if the emulator run shows dropped frames or misplaced drops.
- **Edge drags**: with E's 20 dp margins, the outer 10 dp of the outer cards lie in the default 30 dp back-gesture zone.
  The relative drag works from anywhere else on the card; no exclusion rects are set.
- **Check on a real phone**: slop and tap drift (and the 2-slop tunable), the hold times, haptic strength, TalkBack's
  spoken output for a clickable range, edge drags with gesture navigation.
