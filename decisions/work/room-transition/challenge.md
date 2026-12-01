# Room transition: the case against the favourite

Written 2026-12-01 by a fresh agent who wrote none of the options.
Favourite under challenge: comparison §5, "option 3, amended". The room is a Navigation 3 `OverlayScene` over a live Home, and one `Animatable` progress `p` drives layer-only channels.
Inputs: `option-1.md` to `option-3.md`, `comparison.md`, the jury verdict (§1 "Motion idea", §4 rows 7 and 17), E's `direction.md` (Colour, Backdrop images, Motion), and the renders `e/01`, `e/06`, `e/14` and `b/14`, all looked at.
Scratch work: `/tmp/zuhause/room-transition-challenge/`. It holds `seam.py`, `tones.py`, `bitmaps.py` and `overlay_order.py`. It is not committed, and the outputs that matter are quoted below.

## Verdict

**The favourite's structure survives, and Navigation 3 makes it stronger than the comparison claims.** The structure is: its own clock, the room as an overlay, and Home kept composed underneath.

Navigation 3 1.3.0-alpha01 moved `NavDisplay` to `DeferredAnimatedContent`. During the gesture it now applies only a "manual transformation", and the scene's transition no longer seeks. Option 2 reads its `p` from exactly that transition, so in 1.3 its room would no longer move under the finger. Option 2's own fallback is broken today as well: an own back handler on an ordinary destination leaves nothing composed under the shrinking room (§3).

**As written, though, the favourite is not ready to be recorded.** It has these problems:
- two visible defects against the jury direction and the brief (F1, F2);
- one cost it never priced (F3);
- one claim stated too strongly (F4);
- one wrong factual claim that hides a real defect (F5);
- one invalid fallback (F6);
- a visible control that stays dead for 182 ms (F7).

All seven can be fixed inside the favourite. §5 lists the amendments. No rejected option and no combination of options does better (§3).

## 1. What was re-verified

| Claim | Source | Result |
|---|---|---|
| Navigation 3 versions | release notes, developer.android.com/jetpack/androidx/releases/navigation3, read 2026-12-01 | 1.2.2 stable (18 Nov 2026), 1.3.0-alpha05 newest. androidx tip of tree (commit `565f6fee`, 29 Nov 2026, in `/tmp/zuhause/room-transition/androidx`) is at `1.3.0-alpha06`. |
| 1.3 changes gesture handling | release notes 1.3.0-alpha01: "migrating to `DeferredAnimatedContent` … separate transitions into a deferred phase (via `defer`), which applies manual transformations during a swipe gesture, and an automatic phase (via `animateTo`), which runs the transition when the swipe is committed". Tip `NavDisplay.kt`: `transitionState.defer(targetScene)` while `inPredictiveBackGesturePhase`, and `spec.toMutableTransform(progressState)` | **Confirmed.** The scene transition no longer seeks under the finger. The comparison listed this only as a possible risk (W1). It is now fact on the 1.3 line. |
| Overlays are emitted in the same window, inline after the `AnimatedContent` | 1.2.2 `NavDisplay.kt` l. 872–897; `diff` against the tip of tree | **Unchanged at the tip.** The favourite's main risk is smaller than the comparison rates it. The library's own model is still separate windows: the 1.2.2 release notes say `OverlayScene`s "are rendered in their own windows separately". |
| Order of in-window overlays | 1.2.2 `NavDisplay.kt` l. 673–684 (append to `currentOverlayScenes`), l. 872 (`fastForEachReversed`); `overlay_order.py` | **Defect found, see F5.** |
| Back precedence among handlers | navigationevent 1.1.1 `NavigationEventDispatcher.kt` l. 273–276: "invoked based on priority, and then by recency … Last-In, First-Out" | The details sheet does win back, but for a different reason than the favourite gives (F5). |
| A hidden Home is "not drawn" | ui 1.13.0 `AndroidComposeView.android.kt` l. 2467–2471 (every dirty layer runs `updateDisplayList()`); `GraphicsLayerOwnerLayer.android.kt` l. 274–288 (`record` when dirty, whatever the alpha) | **Half true, see F4.** HWUI skips the GPU draw (`nothingToDraw`), but composition, measure and display-list recording still run on the UI thread. |
| TalkBack does not reach a hidden Home | ui 1.13.0 `SemanticsOwner.kt` l. 147–156 (`isHidden` is true when `isTransparent`); `NodeCoordinator.kt` l. 163–166 (walks ancestor alpha) | **Confirmed.** The comparison's open point on accessibility can be closed. |
| E's room card face differs from the room backdrop | E `direction.md` role table; pixels of `e/01` and `e/06` (`tones.py`) | **Confirmed, see F1.** |
| First draw of a large bitmap costs frame time | Android reference, `Bitmap.prepareToDraw()`: "Bitmaps must be uploaded to the GPU … the first time a Bitmap is drawn, but the process can take several milliseconds, depending on the size" | **Confirmed, see F3.** |
| A fade counts as "motion" | W3C, Understanding SC 2.3.3: "Motion animation does not include changes of color, blurring, or opacity which do not change the perceived size, shape, or position of the element" | Bears on D1 (§4). |

