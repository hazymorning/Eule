# Brightness and edit-mode interaction, option 2: Compose's own gestures, one sheet, one list

Decision: **Brightness and edit-mode interaction**. Proposer 2 of 3. Angle: the smallest approach, with the fewest moving parts and the least code, that still meets every rule of the brief. Seed: brightness by vertical drag on the card after a short touch-slop decision, like tall tiles; edit mode, entered by long press, opens per-card verbs in place, plus a separate arrange view for moving and resizing.
Written 2026-11-30 against Compose BOM 2026.11.01 (foundation and ui 1.13.0), activity 1.13.0, minSdk 29, targetSdk 37, Home Assistant 2026.11.3.
Evidence: `evidence/brightness-and-edit-mode/option-2/`. It holds a runnable Robolectric prototype (`prototype/`), the logs of 14 gesture scenarios, all passing (`logs/`), a Python prototype of undo and of the stored form of a move (`undo_prototype.py`, `logs/undo-and-move.log`), and `sources.txt` with every source and line relied on.

## Summary

**No gesture detector of our own on cards.** Every card is two standard Compose modifiers: `Modifier.draggable(Horizontal)` and, inside it, `Modifier.combinedClickable`. Compose 1.13 then decides everything else by itself, and the prototype measured each case:

- **Tap** toggles. It fires on lift if nothing else claimed the gesture.
- **Long press** opens edit mode. `combinedClickable` fires it after the system's touch-and-hold delay (400 ms by default), with its own `LongPress` haptic.
- **Horizontal drag** on a light card sets brightness. The fill edge follows the finger, and the full card width is the full range.
- **Vertical drag** scrolls the page. Compose 1.13 gives a gesture steeper than 30° from horizontal to the waiting vertical scroller (`Draggable.kt:966-1033, 1471-1482`). Measured: strokes at 0 to 25° set brightness, 30 to 90° scroll the page.
- **Horizontal drag on a room card** moves the room row. Room cards carry no draggable, so the row takes the drag.
- **Hold** on a lock is the same `combinedClickable` long press, with a longer timeout. A local `ViewConfiguration` gives it at least 1000 ms. The lock card's `onLongClick` operates the lock, so a lock card is the one surface where a long press does not open edit mode. Everywhere else it does, and TalkBack offers "Edit" on the lock as a custom action.
- **Long press on anything no card claims** (header text, weather, gaps, backdrop) is caught by one 12-line `pointerInput` at the screen's root. It sees only downs that no child consumed.

**Edit mode is three components:**
- The **edit bar**: Undo, Move, Done.
- The **edit sheet**: a tap on a card, a group's name, a room (its room card or room header) or the Home header opens the edit verbs for it, and their pickers swap in.
- The **move list**: a one-dimensional list of cards per group, reordered by long-press drag, adapted from the official androidx demo.

**Undo** is a stack of snapshots of the stored changes. A reset goes on that stack like any change, so Undo takes it back too. Every edit verb of the brief is covered, and each one records one `LayoutChange`.

**Where this departs from the seed, on evidence:**
1. **Brightness is a horizontal drag, not a vertical one.** With the seed's vertical draggable, a vertical swipe that starts on a light card changes its brightness instead of scrolling the page. Measured: the page scrolled 0 px and brightness went from 50 to 100 %. On a Room screen that is mostly light cards, the page could hardly be scrolled.
2. **"Arrange view" is called the move list, and it only moves.** The glossary forbids "arrange" for edit mode. Resize lives in the edit sheet, so the user sees the real card change size in place.
3. **"In place" is a sheet over the same screen, not a menu anchored to the card.** An anchored menu would need positioning, flipping and scrolling at 200 % font, and the pickers need a sheet anyway. One sheet does both.

**Cost:** about 1,150 to 1,300 lines of Kotlin in `:design` and `:app`, no new dependency, six new glossary terms. **Main risks:**
- A horizontal brightness drag that starts in the outer 18 to 40 dp of the screen becomes the system back gesture.
- A user who long-presses a lock card to edit it starts the hold. The hold is visible within about 100 ms and completes only after 1 s.
- The 30° rule is a private constant of Compose. An upgrade could move it, so the prototype's angle sweep must be rerun on every Compose upgrade.

## 1. Gestures outside edit mode

### 1.1 Who handles what

| Surface | Tap | Long press | Horizontal drag | Vertical drag | Hold (≥ 1000 ms) |
|---|---|---|---|---|---|
| Light card (favourites, room groups), room light in the room header | toggles | edit mode | brightness | page scrolls | edit mode (it is a long press) |
| Switch, climate, cover, media, scene, sensor, detector, camera, generic card | its one command, or nothing for read-only cards | edit mode | swallowed (nothing) | page scrolls | edit mode |
| Lock card | hint "Hold to unlock" (no command) | nothing yet: the hold is running | swallowed | page scrolls, hold cancelled | locks or unlocks |
| Room card in the room row | opens the room | edit mode | the row slides | page scrolls | edit mode |
| Room-light switch on the room card | toggles the room light | edit mode | the row slides | page scrolls | edit mode |
| Status line parts, "All rooms" | opens what they name | edit mode | nothing | page scrolls | edit mode |
| Header text, weather, gaps, backdrop | nothing | edit mode | nothing | page scrolls | edit mode |
| Details sheet button on a card (§1.7) | opens the details sheet | edit mode | brightness (light card) | page scrolls | edit mode |

A fling in progress: the first touch only stops it. Nothing toggles (§1.3).

### 1.2 The one card modifier

This is the whole input code of a card, in `:design` (`component/CardInput.kt`). The prototype runs this mechanism (`prototype/.../CardInput.kt`).

