# Reference study: Philips Hue app (current version)

Studied 2026-11-30 from public material only: store listings and their screenshots, Philips Hue's own app page, support pages and release notes, Signify's press release, specialist and press coverage, and store reviews. I did not use the app hands-on. Sources are numbered [S1]...[S22] at the end. Screenshots are saved next to this file in `philips-hue/` for internal study.

**Version studied.** iOS 6.6.0 (24 Nov 2026) [S1]. The Android listing was updated 11 Nov 2026 [S2]. Ratings:
- 4.7 from 120,240 ratings on the US App Store [S1]
- 4.4 from 163K reviews, 10M+ downloads, and an "In-app purchases" label on Google Play [S2]

**Design lineage.** The app has not been redesigned since version 4.0 (3 June 2021). That release "rebuilt from the ground up" the app, introducing the Home tab with room cards and "Tile View" for lights and scenes inside a room [S7]. Since then it has grown in small steps, roughly every two to three weeks [S4, S19]:
- room status line removed (5.12, Mar 2024) [S8]
- compact two-column cards (5.17, May 2024) [S4, S9]
- search (5.23, Aug 2024) [S4]
- new icon, intro screen, home-title font and background colour (5.48, Aug 2025) [S12]
- switches and sensors inside rooms (5.54, Oct 2025) [S4, S13]
- automations inside rooms (5.60.1 and 5.61, Feb 2026) [S14]
- AI assistant on Home, room and zone screens (5.55, 5.65 and 6.4.0) [S1, S4]
- a "Bridge" group on Home (5.69, Jun 2026) [S17]

Version 6.0 (Sep 2026) changed no screen design; it added product support [S18].

**How reliable the evidence is.**
- The store screenshots are an old marketing set. They use iPhone 8 frames, the 9:41 clock, and the pre-2024 room cards with status lines [S1, S2]. They show the 4.x design language, but not the 2025 font or the 2026 room view. I use them for structure only, never for measurements.
- Measurements come from unretouched iPhone 15 Pro captures published by Hueblog, an independent specialist blog funded by affiliate links [S15]. The 2024 Home captures are 393 pt wide. The 2026 room-view capture is downscaled to about 327 px per 393 pt, so its values are ±5 %. 1 pt is taken as about 1 dp.
- The user's text size in those captures is unknown, so treat every size as approximate.
- Hueblog notes that many changes ship without a release note (5.12, 5.60.1, 5.63) [S8, S14, S16]. Behaviour can therefore exist without official documentation, and the reverse.
- Android uses the same design. Its screenshots are the same set in Android frames [S2], and Android updates follow iOS by days [S12].

---

## 1. Structure of the main screens

### 1.1 Navigation
- **Five bottom tabs** with a Bridge: Home, Automations, Sync, Explore, Settings. Each tab has a filled icon and a tiny uppercase label [S1, S5; all Hueblog captures].
- A Bluetooth-only setup has four tabs: Lights, Routines, Explore, Settings [S1 `appstore-iphone-03`].
- Long-pressing the Home tab switches between several homes (4.24) [S4].
- Depth: Home → Room or Zone → light (a full-screen colour picker) → "…" → Light settings [S4, release notes for 5.62]. That makes **three to four levels**. Scenes add a fifth path: Room → "+" → Scene gallery → preview card [S1, S4].

### 1.2 Home, top to bottom (2026)
Sources: [S15 `hueblog-2026-02-Hue-Shop-Shortcut.jpg`, S19 `hueblog-2026-11-Werbung-Hue-App.jpg`, S9 `hueblog-2024-05-*`, S5 `hue-com-app-home-rooms.jpg`].
1. **Top row of round icon buttons.**
   - Left: one round icon, a camera in 2024 and a house in 2026. No source documents what it does.
   - Right: a shopping-cart "Hue Shop Shortcut" (since 5.60.1, can be switched off) [S15].
   - Right: "…", which opens a sheet with "Add lights", "New room or zone" and "Edit 'Home' tab" [S9 capture].
   - Right: a blue **master switch for the whole home**.
2. **Title**: the home's name, large and bold. Since 5.48 it uses a new, wide display face [S12].
3. **Advert banner (Nov 2026, Germany).** "Easily set the right brightness. Get 35 % off a dimmer switch", with an image and an ×. Settings have no switch to turn it off [S19].
4. **Security card**, shown if Hue Secure devices exist: "Armed: Home / No events detected." with an arm button [S1 `appstore-iphone-02`; S8].
5. **"ROOMS & ZONES"**, or separate "ZONES" and "ROOMS" sections. These hold one card per room or zone, wide by default and two-column "compact" on request [S5, S9]. Zones are groups that may span rooms: "Create Rooms for each upstairs bedroom, and then create a Zone to control the entire floor" [S5]. The FAQ covers "Can I assign one light to multiple Rooms?" [S6].
6. **"Bridge" group** (5.69), a zone of every light on a bridge. On Hueblog's phone it first landed in a "Hidden" section [S17].
7. **Floating round button** at the bottom right. It started as search (5.23) and became the Hue AI assistant. It can be hidden since 5.63 [S16].

