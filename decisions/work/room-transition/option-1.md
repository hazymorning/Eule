# Option 1: The room transition as Navigation 3's own transition, with shared bounds that the back gesture seeks

Decision: **Room transition**. Proposer 1 of 3. Angle: the conventional, proven approach that mature Android apps and the Android team recommend today. Seed: Navigation 3 destinations with `SharedTransitionLayout` shared elements and bounds, and predictive back seeking through the navigation transition.
Written 2026-11-30. Evidence: `evidence/room-transition/option-1/`. It holds a runnable prototype (Navigation 3 1.2.2, Compose 1.13.0, rendered with Robolectric), per-frame logs of 9 scenarios, contact sheets of the renders, and `sources.txt` with every source line relied on.

## In one paragraph

Home and Room are two Navigation 3 destinations, and nothing else animates them. `NavDisplay` already runs every destination change through one `SeekableTransitionState`, and on Android 14+ it seeks that state with the back gesture's progress. This option hangs the room transition on that one transition. One `SharedTransitionLayout` wraps `NavDisplay`, as in the official Navigation 3 sample. The room card and the room share three keyed parts:
- **Container**: `sharedBounds`, `scaleToBounds`. It carries the card face out and the room's content in.
- **Backdrop**: `sharedElement`, the sharp image, remeasured to the moving bounds.
- **Name**: `sharedBounds`, drawn once and scaled.

Because all three are children of the navigation transition, they grow on a tap, follow the finger on a back gesture, settle or return on release, and retarget when interrupted, with no animation code of our own. The palette shift is one more child of the same transition: a 0→1 progress value that is read only in the draw phase. "Remove animations" (animator duration scale 0) turns the whole thing into a cut.

The prototype confirmed the mechanism. It also found five traps that the textbook version falls into, each with a measured fix. Taps fell through to invisible room content. A popped room came back as a ghost. Springs ran ahead of the finger. The name cross-fade doubled its glyphs. Gesture events recomposed the room on every event. All five fixes are part of this proposal (§2.7, §2.8, §2.3).

## 1. What the user sees

Measured on the prototype at 16 ms per frame, phone 411 × 891 dp, room card 320 × 400 dp (`logs/open.log`, `logs/pop.log`, `renders/open.png`, `renders/pop.png`).

| Moment | What happens |
|---|---|
| Tap on a room card | +32 ms: the room is composed and sits exactly on the card (same image, same name, same corners). Motion starts at +64 ms. The image grows to fill the screen and becomes the room's backdrop. The name travels from the card's lower left to the room header and grows. The card's small labels fade out in the first 90 ms. The room's soft, toned backdrop, room light and groups fade in from +90 ms, in the room's palette, which is reached in the same movement. Corners go from the card radius to 0 as the height grows. Home stays still underneath and is covered, never moved. 50 % of the growth at +144 ms, 90 % at +256 ms, 99 % at +400 ms. |
| Back (button, or gesture on API 29–33) | The same in reverse, with motion from +80 ms: room content fades out first, then image and name shrink back into the card, whose labels fade in. 50 % at +160 ms, 90 % at +272 ms. |
| Back gesture (API 34+) | The room shrinks toward its card in exact proportion to the finger. At gesture progress *p* it has covered *p* of the way (measured 0.252 at *p* = 0.25 and 0.950 at *p* = 0.95, `logs/gesture-linear.log`). Home is visible around it. Lifting the finger past the system threshold finishes the shrink; cancelling grows the room back (`renders/gesture-linear-vs-spring.png`, `renders/cancel-complete-removed.png`). |
| Back during the open | The growth reverses from where it is, with no jump (`logs/interrupt.log`). |
| Tap on another room card while a room is still shrinking | The new room grows from its card, the peeking next card included (`renders/retarget-ghost-vs-fixed.png`, lower row). |
| Taps during the movement | Taps on visible room controls work while the room is still growing (room light at +128 ms). Taps on Home outside the growing room reach Home (`logs/taps.log`). |
| "Remove animations" on | The room replaces Home in the next frame. The back gesture moves nothing, and on release Home is back in the next frame (`logs/removed.log`). |

## 2. Mechanism

### 2.1 Where the code lives

| Place | Holds | Size estimate |
|---|---|---|
| `:design`, `RoomTransition.kt` | `RoomTransitionScope` and `LocalRoomTransition` (public); internal `RoomTransitionPart`, the three modifiers, `RoomTransitionClip`, and `Modifier.roomTransitionInput`. The room transition tokens live with the other motion tokens. | ~140 lines |
| `:design`, room card and room header/backdrop components | One modifier call per part (3 in the room card, 3 in the room) | ~15 lines |
| `:app`, `Navigation.kt` (the glossary's one navigation file, which already owns Navigation 3's `Scene` APIs) | `SharedTransitionLayout`, the `SceneState` form of `NavDisplay`, the back gesture state, the room entry's metadata, the scope it provides, hiding a popped room, and `rememberAnimationsRemoved()` | ~80 lines |
| `:emulator-run`, `RoomTransitionScenario.kt` | Frame statistics of the transition, both instances (§5) | ~70 lines |

`:design` gets no Navigation 3 dependency. The scope carries Compose types only (`SharedTransitionScope`, `AnimatedVisibilityScope`), and the gesture state comes in as a lambda. In the catalog and in renders, `LocalRoomTransition` is `null`, so the modifiers return `this` and components render at rest. Keys are `Any` in `:design`, because `RoomId` is not visible there. `:app` passes the `RoomId`.

