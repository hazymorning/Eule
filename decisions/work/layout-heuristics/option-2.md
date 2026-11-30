# Layout heuristics, option 2: plausibility table and keyed change list

Decision: self-setup layout heuristics and the change model.
Proposer 2 of 3. Angle: the smallest approach, with the fewest moving parts and the least code, that still meets every rule of the brief. Seed: a scoring model.
Written 2026-11-30 against the lab fixtures exported from Home Assistant 2026.11.3.

Evidence lives in `evidence/layout-heuristics/option-2/`:
- `prototype/selfsetup.py` is the whole mechanism in 510 lines of Python. It covers the mapping step, self-setup, the change model and the scenarios.
- There are four run logs: `run-tidy.log`, `run-grown.log`, `run-grown-without-areas.log` and `run-grown-created-rooms.log`.
- `sources.txt` holds every Home Assistant source line and documentation passage relied on here, with its URL.

## In short

Self-setup is one pure function built on one table. The table gives every control a **plausibility** from 0 to 10:
- a base value per card type and kind,
- minus 5 for a name nobody curated (a hex serial, a sort prefix such as `x_` or `zz_`, a marker word such as "test"),
- plus 2 when the user gave the control an area of its own.

Each device's best control becomes its main control. It gets a card when its plausibility is at least 4. Everything else follows from data Home Assistant already has, in a fixed order:
- **Placement.** A card goes to its area. Failing that, to a room named in its name. Failing that, to the one room all its included controls are in. Failing that, to "More".
- **Duplicates.** A group card absorbs members of its own card type.
- **Room order.** Rooms follow Home Assistant's own floor order (ground first), then use, then Home Assistant's own area order.
- **More.** Inside "More", cards are grouped under the place words their names share ("Bad", "Flur"). With no areas at all, the same word finder is the room proposal.
- **Favourites.** Pinned cards come first, then cards ranked by use, then the most plausible card of each card type.

The change model is one list of `LayoutChange` records, at most one per key (what the change is about), stored in `layout_changes.json`. The layout on screen is always `selfSetup(home).with(changes)`. A change whose target no longer exists does nothing, so removed devices vanish. A device no change mentions sits where self-setup puts it, and a stored card order takes newcomers in next to their generated neighbour, so new devices appear in place.

Cost, estimated from the prototype: about 600 to 750 lines of Kotlin in `:layout` and about 120 in `:ha-client`'s mapping. No new Home Assistant command, no database, no dependency beyond kotlinx.serialization. The main weakness: on the grown instance, 50 of its 67 cards land in "More" (sorted under name groups and type groups). That is what the brief's own rule produces for a home with three areas.

---

## 1. Shape

```
:ha-client                         :layout (pure Kotlin)                                   :app
registries + states ──► Home ──┐
use.json ──► use snapshot ─────┼─► selfSetup(home, use, createdRooms, proposal) ──► generated HomeLayout
layout_changes.json ───────────┼─────────────────────────────── changes ──► .with(changes) ──► HomeLayout ──► screens
                               └─ RoomProposalScreen reads selfSetup(..., proposal = Accepted) to show the proposal
edit mode ──► record(changes, change) / reset(changes, room) ──► layout_changes.json
```

There are three pure functions and one table:

| Piece | File | Does |
|---|---|---|
| `selfSetup` | `SelfSetup.kt` | The generated layout from `Home`, the use snapshot, the names of created rooms, and the answer to the room proposal |
| `HomeLayout.with(changes)` | `LayoutChange.kt` | Folds the stored changes over the generated layout in order. Each change is a total function: a missing target means no effect |
| `record`, `reset` | `LayoutChange.kt` | Keep the list at one change per key, and drop changes for reset |
| `Plausibility` table | `Plausibility.kt` | Every weight and threshold, in one `internal` file |

Nothing is cached between runs except the inputs. Self-setup on the grown instance (322 controls) takes 17 ms in CPython and will run far faster in Kotlin, so it can run on every relevant input change and at cold start from the stored last known `Home`.

## 2. What `:ha-client` delivers

### 2.1 Commands

Only the commands the brief already names (sources in `sources.txt`):
- `config/area_registry/list`, `config/floor_registry/list`, `config/device_registry/list` and `config/entity_registry/list_for_display`.
- The state subscription, for each entity's `device_class`, its members (`entity_id` attribute) and its `supported_color_modes`. The state subscription is the architecture decision's.
- The registry-updated events (`area_registry_updated`, `floor_registry_updated`, `device_registry_updated`, `entity_registry_updated`) trigger a re-read and a new `Home`. All of them are on Home Assistant's `SUBSCRIBE_ALLOWLIST`, so a non-admin user receives them too (`auth/permissions/events.py`).

