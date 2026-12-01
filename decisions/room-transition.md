# Room transition

Decided 2026-12-01. Inputs:
- `work/room-transition/option-1.md`, `option-2.md`, `option-3.md`, `comparison.md` and `challenge.md`;
- their evidence: `evidence/room-transition/option-1/`, `evidence/decisions/room-transition/option-2/` and `evidence/room-transition/option-3/`;
- the jury verdict (`evidence/design/jury-verdict.md` §1 "Motion idea", §2.2, §4 rows 7 and 17), and the renders `directions/e/14-transition.png` and `directions/b/14-transition.png`, both looked at;
- the design specification pass 1 (`spec/`), and the architecture and state decision (`decisions/architecture-and-state.md` §5.4, §8);
- the re-checks in §7. Scratch work for those is in `/tmp/zuhause/room-transition-decision/`.

It binds `:app` (package `room`, `AppNavigation.kt`, `HomeScreen`, `AllRoomsScreen`, `RoomScreen`), the `Motion`, `Scrims` and `Haptics` tokens in `:design`, and `RoomTransitionScenario` in `:emulator-run`. It sets interface requirements on the backdrop images concern and the palette decision (§5.12).

## 1. Decision

**The room is a Navigation 3 `OverlayScene` drawn in the same window above a Home that stays composed.**

One number, the room's progress `p`, drives every part of the motion. `p` runs from 0 (the room card) to 1 (the room). It is an `Animatable<Float>` bounded to [0, 1] that the app owns:
- the jury's spring moves it (damping ratio 0.9, stiffness 200);
- the back gesture moves it directly (`p = 1 − progress`);
- with "Remove animations" nothing moves it gradually.

Almost every part is a layer property that reads `p`: outline, picture, softness, name, Home's recede and scrim, the room's content. Only three things redraw per frame, each one draw call: the generated colour field, the name's colour and the room-light bar's container.

Navigation 3 keeps the back stack (`HomeKey`, `RoomKey(roomId)`), saved state, lifecycle and the pop. Only this one destination's animation is ours. It runs in the overlay's own back handler and in `onRemove()`, which the `OverlayScene` KDoc names as the place for exit animations.

This is the comparison's favourite (option 3, amended). The challenge's amendments A1, A4, A6 and A7 are adopted as written. A2, A3 and A5 are adopted in a corrected form, because their premises do not match the specification or the architecture (§3).

## 2. Reason

- **The back gesture's first frame composes nothing.**
  - Home never leaves composition. In options 1 and 2, every back gesture from a settled room composes all of Home in that frame: `NavDisplay` 1.2.2 keeps only the target scene once a transition settles. That is the frame acceptance item 3 measures.
  - The option-3 prototype counted 0 compositions and 0 measure passes in every animated frame: open, drag, release, cancel, reopen and switch (`evidence/room-transition/option-3/timeline.txt`).
- **Only an own clock can be under the finger and carry the finger's speed.**
  - On 1.2.2, `NavDisplay` finishes a committed predictive back with `tween(remainingDuration)` and no velocity.
  - On the 1.3 line (1.3.0-alpha01 onwards, `DeferredAnimatedContent`), the scene's transition no longer seeks during the gesture at all. Option 2's `p` would then stop following the finger.
  - Our `Animatable` takes `snapTo(1 − progress)` while the finger moves and the release velocity at the end. It can also run the jury's spring unchanged in both directions.
- **It is the jury's motion.** In the chosen direction (E with B's numbers), the room card's colour field or image becomes the backdrop, the name travels to the room header, the room-light disc widens into the room-light bar, the room's opaque cards rise 24 dp and fade in over the last 45 %, and Home recedes to 98 % and dims. Each of these is one channel of `p`.
- **One pattern per concern holds.** Navigation stays one Navigation 3 back stack, and the room transition is the only custom animation of a destination. Feature code sees only modifiers and two small state types.

## 3. The challenge, weighed

The challenge confirms the structure and finds seven defects in the details. Each was checked against the sources and the specification.

| Finding | Verdict | What changed |
|---|---|---|
| **F1**: in the generated case the card face (160° ramp, `roomFaceStart` → `roomFaceEnd`) and the room wall (vertical, `backdropTop` → `backdropBottom`) are different colour roles, so the field cannot be "the room's view under a transform" | **Right.** The roles differ in `spec/foundations.md` §9 and in pixels (`e/01` against `e/06`, ΔL ≈ 0.1) | **A1 adopted:** one colour-field channel in the draw phase lerps angle and stops in Oklab (§5.6) |
| **F2**: the soft layer leaves a seam of up to 76 dp at the sides while it fades in | **The premise does not hold; the rule is adopted.** The seam needs a picture wider than the room's crop. The specification stores every backdrop image at the window's aspect ratio, long side at most 1440 px (`spec/components.md` 7.22). The card's crop is width-limited (a 300 × 236 card on a 412 × 915 window, 248 × 236 on 360 × 800, 300 × 377.6 at 200 % font). So the picture spans exactly the outline's width at every `p`. `cover.py` measured an overhang of 0.000 dp for all four cases, including a partly visible card | **Rule:** the soft layer and the sharp picture cover the same image extent and share one transform. Then no seam appears, even when the window's aspect differs from the stored one (§5.6) |
| **F3**: the picture at room scale is 16–66 MiB, and its first GPU upload lands in the transition's first frame | **The sizes do not hold, the upload point does.** At the stored size the picture is 1440 × 648 px, about 3.6 MiB in ARGB_8888, not 16–66 MiB. A bitmap is uploaded "the first time a Bitmap is drawn" (Android reference, `Bitmap.prepareToDraw()`) | **Rule:** the room card, the All rooms tile, the transition and the room draw the **same** `Bitmap` instance, decoded as `Bitmap.Config.HARDWARE`. It is therefore on the GPU from the card's first frame. The soft bitmap is decoded together with it (§5.12). The "two bitmaps at most" budget of A3 is not needed for the transition, and memory belongs to the backdrop images concern |
| **F4**: a hidden Home still recomposes, re-measures and re-records on the UI thread | **Right.** Home is STARTED under an overlay (`NavDisplay.kt` 1.2.2 l. 837–839) and keeps collecting state | **A4 adopted:** measured under the architecture decision's churn (20 changes per second over 30 controls), with Home's frozen-state contingency fixed in advance (§5.10, §6) |
| **F5**: in-window overlays are emitted in reverse order of addition, so a later overlay is drawn *beneath* an earlier one | **Right about the order, wrong about the case.** Verified: `currentOverlayScenes` is appended (l. 673–684) and emitted with `fastForEachReversed` (l. 872). But the details sheet is never a destination: "Details sheets and edit mode are never destinations" (architecture §5.4). It is screen-local state drawn inside the room entry, so it is always above the room. The real case is two rooms during a switch | **Kept:** explicit `zIndex` for room overlays (§5.3). **Corrected:** back precedence (§5.4) |
| **F6**: the comparison's second fallback (take `p` from `NavDisplay`'s transition) loses the finger on 1.3, and option 2's own fallback has no Home under the room | **Right.** Release notes 1.3.0-alpha01 re-read | **A7 adopted:** the only fallback is plan B (§6, risk 1) |
| **F7**: the room-light disc is visible throughout yet would stay dead for 182 ms | **Right.** A visible control that ignores a tap is blocked input | **A6 adopted:** the travelling room light takes taps at every `p` (§5.8) |

