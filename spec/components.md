# Components

Pass 2 with the round-0 and round-1 revisions (marked "round 0" and "round 1"). Every component lives in `:design`, package `io.github.hazymorning.zuhause.design.component`, and every measurement is a token from `foundations.md`. Feature code passes state and event lambdas; it never styles a component.

Notation: "S/W/L" are the card sizes small, wide, large. "f" is the font scale (foundations 2.4). Colour names are `Palette` roles unless written `FixedColours.…`. "Muted" means `onSurfaceMuted`.

## 0. Rules for every component

### 0.1 States
Every operable component is designed in these states. Where a state cannot occur, its table says "–" and why.

| State | Meaning |
|---|---|
| rest | Nothing happening. For cards with an on/off, rest is the off appearance unless the control is on |
| pressed | A finger is down on it and no other gesture has taken over |
| on | The control is on, open, playing, heating or cooling, unlocked, or a scene has just run: the lit appearance |
| off | The control is off, closed, paused, idle, locked |
| disabled | The connection is not Connected (foundations 9.3). Last known state at reduced emphasis; a tap sends nothing |
| unavailable | Home Assistant reports the control Unavailable. Only the outline remains; a tap opens the unavailable sheet |
| unknown | Home Assistant has no value. The state line says "Unknown"; it is operable where a command makes sense |
| pending | A command's effect is shown and not yet confirmed |
| error | A command did not take effect. The real state is back, the card says why |

Precedence when several apply: unavailable > disabled > error > pending > pressed > on/off/unknown.

