# Option 1: Android's own grammar. Device Controls brightness on the whole card, Quick Settings edit mode in place

Decision: **Brightness and edit-mode interaction**. Proposer 1 of 3. Angle: the conventional, proven approach that mature Android apps and the Android team recommend today. Seed: brightness by horizontal drag across the whole card surface (the fill shows the brightness); edit mode as an in-place mode of the same screens with handles and a bottom bar.
Written 2026-11-30. Evidence: `evidence/brightness-and-edit-mode/option-1/`. It holds a runnable Compose 1.13.0 prototype on Robolectric with 18 injected-touch scenarios and their logs, and `sources.txt` with every source line relied on.

## In one paragraph

Copy what Android already ships for the same two jobs. For brightness, copy **Device Controls**, Android's own smart-home tiles in SystemUI. A tap toggles. A horizontal drag anywhere on the card changes brightness *relative* to where it was, so the whole card width is the whole range. The fill under the finger moves exactly as far as the finger, nothing jumps when the drag starts, and dragging an off light switches it on. For edit mode, copy **the Compose Quick Settings edit mode of Android 17**. It works in place: a tap selects, a selected card gets a size handle, a long press picks a card up and the same touch moves it, and a bar offers Undo and Reset. Undo is a capped stack of snapshots. Arbitration is left to the platform. Compose 1.13's nested-drag rule hands a gesture to the horizontal brightness drag only within 30° of horizontal, and to the vertical page in every other case. A scrolling page catches the touch that stops it. Long press and tap come from the standard detectors, with one platform rule added: as in `android.view.GestureDetector`, moving past touch slop cancels a pending long press. The lock is the one exception to "long press anywhere". On a lock card, pressing and holding operates the lock, with progress from touch-down. Edit mode for that card is one long press away anywhere else, and TalkBack offers it as the card's long-press action. The prototype ran every one of these rules against real Compose code and found two defects, both now fixed (§9.2).

## 1. The gesture grammar

One table fixes what every touch does. "Slop" is the platform touch slop (`ViewConfiguration.TOUCH_SLOP = 8` dp in AOSP, overlaid per device). "Long press" is the platform timeout, `DEFAULT_LONG_PRESS_TIMEOUT = 400` ms, or the user's "Touch & hold delay" (`Settings.Secure.LONG_PRESS_TIMEOUT`), read through `LocalViewConfiguration`.

| Element | Tap | Horizontal drag (≤ 30° from horizontal) | Vertical or steeper drag | Long press (still within slop) | Hold |
|---|---|---|---|---|---|
| **Light card** (dimmable) | toggles | brightness, relative, from any point of the card | scrolls the page | edit mode opens and the card is picked up; moving without lifting moves it | – |
| Light card that cannot dim, and every other card except lock | operates (toggle, run, open/close) | nothing (the page does not scroll sideways) | scrolls the page | as above | – |
| **Lock card** | hint "Hold to unlock" in the card's state line, a reject haptic | nothing | scrolls the page, the hold is cancelled | (no edit mode: the hold is running) | **operates the lock**: 600 ms to lock, 1,500 ms to unlock |
| **Room card** (in the room row) | opens the room | slides the room row | scrolls the page | edit mode opens | – |
| Room-light switch on the room card | switches the room light | slides the room row | scrolls the page | edit mode opens | – |
| **Room light** at the top of the room (64 dp bar) | switches the room light | brightness of all the room's lights, relative | scrolls the page | edit mode opens | – |
| Header, status line parts, weather, gaps, page background | status part opens the devices concerned; elsewhere nothing | nothing | scrolls the page | edit mode opens | – |
| Details target of a card (its own 48 dp corner target, conflict C2) | opens the details sheet | as the card | scrolls | edit mode opens | – |
| **In edit mode:** card | selects it | nothing | scrolls the page | picks it up to move | – |
| In edit mode: grip handle (48 dp, where the details target was) | selects | moves the card at once | moves the card at once | moves | – |
| In edit mode: size handle (selected card only) | – | resizes (snaps to Small, Wide, Large) | resizes | – | – |
| In edit mode: room card | opens the room, still in edit mode | slides the row | scrolls | picks it up to reorder the rooms | – |
| In edit mode: background | clears the selection | – | scrolls | – | – |

Three platform rules decide every conflict, and none is invented here:

1. **The first detector over its threshold wins, and the loser gives up.** Orientation-locked slop counts only the main axis (`TouchSlopDetector`: `inDirection = finalChange.mainAxis().absoluteValue`). A detector whose change was consumed returns null (`if (dragEvent.isConsumed) return null`). Children see the Main pass first ("leaf nodes take precedence over their parents"). The tap and long-press detectors cancel when something consumes the pointer.
2. **Nested drags are arbitrated by angle.** When the brightness drag (a horizontal `draggable`) crosses slop inside the vertically scrolling page, Compose 1.13 measures the gesture angle. The drag yields to the waiting parent unless the angle is within `HorizontalAngleUpperBounds = 30`° of horizontal (`Draggable.kt`, `isDragAngleAlignedWithOrientation`). The prototype confirmed it: brightness at 10° from horizontal, page scroll at 30°, 40°, 44°, 46°, 50°, 60° and 80° (`logs/angle-sweep.log`). This is the safe bias for a child-proof home. A scroll is never read as brightness, which is the Home Assistant complaint "users move sliders while scrolling" [HA S53 in the reference study].
3. **A moving page catches the touch.** While the page or the room row is scrolling or flinging, `scrollable` starts dragging immediately and consumes the down in the Initial pass (`shouldScrollImmediately() = isScrollInProgress || overscroll in progress`). A tap that stops a fling therefore never toggles a light or opens a room (`logs/fling-then-tap.log`, `logs/tap-while-row-settles.log`).

