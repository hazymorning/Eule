# Reference study: synthesis

Written 30 November 2026 for phase 1 (brief section 4, step 1). It compares the four reference studies and draws the design lessons for Zuhause. **No new research:** every fact comes from one of the studies below and keeps that study's source number. I also looked again at four of their saved screenshots side by side: IKEA's 2022 dark Home, Apple's App Store Home, Hue's compact Home and Home Assistant's 2026.1 phone Overview.

| key | study | what was studied |
|---|---|---|
| IK | [reference/ikea-home-smart.md](reference/ikea-home-smart.md) | IKEA Home smart 1.75 with the DIRIGERA hub |
| AH | [reference/apple-home.md](reference/apple-home.md) | Apple Home on iOS 27 |
| PH | [reference/philips-hue.md](reference/philips-hue.md) | Philips Hue 6.6 |
| HA | [reference/home-assistant-home-dashboard.md](reference/home-assistant-home-dashboard.md) | Home Assistant's generated Home dashboard ("Overview"), frontend `9dd88a2` and stable 2026.11.3 |

[IK S13] means source S13 of the IKEA study. Every cited source is listed with its URL at the end. The measurements are the studies' own, taken from marketing images and press captures at an unknown text size, so read them as approximate (±5 %). 1 pt ≈ 1 dp ≈ 1 CSS px. Zuhause concepts use the glossary's terms. The references' own words are kept where they describe a reference ("tile", "dashboard", "summary tile").

---

## 1. Comparison at a glance

| | IKEA Home smart | Apple Home | Philips Hue | HA Overview |
|---|---|---|---|---|
| **Self-setup** | None. Rooms, room colours and every product are placed by hand [IK S7] | A setup assistant. Rooms are made by hand. Preset scenes do nothing until edited [AH S3, S12] | Rooms and zones are made by hand ("New room or zone"). Zones are suggested since 5.43 [PH S4, S9] | Fully generated from the registries, and regenerated when they change [HA S2, S3] |
| **Home shows** | Pinned scenes, room tiles, a mini player [IK S1, S13] | Category chips, cameras, scenes, favourites, then every room with every tile [AH S1] | A whole-home switch, a security card, rooms and zones, an advert, a shop icon, an AI button [PH S1, S8, S15, S16, S19] | Welcome line, favourites, summary tiles, area cards by floor [HA S3] |
| **Status at a glance** | None | A row of chips: "Lights 3 On", "Security No Alerts" [AH S2] | None since 5.12 removed "2 lights are on" [PH S8] | Summary tiles. Security ignores open doors and windows [HA S7] |
| **Room on Home** | A colour tile with one button per product category [IK S13] | A section header in one long scroll. Room swiping was removed in iOS 16 [AH S22, S26] | A card with switch and brightness slider [PH S9] | A card with icon, name and maybe a temperature; navigation only [HA S3, S16] |
| **Depth** | 3–4 screens | 3–4 screens | 3–4 screens | 3 screens, plus sideways dashboards |
| **Device state shown by** | A 38 pt disc that turns white [IK S13] | The whole tile: dark glass when off, warm white when on [AH S16] | The whole card: grey when off, the lights' colours when on [PH S5, S9] | A 36 px icon disc only; the tile stays white [HA S14, S15] |
| **Tap on a device** | The tile body opens the room; round buttons toggle [IK S13] | The icon third toggles, the rest opens the control [AH S2] | Opens the colour picker; a small switch toggles [PH S4] | The icon quarter toggles, the rest opens details [HA S14] |
| **Brightness without opening anything** | No: three screens down [IK S1, S10] | No: full-screen control only [AH S2] | Yes, per room: a slider (wide card) or press and drag (compact card) [PH S4, S9] | In a room, a bar on the tile; a tap on the bar jumps the brightness [HA S18] |
| **Smallest key control** | 38 pt circle | 42 pt disc on a 62 pt tile | 16 pt slider thumb | 36 px disc padded to 48, on a 56 px row |
| **Worst measured state contrast** | White disc on yellow, 1.37 : 1 [IK S1] | Chip value 2.1 : 1, status text 3.3 : 1 [AH S16] | White name on gold, 1.6 : 1 [PH S5] | Amber icon on its amber disc, 1.47 : 1 [HA S14, S23] |
| **Dangerous on a tap** | None documented | Unlock from the tile icon [AH S2] | Whole-home switch next to "…" [PH S4] | A plain "Unlock" button on generated lock tiles [HA S19] |
| **Where editing happens** | 3 places: room pencil, All products tab, scene menu [IK S7, S13] | 4 places: Edit Home View, Reorder Sections, Accessory Settings, Room Settings [AH S1, S2, S3, S23] | 2 edit screens plus 3 settings switches [PH S4, S9, S14, S16] | 3 places: a dialog, Settings pages, global entity visibility; no "take control" [HA S21, S41, S51, S53] |
| **Imagery** | Product photos only; no room images [IK S1, S10] | Blurred wallpaper per home and room; ten built-in gradients [AH S3, S22] | No images; the lights' colours are the imagery [PH S5] | None; area pictures are ignored [HA S3, S55] |
| **Connection failure** | "Hub not connected" until a restart [IK S3, S9] | "No Response" and a 15-step checklist [AH S15] | Hangs at the splash screen; bridge re-pairing after an update [PH S3, S17] | "Retrying in 60 seconds…"; no last known state documented [HA S25] |
| **Grid: margin / gap / small card / radius** (measured [IK S13, AH S16, S17, PH S8, S9, HA S17]) | 24 / 16 / 156 × 132 / ≈16 | 16–20 / 10 / 174–195 × 62–69 / ≈23, continuous | 12 / 12 / 179 × 115 compact, 369 × 96 wide / ≈11 | 8 / 8 / 194 × 56 / 12 |
| **Store rating** | 4.4 US App Store, 3.7 Play [IK S1, S2] | 2.2 US App Store [AH S16] | 4.7 US App Store, 4.4 Play [PH S1, S2] | 4.3 Play, companion app [HA S59] |

