# Room transition: comparison of options 1 to 3

Written 2026-12-01. Inputs: `option-1.md`, `option-2.md`, `option-3.md` in this folder, their evidence (`evidence/room-transition/option-1/`, `evidence/decisions/room-transition/option-2/`, `evidence/room-transition/option-3/`), and the jury verdict (`evidence/design/jury-verdict.md`, §1 "Motion idea", §4 rows 7 and 17), with renders `directions/e/14-transition.png` and `directions/b/14-transition.png`, both looked at.
Re-verification for this comparison: Navigation 3 1.2.2 sources (`navigation3-ui-android-1.2.2-sources.jar` from dl.google.com), Compose `ui-graphics` 1.13.0 sources, maven-metadata on 2026-12-01, and a spring simulation. Scratch work is in `/tmp/zuhause/room-transition-compare/`.

## Favourite

**Option 3, amended: the room is a Navigation 3 `OverlayScene` over a live Home. One `Animatable` progress `p` drives layer-only channels.** It takes three parts from the other options and makes the amendments the jury direction requires (§5).

Option 3 is the only option that does all of the following:
- It keeps Home composed, so the back gesture's first frame composes nothing. In options 1 and 2 that frame composes Home, and it is the frame acceptance item 3 measures.
- It hands the finger's release velocity to the spring.
- It runs the jury's spring (damping ratio 0.9, stiffness 200) unchanged in both directions. Options 1 and 2 cannot, because Navigation 3 seeks their animations by time.

It costs about two to three times the code of option 2. It also relies on three behaviours of `NavDisplay` 1.2.2 that are implementation, not contract. Both costs are stated in §4 with a fallback.

## 1. Are the options really different?

Yes, on two independent axes, so no fourth option is needed:

| | Who renders the motion | Who owns the clock | Home while the room is open |
|---|---|---|---|
| 1 | `SharedTransitionLayout` overlay (`sharedElement`, `sharedBounds` with `scaleToBounds`) | `NavDisplay`'s `SeekableTransitionState` | leaves composition |
| 2 | Our own layer and draw channels from one `p` | `NavDisplay`'s transition, read as one `animateFloat` | leaves composition |
| 3 | Our own layer channels from one `p` | Our own `Animatable` and back handler, in an `OverlayScene` | stays composed (STARTED), hidden |

Options 2 and 3 render the same way and differ in clock and Home lifetime. That makes them combinable. The channel modifiers do not care where `p` comes from, so option 2's clock is option 3's fallback (§4).

## 2. Criteria and weights

They are taken from brief 3.6, the quality bar (section 5) and the engineering standard (section 6), plus risk and cost.

| # | Criterion | Weight | What counts |
|---|---|---|---|
| C1 | Motion as the brief describes it | 15 | Card grows into the room. Image becomes the backdrop. Name travels. Palette shifts in the same movement. |
| C2 | Under the finger and interruptible | 15 | Gesture tracks `BackEvent.progress`. Release continues the finger's speed. Reversal and retarget without jumps. |
| C3 | Input never blocked, never unseen | 10 | Home outside the room is live. No control fires while invisible. Back is always live. |
| C4 | Drops no frames, and can be proven | 20 | Work per animated frame. Worst single frame (tap, first gesture frame). How the device run proves it. |
| C5 | Fit with the jury direction | 10 | Spring 0.9 / 200 in both directions. Home recedes to 98 % and dims. Opaque cards rise 24 dp and fade. Room-light switch widens into the bar. Press 0.97 with a tick. |
| C6 | Navigation 3 and one pattern per concern | 10 | Uses documented API. Back stack, state and lifecycle stay Navigation 3's. Version risk. |
| C7 | "Remove animations" | 5 | No movement on tap, back or under the finger. |
| C8 | Cost | 10 | Lines, concepts, coupling imposed on `:design`, palette, layout. |
| C9 | Residual risk | 5 | Unproven parts. How it fails. |

Scores run from 1 to 5. The weighted total is out of 500.

## 3. Checks that decide the outcome