**Smaller points.**
- *Reopen after a fast back:* kept; the critique rounds feel it.
- *Keep the card in view on return:* narrowed. The row scrolls only if the card is not fully visible (§5.5).
- *Different line breaks of the name:* kept as a cross-fade. It is still not prototyped, and §6 lists it as a risk.

**Is a rejected option better now?** No.
- Option 2's cost advantage holds only on 1.2.x. Repairing it on 1.3 needs an own clock and a composed Home, and that is this decision.
- Option 1 gains `DeferredTransitionBehavior.SeekToTarget` in 1.3.0-alpha05. But Home still leaves composition, and the room's content still scales from the card's width (a zoom).

## 4. Alternatives and why not

| Alternative | Why not |
|---|---|
| **Option 1:** `SharedTransitionLayout` around `NavDisplay`, `sharedBounds` with `scaleToBounds` | The room's content is scaled from card width, so it reads as a zoom, against E's "cards rise 24 dp" and the glossary. The prototype found that invisible room controls fire during the pop (`option-1/logs/taps.log`). Home composes in the gesture's first frame. An app-wide `LookaheadScope` sits under all scrolling. Release is a fixed tween. Score 270/500 |
| **Option 2:** the same layer channels, with `p` read from `NavDisplay`'s transition | About 250 lines instead of about 700. But Home composes in the first frame of every back gesture, and the close cannot use the jury's spring: seeking maps progress to time, so it needs a linear spec. Release is a tween. On the 1.3 line the transition no longer seeks during the gesture. Score 360/500 |
| **A custom non-overlay `Scene` holding Home and Room** | A non-overlay scene has no `onRemove()`. The room would leave composition at the pop, so the close would need the back stack to lag the screen anyway (plan B), with more code |
| **Interpolating a `Palette` and providing it per frame** | Recomposes every reader each frame. The option-3 prototype measured one changed `CompositionLocal` value recomposing the room and all eight visible cards |
| **Blur per frame (`Modifier.blur` or `RenderEffect`)** | API 31+ only (minSdk is 29), and it costs frame time. The soft layer is a prepared bitmap |

## 5. Specification

All names follow the glossary. All values are tokens in `:design` (§5.11); the numbers here are the starting values that the specification's pass 2 writes into `Motion`, `Scrims` and `Haptics`. Pinned versions: Navigation 3 1.2.2, navigationevent-compose 1.2.0, Compose BOM 2026.11.01 (UI and foundation 1.13.0), as fixed by the architecture decision.

### 5.1 Types and files (all in `:app`)

| Type or function | File | Responsibility |
|---|---|---|
| `RoomKey(roomId)` (exists) | `AppNavigation.kt` | The room's back-stack key |
| `private class RoomOverlayStrategy : SceneStrategy<NavKey>` | `AppNavigation.kt` | In `SceneStrategyScope.calculateScene(entries)`: if the last entry is a `RoomKey` and at least one entry lies below it, it returns a `RoomOverlay`. Otherwise it returns null |
| `private class RoomOverlay : OverlayScene<NavKey>` | `AppNavigation.kt` | `key` = the room entry's `contentKey`. `entries` = [room]. `previousEntries` = `overlaidEntries` = everything below. Its `content` composes the room's back handler (5.4), then the transition box (5.3) with the room entry inside. `equals`/`hashCode` over `key` and `entries`. `suspend fun onRemove() { state.close(); state.awaitClosed() }` |
| `@Stable class RoomTransitions(scope: CoroutineScope)` | `room/RoomTransitions.kt` | One per `NavDisplay`, created in `AppNavigation` with `rememberCoroutineScope()` and provided as `LocalRoomTransitions` (the value never changes). It holds a `RoomTransitionState` per room on screen and a `RoomCardGeometry` per room card. Members: `fun open(roomId)` (5.2), `fun progressOf(roomId): Float`, `val coverProgress: Float` (the largest `p` of all rooms present), `val coversScreen: Boolean` (some room rests at `p == 1`) |
| `class RoomCardGeometry` | `room/RoomTransitions.kt` | Plain references, not snapshot state, set in `onPlaced`. It holds the `LayoutCoordinates` of the room card (or tile), of its name text and of its room-light disc, plus the name's `TextLayoutResult`. The transition reads these live inside layer blocks (5.5) |
| `@Stable class RoomTransitionState` | `room/RoomTransitionState.kt` | The progress: `Animatable(initial, visibilityThreshold = 0.001f)` with `updateBounds(0f, 1f)`. Members: `val progress: Float`, `val isOpen: Boolean` (its target is 1), `fun open()`, `fun close(velocity: Float = 0f)`, `suspend fun awaitClosed()` (returns when `!isOpen && progress == 0f` and the animation has ended), and the gesture functions of 5.4 |
| Modifiers, top-level in `room/RoomTransition.kt` | | Home side: `roomCard`, `roomCardName`, `roomCardLight`, `coveredByRoom`. Room side: `roomScrim`, `roomOutline`, `roomOutlineInput`, `roomField`, `roomPicture`, `roomCardForeground`, `roomName`, `roomLightMorph`, `roomContent`. Each computes one channel (5.6–5.8) |