## 2. What each does best, and where each fails

### IKEA Home smart
**Best**
- The calmest Home: a title, scene chips, room names and nothing else [IK S13, S14].
- One flat colour per room is the room's identity on the tile, the room header and the scene swatches. It looks finished without any photo [IK S1, S13].
- A room tile acts on categories, so a room with nine lamps is still one tap [IK S1, S13].
- One haptic pulse per action, continuous pulses while a blind moves [IK S13].

**Fails**
- Nothing sets itself up, and edits do not stick: "Device renaming and room colour changes etc. won't save and keep reverting" [IK S4].
- Brightness is three screens down, and tile buttons are 38 pt: "you click on a fixture and it selects another one" [IK S3].
- "On" is a white disc on a pastel tile, 1.37–1.91 : 1 [IK S1]. The tab bar has no labels [IK S1, S3].
- The connection fails into a "hub not connected" wall and a restart ritual [IK S3, S9].

### Apple Home
**Best**
- Rooms are the backbone and categories the status: "Lights 3 On", "All Off", "No Alerts". A tap opens exactly those devices, grouped by room [AH S2, S27].
- The whole tile flips state and reads across a room: black on the "on" tile measures 18.3 : 1 [AH S16].
- A strict two-column grid with one size rule. One physical device is one tile, even a fan with a light [AH S9].
- Blurred wallpaper and built-in gradients: a home without a chosen picture still looks finished [AH S22].

**Fails**
- The split tile: "just around 20% if the button is dedicated to turning on/off while 80% is dedicated to going into settings" [AH S28].
- Editing is spread over four places, and icons can mostly not be changed [AH S2, S10, S22].
- Rooms are demoted to a menu and room swiping is gone [AH S22, S26]. Home is one long scroll of every tile that grows without bound [AH S16].
- Glass over photos: chips measure 2.1–3.5 : 1 [AH S16, S31]. A tap unlocks the front door [AH S2]. Rated 2.2 [AH S16].

### Philips Hue
**Best**
- The card is the light: neutral when off, the mix of the lights' real colours when on [PH S5, S9].
- A room can be switched and set brighter or darker from Home without opening it [PH S4, S9].
- Pickers follow capability, and whites are named by purpose (Relax, Read, Concentrate, Energize), never shown in Kelvin [PH S11, S21].
- Calm, specific states on the tile itself: "No events detected", "Everything OK", "Unreachable" [PH S1, S5].

**Fails**
- Home fills with the app's own additions: advert, shop, AI button, security card. Settings switches exist to remove them [PH S15, S16, S19].
- A tap opens colour instead of switching: "Why isn't the main function clicking to turn on the light instead of changing colors?" [PH S3]. Brightness on compact cards is a hidden press and drag that fails when the room is off. The slider thumb is 16 pt [PH S9, S10].
- It removed the room's lights-on count and kept the empty space: "Now I have to open each room to check this" [PH S8].
- White text on pale light colours measures 1.6 : 1, and tab labels are 7–8 pt uppercase [PH S5, S9]. The whole-home switch kept turning off other people's lights [PH S4].

### Home Assistant Overview
**Best**
- Generated, plus a small stored user part. A new device appears in its room with no action [HA S2, S3, S21].
- It reads Home Assistant's own meaning: registry order, the area's temperature sensor, area through device and parent device, category `none` [HA S10, S11, S41, S54].
- Favourites are predicted on the server, per user and time of day [HA S26, S27].
- What has nothing to show is left out (weather, energy, alerts). The grammar is calm: "All off", "All secure", "All good" [HA S3, S24].

**Fails**
- Home is navigation, not status. Area cards have no switch, no count and no picture [HA S3, S16], and temperatures are missing for about half the rooms [HA S54].
- Rooms fill with noise and duplicates: window sensors twice, groups beside their members, settings-like entities as tiles [HA S4, S6, S53, S58].
- The split tile, a one-tap "Unlock", and amber on amber at 1.47 : 1 [HA S14, S19, S33].
- Editing is thin and shared: favourites only, one record for the whole household. "You can't take control of the new Overview" [HA S21, S51]. No last known state is documented [HA S25], and rooms open with an instant view swap [HA S21]. The study judges the look "a settings page"; PCWorld calls the areas "just a grid of buttons" [HA S57].

## 3. What all four have in common