No new library. `SharedTransitionLayout` is in `androidx.compose.animation`, and `navigation3-ui` 1.2.2 already depends on it and on `navigationevent-compose` as API dependencies (checked in its Gradle module metadata). `:design` declares `androidx.compose.animation:animation` from the BOM, because it uses it directly.

### 2.2 Navigation.kt

The `SceneState` overload of `NavDisplay` is used instead of the back-stack overload. The two are the same code: the back-stack overload builds `rememberSceneState`, `rememberNavigationEventState` and `NavigationBackHandler` itself (`NavDisplay.kt:540-562`). Calling them here hoists the `NavigationEventState`. That is the only way to know that a back gesture is in progress (§2.6).

```kotlin
@Composable
fun Navigation(/* container, … */) {
    val backStack = rememberNavBackStack(HomeKey)
    val animationsRemoved by rememberAnimationsRemoved()
    SharedTransitionLayout(Modifier.fillMaxSize()) {
        val onBack: () -> Unit = { backStack.removeLastOrNull() }
        val entries = rememberDecoratedNavEntries(
            backStack,
            listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
            entryProvider {
                entry<HomeKey> { HomeScreen(/* … */ onOpenRoom = { id -> openRoom(backStack, id) }) }
                entry<RoomKey>(metadata = roomTransitionMetadata { animationsRemoved }) { key ->
                    RoomEntry(key, backStack, this@SharedTransitionLayout, backGesture, animationsRemoved) {
                        RoomScreen(/* … */)
                    }
                }
                // other destinations keep NavDisplay's defaults or their own restrained fades
            },
        )
        val sceneState = rememberSceneState(entries, listOf(SinglePaneSceneStrategy()), onBack = onBack)
        val navigationEventState = rememberNavigationEventState(sceneState)
        NavigationBackHandler(sceneState, navigationEventState, onBackCompleted = onBack)
        val backGesture = remember(navigationEventState) { BackGesture(navigationEventState) }
        NavDisplay(sceneState, navigationEventState)
    }
}

// A tap is refused only when a room is already on top (a double tap). It is not refused while a transition runs.
private fun openRoom(backStack: NavBackStack<NavKey>, id: RoomId) {
    if (backStack.last() !is RoomKey) backStack.add(RoomKey(id))
}
```

(`backGesture` is declared before use in the real file. The order above is for reading.)

**Room entry transitions** go in the room entry's metadata, not in `NavDisplay`'s defaults, so other destinations are untouched. `NavDisplay` picks the transition of the scene with the higher z-index (`NavDisplay.kt:739-744, 796-811`). That is the room on push, on pop and on predictive pop, so the room's keys govern every Home↔Room and All rooms↔Room change:

```kotlin
fun roomTransitionMetadata(removed: () -> Boolean) = metadata {
    put(NavDisplay.TransitionKey) {
        if (removed()) EnterTransition.None togetherWith ExitTransition.None
        else fadeIn(tween(RoomContentFadeIn)) togetherWith ExitTransition.KeepUntilTransitionsFinished
    }
    put(NavDisplay.PopTransitionKey) { roomExit(removed()) }
    put(NavDisplay.PredictivePopTransitionKey) { _ -> roomExit(removed()) }
}

private fun roomExit(removed: Boolean) =
    EnterTransition.None togetherWith (if (removed) ExitTransition.None else fadeOut(tween(RoomContentFadeOut)))
```

These entry-level fades are invisible whenever the parts are matched. Matched parts draw in the `SharedTransitionLayout` overlay, which "is not subjected to … parent's layer transform (e.g. alpha…)" (`SharedTransitionScope.kt`, `renderInSharedTransitionScopeOverlay` doc). The fades matter in three cases:
- **Unmatched cases.** The fade is the fallback (§7).
- **Home under the room.** `KeepUntilTransitionsFinished` keeps Home still and drawn under the growing room.
- **The last frame of every pop.** When the shared transition has ended, the room is placed once more at full screen before it leaves the composition. Its exit fade has reached 0 by then, so nothing shows (prototype `pop-34`, `renders/pop.png`). `ExitTransition.None` here would flash the full room for one frame.

**`RoomEntry`** provides the scope and applies the two input fixes of §2.7:

```kotlin
@Composable
private fun RoomEntry(key: RoomKey, backStack: List<NavKey>, shared: SharedTransitionScope,
                      backGesture: BackGesture, animationsRemoved: Boolean, content: @Composable () -> Unit) {
    val scope = rememberRoomTransitionScope(shared, LocalNavAnimatedContentScope.current,
                                            backGesture::isActive, animationsRemoved)
    CompositionLocalProvider(LocalRoomTransition provides scope) {
        Box(
            Modifier
                // A popped room draws nothing in place while its parts draw in the overlay (§2.7).
                .graphicsLayer { alpha = if (key !in backStack && shared.isTransitionActive) 0f else 1f }
                .roomTransitionInput(scope),
        ) { content() }
    }
}
```

`HomeScreen` and `AllRoomsScreen` get the same scope without these two modifiers, so the room card's parts can find their match.

**Do not pass `sharedTransitionScope` to `NavDisplay`.** That parameter wraps every entry in a full-screen `sharedElement` keyed by the entry (`SharedEntryInSceneNavEntryDecorator.kt`). It exists for entries that move between multi-pane scenes ("To smoothly animate entries between scenes", animate-destinations page). We have only single-pane scenes. The official element-level sample (`SceneNavSharedElementSample`, androidx `BasicSamples.kt:148-169`) wraps `NavDisplay` in `SharedTransitionLayout` and uses `LocalNavAnimatedContentScope.current` in the entries, exactly as here.

