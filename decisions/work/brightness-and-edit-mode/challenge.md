# Brightness and edit-mode interaction: challenge to the favourite

Written 2026-12-01 by a fresh agent that wrote none of the options and none of the comparison. The favourite is the
combination in `comparison.md` section 6. That is option 1's gesture grammar (direction E's grammar), plus option 2's
sideways guard, edit sheet, snapshot undo and whole-order move, plus option 3's command pacing, hold times and ring.
Inputs: the brief (`instructions.md`, `memory.md`), the three options and their evidence, the comparison, the jury
verdict, and E's `direction.md` and renders (`11-edit-home*`, `12-edit-room*`, `15-states-first-start`,
`17-lock-hold`). The two Python prototypes are in the appendix, so this file alone reproduces them. Sources are in
section 5.

## 0. Verdict

The favourite's direction is right. It keeps E's whole-surface brightness, the whole-card lock hold and in-place edit
mode, and every factual claim it rests on held up when I re-checked it. **It must not be adopted as written.**
Combining three options created two defects that none of the options had, and it carried over one that all of them
share:

1. **F1, defect.** With TalkBack, the lock card says "Double-tap and hold to edit", and doing that unlocks the door.
2. **F4, defect from combining.** The favourite took option 2's "undo is cleared on Done" but dropped option 2's
   reset confirmation, which option 2 itself says the clearing makes necessary. Reset, Everything, Done: three taps
   inside an edit mode that a resting finger can open, and every change is gone with no way back.
3. **F2 and F3, strains on "Child-proof".** The only instruction the app ever shows ("Press and hold anywhere to
   change things") is, on a lock card, the unlock gesture. And a long press that carries straight on into a move
   turns the very common "touch, pause, scroll" into a stored card move. Neither Android source the grammar cites
   does that.

All four fixes are small and stay inside the jury's direction (section 3). Two more findings are hidden costs (F6,
F7), and one is a tuning error (F5). With the amendments, the favourite is still the best choice. Without them, by
the comparison's own weights, it loses its lead (section 4).

## 1. Findings

### F1. TalkBack offers "Double-tap and hold to edit" on the lock card, and that gesture unlocks the door. Severity: defect (brief: "nothing dangerous behind a casual tap", "TalkBack reads all main paths sensibly")

What the favourite says: "edit mode for it comes from … TalkBack's long-press action 'Edit'" (comparison 6.2), which is
option 1 §2.8: "Lock card: … long-press action 'Edit'". The prototype logs exactly that:
`option-1/logs/accessibility.log` line 7, `lock customActions=[Unlock] onLongClick=Edit`.

What TalkBack does with it (checked in source):

- **What it says.** TalkBack's `LongClickableHint` speaks `template_custom_hint_for_long_clickable_actions`,
  "%1$s and hold to %2$s", for a node whose long-click action has a label. On the lock card that is "Double-tap and
  hold to Edit" (`talkback/.../compositor/hint/LongClickableHint.java` lines 68–97;
  `res/values/strings_compositor.xml` line 371).
- **What the gesture does.** Double-tap-and-hold does **not** perform `ACTION_LONG_CLICK`. TalkBack hands it back
  with `controller.performLongClickAndStartDrag()` (`TouchInteractionMonitor.java` 932–937). The framework then
  "will simulate a long click using motion events on the last location with accessibility focus and will delegate
  any movements to the rest of the input pipeline" (`TouchInteractionController.java` 355–364). Without
  service-handled double tap, the framework path does the same: `TouchExplorer.onDoubleTapAndHold` calls
  `longPressWithTouchEvents`, which sends a real down at the focused node and starts delegating
  (`TouchExplorer.java` 375–391, `EventDispatcher.java` 420–436).

So the lock card receives a real finger-down, held for as long as the user holds. The favourite's hold runs, and at
1.2 s the door unlocks. Worse, the lock's first tick fires at 25 % (300 ms), before the 400 ms long-press haptic the
user is waiting for. The likely sequence is: release early ("Hold longer"), try again holding longer, door unlocks.
The label that promises "edit" is the only thing that leads the TalkBack user there.