- **None has both halves.** Home Assistant generates the home but looks like a settings page [HA S57]. The other three look calm but are built by hand [IK S7, AH S3, PH S9]. Zuhause's goal is the combination.
- **Every app splits its tiles into two targets, and every split draws complaints:** Apple's 20/80 [AH S28], Home Assistant's "How would you know…" [HA S33], Hue's colour on tap [PH S3], IKEA's "tiny button" [IK S3].
- **Every app is three or four screens deep.** Zuhause has two screens and a sheet.
- **Only Apple shows state with strong contrast** (18.3 : 1 on the "on" tile), and even Apple's chips and status text fall below 4.5 : 1. The worst state contrast measured in the other three is 1.37–1.6 : 1.
- **Every app spreads editing over two to four places.**
- **None documents a last known state on cold start.** Every failure is a wall, a splash screen or a terse label.
- **None documents a room transition.** Home Assistant swaps views instantly [HA S21]. Apple removed room swiping, and a 2026 reader comment still complains about it [AH S19, S26].
- **No reference needs a room image to look finished.** IKEA uses flat room colours, Hue the lights' colours, and Apple blurs its wallpaper or a built-in gradient into colour fields. Home Assistant has no images and colour only in its icons, and looks like a settings page.

---

## 4. Lessons for Zuhause, by principle

The principles come in the brief's priority order. Where a lesson feeds one of section 6's shaping decisions (layout heuristics, palette algorithm, brightness and edit-mode interaction), it is marked, because those need three options before a choice.

### 4.1 Usable at once
1. **Generate from Home Assistant's own meaning, not from guesses.** Levels and rooms come in registry order, which users can set in Home Assistant since 2025.12. A control's room comes from the control, else its device, else the parent device. Only controls with category `none`, not hidden and not disabled, count. Room temperature comes from the area's `temperature_entity_id` [HA S3, S10, S11, S41, S54]. Invent a rule only where Home Assistant has no field. *(layout heuristics)*
2. **Never ask the user to build anything.** IKEA's hand-made rooms and Apple's preset scenes that do nothing until edited are the counter-examples [IK S7, AH S12]. There is no "+" on Home.
3. **Fill favourites before any local use** from `usage_prediction/common_control`. It is per user, sorted into four time-of-day buckets, and part of `default_config` [HA S26, S27]. Pinned favourites come first. A favourite names its room, because it sits outside the room, as Apple and Home Assistant both do [AH S22, HA S8]. *(layout heuristics)*
4. **Design the generated backdrop first.** IKEA's flat room colours and Apple's ten gradients prove that a home without images looks finished [IK S1, S13; AH S22]. Home Assistant's white boxes show what happens without one [HA S57].
5. **The first screen is the last known state**, never a splash screen, a "hub not connected" wall or "Retrying in 60 seconds" [PH S3, IK S3, HA S25].
6. **Two taps from sign-in to a light.** Lights are among the favourites at the top, and every room card carries the room light switch, as Hue's room cards do [PH S9]. IKEA needs three screens to change brightness [IK S1, S10].
7. **Absence without a gap.** No empty weather, empty heading or empty room [HA S3]. Rooms without controllable devices stay out, unlike Home Assistant's "This is a blank canvas" [HA S4, S24].
8. **Card type follows from domain and capabilities**, as Home Assistant's generator does [HA S9], with the de-duplication of 4.2.

### 4.2 Reduced
1. **Home holds exactly what the brief lists.** No shop, advert, AI button, security card, camera block, scene row, rating prompt or popup. Hue needs three settings switches to strip its own Home and still shows an advert [PH S4, S16, S19]. IKEA's popups annoy [IK S2]. Scenes reach Home only as favourites.
2. **One status line instead of chips or summary tiles.** Use Apple's and Home Assistant's grammar ("3 on", "All off") [AH S2, HA S24] in one sentence. Count open doors and windows as well as unlocked locks; Home Assistant's "All secure" ignores openings [HA S7]. Count a group once when its members are listed, with Home Assistant's recursive rule [HA S13].
3. **The room card carries exactly a backdrop, name, temperature, lights-on count and the room light switch.** Hue removed its count, and readers asked for it back [PH S8]. IKEA's wordless tile and Home Assistant's icon-only card show where a card stops being useful [IK S13, HA S16].
4. **One device, one card.** A group absorbs its members, a light absorbs the switch behind it, a window sensor lives in one group only, and settings-like `number` and `select` controls stay out [HA S4, S6, S53]. Apple's single tile for a fan with a light is the model [AH S9].
5. **Two screens and a sheet, with no tab bar.** All four references are three or four screens deep and have a tab bar or sidebar, and IKEA's has no labels [IK S1, S3].
6. **One accent.** Apple's category colours and Home Assistant's one hue per domain put five or six hues on one page [AH S16, HA S6, S23]. IKEA (black) and Hue (blue) show that one accent is enough [IK S1, PH S9]. Warning colours stay fixed.
7. **The light sheet shows only what the light can do.** Read `supported_color_modes` and the Kelvin range [PH S22]. Whites come first as named swatches, with no Kelvin numbers, no effects and no scene gallery [PH S11, S21].
8. **Calm copy and no management chrome.** "All quiet" is the quiet status line, modelled on "No Alerts", "Everything OK" and "All good" [AH S2, PH S1, HA S24]. Outside edit mode Home shows no "+", "…" or pencil, though all four references do [IK S1, AH S1, PH S9, HA S21].