Navigation 3's `Scene` types stay in `AppNavigation.kt`, so "scene" keeps meaning the card type everywhere else (glossary §3).

### 5.2 Navigation 3

- `Box(Modifier.fillMaxSize()) { NavDisplay(backStack, onBack = { backStack.removeLastOrNull() }, sceneStrategies = listOf(RoomOverlayStrategy(), SinglePaneSceneStrategy()), entryProvider = …) }`.
  - The non-deprecated `sceneStrategies` overload is used.
  - The `Box` matters. `NavDisplay` emits its `AnimatedContent` and every overlay as siblings in the caller's layout (1.2.2 l. 817 and 872), so `zIndex` on overlay roots orders them.
  - `sharedTransitionScope` stays null. `NavDisplay`'s own transition specs apply to the other destinations and are not decided here.
- **Opening** goes through `RoomTransitions.open(roomId)`:
  - If a `RoomTransitionState` for the room is closing, it reopens from its current `p` and velocity. Otherwise it creates one at `p = 0` and calls `open()`.
  - The back stack: if its top is a `RoomKey`, that entry is replaced by `RoomKey(roomId)`, because there is only one room level. Otherwise `RoomKey(roomId)` is added.
  - **This replaces the architecture decision's `addIfResumed` for rooms only.** Home is STARTED, not RESUMED, while any overlay exists (l. 837–839), so `addIfResumed` would refuse a reopen or a switch during a close. A double tap cannot push twice: from the first frame the outline lies over the card, and the outline input swallows the second tap (5.8). `addIfResumed` stays for every other destination.
- **Lifecycle:** the room is RESUMED. Home, or All rooms, is STARTED underneath and keeps collecting state (`collectAsStateWithLifecycle` defaults to STARTED).
- **Saved state:** the decorators' `onPop` runs only after the overlay leaves composition. So the room's saveable state (scroll, open details sheet) lives through the reverse.
- **Restoration** (rotation, process death): a back stack `[Home, Room]` composes the overlay with `p = 1`. `RoomTransitions` carries a `restoring` flag that is true until `AppNavigation`'s first frame. States created before then start at 1, and the flag is cleared in a `withFrameNanos` after the first frame (option-3 defect 5).
- **A room that vanishes:** its entry removes its own key (architecture §5.4). `onRemove()` then calls `close()` and waits, and with no card left the fallback of 5.5 applies.
- **Under the overlay:** the scene beneath is whatever the remaining entries give, either Home or All rooms. A room opened from All rooms grows from and returns to its tile.

### 5.3 Composition inside `RoomOverlay.content`

```
key(room) {
  NavigationBackHandler(…)                       // 5.4, composed before the entry's content
  Box(Modifier.zIndex(if (state.isOpen) 2f else 1f).fillMaxSize()) {
    Box(Modifier.fillMaxSize().roomScrim(state))  // over the scene beneath, outside the outline
    Box(Modifier.fillMaxSize().roomOutline(state, geometry).roomOutlineInput(state, geometry)) {
      RoomScreen(…)                              // its backdrop and parts carry the channel modifiers
      RoomCardForeground(…, Modifier.roomCardForeground(state, geometry))
    }
  }
}
```

- `zIndex`: an opening room draws above a closing one in the two-room case (F5).
- `RoomScreen` is the same composable at rest and in motion. At `p = 1` every channel modifier is the identity, so the room is exactly `RoomScreen`.
- `RoomScreen`'s root sets `semantics { paneTitle = name }`.

### 5.4 Progress sources

| Source | What happens |
|---|---|
| Tap on a room card or tile | `RoomTransitions.open(roomId)`, then `animateTo(1f, Motion.roomTransition)`. The spring is `spring(dampingRatio = 0.9f, stiffness = 200f, visibilityThreshold = 0.001f)`. Simulated (`sim/spring.txt`): `p` = 0.437 at 100 ms, 0.821 at 200 ms, 0.99 at 363 ms, 0.999 at 421 ms. The overshoot of 0.15 % is cut by the upper bound, and the animation then ends with `BoundReached` (Animatable 1.13.0 l. 300–321) |
| Back gesture, API 34+ | The overlay's `NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = state.isOpen, onBackCancelled = …, onBackCompleted = …)`. A `LaunchedEffect` collects `snapshotFlow { navState.transitionState }`. On the first `InProgress`: `stop()` and reset a `VelocityTracker1D(isDataDifferential = false)`. On each `InProgress`: `snapTo(1f − latestEvent.progress)`, and feed the tracker with `latestEvent.frameTimeMillis` (or uptime when it is 0) |
| Gesture completed | Compute the velocity in progress per second, clamp it to [−`Motion.roomReleaseVelocityLimit`, 0] = [−8, 0], call `close(velocity)`, then `onBack()` of the `SceneStrategyScope`. The close starts inside the callback, not in `onRemove()`, which saves two frames (option-3 defect 3). The lower bound ends a fast close at 0 with no undershoot |
| Gesture cancelled | `open()`. The system has already returned the progress to 0 through further events ("keeps getting invoked until the progress value animates back to 0", `BackEvent` reference), so `open()` only removes the residue |
| Back press, or API 29–33 | No progress events exist there. API 33 delivers completion only (`OnBackInvokedInput.android.kt`), and 29–32 go through `onBackPressed`. `onBackCompleted` plays `close(0f)` |
| Tap inside a closing outline | `RoomTransitions.open(roomId)`: the same `RoomKey` is pushed again. `NavDisplay` finds the overlay's key back on the stack, so the `LaunchedEffect` running `onRemove()` leaves composition and is cancelled (l. 893–897). `awaitClosed()` never returned. The spring turns from the current `p` and velocity |
| Tap on another card while a room closes | That card's room opens above the closing one (`zIndex` 2 against 1). Both move every frame |
| External pop (room vanished) | `onRemove()` closes and waits |

**Back precedence.** The dispatcher calls enabled handlers "by priority, and then by recency … Last-In, First-Out" (navigationevent 1.2.0 `NavigationEventDispatcher.kt` l. 293–295). The compose handler registers in a `DisposableEffect` (`NavigationEventHandler.kt` l. 109–115), so composition order is registration order.
- The room's handler is composed first inside the overlay, before `RoomScreen`. The sheet handler composed inside `RoomScreen` therefore wins while a details sheet is open.
- A closing room's handler is disabled (`isBackEnabled = state.isOpen`). In the switch case, back therefore reaches the opening room, even though overlay emission order puts the closing room's composition later.
- `NavDisplay`'s own handler is disabled while the overlay is on top: `isBackEnabled = currentScene.previousEntries.isNotEmpty()`, and the current scene is the one beneath.
- Edit mode in a room: the architecture decision's rule holds, and back pops the room.