One rule is added, taken from the platform's View-world detector. Compose's `awaitLongPressOrCancellation` cancels only on consumption or leaving the bounds. A slow 30 dp sideways slide on a switch card, which nothing consumes, therefore still became a long press and opened edit mode (`logs/slow-move-switch-before-slop-rule.log`). `android.view.GestureDetector` cancels the pending long press once movement passes slop (`removeMessages(LONG_PRESS)` when `distance > slopSquare`). Our long-press wait does the same (§2.3), and the slide no longer opens edit mode (`logs/slow-move-switch.log`).

## 2. Mechanism

### 2.1 Where the code lives

| Place | Holds | Lines (estimate) |
|---|---|---|
| `:design`, `component/BrightnessDrag.kt` | `Modifier.brightnessDrag(...)` | 60 |
| `:design`, `component/LongPress.kt` | `awaitLongPressWithinSlop`, `Modifier.editOnLongPress`, `Modifier.moveOnLongPress` | 90 |
| `:design`, `component/Hold.kt` | `Modifier.hold(...)` and the hold fill | 80 |
| `:design`, card and room-card components | edit decorations: outline, grip, size handle, hidden state, lifted state; the semantics of §2.8 | 250 |
| `:design`, `component/EditBar.kt` | the bar and its buttons | 120 |
| `:layout`, `UndoHistory.kt` | snapshot stack (pure Kotlin, `@Serializable`) | 50 |
| `:app`, package `edit` | `EditSession`, reorder in grids and in the room row, the sheets (card, add card, new room, new group, backdrop and accent, reset), `UndoHistoryStore` | 1,250 |
| `:app`, `home` and `room` | wiring of the modifiers into `HomeScreen` and `RoomScreen` | 100 |
| `:emulator-run`, `EditModeScenario`, `BrightnessScenario` | acceptance item 6 and frame statistics during a brightness drag and a move | 150 |

About 2,000 lines of Kotlin. No new dependency: `draggable`, `anchoredDraggable`, `LazyVerticalGrid`, `Modifier.animateItem`, `HorizontalPager`, the semantics API and `LocalHapticFeedback` are in foundation and ui 1.13.0, which the skeleton already has. The sheets, text field and segmented buttons are Material 3 1.5.0 components themed by `:design`.

### 2.2 Brightness on the card

```kotlin
// :design. brightness and the callbacks use 0f..1f; the card never names a percentage type.
@Composable
fun Modifier.brightnessDrag(
    enabled: Boolean,                   // false if the light cannot dim, while editing, or while unavailable
    brightness: () -> Float,            // what the card shows now, read only in the draw phase
    onBrightnessChange: (Float) -> Unit,
    onBrightnessChangeFinished: (Float) -> Unit,
): Modifier
```

- Built on `Modifier.draggable(state, Orientation.Horizontal, enabled, reverseDirection = isRtl, onDragStarted, onDragStopped)` and `onSizeChanged` for the card width. The delta rule is Device Controls': `new = (old + delta / cardWidth).coerceIn(0f, 1f)` (`ToggleRangeBehavior.onScroll`: `ratioDiff = -xDiff / v.width`). `draggable` delivers the first delta after subtracting the slop, so the fill does not jump when the drag starts. The prototype's drag from 60 % sent 61 % first (`logs/drag-from-on.log`).
- **From off**, the drag starts at 0. As soon as the brightness is above 0 the card turns on, which is Device Controls' rule: "If the current level is at the minimum and the user is dragging, set the control to the enabled state". A finger can travel beyond the card's edge and still drag, because a pointer stays with the chain it first hit. A small card in the left column therefore reaches 100 % by dragging across the second column.
- **To off**, the drag ends at 0 %. During the drag 0 % is not sent; on release at 0 the card sends `TurnOff` (`logs/drag-to-off.log`). Home Assistant would also turn the light off for `brightness_pct: 0` ("If brightness is set to 0, this service will turn the light off", `light/services.py`), but the explicit command is clearer in `HomeMapping`.
- **Commands.** Every whole-percent change emits `Command.SetBrightness(controls, percent)`. `HomeMapping` sends it as `call_service` `light.turn_on` with `brightness_pct` and `target.entity_id`; Home Assistant computes `round(255 * brightness_pct / 100)` (`light/helper.py`). The architecture options already say one command per control in flight, with the latest value replacing the queued one (option 1 "R2 Latest wins", option 3 "conflates per control"). `call_service` runs with `blocking=True`, so the reply comes when the integration has finished, and that throttles to the speed of the device's network. The prototype's stand-in server answered in 120 ms and spaced commands 150 ms apart. A 400 ms drag then sent four commands, the last being the final value (`logs/drag-from-on.log`). The lamp follows the finger live, as in Hue, instead of only on release as Device Controls and Home Assistant's own slider do (`ha-control-slider.ts`: `value-changed` on `panend`). If the device run shows a mesh suffering, committing only on release is one changed line.
- **What the card shows.** The drag value wins over the pending value, and the pending value wins over the reported one. After release, the architecture's pending overlay holds the final value until Home Assistant reports a state change carrying our command's context id (`call_service` returns `{"context": …}`; each `subscribe_entities` diff carries `"c"`), or the timeout turns it into an error. Reports that arrive during the drag never move the fill under the finger.
- **No recomposition per frame.** The fill reads `brightness()` in `drawBehind`. Only the small text that shows "55 %" while dragging recomposes. In the prototype the card recomposed 0 times during a drag and the text 14 times (`logs/drag-from-on.log`).
- **Haptics**, from Device Controls (`ControlActionCoordinatorImpl.drag`): `SegmentFrequentTick` for each whole percent crossed, at most one per input event, and `SegmentTick` on reaching 0 % or 100 %. The documentation names this case: SEGMENT_FREQUENT_TICK is for "individual percentages … expected to be very soft".
- **The room light** at the top of a room uses the same modifier. It shows the mean brightness of the room's lights that are on, which is Home Assistant's own rule for light groups (`group/light.py`: `reduce_attribute(on_states, BRIGHTNESS)`). Its command lists every light of the room. Home Assistant drops `brightness` for lights that cannot dim (`filter_turn_on_params`), so one command serves a mixed room.
- **Room cards carry no brightness** (conflict C3). They sit in the sideways room row, so a horizontal drag there belongs to the row. Light cards never sit in a sideways row: favourites are a wrapping grid. If the design specification wants a sideways favourites row, this option does not work there.
- **System back gesture.** A drag that starts inside the system gesture inset at the screen's left or right edge goes to back, not to the card. The platform's advice is not to exclude broad regions: "It is not necessary for an app to register exclusion rects for broadly spanning regions … Mark an exclusion rect when interacting with a view requires a precision touch gesture in a small area" (`View.setSystemGestureExclusionRects`). The brightness drag works from every other point of the card and is relative, so no exclusion is registered.