## 2. Findings

### F1. In the generated case, the card's colour field cannot "become the backdrop" as the favourite specifies. Severity: departs from the jury direction.

The favourite says option 3 §3.4 holds for generated backdrops too: "The generated backdrop is drawn in the same room-space coordinates and goes through the same transform … the card's view of a backdrop is the room's view under this transform. Both the card and the room call the one placement function." Amendment 7 then counts "the card's colour field (generated tone) … growing" as a palette channel.

In E, the direction the jury chose, the card face and the room backdrop are different colour roles:

| | E's role table | Measured in the renders (OKLCH) |
|---|---|---|
| Room card face, Living Room | gradient at 160°, L 0.85, C 1.0·cs → L 0.79, C 1.1·cs | `e/01`: L 0.827 → 0.792, C 0.033–0.034, h 105 |
| Room wall (the room's backdrop) | vertical wash, L 0.935, C 0.55·cs → L 0.90, C 0.75·cs | `e/06`: L 0.931 → 0.900, C 0.019–0.024, h 104 |

The difference is about 0.1 in L. If the card shows "the room's view under the transform", Home's room cards become wall-pale. They then lose the deep sage field that the jury picked E for ("Every room gets a generated tone", verdict §1). The other way round, if the card keeps its face, the field must change colour on the way: gradient angle from 160° to vertical, and stops from face to wall.

That is the motion E draws (`e/14`): at 100 ms the field is mid-tone, at 200 ms it is near the wall. The jury describes it as "the palette mix in OKLCH" driven by the spring. It is a per-frame colour change, not a layer transform.

**What it costs:** one full-screen `ShaderBrush` rectangle re-recorded per frame (draw phase, one draw op). That is cheap, but it breaks two things:
- the favourite's "0 draw re-records apart from the name" accounting;
- the "one placement function" constraint it imposes on the backdrop decision for generated backdrops.

**Fix:** amendment A1.

### F2. The soft layer leaves a seam of up to 76 dp at the sides while it fades in. Severity: visible defect, cheap fix.

The favourite says option 3 §3.4: the soft bitmap's "alpha mask … is baked in at the room's crop". The sharp image is "the whole picture at room scale, unclipped". The room's crop is a strip of the picture: 0.331–0.669 of the width for a 4:3 landscape photo, 0.200–0.800 for a 3:4 portrait. During the transition, though, the outline shows far more of the width.

`seam.py` uses E's geometry (screen 412 × 915 dp, card 300 × 236 dp) and the jury spring. For each frame it gives the width of sharp, un-toned picture inside the outline at each side of the soft layer's edge, and the soft layer's alpha (`smoothstep(0.3, 1, p)`):

| t | p | Soft alpha | Seam each side, 4:3 | Seam each side, 3:4 |
|---|---|---|---|---|
| 120 ms | 0.54 | 0.27 | 45 dp | 28 dp |
| 160 ms | 0.70 | 0.61 | 29 dp | 18 dp |
| 200 ms | 0.82 | 0.84 | 17 dp | 11 dp |
| 250 ms | 0.91 | 0.96 | 8 dp | 5 dp |

E's soft layer is blur 30 dp, saturation 0.85 and a wall-tone overlay of 76–82 %. A hard vertical edge between it and the sharp photo, at 60 % alpha, is plainly visible for about 150 ms. It shows on every photo room, on both open and close.

The prototype did not catch it: its stand-in pictures were generated, and option 3 §6.1 does not render the soft layer.

**Fix (A2):** bake the soft bitmap over the whole picture, at low resolution, with the mask depending on y only. That works because the room crop always spans the picture's full height for landscape photos, and for portrait photos on a 20:9 screen. The bitmap is small, because a blurred layer can be stored at about 1/8 scale.

### F3. "The whole picture at room scale" is 16–66 MiB per photo room, and its first GPU upload falls in the transition's first frame. Severity: cost the favourite never priced, and a frame risk.

From `bitmaps.py`, ARGB_8888:

| Photo | 1080 × 2400 screen | 1440 × 3120 screen |
|---|---|---|
| 4:3 | 3200 × 2400 = 29 MiB | 4160 × 3120 = 50 MiB |
| 16:9 | 4267 × 2400 = 39 MiB | 5547 × 3120 = 66 MiB |
| 3:4 | 1800 × 2400 = 17 MiB | 2340 × 3120 = 28 MiB |

The favourite covers the first frame with "both backdrop bitmaps prepared when the room card is first shown" (option 3 §3.8). That means decoded. It does not mean uploaded, and it is not bounded:
- The Android reference says the upload happens "by default the first time a Bitmap is drawn" and "can take several milliseconds, depending on the size". So it lands in the frame that also composes the room.
- Preparing a full room-scale bitmap for every card ever shown means 30 rooms × 30–60 MiB on the brief's 30-room extreme. The All rooms grid alone shows about ten tiles at once.

The same cost applies to any option that moves the photo as one body (options 1 and 2 as well), but it belongs in this decision.

**Fix:** amendment A3.

### F4. A hidden Home still costs main-thread work. The favourite counts that cost as zero. Severity: unmeasured risk on the brief's "scrolling … drops no frames".

While a room is open, Home is STARTED (verified, 1.2.2 l. 837–839), so it keeps collecting state. Every change it shows does all of the following, at alpha 0, on the UI thread, inside the frames in which the user scrolls the room:
- recomposes;
- re-measures where needed;
- re-records its dirty layers.

The changes it shows: status line, favourites, weather, and each room card's temperature and lights-on count. The re-recording is verified in ui 1.13.0, which runs `updateDisplayList()` for every dirty layer before drawing. HWUI only saves the GPU side.

Home's own running animations keep ticking frames invisibly while a room covers them: a pending ring on a favourite just tapped, the reconnecting note, a state-fill change.

Options 1 and 2 pay none of this, because Home is disposed. The favourite pays it on every state event for as long as any room is open. That is the common case: people stay in a room while their devices change.

The proof plan's added scenario, one light toggled every 200 ms, does not represent the grown instance (150+ entities, groups, sensors).

**Fix:** amendment A4.

### F5. In-window overlays draw in an order the favourite did not expect. An in-window details sheet would draw under the room. Severity: wrong factual claim, real defect.

The favourite claims (option 3 §2.1, comparison §6): "Its back handler is composed after the room's and wins". `NavDisplay` 1.2.2 appends new overlays to `currentOverlayScenes` (l. 673–684) and emits them reversed (l. 872). `overlay_order.py` mirrors that code:

| Case | Order of emission | Drawn on top in a `Box` |
|---|---|---|
| Room open, then the sheet is pushed | Sheet, Room | **Room** |
| `[Home, Room, Sheet]` restored after process death | Room, Sheet | Sheet |

So the sheet is composed *before* the room in the everyday case. In the same window it would be drawn, hit-tested and read by TalkBack beneath the room, and the order flips after process death.

Back still reaches the sheet first, but only because the dispatcher is LIFO by registration time, not because of composition order. With dialogs this quirk is invisible because each overlay has its own window. The favourite's in-window rendering exposes it.

**Fix:** amendment A5.

### F6. The comparison's second fallback route does not work. Severity: the stated risk containment is weaker than written.

Comparison §4 offers two routes if 1.3 breaks the overlay. The second is "source `p` from `NavDisplay`'s transition as option 2 does … loses the live Home and the velocity handoff, but nothing visual". On the 1.3 line that route loses the motion under the finger entirely, because the transition is deferred and does not seek (§1).

Option 2's own W1 fallback is "the room registers its own `NavigationBackHandler` and maps its progress onto an `Animatable`". On an ordinary destination that shrinks the room over an empty screen: Home is not composed until the pop, and the pop only happens at the end.

Only plan B is a real fallback: the overlay is kept, and `RoomKey` is popped at `p == 0`. It still depends on in-window overlays, so the true containment is "pin 1.2.2 and re-run the scenarios on every bump". The risk itself is lower than rated, because the tip of tree still emits overlays inline (§1).

### F7. The room-light switch is visible the whole way, but stays dead for 182 ms. Severity: strains "never blocking input".

Amendment 3 swallows every touch inside the outline until `p ≥ 0.775`, which is 182 ms with the jury spring. Amendment 4 makes the card's 64 dp switch widen into the room-light bar, so that control is on screen at every frame. It is the same control on both ends: on the card it toggles the room's lights, and in the room the bar does the same.

Swallowing taps on a control the user can see is exactly the "blocked input" the brief forbids. The gate exists to stop *invisible* controls from firing, and this one is never invisible.

**Fix (A6):** the travelling switch takes taps (toggle all) from `p > 0`. Brightness drag on the bar starts once the bar is full width (`p ≥ 0.775`). The gate stays for everything that fades in.

### Smaller points

- **Reopen on a tap during the close.** With the jury spring, the closing outline covers Home's favourites until about 90 to 140 ms after release (top row to bottom row, E's geometry). A fast "back, then tap a favourite" reopens the room. That is consistent with what the user sees (the room is still there), but the critique rounds should feel it on a phone. No change proposed.
- **Keeping the card in view on return** (option 3 §3.3, `requestScrollToItem` while covered). The room row the user comes back to is not the one they left. That is a design choice, not a defect. Give it to the design critic, because "return … loses nothing" (brief §5) can be read against it.
- **Different line breaks for the name** (40-character names, 200 % font). Still not prototyped. In E the card's measure-to-size ratio is close to the header's (252 dp at 24 sp against 372 dp at 34 sp), so breaks usually match. The cross-fade remains the least-proven channel.

