# Room transition, option 2: one value, taken from Navigation 3's own transition

Decision: **Room transition**. Proposer 2 of 3. Angle: the smallest approach, with the fewest moving parts and the least code, that still meets every rule of the brief. Seed: one growing container driven by a single progress value; predictive back maps gesture progress onto the same value; Navigation 3 still owns the back stack.
Written 2026-11-30 against Navigation 3 1.2.2, Compose BOM 2026.11.01 (UI, foundation and animation 1.13.0), activity 1.13.0, minSdk 29, targetSdk 37.
Evidence: `evidence/decisions/room-transition/option-2/`. It contains a runnable prototype (`prototype/`), the frame-by-frame logs of nine scenarios (`logs/`), eight renders (`renders/`, own drawings, no photos) and `sources.txt`, which lists every source file and page relied on, with line numbers.

## Summary

Navigation 3 already runs exactly one clock for every navigation. `NavDisplay` keeps one `SeekableTransitionState`, animates it on a tap or a back press, seeks it with the back gesture's progress, and finishes or reverses it when the gesture is released. This option does not add a second clock. The room entry reads that transition as **one Float, `progress`** (0 is the room card, 1 is the room), with `LocalNavAnimatedContentScope.current.transition.animateFloat`. One composable, `RoomTransition`, turns that number into everything that moves:

- the room's clip bounds and corner radius, as a clipping layer outline;
- the backdrop image's rectangle and the soft image's alpha, in draw;
- the name's position, size and colour, through a layer and a `ColorProducer`;
- the fade of the room's controls, through a layer.

`NavDisplay`'s own enter and exit are switched off for the room entry: three metadata entries give `EnterTransition.None` and `ExitTransition.KeepUntilTransitionsFinished`. As a result, the screen below stays composed exactly as long as `progress` moves.

There is no back handler of our own, no `Animatable`, no scene strategy and no `SharedTransitionLayout`. Per frame, the room is neither composed nor measured. Only layer properties and draw calls run, which the prototype measured: one composition and one measure for a whole 26-frame open.

**Relation to Navigation 3.** Navigation 3 owns the back stack (`RoomKey(roomId)` is pushed and popped as usual) and back handling (system back, predictive back, cancel and commit). It also owns the clock, the z-order of the two screens and their lifecycle. The room transition is a reader of Navigation 3's transition, not a separate animation system. Visually, Navigation 3 shows nothing of its own for this one destination.

**Cost:** about 190 lines in the prototype for the mechanism, an estimated 200 to 250 in the product, seven motion tokens, no new dependency. **Main risks:**
- The gesture phase depends on how `NavDisplay` 1.2.x drives its transition. 1.3.0-alpha changes that.
- Room and Home each compose in the first frame of their direction. Whether that fits a frame on a phone is unmeasured here.
- A button back during the open reverses briskly: up to 0.34 of the way in one frame.

## 1. How it works

### 1.1 Who owns what

| Concern | Owner | Where |
|---|---|---|
| Back stack: `HomeKey`, `RoomKey(roomId)`, push and pop | Navigation 3 (`rememberNavBackStack`), as the architecture decision fixes it | `Navigation.kt` |
| Back handling: back button, back gesture with progress, cancel, commit | Navigation 3 (`NavDisplay` registers `NavigationBackHandler` itself, `NavDisplay.kt:549-551`) | nothing of ours |
| The clock: duration, interruption, seeking | Navigation 3's `SeekableTransitionState` (`NavDisplay.kt:607-615, 746-794`) | nothing of ours |
| Z-order: the room above Home in both directions | Navigation 3: push puts the target on top, pop puts it below (`NavDisplay.kt:653-666`) | nothing of ours |
| Keeping Home composed under the room while it moves | Compose `AnimatedContent` via `ExitTransition.KeepUntilTransitionsFinished` | three metadata entries in `Navigation.kt` |
| Everything visible: bounds, corners, image, name, colours, fades | this option, from the one value | `room/RoomTransition.kt` |
| Where each room card is | this option, `RoomTransitionState` | `room/RoomTransition.kt`, one modifier on `RoomCard` |
| Durations, easings, fade ranges, corner radius, text styles | the design specification (tokens in `:design`) | `:design` |
| Backdrop layers (sharp image, soft image, generated backdrop) and colour roles | the palette decision | `:design` |

### 1.2 Navigation 3: three metadata entries, no handler of our own

`NavDisplay` decides which `ContentTransform` to use from the metadata of the scene with the higher z-index (`NavDisplay.kt:739-744, 796-811`). That is the room's scene both when it is pushed (it becomes the top) and when it is popped (the target goes below it). So the room entry alone carries the transform, for push, pop and predictive pop:

