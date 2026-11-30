# Apple Home (iOS 27): reference study

Studied 30 November 2026 from public material only. Source numbers [Sn] refer to the list at the end. Screenshots are in `apple-home/` next to this file (internal study only) and were looked at. Measurements come from my own pixel analysis of Apple's App Store screenshot `appstore-1.png` (1320 x 2868 px = 440 x 956 pt at 3x, an iPhone Pro Max class screen) and from apple.com's marketing frames (`apple-com-homeapp_*frame*.jpg`, 768 px wide, which is roughly a 393 to 402 pt phone). Apple points map 1:1 to Android dp for this comparison.

**Version context.** iOS 27 is current: Apple's iPhone User Guide defaults to iOS 27 [S1] and apple.com/os/ios is the iOS 27 page [S18]. The Home tab architecture dates from the iOS 16 redesign in 2022 [S21, S25]. Since then the layout has been stable. iOS 26 added Liquid Glass styling (floating tab bar, glass buttons). iOS 27 changes cameras, notifications and energy only: Apple Intelligence clip descriptions and search, 4K, "Reduce Notifications" and energy use [S18, S19, S20]. The "new Home architecture" is the sync and back-end upgrade from 2022. It shipped in iOS 16.2, was pulled after accessories got stuck "updating" or vanished, and came back in iOS 16.4 [S29]. It became mandatory on 10 February 2026 [S30]. It changed reliability, not the screens.

---

## 1. Structure of the main screens

### App shell
- Three tabs: **Home, Automation, Discover**. Since iOS 26 they sit in a floating Liquid Glass capsule of about 280 x 62 pt, centred above the home indicator. The selected tab has a tinted inner pill [S1 image, `apple-guide-ios27-home-tab.png`, `appstore-1.png`]. On iPad and Mac a sidebar replaces the tabs: Home, Automation, Discover, then collapsible **Categories** and **Rooms** lists [S6, `appstore-8.png`, `apple-guide-ipad-home.png`].
- Top right on the Home tab is one glass capsule holding Intercom, Add (+) and More (...). All management goes through More: Home Settings, Edit Home View, Reorder Sections, the list of rooms and other homes [S1, S3, S5, `9to5mac-reorder-rooms-ios16.jpg`].

### Home tab, top to bottom (default order; every section except the header can be reordered)
1. **Header.** The home's name is a large title ("My Home", 34 pt bold). Opposite it sits a small two-line status, "Grid Forecast / Cleaner", which is US only [S16]. There is no greeting and no weather. On scroll the large title collapses into the inline navigation bar (start frame vs. end frame on apple.com) [S17].
2. **Category chips.** A horizontally scrolling row of capsules. Each holds a coloured glyph, a category name and a one-line status: "Climate 68–72°", "Lights 3 On", "Security 1 Unlocked" / "No Alerts", "Speakers & TVs None Playing", "Water", "Energy Cleaner" [S1, S2, S9, `appstore-1.png`, `apple-com-homeapp_startframe…jpg`]. This row is Apple's status line. Apple: "Below your home's name, buttons show the status of accessories belonging to a category—for example, a Lights category that shows '3 on.'" [S2]. A tap opens the category: all its accessories, grouped by room, overlaid on the blurred Home tab. Security and Climate add a "Home Activity" entry ("Activity · No Events Today") [S2, S8, S21, `apple-guide-ipad-security-category.png`].
3. **Cameras.** One rounded block with up to four live snapshots in a grid. Each carries its age ("2s"). Swipe sideways for more cameras [S1, S16].
4. **Scenes.** One horizontal row of wide scene tiles, with the next tile peeking [`appstore-1.png`]. "The first eight scenes you add to Home are automatically shown" [S11]. Scenes come preset ("Arrive Home", "Good Night"). Apple says of them: "Home has some typical scenes already set for you, but you need to edit them before they work" [S12].
5. **Favorites.** Accessories the user marked "Include in Favorites" [S1, S11].
6. **Rooms.** Every room is a section: header "Kitchen >", then that room's tiles in the grid. All rooms follow one another on one long scroll [S1, S9, `apple-guide-mac-home-b.png`].