| Claim | Source | Result |
|---|---|---|
| After a completed predictive back, `NavDisplay` finishes with a fixed tween and no velocity | `NavDisplay.kt` 1.2.2, l. 753–790: `animate(fraction, final, animationSpec = tween(remainingDuration))` | **Confirmed.** Options 1 and 2 cannot carry the finger's speed into the release. |
| Gesture seeking maps progress to time. A spring then runs ahead of the finger | `NavDisplay.kt` l. 747–751 `transitionState.seekTo(progress, previousScene)`; option 1 measured 61 % of the way at progress 0.25 with a spring (`option-1/logs/gesture-spring.log`) | **Confirmed.** Options 1 and 2 need linear specs while seeking. Option 2's close is linear for every back, so the jury's spring cannot be used on the close. |
| The non-target scene leaves composition once a transition settles. Home therefore composes in the first frame of every back gesture in options 1 and 2 | `NavDisplay.kt` l. 853–867 (clean-up removes every scene but the target) | **Confirmed.** Option 2 states it (W2). Option 1 does not mention it. |
| Overlay scenes are composed inline after the `AnimatedContent`, in the same window, and `onRemove()` is cancelled if the key returns | `NavDisplay.kt` l. 871–897 | **Confirmed for 1.2.2.** The `OverlayScene` KDoc says content is "expected" to be in separate windows, so this is behaviour, not contract. The KDoc also says "Animations for exiting overlays should be implemented within onRemove", so animating an overlay is intended use. |
| With an overlay on top, `NavDisplay`'s own back handler is disabled and the overlay must handle back | `SceneState.kt` l. 136–138 (current scene is the last non-overlay scene); `NavigationEventHandler.kt` l. 46 `isBackEnabled = currentScene.previousEntries.isNotEmpty()` | **Confirmed.** |
| Home stays STARTED, not RESUMED, while an overlay is shown | `NavDisplay.kt` l. 837–839 `if (isSettled && currentOverlayScenes.isEmpty()) RESUMED else STARTED` | **Confirmed.** Home keeps collecting state; `collectAsStateWithLifecycle` defaults to STARTED. |
| `lerp(Color, Color, f)` works in Oklab | `Color.kt` 1.13.0 l. 546–551 (`ColorSpaces.Oklab`) | **Confirmed.** The jury writes OKLCH (see §5, D3). |
| Versions | maven-metadata on 2026-12-01: `navigation3-ui` latest stable 1.2.2, 1.3.0-alpha05 newest; `compose.animation` 1.13.0 stable | **Confirmed.** Every option pins 1.2.2. |
| Option 1: "taps go to whatever is visible" during the pop | `option-1/logs/taps.log`: taps at pop +96 ms and +160 ms on Home's favourite position fired room card `card-0-1-1`. The room content's 90 ms fade-out had already finished, so it was invisible | **Refuted.** An invisible room control fires. The input clip follows the backdrop bounds, not the content's visibility. |
| Jury spring: "44 % at 100 ms, 82 % at 200 ms, about 380 ms" | Simulation (`/tmp/zuhause/room-transition-compare/spring.py`, semi-implicit Euler at 600 Hz) | **Confirmed:** 0.445 at 100 ms and 0.823 at 200 ms; 99 % at 368 ms; at rest within 0.001 at about 500 ms. Overshoot is 0.10 %. A close released at −8/s undershoots 0 by 0.34 %. The channels must clamp `p` to [0, 1]. |

## 4. Scores