### 0.2 Commands and timing
- A tap shows its effect at once (the new state's surface, animated over `Motion.stateChange` from the frame of the tap) and sends the command (brief 5: within 100 ms).
- When Home Assistant reports the new state, pending ends.
- When the client ends the command without the expected state (an error answer, no effect within 5 s of the answer, no answer within 10 s: `:ha-client`'s rules), the card returns to its real state and says why: it shows error, with `Haptics.error`. The card shows pending while `Home.pending` holds the command and error when `Home.errors` names it; `:design` keeps no command timer of its own (round 1, the lead's decision of 2026-12-01 "App core follow-ups": a second timer in the UI would disagree with the client at the edges).
- Error lasts `Timing.errorDwell` or until the next tap on the same component; a tap on a card in error retries the same command.
- A second tap while pending sends the opposite command; the last tap wins.

Behaviour timings are tokens in `:design`, object `Timing` (file `Timing.kt`), because `:app` may hold no number other than 0 and 1:

| Token | Value | Meaning |
|---|---|---|
| `Timing.errorDwell` | 8 s | how long an error stays |
| `Timing.sceneDoneDwell` | 3 s | how long a scene card stays lit with "Done" |
| `Timing.stateLineDwell` | 2 s | a short line that replaces a state line (lock "Hold to unlock", "Not connected") |
| `Timing.undoDwell` | 8 s | how long Undo stays offered after a reset, hide or create |
| `Timing.stillRefresh` | 10 s | camera still refresh while visible |
| `Timing.stillStale` | 30 s | a still older than this shows "Refreshing" while it loads |
| `Timing.climateDebounce` | 600 ms | a climate target is sent this long after the last Warmer/Cooler tap |
| `Timing.noticeDelay` | 1 s | the connection must be not Connected this long before the notice shows (glossary: notice delay; architecture decision, after the frontend's 1000 ms) |
| `Timing.unreachableAfter` | 30 s | after this long Reconnecting, the notice says "not reachable" |
| `Timing.discoveryWait` | 6 s | Connect shows "nothing found" after this long |

The gesture timings (`Timing.lockHoldMargin`, `unlockHoldMargin`, `holdReveal`, `brightnessInterval`, `dropSlotDwell`, `rowTurnDwell`) are in 0.3.2.

### 0.3 Gestures
Source: `decisions/brightness-and-edit-mode.md` §7.1–7.6, §7.9–7.11. "Long press" means still within the touch slop for `LocalViewConfiguration.current.longPressTimeoutMillis` (the user's touch-and-hold setting; 400 ms by default). "Sideways" means a drag whose angle at the slop is within 30° of horizontal (Compose's own rule, `Draggable.kt`; not a token, since no API sets it). "Steeper" means every other drag. The touch slop is the platform's (`LocalViewConfiguration.current.touchSlop`, 8 dp by default).

#### 0.3.1 Gesture map outside edit mode

| Surface | Tap | Sideways | Steeper | Long press |
|---|---|---|---|---|
| Light card that can set brightness (favourites, room grid, status sheet) | `TurnOn` / `TurnOff` | brightness (0.3.4) | page scrolls | edit mode (in a sheet: nothing) |
| Every other card that is not a hold surface | its one action, or opens its sheet (3.x) | caught: nothing happens | page scrolls | edit mode (in a sheet: nothing) |
| Hold surface: lock card; cover card of kind garage door or gate | explains (0.3.5); a garage door or gate that is moving stops | caught; the hold is cancelled | page scrolls; the hold is cancelled | **the hold runs** (0.3.5); never edit mode |
| Details handle | opens the details sheet | brightness of its card (the handle does not consume moves) | page scrolls | edit mode |
| Room card, room tile | opens the room | the room row slides (room card); caught (tile) | page scrolls | edit mode |
| Room-light disc | toggles the room light | the room row slides | page scrolls | edit mode |
| Room-light bar | toggles the room light | brightness of the room light (0.3.4) | page scrolls | edit mode |
| Status parts, "All rooms", weather, the update notice, the first-start hint and its close button | their tap | nothing | page scrolls | edit mode |
| Header text, gaps, backdrop, a room's name and meta | nothing | nothing | page scrolls | edit mode (screen root) |
| Slabs in the light and media sheets | nothing | the value (0.3.4) | the sheet scrolls or is dismissed | nothing |
| Cover slab in the cover sheet | nothing | nothing | the position (8.2) | nothing |
| Anything else in a sheet | its tap | as the control defines | the sheet | nothing |
| Connect, Room proposal, Settings | their taps | – | – | nothing |

Exceptions to "long press anywhere": hold surfaces (the brief's "lock (press and hold only)" and "nothing dangerous behind a casual tap" outrank "anywhere" on that card); sheets (their controls need still touches and text selection); Connect, Room proposal and Settings (edit mode is a mode of the screens that show the layout). A fling in progress takes the first touch and nothing else happens. A second finger on another card is an independent gesture; a second finger on the same card cancels a hold and is ignored by a value drag.

#### 0.3.2 Parameters

| Token | Value | Meaning |
|---|---|---|
| `Timing.lockHoldMargin` | 400 ms | lock: hold = long press + this (0.8 s by default) |
| `Timing.unlockHoldMargin` | 800 ms | unlock, and a garage door or gate in either direction: hold = long press + this (1.2 s by default, E's 1.2 s) |
| `Timing.holdReveal` | 100 ms | the hold track appears this long after touch-down (the platform's tap timeout) |
| `Steps.holdTicks` | 0.25, 0.50, 0.75 | tick marks and tick haptics along the hold |
| `Motion.holdDrain` | `tween(200, Easings.linear)` | the progress running back after an early release (foundations 12) |
| `Timing.brightnessInterval` | 150 ms | at least this long between brightness or volume commands during a drag |
| `Steps.brightness` | 0.10 | haptic detents during a drag; the TalkBack actions Brighter and Dimmer |
| `Timing.dropSlotDwell` | 250 ms | the drop slot moves only after the lifted item's centre has rested over a new slot this long |
| `Timing.rowTurnDwell` | 400 ms | resting this long in `Sizes.rowTurnZone` turns the room row by one card during a move |
| `Sizes.rowTurnZone`, `Sizes.dragScrollZone`, `Sizes.dragScrollSpeed` | 48 dp, 64 dp, 1200 dp/s | foundations 11.2 |
| `Motion.reorder`, `Motion.editEnter`, `Motion.lift` | foundations 12.2 | neighbours, edit-mode entry, pick-up |

The undo limit (20 steps) is `:layout`'s `UNDO_LIMIT`, not a design token.

#### 0.3.3 Input modifiers (`:design`, package `component`)
Every input modifier of the app lives here; a detekt rule bans `clickable`, `combinedClickable`, `draggable`, `pointerInput` and `detect…Gestures` outside `:design` (foundations 1.2).

| Modifier or state | File | On | What it does |
|---|---|---|---|
| `Modifier.cardInput(isEditing, onTap, onTapLabel, onEdit, valueDrag, catchSideways, isRtl, interactionSource)` | `CardInput.kt` | cards, room cards, room tiles, the room-light bar | Outer to inner: `draggable(Horizontal)` with the value drag's state or a no-op state (present when `valueDrag != null` or `catchSideways`; it stays enabled in edit mode and its delta is ignored there), then `combinedClickable(onClick = onTap, onLongClick = if (isEditing) null else onEdit, hapticFeedbackEnabled = false, indication = LocalIndication.current)`. `onEdit` plays `Haptics.editStart`. `onEdit` is null inside sheets; `catchSideways` is false in the room row |
| `Modifier.tappable(onTap, onTapLabel, onEdit)` | `Tappable.kt` | every other pressable element on Home, Room and All rooms | a click with the same long-press rule |
| `Modifier.editOnLongPress(enabled, onEdit)` | `EditOnLongPress.kt` | the root of `HomeScreen`, `RoomScreen`, `AllRoomsScreen` | waits for an unconsumed down (anything that handled the down wins), then a long press: `onEdit()`, then consumes until every pointer is up. `enabled = !isEditing` |
| `ValueDragState`, `rememberValueDragState(value, enabled, onChange, onChangeFinished, onRefused)`, `ValueDragState.shown()`, `Modifier.valueDrag(state, isRtl)` | `ValueDrag.kt` | light cards that can set brightness, the room-light bar, the brightness and volume slabs | 0.3.4. `dragged` is read only in the draw phase; `shown()` = `dragged ?: value()` |
| `HoldState`, `rememberHoldState()`, `Modifier.hold(state, enabled, holdMillis, onExplain, onComplete)` | `Hold.kt` | hold surfaces | 0.3.5 |
| `MoveState`, `rememberMoveState(list, canMove, slotAt, onDrop)`, `Modifier.move(state, isEditing)`, `Modifier.moving(state, key)` | `Move.kt` | the card grid (`LazyVerticalGrid`), the room row (`LazyRow`), the All rooms grid | 0.3.7 |
| `Modifier.groupGrip(onPickUp, onMove, onDrop)` | `GroupGrip.kt` | a group heading's grip in edit mode | vertical drag at slop, no long press |

**Move (round 0).** `Move.kt` holds, with two overloads for `LazyGridState` and `LazyListState`:
- `rememberMoveState(list, canMove: (key: Any) -> Boolean, slotAt: (key: Any, centre: Offset) -> Int?, onDrop: (key: Any, slot: Int) -> Unit)`. `slotAt` is `:app`'s slot rule (0.3.7) and returns the index in the shown order where the lifted item would land, or null where it would not land (it keeps its slot). `MoveState` exposes `lifted: Any?`, `slot: Int?` and `offset: Offset` (the finger's offset from the pick-up point), read in the layout and draw phases only.
- `Modifier.move(state, isEditing)` on the lazy container: pick-up by `detectDragGesturesAfterLongPress` on a movable item, only while `isEditing`; the dwell (`Timing.dropSlotDwell`) before `slot` changes; autoscroll inside `Sizes.dragScrollZone` at up to `Sizes.dragScrollSpeed` (vertical lists) and the row turn after `Timing.rowTurnDwell` inside `Sizes.rowTurnZone` (`LazyRow`, `animateScrollToItem` with `Motion.roomRowSnap`); a back gesture or a second pointer cancels and calls nothing; `Haptics.dragStart`, `dragSlot`, `dragDrop`.
- `Modifier.moving(state, key)` on each item: `animateItem(placementSpec = Motion.reorder)`, and, for the lifted item, the finger's offset in `graphicsLayer`, `zIndex(1f)` and the lifted appearance through `Modifier.editAppearance(isPickedUp = true)` over `Motion.lift`. At the drop slot the container shows `DropSlot` (3.15).

**Owner:** `Move.kt` is built and owned with the containers it moves (the card grids, `RoomRow`, `AllRoomsGrid`) by the owner of `:design`'s Home and room parts. The edit-mode visuals it uses (`Modifier.editAppearance`, `DropSlot`, `Modifier.groupGrip`) belong to the edit-mode part and are used as they are.

#### 0.3.4 Brightness and volume (value drag)
- **Mapping** (Device Controls'): at the drag start (slop crossed, sideways) `start = value()` (0 if the light is off, unknown or unavailable). Then `dragged = clamp(start + Δx / surfaceWidth, 0, 1)`, with Δx counted from where the slop was crossed, so nothing jumps. The fill edge moves exactly as far as the finger. In RTL Δx is mirrored and the fill grows from the start edge.
- **What is shown:** the fill draws `shown()`. During a drag the dragged value wins over the expectation, which wins over the reported state; reports during the drag never move the fill. Only the percentage text recomposes, once per whole percent.
- **From off and to off:** from off, the drag starts at 0 % and the light counts as on (lit surface) from the first whole percent; the first command carries at least 1 %. During a drag 0 % is never sent. A release at 0 % sends `TurnOff`; above 0, `SetBrightness`. A tap never changes brightness: `TurnOn` carries none, so Home Assistant restores the last one.
- **Commands:** `onChange` at most once per `Timing.brightnessInterval`, with the newest whole percent, only when it differs from the last one sent, as `App.send(SetBrightness(…), isUse = false)`. `onChangeFinished` sends the final value at once with `isUse = true` (or `TurnOff` at 0), so one drag counts as one use.
- **Haptics:** `Haptics.brightnessStep` at every `Steps.brightness` boundary crossed; `Haptics.brightnessEnd` at 0 % and 100 % instead. A tap that toggles still plays `toggleOn`/`toggleOff`.
- **Room light:** the bar's value is the mean brightness of the room's lights that are on. If any light is on, the drag sets every light that is on; if none is, it turns on every light that can set brightness, at the dragged value. Lights that cannot set brightness are never in a `SetBrightness`. Room cards carry no brightness.
- **Slabs** (light sheet brightness, media sheet volume) use the same state, relative to the slab width. A tap on a slab does nothing.
- **States:** disabled: the drag is caught, the fill stays, and the release shows "Not connected" with `Haptics.notConnected`. Unavailable or edit mode: caught, nothing happens. Error: as 0.2, on the final command. Room transition: the bar's drag waits for the content gate (foundations 12.4.6).
- **Edge zones:** no system-gesture exclusion rects. A drag that starts in the back-gesture inset goes to back.
- A second stroke reaches either end when one stroke cannot (from the centre of a right-column small card one stroke from off reaches about 57 %). If the phone check finds this confusing, the prepared fallback is a per-stroke gain (decision §8).

#### 0.3.5 The hold (lock, garage door, gate)
- **Durations:** `holdMillis = longPressTimeoutMillis + Timing.unlockHoldMargin` to unlock (1.2 / 1.8 / 2.3 s at Short / Medium / Long touch-and-hold); `+ Timing.lockHoldMargin` to lock (0.8 / 1.4 / 1.9 s). A garage door or gate uses the unlock margin both ways. Every hold is longer than the user's own long press. `holdMillis` and the command are fixed at touch-down; if at completion the state already equals the target, nothing is sent.
- **What it does:**

| State | Hold completes with | Tap |
|---|---|---|
| lock locked | `Unlock` | "Hold to unlock" |
| lock unlocked, open | `Lock` | "Hold to lock" |
| lock jammed | `Lock` (the card keeps showing Jammed, 3.13) | "Hold to lock" |
| lock locking, unlocking, opening | hold disabled | nothing new |
| garage door or gate closed | `Open` | "Hold to open" |
| garage door or gate open or partly open | `Close` | "Hold to close" |
| garage door or gate opening or closing | hold disabled | `Stop` at once, `Haptics.run` |
| unavailable | hold disabled | opens `UnavailableSheet` |
| disabled (not Connected) | hold disabled | "Not connected", `Haptics.notConnected` |
| the lock needs a code (`Capabilities.needsCode`) | opens `HoldConfirmSheet` with a code field instead of sending | as its state says |

- **Timeline of one touch** (unlock, default setting): 0 ms down, the clock starts, nothing drawn. 100 ms (`Timing.holdReveal`): the hold track appears along the outline with its three ticks and the state line reads "Keep holding"; the progress is already at 8 %. 300, 600, 900 ms: each tick with `Haptics.holdTick`. 1,200 ms: full; `Haptics.holdDone`; the command is sent and the card shows pending; the rest of the touch is consumed, so the release is no tap.
- **Released before 100 ms:** a tap: the state line shows "Hold to unlock" for `Timing.stateLineDwell`, with `Haptics.holdTick`.
- **Released, moved past slop or scrolled between 100 ms and completion:** the progress drains over `Motion.holdDrain` with `Haptics.holdCancel`; a release also shows "Hold to unlock". Nothing is sent.
- **The card's fill never changes during a hold.** Only the track draws.
- **Implementation:** the no-op sideways draggable, then `clickable(onClick = onExplain)`, then the hold detector: `awaitFirstDown(requireUnconsumed = false)`; cancel on a move beyond slop, a consumed event (a scroll), an up or a second pointer; complete by `withTimeout(holdMillis)`. Progress is frame time minus down time (`withFrameMillis`), never `animateTo`, so "Remove animations" cannot finish it at once.
- **Edit mode:** the hold is disabled; a lock card behaves like every card (0.3.7).

#### 0.3.6 Entering edit mode
- **Triggers:** a long press on any surface whose row in 0.3.1 says "edit mode"; TalkBack's double-tap-and-hold on them (long-click label "Edit", `edit_enter_action`); `ACTION_LONG_CLICK` from any other service; the custom action "Edit" on a hold surface. Never a hold surface's touch.
- **Effect, in one frame:** `isEditing = true` (one value for the whole app); `Haptics.editStart`; the screen moves to its edit appearance over `Motion.editEnter` (foundations 12.5); the first-start hint is gone for good. The layout does not move: cards scale about their own centres.
- **The rest of that touch** picks up nothing and stores nothing. On a card, Compose cancels the card's input when `onLongClick` becomes null; the move detector waits for a new down. On the screen root, `editOnLongPress` consumes until up.
- **Leaving:** Done (the main action, on every screen in edit mode) sets `isEditing = false` and closes an open edit sheet first. Back closes the innermost thing: an open sheet; then, on Home, edit mode itself. In a room or All rooms, back pops to the previous screen and edit mode stays.

#### 0.3.7 Edit mode: tap, pick up, move

| Surface | Tap | Long press (still) | Sideways / steeper |
|---|---|---|---|
| Card (every type, lock included) | `CardEditSheet` | picks it up | caught / page scrolls |
| Favourite on Home | `CardEditSheet` without Size | picks it up; a drop writes the favourites' order, and pins it if it was not pinned | as above |
| Hidden card (ghost) | its sheet, which offers Show | picks it up | as above |
| Room card in the room row | `RoomEditSheet` | picks it up; the row is the list | the row slides / page scrolls |
| Room tile in All rooms | `RoomEditSheet` | picks it up in two dimensions | page scrolls |
| Room-light bar, room-light disc | not operable | part of their room card or header | – |
| Group heading | the name turns into a field (4.7) | nothing | – |
| Group grip | nothing | – | moves the group at slop |
| Weather | `WeatherEditSheet` | nothing | – |
| Room name (Edit Room) | `RoomNameField` | text selection | – |
| Edit bar entries, "New room", edit header | their tap | nothing | – |
| Gaps, backdrop | nothing | nothing | page scrolls |

- **Pick-up:** a still touch for the long-press time on a movable item (stock `detectDragGesturesAfterLongPress` on the list). A sideways drift past slop is caught by the card's draggable and a vertical one taken by the page, so nothing lifts. On pick-up: `Haptics.dragStart`, the lifted appearance (3.15), and the drop slot at the item's own place.
- **Following the finger:** the lifted item is drawn at the finger's offset (`graphicsLayer`, `zIndex(1f)`).
- **Slot rule** (`slotAt`, computed by `:app` from the layout being shown): the candidate is the item under the lifted item's centre. On a card: before it if the centre lies in its first half in reading order (mirrored in RTL), else after. On a hole (the empty half line before a wide or large card): the end of that line. On a group heading: the start of that group if the centre is in the heading's lower half, else the end of the group above. On an empty group's slot: in that group. Favourites, room cards and room tiles have one size each, so only the card rule applies. Hidden rooms' ghosts are not slots.
- **Dwell:** the slot moves only after the candidate has stayed the same for `Timing.dropSlotDwell`; then `Haptics.dragSlot` and the neighbours move with `Motion.reorder`. Wide and large cards may change lines then.
- **Scrolling during a move:** vertical lists scroll inside `Sizes.dragScrollZone` at up to `Sizes.dragScrollSpeed`, linear in depth; the room row turns by one card after `Timing.rowTurnDwell` inside `Sizes.rowTurnZone`.
- **Drop:** `Haptics.dragDrop`; one edit step (the container's whole order; a drop across groups writes two); the screen keeps its local order until the next layout arrives, so nothing jumps back for a frame. A drop on the item's own slot writes nothing. A back gesture during a move cancels it and stores nothing.
- **Moving to another room** is the Room row of `CardEditSheet` (7.14), never a drag across screens.
- **Groups** move by their grip only, vertically among the room's groups, with the same dwell, haptics and step.
- **Non-drag paths** (WCAG 2.5.7): the custom actions "Move earlier" / "Move later" (cards, room cards, room tiles) and "Move up" / "Move down" (groups), each one position, one edit step.
- **Undo:** every edit step is one undo step (the edit header's Undo, 8.19, and the undo line, 8.14). Up to 20 are kept across Done and restarts; there is no redo and no undo outside edit mode.

#### 0.3.8 TalkBack and other services

| Element | Role, state | Click | Long click | Custom actions |
|---|---|---|---|---|
| Light card, room-light bar | Switch; "on, 75 percent" | toggles | "Edit" → edit mode | Brighter, Dimmer (±`Steps.brightness`; Brighter on an off light turns it on at 10 %), Details |
| Every other card outside a sheet | as its section | its action | "Edit" | as its section |
| Lock card | Button; "Front Door Lock, locked" | no label (TalkBack says "double-tap to activate"); it explains, and the line is a polite live region | "Unlock" / "Lock" (`card_unlock_action`, `card_lock_action`): TalkBack's double-tap-and-hold runs the real hold; another service's `ACTION_LONG_CLICK` opens `HoldConfirmSheet` | "Unlock" / "Lock" → `HoldConfirmSheet`; "Edit" → edit mode |
| Garage door, gate | as lock, with "Open" / "Close" | as lock | "Open" / "Close" | "Open" / "Close" → `HoldConfirmSheet`; "Edit" |
| Cards inside sheets | as above | as above | none | as above, without "Edit" |
| First-start hint | its text | – | "Edit" → edit mode | "Dismiss" |
| Card in edit mode | Button; "<name>, <size>, hidden" | "Change" → `CardEditSheet` | none (double-tap-and-hold picks it up) | Move earlier, Move later, the other allowed sizes, Hide or Show, Pin to favourites or Unpin |
| Room card, room tile in edit mode | Button | `RoomEditSheet` | none | Move earlier, Move later |
| Group heading in edit mode | heading | rename | none | Rename, Move up, Move down |
| Undo (edit header) | Button "Undo"; "dimmed" when there is nothing to undo | undo | – | – |

Keyboard: Enter is the click. A hold surface has no keyboard path except its custom actions, by design.

#### 0.3.9 "Remove animations"
`Motion.editEnter`, `Motion.reorder`, `Motion.lift` and `Motion.holdDrain` become cuts (`animateItem` gets `snap()` through the same `MotionDurationScale`). The hold's progress keeps drawing, because it shows time. The dwell and every haptic stay.

### 0.4 Truncation
- Names: at most 2 lines, then "…" at the end, unless the component says otherwise.
- **State values are never cut (round 1).** A state value is what a control or the connection reports, in the app's words or numbers: "Not reachable", "Heating to 21°", "Lights didn't respond", "as of 18:32", "Connected", "1234.5 kWh". It wraps at spaces (never inside a number, 0.4 below) and takes the lines it needs; the component grows. Only names, sentences of copy that the component marks, and addresses are ever cut, each where its component says.
- State lines: at most 2 lines when they hold a name (a sensor's name, a track title, "Artist · Speaker"), cut with "…"; a state line that holds a state value follows the rule above.
- **Lead and value (round 0, round 1).** Where one line joins a lead and a value with `Formats.SEPARATOR` (a favourite's "Living Room · 75%", an unavailable sensor's "Carbon dioxide · Not reachable", a room tile's "21.3° · 1 light on", the room header's "21.3° · 46% humidity"), `LeadAndValue` lays it out in this order of preference:
  1. both fit on one line: they share it;
  2. the value fits on one line: the value takes a second line of its own, whole and without the separator, and the lead keeps the first line, cut with "…";
  3. the value alone is longer than one line: the lead is dropped and the value takes the lines it needs (a state value is never cut; a value that is a name, such as a favourite sensor's name after its room, is cut with "…" at the end of its second line).
  So a lead-and-value line is at most 2 lines, except a state value longer than a line, which keeps every word. Implemented in one `:design` layout (`LeadAndValue`), never as a single wrapping text. TalkBack always reads lead and value whole. **Round 0:** pass 2 cut the lead on the same line, so on a 154 dp card "Carbon dioxide · Not reachable" became "… · Not reachable" and the name was lost. **Round 1:** pass 2's rule did not say what happens when the value itself needs more than one line ("Bedroom / Heating to / 21°" at 1.3, a favourite sensor's 42-character name on 4 lines).
- Words are never split without a hyphen (foundations 2.3).
- Numbers are never cut and never wrap inside the number.
- Cards grow in height with their text; they never clip.

### 0.5 TalkBack
- Each card, room card and row is one focusable node with merged descendants. Its content description follows the pattern given per component, built from string resources in `copy.md` (keys ending in `_description`).
- Role: cards that toggle have `Role.Switch` with `stateDescription`; cards that open a sheet have `Role.Button`; read-only cards have no role.
- **Switch-role cards (round 0):** the content description is the name, plus the room outside its room (`card_description` "name, room", or the name alone inside the room), and the state ("on, 75 percent") is the `stateDescription` only, so TalkBack never reads it twice. `card_description_room` ("name, room, state") is used for `Role.Button` cards, which have no state description.
- Custom actions are named in each table. In edit mode every card exposes the edit actions in 3.15.
- Section and group headings are `heading()`.
- The notice and pending/error changes are announced through a polite live region on the component that changed.

### 0.6 Where strings live (round 0)
- A string a `:design` component shows or speaks by itself lives in `design/src/main/res/values/strings.xml` and `values-de/strings.xml`: its fixed lines (states, pending and error lines, "Not connected", "Keep holding"), its buttons, sheet heads and sections, its TalkBack descriptions and actions, and the spoken units. For example `card_*`, `sheet_*`, `edit_*`, `connection_notice_*`, `room_light*`, `room_card_*`, `room_empty_*`, `home_hint`, `home_empty_*`, `update_notice*` and the `app_*` descriptions. The test is who calls `stringResource`: the component itself means `:design`.
- A string `:app` resolves and passes in lives in `app/src/main/res`: screen copy (`connect_*`, `proposal_*`, `home_*` except the hint, `status_*`, `all_rooms_*`, `settings_*`, `update_*` phases and actions), room-word names, group headings and weather conditions (`weather_*`, because `WeatherCondition` is `:ha-client`'s and `:app` maps it to text and icon).
- Each key is defined in exactly one module. `:app` never defines a key that `:design` defines: resource merging would override it without a warning. The phase-end consistency sweep checks this.
- Components join parts with `Formats.SEPARATOR` in code; there is no separator string resource.

### 0.7 Reflow (round 0, round 1)
Two kinds of reflow keep a word from getting less than its own width.

**By scale.** From f ≥ `TextStyles.scaleOneColumn` (1.5): every card grid has one column and a Small card is drawn as Wide (3.2); the media Wide card's art moves into the top row in place of the icon, at `Sizes.artSmall`, and the text block takes the full inner width (3.9); the leading disc of a `ServerRow` and a `ResultRow` is dropped (8.16, 8.17); the edit bar lays its entries out two per row (8.14).

**By need (round 1), at every scale.** Each component below measures, at the current scale and with `TextMeasurer`, the widest word of each of its texts in its style, and switches to its reflowed layout when any word would get less than its own width in the normal layout. The switch is per component instance, decided at measure time; it does not animate. Pass 2 started all of this at f 1.5, and at 1.3, and at 1.0 with German names, words broke without a hyphen ("Warme/r", "Heize/n", "Au-tomati…").
- **Pairs and step tiles stack.** Two buttons side by side (`CardEditSheet` image and hide/reset pairs) and the two `StepTile`s become one full-width column, gap `Spacing.s3`.
- **Mode tiles** go two per row, gap `Spacing.s2`; a third or fourth starts the next row.
- **Swatch, accent and backdrop rows wrap** (`FlowRow`, gap `Spacing.s3` both ways, start-aligned) when their columns and the least gap between them (8.3, 8.12) do not fit. A swatch column is `Sizes.swatchColumn` wide or as wide as its longest word, whichever is wider; a backdrop tile keeps `Sizes.backdropTileHeight` and is its normal width (8.12) or as wide as its longest word.
- **Rows with an end button** (`ResetRow`, `ResultRow`) put the button under the text column, end-aligned, `Spacing.s2` below it.
- **The cover sheet** puts its three buttons under the slab, full width, gap `Spacing.s3`; the slab stays centred.
- **A slab** (8.1) drops its name text when name, the least gap and value do not fit on one line; icon and value stay, and TalkBack keeps the name.
- **A `ValueRow`** puts its value under its name (8.11).

The room card and the room tile keep their disc at the top end at every scale (4.1, 4.4). Hyphenation (foundations 2.3) remains the last resort for a single word longer than a full-width line.

## 1. Primitives

### 1.1 `AppText`
A `BasicText` with a `TextStyles` token, a `Palette` role, `maxLines` and `TextOverflow.Ellipsis`. It is the only text in the app. It applies the hyphenation rule of foundations 2.3: one layout with `Hyphens.None`, and a second with `Hyphens.Auto` only when the first breaks a line inside a word; `nameLocale` (the home's language for names, else the app locale) sets the hyphenation patterns of a name (round 1).

### 1.2 `PressIndication`
The pressed state of every pressable component, provided as `LocalIndication` by `AppTheme` (foundations 1.3). There is no ripple and no state layer anywhere.
- File `PressIndication.kt`. `PressIndication` is an `IndicationNodeFactory`; its node collects `PressInteraction`s from the component's `InteractionSource`, animates a pressed fraction (0 at rest, 1 pressed) and draws the content scaled by `lerp(1, Sizes.pressedScale, fraction)` about its centre. It draws nothing else.
- The surface: each component reads the same fraction through `rememberPressFraction(interactionSource): () -> Float` (same file) in its draw phase and lerps its surface in Oklab to the pressed role it names (`surfacePressed`, `litPressed`, or `Alphas.pressedOverlay` of the content colour over a fixed fill). Fills, bands and images do not change. A press recomposes nothing.
- Timing: in over `Motion.pressIn` (90 ms), out over `Motion.pressOut` (150 ms). Inside a scrolling container Compose delays the press by its tap delay (100 ms), so a scroll that starts on a card shows no press; a tap released before the delay shows the press for one `Motion.pressIn` and returns.
- A press that turns into a scroll, a caught sideways drag, a value drag or a hold returns to rest at once.
- "Remove animations": both directions are cuts.

### 1.3 `Icon`
Draws an `icon_<name>` drawable at one of the `IconSizes` with stroke `Strokes.icon` (foundations 6.3), tinted with a `Palette` role. Decorative icons have no content description; essential icons get one only when no text next to them says the same.

### 1.4 `PendingRing`
- Size `IconSizes.ring` (16), scaled with the text line it sits in.
- Track: full circle, `Strokes.ring` (2 dp), the line's text colour at `Alphas.ringTrack`.
- Arc: 35 % of the circle from 12 o'clock clockwise, `Strokes.ring`, round caps, the line's text colour.
- It sits before the pending text with `Spacing.inlineGap`. The arc turns clockwise, one turn per `Motion.pendingSpin` (1000 ms, linear); it is the one repeating motion in the app. With "Remove animations" it stands still with the arc starting at 12 o'clock.

### 1.5 `WarningMark`
`icon_warning` at `IconSizes.card` in `warning` (or `warningOnLit` on lit surfaces, `onWarningSurface` on warning surfaces). Essential icon, no content description (the error text says it).

## 2. Buttons and links

### 2.1 `MainButton`
The one accent button of a screen or sheet (glossary: Main action).

| | Normal | Large |
|---|---|---|
| Height | `Sizes.buttonHeight` 48 | `Sizes.buttonHeightLarge` 64 |
| Padding left/right | `Spacing.s5` 20 | `Spacing.s6` 24 |
| Leading icon (optional) | `IconSizes.inline` 20, gap `Spacing.inlineGap` | same |
| Shape | `Radii.button` 24 | `Radii.buttonLarge` 32 |
| Text | `TextStyles.strong`, never cut: it wraps and the button grows in height, keeping its corner radius | same |
| Width | content, or full width where the screen says | same |

| State | Fill | Content |
|---|---|---|
| rest | `action` | `onAction` |
| pressed | `action` with `onAction` at `Alphas.pressedOverlay` over it, `Sizes.pressedScale` | `onAction` |
| disabled (cannot act now, for example an empty name) | `action` at `Alphas.disabledControl` | `onAction` at `Alphas.disabledControl` |
| pending (it started something that takes time: Connect, Install) | `action` | `PendingRing` in `onAction` replaces the leading icon; not tappable |
| on, off, unavailable, error | – a button has no such state; errors show as a line under it (2.6) | |

- **Which size (round 1).** The main action of every screen and sheet is a `MainButton` large (64, `TouchTargets.main`): Connect, Room proposal, empty states, Settings' update action, and every sheet's main button (OK, Unlock, Lock, Open, Close, Create, Use image, Sign out). The normal size is used only for Done in the edit header (8.19; foundations 11.1). Pass 2 drew the sheets' main buttons at 48.
- **A text-only `QuietButton` under it** ("Cancel", "Skip", "Enter an address"): full width, its text centred, `Spacing.s2` 8 below the main button.

TalkBack: the text; role Button; disabled state read as "dimmed" by the platform.

### 2.2 `QuietButton`
Every other button (Hide, Reset, Enter an address, Cancel, Add in a result row, cover Open/Stop/Close).
- Same measurements as `MainButton`.
- Fill: `surface` on a backdrop; `surfaceField` in a sheet; `surfaceSheet` inside a `surfaceField` row (round 1: pass 2's `surface` measured 1.02:1 against `surfaceField` in dark theme; `surfaceSheet` keeps the 1.1:1 that foundations 9.1 requires between the two). Content `onSurface`.
- pressed: `surfacePressed`, `Sizes.pressedScale`. Cannot act (its own reason): `Alphas.disabledControl` on fill and content. Not connected (a cover sheet's buttons): fill `surfaceDisabled`, content `onSurface`, a tap sends nothing (8.4). pending: `PendingRing` in `onSurface`.
- A text-only variant (`QuietButton(fill = false)`) has no fill, padding `Spacing.s3` 12, and is used for "Enter an address" and "Skip".

### 2.3 `IconButton`
- Target `TouchTargets.min` 48. Icon `IconSizes.card` 24 in `onSurface`.
- With disc (back button on a room): disc `Sizes.backDisc` 48 in `surface`; pressed `surfacePressed`.
- Close in a full-height sheet: disc `Sizes.backDisc` 48 in `surfaceField`, pressed `surfacePressed` (round 1: pass 2 said both "without disc" and "disc in `surfaceField`", and the build drew 36).
- Without disc: clear in a field (icon `IconSizes.inline` in muted), Undo in the edit header, the hint's close.
- TalkBack: `app_back_description`, `app_close_description`, `app_clear_description`.

### 2.4 `TextLink`
"All rooms ›", "New room", "Install ›".
- Text `TextStyles.section` in `onSurface`, followed by `icon_chevron` at `IconSizes.inline` in `onSurface` with no gap (the glyph has side bearing). "New room" has a leading `icon_add` 20 and no chevron.
- Target: at least 48 high; `Spacing.s3` 12 extra target on the side away from the screen edge.
- pressed: text and icon in muted. No underline, ever.

### 2.5 `DetailsHandle`
The visible way into a card's details sheet (Light with brightness or colour, Cover with position, Media).
- Target `TouchTargets.min` 48 × 48, placed at the card's top-right corner, inset `Spacing.s1` 4 from the top and right edges (jury 3).
- Visual: disc `Sizes.handleDisc` 36, fill `handle` (`onSurface` at `Alphas.handle`; on a lit card `onLit` at `Alphas.handle`), centred in the target. Glyph `icon_details` at `IconSizes.inline` 20 in `onSurface` (lit: `onLit`).
- pressed: disc at `Alphas.handlePressed` (0.20). Not shown when the card is disabled, unavailable, in error, or in edit mode.
- TalkBack: not a separate node; the card exposes the custom action "Details" (`card_details_action`).

### 2.6 `ErrorLine`
A line under a field or button that says why something failed (Connect, New room). `TextStyles.support` in `warning`, `WarningMark` at `IconSizes.inline` before it with `Spacing.inlineGap`, at most 3 lines, `Spacing.s2` 8 above it. Live region polite.

## 3. Cards

### 3.1 Types and allowed sizes
Card type follows from the control and is never chosen (glossary). Sizes per type (jury 15: Large only where it shows more):

| Card type | Small | Wide | Large | What Large adds | Details sheet |
|---|---|---|---|---|---|
| Light | yes | yes | yes | the brightness as `numeralL` | `LightSheet` if dimmable or with colour or colour temperature |
| Switch | yes | yes | – | | – |
| Climate | yes | yes | yes | current temperature as `numeralL` and the target as `numeralM` | `ClimateSheet` (the whole card opens it) |
| Cover | yes | yes | – | | `CoverSheet` if it has a position |
| Media | yes | yes | yes | album art 120 dp | `MediaSheet` |
| Scene | yes | yes | – | | – |
| Sensor | yes | yes | – | | `SensorSheet` (the whole card opens it) |
| Detector | yes | yes | – | | `DetectorSheet` (the whole card opens it) |
| Lock | yes | yes | – | | – |
| Camera | yes | yes | yes | the still at 224 dp height | `CameraSheet` (the whole card opens it) |
| Generic | yes | yes | – | | `GenericSheet` when it cannot toggle |

Edit mode offers only the allowed sizes (3.15). A stored size that a type no longer allows renders as Wide.

### 3.2 Common anatomy and measurements

| | Small | Wide | Large |
|---|---|---|---|
| Width | (W − 2 × `Spacing.screenMargin` − `Spacing.cardGap`) / 2 (154 on 360, 180 on 412, 198 on 448) | W − 2 × `Spacing.screenMargin` | W − 2 × `Spacing.screenMargin` |
| Minimum height | `Sizes.cardHeightSmall` 112 | `Sizes.cardHeightSmall` 112 | `Sizes.cardHeightLarge` 224 |
| Padding | `Spacing.cardPadding` 16 | `Spacing.cardPadding` 16 | `Spacing.cardPaddingLarge` 20 |
| Shape | `Radii.card` 20, clipped | same | same |
| Main icon | `IconSizes.card` 24 | `IconSizes.wide` 28 | `IconSizes.large` 32 |
| Top row | min height `Sizes.cardTopRow` 28; icon at its start, vertically centred; aside at its end | same | same |
| Aside value (where the type has one) | `TextStyles.numeralM` | `TextStyles.numeralM` | `TextStyles.numeralL` |
| Name | `TextStyles.strong`, 2 lines | `TextStyles.strong`, 2 lines | `TextStyles.headingS`, 2 lines |
| State line | `TextStyles.support`, 2 lines | same | same |
| Text block | name, then state line directly under it, at the bottom of the card | same | same |
| Between top row and text block | flexible, at least `Spacing.cardInnerGap` 8 | same | same |

Vertical budget of a small card at 100 %: 16 + 28 + 8 + 22 + 20 + 16 = 110 ≤ 112.

- When an aside and the details handle are both present, the aside ends `Spacing.s12` 48 + `Spacing.s1` 4 = 52 dp from the card's right edge, so the handle's target stays free. The same holds for an aside and the hidden mark in edit mode (3.15), and for an aside and the `WarningMark` (round 1).
- At f ≥ `TextStyles.scaleOneColumn` (1.5) every grid is one column and a Small card is drawn as Wide (jury 14). At that scale a Wide light card drops its aside numeral and shows the percentage in the state line instead; a Large card keeps `numeralL` (capped at 1.3, foundations 2.4) and `onLit` holds 4.5:1 on both `lit` and `litFill`, so a numeral that crosses the fill edge stays legible.
- On Home, a favourite's state line starts with its room name: "Living Room · 75%" (0.4 cuts the room first). Cards inside their own room never show the room.
- The name is the control's name with a leading room name trimmed (glossary: Name). Where the trimmed name would be empty or would repeat the state (a motion detector named "Motion"), the card shows the room name instead (jury 9).

### 3.3 Common state appearance
Type sections (3.5 to 3.14) give the content per state; this table gives the surfaces.

| State | Fill | Name | State line | Main icon | Other |
|---|---|---|---|---|---|
| off / rest | `surface` | `onSurface` | muted | `onSurface` | handle in `onSurface` |
| on | `lit` | `onLit` | `onLit` | `accentOnLit` | fills and bands per type in `litFill`, `coverBand` |
| pressed (off) | `surfacePressed` | as off | as off | as off | scale `Sizes.pressedScale` |
| pressed (on) | `litPressed` | as on | as on | as on | scale; fills and bands unchanged; never reaches `litFill` (jury 13) |
| disabled (off) | `surfaceDisabled` | `onSurface` | muted | muted | no handle |
| disabled (on) | `litDisabled`, fill `litFillDisabled` | `onLitDisabled` | `onLitDisabled` | `accentOnLitDisabled` | no handle |
| unavailable | none (the backdrop shows) | `onSurface` | muted, text "Not reachable" | muted | `Strokes.unavailable` in `outline`; images at `Alphas.unavailableImage`; no aside, no handle |
| unknown | `surface` | `onSurface` | muted, "Unknown" | `onSurface` | numbers show "–" |
| pending | the new state's fill | as the new state | `PendingRing` + pending text, in the new state's text colour | as the new state | handle stays |
| error (off) | `surface` | `onSurface` | `TextStyles.supportStrong` in `warning` | `onSurface` | `Strokes.error` in `warning`, inside the shape; `WarningMark` at the top-right in place of the handle, unless the card has an aside value (then outline and text only) |
| error (on) | `lit` | `onLit` | `supportStrong` in `warningOnLit` | `accentOnLit` | outline and mark in `warningOnLit` |

A tap on a disabled card sends nothing, plays `Haptics.notConnected`, and replaces the state line with "Not connected" (`card_not_connected`) for `Timing.stateLineDwell`.

Every card that toggles (Light, Switch, a toggling Generic, Media) has both error rows and pending in both directions (to on and to off); the catalog shows each of them for each such type (round 1).

A tap on an unavailable card opens `UnavailableSheet` (7.12).

### 3.4 Card image
Set in edit mode (Choose image). It replaces the main icon:
- a circle of `Sizes.imageThumb` 40 (S, W) or `Sizes.imageThumbLarge` 64 (L), centre-cropped, with a `Strokes.imageRing` in `hairline`;
- the top row grows to the image's height;
- the surface states are unchanged (the image never replaces the lit surface, so the state stays readable from the whole card);
- on an unavailable card the image is at `Alphas.unavailableImage`.
Media art and camera stills are automatic images; they follow their own types.

### 3.5 `LightCard`
Tap toggles. A sideways drag sets the brightness (0.3.4) when the light can set it; otherwise it is caught.

| State | S | W | L |
|---|---|---|---|
| off | icon; name; "Off" | same | same |
| on, dimmable | `lit`; `litFill` from the left, width = brightness % of the card width, at least 3 %; state "75%" | as S, plus aside "75%" (`numeralM`); state "On" | aside "75%" (`numeralL`); state "On" |
| on, not dimmable | `lit`; state "On" | same | same (Large is still offered: it shows the name larger and keeps one action) |
| pressed | 3.3 | | |
| disabled | 3.3; the fill stays at its last width in `litFillDisabled` | | |
| unavailable | 3.3; "Not reachable" | | |
| unknown | "Unknown"; a tap turns it on | | |
| pending | new state at once (fill at the target width when turning on: the last known brightness, else 100 %); text "Switching on" / "Switching off" | | |
| error | real state; "Light didn't respond" (`card_error_light`) | | |

Favourite on Home: state "Living Room · 75%"; Wide/Large favourites keep the aside and show "Living Room" as state.
A light group (Includes) is one card; its brightness is Home Assistant's group brightness.
Handle: present when the light is dimmable or has colour or colour temperature.

TalkBack: "Ceiling, Living Room, on, 75 percent" (`card_description_room` with name, room and state; `card_description` without the room inside a room). Role Switch. Custom actions: "Brighter" and "Dimmer" (±10 %, clamped 1–100; on an off light "Brighter" turns it on at 10 %), "Details".

### 3.6 `SwitchCard`
Tap toggles. No handle.

| State | Content |
|---|---|
| off | icon (`icon_outlet` or `icon_switch`); name; "Off" |
| on | `lit`; "On", or "On · 62.5 W" when the device has a power reading |
| pending | "Switching on" / "Switching off" |
| error | "Didn't respond" (`card_error`) |
| others | 3.3 |

TalkBack: name, room, "on"/"off", power if shown. Role Switch.

### 3.7 `ClimateCard`
Tap opens `ClimateSheet`. No handle (the whole card opens it).

| Mode and action | Lit | Icon | Aside | State line |
|---|---|---|---|---|
| heating (action heating) | yes | `icon_heating` | current, e.g. "20.6°" | "Heating to 21°" |
| cooling | yes | `icon_cooling` | current | "Cooling to 24°" |
| drying, fan (action) | yes | `icon_fan` | current | "Drying" / "Fan" |
| heat or cool mode, idle | no | `icon_thermostat` | current | "Set to 21°" |
| auto with a range, idle | no | `icon_thermostat` | current | "Set to 20–24°" |
| off | no | `icon_thermostat` | current | "Off" |

- Large: aside current temperature in `numeralL`; under the name a line with the target "21°" in `numeralM` (in `onSurface` or `onLit`), then the state line ("Heating" / "Set" / "Off": `card_climate_heating_short` etc.).
- No current temperature known: no aside.
- pending: the new target or mode at once; ring + "Heating to 21.5°" (or the mode's text). error: real values; "Didn't respond"; the aside stays, so no warning mark.
- unavailable: "Not reachable", no aside. disabled: 3.3.

TalkBack: "Thermostat, 20.6 degrees, heating to 21 degrees". Role Button. Custom actions: "Warmer", "Cooler" (one step each, same as the sheet).

### 3.8 `CoverCard`
- Tap: closed or closing → open; open or opening → close; while moving (opening or closing reported) → stop.
- Kinds garage door and gate are hold surfaces like the lock (3.13, 0.3.5) and never operated by a tap. **Decision**, because opening a garage door or gate is as consequential as unlocking a door (brief 3.1.3). A tap explains ("Hold to open" / "Hold to close"); a tap while it moves sends Stop at once, because stopping is the safe direction. Their hold track uses `holdTrackOnLit`/`holdProgressOnLit` when the card is lit (open) and `holdTrack`/`holdProgress` when closed.
- Lit whenever the cover is not fully closed.
- Band (position known): `coverBand` from the top, height (100 − position) % of the card height, with a `Strokes.coverEdge` line in `onLit` at `Alphas.coverEdge` along its lower edge. The open part below shows `lit`. Fully open: no band.

| State | State line |
|---|---|
| open (100 %) | "Open" |
| partly open | "60% open" |
| closed | "Closed" (unlit, no band) |
| opening / closing (reported by Home Assistant) | ring + "Opening" / "Closing" (pending appearance) |
| pending (after a tap) | new direction's text with ring; band unchanged until the position moves |
| error | real state; "Didn't respond" |
| others | 3.3 |

Handle when the position is known. TalkBack: "Blind, 60 percent open". Role Button. Custom actions: "Open", "Close", "Stop", "Details".

### 3.9 `MediaCard`
- Tap: playing → pause; paused → play; off → turn on (if it can); on but idle → opens `MediaSheet`.
- Lit while playing.

| State | S | W | L |
|---|---|---|---|
| playing | icon; name; state: track title | art `Sizes.artSmall` 64 × 64 (`Radii.artSmall`) in place of the icon, `Spacing.s4` 16 to the text; name = track title; state "Artist · Speaker" | art `Sizes.artLarge` 120 × 120 (`Radii.artLarge`) in the top row; name = track title (`headingS`); state "Artist · Speaker" |
| paused | unlit; "Paused" | art kept | art kept |
| idle / on | unlit; "Nothing playing", or the source ("Live TV") | | |
| off | unlit; "Off" | no art | no art |
| pending | ring + "Pausing" / "Starting" (`card_media_starting`) / "Switching on" | | |
| error | "Didn't respond" | | |
| unavailable | "Not reachable"; art at `Alphas.unavailableImage` | | |

Without art, Wide and Large show the icon. Track title is a name: 2 lines. "Artist · Speaker" is a name line: 2 lines, "…". From f ≥ 1.5 (0.7) a Wide card with art draws the art (`Sizes.artSmall`, `Radii.artSmall`) in the top row in place of the icon, and the text block spans the full inner width under it (round 1: pass 2 kept the art beside the text, and at 2.0 the title and artist were cut to a few letters). Handle always (except the states in 2.5). TalkBack: "Speaker, playing Weightless by Marconi Union". Role Button. Custom actions: "Play"/"Pause", "Details".

### 3.10 `SceneCard`
Scene covers scenes and scripts. Tap runs. No off.

| State | Appearance |
|---|---|
| rest | unlit; icon (foundations 6.6); name; no state line |
| pressed | 3.3 |
| on | after a run: lit with "Done" for `Timing.sceneDoneDwell`. A script that reports running: lit with "Running" until it stops |
| off | – has no off |
| pending | lit; ring + "Starting" |
| error | unlit; "Didn't respond" |
| disabled, unavailable | 3.3 |

TalkBack: "Movie Night, scene". Role Button; action label "Run".

### 3.11 `SensorCard`
Shows a value. Tap opens `SensorSheet`. Not operable.

Layout (S and W): top row icon (foundations 6.4 by the sensor's kind: humidity `icon_humidity`, power and energy `icon_power`, a text value or any other kind `icon_sensor`); text block: value in `numeralM` with the unit in `support` on the same baseline after U+00A0 ("640 ppm"), then the name as the state line in muted. Text values (not a number): `TextStyles.strong` instead of `numeralM`, 2 lines. The name line is a name: 2 lines, "…". On Home it is a lead and value (0.4) with the room as lead and the name as value, so it is never more than 2 lines (round 1: pass 2 let a favourite's name line run to 4 lines at 1.0 and 6 at 1.3).

| State | Value |
|---|---|
| rest | the value (foundations 10) |
| unknown | "–" |
| unavailable | no value; state line "Carbon dioxide · Not reachable" as lead and value (0.4): one line when it fits, else the name on the first line and "Not reachable" on the second |
| disabled | last value; 3.3 |
| pressed | 3.3 (it opens a sheet) |
| on, off, pending, error | – not operable |

TalkBack: "Carbon dioxide, 640 parts per million" (units spoken from `copy.md` where listed, `card_unit_<unit>_description`, else as sent). Role Button.

### 3.12 `DetectorCard`
Shows whether something is open or detected. Tap opens `DetectorSheet`. Not operable.

| Kind | Clear | Detected | Lit when detected |
|---|---|---|---|
| door, garage door | "Closed", `icon_door_closed` / `icon_garage` | "Open", `icon_door_open` / `icon_garage` | yes |
| window | "Closed" | "Open", `icon_window` | yes |
| motion, occupancy, presence | "No motion" | "Detected" | yes |
| moisture (leak) | "Dry" | "Water detected" | no: whole card `warningSurface`, text and icon `onWarningSurface` |
| smoke | "No smoke" | "Smoke detected" | no: `warningSurface` |
| gas | "No gas" | "Gas detected" | no: `warningSurface` |
| carbon monoxide | "No carbon monoxide" | "Carbon monoxide detected" | no: `warningSurface` |
| any other | "Off" | "On" | yes |

A warning surface (A's leak and smoke card) is the only use of `warningSurface`. It is not an error: no outline, no mark. pressed on a warning surface: `onWarningSurface` at `Alphas.pressedOverlay` over it. **Disabled (round 0):** a detector that last reported water, smoke, gas or carbon monoxide keeps `warningSurface` and `onWarningSurface` while the connection is not Connected; a warning is never muted by a lost connection, and its state line keeps the detected text. Other states per 3.3; pending and error: – not operable.

TalkBack: "Patio Door, open"; leak and smoke detected are announced as a polite live region when they appear while the screen is visible.

### 3.13 `LockCard`
Operated by hold only (brief 3.4). A tap only explains. The hold's timing, ticks and haptics are in 0.3.5; this section fixes how every point of it looks (jury 12).

| State | Fill | Icon | State line |
|---|---|---|---|
| locked (rest) | `surface` | `icon_lock_closed` | "Locked" |
| unlocked (on) | `lit` | `icon_lock_open` | "Unlocked" |
| open (the lock reports open) | `lit` | `icon_lock_open` | "Open" |
| tap (short) | unchanged | unchanged | "Hold to unlock" (locked) / "Hold to lock" (unlocked) for `Timing.stateLineDwell` |
| holding | unchanged (no lit, no fill) | unchanged | "Keep holding" |
| draining (released, moved or scrolled before completion) | unchanged | unchanged | released: "Hold to unlock" (locked) / "Hold to lock" (unlocked, open, jammed) from the release, for `Timing.stateLineDwell`; moved or scrolled with the finger still down: "Keep holding" goes and the real state line returns. The catalog's drain still is the release case (round 1) |
| locking / unlocking (pending or reported) | the target state's fill | target icon | ring + "Locking" / "Unlocking" |
| jammed | `surface` | `icon_lock_closed` | "Jammed" in `supportStrong` `warning`; `Strokes.error` outline and `WarningMark`; stays while Home Assistant reports jammed |
| error (command) | real state | | "Didn't respond" |
| disabled, unavailable | 3.3 | | |

**Hold track** (the hold surface's own form, distinct from a light's fill):
- At `Timing.holdReveal` (100 ms after touch-down) a track appears along the card's whole outline: a stroke of `Strokes.hold` (4 dp) inside the shape, following the rounded rectangle. On a card held from `surface` (locked) it is `holdTrack`; on a card held from `lit` (unlocked, open) it is `holdTrackOnLit` (foundations 9.2).
- Three ticks appear with the track: marks `Strokes.holdTick` (2 dp) wide and `Sizes.holdTick` (12 dp) long, across the track, at `Steps.holdTicks` (25 %, 50 %, 75 %) of the perimeter, measured clockwise from the top centre; colour `onSurfaceMuted` (`onLit` on a lit card). Each tick runs from the card's outer edge inward, perpendicular to the edge, so it covers the 4 dp track and reaches 8 dp beyond it into the card (the card's clip would cut anything outside).
- Progress draws over the track in `holdProgress` (`holdProgressOnLit` on a lit card), clockwise from the top centre, as the hold advances. At 100 % the whole outline is progress; it fades out while the card takes the pending appearance (foundations 12.5).
- The card's fill never changes during the hold, so a held lock never looks like a lit light card, and a locked lock at rest looks like an unlit card with a lock icon.
- Released early: the progress drains to 0 over `Motion.holdDrain` and nothing is sent.
- The catalog shows the track at reveal, at 50 %, at completion and while draining, on a locked and on an unlocked card.

TalkBack (0.3.8): "Front Door Lock, locked"; role Button with **no** click label, so TalkBack says "double-tap to activate", and a double-tap explains. The long-click label is "Unlock" (or "Lock"), so TalkBack says "double-tap and hold to unlock", and its double-tap-and-hold runs the real hold. Custom actions "Unlock"/"Lock" open `HoldConfirmSheet` (7.13), the non-gesture path; "Edit" opens edit mode. Another service's `ACTION_LONG_CLICK` opens `HoldConfirmSheet`, never the command. The same applies to garage door and gate covers (3.8) with "Open"/"Close".

### 3.14 `CameraCard`
Tap opens `CameraSheet`. Not operable.
- The still fills the card (centre crop) under `Scrims.cameraStill`, a `TextScrim` anchored to the top of the text block, so the name holds at two lines and at 200 % (foundations 8.6). Name in `strong`, `FixedColours.onImage`; state "Still · 18:38" in `support`, `FixedColours.onImageMuted`. Text block at the bottom with the card's padding.
- Heights: S and W `Sizes.cardHeightSmall`; L `Sizes.cardHeightLarge`.
- The still refreshes every `Timing.stillRefresh` while the card is on screen.

| State | Appearance |
|---|---|
| rest | still; "Still · 18:38" |
| pressed | scale `Sizes.pressedScale` only; the image is the surface, so no colour changes |
| pending (still older than `Timing.stillStale` while loading) | old still; "Refreshing" with ring in `onImageMuted` |
| error (still did not load) | old still, or `surface` with `icon_camera` if none; "Still not loaded" in `onImageMuted` (on `surface`: `warning`) |
| unavailable | no still; dashed outline; `icon_camera`; "Not reachable" |
| disabled | last still; state "Still · 18:32" (its time shows its age) |
| on, off | – a camera has no on or off |

TalkBack: "Front Door Camera, still from 18:38". Role Button.

### 3.15 Cards in edit mode
Jury 1 and 2.4: no overlay controls on cards.

| Appearance | Spec |
|---|---|
| every card | drawn at `Sizes.editScale` (0.94) around its centre; its current state shown as outside edit mode; not operable; no details handle |
| tap | opens `CardEditSheet` (7.14) |
| hidden card | content at `Alphas.ghost`; `Strokes.hidden` outline in `outline` on an unlit card, in `onLit` on a lit card, in `onWarningSurface` on a warning surface (round 1: `outline` holds only against unlit surfaces); `icon_hide` at `IconSizes.inline` in the state line's colour, centred in the 48 dp square at the top-right where the handle's target would be (inset `Spacing.s1`). An aside ends 52 dp from the right edge as with a handle (3.2), so the mark never covers it (round 1: pass 2 drew it over "20.6°" and "60%"). Its sheet offers Show |
| long press | picks it up (0.3.7); a lock never operates in edit mode |
| lifted (picked up) | scale `Elevations.dragLiftScale` (1.04), shadow `Elevations.dragLift` with `Elevations.dragLiftAmbient` and `dragLiftSpot`, drawn above everything else (`zIndex(1f)`), follows the finger; reached over `Motion.lift` |
| drop slot | where the card will land: the lifted card's size and shape at `Sizes.editScale`, no fill, `Strokes.dropSlot` in `outline`. It moves after `Timing.dropSlotDwell`; neighbours make room with `Motion.reorder` |
| empty group | a drop slot of Small size with nothing in it |

TalkBack in edit mode: description "<name>, <size>, <hidden if hidden>"; role Button ("Change"); custom actions "Move earlier", "Move later", "Small"/"Wide"/"Large" (only allowed sizes other than the current), "Hide" or "Show", "Pin to favourites" or "Unpin".

In code (round 0): every card composable takes `isEditing: Boolean` and `isHidden: Boolean` and draws its edit appearance itself through `Modifier.editAppearance(isEditing, isHidden, isPickedUp, radius = Radii.card)` (pass 2 code: `isLifted`, renamed because the glossary forbids "lift" for picking up); in edit mode its tap is `onEdit` (opens `CardEditSheet`), the details handle is gone, and the edit custom actions above are its own (lambdas `onMoveEarlier`, `onMoveLater`, `onResize(CardSize)`, `onHide`, `onShow`, `onPin`, `onUnpin`, each null where it does not apply). Feature code passes state and lambdas only.

### 3.16 `GenericCard` (round 0)
Every control whose card type is Generic (`decisions/layout-heuristics.md`: fan, humidifier, remote, vacuum, lawn mower, siren, alarm panel, select, number, button, a water heater without a target, and every other domain). Sizes Small and Wide; no handle.
- **Toggles** (`isOn != null`): only for a control that `:ha-client` reports as an on/off state with turn on and turn off and that is safe behind a tap: fan, humidifier and remote. A tap toggles it exactly as a `SwitchCard` (3.6), with its states, pending lines ("Switching on" / "Switching off"), error ("Didn't respond") and haptics. TalkBack Role Switch.
- **Does not toggle** (`isOn == null`): every other Generic control, alarm panels and sirens included (`decisions/layout-heuristics.md`: no state-changing command behind a casual tap). A tap opens `GenericSheet` (7.10). The state line is Home Assistant's state in the app's words where `copy.md` has them (`card_generic_*`, `card_on`, `card_off`), else as sent. It is lit only while the state is on. Pending and error: – (it sends nothing). TalkBack Role Button, `card_description_room` with the state.
- Icon: foundations 6.4 (`icon_fan` for a fan, else `icon_generic`).
- Other states (pressed, disabled, unavailable, unknown): 3.3.
- Catalog entry `genericCard`, both variants.

## 4. Rooms

### 4.1 `RoomCard`
A room's large card on Home (glossary).

| Part | Spec |
|---|---|
| Width | W − `Spacing.screenMargin` − `Spacing.cardGap` − `Spacing.roomCardPeek` (248 on 360, 300 on 412, 336 on 448), never below `Sizes.roomCardMinWidth` 240 |
| Height | `Sizes.roomCardHeight` × max(1, 0.8 × f): 236 up to f = 1.25, 377.6 at f = 2.0. Every room card in the row has this height |
| Shape | `Radii.roomCard` 28, clipped |
| Padding | top `Spacing.s5` 20, right `Spacing.s5` 20, bottom `Spacing.s5` 20, left `Spacing.s6` 24 |
| Face, generated | linear gradient at 160° from `roomFaceStart` (0 %) to `roomFaceEnd` (100 %), of the room's palette |
| Face, image | the backdrop image, sharp, centre-cropped, under `Scrims.roomCardImage`, anchored to the top of the info column (foundations 8.6) |
| Disc and info column (round 1) | at every font scale the room-light disc sits at the top end, inside the padding (top 20, right 20), and the info column (name, meta) spans the full inner width at the bottom, as on the room tile (4.4). **Round 1:** pass 2 put the disc beside the info column below f 1.5; on a 360 phone that column was 128 dp at every scale, so "Wohnzimmer", "Kinderzimmer" and "Schlafzimmer" were hyphenated at the default font size |
| Name | `TextStyles.headingS`, `onSurface` (image: `FixedColours.onImage`), 2 lines |
| Meta | `TextStyles.body`, muted (image: `FixedColours.onImageMuted`): temperature, then lights, as lead and value (0.4): "21.3° · 1 light on" on one line when it fits, else "21.3°" and "1 light on" on two lines. Temperature only if known; lights part only if the room has lights; one part alone takes one line. Neither: no meta line |
| Room-light disc | 4.2; absent if the room has no lights |

States of the card itself (its tap opens the room):

| State | Appearance |
|---|---|
| rest | as above |
| pressed | scale `Sizes.pressedScale`; generated face gets `onSurface` at `Alphas.roomCardPressed` (0.08) over it; image face gets `#000000` at `Alphas.roomCardPressedImage` (0.12) |
| disabled (offline) | unchanged face and meta; the disc is disabled (4.2). The room still opens |
| error | only the disc has an error (4.2); in place of the meta, "Lights didn't respond" (`room_lights_error`) in the meta's style (`body`, regular weight) in `warning` (image: `warningOnImage`) for `Timing.errorDwell`. It is a state value: it wraps and is never cut (0.4; round 1: pass 2 cut it to "Lights didn't resp…" at 2.0) |
| unavailable | a room is never unavailable; its disc can be (4.2) |
| edit mode | scale `Sizes.editScale`; the disc is shown, not operable; tap opens `RoomEditSheet`; a long press picks it up and the room row is the list (0.3.7); hidden (or left out, with no controllable card): `Alphas.ghost` and `Strokes.hidden` outline in `outline` with `Radii.roomCard`, and its sheet offers Show |

TalkBack: "Living Room, 21.3 degrees, 1 light on. Opens the room." (`room_card_description`); a room with neither temperature nor lights (More) reads "More. Opens the room." (`room_card_description_name_only`); role Button ("Open"). The disc is a separate node.

### 4.2 `RoomLightDisc`
The room-light switch on a room card. All of the room's lights together (glossary: Room light).
- Size `Sizes.roomLightDisc` 64 (target = visual = `TouchTargets.main`). Icon `icon_light_ceiling` at `IconSizes.wide` 28.
- Tap: if any light in the room is on, all turn off; else all turn on (each at its last brightness).

| State | Generated face | Image face |
|---|---|---|
| off | `surface`, icon `onSurface` | `FixedColours.imageControl`, icon `FixedColours.onImage` |
| on | `lit`, icon `accentOnLit` | same |
| pressed | `surfacePressed` / `litPressed`; scale | `imageControl` with `onImage` at `Alphas.pressedOverlay`; `litPressed` |
| pending | the new state; a `PendingRing`-style arc of `Strokes.ring` drawn as a circle of diameter 56, inside the disc's edge (4 dp in), on the disc's own fill, in the disc's icon colour (`onSurface` off, `accentOnLit` on; image off: `FixedColours.onImage`) (round 1: pass 2's ring 2 dp outside the disc lay on the sharp image, where white vanishes on a bright band) | same |
| error | the real state; `Strokes.error` outline inside the disc edge, in `warning` on an off disc of a generated face, `warningOnImage` on an off disc of an image face, `warningOnLit` on a lit disc of either face (round 1: `warningOnImage` on `lit` has no contrast) | same |
| unavailable (every light in the room unavailable) | no fill; `Strokes.unavailable` in `outline`; icon muted; not operable (tap opens the room) | fill `FixedColours.imageControl`, `Strokes.unavailable` and icon in `FixedColours.onImageMuted` (round 1: the disc sits above the card's scrim on the sharp image, and without a fill its white outline and icon vanished on a bright band) |
| disabled | `surfaceDisabled` / `litDisabled`; icon muted / `accentOnLitDisabled`; tap: `Haptics.notConnected`, meta says "Not connected" for `Timing.stateLineDwell` | `imageControl` / `litDisabled` |

TalkBack: "Lights in Living Room, 1 of 3 on". Role Switch.

### 4.3 `RoomRow`
Home's row of room cards (glossary).
- `LazyRow`, content padding start and end `Spacing.screenMargin`, item spacing `Spacing.cardGap`.
- Snap: `rememberSnapFlingBehavior` with `SnapPosition.Start`: each card snaps with its start at `Spacing.screenMargin`; at the end, the last card snaps with its end at W − `Spacing.screenMargin`. The next card shows `Spacing.roomCardPeek` (80 dp) minus nothing: on 412 the next card shows 80 dp, on 360 80 dp, on 448 80 dp.
- One room: a single card, width as 4.1 (the peek area stays empty backdrop, so the card does not change size with the room count).
- Thirty rooms: the row is lazy; All rooms (screens 2) shows every room.
- Vertical scroll of Home is never captured by the row: the row takes only horizontal drags.

### 4.4 `RoomTile`
A room in the All rooms grid.

| Part | Spec |
|---|---|
| Width | (W − 2 × `Spacing.screenMargin` − `Spacing.cardGap`) / 2; one column at f ≥ 1.5 |
| Height | the same for every tile at a font scale, so a `LazyVerticalGrid` lines rows up without measuring them: 2 × `Spacing.s4` + `Sizes.roomLightDisc` + `Spacing.s2` + 2 × the line height of `TextStyles.strong` + 2 × the line height of `TextStyles.support`, at the current scale (188 at f 1.0, 272 at f 2.0). Pass 2's `Sizes.roomTileHeight` (168, "rows share the taller height") is withdrawn |
| Shape, face | `Radii.roomTile` 24; face as `RoomCard` (generated ramp, or sharp image under `Scrims.roomCardImage` anchored to the top of the text block) |
| Padding | `Spacing.s4` 16 on all sides |
| Disc | 4.2 at the top end, inside the padding; absent without lights (the space stays) |
| Text block (round 0) | at the bottom, the full inner width: name `TextStyles.strong` 2 lines, `onSurface` (image: `FixedColours.onImage`); under it the meta in `support`, muted (image: `FixedColours.onImageMuted`): temperature and lights text ("1 light on", "Lights off") as lead and value (0.4), at most 2 lines. Its error text is the room card's, in the tile's meta style `support` at regular weight (round 1: pass 2's build set it in `supportStrong`, the room card in `body`). **Round 0:** pass 2 put the name at the top, where `Scrims.roomCardImage` was clear (invisible on `imageBright`), and the lights text beside the disc had 46 dp on a 360 phone |
| States | as `RoomCard` and `RoomLightDisc`, including edit mode: scale `Sizes.editScale`, tap opens `RoomEditSheet`, a long press picks it up and moves it in two dimensions (0.3.7), hidden as a ghost with `Radii.roomTile` |

### 4.5 `RoomHeader`
Top of a room: back, name, meta, room-light bar.
- Top bar: height `Sizes.topBarHeight` 56. Back `IconButton` with disc, its target's left edge at `Spacing.screenMargin` − `Spacing.s2` = 12. The notice (5.5) sits in the top bar after the back button, gap `Spacing.s2` 8, vertically centred.
- Space under the top bar: `Spacing.s2` 8 (generated backdrop); with a backdrop image `Sizes.roomTitleImageOffset` 152, so the name sits in the lower part of the sharp region.
- Name: `TextStyles.headingL`, `onSurface`, 3 lines, "…" at the end.
- Meta: `TextStyles.body`, muted, `Spacing.s1` 4 under the name: "21.3° · 46% humidity", as lead and value (0.4): temperature the lead, humidity the value. Parts only if known; one part alone takes one line. Never cut (round 1: pass 2's "1 line, …" cut it to "21.3° · 46% humidi…" at 2.0).
- Room-light bar (4.6): `Spacing.s5` 20 under the meta (or the name). Absent without lights.

### 4.6 `RoomLightBar`
The room light at the top of a room. A tap behaves as the disc; a sideways drag sets the brightness of the room light (0.3.4).

Parameters for the room transition (foundations 12.4.3): `containerColour: ColorProducer` and `detailAlpha: () -> Float`, both read only in the draw or layer phase, defaulting to its palette role and `{ 1f }`. Feature code passes the morph values; nothing else in the component changes.

| Part | Spec |
|---|---|
| Size | full width; min height `Sizes.roomLightBarHeight` 80 |
| Shape | `Radii.card` 20 |
| Padding | left and right `Spacing.s5` 20; gap icon → text `Spacing.s4` 16 |
| Icon | `icon_light_ceiling`, `IconSizes.wide` 28 |
| Text | "Lights" (`room_light_name`) in `strong`; state in `support`: "1 of 3 on · 75%" or "Lights off" or "Light off" (one light). While a value drag runs, the state reads "n of m on · p%" with n the lights the drag sets (any on: those on; none on: every light that can set brightness, 0.3.4) and p the dragged value: `room_lights_of_on` and the percentage joined by `Formats.SEPARATOR`, as at rest (round 1: the build showed a bare "12%") |
| Fill | when on: `litFill` from the left, width = the mean brightness of the lights that are on |

| State | Appearance |
|---|---|
| off | `surface`, `onSurface`, state muted |
| on | `lit`, fill, `onLit`, icon `accentOnLit` |
| pressed | `surfacePressed` / `litPressed`, scale |
| pending | new state; ring + "Switching on" / "Switching off" |
| error | real state; outline `Strokes.error`; "Lights didn't respond" in `supportStrong` `warning` (`warningOnLit` when lit) |
| unavailable | every light unavailable: no fill, dashed `outline`, "Not reachable", not operable |
| disabled | 3.3 colours; tap shows "Not connected" |

TalkBack: "Lights, 1 of 3 on, 75 percent"; role Switch; custom actions "Brighter", "Dimmer".

### 4.7 `GroupHeading`
- `TextStyles.section`, muted, 2 lines. Space above `Spacing.sectionGap` 20; space to the cards `Spacing.headingToContent` 8. Min height `Sizes.groupHeadingHeight` 40 (text bottom-aligned).
- A room whose cards fall in a single group shows no heading for it.
- Edit mode: the name is followed by `icon_rename` (`IconSizes.inline`, muted) with `Spacing.inlineGap`; a tap on the name turns it into a `Field` (8.9) in place; the grip `icon_move` (`IconSizes.card`, `onSurface`) sits at the end in a `TouchTargets.min` target with `Modifier.groupGrip`: a vertical drag past slop picks the group up with its cards, with no long press (0.3.7). The heading's text is never a drag target.
- In code (round 0): `GroupHeading(name, isEditing, onRename: (String) -> Unit, onPickUp, onMove, onDrop, onMoveUp, onMoveDown, modifier)`. The component owns its in-place `Field` (the name is stored when the field loses focus or on IME Done; a cleared field restores the automatic name) and applies `Modifier.groupGrip` itself; feature code passes only state and lambdas. `onMoveUp` / `onMoveDown` are null for the first / last group.
- TalkBack: heading. Edit mode: "Lights, group"; actions "Rename", "Move up", "Move down".

## 5. Home parts

### 5.1 `Greeting`
`TextStyles.body`, muted, 1 line, min height `Sizes.greetingHeight` 24. Text by time of day (`TimeOfDay`): Morning 05:00–10:59, Afternoon 11:00–17:59, Evening 18:00–22:59, Night 23:00–04:59. Replaced by the notice (5.5) while the connection is not Connected.

### 5.2 `StatusLine` and `StatusPart`
- Each part: `TextStyles.headingM`, `onSurface`, 2 lines; followed by `icon_chevron` at `IconSizes.card` × factor(`headingM`) in muted, `Spacing.inlineGap` after the last word, on the last line (jury 14: chevrons scale with their text).
- **A part with a name (round 1)** ("Bathroom Leak Sensor: water detected", "Front Door Lock is jammed", "Front Door Lock unlocked", "Patio Door open", "Patio Door and 1 window open"): `StatusPart(name, format)` keeps the format's own words whole and cuts only the name. When the whole text with its chevron does not fit 2 lines, the name is shortened at a grapheme boundary and ends with "…" until it does ("Deckenleuchte Kinderz…: water detected"). Pass 2 cut the end of the text, so a warning part lost what was detected.
- Each part's target: full width, min height 48, padding top and bottom `Spacing.s1` 4.
- A warning part (water, smoke, gas, carbon monoxide, jammed) is in `warning`, chevron included.
- Quiet: one non-interactive line "All quiet" in `headingM` `onSurface`, min height 48, no chevron.
- Content and order: screens 1.3.
- pressed: text and chevron in muted.
- TalkBack: each part is a Button: "4 lights on, shows them". Quiet: plain text.

### 5.3 `FirstStartHint`
One dismissible line, shown after the first sign-in until dismissed or until edit mode is first opened. Its text, "Touch and hold here to change things." (`home_hint`), teaches a spot that is never a control: a long press on the hint row is a long press on the screen root, so the hint demonstrates itself and opens edit mode.
- `surface`, `Radii.card`, min height 48, padding `Spacing.s3` 12 top and bottom, `Spacing.s4` 16 left; `icon_hint` 24 in `onSurface`; text `body` `onSurface`, gap 12; close `IconButton` (no disc, `icon_close` 20) at the end, target 48.
- `Spacing.s2` 8 under the status line.
- TalkBack: the text; long-click label "Edit" (opens edit mode); custom action "Dismiss".

### 5.4 `SectionHeading`
"Favourites", "Rooms", level names, sheet sections.
- `TextStyles.section`, muted; min height `Sizes.sectionHeadingHeight` 40, text bottom-aligned with `Spacing.headingToContent` 8 below it. A heading of fixed copy ("Favourites", "Looking for Home Assistant", "No Home Assistant found on this network") wraps and is never cut; a heading that is a name (a level, a room in `StatusSheet` or Add card) takes at most 2 lines, then "…" (round 1: pass 2's "1 line" cut Connect's sentences at 2.0).
- Optional trailing `TextLink` at the end (All rooms ›, New room); then the row's min height is 48.
- TalkBack: heading.

### 5.5 `Notice`
The discreet line while the connection is not Connected (the **connection notice**), or, on Home only, while a ready update needs the user (the **update notice**; `decisions/update-mechanism.md` S8). The connection notice wins. It covers nothing and moves nothing.
- Home: it takes the greeting's place, the same height (`Sizes.greetingHeight` 24, grows only with font scale like the greeting). The update notice is tappable, so its slot is `Sizes.updateNoticeHeight` (48, the touch target) high, text centred vertically.
- Room and All rooms: in the top bar after the back button (connection notice only).
- Content: icon at `IconSizes.inline` (or `PendingRing`) in `onSurface`, gap `Spacing.inlineGap`, text `body` `onSurface`. The update notice ends with `icon_chevron` at `IconSizes.inline` × factor(`body`) in muted, after its last word.
- **Never cut (round 1).** Every notice text says which state the connection is in (jury 16), so it is a state value (0.4): it wraps at spaces and takes the lines it needs; the greeting slot and the top bar grow with it. Pass 2 cut it to one line, so at 2.0 "Home Assistant is…" and "Home Assistant …" (not reachable) read the same.
- **"as of" is a value (round 0).** The not reachable, offline and home-only texts are a lead ("Home Assistant not reachable", "No network") and a value ("as of 18:32", `connection_notice_as_of`): one line when both fit, else the time on a line of its own, whole and without the separator. Unlike 0.4's `LeadAndValue`, the lead is not cut: it wraps.
- In code: `Notice(connection: ConnectionNotice)` draws the connection notice; `ConnectionNotice` is a sealed type with one case per row below (`Starting`, `Reconnecting`, `Unreachable(asOf)`, `Offline(asOf)`, `HomeOnly(asOf)`). `UpdateNotice(version, onOpenUpdate, onEdit)` draws the update notice. Pass 2's two `Notice` overloads are renamed so that each concept has one name.
- It appears and leaves by cross-fading with the greeting over `Motion.fade` (foundations 12.5).

| Case | Icon | Text |
|---|---|---|
| Not Connected for less than `Timing.noticeDelay` | – | nothing shown |
| Starting (the link is up, Home Assistant is still starting) | `PendingRing` | "Home Assistant is starting" |
| Reconnecting, until `Timing.unreachableAfter` | `PendingRing` | "Reconnecting to Home Assistant" |
| Reconnecting, after that | `icon_server_unreachable` | "Home Assistant not reachable" · "as of 18:32" (lead and value) |
| Offline (phone has no network) | `icon_no_network` | "No network" · "as of 18:32" (lead and value) |
| Home only (`homeOnlyAway`: the saved server is reachable only at home and the phone is away; it wins over Reconnecting and Unreachable, not over Offline) (round 1, sign-in decision) | `icon_home_network` | "Home Assistant is reachable at home only" (`connection_notice_home_only`) · "as of 18:32" (lead and value) |
| Update notice: an update is `Ready`, its install path is `NeedsAllow` or `SystemDialog`, and it is still due this process | `icon_update` | "Update 0.3.0 is ready" (`update_notice`) |

- "as of" is the time of the last known state (jury 16: no network and server not reachable are told apart in text and icon). Live region polite.
- Starting is not an error: commands go through, and cards stay operable.
- The update notice: a tap opens Settings at its update section, which acknowledges it; it shows once per process and never on Room, All rooms or Settings. TalkBack: Button, "Update 0.3.0 is ready, opens Settings" (`update_notice_description`). No haptic.

### 5.6 `UpdateRow`
The update row in Settings (screens 6, `decisions/update-mechanism.md` S7). Home has no update row: it shows the update notice (5.5).
- `surface`, `Radii.card`, min height `Sizes.updateRowHeight` 64, padding `Spacing.s4` 16; `icon_update` 24 in `onSurface`, gap `Spacing.s4` 16; column: the phase's text in `strong` `onSurface`, and under it, when the phase has one, a supporting line in `support` muted. Neither is cut (round 0): they are fixed sentences from `copy.md` and the row grows with them; "needs your permission" and `Failed(Foreign)` did not fit two lines at f 1.0.
- While downloading, a `ProgressLine` (8.18) under the text, `Spacing.s2` 8 above it.
- The phase's action, when it has one, is a `MainButton` large, full width, `Spacing.s3` 12 under the row: the main action of Settings. Errors are text in the row, in `onSurface` with a `WarningMark` 20 before it (`warning`).
- Not pressable itself. TalkBack: one node with the text and the supporting line; the button is its own node.
- Phases, texts and actions: screens 9.

## 6. Weather

### 6.1 `HomeWeather`
| Part | Spec |
|---|---|
| Container | full width, `surface`, `Radii.card`, min height `Sizes.weatherHeight` 96, padding top/bottom `Spacing.s4` 16, left/right `Spacing.s4` 16 |
| Now | icon by condition at `IconSizes.large` 32, gap 12, then a column: temperature in `headingL` ("5°"), condition in `support` muted ("Cloudy"). The condition's text (`weather_<condition>`) and icon (`icon_weather_<condition>`) are passed in by `:app`, which maps `WeatherCondition` (round 0; 0.6) |
| Forecast | at the end: days of width `Sizes.forecastDay` 48, gap `Spacing.s1` 4. Each day, centred, gap `Spacing.s1` 4: weekday (`small`, `onSurface`), icon 20, high (`small`, `onSurface`), low (`small`, muted) |

### 6.2 Days shown
`days = floor((container width − 32 − now width − 12) / 52)`, at most 5, at least 0. The forecast starts tomorrow. At f ≥ `TextStyles.scaleNoForecast` (1.5): 0 days.

**The now width is fixed, not measured from the data (round 1):** now width = the icon's rendered size (`IconSizes.large` × min(f, `IconSizes.maxScale`)) + 12 + the now column's width, and the now column is max(`Sizes.weatherNowText` 76, the width of "−88°" and of "888°" in `headingL` at the current scale). Temperature and condition sit in that column; the condition wraps within it, at most 2 lines, "…". The number of days so depends only on the window width, the font scale and the locale, never on the temperature or the condition. Pass 2 measured the now text, so the block gained or lost a day when 5° became −4°. On 360 and at 1.0 this gives 3 days, on 412 and on 448 4 (pass 2: up to 5 on 448).

### 6.3 States
| State | Appearance |
|---|---|
| normal | as above |
| no forecast | now only |
| condition unknown | `icon_weather_unknown`; condition text "–" |
| unavailable | `icon_weather_unknown`; "Weather not available" in `support` muted in place of temperature and condition; no days |
| disabled | as normal, last known values |
| no weather control | the block is absent; the favourites grid is followed directly by the Rooms heading with its normal `Spacing.sectionGap` (no gap) |
| edit mode | scale `Sizes.editScale`; tap opens `WeatherEditSheet`; hidden: ghost |

Not operable; no role. TalkBack: "Weather, 5 degrees, cloudy. Tuesday 8 to 3 degrees, …".

## 7. Sheets

### 7.1 `Sheet`
Every sheet (glossary, Sheet: details sheets, edit sheets and the rest). Built on Material's `ModalBottomSheet` with `skipPartiallyExpanded = true`, restyled:
- container `surfaceSheet`; shape: top corners `Radii.sheet` 28; tonal and shadow elevation 0;
- scrim `Scrims.sheet`;
- grip area: height `Sizes.sheetGripArea` 28 at the top of the sheet, the grip `Sizes.sheetGrip` 40 × 4 centred in it, `Radii.full`, `onSurfaceMuted` at `Alphas.grip`;
- content padding: left and right `Spacing.screenMargin`; bottom `Spacing.sheetBottom` + navigation bar inset;
- height: its content, at most the window height minus `Sizes.sheetTopOffset` 56; longer content scrolls inside;
- dismissed by the back gesture, a swipe down or a tap on the scrim;
- nothing in a sheet opens a further screen; a sheet may replace itself with another sheet (Room → room picker) but never stacks: its content cross-fades in place and its height follows (foundations 12.5);
- motion: rises with `Motion.sheet`, leaves with `Motion.sheetEffects`, through `AppMotionScheme` (foundations 12.3); a long press inside a sheet never opens edit mode (0.3.1).
TalkBack: the sheet is a pane titled with its head name; focus starts at the head.

### 7.2 `FullHeightSheet`
Add card and crop only. Top edge at `Sizes.sheetTopOffset` 56 from the window top. A head row with the title and a close `IconButton` (disc `Sizes.backDisc` 48 in `surfaceField`, 2.3) at the end. Content scrolls under a fixed head.

### 7.3 `SheetHead`
- Icon `IconSizes.wide` 28 in `onSurface`, gap `Spacing.s4` 16; column: name `headingS` (2 lines), sub-line `support` muted.
- **What is cut (round 1).** A name (a card's, a room's) is cut with "…" (name 2 lines, a sub-line that is a name 1 line). Fixed copy is never cut: a sub-line such as "Home Assistant stays as it is", "Not reachable" or "Room" wraps. A head that sets a name inside fixed words ("Sign out of Maple House?") cuts only the name, as `StatusPart` does (5.2): the name is shortened with "…" until the whole head fits its 2 lines, so the words and the question mark stay. Pass 2 cut the reset reassurance and the sign-out question's end.
- Optional trailing element (none in pass 1).
- `Spacing.s4` 16 below it.
- Section headings inside a sheet: `SectionHeading` with `Spacing.sheetSectionTop` 24 above, `Spacing.headingToContent` 8 below.

### 7.4 `LightSheet`
Head: light icon, name, room.
1. `Slab` (8.1), brightness: height `Sizes.brightnessSlabHeight` 96; icon `icon_brightness`; text "Brightness"; value "60%" in `headingL` ("Off", `card_off`, while the light is off). A light that cannot set brightness has no slab; in its place a `ToggleRow` (8.10) with the light's icon (foundations 6.6), name "Light" (`sheet_light_switch`) and sub-line "On" / "Off"; a tap toggles it with `Haptics.toggleOn` / `toggleOff` (round 1: pass 2 left a colour light without brightness with no way to switch it in its sheet).
2. Section "White" (only with colour temperature): `Swatch` row (8.3) of the whites within the lamp's range, in this order: Candle 2200 K, Warm 2700 K, Soft 3500 K, Neutral 4500 K, Daylight 6500 K. Kelvin numbers are never shown. Selected: the white whose Kelvin is within 150 K of the lamp's.
3. Section "Colour" (only with colour): five swatches: Red, Yellow, Green, Blue, Violet. Sends hue/saturation: Red (0, 85), Yellow (45, 85), Green (120, 70), Blue (210, 80), Violet (270, 65). Selected: the one within 20° hue when saturation ≥ 40.
4. Section "Lights" (only for a light card that includes other lights, such as a light group; `decisions/layout-heuristics.md` departure 3): one `ToggleRow` (8.10) per included light, in natural name order, gap `Spacing.s2` 8: the light's icon (6.6) in place of the pin icon, its name, and its state as the sub-line ("On · 60%", "Off", "Not reachable"); lit when on; a tap toggles that light (`Haptics.toggleOn`/`toggleOff`); an unavailable one is drawn with the unavailable outline and opens nothing. An included light has no card of its own, so this list is its only control.

A choice sends at once (`Haptics.choose`) and turns the light on. States of the slab: 8.1. Error: the real state returns and an `ErrorLine` "<name> didn't respond." (`sheet_error`) shows under the control that failed, for `Timing.errorDwell`, with `Haptics.error` (round 1: one error line for every details sheet). If the light becomes unavailable while open: the sheet shows `UnavailableSheet`'s text in place of the controls.

### 7.5 `ClimateSheet`
Head: climate icon, name, room.
1. Target: `numeralXl`, `onSurface`, centred ("21°", or "20–24°" for a range). Under it `body` muted, centred: "Now 20.6° · Heating" (`sheet_climate_now`).
2. Step tiles (8.5), `Spacing.s6` 24 below: "Cooler" (`icon_cooler`) and "Warmer" (`icon_warmer`) side by side. Each tap moves the target by the control's step (Home Assistant's `target_temp_step`, else 0.5°) within its minimum and maximum; at a limit that tile is disabled. A range moves both ends. The command goes out `Timing.climateDebounce` after the last tap; the target shows pending meanwhile (ring after "Now …").
3. Section "Mode": `ModeTile`s (8.6), one per supported mode in the order Heat, Cool, Auto, Off. The selected mode is lit. A tap sends at once.
Error: an `ErrorLine` under the target: "Thermostat didn't respond." (`sheet_error`), and the real values return.

### 7.6 `CoverSheet`
Head: cover icon, name, room.
- Left: `CoverSlab` (8.2), 152 × 220.
- Right, gap `Spacing.s5` 20, vertically centred, gap `Spacing.s3` 12 between: three large `QuietButton`s, full remaining width, left-aligned content: "Open" (`icon_open`), "Stop" (`icon_stop`), "Close" (`icon_close_cover`). Each sends at once with `Haptics.run`.
- Garage doors and gates have no sheet (hold only, 3.8).
- Error (round 0, round 1): the slab returns to the real position and an `ErrorLine` "<name> didn't respond." (`sheet_error`) shows under the slab and buttons for `Timing.errorDwell`, with `Haptics.error`. Pass 2 used the card's "Didn't respond" here and the name elsewhere.

### 7.7 `MediaSheet`
Head: media icon, name, room.
1. Art 120 × 120 (`Radii.artSheet`), gap `Spacing.s4` 16 (E's 18 moved to the grid), column: title `headingS` 2 lines, artist `body` muted 1 line. Without art: the media icon at `IconSizes.large` in a 120 disc of `surfaceField`.
2. Transport, `Spacing.s6` 24 below, centred, gap `Spacing.s6` 24: Previous (disc `Sizes.transportSmall` 56, `surfaceField`, icon 24), Play/Pause (disc `Sizes.transportMain` 80, `action`, icon `IconSizes.large` in `onAction`, the main action), Next (56). Previous and Next only if supported.
3. Section "Volume" (if volume is supported): `Slab` with height `Sizes.volumeSlabHeight` 72, icon `icon_volume`, value "25%" in `headingS`, no name text.
4. "Turn off" `QuietButton`, full width, text only with its fill (no icon: no icon in the family means "turn off a player"), `Spacing.s6` 24 below, only if it can be turned off and is on.
Error (round 1): the real state returns and an `ErrorLine` "<name> didn't respond." (`sheet_error`) shows under the transport (or the volume slab, when the volume failed), with `Haptics.error`.

### 7.8 `CameraSheet`
Head: `icon_camera`, name, room. The still at full width, its own aspect ratio (16:9 if unknown), `Radii.artLarge`; under it `support` muted "Still · 18:38". Refreshes every `Timing.stillRefresh` while open.
- **No still yet (round 1):** in the still's place a `surfaceField` panel at 16:9, `Radii.artLarge`, with `icon_camera` at `IconSizes.large` in muted, centred; under it `PendingRing` and "Refreshing" (`card_camera_refreshing`) in `support` muted.
- **Refreshing** (the shown still is older than `Timing.stillStale` and a new one is loading): the old still; the line under it reads `PendingRing` + "Refreshing" instead of "Still · 18:38".
- **Error:** the last still (or the panel) stays, the line keeps "Still · 18:38" (or is absent without a still), and an `ErrorLine` "The still did not load." (`sheet_camera_error`) shows under it (round 1: pass 2 drew "Still not loaded" in `warning` without a `WarningMark` or full stop).

### 7.9 `SensorSheet` and `DetectorSheet`
Head: card icon, name, room. Then a list of the device's controls (its other sensors and detectors, auxiliary ones included, such as battery), each a `ValueRow` (8.11): name left, value right. Then `support` muted "Last changed 18:32". Read-only.

### 7.10 `GenericSheet`
For Generic cards that cannot toggle. Head: icon, name, room; `ValueRow` "State" → its state; `support` muted "Last changed 18:32".

### 7.11 `StatusSheet`
Opened by every status part (screens 1.3). A `Sheet` (7.1) at every length: its height is its content, at most the window height minus `Sizes.sheetTopOffset`, and a longer list scrolls inside; it is never a `FullHeightSheet` (round 0). Head: the part's icon is omitted; name = the part's text ("4 lights on"); no sub-line. Then per room, in room order: `SectionHeading` with the room name, then the concerned cards as a live, operable grid (Small, two columns; one column at f ≥ 1.5). Cards here are the same components as in rooms, without the room prefix. The list includes concerned cards that are hidden or left out (a window detector left in More still counts and shows here; `decisions/layout-heuristics.md` departure 4).

### 7.12 `UnavailableSheet`
From A (a/15, panel 4). Opened by a tap on any unavailable card.
- Head: `icon_unavailable`, the card's name, sub-line "Not reachable".
- Text `body` `onSurface`, up to 6 lines: "Home Assistant has no contact with this device right now." plus one piece of advice:
  - the device has a battery control: "A new battery or a shorter radio path usually helps." / „Meist hilft eine neue Batterie oder ein kürzerer Funkweg.“
  - otherwise: "Check that it has power and is in range." / „Prüf, ob es Strom hat und in Reichweite ist.“
- One `MainButton` "OK", full width, `Spacing.s6` 24 below. Closes the sheet.

### 7.13 `HoldConfirmSheet`
The non-gesture path to a lock, garage door or gate (3.13, 0.3.8), and the code path. Head: the card's icon, name, room. Text `body`: "Unlock Front Door Lock?" When the lock needs a code (`Capabilities.needsCode`): a `Field` (8.9) with placeholder "Code" (`sheet_code_placeholder`), number keyboard, password transformation, focused on open, `Spacing.s4` 16 below the text; the main button is disabled while it is empty. One `MainButton` "Unlock" (or "Lock", "Open", "Close"), full width; `QuietButton(fill = false)` "Cancel" under it. A hold that completes on a lock that needs a code opens this sheet instead of sending.

### 7.14 `CardEditSheet`
Edit mode, tap on a card (E's card edit sheet with A's rows, jury 4 and 18). Every change applies at once and is a `LayoutChange`; there is no Save or Cancel.
1. Head: the card's icon, its name, sub-line: card type and room ("Light · Living Room").
2. **Name**: `SectionHeading` "Name" with, at its end, `support` muted "Automatic: Floor Lamp" (1 line, "…"). A `Field` (8.9) with the current name and a clear button; clearing it and leaving the field returns to the automatic name. The name is stored when the field loses focus or the sheet closes.
3. **Icon**: heading "Icon" + "Automatic: floor lamp" (`edit_automatic_value` with the icon's spoken name `edit_icon_<name>`). `IconChoice` (8.7).
4. **Image**: heading "Image" + "Automatic: none" or "Automatic: album art" / "camera still". Two `QuietButton`s side by side, equal width, gap 12: "Choose image" (`icon_choose_image`) opens the system photo picker, then `CropSheet` with a circle frame; "Automatic" (`icon_reset`) is present only when an image is set.
5. **Size**: heading "Size". `SizeChoice` (8.8) with the type's allowed sizes.
6. `ToggleRow` (8.10): "Pin to favourites", sub-line "Stays on Home ahead of the others"; on = pinned.
7. `ValueRow` "Room" → "Living Room ›"; tap replaces the sheet with `RoomPickerSheet`.
8. Two `QuietButton`s side by side, equal width, gap 12, `Spacing.s6` 24 above: "Hide" (`icon_hide`) or "Show" (`icon_show`); "Reset card" (`icon_reset`), disabled when the card has no changes.
Opened from a favourite on Home, the sheet has no Size section, and its Hide button reads "Hide from favourites" (`edit_hide_from_favourites`): it hides the card from the favourites only and leaves it in its room.

Hide, Show and Reset card apply at once, close the sheet and offer Undo in the edit bar (8.14). Each is one edit step.

### 7.15 `RoomEditSheet`
Edit Home or All rooms, tap on a room card or room tile. Head: `icon_backdrop`, room name, sub-line "Room".
First, `Spacing.s4` 16 below the head: `QuietButton` "Open room" (`edit_open_room`), full width. It closes the sheet and opens the room through the room transition, still in edit mode.
1. **Name** row as 7.14.2 ("Automatic: Living Room").
2. **Backdrop**: `BackdropChoice` row (8.12).
3. Buttons: "Hide room" / "Show room"; "Reset room" (disabled without changes). The "More" room and proposal rooms can be hidden like any room; a created room's Reset removes it (its cards return to their generated rooms).

### 7.16 `BackdropSheet`
From the edit bar's Backdrop entry.
- Home: head `icon_backdrop`, "Backdrop and accent", sub-line "Home". `BackdropChoice` row with Automatic and Choose image. Section "Accent colour": `AccentChoice` (8.13). Under it, `support` muted: "Marks what is on and the main button."
- Room: head `icon_backdrop`, "Backdrop", sub-line the room name. `BackdropChoice` row with Automatic, From Home Assistant (only when the area has a picture) and Choose image.

### 7.17 `ResetSheet`
Head: `icon_reset`, "Reset to automatic", sub-line "Home Assistant stays as it is".
- Home: two `ResetRow`s (8.15), gap 12: "Home" with its count and summary; "Everything" with its summary, which names only the places that have changes (round 0): "9 changes in Home and 3 rooms" (`edit_reset_everything_summary`), "9 changes in Home" (`edit_reset_everything_summary_home`), "4 changes in 2 rooms" (`edit_reset_everything_summary_rooms`), or "No changes".
- Room: one `ResetRow`: the room's name with its count and summary.
- Under the rows, `support` muted: "Undo brings it back." (`edit_reset_note`).
- What each scope drops is `:layout`'s (`decisions/layout-heuristics.md` §8.7): Home also drops the accent and Home's backdrop; Everything drops every change but never the room proposal's answer or use. The count shown is the number of stored changes in the scope.
A Reset applies at once with no confirmation (it can be undone), closes the sheet, plays `Haptics.undo` and offers Undo in the edit bar. It is one edit step.

### 7.18 `NewRoomSheet` and `NewGroupSheet`
Head: `icon_add`, "New room" / "New group", sub-line none (room: none; group: the room's name).
- `Field` with placeholder "Name", focused on open, IME action Done.
- `MainButton` "Create", full width, `Spacing.s4` 16 below; disabled while the name is blank. A duplicate room name shows an `ErrorLine` "There is already a room with this name." (`edit_room_exists`, with its full stop) and keeps the button disabled.
- `NewRoomSheet` only, when the "More" room has room-word groups (screens 3.2): a section "Found in More" (`edit_new_room_from_more`), `Spacing.sheetSectionTop` above, with one `QuietButton` per group, wrapping, gap `Spacing.s2` 8: the group's name and count ("Bad · 3"). A tap creates that room at once with the class's name and words, and the matching cards move in by themselves (nothing else is stored).
Create closes the sheet. A new room opens in edit mode (screens 5.5). A new group appears at the end of the room as an empty group (3.15).

### 7.19 `RoomPickerSheet`
Head: `icon_rooms`, "Room", sub-line the card's name. A list of rooms (`ValueRow`s without values and without chevrons, since a tap chooses rather than opens, height `Sizes.rowHeightCompact` 56), the current one with `icon_check` 24 in `selection` at the end; the last row is "New room" with `icon_add` at `IconSizes.card` as its leading icon, which replaces the sheet with `NewRoomSheet` and moves the card into the new room on Create.

### 7.20 `WeatherEditSheet`
Head: `icon_weather_partly_cloudy`, "Weather". One `QuietButton` full width: "Hide weather" with `icon_hide` / "Show weather" with `icon_show`, as the card edit sheet's Hide and Show (round 0).

### 7.21 `AddCardSheet`
`FullHeightSheet`, title "Add card", sub-line "To Living Room" (Home: "To favourites").
- `SearchField` (8.9), focused on open.
- Count line `support` muted, `Spacing.s3` 12 above and `Spacing.s1` 4 below: "5 of 175 controls" (empty query: "175 controls").
- `ResultRow`s (8.16). Empty query: every control, grouped by room with a `SectionHeading` per room, rooms in Home order, the "More" room last, controls by name. With a query: matches only, in this order: name starts with the query, then a word in the name starts with it, then the room name matches; within each, by name. Matching ignores case and diacritics ("kuche" finds "Küche").
- No match: centred, `Spacing.s16` 64 below the count: `headingS` "Nothing matches “xyz”"; `body` muted "Search by name or room."
- A tap on Add places the card (screens 5.4), plays `Haptics.undo`, and changes the row's button to "Added". The sheet stays open.
- Lazy list; 300 rows scroll without layout cost per row beyond one line of text each.

### 7.22 `CropSheet`
`FullHeightSheet`, title "Choose the part to show" (backdrop and card image alike). The image fills the sheet's full width edge to edge, from under the head to the top of the button block (no side margins; round 1: pass 2's build let it run into the margins unscrimmed); a frame shows what is kept: for a backdrop the window's aspect ratio, as large as fits with `Spacing.screenMargin` around it; for a card image a circle of the content width minus 2 × margin. Outside the frame, side margins included: `Scrims.cropOutside`. Frame edge: `Strokes.cropFrame` (2 dp) in `FixedColours.onImage`. Drag moves, pinch zooms (1× to `Sizes.cropMaxZoom`, 4×). Bottom: `MainButton` "Use image" full width, `QuietButton(fill = false)` "Cancel" under it. The result is stored, for a backdrop, as JPEG quality 90 at the window's size in px, long side at most `Blurs.storedLongSide` (1440 px), then prepared (foundations 8.2); for a card image, as WebP quality 90 at `Sizes.cardImagePx` (256 × 256 px).

### 7.23 `SignOutSheet`
Head: `icon_sign_out`, "Sign out of Maple House?", no sub-line. Text `body`: "The app forgets this home and its access. Home Assistant stays as it is." `MainButton` "Sign out" full width; `QuietButton(fill = false)` "Cancel".

## 8. Controls inside sheets

### 8.1 `Slab`
Brightness and volume.
- Full width; height `Sizes.brightnessSlabHeight` 96 or `Sizes.volumeSlabHeight` 72; `Radii.slab` 24; padding left/right `Spacing.s6` 24; gap icon → text `Spacing.s4` 16. A `Strokes.hairline` inner outline in `hairline`, so the slab's extent shows when its `lit` sits on `surfaceSheet` (round 1).
- Content row, vertically centred: icon, name (1 line, "…"), then at the end the value; at least `Spacing.s4` 16 between name and value. When they do not fit, the name goes (0.7). Pass 2 set no gap ("Brightness1%").
- Off (value 0 or the light off): `surfaceField`, content `onSurface`; the value reads "Off" (`card_off`) for a light that is off, "0%" for a volume at 0. On: `lit` with `litFill` from the left at the value's width; content `onLit`, icon `accentOnLit`.
- Knob: a bar `Sizes.knobWidth` 4 wide, from `Spacing.s2` 8 below the top to 8 above the bottom, at the fill's edge, `onLit` at `Alphas.knob` (0.55), `Radii.full`. It is not drawn within `Spacing.s1` 4 of the bounds of the icon, the name, the pending ring and the value (clipped out there), so it never crosses content; where it passes content it shows as two short bars above and below it (round 1: pass 2's knob ran through "Brightness", the icon and the value's first digit).
- Value at the end: `headingL` (brightness) or `headingS` (volume), `tnum`.
- pending: ring before the value. error: `Strokes.error` outline in `warning` (off) or `warningOnLit` (on); an `ErrorLine` under the slab (`sheet_error`). Disabled (not Connected): 3.3 colours (`surfaceDisabled` off; `litDisabled` with `litFillDisabled`, content `onLitDisabled`, icon `accentOnLitDisabled` on), the drag is caught and its release shows "Not connected" (8.4).
- Gesture: the value drag of 0.3.4, relative to the slab's width; a tap does nothing. The knob and fill follow the finger; haptics `Haptics.brightnessStep` and `brightnessEnd` (volume too).
- TalkBack: a slider (`progressSemantics` with range 1–100, step 1) with "Brightness, 60 percent"; volume and brightness adjustable by the TalkBack slider actions in steps of 10.

### 8.2 `CoverSlab`
- 152 × 220 (`Sizes.coverSlabWidth`, `Sizes.coverSlabHeight`), `Radii.slab`; base `lit`; band `coverBand` from the top at (100 − position) % with the `Strokes.coverEdge` line in `onLit` at `Alphas.coverEdge` (in the sheet: `Alphas.coverEdgeSheet` 0.35, 3 dp `Strokes.coverEdgeSheet`).
- Value "60%" in `headingL` `onLit`, on `lit` and on the band alike (round 0: pass 2's `onSurface` on the band was light on a light band in dark theme; foundations 9.1 makes `onLit` hold on `coverBand`), `Spacing.s5` 20 from the left. **Placement (round 1):** bottom-left with `Spacing.s4` 16 below it while the open part (below the band's edge) is at least the value's line height + 2 × `Spacing.s4` high; otherwise top-left, `Spacing.s4` 16 below the slab's top, on the band. So the edge line never crosses the numerals (pass 2: through "10%", touching "30%"). It switches with the target position, without animation.
- A `Strokes.hairline` inner outline in `hairline` (as the slab, 8.1).
- pending (round 1): after release, the band at the target position, `PendingRing` in `onLit` before the value, until the reported position arrives. error: the band at the real position, `Strokes.error` outline in `warningOnLit` (it holds on `lit` and `coverBand`), and the sheet's `ErrorLine` (7.6). Disabled: base `litDisabled`, band `coverBand`, content `onLitDisabled`.
- A vertical drag (`draggable(Orientation.Vertical)`, past the touch slop) sets the target position (up = open), relative to the slab's height, following the finger with no easing; the command (`SetPosition`) is sent once on release, with `Haptics.run`. A tap does nothing. Reported positions afterwards animate the band with `Motion.stateChange`. Disabled: caught, "Not connected" on release.
- TalkBack: slider "Position, 60 percent open", steps of 10.

### 8.3 `Swatch`
- Column `Sizes.swatchColumn` 60 wide: disc `Sizes.swatch` 52 in the swatch colour with a 1 dp inner ring in `FixedColours.swatchEdge`; name under it in `small`, muted (selected: `onSurface`), gap `Spacing.s2` 8, 1 line.
- Selected: ring of `Strokes.selectionGap` in `surfaceSheet` then `Strokes.selection` in `selection`, outside the disc.
- Row: swatches spread with equal space between, first and last at the content edges, at least `Spacing.s2` 8 between two columns; when the columns and that least space do not fit, the row wraps (0.7). The selection ring is drawn outside the column and is never clipped (round 1).
- Disabled (not Connected, round 1): discs and the ring unchanged (the disc is the lamp's colour, not a state), every name muted; a tap sends nothing (8.4).
- Target 60 × 80 (≥ 48). `Haptics.choose`. TalkBack: the swatch's name only ("Warm"), role RadioButton, selected state from the role (round 0: the section heading "White" or "Colour" before the row is a heading node and says the group). The swatch name is never repeated with its group word.

### 8.4 `ChoiceTile` (base for 8.5, 8.6, 8.8)
- `Radii.card` 20; unselected `surfaceField`, content `onSurface`; selected (or lit) `lit`, content `onLit`, icon `accentOnLit`, with a `Strokes.hairline` inner outline in `hairline` (round 1: `lit` and `surfaceSheet` are nearly equal in light theme, and foundations 9.2 now keeps `lit` 1.25:1 from the unselected `surfaceField`); pressed `surfacePressed` / `litPressed` with scale.
- Cannot act (a climate limit): `Alphas.disabledControl` on fill and content.
- **Disabled, not Connected (round 1):** the disabled roles of foundations 9.3, as on cards: unselected `surfaceDisabled` with content `onSurface` (text) and muted (icon); selected `litDisabled`, content `onLitDisabled`, icon `accentOnLitDisabled`. So the last state stays readable (text 4.5:1, on/off 3:1 by the icon). A tap sends nothing, plays `Haptics.notConnected`, and the sheet head's sub-line reads "Not connected" (`card_not_connected`) for `Timing.stateLineDwell`. Pass 2 faded the whole tile to 0.38 (2.3:1 text). The same applies to every control in a details sheet while the connection is not Connected: `StepTile`, `ModeTile`, `Swatch` (8.3), `ToggleRow` (8.10), the slabs (8.1, 8.2), the transport and the cover buttons (`QuietButton`, 2.2).
- Content centred: icon, then text `strong` with gap `Spacing.s1` 4 (or `small` for size names).

### 8.5 `StepTile`
Climate Warmer and Cooler. Two tiles side by side, width (content width − `Spacing.cardGap`) / 2, height `Sizes.choiceTileHeight` 72; icon `IconSizes.wide` 28 and text in a row with `Spacing.inlineGap` (not stacked). Never lit (they are actions): rest `surfaceField`. When a tile's word does not fit, the two tiles stack (0.7). TalkBack: "Warmer, sets 21.5 degrees".

### 8.6 `ModeTile`
Climate modes. Tiles in one row, equal width, gap `Spacing.s2` 8, height `Sizes.choiceTileHeight` 72; icon 24 above, text `strong`, 1 line, never cut. When a mode's name does not fit its tile ("Automatisch" in a quarter of 320 dp), the tiles go two per row (0.7; round 1). Selected mode lit (jury 5: no segmented bar). Icons: Heat `icon_heating`, Cool `icon_cooling`, Auto `icon_mode_auto`, Off `icon_mode_off`. TalkBack: RadioButton.

### 8.7 `IconChoice`
- Discs `Sizes.swatch` 52 in `surfaceField`, icon `IconSizes.wide` 28 `onSurface`. Each disc sits in a cell of 64 (the disc plus its selection ring, 2 × (`Strokes.selectionGap` + `Strokes.selection`)); cells per row n = floor((content width + `Spacing.s2`) / (64 + `Spacing.s2`)) (4 on 360, 5 on 412 and 448), spread across the content width with equal space; as many rows as the choices need, row gap `Spacing.s3` 12 (round 1: pass 2's six discs in 320 dp left 1.6 dp between them, so the ring covered the neighbours, and its 12-icon cap dropped three scene icons). `Counts.iconChoicesPerRow` is withdrawn.
- Choices: the card type's icons from foundations 6.4 (Light: the seven light icons; Scene: the scene icons and `icon_scene`; Switch: outlet, switch; Cover: blind, curtain, garage, gate; Media: speaker, tv, receiver; Sensor and Detector: their kind icons; others: their type icon and `icon_generic`), the automatic one first.
- Selected: the swatch ring (8.3). `Haptics.choose`. TalkBack: the icon's spoken name from `copy.md` (`edit_icon_<name>`), RadioButton.

### 8.8 `SizeChoice`
Jury 5: size as three card-shaped choices.
- Up to 3 `ChoiceTile`s, equal width, gap `Spacing.cardGap`, height `Sizes.sizeTileHeight` 96.
- Inside, centred: a silhouette in `Radii.silhouette` 4, filled `onSurfaceMuted` (selected: `accentOnLit`): small 20 × 20, wide 44 × 20, large 44 × 44 (`Sizes.silhouetteSmall`, `…Wide`, `…Large`); under it, gap 8, the name in `small`: "Small", "Wide", "Large".
- Selected: lit. TalkBack: RadioButton "Wide, card size".

### 8.9 `Field` and `SearchField`
- `Field`: fill `surfaceField` in a sheet, `surface` on a backdrop (Connect's address field; round 1: `surfaceField` measured 1.04:1 against Connect's backdrop, `surface` keeps the 1.15:1 of foundations 9.1), `Radii.field` 16, min height `Sizes.fieldHeight` 56, padding left/right `Spacing.s4` 16; text `body` `onSurface`; placeholder `body` muted; clear button (`IconButton` without disc, `icon_close` 20, muted) at the end when not empty. Focused: `Strokes.fieldFocus` 2 dp inside in `selection`. Cursor `selection`.
- **One line (round 1).** Every field is single-line. Its text ends `Spacing.inlineGap` 8 before the trailing clear button or icon and never runs under it. Unfocused, a text longer than the field ends with "…" at a grapheme boundary (drawn by `AppText`, never cut mid-glyph); focused, it scrolls horizontally to the cursor. A field that holds a stored value (a name in `CardEditSheet`, `RoomEditSheet`, `GroupHeading`) shows it as text in `onSurface` with the clear button; the automatic value shows only in the heading's "Automatic: …" line, never as a placeholder.
- `RoomNameField` (room header in edit mode): `surface`, `Radii.field`, min height `Sizes.buttonHeightLarge` 64, text `headingM`, single-line as above, `icon_rename` 24 at the end when not focused (the text ends 8 before it).
- `SearchField`: as `Field` with `Radii.full`, `icon_search` 24 leading with gap 12.
- Error: `ErrorLine` under it.

### 8.10 `ToggleRow`
Jury 5: no Material switch; the app's lit language.
- Full width, min height `Sizes.buttonHeightLarge` 64, `Radii.card`, padding `Spacing.s4` 16; icon 24 (`icon_pin` when on, `icon_unpin` when off), gap 16, column: name `strong`, sub-line `support`.
- Off: `surfaceField`, `onSurface`, sub-line muted. On: `lit`, `onLit`, icon `accentOnLit`, with a `Strokes.hairline` inner outline in `hairline` (as a selected `ChoiceTile`, 8.4; round 1). Disabled (not Connected): 8.4.
- pressed: `surfacePressed` / `litPressed`, scale. `Haptics.toggleOn` / `toggleOff`.
- TalkBack: role Switch, "Pin to favourites, on".

### 8.11 `ValueRow`
- Min height `Sizes.rowHeightCompact` 56; optional leading icon at `IconSizes.card` in `onSurface`, gap `Spacing.s4` 16 (round 0: "New room" in the room picker); name `strong` left (2 lines); value `body` muted right; `icon_chevron` 20 muted when it opens something, none when a tap chooses; `Strokes.hairline` divider in `hairline` between rows in a list.
- **The value is never cut (round 1).** Name and value share one line when both fit with `Spacing.s4` 16 between them (the name may then take 2 lines). Otherwise the value takes its own line under the name, start-aligned, `Spacing.s1` 4 below it, and wraps (a value that is a lead and value, such as "homeassistant.local:8123 · at home", breaks at its separator first; an address breaks only as 8.17 says). Pass 2 cut "Connected" to "Conne…" and "1234.5 kWh" to "1234.5 k…".

### 8.12 `BackdropChoice`
- Tiles `Sizes.backdropTileHeight` 136 high and min(`Sizes.backdropTileWidth` 104, (content width − 2 × `Spacing.s4`) / 3) wide (96 on 360, 104 on 412 and 448), `Radii.card`, clipped, gap `Spacing.s4` 16, start-aligned for Home and Room alike (round 1: three 104 dp tiles and two gaps need 344 dp and the small phone has 320; pass 2's "Room: spread across the width" is withdrawn); name under each in `small`, centred, gap 8, never cut (round 0: the four names are fixed copy; "From Home Assistant" takes three lines at f 2.0).
- Automatic: the room face ramp of the generated palette (Home: the generated backdrop wash). From Home Assistant: the area picture. Choose image: `surfaceField` with `icon_choose_image` at `IconSizes.large`; once a chosen image exists, that tile shows it and is named "Your image"; a tap opens the picker again.
- Unselected tiles have a `Strokes.hairline` inner outline in `hairline`. Selected: the swatch ring. `Haptics.choose`.

### 8.13 `AccentChoice`
- Six `Swatch`es, in the order Lamp, Moss, Lagoon, Delft, Heather, Graphite, each in its own `accentSwatch(accent)` of the current palette (foundations 9.6.5), so every choice shows its own colour solved against this sheet.
- One row when W − 2 × margin ≥ 6 × `Sizes.swatchColumn` (W ≥ 400); otherwise two rows of three, row gap `Spacing.s3` 12.
- A choice applies app-wide at once.

### 8.14 `EditBar` and its undo line
- At the bottom over the screen content; `surfaceSheet`; top corners `Radii.sheet`; padding top `Spacing.s2` 8, bottom `Spacing.s2` 8 + navigation bar inset, left and right `Spacing.screenMargin` 20 for the entries and the undo line alike (round 1: pass 2 set none, and Undo ended 8 dp from the window edge).
- Entries: equal width; each min height `Sizes.editBarEntry` 64; icon `IconSizes.card` 24 `onSurface`, gap 4, name `small` `onSurface` (2 lines, centred). pressed: a `surfaceField` fill with `Radii.field` behind the entry.
- Home entries: Add card, Backdrop, Reset, Settings. Room entries: Add card, New group, Backdrop, Reset room. All rooms entries: New room, Reset (the Home and Everything rows, since the room order is Home's).
- Undo line: after a hide, show, reset, add, create or a move to another room, a line appears above the entries for `Timing.undoDwell`, separated by a `Strokes.hairline` divider: text `body` `onSurface` ("Living Room reset", 1 line, "…") and at its end a `TextLink` "Undo" with a leading `icon_undo` 20 and no chevron; its text ends at the margin and its extra target (2.4) lies on the side towards the line's text. Min height 48. It opens and closes with `Motion.undoLine`. A new change replaces it. Leaving edit mode removes it. Its Undo is the same as the edit header's (8.19). Live region polite.
- It rises from below with `Motion.editEnter` when edit mode opens, and leaves the same way.
- The screen content gets bottom padding equal to the bar's height so nothing ends up under it.

### 8.15 `ResetRow`
`surfaceField`, `Radii.card`, min height `Sizes.rowHeight` 72, padding `Spacing.s4` 16; column: name `strong`, summary `support` muted (2 lines); at the end a `QuietButton` "Reset" (fill `surface`). With no changes: summary "No changes" and the button disabled.

### 8.16 `ResultRow`
Add card search result.
- Min height `Sizes.rowHeight` 72; disc 48 `surfaceField` with the card's icon 24 (dropped from f ≥ 1.5, 0.7); gap 16; column: name `strong` (2 lines), sub-line `support` muted as lead and value (0.4): "Kitchen · Off" (room, state), or "Not shown automatically · Power" for auxiliary controls (the note is the lead, the kind the value; round 1: pass 2's one cut line lost the value); at the end a `QuietButton` "Add" (`icon_add` 20, padding 16) — or "Added" with `icon_check`, muted, disabled, when the control already has a visible card in the target.
- Divider `Strokes.hairline` in `hairline` between rows.
- TalkBack: "Coffee Machine, Kitchen, off. Add".

### 8.17 `ServerRow`
Connect: a server found on the network.
- `surface`, `Radii.card`, min height `Sizes.serverRowHeight` 80, padding `Spacing.s4` 16; disc 48 `surfaceField` with `icon_server` 24 (dropped from f ≥ 1.5, 0.7); gap 16; column: home name `strong` (2 lines, "…"), address `support` muted; `icon_check` 24 in `selection` at the end when selected.
- **Addresses (round 1)** (here, in a `ValueRow`, in the address `Field` unfocused): an address is never broken inside a host label or inside the port. It may break only after a "." and before a ":" (`Formats.address` inserts U+200B there, which draws nothing); at most 2 lines, then "…" at the end. Pass 2 broke "homeassista/nt.local" and "192.168.1.20:8/123".
- Selected: the swatch ring around the row (gap `surfaceSheet` → here the backdrop shows through the gap, so the gap is `backdropBottom`).
- More than one server: rows stacked, gap 12; one is selected (the first found).

### 8.18 `ProgressLine`
Update download. Height `Sizes.progressHeight` 8, `Radii.full`, track `hairline` (round 1: the track sits on the update row's `surface`, where `surfaceField` measured about 1:1 in dark theme), fill `onSurface` from the left at the progress. Under it `support` muted: "4.2 of 18 MB". TalkBack: progress semantics.

### 8.19 `EditHeader`
The top row in edit mode (glossary: edit header).
- Edit Home: in place of the greeting and status line, min height `Sizes.buttonHeightLarge` 64, `Spacing.s3` 12 under the status bar: "Edit Home" in `headingS` `onSurface` (2 lines), then at the end `IconButton` Undo (`icon_undo`, `IconSizes.card`, no disc, target `TouchTargets.min`), gap `Spacing.s2` 8, then `MainButton` "Done".
- Edit Room and All rooms: the top bar (`Sizes.topBarHeight`) holds back, then at the end Undo and `MainButton` "Done", gap `Spacing.s2` 8.
- Undo: disabled at `Alphas.disabledControl` when there is nothing to undo; a tap undoes the latest edit step with `Haptics.undo`. TalkBack: Button "Undo", read "dimmed" when disabled.
- At f ≥ 1.5 the edit name wraps; Undo and Done keep their targets.

### 8.20 `ProposedRoomRow` (round 0)
One proposed room on the room proposal screen (screens 8).
- Full width; `surface`, `Radii.card`, min height `Sizes.rowHeight` 72, padding `Spacing.s4` 16; not pressable, no icon.
- Column: the room's name in `strong` `onSurface` (2 lines); under it the devices line in `support` muted, 2 lines, "…" ("6 devices: Deckenlampe, Stehlampe and 4 more", `proposal_devices`). The names part is exact (round 1): one device, its name; two, "A and B" (`proposal_names_two`); three or more, the first two names in the proposal's order joined by ", " and the rest counted, "A, B and 1 more" (`proposal_names_more`). Never three names. The "More" row: name "More" (`room_more_name`), line "23 devices that fit no room" (`proposal_more_room`).
- Rows stacked with `Spacing.cardGap` between.
- TalkBack: one node, "name, devices line"; no role.

### 8.21 `FirstLoadStep` (round 0)
One line of Connect's first load (screens 7.5): `FirstLoadStep(text, isDone, isCurrent)`.
- A row: a leading slot `IconSizes.inline` × factor(`body`) square, gap `Spacing.inlineGap`, then the text in `body`, 2 lines. Min height `TouchTargets.min` 48, so the three steps keep their places while the text changes colour.
- Current (`isCurrent`, not done): text `onSurface`, slot empty. Done (`isDone`, which wins): text muted, `icon_check` in muted in the slot, faded in over `Motion.fade`. Coming: text muted, slot empty. No ring and no spinner.
- Steps stacked with no gap. TalkBack: each step one node, "Reading rooms, done" (`connect_step_done_description`) for a done step, the text alone otherwise; the current step's change is a polite live region.

### 8.22 `CleartextLine` (round 0)
The line that says a connection is plain http (glossary: Cleartext): under the address field on Connect (screens 7.3) and under the Home Assistant rows in Settings (screens 6).
- `icon_cleartext` at `IconSizes.inline` × factor(`support`) in muted, gap `Spacing.inlineGap`, text `support` muted, at most 3 lines, `Spacing.s2` 8 above it (as `ErrorLine`, 2.6, whose shape it shares, but never in `warning`: it is information, not an error). The text is passed in (`connect_cleartext`, `settings_cleartext`).
- TalkBack: the text; no role; not a live region.

## 9. Catalog
The debug catalog lives in `:design`'s debug source set, `design/src/debug/kotlin/io/github/hazymorning/zuhause/design/catalog/` (package `….design.catalog`), so the token check never sees it in `:app` (foundations 1.2); `:app`'s render harness renders it through the specimen `catalog`. Each catalog entry is named after its component (`lightCard`, `roomTile`, `genericCard`); an entry is never named "unresolved": a gap goes into the specification first (brief 4).

**What each entry renders:**
- every state in 0.1 that the component's table does not mark "–", and the reflow of 0.7 where it applies;
- every allowed size;
- with a debug overlay that outlines every touch target, so 48 and 64 can be checked on the render;
- with 40-character names: "Deckenleuchte Kinderzimmer mit Sternhimmel" (42) and "Living Room Floor Lamp by the Bookshelf X" (40), and with one-word names;
- sheets as their panel in place (`SheetFrame`: the sheet's container, grip, content and the scrim above it), because Material's modal sheet runs in its own window, which a render cannot capture; rising, dismissing by swipe, scrim or back, and focus starting at the head are checked in the emulator run;
- the gesture stills of foundations 15 (hold, value drag, move, undo), each at the named progress; the room transition's stills are the `:app` specimen `roomTransition` (foundations 15);
- every text style once with `fontWeightAdjustment` 300 (foundations 2.2), on the foundation pages (foundations 15);
- **(round 1)** the pressed state at press fraction 1 (the press settled: scale and pressed surface both shown), and every state a page names with its full appearance;
- **(round 1)** for every card that toggles, error (off), error (on), pending to on and pending to off (3.3);
- **(round 1)** composed pages (`homeComposed`, `roomComposed`) from one fixture in which every summary follows from what is shown: the status line, the room card meta and the room-light bar count the cards on the page (screens 10), and one page is in one language (English or German), formats included;
- **(round 1)** a state that names an accent (a chosen accent in `BackdropSheet` or `AccentChoice`) rendered under that accent (`AppTheme(accent = …)`), never under Lamp;
- **(round 1)** the colour role pages (`colourRoles`) show every "Must meet" pair of foundations 9.1 to 9.4 with its measured ratio and target, including those on `coverBand`, `surfacePressed` against `lit`, `lit` against `surfaceField`, and `warningOnImage` under `Scrims.roomCardImageWarning` over pure white;
- **(round 1)** a page is rendered whole into an emptied folder: the render step deletes the page's earlier PNGs first, so no render of a withdrawn entry or layout stays beside the current ones.

**The matrix (round 0)**, one fixed set so that the catalog is complete and still renders in batches the sandbox can hold:

| Backdrop | Themes | Font scales | Phones |
|---|---|---|---|
| `generatedSage` (the reference) | light, dark | 1.0, 1.3, 2.0 | small and large at 1.0 and 2.0; small at 1.3 |
| every other catalog backdrop (foundations 15) | light, dark | 1.0 | small |
| lit states once per accent (Lamp, Moss, Lagoon, Delft, Heather, Graphite), on `generatedHome` | light, dark | 1.0 | small |

The matrix applies to every area alike: control cards, Home and room parts, sheets and edit mode, form pieces (round 1: pass 2's build rendered sheets only on `generatedSage` and the three images, and no Home, room or sheet part per accent). The entries with lit states, which take the accent row, are: every card that can be lit; `roomCard`, `roomTile` and `roomRow` (lit disc), `roomLightBar` (on, dragging, disabled on), `roomHeader`; the sheets with lit controls (`lightSheet`, `climateSheet`, `coverSheet`, `mediaSheet`, `cardEditSheet`, `backdropSheet`) and their controls (`slab`, `coverSlab`, `modeTile`, `sizeChoice`, `toggleRow`, `iconChoice`, `accentChoice`, `swatch`, `mainButton`).

- **Font scales:** 1.0; 1.3, the largest scale of the platform's steps (1.0, 1.15, 1.3, 1.5, 1.8, 2.0) below `TextStyles.scaleOneColumn`, so the widest text any two-column layout must hold, and the first with `Counts.statusPartsScaled`; and 2.0, the brief's 200 %. 1.5 is not rendered: from 1.5 the layout is the same as at 2.0 (one column, no forecast, the reflow of 0.7) with smaller text, so 2.0 bounds it. `StatusLine` also renders at 1.15, the largest scale with three parts. Pass 2 named 1.0, 1.3, 1.5 and 2.0 for every page, which the harness's default of 1.0 and 2.0 did not render.
- **Haptics** and real gestures cannot be rendered; they are on the "check on a real phone" list with shadows (`Elevations.dragLift` draws nothing in Robolectric's renders), the wash dither and hold times.