```kotlin
// The draggable is the outer node and the clickable the inner one. A long press makes the clickable
// consume every following move before the draggable sees it. A drag past slop is consumed by the
// draggable and so cancels the clickable's tap and pending long press.
public fun Modifier.cardInput(
    isEditing: Boolean,
    onTap: () -> Unit,               // toggle, run, open the room; in edit mode: open this card's edit sheet
    onTapLabel: String?,             // "Turn off", "Open"; null for the lock (its tap only explains)
    onEdit: () -> Unit,              // long press: the screen opens edit mode
    sideways: DraggableState?,       // the card's own rememberDraggableState: brightness on a light card,
                                     // a no-op on every other card in a vertical page, null in the room row
    isRtl: Boolean,
    onSidewaysStart: () -> Unit = {},
    onSidewaysStop: () -> Unit = {},
    onHold: (() -> Unit)? = null,    // lock only: replaces the long press
    onHoldLabel: String? = null,     // "Unlock", "Lock"
    interactionSource: MutableInteractionSource? = null,
): Modifier =
    this
        .then(
            if (sideways == null) Modifier else Modifier.draggable(
                state = sideways,
                orientation = Orientation.Horizontal,
                onDragStarted = { if (!isEditing) onSidewaysStart() },
                onDragStopped = { if (!isEditing) onSidewaysStop() },
                reverseDirection = isRtl,
            ),
        )
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,                     // the card draws its own pressed state from the interactions
            onClickLabel = if (isEditing) editLabel else onTapLabel,
            onLongClickLabel = if (isEditing) null else (onHoldLabel ?: editLabel),
            onLongClick = if (isEditing) null else (onHold ?: onEdit),
            hapticFeedbackEnabled = onHold == null, // LongPress haptic for edit mode; the lock plays Confirm itself
            onClick = if (isEditing) onEdit else onTap,
        )
```

- Each card holds its own `DraggableState`, from `rememberDraggableState`. One shared state would let two fingers on two cards cancel each other's drag, because a `DraggableState` runs one drag at a time.
- On a light card, `BrightnessInput` (in `:design`, about 30 lines) supplies the delta lambda. It turns pixels into a fraction of the card width (§1.4) and ignores deltas in edit mode. On every other card in a vertical page, the lambda does nothing: it only swallows sideways drags (§1.3).
- The room card and its room-light switch pass `sideways = null`, because the room row needs the horizontal drag.
- The order of the two modifiers matters in theory. In the prototype, the "long press for 500 ms, then slide" scenario left brightness unchanged in both orders, because `onEdit` turns `isEditing` on and the delta lambda then ignores drags (`press-500ms-then-slide-*.log`). The order above is kept because it is also correct without that guard.

### 1.3 Arbitration, as measured

Each point below is a scenario in `logs/`. One event per 16 ms frame; the long-press timeout in the sandbox is 500 ms (Robolectric), the touch slop 16 dp.

- **Tap** on a light card: toggled when the finger lifted, nothing else (`tap.log`).
- **Long press** on a light card: edit mode at the timeout, one `LongPress` haptic, no toggle on lift (`long-press-light.log`).
- **Horizontal drag**, 64 dp to the right on a 160 dp card: 50 → 80 %. No toggle, no edit mode, the page did not move (`slide.log`). The deltas were 96 px for 128 px of finger travel, because `draggable` withholds the slop (32 px here, 16 px on a phone). §1.4 adds it back.
- **Vertical swipe**, 300 dp, starting on a light card: the page scrolled 637 px. Brightness unchanged, no toggle (`vertical-swipe-on-light.log`).
- **Seed variant** (vertical brightness drag), the same swipe: the page scrolled **0 px** and brightness went 50 → 100 % (`seed-vertical-swipe-on-light.log`).
- **Angle sweep**, 60 dp strokes at 0 to 90°. Proposed: brightness at 0 to 25°, page scroll at 30 to 90°. Seed: a toggle at 0 to 15° (nothing claimed the stroke, so it counted as a tap), brightness at 20 to 90°, and the page never moved (`angle-sweep.log`). The 30° split is Compose's `HorizontalAngleUpperBounds`.
- **Touch, wait 300 ms, then slide**: brightness, no edit mode. **Touch, wait 500 ms, then slide**: edit mode, brightness unchanged (`press-*-then-slide-*.log`).
- **Sideways swipe on a switch card**, 48 dp: without the swallowing draggable the switch **toggled**; with it, nothing happened (`sideways-swipe-on-switch.log`). Compose's tap, like Android's `View` click, survives any movement that stays inside the bounds (`Clickable.kt:1342-1351`). This is why every card in a vertical page gets the no-op horizontal draggable.
- **Room row**: a 200 dp horizontal swipe from the room card, or from its room-light switch, slid the row by 429 px and neither opened the room nor toggled the light. Taps opened the room or toggled the room light, each exactly once. A long press on the switch opened edit mode only (`room-row-*.log`, `room-light-long-press.log`).
- **Fling, then tap** two frames later: no event. The scroller consumes the down in the Initial pass while it is moving (`AbstractScrollableNode.kt:200-202`, `Draggable.kt:858-876`). The same tap after the page settled toggled the card under it (`fling-then-tap.log`).
- **Lock** (`lock.log`, `lock-*.log`):
  - tap → hint;
  - 600 ms → hint (released before the hold completed);
  - 1100 ms → operated at exactly 1000 ms, no edit mode;
  - touch then vertical drag → page scrolled 429 px, no operation.
- **Long press on the header text**: edit mode at the timeout, one haptic (`long-press-header.log`).

On a phone, the long press comes 100 ms sooner (400 ms) and the slop is half as large (8 dp). The arbitration is the same code.

### 1.4 Brightness on the light card

**Mapping.** At drag start the card notes the brightness `b0`, or 0 if the light is off. While dragging, brightness = `b0 + (x − x_down) / cardWidth`, clamped to 0..1 and rounded to whole percent. `x_down` comes from `onDragStarted(startedPosition)` minus the slop in the drag's direction, so the fill edge moves exactly with the finger from the first moved pixel.
- 1:1 with the card width is direct manipulation: the fill is where the finger moved it.
- A small card (half the content width, about 160 dp on a 360 dp phone) covers 0 to 100 % in 160 dp of travel.
- A wide or large card covers it in its own width.

**What the card shows.**
- On, the whole surface is in the "on" colour role, and brightness is a second tone of it filling from the start edge.
- Off, the surface is in the "off" role, with no fill.
- The percentage ("60 %") is text on the card, at rest and while dragging. Number format: design specification.
- While dragging, the card shows its local value, so the fill never waits for the server.
- When the finger lifts, the value becomes the card's pending state, in the same frame. It stays pending until Home Assistant reports it (within ±1 %) or the pending timeout of the architecture decision passes. On error the card returns to the real state and says why.

**From off and to off.**
- Dragging an off light starts at 0 %. The light turns on at the first whole percent above 0.
- Dragging to 0 % sends turn-off.
- A tap on a light that is on turns it off. A tap on a light that is off turns it on without a brightness, so Home Assistant brings its last brightness.