**"Remove animations".**
- The setting writes 0 to `ANIMATOR_DURATION_SCALE` (AOSP `DisableAnimationsPreferenceController`). Compose's `MotionDurationScale` follows it, and `animateTo` then finishes in the next frame. Open and close become cuts with no code of ours.
- That requires the scope to be a composition scope (`rememberCoroutineScope()`), never an app scope.
- `RoomTransitionState` reads `coroutineContext[MotionDurationScale]?.scaleFactor`. When it is 0, it ignores `InProgress` events (nothing moves under the thumb), and completion cuts to the scene beneath.
- Haptics and the status bar polarity still apply: they are feedback and state, not motion.

### 5.5 Where the card is

- The room card (and the All rooms tile) wears `Modifier.roomCard(roomId)`:
  - it stores its `LayoutCoordinates` in `RoomCardGeometry` from `onPlaced`;
  - `graphicsLayer { alpha = if (transitions.progressOf(roomId) > 0f) 0f else 1f }`.
- Its name wears `roomCardName`, which stores the coordinates and the `TextLayoutResult` from `onTextLayout`. Its `RoomLightDisc` wears `roomCardLight`.
- **The card's rect at any frame:** `root.localBoundingBoxOf(card, clipBounds = false)`, read in the channel's layer block. It is unclipped, so a partly visible next card works. It includes the card's layer transforms (`NodeCoordinator.toParentPosition` applies `layer.mapOffset`, ui 1.13.0 l. 1274–1279), so the first frame starts from the pressed card at 0.97.
  - The press then returns to scale 1 underneath, invisibly, and the rect follows it, because `p` changes every frame and the block re-runs.
  - `onGloballyPositioned` is not used for this: a scale that changes only in a layer does not reliably trigger it (comparison amendment 5).
- **The outline** is `RoundRect(lerp(cardRect, windowRect, p), radius = lerp(cardRadius, 0, p))`.
  - `cardRadius` is `Radii.roomCard` (28) or `Radii.roomTile` (24), times the card's current scale.
  - It is applied as `graphicsLayer { shape = …; clip = true }`.
- **No card to grow from:** the coordinates are absent or `!isAttached` (a room opened while its card is disposed, or a vanished room). In that case:
  - the outline is the window inset by `Motion.roomFallbackInset` (4 %) on each side, with radius `Radii.roomCard`, lerped to the window;
  - the whole outline box fades in with `smoothstep(0, 0.3, p)`;
  - the name and room light do not travel; they fade with the content;
  - there is no card foreground.
- **Return to a whole card.** When a room reaches rest at `p == 1`, Home's `RoomRow` calls `LazyListState.requestScrollToItem(index)` (foundation 1.13.0 l. 469), but only if the card is not fully inside the row's viewport. Home is invisible then, so the user never sees it move. If the room never reached 1 (back during the opening), nothing scrolls, and the reverse lands on the partly visible card.
- **Reorder while open:** a self-setup or layout change that moves the card while a room is open is followed live, because the geometry is read per frame. A card that is gone uses the fallback. Nothing in `:layout` needs to wait.

### 5.6 What moves, channel by channel

Helpers: `ramp(a, b, p) = ((p − a)/(b − a)).coerceIn(0, 1)` and `smoothstep(a, b, p)`. "Layer" means only RenderNode properties change: no composition, no measure and no re-recording. "Draw" means one node re-records one draw call.

| Channel (modifier) | Applies to | Function of `p` | Phase |
|---|---|---|---|
| Home recedes (`coveredByRoom`) | root of `HomeScreen` and `AllRoomsScreen` | `scale = 1 − (1 − Motion.homeRecede) · coverProgress` = 1 → 0.98, about the centre. `alpha = 0` while `coversScreen`, else 1 | layer |
| Scrim over Home (`roomScrim`) | full-window box outside the outline, no pointer input | colour: the room palette's `backdropTop`. `alpha = Scrims.roomTransition · ramp(0, 0.5, p)`, with `Scrims.roomTransition` 0.72 in both themes. That gives 0.63 at 100 ms, which matches E's 100 ms frame; dark themes dim through the dark `backdropTop` | layer, `CompositingStrategy.ModulateAlpha` |
| Outline (`roomOutline`) | the box holding the room | 5.5 | layer (outline) |
| Colour field, generated backdrop (`roomField`) | the room's generated backdrop, drawn over the outline's rect | One linear gradient over the outline rect. Angle `lerp(Gradients.roomFaceAngle, 180°, p)` = 160° → 180°, using the same angle convention and gradient function as the room card face. Stops `lerp(roomFaceStart, backdropTop, p)` and `lerp(roomFaceEnd, backdropBottom, p)` with Compose `lerp(Color, Color, Float)`, which works in Oklab (ui-graphics 1.13.0 `Color.kt` l. 546–551). At `p = 1` it is exactly the room's wall | draw, one rect (A1) |
| Picture, backdrop image (`roomPicture`) | the room's backdrop, three layers in one transformed box | Transform `T(p)`: the image rect is `lerp(placeCrop(image, cardRect), placeCrop(image, windowRect), p)`, as scale and translation from the top-left. **S**, bottom: the soft layer (whole image extent, tone baked in), always alpha 1. **M**: the room's sharp region (`Scrims.roomTopHeight` with its mask and tone stops, and `Scrims.systemBar`), translated by the room's scroll offset as at rest. **F**, top: the whole sharp picture plus `Scrims.roomCardImage` over the card's crop band, at `alpha = 1 − smoothstep(0.3, 1, p)` (`Motion.roomImageSettle`). At `p = 0`, F shows exactly the card face. At `p = 1`, S and M are exactly the room's backdrop at rest | layer; S, M and F are recorded once |
| Card foreground (`roomCardForeground`) | a copy of the room card's meta line (temperature, lights-on count), composed in the overlay at the card's size | translation to the card's current rect. `alpha = 1 − smoothstep(0, 0.2, p)` (`Motion.roomCardForegroundFade`) | layer, `ModulateAlpha` |
| Name (`roomName`) | `RoomHeader`'s own name text | translation from the header name's rect to the card name's first-line origin, and a uniform scale `s = cardFontPx / headerFontPx`, lerped to 1. That is 24/34 = 0.71 at 100 % font, from the resolved styles (`TextStyles.headingS` → `headingL`, or `strong` → `headingL` from a tile) | layer |
| Name colour | `BasicText(color = ColorProducer)` in `RoomHeader` | When both ends have the same polarity (generated rooms, and dark theme): `lerp(cardNameColour, headerNameColour, p)` in Oklab. When polarity differs (an image room in light theme: `FixedColours.onImage` on the card, `onSurface` in the header): a hard switch at `p = Motion.roomNameFlip`, no lerp. A lerp from white to ink passes about 1:1 on some frame (palette challenge §3) | draw, one text |
| Name, different line breaks | as above | If the card's and the header's `TextLayoutResult`s differ in line count or line ranges (long names, 200 % font): the header text travels at `alpha = smoothstep(0.1, 0.5, p)`, and a card-style copy, drawn from the card's `TextLayoutResult` with `DrawScope.drawText`, travels the same path at `1 − smoothstep(0.1, 0.5, p)` (`Motion.roomNameCrossfade`) | layer, plus one text draw for the copy |
| Room light (`roomLightMorph`) | `RoomLightBar` in the header | See 5.7 | layer, plus one draw for the container colour |
| Room content (`roomContent`) | each of: the top bar (back button, notice), the meta line, and each group item of the room's list | `alpha = ramp(0.55, 1, p)` (`Motion.roomContentFade`). `translationY = Motion.roomContentRise · (1 − alpha)` = 24 dp → 0. Nothing scales | layer, `CompositingStrategy.Auto` (correct fade of card text over card surface) |
| Status bar icons | `WindowInsetsControllerCompat.isAppearanceLightStatusBars` | Set once when the outline's top edge crosses the status bar inset's bottom, in either direction, from a `snapshotFlow` in an effect | one call per crossing |