| Criterion (weight) | Option 1: shared elements | Option 2: one value from NavDisplay | Option 3: overlay, own progress |
|---|---|---|---|
| C1 Motion (15) | **3.** Grows, image re-cropped every frame, one name rendering scaled, palette lerped over all roles in draw. But the room's content is *scaled* from card width (`scaleToBounds`), so it reads as a zoom. The card face leaves the lower bounds uncovered (`gesture-linear-vs-spring.png`). | **4.** Every channel is a function of `p`: clip outline, image rect, soft-layer alpha, name position, scale and colour, controls fade-and-rise. The palette shift comes from surface, soft layer and name colour; Home is covered, not tinted. | **5.** One rigid image moves from the card crop to the screen crop, pixel-exact at both ends (`handoff-diff.txt`: 0 differing pixels before, at and after). The name travels, with a cross-fade rule when line breaks differ. Room-toned scrim over Home. The status bar flips where the outline's edge crosses it. |
| C2 Finger and interruption (15) | **3.** Exact under the finger (0.252 at *p* 0.25) only by latching linear specs. Release is `NavDisplay`'s tween. A back press during the open stalls 2 frames, then steps 373 px in one frame. | **3.** `p = 1 − f` exactly. Release is a tween. A gesture started mid-open carries 4 frames of momentum. A back press mid-open steps up to 0.34 of the way in one frame. | **5.** `snapTo(1 − progress)`. The release velocity goes into the spring. A tap on the shrinking room reopens it from the current `p` and velocity. Another room opens above the closing one. All measured (`timeline.txt`). |
| C3 Input (10) | **2.** Home outside the room is live. Inside, invisible room controls fire during the pop (§3, refuted claim). | **4.** Home outside is live. Inside, taps are swallowed while `p` < 0.5; a tap on a closing room reopens it. | **4.** Same rule as option 2, measured. Back is always live. Home is hidden from focus and accessibility at rest. |
| C4 Frames (20) | **2.** The tap frame composes the room *and* runs a lookahead pass. An app-wide `LookaheadScope` sits under all scrolling, unmeasured. Home composes in the gesture's first frame. Draw-phase palette re-records layers. | **3.** 1 composition and 1 measure per open, layers only per frame. But Home composes in the first frame of every back gesture from a settled room (W2). That is the heaviest frame, exactly where acceptance item 3 looks. | **5.** 0 compositions and 0 measures in every animated frame, counted over open, gesture, release, cancel, reopen and switch. Back composes nothing. The only heavy frame is the tap frame, which every option shares; its contingency is paused precomposition. Cost: Home recomposes on state changes while hidden but is not drawn (layer alpha 0). |
| C5 Jury direction (10) | **2.** The content zoom contradicts "cards rise 24 dp and fade". A round switch widening into a bar needs a fourth part that `scaleToBounds` distorts. The spring works on the tap path only. | **3.** The spring is possible on the open. The close must stay linear (§3), so the jury's spring cannot run in both directions. Recede and dim can be added through Home's own transition scope. | **5.** The own `Animatable` takes 0.9 / 200 in both directions unchanged. Home is a separate, static scene, so 98 % plus dim is one layer channel. Rise and the switch-to-bar morph are layer channels on the existing geometry registry. |
| C6 Navigation 3 (10) | **4.** The documented route (androidx `SceneNavSharedElementSample`). 1.3.0-alpha lists "Shared elements don't seek during the deferred (gesture) phase". | **4.** A pure reader of Navigation 3's clock, with no back handling of its own. 1.3's deferred phase may stop seeking child animations (W1). | **3.** Back stack, keys, saved state, view models, lifecycle and pop stay Navigation 3's, and `OverlayScene` plus `onBack` are its API. It renders in-window against the KDoc's expectation, and relies on 3 behaviours of 1.2.2 (§3). |
| C7 Remove animations (5) | **4.** Cut, and gesture seeking suppressed. | **4.** Same. | **4.** Same. |
| C8 Cost (10) | **3.** About 300 lines, but five traps found in one prototype day. Every `:design` component must read palette colours in the draw phase. | **5.** About 200–250 lines, seven tokens. One concept: one number and a table. | **2.** About 600–700 lines, nine modifiers, three glossary rows. It constrains layout (no reorder under an open room) and backdrops (soft bitmap, shared placement function). |
| C9 Residual risk (5) | **2.** Each of the five fixes leans on a Compose or Navigation 3 internal detail. | **3.** The gesture phase depends on 1.2.x. Home's first frame is unmeasured. | **3.** The overlay behaviours are pinned, and plan B exists. The TalkBack hiding (ancestor alpha) is unverified. The cross-fade for differing line breaks is not prototyped. |
| **Weighted total** | **270 / 500** | **360 / 500** | **425 / 500** |