**Haptics**, from `LocalHapticFeedback` (types in `HapticFeedbackType.kt:45-112`):
- tap: `ToggleOn` or `ToggleOff`;
- each 10 % step crossed while dragging: `SegmentTick`;
- reaching 0 %: `ToggleOff`; leaving 0 %: `ToggleOn`.

**Commands** (data flow):

```
draggable delta ─► BrightnessInput: local value, haptics ─► onBrightnessChange(fraction)   (every whole-percent change)
lift            ─► onBrightnessChangeFinished()
RoomViewModel.setBrightness(card, fraction) ─► one command in flight per card; the newest value waits:
    private val brightnessNext = mutableMapOf<CardId, Float>()      // main thread only
    fun setBrightness(card: CardId, controls: List<ControlId>, fraction: Float) {
        markPending(card, fraction)
        if (card in brightnessNext) { brightnessNext[card] = fraction; return }
        brightnessNext[card] = fraction
        scope.launch {
            try {
                while (true) {
                    val next = brightnessNext[card] ?: break
                    client.send(Command.SetBrightness(controls, next))   // suspends until Home Assistant's result
                    if (brightnessNext[card] == next) brightnessNext.remove(card)
                }
            } finally {
                brightnessNext.remove(card)          // a lost connection must not leave the card blocked
            }
        }
    }
:ha-client HomeMapping: Command.SetBrightness(ids, f)
    f == 0  → call_service light/turn_off,  target.entity_id = ids
    f  > 0  → call_service light/turn_on,   target.entity_id = ids, service_data.brightness_pct = round(f·100) coerced to 1..100
```

- **Why one in flight.** `call_service` handlers run as concurrent background tasks (`websocket_api/decorators.py:31-50`), and each answers only after the light has acted (`commands.py:325-345`, `blocking=True`). Two quick commands to one light can therefore finish in the wrong order, and the lamp would stop at a value the user passed through. Sending the newest value only after the previous result arrives keeps the order, follows the light's real speed, and needs no timer.
- **The release value is never lost**: it is always the last one in the map.
- **Home Assistant's own frontend** sends brightness once, on release (`ha-control-slider.ts:231-238`, `hui-light-brightness-card-feature.ts:120-128`). This option sends it continuously as well, so the lamp follows the finger the way Hue's control does, at one extra map and loop.
- **`brightness_pct` mapping.** Home Assistant computes `round(255 × pct / 100)` (`light/helper.py:132-134`) and turns the light off at 0 (`light/services.py:43-56`). The `1..100` coercion keeps "on" from becoming "off" by rounding.
- **The room light** at the top of a room is the same component and the same command, with `controls` = every light in the room that has brightness. It shows the mean brightness of the lights that are on. Room lights without brightness take only the toggle.

### 1.5 Lock: hold only

```kotlin
// :design. Within content, a long press lasts at least holdMillis: the lock's hold.
@Composable
public fun HoldScope(holdMillis: Long, content: @Composable () -> Unit) {
    val base = LocalViewConfiguration.current
    val hold = remember(base, holdMillis) { HoldViewConfiguration(base, holdMillis) }
    CompositionLocalProvider(LocalViewConfiguration provides hold, content = content)
}

private class HoldViewConfiguration(base: ViewConfiguration, holdMillis: Long) : ViewConfiguration by base {
    override val longPressTimeoutMillis: Long = maxOf(holdMillis, base.longPressTimeoutMillis)
}
```

- **How the hold is timed.** `CombinedClickableNode` reads `currentValueOf(LocalViewConfiguration).longPressTimeoutMillis` at the down (`Clickable.kt:1223-1226`). So the lock card's ordinary `combinedClickable`, with `onLongClick = onHold`, becomes a 1000 ms hold. The token is `HoldDuration`. The `maxOf` respects a user who set the system's touch-and-hold delay to Medium (1000 ms) or Long (1500 ms) (AOSP Settings `arrays.xml:680-684`).
- **The visual.** The card fills from the start edge over the hold, driven by the `PressInteraction`s of its interaction source. Lift early and the fill runs back. Complete, and it snaps full with `Confirm`.
  - Inside a scrolling page, Compose delays the `PressInteraction` by the tap timeout, 100 ms (`Clickable.kt:2146-2147`, AOSP `TAP_TIMEOUT = 100`). Measured: it arrived at 115 ms with 16 ms frames.
  - So the fill starts about 100 ms after the touch, and its last tenth is shortened when the hold fires.
- **A tap or an early lift** shows "Hold to unlock" (or "Hold to lock") on the card for a few seconds, with `Reject`. No command.
- **Moving the finger** past slop cancels the hold. The page scrolls (`lock-then-scroll.log`).
- **Coexistence with edit mode.** A long press on a lock card does not open edit mode; the brief's specific rule ("lock (press and hold only)") wins on that one surface. Every other point of the screen opens edit mode. The lock card's semantics carry a custom action "Edit" (§1.8). In edit mode, a tap on the lock card opens its edit sheet like any card, and no hold exists (`edit-mode.log`: a 1 s touch on the lock in edit mode opened its sheet and did not operate it).

### 1.6 Long press on everything else

```kotlin
// :design. A long press that no card or control claimed: header text, weather, gaps, backdrop.
// Cards and controls consume their own down, so this sees only the rest.
public fun Modifier.editOnLongPress(enabled: Boolean, onEdit: () -> Unit): Modifier =
    if (!enabled) this else pointerInput(onEdit) {
        awaitEachGesture {
            val down = awaitFirstDown()                       // unconsumed, Main pass: children have had it first
            if (awaitLongPressOrCancellation(down.id) != null) {
                onEdit()
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }
```

- **Where it sits.** `HomeScreen`, `RoomScreen` and `AllRoomsScreen` put it on their root. The screen's `onEdit` plays `LongPress` once: `combinedClickable` plays its own on cards, so the root's call is the only other one.
- **Every other pressable element** (status line parts, "All rooms", the room light, the details sheet button) uses `combinedClickable(onLongClick = onEdit)`. A plain `clickable` there would consume the down without a long press and silently break "anywhere". So `:design` offers only `cardInput` and one `tappable(onTap, onEdit)` modifier, and a detekt `ForbiddenMethodCall` rule bans `Modifier.clickable` and `Modifier.combinedClickable` outside `:design`.