**Why the picture never seams:**
- the picture spans exactly the outline's width at every `p` (§3, F2);
- S and F have the same extent and transform;
- the outline lies inside the picture at both ends, and both are linear in `p`, so it lies inside at every `p` (`cover.py`, minimum margin 0.000 dp).

**The palette shift in the same movement** is the sum of channels that all read the one `p`:
- the colour field (generated) or the settling picture (image);
- the scrim in the room's colour over Home;
- the name's colour;
- the room light's container colour;
- the status bar.

No `CompositionLocal` value changes during a transition. The room's subtree is in the room's `Palette` from its first frame, and is invisible below `p` 0.55. Home's subtree stays in Home's. This is a rule for feature code: nothing above `RoomScreen` provides a changing local.

**Header scrolled away.** If the room's list is scrolled so the header name's rect lies entirely above the window when a close starts, the name and room light do not travel. They fade as content. The card foreground copy then also holds the card's name and `RoomLightDisc`, with the same alpha as the meta line, so they return as the room closes.

### 5.7 Room light: disc into bar

- E's `RoomLightDisc` (64 dp circle) on the card becomes the `RoomLightBar` (full width, 80 dp, `Radii.card` 20). It is one control the whole way: it operates the room light (glossary).
- **Placement:** the bar is translated so that its icon centre sits at `lerp(discIconCentre, barIconCentre, p)`. The icon is `IconSizes.wide` 28 at both ends, so it travels without scaling.
- **Shape:** the bar's layer clips to a rounded rect in bar-local coordinates. The rect is `lerp(discRect, barBounds, p)`, and the corner radius runs from 32 (the disc's half width) to 20. The disc rect lies inside the bar's bounds (centred on the icon at 34, 40 dp), so the clip never shows empty space.
- **Container colour:** the bar draws its container from a `ColorProducer`. Off: `lerp(discOff, surface, p)` in Oklab, where `discOff` is `surface` of the room palette on a generated card, or `FixedColours.imageControl` on an image card. On: `lit`, which is the same at both ends. Pressed, pending, error, unavailable and disabled keep their own roles at both ends.
- **Icon colour:** the same polarity rule as the name. Ink to ink is a lerp; `onImage` to `onSurface` in light theme is a hard switch at `Motion.roomNameFlip`.
- **Detail:** the bar's name, state line and `litFill` fade with the content alpha (`ramp(0.55, 1, p)`).
- **Interface requirement on `:design`:** `RoomLightBar` takes `containerColour: ColorProducer` and `detailAlpha: () -> Float`, both read only in the draw or layer phase. The defaults are its palette role and `{ 1f }`. Feature code passes the morph values; nothing else changes in the component.
- A room without lights has neither disc nor bar, and this channel is absent.

### 5.8 Input

- **Outside the outline, the scene beneath is live in both directions.** The outline's `clip = true` limits hit testing to its shape, and the scrim takes no input. So the room row scrolls and another card opens while a room grows or shrinks.
- **Inside the outline,** `roomOutlineInput` is a sink on the outline box. It handles every pointer in `PointerEventPass.Initial` with `awaitPointerEventScope`, never `waitForUpOrCancellation` (option-3 defect 4):
  - **The room light is live at every `p` (A6).** A down inside the room light's current clip rect is passed to it. A tap toggles the room light, both opening and closing. A brightness drag on the bar starts only when the content gate is open (`p ≥ 0.775`). Before that, the drag is ignored and the tap still counts.
  - **Opening,** while `ramp(0.55, 1, p) < 0.5`, which is `p < 0.775` (182 ms after the tap, `sim/spring.txt`): every other touch is consumed. The room's controls are less than half visible, and none may fire unseen. The card foreground is not a control.
  - **Opening, from content alpha 0.5:** touches reach the room. Controls, scroll and the details handle all work during the rest of the motion, and hit tests follow the rising translation.
  - **Closing** (`!state.isOpen`): a tap outside the room light reopens the room (5.4). A drag is consumed.
- **Back is always live,** at any `p`, in both directions.
- **At rest under a room:** Home is hidden.
  - `alpha = 0` makes its nodes transparent for semantics: `NodeCoordinator.isTransparent()` walks the ancestors' alpha, ui 1.13.0 l. 163–166. TalkBack therefore skips it.
  - Its root has `focusProperties { onEnter = { if (transitions.coversScreen) cancelFocusChange() } }`.
  - If acceptance item 9 still finds Home under TalkBack, the fix is `clearAndSetSemantics {}` on Home's root while covered: one recomposition at rest.