### 2.3 Long press, and how edit mode opens

```kotlin
// :design
suspend fun AwaitPointerEventScope.awaitLongPressWithinSlop(down: PointerInputChange): LongPressResult
// LongPress after viewConfiguration.longPressTimeoutMillis still within viewConfiguration.touchSlop;
// Tap if released earlier; Moved if it went past slop, was consumed, or left.

@Composable fun Modifier.editOnLongPress(onEdit: () -> Unit): Modifier        // header parts, weather, room cards, room light, background
@Composable fun Modifier.moveOnLongPress(                                      // every card
    enabled: Boolean, onLongPress: () -> Unit, onMove: (Offset) -> Unit, onMoveFinished: () -> Unit,
): Modifier
```

- `awaitLongPressWithinSlop` is Compose's `awaitLongPressOrCancellation` plus GestureDetector's slop rule. It is 25 lines (prototype `awaitStillPress`, `Gestures.kt`). It also checks consumption in the Final pass, as Compose's version does, so a brightness drag or a scroll that wins cancels it.
- **Cards** use `clickable` for the tap and, after it in the chain, `moveOnLongPress`. Being later in the chain, `moveOnLongPress` sees each event first in the Main pass. After a long press it consumes the rest of the gesture, the release included, so `clickable` never turns a long press into a toggle (`logs/long-press-light.log`: edit mode at the timeout, no toggle). The same touch then moves the card without lifting the finger, as launchers do (`logs/long-press-then-move.log`: picked up at 548 ms, moved by (200, 150) px with the finger still down). Compose's documentation names this as the case for custom code: "you cannot use a modifier to react to a drag after long-press".
- **Everything else** uses `clickable` (if it has a tap) and `editOnLongPress`. The screen root carries `editOnLongPress` for gaps and the background, so the long press reaches every part of the screen that does not handle the touch itself (`logs/long-press-page.log`, `logs/long-press-status.log`; room cards in `logs/room-row.log`). Its down requires an unconsumed pointer (`awaitFirstDown(requireUnconsumed = true)`), so it never fires a second time under a card that already handled the long press.
- **Haptic**: `LongPress`, the same as `combinedClickable`'s default (`hapticFeedbackEnabled = true` performs `HapticFeedbackType.LongPress`) and Device Controls' `LONG_PRESS`.
- **What opens**: one edit mode for Home and every room (§2.5). If the long press was on a card, that card is selected and lifted. Otherwise nothing is selected. Within the next frame the cards get their outline and grip.

### 2.4 The lock: hold, and its coexistence with long press

```kotlin
// :design
@Composable fun Modifier.hold(
    enabled: Boolean, durationMillis: Long,
    onHoldStart: () -> Unit, onHoldCancel: () -> Unit, onHoldComplete: () -> Unit,
): Modifier
```