Facts these rely on, read in core 2026.11.3:
- `list_for_display` omits disabled entities: `if entry.disabled_by is None` in `components/config/entity_registry.py`. It sends `ec` (category index), `hb` (hidden), `ai`, `di`, `en` (the entity's own name without the device prefix) and `pl` (platform), from `_as_display_dict` in `helpers/entity_registry.py`.
- Child devices (`parent_device_id`) are new in 2026.x. A child without an area inherits its parent's: `async_get_effective_area_id` in `helpers/device_registry.py`. The docs say child devices are for "logical parts, like the outlets of a power strip". So a multi-channel device arrives as several devices, and "one device is one card" gives each channel its card. The grown instance has two: "Dunstabzug" and "Arbeitsplatte LED" under one Shelly 2PM.
- Floors and areas are kept in the user's order. Both registries have `async_reorder` and `config/floor_registry/reorder`. The defaults are by level, then name (floor migration 1.3), and by name (area migration 1.9). The frontend's `getAreasFloorHierarchy` uses exactly this registry order.

### 2.2 Mapping rules (`haclient/HomeMapping.kt`)

These rules are the only place where Home Assistant words turn into app words. The table stays in `:ha-client` because domains must not leave it (glossary, section 2).

**Dropped before anything else.** Disabled entities never arrive. Entities of a disabled device are dropped. `weather` entities become `Weather`, not controls.

**Auxiliary.** `ec` present (config or diagnostic) or `hb` true sets `Control.isAuxiliary`. The docs say hidden entities are "left out of auto-generated dashboards … Use it for entities that are part of something bigger, like the members of" a group. Self-setup never generates an auxiliary control; Add card still finds it.

**Room of a control.** `Control.room` is the entity's own `area_id` (an explicit placement by the user). Otherwise the control takes its device's effective area as `Device.room`.

**Card type and kind.** Card type comes from the domain, never from a choice. Kind comes from the device class, except for the operable generic domains, whose kind is the domain itself.

| Domain | Card type | Kind |
|---|---|---|
| light | Light | – |
| switch, input_boolean | Switch | device class (`outlet`, `switch`) |
| climate, water_heater | Climate | – |
| cover | Cover | device class (`blind`, `shutter`, `garage`, `gate`, …) |
| media_player | Media | device class (`tv`, `speaker`, …) |
| scene, script | Scene | `script` for scripts |
| sensor | Sensor | device class |
| binary_sensor | Detector | device class |
| lock | Lock | – |
| camera | Camera | – |
| fan, vacuum, valve, humidifier, lawn_mower | Generic | the domain (`ControlKind.Fan`, …) |
| everything else (button, number, select, input_*, counter, timer, event, update, automation, person, todo, tts, alarm_control_panel, siren, legacy `group`, …) | Generic | `Other` |

Every entity gets a card type, because Add card searches "every entity". Whether self-setup generates a card is decided by plausibility, not by this table. Capabilities (brightness, colour, colour temperature, position, tilt, target temperature) fill `Capabilities` and decide what a card offers. In this option they never change the card type: a light without brightness is still a Light card, just without the slider.

**Includes.**
- The `entity_id` attribute of an entity with platform `group` (a light group exposes its members there: `group/light.py`).
- The same attribute of a scene: the controls the scene sets.

The switch behind a switch_as_x light needs no includes entry. switch_as_x hides the wrapped switch (`hidden_by=INTEGRATION` in its config flow) and attaches the new entity to the wrapped switch's device (`async_get_parent_device_id`). The wrapped switch is therefore auxiliary and on the same device, and "one device is one card" already merges them.

**Names.**
- `Device.name` is the device's `name_by_user`, else its `name`.
- `Control.name` is `en`, or null. A null name means the control is the device's main feature: the naming docs give an entity no name of its own when it is "the main feature of its device, like the light of a smart bulb".
- A control without a device uses `en`, else the friendly name.

**Product words.** `Device.product` is the manufacturer and model text, lowercased and split into words. It is used only to keep vendor and model words ("hue", "tradfri", "shelly") from being taken as place words. The glossary bans `Model` in names, so the property needs a glossary row (see section 10).

`ControlId` is the entity id. `list_for_display` carries no registry id, which settles glossary open point 2 for this option (see failure F9).

## 3. Self-setup

### 3.1 Slices and main control

Non-auxiliary controls are grouped into **slices**:
- by device;
- a control with its own `room` that differs from its device's forms its own slice;
- a control without a device is a slice on its own.

Each slice yields at most one card. The main control is the slice member with the highest base plausibility. Ties go to the control with no name of its own (Home Assistant's main-feature signal), then to registry order.

On the lab data this picks:
- the light of every bulb;
- the switch of every plug (over its power and energy sensors);
- the climate entity over the window-open sensor of "Thermostat WZ";
- the lock over the door sensor of the Nuki;
- the camera over the motion sensor of "Kamera Einfahrt";
- the motion sensor over illuminance and temperature in tidy's "Hallway Motion" (a tie at 4, broken by the main-feature signal).

The one deliberate exception to "one device is one card" is the own-room slice. Netatmo Wetterstation has no area, but the user put its CO2 sensor in Wohnzimmer. That sensor becomes a card in Wohnzimmer, as it does in Home Assistant's own Home dashboard. Ignoring entity areas would throw away an explicit placement by the user.

### 3.2 Plausibility

`plausibility = base(cardType, kind) − 5·uncuratedName + 2·hasOwnRoom`

| Card type / kind | Base |
|---|---|
| Light, Climate | 8 |
| Cover (blind, shade, shutter, curtain, awning, window, none) | 7 |
| Cover (garage, gate, door) | 6 |
| Lock, Media | 7 |
| Scene (scene) | 6 |
| Scene (script) | 5 |
| Switch (outlet) | 6 |
| Switch (other) | 5 |
| Generic (fan, vacuum, lawn_mower) | 6 |
| Generic (valve, humidifier) | 5 |
| Generic (Other) | 0 |
| Camera | 5 |
| Detector (door, window, garage_door, opening, smoke, moisture, gas, carbon_monoxide) | 5 |
| Detector (motion, occupancy, presence) | 4 |
| Detector (other: connectivity, problem, battery, …) | 1 |
| Sensor (temperature) | 4 |
| Sensor (humidity, carbon_dioxide, pm25, pm10, aqi) | 3 |
| Sensor (power, energy, illuminance) | 2 |
| Sensor (other) | 1 |

- **Card threshold: 4.** A slice gets a card when its main control's plausibility is at least 4.
- **Uncurated name** (evaluated on the card's name, section 3.8). It means one of:
  - a word of six or more hex characters with two or more digits (`0x84fd27fffe6d1a2e`, `shellyplus1pm-a8032ab12cd4`, `tasmota_5F3A21`);
  - a name that starts with a non-letter or with one or two letters and an underscore (`[ALT] …`, `x_Spot Bad 1`, `zz_Test Plug`);
  - a whole-word English marker: `test`, `unused`, `deprecated`, `do not use`.
  The −5 drops even a light below the threshold, unless the user placed it explicitly (+2).
- **Own room +2.** This lifts an explicitly placed CO2 sensor (3) to a card, and puts area scenes ("Movie Night", 8) ahead of others.
- **Controllable** means the card type is not Sensor, Detector or Camera. It decides which rooms are shown (3.5) and which cards may become favourites (3.9).

What the threshold leaves out on the grown instance (`run-grown.log`, "no card, and why", 51 slices):
- 8 have only auxiliary controls (bridges, the FRITZ!Box, Sun, hidden group members, the hidden Spotify player).
- 4 are merged into a group card (3.4).
- 10 have uncurated names: `0x84fd…` light, `0x00158d…` sensor, `x_Spot Bad 1` and `2`, `shellyplus1pm-…`, `shellyplus2pm-…`, `tasmota_5F3A21`, `zz_Test Plug`, `DO NOT USE - Heizlüfter`, `test script alt`.
- 29 are below 4:
  - every automation, helper (input_number, input_select, counter, timer, input_datetime, input_text), person, todo and tts entity;
  - the remotes (event only);
  - the doorbell (event);
  - power-only devices (Stromzähler, PV Anlage), which fits "Not in the beta: energy";
  - the phone (battery only), System Monitor, Backup;
  - two template sensors.

On tidy only 9 slices get no card: a person, Sun, the Hue bridge, the shopping list, text-to-speech, Backup, two automations, and "Washing Machine" (enum and duration sensors only).

### 3.3 Placement

Each card takes the first room that applies:
1. **area**: the control's own room, else its device's (effective) room;
2. **name**: a room whose name or alias occurs in the card's name (see matching below);
3. **includes**: the one room that all of its included controls are in, by their own or their device's area. This places scenes ("Kino", "Abendstimmung" → Wohnzimmer on grown) and room-less groups;
4. **More**.

**Matching.** Names are lowercased, decomposed with `java.text.Normalizer` (NFKD, API level 9) with combining marks dropped and ß written as ss, then split into words of letters and digits.
- A room word matches when its words occur contiguously in the name.
- A single room word of four or more letters also matches the start of a compound word ("Keller" in "Kellerfenster", "Küche" in "Küchenlicht").
- When several rooms match, the longest room word wins, then the earlier room.
- Rooms are matched by name and by their Home Assistant aliases. Users already maintain aliases for Assist, so "WZ" can be an alias of Wohnzimmer.

Created rooms take part in step 2 exactly like area rooms, and so do proposed rooms when the proposal was accepted. Creating "Bad" in edit mode therefore pulls in "Heizung Bad", "Fenster Bad" and "Temperatur Bad" without any further change stored (`run-grown-created-rooms.log`).

### 3.4 Duplicates

- **Within a device:** one card per slice.
- **Groups:** a card whose includes are of its own card type is a group card (a light group). When it sits in a real room (not "More"), it absorbs each member card of the same type that:
  - is in the group's room, or
  - was placed only by name, includes or "More".

  A member with an explicit area elsewhere keeps its card there.
- **Scenes** have includes of other card types, so they place but never merge.
- **Legacy `group.*` entities** are Generic/Other (plausibility 0). "Erdgeschoss" and "Alle Fenster" on grown therefore never become cards and absorb nothing.

On grown, "Küche Spots" goes to Küche by name and absorbs the four room-less "Hue ambiance spot" lights. "Wohnzimmer Lichter" has its own area, and its members are hidden by the group (`hide_members`), so they were never candidates. Both switch_as_x lights ("Licht Flur", "Steckdose Weihnachtsbaum") show as one light card each, and their wrapped switches are hidden.

### 3.5 Rooms

**Which rooms exist:**
- one per area;
- when there are no areas and the proposal was accepted, one per proposed place word (3.7);
- one per `CreateRoom` change;
- "More" (`RoomId.More`).

**Stays out.** A generated room with no visible controllable card is hidden: it is kept in the layout, flagged, and not shown. Tidy's Utility Room (a climate sensor and a leak sensor) stays out. A later Show change brings it back with the same verb that undoes Hide. A created room is always shown.

**Order:**
- by level, ground floor first, then upwards, then downwards: key `(level < 0, |level|)`. Areas on a floor without a level come after floors with one, then areas without a floor;
- within a level, by the room's use, descending (the sum of its cards' use, 3.9);
- then by Home Assistant's area order, which is the user's own order from the area settings;
- "More" is always last;
- created rooms come after the generated ones until moved.

Ground-first deliberately deviates from Home Assistant's default floor order. That default is by level, so a basement would come first. Tidy shows why it matters: Basement has level −1, and the first room card would otherwise be the Utility Room.

### 3.6 Groups inside a room ("calm groups")

Generated groups follow the order of Home Assistant's own area strategy (`AREA_STRATEGY_GROUPS`: lights, climate, covers, media_players, security, actions, others), adapted to our card types:

| `GroupId` | Card types |
|---|---|
| `lights` | Light |
| `climate` | Climate, and Sensors of kind temperature, humidity or air quality |
| `covers` | Cover |
| `media` | Media |
| `security` | Lock, Camera, Detector |
| `scenes` | Scene |
| `others` | Switch, Generic, other Sensors |

Empty groups are dropped. Inside a group, cards go by plausibility, then by name as shown in the room. Whether a group with only one card shows a heading is a design-specification question, not a layout one.

**Name groups in "More".** Before the type groups, "More" gets one group per place word found among its own cards (the word finder from 3.7), titled with the word as written ("Flur", "Kinderzimmer", "Bad", "Keller"). This is the brief's "pre-sorted by name" made visible where no room matched. On grown, 14 of More's 50 cards sit in four such groups.

### 3.7 Room proposal without areas

The word finder takes cards and returns place words. It needs no word list:
1. Candidate words are the one-word and two-word runs in card names, using words of three or more letters, not all digits.
2. A candidate is dropped when all its words are card type names, kind names (English identifiers, for example "door", "temperature") or product words of any device ("hue", "tradfri", "shelly", "netatmo").
3. A candidate's support is the set of cards that contain it as whole words.
4. It is a place word when its support has two or more cards and no single card type has more than two thirds of them. That rejects "Steckdose" (three of four are switches) and "Fenster" (all detectors).
5. A shorter word is dropped when every card it covers is covered by a longer place word containing it. For an English home, "Living Room" survives and "Room" does not.

Without any area, the room proposal is `selfSetup(home, proposal = Accepted)`. `RoomProposalScreen` shows those rooms and their cards. Confirm stores `proposal = Accepted` and skip stores `proposal = Skipped`, in the same file as the changes (section 4). This is an answer, not a change: proposed rooms are then generated on every run like area rooms. A new "Gästezimmer Lampe" next to an existing "Gästezimmer Thermostat" therefore forms a room by itself, and a reset never brings the screen back. Rename, hide and move of proposed rooms are ordinary changes keyed by the proposed `RoomId` (`proposed:<word>`). If areas appear in Home Assistant later, area rooms replace the proposal, and changes keyed by proposed rooms stop applying.

Grown with its areas removed (`run-grown-without-areas.log`) proposes Flur, Kinderzimmer, Schlafzimmer, Bad, Keller, Küche and Wohnzimmer. Keller stays out because it has nothing controllable. More keeps 43 cards. If the finder returns nothing, the screen is not shown and everything goes to "More".

### 3.8 Names on cards

**Name of the card:**
- the device's name;
- except for an own-room slice or a control without a device: the control's name;
- and except when the device name is uncurated and the control has a name that is more than its kind. Then the control's name is used: "Shelly1-AB12CD" becomes "Licht Flur", the name the user gave the switch_as_x light. "0x00158d…" stays as it is, because its control name "Temperature" is only its kind, so the penalty still applies.

**Shown in a room:** the leading or trailing room word is trimmed when something remains: "Küche Spots" becomes "Spots", "Rollladen Wohnzimmer" becomes "Rollladen", and "Küche" stays "Küche". Cards in a name group of "More" are trimmed by that group's word.

**Favourites** show the untrimmed name, because there is no room context.

The glossary says "a leading room name trimmed". German names put the room last ("Fenster Bad", "Heizung Bad"), so this option asks to widen that to "leading or trailing" (section 10).

### 3.9 Favourites and use

**Use.**
- `UseStore` keeps, per `ControlId`, a count decayed with a half-life of 28 days, stored as `(value, at)`.
- Recording a use sets `value = value · 0.5^((now − at)/28 d) + 1`.
- The file is `use.json`, written debounced.
- Self-setup reads a snapshot taken once per process start. Rooms and favourites therefore never reorder under the finger while the app is open.

**Favourites.** The limit is 8, a design token; Home Assistant's own common controls also default to 8. The list is filled in this order:
1. **Pinned** cards, in pin order (or the order of a `Move.Favourites`).
2. **Used**: cards with decayed use of 2 or more, by use. Two uses within a few weeks qualify; one stray tap does not.
3. **Plausible**: round-robin over card types, best first. Each round takes the highest-plausibility card of every card type, ordered by plausibility, so the row is mixed rather than eight lights.

Only visible, controllable cards qualify ("switchable in place"). Unpin on a card that is a favourite only by use or plausibility stores an `Unpin`, which keeps it out of the row.

This is the same rule as Home Assistant's own Home dashboard: "Pinned entities always show. Predictions only fill the free slots." (`common-controls-section-strategy.ts`).

Before any use:
- **tidy**: Living Room Ceiling, Living Room Thermostat, Movie Night, Living Room Blinds, Living Room Speaker, Front Door Lock, Coffee Machine, Robot Vacuum;
- **grown**: Wohnzimmer Lichter, Thermostat WZ, Rollladen Wohnzimmer, Küche, Nuki Smart Lock 3.0 Pro, Abendstimmung, Ventilator Schlafzimmer, Kaffeemaschine.

### 3.10 Card size

The generated size is a per-card-type table owned by the design specification (for example Camera Large, Media Wide, everything else Small). `:layout` only reads it. Resize is a change.

### 3.11 Types (sketch)

All names are glossary terms, except those listed in section 10.

```kotlin
// :ha-client public API (app terms only)
public class Home(public val levels: List<Level>, public val rooms: List<Room>, public val devices: List<Device>, public val controls: List<Control>)
public class Device(public val id: DeviceId, public val name: String, public val room: RoomId?, public val product: Set<String>)
public class Control(
    public val id: ControlId, public val device: DeviceId?, public val room: RoomId?,
    public val cardType: CardType, public val kind: ControlKind, public val capabilities: Capabilities,
    public val name: String?, public val isAuxiliary: Boolean, public val includes: List<ControlId>,
)

// :layout
public data class HomeLayout(val rooms: List<LayoutRoom>, val favourites: List<CardId>)   // LayoutRoom: see section 10
internal fun selfSetup(home: Home, use: Map<ControlId, Double>, created: List<LayoutChange.CreateRoom>, proposal: RoomProposal?): HomeLayout
public fun HomeLayout.with(changes: List<LayoutChange>): HomeLayout
```

## 4. Change model

### 4.1 Stored file

`layout_changes.json`, written by `LayoutChangeStore` through `AtomicFile` (write to a new file, then rename), unless the persistence decision fixes another pattern:

```json
{ "version": 1, "proposal": null,
  "changes": [
    {"type": "move.cards", "room": "living_room", "group": "lights", "cards": ["light.tv_backlight", "light.floor_lamp", "light.living_room_ceiling"]},
    {"type": "hide", "target": {"card": "light.floor_lamp"}},
    {"type": "rename", "target": {"card": "light.tv_backlight"}, "name": "Glow"},
    {"type": "move.cards", "room": "living_room", "group": "others", "cards": ["switch.coffee_machine"]},
    {"type": "resize", "card": "media_player.living_room_tv", "size": "wide"},
    {"type": "pin", "card": "lock.front_door_lock"} ] }
```

These are the six changes the prototype stores for the tidy scenario (`run-tidy.log`, "stored changes"). The prototype writes them with flatter field names (`"type": "move"`, `"group": "family:lights"`). kotlinx.serialization encodes a sealed hierarchy with a `type` discriminator, and `@SerialName` keeps its values stable across refactoring (kotlinlang.org, "Serialize polymorphic classes"). The `version` field allows one later migration.

### 4.2 `LayoutChange`: one subtype per edit verb

| Subtype | Key (one stored change per key) | Applies as |
|---|---|---|
| `Move.Rooms(rooms)` | Home's room order | The room order, with newcomers merged in (4.4) |
| `Move.Groups(room, groups)` | the room's group order | The same, one level down |
| `Move.Cards(room, group, cards)` | (room, group) | These cards, in this order, belong to this group. It claims them from wherever self-setup put them. If the generated group does not exist in that room yet, it is created at its type position |
| `Move.Favourites(cards)` | favourites | Pins these cards in this order |
| `Resize(card, size)` | card | Size |
| `Hide(target)`, `Show(target)` | target's visibility | The latest wins. The target is a card, a group or a room |
| `Rename(target, name)` | target's name | Name |
| `SetIcon(card, icon)` | card's icon | One of our `icon_<name>` keys |
| `SetImage(target, image)` | target's image | A file name in app storage |
| `AddCard(control, room, group)` | control | Creates a card for a control that has none. Adding a control that already has a card moves that card instead, so a card id stays unique |
| `CreateRoom(room, name)` | room | Also an input to self-setup (3.3) |
| `CreateGroup(room, group, name)` | group | An empty created group stays, so it can be filled |
| `Pin(card)`, `Unpin(card)` | card's pin | Unpin also keeps a use-ranked or plausible card out of the favourites |
| `SetBackdrop(room?, image?)` | backdrop of room or Home | A null image means the generated backdrop |
| `SetAccent(accent)` | accent | – |

A card is addressed by its main control's `ControlId`.

`Move` is one subtype, sealed, with four shapes, because "move" applies to rooms, groups, cards and favourites. Storing the resulting order of the one container that was touched keeps recording and applying trivial. It is a snapshot of that container, not of the layout, and it is the one place where untouched card ids are stored.

### 4.3 Recording

`record(changes, new)`:
1. Remove every change with the same key.
2. If `new` is a `Move.Cards`, remove its cards from any other `Move.Cards`, so that a card is claimed at most once.
3. Append `new`.

The list is therefore bounded by the number of things the user has touched, a few hundred entries at most. It is ordered by the last edit, so applying it in order reproduces what the user saw.

### 4.4 Applying

`HomeLayout.with(changes) = changes.fold(generated) { layout, change -> change.applyTo(layout) }`

Every `applyTo` returns the layout unchanged when its target (card, group or room) is not in it. This one rule is the whole reason removed devices vanish: the change is still stored, harmless, and comes back to life if the same control returns.

**Merge order** (`Move.*`, about 12 lines):
1. The result starts with the stored order, filtered to what exists.
2. Every card present now but not stored is inserted right after its nearest predecessor in the current (generated) order that is already in the result, or at the front.

A new device in a group the user has rearranged therefore lands next to the card it is generated next to. In the scenario, a "Living Room Reading Lamp" added in Home Assistant appears after "Ceiling", its generated neighbour, in the user's reordered lights group. The removed "Floor Lamp" vanishes, and its Hide change does nothing.

Room visibility is computed after the fold: a generated room shows when it has a visible controllable card or a Show change. Empty generated groups are dropped after the fold.

### 4.5 Reset

- **Overall:** `changes = []`. The proposal answer is kept, because it is the user's answer about the home, not an edit.
- **Room r:** drop every change that touches r, either in the generated layout or in the current one:
  - `Move.Groups(r)` and `Move.Cards(r, …)`;
  - any `Move.Cards` claiming a card that is generated in r;
  - card changes (Resize, Hide, Show, Rename, SetIcon, SetImage, AddCard) for cards in r;
  - Hide, Show, Rename, SetImage and SetBackdrop of r and of its groups;
  - `CreateGroup(r, …)`.

  Pins, Unpins, `Move.Rooms`, `Move.Favourites` and the accent belong to Home and survive. A created room's own `CreateRoom` survives too: reset makes it automatic, filled by name.

In the scenario, resetting Living Room drops the light order, the rename, the resize and the Coffee Machine move. Coffee Machine returns to Kitchen and Reading Lamp sits in its generated place. Two changes remain: the pin, and the Hide of the removed Floor Lamp. That Hide is orphaned: it belongs to no room any more, so neither layout ties it to Living Room (F9).

### 4.6 When the layout is recomputed

- A new `Home`: a registry event, or a reconnect.
- A changed change list.
- A process start (with a new use snapshot).

State changes never recompute the layout. Cards read `ControlState` by `ControlId`, so a flapping device does not move anything.

## 5. How each rule of the brief is met

| Rule (verbatim) | Mechanism | Evidence |
|---|---|---|
| "The layout is always "generated plus the user's changes". Only changes are stored, so new devices appear in place and removed ones vanish." | `selfSetup(home).with(changes)`. Changes are keyed and total. Merge order anchors newcomers to their generated predecessor | `run-tidy.log`: Reading Lamp lands after Ceiling in a reordered group. Floor Lamp vanishes. Office cards fall back to More when the area is deleted |
| "Rooms come from areas, ordered by floor, then use." | One room per area. Order: level (ground first), then use, then HA's area order | `run-tidy.log`: ground floor, first floor, basement, no floor. With use, Kitchen moves ahead of Living Room |
| "Rooms without controllable devices stay out." | A generated room needs a visible card that is not Sensor, Detector or Camera | Utility Room (tidy), Keller (grown without areas) |
| "Devices without an area are pre-sorted by name; the rest go to "More"." | Name matching against area names, aliases and created rooms, with compounds. The rest go to More, under name groups first | grown: Küche Spots, Küche, Schlafzimmer Rollo, Ventilator Schlafzimmer assigned. More has name groups Flur, Kinderzimmer, Bad, Keller |
| "Without any areas, the app proposes rooms from device names on one confirmable, skippable screen." | Word finder (3.7). One stored answer | `run-grown-without-areas.log`: seven rooms proposed |
| "One device is one card showing its main function." | One card per slice, the highest-plausibility control. Child devices are devices | Every device in both logs. Exception: own-room slices (3.1) |
| "Diagnostic, configuration, hidden and disabled entities stay out." | Disabled never arrive. `ec`/`hb` mean auxiliary, never generated | Audit: 8 slices with only auxiliary controls |
| "Duplicates (a group and its members, a light and the switch behind it) merge." | Group card absorbs same-type members. switch_as_x: same device plus hidden wrapped switch | Küche Spots absorbs four spots. Licht Flur and Weihnachtsbaum show once |
| "Card type follows from domain and capabilities, never from a choice." | Mapping table in `HomeMapping.kt`. No edit verb changes a card type | – |
| "Favourites fill from use, pinned first; before any use, the most plausible candidates." | Pinned, then used (decayed use ≥ 2), then plausible round-robin by type | Both logs, before and after use |
| "The measure: a grown, untidy instance yields a sensible home." | All of the above | Partly met, see F1 |
| Edit mode: "move, resize (small, wide, large), hide, rename, change icon and image, add a card (search over every entity), create a room or group, pin a favourite, choose backdrop and accent, reset to automatic per room and overall." | One `LayoutChange` subtype per verb (4.2), reset (4.5). Add card reaches every control because every entity has a card type | Move, hide, rename, resize, pin, create room and reset run in the prototype. Icon, image, backdrop and accent are plain key/value changes and not run |
| Acceptance 6: "All survive a restart." | One JSON file | – |
| Acceptance 7: "A device created in Home Assistant appears in the right room unprompted." | Registry event, new `Home`, recompute. Placement by area or name | Reading Lamp scenario |

## 6. Cost

- **Code.**
  - The prototype's self-setup is 189 lines of Python code, the change model 68, and the mapping stand-in 65.
  - In Kotlin, with types, sealed classes and serialization annotations, I expect about 450 to 550 lines for `SelfSetup.kt`, `Plausibility.kt` and the word finder, and about 150 to 200 for `LayoutChange.kt` and its store. That makes 600 to 750 in `:layout`, plus about 120 in `HomeMapping.kt` for the mapping rules.
  - Tests: `SelfSetupTest` against the tidy and grown fixtures and grown without areas, plus `LayoutChangeTest` for the scenario above. About 10 behaviours and 250 lines. This is self-setup against real registry data, which the brief names as test-worthy.
- **Moving parts.** One table of about 35 rows, three weights (−5, +2, threshold 4), two use parameters (half-life 28 d, minimum 2), three word-finder parameters (2 cards, two-thirds share, words of 3 or more letters), and one file of changes. No extra Home Assistant command, no word lists in any language except four English marker words, and no fuzzy matching.
- **Runtime.** Pure and deterministic. Measured at 5 ms (tidy) and 17 ms (grown) per run in CPython; Kotlin on a phone will be faster.
- **Dependencies.** kotlinx.serialization only (already in the stack); the JDK's `java.text.Normalizer`.

## 7. How it fails

**F1. "More" is large on the grown instance.**
- Grown has three areas, so 50 of 67 visible cards land in More: 14 in the name groups Flur, Kinderzimmer, Bad and Keller, and 36 in seven type groups.
- That is the brief's own rule ("the rest go to More") applied to a home with three areas. It is the biggest risk for "a grown, untidy instance yields a sensible home".
- The mechanism makes the fix cheap. Creating a room in edit mode pulls in its devices by name with one stored change (`run-grown-created-rooms.log`: four created rooms leave More with 35 cards).
- The design could offer "make this a room" on More's name groups. That needs no new verb, only a `CreateRoom` prefilled with the group's word.
- A jury may still judge 35–50 cards in More as not sensible. The alternative, proposing rooms for More's place words even when some areas exist, goes beyond the brief's wording. I did not take it, but it is one line in this option: run the proposal over the cards in More.

**F2. Typos and other-language names are not matched.**
- "Livng Room Lamp" and "Kidsroom lamp" (grown) stay in More, though a human would place them in Wohnzimmer and Kinderzimmer.
- "Bedrom Ceiling" is placed only because it has an area.
- No fuzzy matching and no lexicon, on purpose: German words may not appear in code, and edit distance on short words places devices wrongly.

**F3. Abbreviations need aliases.** "Thermostat WZ" is placed only because its device has an area. Without areas it lands in More. Area aliases in Home Assistant fix this, but only if the user has set them.

**F4. Cross-integration duplicates are not merged.** "Fernseher" (Chromecast) and "LG webOS TV OLED55C1" are the same television and show as two Media cards. Nothing in the registries links them.

**F5. The uncurated-name rule is narrow and English-only.**
- It catches hex serials, sort prefixes and four English marker words.
- German markers ("ALT", "nicht benutzen") are not caught. "[ALT] Küchenlicht" is excluded only because its device is disabled.
- False positives are possible for a real name containing a six-character hex word with two digits ("Cafe 1a2b3c"), but are unlikely.

**F6. Threshold cliffs.**
- A humidity-only sensor (3) never gets a card unless placed explicitly.
- A garage door (6) gets one that a casual tap could open. That is a design question (hold, like the lock), not a layout one, but it should be decided before the card set is built.
- Alarm panels and sirens are Generic/Other (0) and never generated. That is deliberate ("nothing dangerous behind a casual tap"), and Add card still reaches them.

**F7. The word finder misreads some homes.**
- A real place made mostly of one card type is not found ("Garage" with three lights and one door: three quarters lights).
- A type word whose cards happen to be mixed is found. "Steckdose" passed until the two-thirds rule rejected it. A home with two "Steckdose" switches and one switch_as_x "Steckdose" light would pass.
- The proposal screen is the safeguard where it matters. In More, a wrong group title is mostly harmless ("Steckdose" would group the plugs).

**F8. Room order can shift between process starts.** That is the brief's "then use". It is damped by the decay and by the snapshot per start, and it stops as soon as the user moves a room. It may still surprise someone who expects a fixed row.

**F9. Changes are keyed by entity id.**
- Renaming an entity id in Home Assistant, or a device gaining a control that outranks its main control, orphans the changes for that card. The card falls back to its generated state; nothing breaks.
- Keying device cards by `DeviceId` would survive entity-id renames, but it needs a second key type. I left it out for size.
- Orphaned changes are never pruned. They are tiny and come back to life if the control returns, but they accumulate over years.

**F10. A group in More absorbs nothing.** A home-wide light group without area ("Alle Lichter") shows next to its members in More. Absorbing there would empty More of lights.

**F11. Favourites before use cluster in the first room.** Ties are broken by room order, so tidy's eight are mostly Living Room. The round-robin spreads card types, not rooms. A household's real favourites (say, the kitchen light) arrive only with use.

**F12. Entity areas split devices.** The own-room slice gives the Netatmo station two cards (CO2 in Wohnzimmer, temperature in More). That is a deliberate reading, not the literal "one device is one card".

## 8. Evidence

**Prototype runs** (`python3 -I prototype/selfsetup.py <fixture dir> [flags]`). Each log was produced from the committed fixtures:
- `run-tidy.log` (`--audit --changes`): the generated home, the audit, then the change scenario. The scenario stores six changes, adds use, adds a lamp, removes a lamp and the Office area in Home Assistant, then resets Living Room.
- `run-grown.log` (`--audit`): the generated home and why 51 slices get no card.
- `run-grown-without-areas.log` (`--no-areas`): proposal skipped, then accepted.
- `run-grown-created-rooms.log` (`--create-rooms Bad,Kinderzimmer,Flur,Keller`).

**Defects the prototype found in my own first draft, now fixed:**
- valves lost their kind to the device class `water`;
- a machine-named sensor inherited a clean name from its kind;
- a move into a room without that type group was silently dropped;
- "Kaffee" and "Steckdose" were taken as places.

**Sources** (`sources.txt`, read 2026-11-30, quoted line by line):
- Home Assistant core 2026.11.3: `helpers/entity_registry.py` (display dict, next_name_part), `components/config/entity_registry.py` (disabled entities omitted), `helpers/device_registry.py` (`ChildDeviceEntry`, `async_get_effective_area_id`), `helpers/area_registry.py` and `helpers/floor_registry.py` (fields, `async_reorder`, default sort), `components/switch_as_x/` (hides the wrapped switch, same device), `components/group/light.py` (`entity_id` attribute), `components/usage_prediction/` (section 9), `components/default_config/manifest.json`, `auth/permissions/events.py`.
- Home Assistant frontend `dev` at 9dd88a2 (2026-11-29): `areas-strategy-helper.ts` (group order), `common-controls-section-strategy.ts` (pinned first, predictions fill), `entity_filter.ts` (hidden and entity category), `areas-floor-hierarchy.ts` (registry order), `data/usage_prediction.ts`.
- Home Assistant developer docs: https://contributors.home-assistant.io/core/entities/naming/ (main feature has no name of its own) and https://contributors.home-assistant.io/core/entities/registry/ (child devices, hidden entities, entity categories).
- Kotlin and Android: https://kotlinlang.org/docs/serialization-polymorphism.html, https://developer.android.com/reference/java/text/Normalizer, https://developer.android.com/reference/androidx/core/util/AtomicFile.

## 9. Left out on purpose

**Home Assistant's `usage_prediction/common_control`.**
- What it is: part of `default_config`, loaded on both lab instances. It returns the entities the signed-in user operated most through `call_service` in the last 30 days, per time of day (morning, afternoon, evening, night), with a default limit of 8. Home Assistant's own Home dashboard fills its favourites from it.
- What it would add: favourites that reflect the household's real habits from the first start, about 25 lines in `:ha-client` and 3 in `:layout`.
- Why it is left out:
  - The glossary defines use as counted on the phone.
  - The result shifts with the time of day, which makes the row less predictable for a child.
  - The lab instances have no history, so the path could not be verified here.
- It is the first thing to add if the jury finds the plausible favourites wrong.

**A room-word lexicon.** German words may not appear in code, and a lexicon in string resources would need passing into pure-Kotlin `:layout`. The word finder needs none.

**Fuzzy matching.** Edit distance helps "Livng Room" only when a room "Living Room" exists, and misplaces short words.

**State in the plausibility.** Unavailable devices keep their card and say so. Making generation depend on state would move cards when a device drops off the network.

**A capability weight.** Capabilities never change the relative order of a device's controls on the lab data, so they carry no weight. They set what a card can do.

## 10. Needs from others

**Glossary rows** (add before use, as the glossary requires):
- **Plausibility** (`plausibility`): how likely a control is wanted as a card. Forbidden: score, rank, weight.
- **Target**: what a Hide, Show, Rename or SetImage change is about (a card, group or room).
- `Device.product`: manufacturer and model words; `Model` is banned in names.
- `RoomProposal` (Accepted, Skipped): the stored answer.
- `LayoutRoom`: a room as arranged in the layout. Alternatively, `Room` is reused in `:layout`, which the `:ha-client` owner decides.
- A change to the Name row: trim a leading **or trailing** room name.

**`:ha-client` owner:** the mapping rules in 2.2, including scene includes and the operable Generic kinds.

**Design specification:**
- the default card size per card type;
- the favourite limit (8 here);
- group headings for single-group rooms;
- whether garage and gate covers need hold like locks;
- the "make this a room" affordance on More's name groups.

**Persistence and state decision:** `LayoutChangeStore` and `UseStore` follow whatever store pattern it fixes. This option assumes plain JSON files written atomically.