```kotlin
// Navigation.kt
entry<RoomKey>(metadata = roomTransitionMetadata) { key ->
    RoomScreen(key.roomId, roomTransition, onOpenRoom = backStack::openRoom, /* state as the architecture decision fixes it */)
}

// The room draws the whole room transition itself. NavDisplay only keeps the screen below it composed
// until the room's progress has settled. KeepUntilTransitionsFinished is reachable only inside
// AnimatedContentTransitionScope, so the transform is built in each lambda.
private val roomTransitionMetadata: Map<String, Any> =
    NavDisplay.transitionSpec { ContentTransform(EnterTransition.None, ExitTransition.KeepUntilTransitionsFinished) } +
        NavDisplay.popTransitionSpec { ContentTransform(EnterTransition.None, ExitTransition.KeepUntilTransitionsFinished) } +
        NavDisplay.predictivePopTransitionSpec { ContentTransform(EnterTransition.None, ExitTransition.KeepUntilTransitionsFinished) }

// There is no third level: a room never stacks on a room.
fun NavBackStack<NavKey>.openRoom(roomId: RoomId) {
    val room = RoomKey(roomId)
    when (last()) {
        room -> Unit
        is RoomKey -> set(lastIndex, room)
        else -> add(room)
    }
}
```

- `ExitTransition.KeepUntilTransitionsFinished` is `internal` in the `ExitTransition` companion. It is public only as a member extension of `AnimatedContentTransitionScope` (`EnterExitTransition.kt:268-289`, `AnimatedContent.kt:425-437`). The first prototype build failed on exactly this, which is why the transform is built inside each lambda.
- `ExitTransition.None` would not do. It removes the exiting screen at once "if nothing is animating in the Transition<EnterExitState> scope" (`EnterExitTransition.kt:268-279`). The screen below would vanish while the room is still card-sized.
- The keys and `rememberNavBackStack` are the architecture decision's. This option adds `openRoom`, which also replaces the lifecycle guard proposed there (see 1.8).
- `NavDisplay` rebuilds the transform with its own z-index (`NavDisplay.kt:817-829`). The room is therefore above Home both while it grows and while it shrinks. The prototype's renders show it.
- **Every other destination** keeps `NavDisplay`'s parameters `transitionSpec`, `popTransitionSpec` and `predictivePopTransitionSpec`. Their defaults are 700 ms fades, and on predictive back a `scaleOut(0.7)` of the leaving screen (`NavDisplay.android.kt`). That scaling would break "decoration does not move" on Settings and All rooms. The specification must set those three parameters to its restrained transition. That is outside this decision, but it is the same place in `Navigation.kt`.

### 1.3 The one value

```kotlin
// room/RoomTransition.kt
/** The room transition's one value: 0 is the room card, 1 is the room. */
@Composable
private fun roomTransitionProgress(): State<Float> {
    val transition = LocalNavAnimatedContentScope.current.transition
    val progress = transition.animateFloat(
        transitionSpec = { if (targetState == EnterExitState.Visible) AppTheme.motion.roomOpen else AppTheme.motion.roomClose },
        label = "room transition",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
    return if (animationsRemoved()) Opened else progress
}

private object Opened : State<Float> {
    override val value: Float = 1f
}

/** True when the system's animator duration scale is 0, which is what "Remove animations" sets. */
@Composable
private fun animationsRemoved(): Boolean =
    rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
```

- `AnimatedVisibilityScope.transition: Transition<EnterExitState>` is public and stable (`AnimatedVisibility.kt:686-691`). `NavDisplay` provides it to every entry as `LocalNavAnimatedContentScope` (`NavDisplay.kt:842-849`).
- The float is a child animation of `NavDisplay`'s seekable transition, so `NavDisplay` drives it in every case. On a tap or a button back it plays the spec in time (`animateTo`). During the back gesture it is seeked to `fraction = BackEvent.progress`. After release it runs to the end or back to the start.
- **Token values (starting points; the specification owns them):**

  | Token | Starting value | Reason |
  |---|---|---|
  | `roomOpen` | `tween(400, CubicBezierEasing(0.2f, 0f, 0f, 1f))` | Material 3's medium4 and emphasized cubic (`MotionTokens.kt`). Emphasized decelerate `(0.05, 0.7, 0.1, 1)` moved 39 % of the way in the first frame in the prototype (`reversal.log`), which reads as a jump |
  | `roomClose` | `tween(300, LinearEasing)` | `BackEvent.getProgress()` is "linearly interpolated based on horizontal distance from the starting edge". `NavDisplay` seeks with that value unchanged, so a linear close keeps the room's edge proportional to the finger. Measured: `p = 1 − f` exactly (1.6) |
  | `roomCardDetailsUntil` | 0.25 | The card's temperature, lights-on count and room-light switch are gone by a quarter of the way |
  | `roomControlsFrom` | 0.5 | The room's controls fade in over the second half, and take taps from the moment they start to show (1.8) |
  | `roomControlsRise` | a spacing token, about 48 dp | The controls rise into place by that distance as they fade in |
  | `roomCardCorner`, text styles | from the room card component and the header | Corner radius of the card at 0 and 0 at 1; the card name's and the header name's text styles |

### 1.4 What the value moves

`p` is `progress.value`. `card` is the room card's bounds in root coordinates (1.5), `window` is the whole window, and `roomTop` is the top part of the room where the backdrop image stays sharp (its height comes from the specification). Every read happens in a layout-free lambda: `graphicsLayer {}`, `drawBehind {}` or a `ColorProducer`. Compose's performance guide says that with such reads "Compose can skip the composition and layout phases entirely".

