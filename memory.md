# Product memory (brief sections 1, 3, 11 and 12, verbatim)

## Parameters

- Working title **Zuhause**, changeable in one place. Package `io.github.<repository owner>.zuhause`.
- Android phone, portrait first. minSdk 29, target current.
- UI in English (default) and German.
- Write to me in German. Everything in the repository is English.
- Result: a signed release APK I can download on my phone, and one handover message.

## 1. Goal

The best of today's smart-home apps (the calm of IKEA Home smart, the room model of Apple Home, the light control of Philips Hue), simpler than any of them. After sign-in a finished, beautiful home is on screen with no setup, in Home Assistant or in the app. A six-year-old can use it. Everything automatic can be changed by touch and reset.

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

## 11. Acceptance

Fresh agents, the release APK, both instances.

1. First start to switching a light: no setup, at most two taps after sign-in.
2. Home shows header, favourites, weather and room cards on both instances, with nothing empty or broken; the grown instance yields a sensible home.
3. A room opens from its card without a dropped frame; the back gesture reverses it.
4. Every card type controls its device. A change made in Home Assistant shows in the app within a second.
5. Backdrops: the palette follows, measured contrast holds; removing the image leaves the generated backdrop.
6. Edit mode: move, resize, hide, add any entity, create a room, pin, reset. All survive a restart.
7. A device created in Home Assistant appears in the right room unprompted.
8. Home Assistant stopped and started: last state shown, discreet notice, reconnect. App killed and cold-started: last state at once.
9. Dark mode, 200 % font size, TalkBack along the main paths.
10. Update: a higher version in a local manifest is noticed, downloaded, and installation begins.
11. Sections 4 to 7 hold across every screen, every string and the whole repository, including the token check and the glossary.

Fix each finding, then rerun the affected and neighbouring scenarios. Acceptance passes when two complete runs in a row, by different fresh agents, find nothing.

## 12. Delivery

- One signed release APK, downloadable on my phone. Preferred: a release on the repository; otherwise project files; otherwise a workflow artifact.
- One release keystore, never committed. Keep it somewhere private and durable that survives a sandbox reset, tell me where, and tell me to back it up.
- A handover message in German: how to install, what the beta does, known limits, what to check on a real phone, open blockers, decisions I should revisit, branches to delete.

The work is finished only when acceptance has passed.