Not on Home: individual lights, scenes, weather, sensor values, or a status summary.

### 1.3 Room (2026)
Sources: [S14 `hueblog-2026-02-Hue-Rooms-Automations.jpg`, S13 `hueblog-2025-10-Philips-Hue-App-5-53.jpg`, S1 `appstore-iphone-03`].
- **Header panel.** Back arrow, the room name, "+", "…" and the room's switch on one row. A full-width brightness slider sits below. The panel is tinted with the room's light colours when on [S1 `appstore-iphone-03`] and is dark grey when off [S14].
- **"MY SCENES"**: square scene tiles in **two rows that scroll sideways**, with 3½ tiles visible.
- **"LIGHTS"**: one sideways-scrolling row of tall light tiles, with 3½ visible.
- **"CONTROLS"**: switches, sensors, cameras and motion areas, each with a toggle or a last-event time (5.54) [S4, S13].
- **"AUTOMATIONS"**: full-width rows such as "07:00 • Wake Up / Mo–We, Fr" with a toggle or a play button (5.60.1) [S14].
- The section order can be changed under "…" → "Edit room" → "Order" [S14].
- Since 5.65 and 6.4.0 there is also an AI button on room and zone screens [S1, S4].
- Hueblog sums up the change: "Over the past few months, Philips Hue has significantly revamped the Room View" [S20].

### 1.4 Light screen (colour picker)
Sources: [S11 `hueblog-2024-02-Philips-Hue-Color-Picker-three-wheels.jpg`, S5 `hue-com-app-colour-wheel-phone.jpg`, S1 `appstore-iphone-05`].
Tapping a light tile opens a full-screen picker with "…" and "×" at the top. Top to bottom:
1. **A large colour wheel.** Each light is a **teardrop pin**, filled with its current colour and showing the light's product glyph. Lights that are not selected show as small dots. Gradient light strips have three pins, one per segment (4.5) [S4].
2. **A mode switch** (a pill with round swatches):
   - colour wheel
   - **white**, "where warm white and cool white colour temperatures can be set" [S11]
   - since 5.10, a third wheel that "only shows colour tones that occur in the scene" [S11]
   - a sparkle icon for **effects** (Candle, Prism, Cosmos …) [S4]
3. A **style button** for gradient lights [S4].
4. A **brightness pill**: a sun icon on a pill whose lower part fills with the level, with the percentage above it ("47 %").
5. A **row of light tiles** that chooses which light the wheel edits. The selected tile gets an outline in its light colour.

Bulbs that only do white get only the white picker. MacStories noted this in 2018, and the mode switch still adapts per light [S21, S11].

### 1.5 Scenes and the scene gallery
- **Scene gallery**: categories such as Defaults, Seasons, Sunlight, Cozy, Race Day and Romantic, with search [S4, S5 `hue-com-app-scene-gallery-phone.jpg`].
  - Since 5.48 it recommends scenes by room type [S12], and since 6.4.0 by time of day too [S1].
  - Each scene tile shows a round photo or colour thumbnail and a name.
  - A preview card shows the photo, a "COLOURS" row of swatches and a **shuffle** button, plus "SAVE TO MY SCENES" or "SET ONCE" [S1 `appstore-iphone-04`].
  - Since 5.67 and 5.68 a scene can be edited while it is previewed [S1, S4].
- Scenes can also be made from a photo, from your own colours, or by the AI assistant (2025) [S1, S5].
- **Dynamic scenes**: a play button makes the lights "slowly transition through the different colors" (4.4, Sep 2021). "Auto-play" starts that on every recall (4.25) [S4].
- **Natural light** is a 24-hour scene that drifts "from cool blue tones in the morning to warmer, relaxing hues for sunset" [S1].

---

## 2. Tile and card anatomy (measured)

Screen: iPhone 15 Pro, 393 pt wide [S8, S9 captures]. The room view comes from [S14], the picker from [S11].

