# Reference study: IKEA Home smart (with DIRIGERA hub)

Studied 2026-11-30 from public material only: store listings and their screenshots, IKEA support pages, IKEA videos, the IKEA newsroom, press reviews and store reviews. I did not use the app hands-on. Sources are numbered [S1]...[S20] at the end, and screenshots are saved next to this file in `ikea-home-smart/` for internal study.

**Version studied.** iOS 1.75.0 (16 Nov 2026) and Android updated 13 Nov 2026 [S1, S2]. Ratings are 4.4 from 1,413 ratings on the US App Store [S1] and 3.7 from 10.1K reviews with 1M+ downloads on Google Play [S2]. Since late 2025 the release notes mostly say "squashing bugs, fixing translations". The feature releases in that time were Matter support (1.57.0, Nov 2025), sensor history (1.60.0, Dec 2025) and "smart actions" on sensor thresholds (1.71.1, Sep 2026) [S1]. Earlier additions include adaptive lighting (Dec 2024) [S18] and an Apple Watch app (1.43.0, Feb 2025) [S17].

**Stated intent.** IKEA says it aimed to "create a simple and intuitive digital experience" and "an inclusive experience", because "a majority of the users observed in their homes perceived smart products as complicated" [S11]. In 2025 it described its focus as "keeping things simple from setup to daily use" [S12].

**How reliable the evidence is.**
- The current store screenshots are retouched marketing images: tilted phones, cropped, with added grain and glow. iPad frames in them are dated "Tue 30 Jan" and "Wed 31 Jan", which points to 2024.
- The only flat, unretouched phone screenshots are from The Verge's 2022 launch review, shot in dark mode on iOS [S13].
- IKEA's own support photos show the current light-mode Home on both iPhone and Android [S20].
- All measurements below come from the 2022 Verge screenshots (1125 px wide = 375 pt at 3x; 1 pt is taken as about 1 dp). The user's text-size setting in those screenshots is unknown, so treat every size as an approximation.
- Where public material does not document something, this study says so.

---

## 1. Structure of the main screens

### 1.1 Navigation
- **Bottom bar with four tabs, icons only and no labels** (all phone screenshots [S1, S2, S13, S20]):
  - Home (house icon)
  - All products (two stacked rectangles)
  - Scenes (a four-point sparkle)
  - Settings or profile (person icon)
- IKEA's product guide names these tabs "home", "all products", "scenes" and "settings". "Settings" gives "quick access to How-Tos and support" [S7].
- The 2024 iPad screenshots show a different layout: a "Rooms | Products" segmented tab at the top of Home, a notification bell and "+" at the top right, and only three bottom icons (Home, Scenes, Profile) [S1: `appstore-ipad-09-Home.jpg`, `appstore-ipad-11-Control.jpg`].
- Depth: Home → Room → product or product-group screen → individual product. A light group opens as "Lights · Kitchen" with a "3 products" chip that leads one level further down [S1: `appstore-iphone-04-Control.jpg`]. So the app has **three to four levels** in total.

### 1.2 Home, top to bottom
Sources: [S1 `appstore-iphone-02-Home.jpg`, `appstore-iphone-07-Rooms.jpg`; S20 `ikea-support-app-photo.jpg`, `ikea-support-setup-step2.jpg`; S13 `verge-2022-dirigera_home.jpeg`].
1. **Header.** The home's name ("My Home" in IKEA's images, "DirigeraHome" in The Verge's) on the left and a "+" on the right. The "+" adds products, rooms and scenes: "This is also where you add new products, rooms, and scenes" [S1]. There is no greeting, no status line and no weather.
2. **Pinned scenes.** A horizontal row of large rounded chips. Each chip has a circular icon well and the scene name, plus the time when the scene is scheduled ("Leave home 14:00"). The row scrolls sideways and the next chip peeks at the edge. These are scenes the user has pinned ("Scenes can be pinned to the top of the homescreen" [S13]).
3. **"Rooms" section heading.**
4. **Room tiles** in two columns. Since about 2024 the grid is **staggered (masonry)**: a tile's height follows the number of control buttons it holds, so a room with no controllable products ("Gaming room") is a short tile with just icon and name [S1, S20]. In the 2022 version all tiles were the same size in a uniform grid [S13].
5. **Floating mini player** above the tab bar while a speaker plays. It shows album art, the room ("Living room + 1"), the track and a pause button, on a frosted bar. A full-screen player with a collapse chevron also exists, which suggests the bar expands into it [S1 `appstore-iphone-06-Music.jpg`].
6. What is **not** on Home: individual devices, sensors, temperature, weather, energy and alerts. The home screen is rooms plus pinned scenes, and nothing else.