Sensitivity check: halving C4 and doubling C8 still leaves option 3 ahead (395 against 380). Option 2 wins only if cost outweighs the frame and finger criteria together, and the brief puts quality above scope ("cut scope from 3.9, never quality").

Option 3's main risk is the in-window overlay. It is contained in two ways:
1. Navigation 3 stays pinned at 1.2.2. On every bump, the option-3 prototype's `timeline.txt` scenarios are re-run (notes only, not product tests).
2. If 1.3 breaks the overlay, there are two routes. Option 3's own plan B pops `RoomKey` at `p == 0` (about 40 lines). The other route is to source `p` from `NavDisplay`'s transition as option 2 does, keeping every channel modifier. That second route loses the live Home and the velocity handoff, but nothing visual.

## 5. The favourite, precisely

Mechanism: as option 3 describes it (§2–3 there): `RoomOverlayStrategy` and `RoomOverlay`, private in `Navigation.kt`; `RoomTransitions` and `RoomTransitionState`; layer-only channel modifiers; its own `NavigationBackHandler`; the input sink inside the outline.

### Amendments

1. **Spring = the jury's**: damping ratio 0.9, stiffness 200, visibility threshold 0.001. This replaces option 3's 1.0 / 380. Every channel reads `p.coerceIn(0f, 1f)`, because the spring overshoots by 0.10 % and a fast release undershoots by up to 0.34 % (§3). The release velocity limit stays at 8 per second.
2. **Home recedes and dims.** Home's root layer scales from 1 to 0.98 about its centre with `p`. The scrim in the room palette's scrim role goes from 0 to its token with `p`. Both are layer properties of the static Home scene.
3. **Room content.** It is opaque, rises 24 dp and fades in over the last 45 % of `p` (0.55 → 1), as in the jury's direction. This replaces option 3's "fade in place" (0.25–0.75). Input inside the outline is taken from content alpha 0.5, i.e. `p` ≥ 0.775, which is 182 ms after the tap with this spring (simulated). Before that, touches inside the outline are swallowed, and while closing they reopen the room. Swallowing this long is the cost of the jury's later fade. The design critic weighs it against a gate at `p` ≥ 0.66 (148 ms).
4. **Room-light switch widens into the room-light bar** (E). This is one more channel. The card reports the switch's geometry like the name. The bar's outline is lerped from a 64 dp circle to the bar's rounded rectangle, and the bar's fill and label fade in with the content. The icon travels with the outline.
5. **Geometry from option 2's pattern, corrected by option 3's finding.**
   - The card keeps its `LayoutCoordinates`, as option 2's `RoomTransitionState` does.
   - The channels compute the card's rect inside their layer blocks by mapping its corners with `localToRoot`. That is unclipped, so partly visible cards work (option 3's reason against `boundsInRoot`), and it includes the card's press scale of 0.97.
   - The overlay's first frame therefore starts from the pressed card, not the unpressed one.
   - Why not option 3's rect written in `onGloballyPositioned`: that callback cannot be relied on for a scale that changes only in a layer. This is to verify in the first phase 2 render.
6. **Press feedback (jury).** The card scales to 0.97 within 90 ms while pressed. The pressed state is cancelled when the press becomes a sideways scroll of the room row. The light haptic tick fires when the tap is recognised, not on touch-down. Otherwise every swipe through the room row would tick. This is a precise reading of the jury's "a light tick", not a departure from it.
7. **Palette rule** (option 3 §3.5, kept). No `CompositionLocal` value changes during a transition. The room subtree is drawn in the room's palette from its first frame, and is invisible until `p` 0.55 anyway. The shift is carried by the channels the eye sees:
   - the card's colour field (generated tone) or image growing to fill the screen;
   - the room-toned scrim over Home;
   - the soft layer;
   - the name colour (`ColorProducer`);
   - the status bar.

   The rule imposes no draw-phase colour reads on `:design` components, which is why option 1's coupling is avoided.

### Departures from the jury direction, with reasons