| Element | Measurement (pt ≈ dp) | Notes |
|---|---|---|
| Side margin to cards | 12 | The title sits at about 17 |
| **Wide room card** | **369 × 96**, ratio about 3.85 : 1 | Radius about 11, vertical gap 12 |
| ‑ room glyph | about 28 wide, inset 18 | Filled glyph, white |
| ‑ room name | about 16–17 semibold (cap height 11–11.6) | Starts 74 from the card edge, in a fixed column after the icon |
| ‑ switch | about 52 × 32, knob about 23 | On a coloured card the track is a translucent dark tint. On neutral surfaces it is blue |
| ‑ slider | track 8 tall, **thumb about 16**, inset 12, 8 from the bottom | Spans the card width |
| **Compact room card** | **179 × 115**, ratio about 1.56 : 1, two columns, gap 12 | Icon top left, switch top right, name bottom left at about 14 pt |
| Rooms per screen | wide: 4–5; compact: 6, or 8 without the security card | [S8, S9] |
| Home title | cap height about 24, so about 34 pt bold | |
| Section header | cap height about 7, so about 10–11 pt, uppercase, tracked | "ZIMMER & ZONEN" |
| Tab label | cap height about 5, so **about 7–8 pt**, uppercase | Below any comfortable reading size |
| Header buttons | "…" about 30 round; master switch about 51 × 32 | |
| **Scene tile** (room) | about 99 × 108, round image about 48 | Two rows, sideways scroll |
| **Light tile** (room and picker) | about 100 × 155–161 | Upper part: glyph and name, centred. Lower band: switch |
| Automation row | about 365 × 85, gap about 11 | |
| Colour wheel | about 360 across (92 % of width) | Pins about 49 × 60 teardrops |
| Mode switch pill | about 175 × 46, swatches about 26 | Small targets |
| Brightness pill | about 70 × 46 | Percentage label above |

**Room card anatomy** (wide). From left: room glyph, name, switch, with a slider along the bottom edge.
- The card's whole surface carries state. **Off**: flat dark grey (#2C393F in 2024, #303135 in 2026) with an empty slider track. **On**: a soft multi-stop gradient made of the colours of the lights that are on [S5, S8, S9].
- Until 5.12 a second line read "All lights are on" or "2 lights are on". Since then the space is empty and the card is the same height [S8 `hueblog-2024-03-Philips-Hue-App-Home-Ansicht.jpg`].

**Light tile anatomy.** A tall tile with the product glyph (bulb shape, spot, strip) and the name in its upper two thirds. The lower third is a darker band holding the switch.
- On, the tile is filled with the light's colour. Off, it is neutral grey.
- In the picker, unselected tiles are shown dimmed, and the selected one gets a 2 pt outline in its own colour [S11].
- An unreachable light shows "Unreachable" under its name [S5 `hue-com-app-colour-wheel-phone.jpg`].

---

## 3. Interaction details

**On Home**
- **Tap the card body**: opens the room ("Open a Room or Zone, tap the plus (+) icon", 5.42) [S4, S21].
- **Switch**: turns the room or zone on or off. The **master switch** in the header turns the whole home on or off.
- **Drag the slider on a wide card**: sets the room's brightness. In 2018 a haptic bump marked full brightness [S21].
- **Compact card: "tapping and holding its card and dragging up or down"** sets the brightness [S4 5.17]. Hueblog adds that this only works on rooms that are on: "Unfortunately" [S9].
- **Edit Home**: "…" → "Edit 'Home' tab". This screen offers drag to reorder, select and **Hide** or **Unhide** (5.21), "Cards" for the card size (5.17), Bridge names as headings (5.37), and "Done" [S4, S9].
- **Settings → App preferences** can hide the master switch (5.42), the shop shortcut, and the floating search or AI button (5.63) [S4, S16].

**In a room**
- **Tap a light tile**: opens that light's colour picker. It does **not** toggle the light; the switch on the tile does that [S4 5.13 and 5.62: "tap a light card → … icon"].
- **Tap and hold a light tile, then move up or down**: sets brightness. This arrived in 4.1 (Jul 2021): "hold your finger down on a switched-on lamp … move your finger up or down" [S10].
- **Tap a scene tile**: recalls the scene.
  - A pencil next to the active scene edits it, and from 5.14 changing any light offers "Save" as a new scene [S4].
  - "…" on a scene card offers Share and Add to Apple Home [S4].
  - Drag a scene onto another to group them (4.35) [S4].
- **Edit mode**: "…" → "Edit room". It reorders lights and scenes (4.1), multi-selects lights to move, delete or set their power-on behaviour, sorts alphabetically, and orders the four sections [S4, S14].

**In the colour picker**
- **Drag a pin** to change that light's colour. In 2018 the bulbs changed only on release, which "makes it harder to dial in a color with the precision that I'd like" [S21]. No later source says whether that changed.
- **Grouping**: drag pins onto each other, then "tap an empty area in the colour picker wheel". The group then shows a number ("3") and moves as one. Tap a member to take it out [S10, `hueblog-2021-07-Philips-Hue-Color-Picker.jpeg`]. Hueblog: "This small change almost drove me to despair" [S10].
- **Brightness**: the brightness pill. **Modes**: the swatch pill. **Light settings**: "…" [S4, S11].

**Discovery and help**
- Search (5.23) finds rooms, zones, lights and scenes [S4].
- The AI assistant can be typed to or spoken to. It recommends or generates scenes, and creates automations from a description [S4]. "Custom AI Behaviors" need a Bridge Pro (6.4.0) [S1].

---

## 4. Colour, imagery and typography