### 2.3 The three parts

```kotlin
internal sealed interface RoomTransitionPart {
    val room: Any
    data class Container(override val room: Any) : RoomTransitionPart
    data class Backdrop(override val room: Any) : RoomTransitionPart
    data class Name(override val room: Any) : RoomTransitionPart
}
```

Data-class keys follow the shared-elements guide ("Data classes are recommended for keys"). The keys carry no origin, because Home and All rooms are never in the transition at the same time: only the two scenes on either side of the change are composed.

| Part | Room card side | Room side | API and parameters |
|---|---|---|---|
| **Backdrop** | A `Box(Modifier.matchParentSize())` that draws the sharp bitmap center-cropped into its size, plus the card's image scrim | A full-screen `Box` that draws the same sharp bitmap center-cropped, plus the room header's image scrim | `sharedElement(state, visibility, boundsTransform, zIndexInOverlay = 1f, clipInOverlayDuringTransition = RoomTransitionClip)`. A matched `sharedElement` remeasures its child to the animated bounds every frame ("similar to RemeasureToBounds"). A `drawBehind` crop therefore always fills the bounds exactly. The image is the same bitmap on both sides, so `sharedElement` is the right API ("expects the content to be the same"). |
| **Container** | A `Box(Modifier.matchParentSize())` holding the card face: name, room temperature, lights-on count, room light switch | The full-screen `Box` holding the soft, toned backdrop layer, the room header (name, room light, brightness) and the groups | `sharedBounds(state, visibility, enter = fadeIn(tween(210, delay = 90, LinearOutSlowIn)), exit = fadeOut(tween(90, FastOutLinearIn)), boundsTransform, resizeMode = scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter), zIndexInOverlay = 2f, clipInOverlayDuringTransition = RoomTransitionClip)`. This is the guide's "container transform pattern". `scaleToBounds` measures the room once at its final size and scales it, "making scaleToBounds the default and recommended ResizeMode for maintaining performance". `RemeasureToBounds` would remeasure the room's lazy list every frame (rejected, §8). |
| **Name** | The card's name text | The room header's name text | `sharedBounds(state, visibility, enter = EnterTransition.None, exit = fadeOut(snap()), boundsTransform, zIndexInOverlay = 3f)`, default `scaleToBounds`. The incoming text shows at once and the outgoing one hides at once, so one rendering is scaled along the path. The default cross-fade of two text sizes visibly doubled the glyphs in the prototype, even with equal weights (`renders/name-crossfade-run2.png` vs `renders/name-single-rendering.png`). |

**Order in the overlay is explicit** (1, 2, 3): image, then container, then name. The overlay's default comparator puts top-level parts first and nested ones after, with an open `TODO: Sort while preserving the parent child order` (`SharedTransitionScope.kt:1567-1571`). Explicit z-indices make the order independent of nesting. The container's background is transparent, so the image shows through it.

**`RoomTransitionClip`** implements the public `SharedTransitionScope.OverlayClip` interface. It returns a rounded rectangle of the current bounds, with the radius derived from the geometry: `radius = cardRadius × (1 − clamp((h − cardHeight) / (fullHeight − cardHeight)))`. It reuses one `Path`. Because the radius is a function of the bounds, it is right in every state: tap, seek, cancel, interruption and retarget alike. There is no second animation to keep in step. The overlay calls `getClipPath` in the draw phase, so this costs no composition. The end radius is 0, and the display's own corners do the rest.

**One bounds transform for all three**, so the parts move as one body:

```kotlin
val boundsTransform = BoundsTransform { _, _ ->
    if (isBackGesture()) tween(RoomTransitionGestureDuration, easing = LinearEasing)
    else spring(RoomTransitionDamping, RoomTransitionStiffness, Rect.VisibilityThreshold)
}
```

`createAnimationSpec` is called only when a bounds animation starts ("Only invoke bounds transform when animation is initialized", `BoundsAnimation.kt`). The gesture state is therefore read exactly once per transition, at its first frame.

### 2.4 Layer structure, bottom to top, while matched

1. Home, still, drawn in place (`KeepUntilTransitionsFinished`).
2. Overlay z 1: **Backdrop**. The sharp image and its image scrim, clipped to the rounded bounds. On the card the scrim is the card's. In the room it is the header's, reached through the container fade. Rule: everything that must cover the moving bounds exactly belongs here. With `FillWidth` scaling, the card face (aspect 0.8) leaves the lower part of a taller bounds uncovered. In the prototype the card's scrim drawn inside the card face ended in a visible edge mid-movement (`renders/gesture-linear-vs-spring.png`, *p* = 0.50 to 0.75). The room's content (screen aspect) always covers its bounds, so the soft backdrop layer can stay in the container.
3. Overlay z 2: **Container**. The card face fades out in 90 ms. The room's soft backdrop layer (the baked soft bitmap of the palette decision, masked so the top stays sharp), header and groups fade in from 90 to 300 ms, scaled from card width to screen width and clipped to the rounded bounds. This is how "its image becomes the backdrop": the sharp image grows to full screen while the soft, toned layer fades in over its lower part.
4. Overlay z 3: **Name**, one rendering, scaled.

There is no blur at run time. The palette options bake the soft bitmap (palette option 1 §4, option 2 §2.4), so the transition draws two or three bitmaps per frame.