**Fix (A1).** On the lock card, the long-click semantics label states what the real gesture does: "Unlock" or "Lock".
TalkBack then says "Double-tap and hold to unlock", which is the brief's press-and-hold, done the TalkBack way. "Edit"
moves into the custom actions next to the jury's non-gesture alternative. Cost: two semantics lines. The
accessibility scenario must log the spoken hint for the lock card.

### F2. The first-start hint teaches the unlock gesture. Severity: strain on "Child-proof"; departs from E's copy only

The favourite keeps E's one-time hint, "Press and hold anywhere to change things." (`direction.md` "States",
`15-states-first-start`; comparison 6.3). On the lock card that sentence is false. Following it there gives the ring,
three ticks, and an unlocked door after 1.2 s (0.8 s to lock).

E's own lock render admits the exception in its caption ("edit mode opens from a long press anywhere else",
`17-lock-hold`), but no user ever sees that caption. The hint is the one sentence of instruction the app gives a
household. A six-year-old who is shown it, or has it read aloud, learns exactly the hold the lock needs.

**Fix (A2).** The hint names a spot that is never a control: "Press and hold the title to change things." / "Titel
gedrückt halten, um etwas zu ändern." The mechanism still accepts a long press anywhere, as the brief requires. Only
the taught habit moves away from the lock. This changes E's copy and nothing else. The German string goes to the copy
pass.

### F3. A long press continues straight into a move, so "touch, pause, scroll" moves a card and stores it. Severity: strain on "Child-proof", and a wrong attribution

What the favourite does (6.1, option 1 §2.3): "edit mode opens; the card is picked up and the same touch moves it".
It uses its own `awaitLongPressWithinSlop` "because it must continue into a move, which `combinedClickable` cannot".

The case the comparison did not test is vertical. It tested sideways ("rest, then slide") and called it harmless.
People often rest a thumb on the screen while reading and then scroll. On Home almost every point is a card. After
400 ms still (the AOSP default, `ViewConfiguration.DEFAULT_LONG_PRESS_TIMEOUT = 400`), the card lifts. The
"scroll" then drags it in two dimensions, and the page does not move. Option 1's own log shows it:
`logs/long-press-then-move.log`, picked up at 548 ms, moved by (200, 150) px, `scroll=0`. On release the move is
stored as a layout change. The child sees the screen change into edit mode with one card somewhere else.

Option 1 presents this grammar as "Android's own". Neither of the two Android surfaces it copies does this:

- **Device Controls** (`ToggleRangeBehavior.kt` 324–335): a long press calls `controlActionCoordinator.longPress`,
  which only opens the app's detail (`ControlActionCoordinatorImpl.kt` 144–158). `android.view.GestureDetector`
  then ignores every further move: `case ACTION_MOVE: if (mInLongPress || mInContextClick) break;`
  (`GestureDetector.java` 689–692). In Device Controls, "rest, then slide" does nothing more.
- **Quick Settings, Compose, Android 17**: a long press outside edit mode is a settings click
  (`qs/panels/ui/compose/infinitegrid/Tile.kt` 244–265). Drag and drop exists only inside the separate edit
  surface (`EditTile.kt`, `dragAndDropTileSource`).

The continuation is a launcher convention, and launcher home screens do not scroll vertically.

**Fix (A3).** Outside edit mode a long press only opens edit mode and consumes the rest of that touch. Nothing lifts
and nothing is stored. Inside edit mode, a still touch on a card picks it up, exactly as the favourite already
specifies. This is option 2's mechanism, which was measured: stock `combinedClickable(onLongClick)` on cards and a
root `editOnLongPress` that consumes until the pointer is up (option 2 §1.6, `edit-mode.log`).

- **Simplification.** It removes the only reason the favourite gives for its custom long-press detector. A sideways
  slide is consumed by option 2's no-op draggable, and a vertical one by the page. In both cases
  `combinedClickable` cancels, because it cancels on consumption (`Clickable.kt` 1342–1351, re-checked in the
  comparison).
- **Cost.** A deliberate move takes two touches instead of one.
- **Fit with E.** E says only "a long press anywhere opens it" and, in edit mode, "Drag moves a card". The jury
  says "in edit mode the whole card is the drag target". So this is no departure.

### F4. Undo cleared on Done plus reset without confirmation: three taps lose every change for good. Severity: defect introduced by combining