## 3. Does a rejected option or a combination do better?

No.

- **Option 2** was the honest alternative: about 250 lines against 700, one clock owned by Navigation 3. On the 1.3 line its gesture phase stops working (§1). Its own fallback has no Home under the room (F6). Repairing it requires an own clock *and* Home composed under the room, and that is option 3. Its cost advantage only lasts while the project stays on 1.2.x.
- **Option 1** gains in 1.3.0-alpha05: `DeferredTransitionBehavior.SeekToTarget` lets shared elements seek in the deferred phase again. But that is an alpha, Home still leaves composition, and the content still zooms. The comparison's C3, C4 and C5 findings stand.
- **The custom two-entry `Scene` from option 2's plan B**, a non-overlay scene holding Home and Room, is not better than the overlay. When the room's entry is popped, a non-overlay scene has no `onRemove`. The room would leave composition at the pop, so the close would again need the back stack to lag the screen (plan B).
- **Combination worth keeping:** option 2's discipline of one value read in layer blocks plus a token table is already inside the favourite. Nothing else from options 1 or 2 improves it.

## 4. Fit with the jury direction

The favourite's departures D2 to D4 (comparison §5) stand:
- D2: the 35 % commit is the system's to decide;
- D3: Oklab through Compose's `lerp`, with the shift composed of channels;
- D4: below API 34 the reverse is played, not tracked.