### Room
- Opened by tapping the chevron next to a room header, or by picking the room from the More menu. On iPad and Mac it is also in the sidebar [S3, S7]. Per Apple, the room view shows "individual rooms, scenes assigned to them, and a room's accessories organized by category" [S3]. Its More menu holds **Room Settings**: name, wallpaper, zone, remove [S3, S13].
- No swiping between rooms. The iOS 15 Rooms tab, where one room filled the screen and you swiped to the next, was removed in iOS 16 [S26]. 9to5Mac: "Rooms are now found under the three-dot icon in the top right corner" [S22].
- A room without accessories marked "show in Home View" disappears from the Home tab (Apple Community answer quoted in search results; not verified further).

### Accessory control (the "detail")
- Tapping the tile's name opens a full-screen control over the blurred wallpaper on iPhone. On iPad it is a centred floating card [`matteralpha-ios18-light-control.png`, `appstore-2.png`, `appstore-8.png`]. Layout: centred name, one status line ("100% • Adaptive", "Current 77° · Humidity 48%"), **one large control** in the middle, a secondary row below, and a gear button bottom right.
- Light: a vertical pill slider about 1/3 of the screen wide and 37 % of its height. Its fill is the light's real colour (red, warm yellow) with a glyph at its foot. Below it a sideways-scrolling row of round colour presets, with Adaptive Lighting first [S2, `matteralpha-ios18-light-control.png`].
- Thermostat: an arc dial with two handles (heat and cool), the "68 – 78" set range in large type, a "Holding until next event" line and an "Auto" mode picker [`appstore-2.png`].
- The gear opens **Accessory Settings**: name, room, icon, Include in Favorites, Show in Home View, Group with Other Accessories, Remove [S2, S3, S11].

### Depth
Home → Room → Control → Settings, so three to four levels. Categories are a parallel path into the same controls. Multiple homes are switched from More [S5].

---

## 2. Tile and card anatomy

### Grid
- iPhone: 2 columns. iPad landscape and Mac: 4 columns [`apple-guide-ipad-home.png`, `apple-guide-mac-home-b.png`].
- Measured on the 440 pt screen: side margin **20 pt**, horizontal and vertical gap **10 pt**, column width **195 pt**. On the ~393 pt frame: margin about **16 pt**, gap about **10.7 pt**, column about **174 pt**. The margin follows iOS's standard layout margin (16 pt on regular phones, 20 pt on the wide ones), and the columns absorb the rest.

### Accessory tile: two sizes only
| | small (1 column x 1 row) | large (1 column x 2 rows) |
|---|---|---|
| 440 pt screen | 195 x 69 pt | 195 x 148 pt |
| ~393 pt screen | 174 x 62 pt | 174 x 135 pt |
| aspect | ≈ 2.8 : 1, height scales with width | ≈ 1.3 : 1 (2 rows + gap) |
| content | icon disc left, two text lines right | icon disc top left, name and status bottom left; climate shows a big number instead of the disc |

- **Icon disc:** **42 pt** on both screen sizes. It is fixed and does not scale. Left inset 10 pt, vertically centred. On the 62 pt tile that leaves only 10 pt above and below.
- **Text:** starts about 62 pt from the tile edge. Name is ~15 pt semibold on line 1, status ~15 pt regular in secondary grey on line 2 (cap heights measured at 10.3 and 11.0 pt). Long names truncate with an ellipsis ("Coffee and…") [`9to5mac-ios-16-home-app-4.jpg`]. Favorites tiles add the room name as an extra line above, because they sit outside the room's context ("Foyer / Front Door / Locked") [`9to5mac-ios-16-home-app-3.jpg`]. Inside a room section only the bare name is shown, so a dense home reads "Light 1, Light 2, Light 3" under several headers [`apple-guide-mac-home-b.png`].
- **Corner:** a continuous ("squircle") corner. Its visible curve matches a circle of about **23 pt**, roughly a third of the small tile's height. The large tile uses the same radius.
- **Climate large tile:** the current temperature as a numeral of about 40 pt fills the top. It is orange while heating ("68°", "Heating to 70°") and blue while cooling ("72°", "Cooling to 70°") [`apple-com-homeapp_endframe…jpg`].
- **Multi-function devices** are one tile (a ceiling fan with a light). The tile opens a control with both functions [S9].
- **Size control:** a per-tile toggle between small and large. Tile size syncs across all the user's devices. MacStories found that wrong: "I'm not sure it's the right call when it comes to tile size" [S21]. The Mac changes size by right-click ("Show as Large Tile"), iOS by Edit Home View plus a resize badge [S21, S9].