### 2.5 The palette shift

One progress value, created in the room entry as a child of the navigation transition:

```kotlin
val progress: State<Float> =
    if (animationsRemoved) remember { mutableFloatStateOf(1f) }
    else visibility.transition.animateFloat(transitionSpec = { spatialFloatSpec() }) { if (it == EnterExitState.Visible) 1f else 0f }
```

It runs 0→1 on open and 1→0 on pop. It seeks with the gesture, retargets on interruption and respects the duration scale, because the transition does all of that. The room subtree gets `LocalPalette` as a draw-phase palette: `lerp(homePalette, roomPalette, progress.value)`, read only inside `drawBehind` and `BasicText(color = ColorProducer)` (`BasicText.kt:99`), as the palette options' hooks propose (option 1 §4.2, option 2 §2.9). Compose's `lerp` interpolates in Oklab. Palette option 1 measured contrast at ≥ 4.59:1 mid-cross-fade. The room's cards and texts appear in Home's tones and reach the room's tones as the container fills the screen: the shift happens "in the same movement".

Measured cost: the groups composed once per open (`Group+2` in the first frame only). The room screen composed 3 times in the first 3 frames and twice at the end, and 0 times during the movement (`logs/open.log`). This holds only if every `:design` component reads palette colours in draw lambdas. A component that reads them in composition recomposes every frame for 0.4 s; the scenario in §5 would show that.

The status-bar icon appearance (`WindowInsetsControllerCompat.isAppearanceLightStatusBars`) flips once, when `progress` crosses 0.5, from `snapshotFlow { progress.value > 0.5f }.distinctUntilChanged()`. The platform has no in-between, so this is the one binary step in the movement.

### 2.6 The back gesture

- **API 34+.** The `navigationevent` input registers an `OnBackAnimationCallback` (`OnBackInvokedInput.android.kt`, `createOnBackAnimationCallback()`, `@RequiresApi(34)`). `NavDisplay` calls `transitionState.seekTo(progress, previousScene)` for every progress event (`NavDisplay.kt:747-751`). `BackEvent.progress` is "linearly interpolated based on horizontal distance from the starting edge" (BackEvent reference). On completion or cancel, `NavDisplay` animates the remaining fraction with `tween(remainingDuration)` and then `snapTo`s (`NavDisplay.kt:753-793`). Predictive back is on by default ("Predictive back is enabled by default", predictive-back guide). It needs no manifest flag at targetSdk 37.
- **API 33**: completion only (`OnBackInvokedCallback { dispatchOnBackCompleted() }` when `SDK_INT == 33`). **API 29–32**: plain back. On both, back runs the normal pop: the same reverse movement, but not under the finger. That is the platform's limit; minSdk 29 includes these versions.
- **Under the finger, measured.** Seeking maps progress to *time* in each child animation. A spring is front-loaded: with the tap spring, the room had covered 61 % of the way at *p* = 0.25 and 91 % at *p* = 0.45 (`logs/gesture-spring.log`). It runs ahead of the finger. So while a back gesture drives the transition, every child uses one linear 400 ms tween: bounds, fades and progress. Then fraction = progress holds: the share of the way covered was 0.252 at *p* = 0.25, 0.651 at 0.65 and 0.950 at 0.95 (`logs/gesture-linear.log`). The tap path keeps the spring.
- **Knowing that a gesture drives it.** `BackGesture` wraps the hoisted `NavigationEventState`:

  ```kotlin
  @Stable
  class BackGesture(private val state: NavigationEventState<*>) {
      // Every gesture event replaces transitionState; derivedStateOf keeps readers from recomposing per event.
      private val inProgress = derivedStateOf { state.transitionState is NavigationEventTransitionState.InProgress }
      var latched by mutableStateOf(false)   // true from the first event until the transition settles
      fun isActive(): Boolean = inProgress.value || latched
  }
  ```

  The latch keeps the linear specs after the finger lifts, so the settle does not switch specs mid-flight. It is set when `inProgress` turns true and cleared when the entry's transition stops running and no gesture is in progress (two `snapshotFlow`s in a `LaunchedEffect`). Prototype trap: reading `transitionState` directly in composition recomposed every room composable on every gesture event (34 room compositions per scenario instead of 17).

### 2.7 Interruptions and input

`NavDisplay`'s `SeekableTransitionState` handles interruption: "If a previous transition was interrupted, currentState is changed to the former targetState and the start values are animated toward the former targetState" (`Transition.kt`, `animateTo` doc). Shared bounds animations are `Transition.DeferredAnimation`s of that transition (`BoundsAnimation.kt`), so they retarget with it. Navigation 3 1.2.0 added "support for predictive back gestures triggered mid-flight during forward animations", and 1.2.2 fixed "shared NavEntry not rendering on the incoming scene when a navigation interrupts a pop" (release notes).

Three traps, found and fixed in the prototype:

1. **Touches reached invisible room content.** `scaleToBounds` scales the room's layout into the container. The clip, however, exists only in the overlay drawing. Below the visible card, the scaled-down room was still laid out and hit-testable. A tap on Home's favourite 48 ms into the open toggled a room card the user could not see (`logs/taps-nohitarea.log`). Fix: `Modifier.roomTransitionInput(scope)` on the room entry's root. While `isTransitionActive`, it applies a `graphicsLayer` with `clip = true` and a shape whose outline is the Backdrop part's current bounds; at rest it applies no clip. A clipping layer limits hit testing to its outline (`NodeCoordinator.withinLayerBounds` → `GraphicsLayerOwnerLayer.isInLayer` → `isInOutline`). The overlay drawing is not affected. The bounds come from the Backdrop part's `onPlaced`: a matched shared element is placed at its animated bounds (`SharedContentNode.approachPlaceMatchInTransition`). After the fix, the same tap reached Home's favourite, and the room light worked at +128 ms (`logs/taps.log`).
2. **A popped room came back as a ghost.** A room card tapped just after a pop made the popped room fade back in at full screen, unmatched, over Home, while the new room grew (`renders/retarget-ghost-vs-fixed.png`, upper row). The fix is the `graphicsLayer` alpha in `RoomEntry`. A room that is no longer on the back stack draws nothing in place while a shared transition is active; its matched parts keep drawing in the overlay. The condition must include `isTransitionActive`: hiding unconditionally left the screen empty for the first 2 frames of every pop, before the overlay animation starts (prototype run 5).
3. **A double tap could push twice.** `openRoom` refuses a push when a room is already on top. It is deliberately not tied to the entry's lifecycle: `NavDisplay` caps entries at `STARTED` until the transition settles (`NavDisplay.kt:834-840`), and the spring's tail keeps it unsettled for about 500 ms. A lifecycle guard such as architecture option 1's `addIfResumed` would ignore a tap on another room card for half a second after back. The prototype opened the second room cleanly from a tap 96 ms into the pop.

**Remaining weakness:** a back *press* during the open stalls for 2 frames, then reverses faster than it came. The largest step was 373 px per frame, against 178 px per frame on the way in (`logs/interrupt.log`, t = 144–224 ms). The position is continuous but the speed is not. `NavDisplay` calls `animateTo(scene)` without a spec, so the remaining fraction is traversed linearly ("If null, the transition is linearly traversed based on the duration of the transition"). We cannot change that without forking `NavDisplay`. A back *gesture* during the open is the case Navigation 3 1.2.0-beta01 fixed; the prototype did not measure it.

### 2.8 "Remove animations"

The Settings toggle writes `WINDOW_ANIMATION_SCALE`, `TRANSITION_ANIMATION_SCALE` and `ANIMATOR_DURATION_SCALE` to 0 (AOSP `DisableAnimationsPreferenceController.java:48-54`). Compose observes `ANIMATOR_DURATION_SCALE` as the recomposer's `MotionDurationScale` (`WindowRecomposer.android.kt:96-120`), and "0f would cause motion to finish in the next frame callback" (`MotionDurationScale.kt`). Time-driven animations therefore end at once by themselves. **Seeking is not time-driven:** `seekTo(fraction)` still sets the fraction, so the room would still follow the finger. So the app reads the same value explicitly:

```kotlin
@Composable
fun rememberAnimationsRemoved(): State<Boolean> {
    val removed = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val scale = coroutineContext[MotionDurationScale]
        snapshotFlow { scale?.scaleFactor == 0f }.collect { removed.value = it }
    }
    return removed
}
```

When it is true:
- The parts' `SharedContentConfig.isEnabled` is false.
- The room entry's transitions are `None`.
- `progress` is a constant 1.

Every child then has zero duration: a tap cuts to the room in the next frame, a gesture moves nothing, and release cuts back (`logs/removed.log`, `renders/cancel-complete-removed.png`). Prototype trap: with `progress` as a transition child using `snap()`, a seek flipped the room's palette to Home's on the first gesture event. Hence the constant. Tests inject the value through `ComposeUiTestConfig(effectContext = …)`, the documented test hook. The duration scale is a proxy; Android exposes the toggle no other way.

### 2.9 Tokens (in `:design`; values are starting points that the design specification fixes)

| Token | Value | Reason |
|---|---|---|
| `RoomTransitionSpring` | damping ratio 1.0, stiffness 380 | Stiffness of Material 3 Expressive's default spatial spring (`ExpressiveMotionTokens.kt:22-23`). Damping 1.0 instead of 0.8, because the brief wants everything restrained: no overshoot. Measured: 90 % after 192 ms of motion, steps below 1 px per frame from about 460 ms after the tap. |
| `RoomTransitionGestureDuration` | 400 ms, linear | The scale on which the finger seeks. Only ratios matter while seeking; the release then finishes over the remaining share. |
| `RoomContentFadeIn` | 210 ms after 90 ms, `LinearOutSlowInEasing` | Room content appears once the card face is gone, so the two never overlap at half alpha. |
| `RoomContentFadeOut` | 90 ms, `FastOutLinearInEasing` | Card face, or room content on the way back. |
| card radius → 0 | derived from the bounds (`RoomTransitionClip`) | No token of its own. |

Haptics: none. Opening a room is navigation, not a state change ("switching gives haptics").

### 2.10 What the design specification must respect for this to look right

- The card's name and the room's name share family, weight, tracking, colour and line count. Only the size differs, because the name is one rendering scaled. A 40-character name needs the same truncation rule in both places, or the scaled text squashes.
- The image scrim and anything else that must fill the moving bounds is drawn by the Backdrop part, not the card face (§2.4).
- Edit mode turns the parts off (`isEnabled = !isEditing`): cards move under the finger there, and a tap on a room card does not open it.
- The room row must restore its scroll position on return. The Navigation 3 saveable-state decorator does this for `rememberSaveable` and lazy list or pager state. Otherwise the card is not composed when the pop starts, and the room falls back to a fade.

## 3. How it relates to Navigation 3