### 4.1 How the UI colour follows the light colour
This is the app's signature, seen across the captures [S1, S5, S8, S9, S11]:
- **Room and zone cards** fill with a gradient built from the actual colours of their lights. A pink-and-orange living room reads as pink and orange before you read its name. Warm white rooms turn gold or cream, and off rooms stay neutral.
- **The room header** in the room view carries the same gradient [S1 `appstore-iphone-03`].
- **Light tiles** take their light's colour. **Pins** on the wheel are filled with it. The **picker background** glows faintly with the chosen colours (purple on the left, teal on the right in [S11]).
- **The Home background** picks up a soft glow of the lights that are on [S9 `hueblog-2024-05-Philips-Hue-Kompaktansicht-aktivieren-1.jpg`]. Notebookcheck reports that 5.48 changed "the background color of the app" [S12]. Since then Home measures about #292823 [S19] and the room view about #1A1B1F [S14].
- **Brightness is not shown by colour.** In the store set, Living room at about 30 % is as saturated as Backyard at about 80 %. Only the slider thumb shows the level [S1 `appstore-iphone-02`].
- **Text adapts, but not reliably.** Philips' own Home image uses dark text on pale Kitchen and Bedroom cards (7.6 : 1) [S5 `hue-com-app-home-rooms.jpg`]. The "HUX test" image on the same page sets **white text on pale gold**, which measures **about 1.6 : 1** for the name and 1.9 : 1 for the status line [S5 `hue-com-app-home-hux-test.jpg`]. White text on mid tones measures 2.8–3.3 : 1: on cyan (#32A8B6), orange (#D77617) and lilac (#BC72D1) [S5, S9]. These values come from JPEG samples, so they are approximate, but all of them are below 4.5 : 1.

