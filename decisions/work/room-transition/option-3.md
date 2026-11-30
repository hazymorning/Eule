# Room transition, option 3: one progress, the room as an overlay over a live Home

Proposer 3 of 3, angle: the best result for the user against the brief's principles and quality bar, even at higher
complexity. Written 2026-11-30 against Compose BOM 2026.11.01 (UI 1.13.0), Navigation 3 1.2.2, navigationevent 1.1.1 and
activity 1.13.0, the versions in `evidence/toolchain/versions.md`.
Evidence: `evidence/room-transition/option-3/` (prototype source, frame timelines, renders, spring simulation, `sources.txt`
with the exact lines relied on).

## 0. In one paragraph

A room is not a second screen that replaces Home. It is a Navigation 3 `OverlayScene`, drawn in the same window above the
scene that holds Home. So Home stays composed, laid out and up to date underneath, and its room card is always there as
the target of the reverse. One number, the room's **progress** `p` (0 = the card, 1 = the room), drives everything. It is
an `Animatable<Float>` moved by a critically damped spring, by the back gesture's own progress, or by nothing at all when
"Remove animations" is on. Every visual channel is a pure function of `p`, read only in `graphicsLayer` blocks (and in one
text draw):

- a rounded **outline** clip that grows from the card's bounds to the screen;
- the backdrop image as one rigid picture, moving from its card crop to its screen crop;
- the card's own foreground, fading out where it stood;
- the name, travelling and scaling from the card to the header;
- the room's controls and groups, fading in where they will stay;
- a scrim over Home and the backdrop's soft layer in the room's palette, which make the palette shift.

No frame of the motion composes or measures anything. The prototype counted zero compositions and zero measure passes in
every animated frame, opening, dragging, closing and reversing. The back gesture writes `p = 1 − progress` under the
finger. Release hands the finger's velocity to the closing spring. A tap on the shrinking room grows it back from where it
is, and a tap on another card while one room closes opens that room above it.

## 1. What the user sees

At 60 Hz, with the proposed spring (stiffness 380, damping ratio 1.0, visibility threshold 0.001;
`simulation/spring.txt`):

| After the tap | `p` | What is on screen |
|---|---|---|
| 0–17 ms | 0 | Home unchanged. The spring starts in the frame after the tap; Navigation 3 composes a new overlay one frame after the back-stack change (§6.1) |
| +33 ms | 0.04 | The room's first frame: the card's image and outline begin to grow. The card itself is hidden and the overlay draws it identically |
| +67 ms | 0.26 | The card's switch, lights-on count and temperature have faded out where they stood. The name is on its way to the header, growing |
| +117 ms | 0.58 | The outline covers most of the screen. Controls and groups are half visible at their final places, and touches reach them from here on. Home behind is dimmed by the room's scrim |
| +217 ms | 0.90 | The backdrop's soft, toned lower part is in place; the name is almost at the header |
| +367 ms | 0.99 | Visually done; the outline's edges are within 1 % of the screen edges |
| +500 ms | 1 | The spring rests. Home is no longer drawn and is hidden from accessibility |

Back gesture (API 34+): the room shrinks toward its card in step with the finger (`p = 1 − progress`). Letting go past the
system's threshold finishes the shrink with the finger's speed. Letting go before it follows the system's own return of
the progress to 0, and the room settles open again. A plain back press (3-button navigation, API 29–33) plays the same
reverse as an animation.

Renders of these frames are in `renders/contact-open-and-back.png` and `renders/contact-reopen-and-switch.png`.
They come from a Robolectric prototype with stand-in visuals, not the design specification.

## 2. Relation to Navigation 3

### 2.1 Back stack and scenes

- Keys: `HomeKey`, `RoomKey(roomId: RoomId)` (glossary: `<Screen>Key`, `@Serializable`, `NavKey`), plus whatever the
  details sheet and the other screens decide. The room entry carries its id in metadata
  (`entry<RoomKey>(metadata = { key -> metadata { put(RoomIdKey, key.roomId) } })`, Navigation 3 `EntryProvider.kt`,
  `NavMetadata.kt`).
- `NavDisplay(backStack, onBack, sceneStrategies = listOf(roomOverlayStrategy, …), entryProvider)` (the non-deprecated
  overload in 1.2.2 `NavDisplay.kt`).
- `RoomOverlayStrategy : SceneStrategy<NavKey>`. When the last entry is a room and there is something below it, it
  returns `RoomOverlay`:
  - `RoomOverlay : OverlayScene<NavKey>` with `key = roomEntry.contentKey`, `entries = [room]`, and
    `overlaidEntries = previousEntries = everything below`.
  - Its `content` composes the room entry inside the transition. Its `suspend fun onRemove()` waits until `p` has reached
    0.
  - `equals`/`hashCode` cover the entries, as the custom-layouts guide requires.
- Under the overlay, `SceneState` computes the scene for the remaining entries with the other strategies. That is Home's
  ordinary single-pane scene, or the All rooms scene when the room was opened from there. NavDisplay draws overlay scenes
  "above the AnimatedContent" (`NavDisplay.kt`), so Home is never animated by NavDisplay and never leaves composition.