### 4.3 Child-proof
1. **The card body does one thing.** On a device card it toggles; on the room card it opens the room. The details sheet gets its own visible target of at least 48 dp. That target is never a long press, because edit mode owns long press. See conflict C2.
2. **Show state with the whole surface.** Apple's flip from a recessive tone to a near-opaque light surface (18.3 : 1) is the model [AH S16]. Never a small disc: IKEA's measures 1.37 : 1 and Home Assistant's 1.47 : 1 [IK S1, HA S14].
3. **Compute contrast on the rendered card**, at its worst spot, light and dark. Hue's white on gold measures 1.6 : 1 and Apple's glass chips 2.1 : 1 [PH S5, AH S16, S31]. No translucent controls over images.
4. **Main touch target 64 dp, everything else 48 dp.** The references use 38 pt buttons (IKEA), 62 pt small tiles (Apple), a 16 pt thumb (Hue) and 56 px rows (Home Assistant) [IK S13, AH S16, PH S8, HA S17]. A small card is at least 64 dp high.
5. **Brightness is a horizontal drag on a light card** that starts after a slop and also works from off. A tap never jumps the brightness: Home Assistant's bar does, and users move sliders while scrolling [HA S18, S53]. No hidden press and drag that fails when off [PH S9]. A haptic tick on every switch and at both ends of a drag [IK S13, PH S21, HA S61]. *(brightness and edit-mode interaction)*
6. **Nothing dangerous behind a tap.** Locks act on press and hold only; Apple and Home Assistant unlock on a tap [AH S2, HA S19]. There is no home-wide "all off" [PH S4].
7. **Failure shows on the card, kindly.** "Unavailable" on the card itself, the last state kept, the fix one tap away in the sheet [PH S4, S5]. Apple's bare "No Response" and 15-step checklist are the counter-example [AH S15].
8. **Legible at 200 % font size.** No uppercase micro labels (Hue's are 7–8 pt) and no 12 px secondary text (Home Assistant) [PH S9, HA S15]. Rows grow instead of truncating; Home Assistant's rows stay 56 px, so large text is probably cut off (the study's inference) [HA S17, S23].
9. **The room grows from its card, and the back gesture reverses it.** No reference documents one: Home Assistant swaps views instantly, and Apple removed room swiping, which a 2026 reader still complains about [HA S21, AH S19, S26]. "Remove animations" is respected, as Home Assistant's sheet drops to 1 ms [HA S22].

### 4.4 Flexible on demand
1. **One edit mode on the canvas, from a long press anywhere.** It replaces IKEA's three editing places, Home Assistant's three and Apple's four [IK S7, S13; AH S1, S2, S23; HA S21, S41, S53].
2. **Take the good mechanics.** Neighbours slide aside while a card is dragged [AH S24]. A resize control sits on the card [AH S21, S22]. Hide and unhide in the same place, as Hue's "Edit 'Home' tab" does [PH S4, S9]. Order the groups inside a room [PH S14].
3. **Three sizes: small, wide, large.** Apple has no wide tile, and MacStories doubted its choice to sync tile size across all devices [AH S21].
4. **Every card can change name, icon and image.** Apple mostly fixes icons [AH S2, S10].
5. **Reset per room and overall.** No reference has it. Hue added settings switches to take back its own additions [PH S4, S16].
6. **Changes survive restart and reconnect.** IKEA's reverting edits are what acceptance item 6 tests [IK S4].
7. **Changes belong to the user.** Home Assistant keeps one favourites record for the whole household [HA S21], and hiding there hides an entity everywhere [HA S53].

### 4.5 Lightweight
1. **Home Assistant executes; the app holds no schedules, automations or scene editors.** IKEA files schedules under "Scenes" [IK S5], and Hue moved automations into rooms [PH S14]. Scene and script cards run what Home Assistant already has.
2. **Do not administer Home Assistant.** Its "Assign area" and "Devices discovered" improve Home Assistant itself but are admin tasks [HA S5, S43]. Zuhause sorts unassigned devices by name or into "More", and edit mode moves them as stored changes.
3. **Never express a Zuhause change by writing Home Assistant's visibility, areas or favourites** [HA S21, S53].
4. **The last known state is a display copy, not a second source of truth.** Home Assistant reconciles it after reconnecting.
5. **The room light is one command for all of a room's lights**, as Home Assistant's Lights heading is [HA S4], but it lists the lights rather than an `area_id` (C9).
6. **No adverts, upgrade badges or accounts.** Hue's shop, diamonds and padlocks [PH S3, S13, S15] and IKEA's account for widgets [IK S5] are the counter-examples.

---

## 5. Conflicts between lessons

| # | Tension | Proposed resolution | Settled in |
|---|---|---|---|
| C1 | **Long press vs. press and hold.** The brief opens edit mode by a long press anywhere (3.2) and has locks act on press and hold only (3.4). The Apple, Hue and Home Assistant lessons rely on both (4.3.1, 4.3.6). | The hold operates a lock only on the lock's own control, with progress shown from touch-down. A long press elsewhere on the lock card opens edit mode. The alternative is a hold of a different length, which is harder to learn. | Brightness and edit-mode interaction (three options) |
| C2 | **One card, one action vs. a second target.** The brief wants one action per card (3.1) but also a details sheet per card and a room card that both opens the room and switches its lights (3.2). That second target is the split all four references are criticised for. | The second target looks like a control: its own icon, visibly bounded, at least 48 dp (the room light switch 64 dp), and apart from the main action. Never an invisible zone like Apple's icon third. | Directions and jury |
| C3 | **Brightness drag vs. sideways movement.** The IKEA and Hue lessons suggest a brightness drag on cards, the room card included. The room row slides sideways, and pages scroll vertically. | No brightness on room cards: the brief gives them a switch, and room brightness sits at the top of the room. A horizontal drag only on light cards, which then must never sit in a sideways row, favourites included. | Brightness and edit-mode interaction |
| C4 | **Light colour vs. one accent.** The Hue lesson fills a card with the lights' colours. The Apple lesson draws brightness as a fill. The brief shows state with the whole surface and keeps exactly one accent for active state (3.4, 3.5). Light colours act as a second accent, and a 5 % fill reads as off. | Two options to compare. (a) "On" is the surface flip plus the accent; the light's colour appears as a small swatch and in the sheet. (b) The light's own colour, chroma capped, fills only that light's card; Home Assistant likewise keeps a light's real colour to that light's icon and bar [HA S14]. The accent marks everything else. Either way any brightness must read as on, and contrast is computed on the result. | Palette algorithm |
| C5 | **Room colour vs. natural tones.** IKEA's identity comes from saturated flat colours. The brief caps chroma so tones stay natural (3.5). | Keep the identity, drop the saturation. Each generated backdrop takes its own hue at capped chroma, seeded per room (the IKEA lesson seeds it from the name). | Palette algorithm |
| C6 | **A complete vs. a calm status line.** The Apple lesson adds unavailable devices to the status line; Home Assistant also counts low batteries and problems [HA S7]. Reduced, and the glossary's definition ("what is on or open"), argue against. | Follow the glossary: lights on, open, unlocked (media playing is a candidate). Unavailable shows on its card. Batteries stay in Home Assistant. | Lead, with the glossary |
| C7 | **Home Assistant's field vs. usable at once.** Room temperature from the area's assigned sensor only leaves about half the rooms blank [HA S54]. | The assigned sensor first; else the room's only temperature sensor that is not auxiliary; else nothing. Never an average. | Layout heuristics |
| C8 | **Which favourites.** The brief fills favourites from use (3.3, glossary "Use"). Home Assistant predicts per user and time of day, and its pinned favourites are shared by the household [HA S21, S26]. | The prediction until local use exists, local use after. Pins are local only. Home Assistant's shared pins may count as "plausible candidates", never as the user's pins. The study does not say how a client reads that record, so `:ha-client` checks it. | Layout heuristics |
| C9 | **`area_id` vs. listed lights.** The Home Assistant lesson switches room lights with one call targeting `area_id`. The glossary says `target` always lists the controls' `entity_id`s, because after a change a room is not an area. | The glossary wins. One command listing every light keeps the single call. Calls that name `entity_id` also feed usage prediction [HA S26]. | Settled by the glossary |
| C10 | **Commit on release vs. live feedback.** Home Assistant sends brightness once on release [HA S18]. The Hue lesson wants live changes, and the brief wants effect within 100 ms. | The card follows the finger at once. Commands are throttled during the drag, with one final command on release. | Specification (values) |
| C11 | **No chrome vs. discoverability.** Reduced removes every "+", "…" and pencil from Home, so edit mode is reachable only by long press. Hue's hidden gestures were criticised [PH S9, S10], and Settings may hold nothing else (3.2). | Open question: accept long press as the only route, or allow one discreet notice. The brief does not decide it. | Lead |
| C12 | **A sideways room row vs. hidden content.** Hue's sideways rows hide all but 3½ tiles [PH S14]. Yet Apple's removal of room swiping is also criticised [AH S19, S26]. | Sideways only for rooms: large destinations, the next one showing, "All rooms" one tap away from about six rooms, and the status line reaching devices in rooms off screen. Inside a room, a wrapping grid. | Directions and jury |
| C13 | **Rooms without controllable devices vs. their sensors.** The brief leaves such rooms out (3.3). Their open windows or temperature would then vanish from Home. | Their open or unlocked parts still count in the status line. Their cards go to "More". | Layout heuristics |

---

## 6. Sources

Every source cited above, copied from the study that used it. In the Home Assistant frontend lines, "…/" abbreviates the part of the path shared with the first URL on the same line (base: https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/).

**IK: IKEA Home smart study** ([reference/ikea-home-smart.md](reference/ikea-home-smart.md))

- [IK S1] App Store listing, IKEA Home smart (description, version history 1.54.0–1.75.0, ratings, screenshots): https://apps.apple.com/us/app/ikea-home-smart/id1633226273
- [IK S2] Google Play listing (rating 3.7, 10.1K reviews, 1M+ downloads, updated Nov 13 2026, screenshots, three reviews dated Nov 12–14 2026): https://play.google.com/store/apps/details?id=com.ikea.inter.homesmart.system2&hl=en_US
- [IK S3] App Store customer reviews, US feed: https://itunes.apple.com/us/rss/customerreviews/page=1/id=1633226273/sortby=mostrecent/json
- [IK S4] App Store customer reviews, GB feed: https://itunes.apple.com/gb/rss/customerreviews/page=1/id=1633226273/sortby=mostrecent/json
- [IK S5] App Store customer reviews, DE feed: https://itunes.apple.com/de/rss/customerreviews/page=1/id=1633226273/sortby=mostrecent/json
- [IK S7] IKEA product guide, IKEA Home smart system (tabs, rooms, all products): https://www.ikea.com/be/en/product-guides/ikea-home-smart-system/
- [IK S9] IKEA Home smart FAQ "Your guide to smart living" (connecting, troubleshooting, Thread reset): https://faq.homesmart.ikea.com/en and https://faq.homesmart.ikea.com/en/38
- [IK S10] IKEA Japan DIRIGERA support guide with four how-to videos: https://www.ikea.com/jp/en/customer-service/product-support/smart-home-dirigera-hub/dirigera-support-guide-pubd4482f90 ; videos (IKEA JAPAN channel): https://www.youtube.com/watch?v=iaUebcT6HY0 , https://www.youtube.com/watch?v=cX_57TKpF64 , https://www.youtube.com/watch?v=Hwh5r2Q5-dM , https://www.youtube.com/watch?v=fIydqaJ6l5I (thumbnails only; watch pages rate-limited)
- [IK S13] The Verge, Thomas Ricker, 24 Oct 2022, "Ikea Dirigera smart home review: easy to setup and use, finally" (screenshots of Home, room, add-light flow, blinds): https://www.theverge.com/23420136/ikeas-dirigera-smart-home-review-price-specs
- [IK S14] PCWorld, Jan Sandbladh, 9 Aug 2024, "Ikea Dirigera review: A smooth smart home onramp for newbies": https://www.pcworld.com/article/2549874/ikea-dirigera-review-a-smooth-smart-home-onramp-for-newbies.html

**AH: Apple Home study** ([reference/apple-home.md](reference/apple-home.md))

- [AH S1] Apple, iPhone User Guide (iOS 27), "Intro to Home on iPhone": https://support.apple.com/guide/iphone/intro-to-home-iph22d98bbca/ios
- [AH S2] Apple, "Control accessories with Home on iPhone": https://support.apple.com/guide/iphone/control-accessories-iph0a717a8fd/ios
- [AH S3] Apple, "Set up accessories with Home on iPhone": https://support.apple.com/guide/iphone/set-up-accessories-iph125110541/ios
- [AH S9] Apple, Home User Guide (Mac), "Control Home accessories on Mac": https://support.apple.com/guide/home/overview-hmeb738f98cf/mac
- [AH S10] Apple, "Change lighting options for Home on Mac": https://support.apple.com/guide/home/lights-hme70e5a4324/mac
- [AH S12] Apple, "Coordinate accessories with scenes in Home on Mac": https://support.apple.com/guide/home/scenes-hmeb4159f00f/mac
- [AH S15] Apple Support, "If your HomeKit or Matter accessory isn't responding in the Home app": https://support.apple.com/en-us/102056
- [AH S16] App Store listing "Home" by Apple (description, screenshots, rating 2.2 / ~7K ratings, reviews), read 30 Nov 2026: https://apps.apple.com/us/app/home/id1110145103
- [AH S17] Apple, Home app product page: https://www.apple.com/home-app/
- [AH S19] MacRumors, "iOS 27 Home App: 10+ New HomeKit Features" (and reader comments): https://www.macrumors.com/guide/ios-27-home/
- [AH S21] MacStories (John Voorhees), "Everything New Coming to the Home App in iOS 16 and macOS Ventura" (Aug 2022): https://www.macstories.net/stories/everything-new-coming-to-the-home-app-in-ios-16-and-macos-ventura/
- [AH S22] 9to5Mac (Michael Potuck), iOS 16 Home app hands-on (14 Sep 2022): https://9to5mac.com/2022/09/14/ios-16-home-app-homekit/
- [AH S23] 9to5Mac, "iOS 16 Home app: How to reorder rooms and sections" (10 Oct 2022): https://9to5mac.com/2022/10/10/reorder-home-app-rooms-ios-16/
- [AH S24] MacRumors (Tim Hardwick), "How to Reorganize the Home View in Apple's Home App" (15 Mar 2023): https://www.macrumors.com/how-to/reorganize-home-view-home-app/
- [AH S26] AppleInsider, "Hands on: Apple's Home app in iOS 16 has an all-new design" (21 Jul 2022). The page returned 403 to my client, so it is cited from search-result excerpts only: https://appleinsider.com/articles/22/07/21/hands-on-apples-home-app-in-ios-16-has-an-all-new-design
- [AH S27] Jorge Arango, "TAOI: Apple Home App Redesign" (7 Jun 2022): https://jarango.com/2022/06/07/apple-home-app-redesign/
- [AH S28] MacRumors Forums, "iOS16 Home app's button redesign doesn't make sense" (from 15 Jul 2022): https://forums.macrumors.com/threads/ios16-homeapps-button-redesign-doesnt-make-sense.2351238/
- [AH S31] Nielsen Norman Group (Raluca Budiu), "Liquid Glass Is Cracked, and Usability Suffers in iOS 26" (10 Oct 2025): https://www.nngroup.com/articles/liquid-glass/

**PH: Philips Hue study** ([reference/philips-hue.md](reference/philips-hue.md))

- [PH S1] App Store listing, Philips Hue (description, ratings, version history 5.62.0–6.6.0, iPhone screenshots): https://apps.apple.com/us/app/philips-hue/id1055281310 ; metadata: https://itunes.apple.com/lookup?id=1055281310&country=us
- [PH S2] Google Play listing (4.4 stars, 163K reviews, 10M+ downloads, "In-app purchases", updated Nov 11 2026, screenshots, three "most relevant" reviews from 2019–2021): https://play.google.com/store/apps/details?id=com.philips.lighting.hue2&hl=en_US
- [PH S3] App Store customer reviews, most recent, pages 1–5 each (750 reviews, 17 Sep–28 Nov 2026): https://itunes.apple.com/us/rss/customerreviews/page=1/id=1055281310/sortby=mostrecent/json , https://itunes.apple.com/gb/rss/customerreviews/page=1/id=1055281310/sortby=mostrecent/json , https://itunes.apple.com/de/rss/customerreviews/page=1/id=1055281310/sortby=mostrecent/json
- [PH S4] Philips Hue release notes, iOS (4.0, June 2021 – 5.70, June 2026): https://www.philips-hue.com/en-us/support/release-notes/ios ; Android: https://www.philips-hue.com/en-us/support/release-notes/android
- [PH S5] Philips Hue, "The Philips Hue app" (copy and app images, including the Home, "HUX test", colour wheel and scene gallery images): https://www.philips-hue.com/en-us/explore-hue/apps/bridge
- [PH S8] Hueblog, 12 Mar 2024, "Not a mistake, but intentional: Cleaned-up home page in the Hue app" (status line removed in 5.12; before/after captures; reader comments): https://hueblog.com/2024/03/12/not-a-mistake-but-intentional-cleaned-up-home-page-in-the-hue-app/
- [PH S9] Hueblog, 23 May 2024, "This is the new compact view in the Philips Hue app" (wide vs compact captures; press-and-drag brightness): https://hueblog.com/2024/05/23/this-is-the-new-compact-view-in-the-philips-hue-app/
- [PH S10] Hueblog, 15 Jul 2021, "Philips Hue version 4.1 with many small innovations released" (hold to dim; reader comments): https://hueblog.com/2021/07/15/philips-hue-version-4-1-with-many-small-innovations-released/ ; Hueblog, 17 Jul 2021, "Philips Hue 4.1: Group lamps and control them together": https://hueblog.com/2021/07/17/philips-hue-4-1-group-lamps-and-control-them-together/
- [PH S11] Hueblog, 13 Feb 2024, "Philips Hue introduces third colour wheel for scenes" (picker captures): https://hueblog.com/2024/02/13/philips-hue-introduces-third-colour-wheel-for-scenes/ ; Hueblog, 14 Feb 2024, "Displaying the exact colour temperature for Philips Hue in Kelvin": https://hueblog.com/2024/02/14/displaying-the-exact-colour-temperature-for-philips-hue-in-kelvin/
- [PH S13] Hueblog, 15 Oct 2025, "Philips Hue 5.53 app update provides a better overview" (devices in rooms; German UI capture): https://hueblog.com/2025/10/15/philips-hue-5-53-app-update-provides-a-better-overview/
- [PH S14] Hueblog, 9 Feb 2026, "Automations and timers now in room view" (room view and "Reorder" captures): https://hueblog.com/2026/02/09/automations-and-timers-now-in-room-view/ ; Notebookcheck, 9 Feb 2026: https://www.notebookcheck.net/Philips-Hue-quietly-rolls-out-useful-new-tool-in-app.1222708.0.html
- [PH S15] Hueblog, 11 Feb 2026, "Remove the shopping cart icon from the Hue app home screen": https://hueblog.com/2026/02/11/remove-the-shopping-cart-icon-from-the-hue-app-home-screen/
- [PH S16] Hueblog, 19 Mar 2026, "Philips Hue 5.63: AI assistant can now be completely disabled": https://hueblog.com/2026/03/19/philips-hue-5-63-ai-assistant-can-now-be-completely-disabled/ ; Notebookcheck, 19 Mar 2026: https://www.notebookcheck.net/Philips-Hue-releases-app-update-with-new-customization-feature.1255026.0.html
- [PH S17] Hueblog, 10 Jun 2026, "Philips Hue 5.69: Sports Live and the new Bridge zone now available": https://hueblog.com/2026/06/10/philips-hue-5-69-sports-live-and-the-new-bridge-zone-now-available/ ; Hueblog, 12 Jun 2026, "Philips Hue loses connection to the bridge after update": https://hueblog.com/2026/06/12/philips-hue-loses-connection-to-the-bridge-after-update/
- [PH S19] Hueblog, 24 Nov 2026, "What do you think of the ads in the Philips Hue app?" (capture of the Home advert): https://hueblog.com/2026/11/24/what-do-you-think-of-the-ads-in-the-philips-hue-app/
- [PH S21] MacStories, John Voorhees, May 2018, review of Hue app 3.0 (historical: haptics, colour applied on release, white-only picker, uppercase buttons): https://www.macstories.net/reviews/philips-hue-app-update-enhances-light-management-and-adds-30-new-designer-scenes/
- [PH S22] Home Assistant developer documentation, light entity (`supported_color_modes`, `min_color_temp_kelvin` / `max_color_temp_kelvin`, brightness 1–255, effects): https://contributors.home-assistant.io/core/entities/light/ (redirected from https://developers.home-assistant.io/docs/core/entity/light/)

**HA: Home Assistant Overview study** ([reference/home-assistant-home-dashboard.md](reference/home-assistant-home-dashboard.md))

- [HA S2] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/home-dashboard-strategy.ts
- [HA S3] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/home-overview-view-strategy.ts
- [HA S4] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/home-area-view-strategy.ts
- [HA S5] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/home-other-devices-view-strategy.ts and …/strategies/home/helpers/other-devices-filters.ts
- [HA S6] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/home/helpers/home-summaries.ts
- [HA S7] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/cards/hui-home-summary-card.ts (stable version without group filtering: https://github.com/home-assistant/frontend/blob/20261028.8/src/panels/lovelace/cards/hui-home-summary-card.ts)
- [HA S8] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/usage_prediction/common-controls-section-strategy.ts and …/strategies/helpers/favorite-cards.ts
- [HA S9] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/strategies/areas/helpers/areas-strategy-helper.ts
- [HA S10] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/common/entity/entity_filter.ts, …/src/common/entity/context/get_entity_context.ts, …/src/common/entity/context/get_device_context.ts
- [HA S11] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/common/areas/areas-floor-hierarchy.ts, …/src/state/connection-mixin.ts, …/src/data/area/area_registry.ts
- [HA S13] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/data/group.ts
- [HA S14] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/cards/hui-tile-card.ts, …/cards/tile/tile-card-helpers.ts, …/cards/tile/badges/tile-badge.ts
- [HA S15] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/components/tile/ha-tile-container.ts, …/ha-tile-icon.ts, …/ha-tile-info.ts, …/ha-tile-badge.ts
- [HA S16] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/cards/hui-area-card.ts
- [HA S17] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/sections/hui-grid-section.ts, …/src/panels/lovelace/views/hui-sections-view.ts, …/src/panels/lovelace/cards/hui-heading-card.ts
- [HA S18] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/card-features/hui-card-features.ts, …/card-features/hui-light-brightness-card-feature.ts, …/src/components/ha-control-slider.ts
- [HA S19] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/lovelace/card-features/hui-lock-commands-card-feature.ts, …/src/data/lock.ts
- [HA S21] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/panels/home/ha-panel-home.ts, …/src/panels/home/dialogs/dialog-edit-home.ts, …/src/data/home_shortcuts.ts, …/src/data/frontend.ts
- [HA S22] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/components/ha-adaptive-dialog.ts, …/src/components/ha-bottom-sheet.ts, …/src/state-control/light/ha-state-control-light-brightness.ts
- [HA S23] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/resources/theme/core.globals.ts, …/typography.globals.ts, …/color/color.globals.ts, …/color/core.globals.ts, …/src/components/ha-card.ts
- [HA S24] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/translations/en.json
- [HA S25] https://github.com/home-assistant/frontend/blob/9dd88a24ced7b792daaa640842a65999561e65a5/src/layouts/ha-init-page.ts
- [HA S26] Usage prediction source: https://github.com/home-assistant/core/blob/dev/homeassistant/components/usage_prediction/common_control.py and https://github.com/home-assistant/core/blob/dev/homeassistant/components/usage_prediction/__init__.py
- [HA S27] Default config manifest: https://github.com/home-assistant/core/blob/dev/homeassistant/components/default_config/manifest.json
- [HA S33] 2025.3 "View those headers!": https://www.home-assistant.io/blog/2025/03/05/release-20253/
- [HA S41] 2025.12 "Triggering the holidays": https://www.home-assistant.io/blog/2025/12/03/release-202512/
- [HA S43] 2026.2 "Home, sweet overview": https://www.home-assistant.io/blog/2026/02/04/release-20262/
- [HA S51] "How to 'take control' of new Overview dashboard" (Mar 2026): https://community.home-assistant.io/t/how-to-take-control-of-new-overview-dashboard/992483
- [HA S53] "Lot of garbage of new sliders/entities on Default dashboard overview since update last week" (May 2026): https://community.home-assistant.io/t/lot-of-garbage-of-new-sliders-entities-on-default-dashboard-overview-since-update-last-week/1009591
- [HA S54] "Home dashboard doesn't show all temp & hum" (Dec 2025–Aug 2026): https://community.home-assistant.io/t/home-dashboard-doesnt-show-all-temp-hum/959864
- [HA S55] "Home dashboard: picture instead icon in Area/Room elements" (May 2026): https://community.home-assistant.io/t/home-dashboard-picture-instead-icon-in-area-room-elements/1009702
- [HA S57] PCWorld (Ben Patterson), "Home Assistant's default dashboard got a major glow-up" (5 Feb 2026): https://www.pcworld.com/article/3053761/home-assistants-default-dashboard-got-a-major-glow-up.html
- [HA S58] Neil Turner, "The new Areas dashboard in Home Assistant" (10 Apr 2025): https://neilturner.me.uk/2025/04/10/the-new-areas-dashboard-in-home-assistant/
- [HA S59] Google Play listing "Home Assistant" (rating, reviews, screenshots), read 30 Nov 2026: https://play.google.com/store/apps/details?id=io.homeassistant.companion.android
- [HA S61] Companion docs, "Haptics": https://companion.home-assistant.io/docs/integrations/haptics