| What | Value at `p` | Phase and API |
|---|---|---|
| Room bounds | `lerp(card, window, p)` | `Modifier.graphicsLayer { shape = RoomOutline(rect, radius); clip = true }`. The outline is a rounded rectangle at any position. Hit testing honours a clipping layer (`NodeCoordinator.kt:1415-1421`), so outside the current bounds taps reach Home |
| Corner radius | `lerp(cardCorner, 0, p)` | the same layer |
| Sharp image | drawn into `lerp(card, roomTop, p)`, cropped like `ContentScale.Crop` (source rectangle from the aspect ratio) | `drawBehind`, `DrawScope.drawImage(image, srcOffset, srcSize, dstOffset, dstSize)` |
| Soft image (the palette decision's blurred and toned backdrop) | alpha `p` over `window` | the same `drawBehind`. No blur radius is animated, so nothing is blurred per frame and API 29 and 30 behave like the rest |
| The sharp image dissolving into the soft one at its lower edge | gradient height and alpha `∝ p` | the same `drawBehind`, one `Brush.verticalGradient` |
| Generated backdrop (the normal case) | the card and the room show the same generated image, so only the bounds and the soft-layer toning move | the same code with one image |
| Name | translation `lerp(cardNameOrigin − headerNameOrigin, 0, p)`, scale `lerp(cardNameSize / headerNameSize, 1, p)` from the top start, colour `lerp(cardNameColour, headerNameColour, p)` | one `BasicText` laid out once in the header's text style. Position and scale come from `graphicsLayer`. The colour is the `ColorProducer` parameter of `BasicText` (`BasicText.kt:90-100`), read at draw time. Compose's `lerp(Color, Color, f)` interpolates in Oklab (`Color.kt:539-551`) |
| Card details: temperature, lights-on count, room-light switch | alpha `1 − p / 0.25`, placed at `card` | the room card's own details composable, reused, inside the room. Without it they would vanish in the first frame of the open and pop up at the end of the close, because the room covers the card |
| Room header controls and groups | alpha `(p − 0.5) / 0.5`, translation `(1 − p) · rise` | `graphicsLayer` on one container. Laid out once at full size and clipped by the room bounds |
| Palette | The room's subtree is drawn in the room's palette from its first frame. As the room grows, the screen turns from Home's palette to the room's: the surface behind the image, the soft layer's toning and the name colour all move with `p` | No `Palette` object is interpolated through composition (see 4, W9) |
| System bar icons (light or dark) | switch once, when `p` crosses 0.5 | `LaunchedEffect { snapshotFlow { progress() >= 0.5f }.collect { … } }`. Which value comes from the palette decision |
| TalkBack | the room's root carries `Modifier.semantics { paneTitle = name }` (`SemanticsProperties.kt:1079`) | composition, once |

### 1.5 Where the card is

```kotlin
/** Where each room card is laid out, so that its room can grow out of it and shrink back into it. */
@Stable
class RoomTransitionState {
    private val cards = mutableStateMapOf<RoomId, LayoutCoordinates>()

    fun place(roomId: RoomId, coordinates: LayoutCoordinates) {
        if (cards[roomId] !== coordinates) cards[roomId] = coordinates
    }

    fun forget(roomId: RoomId, coordinates: LayoutCoordinates) {
        if (cards[roomId] === coordinates) cards.remove(roomId)
    }

    fun cardBounds(roomId: RoomId): Rect? = cards[roomId]?.takeIf { it.isAttached }?.boundsInRoot()
}
```

- `RoomCard` on Home and in All rooms adds `Modifier.onPlaced { roomTransition.place(roomId, it) }`. On dispose it calls `forget` with the same coordinates, so a disposed Home tree is not kept alive while the room is open.
- A card's `LayoutCoordinates` object stays the same from frame to frame. The map is therefore written only when a card is first placed, not on every frame while the room row slides.
- The room reads `boundsInRoot()` inside its layer and draw lambdas. It reads them every frame because `p` moves, so a card that moves is followed. The map read is observed, so when Home composes from nothing at the start of a back gesture, the card's first placement re-runs the room's lambdas. Measured: the card bounds are available in the first frame of the gesture (1.6).
- **Fallback:** with no attached card (the room opened from somewhere without a card, or the card is not laid out), `card` is `window`. The room then appears in place: the controls fade, the name stays in the header, and the bounds do not move. That is visible but not broken.
- The state is created once in `Navigation.kt` (`rememberRoomTransitionState()`) and passed as a parameter to `HomeScreen`, `AllRoomsScreen` and `RoomScreen`. There is no CompositionLocal: dependencies stay visible in signatures, as the architecture options require.

### 1.6 Back gesture

| Situation | What happens | Measured in the prototype (`predictive-back.log`, 16 ms frames) |
|---|---|---|
| Android 14 and later (API 34+), gesture navigation | `NavDisplay` seeks with `BackEvent.progress`, and the room shrinks toward its card under the finger | `p = 1 − f` exactly for f = 0.05 … 0.50. Home composed and the card found in the first progress frame |
| Release, cancel | the room returns to full size | 2 frames at the same value, then eased back to 1 in 10 frames |
| Release, commit | the rest plays at the close speed | at f = 0.40: 2 frames at 0.60, then linear to 0 in 12 frames |
| Android 10 to 13, or 3-button navigation | back arrives as one event with no progress. The room plays the close (300 ms) | the room starts moving 2 frames after the back press |

Predictive back is enabled by default ("Predictive back is enabled by default", predictive back guide). For apps targeting API 36 or higher on Android 16, "the predictive back system animations … are enabled by default" and `onBackPressed` is no longer called (Android 16 behaviour changes). `BackEvent` and its progress exist from API 34 (`BackEvent` reference). **Below API 34 there is no progress to follow.** On Android 10 to 13 the brief's "the back gesture reverses it under the finger" is met as "the back gesture reverses it". That is a platform limit, and no option can remove it.

Navigation 3 1.2.0 added "support for predictive back gestures triggered mid-flight during forward animations" (release notes), which the prototype exercises (1.7).

### 1.7 Interruptions

All measured in the prototype. "Largest step" is the largest difference of `p` between two frames. For comparison, an uninterrupted open has a largest step of 0.149.

| Interruption | Behaviour | Measured (`logs/`) |
|---|---|---|
| Back button during the open | reverses from where it is, back along the open curve, in as many frames as had passed | continuous. Largest step 0.34 (back at p = 0.39 or 0.59), 0.25 at p = 0.80, 0.19 at p = 0.91 (`reversal.log`) |
| Back gesture during the open | the room keeps its momentum briefly, then follows the finger. Release finishes or reverses | at p = 0.50: it rose to 0.61 over 4 frames, then followed. On release, one 0.02 step back toward open (0.585 → 0.606), then down to 0 (`gesture-during-open.log`) |
| Tap on the shrinking room while it closes | opens it again from where it is | at p = 0.47: it dips to 0.27 over 3 frames (momentum), then opens fully. Back stack `Home, Room1` (`reopen-during-close.log`) |
| Tap on another room card while a room closes | the other room grows from its card; the first keeps shrinking onto its own | back stack `Home, Room2`, both drawn (`other-room-while-closing.log`, render) |
| Open from code while closing (p = 0.84) | same as a tap | dips to 0.71, then opens |
| Rapid taps on two cards | the second replaces the first (`openRoom`), never a room on a room | rule in 1.2 |

How this works inside, from the sources: `SeekableTransitionState.animateTo` and `seekTo` with a new target "move the running animation to initial values". The values continue from where they are and carry the running velocity into the new animation (`Transition.kt:688-709, 714-805`). `NavDisplay` reverses an interrupted push by animating the fraction back with `tween(fraction × total)` (`NavDisplay.kt:752-793`).

### 1.8 Input is never blocked

- **Home outside the room's current bounds** keeps taking taps and scrolls during both directions. The clipping layer limits hit testing (`NodeCoordinator.kt:731, 1415-1421`). Measured: a tap on Home's status line at p < 0.1 reached Home (`taps-while-opening.log`).
- **Inside the room's bounds, before its controls show (p < 0.5),** taps do not reach the room's controls, so a second quick tap on the card cannot toggle a light the user cannot see yet. While the room is *closing*, such a tap opens it again. Measured: tap at p < 0.5 inside the room, no control fired and no second push. Once open, a light card took the tap.

  ```kotlin
  /** Taps reach the room's controls once they show. Before that, a tap on a closing room opens it again. */
  private fun Modifier.roomTaps(progress: () -> Float, closing: () -> Boolean, onReopen: () -> Unit) =
      pointerInput(Unit) {
          awaitPointerEventScope {
              while (true) {
                  val event = awaitPointerEvent(PointerEventPass.Initial)
                  if (progress() < AppTheme.motion.roomControlsFrom) {
                      event.changes.forEach { it.consume() }
                      if (closing() && event.changes.any { it.changedToUpIgnoreConsumed() }) onReopen()
                  }
              }
          }
      }
  ```

- **The back gesture is accepted at any moment**, including mid-open (1.7).
- **Lifecycle:** `NavDisplay` caps every entry at `STARTED` while a transition runs (`NavDisplay.kt:834-840`). A `dropUnlessResumed`-style guard on room cards (architecture option 1 proposes `addIfResumed`) would swallow taps for up to 400 ms. This option drops that guard for room cards. `openRoom` is idempotent and never stacks a room on a room, which is the protection the guard was for. Nothing in the room is gated on `RESUMED`.

### 1.9 "Remove animations"

- The accessibility setting writes 0 to `WINDOW_ANIMATION_SCALE`, `TRANSITION_ANIMATION_SCALE` and `ANIMATOR_DURATION_SCALE` (AOSP Settings, `DisableAnimationsPreferenceController.java:52-54, 88-95`, `RemoveAnimationsPreference.kt:117-131`).
- Compose on Android reads `ANIMATOR_DURATION_SCALE` into `MotionDurationScale` and observes it (`WindowRecomposer.android.kt:96-107, 423-449`). `SeekableTransitionState` ends its animations at once when the scale is 0 (`Transition.kt:469-480`). So a tap shows the room at once, and a back press shows Home at once, with no code of ours.
- **The gap:** `NavDisplay`'s seeking during a back gesture does not look at the scale. Without care, the room would still shrink under the finger. Following the finger is motion, and for the people who switch this setting it is the motion that matters. So `roomTransitionProgress` returns a constant 1 while the scale is 0. The room stays still during the gesture, stays on cancel, and is gone the frame after commit. Measured (`remove-animations.log`):
  - `p = 1` from the room's first frame;
  - six progress events: no movement;
  - cancel: no movement;
  - commit: the room is gone in the next frame.
- The scale is snapshot state, so switching the setting while the app runs takes effect at the next composition. This choice (no movement under the finger) is mine; the platform does not prescribe it. It is one line to change.

### 1.10 Rotation, process death, TalkBack

- After rotation or process death the back stack comes back as `Home, Room`. The room shows at `p = 1` with no transition, because `AnimatedContent`'s first content enters without one. A back gesture then composes Home for the first time. The card is found in the gesture's first frame and the room shrinks onto it, even where the restored room row has that card half off-screen. Measured in `restored-in-room.log`, render `restored-gesture-030.png`.
- Portrait is fixed for the beta. On large screens Android ignores the lock: then the bounds are simply other numbers.
- TalkBack: `paneTitle` announces the room. Focus and reading order are the room's own once it is settled; during the at most 400 ms both screens are in the semantics tree. TalkBack users go back with the same back gesture or button, so the same path runs.

### 1.11 Outside this decision, unaffected

- **Details sheet** over the room: not a destination. Its own back handler is innermost, so back closes the sheet first ("callbacks are evaluated from the innermost to the outermost composable", predictive back guide), and the room transition never starts while a sheet is open.
- **Edit mode** in the room: back leaves edit mode first, the same way.
- **All rooms**: its grid cells are room cards, so they call `place` too, and a room grows out of its cell.
- **Haptics**: none for this transition. The brief gives haptics to switching.

### 1.12 Files and size

| File | Content | Lines (prototype measured, product estimate) |
|---|---|---|
| `Navigation.kt` | `roomTransitionMetadata`, `openRoom`, `rememberRoomTransitionState()`, passing the state | +20 |
| `room/RoomTransition.kt` | `RoomTransitionState`, `roomTransitionProgress`, `animationsRemoved`, `RoomTransition(roomId, name, state, onOpenRoom, backdrop, cardDetails, content)`, `RoomName`, `roomTaps`, the outline shape, drawing the backdrop at `p` | prototype ≈ 170, product 180 to 220 |
| `home/RoomCard.kt` | `onPlaced` plus `forget` on dispose | +6 |
| `room/RoomScreen.kt` | wraps its content in `RoomTransition` | +10 |
| `:design` | seven motion and shape tokens (1.3) | +10 |
| `:emulator-run` | `RoomTransitionScenario` (tidy, grown): see 5.4 | ≈ 70 |

No new dependency: `navigation3-ui`, Compose animation and foundation are already in the stack. No test code: this is UI, verified by renders and the emulator run, as brief section 8 says.

## 2. The rules, one by one

| Rule (verbatim) | How this option meets it |
|---|---|
| "The room card grows into the room" | The room starts as a rounded clip exactly on the card's bounds, with the card's image, name and details, and ends as the full window (1.4). Renders `open-04`, `open-08`, `open-12`, `open-end` |
| "its image becomes the backdrop" | The card's sharp image moves into the room's top, and the soft image fades in behind everything as `p` rises (1.4). No animated blur |
| "the name travels" | One name, laid out once in the header style, moves and scales from the card's name position to the header's, with its colour lerped in Oklab (1.4) |
| "the palette shifts in the same movement" | The room's palette arrives with the growing room. The surface, the soft-layer toning and the name colour move with the same `p`, in the same frames (1.4). Home's colours outside the room are covered, not tinted (W9) |
| "the back gesture reverses it under the finger" | `NavDisplay` seeks the same transition with `BackEvent.progress`, and the room reverses with `p = 1 − f` (1.6). Below API 34 the platform gives no progress, so back plays the reverse without following the finger |
| "Interruptible" | Back during the open, a back gesture during the open, a tap on the shrinking room, another room's card during a close: all continue from where they are, with no jump in position (1.7) |
| "never blocking input" | Home outside the room's bounds takes input throughout. The back gesture is accepted at any time. A tap on a closing room opens it again. Only the room's not-yet-visible controls ignore taps (1.8) |
| "Everything else is restrained … decoration does not move" | Only the room moves. Home stays still under it. `NavDisplay`'s default `scaleOut(0.7)` for other destinations must be replaced by the specification (1.2) |
| "'Remove animations' is respected" | No movement on tap, on back or under the finger. The room appears and disappears at once (1.9) |
| "Room opens from its card as a full-screen view: name and room controls … on top, then its cards in calm groups" | `RoomTransition` wraps `RoomScreen`. The end state is `RoomScreen` itself, edge to edge |
| "Details are a sheet over the room. There is no third level." | `openRoom` never stacks rooms. Sheets are not destinations and close before the room (1.11) |
| "rooms as large cards sliding sideways with the next one showing" | Card bounds come from wherever the card is, including a half-visible next card (render `restored-gesture-030`). The room row's sliding writes nothing per frame (1.5) |
| "Scrolling and the room transition drop no frames, proven with numbers from a device." | Per frame: no composition and no measure of the room, only layer properties and two image draws (measured: 1 composition and 1 measure over 26 frames). Unmeasured are the first-frame composition of Room (tap) and Home (back). Proof needs `RoomTransitionScenario` in the emulator run and a real phone (5.4, W2) |
| "Navigation 3" | The back stack, back handling, clock, z-order and lifecycle are all Navigation 3's (1.1) |
| "minSdk 29" | Everything used exists on API 29: clipping layers, `drawImage`, `ColorProducer`, `SeekableTransitionState`. Gesture progress needs API 34 (1.6). No `RenderEffect` (API 31) is needed |

## 3. Cost

- **Code:** about 200 to 250 lines in `:app`, seven tokens, one 70-line scenario. One new type (`RoomTransitionState`), one composable (`RoomTransition`), one private progress function. There is no state machine, no coroutine of ours, no back handler and no custom scene.
- **Concepts a reader must hold:** one number from 0 to 1 and a table of what it moves (1.4), plus the fact that `NavDisplay` drives it. Everything else is Navigation 3 and Compose behaving as documented.
- **Per frame:** the room's layer block and draw block run. That is two `drawImage` calls (sharp and soft), one gradient and one text draw under a transform. There is no composition and no layout. Home is untouched under the room, apart from being covered.
- **Per transition:** the room composes once (tap); on a back after the room was settled, Home composes once. That is `NavDisplay`'s rule: covered entries leave composition.
- **Coupling:** to `NavDisplay` 1.2.x behaviour (W1) and to two Compose APIs whose shape matters (`AnimatedVisibilityScope.transition`, the member extension `KeepUntilTransitionsFinished`). Both are public and stable in 1.13.

## 4. How it fails: weaknesses and risks, honestly

- **W1. A Navigation 3 upgrade can break the gesture phase.**
  - 1.3.0-alpha01 moves `NavDisplay` to `DeferredAnimatedContent`, with "a deferred phase … which applies manual transformations during a swipe gesture". It lists the known issue "Shared elements don't seek during the deferred (gesture) phase".
  - If 1.3 also stops seeking child animations during the gesture, the room would stand still under the finger and jump at release.
  - *Mitigation:* stay on 1.2.x (the toolchain fixes 1.2.2). Before any upgrade, run the prototype (`prototype/`, one Gradle invocation) against the new version and compare `predictive-back.log`.
  - *Fallback if it breaks:* the room registers its own `NavigationBackHandler` (the API `NavDisplay` uses, navigationevent-compose 1.1.1) and maps its progress onto an `Animatable`. That is about 40 more lines and two clocks instead of one.
- **W2. First-frame composition.**
  - The room composes in the frame after the tap. On a back from a settled room, Home composes in the gesture's first frame. Both are `NavDisplay`'s design.
  - If Home (header, favourites, weather, room row with images) does not compose within a frame on a mid-range phone, there is one dropped frame at the start of every back. Robolectric cannot measure this.
  - *Mitigations, in order:*
    1. Images are already decoded and `prepareToDraw` was called (the palette decision).
    2. The baseline profile generator also walks "open a room, go back", so that code runs compiled.
    3. *Plan B:* a custom two-entry scene keeps Home composed under the room. That is about 60 lines and more moving parts, so only if the numbers demand it.
- **W3. A button back during the open snaps back briskly.**
  - `NavDisplay` reverses in as many frames as had passed, back along the open curve. With the standard curve the largest step is 0.34 of the way in one frame, against 0.15 for the open itself.
  - The curve is a token: a linear open never steps more than 0.11 but looks mechanical. The trade-off belongs to the specification, with `reversal.log` as data.
- **W4. Small seams at handoffs.**
  - Every animated start (tap, back press, gesture release) waits 2 frames before moving. `SeekableTransitionState` first waits for composition and captures a frame time. It is not a dropped frame, but a 33 ms pause at 60 Hz, still within "every tap shows effect within 100 ms".
  - A gesture started mid-open carries the opening's momentum for about 4 frames before following the finger.
  - Its release takes one 0.02 step back toward open (the "predictive back animation handoff" that 1.3.0-alpha01 says it fixed).
- **W5. No finger-following below API 34 or with 3-button navigation.** A platform limit (1.6).
- **W6. Linear close on a button back.** Proportional under the finger is what the gesture needs. A button back on Android 10 to 13 plays the same curve linearly over 300 ms. *Check on a real phone*; the token can trade proportionality for an easing.
- **W7. The name can change shape at the handoff.**
  - The travelling name is laid out once in the header style and scaled down to the card's size. If the card shows its name with a different line break or truncation (40-character names, 200 % font size), the name visibly reflows at the first frame of the open and the last of the close.
  - *Mitigation:* the specification makes the card's name box the header's name box divided by the scale, with the same line count, so the layouts match. A render of both at 200 % font size checks it.
  - *Fallback:* a short cross-fade between two texts that travel together.
  - Scaled text is also rasterised at a new size each frame. That cost shows up only in the frame statistics.
- **W8. No card, no growth.** Without an attached card the room fades in place (1.5).
  - That happens when the room opened from somewhere else, or when the room order changed while the room was open so the card is off-screen in the room row.
  - `LazyListState.requestScrollToItem` (`LazyListState.kt:469`) could bring the card into view before Home's first layout. It is left out until a render shows the need.
- **W9. No palette interpolation through composition.**
  - Reading a lerped `Palette` from `AppTheme.palette` in composition would recompose the whole room every frame. That is exactly what the frame budget cannot afford. The palette option that offers `lerp(Palette, Palette, t)` must be used only inside draw lambdas or `ColorProducer`s.
  - Consequence: Home's own colours outside the growing room do not shift; they are covered. If the jury reads "the palette shifts" as "Home's colours tint toward the room before they are covered", that needs draw-phase colour reads in Home's components too. That is more work and outside this option.
- **W10. Controls ignore taps until they show.** Deliberate (1.8). A user who taps a light during the first 100 ms of the open gets nothing, because the light is not visible yet.
- **W11. Conflict with architecture option 1's lifecycle guard.** That guard must not wrap room cards (1.8).
- **W12. The prototype is not a phone.**
  - Robolectric with native graphics proves the sequencing: which value in which frame, compositions, measures, hit testing, interruptions.
  - It does not prove frame times, the GPU cost of the clipping outline, or scaled text.
  - Its images are stand-ins for the palette decision's sharp and soft layers.

**What a failure looks like to the user.**
- If `progress` stopped being driven (W1), the room would appear and disappear without growing, like "Remove animations".
- With no card (W8), the room fades in place.
- If a frame is late (W2), the first step of the movement is larger.

None of these leaves a dead screen or blocked input. `NavDisplay` still pops and pushes, and `KeepUntilTransitionsFinished` cannot keep Home longer than the transition runs.

### What this option deliberately does not use

- **`SharedTransitionLayout` / `sharedBounds` through `NavDisplay(sharedTransitionScope = …)`.**
  - It adds a scope that every room card must sit in, renders the shared content in an overlay, and re-measures text in bounds that move every frame unless `ScaleToBounds` is used.
  - Navigation 3's release notes list shared-element issues in the gesture phase (1.3.0-alpha01).
  - It would also still need a value for the palette and the image treatment.
- **An `Animatable` plus our own back handler.**
  - It duplicates what `NavDisplay` already does: gesture tracking, cancel, commit, interruption.
  - It must coordinate with `NavDisplay`'s own handler.
  - It needs Home kept composed by hand.
- **A custom `SceneStrategy`.** Not needed while `KeepUntilTransitionsFinished` keeps Home composed. It is plan B only (W2).

## 5. Evidence

### 5.1 Prototype

- **What:** `evidence/decisions/room-transition/option-2/prototype/`, a throwaway Android project built with the project's toolchain:
  - AGP 9.5.3, Kotlin 2.4.21, Compose BOM 2026.11.01, Navigation 3 1.2.2, activity 1.13.0, Robolectric 4.18.1 with native graphics;
  - built in `/tmp/zuhause/room-transition-option-2/proto` with `flock /tmp/zuhause-gradle.lock ./gradlew --offline :app:testDebugUnitTest`.
- **`RoomTransition.kt`** is the mechanism of this proposal one to one: metadata, `openRoom`, `roomTransitionProgress`, `animationsRemoved`, the container, the outline, the name, the backdrop drawing and `roomTaps`. It has stand-in Home and Room screens, stand-in tokens and stand-in images (`Images.kt`, own drawings).
- **The tests** drive it with Compose's test clock in 16 ms frames. They dispatch back events through the activity's `OnBackPressedDispatcher` test entry points (`dispatchOnBackStarted`, `dispatchOnBackProgressed`, `dispatchOnBackCancelled`, `onBackPressed`), which feed the same `NavigationEventDispatcher` that `NavDisplay` listens to. They log `p`, compositions, measures and the back stack every frame.
- **Not in the prototype:** the card details fade, the system bar icon switch, `paneTitle`, real tokens, real backdrops and real screens. They are ordinary layer and draw reads of the same value.
- **Harness lesson (not a finding about the mechanism):** without idling Robolectric's main looper after each event, every reaction was delayed by 8 to 9 frames. With `ShadowLooper.idleMainLooper()` per frame, the numbers below are exact.

| Scenario | Result |
|---|---|
| Open by tap (`open-then-button-back.log`) | The room is composed in the frame after the tap at p = 0 and moves from the next frame. It reaches 1 after 26 frames. **1 composition and 1 measure of the room in total**; the layer block re-ran each frame. Largest step 0.149 |
| Button back | The room starts moving 2 frames after the press, then linear at 0.053 per frame to 0 in 19 frames (300 ms). Home is composed from the first of them |
| Back gesture (`predictive-back.log`) | `p = 1 − f` for every event. Cancel: back to 1 in 12 frames. Commit at 0.40: to 0 in 14 frames |
| Back during the open, 7 moments × 3 curves (`reversal.log`) | Always continuous. Largest steps as in 1.7 / W3 |
| Back gesture during the open (`gesture-during-open.log`) | Continuous. Momentum for 4 frames, then follows. One 0.02 step toward open at release |
| Tap on the closing room (`reopen-during-close.log`) | Reopens from p = 0.47 with no jump |
| Another card while closing (`other-room-while-closing.log`) | Room 2 opens from its card while room 1 shrinks onto its own. Back stack `Home, Room2` |
| Taps (`taps-while-opening.log`) | Home outside the growing room took a tap. Inside the room before 0.5: nothing fired, no double push. Open: the light took the tap |
| "Remove animations" (`remove-animations.log`, `MotionDurationScale` 0 in the test's effect context) | p = 1 at once. No movement under the finger, none on cancel. Gone one frame after commit |
| Restored with `Home, Room2` (`restored-in-room.log`) | p = 1 at once. Home and its card found in the gesture's first frame. `p = 1 − f` |

### 5.2 Renders (looked at)

- `open-04` (p = 0.09): the room on the card, name in the card's place.
- `open-08` (0.59): grown over Home, name halfway, controls fading in.
- `open-12` (0.80), `open-end` (1): the image at the top, the soft layer behind, name in the header.
- `gesture-030` (0.70 under the finger).
- `close-08`.
- `other-room-while-closing`: two rooms, each on its own card.
- `restored-gesture-030`: room 2 shrinking onto its half-visible card after a restore.

The stand-in image's dark band is part of my drawing, not of the mechanism.

### 5.3 Sources

`sources.txt` lists file and line for every claim. In short:
- Navigation 3 UI and runtime 1.2.2 sources: `NavDisplay.kt`, `SinglePaneScene.kt`, `NavEntryDecorator.kt`, `NavEntry.kt`, `EntryProvider.kt`.
- Compose animation-core, animation, UI, UI graphics and foundation 1.13.0 sources: `Transition.kt`, `AnimatedVisibility.kt`, `AnimatedContent.kt`, `EnterExitTransition.kt`, `WindowRecomposer.android.kt`, `NodeCoordinator.kt`, `Color.kt`, `BasicText.kt`, `SemanticsProperties.kt`, `LazyListState.kt`.
- Material 3 1.5.0 `MotionTokens.kt`, and activity 1.13.0 `OnBackPressedDispatcher.kt` / `ComponentActivity.kt`.
- AOSP Settings (Remove animations).
- Pages:
  - https://developer.android.com/jetpack/androidx/releases/navigation3
  - https://developer.android.com/reference/android/window/BackEvent
  - https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture
  - https://developer.android.com/about/versions/16/behavior-changes-16
  - https://developer.android.com/develop/ui/compose/performance/bestpractices

### 5.4 Not proven here, and how to prove it

- **Frames on a phone.**
  - Add `RoomTransitionScenario` (functions `tidy`, `grown`) to `:emulator-run`, with `FrameTimingMetric` and a setup block that reaches Home (the hook `device-run.md` already plans for). The measured path:
    1. tap the first room card, wait for the room;
    2. back by edge swipe, committed;
    3. open again, back by edge swipe, cancelled, then committed;
    4. open again, `pressBack()`.
  - The emulator image is API 37, which delivers gesture progress. Gesture navigation must be switched on in the emulator (the gestural navigation bar overlay) before the scenario runs, or the swipe is a plain back.
  - Pass: "frames over deadline 0 of N" on both instances, in the job's frame-statistics table. The grown instance's large rooms are the harder case for W2.
  - Then "check on a real phone": the same path at 120 Hz, a mid-range phone, 200 % font size.
- **Look on real content.** Renders of the transition at p = 0, ¼, ½, ¾ and 1 per instance, light and dark, with the palette decision's real backdrops. The render harness can register them as states of a room specimen by pinning `p`.

## 6. Hooks into other decisions

- **Architecture and state:** keep `RoomKey(roomId)` and `rememberNavBackStack`. No lifecycle guard on room cards (W11). `RoomScreen`'s first composition must have full content; architecture options 1 and 3 already compute it synchronously.
- **Palette and backdrops:**
  - provide the room's sharp and soft layers as decoded, `prepareToDraw`n bitmaps;
  - provide one function that draws them at `p` into `card` and `window`;
  - provide colour roles readable in draw lambdas;
  - provide the system bar icon rule for each palette.
- **Design specification:** the seven tokens in 1.3; the card name and header name boxes (W7); restrained `NavDisplay` defaults for every other destination (1.2); the room's `roomTop` height.
- **Glossary:** no new term is needed. "Room transition", "room card", "back gesture", "backdrop", "palette", "header" and "room light" cover everything. `RoomTransitionState` follows the `<Composable>State` rule for `RoomTransition`.
