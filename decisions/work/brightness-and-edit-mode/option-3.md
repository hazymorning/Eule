# Brightness and edit-mode interaction, option 3: drawn lanes

Proposer 3 of 3. Angle: the best result for the user against the brief's principles and quality bar, even at higher
complexity. Seed: child-proofing. Written 2026-11-30 against Compose BOM 2026.11.01 (foundation and ui 1.13.0),
activity-compose 1.13.0, androidx.core 1.19.1 and Home Assistant 2026.11.3.
Evidence: `evidence/brightness-and-edit-mode/option-3/` (prototype source, `gestures.txt`, `undo.txt`, `run.txt`,
`touch-map.png`, and `sources.txt` with the exact lines relied on).

## 0. In one paragraph

Every gesture has its own drawn place, and each place means one thing. **A tap anywhere on a card does the card's one
action** (a light toggles). **Brightness has a drawn lane: the brightness bar**, the lower 48 dp of every light card
with brightness. Only a sideways slide that starts on the bar changes brightness. A tap on the bar is still the card's
tap, and up or down still scrolls. The same bar, 64 dp high, sits at the top of a room for the room light and in the
light sheet. **A lock acts only through its drawn hold control**, a 72 dp disc whose ring fills from touch-down. The
hold control is the one place where a long touch does not open edit mode, and a long press anywhere else on the lock
card does. **Edit mode is one framed mode:** the header becomes an edit bar with Undo and Done, tools sit at the
bottom, and every card shows its handles. Nothing in edit mode switches anything. Every edit is one **edit step** that
Undo takes back exactly, resets included. Steps are kept with the changes, so they survive a restart. One arbiter
decides what a touch means, in plain rules expressed in the system's own touch slop and long-press timeout. A
Robolectric prototype on Compose 1.13.0 ran 31 scenarios of these rules against a real `LazyColumn` and
`HorizontalPager`, and all 31 hold.

![touch map](../../../evidence/brightness-and-edit-mode/option-3/touch-map.png)

## 1. What the user sees

**A light card** (any size, if the light supports brightness). The whole surface turns on or off: the brief's "state
with its whole surface". The lower 48 dp holds the brightness bar. It is a drawn track, inset 16 dp, filled in the
accent up to the brightness, and it shows even when the light is off. The card's text says "On · 60 %" or "Off".
- A tap anywhere, bar included, toggles within one frame, with a toggle haptic.
- A sideways slide on the bar turns the light on if it is off. Brightness follows the finger: the fill moves to the
  finger's position within about 80 ms and then tracks it exactly. The left end of the track is off. Commands go out
  while the finger moves and once more on release (§3.3).
- A sideways slide on the upper part of the card changes nothing. The bar pulses once to show where brightness lives.
- Up or down from anywhere on the card scrolls the page.
- A touch that stays still for the system's long-press time opens edit mode. The card under the finger is already
  picked up, so the same gesture can move it.
- A light without brightness has no bar. Its card is a plain toggle.

**At the top of a room**: the room-light switch (64 dp) and a 64 dp brightness bar for all of the room's lights that
are on ("2 of 3 on · 75 %"). If none is on, the bar turns them all on at the finger's brightness. One command lists
every light. **In the light sheet** the same bar sits above white and colour.

**A room card in the room row**: a tap opens the room, its 64 dp switch toggles the room light, and a sideways slide
moves the row. A long press anywhere on it, the switch included, opens edit mode. Room cards carry no brightness: the
brief gives them "a room-light switch", and a brightness drag inside a sideways row could not be told from sliding the
row.

**A lock card**: the state ("Locked", "Unlocked", "Jammed") on the whole surface, plus the hold control at the end.
- Touch the hold control and its ring starts filling at once, while the card says "Keep holding". After 1.2 s
  (unlock) or 0.8 s (lock), scaled by the user's touch-and-hold setting, the command goes out with a confirm haptic, and
  the card shows "Unlocking…" until Home Assistant reports the new state.
- Let go early, or move the finger by one slop, and the ring runs back in 200 ms. Nothing is sent.
- A tap anywhere else on the card shows "Hold to unlock" for 2 s.
- A long press anywhere else on the card opens edit mode. The hold control never opens edit mode.

**Edit mode** (§3.5):
- The canvas steps back inside a visible frame, and the header becomes the edit bar: Undo, "Editing Kitchen", Done.
- The edit tools sit along the bottom: Add card, New group (New room on Home), Room (Home on Home), Reset.
- Every card shows a hide handle at the top end and a resize handle at the bottom end. Cards show their state but
  operate nothing. Hidden cards stay in place, faint, with a show handle.
- A tap on a card opens its edit sheet. A still touch picks the card up, and dragging moves it, with neighbours sliding
  aside. Quick swipes still scroll.
- Undo takes back the last step. Done, or the back gesture, leaves edit mode.
- Everything is saved as it happens.

## 2. The rules, in one table

The system gives two numbers. **Slop** is `ViewConfiguration.touchSlop`: 8 dp by default on a phone, 16 dp under
Robolectric. **Long-press time** is `longPressTimeoutMillis`: 400 ms by default, and 1,000 or 1,500 ms if the user
chose Medium or Long under "Touch & hold delay" (AOSP `ViewConfiguration.java:82`, Settings `arrays.xml:680`).
Compose's own touch slop and timeout come straight from these (`AndroidViewConfiguration.android.kt:32,41`). Every
rule below is written in these units, never in raw dp or ms. So the user's accessibility setting moves edit mode and
the hold with it.