- **Semantics of the gesture.** A hold operates the lock: lock when unlocked, open or jammed; unlock when locked. It takes `LockHoldLock` = 600 ms to lock and `LockHoldUnlock` = 1,500 ms to unlock. Both are motion tokens in `:design`, and the values are proposals for the specification. Both are longer than the 400 ms long press, so an attempted long press on a lock card never operates it before the progress is clearly visible. "Open" (unlatch, `lock.open`) stays in the lock sheet behind its own hold. A lock with a `code_format` sends nothing on hold and opens the sheet for the code.
- **Progress from touch-down.** The timer starts at the down. The fill grows across the whole card from its start edge, the same visual language as brightness ("how far"), and the state line reads "Hold to unlock". Inside a scrolling page the first 100 ms are not drawn. That is Compose's own rule for pressed states: `TapIndicationDelay = getTapTimeout()`, applied when a scrollable parent is waiting (`hasWaitingParent()`) or the root sits in a scrolling View. A scroll that begins on the lock card therefore leaves no flash. This is within "Every tap shows effect within 100 ms".
- **Cancel.** Releasing early, moving past slop, or a scroll taking the pointer cancels the hold. The fill runs back in 200 ms with a `Reject` haptic and the hint (`logs/lock.log`: 600 ms released at 44 %, no command). There are `SegmentTick`s at ⅓ and ⅔ and `Confirm` at completion. After completion the hold consumes the rest of the gesture, so the release is no tap. The command then becomes pending as usual (Home Assistant reports `unlocking`, then `unlocked`).
- **A tap** shows the hint and sends nothing (`logs/lock.log`). Nothing dangerous sits behind a casual tap.
- **Coexistence with long press.** On the lock card's surface the hold owns the touch, so a long press there does not open edit mode. The prototype held a lock card past the long-press timeout without opening edit mode, then completed the unlock at 1,500 ms (`logs/lock.log`). Edit mode for the lock card is reached in three ways:
  1. a long press anywhere else (the page, another card, the header), after which the lock card is an ordinary card. In edit mode the hold is disabled, a tap selects, and a long press picks it up (`logs/edit-mode.log`: holding the lock for 1,600 ms in edit mode moved it and sent nothing);
  2. TalkBack's long-press action on the lock card, labelled "Edit" (§2.8);
  3. its grip, once edit mode is open.

  This is the one exception to "long press anywhere", and §7 states it as a weakness. It is the platform's rule that the innermost handler owns a touch, and a touch that may unlock the front door must never double as the touch that opens an editor.

### 2.5 Edit mode: state and screens

```kotlin
// :app, package edit. One per process, like the stores.
class EditSession(private val changes: LayoutChangeStore, private val undoStore: UndoHistoryStore) {
    val isEditing: StateFlow<Boolean>
    val canUndo: StateFlow<Boolean>
    fun edit()                                   // open edit mode (no-op if open)
    fun change(change: LayoutChange)             // records a snapshot, then stores the change
    fun reset(room: RoomId)                      // one undo step
    fun resetAll()                               // one undo step
    fun undo()
    fun finish()                                 // "Done": clears the history, deletes unreferenced backdrop files
}
// Per screen, in rememberSaveable: selected: CardTarget?, the move in progress, the open sheet.
```

- **One edit mode.** `isEditing` is one value for the whole app, not one per screen. A long press on Home or in a room opens it. A tap on a room card while editing opens that room, still editing. Back returns to Home, still editing. "Done" anywhere leaves it. The glossary's "Edit mode is a mode of `HomeScreen` and `RoomScreen`, not a screen of its own" holds: there is no destination. It is saved with the back stack (the architecture decision's saved-state mechanism), so rotation and process death keep it.
- **Back** closes the innermost thing first: an open sheet, then the selection, then edit mode, then the screen (`NavigationBackHandler`, as the architecture options already specify).
- **In place.** Cards keep their position, size and state colours. In edit mode a card gets a 1.5 dp outline, its grip replaces the details target in the same corner, and it no longer operates its device. Hidden cards, groups and rooms reappear in place as outlined, dimmed placeholders with a "hidden" mark, so Show is found where Hide was done (Direction A's idea, Hue's "Edit 'Home' tab"). Outside edit mode they are absent. Rooms that self-setup leaves out appear the same way, so Show can bring them back.
- **The edit bar** is docked at the bottom above the navigation inset. It shows icon and label, 48 dp targets, and at most five actions. "Done", the main action in the accent, sits at the top end of the header. The bar's content follows the selection:

| Where | Nothing selected | A card selected | The room header selected (in a room) |
|---|---|---|---|
| Home | Undo · Add card · New room · Backdrop · Reset | Undo · Size · Card · Pin/Unpin · Hide/Show | – |
| Room | Undo · Add card · New group · Backdrop · Reset room | Undo · Size · Card · Pin/Unpin · Hide/Show | Undo · Rename · Backdrop · Hide room · Reset room |

- **Edit mode changes nothing in Home Assistant.** It only stores `LayoutChange`s, so an accidental edit mode is harmless, and everything in it can be undone.

### 2.6 Each edit verb

Every verb has a tap path, because WCAG 2.2 SC 2.5.7 asks that "All functionality that uses a dragging movement for operation can be achieved by a single pointer without dragging". Each verb is one `LayoutChange` subtype (glossary "Edit verbs"). Which changes a reset drops is the layout-heuristics decision's.

