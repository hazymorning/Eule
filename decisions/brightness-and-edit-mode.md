# Brightness and edit-mode interaction

Decided 2026-12-01. Inputs: `work/brightness-and-edit-mode/option-1.md`, `option-2.md`, `option-3.md`, `comparison.md`,
`challenge.md`, their evidence under `evidence/brightness-and-edit-mode/`, the jury verdict
(`evidence/design/jury-verdict.md`), direction E's notes and renders (`evidence/design/directions/e/`), the design
specification pass 1 (`spec/`), and the architecture-and-state, layout-heuristics and room-transition decisions. It
binds `:design` (the input modifiers, the hold, the move, the tokens named in §7.2), `:app` (packages `card`, `home`,
`room`, `allrooms`, `edit`, and `AppNavigation.kt`), `:layout` (undo) and the scenarios in `:emulator-run` named in
§7.12. It fills spec placeholder components 0.3 and the gesture, haptic and motion entries that foundations 12 and 13
leave to pass 2.

## 1. Decision

The favourite from the comparison, with the challenge's amendments A1 to A5 and A7, one amendment turned down (A6),
and one part of the favourite turned back (§3). **Outside edit mode** every card has one grammar. A tap does its one
action. A sideways drag (within 30° of horizontal, after the platform touch slop) is brightness on light cards and on
the room-light bar: relative to the width of the surface, 1:1 with the finger. On every other card a sideways drag
is caught and does nothing. A steeper drag scrolls the page. A still touch for the system long-press time opens edit
mode and does nothing else: nothing is picked up and nothing is stored. **Lock, garage door and gate cards** are hold
surfaces. The whole card is held for the long-press time plus 0.8 s (unlock, open, close) or plus 0.4 s (lock), with
the hold track of spec 3.13. A tap only explains. A long press there never opens edit mode. TalkBack's
double-tap-and-hold is labelled with what it really does ("Unlock"), and "Edit" is a custom action. **Edit mode** is
one app-wide mode, in place. The first-start hint teaches a long press on the hint itself ("Touch and hold here to
change things"). In edit mode a tap opens the card's edit sheet, a still touch picks a card or room card up to move
it, and a group moves by its grip. The drop slot moves only after the finger rests on a new slot for 250 ms. Every
edit step is one undo step. Up to 20 undo steps are stored with the changes and survive Done and restarts. Undo is
always in the edit header. Reset (card, room, Home, everything) applies at once, with no dialog, because it can be
undone.

## 2. Reason

- **It is the jury's grammar.** Direction E has whole-surface brightness, the whole-card lock hold and in-place edit
  mode. The jury ruled each of these (verdict §1, §2.4, fixes 1, 2, 3, 12). The decision departs from E in three named
  places only (§6).
- **Every remaining risk to "Child-proof" is closed by a mechanism, not by hoping.** Each mechanism was measured:
  - A scroll never sets brightness (30° rule, angle sweeps in options 1 and 2).
  - A sideways swipe never toggles a card (option 2's caught sideways drag, `sideways-swipe-on-switch.log`).
  - A tap that stops a fling does nothing else (`fling-then-tap.log`, both prototypes).
  - A lock needs a still hold of at least 0.8 s, with its own progress form (option 1 `lock.log`; spec 3.13).
  - TalkBack's hold on a lock says what it does (A1).
  - A resting thumb that then scrolls opens edit mode at most. It moves nothing and stores nothing (A3; Compose
    `Clickable.kt`, §5.1).
  - No three-tap path loses the user's work, because undo survives Done (A4).
- **It is the smallest correct mechanism.** Cards use stock `combinedClickable` and `draggable`. Only the hold needs
  its own pointer code, about 50 lines, and option 1 prototyped it. The favourite's custom long-press detector is gone
  (A3), which takes the comparison's C6 score from 4 to 4.5. The move follows the AndroidX
  `LazyGridDragAndDropDemo` pattern, with stock `detectDragGesturesAfterLongPress`.
- **Score.** On the comparison's criteria and weights, the favourite as written drops to 78.5 once the challenge's
  findings are counted. With the amendments it rises to 88.5 (challenge §3). Keeping the group grip (§3, item 8)
  takes C2 from 4.5 to 5, so this decision scores **89**. The options alone score 74.5 to 76.

## 3. How the challenge was weighed

| Finding | Verdict | What changed |
|---|---|---|
| **F1** TalkBack says "double-tap and hold to edit" on a lock, and that gesture unlocks it | **Right.** Re-checked: TalkBack performs double-tap-and-hold as an injected touch, `controller.performLongClickAndStartDrag()` (`TouchInteractionMonitor.java` l. 937). It speaks the long-click label with `template_custom_hint_for_long_clickable_actions` ("%1$s and hold to %2$s", `strings_compositor.xml` l. 371) | **A1 adopted.** The lock's long-click label is "Unlock" / "Lock" (garage door and gate: "Open" / "Close"). "Edit" is a custom action. If an accessibility service performs `ACTION_LONG_CLICK` itself (Switch Access, Voice Access), it opens `HoldConfirmSheet`, never the command directly (§7.9) |
| **F2** The hint "anywhere" teaches the unlock gesture | **Right** | **A2 adopted in a different form.** The hint teaches a spot that is never a control: the hint row itself, "Touch and hold here to change things." The challenge proposed "the title", but Home has no title outside edit mode. A long press on the hint row is a long press on the screen root, so the hint demonstrates itself. Long press still works anywhere |
| **F3** A long press that carries on into a move turns "touch, pause, scroll" into a stored move | **Right.** Device Controls and Quick Settings do not continue into a move. Only launchers do, and their home screens do not scroll vertically | **A3 adopted.** Outside edit mode, a long press only opens edit mode. Picking up needs a new still touch in edit mode |
| **F4** Undo cleared on Done, plus reset without confirmation: three taps lose everything | **Right.** The favourite took one half each of two consistent pairs | **A4 adopted.** Undo steps survive Done and restarts. Undo sits in the edit header, so it can be reached after edit mode is re-entered. Image files are deleted only when neither the changes nor any undo step refers to them |
| **F5** Hold scaling gives Medium and Long touch-and-hold users a 3 s still hold | **Right.** Re-checked: AOSP Settings offers 400, 1,000 and 1,500 ms | **A5 adopted:** the long-press time plus a margin |
| **F6** Relative brightness cannot always reach 0 % or 100 % in one stroke | **Right as a fact.** The remedy is **not adopted** | A6's gain above 1/width makes the fill edge run ahead of the finger. That breaks E's "the fill follows the finger" and the direct manipulation that makes the gesture readable to a child. A second stroke reaches either end, as in Device Controls (`ToggleRangeBehavior.kt` 337–351). Recorded as a risk with a ready fallback (§8) |
| **F7** In-place moves in a mixed-size grid make cards jump lines | **Right.** Reproduced: the challenge's `reflow.py` gives the same numbers | **A7 adopted.** The drop rule is fixed here (§7.7.4), weighed with a new model (§5.3). The "keep every wide card on its line" candidate leaves only 52 % (25 % mix) or 36 % (40 % mix) of the lines reachable, so it is rejected. The rule is free insertion, released only after a 250 ms dwell, with animated neighbours. It is rendered on the render harness before edit mode is integrated (§7.12). The move list comes back only as a named departure through the jury |
| **F8a** Sheets are a second exception to "long press anywhere" | **Right** | Both exceptions are listed (§7.1) |
| **F8b** "Track at touch-down" flashes on every scroll that starts on a lock | **Right** | The track appears at `Timing.holdReveal` (100 ms). That is the platform's tap timeout, the same delay Compose gives every pressed state in a scrolling page. The challenge's other option, drawing ticks on the card at rest, is not taken: it would make a resting lock a decorated card, against spec 3.13 "a locked lock at rest looks like an unlit card with a lock icon" |

The favourite also had one part that this decision turns back: **item 8, group reordering.** The comparison dropped
E's grip and made the group name itself the drag target. The grip stays. The jury removed badges *on cards* because
they were under 48 dp and overlapped neighbours (fix 1). A grip in the heading row has a 48 dp target, overlaps
nothing, and is drawn by E (e/12-edit-room) and by spec 4.7. A tap on the name already renames it in place
(spec 4.7). Making the same name also a drag target would put two gestures on one small text.

## 4. Alternatives and why not

| Alternative | Why not |
|---|---|
| **Option 1 as written** (long press continues into a move, per-card anchor moves, separate undo file, overall-reset dialog, tap selects in edit mode with a grip and size handle on the card) | Rest-then-scroll stores a move (F3). Anchor storage misplaces 9.8 % of drops (comparison §3, rerun of `undo_prototype.py`). Selection plus handles departs from jury §2.4 and fix 1 |
| **Option 2 as written** (a separate one-dimensional move list, edit mode per screen, undo cleared on Done with a reset confirmation) | The move list departs from "the whole card is the drag target" (jury §2.4). Per-screen edit mode weakens "one edit mode". A confirmation adds a step that undo makes unnecessary (jury fix 18 removed A's Cancel/Save for the same reason) |
| **Option 3** (a drawn 48 dp brightness lane, a 72 dp hold disc, handles on every card, the room row as a list in edit mode, a persisted undo journal) | Departs from E in four places (comparison §4): lane, disc, handles and room list. It needs a custom pointer arbiter that every new control on a card must respect. Its good parts are taken: command pacing, the hold durations' direction asymmetry, the ring as a drawing, and undo that survives Done |
| **Vertical drag on the card for brightness** (option 2's seed) | Measured: the page cannot be scrolled from a light card (`seed-vertical-swipe-on-light.log`: page 0 px, brightness 50 → 100 %) |
| **Brightness only in the sheet, or by tap zones** | Violates "brightness on the card" and "one tile, one action" |
| **Absolute brightness** (the fill jumps to the finger) | E: "A tap never jumps the brightness". A drag that starts by jumping is the same fault (reference study 4.3.5) |
| **Per-stroke gain** (A6) | §3, F6 |
| **Long-press time only for the lock, the same surface for edit mode at another time** | Two durations on one surface cannot be told apart by a child (option 3 §3.4, rejected variants) |
| **"Keep lines" drop rule** | Leaves 48–64 % of lines unreachable (§5.3) |
| **Dense packing to hide holes while dragging** | Contradicts spec screens 0.4 ("no dense packing, so nothing moves when a card changes size elsewhere"). What the user sees would also differ from the stored order |
| **Undo only "right after" (spec pass 1, 8.14 undo line alone)** | Covers only hide, show, reset, add, create and move-between-rooms, for 8 s. The glossary defines undo as taking back the latest change, so every verb needs it. Without a persistent control, F4 returns |

## 5. Evidence

### 5.1 Sources re-read for this decision (2026-12-01)

- **Compose foundation 1.13.0**, sources jar
  (`https://dl.google.com/android/maven2/androidx/compose/foundation/foundation-android/1.13.0/foundation-android-1.13.0-sources.jar`):
  - `Clickable.kt`:
    - l. 1114: a down is taken only if it is unconsumed;
    - l. 1201: the down is consumed;
    - l. 1225: the long-press time comes from `LocalViewConfiguration`;
    - l. 1122–1137: after a long press, every event is consumed until the pointers are up;
    - l. 1465–1471, 1496–1499: adding or removing `onLongClick` cancels the input in progress;
    - l. 1342–1351: a move cancels only if it is consumed or leaves the bounds;
    - l. 2023: `TapIndicationDelay`.
  - `gestures/DragGestureDetector.kt` l. 401–421: `detectDragGesturesAfterLongPress` takes the down whether consumed
    or not, then waits with `awaitLongPressOrCancellation` and consumes every drag event.
  - `gestures/Draggable.kt` l. 1476–1482: `HorizontalAngleUpperBounds = 30`, private.
- **Compose ui 1.13.0** `AndroidViewConfiguration.android.kt` l. 31–32: `longPressTimeoutMillis` is
  `android.view.ViewConfiguration.getLongPressTimeout()`, so it follows the user's touch-and-hold setting.
- **AOSP** `frameworks/base` `core/java/android/view/ViewConfiguration.java` (branch `main`):
  - l. 82: `DEFAULT_LONG_PRESS_TIMEOUT = 400`;
  - l. 132: `TAP_TIMEOUT = 100`;
  - l. 191: `TOUCH_SLOP = 8`;
  - l. 719–721: `getLongPressTimeout()` reads `Settings.Secure.LONG_PRESS_TIMEOUT`.
- **AOSP Launcher3** (branch `main`):
  - `src/com/android/launcher3/folder/Folder.java` l. 169, 983: `REORDER_DELAY = 250` ms before a folder's linear
    order reflows under a dragged icon;
  - `Workspace.java` l. 249, 2553: `REORDER_TIMEOUT = 650` ms for the free cell grid.
- **developer.android.com** `HapticFeedbackConstants`:
  - `SEGMENT_TICK`, `SEGMENT_FREQUENT_TICK` ("individual percentages … expected to be very soft"), `DRAG_START`:
    API 34;
  - `CONFIRM`, `REJECT`, `GESTURE_START`, `GESTURE_END`: API 30;
  - `CONTEXT_CLICK`: API 23;
  - `CLOCK_TICK`, `LONG_PRESS`: earlier.
- **TalkBack** (`github.com/google/talkback`, `master`):
  - `TouchInteractionMonitor.java` l. 937 (`performLongClickAndStartDrag`);
  - `res/values/strings_compositor.xml` l. 335, 371.
- **Home Assistant core** (`dev`):
  - `components/lock/const.py` l. 30–36: states jammed, opening, locking, open, unlocking, locked, unlocked;
  - `components/lock/entity.py` l. 25, 51, 91–93: `code_format`;
  - `components/cover/const.py` l. 96–97: device classes `garage` and `gate`.
- Taken over from the comparison and the challenge, where they are sourced with lines and nothing here contradicts
  them:
  - the 30° arbitration;
  - slop read at the node;
  - fling catching (`Scrollable.kt` 770–771);
  - Device Controls' relative drag (`ToggleRangeBehavior.kt` 337–351);
  - `brightness_pct` conversion and 0 → off (`light/helper.py`, `light/services.py`);
  - blocking `call_service`;
  - AOSP Settings touch-and-hold values (`arrays.xml` 680–684).

### 5.2 Prototypes relied on

| Claim | Evidence |
|---|---|
| Sideways within 30° is brightness, steeper is the page, on Compose 1.13.0 | `option-1/logs/angle-sweep.log`, `option-2/logs/angle-sweep.log`, `slide.log`, `vertical-swipe-on-light.log` |
| A caught sideways drag stops a switch card toggling | `option-2/logs/sideways-swipe-on-switch.log` |
| A long press on a card opens edit mode with no toggle; touch, wait, slide does not change brightness | `option-2/logs/long-press-light.log`, `press-500ms-then-slide-proposed.log` |
| A long press in a gap or on header text opens edit mode | `option-2/logs/long-press-header.log`, `option-1/logs/long-press-page.log` |
| The lock hold: a tap explains; an early release sends nothing; a hold past the long-press time opens no edit mode; completion sends once; a scroll from the lock cancels the hold and scrolls | `option-1/logs/lock.log` (chain: `clickable` then `hold`, as §7.5) |
| The room row: swipes slide the row and neither open nor toggle; taps work | `option-2/logs/room-row-*.log`, `room-light-long-press.log` |
| The brightness fill draws without recomposing the card | `option-1/logs/drag-from-on.log` (0 card recompositions) |
| Whole-order moves and whole-list undo steps are exact; anchors are not | `option-2/undo_prototype.py` rerun (comparison §3); option 3 `undo.txt` (0 mismatches in 39,498 undos) |
| Mixed-size reflow costs | challenge `reflow.py`, rerun 2026-12-01: identical output |
| Drop rules compared | `droprule.py`, Appendix A, results in §5.3 |

### 5.3 Drop rule model (new; Appendix A)

A room of 6 to 12 cards. A card is 2-column (wide or large) with probability p. Every card is dragged through every
slot (seed 7, 2,000 rooms per mix). "free" means every insertion index is a slot. "keep" allows only slots that leave
every other 2-column card on its line and never split a pair of small cards.

| Rule, mix | Others moving per step | Steps moving ≥ 3 others | Steps where a 2-col card jumps a line | Steps opening or closing a hole | Lines the dragged card can reach | Drags that can reach every line |
|---|---|---|---|---|---|---|
| free, all small | 1.00 | 0 % | 0 % | 0 % | 100 % | 100 % |
| free, 25 % | 1.98 | 21.7 % | 25.9 % | 26.7 % | 88.7 % | 44.3 % |
| keep, 25 % | 1.46 | 11.7 % | 0 % | 17.1 % | **51.9 %** | 8.5 % |
| free, 40 % | 2.03 | 23.2 % | 43.3 % | 29.3 % | 88.7 % | 45.8 % |
| keep, 40 % | 1.40 | 11.3 % | 0 % | 19.3 % | **35.9 %** | 1.4 % |

"keep" removes line jumps but makes half or more of the room unreachable, so it fails the edit verb "move". Under
"free", the reflow per step stays. A dwell before the slot moves shows it once per deliberate pause, not once per slot
the finger passes. This is what Launcher3 does for its linear folder order (250 ms). On a sweep across k slots faster
than one slot per 250 ms, the room reflows once instead of k times. The 88.7 % reach under "free" is not a limit of
the rule: a card cannot land on a line that one wide card fills by itself, and it reaches that line's neighbours.

## 6. Fit with the jury's direction

Follows E and the jury in:
- whole-surface brightness fill (verdict §1, e/01);
- the 8 dp slop (the platform's) and one command per 150 ms with a final one on release (E "Brightness");
- light cards never in a sideways row;
- the room card carries only its switch;
- the whole-card lock hold with three ticks, drain-back and reject haptic (verdict §1, e/17);
- the lock's own progress form (fix 12, as spec 3.13 draws it);
- in-place edit mode, with no overlay control on cards; the whole card is the drag target; a tap opens the card edit sheet
  (§2.4, fix 1);
- dashed ghosts for hidden cards;
- E's edit bars, New room, New group, group grip and rename;
- the backdrop sheet with accent;
- the reset sheet with counts and undo (e/11-edit-home-reset);
- no explanatory line in edit mode (fix 2);
- the 48 dp details handle (fix 3);
- haptics as E lists them.

Departures, each with its reason:
1. **Track at 100 ms, not at touch-down** (fix 12 says "ticks visible from touch-down"). Below 100 ms, the track would
   flash on every scroll that starts on a lock card. 100 ms is the platform's tap timeout and Compose's
   `TapIndicationDelay` for every pressed state in a scrolling page (§3, F8b). Ticks then show within 100 ms plus one
   frame, before the first tick time (25 % of 1.2 s = 300 ms).
2. **First-start hint copy.** E: "Press and hold anywhere to change things." Spec pass 1: "Touch and hold anywhere …".
   This decision: "Touch and hold here to change things." (§3, F2).
3. **Undo in the edit header**, which E does not draw. This fills a gap the jury lists (verdict §5, "the undo
   affordance after a reset. Only the promise is rendered") rather than overriding a ruling. The jury also asked for
   undo "right after" a reset, and spec pass 1's undo line (8.14) keeps doing that.

Where this decision changes spec pass 1, which is not the jury: back in Edit Room (spec 5.2 "acts as Done") follows
the architecture decision's default instead (§7.7.2). `RoomEditSheet` gains "Open room". The lock's click label
(spec 3.13 "action label 'Unlock'") is corrected (§7.9). All of these go into pass 2 (§9).

## 7. Specification

### 7.1 Gesture map outside edit mode

"Long press" means still within the touch slop for `LocalViewConfiguration.current.longPressTimeoutMillis` (the
user's touch-and-hold setting; 400 ms by default). "Sideways" means a drag whose angle at slop is within 30° of
horizontal (Compose's rule). "Steeper" means every other drag.

| Surface | Tap | Sideways | Steeper | Long press |
|---|---|---|---|---|
| Light card that can set brightness (favourites, room grid, status sheet) | `TurnOn` / `TurnOff` | brightness, §7.4 | page scrolls | edit mode (in a sheet: nothing) |
| Light card without brightness; switch, climate, cover (not garage or gate), media, scene, sensor, detector, camera, generic card | its one action, or opens its sheet as spec 3.x says | caught, nothing happens | page scrolls | edit mode (in a sheet: nothing) |
| Lock card; cover card of kind garage door or gate | explains (§7.5); a garage door or gate that is moving stops | caught, the hold is cancelled | page scrolls, the hold is cancelled | **the hold runs**, §7.5; never edit mode |
| Details handle (48 dp, spec 2.5) | opens the details sheet | brightness of its card (the handle does not consume moves) | page scrolls | edit mode |
| Room card | opens the room | the room row slides | page scrolls | edit mode |
| Room-light disc on a room card | toggles the room light | the room row slides | page scrolls | edit mode |
| Room-light bar at the top of a room | toggles the room light | brightness of the room light, §7.4 | page scrolls | edit mode |
| Status line parts, "All rooms", weather, update row, first-start hint and its close button | their tap | nothing | page scrolls | edit mode |
| Header text, gaps, backdrop, a room's name and meta | nothing | nothing | page scrolls | edit mode (screen root) |
| Slabs in the light and media sheets (spec 8.1) | nothing | the value, §7.4 | the sheet scrolls or is dismissed as usual | nothing |
| Anything else in a sheet | its tap | as the control defines | the sheet | nothing |
| Connect, Room proposal, Settings | their taps | – | – | nothing |

**Exceptions to "long press anywhere", stated as the brief's terms meet:**
1. Hold surfaces (lock, garage door, gate), because "lock (press and hold only)" and "nothing dangerous behind a
   casual tap" outrank "anywhere" on that one card.
2. Sheets, because their controls (slabs, swatches, text fields) need still touches and text selection.
3. Connect, Room proposal and Settings, because edit mode is a mode of the screens that show the layout.

A fling in progress takes the first touch and nothing else happens (`Scrollable.kt` 770–771). A second finger on
another card is an independent gesture. A second finger on the same card cancels a hold, and is ignored by
brightness, because `draggable` follows its first pointer.

### 7.2 Parameters

The values are starting values that spec pass 2 writes as tokens in `:design`. `:app` holds no number other than 0
and 1 (token check).

| Token | Value | Meaning | Source |
|---|---|---|---|
| (platform) long press | `LocalViewConfiguration.current.longPressTimeoutMillis` | edit mode; pick-up in edit mode | AOSP 400 ms default; the user's setting |
| (platform) touch slop | `LocalViewConfiguration.current.touchSlop` | every drag, every hold cancel | AOSP 8 dp; E "8 dp" |
| (platform) sideways angle | 30°, Compose's private `HorizontalAngleUpperBounds` | brightness against scroll | `Draggable.kt` 1481. Not a token: there is no API to set it. Upgrade check in §8 |
| `Timing.lockHoldMargin` | 400 ms | lock: hold = long press + this (0.8 s by default) | A5 |
| `Timing.unlockHoldMargin` | 800 ms | unlock, and a garage door or gate in either direction: hold = long press + this (1.2 s by default; E's 1.2 s) | A5, E |
| `Timing.holdReveal` | 100 ms | the hold track appears this long after touch-down | AOSP `TAP_TIMEOUT` |
| `Steps.holdTicks` | 0.25, 0.50, 0.75 | tick marks and tick haptics along the hold | E, spec 3.13 |
| `Motion.holdDrain` | 200 ms, `LinearEasing` | the hold progress running back after an early release | E e/17, options 1 and 3 |
| `Timing.brightnessInterval` | 150 ms | at least this long between brightness commands during a drag | E |
| `Steps.brightness` | 10 % | haptic detents during a drag; the TalkBack actions Brighter and Dimmer | E; spec 3.5 |
| `Timing.dropSlotDwell` | 250 ms | the drop slot moves only after the dragged card's centre has rested over a new slot this long | Launcher3 `Folder.REORDER_DELAY` |
| `Timing.rowTurnDwell` | 400 ms | in the room row, resting this long in the turn zone scrolls by one room card | option 1 |
| `Sizes.rowTurnZone` | 48 dp | inner edge band of the room row that turns it during a move | option 1 |
| `Sizes.dragScrollZone` | 64 dp | the band at the top and bottom of a vertical list that scrolls it during a move | options 1, 3 |
| `Sizes.dragScrollSpeed` | 1,200 dp/s at full depth, linear in depth | that scroll | option 3 |
| `Motion.reorder` | `spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)` (400) | `animateItem(placementSpec)` of the neighbours; with "Remove animations", `snap()` | Compose default family; motion pass may tune it |
| `Motion.editEnter` | 200 ms, `FastOutSlowInEasing` | cards to `Sizes.editScale` 0.94 and back, the edit bar in and out | option 3 `EditEnter` |
| `UNDO_LIMIT` (in `:layout`, not a design token) | 20 | undo steps kept | options 1, 2 |

### 7.3 Types and responsibilities

```kotlin
// :design, package component. Every input modifier of the app lives here. A detekt ForbiddenMethodCall rule bans
// Modifier.clickable, combinedClickable, draggable, pointerInput and detect*Gestures outside :design (option 2 §1.6),
// so no screen can silently swallow a long press.

// CardInput.kt: cards, room cards, the room-light bar
public fun Modifier.cardInput(
    isEditing: Boolean,
    onTap: () -> Unit,                 // the card's one action; in edit mode: open its edit sheet
    onTapLabel: String?,               // TalkBack click label; in edit mode edit_change_action
    onEdit: (() -> Unit)?,             // long press outside edit mode; null inside sheets
    valueDrag: ValueDragState?,        // light cards that can set brightness, the room-light bar; else null
    catchSideways: Boolean,            // true in vertical lists; false in the room row
    isRtl: Boolean,
    interactionSource: MutableInteractionSource,
): Modifier
// Chain, outer to inner: draggable(Horizontal, state = valueDrag's or a no-op, reverseDirection = isRtl)
//   when valueDrag != null or catchSideways; then combinedClickable(onClick = onTap,
//   onLongClick = if (isEditing) null else onEdit, hapticFeedbackEnabled = false, indication = null).
// The draggable stays enabled in edit mode; its delta is ignored there. Toggling enabled would reset it
// mid-gesture. onEdit plays Haptics.editStart.

// Tappable.kt: every other pressable element on Home, Room and All rooms
public fun Modifier.tappable(onTap: () -> Unit, onTapLabel: String?, onEdit: (() -> Unit)?): Modifier

// EditOnLongPress.kt: the root of HomeScreen, RoomScreen, AllRoomsScreen
public fun Modifier.editOnLongPress(enabled: Boolean, onEdit: () -> Unit): Modifier
// Option 2 §1.6 verbatim: awaitFirstDown() (unconsumed only, so anything that handled the down wins),
// awaitLongPressOrCancellation, onEdit(), then consume until all pointers are up. enabled = !isEditing.

// ValueDrag.kt: brightness on cards, the room-light bar and the brightness slab; volume on its slab
@Stable public class ValueDragState internal constructor(...) {
    public val dragged: Float?                 // 0f..1f while a finger drags, else null. Read only in draw
}
@Composable public fun rememberValueDragState(
    value: () -> Float,                        // what the surface shows now (expectation or reported), 0f..1f
    enabled: () -> Boolean,                    // false: disabled, unavailable, in edit mode, a light that cannot
                                               // set brightness, or the room transition's content gate closed
    onChange: (Float) -> Unit,                 // throttled: at most every Timing.brightnessInterval, newest value
    onChangeFinished: (Float) -> Unit,         // once, on release, with the final value
    onRefused: () -> Unit,                     // a drag ended while enabled() was false (disabled cards: Not connected)
): ValueDragState
public fun ValueDragState.shown(): Float      // dragged ?: value(); the fill width, read in drawBehind
public fun Modifier.valueDrag(state: ValueDragState, isRtl: Boolean): Modifier
// Horizontal draggable, relative to the surface width; used inside cardInput and alone on the sheet slabs.

// Hold.kt: lock, garage door, gate
@Stable public class HoldState internal constructor(...) {
    public val progress: Float                 // 0f..1f, read only in draw; 0 while hidden
    public val isHolding: Boolean              // true from Timing.holdReveal until release or completion
}
@Composable public fun rememberHoldState(): HoldState
public fun Modifier.hold(
    state: HoldState,
    enabled: Boolean,                          // false in edit mode, while pending, unavailable, disabled
    holdMillis: Long,                          // longPressTimeoutMillis + Timing.(un)lockHoldMargin
    onExplain: () -> Unit,                     // a tap, or a release before completion
    onComplete: () -> Unit,                    // the command (or HoldConfirmSheet when a code is needed)
): Modifier
// Chain, as option 1's prototype measured it (`lock.log`): the no-op sideways draggable, then
// clickable(onClick = onExplain), then the hold detector: awaitFirstDown(requireUnconsumed = false); the clock
// starts at down.uptimeMillis; it cancels when the pointer moves beyond touch slop, is consumed (a scroll), goes
// up, or a second pointer goes down; withTimeout(holdMillis) completes it; after completion it consumes every
// event until up, so the release is no tap. Progress is computed from frame time minus down time
// (withFrameMillis), never with animateTo: "Remove animations" sets MotionDurationScale to 0, which would finish
// an animation at once. The drain after a cancel is an Animatable over Motion.holdDrain.

// Move.kt: moving in edit mode (AndroidX LazyGridDragAndDropDemo pattern)
@Stable public class MoveState internal constructor(...) {
    public val moving: Any?                    // key of the lifted item, or null
    public val slot: Int?                      // index of the drop slot in the list being shown
}
@Composable public fun rememberMoveState(
    list: LazyGridState /* or LazyListState for the room row */,
    canMove: (key: Any) -> Boolean,            // cards, room cards, room tiles in All rooms
    slotAt: (key: Any, centre: Offset) -> Int?, // §7.7.4, computed by :app from the layout being shown
    onDrop: (key: Any, slot: Int) -> Unit,
): MoveState
public fun Modifier.move(state: MoveState, isEditing: Boolean): Modifier   // on the LazyVerticalGrid / LazyRow
public fun Modifier.moving(state: MoveState, key: Any): Modifier           // on each item: lift, zIndex, shadow
// detectDragGesturesAfterLongPress on the list (stock). Lift: graphicsLayer translation plus Elevations.dragLift
// and dragLiftScale (spec 3.15); other items: Modifier.animateItem(placementSpec = Motion.reorder).
// Auto-scroll inside Sizes.dragScrollZone. In the room row: turn by one card after Timing.rowTurnDwell inside
// Sizes.rowTurnZone.

// GroupGrip.kt
public fun Modifier.groupGrip(onPickUp: () -> Unit, onMove: (Float) -> Unit, onDrop: () -> Unit): Modifier
// detectVerticalDragGestures on the 48 dp grip target: a grip moves at slop, with no long press.
```

```kotlin
// :app, package edit
@Serializable public sealed interface EditState {      // the open edit sheet; rememberSerializable per screen entry
    @Serializable public data object Closed : EditState
    @Serializable public data class Card(val card: CardKey) : EditState            // CardEditSheet
    @Serializable public data class RoomPicker(val card: CardKey) : EditState      // RoomPickerSheet
    @Serializable public data class Room(val room: RoomId) : EditState             // RoomEditSheet
    @Serializable public data object Weather : EditState                           // WeatherEditSheet
    @Serializable public data class Backdrop(val room: RoomId?) : EditState        // null = Home
    @Serializable public data class Reset(val room: RoomId?) : EditState
    @Serializable public data object NewRoom : EditState
    @Serializable public data class NewGroup(val room: RoomId) : EditState
    @Serializable public data class AddCard(val into: Container) : EditState
}
// A drag in progress is not saved. Process death drops it, and nothing was stored.
```

```kotlin
// :layout, LayoutChangeRecord (amends the architecture and layout decisions)
public class LayoutChangeRecord(version: Int, serverId: String, changes: List<LayoutChange>,
                                undo: List<List<LayoutChange>>,   // newest last, at most UNDO_LIMIT = 20
                                proposalAnswer: ProposalAnswer?)
public fun LayoutChangeRecord.with(change: LayoutChange, generated: GeneratedLayout): LayoutChangeRecord
public fun LayoutChangeRecord.with(step: List<LayoutChange>, generated: GeneratedLayout): LayoutChangeRecord
public fun LayoutChangeRecord.reset(scope: ResetScope, generated: GeneratedLayout): LayoutChangeRecord
public fun LayoutChangeRecord.undone(): LayoutChangeRecord
public val LayoutChangeRecord.canUndo: Boolean
```
- `with` and `reset` push the current compacted `changes` onto `undo` before applying, and drop the oldest beyond 20.
  When the result equals the current `changes`, nothing is pushed and nothing changes. The list form of `with`
  applies one edit step that writes several changes (a drag across containers writes two `Move`s, a favourite drag
  writes `Move` plus `Pin`) as one undo step.
- `undone()` makes the top undo step the `changes` and pops it. There is no redo.
- **`withoutUndo()` is removed.** `App.finishEditing()` is removed. Done only sets `isEditing = false`.
- `undo` is written in the same atomic write as `changes` (architecture §5.6). Sign-out and a new server id drop it
  together with the changes.
- `BackdropImages` deletes at start only image files that neither `changes` nor any undo step refers to. That covers
  both backdrop images and card images.

```kotlin
// :app, App verbs (amends architecture §5.3.4)
fun change(change: LayoutChange)           // unchanged
fun change(step: List<LayoutChange>)       // one edit step of several changes
fun undo()                                 // unchanged
fun reset(scope: ResetScope)               // unchanged; one undo step
fun send(command: Command, isUse: Boolean = true)
// A brightness drag sends its intermediate commands with isUse = false and its final one with true, so one drag
// counts as one use (glossary: Use).
```

`:ha-client` needs one capability for this decision: `Capabilities.needsCode`, true when the lock reports a
`code_format` (`lock/entity.py` l. 91–93). It maps there and nowhere else.

### 7.4 Brightness

**Mapping (Device Controls').** At the drag start (slop crossed, sideways), `start = value()` (0 if the light is off,
unknown or unavailable). After that, `dragged = clamp(start + Δx / surfaceWidth, 0, 1)`, with Δx counted from the
point where slop was crossed. `draggable` subtracts the slop, so nothing jumps. The fill edge moves exactly as far as
the finger. In RTL, Δx is mirrored (`reverseDirection`) and the fill grows from the start edge.

**What is shown.** The fill (spec 3.5, 4.6, 8.1) draws `shown()`. During a drag the dragged value wins over the
expectation, and the expectation wins over the reported state. Reports that arrive during the drag never move the
fill. Only the percentage text recomposes, once per whole percent.

**From off and to off.**
- From off, the drag starts at 0 %. The light counts as on (lit surface, `TurnOn`-style expectation) from the first
  whole percent, and the first command carries at least 1 %.
- During a drag, 0 % is never sent. A release at 0 % sends `TurnOff`. A release above 0 sends `SetBrightness`.
- A tap never changes brightness: `TurnOn` carries no brightness, so Home Assistant restores the last one.

**Commands.**
- `onChange` fires at most once per `Timing.brightnessInterval`, with the newest whole percent, and only when it
  differs from the last one sent. `:app` maps it to `App.send(SetBrightness(controls, percent), isUse = false)`.
- `onChangeFinished` sends the final value at once, with `isUse = true`, or `TurnOff` at 0.
- The client's R4 ("latest wins", architecture §5.2) keeps one command in flight per control. A slow light paces the
  stream, and the final value is never lost.
- Home Assistant converts `brightness_pct` as `round(255 · pct / 100)`.

**Room light.** The room-light bar's value is the mean brightness of the room's lights that are on (Home Assistant's
own rule for light groups).
- If any light is on, the drag sets every light that is on to the dragged value.
- If none is on, it turns every light that can set brightness on at that value (E).
- Lights that cannot set brightness are never in a `SetBrightness`.
- Room cards in the room row carry no brightness.

**Slabs** (light sheet brightness, media sheet volume) use the same `ValueDragState`, relative to the slab width. A
tap on a slab does nothing. The sheet's toggle and the card's tap remain the way to switch.

**States.**
- **Disabled** (connection not Connected): the drag is caught, the fill stays, and on release `onRefused` shows "Not
  connected" with `Haptics.notConnected`, as a tap does.
- **Unavailable**: caught, nothing happens. A tap opens `UnavailableSheet`.
- **Error**: as spec 0.2, with the error on the final command.
- **Edit mode**: caught, nothing happens.
- **Room transition**: the room-light bar's drag waits for the content gate (room-transition §5.8).

**Edge zones.** No system-gesture exclusion rects are set. A drag that starts in the back-gesture inset goes to back.
The relative drag works from every other point of the card.

### 7.5 The hold (lock, garage door, gate)

**Durations.**
- `holdMillis = longPressTimeoutMillis + Timing.unlockHoldMargin` to unlock: 1.2 / 1.8 / 2.3 s at the system's
  Short / Medium / Long touch-and-hold setting.
- `+ Timing.lockHoldMargin` to lock: 0.8 / 1.4 / 1.9 s. Locking is the safe direction.
- A garage door or gate uses the unlock margin in both directions, because closing one can trap a person or a car.
- Each hold is always longer than the user's own long press, so a long press can never complete it unseen.

**What the hold does, by state** (`lock/const.py` 30–36):

| Lock state | Hold completes with | Tap |
|---|---|---|
| locked | `Unlock` | "Hold to unlock" |
| unlocked, open | `Lock` | "Hold to lock" |
| jammed | `Lock` (the card shows Jammed as error, spec 3.13) | "Hold to lock" |
| locking, unlocking, opening (pending or reported) | hold disabled | nothing new; the state line already says it |
| unavailable | hold disabled | opens `UnavailableSheet` |
| disabled (not Connected) | hold disabled | "Not connected", `Haptics.notConnected` |
| `needsCode` | opens `HoldConfirmSheet` with a code field instead of sending | as above |

| Garage door / gate state | Hold completes with | Tap |
|---|---|---|
| closed | `Open` | "Hold to open" |
| open, partly open | `Close` | "Hold to close" |
| opening, closing (reported) | hold disabled | `Stop` at once, with `Haptics.run`. Stopping is the safe direction |

**Timeline of one touch (unlock, default setting).**
- **0 ms**: down. The clock starts. Nothing is drawn yet.
- **100 ms** (`Timing.holdReveal`): the hold track of spec 3.13 appears along the outline, with the three ticks, and
  the state line reads "Keep holding". The progress is already at 8 %.
- **300 / 600 / 900 ms**: the progress passes each tick, with `Haptics.holdTick`.
- **1,200 ms**: the progress is full. `Haptics.holdDone` plays, `onComplete` sends `Unlock`, and the card shows
  pending (spec 3.13: target state's fill, ring, "Unlocking"). The rest of the touch is consumed.
- **Released before 100 ms**: this is a tap. "Hold to unlock" shows for `Timing.stateLineDwell`, with
  `Haptics.holdTick` (E: "a short tap shows how it works, with one tick").
- **Released, moved past slop or scrolled between 100 ms and completion**: the progress drains to 0 over
  `Motion.holdDrain`, with `Haptics.holdCancel`. A release also shows "Hold to unlock" for `Timing.stateLineDwell`.
  Nothing is sent.
- **The card's fill never changes during a hold** (spec 3.13). Only the track draws. A held lock never looks like a
  lit light card (jury fix 12).

**Edit mode.** The hold is disabled, and the lock card behaves like every card (§7.7). A still touch picks it up and
a tap opens its edit sheet. The lock never operates in edit mode (`option-2/logs/edit-mode.log`).

### 7.6 Entering edit mode

- **Triggers.**
  - A long press on any surface in §7.1 that says "edit mode".
  - TalkBack's double-tap-and-hold on any of them (the long-click label "Edit", `edit_enter_action`), which injects a
    held touch.
  - `ACTION_LONG_CLICK` from any other service.
  - The custom action "Edit" on a lock, garage door or gate card.
  - Never from a hold surface's touch.
- **Effect, in one frame.**
  - `isEditing = true` (`rememberSaveable` beside the back stack; architecture §5.4).
  - `Haptics.editStart` plays.
  - The screen moves to its edit appearance (spec 5.1, 5.2, 3.15) over `Motion.editEnter`.
  - The first-start hint is gone for good (spec 5.3).
  - The layout does not move: cards scale about their own centres.
- **The rest of that touch** picks up nothing and stores nothing.
  - On a card, Compose cancels the card's input when `onLongClick` becomes null (`Clickable.kt` 1465–1471). The move
    detector waits for a new down. Whether the rest of the touch then scrolls the page is the platform's affair.
  - On the screen root, `editOnLongPress` consumes until up.

### 7.7 Edit mode

#### 7.7.1 One mode
`isEditing` is one value for the whole app. Home, every room and All rooms show their edit appearance while it is
true. Opening a room while editing keeps it true. The architecture's glossary row ("Edit mode is a mode of
`HomeScreen` and `RoomScreen`") gains `AllRoomsScreen` (§10).

#### 7.7.2 Back and Done
- **Done** (the main action, always on screen) sets `isEditing = false` on any screen. It closes an open edit sheet
  first.
- **Back** closes the innermost thing first: an open sheet, then on Home edit mode itself. In a room or in All rooms,
  back pops to the previous screen and edit mode stays (the architecture decision's default, §5.4). The top bar's back
  button does the same.
- **Why not "back acts as Done" in rooms** (spec pass 1, 5.2): edit mode is app-wide, and a room is entered while
  editing through "Open room" (below). Back must return to where the user came from without silently ending the mode.

#### 7.7.3 What each surface does in edit mode

| Surface | Tap | Long press (still) | Sideways / steeper drag |
|---|---|---|---|
| Card (every type, lock included) | opens `CardEditSheet` (spec 7.14) | picks it up (§7.7.4) | caught / page scrolls |
| Favourite on Home | `CardEditSheet` without Size | picks it up; a drop writes `Move(Favourites, …)` plus `Pin` if it was not pinned (layout §8.7) | as above |
| Hidden card (ghost) | its sheet, which offers Show | picks it up | as above |
| Room card in the room row | opens `RoomEditSheet` (spec 7.15) | picks it up; the row is the list | the row slides / page scrolls |
| Room tile in All rooms | `RoomEditSheet` | picks it up in two dimensions | page scrolls |
| Room-light bar, room-light disc | not operable | part of their room card or the room header | – |
| Group heading | the name turns into a field (spec 4.7) | nothing | – |
| Group grip (48 dp) | nothing | – | moves the group at slop (`groupGrip`) |
| Weather | `WeatherEditSheet` | nothing | – |
| Room name (Edit Room) | `RoomNameField` (spec 5.2) | text selection | – |
| Edit bar entries, New room link, edit header | their tap | nothing | – |
| Gaps, backdrop | nothing | nothing | page scrolls |

`RoomEditSheet` gains a first element: `QuietButton` "Open room" (`edit_open_room`), full width. It closes the sheet
and opens the room through the room transition, still editing. Everything else in the sheet stays as spec 7.15.

#### 7.7.4 Moving
- **Pick-up.** A still touch for the long-press time on a movable item, by stock `detectDragGesturesAfterLongPress`
  on the list.
  - A sideways drift past slop is consumed by the card's caught-sideways `draggable`, and a vertical one by the page,
    so `awaitLongPressOrCancellation` cancels and nothing lifts.
  - On pick-up: `Haptics.dragStart`, and the lifted appearance (spec 3.15). The drop slot appears at the item's own
    place.
- **Following the finger.** The lifted item is drawn at the finger's offset (`graphicsLayer`, `zIndex(1f)`).
- **Slot rule** (`slotAt`, computed by `:app` from the layout being shown):
  1. The candidate is the item under the lifted item's centre.
  2. On a card, the slot is before it if the centre lies in its first half in reading order (the start half, mirrored
     in RTL), else after it.
  3. On a hole (the empty half line before a wide or large card), the slot is at the end of that line.
  4. On a group heading, the slot is at the start of that group if the centre is in the heading's lower half, else at
     the end of the group above.
  5. On an empty group's drop slot (spec 3.15), the slot is in that group.
  6. Favourites and rooms have one size each, so only rules 1 and 2 apply there.
- **Dwell.** The slot moves to a new candidate only after the candidate has stayed the same for
  `Timing.dropSlotDwell`. Then `Haptics.dragSlot` plays and the neighbours animate with `Motion.reorder`. Wide and
  large cards may change lines then. That is the visible "making room" (§5.3).
- **Scrolling during a move.**
  - Vertical lists scroll inside `Sizes.dragScrollZone` at up to `Sizes.dragScrollSpeed`, linear in depth.
  - The room row turns by one card after `Timing.rowTurnDwell` inside `Sizes.rowTurnZone`, then snaps as usual.
- **Drop.**
  - `Haptics.dragDrop`.
  - `onDrop` writes one edit step: the container's whole order, `Move(into, order, moved, placed)` (layout §8.7). A
    drop across groups writes two `Move`s in one step.
  - The screen keeps its local order until the next `HomeLayout` arrives, so the card never jumps back for a frame.
  - A drop on the item's own slot writes nothing.
- **Moving to another room** is the Room row of `CardEditSheet` (spec 7.19), never a drag across screens.
- **Groups** move by their grip only, vertically among the room's groups, with the same dwell, haptics and step.
- **Non-drag paths** (WCAG 2.5.7) are the custom actions:
  - cards and rooms: "Move earlier" / "Move later";
  - groups: "Move up" / "Move down".
  - Each writes the same `Move` one position away, as one edit step.

#### 7.7.5 The other edit verbs (all in place, all one edit step each)
- **Resize:** `SizeChoice` in `CardEditSheet`, with the type's allowed sizes (spec 3.1).
- **Hide and show:** the sheet's buttons. Hidden items stay as ghosts in edit mode (spec 3.15).
- **Rename:**
  - cards: the sheet's Name field, stored when it loses focus or the sheet closes;
  - groups: in place;
  - rooms: `RoomNameField` and `RoomEditSheet`.
- **Icon and image:** the sheet's rows, with the system photo picker and `CropSheet`.
- **Add card:** `AddCardSheet`, a search over every control, auxiliary ones included (spec 7.21, 5.4).
- **New room, new group:** spec 7.18 and 5.5.
- **Pin:** the sheet's toggle row, or dragging a favourite.
- **Backdrop and accent:** `BackdropSheet` (spec 7.16). The accent applies app-wide at once. Each choice is one step.
- **Reset:** `ResetSheet` (spec 7.17) for Home or Everything, or for one room; Reset card in the card edit sheet.
  - Choosing a row applies the reset at once as one undo step. There is no dialog.
  - The sheet's note becomes "Undo brings it back." (`edit_reset_note`).

#### 7.7.6 Undo
- **Edit header.**
  - Home: "Edit Home", then an `IconButton` with `icon_undo`, then "Done".
  - Edit Room: back, then Undo, then Done.
  - Undo has a 48 dp target. It is disabled (`Alphas.disabledControl`) when `canUndo` is false. TalkBack reads
    "Undo", and "dimmed" when disabled.
  - A tap calls `App.undo()` with `Haptics.undo`.
- **Undo line.** Spec 8.14's undo line stays as specified: "Living Room reset · Undo" for `Timing.undoDwell` after a
  hide, show, reset, add, create or move to another room. Its Undo calls the same `App.undo()`.
- **Scope.** The latest of up to 20 edit steps, across every screen, kept across Done and restarts (§7.3). There is no
  redo.
- **Undo outside edit mode:** none. Undo is part of edit mode.

### 7.8 Haptics (spec foundations 13 gains these rows; constants verified, §5.1)

| Token | Interaction | API 34+ | API 30–33 | API 29 |
|---|---|---|---|---|
| `Haptics.editStart` | a long press opens edit mode | `LONG_PRESS` | `LONG_PRESS` | `LONG_PRESS` |
| `Haptics.brightnessStep` | a drag crosses a `Steps.brightness` boundary | `SEGMENT_FREQUENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.brightnessEnd` | a drag reaches 0 % or 100 % (in place of the step) | `SEGMENT_TICK` | `CONTEXT_CLICK` | `CONTEXT_CLICK` |
| `Haptics.holdTick` | the hold passes a tick; a tap on a hold surface | `SEGMENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Haptics.holdDone` | a hold completes | `CONFIRM` | `CONFIRM` | `LONG_PRESS` |
| `Haptics.holdCancel` | a hold ends early after the reveal | `REJECT` | `REJECT` | `CLOCK_TICK` |

The existing `Haptics.dragStart`, `dragSlot`, `dragDrop`, `undo`, `toggleOn`, `toggleOff`, `notConnected` and `run`
are used as named above. A tap that toggles a light still plays `toggleOn` / `toggleOff`. A brightness drag plays only
the two rows above. No haptic plays for a caught sideways drag or for scrolling.

### 7.9 TalkBack and other services

| Element | Role, state | Click | Long click | Custom actions |
|---|---|---|---|---|
| Light card, room-light bar (spec 3.5, 4.6) | Switch; "on, 75 percent" | toggles | "Edit" (`edit_enter_action`) → edit mode | Brighter, Dimmer (±`Steps.brightness`; Brighter on an off light turns it on at 10 %), Details |
| Every other card outside a sheet | as spec 3.x | its action | "Edit" | as spec 3.x |
| Lock card | Button; "Front Door Lock, locked" | **no label** (TalkBack says "double-tap to activate"); activating explains, and the hint text is a polite live region | **"Unlock" / "Lock"** (`card_unlock_action`, `card_lock_action`). TalkBack's double-tap-and-hold runs the real hold. A service's `ACTION_LONG_CLICK` opens `HoldConfirmSheet` | "Unlock" / "Lock" → `HoldConfirmSheet`; **"Edit"** → edit mode |
| Garage door, gate | as lock, with "Open" / "Close" | as lock | "Open" / "Close" | "Open" / "Close" → `HoldConfirmSheet`; "Edit" |
| Cards inside sheets | as above | as above | none | as above, without "Edit" |
| First-start hint | its text | – | "Edit" → edit mode | "Dismiss" |
| Card in edit mode | Button; "<name>, <size>, hidden" | "Change" → `CardEditSheet` | none (TalkBack's double-tap-and-hold picks it up, and TalkBack delegates the drag) | spec 3.15: Move earlier, Move later, sizes, Hide/Show, Pin/Unpin |
| Room card in edit mode | Button | `RoomEditSheet` | none | Move earlier, Move later |
| Group heading in edit mode | heading | rename | none | Rename, Move up, Move down |
| Undo | Button "Undo", disabled state | undo | – | – |

This corrects spec 3.13, where "Role Button with the action label 'Unlock'" would make TalkBack say "double-tap to
unlock" while the double-tap only explains.

### 7.10 "Remove animations"
- `Motion.editEnter`, `Motion.reorder` and `Motion.holdDrain` become cuts. `animateItem` gets `snap()` from the same
  `MotionDurationScale` check the room transition uses.
- The hold's progress keeps drawing, because it shows time, not decoration (§7.3).
- The dwell and every haptic stay.

### 7.11 Edge cases

| Case | Behaviour |
|---|---|
| "Rest, then slide" on a light card (Hue habit) | Under the long-press time: brightness. At or past it: edit mode opens, brightness unchanged, nothing lifts (`press-500ms-then-slide-proposed.log`) |
| "Touch, pause, scroll" anywhere | Edit mode may open; nothing is moved or stored (A3) |
| A long press on a lock meant to open edit mode | The track appears at 100 ms; lifting before the hold completes sends nothing ("Hold to unlock"). Edit mode comes from any other spot, from the hint, or from TalkBack's "Edit" action |
| Lock card hit by the first touch of a scroll | The track does not appear if the scroll claims within 100 ms. A slower start shows the track, and the scroll cancels it with the drain (no command) |
| A fling, then a tap | The tap only stops the fling |
| Two lights dragged with two fingers | Independent drags, one `ValueDragState` each |
| A state report arrives during a drag | Ignored for display until release; R5 to R7 reconcile afterwards |
| The connection drops during a drag | The local fill stays; the final send fails as R9 says; the card shows error and returns to the last known state |
| A lock jams while held | The hold completes or is cancelled by its own rules; the state line shows Jammed as reported |
| The lock's state changes during a hold (someone unlocks at the door) | `holdMillis` and the command are fixed at the down, from the state then. At completion, if the state now already equals the target, nothing is sent |
| Rotation, process death during a gesture | The gesture ends; a hold sends nothing; a brightness drag keeps what was already sent; edit mode, the open edit sheet (`EditState`) and undo come back |
| Edit mode open, then the app is closed | `isEditing` is restored with the back stack (architecture). After a cold start, edit mode is off; undo is still there |
| Undo after a device was removed | The restored change list holds the change; it is dormant (layout §8.7) and applies if the device returns |
| An image referenced only by an undo step | Kept until that step falls off the 20 or the record is dropped |
| A drag of the only card in a group | Allowed; the group then shows its empty drop slot (spec 3.15) |
| A drop onto a hidden room's ghost | Not a slot: hidden rooms are ghosts, and `slotAt` skips them; their sheet offers Show |
| 200 % font | One column (spec 3.2): the slot rule uses only "before or after" along y; the room row and the hold are unchanged; text in the edit header wraps, Undo and Done keep their targets |
| 30 rooms | The room row turns by dwell; All rooms is the comfortable place to move many rooms |
| Back gesture inside a move | Back is the system's; the move ends as a drop at the current slot only if the pointer was released, else it is cancelled and nothing is stored |
| TalkBack, Switch Access, keyboard | §7.9; keyboard Enter is the click; the lock has no keyboard path except its custom actions, by design |

### 7.12 Verification

- **Render harness specimens (phase 1, pass 2):**
  - `lockCard` with states `holdReveal`, `hold50`, `holdDone` and `drain`;
  - `lightCard` with states `dragging40` and `draggingFromOff`;
  - `editRoomMoving` with a mixed room of the grown instance: one small card dragged through six slot steps, one
    render per settled step;
  - `editHomeUndo`.

  Look at each. **Gate for integrating edit mode:** the `editRoomMoving` sequence shows no overlap, no hole under the
  lifted card, and the drop slot where the rule says. If it does not, the move list goes back to the jury as a named
  departure.
- **Emulator scenarios (`:emulator-run`):**
  - `BrightnessScenario`: a drag on a light card and on the room-light bar, with frame statistics, and commands
    counted at the client;
  - `EditModeScenario`, acceptance 6:
    - long press, move within a group and across groups;
    - resize, hide, add any entity, create a room, pin;
    - reset, undo after Done, restart, then check the state is kept;
    - frame statistics during the move;
  - `LockScenario`:
    - a tap, a 0.5 s release and a full hold on the tidy instance's lock, with commands counted;
    - a long press on the lock, with no edit mode.
- **Upgrade check:** on every Compose bump, rerun the angle sweep (option 2's `angle-sweep` scenario, ported to
  `:emulator-run`). The 30° bound is a private constant.
- **Check on a real phone** (handover):
  - slop and tap drift on light cards;
  - one-stroke reach (F6);
  - the hold times at Short, Medium and Long;
  - haptic strength per row of §7.8;
  - TalkBack's spoken hint on the lock ("double-tap and hold to unlock") and the real hold under TalkBack;
  - rest-then-scroll on Home;
  - edge drags with gesture navigation;
  - the dwell in a mixed room.

## 8. Risks and mitigations

| Risk | Mitigation |
|---|---|
| The 30° bound is a private Compose constant and may change | Upgrade check in §7.12. If it changes, the arbitration is still Compose's own, and only the sweep's numbers move |
| One-stroke reach: from the centre of a right-column small card, one stroke from off reaches about 57 % (F6) | A second stroke reaches either end. A tap turns on at the last brightness. If the phone check finds it confusing, A6's per-stroke gain (about 5 lines in `ValueDragState`) is the prepared fallback, at the cost of the fill edge running ahead of the finger |
| Mixed-size reflow during a move looks restless (one step in four or five with 25–40 % wide cards) | The dwell limits it to deliberate pauses. Neighbours animate. The render-harness gate decides before integration. The named fallback goes to the jury, not silently into code |
| Edit mode opens by accident (resting thumbs) | It changes nothing in Home Assistant, stores nothing until an edit, and Done is the main action. Use telemetry is not available (no analytics), so the phone check logs the rate during ordinary scrolling |
| A user long-presses a lock to edit it and keeps holding | The track and "Keep holding" show at 100 ms, the first tick at 300 ms, and completion only at 1.2 s, with every margin above the user's own long press. TalkBack users hear "double-tap and hold to unlock" |
| The undo record grows (20 steps of a heavy layout, up to about 620 KiB measured by option 2) | Encoding on IO, conflated writes (architecture). If cold-start decode time on the grown instance exceeds its budget, the undo list is written to a second file in the same commit order, and only the latest step is decoded eagerly |
| Undo after days restores something the user forgot | Every undo is visible in place, and the undo line names what returned. Reset still exists. The limit of 20 steps keeps it short |
| Brightness is not discoverable | The fill itself invites it (E). The light sheet's slab offers the same drag with a visible knob. The first-start hint stays about edit mode, as the jury ruled |
| The lock hold and the room transition both act on a room card's neighbours | They never share a surface: hold surfaces are cards, never room cards |

## 9. What this asks of others

- **Spec pass 2:**
  - components 0.3 is written from §7.1 to §7.6;
  - the tokens in §7.2 and the haptics in §7.8;
  - spec 3.13 TalkBack row (§7.9);
  - spec 3.13 "at touch-down" becomes "at `Timing.holdReveal`";
  - spec 4.7 keeps the grip, with `groupGrip`;
  - spec 5.2 back rule (§7.7.2);
  - spec 7.13 gains a code `Field` (number keyboard) when `needsCode`;
  - spec 7.15 gains "Open room";
  - the edit header gains Undo (spec 5.1, 5.2);
  - `RoomTile` gains its edit-mode state (as `RoomCard` 4.1, edit mode row).
- **Copy:**
  - `home_hint` → "Touch and hold here to change things." / „Hier gedrückt halten, um etwas zu ändern.“
  - `edit_reset_note` → "Undo brings it back." / „Mit Rückgängig holst du es zurück.“
  - new `edit_enter_action` "Edit" / „Bearbeiten“;
  - new `edit_open_room` "Open room" / „Raum öffnen“;
  - new `sheet_code_placeholder` "Code" / „Code“.

  The German goes to the copy pass.
- **Architecture decision:**
  - `finishEditing()` and `withoutUndo()` are removed;
  - `App.change(step)` and `send(…, isUse)` are added;
  - the `LayoutChangeRecord` undo row reads "at most 20, kept across Done and restarts";
  - `BackdropImages` keeps files that an undo step refers to;
  - the risk row "cleared on Done" no longer applies.
- **Layout decision:** `LayoutChangeRecord.with(step)`, `reset`, `undone` and `canUndo` as §7.3. Undo steps are
  compacted lists, like `changes`.
- **`:ha-client`:** `Capabilities.needsCode`.

## 10. Glossary additions proposed

Accepted into `glossary.md` on 2026-12-01, merged into fewer rows, with the changes to existing rows. `EditState` holds the open **edit sheet**, the glossary's term for any sheet opened in edit mode. `LockConfirmSheet` became `HoldConfirmSheet`, because it also serves garage doors and gates (Cover cards), and `Timing.hintDwell` became `Timing.stateLineDwell`, because "hint" names only the first-start hint.

The glossary is not edited here. Each row below is proposed for a workspace commit "Add <term> to glossary" before
code uses it.

| Term (code form) | Meaning | German UI | Forbidden |
|---|---|---|---|
| **Hold surface** (`Modifier.hold`, `HoldState`) | A card that is operated only by hold: lock, garage door, gate. A long press there runs the hold and never opens edit mode | – | lock zone, safe card |
| **Hold track** (`holdTrack`, `holdProgress` roles; `Timing.holdReveal`) | The outline along a held hold surface that shows the hold's progress with three ticks. It is never a fill | – | ring (for this), progress bar, fill (for this) |
| **Pick up** (`onPickUp`; `MoveState`, `Modifier.move`, `Modifier.moving`) | In edit mode, a still touch that lifts a card, room card or room tile to move it. A group is picked up by its grip | – | grab, lift (in code), drag start (except the haptic constant) |
| **Drop slot** (`MoveState.slot`, `Timing.dropSlotDwell`) | Where a picked-up item will land, drawn as an empty outline of its size | – | placeholder, target, gap, hole (for this) |
| **Grip** (`groupGrip`) | The 48 dp handle at the end of a group heading in edit mode that moves the group | – | handle (for this), drag handle |
| **Edit header** | The top row in edit mode: the screen's edit name, Undo and Done | – | toolbar, action bar |
| **Edit bar** (`EditBar`) | The bar at the bottom in edit mode with its entries and the undo line (spec 8.14) | – | bottom bar, toolbar, tab bar |
| **Edit step** | One user action in edit mode and everything it writes; it is one undo step | – | transaction, batch, operation |
| **`EditState`** | The open edit sheet of a screen entry, saved with the entry | – | edit mode (for this), editor state |
| **Value drag** (`ValueDragState`, `Modifier.valueDrag` inside `cardInput`) | Setting brightness or volume by a sideways drag across a surface, relative to its width | – | slider (except the TalkBack class), scrub, swipe |
| **Caught sideways drag** (`catchSideways`) | A sideways drag on a card without a value drag, taken so that it neither toggles the card nor scrolls anything | – | swallow, guard, no-op drag |

Changes to existing rows:
- **Tap, long press, hold:** "A long press anywhere opens edit mode" → "A long press anywhere on Home, a room or All
  rooms, except on a hold surface and inside sheets, opens edit mode. In edit mode a long press picks up."
- **Undo:** "dropped when edit mode is left" → "kept when edit mode is left and across restarts; dropped with the
  changes at sign-out or for a new server."
- **Edit mode:** add "It is one value for the whole app."
- **Composables naming row (section 3):** "Edit mode is a mode of `HomeScreen` and `RoomScreen`" → "… of `HomeScreen`,
  `RoomScreen` and `AllRoomsScreen`".
- **Open point 1 (lock card gesture)** is settled by this decision.

## Appendix A: `droprule.py` (Python 3, standard library; `python3 droprule.py`)

```python
# Drop rules for in-place moves in a 2-column grid with small (1) and wide/large (2) cards, no dense packing.
# free: every insertion index is a slot (the challenge's reflow.py baseline).
# keep: a slot is allowed only if no OTHER wide/large card changes its line against the layout at pick-up,
#       and a dragged wide/large card only lands at a line start (it never splits a pair of small cards).
import random
def place(sizes):
    row = col = 0; cells = []; holes = 0
    for s in sizes:
        if col + s > 2: holes += 2 - col; row += 1; col = 0
        cells.append((row, col)); col += s
        if col == 2: row += 1; col = 0
    return cells, holes
def layouts(sizes, i):
    n = len(sizes); ids = [x for x in range(n) if x != i]
    out = []
    for j in range(n):
        order = ids[:j] + [i] + ids[j:]
        cells, holes = place([sizes[x] for x in order])
        out.append((dict(zip(order, cells)), holes))
    return ids, out
def allowed(sizes, i, rule):
    ids, outs = layouts(sizes, i)
    home = dict(enumerate(place(sizes)[0]))
    ok = []
    for j, (pos, holes) in enumerate(outs):
        if rule == "keep":
            if any(sizes[x] == 2 and pos[x][0] != home[x][0] for x in ids): continue
            if sizes[i] == 2 and pos[i][1] != 0: continue
        ok.append(j)
    return ids, outs, ok, home
def stats(rule, pw, rooms=2000, seed=7):
    rng = random.Random(seed); steps = []; reach = []; slots = []
    for _ in range(rooms):
        sizes = [2 if rng.random() < pw else 1 for _ in range(rng.randint(6, 12))]
        for i in range(len(sizes)):
            ids, outs, ok, home = allowed(sizes, i, rule)
            lines = {home[x][0] for x in range(len(sizes))}
            reached = {outs[j][0][i][0] for j in ok}
            reach.append(len(lines & reached) / len(lines))
            slots.append(len(ok) / len(outs))
            for a, b in zip(ok, ok[1:]):
                p1, h1 = outs[a]; p2, h2 = outs[b]
                moved = [x for x in ids if p1[x] != p2[x]]
                jumps = [x for x in moved if sizes[x] == 2 and p1[x][0] != p2[x][0]]
                steps.append((len(moved), len(jumps) > 0, h1 != h2))
    m = len(steps)
    return (sum(s[0] for s in steps)/m, 100*sum(s[0] >= 3 for s in steps)/m, 100*sum(s[1] for s in steps)/m,
            100*sum(s[2] for s in steps)/m, 100*sum(reach)/len(reach), 100*sum(r == 1 for r in reach)/len(reach),
            100*sum(slots)/len(slots))
print("rule  mix        moving  >=3 %  line-jump %  hole-change %  lines-reachable %  all-lines %  slots-allowed %")
for pw, label in ((0.0, "all small"), (0.25, "25 % 2-col"), (0.4, "40 % 2-col")):
    for rule in ("free", "keep"):
        r = stats(rule, pw)
        print(f"{rule:5s} {label:10s} {r[0]:6.2f} {r[1]:6.1f} {r[2]:11.1f} {r[3]:13.1f} {r[4]:17.1f} {r[5]:11.1f} {r[6]:14.1f}")
```

## Amendments

### 2026-12-01: what makes a lock need a code (7.3)

7.3's `Capabilities.needsCode` is true when the lock reports a `code_format` **and its registry entry has no `options.lock.default_code`**, as Home Assistant's frontend decides (`src/data/lock.ts`, `callProtectedLockService`: `attributes.code_format && !options.lock.default_code`). Was: "true when the lock reports a `code_format`". Reason: with a default code set, Home Assistant adds it itself (`lock/entity.py` `add_default_code`), so asking the user would be a needless step. Built in dev 3089b36; sources in `evidence/app-core/follow-ups.md` section 4.