### 1.3 Room
- Tapping the tile body opens the room: "Click the square and you'll find more fine-tuned control over the devices within" [S13].
- The 2022 room screen [S13 `verge-2022-dirigera_living_room.jpeg`]:
  - A top bar tinted in the room colour (dark green, #234932, in dark mode) with back, the centred room name, a pencil (edit room) and "+" (add product).
  - Below it, one bordered row per **product category**, not per device:
    - "Lights 2 ⌄" with a large round brightness/on button
    - "Puppy outlet" with a power button
    - "Living Room · Paused" (speaker) with a play button
    - "Remotes 3 ⌄", which has no control
  - The chevron count expands a group into its members.
  - Row borders are drawn in the room colour on a black page.
- Grouping by category means a room with eight lamps still shows a single "Lights" row with one control. IKEA's text: "You can turn whole rooms on and off or the whole home, all at once" [S1].

### 1.4 Product and product-group screens
IKEA lists the app's scope as dimming and colour for lights, blinds, sockets with timers, speaker volume and skipping, and air purifiers [S8].
- **Light or light group** [S1 `appstore-iphone-04-Control.jpg`; S10 thumbnail `yt-ikeajp-iaUebcT6HY0-light-control.jpg`]:
  - Title "Lights · Kitchen", with the name in bold and the room in grey.
  - A chip "3 products".
  - A large **product photograph** (the real bulbs) on a soft disc tinted in the current light colour, warm yellow or pink.
  - To the right, a **vertical "comb" slider**: about 25–30 thin horizontal bars, bright up to the level and faded above, with a black pill showing "64%".
  - Below, a round black on/off button with a sun glyph.
  - At the bottom, a row of 3 to 4 colour-preset circles and a "colour wheel ›" chip for more.
- **Blind** [S13 `verge-2022-dirigera_blinds.png`]: a photograph of the actual blind, with the fabric drawn at its current position, the same vertical comb slider, and four position-preset circles ranging from open to closed.
- **Air purifier** [S1]: a product photo on a blue disc, an Off / Auto / Manual segmented control, and two round toggles below it (a child lock and one more setting).
- **Sensors** open as a sheet on iPad [S1 `appstore-ipad-11-Control.jpg`]:
  - Title, battery chip ("Moderate battery", "High battery") and product photo.
  - A state chip ("● Closed").
  - "Smart actions: When the sensor opens / closes → Add an action".
  - "Activity log" with timestamps and "View all".
  - Motion sensor: "Turn products on for 1 / 3 / 5 / 10 min" chips and "Connected products: Nothing connected right now."

### 1.5 Other tabs
- **All products**: "a total list of your smart products grouped by category". There you can "move products from one 'room' to another, turn them on/off" and check batteries [S7].
- **Scenes** [S1 `appstore-iphone-03-Scenes.jpg`, `appstore-ipad-10-Scenes.jpg`]:
  - Filter pills: All / No schedule / Time / Sunrise / Shortcut button.
  - One card per scene: name, schedule line ("06:50 · Weekdays"), a round icon button at the right that runs the scene, and a **strip of small room-colour swatches** showing which rooms the scene touches.
  - An outlined "+ Add scene" card at the end.
- **Settings**: How-tos, support and hub settings, for example "Go to hub settings in the IKEA Home smart app to reset the Thread network" [S9]. Two features are opt-in here:
  - "Control Anywhere", remote access over the internet, added in 2023 [S15]
  - "The Workshop", for beta features such as automatic screen rotation and a "Let it snow" background [S16]

---

## 2. Tile and card anatomy (measured on [S13], 375 pt-wide screen)

| Element | Measurement (pt ≈ dp) | Notes |
|---|---|---|
| Page side margin | 24 | Same margin on Home and in the room |
| Room tile | 156 wide × 132 tall (2022 uniform grid) | About 1.18 : 1, so slightly wider than tall; staggered heights since 2024 |
| Gap between tiles | 16 horizontal, 16 vertical | |
| Tile corner radius | about 16 | Continuous-looking corner |
| Tile padding | about 12 to the control buttons, about 17–21 to icon and name | |
| Room icon (top left) | about 20 wide, line icon, black | Icon sits above the name |
| Room name | about 16 pt semibold, black, one line | Ascender-to-descender height measures 15 pt |
| Control button on tile | **38 pt circle**, gap about 7 | One button per product category in the room; wraps to a second row |
| Pinned scene chip | 144 × 68, generous radius | Icon well about 44 pt circle; label about 16 pt |
| Home title | about 20 pt bold | "Rooms" heading about 18 pt semibold |
| Room row (room screen) | full width × 106–112 tall, 16 gap, about 16 radius, 1 pt border in room colour | Label about 19 pt; control circle **56 pt** |
| Tab bar | about 83 tall including the home indicator | Icons only |

Tile anatomy, top to bottom:
1. Line-art room icon, about 20 pt.
2. Room name, one line, black.
3. A row of circular category buttons: light, plug, speaker, blind, air purifier, each its own glyph. There is no temperature, no count ("2 lights on") and no status text.
4. The whole tile surface is one flat colour with a fine grain texture (in the light-mode marketing [S1]). There is no image and no gradient.

Button states on tiles:
- **On** is a solid white disc with a black glyph.
- **Off** is a disc in a darker (dark mode) or lighter (light mode) tint of the tile colour, with a muted glyph [S1, S13].
- The Apple Watch app uses the same room cards with device icons [S17]. Its brightness control is a full-height panel filled in the light's colour with the level as a label ("100%") [S1 `appstore-watch-adjust-light-level.png`]. This is the only place the app uses a whole surface to show state.

---

## 3. Interaction details

- **Tap** has two targets on each tile:
  - A **category button** acts on all products of that category in the room. "Interactive icons that let you quickly control the smart devices in each room" [S13]. "You can turn whole rooms on and off" [S1].
  - The **tile body** opens the room [S13].
  - In the room, the round button on each row toggles that group or device.
- **Long press**: no public source documents a long-press action on tiles or rows. The only long presses IKEA documents are on hardware: shortcut buttons (single, double and long press assign different scenes) and the 10-second factory reset [S9].
- **Drag for brightness**: there is no drag on Home tiles. To dim, you open the room, then the light or group screen, and drag the vertical comb slider; the percentage pill follows the finger [S1, S10]. One store review asks for quicker access: "you have to open the slow app and find the tiny button every time you want to turn on or off a light" [S3, 2026-01-01].
- **Group brightness**: dragging a group sets members towards one level. A reviewer reports that relative levels are not kept: "when the brightest lamp in the group reaches 100%, the others … continue increasing to 100% as well" [S4, 2026-04-07].
- **Haptics**: on iPhone, "Each pulse represents an action taken such as a light being turned on. You also feel a steady pulse when blinds are controlled as they slowly roll into your desired position" [S13].
- **Editing** happens in separate places, with no single edit mode:
  - The pencil in the room header edits the room's name, icon and colour [S13; S7: "personalise them with a name and colour"].
  - The All products tab moves products between rooms [S7].
  - Pinning a scene to Home uses a heart icon and a toggle in the scene menu [S13].
  - No public source documents re-ordering rooms or products. One reviewer wished to "group the lights in a room and change the order" [S4, 2024-03-22].
  - Edits are explicit forms with "Save" or "×" [S13 `verge-2022-dirigera_blinds.png`].
- **Adding**: "tap a plus sign in the top-right corner, choose the product type, and follow the on-screen instructions, which are often short video clips" [S14]. Several products can be bulk-added into one room [S13].

---

## 4. Colour, imagery and typography

- **Colour is the room's identity.** The user picks one flat colour per room from a fixed palette. Values sampled from screenshots:
  - Light mode: blue #94C2DA, green #A0B943, yellow #FFDA2A, pink #FEB6B9, red #DD5B63, plus ochre and deep green
  - Dark mode (2022): green #4F936A, greige #A69F97, terracotta #BD7451, lilac #9F99B5
  - The palette is saturated but softened by a fine grain, and black text on every sampled tile measures 5.1–13.8 : 1.
- The same room colour is reused:
  - as the room's header bar and row borders [S13]
  - as the swatch strip on scene cards [S1]
  - That makes colour a navigation cue: you learn "the green room".
- **Background and chrome stay neutral.**
  - Light mode: a white page, very light grey (about #F5F5F5) scene cards and chips, and near-black for the selected filter pill (sampled from [S1]).
  - Dark mode: pure black page, #1E1E1E chips, #373936 tab bar [S13].
  - There is no brand yellow inside the app; yellow is only one room colour. The only strong accent is black (selected filter pill, on/off button, "64%" pill).
- **Imagery is product photography, not room photography.**
  - Detail screens show a studio photo of the actual bulb, blind or purifier on a tinted disc. The disc colour mirrors the light's current colour.
  - The Control Anywhere and music screens use photographs.
  - Rooms never carry photos. There is no wallpaper or backdrop feature.
- **Icons** are one consistent line set at one weight, for furniture-like room icons (sofa, bed, desk, bathtub, hanger) and device glyphs. The Scenes tab uses a sparkle glyph.
- **Typography** is one sans family, matching Noto Sans, IKEA's brand typeface since 2019 [S19]. Bold or semibold is used for names and headings, regular for secondary text. Secondary text is grey and follows a middle dot ("Lights · Kitchen", "06:50 · Weekdays").

---

## 5. Motion

Little is documented publicly. There is no store preview video, and IKEA's how-to videos only show the app in thumbnails [S10]. What is documented:
- Animated or video onboarding: "a helpful animation guides the new lightbulb owner" [S13].
- Haptic pulses per action and during blind movement [S13].
- The light colour shows on the tinted disc behind the product photo [S10].

No public source describes the transition from tile to room, or any shared-element motion.

---

## 6. Empty and error states (as documented)

- **Empty room tile**: icon and name only, short tile [S1].
- **Empty sensor links**: "Connected products — Nothing connected right now. Connect a product" [S1].
- **Empty scenes**: an outlined "+ Add scene" card [S1].
- **Product found**: "When the IKEA Home smart app finds a product, you will get a message asking if you want to add the product to your home" [S9].
- **Offline device**: it turns grey ("a device to drop off the network and turn gray in the Home smart app" [S13]).
- **Low battery**: notifications and battery chips [S6, S1].
- **Hub not reachable**: users report "hub not connected" or "hub not found" on opening the app, then success after a restart [S3 2025-10-22, S4 2026-01-20]. They also report a message to be "on the same WiFi as the DIRIGERA hub" [S2]. IKEA's own FAQ answers with a restart ritual: "restart … Wi-Fi router … DIRIGERA hub … mobile phone" [S9].
- **Hub status** is shown by lights on the hub itself, not in the app; "double-blinking white" means "No internet, but local control still works" [S6].

---

## 7. Onboarding

1. Connect the hub to power and to the router by Ethernet, and wait for the light. Then open the app, tap "Add hub" and follow the steps [S6].
2. **Every room is created by hand**: "You add the rooms you want, and personalise them with a name and colour" [S7]. Nothing is inferred.
3. Each product is added with a guided, video-led flow. For example, "Play the video and follow along … Follow the rhythm in the video to turn your light on and off", ending in a confirm button worded as the observed result: "The light is blinking →" [S13 `verge-2022-dirigera_light_add.jpeg`]. Matter products use a QR code and a 15-minute pairing window [S6, S9].
4. Remote access ("Control Anywhere") is opt-in and, according to one user, not offered during setup: "the WiFi setting is not done automatically nor was it mentioned during set up process" [S4 2025-04-27]. Lock-screen widgets for scenes require e-mail registration [S5 2026-09-13].

A reviewer with 15 years of home automation praised the guidance but wished for "an expert mode to bypass all the handholding after adding the first few devices" [S13].

---

## 8. What it does best (transferable to an Android app)

1. **One flat colour per room as identity.** The colour carries across the tile, the room header, row borders and scene swatches. You find a room by colour before you read its name. It is cheap, calm and works without any photo [S1, S13].
2. **The room tile shows categories, not devices.** One circle per category (lights, blinds, speaker, plug) acts on the whole room. A room with nine lamps is still one tap [S1, S13].
3. **Very few words.** Home has a title, scene chips, room names and nothing else: no counts, no status text, no sensor values. This is the "calm" users and press notice [S13, S14].
4. **A binary, legible on state.** On is a solid white disc with a black glyph; off is a tonal disc. It is readable at a glance from across a room [S13].
5. **Staggered tile height follows content.** Empty rooms shrink instead of showing empty space [S1, S20].
6. **Haptics as confirmation.** One pulse per action, and continuous pulses while a blind moves, so the hand feels a state change happen [S13].
7. **The detail screen shows the real thing.** A photo or illustration of the actual product, coloured by its current light colour, with one large vertical slider and a few presets. Fine control lives one level down, so Home stays simple [S1, S10].
8. **Onboarding instructions are video, worded as observations.** "The light is blinking →" lets the user confirm what they see instead of answering a technical question [S13, S14].
9. **The scene card shows its reach.** Room-colour swatches tell you at a glance which rooms a scene changes [S1].

## 9. Where it fails (with evidence)

1. **Nothing sets itself up.** Rooms, room colours, icons and the placement of every product are manual [S6, S7]. Users report that edits do not stick: "Device renaming and room colour changes etc. won't save and keep reverting" [S4 2026-03-26]; "You create rooms and scenes. Come out of app and nothing is saved" [S4 2026-01-21].
2. **Too few controls on Home for daily use.**
   - There is no brightness on the tile and no single-device favourites, so dimming takes three levels.
   - Users ask for shortcuts: "you can't just create a toggle and use it as an icon or widget … find the tiny button every time" [S3 2026-01-01].
   - Widgets need an account: "Registrierungszwang ohne technischen Grund" ("registration required for no technical reason") [S5 2026-09-13]. They also work unreliably [S4 2026-01-20].
3. **Small tap targets.** Tile buttons measure about 38 pt, below the brief's 48 dp minimum (and Apple's 44 pt). One reviewer: "you click on a fixture and it selects another one" [S3 2026-09-26].
4. **A weak on state on pastel tiles.** A white disc against the tile measures 1.37 : 1 on yellow, 1.67 : 1 on pink and 1.91 : 1 on blue (sampled from the retouched [S1] images, so approximate), below the 3 : 1 that WCAG 1.4.11 asks for non-text indicators. "On" is then signalled only by a small fill difference, with no second cue.
5. **Connection friction is the top complaint.**
   - "Every time I open the app it will say my hub isnt connected, restart the app and wow magically it is connected" [S3 2025-10-22].
   - Remote access is a separate opt-in that setup never mentions [S4 2025-04-27].
   - IKEA's documented remedy is to reboot the router, the hub and the phone [S9].
   - There is no in-app explanation of local versus remote; the hub's light ring carries status [S6].
6. **Information is hidden too deep or too rounded.** "The app has a single screen where you can see the values with more than 0 decimals, the rest of the app just shows me '19', '20', or '21' … the useful screen is the one that takes the most taps to get to" [S5 2026-04-12, in English].
7. **Confusing naming.** Schedules live under "Scenes": "bis man erst mal gefunden hat, dass es 'Szenen' sind?? wieso nicht einfach … 'Zeitplan'?" ("until you finally find out they're 'scenes'?? why not just 'schedule'?") [S5 2026-03-04]. The tab bar has no labels at all [S1, S20], and "very confusing and not intuitive at all" [S3 2026-09-13].
8. **Inconsistent components and editing bugs.**
   - "Sometimes the app uses a filled circle to show that an item is selected, and sometimes it uses an open circle. Pick one" [S13].
   - Unpinning a scene changed the heart but not the toggle [S13].
   - "When editing the name of an item both the keyboard and the icon menu appear. The name field then disappears off the top of the window" [S4 2024-10-20].
   - An offline device cannot be removed [S4 2024-06-03].
9. **Interruptions.** "to many new popups when opening the app" [S2, Nov 2026]. "notifications pop up immediately after dismissal" after analytics were added [S3 2026-02-23].
10. **Feature-thin where people expect depth.** Scenes are "not very advanced … none of the 'if XX then YY'" [S14], and the colour palette has no effects [S3 2024-12-21]. For Zuhause this is out of scope, since automation stays in Home Assistant. The lesson is not to promise depth the app does not have.

---

## Lessons for Zuhause

- **Give each room one calm colour identity.** Use it for the room card, the top of the room and anywhere the room is referenced. Generate it from the area name when no backdrop exists, because IKEA proves a flat tone looks finished without a photo. Let the user override it in edit mode.
- **Use one room-light switch per room card, acting on all lights**, as IKEA does. Unlike IKEA, add brightness by horizontal drag on the card and on light cards. Home should never need three levels to dim.
- **Show state with the whole surface, not a small disc.** IKEA's 38 pt white disc fails at 1.4 : 1 on yellow. Zuhause should fill or tint the full card for "on", which IKEA itself does on the watch. Keep every control target at least 48 dp (64 dp for primary), measured, never 38.
- **Keep Home almost wordless, but add the one line IKEA lacks.** That line is the status line ("4 lights on · Patio door open"), tappable to the devices. Do not add counts or values inside room cards beyond those the brief names.
- **Let card height follow content and skip empty rooms entirely.** IKEA shrinks empty tiles; the brief goes further and leaves rooms without controllable devices out.
- **Never make the user build rooms.** IKEA's biggest friction is manual setup and edits that do not persist. Derive rooms from areas, store only the user's changes, and make every change survive restart and reconnect. Acceptance item 6 tests exactly what IKEA's reviewers report broken.
- **Use one edit mode, not edit screens scattered across tabs.** IKEA spreads editing over a room pencil, an All products tab and a scene menu, and has no documented reordering. Long press anywhere, with move, resize, hide, rename and reset in one place.
- **Make connection invisible and honest.** Switch internal and external addresses automatically, with no opt-in. On loss, keep the last state on screen with a discreet note, never a "hub not connected" wall or a restart ritual.
- **Give one haptic tick per switch and continuous ticks while a cover or brightness moves**, as IKEA does. Respect "Remove animations" and the system haptics setting.
- **Label things plainly and avoid IKEA's naming and icon traps.** Put labels on any navigation, use a plain word where IKEA says "Scenes" for schedules, and no sparkle glyph (the brief forbids sparkle icons). Show sensor values with sensible precision on the card itself, not one level down.

---

## Sources

- [S1] App Store listing, IKEA Home smart (description, version history 1.54.0–1.75.0, ratings, screenshots): https://apps.apple.com/us/app/ikea-home-smart/id1633226273
- [S2] Google Play listing (rating 3.7, 10.1K reviews, 1M+ downloads, updated Nov 13 2026, screenshots, three reviews dated Nov 12–14 2026): https://play.google.com/store/apps/details?id=com.ikea.inter.homesmart.system2&hl=en_US
- [S3] App Store customer reviews, US feed: https://itunes.apple.com/us/rss/customerreviews/page=1/id=1633226273/sortby=mostrecent/json
- [S4] App Store customer reviews, GB feed: https://itunes.apple.com/gb/rss/customerreviews/page=1/id=1633226273/sortby=mostrecent/json
- [S5] App Store customer reviews, DE feed: https://itunes.apple.com/de/rss/customerreviews/page=1/id=1633226273/sortby=mostrecent/json
- [S6] IKEA support, DIRIGERA hub (setup steps, FAQ, hub light meanings): https://www.ikea.com/gb/en/customer-service/product-support/smart-home-dirigera-hub
- [S7] IKEA product guide, IKEA Home smart system (tabs, rooms, all products): https://www.ikea.com/be/en/product-guides/ikea-home-smart-system/
- [S8] IKEA knowledge article "What can I do in the IKEA Home smart app?": https://www.ikea.com/se/en/customer-service/knowledge/articles/10c1f7dd-g746-4g3b-8d51-d5613457bef6.html
- [S9] IKEA Home smart FAQ "Your guide to smart living" (connecting, troubleshooting, Thread reset): https://faq.homesmart.ikea.com/en and https://faq.homesmart.ikea.com/en/38
- [S10] IKEA Japan DIRIGERA support guide with four how-to videos: https://www.ikea.com/jp/en/customer-service/product-support/smart-home-dirigera-hub/dirigera-support-guide-pubd4482f90 ; videos (IKEA JAPAN channel): https://www.youtube.com/watch?v=iaUebcT6HY0 , https://www.youtube.com/watch?v=cX_57TKpF64 , https://www.youtube.com/watch?v=Hwh5r2Q5-dM , https://www.youtube.com/watch?v=fIydqaJ6l5I (thumbnails only; watch pages rate-limited)
- [S11] IKEA newsroom, 24 Oct 2022, "IKEA introduces DIRIGERA and the new IKEA Home smart app" (design intent: "simple and intuitive", "inclusive experience", users "perceived smart products as complicated"): https://www.ikea.com/global/en/newsroom/innovation/ikea-introduces-dirigera-and-the-new-ikea-home-smart-app-221024
- [S12] IKEA newsroom, 6 Nov 2025, Matter range ("keeping things simple from setup to daily use"): https://www.ikea.com/global/en/newsroom/retail/the-new-smart-home-from-ikea-matter-compatible-251106
- [S13] The Verge, Thomas Ricker, 24 Oct 2022, "Ikea Dirigera smart home review: easy to setup and use, finally" (screenshots of Home, room, add-light flow, blinds): https://www.theverge.com/23420136/ikeas-dirigera-smart-home-review-price-specs
- [S14] PCWorld, Jan Sandbladh, 9 Aug 2024, "Ikea Dirigera review: A smooth smart home onramp for newbies": https://www.pcworld.com/article/2549874/ikea-dirigera-review-a-smooth-smart-home-onramp-for-newbies.html
- [S15] Notebookcheck, 22 Aug 2023, Control Anywhere: https://www.notebookcheck.net/IKEA-Home-Smart-App-receives-new-Control-Anywhere-feature-in-update.742862.0.html
- [S16] Notebookcheck, 22 Dec 2023, multiple hubs and "The Workshop": https://www.notebookcheck.net/IKEA-Home-smart-app-now-supports-multiple-DIRIGERA-hubs.786175.0.html
- [S17] T3, 10 Feb 2025, Apple Watch app (room-based cards with device icons): https://www.t3.com/home-living/smart-home/you-can-now-control-your-ikea-smart-home-from-your-apple-watch-heres-how
- [S18] TechRadar, 5 Dec 2024, adaptive lighting in the app: https://www.techradar.com/home/smart-home/ikeas-smart-lights-now-offer-one-of-philips-hues-most-compelling-features
- [S19] It's Nice That, Aug 2019, IKEA switches its brand typeface from Verdana to Noto: https://www.itsnicethat.com/news/ikea-changes-typeface-to-noto-monotype-google-graphic-design-210819 ; IKEA tech blog on its web fonts: https://medium.com/flat-pack-tech/ikeas-web-fonts-8e3879f4ccbb
- [S20] IKEA support photos of the current app on iPhone and Android (from [S6]): https://www.ikea.com/ext/ingkadam/m/784534f5ed32f715/original/PH191147.jpg and https://www.ikea.com/ext/ingkadam/m/1aa4fea1c3b4b787/original/PE886822.JPG

## Evidence files (`ikea-home-smart/`)

- `appstore-iphone-01…07-*.jpg`, `appstore-ipad-08…14-*.jpg`, `appstore-watch-*.png`: store screenshots [S1]
- `play-phone-01…06.jpg`: Google Play screenshots [S2] (the same marketing set as iOS)
- `verge-2022-dirigera_{home,living_room,light_add,blinds}.*`: flat dark-mode screenshots used for all measurements [S13]
- `ikea-support-app-photo.jpg` (iPhone), `ikea-support-setup-step2.jpg` (Android): current Home in light mode [S20]
- `yt-ikeajp-*.jpg`: thumbnails of IKEA's how-to videos showing the light screen, Home and Scenes [S10]
- `store-reviews-2023-2026.txt`: the App Store and Play review texts quoted above, with reviewer names removed [S2–S5]
