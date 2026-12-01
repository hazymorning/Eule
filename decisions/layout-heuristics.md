# Decision: self-setup layout heuristics and the change model

Decided 2026-12-01. Inputs: `decisions/work/layout-heuristics/` (options 1 to 3, comparison, challenge), the lab fixtures `evidence/ha-lab/fixtures/{tidy,grown}` (Home Assistant 2026.11.3), Home Assistant core at tag 2026.11.3, the jury verdict and direction E's renders. Prototypes and sources for this record: `evidence/layout-heuristics/decision/`.

Brief rules this decides (verbatim): "The layout is always "generated plus the user's changes". Only changes are stored, so new devices appear in place and removed ones vanish." "Rooms come from areas, ordered by floor, then use. Rooms without controllable devices stay out. Devices without an area are pre-sorted by name; the rest go to "More". Without any areas, the app proposes rooms from device names on one confirmable, skippable screen." "One device is one card showing its main function. Diagnostic, configuration, hidden and disabled entities stay out. Duplicates (a group and its members, a light and the switch behind it) merge." "Card type follows from domain and capabilities, never from a choice." "Favourites fill from use, pinned first; before any use, the most plausible candidates." "The measure: a grown, untidy instance yields a sensible home."

## 1. Decision

Self-setup is option 3's pipeline: Home Assistant's own `home` strategy, carried through to one card per device. Home Assistant's main-feature marker picks the main control. Group members and switch_as_x merge, and linked devices merge too. Devices without an area are assigned by conservative room-word matching: exact words, plus listed German stems. Probable noise is left out. Rooms are ordered by level from the ground up, then by use with hysteresis. Favourites come from pins, then use, then Home Assistant's usage prediction, frozen once as a fading prior, then plausibility, in the number of slots the design specification sets (4 in E). Entities come from `config/entity_registry/list`, not `list_for_display`, because only the full list separates the user's entity name from the integration's. The room proposal appears only when no area holds a controllable device. That is the brief's "without any areas" read against Home Assistant's onboarding areas. On homes with few areas, More groups its cards by room word instead. Changes are a compacted list of typed `LayoutChange` records keyed by `DeviceId`-based card keys. Each container keeps one order snapshot together with the set of items the user moved. Moved items keep their slots, untouched items keep following generation, and newcomers land after their generated predecessor. A placement lapses when Home Assistant moves the device to another area. Changes whose subject is gone go dormant. The proposal answer is stored beside the changes, and no reset touches it. All room words and junk words live in the string resources of both languages.

## 2. Reason

- **The measure decides the base.** Option 3 is the only option that yields a sensible grown home. As decided here (literal proposal trigger, room-word groups in More), More on grown shows 36 cards, in calm groups that lead with Bad 3, Flur 2 and Kinderzimmer 3. Options 1 and 2 leave 56 and 50 cards there, ungrouped by room (comparison §5, `probe-grown.txt`). The base wins without the parts the challenge attacked.
- **The challenge is right on five of its six points.** On the sixth (D3) it is right in substance, and its own remedy needs one refinement (section 3).
- **Everything stays inside the brief's words.**
  - No German leaves the German string resources.
  - The card type never depends on a name.
  - Home Assistant stays the source of truth for rooms: a placement lapses when Home Assistant moves the device.
  - The proposal fires only in the brief's case.
- **It fits direction E.** Grown favourites before any use are exactly e/04's four (Lichter, Spots, Alles aus, Gute Nacht; `fav4.txt`). Reset scopes and counts are e/11's. Add card's "Not shown automatically" (e/13) is how left-out cards surface.

## 3. The challenge, weighed

| Point | Verdict | What changes |
|---|---|---|
| **D1** `list_for_display` merges the user's entity name with the integration's | **Right, verified.** `en` is `entity_name` = `name`, else `original_name_unprefixed`, else `original_name` (`helpers/entity_registry.py` 330–337, 344–368). On grown, `light.shelly1_ab12cd` has `name` "Licht Flur" and `original_name` null, and its display entry carries only `en: "Licht Flur"` (checked in the fixture). `config/entity_registry/list` is not admin-gated (`components/config/entity_registry.py` 38–56; `require_admin` only at 153, 296, 378) and carries `name`, `original_name` (already unprefixed, 393–421), `disabled_by` and `id` | Entities are read from `config/entity_registry/list`, and deltas from `get_entries` (§8.2). **One correction to the challenge's rule:** the main-feature marker must not test `name == null`. A user rename does not change what the integration marks as its main feature. Marker = has a device and `original_name` is null or empty |
| **D2** Order snapshots freeze "then use" after one drag | **Right.** Rerun: 3,000 random histories. Snapshot plus moved ids reproduces the screen in 100 % of them, has no removal side effects, and untouched items follow a later re-sort in 100 %, against 13.2 % for the plain snapshot (`order_models2.txt`) | A2 in every container (§8.7) |
| **D3** The 50 % coverage trigger departs from "without any areas" | **Right in substance.** The brief defines grown as "few or no areas" and gives each case its own rule. Taking the challenge's remedy literally, however, makes the brief's rule nearly dead: onboarding always creates three areas (`components/onboarding/views.py` 233–238). **Refined reading:** a home is "without any areas" when no area holds a controllable device. Areas that hold nothing yield no room ("Rooms without controllable devices stay out"), so from the app's point of view such a home has none | The proposal fires when no visible controllable card is placed by area membership. Grown as recorded: 7 such cards, no proposal. Grown with every area emptied (onboarding areas kept): it fires and proposes Flur 4, Bad 5, Kinderzimmer 5, while the empty onboarding areas fill by name. Grown without areas: it proposes six rooms (`probe-grown.txt`). More gets room-word groups (§8.3 S11) |
| **D4** The prior rotates four times a day; 8 slots do not fit E | **Right, verified.** `ws_common_control` returns only `getattr(result, time_category)` for the current hour (`usage_prediction/__init__.py` 40–55, buckets in `common_control.py` 71–79). E shows 4 favourites (e/01, e/04, e/11) | Prior fetched once and frozen (A4). The slot count comes from the specification, starting at 4. A camera takes one slot. Caps: 2 per room and 2 per type, which on grown yields e/04's set (`fav4.txt`) |
| **D5** Junk words are still German literals in code | **Right** | Junk words and phrases come from string resources, like room words (§8.5) |
| **D6** Four missing rules | **Right on all four** | Add card resolves to the card that already exists (§8.7, generalised beyond left-out). Linked-device key and room rules (§8.3 S2). The light sheet lists included lights (departure 3). Status-line targets list devices without cards too (§6) |
| A7 (only if the coverage trigger stays) | **Needed anyway.** The refined trigger still creates proposal rooms on homes without areas, and the user may add areas later | A proposal room yields to an area that covers its word class (§8.3 S8) |

**Further finding from this review:**
- Option 3's compound rule still misplaces "Officejet Pro" (office) and "Kinderwagen Ladegerät" (kids) after graft 2.
- A listed set of German stems removes both and adds "Flurlicht" and "Garagen-Tor".
- On both fixtures it changes no placement: 216 names compared, one difference, a device that stays in More because no garage room exists (`stems.txt`).

## 4. Alternatives and why not