- **Back.** With an overlay on top, `SceneState.currentScene` is the scene underneath. Its `previousEntries` are empty,
  so NavDisplay's own back handler is disabled (`isBackEnabled = currentScene.previousEntries.isNotEmpty()`). The overlay
  registers its own `NavigationBackHandler` (navigationevent-compose). On completion it starts the close and calls
  `SceneStrategyScope.onBack`, which Navigation 3 documents for exactly this ("if the UI present in your Scene allows users
  to go back via a custom gesture", `SceneStrategy.kt`). NavDisplay then pops `RoomKey` and runs `onRemove()`. The room
  stays composed until the reverse is done, and its ViewModel and saved state survive until then: decorators' `onPop` runs
  only once the content "has left composition" (`NavEntryDecorator.kt`).
- **Opening** pushes `RoomKey`. If the top is another `RoomKey`, it is replaced, because there is only ever one room level.
- **Details sheet.** A sheet over a room is a further overlay whose `overlaidEntries` are `[…, Room]`. The strategies
  compute the room overlay beneath it again, which stays at `p = 1`. Its back handler is composed after the room's and
  wins ("the one that is composed *last* among all enabled handlers will be invoked", navigationevent-compose
  `NavigationEventHandler.kt`). There is no third level.
- **Restoration.** After process death or recreation, a back stack `[Home, Room]` composes the room overlay at `p = 1`.
  A flag in `RoomTransitions` is true until the host's first frame, and states created before then start open. The card's
  geometry is measured by Home in the same first layout, so the first back gesture already has its target.
- Navigation 3's `Scene` types stay in the one navigation file (glossary §3, "Navigation 3 keys"). `RoomOverlayStrategy`
  and `RoomOverlay` are private there, so "scene" keeps meaning the card type everywhere else.

### 2.2 Why an overlay and not NavDisplay's own scene animation with shared elements

The documented route is to wrap NavDisplay in `SharedTransitionLayout` and use `LocalNavAnimatedContentScope`
(developer.android.com, "shared elements … Navigation 3"). It is a good fit for list-to-detail. For this brief it loses on
four counts:

1. **Home leaves composition** once the forward animation ends: AnimatedContent keeps only the target scene. Every back
   gesture then recomposes Home, header, favourites, weather, the room row and its images, in the gesture's first frame.
   That is the most expensive frame of the whole interaction, and it lands exactly where the brief says "drops no frames".
2. **The motion this brief asks for is outside what shared elements do on their own.** Per the guide's "Current
   limitations", "ContentScale is not animated by default. It snaps to the set end ContentScale" and "There is no built-in
   support for automatic animation between shapes". A card-crop to screen-crop image inside a rounded-to-square shape is
   both.
3. **Shared bounds either remeasure the room's content every frame or scale it.** `RemeasureToBounds` does the first;
   `scaleToBounds`/`skipToLookaheadSize` "uses a scale factor" for the second (same guide). Scaled controls read as a
   zoom, and the glossary bans that word for this concept for a reason.
4. **Release ignores the finger.** After a completed predictive back, NavDisplay animates the rest with
   `animate(…, animationSpec = tween(remainingDuration))` (`NavDisplay.kt`): a fixed tween from where the finger let go,
   with no velocity handoff.

## 3. The mechanism

### 3.1 Types and files

All in `:app`. Names follow the glossary; nothing here is a design value, those come as tokens from `:design` (§3.9).

```kotlin
// room/RoomTransition.kt
@Stable class RoomTransitions(scope: CoroutineScope)          // one per NavDisplay, provided by LocalRoomTransitions
    fun geometry(roomId: RoomId): RoomCardGeometry            // written by the room card, read by the transition
    fun open(roomId: RoomId)                                  // called by the room card's tap before the push
    fun progressOf(roomId: RoomId): Float                     // read by the card's layer to hide itself
    val coversScreen: Boolean                                 // some room at p == 1: Home not drawn, hidden
@Stable class RoomCardGeometry { var card: Rect; var name: Rect; var nameLayout: TextLayoutResult? }   // root coordinates
@Stable class RoomTransitionState                            // one per room on screen
    val progress: Float; val isOpen: Boolean
    fun open(); fun close()                                   // springs, with the stored release velocity
    suspend fun awaitClosed()                                 // returns when !isOpen && p == 0 && at rest
    fun onGestureStarted(); fun onGestureProgressed(progress: Float, frameTimeMillis: Long)
    fun onGestureCancelled(); fun onGestureCompleted()
// Home side
fun Modifier.roomCard(roomId, transitions): Modifier          // reports bounds, alpha 0 while p > 0
fun Modifier.roomCardName(roomId, transitions): Modifier      // reports the name's bounds and layout
fun Modifier.coveredByRoom(transitions): Modifier             // Home root: alpha 0 and no focus while covered
// Room side, used by RoomScreen
fun Modifier.roomScrim(state)            fun Modifier.roomOutline(state, geometry)   fun Modifier.roomOutlineInput(...)
fun Modifier.roomBackdropImage(state, geometry, imageSize)   fun Modifier.roomBackdropSoftness(state)
fun Modifier.roomCardForeground(state, geometry)             fun Modifier.roomName(state, geometry)
fun Modifier.roomContent(state)
// Navigation.kt (root package): RoomKey, RoomIdKey, private RoomOverlayStrategy, private RoomOverlay
```

Glossary rows this option would add first, if chosen:
- **progress** (`progress`): how far a room is between its card (0) and the room (1).
- **outline** (`roomOutline`): the rounded rectangle the room is drawn in while it transitions. It is distinct from
  Compose's `Outline` only as an API name.
- **card foreground**: what a room card shows besides its backdrop and name.

"Scrim" is already one of the brief's token kinds. Nothing is named "tone", because "tone" is the palette algorithm's
lightness step.

### 3.2 The progress and its sources

- `Animatable(initial, visibilityThreshold = 0.001f)`. The threshold matters. With Compose's default of 0.01 for floats,
  the spring would stop 1 % short and snap: about 9 px on the card's top edge on a large phone (`spring.txt`). With
  0.001 the snap is under 1 px.
- **Open:** `animateTo(1f, spring(dampingRatio = 1f, stiffness = 380f, visibilityThreshold = 0.001f))`. It is critically
  damped, so `p` never leaves [0, 1] and every channel stays inside its range without clamping.
- **Close:** the same spring to 0, with `initialVelocity` = the gesture's release velocity, clamped to [−8, 0] per second.
  A critically damped spring from `p0` only undershoots 0 if `v0 < −√k·p0` (−11.7/s at `p0` = 0.6), so the clamp keeps
  the reverse clean (`spring.txt`).
- **Back gesture:** the overlay's handler state (`NavigationEventState.transitionState`) is collected with `snapshotFlow`
  in a `LaunchedEffect`, outside composition.
  - Start: `stop()`.
  - Each event: `snapTo(1 − progress)`, and feed `VelocityTracker1D(isDataDifferential = false)` with `frameTimeMillis`
    (API 36+) or the uptime clock.
  - Cancel: `open()`.
  - Complete: compute the velocity, `close()`, then `onBack()`. The close starts inside the callback, not in
    `onRemove()`; the prototype measured that this saves two frames (§6.3).
  - The system already shapes the progress ("linearly interpolated … smooth clamped to 1 when the distance exceeds a
    system-wide threshold", `BackEvent.getProgress()`). So the finger moves the room the whole way: at the system's
    threshold distance, the room is back in its card.
  - After a cancel, the system "keeps getting invoked until the progress value animates back to 0", so the room returns
    with the system's own curve and the final `open()` only removes the residue.
- **Platform levels:**
  - API 34+: progress events (`OnBackAnimationCallback`).
  - API 33: completion only (`OnBackInvokedInput.android.kt`: `if (SDK_INT == 33) OnBackInvokedCallback {
    dispatchOnBackCompleted() }`).
  - API 29–32: `onBackPressed` through activity's direct input.
  - Below 34 the reverse is therefore an animation, not under the finger. Nothing better exists there.
  - targetSdk 37: predictive back is on by default (Android 16 behaviour changes), with no manifest flag needed.
- **Reopen:** a tap inside the shrinking outline calls `open()` and pushes `RoomKey` again. NavDisplay finds the overlay's
  key in the back stack again, so the `LaunchedEffect` running `onRemove()` leaves composition and is cancelled.
  `awaitClosed()` never returned, because it waits for `!isOpen && p == 0`, so the overlay is never removed in between.
  The spring turns from the current `p` with the current velocity.
- **Another room during a close:** the room cards outside the shrinking outline are live. A tap pushes the other `RoomKey`
  in place of nothing (the first is already popped). The new overlay sits above the closing one: its root carries
  `zIndex(2)` while open and the closing one `zIndex(1)`. Overlay roots are direct children of the box around NavDisplay,
  so `zIndex` orders them. The old room keeps shrinking into its card beneath.

### 3.3 Where the card is

- The room card wears `Modifier.roomCard(roomId)`: `onGloballyPositioned { geometry.card = Rect(positionInRoot(),
  size) }`, then `graphicsLayer { alpha = if (progressOf(roomId) > 0f) 0f else 1f }`.
- `positionInRoot` + `size` is used, not `boundsInRoot()`. The latter is clipped to the ancestors, and the next room card
  is only partly on screen ("with the next one showing"). The prototype grows a room from such a partly visible card
  (`renders/d-switch-f04.png`).
- The name reports its bounds and its `TextLayoutResult` the same way.
- The writes happen only when the card moves. The transition reads them in layer blocks, so a card that moves while its
  room closes (the user scrolls the row) is followed live.
- **Keep the card in view on return.** When the room covers the screen (`p == 1`), Home's room row calls
  `LazyListState.requestScrollToItem(index)` so the card sits at the row's leading snap position. Home is invisible at
  that moment, so the user never sees it move, and the reverse always lands on a whole card. Not prototyped.
- **The row must not reorder under an open room.** Self-setup orders rooms "by floor, then use". The layout owner must
  apply a reorder only while no room is open or closing. This is an interface requirement on `:layout`/Home, recorded in
  §7.
- **No card to grow from** (a room opened from a status line part, or a card that was never composed): the outline starts
  as the screen inset by 4 % and fades in with `p`; the name and the card foreground do not travel. Coded in the
  prototype, not rendered.
- **All rooms:** its cells wear the same modifiers. Under `[Home, AllRooms, Room]` the scene beneath the overlay is All
  rooms, so the grid cell is the target.

### 3.4 What moves, part by part

All reads of `p` and of the geometry happen in `graphicsLayer` blocks unless noted. "Layer" means only RenderNode
properties change: no composition, no measure, no re-recording of draw commands.

| Part (modifier) | Channel | Function of `p` | Phase |
|---|---|---|---|
| Scrim over Home (`roomScrim`, a full-screen box in the room palette's scrim role, outside the outline) | alpha | `scrimAlpha · p`, `scrimAlpha` = 0.32 | layer, `ModulateAlpha` |
| Outline (`roomOutline` on the box holding everything else) | `clip = true`, `shape` | `Outline.Rounded(RoundRect(lerp(card, screen, p), lerp(cardRadius, 0, p)))` | layer (outline) |
| Backdrop image (`roomBackdropImage`) | scale, translation, origin top-left | `k = lerp(sCard, sRoom, p) / sRoom`, translation = `lerp(oCard, oRoom, p) − k·oRoom`; `s` and `o` are the crop scale and origin of the same bitmap in the card and on the screen | layer |
| Soft layer of the backdrop (`roomBackdropSoftness`) | alpha | `smoothstep(0.3, 1, p)` | layer, `ModulateAlpha` |
| Card foreground copy (`roomCardForeground`: switch, lights-on count, temperature, legibility gradient) | translation to the card, alpha | `1 − smoothstep(0, 0.2, p)` | layer; measured at the card's size, re-measured only if that changes |
| Name (`roomName`, on the header's own name text) | translation, uniform scale | `r = lerp(cardName, headerName, p)`, `scale = r.height / headerName.height` | layer |
| Name colour | `BasicText(color = ColorProducer)` | `lerp(cardNameColour, headerNameColour, p)` (Compose `lerp` works in Oklab) | draw, one text |
| Room controls and groups (`roomContent`) | alpha, input gate | `smoothstep(0.25, 0.75, p)`; takes input from alpha ≥ 0.5 | layer, `Auto` (see §3.8) |
| Home root (`coveredByRoom`) | alpha | 0 while any room is at `p == 1`, else 1 | layer |
| Status bar icons | `WindowInsetsControllerCompat.isAppearanceLightStatusBars` | flips once when the outline's top edge crosses the status bar inset | `snapshotFlow` in an effect, one call per crossing |

How the image moves:
- It is the brief's "its image becomes the backdrop" taken literally: one picture, moved and scaled as a body. The
  outline grows around it.
- Both ends are exact. At `p = 0` it is the card's `ContentScale.Crop` placement; at `p = 1` the room's. Linear
  interpolation of the image rect's edges keeps it covering the outline at every `p`, because containment holds at both
  ends and the edge inequalities are linear in `p`.
- **The room draws the whole picture at room scale, unclipped** (a draw modifier, `drawImage(bitmap, dstOffset,
  dstSize)` with an offset that may be negative). An `Image(contentScale = Crop)` clips to its node. The card shows a
  wider crop of a portrait photo than a phone screen does, so the scaled-down layer would not cover the card. The
  prototype's first renders showed exactly that gap (§6.3).
- Compose layers do not clip to bounds unless asked (`renderNode.setClipToBounds(false)`, `GraphicsLayerV23.android.kt`).
  Only the outline clips.
- **The generated backdrop** is drawn in the same room-space coordinates and goes through the same transform. The card
  therefore shows the room's backdrop scaled and cropped, which is what "becomes the backdrop" means. This is a
  constraint on the backdrop decision: the card's view of a backdrop is the room's view under this transform. Both the
  card and the room call the one placement function.
- **Softness is a prepared second bitmap, not blur per frame.** `Modifier.blur` "is only supported on Android 12 and
  above" (`Blur.kt`), and minSdk is 29.
  - The backdrop decision supplies a soft bitmap: downscaled and blurred off the main thread when the room card is first
    shown.
  - Its alpha mask (sharp at the top of the room, soft below) is baked in at the room's crop.
  - It is drawn with the same transform and faded in with `p`. "Blur must not cost frame rate" holds: no blur work
    exists in any frame.

How the name travels:
- **Same lines on both ends** (the usual case): the header's own text is drawn translated and scaled from the card's name
  rect to its own. The card's name is hidden with the card.
- **Different lines** (a long name that wraps or ellipsizes differently at the card width and the header width, or at
  200 % font size): two texts travel along the same rect path. The card-style copy fades out over `p` 0.1–0.5 and the
  header text fades in over the same span. Not prototyped.
- **Header scrolled away:** if the room was scrolled so the header is off screen when the gesture starts, the name does
  not travel. It fades in at the card with the card foreground.

### 3.5 The palette shift

The brief: "the palette shifts in the same movement".

- The room's subtree is provided the room's `Palette` and Home's subtree Home's. Neither `CompositionLocal` ever changes
  during the transition.
- The shift is the sum of channels driven by the same `p`:
  - the scrim over Home in the room palette's scrim role;
  - the backdrop's soft layer in the room's colours;
  - the name's colour;
  - the room's own surfaces and text, already in the room palette as they fade in;
  - the status bar icons.
- Home's colours visibly pull toward the room's while the outline grows over them, and the reverse pulls them back.
- Why not interpolate a `Palette` and provide it: providing a new value per frame recomposes every reader. With
  `staticCompositionLocalOf` it recomposes the whole subtree. The prototype hit this by accident and measured it: one
  re-created `CompositionLocal` value at the release frame recomposed the room and all eight visible cards (§6.3).
- **Rule for the implementation: no `CompositionLocal` value changes during a room transition.**
- **Contrast:** the contrast guarantee holds at both ends, because the card's name colour and the header's name colour are
  each computed against their own rendered backdrop. In between, the name's colour is a lerp between two guaranteed
  colours over a moving background, and is not guaranteed. This is accepted for at most about 350 ms of motion (§8).

### 3.6 Input: never blocking

- **Outside the outline, Home is live in both directions.** The outline's `clip = true` limits hit testing to the outline
  (`isInLayer()` returns `isInOutline(…)` when the layer clips). The scrim has no pointer input. So a touch outside the
  growing or shrinking room reaches Home: the row scrolls, another card opens.
- **Inside the outline, every touch belongs to the room**, so nothing falls through to an invisible Home (`roomOutlineInput`
  is a pointer sink placed inside the clip):
  - While opening, until the content's alpha reaches 0.5 (`p ≈ 0.5`, about 117 ms after the tap), touches inside the
    outline are swallowed. The content is not visible yet, and a control must not fire unseen.
  - From then on, the room's controls and the list's scroll work during the rest of the motion.
  - While closing, a tap inside the outline reopens the room (§3.2).
  - The sink handles the whole gesture in the `Initial` pass and does not use `waitForUpOrCancellation`. That function
    reports a cancel when a child consumed the event, which is how the prototype's first reopen failed (§6.3).
- **Back is always live**, at any `p`, in both directions.
- **During the rest:** Home is hidden (`p == 1`, alpha 0), so its nodes are transparent and out of accessibility
  (`SemanticsNode.isTransparent` walks the ancestors' layer alpha). Its root also gets `focusProperties { onEnter = {
  if (transitions.coversScreen) cancelFocusChange() } }`, so keyboard focus cannot enter it. The lambda reads state when
  it runs, so nothing recomposes. The room's root sets `semantics { paneTitle = name }` so TalkBack announces the room.

### 3.7 "Remove animations"

- The accessibility toggle writes 0 to `ANIMATOR_DURATION_SCALE` (AOSP `DisableAnimationsPreferenceController`).
  Compose's `MotionDurationScale` follows that setting, and 0 makes motion "finish in the next frame callback".
- Opening and closing therefore become cuts with no code of ours. The prototype's run with a scale of 0 shows `p` going
  from 0 to 1 in the first frame after the tap, and closing to 0 in the release frame (`timeline-animations-removed.txt`).
- The gesture is the one thing Compose would still move. `RoomTransitionState` reads `MotionDurationScale` from its
  coroutine context and ignores progress events when the scale is 0: nothing moves under the finger, and release cuts to
  Home. The rationale is that someone who removed animations does not want the screen shrinking under their thumb.
- The status bar flip still happens: it is a state, not motion.

### 3.8 Why no frame drops, and how that is proven

Work per animated frame:
- `p` advances.
- About ten RenderNode property sets: outline, three transforms, five alphas.
- One text draw for the name's colour.
- Nothing else: no composition, no measure, no blur, no decoding.

The prototype counted it directly over open, gesture, release, cancel, reopen and switch (§6.1).

The frames that remain at risk, and what covers each:

1. **The room's first frame.**
   - The room composes once, in the first visible frame (`p ≈ 0.04`). In the prototype that is one `RoomScreen`, eight
     visible cards and one measure pass; a real room is heavier.
   - Covered by: a baseline profile path "open a room, back" generated in the emulator run, beside the startup profile
     (`includeInStartupProfile = false` for this path). Baseline profiles "avoid interpretation and JIT", about 30 %
     faster from the first run (baseline profiles overview).
   - Covered by: the room's `RoomUiState` derived synchronously from the Home already in memory. No I/O, nothing
     suspends before the first frame.
   - Covered by: both backdrop bitmaps prepared when the room card is first shown.
   - **Contingency, not prototyped:** if the emulator run shows that frame over budget, the overlay composes the room's
     content in a `SubcomposeLayout` slot with `createPausedPrecomposition`. That spreads its composition over the frames
     up to `p ≈ 0.25`, where the content is invisible anyway. It is the same API lazy lists use for prefetch, called
     unconditionally in `LazyLayoutPrefetchState.kt` 1.13.0.
2. **Alpha on layers with overlapping content.**
   - Under `CompositingStrategy.Auto`, alpha < 1 "creates a compositing layer automatically", an offscreen buffer
     (`GraphicsLayerModifier.kt`).
   - Single-shape layers (scrim, soft layer) and the short card-foreground fade use `ModulateAlpha` ("avoids usage of an
     offscreen buffer").
   - The room's content keeps `Auto` for a correct fade: one full-screen offscreen pass for about five frames (alpha
     0.15–0.99, frames 4–8). If the frame statistics show GPU-bound frames there, it switches to `ModulateAlpha` and
     accepts that card text blends with its card at half alpha.
3. **Overdraw.**
   - Mid-transition: Home, scrim, picture, soft layer and the room's content, about four full-screen layers of fill.
   - At rest, Home's layer alpha is 0. HWUI's `RenderNode::nothingToDraw()` skips a node with "`getAlpha() <= 0`"
     (AOSP `RenderNode.h`), so the open room costs one screen of fill, not two.
4. **The frame after a back-stack change** does recomposition work in NavDisplay: scene computation and overlay
   bookkeeping. It is measured, not assumed.

**Proof on a device:** `RoomTransitionScenario` in `:emulator-run`, functions `tidy` and `grown`, using `FrameTimingMetric`
in the existing `ScenarioRule` (five iterations, then a recording). The path:
- Tap the first room card and wait for the room's pane title.
- Swipe back from the left edge with `UiDevice.swipe` (the emulator image's navigation mode must be gestures; to be
  checked when the scenario is written).
- Open the second, partly visible card and `pressBack()`.

The pass criterion is the one the brief names: no frame with `frameOverrunMs > 0` in either function (FrameTimingMetric,
"Positive numbers indicate a dropped frame").

Two honest caveats:
- The run uses swiftshader on a shared runner, which is slower than any phone (`decisions/device-run.md`). A full-screen
  image transition may drop frames there that a phone would not. If it does, the numbers are reported as they are, and
  the phone check goes into the handover.
- The 120 Hz case (8.3 ms budget) is only covered on a real phone.

### 3.9 Tokens

For `:design`, named per the glossary's token kinds (duration, easing or spring, scrim):

| Token | Starting value |
|---|---|
| room transition spring | stiffness 380, damping ratio 1.0 |
| room transition visibility threshold | 0.001 |
| room scrim alpha | 0.32 |
| card foreground fade-out | `p` 0–0.2 |
| room content fade-in | `p` 0.25–0.75 |
| backdrop softness fade-in | `p` 0.3–1 |
| name crossfade | `p` 0.1–0.5 |
| release velocity limit | 8 per second |
| fallback inset | 4 % |

The specification's critique rounds tune them. One known tuning point from the renders: while closing, the travelling
name crosses the room's first cards while they are still about 60 % opaque (`renders/c-closing-before-reopen.png`).
Moving the content fade to `p` 0.4–0.85 removes that, at the cost of taking input about 30 ms later.

### 3.10 Edit mode and haptics

- A long press on a room card opens edit mode and never starts the transition. The card's tap is `onClick` and the long
  press is `onLongClick` of the same `combinedClickable`.
- The transition gives no haptic of its own. The brief ties haptics to switching, and the system's back gesture has its
  own.

## 4. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "The room card grows into the room" | The outline grows from the card's measured bounds (unclipped, partly visible cards included) to the screen, in one movement driven by one `p` |
| "its image becomes the backdrop" | One rigid picture from the card's crop to the screen's crop. Its soft lower part fades in from a prepared bitmap. Both ends pixel-exact; the handoff frames are pixel-identical to Home (§6.2) |
| "the name travels" | The header's own name text is drawn along the rect path from the card's name, scaled, with a crossfade when line breaks differ |
| "the palette shifts in the same movement" | Scrim over Home, backdrop softness, name colour and status bar, all on the same `p`, with no CompositionLocal change |
| "the back gesture reverses it under the finger" | `p = 1 − progress` on API 34+, release velocity into the spring, cancel follows the system's return. Below 34 it is a played reverse (no progress events exist there) |
| "Interruptible" | Gesture during opening; tap on the shrinking room to reopen; another room during a close; cancel mid-gesture. All continue from the current `p` and velocity (prototype §6.1) |
| "never blocking input" | Outside the outline Home is live both ways; back is always live; the room's controls work from `p ≈ 0.5` (about 117 ms after the tap). The one swallow is inside the outline during those first frames, while nothing in it is visible |
| "Everything else is restrained … decoration does not move" | The room's controls and groups do not move or scale. They fade in where they stay, so only the card, its picture and its name move |
| ""Remove animations" is respected." | Animator scale 0 turns open and close into cuts through Compose's `MotionDurationScale`; gesture progress is ignored |
| "Room opens from its card as a full-screen view: name and room controls (lights, brightness) on top, then its cards in calm groups." | At `p = 1` the transition modifiers are identity: the room is exactly `RoomScreen` |
| "Details are a sheet over the room. There is no third level." | The sheet is a further overlay above the room overlay; opening a room replaces any room on top; never two room levels |
| "rooms as large cards sliding sideways with the next one showing" | Grows from and returns to the true bounds of a partly visible card. On return the row is scrolled, invisibly, so the card is whole |
| "Scrolling and the room transition drop no frames, proven with numbers from a device." | Zero composition and measure per animated frame (counted). `RoomTransitionScenario` with `FrameTimingMetric` on tidy and grown; baseline profile path; contingencies named (§3.8) |
| "Navigation 3" | Back stack, keys, saved state, ViewModels, back dispatch and pop are Navigation 3's; the room is its `OverlayScene` |
| "minSdk 29" | No RenderEffect or blur per frame; under the finger on 34+, played on 29–33 |

## 5. Cost

- **Code:**
  - About 330 lines for `room/RoomTransition.kt`: state, registry, modifiers and input. The prototype's version is about
    300 without its counters.
  - About 90 lines in `Navigation.kt` for the strategy, the overlay and its back handler.
  - About 60 for the name crossfade and the scrolled-header rule.
  - About 60 for the status bar, focus and the keep-in-view scroll.
  - About 15 tokens.
  - In `:emulator-run`: about 80 lines for the scenario and about 20 for the profile path.
  - Together, roughly 600–700 lines of product code. No dependency beyond what the stack already has: Navigation 3,
    navigationevent through it, Compose foundation.
- **Complexity:** one small state machine (opening, open, dragging, closing) with one number, and nine modifiers that
  each compute one channel. The cost is not size but coupling to three behaviours of Navigation 3 1.2.2 that are
  implementation, not documented contract (§7, risk 1).
- **Work:** about two days for an engineer with the specification in hand, plus a day of tuning against renders and the
  first emulator numbers.
- **Constraints on other decisions:**
  - The backdrop decision supplies a soft bitmap with its mask baked in, and one placement function shared by card and
    room.
  - The layout owner does not reorder the room row under an open room.
  - The details-sheet decision makes the sheet a further overlay, or a window with its own back.
  - Feature code never provides a changing `CompositionLocal` above `RoomScreen`.

## 6. Evidence

### 6.1 Prototype

`prototype/`: a throwaway Android project. It is the mechanism of §3 with stand-in visuals: three room cards in a row,
each with a generated picture, and a room with a header and twelve cards. It runs under Robolectric with native graphics
(SDK 37, 411×914 dp at 3×), driven frame by frame (`mainClock.autoAdvance = false`). Gestures are driven through
`OnBackPressedDispatcher.dispatchOnBackStarted/Progressed/Cancelled` and `onBackPressed`, which feed the same
`NavigationEventDispatcher` as the platform. Counters count compositions of Home, `RoomScreen` and each room card,
measure passes of Home's and the room's roots, and fresh compositions of the room. Built under the shared Gradle lock in
`/tmp/zuhause/room-transition-3/proto`. Results in `timeline.txt`:

| Path | Result |
|---|---|
| Open (35 frames) | The frame after the tap shows Home unchanged at `p` = 0 (NavDisplay adds the overlay in a `LaunchedEffect`). The room composes once, in the next frame, the first visible one, at `p` = 0.04 (1 `RoomScreen`, 8 cards, 1 measure). Every later frame: 0 compositions, 0 measures of Home or room. Home: 0 compositions throughout |
| Gesture 0.05 → 0.5 | `p` = 0.950, 0.900, 0.800, 0.700, 0.600, 0.500: exactly `1 − progress`; 0 compositions, 0 measures |
| Release | The close starts the next frame (0.500 → 0.480) and reaches 0 after 28 frames; 0 compositions; NavDisplay keeps the overlay until `onRemove()` returns |
| Cancel at 0.3 | Follows the system's returning progress (0.8, 0.9, 1.0), settles open; 0 compositions |
| Back press, then tap on the shrinking room at `p` = 0.538 | `p` 0.482 → 0.488 → … → 1.000: carries its velocity one frame, turns, grows back. `onRemove()` cancelled, overlay kept, stack top `RoomKey(kitchen)`; 0 compositions |
| Tap the living room's visible part while the kitchen closes | The living room grows from its partly off-screen card above the shrinking kitchen; both move each frame; only the living room's first composition |
| Animator scale 0 | Open: `p` 0 → 1 in the first frame. Gesture: `p` stays 1. Release: `p` 1 → 0 in that frame |

### 6.2 Renders and handoff

`renders/` holds the frames listed in the timelines. `handoff-diff.txt` (RGB pixel diff):
- Home before opening, the first frame after the tap, and Home after a full close are identical: 0 differing pixels. The
  card is handed back with no residue.
- The room after a reopen is identical to the settled room.

The open frames show the outline, the rigid picture, the travelling name, the fading card foreground and the scrim.

### 6.3 Defects the prototype found (now design rules)

1. The room drew its picture with `Image(contentScale = Crop)`, which clips to the screen crop. Scaled down, it left a
   gap at the card's sides in the first frames. Rule: draw the whole picture at room scale, unclipped (§3.4).
2. A `CompositionLocal` value rebuilt when `isOpen` flipped recomposed the room and all its cards at the release frame.
   Rule: the transition's local is remembered once per room; no `CompositionLocal` changes during a transition (§3.5).
3. Starting the close in `onRemove()` cost two frames of stillness after release. Rule: start it in the back callback
   (§3.2).
4. A reopen tap using `waitForUpOrCancellation` was cancelled by the content's own gate. Rule: the outline's sink owns
   the gesture in the `Initial` pass (§3.6).
5. The "rooms already on the back stack start open" flag cleared too late: the first room opened at `p = 1`. Rule: clear
   it at the host's first frame.

### 6.4 Simulation

`simulation/spring.py` uses the closed form of Compose's spring at 60 Hz:
- Thresholds: 0.01 vs 0.001, with the final snap in pixels.
- Stiffness 300/380/500 and damping 1.0/0.9.
- Per-frame values of every channel.
- Release velocities with the undershoot bound.

### 6.5 Sources

`sources.txt` lists every source with the lines relied on: the Navigation 3, navigationevent, Compose and activity
sources at the project's versions; the developer.android.com pages on Navigation 3 animations and custom scenes,
predictive back, the Android 16 behaviour changes, `BackEvent`, shared elements, Compose performance, `FrameTimingMetric`
and baseline profiles; and AOSP Settings and HWUI.

## 7. How it fails, and the risks

1. **Navigation 3 changes how overlays are emitted.**
   - The `OverlayScene` KDoc says its content is "expected" to be in separate windows. This option renders in-window and
     relies on three things true in 1.2.2:
     - NavDisplay emits overlay content inline after its AnimatedContent, so `zIndex` and the `Box` around NavDisplay
       order it.
     - Re-adding a removing overlay's key cancels its `onRemove()`.
     - Overlays are added one frame after the back-stack change.
   - If a version changes the first, the room could draw beneath Home or in a separate window. If it changes the second,
     a reopen during a close would flash. Navigation 3 versions are pinned, so this shows up when the version is bumped,
     by eye and in the emulator scenario.
   - Plan B, about 40 more lines: keep `RoomKey` on the back stack until the close ends, and pop at `p == 0`. The UI then
     never depends on `onRemove()`, at the price of a back stack that lags the screen by up to ~480 ms. Our handler
     swallows a second back press during that time.
2. **The first frame of a heavy room drops** on a slow phone. Covered by the baseline profile path and synchronous UI
   state. The paused-precomposition contingency exists but is unproven (§3.8). If both fail, the failure is one late
   frame at `p ≈ 0.04`, the least visible frame of the motion.
3. **The row reorders, or the card is gone, while the room is open** (layout change, room hidden in edit mode, room
   removed in Home Assistant). The reverse then targets the card's new place (geometry is live), or, with no card, uses
   the fallback fade (§3.3). Nothing crashes. The worst case is a return that ends in a fade instead of a card.
4. **Accessibility relies on layer alpha** for hiding Home: the ancestor-alpha rule in `SemanticsNode.isTransparent`
   (ui 1.13.0). If TalkBack still reaches Home in the acceptance pass (brief §11.9), the fix is `clearAndSetSemantics {}`
   on Home's root while covered. That is one recomposition of one modifier at rest, not per frame.
5. **Text in motion.**
   - The name's colour in between is not contrast-guaranteed (§3.5).
   - A scaled text layer is rasterised at its drawn size by the renderer, so it is sharp, but it is not
     pixel-identical to the card's text in the first frame. The card's own text is hidden from `p > 0`, so this cannot
     be seen.
   - The different-lines crossfade is the least proven part (not prototyped).
6. **Two rooms on screen** (the switch case) briefly double the content in memory and in overdraw. It only happens on a
   tap during a close, and lasts under half a second.
7. **Swiftshader numbers** may fail the no-drop criterion for reasons a phone would not have. That would leave the
   brief's proof to "check on a real phone" (§3.8).
8. **Robolectric is not a GPU.** The prototype proves the work per frame (composition, measure, layer updates) and the
   behaviour, not the renderer's time. That is what the emulator scenario is for.

## 8. Weaknesses, plainly

- It is the most code of any transition approach. It replaces Navigation 3's scene animation for this one destination
  with an overlay that the library documents for windows.
- It keeps Home composed (STARTED, collecting state) while any room is open. That is the reason the reverse is free, but
  it costs memory and Home's recompositions on state changes while hidden.
- Below API 34 the reverse is an animation, not under the finger. That is true of every option, because the platform
  sends no progress there.
- About 117 ms of swallowed touches inside the growing outline is a deliberate exception to "never blocking input". The
  alternative is controls that fire while invisible.
- The palette shift is a composition of channels, not a literal interpolation of every colour role. If the
  specification wants Home's own surfaces (not a scrim over them) to retint, that needs a per-frame colour read in Home's
  draw code. That is possible through `ColorProducer`/draw-phase reads, but more code, and Home is not this decision's
  to change.
- The spring values, fade windows and scrim alpha are reasoned starting values. They have been checked on renders but
  not felt on a phone.