| Touch, from where | Outside edit mode | In edit mode |
|---|---|---|
| Released within 2 slops of where it started, inside the card, not taken by anything else | The card's one action: light and switch toggle, scene runs, cover opens or closes, room card opens its room. On a lock card: the "Hold to unlock" text | Opens the card's edit sheet |
| Sideways, starting on a brightness bar: 2 slops of horizontal travel within 30° of horizontal | Brightness | Nothing (the bar is inert) |
| Sideways, starting elsewhere on a light card | Nothing; the bar pulses once | Nothing |
| Sideways on a room card | The room row slides | – (the room row is a list in edit mode, §3.5) |
| Vertical travel of 1 slop before any of the above | The page scrolls | The page scrolls |
| Still (within 1 slop) for the long-press time, anywhere on Home, a room or a details sheet, except on a hold control | Edit mode opens. The card under the finger is picked up, and moving now moves it | The card under the finger is picked up |
| Still on a hold control | The ring fills from touch-down; the command goes out at the end of the hold time | Inert: treated as part of the card (picked up after the long-press time) |
| Moving 1 slop on a hold control | The hold is cancelled; a vertical move scrolls | – |

Three details make these rules safe:
- **A sideways movement can never become a long press.** Compose's own long press is not cancelled by movement inside
  the bounds: `TapGestureDetector.kt:422–448` cancels only on consumption or leaving the bounds. The arbiter cancels
  it after 1 slop of travel, as Android Views do.
- **The bar waits for 2 slops, the same distance up to which a touch is still a tap.** A child's tap that drifts
  stays a toggle. Prototype run 2 found that capturing at 1 slop turned a 1.25-slop tap drift into a brightness
  change, and this rule fixed it (`run.txt`).
- **30° is the bound Compose itself uses** for nested draggables (`Draggable.kt:1481`, released with the
  nested-draggable conflict fix whose flag was removed before 1.13.0; release notes in `sources.txt`). The scroll
  parent wins at 1 slop of vertical travel while the bar waits for 2 slops of horizontal travel. So with fine-grained
  input the effective cone is atan(1/2) = 26.6°, and 30° at most when both thresholds fall in one event (prototype:
  28° scrolls with 24-step input and captures with 8-step input).

## 3. Mechanism

### 3.1 Types and files

| Module, package | Type | Role |
|---|---|---|
| `:design` `component` | `Modifier.cardInput(touch, enabled, onTap, onLongPress, onMove, onDrop, onSideways)`, a `Modifier.Node` delegating to `SuspendingPointerInputModifierNode` | The card's arbiter (§3.2). One per card, room card and group title, and one on the screen background (long press only) |
| `:design` `component` | `CardTouch` (one per card, `remember`ed) | Pointer ownership inside a card: `heldBy: PointerId?`, set by a hold control on its down |
| `:design` `component` | `BrightnessBar(brightness: () -> Int, onBrightnessChange: (Int) -> Unit, onBrightnessCommit: (Int) -> Unit, size: BrightnessBarSize, enabled, modifier)` | The drawn lane: track, fill and input (§3.3). `BrightnessBarSize.Card` is 48 dp; `.Room` and `.Sheet` are 64 dp |
| `:design` `component` | `HoldControl(action: HoldAction, holdMillis: Long, onHold: () -> Unit, enabled, modifier)` | The lock's disc, ring and input (§3.4) |
| `:design` | `Haptic` (enum of interactions) and `View.perform(haptic)` | One mapping from interaction to haptic constant (§3.8) |
| `:design` `component` | `EditBar`, `EditTools`, `EditHandle` | Edit-mode chrome (§3.5) |
| `:app` `card` | `LightCard`, `LockCard` and the other `<CardType>Card`s | Compose `cardInput`, `BrightnessBar` and `HoldControl`; no gesture code of their own |
| `:app` `edit` | `EditSheet`, `AddCardSheet`, `RoomEditSheet`, `ResetSheet`, `CardMove` (state of the card being moved) | Edit mode's sheets and move state |
| `:app` `home`, `room` | `HomeViewModel`, `RoomViewModel` | Glossary verbs: `toggle`, `setBrightness`, `hold`, `move`, `resize`, `hide`, `show`, `rename`, `setIcon`, `setImage`, `addCard`, `createRoom`, `createGroup`, `pin`, `unpin`, `setBackdrop`, `setAccent`, `reset`, `resetAll`, `undo`, `done` |
| `:layout` | `EditStep`, plus `LayoutChangeStore.record(step)` and `.undo()` | Steps over the compacted change list (§3.6) |
| `:ha-client` | `Command.SetBrightness(controls, percent)`, `Command.TurnOn/TurnOff`, `Command.Lock/Unlock` | Mapped in `HomeMapping.kt` to `call_service` (`light.turn_on` with `brightness_pct`, `light.turn_off`, `lock.lock`, `lock.unlock`), `target` listing the controls |

Names this option needs that the glossary does not have yet are in §3.11.

### 3.2 The card's arbiter

Compose dispatches every pointer event three times: Initial (parent first), Main (child first), Final (parent first)
("Understand gestures", `sources.txt`). The arbiter uses exactly that:

```kotlin
awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)        // a child's clickable may have consumed it
    if (!enabled || touch.heldBy == down.id) return@awaitEachGesture   // a hold control owns this pointer
    var travel = Offset.Zero
    val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { track(down) }
    when (early ?: if (travel.getDistance() <= slop) LongPress else track(down)) {
        Up -> onTap()                     // released, ≤ 2 slops, in bounds, never consumed
        Cancelled -> Unit                 // a child (bar) or the scroll container took it
        LongPress -> {
            onLongPress()                 // opens edit mode, or picks the card up inside it
            // From now on this card owns the pointer: consume in the Initial pass, before any child sees it,
            // so a switch or details target under the finger never fires on release.
            do { val c = awaitPointerEvent(Initial).change(down.id); c.consume(); onMove(c.positionChange()) }
            while (!c.changedToUpIgnoreConsumed())
            onDrop()
        }
    }
}
```