### 1.7 The details sheet (colour and colour temperature)

Tap, long press and horizontal drag are all taken on a light card, so the light sheet needs its own target. Every card that has a details sheet (light with colour or colour temperature, climate, cover, media, camera) shows a **sheet button**: a 48 dp touch target at the card's trailing top corner. A tap on it opens the details sheet. It is a `tappable`, so a long press on it opens edit mode. A horizontal drag that starts on it still sets brightness, because the card's draggable is its parent and the button does not consume moves.

This is outside the seed but inside this decision, because it is what remains of the card's gesture budget. An alternative is "tap the name opens the sheet". It is rejected: on a small card at 200 % font the name is the larger part of the card, so a tap meant to toggle would open the sheet.

### 1.8 TalkBack

Measured on the `AccessibilityNodeInfo` that TalkBack reads (`accessibility.log`).

**Light card**
- Class `android.widget.SeekBar`, range 0..1.
- Actions: `CLICK` ("Turn off"), `LONG_CLICK` ("Edit"), `SCROLL_FORWARD`, `SCROLL_BACKWARD`, `SET_PROGRESS` ("Brightness").
- `SCROLL_FORWARD` moved 50 → 60 %: `steps = 9` gives 10 % steps (`AndroidComposeViewAccessibilityDelegateCompat.android.kt:1590-1612`). `CLICK` toggled.
- `contentDescription` is the name, and `stateDescription` is "On, 60 %" or "Off".
- From these, TalkBack should read "Desk lamp, on, 60 percent" with the hints "double-tap to turn off, double-tap and hold to edit", and its adjust gestures should step brightness. That reading is expected, not measured: check it on a phone.

**Lock card**
- Measured: `CLICK`, `LONG_CLICK` ("Unlock"), custom action "Edit". Proposed: `CLICK` shows the hint, and a polite live region on the hint text announces it.
- `LONG_CLICK` operated the lock at once. That is right for a deliberate accessibility action.
- If TalkBack passes double-tap-and-hold through as a real held touch instead, the 1 s hold applies.

**Edit mode for TalkBack users**
- Every card, room card and control has `LONG_CLICK` "Edit", except locks, which have the custom action "Edit". The backdrop has no node, so it needs none.
- In edit mode, `CLICK` on a card is labelled "Edit" and opens its edit sheet.
- Rows in the move list carry custom actions "Move up" and "Move down".

## 2. Edit mode

### 2.1 Entering and leaving

- **Entering.** A long press anywhere on Home, a Room or All rooms (§1.1) sets the screen's edit state and plays `LongPress`.
- **What changes on the screen.**
  - The screen stays where it was. No navigation, no scroll jump.
  - Every card, room card and group takes its "edit" state from the specification. Hidden ones reappear in an "edit, hidden" state, dimmed and marked, so they can be shown again.
  - No card operates a device any more, so a child exploring edit mode cannot switch anything.
  - The **edit bar** docks at the bottom, above the navigation bar inset, and the page gets that much more bottom padding.