| Verb | Direct manipulation | Tap path (also TalkBack and Switch Access) | Stored as |
|---|---|---|---|
| **Move** within a room or favourites, across groups | long press and drag, or the grip; neighbours slide aside; near the top or bottom edge the page scrolls | "Move earlier" / "Move later" custom actions on the selected card | `Move(card, room, group, after)` |
| Move to another room | – | Card sheet → Room | `Move` with the new room |
| Move a room in the room row | long press a room card and drag sideways; dwelling at the row's edge turns to the next card | "Move earlier" / "Move later" on the room card | `Move(room, after)` |
| Move a group | grip on the group heading | custom actions on the heading | `Move(group, after)` |
| **Resize** | size handle on the selected card, snapping to Small, Wide, Large | bar → Size: three segments | `Resize(card, size)` |
| **Hide** / Show | – | bar → Hide; on a hidden placeholder, Show | `Hide` / `Show` |
| **Rename** | – | bar → Card → Name (text field, the automatic name shown as its placeholder); room header → Rename | `Rename` |
| **Icon** and **image** | – | Card sheet → Icon (grid of the one icon family) / Image (system photo picker, `PickVisualMedia(ImageOnly)`), each with "Automatic" | `SetIcon`, `SetImage` |
| **Add card** | – | bar → Add card: a sheet with a search field over every control, auxiliary ones included. In a room the card lands at the end of the room and is selected; on Home it is pinned to the favourites | `AddCard` (room) or `Pin` (Home) |
| **Create a room** | – | Home bar → New room: a name field; the room appears at the end of the room row; cards are moved in through Card → Room or Add card | `CreateRoom` |
| **Create a group** | – | Room bar → New group: a name field; an empty group appears at the end and takes dropped cards | `CreateGroup` |
| **Pin** a favourite | reorder pinned favourites by drag | bar → Pin / Unpin | `Pin(card, after)` / `Unpin` |
| **Backdrop and accent** | – | bar → Backdrop: Automatic · From Home Assistant (the area picture, if there is one) · Choose photo (photo picker, then the crop that the palette decision specifies), and below it "Accent for the whole app" as swatches | `SetBackdrop`, `SetAccent` |
| **Reset** per room | – | room bar → Reset room: immediate, one undo step | drops the room's changes |
| **Reset** overall | – | Home bar → Reset → a confirmation dialog ("Reset everything to automatic?"), then one undo step | drops all changes |
| **Undo** | – | bar → Undo, enabled when there is something to undo | restores the previous snapshot |

**Move, in detail.** Rooms and favourites are `LazyVerticalGrid`s. This follows the AndroidX demo `LazyGridDragAndDropDemo.kt`, the Android team's reference for drag to reorder. The dragged card is drawn with `zIndex(1f)` and a `graphicsLayer` translation, and casts the one shadow with a function (the "lifted" elevation token). The other items use `Modifier.animateItem()`, so they slide aside as the local order changes. Within 64 dp of the top or bottom edge, a channel scrolls the grid by `scrollBy` in proportion to the depth. A `SegmentTick` marks each change of the target slot. On release the session stores `Move(card, room, group, after = the card before it in the new order)`, an anchor as in the layout options. Then the architecture's open point applies: "how edit mode holds a dropped card's position until the recomputed `HomeLayout` arrives". The screen keeps its local order until the next `HomeLayout` arrives and then drops it, so the card never jumps back for a frame. The room row is a `HorizontalPager`. Picking up a room card locks the move to the horizontal axis, and dwelling 400 ms within 48 dp of the row's edge scrolls by one card, the launcher convention for moving an icon to the next page.

**Resize, in detail.** Android 17's Quick Settings resizes through a handle on the selected tile, built on `AnchoredDraggableState` with two anchors (`ResizingState.kt`). Our three sizes span two axes: Wide grows sideways, Large grows down. The handle therefore uses `detectDragGestures`: the preview outline takes the size whose bottom-end corner is nearest the finger, among the sizes the card type allows. A `SegmentTick` marks each change of preview, and release stores `Resize`. Resizing back to the generated size deletes the change (layout decision). The bar's Size segments do the same in one tap.

### 2.7 Undo

- **Model**, from Quick Settings' `InfiniteGridSnapshotViewModel`: "Using [undo] will apply the most recent snapshot". Before every change and every reset, `EditSession` pushes the current `List<LayoutChange>` onto `UndoHistory`, skipping a duplicate of the top. Undo pops the top and writes it back with `LayoutChangeStore.replaceAll(snapshot)`. Snapshotting the whole list makes undo exact by construction: no inverse per verb, no index arithmetic against the compacted log. `LayoutChange` values are immutable, so a snapshot shares its elements and costs only a list of references.
- **Limit** `UndoLimit = 20` steps, the oldest dropped first. Quick Settings keeps 10; a room set up in one sitting easily takes more than 10 edits.
- **Scope.** One edit session, across Home and all rooms. "Done" clears it: `clearStack()` in Quick Settings is likewise "irreversible". After Done, the way back to automatic is reset. That is the brief's "can undo it" for what is older than the session.
- **Durability.** Quick Settings keeps its stack in memory. Ours must survive process death ("Rotation, process death and return from background lose nothing"), and the stack can exceed the 50 KB that saved state should stay under ("We recommend that you keep saved state to less than 50KB of data"). So `UndoHistoryStore` writes `edit_undo.json` with the persistence pattern the architecture decision fixes for `layout_changes.json`. It writes on every change, conflated, and deletes the file on Done. A typical history is 20 × 2 KB; a heavy user's worst case, 20 × 42 KB, is still a small file.
- **Backdrop images.** A reset or an undo can drop a `SetBackdrop` whose image file a later undo needs again. Files are therefore deleted only on Done: any file under `backdrops/` that no stored change references.
- **Confirmation only for overall reset.** Quick Settings' Reset has no dialog. Room reset follows it, because Undo is one tap away in the same bar. Overall reset gets one dialog, because it erases the most work and the next tap may be Done.

### 2.8 TalkBack, Switch Access, keyboard

| Element | What TalkBack reads and offers |
|---|---|
| Light card | name; state description "On, 55 %" / "Off" / "Unavailable"; double-tap toggles (`onClick`). Brightness is a range: `progressBarRangeInfo(0..100, steps = 9)` and `setProgress`. Compose then reports the node as a seek control and adds scroll forward/backward, which change it in 10 % steps. This is how Device Controls exposes its tile (RangeInfo plus `ACTION_SET_PROGRESS` on a clickable tile). Long-press action "Edit", read as "double-tap and hold to edit". Prototype: `logs/accessibility.log` |
| Lock card | name; "Locked" / "Unlocked" / "Jammed"; double-tap says "Hold to unlock" and does nothing; custom action "Unlock" or "Lock", in the actions menu (three-finger tap), never on the double-tap; long-press action "Edit" |
| Room card, room light, header parts | as their tap; long-press action "Edit" |
| Edit mode | the bar has `paneTitle` "Edit", so its appearance is announced (`announceForAccessibility` is deprecated); a card in edit mode: double-tap selects; custom actions "Move earlier", "Move later", "Size: Small / Wide / Large", "Hide"; the grip "Move <name>"; hidden placeholders "Hidden" |
| Keyboard and D-pad | `clickable` handles Enter; selected card: the same actions through the bar |