The favourite takes undo from option 2: snapshots, "cleared on Done". It takes reset from E and option 3: "Choosing
in the sheet is the confirmation; no further dialog". It rejects option 3's undo across Done "because reset already
returns everything to automatic". That reasoning is circular, because the step that needs undoing is the reset
itself.

The options each had a consistent pair; the favourite took one half of each:

- **Option 2** clears on Done *and therefore* confirms: "After Done, a reset can no longer be undone, and 'nothing
  dangerous behind a casual tap' applies to a child exploring edit mode" (option 2 §2.5; its weakness 10: "a reset
  is permanent, hence its confirmation").
- **Option 3** has no dialog *because* its journal survives Done and restarts (option 3 §3.6, 0 mismatches in
  39,498 undos).

The path in the favourite, all of it reachable by a child:

1. A resting finger opens edit mode (F3).
2. Reset in the bottom bar.
3. "Everything" in the sheet.
4. "Done", the accent-filled main action.

Every move, name, image, pin and backdrop is then gone, with no way back. That breaks "can undo it" (3.1.4), and it
is exactly the case the brief's child rule is for.

**Fix (A4).** Do not clear the snapshot stack on Done. It already sits in `layout_changes.json`, in the same atomic
write as the changes (favourite 6.3), so it survives restarts with no new mechanism. The Undo in the edit header
then works after re-entering edit mode.