- **Leaving.** "Done" in the edit bar, or the back gesture once nothing else is open. Back closes the innermost first: picker, edit sheet, move list, edit mode. One back handler per open layer, the mechanism the architecture decision picks (`NavigationBackHandler` or `BackHandler`).
- **Scope.** Edit mode belongs to the screen where it was opened (glossary: a mode of `HomeScreen` and `RoomScreen`; All rooms reuses Home's room verbs). It does not navigate. To change a room's cards, open the room and long press there.

### 2.2 What a tap does in edit mode

| Tapped | Opens |
|---|---|
| A card (in a room or among favourites) | the edit sheet for that card |
| A room card (Home, All rooms) or the room header (Room) | the edit sheet for that room |
| A group's name (Room) | the edit sheet for that group |
| The Home header | the edit sheet for Home |
| "Add card" at the end of every group, and of favourites | the edit sheet, already on the Add card picker for that group |
| "Create room" at the end of the room row | the edit sheet, on the name picker for a new room |
| "Create group" after the last group of a room | the edit sheet, on the name picker for a new group |
| Undo / Move / Done in the edit bar | §2.5 / §2.4 / §2.1 |

The three adding controls exist only in edit mode. They are controls, not placeholders, and they put each adding verb where its result will appear.

### 2.3 The edit sheet

**One sheet**, the same container as the details sheet, from `:design`. Its first page lists the **edit verbs** that apply to what was tapped, one 64 dp row each, icon before text.
- A verb that needs a value swaps the sheet's content to its **picker**.
- A verb that needs none applies at once and closes the sheet, so the change is seen on the card a frame later.

| For | Verbs (in order) | Picker or effect |
|---|---|---|
| Card | Size: Small · Wide · Large (one row of three, 64 dp each) | applies at once (resize) |
| | Rename | name picker: a text field holding the current name; empty means automatic |
| | Icon | icon picker: "Automatic" first, then the icon family as a grid of 64 dp targets |
| | Image | photo picker, then the crop picker (square). "Automatic" removes the image |
| | Pin / Unpin | applies at once |
| | Room | room picker: every room plus "New room"; the card moves to the end of that room |
| | Hide / Show | applies at once |
| Room | Rename · Backdrop (a backdrop image: photo picker, crop to the phone's aspect; "Automatic" back to the generated backdrop) · Hide/Show · Reset room | Reset asks once in the sheet ("Reset this room to automatic?", one button) |
| Group | Rename · Hide/Show · Move up · Move down | groups are few; their order needs no drag |
| Home | Backdrop (Home's backdrop image) · Accent (accent picker: the palette decision's accents, applied at once to the whole app) · Reset all | Reset all asks once, like Reset room |

- **Add card picker.** A search field and a list of every control, auxiliary ones included, each with its icon, name and current room, or "Not shown". Matching ignores case and accents (`java.text.Normalizer` NFD without combining marks), so "kuche" finds "Küche". A tap places the card at the end of the group the picker was opened for and closes the sheet. On Home's favourites, adding a card is pinning it.
- **Photo picker.** `ActivityResultContracts.PickVisualMedia` with `ImageOnly`. It falls back to `ACTION_OPEN_DOCUMENT` where the system picker is missing (on API 29 without the backport). The returned URI is only readable while the app runs, so the crop picker copies the image at once (photo-picker documentation).
- **Crop picker.**
  - The image sits behind a fixed frame and is moved and scaled with `Modifier.transformable`.
  - "Use" decodes it with `ImageDecoder` at the target size, crops it, and writes WebP (API 30+) or JPEG (API 29) to `filesDir/images/<uuid>`. Then it records the change.
  - The crop picker is shared with the backdrop work of the palette decision, and is counted here once.
- **Accent.** Changes apply to the whole app immediately, which is the feedback.

### 2.4 The move list

"Move" in the edit bar turns the screen's content into one list. It is still the same screen in the same edit mode, with the same edit bar, and with "Done" ending the move list first.

- **On a Room screen:** the room's groups, as non-draggable group rows, each followed by its cards as rows. A row shows icon, name and card size, is 64 dp tall, and grows with font size.
- **On Home:** two parts, "Favourites" (pinned and unpinned in their shown order) and "Rooms".

**Long-press-drag a row to move it.** The dragged row follows the finger. Other rows step aside with `Modifier.animateItem`, and the list scrolls when the row nears an edge. All of it is adapted from the official androidx `LazyColumnDragAndDropDemo` (235 lines including its demo UI).
- A plain vertical drag scrolls the list. In edit mode a long press means nothing else, so it can mean "pick up".
- Dropping a card under another group's row moves it into that group.
- Dragging a favourite pins it at its new place. Favourites rank by use, and only pinned ones can hold a place.
- Rooms can only be reordered among rooms.

**What is stored**, and why it is not a per-card anchor:
- A drop records one change: the whole resulting order of the group, or of Home's rooms or pinned favourites. Shape: `LayoutChange.Move(scope, cards)`, keyed by its scope, last one wins.
- New devices are not in the list, so they take their generated place, right after their generated predecessor. Removed devices are skipped.
- The Python prototype compares stored forms with what the user saw on screen, over 2000 random sessions and 15,245 drops (`undo-and-move.log`):
  - one `Move(card, after)` per card with "last one wins": wrong after **9.8 %** of drops, in 456 of 2000 sessions;
  - keeping every move: never wrong;
  - the whole order: never wrong.
- Smallest failing case: move 00 after 03, move 01 after 00, then move 00 after 04. The screen shows 02 03 01 04 00. The stored anchors rebuild 01 02 03 04 00, because 01's anchor was 00's old place.
- The whole order is the smallest correct form.

**TalkBack:** each row has "Move up" and "Move down" custom actions, which move by one row and record the same change.

### 2.5 Undo and reset

- **Undo** takes back the last change made in this edit mode, step by step, up to 20 steps.
- **Mechanism: snapshots.**
  - Before each change, `LayoutChangeStore` pushes a copy of its list of changes.
  - Undo pops the copy back.
  - Reset is a change like any other (§2.6), so Undo also takes back a reset.
  - Done clears the stack and deletes image files that no remaining change refers to.
  - Snapshots are exact whatever form the layout decision gives to changes. The prototype restored the previous screen after every one of 15,245 undo steps.
- **Rejected alternative: log truncation** (undo = drop the last stored change, compact on Done). It is exact only while nothing is compacted, which ties undo to the layout decision's storage rules.
- **The Undo button.** It is disabled when the stack is empty. Its TalkBack label is "Undo". The effect is visible on screen at once, so no description of the change is shown.
- **Size.** One keyed change is about 101 bytes of JSON.
  - 60 changes with 20 snapshots: 124 KiB in the file.
  - A heavy user with 300 changes: 621 KiB, rewritten on every change on the IO dispatcher, conflated. This is the price of exactness (§6).
- **Reset room** drops every change about the room, its groups, and the cards whose generated room it is. That includes cards moved out of it, so it looks automatic again.
- **Reset all** drops every change.
- **Confirmation.** Both resets ask once inside the sheet. After Done, a reset can no longer be undone, and "nothing dangerous behind a casual tap" applies to a child exploring edit mode.

### 2.6 Data flow and types

```
long press ──► screen.edit()            : editState = EditState()                         (screen-local, saved)
tap in edit mode ──► openEditSheet(t)   : editState.sheet = EditSheetState(t, picker = null)
verb with value  ──► editState.sheet.picker = Name | Icon | Image | Crop(uri) | Room | Accent | AddCard(group) | ConfirmReset
verb applied     ──► ViewModel.<verb>(…) ──► layoutChangeStore.record(LayoutChange.<Verb>(…))
                                                 │ push snapshot, apply, persist (layout_changes.json)
                                                 ▼
                      HomeLayout = SelfSetup.layout(home, changes, uses)  ──► uiState ──► screen
Undo ──► layoutChangeStore.undo()      Reset ──► layoutChangeStore.record(reset(scope))    Done ──► layoutChangeStore.finishEditing()
```

```kotlin
// :app, package edit. Screen-local, saved with the screen's saved state (rememberSaveable or SavedStateHandle, as the architecture decision fixes it).
@Serializable
data class EditState(val sheet: EditSheetState? = null, val isMoving: Boolean = false)

@Serializable
data class EditSheetState(val target: EditTarget, val picker: EditPicker? = null)

@Serializable sealed interface EditTarget {
    @Serializable data class Card(val card: ControlId) : EditTarget
    @Serializable data class Group(val group: GroupId) : EditTarget
    @Serializable data class Room(val room: RoomId) : EditTarget
    @Serializable data object Home : EditTarget
}

@Serializable sealed interface EditPicker {
    @Serializable data object Name : EditPicker
    @Serializable data object Icon : EditPicker
    @Serializable data object Image : EditPicker
    @Serializable data class Crop(val uri: String) : EditPicker   // the copied file, so it survives process death
    @Serializable data object Room : EditPicker
    @Serializable data object Accent : EditPicker
    @Serializable data class AddCard(val room: RoomId, val group: GroupId?) : EditPicker
    @Serializable data object ConfirmReset : EditPicker
}

// :app, persistence (the architecture decision owns the class; this option adds the undo stack to it)
class LayoutChangeStore(…) {
    val changes: StateFlow<List<LayoutChange>>
    val canUndo: StateFlow<Boolean>
    fun record(change: LayoutChange)        // push snapshot (max 20), apply the layout's storage rule, persist
    fun undo()                              // pop
    fun finishEditing()                     // clear the stack, delete unreferenced image files
}

// ViewModel functions, glossary verbs without an "on" prefix:
// edit(), finishEditing(), undo(), move(scope, cards), resize(card, size), hide(target), show(target),
// rename(target, name), setIcon(card, icon), setImage(card, file), addCard(control, room, group),
// createRoom(name), createGroup(room, name), pin(card), unpin(card), setBackdrop(scope, file),
// setAccent(accent), reset(room), resetAll()
```

- `isEditing` is `editState != null`.
- The architecture options differ on whether a screen has a `ViewModel` or a presenter function. Either way, the verbs above become `LayoutChange` values and go to `LayoutChangeStore`.
- **New `LayoutChange` subtypes this option asks of the layout decision:**
  - `Move(scope, cards)` (§2.4), replacing a per-card anchor.
  - `SetImage(card, file)`, if the layout decision does not already have it.
  - Reset stays a store operation, not a stored subtype.

### 2.7 Persistence, rotation, process death

- `EditState` is saved with the screen, so rotation and process death return to the same sheet and picker. `Crop` keeps the copied file, not the picker's temporary URI.
- Changes and the undo stack live in `layout_changes.json` (§2.5), so after process death in edit mode Undo still works.
- Each change is written at once, which covers acceptance 6: "All survive a restart".
- A drag in progress in the move list is not saved. It is lost on process death, like any touch.

## 3. Parameters

| Value | Where | Number |
|---|---|---|
| Long press (edit mode) | system, `ViewConfiguration.getLongPressTimeout()` through `LocalViewConfiguration` | 400 ms by default; 1000 or 1500 if the user chose so |
| Touch slop | system | 8 dp by default |
| Brightness drag versus page scroll | Compose 1.13 `HorizontalAngleUpperBounds` | 30° from horizontal |
| `HoldDuration` (lock) | `:design` motion token | 1000 ms, at least the system long press |
| Brightness range | card width, 1:1 | 1 % steps; sent as 1..100 |
| Brightness haptic step | `:design` token | 10 % |
| TalkBack brightness step | `progressBarRangeInfo.steps = 9` | 10 % |
| Hold progress catch-up | `:design` motion token | 100 ms |
| Undo depth | `:app` constant | 20 |
| Cards, the room light, the room-light switch, edit bar buttons, edit sheet rows, move list rows | main touch target | 64 dp (at least) |
| Details sheet button on a card | touch target | 48 dp |

The specification fixes every other value (fill tones, edit and hidden states, the edit bar's look, sheet heights, durations of the size change and of the row step-aside), as tokens in `:design`.

## 4. The rules, one by one

| Rule (verbatim) | How this option meets it |
|---|---|
| "Child-proof. One tile, one action. Large targets, image and icon before text, immediate feedback, nothing dangerous behind a casual tap." | Each card has one command; its drag is the continuous form of that command (how much light), not a second one. Cards are at least the 64 dp main touch target; edit sheet rows show icon before text. The fill follows the finger in the same frame. The lock needs a 1 s hold that is visible from about 100 ms. Edit mode never operates a device. Both resets ask once, and Undo exists. A sideways swipe toggles nothing (§1.3) |
| "Flexible on demand. One edit mode changes everything automatic and can undo it." | One edit mode on Home, Room and All rooms, with every verb of §2.3. Undo steps back through each change, and Reset returns a room or the whole home to automatic |
| "Light (tap toggles, brightness on the card, colour and temperature in the sheet)" | Tap toggles; horizontal drag sets brightness on the card; the 48 dp sheet button opens the light sheet (§1.7) |
| "lock (press and hold only)" | A 1000 ms hold through the same long press, with a longer timeout; a tap only explains (§1.5) |
| "A card shows its state with its whole surface." | On or off is the whole surface's colour role, and brightness is a fill of the whole surface from the start edge. The hold uses the same fill |
| "Edit mode, by long press anywhere: move, resize (small, wide, large), hide, rename, change icon and image, add a card (search over every entity), create a room or group, pin a favourite, choose backdrop and accent, reset to automatic per room and overall." | Long press: every card and control through `combinedClickable`, the rest through the root detector. The one exception is the lock card's own surface (§1.5), with "Edit" as its accessibility action. Move: move list and room picker. Resize: Small · Wide · Large in the sheet. Hide/Show, Rename, Icon, Image, Add card (every control, auxiliary included), Create room, Create group, Pin/Unpin, Backdrop, Accent, Reset room, Reset all (§2.3) |
| "favourites, switchable in place" | Favourites are ordinary cards with the same input: tap toggles and drag sets brightness in place. **Constraint for the specification:** favourites are a grid in the vertical page, never a horizontal row (§6.4) |
| "rooms as large cards sliding sideways with the next one showing, each with backdrop, name, temperature if known, lights-on count and a room-light switch" | Room cards carry no draggable, so the row gets every horizontal drag, also one that starts on the room-light switch (measured). Tap opens, the switch toggles, long press opens edit mode |
| "Every tap shows effect within 100 ms." | The toggle command fires in the same frame as the lift (measured), and its pending state shows in the next frame. The fill moves in the frame of each move. The lock's fill starts at about 100 ms (Compose's press delay in scrolling pages). A tap that only stops a fling has, by design, no effect but stopping it |
| "switching gives haptics" | `ToggleOn`/`ToggleOff` on tap and at 0 %, `SegmentTick` per 10 %, `LongPress` on entering edit mode, `Confirm`/`Reject` for the lock |
| "touch targets (48 dp minimum, 64 dp for primary controls)" | §3: everything that operates is 64 dp; the details sheet button is 48 dp |
| "TalkBack reads all main paths sensibly." | Light card as a SeekBar with toggle, edit and 10 % steps; lock with "Unlock" and "Edit"; "Edit" on every card; "Move up"/"Move down" in the move list (§1.8; measured on the node TalkBack reads, the spoken result still to be checked on a phone) |
| "Rotation, process death and return from background lose nothing." | `EditState` saved with the screen; changes and undo stack persisted on every change (§2.7) |
| "Home Assistant: … actions through `call_service` with `target`." | `Command.SetBrightness` becomes `light/turn_on` or `turn_off` with `target.entity_id` in `HomeMapping` (§1.4) |
| "No dead control, no placeholder, no half feature." | Every element of edit mode operates. The adding controls are controls, shown only where they add |

## 5. Cost

Estimated lines of Kotlin in the product, excluding tokens, strings and the `LayoutChange` subtypes, which the layout decision owns:

| Part | Lines |
|---|---|
| `cardInput`, `tappable`, `editOnLongPress`, `HoldScope` | 80 |
| `BrightnessInput` (mapping, slop add-back, haptics), fill drawing, lock hold visual | 90 |
| Card semantics (state description, progress, custom actions) | 30 |
| `setBrightness` one-in-flight, `HomeMapping` for `SetBrightness` | 30 |
| Edit state types, edit bar, back handling | 110 |
| Edit sheet with the verb lists of four targets | 130 |
| Pickers: name, icon, room, accent, confirm reset | 160 |
| Add card picker with search | 90 |
| Photo picker and crop picker with image storage (shared with backdrops) | 150 |
| Adding controls in edit mode (add card, create room, create group), edit and hidden states | 60 |
| Move list (from the official demo, with group rows, two parts on Home, accessibility actions) | 180 |
| `LayoutChangeStore` undo stack, reset scopes, image clean-up | 50 |
| ViewModel verbs | 70 |
| **Total** | **about 1,230** |

- **Strings:** about 45 keys, in English and German.
- **Tokens:** `HoldDuration`, the brightness haptic step, the hold catch-up, and the edit and hidden states of every card component in the catalog.
- **Dependencies:** none new. `combinedClickable`, `draggable`, `animateItem` and `transformable` are in foundation, and `PickVisualMedia` is in activity.
- **Tests:** none. The brief allows tests only for pure logic that is costly when silently wrong. The reset scope and the `Move` fold are in `:layout` and are worth one test each, owned by the layout decision.

**Complexity.**
- No custom gesture state machine on cards.
- The one hand-written detector is 12 lines and uses Compose's own `awaitLongPressOrCancellation`.
- The largest part is the move list, which follows an official sample.
- Edit mode is one saved value with two nested sealed types.

## 6. How it fails: weaknesses and risks, honestly

1. **The back gesture takes edge-starting drags.**
   - With gesture navigation, a swipe that starts in the edge zone is the system's back gesture: 30 dp by default, 18 or 40 dp with the user's sensitivity setting (AOSP `config_backGestureInset`, `config_backGestureInsetScales`). The app never sees it.
   - With a 16 dp page margin, the outer 2 to 24 dp of the left and right cards lie in that zone. A brightness drag started there runs the back gesture. On a Room screen, that means the room transition begins to reverse under the finger. Dragging back cancels it, but the user did not want it.
   - Excluding the zone (`setSystemGestureExclusionRects`) is capped at 200 dp of height per edge (`View.java:12878`), and it would break the back gesture that the room transition relies on. So this option accepts the conflict.
   - The specification can soften it: a page margin of at least `WindowInsets.systemGestures` would remove it, at the cost of 2 × 14 to 24 dp of width.
   - The seed's vertical drag would not have this problem. It has the far larger one in §1.3.
2. **Screen edges limit 1:1 travel.** A small card in the left column, touched at its centre, has about 96 dp to the screen edge. Going from 100 % to 0 % needs 160 dp. The user takes two strokes, starts nearer the right edge, or taps to turn off. A gain above 1 would fix this, but then the fill no longer stays under the finger. This option chooses direct manipulation.
3. **Diagonal strokes are judged by Compose, not by us.**
   - A stroke steeper than 30° scrolls the page even when the user meant brightness. A child dragging "up and right" gets a scroll.
   - The 30° bound is a private constant of foundation 1.13 (`Draggable.kt:1481`). If a later Compose changes or removes the angle rule, a light card would again win every drag that crosses its slop first: brightness instead of scroll, on diagonals and even on near-vertical drags that start with a sideways jitter.
   - **Rerun the prototype's angle sweep on every Compose upgrade.** It takes 30 seconds.
4. **A horizontal row of cards breaks.** If the specification ever puts favourites (or any card) into a horizontally scrolling row, the light card would win horizontal strokes of 30° or less, and the row could not be slid from a light card. Cards must sit in vertical pages. Room cards, which are not cards in the glossary's sense, are the only content of the room row.
5. **Lock versus "long press anywhere".**
   - The lock card is the one surface where a long press does not open edit mode.
   - A user who has learned "long press to edit" and holds a lock card sees the fill and "Unlocking" from about 100 ms. If they keep holding to 1 s, the door unlocks. Locking by mistake is harmless; unlocking is not.
   - The 1 s hold, the visible fill from about 100 ms, and the hint on early release are the only guards. No confirmation step follows, because the brief makes hold the only gesture.
   - Check this with a first-time user on a phone.
6. **The swallowing draggable has to be on every card in a vertical page.** If one card type is built without it, a sideways swipe on that card toggles it (measured). It must therefore be part of the one shared modifier, and the plain `clickable` ban (§1.6) keeps feature code from bypassing it.
7. **"Anywhere" depends on discipline.** An element that consumes the down without offering a long press, such as a plain `clickable`, a text field or a third-party component, is a dead spot for edit mode. The detekt rule covers `clickable` in our code. Text fields in edit mode's pickers are inside the sheet, where edit mode is already open.
8. **The edit sheet covers the lower part of the screen.** The change appears when the sheet closes, a frame later, not beside the card. A card low on the screen is hidden while its sheet is open. The seed's "in place" is met in spirit (the same screen, the card visible before and after), not literally.
9. **Moving is not direct.** The move list shows rows, not the two-dimensional layout. The user sees the real result when leaving it, and moving a card to another room is a picker, not a drag. That is the price of the smallest correct reorder: a one-dimensional list from an official sample instead of a 2-D grid drag across groups and rooms.
10. **Undo lasts one edit mode.** After Done, a mistaken hide is undone with Show (hidden cards appear in edit mode), and a reset is permanent, hence its confirmation. The snapshot stack makes `layout_changes.json` up to about 620 KiB for a heavy user, rewritten on each change. If that is too much, persisting the stack only when the app goes to the background costs four lines, and changes stay written at once.
11. **The delayed `PressInteraction`** makes the lock's fill start about 100 ms late in scrolling pages. Compose does this deliberately, so that a touch that becomes a scroll does not flash. The hold timing itself starts at the touch.
12. **The sandbox is not a phone.**
    - Robolectric's long press is 500 ms and its slop 16 dp, against 400 ms and 8 dp on a phone.
    - The system back gesture, the haptic motor and TalkBack itself are not exercised. Only the node TalkBack reads is checked.
    - On a phone, check: brightness drags near the screen edges; diagonal strokes; how the 1 s hold feels; TalkBack double-tap-and-hold on a lock; haptics.

## 7. Evidence

### 7.1 Gesture prototype (Robolectric, Compose 1.13.0)

`evidence/brightness-and-edit-mode/option-2/prototype/`: the mechanism of §1.2, §1.5 and §1.6, a probe screen and 14 scenarios, all passing (`logs/TEST-proto.GestureScenarios.xml`). Results:

| Scenario | Outcome |
|---|---|
| Tap on a light card | toggled on lift, nothing else |
| Long press on a light card | edit mode at the timeout, one `LongPress` haptic, no toggle |
| 64 dp horizontal drag | 50 → 80 %, no toggle, no edit mode, page still |
| 300 dp vertical swipe starting on a light card | page scrolled 637 px, brightness and light unchanged |
| The same swipe, seed variant (vertical brightness) | page 0 px, brightness 50 → 100 % |
| 60 dp strokes at 0 to 90° | proposed: brightness 0 to 25°, page scroll 30 to 90°. Seed: toggle 0 to 15°, brightness 20 to 90°, page never |
| Touch 300 ms, then slide / touch 500 ms, then slide | brightness, no edit mode / edit mode, brightness unchanged |
| Sideways 48 dp swipe on a switch card without / with the swallowing draggable | toggled / nothing |
| Lock: tap · 600 ms · 1100 ms · touch then vertical drag | hint · hint · operated at 1000 ms, no edit mode · page scrolled, not operated |
| Long press on the header text | edit mode, one haptic |
| Room row: swipe from the room card / from its room-light switch; taps; long press on the switch | row slid 429 px, nothing opened or toggled; each tap did its one thing; edit mode only |
| Tap two frames after a fling | nothing; the same tap after settling toggled |
| Edit mode: tap, slide, 1 s on the lock | edit sheet opened once; slide did nothing; lock not operated |
| Accessibility node of the light card and the lock | SeekBar with CLICK, LONG_CLICK "Edit", SCROLL ± 10 %, SET_PROGRESS; lock with LONG_CLICK "Unlock" (operates) and custom "Edit" |

### 7.2 Undo and move prototype (Python)

`undo_prototype.py`, output in `logs/undo-and-move.log`:
- 2000 random move-list sessions, 15,245 drops.
- Last-wins per-card anchors disagree with the screen after 9.8 % of drops. Keeping every move, or storing the whole order, never disagrees.
- Snapshot undo restores the previous screen at every step.
- Sizes: one keyed change is 101 B; a 14-card order is 471 B. 60 changes with 20 snapshots take 124 KiB, and 300 changes take 621 KiB.

### 7.3 Sources

All with lines in `sources.txt`:
- Compose foundation and ui 1.13.0 sources (Google Maven sources jars): `TapGestureDetector.kt`, `Clickable.kt`, `Draggable.kt`, `AbstractScrollableNode.kt`, `Scrollable.kt`, `DragGestureDetector.kt`, `AndroidViewConfiguration.android.kt`, `HapticFeedbackType.kt`, `AndroidComposeViewAccessibilityDelegateCompat.android.kt`.
- The androidx `LazyColumnDragAndDropDemo`.
- Android documentation on gesture passes, tap and press, drag, semantics, the photo picker and gesture navigation.
- AOSP `ViewConfiguration.java`, `config.xml`, the gestural navigation overlay, `View.java` and Settings `arrays.xml`.
- Home Assistant core 2026.11.3: `light/services.py`, `light/helper.py`, `light/const.py`, `websocket_api/decorators.py`, `websocket_api/commands.py`.
- Home Assistant frontend: `hui-light-brightness-card-feature.ts`, `ha-control-slider.ts`.

### 7.4 Not proven here, and how to prove it

- **Feel and edge behaviour.** Add a scenario to the emulator run: a brightness drag from 20 dp off the left edge, with gesture navigation on, and a screenshot. It shows whether back fires.
- **TalkBack double-tap-and-hold on the lock:** on a real phone.
- **Frame cost of the fill during a drag:** one draw per move. The emulator run's frame statistics for a scripted drag would show it.

## 8. Hooks into other decisions and the glossary

- **Design specification.**
  - The "edit" and "edit, hidden" states of every card component, the room card and the group row.
  - The fill tone, the hold fill, the sheet button's place.
  - The edit bar, the edit sheet rows, the move list rows.
  - Favourites as a grid.
  - A page margin decision with respect to `WindowInsets.systemGestures` (§6.1).
- **Layout heuristics.**
  - `LayoutChange.Move(scope, cards)` as the stored form of a move (§2.4), with "new cards after their generated predecessor".
  - The reset scopes of §2.5.
  - Hidden cards, groups and rooms delivered to edit mode.
  - `SetImage` for cards.
- **Architecture and state.**
  - The undo stack in `LayoutChangeStore`.
  - `EditState` saved per screen.
  - One back handler per open layer.
  - `setBrightness` with one command in flight per card.
- **`:ha-client`.** `Command.SetBrightness(controls, fraction)` and its mapping (§1.4).
- **Glossary additions**, each as its own commit "Add <term> to glossary" before use:
  - **Edit bar** (`EditBar`): the bar at the bottom of edit mode with Undo, Move and Done. Forbidden: toolbar, action bar.
  - **Edit sheet** (`EditSheet`): the sheet in edit mode with the edit verbs for the tapped card, group, room or Home, and the pickers they open. Forbidden: menu, context menu, popup, dialog.
  - **Picker** (`<Value>Picker`: `NamePicker`, `IconPicker`, `CropPicker`, …): the content of the edit sheet that takes one value. Forbidden: chooser, selector, editor.
  - **Move list** (`MoveList`): the list in edit mode where cards, rooms and pinned favourites are put in order by dragging. Forbidden: arrange view, reorder mode, sort list.
  - **Undo** (`undo`, German Rückgängig): taking back the last change made in the current edit mode. It is not Reset. Forbidden: revert, back.
  - **Sheet button**: the 48 dp control on a card that opens its details sheet. Forbidden: more, info, overflow.
  - The naming convention row "`Sheet` marks a details sheet" becomes "`Sheet` marks a sheet: a details sheet `<CardType>Sheet`, or the `EditSheet`".
- **Glossary open point 1** (lock card gesture) is answered by §1.5.