### Other tile types
- **Scene tile:** 177 x 60 pt, radius like an accessory tile, a bare glyph (no disc) and a one-line name of ~17 pt semibold. Laid out in one sideways row with the next tile peeking [`appstore-1.png`].
- **Category chip:** capsule, **42 pt** high, width set by its content (Climate ≈ 106 pt), 11 pt apart. A coloured glyph without a disc, then two lines of ~13 pt (semibold name, regular value). The last chip is cut off at the screen edge to show that the row scrolls.
- **Camera block:** full content width (400 pt), radius about 30 pt, 1 to 4 tiles in a grid.

### States: the whole surface changes
| state | fill | icon disc | text |
|---|---|---|---|
| off | dark translucent material tinted by the wallpaper. Measured #694F2A on a #C49E6B warm wallpaper, about 25–40 % of the wallpaper's luminance | darker translucent disc, glyph in category colour at low intensity | white name, white 60 % status ("Off") |
| on | near-opaque warm white, measured **#F4EFE6** | solid category colour: yellow lights, teal security, blue/cyan climate and air, grey media | black name, grey status ("100%", "On · 0W") |
| attention | an unlocked lock or open door uses the light "on" treatment with a teal disc ("Front Door / Unlocked") | | |
| busy / faulty | status text only: "No Response", "Updating…", "Downloading…" [S15, `appstore-8.png`]. Battery level appears inline ("Open · battery icon") [`matteralpha-ios18-light-control.png`] | | |

Measured contrast in Apple's own screenshot: black name on the on-tile **18.3:1**, white on an off scene tile **7.6:1**. Secondary text is weak: grey status on the on-tile **3.3:1**, white chip label on its glass **3.5:1**, chip value ("74–80°") **2.1:1**. All three are below 4.5:1 at 13–15 pt.

---

## 3. Interaction details