- **D1. "Remove animations": a cut, not B's 150 ms cross-fade.**
  - The setting writes 0 to `ANIMATOR_DURATION_SCALE` (AOSP `DisableAnimationsPreferenceController`). Compose makes every animation "finish in the next frame callback" (`MotionDurationScale`).
  - A 150 ms cross-fade would need the app to override the user's system scale with its own `MotionDurationScale` of 1. That is not "respected", it is overruled.
  - Gesture progress is ignored too, as all three options propose.
  - Changing to a fade later is one token plus a context override, if the critique rounds rule otherwise.
- **D2. "Releasing beyond 35 % completes; otherwise it springs back" (E).** The app cannot set this. On API 34+ the system decides commit or cancel and delivers `onBackInvoked` or `onBackCancelled` to the callback that `navigationevent` registers (`OnBackInvokedInput.android.kt`, `createOnBackAnimationCallback()`). The specification drops the 35 % value.
- **D3. "Palette mix in OKLCH" and "all palette roles interpolate".**
  - Compose's `lerp` is Oklab (§3). For E's tones (chroma about 0.032), Oklab passes nearer neutral mid-way than OKLCH and never swings through other hues. That suits the calm direction.
  - Interpolating every role through composition would recompose the room every frame (option 3 §6.3, defect 2, measured). The shift is therefore composed of channels (amendment 7), not of interpolated roles. Home is dimmed with a room-toned scrim, not retinted, which is what both jury renders show (e/14 at 100 ms, b/14 at 100 ms).
- **D4. Below API 34 the reverse is played, not under the finger.** The jury writes "the back gesture runs the same progress in reverse under the finger". API 29–33 deliver no progress (`BackEvent` is API 34; API 33 gets completion only). This applies to every option.

## 6. How it relates to Navigation 3

Navigation 3 keeps the following:
- the back stack: `HomeKey` and `RoomKey(roomId)`; a room replaces a room on top, so there is never a third level;
- saved state and view models: decorators' `onPop` runs after the overlay leaves composition, so the room's state lives through the reverse;
- lifecycle: Home STARTED under an open room, the room RESUMED;
- dispatching back.

The room is an `OverlayScene` computed by a private `SceneStrategy`, and its exit animation lives in `onRemove()`, as the KDoc asks. The overlay registers its own `NavigationBackHandler`, because `NavDisplay` disables its own when the current scene has no previous entries (§3). The details sheet is a further overlay whose handler is composed later and wins, so it closes first.

What leaves Navigation 3 is only the animation of this one destination. Every other destination keeps `NavDisplay`'s transitions, which the specification must restrain: the defaults include a `scaleOut(0.7)` on predictive back (option 2 §1.2).

## 7. Proof plan (unchanged from the options, merged)

- **`RoomTransitionScenario`** in `:emulator-run`, functions `tidy` and `grown`, with `FrameTimingMetric`. Path:
  1. tap the first card;
  2. gesture back, committed;
  3. tap the partly visible next card;
  4. gesture back, cancelled at 20 %, then committed;
  5. `pressBack()`.

  Pass: 0 frames with `frameOverrunMs > 0`. Gesture navigation must be on in the emulator image.
- **Added for this option:** the same path with Home receiving state changes (a light toggled in Home Assistant every 200 ms while the room is open). That measures the hidden Home's recompositions.
- **Baseline profile path:** "open a room, back".
- **On a real phone:** 120 Hz, a mid-range phone, 200 % font.

## 8. Open points for the critic who argues against the favourite

- About 600–700 lines against about 250 for option 2. Is the velocity handoff and the composition-free back worth it before a device number exists? The first emulator run should measure option 2's Home-first-frame directly; if it is far inside budget, the case for option 3 weakens to C2 and C5.
- The in-window `OverlayScene` against its KDoc, and the three 1.2.2 behaviours it needs.
- A hidden but composed Home: memory, recomposition and TalkBack exclusion through ancestor alpha (to verify in acceptance item 9).
- Swallowed touches inside the outline for 182 ms under the jury's fade window (amendment 3).
- D1: a cut instead of the jury's 150 ms cross-fade.
- Glossary: option 3 adds "progress", "outline" and "card foreground". The glossary owner must accept or rename them before phase 2.