### 4.2 Palette and chrome
- **Dark only.** Every public capture is dark, and I found no documented light theme.
  - 2024: blue-black surfaces (#16272F, cards #2C393F).
  - 2026: neutral graphite (#1A1B1F page, #303135 tiles) [S8, S14].
- **One accent: saturated blue** (#0069F9 in 2024, #2A64EC in 2026). It marks switches on neutral surfaces, the master switch, "+" and primary buttons. On coloured cards the switch drops the blue and becomes a translucent tint of the card [S9, S14, S15].
- **Warning colours**: red for "Batteriestand kritisch" ("battery critical") and orange for an alarm subtitle [S13, S8].
- **Premium marks**: a diamond icon marks Secure-plan features [S13].

### 4.3 Imagery and icons
- Scenes use **round photo thumbnails** (palm at dusk, aurora, lake) or round colour swatches for the default whites (Bright, Dimmed, Nightlight) [S5, S1].
- Explore and the store use lifestyle photography. Rooms never carry photos.
- Room and device icons come from one filled glyph set: sofa, pot, fork and knife, bed, door, desk chair, and bulb shapes per product.

### 4.4 Typography
- A sans family throughout. Section headers, tab labels and buttons are **uppercase and tracked**: "MY SCENES", "SAVE TO MY SCENES", "SET ONCE".
- MacStories objected to the lack of title case in 2018 [S21], and it persists.
- The home title has used a new, wide display face since 5.48 [S12]. Hue has not published the face's name.
- Hue's German Home title reads "Zuhause" in Hueblog's captures [S15, S19], the same word as our working title.

---

## 5. Motion

Little is documented publicly. What is documented:
- **Haptics.** A bump at full brightness on a room slider and when a pin is pulled out of a group (2018) [S21]. No later source describes haptics.
- **Light transitions.**
  - Dynamic scenes "slowly transition" between colours (4.4). "The speed of the transitions will be subtle, but speed control will come in a future update" (4.7) [S4].
  - Go to sleep and Wake up "let the lights automatically dim as you drift off, and then brighten gently in the morning" [S5].
- **Intro screen.** A colourful intro screen came with 5.48 [S12].
- **Preview card.** The scene preview is a card over the dimmed gallery. This is seen in a still screenshot only, so how it moves is not documented [S1 `appstore-iphone-04`].
- **Live feedback.** While configuring automations or accessories, scenes used to be previewed on the real lights. 5.49 made this optional because it was "annoying" [S4].

No public source describes the card-to-room transition, shared elements, or how reduced motion is handled.

---

## 6. Empty and error states (as documented)

- **Light unreachable**: "Unreachable" under the light's name, with the tile dimmed [S5]. Since 5.47 the light's settings screen shows how to reconnect it, and since 5.53 the same applies to switches and sensors [S4].
- **Battery**: "Batteriestand kritisch" ("battery critical") in red on the device tile [S13].
- **Nothing happening** is shown in calm words:
  - "No events detected." [S1]
  - "Timeline — Nothing new", "Devices — Everything OK" [S1 `appstore-iphone-06`]
  - An alarm has a short headline and an orange subtitle [S8]
- **Room status** used to be "All lights are off", "2 lights are on" or "All lights are on". It was removed in 5.12 without a release note [S8].
- **Bridge connection**:
  - The FAQ opens with "My Philips Hue app is having trouble connecting with my lights, how to resolve?" [S6].
  - After 5.69, some users had to press the bridge button again after every app restart. Hueblog suspects that it hit users not signed in with a Hue account [S17]. 5.69.1 "Fixed an issue where users were required to reconnect to their bridge" [S1].
  - In Nov 2026 reviews, the app "just hangs at the splash screen" [S3 us 2026-11-24, us 2026-11-26, gb 2026-11-22].
- **Missing hardware**: "Some features require a Hue Bridge" [S1]. A Bluetooth user found repeat times "padlock[ed] and to unlock you must buy a Phillips Bridge" [S3 gb 2026-10-10].
- **Empty**:
  - The Sync tab offers "Let's go" when nothing is set up [S17].
  - Rooms and zones can be moved to a "Hidden" section [S4 5.21, S17].
  - Hue automatically suggests creating zones so that scenes are not missed: "You can always hide these new zones" (5.43) [S4].

---

## 7. What it does best (transferable to an Android app)

1. **The card is the light.** A room card's whole surface is the mix of its lights' real colours, and off is neutral. Across a room you see which rooms are on and roughly how they look, without reading [S5, S8, S9].
2. **Room-level control without opening the room.** Each card carries open (tap), on/off (switch) and brightness (slider, or press and drag on compact cards), so a room can be switched and dimmed without leaving Home [S4, S9].
3. **One pin per light on one wheel.** The pins are filled with the light's colour and marked with its product glyph. The whole room's colour is visible and editable in one place, and gradient strips get one pin per segment [S4, S11].
4. **Pickers follow capability.** White-only bulbs get only whites [S21]. The scene wheel limits colours to the active scene's palette, so you can adjust "without changing the character of the scene" [S11].
5. **Whites are named by purpose.** The Defaults are Bright, Dimmed and Nightlight; Relax, Read, Concentrate and Energize correspond to about 2,250 K, 2,900 K, 4,350 K and 6,400 K [S5, S11]. No user needs to know a Kelvin value. No capture of the official app shows one, and Hueblog points readers to a third-party app (iConnectHue) to read it [S11].
6. **Try before you keep.** A scene preview offers "SET ONCE" or "SAVE TO MY SCENES" and a shuffle of its colours, so experimenting creates no clutter [S1, S4].
7. **One place to tidy Home.** "Edit 'Home' tab" combines reorder by drag, hide and unhide, card size and "Done". "Edit room" → "Order" reorders the room's sections [S4, S9, S14].
8. **Calm, specific nominal states.** "No events detected", "Nothing new", "Everything OK" [S1]. Unreachable and low-battery states sit on the tile itself, and the settings screen explains how to fix them [S4, S5, S13].
9. **Switches recede on colour.** On a coloured card the switch is a translucent tint, not a second accent fighting the light colour. Blue appears only on neutral surfaces [S9].

## 8. Where it fails (with evidence)

1. **Upsell and adverts on the control surface.**
   - Since Feb 2026 a shopping-cart icon sits next to the master switch [S15].
   - In Nov 2026 a promotion banner appeared on Home ("35 % off a dimmer switch"). Settings have no switch for it, and Hueblog asks: "But does it really have to be on the home screen? That's where you usually just want quick access to controlling the lights." [S19]
   - Reviewers: "Neuerdings muss man in der App Werbung wegklicken … um die Geräte steuern zu können" ("you now have to dismiss adverts … before you can control your devices") [S3 de 2026-11-24, 1*]. "Ad banner = unusable … The 'x' button to remove the ad doesn't currently work in iOS 27" [S3 gb 2026-09-28, 1*].
   - Feature gates are marked in the UI: Secure-plan diamonds [S13], Bridge-only padlocks [S3 gb 2026-10-10], and Bridge Pro exclusives (MotionAware, SpatialAware, Custom AI Behaviors) [S1, S4].
   - Rating prompts ignore the system setting: "I have in app ratings turned off. This app disrespected that" [S3 us 2026-11-21]. "STOP ASKING ME TO RATE" [S3 gb 2026-09-18].
2. **Complexity creep.**
   - Home now holds a security card, a shop icon, an advert, a master switch, a Bridge group and an AI button. A room holds four sideways-scrolling or listed sections plus an AI button [S14, S15, S16, S17, S19].
   - Hue's own remedy has been to add switches that remove its own additions: master switch (5.42), shop shortcut and AI button (5.63) [S4, S16].
   - Reviewers: "etwas überladen und zu undurchsichtig bei den Einstellungen" ("somewhat overloaded and too opaque in its settings") [S3 de 2026-11-20]. "Usability hat noch viel Luft nach oben … Der gesamte Flow ist holprig. Auch nach Jahren der Nutzung" ("usability has a lot of room to improve … the whole flow is bumpy, even after years of use") [S3 de 2026-11-25]. "ziemlich kompliziert aufgebaut" ("quite complicated in structure") [S3 de 2026-11-24].
3. **Tap does the wrong thing and gestures are hidden.**
   - Tapping a light tile opens the colour picker instead of switching the light: "Why isn't the main function clicking to turn on the light instead of changing colors?" [S3 us 2026-11-21].
   - Dimming a light means press, hold, then drag vertically. Nothing on the tile shows this, and on compact room cards it does not work when the room is off [S9, S10].
   - The visible slider thumb is about 16 pt [measured, S8]. An older Play review: "Too many clicks to get to the color wheel … sliders have a small target area, sliders won't move a tiny increment" [S2, 2021].
4. **One colour for a group is fiddly.**
   - Grouping needs stacking pins and then tapping empty space [S10].
   - Reviewers: "Alleine das Umstellen der Farbe von einzelnen Lampen ist so umständlich geworden" ("just changing the colour of single lamps has become so cumbersome") [S3 de 2026-11-18]. "I could not set the color globally so the mismatch makes it basically useless … If you just want the simple colors of natural light sources like the sun or a candle … you will have trouble finding it" [S3 us 2026-11-18].
5. **Information removed, space kept.**
   - 5.12 removed the "2 lights are on" line but kept the card height. Readers: "Now I have to open each room to check this. It also looks silly with all the extra space"; "I hate it."; "Bring back the original layout. That information and knowing how many lights are on is super useful." [S8].
   - Wide cards still show only four or five rooms per iPhone screen [S8, S9].
   - A 2026 reviewer adds: "The inability to arrange lights in a room (placement) of light controls on screen is very annoying" [S3 gb 2026-11-20].
6. **Legibility.**
   - White names on pale light colours measure about 1.6 : 1, and 2.8–3.3 : 1 on mid tones (§ 4.1).
   - Tab labels are about 7–8 pt uppercase, and section headers about 10–11 pt uppercase (§ 2).
   - The colour of the card changes with the lights, but the text colour does not always follow.
7. **A dangerous one-tap switch.** The master switch sits in the header next to "…". Hue's own release note: "Keep accidentally turning off all the lights and leaving others in the dark? You can now hide the Home on/off switch" (5.42) [S4].
8. **Slow or broken first screen.**
   - "The app takes longer to make the options available than before as if it wants to call some remote server before it makes the light controls available … the UI was friendlier & zippy in the past" [S3 gb 2026-11-20].
   - "The newest version just hangs at the splash screen" [S3 us 2026-11-24].
   - After an update the bridge had to be re-paired after every cold start [S17].
9. **Mixed languages.** In the German UI, Hueblog's capture shows "Blackout zones", "Black out part of your camera's field of view" and "Enabled" in English next to German strings [S13]. The German advert says "Dimmer switch" [S19].

---

## Lessons for Zuhause

- **Fill light and room cards with the real light colour, but compute legibility on the rendered card.**
  - Use a gradient of the colours of the lights that are on, with chroma capped and neutral when off.
  - Choose text and icon colour per card from the worst spot of that gradient. Hue's white-on-gold measures 1.6 : 1, where the brief needs 4.5 : 1.
  - Show brightness in the fill too (for example, tone follows level), since Hue's 30 % and 80 % rooms look the same.
  - Decide explicitly how the light colour relates to the single accent. In Hue the switch on a coloured card becomes a translucent tint, so the light colour is content and the accent is never mixed into it.
- **Tap toggles; drag sets brightness anywhere on the card.** No 16 pt thumb and no hidden press-and-hold. Dragging must also work from off: drag up from 0 turns the light on, which Hue's compact card does not allow. Show the percentage while dragging, with a haptic tick at 0 %, 100 % and each tenth.
- **Never open colour on tap.** Colour and temperature belong in the sheet, opened from its own visible target on the card. It cannot be a long press, because the brief gives long press to edit mode. Hue's most confused review asks why a tap changes colour instead of switching the light.
- **Make the light sheet follow capability, whites first.**
  - Read `supported_color_modes` and `min/max_color_temp_kelvin` from Home Assistant [S22], and show only what the light can do.
  - Lead with three or four large named white swatches (warm to cool, as Hue's Relax, Read, Concentrate, Energize). A temperature strip and a colour wheel follow, with no Kelvin numbers.
  - Apply changes live while dragging, throttled, not only on release.
- **Let a room set one colour in one move.** In the room's sheet, the room light control sets all colour-capable lights together. Per-light colour lives in that light's own sheet. Never use Hue's stack-the-pins-then-tap-empty-space grouping.
- **Keep the room card's status line.** Show "2 of 5 on" (the brief's lights-on count) and temperature. Hue removed its count, left the space empty, and readers complained that they had to open every room.
- **No home-wide "all off" behind a casual tap.** Hue had to add a setting because people kept switching off everyone's lights. Zuhause's tappable status line ("4 lights on") leads to the lights. Any all-off action needs press and hold, like the brief's lock.
- **Home holds only what the brief lists.** No shop, adverts, upgrade badges, AI button, rating prompt or security card. Hue needed three settings toggles to strip its own Home and still shows adverts on it.
- **Inside a room, show every light without sideways scrolling.** Hue's rows show 3½ tiles and hide the rest off-screen. Use a wrapping grid in calm groups, lights first, with an order that edit mode can change, as Hue's "Order" does.
- **Write small, calm, local copy at readable sizes.**
  - Model nominal states on "No events detected" and "Everything OK". Put unreachable, unavailable and low-battery states on the card itself, with the fix one tap away in the sheet.
  - No uppercase micro-labels: Hue's tab labels are about 7–8 pt.
  - Write German as German, never leaving English strings in it.
  - Show the last known state at once on cold start. Hue's splash-screen hangs are among its most recent 1-star reviews.

---

## Sources

- [S1] App Store listing, Philips Hue (description, ratings, version history 5.62.0–6.6.0, iPhone screenshots): https://apps.apple.com/us/app/philips-hue/id1055281310 ; metadata: https://itunes.apple.com/lookup?id=1055281310&country=us
- [S2] Google Play listing (4.4 stars, 163K reviews, 10M+ downloads, "In-app purchases", updated Nov 11 2026, screenshots, three "most relevant" reviews from 2019–2021): https://play.google.com/store/apps/details?id=com.philips.lighting.hue2&hl=en_US
- [S3] App Store customer reviews, most recent, pages 1–5 each (750 reviews, 17 Sep–28 Nov 2026): https://itunes.apple.com/us/rss/customerreviews/page=1/id=1055281310/sortby=mostrecent/json , https://itunes.apple.com/gb/rss/customerreviews/page=1/id=1055281310/sortby=mostrecent/json , https://itunes.apple.com/de/rss/customerreviews/page=1/id=1055281310/sortby=mostrecent/json
- [S4] Philips Hue release notes, iOS (4.0, June 2021 – 5.70, June 2026): https://www.philips-hue.com/en-us/support/release-notes/ios ; Android: https://www.philips-hue.com/en-us/support/release-notes/android
- [S5] Philips Hue, "The Philips Hue app" (copy and app images, including the Home, "HUX test", colour wheel and scene gallery images): https://www.philips-hue.com/en-us/explore-hue/apps/bridge
- [S6] Philips Hue support, Hue app FAQ topic: https://www.philips-hue.com/en-us/support/topic/philips-hue-app/100060
- [S7] Signify press release, 3 June 2021, "Signify launches new and future-ready Philips Hue app": https://www.signify.com/global/our-company/news/press-releases/2021/20210603-signify-launches-new-and-future-ready-philips-hue-app
- [S8] Hueblog, 12 Mar 2024, "Not a mistake, but intentional: Cleaned-up home page in the Hue app" (status line removed in 5.12; before/after captures; reader comments): https://hueblog.com/2024/03/12/not-a-mistake-but-intentional-cleaned-up-home-page-in-the-hue-app/
- [S9] Hueblog, 23 May 2024, "This is the new compact view in the Philips Hue app" (wide vs compact captures; press-and-drag brightness): https://hueblog.com/2024/05/23/this-is-the-new-compact-view-in-the-philips-hue-app/
- [S10] Hueblog, 15 Jul 2021, "Philips Hue version 4.1 with many small innovations released" (hold to dim; reader comments): https://hueblog.com/2021/07/15/philips-hue-version-4-1-with-many-small-innovations-released/ ; Hueblog, 17 Jul 2021, "Philips Hue 4.1: Group lamps and control them together": https://hueblog.com/2021/07/17/philips-hue-4-1-group-lamps-and-control-them-together/
- [S11] Hueblog, 13 Feb 2024, "Philips Hue introduces third colour wheel for scenes" (picker captures): https://hueblog.com/2024/02/13/philips-hue-introduces-third-colour-wheel-for-scenes/ ; Hueblog, 14 Feb 2024, "Displaying the exact colour temperature for Philips Hue in Kelvin": https://hueblog.com/2024/02/14/displaying-the-exact-colour-temperature-for-philips-hue-in-kelvin/
- [S12] Hueblog, 5 Aug 2025, "The Philips Hue app gets a new icon": https://hueblog.com/2025/08/05/the-philips-hue-app-gets-a-new-icon/ ; Notebookcheck, 6 Aug 2025, 5.48 ("the font used for the name of your home and the background color of the app have been changed"): https://www.notebookcheck.net/Philips-Hue-releases-new-update-with-tailored-lighting-recommendations.1081315.0.html
- [S13] Hueblog, 15 Oct 2025, "Philips Hue 5.53 app update provides a better overview" (devices in rooms; German UI capture): https://hueblog.com/2025/10/15/philips-hue-5-53-app-update-provides-a-better-overview/
- [S14] Hueblog, 9 Feb 2026, "Automations and timers now in room view" (room view and "Reorder" captures): https://hueblog.com/2026/02/09/automations-and-timers-now-in-room-view/ ; Notebookcheck, 9 Feb 2026: https://www.notebookcheck.net/Philips-Hue-quietly-rolls-out-useful-new-tool-in-app.1222708.0.html
- [S15] Hueblog, 11 Feb 2026, "Remove the shopping cart icon from the Hue app home screen": https://hueblog.com/2026/02/11/remove-the-shopping-cart-icon-from-the-hue-app-home-screen/
- [S16] Hueblog, 19 Mar 2026, "Philips Hue 5.63: AI assistant can now be completely disabled": https://hueblog.com/2026/03/19/philips-hue-5-63-ai-assistant-can-now-be-completely-disabled/ ; Notebookcheck, 19 Mar 2026: https://www.notebookcheck.net/Philips-Hue-releases-app-update-with-new-customization-feature.1255026.0.html
- [S17] Hueblog, 10 Jun 2026, "Philips Hue 5.69: Sports Live and the new Bridge zone now available": https://hueblog.com/2026/06/10/philips-hue-5-69-sports-live-and-the-new-bridge-zone-now-available/ ; Hueblog, 12 Jun 2026, "Philips Hue loses connection to the bridge after update": https://hueblog.com/2026/06/12/philips-hue-loses-connection-to-the-bridge-after-update/
- [S18] Hueblog, 3 Sep 2026, "Philips Hue 6.0: Update smoothes the way for the future": https://hueblog.com/2026/09/03/philips-hue-6-0-update-smoothes-the-way-for-the-future/
- [S19] Hueblog, 24 Nov 2026, "What do you think of the ads in the Philips Hue app?" (capture of the Home advert): https://hueblog.com/2026/11/24/what-do-you-think-of-the-ads-in-the-philips-hue-app/
- [S20] Hueblog, 2 Apr 2026, "Hue suggestion: camera preview in room view" (only the statement about the revamped room view is used; its image is a mock-up and is not kept): https://hueblog.com/2026/04/02/hue-suggestion-camera-preview-in-room-view/
- [S21] MacStories, John Voorhees, May 2018, review of Hue app 3.0 (historical: haptics, colour applied on release, white-only picker, uppercase buttons): https://www.macstories.net/reviews/philips-hue-app-update-enhances-light-management-and-adds-30-new-designer-scenes/
- [S22] Home Assistant developer documentation, light entity (`supported_color_modes`, `min_color_temp_kelvin` / `max_color_temp_kelvin`, brightness 1–255, effects): https://contributors.home-assistant.io/core/entities/light/ (redirected from https://developers.home-assistant.io/docs/core/entity/light/)

## Evidence files (`philips-hue/`)

- `appstore-iphone-01…09.jpg`: App Store screenshots [S1]. These are the older marketing set, so use them for structure only.
- `play-01…08.jpg`: Google Play phone screenshots [S2]. They are the same set in Android frames.
- `hue-com-app-*.jpg`: images from Philips Hue's app page [S5]:
  - `home-rooms` (Home with zones and rooms; dark text on pale cards)
  - `home-hux-test` (white text on gold cards)
  - `home-card-callout`
  - `colour-wheel-phone` ("Unreachable" tile)
  - `colour-wheel-banner`
  - `scene-gallery-*`
  - `android-widget`
  - `automation-*` and `wakeup-automation`
- `hueblog-2024-03-*`: before and after the status-line removal, and a 3× crop of one room card used for card measurements [S8].
- `hueblog-2024-05-*`: wide and compact Home, and the "Edit 'Home' tab" flow [S9]. Used for Home measurements.
- `hueblog-2021-07-Philips-Hue-Color-Picker.jpeg`: a grouped pin showing "3" [S10].
- `hueblog-2024-02-Philips-Hue-Color-Picker-three-wheels.jpg`: the current picker, with mode pill, brightness pill and light tiles. Used for picker measurements [S11].
- `hueblog-2025-10-Philips-Hue-App-5-53.jpg`: room view with devices, a battery warning, and mixed-language settings [S13].
- `hueblog-2026-02-Hue-Rooms-Automations.jpg`: the 2026 room view and section reorder. Used for room measurements [S14].
- `hueblog-2026-02-Hue-Shop-Shortcut.jpg`: shopping-cart icon on Home [S15].
- `hueblog-2026-11-Werbung-Hue-App.jpg`: advert banner on Home [S19].
- `appstore-version-history.txt`: release notes 5.62.0–6.6.0 [S1].
- `store-reviews-2026.txt`: the 750 App Store reviews and 3 Play reviews quoted above, with reviewer names removed [S2, S3].