- **Tap, split by zone.** "Tap an accessory's icon on the left side of the tile … to quickly turn the accessory on or off. Tap the accessory's name on the right side of the tile to show the accessory's control" [S2]. On a 195 pt tile the toggle zone is the ~62 pt icon area, about a third of the width. The rest opens the control. Before iOS 16, tapping anywhere toggled and press-and-hold opened controls [S22].
- **Press and hold** on a tile opens a context menu: the tile lifts, the background blurs. Menu items (iOS 16): **Edit Home View, Don't Show in Home View, Accessory Details** [`9to5mac-ios-16-home-app-3.jpg`]. In the iOS 27 guide it is "touch and hold the tile, then choose Accessory Settings" [S2, S3]. Press and hold on a scene → "Edit Scene" [S4].
- **Brightness** lives **only in the full-screen control**, never on the tile. Drag the large vertical pill up or down; its fill height is the level and its fill colour the light's colour [`matteralpha-ios18-light-control.png`, `9to5mac-ios-16-home-app-3.jpg`]. Colour and colour temperature are preset circles underneath. Closed with an X in iOS 16 (screenshot); later versions show no X in the screenshots I found.
- **Categories:** a chip tap opens the category overlay. There, tapping a tile's icon acts directly: "turn a light or group of lights on or off, start playing music on a HomePod, or lock the front door" [S2]. The docs describe no hold-to-confirm for locks or garage doors.
- **Editing is spread over four places:**
  1. *Edit Home View* (from More, or from a tile's press-and-hold menu): drag tiles within a section while "other tiles move out of the way" [S24]. Tap a tile to show a round **resize badge** (double arrow) on its corner; tap the badge to toggle small or large. Then "Done" [S1, `macstories-ios16-resize-tile.png`, `9to5mac-ios-16-home-app-4.jpg`]. 9to5Mac called the resize option "a bit hidden" [S22].
  2. *Reorder Sections* (from More): a separate modal list with drag handles and Cancel/Done for Cameras, Scenes, Favorites and each room [S1, S23, `9to5mac-reorder-rooms-ios16.jpg`].
  3. *Accessory Settings* (from the control's gear or a tile's menu): rename, icon, room, favourite, show in Home View, group [S2, S3]. Icons are barely changeable: "If you don't get a choice of other icons, it means the icon can't be changed for this accessory" [S2]. On the Mac only lightbulb icons can be changed [S10].
  4. *Room Settings / Home Settings*: name, wallpaper, zone. Adding a room, scene or accessory goes through "+" [S3, S5].
  On the Mac a tile is moved to another room by dragging it onto the room in the sidebar [S9].
- **Apple Watch** puts "the accessories you're most likely to need at the top for immediate access, followed by all accessories in favorites, cameras, and rooms" [S16]. That is predictive ordering, but not on iPhone.

---

## 4. Colour, imagery and typography

- **Wallpaper as atmosphere.** Every home and every room can have a wallpaper. It is shown full-bleed behind everything and heavily blurred, so a landscape photo turns into soft colour fields [S3, S13, `appstore-1.png`]. iOS 16 added ten built-in soft multicolour gradients ("beautiful gradient choices"); the photo library and camera remain available [S22, `9to5mac-ios-16-home-app-wallpapers.jpg`]. On the Mac an image can be dropped onto a room [S13]. A 2019 MacRumors how-to says the wallpaper does not sync across devices [S34]. I found no current confirmation either way.
- **The wallpaper tints the materials.** Off tiles, chips and the tab bar take the wallpaper's hue: brown glass on the field photo, blue-grey on the sky [`appstore-1.png`, `apple-guide-ipad-home.png`]. On tiles do not; they are near-opaque warm white. The result reads as a calm, photographic page with bright spots where something is on.
- **Colour roles.** The app accent is **orange**: Done/Cancel, the selected sidebar row, Edit links, the activity check [`appstore-6.png`, `9to5mac-ios-16-home-app-wallpapers.jpg`, `macstories-ios16-sea-of-tiles.png`]. Then **category colours**: yellow lights, teal security, cyan/blue climate and air, green energy. Temperature numerals are orange for heating and blue for cooling. Toggles are the system green. Destructive actions are red ("Remove Person") [`appstore-7.png`].
- **Typography (SF Pro):** large title 34 pt bold. Section header ~20 pt bold in white, with a chevron at about 50 % white. Tile 15 pt semibold over 15 pt regular. Scene 17 pt semibold. Chip 13 pt semibold over 13 pt regular. The control title is ~22 pt semibold, centred. White over the wallpaper, black on on-tiles. Settings screens use standard grouped lists.
- **Icons:** filled, rounded glyphs in one family, coloured by category. They sit inside a 42 pt disc on accessory tiles and stand bare on scenes and chips.
- **Liquid Glass (iOS 26+)** puts the tab bar, the top-right capsule and the chips on translucent glass over a photo. NN/g on iOS 26: "anything placed on top of something else becomes harder to see… Apple proudly obscuring text, icons, and controls by making them transparent and placing them on top of busy backgrounds" [S31]. In iOS 26.1 Apple added a system "Tinted" option that "makes Liquid Glass more opaque and reduces transparency" [S32]. My contrast measurements above show the effect on the Home tab's chips.

---

## 5. Motion

Apple publishes no motion specification for Home. What follows is seen in stills or described by reviewers. Durations are unknown.
- The large title collapses into the inline navigation title on scroll (apple.com start vs. end frame) [S17].
- The control opens over the blurred Home tab: full-screen on iPhone, a centred card on iPad that appears to grow from the tile [`appstore-8.png`]. Swipe down or X to close.
- A category tap "blurs the Home tab and overlays the accessories". MacStories finds it "a little odd" that this overlay appears wherever you start [S21].
- Press and hold: the tile lifts, the rest blurs, and a menu attaches to the tile [`9to5mac-ios-16-home-app-3.jpg`].
- Edit Home View: neighbours slide aside while a tile is dragged [S24]. The resize toggle reflows the grid.
- The Liquid Glass tab bar bubbles and morphs on tab change. NN/g calls this kind of system-wide motion "Motion for motion's sake… distraction" [S31].
- Camera snapshots refresh in place with an age label. The rest of the page is still.

---

## 6. Empty and error states (as documented)

- **First run:** "the setup assistant helps you create a home, where you can add accessories and define rooms". The Home tab offers "Add Accessory" [S3]. New homes start with preset scenes that do nothing until edited [S12].
- **Calm empty statuses** in the chips and categories: "All Off", "No Alerts", "None Playing", "Cleaner", "Activity · No Events Today" [`macstories-ios16-resize-tile.png`, `appstore-1.png`, `apple-guide-ipad-security-category.png`].
- **Unreachable accessory:** the tile's status reads **"No Response"** [S15]. iOS 16 also gathers them as the first item of the More menu, "3 Accessories No Response" [`9to5mac-reorder-rooms-ios16.jpg`]. The app offers no further diagnosis. Apple's fix is a support article of about 15 manual steps: restart accessories, bridges, hubs, router, phone; check VPN; remove and re-add the accessory [S15].
- **Remote control** needs a home hub (Apple TV or HomePod). Without one, the app does not work away from home [S1, S14].
- Not documented: how the app looks while it loads, offline or reconnecting.

---

## 7. What it does best (concrete, transferable to Android)

1. **Rooms as the backbone, categories as status and filter.** Jorge Arango on the iOS 16 redesign: the app "has been restructured to reflect the mental model most people have of their homes". Each category chip is both a status widget and a filter [S27].
2. **The status row works as a summary line.** It names a category and gives a count or range: "Lights 3 On", "Climate 68–72°", "Security 1 Unlocked". The "nothing happening" states are short and calm: "All Off", "No Alerts", "None Playing". A tap opens exactly those devices, grouped by room [S2].
3. **On/off is legible from across the room.** The whole tile flips from recessive dark glass to a bright, near-opaque surface, with a solid coloured icon disc. Black on that bright tile measures 18:1.
4. **A strict, simple grid.** Two columns, standard margins, 10 pt gaps, and one rule for size: large = one column x two rows. Wide small tiles (≈ 2.8:1) fit a two-line label and a 42 pt icon. Climate turns its large tile into a big coloured number.
5. **One big control per device.** The light's control is a huge, forgiving target whose fill shows both level and real colour. Presets sit under the thumb, and settings hide behind one gear.
6. **Peeking horizontal rows** for chips and scenes show "there is more" without explaining it.
7. **Wallpaper as atmosphere, generated gradients as the default.** Ten soft gradients ship, and blur turns any photo into colour, so a home without a chosen picture still looks finished [S22].
8. **One physical device is one tile**, even when it has several functions (fan plus light) [S9].
9. **Predictive ordering on the Watch**: the accessories you are most likely to need come first [S16].

---

## 8. Where it fails (concrete, with evidence)

1. **Hidden and split tap targets.** The tile toggles only on its left icon area; the larger right part opens settings [S2]. A MacRumors forum user put it this way: "Now, just around 20% if the button is dedicated to turning on/off while 80% is dedicated to going into settings… I ended up going into settings most of the time and having to waste time with additional clicks." Even supporters conceded it "isn't intuitive" [S28]. An App Store review headline reads "This app has a low rating because it's unintuitive" [S16].
2. **Editing is hidden and scattered.** Moving and resizing (Edit Home View), section order (a separate list), and name, icon, room, favourite and visibility (Accessory Settings under a gear inside the control) are three or four different places. The Mac does it differently again [S1, S2, S21]. Resize is "a bit hidden" [S22]. Icons mostly cannot be changed [S2, S10]. AppleInsider noted "a lack of device icon options" [S26].
3. **Rooms were demoted.** iOS 16 removed the Rooms tab and swiping between rooms [S26]. Rooms now live in a menu [S22]. A 2026 reader comment on MacRumors' iOS 27 guide still says the UI "is still poop" since swiping between rooms was removed, and cites "no device search" [S19]. That is one user, but it matches the structure.
4. **Clutter at scale.** The Home tab shows every room with every tile in one long scroll. The only remedy is hiding accessories one by one ("Don't Show in Home View"). Apple's own iPad image already has 14 tiles in one room and "Light 1/2/3" repeated across rooms [`apple-guide-ipad-home.png`, `apple-guide-mac-home-b.png`]. App Store review: "Scenes are just an overwhelming wall of same-size items that are tough or impossible to sort and you see all or nothing. You can't hide Automation or Discover tabs." The app is rated **2.2 of 5 from about 7,000 ratings** (US store, 30 Nov 2026) [S16].
5. **Only two sizes, synced everywhere.** There is no wide or full-width tile. Size choices made on the phone also apply on the iPad and Mac [S21]. On watchOS sizes cannot be adjusted [S21].
6. **Sensors are second-class.** "Sensors are grouped by accessory categories at the top of the screen" rather than shown as tiles in their room [S9]. A temperature sensor therefore only appears inside the Climate chip's range.
7. **Failures are silent or unhelpful.** "No Response" is the whole message. Recovery is a 15-step support checklist [S15]. TechRadar (2024): "a total lack of diagnostics to identify why something has gone wrong" (about automations) and "the app is prone to bugs for many users" [S33]. The iOS 27 reader comment lists "scene failures without explanation, and no debug status" [S19].
8. **Glass over photos costs legibility.** NN/g says Liquid Glass "obscures content" [S31]. My measurements show Home's chips at 2.1–3.5:1 and on-tile secondary text at 3.3:1. Apple has since added an opacity option system-wide [S32].
9. **Reliability shapes trust more than the layout.** The 2022 architecture was pulled after devices got stuck "updating" or disappeared [S29]. Homes not migrated by 10 Feb 2026 risked accessories that "malfunction" or a home that disappears [S30].
10. **Dangerous actions sit behind a casual tap.** Apple documents locking and unlocking the front door as a tap on the tile icon, including from a category overlay [S2]. The docs describe no press-and-hold or confirmation step.

---

## Lessons for Zuhause

- **One tile, one action, whole surface.** Never split a tile into a toggle zone and a settings zone (Apple's 20/80 split is its most criticised interaction). The details sheet needs a single visible affordance of at least 48 dp, kept apart from the tap area. Press and hold already belongs to edit mode in our brief, so Apple's press-and-hold menu is not available to us either.
- **Build the status line from category counts, Apple-style, but as one sentence.** "4 lights on · Patio door open" maps to Apple's "Lights 3 On / Security 1 Unlocked". Its quiet form is one calm phrase ("All quiet"). A tap opens exactly the concerned devices, grouped by room, as Apple's category view does.
- **Show on/off by flipping the surface, not with hue.** Off is a recessive tone derived from the backdrop; on is a near-opaque light surface with our single accent on the icon. Apple's per-category colours (yellow, teal, blue) would break our one-accent rule. Their contrast is the part worth copying.
- **Adopt the grid arithmetic, not Apple's sizes.** Two columns, 16 dp margins (20 dp on wide phones), ~10–12 dp gaps; large = 1 column x 2 rows. Add the wide size (2 columns x 1 row) that Apple lacks. Apple's 62 pt small tile sits below our 64 dp primary target, so our small card must be at least 64 dp high, with an icon area of at least 48 dp.
- **Put brightness on the card the way Apple draws it in the sheet.** The fill shows the level, the fill colour is the lamp's real colour. Use a horizontal drag with a clear threshold so a tap still toggles. Colour presets go in the sheet.
- **Rooms stay a destination, never a menu.** Apple's demotion of rooms (no swipe, room list in "...") is a documented regression. Keep the large sliding room cards with the next one peeking, the back gesture, and an "All rooms" grid from about six rooms.
- **Keep Home bounded.** Apple's Home tab grows with every device and needs per-device hiding. Our Home shows favourites and room cards only. Sensors appear as values on room cards and inside rooms, not only in a summary.
- **Put every edit in one on-canvas edit mode.** Take Apple's good bits: tiles slide aside while dragging, and a resize badge sits on the card. Drop its spread across Edit Home View, a separate Reorder list, Accessory Settings and Room Settings. Icon, name, room, hide, pin, backdrop and reset all live in the same mode, with undo.
- **Keep the gradient default, drop the glass.** Ship calm generated backdrops as the normal case, as Apple's ten gradients are. Never let controls become translucent over a photo: Apple's chips measure 2.1–3.5:1. Compute contrast against the worst spot, as the brief requires.
- **Fail on the card, kindly and in place.** "No response" shows on the card itself and in the status line, with one plain sentence and an automatic retry. Never hide it in a menu or send people to a checklist. Locks act on press and hold only. Apple's tap-to-unlock is the counter-example.

---

## Evidence files (`apple-home/`)

| file | what it shows | source |
|---|---|---|
| `apple-guide-ios27-home-tab.png` | iOS 27 Home tab, Liquid Glass: chips, cameras, scenes, room "Main" with one large and several small tiles, floating tab bar | [S1] |
| `appstore-1.png` … `appstore-7.png` | App Store iPhone screenshots (1320 x 2868): Home tab, thermostat control, cameras, clip search, Adaptive Temperature, Activity, guest access | [S16] |
| `appstore-8.png` | App Store iPad screenshot: sidebar, thermostat card over the Home tab | [S16] |
| `apple-com-homeapp_startframe…jpg`, `…endframe…jpg` | apple.com frames: large lock and thermostat tiles, collapsed title on scroll | [S17] |
| `apple-com-hero…jpg`, `apple-com-apple_homeview…jpg` | Home across iPad/iPhone/Watch and the HomeView hub with compact chips (icon + number) | [S17] |
| `apple-guide-ipad-home.png`, `apple-guide-ipad-security-category.png`, `apple-guide-ipad-getstarted-devices.png` | iPad Home tab at density, Security category view | [S6, S8] |
| `apple-guide-mac-home-a.png`, `apple-guide-mac-home-b.png` | Mac Home screen, repeated "Light 1/2/3" names, 4-column grid | [S9] |
| `matteralpha-ios18-light-control.png` | iOS 18 Home tab in blue wallpaper; light control with coloured pill and presets | [S35] |
| `9to5mac-ios-16-home-app-3.jpg`, `-4.jpg` | tap zones, press-and-hold menu, resize flow | [S22] |
| `9to5mac-ios-16-home-app-wallpapers.jpg`, `9to5mac-ios-16-homekit-1.jpg` | built-in gradient wallpapers; + and More menus | [S22] |
| `9to5mac-reorder-rooms-ios16.jpg` | More menu with "3 Accessories No Response", room list, Reorder Sections list | [S23] |
| `macstories-ios16-*.png` | old "sea of square tiles", resize badge, sections, categories | [S21] |

## Sources

- [S1] Apple, iPhone User Guide (iOS 27), "Intro to Home on iPhone": https://support.apple.com/guide/iphone/intro-to-home-iph22d98bbca/ios
- [S2] Apple, "Control accessories with Home on iPhone": https://support.apple.com/guide/iphone/control-accessories-iph0a717a8fd/ios
- [S3] Apple, "Set up accessories with Home on iPhone": https://support.apple.com/guide/iphone/set-up-accessories-iph125110541/ios
- [S4] Apple, "Create and use scenes in Home on iPhone": https://support.apple.com/guide/iphone/create-and-use-scenes-iphb96e3f655/ios
- [S5] Apple, "Add more homes with iPhone": https://support.apple.com/guide/iphone/add-more-homes-iph4fd8a0b89/ios
- [S6] Apple, iPad User Guide, "Intro to Home on iPad": https://support.apple.com/guide/ipad/intro-to-home-ipad59e50d78/ipados
- [S7] Apple, "Set up accessories with Home on iPad": https://support.apple.com/guide/ipad/set-up-accessories-ipad395134af/ipados
- [S8] Apple, "Control accessories with Home on iPad": https://support.apple.com/guide/ipad/control-accessories-ipad82770048/ipados
- [S9] Apple, Home User Guide (Mac), "Control Home accessories on Mac": https://support.apple.com/guide/home/overview-hmeb738f98cf/mac
- [S10] Apple, "Change lighting options for Home on Mac": https://support.apple.com/guide/home/lights-hme70e5a4324/mac
- [S11] Apple, "Choose tiles to appear on the Home screen on Mac": https://support.apple.com/guide/home/home-screen-hme725726702/mac
- [S12] Apple, "Coordinate accessories with scenes in Home on Mac": https://support.apple.com/guide/home/scenes-hmeb4159f00f/mac
- [S13] Apple, "Add rooms to Home on Mac": https://support.apple.com/guide/home/add-rooms-hmeeae4b952e/mac
- [S14] Apple, "Control your home remotely with iPhone": https://support.apple.com/guide/iphone/control-your-home-remotely-iph1d10f7f2b/ios
- [S15] Apple Support, "If your HomeKit or Matter accessory isn't responding in the Home app": https://support.apple.com/en-us/102056
- [S16] App Store listing "Home" by Apple (description, screenshots, rating 2.2 / ~7K ratings, reviews), read 30 Nov 2026: https://apps.apple.com/us/app/home/id1110145103
- [S17] Apple, Home app product page: https://www.apple.com/home-app/
- [S18] Apple, iOS 27 page: https://www.apple.com/os/ios/
- [S19] MacRumors, "iOS 27 Home App: 10+ New HomeKit Features" (and reader comments): https://www.macrumors.com/guide/ios-27-home/
- [S20] 9to5Mac, "Here's everything new for Apple's Home app in iOS 27" (8 Oct 2026): https://9to5mac.com/2026/10/08/heres-everything-new-for-apples-home-app-in-ios-27/
- [S21] MacStories (John Voorhees), "Everything New Coming to the Home App in iOS 16 and macOS Ventura" (Aug 2022): https://www.macstories.net/stories/everything-new-coming-to-the-home-app-in-ios-16-and-macos-ventura/
- [S22] 9to5Mac (Michael Potuck), iOS 16 Home app hands-on (14 Sep 2022): https://9to5mac.com/2022/09/14/ios-16-home-app-homekit/
- [S23] 9to5Mac, "iOS 16 Home app: How to reorder rooms and sections" (10 Oct 2022): https://9to5mac.com/2022/10/10/reorder-home-app-rooms-ios-16/
- [S24] MacRumors (Tim Hardwick), "How to Reorganize the Home View in Apple's Home App" (15 Mar 2023): https://www.macrumors.com/how-to/reorganize-home-view-home-app/
- [S25] MacRumors, "iOS 16 Introduces Entirely Overhauled Home App to Focus More on Reliability and Ease of Use" (7 Jun 2022): https://www.macrumors.com/2022/06/07/ios-16-entirely-overhauled-home-app/
- [S26] AppleInsider, "Hands on: Apple's Home app in iOS 16 has an all-new design" (21 Jul 2022). The page returned 403 to my client, so it is cited from search-result excerpts only: https://appleinsider.com/articles/22/07/21/hands-on-apples-home-app-in-ios-16-has-an-all-new-design
- [S27] Jorge Arango, "TAOI: Apple Home App Redesign" (7 Jun 2022): https://jarango.com/2022/06/07/apple-home-app-redesign/
- [S28] MacRumors Forums, "iOS16 Home app's button redesign doesn't make sense" (from 15 Jul 2022): https://forums.macrumors.com/threads/ios16-homeapps-button-redesign-doesnt-make-sense.2351238/
- [S29] 9to5Mac, "iOS 16.4 reintroduces new HomeKit architecture that was pulled due to multiple issues" (16 Feb 2023): https://9to5mac.com/2023/02/16/ios-16-4-reintroduces-new-homekit-architecture-that-was-pulled-due-to-multiple-issues/
- [S30] MacRumors, "Reminder: Update Your Apple Home App Immediately to Avoid Issues" (9 Feb 2026): https://www.macrumors.com/2026/02/09/update-apple-home-app-by-tomorrow/
- [S31] Nielsen Norman Group (Raluca Budiu), "Liquid Glass Is Cracked, and Usability Suffers in iOS 26" (10 Oct 2025): https://www.nngroup.com/articles/liquid-glass/
- [S32] MacRumors, "Here's How the iOS 26.1 Transparency Toggle Changes Liquid Glass" (20 Oct 2025): https://www.macrumors.com/2025/10/20/ios-26-1-transparency-option-liquid-glass/
- [S33] TechRadar (Josephine Watson), "Even Apple Intelligence can't save the smart home if Apple won't fix its infuriating Home app" (29 Jun 2024): https://www.techradar.com/home/smart-home/even-apple-intelligence-cant-save-the-smart-home-if-apple-wont-fix-its-infuriating-home-app
- [S34] MacRumors, "How to Change the Home App Wallpaper" (20 Feb 2019): https://www.macrumors.com/how-to/change-home-app-wallpaper/
- [S35] Matter Alpha (Christopher Close), "How to Use Apple Home Adaptive Lighting With Your Matter Lights" (29 Aug 2024): https://www.matteralpha.com/how-to/apple-home-adaptive-lighting-matter-lights