All haptics go through `LocalHapticFeedback` (`View.performHapticFeedback`), which "doesn't require the VIBRATE permission" and respects the user's touch-feedback setting. On API 29 to 33, `HapticFeedbackConstantsCompat` maps the API 34 constants to fallbacks: `TOGGLE_ON` and `SEGMENT_TICK` to `CONTEXT_CLICK`, `TOGGLE_OFF` and `SEGMENT_FREQUENT_TICK` to `CLOCK_TICK`.

| Interaction | Haptic |
|---|---|
| Tap toggles | `ToggleOn` / `ToggleOff` |
| Brightness drag | `SegmentFrequentTick` per percent, `SegmentTick` at 0 % and 100 % |
| Long press opens edit mode, picks up a card | `LongPress` |
| Move: target slot changes; resize: preview size changes | `SegmentTick` |
| Hold: ⅓, ⅔ / completion / early release or tap on the lock | `SegmentTick` / `Confirm` / `Reject` |

"Remove animations" (animator duration scale 0): the outline fade, the neighbours sliding aside and the fill running back become cuts. `animateItem` gets `snap()` as its placement spec, through the room-transition decision's `rememberAnimationsRemoved()`.

## 3. What the user sees, step by step

1. **Tap a light.** The card flips to on in the input event of the release; in the prototype the state changed at the release's timestamp, before any frame (`logs/tap.log`). The next frame draws it, and a toggle haptic plays. A 300 ms touch is still a tap (`logs/press-300ms.log`).
2. **Slide a finger sideways over a light.** After 8 dp the fill follows the finger exactly and "55 %" replaces the state line. The lamp follows, and the fill stays where the finger left it. If the slide is steeper than 30°, the page scrolls instead (`logs/angle-sweep.log`).
3. **Hold a finger still on any card for 400 ms.** A long-press haptic, outlines appear, and the card lifts. Moving now moves it; releasing leaves it selected with its size handle and the card bar.
4. **Hold the front door.** The card fills over 1.5 s with "Hold to unlock" showing. Letting go early runs the fill back and shows the hint again.
5. **Edit and undo.** Hide the coffee machine, rename the kitchen, reset the living room. Undo three times and all three are back. Tap Done and the history is gone; the changes stay.

## 4. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "Child-proof. One tile, one action. Large targets, image and icon before text, immediate feedback, nothing dangerous behind a casual tap." | The card body does one thing (toggle; the drag is the same action, "how much light"). Cards are main touch targets; handles and bar buttons are 48 dp; the bar leads with icons. Feedback within the input event. The lock needs 0.6 s or 1.5 s of deliberate hold with visible progress, and a tap only explains. A scroll never becomes brightness (30° rule), and a touch that stops a fling never toggles |
| "Flexible on demand. One edit mode changes everything automatic and can undo it." | One app-wide edit mode with every verb (§2.6), Undo for every step in the session, reset per room and overall for everything older |
| "Light (tap toggles, brightness on the card, colour and temperature in the sheet)" | Tap toggles; relative horizontal drag on the whole card; colour and colour temperature stay in the light sheet behind its own 48 dp target |
| "lock (press and hold only)" | Only a completed hold sends a lock command; a tap sends nothing; TalkBack's way is a custom action in the actions menu, deliberate by design |
| "A card shows its state with its whole surface." | The brightness fill covers the whole card. The hold progress uses the same fill. In edit mode the state colours stay; only an outline and two handles are added |
| "Edit mode, by long press anywhere: move, resize (small, wide, large), hide, rename, change icon and image, add a card (search over every entity), create a room or group, pin a favourite, choose backdrop and accent, reset to automatic per room and overall." | Long press opens it everywhere except on a lock card's surface (§2.4, §7). Every verb in §2.6, each with a tap path |
| "favourites, switchable in place" | Favourites are full cards with the same gestures, in a wrapping grid so the brightness drag never competes with a sideways row |
| "rooms as large cards sliding sideways with the next one showing, each with backdrop, name, temperature if known, lights-on count and a room-light switch" | The room row keeps its sideways drag: room cards carry no brightness; their room-light switch is a tap target; the prototype slid the row to the next room from a room card without any brightness or edit reaction (`logs/room-row.log`) |
| "Every tap shows effect within 100 ms." | Toggle in the release's input event and drawn in the next frame; press indication at most 100 ms (`TapIndicationDelay`); drag fill from the first post-slop event with no recomposition of the card |
| "switching gives haptics" | `ToggleOn` / `ToggleOff` on every switch, plus the table in §2.8 |
| "touch targets (48 dp minimum, 64 dp for primary controls)" | Cards and the room light are main touch targets of at least 64 dp; the room-light switch on the room card 64 dp; grip, size handle, bar buttons and the details target 48 dp |
| "TalkBack reads all main paths sensibly." | §2.8: toggle on double-tap, brightness as a range, edit mode as the long-press action, the lock as a custom action, every drag with a custom-action equivalent |