- **Image files.** These are deleted only when neither a change nor a snapshot refers to them (option 3's rule; this
  replaces option 2's delete-on-Done).
- **Cost.** About ten lines.
- **Size.** Option 2 measured 124 KiB for 60 changes and 621 KiB for a heavy 300-change user (§2.5). Its own
  four-line fallback, persisting the stack on going to the background, applies if that is too slow on a device.
- **Fit with E.** It keeps E's promise "can be undone right after it" and extends it. No E drawing changes.

### F5. The lock's hold scaling asks Medium and Long users for a 3 s still hold. Severity: tuning error (accessibility)

Favourite 6.2: unlock 1.2 s and lock 0.8 s, each "× clamp(longPressTimeout / 400 ms, 1, 2.5)". The system's
touch-and-hold choices are 400, 1,000 and 1,500 ms (AOSP Settings `arrays.xml` 680–684,
`long_press_timeout_selector_values`). Both Medium and Long therefore give **unlock 3.0 s and lock 2.0 s**, which is
2.5 times the default. The hold cancels when the finger moves past touch slop (8 dp).

People choose a longer touch-and-hold delay because their touches last longer or are less steady. A 3 s hold within
8 dp is hardest for exactly them. The scaling also does not do what it is for. The goal (option 3 §3.4) is that the
hold always outlasts the user's own long press, and that needs a margin, not a factor.

**Fix (A5).** lock = longPressTimeout + 400 ms, unlock = longPressTimeout + 800 ms. That gives 0.8 / 1.2 s at
Short (identical to the favourite), 1.4 / 1.8 s at Medium and 1.9 / 2.3 s at Long. Hold time on a real phone stays
on the check list.

### F6. Relative brightness: whether one stroke reaches 0 % or 100 % depends on where the finger lands. Severity: hidden cost, a tunable

The favourite takes the Device Controls rule: new = old + dx / card width, after the slop. It is verified in
`ToggleRangeBehavior.kt` 337–351 (`ratioDiff = -xDiff / v.width`). Nothing jumps, which is the rule's virtue.
Prototype `reach.py` (appendix) uses E's geometry: 412 dp phone, 20 dp margins, 12 dp gap, small card 180 dp,
wide 372 dp. The finger may travel to the screen edge.

| Card | Start | Share of the card from which one stroke reaches 100 % | … reaches 0 % |
|---|---|---|---|
| small, right column | off | **6.7 %** (from the card centre: at most 57 %) | 100 % |
| small, right column | 50 % | 56.7 % | 100 % |
| small, left column | 80 % | 100 % | **26.7 %** |
| wide or large | off | **3.2 %** (from the centre: at most 53 %) | 100 % |
| wide or large | 50 % | 53.2 % | 53.2 % |

A child who puts a finger in the middle of the right-hand card and pulls right cannot reach full brightness in one
stroke, and the fill edge is never under the finger.

This is the same trade-off Device Controls accepts, so it is not disqualifying. It should be stated, though, and one
cheap remedy keeps the no-jump property:

**Option (A6).** Fix the gain once per stroke, when the slop is crossed and the direction is known:
gain = max(1 / card width, remaining range in that direction / (distance to the screen edge in that direction −
16 dp)). Then every end is reachable in one stroke, and no stroke ever jumps. It is about 5 lines. Decide it on a
real phone together with the slop.

### F7. Moving cards in place in a mixed-size grid makes cards jump lines and holes open and close. Severity: build risk the comparison names but does not size

E fixes small (1 column), wide and large (2 columns) in a 2-column grid. A `LazyVerticalGrid` line that cannot fit a
2-column item leaves the rest of the line empty. Prototype `reflow.py` (appendix) drags a small card one slot at a
time through random rooms of 6–12 cards and counts what else moves:

| Room | Other cards moving per slot step | Steps where a wide/large card jumps a line | Steps where a hole opens or closes |
|---|---|---|---|
| all small | 1.00 | 0 % | 0 % |
| a quarter wide or large | 1.60 (≥ 3 in 14 % of steps) | **18.9 %** | 17.8 % |
| 40 % wide or large | 1.78 | 32.3 % | 24.3 % |

E's "neighbours slide aside" is true only for all-small rooms. With a realistic mix, about one slot step in five
makes a 372 dp wide card, or a 372 × 220 dp large card, jump a whole line under the user's finger.

The favourite's fallback is option 2's move list. That is a departure from the jury's "the whole card is the drag
target", so it cannot be the fallback chosen quietly after an emulator run.

**Required (A7).** Before phase 3, the design specification fixes the drop rule for mixed sizes. Two candidates:
"the slot moves only to positions that keep every wide or large card on its line, so a small card swaps with small
cards", or "a hole left by a 2-column card is filled by the next small card for display only, and the stored order
is unchanged". Prototype the chosen rule on the JVM render harness with a mixed room. If neither holds, the move
list comes back to the jury as a named departure.

### F8. Smaller points

- **Sheets are a second exception to "long press anywhere".** Favourite 6.1 says a long press inside a sheet does
  nothing, while 6.4 says "the one exception is the lock card's surface". The record should list both. The reason,
  still touches on E's 96 dp brightness slab, is sound.
- **"Ring drawn at touch-down" cannot hold inside a scrolling page without a flash on every scroll that starts on a
  lock card.** Compose delays pressed state by the 100 ms tap timeout there for that reason (`Clickable.kt`
  2021–2023, 2146–2147; option 2 measured 115 ms). The jury's fix 12 asks for "ticks visible from touch-down" and a
  rest state that "must differ from a lit light card". Both are met by drawing the three tick marks on the lock card
  **at rest**, in the lock's own tone, and letting the ring's progress start after the platform's delay. E's
  `17-lock-hold` lights the whole card cream at touch-down, which is E's "unlocked" language. The favourite rightly
  drops that.

## 2. Claims re-checked

Only claims that decide the outcome were re-checked. The comparison's checks of the 30° bound, slop at the node,
long-press cancellation, `TapIndicationDelay`, fling catching and the move-storage defect were not repeated. They are
sourced and nothing here contradicts them.

| Claim | Verdict | Source |
|---|---|---|
| The lock card's long-press action "Edit" gives TalkBack users a safe way into edit mode (favourite 6.2, option 1 §2.8) | **False.** TalkBack speaks "Double-tap and hold to Edit" but performs the gesture as injected touch at the focused node, which runs the hold | TalkBack `LongClickableHint.java`, `strings_compositor.xml` 371, `TouchInteractionMonitor.java` 932–937; AOSP `TouchInteractionController.java` 355–364, `TouchExplorer.java` 375–391, `EventDispatcher.java` 420–436 |
| "Copy what Android already ships": the long press picks the card up and the same touch moves it (option 1) | **Not what Device Controls or QS do.** Device Controls opens the detail and ignores later moves. QS opens settings. Only launchers continue into a move | `ToggleRangeBehavior.kt` 324–335, `ControlActionCoordinatorImpl.kt` 144–158, `GestureDetector.java` 689–692, QS `Tile.kt` 244–265 |
| Device Controls' brightness is relative to the card width | **True** | `ToggleRangeBehavior.kt` 337–351 |
| A custom long-press detector is needed because the long press must continue into a move (favourite 6.1) | **True only because of the continuation.** Without it, stock `combinedClickable` suffices, as option 2 measured | option 2 §1.6, `Clickable.kt` 1342–1351 |
| Option 2's clearing of undo on Done is safe in the favourite | **False.** Option 2 pairs it with a reset confirmation that the favourite drops | option 2 §2.5 and weakness 10 |
| Hold scaling respects the user's touch-and-hold setting | **Overshoots.** Medium and Long both give 3.0 s / 2.0 s | AOSP Settings `arrays.xml` 680–684 |
| `DEFAULT_LONG_PRESS_TIMEOUT = 400` ms | **True** | AOSP `ViewConfiguration.java` (option 1 `sources.txt`); not re-fetched |

## 3. A better combination, and its fit with the jury's direction

None of the rejected options is better on its own:

- **Option 3** removes the lock ambiguity with its 72 dp disc, but departs from the jury in four places (comparison
  §4).
- **Option 2's move list** departs from "the whole card is the drag target".

The better decision is the **favourite with amendments A1 to A5 and A7** (A6 is optional):

| # | Amendment | Taken from | Departs from E or the jury? |
|---|---|---|---|
| A1 | The lock card's long-click label is "Unlock"/"Lock"; "Edit" becomes a custom action | new | no |
| A2 | First-start hint: "Press and hold the title to change things." | new | E's copy only |
| A3 | A long press outside edit mode only opens it; a move needs a still touch in edit mode; stock `combinedClickable` | option 2 §1.6 | no |
| A4 | Undo snapshots survive Done and restarts; images are deleted only when nothing refers to them | option 3 §3.6, on option 2's snapshots | no (extends "undo right after") |
| A5 | Lock hold = long-press timeout + 0.4 s / + 0.8 s | new | no (E's 1.2 s at the default) |
| A6 | Optional: per-stroke gain so both ends are reachable | new | no |
| A7 | Drop rule for mixed sizes fixed and rendered before phase 3; the move list only as a named departure | new | none if it holds |

On the comparison's own scale, the favourite **as written** scores lower than 86.5:

- C1: 4.5 → 3.5. Rest-then-scroll moves a card, and Reset–Everything–Done cannot be undone.
- C5: 4 → 3. The TalkBack lock defect.
- C7: 4.5 → 3.5. Reset is not undoable after Done.

That gives a weighted total of **78.5**, close to options 1–3 (74.5–76). **With the amendments**, C1 returns to
4.5, C5 to 4 and C7 to 4.5 (5 with A4). C6 rises to 4.5, because the custom long-press detector goes. That makes
**88.5**, a clear lead again.

The departures from E stay at the favourite's two (§7: group title as drag target, Undo in the edit header), plus
A2's copy.

## 4. What to add to "check on a real phone"

- TalkBack on the lock card: the spoken hint, and that double-tap-and-hold with a 1.2 s hold is the only TalkBack
  way to unlock besides the custom action.
- Rest-then-scroll on Home: the page must still not move a card (A3). Log the long-press rate during ordinary
  scrolling at the default 400 ms.
- One-stroke brightness reach on right-column and wide cards (F6), with and without A6.
- Mixed-size move with the chosen drop rule (A7): frame statistics and misplaced drops.

## 5. Sources (read 2026-12-01)

- **AOSP, branch `android17-release`** (`https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android17-release/`):
  - `core/java/android/view/GestureDetector.java` 689–692
  - `packages/SystemUI/src/com/android/systemui/controls/ui/ToggleRangeBehavior.kt` 324–351
  - `.../controls/ui/ControlActionCoordinatorImpl.kt` 144–158
  - `packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/infinitegrid/Tile.kt` 244–265, and `EditTile.kt`
  - `services/accessibility/java/com/android/server/accessibility/gestures/TouchExplorer.java` 375–391
  - `.../gestures/EventDispatcher.java` 420–436
  - `.../gestures/GestureManifold.java` 345–367
  - `core/java/android/accessibilityservice/TouchInteractionController.java` 355–364
- **AOSP Settings** `https://android.googlesource.com/platform/packages/apps/Settings/+/refs/heads/main/res/values/arrays.xml`
  680–684.
- **TalkBack** (`https://github.com/google/talkback`, branch `master`):
  - `talkback/src/main/java/com/google/android/accessibility/talkback/TouchInteractionMonitor.java` 932–937
  - `.../talkback/compositor/hint/LongClickableHint.java` 68–97
  - `talkback/src/main/res/values/strings_compositor.xml` 335, 371
- **Project evidence:**
  - `evidence/brightness-and-edit-mode/option-1/logs/long-press-then-move.log` and `logs/accessibility.log`
  - option 2 §1.5, §1.6, §2.5
  - option 3 §3.4, §3.6
  - E's `direction.md` ("Edit mode", "States") and `17-lock-hold.png`

## Appendix: prototypes (Python 3, standard library; run with `python3 <file>`)

`reach.py` (F6):

```python
SCREEN, MARGIN, GAP, SLOP = 412, 20, 12, 8
small = (SCREEN - 2*MARGIN - GAP) / 2
cards = {"small, left column": (MARGIN, MARGIN+small),
         "small, right column": (MARGIN+small+GAP, SCREEN-MARGIN),
         "wide/large": (MARGIN, SCREEN-MARGIN)}
def share(x0, x1, ok, n=1000):
    return sum(ok(x0 + (x1-x0)*(i+.5)/n) for i in range(n)) / n
for name, (x0, x1) in cards.items():
    w = x1 - x0
    for b in (0.0, 0.3, 0.5, 0.8, 1.0):
        up = share(x0, x1, lambda x: (SCREEN - x - SLOP) / w >= 1 - b)   # one stroke reaches 100 %
        dn = share(x0, x1, lambda x: (x - SLOP) / w >= b)                 # one stroke reaches 0 %
        print(f"{name:20s} start {int(b*100):3d} %: 100 % from {up*100:5.1f} % of the card, 0 % from {dn*100:5.1f} %")
    xc = (x0 + x1) / 2
    print(f"{name:20s} from off, finger at card centre: max {min(1, (SCREEN-xc-SLOP)/w)*100:.0f} %")
```

`reflow.py` (F7; seed 7, 2,000 rooms per mix):

```python
import random
def place(sizes):                      # 1 = small, 2 = wide or large; a line that cannot fit an item is left short
    row = col = 0; cells = []; holes = 0
    for s in sizes:
        if col + s > 2: holes += 2 - col; row += 1; col = 0
        cells.append((row, col)); col += s
        if col == 2: row += 1; col = 0
    return cells, holes
def step_stats(sizes):
    n = len(sizes); out = []
    for i in [i for i, s in enumerate(sizes) if s == 1]:
        rest = sizes[:i] + sizes[i+1:]; ids = [x for x in range(n) if x != i]
        for j in range(n - 1):
            k = j + 1
            c1, h1 = place(rest[:j] + [1] + rest[j:]); c2, h2 = place(rest[:k] + [1] + rest[k:])
            p1 = dict(zip(ids[:j] + [i] + ids[j:], c1)); p2 = dict(zip(ids[:k] + [i] + ids[k:], c2))
            moved = [x for x in ids if p1[x] != p2[x]]
            jumps = [x for x in moved if sizes[x] == 2 and p1[x][0] != p2[x][0]]
            out.append((len(moved), len(jumps), h1 != h2))
    return out
rng = random.Random(7)
for label, pw in (("all small", 0.0), ("a quarter wide or large", 0.25), ("40 % wide or large", 0.4)):
    st = []
    for _ in range(2000):
        sizes = [2 if rng.random() < pw else 1 for _ in range(rng.randint(6, 12))]
        if 1 in sizes: st += step_stats(sizes)
    m = len(st)
    print(f"{label:24s} others moving {sum(s[0] for s in st)/m:.2f}, >=3 {100*sum(s[0]>=3 for s in st)/m:.1f} %, "
          f"line jump {100*sum(s[1]>0 for s in st)/m:.1f} %, hole change {100*sum(s[2] for s in st)/m:.1f} %")
```
