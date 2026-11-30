# Brief sections 3 to 5, verbatim

## 3. Product

### 3.1 Principles, in priority order

1. **Usable at once.** The app sets itself up from what Home Assistant already knows.
2. **Reduced.** Only what a household uses daily. When in doubt, leave it out.
3. **Child-proof.** One tile, one action. Large targets, image and icon before text, immediate feedback, nothing dangerous behind a casual tap.
4. **Flexible on demand.** One edit mode changes everything automatic and can undo it.
5. **Lightweight.** Home Assistant is the source of truth and executes. The app shows and triggers; it holds no automation, schedules or rules.

### 3.2 Structure

- **Home**, top to bottom: a header with a small time-of-day greeting and a useful status line ("All quiet" / "4 lights on · Patio door open"), tappable to the devices concerned; favourites, switchable in place; weather now and ahead, absent without a gap if no weather entity exists; rooms as large cards sliding sideways with the next one showing, each with backdrop, name, temperature if known, lights-on count and a room-light switch. From about six rooms, an "All rooms" grid one tap away.
- **Room** opens from its card as a full-screen view: name and room controls (lights, brightness) on top, then its cards in calm groups.
- **Details** are a sheet over the room. There is no third level.
- **Edit mode**, by long press anywhere: move, resize (small, wide, large), hide, rename, change icon and image, add a card (search over every entity), create a room or group, pin a favourite, choose backdrop and accent, reset to automatic per room and overall.
- **Settings**: connection, sign out, version, update. Nothing else.

### 3.3 Self-setup

The layout is always "generated plus the user's changes". Only changes are stored, so new devices appear in place and removed ones vanish.

- Rooms come from areas, ordered by floor, then use. Rooms without controllable devices stay out. Devices without an area are pre-sorted by name; the rest go to "More". Without any areas, the app proposes rooms from device names on one confirmable, skippable screen.
- One device is one card showing its main function. Diagnostic, configuration, hidden and disabled entities stay out. Duplicates (a group and its members, a light and the switch behind it) merge.
- Card type follows from domain and capabilities, never from a choice.
- Favourites fill from use, pinned first; before any use, the most plausible candidates.
- The measure: a grown, untidy instance yields a sensible home.

### 3.4 Cards

Light (tap toggles, brightness on the card, colour and temperature in the sheet), switch, climate, cover, media, scene and script, sensor value, door/window/motion status, lock (press and hold only), camera still, and a generic card for everything else. A card shows its state with its whole surface.

### 3.5 Backdrops and colour

- Home and every room can take a full-screen backdrop from the system photo picker, cropped, stored locally. An area picture from Home Assistant is the starting value.
- The image is atmosphere: soft, toned and recessive behind controls, sharp only on the room card and at the top of the room. Blur must not cost frame rate.
- Without an image the app looks just as finished, with a calm generated backdrop per room. This is the normal case and is designed first.
- Colours derive from the backdrop through quantisation and tonal palettes in a perceptual colour space, chroma capped so tones stay natural. Surfaces and neutrals change per room.
- Exactly one accent colour app-wide, user-selectable, marking active state and the primary action only. Warning colours are fixed.
- Legibility is computed: text 4.5:1, large text and essential icons 3:1, against the rendered backdrop at its worst spot, light and dark.

### 3.6 Motion

The room card grows into the room: its image becomes the backdrop, the name travels, the palette shifts in the same movement, and the back gesture reverses it under the finger. Interruptible, never blocking input. Everything else is restrained: state changes are visible, switching gives haptics, decoration does not move. "Remove animations" is respected.

### 3.7 Connecting

- The app finds Home Assistant on the local network and shows it by name. Entering an address always works. Internal and external address switch by themselves.
- Sign-in uses Home Assistant's own flow. Tokens are encrypted, refreshed, and revoked on sign-out.
- No infrastructure from me. Verified on 2026.11.3: client id and redirect on the same host are accepted without a hosted page, loopback included (`http://127.0.0.1:<port>/`); a custom-scheme redirect is rejected unless the client-id page publishes it. Never use the official app's client id.
- Plain-http local instances must work, in the safest workable way.
- Cold start shows the last known state at once. On connection loss the screen stays, a discreet note appears, the app reconnects by itself. Actions fail visibly and kindly.

### 3.8 Update

The app checks an update manifest (the repository's releases if public, else a configurable address), says so calmly, downloads, verifies, and installs with as few confirmations as Android allows.

### 3.9 Scope

- **Beta:** everything above.
- **After the beta, only once everything is accepted:** saving a room's state as a "moment", syncing layout changes through Home Assistant, landscape and tablet.
- **Not in the beta:** widgets, quick settings, notifications, watch, voice, energy, automation editors, multiple servers, camera live view, any AI feature.

## 4. Design: specified before it is built

No screen is built before the design specification exists and has passed critique.

1. Study the reference apps and Home Assistant's own Home dashboard from public material: what each does best, where each fails.
2. At least four agents each produce an independent, complete direction for Home, Room, the card set and edit mode, as rendered screens with realistic data.
3. A jury of fresh agents sees only the renders and sections 3 to 5, and picks one direction or a reasoned combination.
4. At least three critique-and-revise rounds follow, each by a critic who has not seen earlier rounds, until a round finds nothing that violates this brief.

The specification is exact and complete. Nothing is left to an implementer's taste; every value is a named token. It fixes:

- colour roles and the palette algorithm with its numeric parameters, light and dark
- one type family and every text style: size, line height, weight, tracking
- a spacing scale on a 4 dp grid; radii, strokes, icon sizes, elevation, blur and scrim values; touch targets (48 dp minimum, 64 dp for primary controls)
- every component in every size and state (rest, pressed, on, off, disabled, unavailable, pending, error), with measurements
- every screen's layout: margins, card proportions, how much of the next room card shows, snap and scroll behaviour, truncation, number and unit formats
- every transition: duration, easing or spring parameters, what moves and what fades; haptics per interaction

It lives as code: tokens and components in `:design`, and a debug-only catalog rendering every component in every state, size, theme and backdrop. Feature code uses tokens and components only; a build check rejects raw colours, dimensions and text styles outside `:design`. A deviation is a defect. A gap is closed in the specification first, then in code.

## 5. Quality bar

- No wait between tapping the icon and a usable home. The first screen is never a spinner.
- Every tap shows effect within 100 ms. Real state reconciles afterwards; on failure the card returns and says why.
- No dead control, no placeholder, no half feature. What is unfinished is not in the build.
- Every state is designed: loading, empty, offline, reconnecting, error, unavailable, unknown.
- The extremes hold: one room and thirty, three entities and three hundred, forty-character names, 200 % font size, dark mode, small and large phones.
- TalkBack reads all main paths sensibly. Rotation, process death and return from background lose nothing. No crash.
- Release build with code shrinking and a startup profile. Scrolling and the room transition drop no frames, proven with numbers from a device.
- Copy is short, concrete and calm. German is written as German, not translated.
- **Nothing looks machine-made.** No stock Material look, no purple-blue gradients, no decorative glass, no emoji, no sparkle icons, no cards inside cards, no ornamental illustration, no shadow without function; one icon family at one stroke weight. No exclamation marks, no marketing words ("smart", "seamless", "effortless"), no explaining the obvious.