`track` reads the Main pass. It returns `Cancelled` when the change was consumed: a child sees it first in Main, and
the scroll container's consumption shows in Final. It adds travel, turns off the long press beyond 1 slop and the tap
beyond 2 slops, and reports `onSideways` once at 2 slops sideways if no child captured. The full prototype version is
`prototype/app/src/main/kotlin/proto/CardInput.kt`.

Why the hold control claims through `CardTouch` and not by consuming the down: Compose's `clickable` children (a
room-light switch, a details target) consume their down too. If the arbiter skipped every consumed down, a long press
on those would never open edit mode, against "long press anywhere". With the explicit owner, the prototype shows
both: a long press on the room-light switch opens edit mode, and its release does not toggle the room light
(`gestures.txt`).

The screen background (Home and Room outside any card, the header, the weather, group titles) carries a
`cardInput` with only `onLongPress`. A details sheet carries one too. A long press there closes the sheet and opens
edit mode with that card's edit sheet, so "long press anywhere" holds literally. Settings and Connect have none:
there is nothing automatic there to edit.

The arbiter is written as a `Modifier.Node` ("Modifier.Node was designed from the ground up to be far more performant
than" `composed`, custom-modifiers doc). It allocates nothing per event beyond the coroutine that
`SuspendingPointerInputModifierNode` already runs. It does not use `detectTapGestures` or `combinedClickable`, because
neither cancels a long press on movement. It also ignores `isDeepPress`: Compose's detector turns a firm press into an
immediate long press (`TapGestureDetector.kt:431`), and here that would shorten a deliberate wait.

### 3.3 The brightness bar

**Input** (prototype `brightnessInput`):
- The bar never consumes a down or an up, so a tap falls through to the card's arbiter.
- It captures at 2 slops of horizontal travel within 30°, and then consumes every move until up. Consumption cancels
  the card's tap and long press, and hands the scroll container's draggable to its pickup state, so the page does not
  move.
- Vertical or steep travel is never consumed, so `LazyColumn` scrolls as usual. Its draggable takes downs whether
  consumed or not (`Draggable.kt:853`).
- In edit mode the bar is inert.

**Mapping.** The track spans the bar's width minus a 16 dp inset at each end.
`b = clamp((x − inset) / (width − 2·inset), 0, 1)` gives `percent = round(b · 100)`, and 0 means off. At capture the
shown brightness springs from its current value to the finger's in about 80 ms (token `BrightnessCatchUp`), then
follows the finger 1:1. A slide therefore never jumps without being seen, and the fill ends under the finger, which a
child can read as "the light reaches as far as my finger". A tap never changes brightness (reference study 4.3.5).
Home Assistant's own bar does change it: its `singletap pressup` handler sets the value where the bar was touched
(`ha-control-slider.ts:241`).

**Drawing.** The fill is drawn in `drawBehind` from a `() -> Int` lambda. Following the finger therefore costs one
draw pass per frame and no composition or layout ("Defer reads as long as possible", performance doc). The text
"60 %" in the card's upper part recomposes only when the shown percentage changes.

**Commands.**
- `onBrightnessChange` drives the card's pending state at once, well within 100 ms.
- The view model sends `Command.SetBrightness(controls, percent)` with at most one command in flight per bar, at most
  one every 150 ms (token `BrightnessCommandInterval`), always carrying the newest value. Home Assistant answers
  `call_service` only when the action has run (`blocking=True`, `websocket_api/commands.py:336`), so a slow Zigbee
  light paces the stream by itself and a fast one is capped.
- On release, `onBrightnessCommit` sends the final value after the one in flight, so the light ends where the finger
  left it. 0 sends `TurnOff`. Home Assistant would also turn the light off for brightness 0 (`light/services.py:47`),
  but saying so is clearer.
- `:ha-client` sends `brightness_pct`, which Home Assistant converts as `round(255 · pct / 100)`
  (`light/helper.py:134`).
- While the finger is down, state events for that light do not move the bar: the finger wins. After release the card
  stays pending until the reported brightness rounds to the sent percentage. A light that settles elsewhere, such as
  a bulb with a minimum, shows its real value without an error. A failed command or 5 s without a state event
  returns the card to the real state with "No response".
- Whether a light has a bar follows Home Assistant's own rule: brightness is supported when any of
  `supported_color_modes` is not `onoff` (`light/helper.py:63`, `const.py:87`). `:ha-client` maps this to a capability.

**Placement rules the specification must keep.**
- The card bar is 48 dp high: a touch target, not the main touch target. The card's main action is its toggle, and
  that has the whole card. If the specification classes the bar as a main touch target, it grows to 64 dp and small
  light cards to 128 dp.
- A small light card is therefore at least 112 dp high: 64 dp for the upper part, the main touch target, plus 48 dp.
- At 200 % font size the upper part grows and the bar does not.
- Favourites are a wrapping grid. A light card never sits in a sideways row. If it did, the row would claim sideways
  travel at 1 slop, before the bar's 2, and the bar could never work there.
- The track's ends keep clear of the back gesture. The track starts at least `WindowInsets.systemGestures` from the
  screen edge (32 dp with 16 dp margins and the 16 dp inset), so no one aims a slide into the system's edge zone. No
  exclusion rects are set. The system honours only 200 dp of them per edge (View reference), and the back gesture
  must work everywhere, including the room transition's reverse.

### 3.4 The hold control

**Input** (prototype `holdInput`):
- The control sets `touch.heldBy` on its down, in Main, before the card's arbiter reads it.
- It reports `Pressed`, and the composable starts the ring animation at once, so effect shows on the next frame.
- `withTimeoutOrNull(holdMillis)` waits while the finger stays within 1 slop. An up returns `Released`, travel or
  consumption returns `Cancelled`, and the timeout means `Completed`.
- It never consumes movement, so a scroll that starts on the disc cancels the hold and still scrolls.
- In edit mode the control is disabled. The pointer is then the card's, so a long press on the disc picks the lock
  card up for moving.

**Durations.**
- `holdMillis = base × clamp(longPressTimeout / 400 ms, 1, 2.5)`, with base 1,200 ms to unlock and 800 ms to lock
  (tokens `HoldUnlock`, `HoldLock`, `HoldScaleMax`). A user who chose a Long touch-and-hold delay gets 3.0 s and
  2.0 s.
- Unlocking takes longer because it is the dangerous direction.
- The ring runs back in 200 ms (`HoldReturn`).
- With "Remove animations" the ring still fills, because it shows progress, not decoration. It fills in steps of a
  third.

**State and commands.** The hold acts by state:

| State | What the hold does |
|---|---|
| `locked` | `lock.unlock` |
| `unlocked`, `open`, `jammed` | `lock.lock` |
| `locking`, `unlocking`, `opening` | Pending, so the control is disabled |
| `unavailable` | The control is disabled |

These states come from `lock/const.py:30–36`. When the hold completes, the card is pending ("Unlocking…") until the
state event arrives. `jammed` is shown as an error. A lock that needs a code (`code_format`) opens the lock sheet at
completion to ask for it. That is one extra step, and the hold still had to come first.

**Why this coexists with "long press anywhere".**
- On the lock card, the hold control is the only place where a long touch does not open edit mode. It is drawn as a
  control with a ring, it says what it does from touch-down, and it is 72 dp, a main touch target.
- The rest of the lock card behaves like every other card.
- A user who meant to open edit mode on the disc sees "Keep holding" and the ring at once, and letting go sends
  nothing (prototype: a hold released at 800 ms sends nothing and opens no edit mode at 400 ms).

Rejected:
- A shorter or longer time on the same surface. Edit mode at 400 ms would always fire before a 1.2 s hold, and
  telling two durations apart is hard for a child.
- Making the whole lock card the hold target. That breaks "long press anywhere" for the largest part of the card.

**The same control fits other dangerous card types.** A garage door or a gate (cover kinds) could use the hold
control too. That decision belongs to the cover card's owner. The mechanism needs no change.

### 3.5 Edit mode

**Entering.**
- A long press anywhere, as in §2, gives a long-press haptic. The frame appears in 200 ms (`EditEnter`): the canvas
  scales to 0.96, an outline frames it, the header crossfades into the edit bar, the tools slide up and handles fade
  in.
- "Remove animations" cuts all of this, because Compose follows the animator duration scale.
- `isEditing` is one app-wide flag, owned by the activity-scoped holder that the state decision picks and saved in its
  `SavedStateHandle`. Rotation, process death and return from the background keep it. A fresh launch starts outside
  edit mode.
- TalkBack users get the same entry from a custom action "Edit" on every card, room card, the header and the weather.
  `onLongClick` is labelled "Edit" too (§3.7).

**What edit mode shows.** The table names each screen element and gives its touch target.

| Element | Home | Room |
|---|---|---|
| Edit bar (top, replaces the header) | Undo (48 dp, icon and word) · "Editing Home" · Done (main action, accent, 64 dp) | Undo · "Editing Kitchen" · Done |
| Edit tools (bottom, four 64 dp targets) | Add card · New room · Home (backdrop, accent) · Reset | Add card · New group · Room (name, backdrop, accent, hide room) · Reset |
| On each card | Favourites: pin handle (accent when pinned) and hide handle (hides it from favourites only) | Hide handle (top end), resize handle (bottom end); hidden cards faint, in place, with a show handle |
| Rooms | The room row turns into a vertical room list: picture, name, lights-on count, hide handle. A still touch picks a room up to reorder; a tap opens that room, still editing | – |
| Group titles | – | Tap: rename or hide the group. Still touch: move the group |
| Weather | Hide handle | – |

The room row becomes a list because a sideways row cannot carry both "slide the row" and "drag a room to reorder"
without a timing rule, and because a list shows all thirty rooms of a large home at once. The cost is a layout change
on entering. The animation follows each room card into its row.

**Verbs, and where each happens.** Each verb is one `LayoutChange` subtype (glossary) and one edit step.

| Verb | Gesture |
|---|---|
| Move | Pick up by a still touch, drag. Neighbours slide aside, through `animateItem()` in lazy layouts. A drop slot shows where the card lands. Within 64 dp of the top or bottom edge the page scrolls, faster the deeper the finger, up to 1,200 dp/s. Dropping in another group moves the card there. Another room: the edit sheet's "Room" field. TalkBack: custom actions "Move earlier" and "Move later" |
| Resize | The resize handle cycles Small → Wide → Large, and the handle shows the next size's name. In the edit sheet: three pictured sizes |
| Hide, show | The hide handle; a hidden card stays as a faint card with a show handle until Done |
| Rename | The edit sheet's name field; for a room, the Room sheet; for a group, a tap on its title |
| Set icon | The edit sheet: icons for this card type and kind first, then the whole family |
| Set image | The edit sheet: the system photo picker (`PickVisualMedia`), cropped, stored on the phone; "No image" returns to the icon |
| Add card | Add card: a search sheet over every control, auxiliary ones included, saying which already have a card. The new card goes to the end of the current group in a room, or into favourites as pinned on Home |
| Create room, create group | New room or New group: a name, then an empty room (always shown) or an empty group, which the user fills by moving cards |
| Pin, unpin | The pin handle on Home; "Pin to Home" in the edit sheet in a room |
| Set backdrop, set accent | The Home or Room sheet: the photo picker, "Generated", and the accent swatches (app-wide) |
| Reset | The Reset sheet: "Reset Kitchen" (or "Reset Home") and "Reset everything", each with one line saying what returns ("7 changes in Kitchen go back to automatic"). Both are one step and can be undone |

Leaving edit mode:
- Done, or the back gesture, which is `BackHandler(enabled = isEditing)`. In activity-compose 1.13.0 the handler
  composed last among the enabled ones wins (`BackHandler.kt:86`), and the screen's content composes after
  `NavDisplay`'s. Back therefore always leaves edit mode first and never closes the room under it.
- Nothing is lost by leaving, because every step is already stored.
- A card dropped where it was picked up records no step.

**Child-proofing of the mode itself.**
- In edit mode nothing switches. Cards show their state, the brightness bar and hold control are inert, and taps open
  the edit sheet.
- A child who opens edit mode by accident and pokes around can do nothing that Undo does not take back.
- The frame and the changed header make the mode visible without reading.
- There are no confirmation dialogs. Reset already asks inside its own sheet, and Undo covers everything else.

### 3.6 Undo and reset

The layout decision stores a compacted, ordered list of `LayoutChange`, at most one per key (verb and target). It
also drops a change instead of storing one when the edit equals generation, such as a resize back to the generated
size. Undo has to work with exactly that. So each step records, for every key it writes, what stood there before and
at which index:

```kotlin
// :layout
public class EditStep(val written: List<ChangeKey>, val before: List<KeySlot>)   // label: first key's verb and target
public class KeySlot(val key: ChangeKey, val change: LayoutChange?, val index: Int)   // change == null: key was absent

// LayoutChangeStore
fun record(writes: List<Pair<ChangeKey, LayoutChange?>>)   // null = drop, i.e. back to automatic
fun undo(): EditStep?   // removes every key the last step wrote, then re-inserts the old ones at their old indices
```

- **Exact.** Undo puts back the list exactly as it was, order included. Order matters when moves are stored as
  anchors ("after card X"). Prototype: a scripted sequence of hide, resize, rename, move, resize, resize back to
  automatic, reset of a room and reset of everything, undone step by step, matches the list before each step every
  time. 2,000 random sequences with 39,498 undos give 0 mismatches (`undo.txt`).
- **Persistent.** Steps live in the same file as the changes, `layout_changes.json`:
  `{"changes": […], "steps": […]}`. Both are written in one atomic write, through whatever mechanism the persistence
  decision fixes, so a crash can never leave a step without its change. At most 50 steps are kept; the oldest drop
  off.
- **Across sessions.** Undo stays available after Done and after a restart. The Undo target's description names the
  step: "Undo: hide Reading lamp" (name looked up now, verb stored).
- **Images.** Backdrop and card images are stored under a name derived from their content. A file is deleted only when
  neither a change nor a step refers to it, so undoing "set backdrop" brings the old picture back.
- **Server drift.** If Home Assistant removed a device since, undoing a step about it stores a change whose target is
  gone. That does nothing, exactly as for any stale change.
- **Reset** is `record` with every key of the room (or all keys) set to null. Undoing it brings every change back in
  its place.

### 3.7 TalkBack and other services

| Node | Semantics | What a TalkBack user does |
|---|---|---|
| Light card | `Role.Switch`, `toggleableState`, `stateDescription` "On, 60 %", `onClick` toggles, `onLongClick(label = "Edit")`, `customActions` "Edit" and "Details" | Double-tap toggles; the actions menu edits or opens the sheet |
| Brightness bar | `contentDescription` "Brightness", `progressBarRangeInfo(current, 0f..100f, steps = 19)`, `setProgress` | Compose exposes it as a SeekBar with scroll forward and backward. The step is (max − min) / (steps + 1) = 5 % (`AndroidComposeViewAccessibilityDelegateCompat.android.kt:1011–1032, 1595–1605`). The same pending, throttle and commit path as the finger |
| Hold control | `Role.Button`, `contentDescription` "Front door, locked", `onClick` announces "Hold to unlock" through the card's live region, `onLongClick(label = "Unlock")`, `customActions` "Unlock" | Double-tap explains. Double-tap and hold unlocks. Either TalkBack performs the long click, or the framework delegates a real held touch to the control's centre and the ring fills while the user holds (`TouchExplorer.java:390, 454`). Which path is taken depends on TalkBack's settings (`TouchExplorer.java:1291`), and both are deliberate. The actions menu offers "Unlock" too |
| Edit mode | The edit bar has `paneTitle` "Editing Kitchen". On each card: custom actions "Move earlier", "Move later", "Size: Wide", "Hide", "Edit card". Undo's description names the step | Every edit verb works without dragging |

The prototype read these semantics back from the composed tree (`gestures.txt`, last block). The SetProgress action
set brightness to 30 through the same path as the finger.

Switch Access and Voice Access use the same custom actions; the Compose semantics doc recommends custom actions for
exactly these users. At 200 % font size the upper part of each card grows, while the bar, the hold control and the
handles keep their sizes. The edit bar wraps to two lines, and its targets stay 48 and 64 dp.

### 3.8 Haptics

Compose's `HapticFeedbackType` maps to the `View` constants through androidx.core, which falls back below API 34 and
API 30 (`HapticFeedback.android.kt`, `HapticFeedbackConstantsCompat.java:326–353`). Everything respects the user's
touch feedback setting (haptics doc).

| Interaction | Haptic | Below API 34 (androidx.core fallback) |
|---|---|---|
| A card toggles, room-light switch | `ToggleOn` / `ToggleOff` | `CONTEXT_CLICK` / `CLOCK_TICK` |
| Brightness reaches 100 % | `SegmentTick` | `CONTEXT_CLICK` |
| Brightness reaches off at the left end, or leaves it | `ToggleOff` / `ToggleOn` | as above |
| A hold reaches 1/3 and 2/3 | `SegmentTick` | `CONTEXT_CLICK` |
| A hold completes | `Confirm` | `CONFIRM` (API 30+), `VIRTUAL_KEY` (29) |
| Edit mode opens | `LongPress` | `LONG_PRESS` |
| A card is picked up in edit mode | `HapticFeedbackConstants.DRAG_START` through `ViewCompat` (Compose's enum has no drag start) | `LONG_PRESS` |
| The drop slot changes while moving | `SegmentFrequentTick` | `CLOCK_TICK` |
| Drop | `GestureEnd` | `GESTURE_END` (30+), `CONTEXT_CLICK` (29) |

There is nothing for a capture, a hint, an undo or an error: the brief ties haptics to switching, and an error arrives
after the finger has left.

### 3.9 Tokens (in `:design`, values for the specification's critique rounds to tune)

| Token | Value |
|---|---|
| `TapToleranceSlops` | 2 (× system touch slop) |
| `SidewaysAngle` | 30° |
| `BrightnessBarHeight` | Card 48 dp, Room 64 dp, Sheet 64 dp |
| `BrightnessTrackInset`, `BrightnessTrackThickness` | 16 dp, 8 dp |
| `BrightnessCatchUp` | spring, stiffness 1,500, damping ratio 1 (≈ 80 ms) |
| `BrightnessCommandInterval` | 150 ms |
| `HoldControlSize` | 72 dp |
| `HoldUnlock`, `HoldLock`, `HoldScaleMax`, `HoldReturn` | 1,200 ms, 800 ms, 2.5, 200 ms |
| `HoldHintDuration` | 2,000 ms |
| `EditEnter` | 200 ms, emphasised easing; canvas scale 0.96 |
| `EditHandleSize` | 48 dp target, 32 dp disc |
| `EditAutoScrollZone`, `EditAutoScrollSpeed` | 64 dp, 1,200 dp/s at full depth |
| `BrightnessHintPulse` | 240 ms, once per gesture |

The step limit (50) is a `:layout` constant, not a design token.

### 3.10 What this asks of other decisions

- **Layout heuristics**:
  - `LayoutChangeStore` keeps steps beside changes in one atomic write.
  - Hide on Home is scoped to favourites.
  - A created room is always shown.
- **Design specification**:
  - Small cards are at least 112 dp high.
  - Favourites are a grid, never a sideways row.
  - The bar's look is calm: a track, not a second card inside the card.
  - Every edit-mode element in §3.5 gets a drawn state.
- **Details target** (reference study C2): it may sit anywhere in the upper part of the card, never on the bar, and is
  never a long press.
- **State decision**: one app-wide `isEditing`, saved.

### 3.11 Proposed glossary rows (to add before code uses them)

| Term (code form) | Meaning | German UI | Forbidden |
|---|---|---|---|
| **Brightness bar** (`BrightnessBar`) | The drawn track that shows and sets brightness by a sideways slide: on a light card, at the top of a room, in the light sheet | – | slider (except API), dimmer, level bar |
| **Hold control** (`HoldControl`) | The disc on a lock card that acts only when held; its ring fills from touch-down | – | lock button, slide to unlock |
| **Edit bar**, **edit tools** (`EditBar`, `EditTools`) | Edit mode's top bar (Undo, title, Done) and bottom row (Add card, New room or group, Home or Room, Reset) | Bearbeiten, Fertig | toolbar, action bar |
| **Edit sheet** (`EditSheet`) | The sheet for one card in edit mode: name, icon, image, size, room, group, pin, back to automatic. A second sheet suffix beside the details sheet | – | card settings, properties |
| **Undo**, **edit step** (`undo`, `EditStep`) | Taking back the last edit step. One step is everything one edit wrote, a reset included | Rückgängig | revert, history (for steps); undo never means reset |

## 4. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "Child-proof. One tile, one action." | A tap on any card, bar included, does its one action. The second and third things a card can do each have their own drawn place (bar, hold control, details target), and none of them responds to a tap differently from the card: there is no hidden split. The reference study found that every app with two invisible tap zones draws complaints |
| "Large targets" | Toggle: the whole card (at least 64 dp high, 112 dp for a small light card). Bar: full card width × 48 dp. Room bar 64 dp. Hold control 72 dp. Edit tools 64 dp, handles 48 dp |
| "image and icon before text" | The bar and the ring explain themselves; text ("Hold to unlock") only follows a wrong tap |
| "immediate feedback" | Toggle and pending state in the next frame. The bar moves at capture. The ring starts at touch-down. The edit frame appears at the long-press moment |
| "nothing dangerous behind a casual tap" | A tap on a lock only explains. Unlocking needs 1.2 s of stillness on the disc, or more with a longer touch-and-hold setting. Edit mode switches nothing, and every edit can be undone |
| "Flexible on demand. One edit mode changes everything automatic and can undo it." | One app-wide mode reaches every verb in the brief. Undo takes back any step exactly, across restarts. Reset per room and overall is itself undoable |
| "Light (tap toggles, brightness on the card, colour and temperature in the sheet)" | Tap toggles. The bar is on the card in every size. Colour and white stay in the sheet |
| "lock (press and hold only)" | Only the hold control acts, only when held for the hold time, in both directions. TalkBack's equivalent is double-tap and hold, or a menu action |
| "A card shows its state with its whole surface." | On or off flips the whole surface. The bar adds the brightness; it does not replace the surface state |
| "Edit mode, by long press anywhere: move, resize (small, wide, large), hide, rename, change icon and image, add a card (search over every entity), create a room or group, pin a favourite, choose backdrop and accent, reset to automatic per room and overall." | Long press on Home, a room or a details sheet, on any card, switch, bar or empty space. The one exception is the hold control, which is drawn as one. Every verb is in §3.5 |
| "favourites, switchable in place" | Favourites are the same cards with the same bar and hold control, in a grid |
| "rooms as large cards sliding sideways with the next one showing, each with backdrop, name, temperature if known, lights-on count and a room-light switch" | The room row is untouched: sideways slides it, its switch toggles, and nothing on it fights the row (prototype) |
| "Every tap shows effect within 100 ms." | All effects are local first and drawn in the next frame; Home Assistant reconciles afterwards |
| "switching gives haptics" | Toggle haptics on every switch, both ends of the brightness bar, and the hold (§3.8) |
| "touch targets (48 dp minimum, 64 dp for primary controls)" | §3.9. The card bar counts as secondary at 48 dp; §3.3 says what changes if it does not |
| "TalkBack reads all main paths sensibly." | Two nodes per light card (switch, seek bar with 5 % steps), the hold as a long click or action, edit verbs as custom actions (§3.7) |
| Acceptance 6: "move, resize, hide, add any entity, create a room, pin, reset. All survive a restart." | Each is a stored change written atomically with its step. Undo survives too |
| "Rotation, process death and return from background lose nothing." | `isEditing` is saved. Only a card in mid-drag returns to where it was picked up |

## 5. Cost

**Code** (estimates, excluding the cards' visuals, which every option needs):

| Part | Lines |
|---|---|
| `:design`: `cardInput` node | ~220 |
| `:design`: `BrightnessBar` | ~180 |
| `:design`: `HoldControl` | ~160 |
| `:design`: `Haptic` | ~50 |
| `:design`: `EditBar`, `EditTools`, `EditHandle` | ~300 |
| `:app` `edit`: move state with drop slots and auto-scroll | ~350 |
| `:app` `edit`: edit sheet | ~280 |
| `:app` `edit`: add-card search | ~220 |
| `:app` `edit`: room and home sheets | ~200 |
| `:app` `edit`: reset sheet | ~90 |
| `:app` `edit`: room list on Home | ~180 |
| `:app` `edit`: accessibility actions | ~120 |
| `:app`: brightness commands (throttle, in flight, pending, commit) | ~140 |
| `:app`: lock hold states | ~80 |
| `:layout`: `EditStep`, `record`, `undo` | ~120 |
| `:layout`: test against the stored list (pure logic, costly if silently wrong: the brief's own test criterion) | ~120 |
| **Total** | about 2,800 |

Against a whole-card drag, the bar costs roughly 150 lines more. The undo journal costs about 250, and the explicit
arbiter about 100 over `combinedClickable`. No new dependency.

**Complexity.** Three input components share one rule set and one ownership object. They are each small, but their
interplay is the risky part: every new control placed on a card must be checked against §2. The prototype's 31
scenarios are the regression list for that. They should live as an emulator-run scenario or a `:design` check, not as
composable tests, which the brief rules out. Edit mode is the largest piece: drag reordering with mixed card sizes and
auto-scroll is the hardest single feature in the option.

**Runtime.** Following the finger is draw-only. One coroutine per card handles pointer input, idle between gestures.
The undo journal adds at most 50 entries to a file that already holds the changes.

## 6. Evidence

### 6.1 Prototype (`prototype/`, results in `gestures.txt`, `undo.txt`, run log in `run.txt`)

A throwaway Android project on the project's exact versions, run under Robolectric:
- A `LazyColumn` page holding a `HorizontalPager` room row (room cards with a `clickable` room-light switch), light
  cards with the bar, switch cards and a lock card with a 1.2 s hold control.
- Gestures injected with `performTouchInput`, with every distance in slop units.
- Semantics read back from the composed tree.

All 31 scenarios pass:

| Group | Scenarios |
|---|---|
| Taps | On the card and on the bar: toggle. Drift of 0.75 and 1.5 slop on the bar: still a toggle. 2.5 slop: brightness |
| Brightness | 120 dp slide: commands at 28, 41, then 50 on release, throttled. 14°: brightness. 28° fine-grained and 56°: the page scrolls. A vertical scroll from the bar: scrolls |
| Upper part of a light card | A sideways slide: the hint only |
| Edit mode | A still touch on the bar or a card opens it, with no toggle and no brightness. A slow 0.6-slop creep still opens it. A 1.5-slop slide then still: a tap, no edit mode. 2.5 slop: nothing. Long press then drag 272 dp: the card moves 2 places and the page does not scroll. In edit mode: a tap selects; the bar and the hold control are inert; a long press on the disc picks the lock card up |
| Lock | Tap on the card: the text. Tap on the disc: nothing. Held 800 ms: nothing, and no edit mode at the 500 ms long-press time. Held 1,300 ms: one unlock. A scroll from the disc: hold cancelled, page scrolled. A long press on the card beside the disc: edit mode |
| Room row | Tap opens. Its switch toggles only the room light. Sideways moves the row with no open and no hint. A long press on the switch opens edit mode, and its release does not toggle |
| Accessibility | SeekBar range 0–100, steps 19, SetProgress works. The card is a Switch with long click "Edit" and actions Edit and Details. The hold control is a Button with long click "Unlock" and action Unlock |

The runs changed the design twice (`run.txt`):
- The bar's capture distance went from 1 to 2 slops, after a drifting tap became a brightness change.
- The hint threshold moved to the tap tolerance.

**What the prototype does not show:**
- How it feels. Robolectric's slop is 16 dp and its long-press time 500 ms, where a phone has 8 dp and 400 ms. The
  rules scale with them, but a real finger's noise is not simulated.
- Frame timing.
- TalkBack itself: the semantics are read, not driven.
- Deep press.
- Drag reordering with mixed card sizes. The prototype moves cards in a single column.

### 6.2 Sources

- Compose foundation and UI 1.13.0, and androidx.core 1.19.1, read in their sources jars from Google's Maven: drag
  slop and angle rules, tap and long-press detection, the view configuration, haptic mapping and fallbacks, slider
  accessibility, `Modifier.Node` pointer input, `systemGestureExclusion`, `animateItem`, `WindowInsets.systemGestures`.
- activity-compose 1.13.0: `BackHandler`.
- AOSP: default long-press time and slop, touch-and-hold options, TouchExplorer's double-tap and hold.
- Home Assistant core 2026.11.3: brightness 0 turns off, `brightness_pct` conversion, brightness support from colour
  modes, lock states and services, blocking `call_service`.
- Home Assistant frontend at the reference study's commit: its bar's 10 px all-direction pan and tap-to-set.
- Android developer docs: gesture passes, haptic constants and guidance, semantics (progress, state description,
  custom actions), lists, photo picker, performance (deferred reads), custom modifiers, gesture navigation and
  exclusion limits.
- Compose foundation release notes: the nested-draggable conflict fix.

Exact lines are in `sources.txt`. The reference study (`evidence/design/reference-study.md` 4.3.1, 4.3.5, 4.3.6, C1,
C2, C3, C10, C11) supplied the user-facing lessons.

## 7. How it fails

| Situation | What happens | How bad |
|---|---|---|
| A user rests a finger on the bar before sliding (Hue's "press and drag" habit) | The long-press time passes first: edit mode opens and the card is picked up. Releasing in place records nothing; Done or back leaves | Surprising once; harmless. The most likely real complaint |
| A drifting tap that moves more than 2 slops sideways on the bar | Brightness changes instead of toggling | Visible at once, harmless; 16 dp on a phone is generous for a tap |
| A shallow scroll (under about 27°) that starts on a bar | Brightness changes, the page does not scroll | Bars are a third of a light card's area, so far rarer than with a whole-card drag; harmless |
| A sideways slide on the upper part of a light card | Nothing but a pulse of the bar | A user who expected the whole card to respond learns where the bar is. A dead feel is possible |
| Long press on the disc meant for edit mode | "Keep holding" and the ring appear at once; letting go sends nothing | Clear; fails safe |
| A child holds the disc still for 1.2 s | The door unlocks | Exactly what the brief allows ("press and hold only"). Any movement of 1 slop cancels, which filters fidgeting a little, not reliably |
| Home Assistant slow or offline during a slide | The bar follows the finger, commands queue one at a time, and the card returns to the real state with "No response" if nothing confirms in 5 s | As for any command |
| Process death while a card is being moved | The card is back where it was picked up; edit mode is still on | Loses one unfinished move |
| More than 50 steps | The oldest steps can no longer be undone; changes stay | Reset still works |
| TalkBack's double-tap and hold on a card | Edit mode, by long click or by a held touch, depending on TalkBack's settings | Both paths verified in source only, not on a phone |
| A light card placed in a sideways row by a later design | The bar never captures there, because the row wins at 1 slop | Prevented by the rule in §3.3; a design that breaks it breaks brightness |

## 8. Weaknesses, plainly

- **A smaller brightness target than a whole-card drag.** The bar is 48 dp high, where a whole-card drag gets the
  whole card. Everything else here trades that size for clarity: drags that start on the card's upper part never
  change brightness, the place to slide is drawn, and TalkBack reads it as a separate control. If the jury values
  Fitts over ambiguity, the whole-card drag is the better choice, and §2's rules carry over unchanged with "the bar"
  replaced by "the card".
- **More drawing on every light card.** A track on each light card is more than the brief's "Reduced" wants by
  default. The specification has to make it quiet enough not to look like a card inside a card.
- **Layout constraints.** Small cards of at least 112 dp, favourites as a grid, and the room row becoming a list in
  edit mode. Each is defensible, and each constrains the directions the jury may pick.
- **The hint pulse** is a small invention. If critique finds it fussy, drop it, and a sideways slide on the upper part
  simply does nothing.
- **The slow-start slide opening edit mode** is not solved, only made harmless. Delaying edit mode on light cards
  would make long press mean different things on different cards, which the brief's "long press anywhere" argues
  against.
- **Hold durations scaled by the touch-and-hold setting** may feel long (3 s) for users on Long. The scaling is my
  reading of what that setting asks for, not something any source prescribes.
- **Complexity.** Of the three proposals this is probably the most code. The edit mode (drag reorder with mixed
  sizes, room list, undo journal) is where the time goes, and it is only partly prototyped.
- **Unverified on a phone:** the feel of the 2-slop tolerances, haptic strength, the back gesture near the bars, and
  TalkBack's two double-tap-and-hold paths. These go into the handover's "check on a real phone" list.