| Alternative | Why not |
|---|---|
| Option 1: fixed precedence rules, anchors | Grown More 56 of 73 cards, no proposal. Anchors move cards the user placed when an anchor device is removed, which breaks "removed ones vanish" (comparison §4.1). Its good parts are taken: room words in resources, conservative matching, lapsing moves, linked devices |
| Option 2: one plausibility score, snapshots keyed by entity id | Grown More 50 of 67. Entity-id keys orphan changes when an entity is renamed or the main control changes. Main feature is only a tie-break (a fan with a light becomes a light). Its good parts are taken: ground-up floor order, the proposal answer beside the changes, room-word grouping in More |
| The favourite as written in the comparison | Five defects proven by the challenge (D1, D2, D4, D5, D6) and a trigger the brief argues against (D3) |
| Coverage trigger at 50 % (option 3) | It puts a setup step into a home that has areas, and its threshold rests on one synthetic fixture. It stays in the handover as a reading to revisit (§9) |
| The literal trigger "zero areas exist" (the challenge's A3) | It never fires on a home that went through onboarding, unless the user deleted the three default areas. The refined reading has the same result on grown and still covers the brief's case |
| Two-sided anchors | Compacted, they fail to reproduce the screen in 2.0 % of histories and disturb other cards on removal in 4.5 % (`order_models2.txt`) |
| Storing the whole generated layout on the first edit | Breaks "only changes are stored" |
| Time-of-day weighting of local use (option 3) | Favourites shift between morning and evening. A child who learns positions meets a moving target |
| Option 3's typo and suffix matching | False hits on common German names: "Hausspeicher" lands in the attic, "Stufe" in the living room (comparison §4.3) |

## 5. Evidence

- **Sources:** `evidence/layout-heuristics/decision/sources.txt`, with every line relied on. These were re-read for this record from `https://raw.githubusercontent.com/home-assistant/core/2026.11.3/homeassistant/…`:
  - `helpers/entity_registry.py`, `components/config/entity_registry.py`, `components/config/device_registry.py`;
  - `helpers/device_registry.py`: linked devices, and the 2026.8 split of composite devices into one device per config entry with new ids;
  - `components/usage_prediction/`, `components/onboarding/`, `helpers/floor_registry.py`.

  The frontend's `HIDE_DOMAIN`, `HIDE_PLATFORM` and `ASSIST_ENTITIES` were read at frontend `dev` 57d73d2 (`src/panels/lovelace/common/generate-lovelace-config.ts` 32–49, `src/common/const.ts` 44–49). Android: `Context.createConfigurationContext` (API 17), `androidx.core.util.AtomicFile`, `java.text.Collator`.
- **Prototypes** (Python, no Gradle), with outputs in the same folder:
  - `probe.py`: the proposal trigger on three variants of grown and on tidy, and More's room-word groups. Output: `probe-grown.txt`, `probe-tidy.txt`.
  - `fav4.py`: favourites before any use at 4 slots. Output: `fav4.txt`. Tidy gets Good Morning, Good Night, Ceiling and Floor Lamp. Grown gets Alles aus, Gute Nacht, Lichter and Spots.
  - `stems.py`: the stem rule against the favourite's compound rule. Output: `stems.txt`.
  - `order_models2.py`, the challenger's script rerun: order models over 3,000 histories. Output: `order_models2.txt`.
  - `fav.py`: the challenger's model of the combined favourite, unchanged. It is the base the probes patch. Output: `fav-grown-skip.txt`, `fav-tidy.txt`.
- **Earlier evidence carried over:**
  - `evidence/layout-heuristics/option-3/` (pipeline, `use-order.txt` hysteresis 2–5 reorders in 90 days against 13–24 without);
  - comparison §3 and §4;
  - challenge §3 and §4.

## 6. Fit with direction E, and where it departs

The following follow E:
- **Favourites** show the trimmed name with the room on the second line (e/04). There are 4 slots.
- **Card sheet** (e/12 plus A's rows): every changeable property in `CardLayout` carries its generated value, so Name, Icon and Image can show "Automatic: …". The Room row writes a `Move`. "Reset card" is §8.7's card scope.
- **Reset sheet** (e/11): card, room, Home and Everything are §8.7's scopes. One order snapshot counts as one change ("favourites order"). Undo is the edit-mode decision's snapshot of the change list, which this model supports unchanged.
- **Hidden cards** are E's dashed ghosts in edit mode, with Show in their sheet (jury 2.4).
- **The proposal screen** appears "when there are no areas" (jury §5), in the reading of section 3. On grown it does not appear, so acceptance 1 is never spent on it there.
- **Add card** (e/13) lists every control with its room or "Not shown automatically". Section 8.7 fixes what a tap writes.

Departures, each with its reason:
1. **Left-out cards have no ghost in edit mode.** They are found through Add card, as e/13 already shows. About 19 to 25 ghosts in grown's More would bury the room (3.1.2 reduced). A left-out *room* does get a ghost room card in edit mode, so that Show can bring it back.
2. **E's grown render (e/04) was drawn with a confirmed proposal.** Under this decision grown's room row reads Wohnzimmer, Küche, Schlafzimmer, Weitere. The part e/04 shows (Wohnzimmer, the edge of Küche, the favourites) is unchanged.
3. **The light sheet lists its included lights,** each switchable. E's light sheet (e/09) has none. Without the list, absorbed lights such as "Spots +4" become a dead end, which the brief forbids ("No dead control"). The specification draws it.
4. **Status-line targets** (a gap in jury §5, not a departure): a status part opens a sheet listing the devices concerned, whether or not they have a card. Left-out detectors still count ("Fenster Bad" in More).

## 7. Risks and mitigations

| Risk | Mitigation |
|---|---|
| More stays long on grown (36 shown) | Room-word groups lead the room. E's New room offers those words as one-tap names, and the created room pulls in every matching card with nothing more stored. The handover records the coverage reading as revisitable (§9) |
| `config/entity_registry/list` is about 4.5× the display list (grown 255,905 B against 56,750 B as stored; tidy 143,799 B against 29,673 B) | Fetched once per connection, after the first frame (cold start draws from the last known state). Registry events trigger `get_entries` for the changed ids only, never the whole list |
| Linked-device merge is not exercised by any fixture (all lab devices use distinct identifiers) | A fixture case (two devices sharing a connection in two config entries) must exist in the grown instance before the merge ships. Until then the rule is coded but its test is the gate |
| The hysteresis parameters come from one synthetic household | They are named parameters. The emulator run's acceptance scenarios and the first-time-user review watch for a room row that moves. Pins and Move are the user's remedy |
| The frozen prior reflects the hour of first sign-in | It fades after 30 local uses. Pins override it, and plausibility fills any gap |
| The stem list misses some names ("Badheizkörper", "Kinderlampe") | Precision over recall: More is safe, a wrong room is not. One Move fixes a miss for good, and the stem lists are data |
| A room crossing the grouping threshold (7) changes its group ids (`…/all` to topics) | A card placed into a group that no longer exists stays in that room, in its topic's group (§8.7 apply step 3). Only that container's order snapshot goes dormant |
| Alarm panels (`alarm_control_panel`) become Generic cards | The card specification must keep Generic cards for alarm panels from sending a state-changing command on a tap (3.1.3). Flagged to the card-set owner |
| Home Assistant's 2026.8 split gave composite devices new ids; a future migration may do it again | Changes keyed by the old id go dormant (no crash, generated layout shows). Acceptable under "removed ones vanish" |
| A damaged `layout_changes.json` entry | Each change is decoded on its own and an unknown type is skipped. `AtomicFile` prevents torn writes |

## 8. Specification

Terms are the glossary's; the new ones are listed in section 10 and must be added before use. Parameter values are fixed here unless marked "from the specification" (owned by `:design`, passed in by `:app`).

### 8.1 Modules and data flow

```
:ha-client   registries + subscribe_entities + get_config  ──HomeMapping.kt──►  Home   (app terms only)
             usage_prediction/common_control (once, §8.6)  ──────────────────►  prior: List<ControlId>
:layout      SelfSetup.generate(home, input)               ──►  GeneratedLayout         (pure, deterministic)
             GeneratedLayout.with(changes)                 ──►  HomeLayout              (pure)
:app         LayoutChangeStore (layout_changes.json), UseStore (use.json), HomeStore (last known state)
```

- **When generation runs:** on `Dispatchers.Default`, after any structural change of `Home`, debounced 500 ms. A structural change is a registry event, an entity added or removed in `subscribe_entities`, or a change in a group's or scene's member list. It also runs after every recorded change and at every re-rank moment (§8.6).
- **What it never reads:** `ControlState`. A card never moves or vanishes because a device became unavailable. The one exception is favourites, which skip unavailable cards when they are re-ranked.
- **Cold start:** the same functions run on the last known `Home`, so the first frame needs no network.

### 8.2 What `:ha-client` delivers

Commands: `config/floor_registry/list`, `config/area_registry/list`, `config/device_registry/list`, **`config/entity_registry/list`** (not `list_for_display`), `subscribe_entities` and `get_config`.

Updates come through `subscribe_events` for `floor_registry_updated`, `area_registry_updated`, `device_registry_updated` and `entity_registry_updated`:
- **Floors, areas and devices:** the whole list is refetched.
- **Entities, action `remove`:** the entry is dropped locally.
- **Entities, `create` or `update`:** `config/entity_registry/get_entries` is called with the entity ids collected in the 500 ms window.

All public types use app terms only.

**`Level(id: LevelId, name: String, number: Int?)`**, from floors, in registry order.

**`Room(id: RoomId, name: String, level: LevelId?, aliases: List<String>, temperatureSource: ControlId?, humiditySource: ControlId?)`**
- Made from every area. `:layout` decides which rooms show (glossary change, §10). `RoomId` holds the `area_id`.

**`Device(id: DeviceId, name: String, isUserNamed: Boolean, room: RoomId?, parent: DeviceId?, model: String?, manufacturer: String?, linked: List<DeviceId>, mainControl: ControlId?)`**
- `name` = `name_by_user ?: name`, trimmed; `isUserNamed` = `name_by_user != null`.
- `room` = the device's `area_id`, else its parent's (`async_get_effective_area_id`).
- Disabled devices and their controls are dropped.
- `linked` = the other non-child devices that share at least one identifier or connection with this one, computed locally from the device list by the rule of `list_linked_devices`. A child device has none.
- `mainControl` = this device's non-auxiliary control with the lowest `mainRank`; ties go to the lower `ControlId` in string order. It is null when the device has no non-auxiliary control.

**`Control(id: ControlId, device: DeviceId?, room: RoomId?, cardType: CardType, kind: ControlKind?, capabilities: Capabilities, includes: List<ControlId>, isAuxiliary: Boolean, mainRank: Int, name: String, isUserNamed: Boolean)`**

| Field | Rule |
|---|---|
| `room` | The entity's own `area_id` only. A device's area never goes here |
| `name` | Registry `name` ?: `original_name` ?: `""`. An entity without a registry entry uses its `friendly_name` |
| `isUserNamed` | Registry `name != null` |
| Disabled entities (`disabled_by` set) | Not mapped at all |
| `isAuxiliary` | True for any of:<br>– `entity_category` config or diagnostic;<br>– any `hidden_by`;<br>– platform `backup` or `mobile_app`;<br>– domain in the frontend's `HIDE_DOMAIN` without `script` (ai_task, automation, configurator, device_tracker, event, geo_location, notify, persistent_notification, sun, tag, todo, zone, plus `ASSIST_ENTITIES`: assist_satellite, conversation, stt, tts);<br>– a domain the brief leaves out (update, person, image, calendar, wake_word, text, date, time, datetime, input_text, input_datetime);<br>– an old-style `group` domain entity, which only feeds `includes`;<br>– `weather`, which goes to `Home.weatherControls` instead |
| `includes` | The `entity_id` attribute of a group-platform entity of domain light, switch or cover, of an old-style `group`, and of a scene. switch_as_x needs no `includes`: its wrapped switch is hidden by integration and sits on the same device, so S2 merges it |
| `mainRank` | 0 when the control has a device and its registry `original_name` is null or empty (Home Assistant's main feature; the user's `name` is ignored). Otherwise `1 + 100 × d + k`, where `d` is the domain's index (0-based) in this list: lock, climate, water_heater, cover, valve, light, fan, humidifier, media_player, vacuum, lawn_mower, alarm_control_panel, camera, switch, input_boolean, siren, remote, scene, script, select, number, button, binary_sensor, sensor; a domain not in the list gets `d` = 24.<br>For binary_sensor, `k` is 0 for the kinds door, window, garage_door, opening, motion, occupancy, presence, moisture, smoke, gas, carbon_monoxide and safety, and 1 for the rest.<br>For sensor, `k` is the kind's index in temperature, humidity, carbon_dioxide, pm25, illuminance, enum, pressure, and 7 for the rest.<br>For every other domain, `k` is 0.<br>`mainRank` is opaque outside `:ha-client`: lower means it stands for its device more |
| `cardType` (from domain and capabilities only) | light → Light<br>switch, input_boolean → Switch<br>climate with target temperature or range (`ClimateEntityFeature` 1 or 2), water_heater with target temperature → Climate (otherwise Generic)<br>cover, valve → Cover<br>media_player → Media<br>scene, script → Scene<br>sensor → Sensor<br>binary_sensor → Detector<br>lock → Lock<br>camera → Camera<br>everything else → Generic |
| `capabilities` | Light: dim if any `supported_color_modes` other than `onoff`; colour for hs, xy, rgb, rgbw, rgbww; colour temperature for `color_temp`.<br>Cover: position for feature 4; tilt for 16, 32 or 128 |
| `kind` | Device class, or `Enum` for a sensor with `options`. `ControlKind` must hold every kind named in this section |

**`Home`** also carries:
- `weatherControls: List<ControlId>` (renamed 2026-12-01 from `weatherCandidates`: "candidate" means an address): weather controls without an entity category, sorted by entity id, which is Home Assistant's rule;
- `language: String`, from `get_config`.

### 8.3 Self-setup stages

`SelfSetup.generate` runs these stages in order. Each stage is one small internal function.

**S1 Eligibility.** Only non-auxiliary controls can stand on a generated card. Every control, auxiliary or not, can be found through Add card.

**S2 Card units.**
1. **Device units.** Each device with at least one non-auxiliary control forms a unit of those controls. A control whose own `room` is set and differs from its device's `room` leaves the unit and becomes its own unit, keyed `CardKey.OfControl`. That is Home Assistant's "entity area wins".
2. **Linked devices** merge into one unit, using the transitive closure of `linked`. The unit's key is `CardKey.OfDevice(m)`, where `m` is the member whose `mainControl` has the lowest `mainRank` (ties: lower `DeviceId`). The unit's room is `m.room`, else the first non-null member room in `DeviceId` order. A change keyed by any member's `DeviceId` applies to the merged card while they are linked; it is read under `m` but stored, and compacted, with the key it was written with, so it returns to its device if the link goes. New changes are written under `m`.
3. **Device-less controls** become units (`OfControl`) only if their card type is Scene, or they have `includes`, or they have a `room`. All others get no card.
4. **Unit main control** = the lowest `mainRank` among the unit's controls (ties: lower `ControlId`). The unit's other controls are its further controls, which go to the details sheet.

**S3 Card type.** The card type is the main control's `cardType`. Nothing else changes it.

**S4 Includes (duplicates).** Let `G` be a unit whose main control has `includes` and card type Light, Switch or Cover. Its member units are the units whose main control is in `G.includes`. Then:
- **No member unit has a room of its own** (by S2): `G` absorbs them, and the members take `G`'s room.
- **All member units are in one room `R`, and `G` is in `R` or in no room:** `G` absorbs them and is placed in `R`.
- **Members are spread over several rooms:** `G` gets no card (Add card can still place it).

An absorbed unit gets no card of its own. It is listed in `CardLayout.includes`, and its changes are dormant while it is absorbed. A Show on its key brings it back as a card of its own (§8.7).

**S5 Size.** The generated size and the allowed sizes per card type come from the specification as `SizeRules`. Starting values until it exists:
- **Generated size:** Wide for Media and Camera, Small for every other type.
- **Allowed sizes:** Small and Wide for every type, plus Large for Light, Climate, Media and Camera (jury 4.15).

**S6 Left out** (`LeftOutReason`). These rules read names, kinds and room facts, never state.

| Reason | Applies when |
|---|---|
| `JunkName` | A folded name token is in the junk words, or the folded name contains a junk phrase (§8.5). Grown: "zz_Test Plug", "DO NOT USE - Heizlüfter", "test script alt" |
| `TechnicalReading` | Every control of the unit is a Sensor, and the main control's kind is power, energy, voltage, current, power_factor, frequency, battery, signal_strength, data_rate, data_size, timestamp, duration or monetary, or it has no kind and is not Enum |
| `RoomTemperature` | Every control of the unit is a Sensor, and the main control is in the room's `temperatureSources` or `humiditySources` (S9) |
| `ReadingWithoutRoom` | A Sensor or Detector card that ends up in More, except a detector that warns (smoke, moisture, gas, carbon monoxide) or a door contact (door, garage door) |
| `NoControllableCard` | (Rooms only) S9 |

**S7 Assigning cards without a room.** For a unit with no room after S2 and S4, the first signal that matches wins:
1. An area names the unit's main control as its `temperatureSource` or `humiditySource`.
2. A Scene unit whose `includes` all belong to cards in one room (after signal 1) goes to that room.
3. Room words (§8.5) in the unit's name, then in its device's name.

The candidates for signal 3 are every area room (shown or not), every created room (`CreateRoom`, its `words`), and every live proposal room.

Name normalisation runs in this order:
1. casefold;
2. ß → ss, ä → ae, ö → oe, ü → ue;
3. strip combining marks after NFD;
4. split at every non-letter and at lower-to-upper camelCase boundaries;
5. add each adjacent word pair joined ("living room" gives the extra token "livingroom").

A token matches a room word in one of two ways:
- **Exact:** the token equals a word or a stem. Score 1.0.
- **Stem:** the token starts with a stem and is longer than it. Score 0.9.

The best score wins. On a tie, the leftmost token wins. On a further tie, the room that comes first in room order wins (S10, before use). A unit that nothing places goes to More (`RoomId.More`).

**S8 Room proposal.**

*Trigger.* The proposal is offered at sign-in or at a cold start, never in the middle of a session, when all of these hold:
- no `ProposalAnswer` is stored;
- no visible controllable card (card types Light, Switch, Climate, Cover, Media, Scene, Lock, Generic) has its room from area membership (S2), as opposed to S7;
- the proposal below is not empty.

*Content.*
- **Clustering.** Units placed by no area and not left out are clustered by the first word class whose words or stems match their name, then their device's name.
- **When a class becomes a proposed room.** It needs at least 2 units, at least 1 of them controllable, and no area room covering the class. An area room covers a class when the class's words or stems match the area's name or one of its aliases.
- **Name and order.** A proposed room is named with the class's name in the server language if that is English or German, else in the UI language. Rooms appear in lexicon class order.

*The screen.* One main action, Confirm, and Skip.
- **Confirm** stores `ProposalAnswer.Confirmed(rooms)`. Each room is `ProposalRoom(id = RoomId("proposal/<classId>"), classId, name)`.
- **Skip** stores `ProposalAnswer.Skipped`.
- The answer lives beside the changes, and no reset drops it.

*A7.* A proposal room whose class an area room covers, now or later, is not generated. Its cards follow S7 into the area. Changes scoped to the proposal room go dormant.

**S9 Rooms.**
- **Which rooms show.** A room shows when it holds a visible controllable card. Any other room is generated with `LeftOutReason.NoControllableCard`.
- **Created and proposal rooms** always show, even when empty (E's empty-room state, e/15).
- **More** shows when it holds a visible card. It has no room light and no temperature.
- **Room light** = the main controls of the room's visible Light cards. A group card contributes its group control. Commands target the `ControlId`s, never an area.
- **`temperatureSources`** = the area's `temperatureSource` if it is set. Otherwise, the main controls of the room's units that consist only of Sensor controls with kind temperature. If the room has none, the main controls of its Climate cards, whose current temperature `:app` reads.
- **`humiditySources`** follow the same rule with humidity, without the Climate fallback.

  `:app` averages the current values that share the unit of the first available one (Home Assistant's area-card rule).

**S10 Room order.**
1. **Buckets.** Rooms are grouped into level buckets. Levels with a number come ground up: 0, 1, 2, …, then −1, −2, …. Levels without a number follow in registry order. Rooms without a level come last: floorless areas, proposal rooms, created rooms. More is always last of all.
2. **Base order within a bucket:** areas in registry order, then proposal rooms in proposal order, then created rooms in creation order.
3. **Use order.** Rooms are ordered by use with hysteresis (§8.6). A bucket stays in base order until its rooms hold `ROOM_ORDER_WARM_UP_USES` decayed uses together.
4. **Changes.** The order snapshot of the `Home` container applies last (§8.7).

**S11 Groups and card order.**
- **Rooms other than More:**
  - **Below the threshold:** fewer than `GROUPING_MIN_CARDS` visible cards make one unnamed group, `GroupId("<roomId>/all")`.
  - **From the threshold:** one group per `GroupTopic`, in this order: Light, Scene, Climate, Cover, Media, Other (Switch, Generic, Sensor), Safety (Lock, Camera, Detector). The id is `GroupId("<roomId>/<topic in lower case>")`. Empty topics produce no group.
- **More:**
  - **Below the threshold:** one unnamed group, as in other rooms.
  - **From the threshold:** room-word groups come first, then topic groups. A room-word group is one word class with at least 2 visible cards, at least 1 of them controllable (`GroupId("more/word/<classId>")`). Room-word groups come in lexicon class order and are named with the class name as in S8. On grown: Bad 3, Flur 2, Kinderzimmer 3.
- **Created groups** follow the generated groups in creation order. The group order within a room is that room's container.
- **Card order within a group:**
  1. sub-order by card type, as listed in the topic;
  2. group cards first: Light, Switch or Cover cards whose main control has `includes` (a scene's members only place it);
  3. natural name order: `java.text.Collator` for the server language at `SECONDARY` strength, with digit runs compared as numbers ("Spot 2" before "Spot 10");
  4. on equal names, the lower `CardKey`.

**S12 Names** (`CardLayout.generatedName: String?`). Rules 1 to 5 are applied in order:
1. **Source.** The main control's `name` if it `isUserNamed`. Otherwise the device's `name` for a device unit, else the control's `name`.
2. **Sort prefix.** A leading prefix matching `^(x|z+|_+|\d{1,2})[_\-]+` (case-insensitive) is removed.
3. **Machine name.** If any token is a machine token (`^(0x[0-9a-f]{6,}|[0-9a-f]{6,})$` with at least 2 digits), the name becomes the device's `model` when that has at most `MODEL_NAME_MAX` characters. Otherwise it becomes null, and `:app` shows the card-type noun from resources.
4. **Trimming.** The room words of the room the card is finally shown in (§8.7 step 5) are trimmed where they lead or end the name, together with the separators next to them.
5. **Nothing left.** If trimming leaves nothing: "`manufacturer` `model`" when both exist, else `model`, else null.

`Room` and group names are not trimmed. Favourites keep the trimmed name and show the room name on the second line.

**S13 Favourites.** See §8.6.

**S14 Weather.** The first of `weatherControls`. With none, weather is absent and leaves no gap.

### 8.4 Parameters

| Name | Value | Owner and reason |
|---|---|---|
| `GROUPING_MIN_CARDS` | 7 | From the specification. Up to six cards read calmly without titles |
| `FAVOURITE_SLOTS` | 4 | From the specification (E: 2 × 2). The effective count is max(slots, pinned cards) |
| `FAVOURITE_ROOM_CAP`, `FAVOURITE_TYPE_CAP` | 2, 2 | Plausibility fill only. At 4 slots this gives e/04's grown set (`fav4.txt`) |
| `USE_HALF_LIFE_DAYS`, `USE_HISTORY_DAYS` | 14, 60 | Adapts within weeks. Older use is dropped |
| `ROOM_ORDER_MARGIN_FACTOR`, `ROOM_ORDER_MARGIN_USES`, `ROOM_ORDER_WARM_UP_USES` | 1.25, 4, 15 | 2–5 reorders in 90 days, simulated (`option-3/use-order.txt`) |
| `RERANK_BACKGROUND_MINUTES` | 30 | A return from the background re-ranks only after this long |
| `PREDICTION_LIMIT`, `PRIOR_WEIGHT`, `PRIOR_FADE_USES` | 24, 2.0, 30 | Enough candidates after filtering. Local use takes over within weeks |
| `MODEL_NAME_MAX` | 20 | "Shelly Plus 1PM" yes, "TRADFRI bulb E27 WS opal 980lm" no |
| `PROPOSAL_MIN_CARDS`, `PROPOSAL_MIN_CONTROLLABLE` | 2, 1 | A proposed room must earn its place in the room row. The same values serve More's room-word groups |
| `DORMANT_CAP` | 1,000 changes | When the list passes it, the oldest dormant changes go first |
| `REGENERATION_DEBOUNCE_MS` | 500 | As the frontend's registry collections |
| `PLAUSIBILITY` type weights | home-wide Scene (in More) 1.0; Light 0.8 (+0.1 with `includes`); Scene in a room 0.75; Lock 0.7; Cover 0.6; Media 0.6; Climate 0.55; Switch 0.5; Camera 0.45; Generic 0.3; Sensor 0.15; Detector 0.1 | Option 3's table |
| `PLAUSIBILITY` room weight | 1 / (1 + 0.15 × room position among shown rooms), × 0.5 in More (except home-wide scenes) | Option 3 |

### 8.5 Room words and junk words (string resources)

`:app` reads the arrays of both languages with `createConfigurationContext` for `Locale.ENGLISH` and `Locale.GERMAN`. It merges them per class and passes them to `:layout` as `List<RoomWord>` and `LeftOutWords`. No word list exists in Kotlin.

**Resource layout.** Each class is a stable `classId`:
- `room_word_<classId>_name`: the room name, the same key in both languages;
- `room_word_<classId>_words`: a string array of whole words;
- `room_word_<classId>_stems`: a string array, German only (the English file has none).

Entries are written naturally ("Küche", "Gäste-WC"). `:layout` folds them as in S7. Two-word entries are written as one token ("livingroom").

| classId | English name; words | German name; words; **stems** |
|---|---|---|
| living | Living Room; living, livingroom, lounge | Wohnzimmer; wohnzimmer, wz, stube; **wohnzimmer, stube** |
| kitchen | Kitchen; kitchen | Küche; küche, kuche, küchenzeile; **küche** |
| dining | Dining Room; dining, diningroom | Esszimmer; esszimmer, essbereich; **esszimmer** |
| bedroom | Bedroom; bedroom, masterbedroom | Schlafzimmer; schlafzimmer, sz, schlafraum; **schlafzimmer** |
| kids | Kids Room; kidsroom, kids, nursery | Kinderzimmer; kinderzimmer, kizi, kinder; **kinderzimmer** |
| bath | Bathroom; bathroom, bath, shower, wc | Bad; bad, badezimmer, dusche, wc, gästewc; **badezimmer** |
| hallway | Hallway; hallway, entrance, foyer | Flur; flur, diele, korridor, eingang; **flur, diele** |
| stairs | Stairs; stairs, staircase, stairway | Treppenhaus; treppenhaus, treppe; **treppenhaus** |
| office | Office; office, study | Arbeitszimmer; arbeitszimmer, büro; **arbeitszimmer, büro** |
| basement | Basement; basement, cellar | Keller; keller, kellerraum; **keller** |
| utility | Utility Room; utility, utilityroom, laundry | Hauswirtschaftsraum; hauswirtschaftsraum, hwr, waschküche; **hauswirtschaftsraum, waschküche** |
| garage | Garage; garage, carport | Garage; garage, carport; **garage** |
| garden | Garden; garden, yard | Garten; garten; **garten** |
| terrace | Terrace; terrace, patio | Terrasse; terrasse; **terrasse** |
| balcony | Balcony; balcony | Balkon; balkon; **balkon** |
| guest | Guest Room; guestroom, guest | Gästezimmer; gästezimmer; **gästezimmer** |
| attic | Attic; attic, loft | Dachboden; dachboden; **dachboden** |

The lexicon class order is the table's order. "hall" and "speicher" are deliberately absent (comparison §4.3).

**Room words of a room.** These are its folded name as one token, its single name token if the name has one word, its aliases, and the words and stems of every class whose words or stems equal one of those tokens. For a created room they are its `words`. For a proposal room they are its class's words and stems.

**Junk words:**
- `card_left_out_words`: English test, testing, dummy, unused, deprecated, broken, old; German kaputt, defekt, alt;
- `card_left_out_phrases`: English "do not use"; German "nicht benutzen", "nicht verwenden".

### 8.6 Use and favourites

**Use** (glossary): each counts as one.

| Gesture | Counts toward |
|---|---|
| A command a person sends from a card or its details sheet: tap, completed brightness drag, completed hold, sheet control | The card, and the room the card is shown in |
| Opening a room (completed room transition) | The room |
| A room-light command | The room |

`UseStore` (`use.json`, `AtomicFile`) keeps counts per epoch day per `CardKey` and per `RoomId`. It is pruned to `USE_HISTORY_DAYS`. Writes are at most one per 10 s, plus on `ON_STOP`. The store also keeps:
- the frozen `prior`;
- a flag saying whether the prior was fetched;
- `totalUses`, never decayed;
- `roomOrder`, the last ranked room order.

Use survives every reset. Sign-out deletes `use.json` together with `layout_changes.json`.

**Decayed score** = Σ count × 0.5^(ageDays / 14). A room's score is its own decayed use; a card's use already counted toward the room the card was shown in at the time, so card scores are not added again.

**Re-rank moment.** These run only at a cold start and on a return from the background after at least `RERANK_BACKGROUND_MINUTES`, never while a screen is visible:
- `:app` takes a `UseRecord` snapshot;
- room order (S10) is recomputed;
- the favourites set is recomputed.

Generation between re-rank moments uses the last snapshot, so nothing moves under the finger. The snapshot lives in the one `UseRecord`: the re-rank copies the counts to `rankedCounts` and the total to `rankedUses`, and ranking and the prior's fade read only those, so a use counted after the re-rank moves nothing until the next one.

**Room order with hysteresis.**
1. Start from `roomOrder` filtered to the current rooms. Rooms not in it are inserted at their base-order position.
2. Within each bucket that has passed warm-up, repeat passes from front to back. Swap neighbours when `score(next) > 1.25 × score(prev) + 4`, until a pass swaps nothing.
3. Store the result as `roomOrder`.

**Prior (A4).**
- **Fetch.** `usage_prediction/common_control {limit: 24}` is called once, on the first connection after sign-in, and only if `usage_prediction` is in `get_config`'s components. A failure counts as empty and is not retried. The list is stored as `prior` and never refetched.
- **Mapping.** A prior `ControlId` maps to the card whose main control, further controls or `includes` contain it.
- **Weight.** `prior(card) = PRIOR_WEIGHT × (1 − rank / (n + 1)) × max(0, 1 − totalUses / PRIOR_FADE_USES)`, where `rank` is the card's first position (0-based) and `n` is the list's length.

**Favourites, in order:**
1. **Pinned cards** (`Pin`), in pin order.
2. **Cards with `score + prior > 0`**, highest first. Ties go to room order, then card order.
3. **Plausibility fill** of the remaining slots. The score is type weight × room weight, with at most `FAVOURITE_ROOM_CAP` cards per room and `FAVOURITE_TYPE_CAP` per card type, counting cards already picked.

**Never a favourite:** cards that are hidden, left out, hidden from favourites, or in a hidden room (unless pinned), and cards that are unavailable at the re-rank moment (unless pinned).

The `Favourites` container's order snapshot applies last (§8.7). A camera takes one slot.

### 8.7 The change model

**Keys and containers** (`:layout`, `@Serializable`):

```kotlin
public sealed interface CardKey { OfDevice(device: DeviceId); OfControl(control: ControlId) }     // "device" / "control"
public sealed interface LayoutKey { Card(card: CardKey); Group(group: GroupId); Room(room: RoomId) }
public sealed interface Container { Home; Favourites; InRoom(room: RoomId); InGroup(group: GroupId) }
//   Home: the room row (rooms).  InRoom: a room's groups.  InGroup: a group's cards.  Favourites: favourite cards.
```

The generated container of each item:
- a card's container is its generated group;
- a group's container is its room;
- a room's container is `Home`;
- a favourite is in `Favourites` by the rules of §8.6.

**`LayoutChange`:** one subtype per edit verb. A reset is not a change.

```kotlin
public sealed interface LayoutChange {
  Move(into: Container, order: List<LayoutKey>, moved: List<LayoutKey>, placed: Map<LayoutKey, RoomId>)
  Resize(card: CardKey, size: CardSize)
  Hide(subject: LayoutKey, fromFavouritesOnly: Boolean = false)
  Show(subject: LayoutKey)
  Rename(subject: LayoutKey, name: String)
  SetIcon(card: CardKey, icon: String)              // an icon_<name> of the one family
  SetImage(card: CardKey, image: String)            // a file in app storage (A's Image row)
  AddCard(control: ControlId, into: Container)      // InGroup or Favourites; lands at the end
  CreateRoom(room: RoomId, name: String, words: List<String>)
  CreateGroup(group: GroupId, room: RoomId, name: String)
  Pin(card: CardKey)
  Unpin(card: CardKey)
  SetBackdrop(room: RoomId?, backdrop: Backdrop)    // null = Home; payload owned by the palette decision
  SetAccent(accent: Accent)                         // owned by the palette decision
}
```

A `Move` stores one container as the user left it:
- **`order`**: every item in the container after the drop.
- **`moved`**: the items the user has ever dragged in this container. It holds the previous record's `moved`, plus the dragged item if it ended here.
- **`placed`**: the items whose generated container is a different one; never written for `Favourites`, which places nothing. Each maps to the room of its generated container at the time of the drop, which is used for lapsing. Like `moved`, it carries over from the container's previous record, minus items that have left the container.

A drag across containers writes two `Move`s in one edit step: the source container without the item, and the destination with it.

**Ids.**

| Item | Id |
|---|---|
| Area room | `area_id` |
| Created room or created group | A random UUID, written by `:app` |
| Proposal room | `proposal/<classId>` |
| Generated group | `<roomId>/<topic>`, `<roomId>/all`, `more/word/<classId>` |

**Slots and compaction.** `compact(changes, generated)` runs on every record. The latest change per slot wins.

| Slot | Per |
|---|---|
| Move | container (`into`) |
| Resize, SetIcon, SetImage, Rename | subject |
| Pin/Unpin and Hide with `fromFavouritesOnly` | subject: all three say whether the card is a favourite, so the later wins (Add card on Home after a hide from the favourites brings the card back) |
| Hide/Show | subject |
| AddCard | control |
| CreateRoom, CreateGroup | id |
| SetBackdrop | room, or Home |
| SetAccent | one slot |

Compaction also drops:
- changes equal to the generated value: a size equal to the generated size, a blank name or one equal to the generated name, Show on a shown card, Pin then Unpin;
- a `Move` whose `order` equals the generated order and whose `placed` is empty;
- placements that have lapsed.

Dormant changes are kept. Beyond `DORMANT_CAP`, the oldest dormant ones go first.

**Dormant.** A change is dormant when its subject or its container is not in the current generated layout. That covers a device that is gone, a card absorbed by S4, a room gone, a proposal room yielded to an area, and a group the threshold no longer makes. A dormant change is kept and not applied. It revives when its subject returns, for example a device Home Assistant restores with the same id within 30 days (`ORPHANED_DEVICE_KEEP_SECONDS`).

**Lapse.** A placement of item `X` (an entry in a `Move`'s `placed`) lapses when the room of `X`'s current generated container differs from the recorded room. Home Assistant moved the device, so Home Assistant wins.

**Apply** (`GeneratedLayout.with(changes): HomeLayout`, pure, in this order):
1. **Created rooms, groups and cards.** Generation already received the created rooms and the proposal answer (§8.8), so they are generated rooms. Created groups follow the generated groups of their room. `AddCard` cards (keyed `OfControl`) go at the end of their container. An `AddCard` whose group is gone while its room exists goes where a placement would (step 2): the topic group of its control's card type in that room, else the room's unnamed or first group; with its room gone it is dormant.
2. **Placement.** Item `X`'s container is the `into` of the latest `Move` whose `order` contains `X`. If that container is not `X`'s generated container, the placement is live unless:
   - it has lapsed;
   - the destination is gone. A destination group that is gone while its room exists means `X`'s topic group in that room, else the room's unnamed or first group, and `X` is listed there. A destination room that is gone means the generated place.
3. **Visibility.** Shown means not hidden by `Hide`, and either not left out or brought back by `Show`. A `Show` on an absorbed card makes it a card of its own again, while the group card still lists it. A hidden room hides its cards.
4. **Order of each container** with a live `Move` (A2):
   1. Take the members of `order` that are still in the container, in that order.
   2. Insert every other member right after its nearest generated predecessor already present, or at the front if it has none.
   3. Fill every slot whose item is not in `moved` with the non-moved members in their current generated order.

   This gives exact reproduction, no side effect on removal, and untouched items that keep following generation (`order_models2.txt`).
5. **Names** (`Rename`, else S12 against the final room), icons, images and sizes. A `Resize` to a size the card type does not allow is dormant.
6. **Room visibility** (S9) and **favourites** (§8.6) on the result.

**What each edit writes** (one edit step, which is one undo snapshot for the edit-mode decision):

| Edit | Writes |
|---|---|
| Drag within a container | `Move(into, order, moved + item, placed)` |
| Drag across containers, or the Room row of the card edit sheet | A `Move` for the source and one for the destination |
| Drag a favourite | `Move(Favourites, …)`, plus `Pin(card)` if it was not pinned |
| Add card for a control that is the main control of a generated card (shown, hidden, left out or absorbed) | `Show(card)` if not shown, plus a `Move` into the target container only if it lives elsewhere. On Home: `Pin(card)` instead of the Move, unless it is pinned |
| Add card for any other control (a further control, an auxiliary or device-less control) | `AddCard(control, into)`. On Home `into = Favourites`, which makes a pinned card without a room |
| Hide from the favourites only | `Hide(card, fromFavouritesOnly = true)` |
| New room from a More room-word group | `CreateRoom(name = class name, words = class words + stems)`. Matching cards move in by S7 with nothing more stored |

**Reset scopes** (E's sheet). The count shown is the number of compacted changes in the scope.

| Scope | Drops |
|---|---|
| **Card** `K` | Every change whose subject is `Card(K)`. `K` is also removed from every `Move`'s `order`, `moved` and `placed`, so the other items keep their order. An added card's `AddCard` goes too |
| **Room** `R` | Every `Move` into `R` or into one of `R`'s groups. Every entry in other containers' `placed` that came from `R`, so those cards come home. Every Resize, Hide, Show, Rename, SetIcon, SetImage, AddCard and CreateGroup for cards and groups now shown in `R`. `Rename(Room R)` and `SetBackdrop(R)`. A created room `R` is removed with its `CreateRoom`, and its cards return to their generated rooms. A proposal room stays |
| **Home** | The `Move`s into `Home` and `Favourites`. Every Pin, Unpin and `fromFavouritesOnly` Hide. `AddCard` into Favourites. Hide and Show of rooms. `SetBackdrop(null)`. `SetAccent` |
| **Everything** | Every change. Never the `ProposalAnswer`, never use |

**Undo** (brightness and edit-mode decision §7.3). The changes, the undo steps and the proposal answer form one `LayoutChangeRecord`:
- **Undo steps.** `undo` holds the compacted `changes` as they were before each of the latest edit steps, newest last, at most `UNDO_LIMIT` = 20. Each step is a compacted list, like `changes`.
- **`with(change)` and `with(step)`** record one edit step: the current compacted `changes` go onto `undo` (the oldest beyond 20 is dropped), then the new `changes` are the old ones plus the step, compacted. The list form records an edit step that writes several changes (a drag across containers writes two `Move`s, a favourite drag a `Move` and a `Pin`) as one undo step.
- **`reset(scope)`** is one edit step in the same way.
- **Nothing to record.** When the result equals the current compacted `changes`, nothing is pushed and the record is returned unchanged.
- **`undone()`** makes the newest undo step the `changes` and pops it. There is no redo. **`canUndo`** is true while `undo` holds a step.
- The undo steps are kept across Done and restarts, and are dropped with the changes at sign-out or for a new server id. No reset touches the proposal answer, and undo never does either.

**Storage.** `LayoutChangeStore` in `:app` writes the `LayoutChangeRecord` to `layout_changes.json` through `AtomicFile`, on `Dispatchers.IO`, once per edit step:

```json
{"version": 1, "serverId": "…",
 "proposalAnswer": {"type": "confirmed", "rooms": [{"id": "proposal/bath", "classId": "bath", "name": "Bad"}]},
 "changes": [{"type": "move", "into": {"type": "in_group", "group": "kuche/all"},
              "order": [{"type": "card", "card": {"type": "device", "device": "d986…"}}, …],
              "moved": [{"type": "card", "card": {"type": "device", "device": "d986…"}}],
              "placed": []},
             {"type": "rename", "subject": {"type": "card", "card": {"type": "device", "device": "d986…"}},
              "name": "Kaffee"}],
 "undo": [[…], […]]}
```

- **Decoding.** Each element of `changes`, and of each undo step, is decoded on its own (`Json { ignoreUnknownKeys = true }`, polymorphic by `type`). A damaged or unknown entry is skipped, and the next write leaves it out.
- **Undo.** `undo` is written in the same atomic write as `changes`.

### 8.8 Kotlin surface in `:layout`

```kotlin
public class SetupInput(
  public val createdRooms: List<LayoutChange.CreateRoom>, public val proposal: ProposalAnswer?,
  public val use: UseRecord, public val roomWords: List<RoomWord>, public val leftOutWords: LeftOutWords,
  public val sizeRules: SizeRules, public val groupingMinCards: Int, public val favouriteSlots: Int)
public object SelfSetup { public fun generate(home: Home, input: SetupInput): GeneratedLayout }
public class GeneratedLayout { public val proposal: List<ProposalRoom>? /* non-null only when S8 triggers */ }
public fun GeneratedLayout.with(changes: List<LayoutChange>): HomeLayout
public fun List<LayoutChange>.compact(generated: GeneratedLayout): List<LayoutChange>
public fun List<LayoutChange>.reset(scope: ResetScope, generated: GeneratedLayout): List<LayoutChange>
public fun List<LayoutChange>.count(scope: ResetScope, generated: GeneratedLayout): Int
public fun UseRecord.rerank(generated: GeneratedLayout, now: Instant): UseRecord   // room order and favourites snapshot
public sealed interface ResetScope { Card(card: CardKey); Room(room: RoomId); Home; Everything }
public class LayoutChangeRecord(version: Int, serverId: String, changes: List<LayoutChange>,
                                undo: List<List<LayoutChange>>,   // compacted steps, newest last, at most UNDO_LIMIT = 20
                                proposalAnswer: ProposalAnswer?)
public fun LayoutChangeRecord.with(change: LayoutChange, generated: GeneratedLayout): LayoutChangeRecord
public fun LayoutChangeRecord.with(step: List<LayoutChange>, generated: GeneratedLayout): LayoutChangeRecord
public fun LayoutChangeRecord.reset(scope: ResetScope, generated: GeneratedLayout): LayoutChangeRecord
public fun LayoutChangeRecord.undone(): LayoutChangeRecord
public val LayoutChangeRecord.canUndo: Boolean
public class HomeLayout(rooms: List<RoomLayout>, favourites: List<CardLayout>, weather: ControlId?,
                        statusCards: List<CardLayout>)   // statusCards: every generated card, hidden and left out included
public class RoomLayout(id, name, generatedName, isCreated, leftOut: LeftOutReason?, isHidden, groups: List<GroupLayout>,
                        roomLight: List<ControlId>, temperatureSources: List<ControlId>, humiditySources: List<ControlId>)
public class GroupLayout(id, topic: GroupTopic?, name: String?, isHidden, cards: List<CardLayout>)
public class CardLayout(key: CardKey, cardType, mainControl: ControlId, controls: List<ControlId>, includes: List<CardKey>,
                        room: RoomId, generatedRoom: RoomId, name: String?, generatedName: String?, icon: String?,
                        image: String?, size: CardSize, generatedSize: CardSize, allowedSizes: Set<CardSize>,
                        leftOut: LeftOutReason?, isHidden: Boolean, isPinned: Boolean, isAdded: Boolean)
```

- **Fields.** A null `icon`, `image` or `name` means automatic: `:app` resolves the icon from card type and kind, and the name from the card-type noun.
- **Undo.** `with` and `reset` on the record are §8.7's undo rules. `:app`'s `App.change(change)`, `App.change(step)`, `App.reset(scope)` and `App.undo()` call them and nothing else touches `undo`.
- **Files:** `SelfSetup.kt`, `CardUnits.kt` (S2–S4), `LeftOut.kt`, `RoomWords.kt` (matching only, no words), `RoomProposal.kt`, `RoomOrder.kt`, `Favourites.kt`, `LayoutChange.kt`, `LayoutChangeRecord.kt` (the record and its undo), `HomeLayout.kt` (`with`, `compact`, `reset`, `count`), `UseRecord.kt`.
- **Size:** about 1,350 lines.

### 8.9 Edge cases

| Case | Behaviour |
|---|---|
| A device without a non-auxiliary control | No card. It is findable through Add card |
| An entity without a registry entry (YAML) | A control without a device and without a room. Only a scene, script or group gets a card, which goes to More unless S7 places it |
| An entity id is renamed in Home Assistant | Device cards are unaffected. `OfControl` keys go dormant (glossary open point 2; the full list carries the registry `id` if the owner of `:ha-client` wants `ControlId` to survive renames) |
| An area is deleted | Its changes go dormant. Its devices follow S7 |
| An area is renamed | `RoomId` is unchanged. Room words follow the new name |
| A device moves area in Home Assistant | Its placement lapses, and it shows in the new room |
| The server language is neither English nor German | Both word sets still match. Proposal names use the UI language |
| No areas, no floors, no cards | Home's empty state. No proposal (it would be empty) |
| One room or thirty; 300 entities | Linear in entities. Generation runs off the main thread with the 500 ms debounce |
| Two cards with the same name | Natural order, then `CardKey` |
| A card that is both pinned and hidden | Hide wins everywhere. Pinned cards in a hidden room stay favourites |
| A Move into a hidden room | The card stays there, hidden with the room |
| A home loses all area-held devices after an answer was stored | No new proposal. The answer is final until sign-out |
| A proposal room that is empty after confirming | It still shows, as E's empty room |
| A user-created room with the same name as an area | Both show. That is the user's choice; only proposal rooms yield (A7) |
| A Resize to a size that is not allowed | Dormant until the specification allows it |

### 8.10 Tests (allowed: "self-setup against real registry data")

`:layout` `src/test/kotlin`. Fixtures are the lab exports under `src/test/resources/{tidy,grown}/<command>.json`, mapped through the real `HomeMapping`. The owner of `:ha-client` exposes one public function that maps recorded command results to a `Home`. The `:layout` tests use it. About 16 cases, under 450 lines:
- `SelfSetupTest`:
  - ``tidy instance orders rooms from the ground floor up``
  - ``tidy instance leaves out the utility room``
  - ``grown instance shows no room proposal while the server's rooms hold devices``
  - ``grown instance without rooms proposes six rooms``
  - ``grown instance groups More by room word``
  - ``user named main control keeps its name and room``
  - ``light group without a room absorbs its spots and lands in the kitchen``
  - ``office printer is not assigned to the office``
  - ``favourites before any use are two scenes and two lights on grown``
- `LayoutChangeTest`:
  - ``new device lands after its generated predecessor in a user order``
  - ``removing a device leaves the user order of the others``
  - ``room row keeps following use after one drag``
  - ``room change in the server lapses a placement``
  - ``room reset brings a moved card home``
  - ``add card on a left out device shows that card instead of a second one``
  - ``linked devices make one card, and a change follows its device when the link goes``

## 9. For the handover: readings the user should be able to revisit

1. **"Without any areas"** is read as "no area holds a controllable device". The alternative, proposing when areas place under half the cards, would have proposed Flur, Bad and Kinderzimmer on grown at the cost of one setup tap. It would have shown 28 cards in More instead of 36. It is one function in `RoomProposal.kt`.
2. **Name trimming** removes a room word where it leads *or ends* a name ("Heizung Bad" in Bad becomes "Heizung"). The glossary says "leading".
3. **Left-out cards** (test devices, metering-only devices, room-temperature sensors, readings without a room) are found only through Add card.

## 10. Glossary additions proposed

Accepted into `glossary.md` on 2026-12-01, merged into fewer rows; Group theme became **Group topic**.

New rows:

| Term (code form) | Meaning | Forbidden |
|---|---|---|
| **Left out** (`LeftOutReason`: JunkName, TechnicalReading, RoomTemperature, ReadingWithoutRoom, NoControllableCard) | Self-setup keeps a generated card or room out of view because it is probably noise. Add card (cards) and a ghost room card in edit mode (rooms) bring it back with Show | muted, suppressed, filtered, excluded |
| **Card key** (`CardKey`: OfDevice, OfControl) | The stable identity of a card that changes refer to: its device, or its control for cards without one | card id, entity key |
| **Layout key** (`LayoutKey`), **container** (`Container`: Home, Favourites, InRoom, InGroup) | What a change refers to, and the ordered place it sits in | slot (for container), parent |
| **Moved** (`Move.moved`) | The items in a container the user has dragged. They keep their slots, and the rest follow generation | pinned (for this meaning), fixed, locked |
| **Placed** (`Move.placed`) | Items in a container other than their generated one, with the room they were generated in | assigned (which is self-setup's word) |
| **Dormant** | A stored change whose subject or container is not in the current generated layout. Kept, not applied, revived when its subject returns | orphaned, stale, dead |
| **Lapse** | A placement stops applying because Home Assistant moved the device to another room | expire, invalidate |
| **Room word** (`RoomWord`: classId, name, words, stems), **stem** | The words that point to a room in a name. A stem also matches as the start of a longer word | keyword, alias (except Home Assistant's area aliases), tag |
| **Proposal answer** (`ProposalAnswer`: Confirmed, Skipped), **proposal room** (`ProposalRoom`) | The user's answer to the room proposal and the rooms it confirmed. It is stored beside the changes and never reset | – |
| **Linked** (`Device.linked`) | Devices Home Assistant knows as the same unit through two integrations. They make one card | duplicate (for this meaning), twin, alias |
| **Main rank** (`Control.mainRank`) | An opaque order computed in `:ha-client`: how strongly a control stands for its device | priority, weight |
| **Group topic** (`GroupTopic`: Light, Scene, Climate, Cover, Media, Other, Safety) | The kind of a generated group (accepted as "topic": "theme" means light or dark) | category, section type, theme |
| **Generated layout** (`GeneratedLayout`); **room layout**, **group layout**, **card layout** (`RoomLayout`, `GroupLayout`, `CardLayout`) | The code forms of the generated layout and of the parts of `HomeLayout` | – |
| **Use record** (`UseRecord`), **re-rank** (`rerank`) | The use counts, prior and room order as of the last re-rank moment (cold start, or a return after 30 minutes) | usage stats, refresh |
| **Prior** (`prior`) | Home Assistant's usage prediction, fetched once at the first connection and fading with local use | prediction (outside `:ha-client`), suggestions |
| **Reset scope** (`ResetScope`: Card, Room, Home, Everything) | What one reset drops | – |

Changes to existing rows:
- **Room proposal:** "When no area holds a controllable device: …" instead of "When there are no areas at all".
- **Name:** "with a room's word trimmed where it leads or ends the name".
- **Auxiliary control:** also controls of the domains and platforms self-setup never shows (§8.2).
- **area (section 2):** "`:ha-client` maps every area to a Room. `:layout` decides whether it shows."
- **registries (section 2):** `config/entity_registry/list` and `get_entries` instead of `list_for_display`.
- **friendly_name; registry `name`, `original_name` (section 2):** `name` is the user's entity name and `original_name` is the integration's. A null or empty `original_name` on a device's entity marks its main feature.
- **Includes:** also a scene's members (used only to place scenes).
- **Favourite:** the number of slots comes from the specification.

## Amendments

### 2026-12-01: the undo model (brightness and edit-mode decision §9)

- **What changed.** §8.7 gains the undo rules and the record's stored shape (`serverId`, `proposalAnswer`, `undo` as a list of compacted steps). §8.8 gains `LayoutChangeRecord` with `with(change)`, `with(step)`, `reset(scope)`, `undone()` and `canUndo`, and the file `LayoutChangeRecord.kt`.
- **Why.** The brightness and edit-mode decision (§7.3, §9) moved undo from a snapshot cleared on Done to up to 20 steps kept across Done and restarts, recorded where the changes are recorded. An edit step that writes several changes must undo as one, so the record takes a step as a list. Undo steps are compacted like `changes`, so they hold no change that compaction would drop and cannot grow past what `changes` can.

### 2026-12-01: `:layout` as built (dev c29a45f to 6f0961c)

**§8.2 against the built `:ha-client`.** Read from `HomeMapping.kt`, `Home.kt`, `Control.kt`, `ControlKind.kt`, `Device.kt`, `Room.kt`. Nothing `:layout` needs was missing, so `HomeMapping.kt` is unchanged.
- **Kinds.** `ControlKind` holds only the kinds the app shows; every other device class (power, energy, battery, timestamp, but also sound pressure or wind speed) maps to no kind. S6 `TechnicalReading` therefore reads "every control is a Sensor and the main control has no kind" (`Enum` is a kind). A reading-only device whose main kind is outside both lists is left out as technical; before, it would have shown. On both fixtures this changes nothing. Adapted `:layout`, not the client.
- **Extra fields.** `Room.image`, `Control.unit` and `Home.prior` exist and are not read by self-setup; the prior reaches it only through `UseRecord.prior`, which `:app` fills once from `Home.prior`.
- **`linked`.** The client gives the direct links; `:layout` takes the transitive closure (S2.2), as written.
- **`recordedHome`** is public in `:ha-client`'s main source set (`HomeMapping.kt`), not in testFixtures as `state.md` says.
- **`RoomId.More`** did not exist. It is a companion value in `:ha-client`'s `RoomId.kt`, `RoomId("@more")`: area ids are slugs, so an area named "More" (id `more`) can never collide. More's group ids are `@more/all`, `@more/<topic>`, `@more/word/<classId>` (§8.7 Ids: `<roomId>/word/<classId>`).

**§8.8 surface, what differs.**
- **`UseRecord.rerank(generated, unavailable: Set<ControlId>, now)`.** Generation never reads state, so the re-rank takes the controls unavailable at that moment and stores the cards they stand for (`UseRecord.unavailable`), with the day it ran (`rankedOn`); decay is computed to that day. `UseRecord.counted(subjects, now)` counts one use. `RERANK_BACKGROUND_MINUTES` is a public constant for `:app`.
- **`GeneratedLayout.move(changes, item, into, before)` and `addCard(changes, control, into)`** were added. They return the edit step of §8.7's table (the source and destination `Move`s with `moved` and `placed` carried over, a `Pin` for a favourite drag, `Show` plus a `Move` or `Pin` for Add card on an existing card). Only `:layout` knows generated containers, so `:app` cannot write these correctly itself. `before` is the item the dropped one lands before, or null for the end.
- **Payloads.** `SetBackdrop(room, image: String)` (a file in app storage) and `SetAccent(accent: String)` (the name of one of `:design`'s accents, since `:layout` cannot see `:design`).
- **`Move.placed`** stays a `Map<LayoutKey, RoomId>`; its keys are structured, so the `Json` that writes `layout_changes.json` needs `allowStructuredMapKeys = true` (it then writes `"placed": [key, room, …]`).
- **`RoomWord(classId, name, words, stems)`**: `:app` passes one entry per class with both languages' words and stems merged, and `name` already in the server language when that is English or German, else the UI language.
- **`HomeLayout`, `RoomLayout`, `GroupLayout`, `CardLayout`** are data classes. `RoomLayout.name` is null only for More, which is in `rooms` only while it holds a shown card. `CardLayout.room` is null only for a card added to the favourites alone. `CardLayout.leftOut` is null once a Show brought the card back. A group can hold only cards that are not shown (hidden or left out); `:app` draws a group only when it has a shown card.
- **`CardSize`** is declared in `:layout` as well as in `:design` (`design.component.CardSize`), because `:layout` cannot depend on `:design`. Open: one of them should go (the lead decides; mapping by name works meanwhile).
- **Files.** detekt's `OneTopLevelClassOrObjectPerFile` holds in every module, so each type has its file (42 files, 1,882 lines with blank lines; estimate 1,350). The stages keep the decision's file names (`SelfSetup.kt`, `CardUnits.kt`, `LeftOut.kt`, `RoomWords.kt`, `RoomProposal.kt`, `RoomOrder.kt`, `Favourites.kt`, `HomeLayout.kt`, `UseRecord.kt`, `LayoutChangeRecord.kt`); S11 is `Groups.kt`, compaction `Compaction.kt`, reset `ResetScope.kt`, apply `Arrangement.kt`.

**Readings the rules needed, and rules fixed.**
- **S4, a group in another room than all its members** (not covered by the three cases): treated like members spread over rooms, so the group gets no card and the members keep theirs.
- **S7 signal 2, a control a group card includes belongs to that card.** On grown, the members of "Wohnzimmer Lichter" are hidden by the group (`hide_members`), so they form no unit. Read literally, "Abendstimmung" and "Kino" would stay in More and become favourites before use instead of "Lichter". With this reading they land in Wohnzimmer and the favourites are e/04's set. *Rule fixed, code and decision together.*
- **Plausibility.** "+0.1 with includes" means the light's main control has members (a group light). A scene in More scores 1.0 (type 1.0, room weight 1), as the prototype `fav4.py` computes.
- **Favourites fill every slot.** On grown without areas after Skip, every card is in More and the room cap of 2 left two of four slots empty. *Rule fixed:* the capped pass runs first; slots it leaves empty are filled with the type cap alone, then by plausibility alone. Regression test `favourites fill every slot when one room holds every card`.
- **Trimming keeps a room word that a number follows.** Folding drops digits, so "Spot Bad 1" in the proposal room Bad lost "Bad 1" and two cards read "Spot". A run with a digit is never a room word now; a name that lost a leading room word starts with a capital ("Kidsroom lamp" in Kinderzimmer: "Lamp"). *Defect in the code, not the rule.* Regression test `a room word followed by a number stays in the name`.
- **Name of a control's own card** (`OfControl`, and Add card): the control's name if the user named it, else the control's name, else (empty, a main feature) the device's name.
- **Created rooms**: their `words` match exactly; a word that is a class's stem also matches as a stem.
- **CamelCase** is split before casefolding (step 4 cannot see case after step 1).
- **Own room readings (S9)**: a unit counts as the room's thermometer when all its controls are Sensors and its main control's kind is temperature (likewise humidity), as `fav.py` reads it.
- **A placement into a group that is gone** finds the room by the generated id's prefix; a created group that is gone sends the card back to its generated place.

**§8.10 tests.** 17 cases, 332 lines: the 15 listed (`linked devices make one card` is not written: neither instance has two devices sharing an identifier or connection, so the merge is coded but untested, as §7 says), plus the two regression tests above. Fixtures were exported from the live instances on 2026-12-01 (`instances.py export`), six commands each. The "without areas" cases remove the areas and every `area_id` from grown's own records in the test.

**Resources.** The words are `app/src/main/res/values{,-de}/room_words.xml`. English stem arrays are empty (lint's `ExtraTranslation` needs a default for each German array). The files carry `tools:ignore="InconsistentArrays,UnusedResources"` with the reason in a comment: each language has its own number of words, and only the tests read them until `:app` wires self-setup.

### 2026-12-01: review fixes (`local/layout-fixes`, 14 commits from aaa14ef)

A fresh code review of `:layout` found real defects and deviations; each was fixed in code and, where a rule was missing or wrong, in the sections above, which now read as built.

**Defects in the code, rules unchanged.**
- A card placed into a group that the threshold later dissolved (a room crossing `GROUPING_MIN_CARDS` either way) belonged to no group and was drawn nowhere. Each placed item is now listed in the container it resolves to. Regression test `cards placed or added in a group the threshold dissolves stay in that room`.
- Compaction judged a `Rename` against the name trimmed for the card's generated room, so renaming a moved card to the name its new room would trim to was dropped. It is judged against the final room (S12 rule 4). Regression test `rename of a moved card is judged against the room it is shown in`.
- A favourite drag recorded `placed`, so a drag there and back left a `Move` behind and a later server room change stripped the card from the favourites' order. `placed` is never written for `Favourites`.
- Add card into the group a card already sat in wrote a `Move` that sent it to the end. No `Move` is written then.
- S2.2's tie-break used `ControlId`, not `DeviceId`; and compaction returned changes re-keyed to `m`, so they stayed with `m` after the link went. Fixed; `ChangeIndex` reads merged and keeps each change's own key, and card and room resets match by the merged key. Regression test `linked devices make one card, and a change follows its device when the link goes` (the case §8.10 waited for: the fixture links two grown lamps by a shared identifier).

**Rules settled or changed.**
- **Pin and hide from the favourites only share a slot** (§8.7 slots). Before, a card hidden from the favourites could not be brought back by Add card on Home (it wrote a `Pin` the hide still overruled). Regression test `add card on Home brings back a card hidden from the favourites`.
- **The re-rank snapshot is frozen in the record** (§8.6): `UseRecord.rankedCounts` and `rankedUses`. Before, `scores()` read the live counts, so passing the stored record to `generate` moved the favourites after every use. Regression test `use between re-ranks moves no favourite`.
- **A room's score is its own use** (§8.6). The use table already counts a card command toward the room the card is shown in; adding card scores again counted it twice and kept crediting the generated room of a card the user moved.
- **`AddCard` follows the gone-group rule of placements** (§8.7 apply step 1). Before, a card the user added vanished whenever its group dissolved.
- **Only group cards of type Light, Switch or Cover sort first** (S11). Scenes always list members and scripts never do, so every Scene group put scenes before scripts.
- **S6 keeps warning detectors and door contacts without a room** (smoke, moisture, gas, carbon monoxide; door, garage door). Grown's More shows 40 cards instead of 36 (`evidence/layout/generated.md`); window contacts and motion sensors stay left out. §9.1's alternative reading (propose when server rooms place under half the cards) is not taken here: it remains the handover's call.

**Names (brief §6).** Home Assistant words left `:layout`: "area" is now "server room" in code and comments (`roomWordsOf`, `placedByServer`, `serverRooms`), test names follow (§8.10 above), and the tests' edits of the recorded results moved into `:ha-client`'s test fixtures (`recordedHome(instance, rewrite)`, `withoutDevice`, `deviceMoved`, `devicesLinked`, `withoutRooms`), so no wire name appears in `:layout`. Names that clashed with the glossary were renamed: `aliases` to `linkedKeys`, `Token` to `NameWord`, `Arrangement` (a forbidden word for layout) to `ChangedLayout`, `candidates` to `roomChoices` and `eligible`, the `fallback` group to `replacement`, and `move`'s parameter `item` to `subject`. Glossary rows were added for the internal terms kept.

**Left open.**
- `CardSize` stays declared in `:layout` and `:design`. One type is impossible under the module rule (`:design` depends on nothing, `:layout` cannot see `:design`); removing it from `:design`'s component API is the design owner's call.
- Test code: `:layout` 336 test lines (seven regression tests added, the record-editing helpers moved to `:ha-client` test fixtures, 82 lines) against 1,936 main lines.