- **Navigation 3 is the engine, not a neighbour.** Home and Room are `HomeKey` and `RoomKey(roomId)` destinations on the one back stack (glossary). The room transition is the `ContentTransform` of the room entry's metadata plus shared parts inside the entries. There is no second state machine, no custom `PredictiveBackHandler` and no hand-driven `Animatable`. Back stack, lifecycle (`STARTED` until settled), saved state and predictive back stay Navigation 3's.
- **API used** (all present in 1.2.2, checked in the sources jar): `NavDisplay(sceneState, navigationEventState, …)`, `rememberSceneState`, `rememberNavigationEventState`, `NavigationBackHandler`, `SinglePaneSceneStrategy`, `NavDisplay.TransitionKey`, `PopTransitionKey` and `PredictivePopTransitionKey` through the `metadata { put(…) }` DSL, `LocalNavAnimatedContentScope`. The Navigation 3 `Scene` types stay in `Navigation.kt`, as the glossary requires.
- **Version risk.** Navigation 3 1.3 replaces this machinery. 1.3.0-alpha01 "migrat[ed] to DeferredAnimatedContent" to fix "predictive back animation handoff", with known issues: shared elements rendered in the outgoing scene, and "Shared elements don't seek during the deferred (gesture) phase". Alpha05 added `DeferredTransitionBehavior.SeekToTarget` for exactly that. Compose 1.13 already ships the underlying `DeferredTransition` and `MutableTransform`. This option pins 1.2.2, which is stable, seeks shared elements, and is what the prototype measured. An upgrade to 1.3 must rerun §5 and the prototype's gesture scenarios. It may need `deferredTransitionBehavior = SeekToTarget` on the three parts. That is a one-line change per part if the 1.3 API stays as in alpha05.

## 4. How it meets each quoted rule

| Rule (verbatim) | How |
|---|---|
| "The room card grows into the room: its image becomes the backdrop, the name travels, the palette shifts in the same movement" | Container `sharedBounds` from card to screen. The Backdrop `sharedElement` grows the same sharp bitmap to full screen, and the room's soft, toned layer fades in over it. The Name `sharedBounds` travels from the card to the header. The palette progress is a child of the same transition. All share one bounds transform and one clock (§2.3–2.5). |
| "and the back gesture reverses it under the finger" | API 34+: `NavDisplay` seeks the transition with `BackEvent.progress`, and linear specs during the gesture make the covered way equal the progress (within 0.003 at every 0.05 step). API 29–33: the same reverse movement after release (§2.6). |
| "Interruptible, never blocking input." | Back during the open reverses from the current state. A room card tapped during a pop opens its room. A back gesture during the open is supported by Navigation 3 since 1.2.0. No lifecycle guard on opening. Touches go to what is visible: Home outside the growing room, room controls inside it (§2.7). Weakness: the stall-then-fast reverse on a back press during the open. |
| "Everything else is restrained: state changes are visible, switching gives haptics, decoration does not move." | Home does not move during the transition (`KeepUntilTransitionsFinished`). The spring has no overshoot. Room content only fades and does not slide. No haptic on opening (§2.9). |
| "'Remove animations' is respected." | Read from the same `MotionDurationScale` Compose uses: parts disabled, entry transitions `None`, progress constant. Tap and gesture are cuts (§2.8). |
| "Room opens from its card as a full-screen view: name and room controls (lights, brightness) on top, then its cards in calm groups." | The container ends full-screen. The room's own layout is untouched by the transition: `scaleToBounds` lays it out once at its final size. |
| "Details are a sheet over the room. There is no third level." | The details sheet is room state, not a destination (architecture options). Its back handler is innermost and closes it first. The room transition runs only when no sheet is open. The sheet itself is not a shared part; the guide notes that `ModalBottomSheet` cannot take part. |
| "rooms as large cards sliding sideways with the next one showing" | Any card the room row has composed can match, the peeking next card included (prototype: the Kitchen grew from the partly visible card). Scroll restoration keeps the card composed for the return (§2.10). |
| "Scrolling and the room transition drop no frames, proven with numbers from a device." | Per-frame work during the movement: no composition, no remeasure of the room (scale only), 2–3 bitmap draws, one path, layer re-recording for the draw-phase palette. Proven by `RoomTransitionScenario` frame statistics (§5). Open risk: `SharedTransitionLayout` makes the whole app a `LookaheadScope`, which the scroll scenarios must also show to be free (§8). |
| "Navigation 3" | §3. |
| "minSdk 29" | Everything used exists at 29. Gesture seeking needs 34 (platform). `BackEvent` is API 34, and `navigationevent` handles the levels. |

## 5. Proving "drops no frames"

A scenario in `:emulator-run`, following `decisions/device-run.md` (one class, one function per instance, `ScenarioRule`, `FrameTimingMetric`):

- **`RoomTransitionScenario.tidy` / `.grown`.** The tidy instance has area pictures (image backdrops), and grown has few areas (generated backdrops). Setup, unmeasured: start, wait for Home. This is the setup block `device-run.md` already foresees for this scenario. Measured path:
  1. Tap the first room card (found by its TalkBack description, which the room card needs anyway).
  2. Wait for the room.
  3. `pressBack()`, wait for Home.
  4. Tap the next room card, wait.
  5. Edge swipe from the left over 60 % of the width with a slow `swipe` (predictive path), wait.
  6. Edge swipe released early at 20 % (cancel), then a full swipe.