## 5. Cost

- **Code:** about 2,000 lines (§2.1), most of it the edit-mode sheets. The gesture core is about 230 lines in `:design`: brightness drag, the slop-aware long press, hold.
- **Complexity:** three small custom pointer detectors, each a documented platform pattern; everything else is standard modifiers. Reorder with live reflow is the most intricate piece, about 200 lines, modelled on the AndroidX demo.
- **Tests:** none in the repository. Section 8 of the brief limits tests to self-setup, the protocol and contrast. The gesture rules are verified by the throwaway prototype in the evidence and, on a device, by `EditModeScenario` and `BrightnessScenario` in the emulator run, which also measure frames during a drag and a move.
- **Dependencies:** none new.
- **Glossary rows to add** (the lead adds them before use): **Undo** (`undo`, `UndoHistory`): taking back the last change or reset, step by step, within one stay in edit mode; it is not reset. **Edit bar** (`EditBar`). **Select** (`selected`): the card that the edit bar acts on. **Grip** and **size handle**: the two handles of a card in edit mode. **Hint**: the line on a lock card that says how to operate it. Code names avoid the glossary's forbidden words: no "press", no "level" for brightness.

## 6. How it fails

| Situation | What happens |
|---|---|
| Finger starts in the system back-gesture inset | Back, not brightness. The rest of the card works. No exclusion rects (§2.2) |
| Diagonal slide over 30° | The page scrolls; the brightness does not change. Intended |
| Light that cannot dim, or unavailable | No drag; a tap operates it (or explains that it is unavailable); the page still scrolls |
| Slow mesh, many commands | One in flight per light, latest wins (architecture). The fill never waits for the lamp. The final value is always sent |
| Home Assistant does not confirm | The pending overlay times out, the card returns to the reported state and says why (architecture); a `Reject` haptic |
| State report during a drag | Ignored for the fill until the drag ends; afterwards pending, then the report |
| Rotation or process death during a drag or a hold | The gesture is lost. A drag leaves the last sent value; a hold never completed sends nothing |
| Device removed in Home Assistant while it is being moved | The new `HomeLayout` lacks it: the move is cancelled, the selection cleared, nothing stored |
| Process death in edit mode | Edit mode, the changes and the undo history come back; the selection and an open sheet come back through saved state |
| 300 cards in "More" | `LazyVerticalGrid` composes only what is visible; auto-scroll carries a moved card across the screen |
| User's "Touch & hold delay" set to long | Long press follows it (`getLongPressTimeout()` reads the setting); the lock's hold times do not depend on it |
| A child explores with long presses | Edit mode opens. It changes nothing in Home Assistant; Done or back leaves; Undo takes back any move |

## 7. Weaknesses

1. **"Long press anywhere" has one exception.** On a lock card's surface, a long press does not open edit mode, because the hold owns it. The brief's words are literal, and this option breaks them for one card type. It offers three other routes (§2.4). The alternatives are worse for safety. If the hold were confined to one zone of the lock card, that zone would be the split tile that all four references are criticised for. If the press opened edit mode at 400 ms and went on to unlock at 1.5 s, the press meant to open the editor would unlock the door.
2. **Brightness on the card cannot be seen before it is used.** Nothing but the fill hints at it, the same as in Device Controls and Hue. A first-time user may never find it, and the light sheet's slider remains the visible way. Conflict C11 (one discreet first-start notice) would help.
3. **The 30° window is narrow on purpose.** Someone dragging at 40° gets a scrolling page. That serves the child and the scroller, but a careless adult may need a second try. The value is Compose's, not ours, and could change in a later Compose release. The prototype's angle sweep is the check to repeat after upgrades.
4. **A slow sideways slide on a card that cannot dim counts as a tap.** Once it no longer opens edit mode, the release still toggles the switch (`logs/slow-move-switch.log`). Android's `clickable` and View clicks behave the same: a click fires on any release inside the bounds. It is not dangerous: the lock never acts on a tap.
5. **Live brightness commands depart from both platform precedents.** Device Controls and Home Assistant's slider commit on release. This option sends live, conflated commands for Hue-like feedback, and pays with more traffic on slow meshes. Unverified on real Zigbee or Matter devices; it goes into "check on a real phone".
6. **TalkBack's reading of a clickable seek control is unverified here.** Device Controls ships the combination, but TalkBack's exact wording ("seek control", double-tap) cannot be checked in the sandbox. The fallback is to drop the range and offer "Brighter" and "Dimmer" custom actions.
7. **About 230 lines of custom pointer code** have to follow Compose's gesture system as it changes. Compose 1.13 added the angle rule that this option relies on, and it could change again.
8. **An overall reset is one dialog.** Elsewhere undo replaces confirmation. A user who resets everything and taps Done cannot get the changes back, which is the point of the dialog.

## 8. Rejected variants within this option