- **Edit mode:** a long press on a room card opens edit mode, and in edit mode a tap opens `RoomEditSheet`. Neither starts the transition.

### 5.9 Press and haptics

- **Press** (jury): the room card reaches `Sizes.pressedScale` 0.97 within `Motion.pressIn` 90 ms of touch-down, through `PressIndication`. The pressed overlay is `Alphas.roomCardPressed` or `Alphas.roomCardPressedImage`. The press is cancelled when the gesture becomes a sideways scroll of the room row.
- **Haptic:** `Haptics.roomOpen`, a light tick, plays when the tap is recognised (on release), not on touch-down. Otherwise every swipe through the room row would tick.
  - API 34+: `SEGMENT_FREQUENT_TICK` (added in API 34, "expected to be very soft").
  - API 29–33: `CLOCK_TICK` (API 21).
  - The back gesture adds no haptic; the system's gesture has its own.
  - **Pass 2 must change `spec/foundations.md` §13,** which says "No haptic plays for … opening a room". The jury chose the tick (§1, "Touch response").

### 5.10 Frames

**Work per animated frame:**
- advancing `p`;
- about twelve RenderNode property sets;
- three single draw calls: the colour field, the name's colour and the room light's container (the card-style name copy only when line breaks differ).

There is no composition, no measure, no blur and no decoding.

**Frames at risk, and their cover:**
1. **The room's first frame** (`p` ≈ 0.04, about 22 ms after the tap). The room composes once there.
   - Covered by: `RoomUiState` derived synchronously from the `AppState` already in memory (architecture);
   - Covered by: the shared `HARDWARE` bitmap already on the GPU (§3, F3);
   - Covered by: a profile path "open a room, back" generated in the emulator run;
   - Contingency if it still drops: compose the room's list in a `SubcomposeLayout` slot with paused precomposition, spread over the frames before `p` 0.55, where it is invisible.
2. **Content fade with `Auto` compositing:** offscreen passes for about eight frames (`p` 0.55–1). If the frame statistics show GPU-bound frames there, switch to `ModulateAlpha` and accept that card text blends with its card at half alpha.
3. **The hidden Home** (F4). It recomposes only what changed, but on the UI thread, while the room scrolls.
   - Measured as in §8.
   - **Contingency, fixed now:** while `coversScreen` is true, `HomeScreen` renders the `HomeUiState` value it held when the room came to rest, and switches back to the live value at the first `InProgress` event or close. Only the parts that changed in the meantime recompose, in that frame.
   - The switch is one read of `coversScreen` in Home's composition, and it changes twice per room visit.
4. **Overdraw mid-transition:** the scene beneath, scrim, S, M, F and the content, about 4.5 window areas of fill. At rest, Home's layer alpha is 0, and HWUI's `RenderNode::nothingToDraw()` skips a node with alpha ≤ 0 (AOSP `RenderNode.h`).

### 5.11 Tokens (`:design`)