With F1 fixed, D3 becomes more faithful: the field itself then makes the colour move that the jury describes.

On **D1** ("Remove animations" is a cut, not B's 150 ms cross-fade):
- Keep the cut, but record the reason precisely. WCAG treats opacity changes as non-motion, so the jury's fade is a recognised reduced-motion pattern, not a mistake.
- The deciding reason is the brief's wording: it names the Android setting "Remove animations". That setting sets the animator duration scale to 0. A fade on an unscaled clock would ignore the setting the brief tells us to respect.
- "Overruled" in the comparison overstates the conflict. The precise statement is: the brief names a system setting, and the app follows it literally.

New departures this challenge introduces: none. A1 restores E's card face, which the favourite had dropped without saying so.

## 5. Amendments required before recording the decision

- **A1. Colour field channel (F1).** In the generated case the card draws its own face: the 160° gradient with face stops. The room draws its own wall: the vertical wash. While `p` runs, one full-screen brush inside the outline lerps:
  - the angle, from 160° to 180°;
  - the stop colours, from face to wall, in Oklab.

  This is read in the draw phase from `p`, one rectangle. The "one placement function" constraint on the backdrop decision then applies to photos only. The per-frame accounting becomes: layer channels, plus two draw re-records (the name colour and the field).
- **A2. Soft layer covers the whole picture (F2).** It is stored at reduced scale, with the mask depending on y only, and drawn with the same transform as the sharp image. Check: a render at `p` 0.7 shows no vertical edge.
- **A3. Bitmap budget (F3).**
  - Room-scale sharp bitmaps are decoded as `Bitmap.Config.HARDWARE`, so they are uploaded at decode, or `prepareToDraw()` is called on the worker.
  - They are kept only for the leading and next card in the room row: at most two, plus the open room.
  - All rooms tiles start the decode at press-down. If the decode is not ready by the first frame, the transition starts from the tile's own bitmap and swaps in the sharp one when it lands. Same geometry, so it reads as sharpening, not a jump.
  - The memory figures above go into the backdrop decision.
- **A4. Hidden Home measured, with a contingency (F4).**
  - The proof scenario replays the grown instance's realistic churn, not one light every 200 ms. It reports frame overrun while the room is scrolled.
  - Contingency, if frames drop: while covered at rest, Home reads a frozen copy of its UI state and pauses its own animations. Both resume at the first gesture event or close.
  - With that contingency, the back gesture's first frame recomposes only what changed while the room was open, not all of Home. That is still far below options 1 and 2.
- **A5. Explicit z-order for in-window overlays (F5).**
  - Every in-window overlay root gets `zIndex` from its back-stack depth: room 1, details sheet 2. The closing room gets a lower value than an opening room, as option 3 already does.
  - Or the details sheet lives in its own window.
  - Correct the stated reason for back precedence (LIFO registration).
  - Check: push the sheet over an open room, and restore `[Home, Room, Sheet]` after process death. In both cases the sheet must be drawn and focused on top.
- **A6. Visible switch stays live (F7)**, as specified in F7.
- **A7. Fallback text (F6).** Keep plan B as the only fallback. Strike the "source `p` from `NavDisplay`" route. Keep the 1.2.2 pin and re-run the scenarios on every bump. When moving to 1.3, read `NavDisplay`'s overlay block in the diff first.
- **A8. Proof plan additions.**
  - A photo room (4:3) on the 1440 × 3120 profile, for the first-frame upload.
  - The sheet-over-room z-order check from A5.
  - The F2 render.

With A1 to A8, the favourite meets the brief's rules on the room transition as far as the sandbox can show. Real frame times at 120 Hz and the feel of the spring remain "check on a real phone", as option 3 §3.8 already says.