- **Pass:** zero frames with `frameOverrunMs` > 0 over 5 iterations per instance. `frameOverrunMs` is "Positive numbers indicate a dropped frame"; it needs API 31+, and the emulator runs 37. Frame CPU time P99 is reported alongside. The table row is the existing "N of M frames over deadline".
- **Also:** one unmeasured recorded pass, so a reviewer sees the movement. One pass with `settings put global animator_duration_scale 0`, which ends with a screenshot of the room after one tap, to check the cut.
- **Profile:** the profile generator's journey gains "open a room, go back". Room and transition code are then compiled ahead of time, not interpreted on the first open. That is the cheapest protection for the tap frame, which must compose the room and run a lookahead pass in one frame. Whether this is a second `collect` without `includeInStartupProfile` is for the owner of `:emulator-run` and the glossary's "Startup profile" row.
- **Limits:** swiftshader numbers are worse than a phone's (`device-run.md`). A real phone at 90–120 Hz goes under "check on a real phone" in the handover: open and close each room 10 times with `dumpsys gfxinfo <package> framestats` reset before.
- **If the tap frame overruns:** the groups compose one frame after the header and backdrop. They are invisible until +90 ms anyway (`RoomContentFadeIn` delay), so the deferral cannot be seen. This is a fallback to apply only if the numbers ask for it.

## 6. Cost

- **Code:** about 300 lines in all (§2.1), of which ~70 are the scenario. No new dependency, no new module.
- **Concepts an engineer must hold:**
  - the shared transition overlay: drawing escapes ancestor alpha and clip, but layout and hit testing do not;
  - lookahead versus approach placement;
  - `SeekableTransitionState` semantics: time-based seeking, interruption;
  - Navigation 3's z-index rule for which entry's metadata wins.

  These are standard Compose and Navigation 3 knowledge, documented by Google, but subtle. Every one of the five traps came from them.
- **Coupling:**
  - `:design` components must read palette colours in the draw phase (shared with the palette decision).
  - The room card and room header must share a text style apart from size.
  - The room row must restore its scroll.
- **Runtime:** a `LookaheadScope` over the whole app. A full-screen overlay layer during the 0.4 s. One `graphicsLayer` per room entry.

## 7. How it fails

| Situation | Behaviour |
|---|---|
| Room card not composed on return (room removed, row scrolled far, process restored, room opened from a status line part or a deep link) | No match. The room fades in over a still Home (90–300 ms) or fades out. Calm, but no growth. |
| API 33 | Back is a completed event: the reverse movement plays after release. |
| API 29–32 | Same, through `OnBackPressedDispatcher`. |
| "Remove animations" | Cut, both ways. |
| Back press during the open | Reverses without a jump, but stalls 2 frames, then runs fast (§2.7). |
| Very long name, 200 % font | The name is scaled as one rendering. If card and room truncate differently, the text squashes mid-movement. The design specification must give both the same line rule. |
| Rotation or process death mid-transition | Navigation 3 restores the back stack, and the target screen shows at rest without animation. |
| Edit mode | Parts disabled. Tapping a room card in edit mode is the edit mode decision's business. |
| Emulator shows dropped frames on the tap frame | Defer the groups by one frame (§5). If still dropping: open question, see §8.3. |
| Navigation 3 upgraded to 1.3 | Gesture seeking of shared parts may stop until `SeekToTarget` is set. Rerun §5 and the prototype before upgrading. |

## 8. Weaknesses, said plainly

1. **Five traps in one prototype day.** The conventional API is not turnkey for a full-screen container transform. The hit-testing gap, the ghost on retarget, spring seeking, the name cross-fade and the per-event recomposition are all silent until looked at. They are fixed here, but each fix leans on a detail of Compose 1.13 or Navigation 3 1.2.2, such as overlay drawing versus layout clipping, or `isTransitionActive` timing. A library update can move any of them. The prototype's nine scenarios are the regression check to rerun on each Compose or Navigation 3 bump. They are not product tests (brief section 8); they live in the notes.
2. **Interruption feel is Navigation 3's, not ours:** the stall-then-fast reverse on a back press during the open, 2–4 frames before motion on a pop, and `NavDisplay`'s fixed `tween(remaining)` after a released gesture. Nav3 1.3's `DeferredAnimatedContent` exists precisely to improve the "handoff" (release notes). Until it is stable we live with 1.2.2's.
3. **The tap frame is heavy.** It composes the room, and the lookahead pass runs over the `SharedTransitionLayout` subtree in the same frame. The JVM cannot say whether that fits 8–16 ms on a real phone. Only the emulator run, and finally a phone, can. If it does not fit, the only remedy inside this option is deferring content composition. Navigation 3 has no pre-composition of a destination.
4. **App-wide `LookaheadScope`.** `SharedTransitionLayout` must enclose both screens, so it wraps the whole `NavDisplay`, and every layout in the app runs inside a lookahead scope, scrolling included. The cost is unmeasured here, so the scroll scenarios must be run with it in place from the first emulator run of phase 2.
5. **Latency budget:** first motion +64 ms after a tap and +80 ms after a back press in the prototype. That is inside "Every tap shows effect within 100 ms" but leaves little margin. On a phone the frame stepping differs; to check.
6. **Gesture-aware specs are our own logic:** the `BackGesture` latch. Without it, springs run ahead of the finger. The latch reads Navigation 3's `NavigationEventState`, a public but young API (1.2.0).
7. **The status bar flips** instead of shifting with the palette.

## 9. Evidence

### 9.1 Prototype