| Token | Value |
|---|---|
| `Motion.roomTransition` | `spring(dampingRatio = 0.9f, stiffness = 200f, visibilityThreshold = 0.001f)` |
| `Motion.roomReleaseVelocityLimit` | 8 (progress per second) |
| `Motion.roomContentFade` | `p` 0.55 → 1; input from content alpha 0.5 |
| `Motion.roomContentRise` | 24 dp |
| `Motion.roomImageSettle` | `p` 0.3 → 1 (smoothstep) |
| `Motion.roomCardForegroundFade` | `p` 0 → 0.2 (smoothstep) |
| `Motion.roomNameCrossfade` | `p` 0.1 → 0.5 (smoothstep) |
| `Motion.roomNameFlip` | `p` 0.5, until the palette decision's contrast sweep fixes it (§5.12) |
| `Motion.homeRecede` | 0.98 |
| `Motion.roomFallbackInset` | 4 % of the window per side; fade-in `p` 0 → 0.3 |
| `Motion.pressIn` | 90 ms to `Sizes.pressedScale` (the curve, and the return, are pass 2's general press motion) |
| `Scrims.roomTransition` | the room palette's `backdropTop` at alpha 0.72, reached at `p` 0.5 |
| `Gradients.roomFaceAngle` | 160° (if pass 1 keeps the angle elsewhere, that token is used) |
| `Haptics.roomOpen` | `SEGMENT_FREQUENT_TICK` on API 34+, `CLOCK_TICK` on API 29–33 |

These are starting values. The critique rounds tune them against renders and the phone; a change is a `Tune room transition …` commit.

### 5.12 What other decisions and concerns must provide

- **Backdrop images:**
  - Every backdrop image, including the area picture from Home Assistant when it is first stored, is stored at the window's aspect ratio, long side at most 1440 px (`spec/components.md` 7.22).
  - It is decoded once as `Bitmap.Config.HARDWARE`, and that one instance is drawn by the room card, the tile, the transition and the room.
  - The soft bitmap covers the same image extent, is decoded with it, and both are ready before the card first shows the image.
  - If they are not ready when the card is tapped, the card shows what it shows (the generated face), and the transition latches that backdrop kind at the tap and does not swap mid-motion.
- **Palette:**
  - The room's `Palette` must exist before its card is drawn.
  - The contrast sweep in `:design` checks the name over the transition's composite with the choreography in 5.6, and sets `Motion.roomNameFlip` to the `p` that maximises the worst frame's contrast.
  - Mid-motion contrast is not guaranteed by any option. That is accepted for the roughly 100 ms in which the name moves fastest, and recorded in §6.
- **`:design`:** `RoomLightBar`'s two lambda parameters (5.7). The room card face's gradient function is exposed so `roomField` can call it with an angle and a rect.
- **Specification pass 2:** writes §5.11 into `foundations.md` §12 and changes §13 (5.9).

### 5.13 Edge cases

| Case | Behaviour |
|---|---|
| One room | As always; no switch case |
| Thirty rooms | The card is lazy. If it was disposed while the room was open, the return scroll (5.5) recomposes it before `p` leaves 1. If it is still absent, the fallback applies |
| 40-character name, 200 % font | Card names 2 lines, header 3 lines. Line breaks usually differ, so the cross-fade rule applies. The room card is 377.6 dp high at 200 %; the picture still spans the outline (`cover.py`) |
| Dark theme | Same channels. The scrim's `backdropTop` is dark, so Home dims. Name polarity is the same at both ends (light on dark), so the name lerps |
| Room without lights | No disc, no bar, no morph |
| Room with no visible cards | The empty state is content and fades in as content |
| Details sheet open over a room | It is inside the room entry, so it is drawn and focused above the room. Back closes it first (5.4) |
| Connection lost while open | The notice is content in the room's top bar. Home keeps its state |
| Rotation or process death mid-motion | Restored at the target the back stack implies: a `RoomKey` on the stack means `p = 1`, otherwise no overlay |
| Two quick taps on one card | The second lands inside the outline and is swallowed (5.8). One push |
| Small (360 dp) and large (448 dp) phones | Geometry is measured, not assumed. Card widths come from `spec/components.md` 4.1 |

## 6. Risks and mitigations

| Risk | Mitigation |
|---|---|
| **1. Navigation 3 changes in-window overlays.** The `OverlayScene` KDoc expects separate windows. This decision relies on three behaviours of 1.2.2: overlays emitted inline as siblings of the `AnimatedContent`; re-adding a removing overlay's key cancels its `onRemove()`; the overlay appears one frame after the back-stack change | Navigation 3 stays pinned at 1.2.2 (architecture). The challenge diffed the tip of tree (`1.3.0-alpha06`), which still emits inline. On every bump, read the overlay block of `NavDisplay.kt` in the diff and re-run `RoomTransitionScenario`. **The only fallback, plan B** (about 40 lines): keep `RoomKey` on the stack until `p` reaches 0 and pop it then, so the UI no longer depends on `onRemove()`. The back stack then lags the screen by up to about 0.5 s, and a second back press in that time is swallowed |
| **2. Hidden Home costs UI-thread time** under churn while the room scrolls | Measured (§8). The frozen-state contingency is specified (5.10.3) |
| **3. The room's first frame drops** on a slow phone | Synchronous UI state, a shared uploaded bitmap and the profile path. Paused precomposition is the contingency. If all of these fail, the failure is one late frame at `p` ≈ 0.04, the least visible frame |
| **4. Content fade is GPU-bound** (`Auto` offscreen) | Switch to `ModulateAlpha` (5.10.2) |
| **5. The name's line-break cross-fade** is not prototyped | It is the first thing rendered in phase 2, through the specimen states of §8 with the catalog's 40-character name at 200 % font |
| **6. Mid-motion contrast of the name** is not guaranteed | The hard polarity switch avoids the 1:1 frame, and the flip point comes from the `:design` sweep (5.12). At rest, the contrast guarantee holds at both ends |
| **7. Swiftshader** in the emulator run may drop frames that a phone would not | Report the numbers as they are, and put 60 and 120 Hz on a mid-range phone into "check on a real phone" |
| **8. 182 ms with taps swallowed inside the outline** while the room is less than half visible | The only visible control there, the room light, is live (A6). The design critic weighs a gate at content alpha 0.25 (`p` 0.66, 148 ms) against the risk of controls firing half-seen |
| **9. Return scroll** moves the room row by up to one card while hidden | Only when the card was not fully visible. The design critic checks it against "return … loses nothing" |
| **10. Cost**: about 700 lines and a constraint on three neighbours (5.12) | Accepted. The brief puts quality above scope ("cut scope from 3.9, never quality"), and this is the brief's one signature motion |

## 7. Evidence

**Re-checked for this decision** (2026-12-01; scratch in `/tmp/zuhause/room-transition-decision/`):

| Claim | Source | Result |
|---|---|---|
| Navigation 3 versions and the 1.3 gesture change | Release notes, https://developer.android.com/jetpack/androidx/releases/navigation3 ; `maven-metadata.xml` on dl.google.com | 1.2.2 stable (18 Nov 2026), 1.3.0-alpha05 newest. 1.3.0-alpha01: `DeferredAnimatedContent` "applies manual transformations during a swipe gesture". 1.2.2 known issue: "Shared elements don't seek during the deferred (gesture) phase" |
| Overlays emitted in reverse order of addition, inline after `AnimatedContent`, as siblings in the caller's layout; `onRemove()` cancelled if the key returns; Home STARTED under an overlay | `navigation3-ui-android-1.2.2-sources.jar`, `NavDisplay.kt` l. 668–684, 817, 837–839, 871–897 | Confirmed |
| `OverlayScene` contract | same jar, `OverlayScene.kt` | "expected that the content is rendered in one or more separate windows"; "Animations for exiting overlays should be implemented within onRemove" |
| `SceneStrategyScope.onBack`, `calculateScene` | same jar, `SceneStrategy.kt` l. 28–68 | Confirmed |
| Back precedence: priority, then LIFO; registration in `DisposableEffect` | `navigationevent-android-1.2.0-sources.jar` `NavigationEventDispatcher.kt` l. 293–295; `navigationevent-compose-android-1.2.0-sources.jar` `NavigationEventHandler.kt` l. 109–115 | Confirmed |
| Progress API | navigationevent 1.2.0: `NavigationEventTransitionState.InProgress(latestEvent, direction)`; `NavigationEvent.progress`, `frameTimeMillis` | Confirmed |
| Bounds end an animation with `BoundReached` | animation-core 1.13.0 `Animatable.kt` l. 155–165, 300–321 | Confirmed |
| `localToRoot` and related mapping include layer transforms; ancestor alpha hides semantics | ui 1.13.0 `NodeCoordinator.kt` l. 1274–1279, 163–166; `LayoutCoordinates.kt` `localBoundingBoxOf`, `isAttached` | Confirmed |
| `requestScrollToItem`; `BasicText(color: ColorProducer)`; `DrawScope.drawText(TextLayoutResult…)` | foundation 1.13.0 `LazyListState.kt` l. 469, `BasicText.kt` l. 99; ui-text 1.13.0 `TextPainter.kt` l. 143 | Confirmed |
| `Bitmap.Config.HARDWARE`; `prepareToDraw()` | https://developer.android.com/reference/android/graphics/Bitmap.Config , …/Bitmap | "stored only in graphic memory … optimal for cases, when the only operation with the bitmap is to draw it"; `prepareToDraw` "initiates an asynchronous upload to the GPU" |
| `SEGMENT_FREQUENT_TICK` API 34, `CLOCK_TICK` API 21 | https://developer.android.com/reference/android/view/HapticFeedbackConstants | Confirmed |
| Spring timings | `sim/spring.py` (closed form, ζ 0.9, k 200) → `sim/spring.txt` | `p` 0.437 at 100 ms, 0.821 at 200 ms; content alpha 0.5 (`p` 0.775) at 182.5 ms; 0.99 at 363 ms; peak 1.0015. A close from 0.3 at −8/s would undershoot to −0.054 without the lower bound |
| Picture covers the outline with no side overhang | `sim/cover.py` → `sim/cover.txt` | Margin 0.000 dp and overhang 0.000 dp in all four cases |
| Specification facts relied on | `spec/components.md` 4.1–4.6 and 7.22; `spec/foundations.md` §2.3, §8, §9, §12, §13; `spec/screens.md` §3 | Read |

**Carried from the options, comparison and challenge** (their `sources.txt` files hold the exact lines):
- option 3's Robolectric prototype, which counted 0 compositions and measures per animated frame (`timeline.txt`), the pixel-exact handoff (`handoff-diff.txt`) and the run with animations removed;
- option 1's tap log, in which an invisible control fired;
- the comparison's source checks (§3 there);
- the challenge's tip-of-tree diff and its `tones.py` measurements of E's face and wall.

Platform sources:
- `BackEvent.getProgress()`, API 34;
- the Android 16 behaviour changes (predictive back on by default when targeting 36+);
- AOSP `DisableAnimationsPreferenceController`;
- AOSP `RenderNode.h` (`nothingToDraw`);
- `FrameTimingMetric` (`frameOverrunMs`).

## 8. Proof plan

- **Specimen `RoomTransition`** in the render harness. States, each in light and dark:
  - generated room at `p` = 0, 0.04, 0.44, 0.82 and 1;
  - image room at the same five values;
  - a close from a scrolled room at `p` 0.6;
  - the fallback at `p` 0.5;
  - the catalog's 40-character name at 200 % font at `p` 0.3.

  Each state calls `snapTo(p)`. The design critic looks at the renders.
- **`RoomTransitionScenario`** in `:emulator-run`, with functions `tidy` and `grown`, `FrameTimingMetric`, and gesture navigation on in the emulator image. The path:
  1. tap the first room card;
  2. scroll the room;
  3. back gesture, committed;
  4. tap the partly visible next card;
  5. back gesture cancelled at 20 %, then committed;
  6. `pressBack()`;
  7. open a photo room on the large phone profile.

  Run under the architecture decision's churn: 20 changes per second over 30 controls, 8 shown. **Pass:** 0 frames with `frameOverrunMs > 0`. Each run reports the churn rate and the frames while the room scrolls with Home hidden.
- **Profile path** "open a room, back", generated in the emulator run beside the startup profile (glossary addition below).
- **Check on a real phone:** 60 and 120 Hz on a mid-range phone, the feel of the spring, the press tick, and 200 % font.

## 9. Departures from the jury direction, precisely

| Jury (verdict §1, B's numbers) | This decision | Why |
|---|---|---|
| "With 'Remove animations' the room cross-fades in 150 ms" | **A cut** | The brief names the Android setting "Remove animations". That setting writes 0 to the animator duration scale, and Compose finishes every animation in the next frame. A 150 ms fade would need the app to override the user's scale with its own `MotionDurationScale`. WCAG 2.3.3 does treat opacity as non-motion, so a fade is a recognised reduced-motion pattern and not a mistake. But here it would ignore the setting the brief tells us to respect. If critique rules otherwise, the change is one token plus a context override for this transition |
| "The palette mix in OKLCH", and all palette roles interpolating | **Oklab lerp of the stops and colours that are visible; Home is dimmed with a scrim in the room's colour, not retinted** | Compose's `lerp` is Oklab. For E's low-chroma tones (C ≈ 0.03) Oklab stays near the hue and never swings through other hues. Interpolating every role through composition recomposes the room every frame (measured). Both jury renders dim Home rather than retint it |
| E's (and the jury's) colour field "becomes the backdrop" | **Kept, literally** (A1) | – |
| "Releasing beyond 35 % completes" (E) | **The system decides commit or cancel** | On API 34+, `onBackInvoked` or `onBackCancelled` is the platform's decision. The 35 % value is dropped |
| "The back gesture runs the same progress in reverse under the finger" | **Under the finger on API 34+, played on API 29–33** | No progress events exist below API 34 |
| "Input is never blocked" | **Touches inside the outline are swallowed until content alpha 0.5 (`p` 0.775, 182 ms), except the room light** | Otherwise controls fire while less than half visible. Everything outside the outline, the room light and back stay live |
| "A light haptic tick" on touch | **On tap recognition** | A tick on touch-down would fire on every swipe through the room row. This is a precise reading, not a change |

Nothing of B's translucent cards is taken (jury §4 row 17). The room's cards are opaque and fade and rise.

## Glossary additions proposed

Accepted into `glossary.md` on 2026-12-01: progress and the room outline in the Room transition row, the card foreground in the Room card row, the soft layer as the palette decision defines it, and the profile path in the Startup profile row.

1. **Progress** (`progress`): how far a room is between its card (0) and the room (1). It is the one value the room transition is drawn from. Forbidden: fraction, amount, t.
2. **Outline** (`roomOutline`): the rounded rectangle a room is drawn in while it transitions, from the card's bounds to the window. It is ours, distinct from Compose's `Outline` only as an API name. Forbidden: mask, frame, bounds (for this concept).
3. **Card foreground** (`RoomCardForeground`): what a room card shows over its face besides the name and the room-light disc, namely the meta line. It is used as a copy during the room transition. Forbidden: overlay, chrome.
4. **Soft layer**: the prepared, blurred bitmap of a backdrop image, drawn behind controls (`spec/foundations.md` §8 already uses the word). This is needed only if the palette decision does not add it first.
5. **Profile path** (`RoomProfileGenerator`): a scripted path in the emulator run whose profile rules are compiled ahead of time without being put first in the DEX, unlike the startup profile. The first one is "open a room, back". This is needed because the glossary allows "baseline profile" only in plugin, task and file names.