- **Absolute brightness** (the fill jumps to the finger, as on a Material slider): a slide that starts away from the fill edge changes the brightness at once, so "a tap never jumps brightness" would fail for drags. Device Controls is relative.
- **Commit on release only** (Device Controls, Home Assistant's frontend): kept as the one-line fallback (§7.5).
- **Platform drag and drop** (`dragAndDropSource`, as Quick Settings uses): it brings a drag shadow and MIME types for a move inside one grid. The AndroidX demo's in-grid approach is smaller and keeps the real card under the finger.
- **A separate "pick up" long press in edit mode only**, with no continuation from the long press that opens edit mode: simpler pointer code, but launchers taught every Android user to keep moving after a long press.

## 9. Evidence

### 9.1 Sources read

All listed with the lines relied on in `evidence/brightness-and-edit-mode/option-1/sources.txt`:
- Compose foundation and ui 1.13.0 and androidx.core 1.19.1, read from the released sources jars on Google Maven: `DragGestureDetector.kt`, `Draggable.kt`, `Scrollable.kt`, `Clickable.kt`, `TapGestureDetector.kt`, `AndroidViewConfiguration`, `PlatformHapticFeedback`, the accessibility delegate, and `HapticFeedbackConstantsCompat`.
- AOSP `android17-release` (2026-05-21; public `main` stops in March 2025): `ViewConfiguration.java`, `GestureDetector.java`, `View.java`; SystemUI Device Controls (`ToggleRangeBehavior.kt`, `ControlActionCoordinatorImpl.kt`, `ControlViewHolder.kt`); SystemUI Quick Settings edit mode (`EditTile.kt`, `InfiniteGridSnapshotViewModel.kt`, `DragAndDropState.kt`, `ResizingState.kt`, `Selection.kt`). AndroidX `LazyGridDragAndDropDemo.kt`.
- developer.android.com: understand gestures (Compose), haptic feedback, `HapticFeedbackConstants`, Compose semantics, gesture navigation, parcelables and bundles. TalkBack gestures (support.google.com). WCAG 2.2 SC 2.5.7.
- Home Assistant 2026.11.3 core, read in the running instance's container: `light/helper.py`, `light/services.py`, `light/services.yaml`, `group/light.py`, `lock/const.py`, `websocket_api/commands.py`, `websocket_api/messages.py`. Home Assistant frontend `ha-control-slider.ts` and `hui-light-brightness-card-feature.ts` at the reference study's commit.

### 9.2 Prototype

`evidence/brightness-and-edit-mode/option-1/prototype`: a Home-like screen (vertically scrolling page; a light card and a lock card side by side; a `HorizontalPager` room row with room cards and room-light buttons; a switch card) built from the modifiers this option specifies. It ran on Compose 1.13.0 under Robolectric, with touches injected and the clock advanced by hand. Robolectric reports a touch slop of 16 dp and a long-press timeout of 500 ms; AOSP's defaults are 8 dp and 400 ms. Outcomes depend on which detector crosses its threshold first, and on the angle rule, so they carry over; the times scale.

| Scenario | Result |
|---|---|
| Tap light | toggled at the release's timestamp, before any frame; `ToggleOn` |
| Press 300 ms | tap (toggle) |
| Still press past the timeout | edit mode, card picked up, `LongPress`; release: no toggle |
| Long press, then move without lifting | moved by exactly the finger's travel |
| Long press on the page background, on the status line, on a room card | edit mode each time |
| Horizontal drag from 60 % by a quarter of the card | 75 %; 4 commands in 400 ms with one in flight; 12 frequent ticks; card recomposed 0 times, the label 14 |
| Drag from off | turns on, no 0 % sent; ends at 25 % |
| Drag to the left edge | `SegmentTick` at 0 %, then `TurnOff` on release |
| Vertical drag on a light card | page scrolls 390 px; brightness untouched |
| Angle sweep 10° to 80° from horizontal | brightness only at 10°; page scroll at 30° and steeper (Compose's 30° rule) |
| Tap on a card while the page flings / while the room row settles | the fling stops, no toggle / no room opened; the same tap after settling works |
| Sideways swipe on a room card | next room, no brightness, no edit mode |
| Lock: tap / 600 ms / past the long-press timeout / 1,500 ms / vertical drag | hint / cancelled at 44 % with hint / no edit mode / unlock command, release not a tap / page scrolls, no unlock |
| Edit mode: tap / horizontal drag / vertical drag / grip / hold on the lock | selects / no brightness / scrolls / moves at once / picks the lock up, sends nothing |
| Slow 30 dp sideways slide on a switch card past the timeout | with Compose's stock long-press wait: edit mode (defect). With the slop rule: no edit mode, the release toggles as a tap |
| Semantics of the light card / lock card | "On, 60 %", range 0..100 in 10 % steps, `SetProgress(70)` sent one command, long-press label "Edit" / custom action "Unlock", long-press label "Edit" |

The prototype found two defects in the textbook version, and both fixes are part of this option. Compose's long-press wait ignores movement inside the bounds; the GestureDetector slop rule fixes that (§1). A drag from off sent a 0 % command at its start; 0 % is no longer sent during a drag (§2.2).

Not covered by the prototype: real frame timing, haptics on hardware, TalkBack's spoken output, the edit-mode sheets, reorder with live reflow, and the size handle. These go to the emulator run and to "check on a real phone".

## 10. Open points for other decisions

- **Design specification:** the hold times, the slop for the room row's edge dwell, the auto-scroll band, the outline and lifted elevation, the edit bar's layout at 200 % font size (five labelled actions may need icons only, with labels in the descriptions), which sizes each card type allows, the copy ("Hold to unlock", "Reset everything to automatic?").
- **Layout heuristics:** which changes "reset room" drops; `Move` anchors across groups; Add card on Home as a pin.
- **Architecture:** `EditSession` assumes a process-wide holder like the stores; `isEditing` is saved with the navigation state; the pending overlay ends on the command's context id.
- **Palette:** the fill colour for brightness and hold, and contrast on a partly filled card (C4: "any brightness must read as on").
- **Conflict C11:** whether a first-start notice mentions long press and the brightness slide.