`evidence/room-transition/option-1/prototype/` is a throwaway app: Navigation 3 1.2.2, Compose BOM 2026.11.01, `minSdk` 29. It has Home with a header, a room row of three cards (320 × 400 dp, with the next card peeking) and a favourite card. A room has a sharp and soft backdrop, header, room light and 3 groups of 4 cards. The mechanism in it is the one described here, with prototype switches for the fixes. Robolectric 4.18.1 native graphics renders it, on SDK 37 at 411 × 891 dp xxhdpi. The test clock is advanced by hand, 16 ms per frame, and back gestures are injected with `DirectNavigationEventInput`. All 9 scenarios pass (`logs/gradle-run.log`), built with `flock /tmp/zuhause-gradle.lock`.

| Scenario | Result |
|---|---|
| open | Motion +64 ms. 50/90/99 % at 144/256/400 ms. Name travels. Groups composed once, 0 recompositions during motion. |
| pop | Motion +80 ms. 50/90 % at +160/+272 ms. No flash on the last frame (`pop-34`). |
| gesture, linear | Covered way equals progress at every 0.05 step. Cancel returns the room, and completion lands on Home with back stack `[HomeKey]`. |
| gesture, spring (for comparison) | Runs ahead of the finger: 61 % at *p* = 0.25 and 91 % at *p* = 0.45. Rejected. |
| interrupt | Back at +128 ms: continuous, with a 2-frame stall and a fast reverse. A Kitchen card tapped during the pop opens the Kitchen. Back stack `[HomeKey, RoomKey(2)]`. |
| interrupt without the popped-room fix | The Living room comes back as a ghost over Home (renders). |
| taps | Home's favourite reachable at +48 ms of the open. Room light at +128 ms. During the pop, taps go to whatever is visible at that point. |
| taps without the input clip | The same tap at +48 ms hit an invisible room card. |
| animations removed | Room full screen after one frame. The gesture moves nothing, and completion leaves Home. |

What the prototype does not show: real frame times (JVM), GPU cost, a real gesture's event cadence, API 33 and lower, TalkBack, and Navigation 3 1.3.

### 9.2 Sources

Exact lines are in `sources.txt`. Read on 2026-11-30:
- Navigation 3 release notes: https://developer.android.com/jetpack/androidx/releases/navigation3 (1.2.0, 1.2.0-beta01, 1.2.2, 1.3.0-alpha01, 1.3.0-alpha05).
- Sources jars from https://dl.google.com/dl/android/maven2/:
  - `navigation3-ui-android` 1.2.2: `NavDisplay.kt`, `SharedEntryInSceneNavEntryDecorator.kt`, `RememberNavigationEventState.kt`, `NavigationEventHandler.kt`, `LocalNavAnimatedContentScope.kt`.
  - `navigation3-runtime-android` 1.2.2.
  - `navigationevent-android` and `navigationevent-compose-android` 1.1.1: `OnBackInvokedInput.android.kt`, `NavigationEventState.kt`, `DirectNavigationEventInput.kt`, `NavigationEvent.kt`.
  - `animation-android` 1.13.0: `SharedTransitionScope.kt`, `BoundsAnimation.kt`, `SharedContentNode.kt`, `DeferredEnterExitTransition.kt`.
  - `animation-core-android` 1.13.0: `Transition.kt`.
  - `ui-android` 1.13.0: `MotionDurationScale.kt`, `WindowRecomposer.android.kt`, `NodeCoordinator.kt`, `GraphicsLayerOwnerLayer.android.kt`.
  - `foundation-android` 1.13.0: `BasicText.kt`.
  - `material3-android` 1.5.0: motion tokens.
  - `ui-test-junit4-android` and `ui-test-android` 1.13.0: test rule and clock.
- androidx source at `androidx-main` 565f6fee (2026-11-29): `navigation3/navigation3-ui/samples/.../BasicSamples.kt` (`SceneNavSharedElementSample`), `compose/animation/animation/samples/.../SharedTransitionSamples.kt` (`SharedElementClipRevealSample`, `DynamicallyEnabledSharedElementInPagerSample`). https://github.com/androidx/androidx
- https://developer.android.com/develop/ui/compose/animation/shared-elements
- https://developer.android.com/guide/navigation/navigation-3/animate-destinations
- https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture
- https://developer.android.com/reference/android/window/BackEvent
- https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics
- AOSP Settings, `src/com/android/settings/accessibility/DisableAnimationsPreferenceController.java` at `refs/heads/main`: https://android.googlesource.com/platform/packages/apps/Settings/
- https://github.com/android/nav3-recipes at c6e82bac: no element-level shared element recipe. Its scene recipes pass `sharedTransitionScope` to `NavDisplay` for multi-pane scenes only.

## 10. Open points for the comparison

- **Glossary.** This option adds no user-facing term. It needs internal names: `RoomTransitionScope`, `RoomTransitionPart` (Container, Backdrop, Name), `RoomTransitionClip`, `BackGesture`, `roomTransitionInput`, `rememberAnimationsRemoved`. "Hit area" is forbidden by the glossary, which is why the input modifier is called `roomTransitionInput`. `BackGesture` reuses the glossary's "Back gesture".
- **Architecture option 1's `addIfResumed`** would block opening a room for about 500 ms after back. This option asks for the back-stack guard instead (§2.7).
- **The palette decision** must deliver colours readable in the draw phase, and the baked soft bitmap.
- Measure the tap frame and the app-wide `LookaheadScope` on the emulator in the first phase 2 run, before the transition is polished.
