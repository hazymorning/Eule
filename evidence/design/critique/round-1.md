# Critique round 1: triage

2026-12-01. Input: the findings of three fresh critics (areas foundations-cards, home-room, sheets-edit), each quoted verbatim below with its decision. Reference: `spec/` as of round 0, the catalog renders in `evidence/design/catalog/`, and `/home/user/Eule` `dev` at `b688de9`.

Rule applied (brief 4): accept where the specification is wrong, ambiguous or not exact (change the specification first, then name the code change), or where the build deviates from it (a defect: code change only); reject only a misreading of the render or the specification, or a preference no clause supports. Every changed place in `spec/` is marked "round 1".

Outcomes: **spec** (the specification changes; code follows), **code** (the specification stands; code must follow it). Accepted: 69 (one in part: finding 21's "Unresolved" files are stale renders). Rejected: 0.

Code changes are listed once at the end under **A** (tokens, palette, backdrops, foundations, control cards) and **B** (Home and room parts, room transition parts, sheets, edit mode, form pieces, catalog procedure); each finding names the items it needs.

Unverified readings: finding 18 (U+202F on CLDR 42+) and finding 33 (missing sharp top) were accepted on their stated plausibility; the changes make both hold whether or not the reading is right.

## Foundations and control cards (foundations-cards)

### R1-1

> **Area:** foundations-cards  
> **Where:** cards/catalog.lightCard-small1-generatedSage-{light,dark}-1.0-small.png, row 3 'pressed · off' and 'pressed · on'; the same on lightCard-wide1/large1, switchCard-small1/wide1, mediaCard-wide1 and detectorCard-small1 ('pressed · open', 'pressed · water')  
> **Clause:** components 3.3 (pressed off: surfacePressed; pressed on: litPressed), 3.12 (pressedOverlay on warningSurface), 1.2  
> **Problem:** Pressed cards only shrink; their fill never changes. Measured pixels match rest exactly: pressed off is (208,207,190) like off, the unfilled lit part is (254,242,221) like on, and pressed water is (200,58,53) like water. The pressed roles the spec requires (surfacePressed, litPressed, pressed overlay) are never shown, although colourRoles proves surfacePressed exists.

**Decision:** Accepted: code. The specification is exact here (components 1.2, 3.3, 3.12; foundations 12.5): a pressed card lerps its surface by its press fraction. The build scales but never changes the fill. Components 9 now also says the catalog renders the pressed state at fraction 1, so the pressed surface shows.

**Code:** A1.

### R1-2

> **Area:** foundations-cards  
> **Where:** cards/catalog.sensorCard-small1-generatedSage-light-1.0-small.png: 'humidity' (row 2 right), 'power · kW' and 'energy · 0.42' (row 3), 'text value' (row 4 left); the same in sensorCard-wide1 on every backdrop  
> **Clause:** foundations 6.4 (icon_humidity = droplet, icon_power = zap, icon_sensor = gauge)  
> **Problem:** Humidity, power, energy and the text-value sensor all use icon_air (wind lines). Only temperature gets its own icon, so the main icon does not show the sensor kind.

**Decision:** Accepted: code. Foundations 6.4 is exact; the catalog fixtures pass `icon_air` for every non-temperature sensor. Components 3.11 now names the icon per kind next to the layout, so the fixture has one place to follow.

**Code:** A2.

### R1-3

> **Area:** foundations-cards  
> **Where:** cards/catalog.climateCard-small2-generatedSage-*-{1.0,1.3,2.0}-small.png, 'edit · hidden' (last row); climateCard-large2 'edit · hidden'  
> **Clause:** components 3.15 (icon_hide at the top right, where the handle would be), 3.2 (aside at the end of the top row; space is kept clear only for the handle)  
> **Problem:** The aside value '20.6°' is drawn under the hide mark, so the two overlap in light and dark at every scale. The spec reserves 52 dp for the handle but nothing for the hide mark, so a type with an aside always collides with it.

**Decision:** Accepted: spec. A gap: 3.2 kept 52 dp free only for the handle. Components 3.2 and 3.15 now keep the aside 52 dp from the right edge whenever the hidden mark (or the `WarningMark`) is there, and centre the mark in the 48 dp square where the handle's target would be.

**Code:** A3.

### R1-4

> **Area:** foundations-cards  
> **Where:** cards/catalog.lightCard-small1-imageDark-light-1.0-small.png 'unavailable' (row 5 right); also imageBright-dark and imageSaturated-dark  
> **Clause:** brief 3.5 (essential icons 3:1 against the rendered backdrop at its worst spot); foundations 9.1 (outline essential 3:1), 9.6.6  
> **Problem:** Only the dashed outline marks an unavailable card. Over a washed image it measures 2.1:1 (imageDark light, (113,112,110) on (174,170,166)), 2.3:1 (imageBright dark) and 2.1:1 (imageSaturated dark). Spec 9.6.6 solves only onSurface and onSurfaceMuted against the image, so outline is never checked there.

**Decision:** Accepted: spec. A real hole in the guarantee: the dashed outline is the only mark of an unavailable card, and it was never solved against the image. Foundations 9.1 (`outline` also on the washed soft layer), 9.6.6 (lever 2 raises the wash until `outline` holds `Contrast.nonText`), 9.7 tests 2 and 3.

**Code:** A4.

### R1-5

> **Area:** foundations-cards  
> **Where:** cards/catalog.sensorCard-small2-generatedSage-light-1.3-small.png '42 characters' ('Kinderz-immer'); lightCard-large2 and climateCard-large2 1.0 '42 characters' ('Kinderzim-mer')  
> **Clause:** foundations 2.3 (hyphenation with the app locale; a word breaks only when longer than its line), components 0.7 (hyphenation is the last resort)  
> **Problem:** German control names get English hyphenation patterns, which gives the wrong German break 'Kinderz-immer'. Names come from Home Assistant in any language, but the spec ties hyphenation to the app locale. Hyphens.Auto also splits words that would fit on the next line ('Kinderzim-mer' on a full-width Large card), which contradicts the spec's own 'last resort' rule.

**Decision:** Accepted: spec. Both halves are right. `Hyphens.Auto` with `LineBreak.Paragraph` lets the optimiser hyphenate words that fit, and the app locale's patterns are wrong for German names on an English phone. Foundations 2.3 now lays out without hyphenation first and with it only when a word is wider than its line; names use the home's language (`Home.language`) for their patterns. Components 1.1 (`AppText`, `nameLocale`).

**Code:** A5.

### R1-6

> **Area:** foundations-cards  
> **Where:** cards/catalog.climateCard-small2-…-1.3-small.png 'unavailable'; lightCard-small2-…-1.3-small.png 'image · unavailable'; mediaCard-small1/wide1-…-2.0 'unavailable' (Wide with art)  
> **Clause:** components 0.4 (a state value is never cut), 0.7 (layouts reflow before a word gets less than its width), brief 5 (200 %)  
> **Problem:** The state 'Not reachable' breaks as 'Not reach-/able'. At 2.0 the media Wide art row also cuts 'Marconi Union · Sp…' and the track title to a few characters. Spec 0.7 has no reflow rule for the media art row, and the two-column grid at 1.3 has none either.

**Decision:** Accepted: spec. "Not reach-/able" is the hyphenation defect of finding 5 (the word fits its own line); with foundations 2.3 it wraps whole. The media art row had no reflow: components 0.7 (by scale) and 3.9 move the art into the top row from 1.5 and give the text the full width. The two-column grid at 1.3 needs no rule of its own once words that fit are not hyphenated and the reflows by need apply (0.7).

**Code:** A6.

### R1-7

> **Area:** foundations-cards  
> **Where:** cards/catalog.sensorCard-small2-generatedSage-light-1.0-small.png '42 characters' (row 1 right); 1.3 render of the same  
> **Clause:** components 0.4 (names at most 2 lines, state lines at most 2 lines; lead and value)  
> **Problem:** A favourite sensor's state line runs to 4 lines at 1.0 and 6 at 1.3 ('Living Room / Deckenleuchte / Kinderzimmer mit / Sternhimmel'). Next to it, the '40 characters' case is cut at 2 lines. The lead-and-value rule does not cap the value's lines, so the spec is ambiguous and the catalog treats the two cases differently.

**Decision:** Accepted: spec. 0.4 did not cap a value that is itself a name. Components 0.4 adds the third case (value longer than a line: lead dropped; a name value cut at its second line) and 3.11 makes a favourite sensor's name line a lead and value, so it is at most 2 lines like the 40-character case.

**Code:** A7.

### R1-8

> **Area:** foundations-cards  
> **Where:** palette/catalog.backdrops-room-generatedSage-{light,dark}-2.0-small.png (meta line); backdrops-roomFace-…-2.0-small.png (lower card)  
> **Clause:** components 0.4 (a state value is never cut; lead and value), brief 5 (200 %); components 4.5 sets the meta to '1 line, …'  
> **Problem:** At 200 % the room meta reads '21.3° · 46% humidi…' and the room card error reads 'Lights didn't resp…', so the value is cut. Spec 4.5 prescribes this single ellipsised line, which contradicts the spec's own lead-and-value rule and the brief's 200 % bar.

**Decision:** Accepted: spec. 4.5's "1 line, …" contradicted 0.4. Components 4.5 now lays the header meta out as lead and value, never cut; 4.1 says the room card's error text replaces the meta in the meta's style, wraps and is never cut.

**Code:** B8.

### R1-9

> **Area:** foundations-cards  
> **Where:** palette/catalog.backdrops-roomFace-generatedSage-light-1.0-small.png, lower card ('Lights didn't respond')  
> **Clause:** foundations 9.4 (warning must meet 4.5:1 on its list of roles), components 4.1 (error shown in warning on the generated face), brief 3.5  
> **Problem:** Room cards draw warning text on roomFaceStart/roomFaceEnd, but neither role is in warning's requirement set, so ContrastTest never proves it. On Sage it measures 4.69:1, only just above the target, and other hues are unproven.

**Decision:** Accepted: spec. Foundations 9.4 adds `roomFaceStart` and `roomFaceEnd` to `warning`'s set (and the washed soft layer, findings 38 and 56); 9.6.5 solves `warning` against those nine roles; 9.7 test 2 checks it on the face's stops and between them.

**Code:** A4.

### R1-10

> **Area:** foundations-cards  
> **Where:** palette/catalog.backdrops-{home,room,roomLongName}-*-*.png, the 'Ceiling light / Off' card under the header  
> **Clause:** components 3.2 (main icon in the top row); foundations 15 (the frame shows 'the first cards')  
> **Problem:** The sample card on every palette page has an empty top row with no main icon. The same light card has its icon on the card pages.

**Decision:** Accepted: code. Components 3.2 requires the main icon; the palette page's sample card omits it. Catalog fix only.

**Code:** A10.

### R1-11

> **Area:** foundations-cards  
> **Where:** palette/catalog.backdrops-room-*-light-1.0-small.png (e.g. imageDark): the sharp top spans x 40–680 px  
> **Clause:** foundations 15 (a palette page's frame is W × (Scrims.roomTopHeight + Sizes.cardHeightLarge))  
> **Problem:** The frame is inset 20 dp on both sides, so it is 320 dp wide on the 360 dp phone instead of W. The room-top text zone and card widths are therefore shown at a different width than the app draws.

**Decision:** Accepted: code. Foundations 15 says W; the page insets the frame by the margin. Catalog fix only.

**Code:** A10.

### R1-12

> **Area:** foundations-cards  
> **Where:** palette/catalog.*-photoBedroom|photoGarden|photoKitchen|photoLivingRoom-*.png  
> **Clause:** foundations 15 (the catalog backdrop list; 'no third-party photo enters the repository'), components 9 (matrix)  
> **Problem:** The palette pages render four photo backdrops that are not in the spec's catalog backdrop list, and the card pages do not render them. Either the spec list is incomplete or the catalog differs from it, and photos may have entered the repository.

**Decision:** Accepted: spec. The list was incomplete. The photos are the tidy instance's area pictures, exported to `/tmp` and passed to the render harness (`-Prender.photos`); checked: no photo is in `/home/user/Eule` or in the workspace's git, and renders are ignored. Foundations 15 now names photo backdrops: palette pages only, outside the matrix, never committed. No code change.

**Code:** none.

### R1-13

> **Area:** foundations-cards  
> **Where:** foundations/ (only catalog.icons-set-generatedNeutral-* and catalog.icons-sizes-generatedNeutral-light-1.0-*)  
> **Clause:** components 9 (every text style once with fontWeightAdjustment 300; matrix with generatedSage at 1.0/1.3/2.0), foundations 2.2, brief 4 (catalog in every theme and backdrop)  
> **Problem:** No type page (text styles, bold-text 300), spacing, radii or strokes page exists. Icons are only on generatedNeutral, not on the reference generatedSage, and never at 1.3. icons-sizes has no dark and no 2.0 render, so the IconSizes.maxScale 1.25 sizes never appear. The folder's sources.md claims 7 pages and 56 PNGs; 10 are present.

**Decision:** Accepted: spec and code. The code has `typeRamp`, `spacing`, `radii` and `icons` entries, but the folder holds only stale icon renders from the placeholder palettes (09:45) with a stale `sources.md`, and the type ramp has no bold-text rows and there is no strokes page. Foundations 15 now names the foundation pages, their content (bold-text rows, `strokes`, icon sizes at 1.3 and 2.0) and their matrix (`generatedSage`, reference matrix; pass 2's code used `generatedNeutral`).

**Code:** A13.

### R1-14

> **Area:** foundations-cards  
> **Where:** palette/catalog.colourRoles-accentRoles- and -warningRoles-generatedSage-*.png  
> **Clause:** foundations 9.1 (coverBand: onLit, onLitDisabled, warningOnLit 4.5:1; accentOnLit, accentOnLitDisabled 3:1), 9.1 surfacePressed vs lit ≥ 1.5, 9.4 warningOnImage; README ('must' means the catalog shows it)  
> **Problem:** The role pages leave out the round-0 coverBand pairs, surfacePressed against lit, and warningOnImage under the room-card scrim. These required contrasts are not shown anywhere a critic can check.

**Decision:** Accepted: spec and code. Components 9 now requires the colour role pages to show every "Must meet" pair of foundations 9.1 to 9.4 with its ratio and target, naming the cover-band pairs, `surfacePressed` against `lit`, `lit` against `surfaceField` and `warningOnImage` under its scrim.

**Code:** A14.

### R1-15

> **Area:** foundations-cards  
> **Where:** cards/catalog.lockCard-small1-…-1.0-small.png 'drain · locked' (row 5 left); lockCard-small2 'drain · unlocked' (row 1 left)  
> **Clause:** components 0.3.5 (released between 100 ms and completion: progress drains and 'a release also shows Hold to unlock')  
> **Problem:** The drain stills read 'Locked' and 'Unlocked' instead of 'Hold to unlock' and 'Hold to lock'.

**Decision:** Accepted: spec. 0.3.5 says what a release shows, but the drain still did not say which drain it is. Components 3.13 adds a "draining" row (release: "Hold to unlock" / "Hold to lock"; a move or scroll with the finger down: the real line) and makes the catalog's drain still the release case.

**Code:** A15.

### R1-16

> **Area:** foundations-cards  
> **Where:** cards/catalog.genericCard-small1-generatedSage-*-1.0-small.png 'opens · as sent' (Lawn Mower)  
> **Clause:** brief 5 (German written as German; copy short and concrete); copy.md card_generic_*  
> **Problem:** The state line shows Home Assistant's raw lower-case 'mowing'. copy.md has no lawn-mower states (mowing, error), so a German UI would show English raw states. Spec gap.

**Decision:** Accepted: spec. A copy gap. copy.md now has a key for every fixed state of every Generic domain (vacuum, lawn mower, alarm panel, water heater, on/off domains), with the map from Home Assistant's state to the key; a select's option and a number's value stay data; a button has no state line; anything new is shown as sent and checked in the phase 4 copy pass. German drafts marked as P3.

**Code:** A16.

### R1-17

> **Area:** foundations-cards  
> **Where:** foundations 6.3/6.4 vs foundations 2.4; foundations/catalog.icons-set-generatedNeutral-light-1.0-small.png (cooler, mode_off, scene_off) and cards/catalog.lightCard-small1-…-2.0-small.png (icon ≈ 35 dp)  
> **Clause:** foundations 6.3 ('Icons are never drawn at a size not in 6.5'), 2.4 (icons scale by min(f, 1.25) or by the text factor), 6.4 (shared sources)  
> **Problem:** The spec contradicts itself: 2.4 produces sizes such as 35 dp or 40 dp that 6.3 forbids, and the 2.0 renders show such sizes. 6.4 also says icon_cooler shares a source with icon_mode_off and icon_scene_off, but cooler is 'minus' and the other two are 'power-off', as the icon set render shows.

**Decision:** Accepted: spec. Both contradictions are real. Foundations 6.3 now says every icon starts from a 6.5 token and only 2.4 scales it, with the stroke rebuilt per rendered size; 6.4 lists the shared sources correctly (`icon_cooler` shares none) and completely.

**Code:** A17.

### R1-18

> **Area:** foundations-cards  
> **Where:** cards/catalog.cameraCard-*-generatedSage-*-1.0-small.png ('Still · 6:38 PM')  
> **Clause:** foundations 2.1 (formats use no U+202F; Figtree lacks it), foundations 10 (12-hour example '6:32 pm')  
> **Problem:** The catalog shows the 12-hour 'PM' form, which differs from the spec's example. DateTimeFormatter.ofLocalizedTime(SHORT) in English 12-hour emits U+202F before AM/PM on CLDR 42+ (Android 14+), which contradicts 2.1's claim and falls back to another font. Plausible; not verifiable from pixels.

**Decision:** Accepted: spec. Plausible and not worth the risk: `ofLocalizedTime(SHORT)` ignores the system's 12/24-hour setting and, on CLDR 42+, puts U+202F before the day period, which Figtree lacks. Foundations 10 now builds the time from `is24HourFormat`: `HH:mm`, or `h:mm` + U+0020 + the locale's `amPmStrings`; the examples show en-US "PM" and en-GB "pm". Screens 12 updated.

**Code:** A18.

### R1-19

> **Area:** foundations-cards  
> **Where:** palette/catalog.backdropSet-set-generatedNeutral-light-1.0-small.png, 'generatedHeather' (row 3 right)  
> **Clause:** brief 5 ('no purple-blue gradients'), foundations 9.6.3 (slot 285° kept at C 0.0233)  
> **Problem:** The generated Heather backdrop is a visibly lavender, blue-violet vertical gradient. The chroma cap still leaves a purple-blue gradient room backdrop that the brief excludes.

**Decision:** Accepted: spec. The palette decision foresaw this risk and named the step ("steepen the taper, do not delete slots"). Foundations 9.6.2 now caps 280–320° at 0.012 (`Seeds.violetChroma`), falling from 0.05 over 250–280° and rising back over 320–340°; slots 285° and 315° become near-neutral; 9.6.3, 9.6.9 and 15 follow.

**Code:** A19, A-TOK.

### R1-20

> **Area:** foundations-cards  
> **Where:** cards/catalog.switchCard-small1/wide1, genericCard-small1 (toggles), mediaCard-small2/wide2, sceneCard-small1  
> **Clause:** components 3.3 (error off and error on are distinct appearances; pending to on and to off), components 9 (every state), brief 4  
> **Problem:** Light cards show error · off, error · on, pending · on and pending · off. Switch and generic-toggle cards show only error · off and pending · on, so the lit error (warningOnLit outline and mark) and switching off are not rendered for them.

**Decision:** Accepted: spec and code. 3.3 has both error rows and both pending directions; the catalog rendered them only for the light card. Components 3.3 now says every toggling card (Light, Switch, toggling Generic, Media) shows error off, error on, pending to on and pending to off in the catalog.

**Code:** A20.

## Home and room (home-room)

### R1-21

> **Area:** home-room  
> **Where:** catalog.roomCardUnresolved-*, roomTileUnresolved-*, roomTransitionUnresolved-* (all pages; e.g. roomCardUnresolved-page1 core sheet, 2.0 columns)  
> **Clause:** components 9 ("an entry is never named 'unresolved': a gap goes into the specification first"); brief 4 (a gap is closed in the specification first, then in code; a deviation is a defect)  
> **Problem:** Three catalog entries are named "Unresolved" and render the withdrawn pass-2 layouts. At 2.0 the room card has its disc at the bottom and cuts the meta to "21.3° · L…", and the tile cuts it to "1 lig…" / "Not …". They also skip the fixed matrix: 18 renders each, with no 1.3 and no generatedSlate, Rose, Clay or Home. The :app roomTransition stills (travelling name, veil, disc-to-bar morph, 40-character name at 200 % at p 0.3) that foundations 15 requires are not among the renders. roomTransitionUnresolved stands in for them.

**Decision:** Accepted in part: spec and code. The "Unresolved" part misreads the folder: those 144 PNGs are stale renders from 12:48, before `b6c7aa9` (15:43) removed the three entries; no catalog entry named "unresolved" exists on `dev`. The page-level fix is procedural: components 9 now requires a page to be rendered into an emptied folder. The missing transition stills are a real gap: the `:app` specimen can only exist with the app shell, which comes after the phase 1 gate. Foundations 15 now has the `:design` entry `roomTransitionParts` draw every still of the decision whole (name with its veil, the card-style copy, the disc-to-bar morph) in a whole-window frame.

**Code:** B21.

### R1-22

> **Area:** home-room  
> **Where:** catalog.home-room, all entries (file names carry backdrop/theme/scale/phone only)  
> **Clause:** components 9 matrix ("lit states once per accent (Lamp, Moss, Lagoon, Delft, Heather, Graphite), on generatedHome"); brief 4 (catalog in every state, size, theme and backdrop)  
> **Problem:** No page in this area is rendered per accent. The lit room-light disc, the lit room-light bar with its litFill, drag and disabled-on states, and lit room tiles exist only in Lamp. The palette pages show role swatches, not these components.

**Decision:** Accepted: spec and code. The matrix already required it. Components 9 now says the matrix applies to every area and lists the entries with lit states that take the accent row (room card, tile and row discs, room-light bar, room header, sheets and sheet controls).

**Code:** B22.

### R1-23

> **Area:** home-room  
> **Where:** catalog.statusLine-page2, core sheet, sample "42 characters" (and "warnings first" at 1.3/2.0: "Bathroom Leak Sensor: …")  
> **Clause:** components 0.4 (a state value is never cut; lead-and-value rule); screens 1.3; brief 3.3/3.5 (child-proof, warnings)  
> **Problem:** A warning part "<name>: water detected" is cut at two lines and the value is lost. Only a red "Deckenleuchte Kinderzimmer mit S…" or "Bathroom Leak Sensor: …" remains, so the line no longer says what was detected. Spec 5.2 gives status parts a plain 2-line cut instead of the lead-and-value rule.

**Decision:** Accepted: spec. A warning that loses what was detected fails the brief's child-proof principle. Components 5.2 adds `StatusPart(name, format)`: only the name is shortened with "…", the format's words stay whole.

**Code:** B23.

### R1-24

> **Area:** home-room  
> **Where:** catalog.statusLine-page2, core sheet, sample "pressed" (light 1.0, original y≈1750)  
> **Clause:** components 5.2 ("pressed: text and chevron in muted")  
> **Problem:** The pressed part is drawn only scaled. Its text stays onSurface: the darkest pixel (23,23,14) is identical to the rest state "12 lights on" above it, not onSurfaceMuted.

**Decision:** Accepted: code. Components 5.2 is exact ("pressed: text and chevron in muted").

**Code:** B24.

### R1-25

> **Area:** home-room  
> **Where:** catalog.notice-page1 and catalog.homeHeader-page1 and catalog.topBar-page1, 2.0 columns  
> **Clause:** brief 5 (200 % font must hold); components 5.5 ("1 line, …"); jury 16 as cited in 5.5 (states told apart in text)  
> **Problem:** At 2.0 the notice reads "Home Assistant is…", "Reconnecting to …", "Home Assistant …" (not reachable) and "Update 0.3.0 i…". The part that names the state is cut, so starting and not reachable read the same. Spec 5.5 protects only "as of" as a value and leaves the rest to a 1-line cut.

**Decision:** Accepted: spec. The notice names the state, so it is a state value. Components 5.5: never cut, wraps; with "as of" the lead wraps instead of being cut.

**Code:** B25.

### R1-26

> **Area:** home-room  
> **Where:** catalog.homeComposed-full, core sheet (1.0, 1.3, 2.0, small and large), favourite "Movie night"  
> **Clause:** screens 1.4 ("Scenes with no state line show the room only"; state line starts with the room)  
> **Problem:** The Movie night favourite shows only its name, with no room line. Every other favourite carries its room, for example "Kitchen · Off".

**Decision:** Accepted: code. Screens 1.4 is exact; the fixture leaves the scene's room out. Screens 1.4 now also says the room is the scene's state line, in muted.

**Code:** B26.

### R1-27

> **Area:** home-room  
> **Where:** catalog.roomComposed-calm and catalog.roomComposed-grouped, core sheets  
> **Clause:** screens 10 (one status change updates every place in the same frame); brief 4.2 (realistic data)  
> **Problem:** The room-light bar reads "1 of 3 on · 75%" but does not match the cards below it. Calm has 2 light cards, 1 on. Grouped has 4 light cards with Ceiling and Reading lamp both on (2 of 4). The composed room contradicts itself.

**Decision:** Accepted: code. A fixture defect. Components 9 now requires composed pages to come from one fixture whose summaries follow from what is shown.

**Code:** B27.

### R1-28

> **Area:** home-room  
> **Where:** catalog.roomLightBar-page2, core sheet, sample "draggingFromOff" (all backdrops)  
> **Clause:** components 4.6 (state text "1 of 3 on · 75%" / "Lights off" / "Light off"); copy room_lights_of_on  
> **Problem:** The state line reads a bare "12%". That format is not in the spec or copy. Dragging from off turns on every dimmable light (0.3.4), so the line should read "3 of 3 on · 12%" or similar.

**Decision:** Accepted: spec. A gap: 4.6 had no drag text. While a drag runs the bar reads "n of m on · p%", with n the lights the drag sets.

**Code:** B28.

### R1-29

> **Area:** home-room  
> **Where:** catalog.roomTile-page2, core sheet, "light error" vs catalog.roomCard-page2 "light error"  
> **Clause:** components 4.4 (tile states "as RoomCard"), 4.1 (error: meta line in warning; meta is body/support, not bold)  
> **Problem:** The tile sets "Lights didn't respond" in a semibold style (supportStrong) and the room card sets it in regular weight. The same error is styled two ways, and the tile's style is not the one its spec names.

**Decision:** Accepted: spec. 4.1 named no style for the error. Components 4.1 and 4.4: the error replaces the meta in the meta's own style at regular weight (`body` on the card, `support` on the tile).

**Code:** B29.

### R1-30

> **Area:** home-room  
> **Where:** more sheet roomTile-page2 imageBright light and dark, "lights unavailable" (original catalog.roomTile-page2-imageBright-light-1.0-small.png y≈2420–2550)  
> **Clause:** brief 3.5 (essential icons 3:1 against the rendered backdrop at its worst spot); components 4.2 (unavailable on image: outline and icon in onImageMuted)  
> **Problem:** On the tile, and on the room card at f ≥ 1.5, the disc sits above the scrim on the sharp image. The unavailable disc has no fill, so its white icon and white dashed outline vanish on the white band: the icon is invisible. Spec 4.2 gives this case no backing or scrim.

**Decision:** Accepted: spec. Components 4.2: on an image face the unavailable disc keeps the `FixedColours.imageControl` fill, with outline and icon in `onImageMuted`. While here, two cases of the same defect class: the pending arc moves inside the disc's edge (on its own fill) and the error outline on a lit disc is `warningOnLit` on both faces (`warningOnImage` on `lit` has no contrast).

**Code:** B30.

### R1-31

> **Area:** home-room  
> **Where:** catalog.roomCard-page3 core sheet "42 characters" at 1.0 ("Decken-/leuchte Ki…"); roomTile at 1.3  
> **Clause:** components 0.7 and 4.1 (round-0 reflow rationale: a 128 dp column broke one-word names); brief 5 (German written as German)  
> **Problem:** On a 360 phone the info column beside the disc is 128 dp at every font scale, not only at 2.0. The headingS name therefore hyphenates common one-word German names (Wohnzimmer, Kinderzimmer, Schlafzimmer) at the default font size. The reflow starts only at 1.5.

**Decision:** Accepted: spec. Right: 248 − 24 − 20 − 64 − 12 = 128 dp at every scale. Components 4.1 now puts the disc at the top end at every scale, as the tile already does, and the info column takes the full inner width (204 dp on 360). One layout for room card and tile; the transition morph is unaffected (it reads the disc's rect).

**Code:** B31.

### R1-32

> **Area:** home-room  
> **Where:** catalog.roomTransitionParts-page1, 2.0 columns (original light 2.0 y≈2100–2200)  
> **Clause:** components 0.4 (lead-and-value), 4.1 (padding 20, meta on two lines at 2.0); foundations 12.4.3 (card foreground is a copy at the card's place)  
> **Problem:** At 2.0 the card-foreground copy draws "21.3° · 1 light on" on one line across the card's bottom edge, overlapping the next caption. The card itself shows "21.3°" and "1 light on" on two lines inside its padding.

**Decision:** Accepted: spec. Foundations 12.4.3 now says the card foreground copy is laid out exactly as the card's meta (`LeadAndValue` at the card's inner width).

**Code:** B32.

### R1-33

> **Area:** home-room  
> **Where:** more sheets roomTransitionParts-page2 imageBright/imageDark/imageSaturated, "progress 1.00" (original imageDark-light y≈1900–2800)  
> **Clause:** foundations 12.4.3 (picture: at p = 1 S and M are exactly the room's backdrop, with the sharp top M)  
> **Problem:** At p 1.00 and 0.82 the outline shows only the washed soft layer. The room's sharp top (the image fully visible to 42 % of 360 dp, then the ramp) is missing, so the still does not end on the room's real backdrop. Plausible: the frame may not start at the window top.

**Decision:** Accepted: spec and code. Not checkable from the description alone; the specification is exact (S and M at p = 1). Foundations 15 now fixes the stills' frame to the whole window, so M is inside it; code must draw M.

**Code:** B21.

### R1-34

> **Area:** home-room  
> **Where:** catalog.homeWeather-page1 core sheet ("condition unknown" 4 days vs 3; 1.3: "below zero" 2 days vs 3)  
> **Clause:** components 6.2 (days from the now column's text width); brief 3.6 / screens 1.4 (nothing moves without cause)  
> **Problem:** The day count depends on the width of the current temperature and condition text. The block gains or loses a forecast day when 5° becomes −4° or a condition turns unknown, even though the width is the same. The spec fixes a formula whose output shifts with the data.

**Decision:** Accepted: spec. A formula whose output moves with the data breaks "nothing moves without cause". Components 6.2 now fixes the now width: icon + 12 + max(`Sizes.weatherNowText` 76, the width of "−88°" and "888°" in `headingL`); 3 days on 360, 4 on 412 and 448 at 1.0 (screens 0.5 updated).

**Code:** B34, A-TOK.

### R1-35

> **Area:** home-room  
> **Where:** catalog.homeWeather-page1, sample "condition unknown"  
> **Clause:** components 6.3 (condition unknown: icon_weather_unknown and condition text "–" only)  
> **Problem:** The temperature is replaced by "–" as well, so the sample shows an unknown temperature that no 6.3 row describes, not the specified unknown-condition state with a known temperature.

**Decision:** Accepted: code. Components 6.3 is exact; the sample must keep a known temperature.

**Code:** B35.

### R1-36

> **Area:** home-room  
> **Where:** catalog.homeComposed-full at 1.3 (favourite Thermostat: "Bedroom / Heating to / 21°")  
> **Clause:** components 0.4 (state lines at most 2 lines; the value takes one line of its own)  
> **Problem:** At 1.3 the value wraps, so the lead-and-value line takes three lines. Spec 0.4 does not say what happens when the value alone is longer than one line.

**Decision:** Accepted: spec. The same gap as finding 7; components 0.4's third case drops the room when the value needs more than a line ("Heating to / 21°").

**Code:** A7.

### R1-37

> **Area:** home-room  
> **Where:** catalog.notice-page1, topBar-page1, homeHeader-page1 ("as of 6:32 PM")  
> **Clause:** foundations 10 (time rule ofLocalizedTime(SHORT); example "6:32 pm") and 2.1 (Figtree lacks U+202F)  
> **Problem:** The renders show "6:32 PM", but spec 10's example says "6:32 pm", so the rule and the example disagree. On current Android ICU the English SHORT time puts U+202F before "PM", a glyph 2.1 says Figtree lacks and the copy promises never to use.

**Decision:** Accepted: spec. Same as finding 18.

**Code:** A18.

### R1-38

> **Area:** home-room  
> **Where:** more sheet statusLine-page2 imageDark light (warning parts measure 3.54:1 on the washed soft layer)  
> **Clause:** foundations 9.4 (warning: 4.5:1 on surfaces and backdropTop/Bottom only) vs 9.1 (onSurface also proven on the washed soft layer)  
> **Problem:** Warning status parts sit directly on Home's washed soft layer, but 9.4 never requires or tests warning there. Here it holds only 3.54:1: enough for headingM as large text, but neither guaranteed nor tested by the spec.

**Decision:** Accepted: spec. Foundations 9.4 requires `warning` on the washed soft layer; 9.6.6 lever 2 raises the wash until it holds; 9.7 test 3 checks it.

**Code:** A4.

## Sheets and edit mode (sheets-edit)

### R1-39

> **Area:** sheets-edit  
> **Where:** catalog/sheets-edit: all 30 pages of cameraSheet-*, holdConfirmSheet-*, sensorSheet-*, signOutSheet-*, unavailableSheet-*, statusSheet-lightsOn, serverRow-states, updateRow-phases, iconButton-*, textLink-states, errorLine-states, sectionHeading-states, progressLine-states, coverSlab-*, cropSheet-*, fullHeightSheet-anatomy (file listing)  
> **Clause:** components 9 (the matrix, round 0); brief 4 (catalog in every state, size, theme and backdrop)  
> **Problem:** These pages have no 1.3 render and none of the six other generated backdrops (Slate, Rose, Clay, Home, Heather, Neutral). Only Sage and the three image backdrops are rendered. No sheet control with a lit state (slab, toggleRow, modeTile, sizeChoice, coverSlab, mainButton) has the per-accent renders on generatedHome that the matrix requires. The cards area has them (accentLamp…accentGraphite), so the two areas are treated differently.

**Decision:** Accepted: code. The matrix applies to every area; the sheets pages skipped it. Components 9 now says so explicitly and lists the sheet entries with lit states.

**Code:** B22.

### R1-40

> **Area:** sheets-edit  
> **Where:** climateSheet-heating/range/atLimit/error/pending/off and stepTile-inSheet, light-1.3-small (3rd column); cardEditSheet-favourite light-1.3-small; modeTile-inSheet light-1.3-small (German row)  
> **Clause:** foundations 2.3 (words never split without a hyphen); components 0.4, 0.7  
> **Problem:** At 1.3, words break without a hyphen: "Warme/r" on the Warmer step tile, "Hide from favourit/es", and "Heize/n" and "Kühle/n" on the mode tiles. The spec starts the reflow in 0.7 only at f ≥ 1.5, yet 1.3 already gives these words less than their own width. The spec's threshold therefore lets the rule be broken.

**Decision:** Accepted: spec. A threshold on f cannot know the words. Components 0.7 now reflows by need at every scale: each listed component measures its widest word and switches layout when a word would get less than its width; the f 1.5 threshold remains only for the reflows by scale.

**Code:** B40.

### R1-41

> **Area:** sheets-edit  
> **Where:** modeTile-inSheet light/dark-1.0-small, row 'German names'  
> **Clause:** components 0.4, 8.6; foundations 2.3  
> **Problem:** At the default font size the German Auto mode reads "Au-tomati…". The word is hyphenated and then cut with an ellipsis, so the mode name is lost on the small phone. Four equal tiles in one row cannot hold "Automatisch", and the spec gives no reflow below 1.5.

**Decision:** Accepted: spec. Covered by the reflow by need (components 0.7, 8.6): the mode tiles go two per row when a name does not fit.

**Code:** B40.

### R1-42

> **Area:** sheets-edit  
> **Where:** serverRow-states light/dark-2.0-small (columns 4-5) and light-1.0-small row '42 characters'  
> **Clause:** foundations 2.3; components 0.4 (numbers never wrap inside the number), 0.7  
> **Problem:** At 2.0 the text column is very narrow. Words and numbers split without hyphens: "Deckenleu/chte", "homeassista/nt.local:81…", "192.168.1.20:8/123". At 1.0 the host splits as "very-long-host-name.exa/mple.org:8123". ServerRow has no 0.7 reflow rule.

**Decision:** Accepted: spec. Components 8.17 adds an address rule (break only after "." and before ":", via `Formats.address`, 2 lines, "…"), drops the leading disc from f 1.5 (0.7) and gives the home name 2 lines.

**Code:** B42.

### R1-43

> **Area:** sheets-edit  
> **Where:** sheet-longNames, lightSheet-group, resetSheet-room, resetRow-inSheet, roomEditSheet-hidden (light/dark-1.0-small, head or row name); firstLoadStep-states 2.0 ('Deck-enleuchte'); cardEditSheet-hiddenWithImage 1.3 ('Auto-matic'); editBar-entries 1.3 ('Back-drop')  
> **Clause:** foundations 2.3; components 0.7 (hyphenation the last resort for a word longer than a full-width line)  
> **Problem:** Hyphens.Auto hyphenates words that fit on their own line, even at 1.0. It also uses the app locale's patterns on German names, which gives wrong break points: "Kinderz-immer" and "Deck-enleuchte". The spec's mechanism (Hyphens.Auto with the app locale) contradicts its own rule that hyphenation is a last resort.

**Decision:** Accepted: spec. Same as finding 5 (foundations 2.3).

**Code:** A5.

### R1-44

> **Area:** sheets-edit  
> **Where:** valueRow-states light-1.0-small (Address row) and light/dark-2.0-small (Connection row); sensorSheet-longNames light/dark-2.0-small; resultRow-inSheet and addCardSheet-everything/search light-1.0-small (auxiliary row)  
> **Clause:** components 0.4 (a state value is never cut; lead-and-value rule) vs 8.11 and 8.16 (value or sub-line 1 line with "…")  
> **Problem:** State values are cut: "Connected" becomes "Conne…", "1,234.5 kWh" becomes "1,234.5 k…", and "homeassistant.local:8123 · at ho…" loses "at home". "Not shown automatically · Power" becomes "Not shown automati…" and loses the value. The spec contradicts itself: ValueRow and ResultRow allow cutting, while 0.4 forbids it.

**Decision:** Accepted: spec. 8.11 and 8.16 contradicted 0.4. `ValueRow` now never cuts its value (it moves under the name and wraps); `ResultRow`'s sub-line is a lead and value.

**Code:** B44.

### R1-45

> **Area:** sheets-edit  
> **Where:** sensorSheet-longNames light/dark-1.0-small, first value row  
> **Clause:** foundations 10 (grouping from 10 000 only; one app locale)  
> **Problem:** The value reads "1,234.5 kWh" with a grouping separator below 10 000. The same sheet shows "87 %" with the German U+00A0 and the label "Batterie", so English and German number formats are mixed in one render.

**Decision:** Accepted: code. Foundations 10 is exact for grouping; the build groups below 10 000 on the display-precision path, and "87 %" with U+00A0 comes from treating "%" as a plain unit. Foundations 10 now names a sensor value with unit "%" under the percentage rule. Components 9 requires one language per page.

**Code:** A45.

### R1-46

> **Area:** sheets-edit  
> **Where:** proposedRoomRow-states light/dark-1.0-small, first row 'Bad'  
> **Clause:** screens 8 (at most two names, then the rest counted); copy proposal_names_more  
> **Problem:** The row reads "3 Geräte: Spiegellicht, Lüfter und Heizung", which lists three names. The spec allows two names and then a count ("… und 1 weiteres"). The same page also mixes German rows with the English "23 devices that fit no room".

**Decision:** Accepted: spec and code. Screens 8 allows two names; the build lists three. Also a gap: how two names join was unspecified. Components 8.20 now fixes one, two and three-or-more; copy adds `proposal_names_two`. One language per page (components 9).

**Code:** B46.

### R1-47

> **Area:** sheets-edit  
> **Where:** lightSheet-group light-1.0-small (slab at 45%); slab-brightness rows 'dragging · 35%', 'dragging from off · 12%', 'on · 1%' at 1.3/2.0; lightSheet-pending light-1.3 and 2.0; mediaSheet-* volume slab  
> **Clause:** components 8.1, 0.7 (slab drops its name when name and value do not fit)  
> **Problem:** The knob is drawn across the "Brightness" text (35%, 45%), across the icon (12%), and through the pending ring and the value's first digit (pending at 1.3 and 2.0). At 1.3 and 2.0 the slab shows "Brightness1%", with name and value touching. 8.1 sets no clearance between the knob or fill edge and the content, and no minimum gap between name and value.

**Decision:** Accepted: spec. Components 8.1: the knob runs 8 dp from the top and bottom and is clipped out within 4 dp of the icon, name, ring and value; at least 16 dp between name and value, else the name goes (0.7).

**Code:** B47.

### R1-48

> **Area:** sheets-edit  
> **Where:** coverSlab-positions light/dark-1.0-small, '10% open'; coverSlab-states 'dragging · 30%'  
> **Clause:** components 8.2  
> **Problem:** The cover edge line runs through the bottom of the "10%" numerals and touches "30%". The value has a fixed place at the bottom left, and the spec does not say how it avoids the band edge at low positions.

**Decision:** Accepted: spec. Components 8.2: the value sits bottom-left while the open part holds it with 16 dp above and below, else top-left on the band.

**Code:** B48.

### R1-49

> **Area:** sheets-edit  
> **Where:** editAppearance-cards light/dark-1.0-small, 'wide · hidden'  
> **Clause:** components 3.15 (icon_hide at the top-right, where the handle would be)  
> **Problem:** On the wide hidden card the hide icon is drawn on top of the "60%" value. On the lit face the dashed hidden outline is barely visible in dark theme, because `outline` must hold 3:1 only against unlit surfaces.

**Decision:** Accepted: spec. Same as finding 3 for the mark; and the hidden outline on a lit card is now `onLit` (`onWarningSurface` on a warning surface), components 3.15.

**Code:** A3.

### R1-50

> **Area:** sheets-edit  
> **Where:** cardEditSheet-inRoom/favourite/longNames light/dark-1.0-small (Icon section); iconChoice-inSheet row 'scene · two rows'  
> **Clause:** components 8.7, 8.3 (selection ring); foundations 6.4 and copy edit_icon_scene_*  
> **Problem:** Six 52 dp discs spread across 320 dp leave about 1 dp between discs. The 64 dp selection ring therefore overlaps the neighbouring discs. The scene type also has 15 icon choices, but IconChoice holds at most 12, and the render silently drops bath, coffee and sleep.

**Decision:** Accepted: spec. Components 8.7: cells of 64 dp (disc and ring), n per row from the width (4 on 360, 5 on 412 and 448), as many rows as needed; `Counts.iconChoicesPerRow` withdrawn (foundations 11.4).

**Code:** B50, A-TOK.

### R1-51

> **Area:** sheets-edit  
> **Where:** backdropSheet-room and roomEditSheet-areaPicture light/dark-1.0-small (three tiles); roomEditSheet-generated/hidden 1.0 (two tiles)  
> **Clause:** components 8.12 (tiles 104 wide, gap 16, Room: spread across the width)  
> **Problem:** Three 104 dp tiles with 16 dp gaps need 344 dp, but the small phone has 320 dp. The render leaves about 3–5 dp between tiles, and the selection ring abuts the neighbouring tile. With two tiles the row is start-aligned instead of spread. The spec values cannot all hold at W = 360.

**Decision:** Accepted: spec. Components 8.12: tile width min(104, (content − 32) / 3), 96 dp on 360; start-aligned for Home and Room; "spread" withdrawn.

**Code:** B51.

### R1-52

> **Area:** sheets-edit  
> **Where:** lightSheet-whiteAndColour light-1.3-small (White row); lightSheet-disabled light/dark-1.0-small (selected 'Warm')  
> **Clause:** components 8.3; 0.1 (every state designed)  
> **Problem:** At 1.3 the swatch columns widen to their words and leave about 1.5 dp between "Neutral" and "Daylight", so the names run together. In the disabled state, the selected swatch's ring is clipped to the column box and only its corners show. Swatch has no disabled state in the spec.

**Decision:** Accepted: spec. Components 8.3: at least 8 dp between swatch columns, the row wraps by need, the ring is never clipped; a not-connected swatch row keeps discs and ring and mutes the names.

**Code:** B52.

### R1-53

> **Area:** sheets-edit  
> **Where:** climateSheet-range/heating light-1.0-small (selected mode tile); cardEditSheet-* light (Small size tile, pin row on); coverSheet-partlyOpen light (slab)  
> **Clause:** brief 3.5 (one accent marking active state); foundations 9.2 (`lit` separation only from `surface`)  
> **Problem:** In light theme the lit tile measures 1.02:1 against the sheet and 1.16:1 against the unselected surfaceField tiles. The selected mode, size and pin state, and the open part of the cover slab, nearly vanish, and only the icon tint carries the state. 9.2 never requires `lit` to separate from surfaceSheet or surfaceField, where every sheet choice sits.

**Decision:** Accepted: spec. Foundations 9.2 now requires `lit` 1.25:1 from `surfaceField` (light), and 9.6.4 sets `surfaceField` light to L 0.885 (from 0.915), which gives about 1.28:1 (checked by `ContrastTest` test 1). `lit` and `surfaceSheet` stay close in light theme by design, so lit sheet controls (selected tile, toggle row on, slab, cover slab) carry a `Strokes.hairline` inner outline (components 8.1, 8.2, 8.4, 8.10).

**Code:** A53.

### R1-54

> **Area:** sheets-edit  
> **Where:** resetSheet-home dark-1.0-small (Reset buttons inside the rows)  
> **Clause:** components 2.2 (`surface` fill inside a surfaceField row), 8.15; foundations 9.1  
> **Problem:** In dark theme the Reset button's `surface` fill measures 1.02:1 against the surfaceField row, so the button has no visible shape. 9.1 sets no separation between `surface` and `surfaceField`, although 2.2 relies on it.

**Decision:** Accepted: spec. Components 2.2: a `QuietButton` inside a `surfaceField` row is filled with `surfaceSheet`, which foundations 9.1 already keeps 1.1:1 from `surfaceField`.

**Code:** B54.

### R1-55

> **Area:** sheets-edit  
> **Where:** field-onBackdrop light-1.0-small (empty and typed fields); progressLine-states light (track)  
> **Clause:** brief 3.5; foundations 9.1 (surfaceField separation only from surfaceSheet); screens 7.3  
> **Problem:** On Connect's backdrop the address field's surfaceField measures 1.04:1 against the backdrop, so the main input on Connect has no visible edge in light theme. The ProgressLine track in Settings has the same problem.

**Decision:** Accepted: spec. Components 8.9: a field on a backdrop is filled with `surface` (1.15:1 from the backdrop, foundations 9.1); 8.18: the progress track is `hairline` (it sits on the update row's `surface`).

**Code:** B55.

### R1-56

> **Area:** sheets-edit  
> **Where:** field-onBackdrop imageSaturated light/dark, imageBright dark, imageDark light (ErrorLine 'Nothing answers at this address.')  
> **Clause:** brief 3.5 (text 4.5:1 against the rendered backdrop at its worst spot); foundations 9.4  
> **Problem:** Measured against the rendered soft layer next to the line, the warning text reaches only 3.4:1 to 4.1:1. 9.4 requires `warning` 4.5:1 only on the flat backdropTop and backdropBottom, not on the washed image, unlike onSurface and onSurfaceMuted.

**Decision:** Accepted: spec. Same as finding 38: `warning` holds on the washed soft layer through lever 2.

**Code:** A4.

### R1-57

> **Area:** sheets-edit  
> **Where:** climateSheet-disabled light/dark-1.0-small; mediaSheet-disabled; coverSheet-disabled  
> **Clause:** foundations 9.3 (disabled keeps last state at reduced emphasis, text 4.5:1, on/off 3:1) vs components 8.4 and 2.1 (`Alphas.disabledControl`)  
> **Problem:** When the connection drops, sheet controls fade to 0.38 alpha. Mode-tile text measures about 2.3–2.4:1, and the selected mode is almost indistinguishable from the others. Cards keep the state legible through the disabled roles, so the same disconnected state is treated differently in the sheet and on the card.

**Decision:** Accepted: spec. Right: 0.38 alpha was meant for "cannot act", not for a lost connection. Foundations 11.3 restricts `Alphas.disabledControl`; components 8.4 gives sheet controls the disabled roles of 9.3 while not Connected, with "Not connected" in the head's sub-line on a tap; 2.2, 8.1, 8.2, 8.3, 8.10 follow.

**Code:** B57, A-TOK.

### R1-58

> **Area:** sheets-edit  
> **Where:** backdropSheet-homeChosen light/dark-1.0-small (Lagoon selected); accentChoice-inSheet 'Graphite selected', small and large  
> **Clause:** foundations 9.2 (`selection` is an accent role, app-wide); screens 5.7 (accent applies at once)  
> **Problem:** Lagoon or Graphite is shown as the chosen accent, but the selection rings, the action and all lit fills are still in Lamp. The catalog renders a state that cannot occur in the app.

**Decision:** Accepted: code. A catalog defect; components 9 now requires accent states under that accent.

**Code:** B58.

### R1-59

> **Area:** sheets-edit  
> **Where:** roomEditSheet-generated/areaPicture/hidden vs cardEditSheet-inRoom, light/dark-1.0-small (Name field)  
> **Clause:** components 7.15 ('Name row as 7.14.2'), 8.9 (clear button when not empty)  
> **Problem:** In the card edit sheet the name field shows the name as a value in onSurface with a clear button. In the room edit sheet it shows the name muted, like a placeholder, with no clear button. The spec says the two are the same, but they are drawn differently.

**Decision:** Accepted: code. 7.15 says "as 7.14.2"; the build differs. Components 8.9 now states how a field shows a stored value.

**Code:** B59.

### R1-60

> **Area:** sheets-edit  
> **Where:** cardEditSheet-longNames light-1.3-small (Name field 'Deckenleuchte Kinderzimr'); field-onBackdrop all, 'room name · 42 characters' ('Deckenleuchte Kin' under the rename icon)  
> **Clause:** components 8.9 (no overflow rule); 0.4  
> **Problem:** Unfocused fields cut a long name in the middle of a glyph, with no ellipsis. In the RoomNameField the cut text runs into the rename icon. The spec never says whether a field is single-line or how its text overflows.

**Decision:** Accepted: spec. Components 8.9: every field is single-line; unfocused text ends with "…" before the trailing icon, focused it scrolls.

**Code:** B59.

### R1-61

> **Area:** sheets-edit  
> **Where:** holdConfirmSheet-*, signOutSheet-*, unavailableSheet-*, newRoomSheet-* (MainButton target outlines, 1.0)  
> **Clause:** brief 4 (64 dp for primary controls); foundations 11.1 (`TouchTargets.main` 64 for 'the main action button') vs components 2.1 (Normal 48)  
> **Problem:** Unlock, Sign out, OK and Create are each the sheet's one main action, but they render 48 dp high with a 48 dp target. The spec contradicts itself: 11.1 gives the main action button 64, while 2.1 and 7.13 to 7.23 call for the normal 48 dp MainButton. The spacing between the MainButton and the text-only Cancel under it is also unspecified, and the render leaves none.

**Decision:** Accepted: spec. Components 2.1: the main action of every screen and sheet is the large `MainButton` (64); only Done in the edit header stays normal, as foundations 11.1 lists it under `TouchTargets.min` (it shares the 56 dp top bar with back and Undo, and ends a mode rather than operating anything). A text-only button under a main button sits 8 dp below it, full width, centred.

**Code:** B61.

### R1-62

> **Area:** sheets-edit  
> **Where:** addCardSheet-search light/dark-1.0-small  
> **Clause:** components 7.21 (within each match group, by name)  
> **Problem:** All four results start with "co", but they appear as Coffee Machine, Counter, Cooker Power, Corridor Sensor instead of in name order: Coffee, Cooker, Corridor, Counter.

**Decision:** Accepted: code. Components 7.21 is exact; the sample is out of order.

**Code:** B62.

### R1-63

> **Area:** sheets-edit  
> **Where:** cropSheet-backdrop light/dark-1.0-small  
> **Clause:** components 7.22 (image fills the content area; Scrims.cropOutside outside the frame)  
> **Problem:** The image runs past the content area into both 20 dp side margins. There it is drawn unscrimmed and full bright, while the rest of the area outside the frame is darkened, so the margins look like kept image.

**Decision:** Accepted: spec. 7.22's "content area" left the margins undefined. The image now fills the sheet's full width under the head, and everything outside the frame, margins included, is scrimmed.

**Code:** B63.

### R1-64

> **Area:** sheets-edit  
> **Where:** coverSheet-error vs lightSheet-error, climateSheet-error, mediaSheet-error; cameraSheet-error  
> **Clause:** components 7.4–7.8, 8.1, 2.6; copy rules (full stop on error lines)  
> **Problem:** Error copy differs by sheet: the cover uses card_error "Didn't respond", the light, climate and media sheets use "<name> didn't respond" (and 8.1 names no text at all), and the camera shows "Still not loaded" in warning with no WarningMark. These ErrorLines have no full stop, while the other ErrorLines do ("…with this name."), against copy's rule. Components 7.18 also writes the duplicate-name line without the full stop that copy has.

**Decision:** Accepted: spec. Every details sheet now shows one error line, `sheet_error` "<name> didn't respond." with its full stop, under the control that failed (components 7.4 to 7.7, 8.1); the camera sheet's error is an `ErrorLine` "The still did not load." (`sheet_camera_error`); 7.18 cites `edit_room_exists` with its full stop.

**Code:** B64.

### R1-65

> **Area:** sheets-edit  
> **Where:** fullHeightSheet-anatomy (close disc 36 dp); lightSheet-off and slab 'off' (no value); lightSheet-notDimmable (no on/off control); cameraSheet-loading (invented placeholder panel)  
> **Clause:** brief 4 (nothing left to taste); components 2.3, 7.4, 7.8, 8.1  
> **Problem:** The spec leaves several values and behaviours open, and the render fills them by taste. Open items: the close disc size in a FullHeightSheet (backDisc 48 or 36?); what the slab shows when off; a LightSheet for a light with colour but no brightness, which has no way to switch it; and the CameraSheet's loading and "Refreshing" appearance.

**Decision:** Accepted: spec. Each open item is closed: the full-height sheet's close has a 48 dp `surfaceField` disc (2.3, 7.2); the slab reads "Off" for a light that is off and "0%" for volume (8.1); a light without brightness gets a `ToggleRow` "Light" in place of the slab (7.4, copy `sheet_light_switch`); the camera sheet's no-still panel and "Refreshing" line are specified (7.8).

**Code:** B65.

### R1-66

> **Area:** sheets-edit  
> **Where:** sectionHeading-states light/dark-2.0 ('Looking for Home …'); resetSheet-* 2.0 (sub-line 'Home Assistant st…'); signOutSheet-longName 1.0 ('Sign out of Deckenleuchte Kinderzi…')  
> **Clause:** components 5.4 (1 line), 7.3 (sub-line 1 line, name 2 lines); screens 7.2; brief 5 (200 %)  
> **Problem:** Sentences are set in one-line or two-line name slots. Connect's "Looking for Home Assistant" and "No Home Assistant found on this network", the reset reassurance, and the sign-out question lose their meaning at 2.0 or with a long home name; the question mark and the home name disappear.

**Decision:** Accepted: spec. Components 5.4: a heading of fixed copy wraps and is never cut, a heading that is a name has 2 lines; 7.3: fixed-copy sub-lines wrap, and a head that sets a name in fixed words ("Sign out of …?") cuts only the name.

**Code:** B66.

### R1-67

> **Area:** sheets-edit  
> **Where:** textLink-states light/dark-1.0-small; editBar-undoLine light-1.0-small (Undo)  
> **Clause:** components 2.4 (12 dp extra target on the side away from the screen edge), 8.14; foundations 3.2 (screen margin)  
> **Problem:** The 12 dp extra target sits on the screen-edge side: the text touches the right end of its target. In the undo line, "Undo" ends about 8 dp from the window edge instead of at the 20 dp margin. 8.14 does not specify the edit bar's side padding.

**Decision:** Accepted: spec and code. Components 2.4 is exact (the build puts the extra target on the wrong side). 8.14 had no side padding: the edit bar now has `Spacing.screenMargin` left and right for entries and the undo line.

**Code:** B67.

### R1-68

> **Area:** sheets-edit  
> **Where:** updateRow-phases; iconButton-states; textLink-states; coverSlab-states  
> **Clause:** components 0.1, 9 (every state); screens 9.2  
> **Problem:** The update row renders 6 of its 12 phases; Installed, SystemDialog and four of the Failed phases are missing. IconButton and TextLink have no pressed render, and CoverSlab has no pending or error render.

**Decision:** Accepted: spec and code. The update phases, pressed `IconButton` and `TextLink` are code (components 9 requires every state). `CoverSlab` had no pending and error: components 8.2 now specifies them.

**Code:** B68.

### R1-69

> **Area:** sheets-edit  
> **Where:** cardEditSheet-hiddenWithImage light/dark-1.0-small (Size section)  
> **Clause:** components 3.1 (Light: Small, Wide, Large), 7.14.5  
> **Problem:** The Floor Lamp, a Light, is offered only Small and Wide here, while cardEditSheet-inRoom offers the same lamp all three sizes.

**Decision:** Accepted: code. Components 3.1 allows Light all three sizes; the fixture offers two.

**Code:** B69.

## Lead follow-ups closed with this round (state.md, "For the next spec owner")

**L1. Pending and error follow the client.** Spec: components 0.2 drops `Timing.commandTimeout` and the 5 s rule; the card shows pending while `Home.pending` holds the command and error when `Home.errors` names it, and returns to its real state and says why when the client ends the command without the expected state (decisions.md 2026-12-01, App core follow-ups). Code: A-TOK.

**L2. Home-only connection notice.** Spec: components 5.5 adds `ConnectionNotice.HomeOnly(asOf)` (icon `icon_home_network`, wins over Reconnecting and Unreachable, not over Offline); copy `connection_notice_home_only` ("Home Assistant is reachable at home only" / „Home Assistant ist nur zu Hause erreichbar“); screens 11.2 adds the row; glossary Notice row. Code: B25.

## Code changes

### A: tokens, palette, backdrops, foundations, control cards

- **A1.** Card surfaces, pressed (components 1.2, 3.3, 3.12; foundations 12.5): every control card (`CardBody` and the types on it) lerps its fill in its draw phase by `rememberPressFraction` to `surfacePressed` when off and `litPressed` when lit (fills and bands unchanged), and draws `onWarningSurface` at `Alphas.pressedOverlay` over `warningSurface`; the catalog's held-pressed source must render with the press settled at fraction 1 (components 9), so scale and pressed surface both show.
- **A2.** Sensor card fixtures (foundations 6.4, components 3.11): `SensorCards.kt` and `Composed.kt` pass the icon by kind: humidity `icon_humidity`, power and energy `icon_power`, temperature `icon_thermostat`, a text value or any other kind `icon_sensor`; never `icon_air` except for CO₂, VOC, PM2.5 and air quality.
- **A3.** `Modifier.editAppearance` and the card top row (components 3.2, 3.15): draw `icon_hide` (`IconSizes.inline`, state-line colour) centred in the 48 dp square at the top-right inset `Spacing.s1`; when the hidden mark or the `WarningMark` is present, end the aside 52 dp from the right edge as with a handle; draw `Strokes.hidden` in `outline` on unlit cards, `onLit` on lit cards, `onWarningSurface` on warning surfaces.
- **A4.** Palette and prepare step (foundations 9.1, 9.4, 9.6.5, 9.6.6, 9.7): lever 2 (`washAlpha`) also requires `warning` at `Contrast.text` and `outline` at `Contrast.nonText` at every soft pixel; `warning`'s solve set gains `roomFaceStart` and `roomFaceEnd` (nine roles); `ContrastTest` test 2 adds `warning` on the 33 wash samples and on the room face's stops and 33 samples between them, test 3 adds `warning` and `outline` on the soft layer, test 1 checks the new 9.1/9.4 requirements.
- **A5.** `TextStyles` and `AppText` (foundations 2.3, components 1.1): every style sets `hyphens = Hyphens.None` (keep `LineBreak.Paragraph`); `AppText` lays out once, and only if a line ends between two letters lays out again with `Hyphens.Auto` and draws that; add a `nameLocale: Locale` parameter used as `localeList` for names (the home's language when English or German, else the app locale), UI copy keeps the app locale.
- **A6.** `MediaCard` (components 0.7, 3.9): from f ≥ 1.5 a Wide card with art draws the art (`Sizes.artSmall`, `Radii.artSmall`) in the top row in place of the icon, and the text block (title 2 lines, "Artist · Speaker" 2 lines with "…") spans the full inner width under it.
- **A7.** `LeadAndValue` (components 0.4, 3.11): implement the third case (value longer than one line: drop the lead, the value takes the lines it needs; a state value is never cut, a value marked as a name is cut with "…" at the end of its second line); `SensorCard` on Home lays its name line out as `LeadAndValue(lead = room, value = name, valueIsName = true)`.
- **A10.** Palette pages (foundations 15): the sample card under the header passes its main icon (`icon_light_ceiling`); the frame is W wide edge to edge (no 20 dp inset) and W × (`Scrims.roomTopHeight` + `Sizes.cardHeightLarge`) dp.
- **A13.** Foundation pages (foundations 15, components 9): `typeRamp` adds every style again with `fontWeightAdjustment` 300; add a `strokes` page (every `Strokes` token, solid and dashed); render `typeRamp`, `spacing`, `radii`, `strokes` and `icons` (`set`, `sizes`) on `generatedSage` in the reference matrix (light, dark; 1.0, 1.3, 2.0; small and large at 1.0 and 2.0, small at 1.3) instead of `generatedNeutral`; re-render `evidence/design/catalog/foundations/` and replace its stale `sources.md`.
- **A14.** `colourRoles` pages (components 9; foundations 9.1 to 9.4): list every "Must meet" pair with measured ratio and target, including `onLit`, `onLitDisabled`, `warningOnLit`, `accentOnLit`, `accentOnLitDisabled` on `coverBand`, `surfacePressed` vs `lit`, `lit` vs `surfaceField`, `warning` on the room face, and `warningOnImage` under `Scrims.roomCardImageWarning` over pure white.
- **A15.** Lock card drain still (components 3.13, 0.3.5): the catalog's `drain` stills show the release case: state line "Hold to unlock" (`card_lock_hold_unlock`) on a locked card and "Hold to lock" (`card_lock_hold_lock`) on an unlocked one.
- **A16.** `GenericCard` state words (components 3.16, copy "Generic states"): add the new `card_generic_*` strings (`mowing`, `disarmed`, `armed_home`, `armed_away`, `armed_night`, `armed_vacation`, `armed_custom`, `arming`, `disarming`, `alarm_pending`, `triggered`, `eco`, `electric`, `gas`, `heat_pump`, `high_demand`, `performance`) to `design/src/main/res/values{,-de}/strings.xml`, and map Home Assistant's state per domain to the key exactly as the copy table says (vacuum and lawn mower `error` → `card_generic_needs_help`; on/off domains → `card_on`/`card_off`; a button has no state line; anything else as sent).
- **A17.** `Icon` (foundations 6.3, 2.4): key the rebuilt `ImageVector` cache by (icon, rendered size in dp), where rendered size = `IconSizes` token × its scale factor, and set `strokeLineWidth = Strokes.icon × 24 / rendered size`, so the stroke is 1.75 dp at 35 dp too.
- **A18.** `Formats` time of day (foundations 10): `is24HourFormat(context)` → `HH:mm`; else `h:mm` + U+0020 + `DateFormatSymbols.getInstance(locale).amPmStrings[am/pm]`; remove every use of `ofLocalizedTime`, so no U+202F can occur; notices, camera lines and "Last changed" use it.
- **A19.** `Seeds.chromaCap` (foundations 9.6.2, 9.6.3): 0.012 (`Seeds.violetChroma`) at 280–320°, linear from 0.05 down to 0.012 over 250–280°, linear back up to 0.05 over 320–340°, 0.05 elsewhere; slots 285° and 315° get 0.012; rerun `ContrastTest` and re-render the palette pages.
- **A20.** Control card catalog (components 3.3, 9): render error (off), error (on), pending to on and pending to off for `switchCard`, the toggling `genericCard` and `mediaCard` (as `lightCard` already does).
- **A45.** `Formats` numbers (foundations 10): apply grouping only from 10 000 on every path, the display-precision path included ("1234.5 kWh"); a sensor value whose unit is "%" uses the percentage rule (English "87%", German "87 %"); add `Formats.address(text)` inserting U+200B after each "." and before ":" (components 8.17).
- **A53.** Palette tones (foundations 9.2, 9.6.4): `surfaceField` light L 0.885 (from 0.915), dark unchanged; `ContrastTest` test 1 adds `lit` vs `surfaceField` ≥ 1.25:1 in light; re-render the palette pages.
- **A-TOK.** Tokens (foundations 11.2, 11.3, 11.4; components 0.2): add `Sizes.weatherNowText` = 76 dp and `Seeds.violetChroma` = 0.012; remove `Counts.iconChoicesPerRow`; remove `Timing.commandTimeout` and any `:design` command timer (cards show pending from `Home.pending` and error from `Home.errors`, as `:app` passes them); restrict `Alphas.disabledControl` to cannot-act uses (its KDoc).

### B: Home and room parts, room transition parts, sheets, edit mode, form pieces, catalog procedure

- **B8.** `RoomHeader` and `RoomCard` text (components 4.5, 4.1): the header meta is a `LeadAndValue` (temperature lead, humidity value) and never cut; the room card's error (`room_lights_error`) replaces the meta in `body` at regular weight, wraps and is never cut.
- **B21.** `roomTransitionParts` (foundations 15, 12.4.3): draw every still of `decisions/room-transition.md` §8 whole in a whole-window frame (W × window height): S, M (the sharp top with mask, ramp and `Scrims.systemBar`) and F, scrim, card foreground, content rise, the travelling name at its lerped rect, scale and colour with its veil (`:design`'s veil solve), the card-style copy where line breaks differ, and the disc-to-bar morph (`RoomLightBar` `containerColour`/`detailAlpha`, clip from disc rect to bar); states: generated and image room at p 0, 0.04, 0.44, 0.82, 1; fallback at 0.5; the 42-character name at 2.0 at 0.3. Also: the render step deletes a page's PNGs before rendering it (components 9); delete the stale `roomCardUnresolved`, `roomTileUnresolved`, `roomTransitionUnresolved` PNGs from `evidence/design/catalog/home-room/`.
- **B22.** Catalog matrix for every area (components 9): render Home and room parts, sheets, edit mode and form pieces on `generatedSage` at 1.0, 1.3 and 2.0 and on every other catalog backdrop at 1.0; render the lit entries once per accent on `generatedHome`: `roomCard`, `roomTile`, `roomRow` (lit disc), `roomLightBar` (on, dragging, disabled on), `roomHeader`, `lightSheet`, `climateSheet`, `coverSheet`, `mediaSheet`, `cardEditSheet`, `backdropSheet`, `slab`, `coverSlab`, `modeTile`, `sizeChoice`, `toggleRow`, `iconChoice`, `accentChoice`, `swatch`, `mainButton` (extend `render-matrix.py` accordingly).
- **B23.** `StatusPart` (components 5.2): new form `StatusPart(name, format)` that shortens only the name at a grapheme boundary with "…" until the whole text and chevron fit 2 lines, keeping the format's words (": water detected", " is jammed", " unlocked", " open").
- **B24.** `StatusPart` pressed (components 5.2): text and chevron lerp from `onSurface` (or `warning`) to `onSurfaceMuted` by the press fraction.
- **B25.** `Notice` (components 5.5): text wraps and is never cut (no `maxLines = 1`); with "as of" the lead wraps and the time takes its own line when it does not fit after the lead; add `ConnectionNotice.HomeOnly(asOf)` with `icon_home_network` and `connection_notice_home_only` (EN "Home Assistant is reachable at home only", DE "Home Assistant ist nur zu Hause erreichbar"; design strings).
- **B26.** Home composed fixture (screens 1.4): a scene favourite's state line is its room ("Living Room") in muted.
- **B27.** Composed fixtures (components 9; screens 10): `roomComposed` and `homeComposed` derive the room-light bar, room card meta and status line from the cards on the page (calm: "1 of 2 on"; grouped: "2 of 4 on"); one language per page, formats included.
- **B28.** `RoomLightBar` drag text (components 4.6): while a value drag runs, the state reads `room_lights_of_on` (n = the lights the drag sets: those on, or every dimmable light when none was on) · the dragged percentage.
- **B29.** `RoomTile` error (components 4.4): "Lights didn't respond" in `support` regular weight in `warning` (`warningOnImage` on an image), replacing the meta, never cut.
- **B30.** `RoomLightDisc` (components 4.2): on an image face the unavailable disc is filled `FixedColours.imageControl` with `Strokes.unavailable` and icon in `FixedColours.onImageMuted`; the pending arc is a 56 dp circle inside the disc edge in the disc's icon colour; the error outline is `warningOnLit` on a lit disc on both faces (`warning` / `warningOnImage` only on off discs).
- **B31.** `RoomCard` layout (components 4.1, 0.7): the disc sits at the top end inside the padding at every font scale and the info column spans the full inner width at the bottom; remove the f < 1.5 bottom-row layout.
- **B32.** Room transition card foreground (foundations 12.4.3): the copy uses the card's own meta layout (`LeadAndValue` at the card's inner width, padding and scale).
- **B34.** `HomeWeather` days (components 6.2): now width = icon rendered size + 12 + max(`Sizes.weatherNowText`, width of "−88°" and "888°" in `headingL` at the scale); temperature and condition sit in that column, condition at most 2 lines with "…"; days from that fixed width.
- **B35.** `homeWeather` catalog sample "condition unknown" (components 6.3): a known temperature with `icon_weather_unknown` and condition "–".
- **B40.** Reflow by need (components 0.7, 8.5, 8.6): `StepTile` pair, `ModeTile` row, `CardEditSheet` button pairs, swatch, accent and backdrop rows, `ResetRow`/`ResultRow`, the cover sheet's buttons, the slab's name and `ValueRow` measure their widest word in their style at the current scale (`TextMeasurer`) and switch to the reflowed layout at any scale when a word would get less than its width; by scale (f ≥ 1.5) only: one column, Small as Wide, media art row, `ServerRow`/`ResultRow` disc dropped, edit bar two per row.
- **B42.** `ServerRow` (components 8.17): home name 2 lines with "…"; address through `Formats.address`, at most 2 lines then "…"; leading disc dropped from f ≥ 1.5. The same address rule in `ValueRow` and the unfocused address `Field`.
- **B44.** `ValueRow` and `ResultRow` (components 8.11, 8.16): `ValueRow` keeps name and value on one line only when both fit with 16 dp between, else puts the value under the name (4 dp, start-aligned), wrapping and never cut; `ResultRow`'s sub-line is a `LeadAndValue` (room or note lead, state or kind value).
- **B46.** `ProposedRoomRow` text (components 8.20; copy): one name; two "A and B" (`proposal_names_two`, new in `app/src/main/res/values{,-de}`); three or more the first two joined by ", " and `proposal_names_more`; fix the catalog fixture ("Spiegellicht, Lüfter und 1 weiteres") and keep the page in one language.
- **B47.** `Slab` (components 8.1): `Strokes.hairline` inner outline in `hairline`; content row icon, name (1 line), value with at least 16 dp between name and value (else the name goes); value "Off" (`card_off`) for a light that is off, "0%" for volume 0; knob from 8 dp below the top to 8 dp above the bottom, clipped out within 4 dp of icon, name, pending ring and value; error outline `warning` (off) / `warningOnLit` (on); disabled roles when not Connected.
- **B48.** `CoverSlab` (components 8.2): value bottom-left while the open part ≥ value line height + 32 dp, else top-left 16 dp below the top on the band; `Strokes.hairline` inner outline; pending: band at target with `PendingRing` in `onLit` before the value; error: real position with `Strokes.error` in `warningOnLit`; disabled: `litDisabled` base, `onLitDisabled` content.
- **B50.** `IconChoice` (components 8.7): 64 dp cells (disc 52 + ring), n = floor((content + 8) / 72) per row (4 on 360, 5 on 412/448), equal spacing, as many rows as needed (row gap 12); show all 15 scene icons; stop reading `Counts.iconChoicesPerRow`.
- **B51.** `BackdropChoice` (components 8.12): tile width min(`Sizes.backdropTileWidth`, (content − 32) / 3), height 136, gap 16, start-aligned for Home and Room.
- **B52.** `Swatch` row (components 8.3): at least 8 dp between columns, wrap by need, draw the selection ring outside the column without clipping; not Connected: discs and ring unchanged, all names muted, a tap sends nothing (`Haptics.notConnected`).
- **B54.** `QuietButton` (components 2.2): inside a `surfaceField` row (`ResetRow`'s Reset) the fill is `surfaceSheet`; not-connected variant fill `surfaceDisabled`, content `onSurface`.
- **B55.** `Field` and `ProgressLine` (components 8.9, 8.18): a field on a backdrop (Connect) is filled `surface`; the progress track is `hairline`.
- **B57.** Sheet controls while not Connected (components 8.4, 2.2, 8.1, 8.2, 8.3, 8.10): `ChoiceTile`/`StepTile`/`ModeTile`/`ToggleRow` use `surfaceDisabled` with `onSurface` text and muted icon (unselected) and `litDisabled` with `onLitDisabled`/`accentOnLitDisabled` (selected); slabs, cover slab, transport and cover buttons likewise; a tap sends nothing, plays `Haptics.notConnected` and the `SheetHead` sub-line reads "Not connected" (`card_not_connected`) for `Timing.stateLineDwell`; `Alphas.disabledControl` only for cannot-act (climate limit, empty name, nothing to undo, no changes); lit sheet controls (selected `ChoiceTile`, `ToggleRow` on) get a `Strokes.hairline` inner outline in `hairline`.
- **B58.** Catalog accent states (components 9): `backdropSheet-homeChosen` and `accentChoice` "… selected" render inside `AppTheme(accent = chosen)`.
- **B59.** `Field` (components 8.9, 7.15): single-line; text ends 8 dp before the trailing clear button or icon; unfocused overflow ends with "…" via `AppText` (never mid-glyph); focused it scrolls; a stored name shows as text in `onSurface` with the clear button in `RoomEditSheet` exactly as in `CardEditSheet`; `RoomNameField` likewise before `icon_rename`.
- **B61.** `MainButton` in sheets (components 2.1): `UnavailableSheet` OK, `HoldConfirmSheet`, `SignOutSheet`, `NewRoomSheet`/`NewGroupSheet` Create and `CropSheet` Use image use the large size (64, target 64); a text-only `QuietButton` under it is full width, centred, 8 dp below; Done in the edit header stays normal.
- **B62.** `addCardSheet-search` fixture (components 7.21): results in name order within the match group: Coffee Machine, Cooker Power, Corridor Sensor, Counter.
- **B63.** `CropSheet` (components 7.22): the image spans the sheet's full width under the head down to the button block; `Scrims.cropOutside` covers everything outside the frame, side margins included.
- **B64.** Sheet error lines (components 7.4–7.8, 8.1; copy): one `ErrorLine` with `sheet_error` ("%1$s didn't respond." / "%1$s reagiert nicht.", now with full stop) under the failed control in the light, climate, cover and media sheets; `CameraSheet` error is an `ErrorLine` `sheet_camera_error` ("The still did not load." / "Das Standbild wurde nicht geladen."); `NewRoomSheet` uses `edit_room_exists` with its full stop.
- **B65.** Open sheet items (components 2.3, 7.2, 7.4, 7.8, 8.1): `FullHeightSheet` close is an `IconButton` with a 48 dp `surfaceField` disc; a light without brightness shows a `ToggleRow` (`sheet_light_switch` "Light" / "Licht", the light's icon, sub-line On/Off) in place of the slab; `CameraSheet` without a still shows a 16:9 `surfaceField` panel with `icon_camera` (large, muted) and `PendingRing` + "Refreshing" under it; a stale still shows `PendingRing` + "Refreshing" in place of "Still · 18:38".
- **B66.** Fixed-copy cutting (components 5.4, 7.3): `SectionHeading` of fixed copy wraps (names 2 lines "…"); `SheetHead` fixed-copy sub-lines wrap; `SignOutSheet` head cuts only the home name inside "Sign out of …?" (same mechanism as `StatusPart`).
- **B67.** `TextLink` and `EditBar` (components 2.4, 8.14): the 12 dp extra target goes on the side away from the screen edge; the edit bar has 20 dp left and right padding for entries and the undo line, so Undo's text ends at the margin.
- **B68.** Catalog states (components 0.1, 9, 8.2; screens 9.2): `updateRow` renders all 12 phases; `iconButton` and `textLink` render pressed; `coverSlab` renders pending and error.
- **B69.** `cardEditSheet-hiddenWithImage` fixture (components 3.1): a Light offers Small, Wide and Large.

Re-render each changed page with `evidence/design/catalog/render-matrix.py` (run from a worktree of `dev`), after deleting that page's earlier PNGs.
