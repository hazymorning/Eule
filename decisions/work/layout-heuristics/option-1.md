# Option 1: A fixed rule pipeline over registry relationships, with changes anchored to stable ids

Decision: **Self-setup layout heuristics and the change model**. Proposer 1 of 3. Angle: the conventional, proven approach that mature Android apps and the Android team recommend today. Seed: a deterministic rule pipeline over registry relationships (device → entities, explicit group membership and helper source entities), with a fixed precedence table.
Written 2026-11-30 against Home Assistant 2026.11.3 (the lab version). Evidence: `evidence/layout-heuristics/option-1/` (the prototype `prototype/selfsetup.py`, its runs `run-tidy.log` and `run-grown.log` on the real lab fixtures, and `sources.txt` with every source line relied on).

## In one paragraph

Self-setup is one pure function, `SelfSetup.layout(home, changes, uses, likelyFavourites, roomWords)`, recomputed whenever the structure of the home, the stored changes or the use scores change. It runs in two stages. Stage A sits in `:ha-client`'s one mapping file. It turns registries and state attributes into app terms by a fixed table: which controls exist, which are auxiliary, card type, kind, capabilities, includes and the main control of each device. It follows Home Assistant's own rules wherever Home Assistant has one. An entity whose name is None "is the main feature of its device". Categorised and hidden entities "aren't added to auto-generated dashboards". An entity's area falls back to its device's area, and a child device's to its parent's. Linked devices share an identifier or a connection. Stage B is `:layout`. It builds one card per device, gives each card a room by a fixed order of precedence, merges duplicates through `includes`, leaves out what a household does not use daily, groups and orders cards, and fills favourites. Only user changes are stored: a compacted list of `LayoutChange`s keyed by stable ids (device id, control id, room id). Positions are stored as anchors ("after card X"), never as indices or full orders. A new device therefore lands where generation puts it, a removed one has nothing left to render, and a stored change whose target is gone simply does nothing. Every rule is ordinary deterministic code over real fixtures. It is cheap to test and easy to reason about. Its limit is equally plain: it can only use what the registries say, so a home with few areas and untidy names still ends up with a large "More" room, grouped by the room words found in names.

## 1. Data flow

```
Home Assistant (one WebSocket)
  config/floor_registry/list, config/area_registry/list,              registries, re-read on
  config/device_registry/list, config/entity_registry/list_for_display <- area_/device_/entity_/floor_registry_updated
  subscribe_entities (attributes only where structural)
  usage_prediction/common_control (once per start and return to the foreground; the server caches it for 24 h)
        |
        v
:ha-client  HomeMapping.kt  (stage A, the only place with Home Assistant terms)
        |   Home: levels, rooms, devices, controls (card type, kind, capabilities, isAuxiliary,
        |         includes, sets), Device.mainControl, likelyFavourites
        v
:layout  SelfSetup.layout(home, changes, uses, likelyFavourites, roomWords): HomeLayout   (stage B, pure)
        ^            ^            ^
        |            |            +-- room words: string arrays in values/ and values-de/, read by :app
        |            +-- UseStore: Map<CardId, UseScore>   (snapshot at start and foreground)
        +--------------- LayoutChangeStore: List<LayoutChange>  (layout_changes.json)
        v
:app  screens read HomeLayout; edit mode writes LayoutChange; a tap on a card writes a use
```

- **When it recomputes:** on a structural change of `Home` (a registry list, or a structural attribute such as group members, supported features, colour modes, device class or `restored`), on every stored change, and when the use snapshot is refreshed. Never on an ordinary state change. That keeps cards still while lights switch, and matches the architecture options, which already pass only structure to `:layout` (architecture option 1, §3.4).
- **Why a change in Home Assistant shows up by itself:** registry update events are on Home Assistant's subscribe allowlist for non-admin users (`auth/permissions/events.py` lines 30–50). On an event `:ha-client` re-reads that registry, `Home` changes structurally, and the layout recomputes. A device created in Home Assistant with an area therefore appears in that room with nothing stored (acceptance item 7). Home Assistant's own Home dashboard works the same way: `shouldRegenerate` compares the registry objects and regenerates (`home-overview-view-strategy.ts` lines 129–140).
- **Cost of one run:** the Python prototype needs 2.4–3.3 ms (tidy, 175 states) and 10–17 ms (grown, 329 states) per full run in CPython on this sandbox. Kotlin on ART should be faster, but that is not measured. It runs on `Dispatchers.Default` either way.

### 1.1 What `:ha-client` reads, and from where

Everything comes from commands that a non-admin user may call. The list commands carry no `require_admin`, unlike their create, update and delete siblings in `components/config/*_registry.py`.

| Fact | Source (wire) | Used for |
|---|---|---|
| Floor order | position in `config/floor_registry/list`. Home Assistant keeps the user's order (`async_reorder`, `floor_registry.py` 290–307) and seeded it from `level` when the order was introduced (migration 105–113) | room order |
| Area order, floor, aliases, temperature and humidity sources, picture | `config/area_registry/list` (`area_registry.py` `async_reorder` 441–452) | rooms, room order, room words, room header |
| Device: `id`, `name_by_user`, `name`, `area_id`, `parent_device_id`, `disabled_by`, `entry_type`, `identifiers`, `connections` | `config/device_registry/list` (it lists child devices too) | devices, names, effective area, linked devices |
| Entity: `ei`, `di`, `ai`, `ec`, `hb`, `en`, `pl` | `config/entity_registry/list_for_display`, which already leaves out disabled entities (`entry.disabled_by is None`, `config/entity_registry.py` 69–93; keys in `entity_registry.py` 223–230 and 343–368) | controls, auxiliary, main control |
| `device_class`, `supported_features`, `supported_color_modes`, `unit_of_measurement`, `entity_id` (members of groups, entities of scenes), `restored` | state attributes from `subscribe_entities` | card type, kind, capabilities, includes, sets |
| Likely favourites | `usage_prediction/common_control`, part of `default_config` (manifest lines 20–24) | favourites before any use on the phone |

`config/entity_registry/list` (the full registry) is not needed. That keeps the start-up read at 55 KB instead of 254 KB on the grown instance (fixture sizes).

## 2. Stage A: mapping at the boundary (`haclient/HomeMapping.kt`)

The glossary keeps domain, device class and platform inside `:ha-client`, so the domain table must live there. Everything in this stage is Home Assistant's own meaning restated in app terms. Every choice about arrangement is stage B's.

### 2.1 Which controls exist, and which are auxiliary

| Registry or state | Result | Source |
|---|---|---|
| `disabled_by` set (not in `list_for_display`, no state) | no control | `config/entity_registry.py` line 90 |
| `ec` = config or diagnostic | auxiliary | docs: categorised entities "aren't added to auto-generated dashboards" |
| `hb` (hidden, by user or integration) | auxiliary | docs: hidden entities are "left out of auto-generated dashboards … like the members of a group"; frontend `entity_filter.ts` 98–100 |
| attribute `restored: true` | auxiliary | registered, but no integration provides it (`entity_registry.py` 500–524). These are stale leftovers in grown homes |
| domain not in the card table below | auxiliary | brief: "Reduced … When in doubt, leave it out"; compare the frontend's own `OTHER_DEVICES_FILTERS` |
| device `disabled_by` set | the device and its controls are dropped | glossary §2 |

Auxiliary controls are never generated onto a card, but Add card finds them. That is the glossary's meaning ("a control that self-setup leaves out"). The last two rows widen its list of examples; see §10.

### 2.2 Card type: a fixed table, never a choice

| Domain | Card type | Kind from | Capabilities from |
|---|---|---|---|
| `light` | Light | – | `supported_color_modes`: anything but `onoff` gives brightness; `hs`, `xy`, `rgb`, `rgbw` or `rgbww` give colour; `color_temp` gives colour temperature (`light/const.py` 57–94) |
| `switch`, `input_boolean` | Switch | device class (outlet, switch) | – |
| `climate` | Climate | – | `supported_features` bit 1, target temperature |
| `cover` | Cover | device class (shutter, blind, garage, awning, gate…) | bit 4 position, bit 128 tilt (`cover/const.py` 44–56) |
| `valve` | Cover | kind valve | bit 4 position |
| `media_player` | Media | device class (tv, speaker, receiver) | bit 4 volume |
| `scene`, `script` | Scene | – | – |
| `lock` | Lock | – | – |
| `camera` | Camera | – | – |
| `binary_sensor` with device class door, window, garage_door, opening, motion, occupancy, presence, moisture, smoke, gas, carbon_monoxide, safety | Detector | device class | – |
| other `binary_sensor`, `sensor` | Sensor | device class | unit |
| `fan`, `vacuum`, `humidifier`, `water_heater`, `lawn_mower`, `siren`, `button`, `input_button` | Generic | domain as kind | per domain |
| everything else (`update`, `event`, `automation`, `number`, `select`, `input_*` except boolean and button, `counter`, `timer`, `text`, `date`, `time`, `datetime`, `remote`, `alarm_control_panel`, `person`, `zone`, `sun`, `device_tracker`, `weather`, `todo`, `calendar`, `notify`, `image`, `tts`, `stt`, `conversation`, `assist_satellite`, `ai_task`, `tag`, old-style `group`) | – (auxiliary) | | |

This is the pattern Android's own Device Controls prescribe. A control has a `DeviceTypes` type, and the app should "pick the best template to support user interaction" (developer.android.com/develop/ui/views/device-control). It is also how Home Assistant's own Android app does it: a fixed `domainToHaControl` map (`HaControlsProviderService.kt` 56–78), and inside it the template follows capabilities, for example `ToggleRangeTemplate` only when the light has brightness (`LightControl.kt` 27–52). `weather` feeds Weather and is never a card. `alarm_control_panel` stays out of the beta: it is not in the brief's card list, and arming or disarming is dangerous behind a casual tap. `valve` maps to Cover because its commands (open, close, position) are a cover's. That is a judgement call, recorded here.

### 2.3 Includes (what merges)

- A control whose platform is `group` includes the controls in its `entity_id` attribute (`group/light.py` 148–152; the same holds for every group platform).
- A control whose platform is `switch_as_x` includes the switches on the same device that its integration hid. The wrapper takes the wrapped switch's device and name (`switch_as_x/entity.py` 36–55), and its config flow sets `hidden_by=integration` on the switch (`config_flow.py` 70–73). An exact link exists in the full registry's `options`, but the display list does not carry it. Same device plus hidden switch is enough.
- `Control.sets` (new term, §10) holds what a scene sets: its `entity_id` attribute (`homeassistant/scene.py` 375–382). It is used only to find the scene's room, never for merging. A scene is not a duplicate of its lights.

### 2.4 Devices: child devices, linked devices

- **Child devices** (new in 2026.x) are "a logical part of one physical product, like one outlet of a power strip or one gang of a wall switch", and a child "gets the area of its parent, unless it has its own" (device registry docs; `device_registry.py` `async_get_effective_area_id` 4986–5002). Each child is a `Device`, so a power strip becomes one card per outlet without any heuristic of ours.
- **`via_device_id` is ignored for rooms.** The docs say: "Do not mix this up with via_device_id: that is about connectivity between separate products." A Hue bridge in the cupboard must not pull its bulbs into the cupboard.
- **Linked devices are one device.** Since 2026.x, "a physical device that is set up by two integrations is two devices, one per config entry". Home Assistant defines linked devices as devices that "share at least one connection or identifier" (`config/device_registry.py` `list_linked_devices` 104–147; a child device is never linked). `HomeMapping` computes the same relation locally from the device list, so no per-device command is needed. It merges each linked set into one `Device` whose id is the smallest member id, with the union of the members' controls. This is the duplicate case "the same TV through two integrations", and the registry states it explicitly.
- **Effective area of a control:** the control's own area, else its device's, else the parent's. This is Home Assistant's `async_get_effective_area_id` (`entity_registry.py` 2797–2813). `Control.room` and `Device.room` carry the area exactly as Home Assistant resolves it.

### 2.5 Main control of a device

Among the device's non-auxiliary controls that no other of its controls includes, the first by:

1. **Home Assistant's main-feature rule.** A display entry with a device and no `en` carries the device's name, and the docs reserve that for the main feature: "None, for the entity that is the main feature of its device, like the light of a smart bulb. The entity then takes the name of the device" (contributors.home-assistant.io/core/entities/naming/). `entity_name` is "the entity's own name, without the device name prefix" (`entity_registry.py` 328–335), and the display entry omits `en` when it is empty.
2. Card type rank: Lock, Climate, Cover, Camera, Media, Light, Switch, Generic, Scene, Detector, Sensor. A lock with a door contact is a lock, a thermostat with a window contact is a thermostat, a camera with a floodlight is a camera, and a TV with ambient light is a TV.
3. Kind rank: door, window, garage_door, opening, motion, occupancy, presence, smoke, gas, carbon_monoxide, moisture, temperature, humidity, carbon_dioxide, pm25, then the rest. A climate sensor shows temperature before humidity.
4. Most capabilities.
5. Smallest control id (a total order, so the result is deterministic).

This is `Device.mainControl` exactly as the glossary names it.

## 3. Stage B: self-setup (`:layout`, `SelfSetup.kt`)

### 3.1 Types (public API of `:layout`, explicit API mode)

```kotlin
public object SelfSetup {
    public fun layout(
        home: Home,
        changes: List<LayoutChange>,
        uses: Map<CardId, UseScore>,
        likelyFavourites: List<ControlId>,     // from Home, empty when the server has no history
        roomWords: List<RoomWord>,             // from string resources, see 3.4
    ): HomeLayout
}

public sealed interface CardId {
    @Serializable @SerialName("device") public data class Device(val id: DeviceId) : CardId
    @Serializable @SerialName("control") public data class Control(val id: ControlId) : CardId
}

public data class HomeLayout(
    val rooms: List<RoomLayout>,           // in order, the "More" room last; hidden rooms included for edit mode
    val favourites: List<CardId>,          // pinned first, at most favouriteSlots
    val proposal: List<RoomWord>,          // non-empty only while the room proposal is due
)
public data class RoomLayout(val id: RoomId, val name: String, val groups: List<GroupLayout>,
                             val isHidden: Boolean, val isGeneratedHidden: Boolean)
public data class GroupLayout(val id: GroupId, val name: String?, val cards: List<CardLayout>)   // name null: generated, :app names it
public data class CardLayout(val id: CardId, val mainControl: ControlId, val controls: List<ControlId>,
                             val type: CardType, val kind: ControlKind?, val name: String?,   // null: :app shows the kind's name
                             val fullName: String?, val size: CardSize, val generatedSize: CardSize,
                             val icon: IconName?, val isPinned: Boolean)
public class RoomWord(public val key: String, public val words: List<String>)
public data class UseScore(val value: Double, val at: Instant)
```

- `CardLayout.controls` holds the main control first, then the device's other non-auxiliary controls and everything the card includes. The details sheet shows these, which is how "one device is one card" keeps a plug's power reading and a lock's door contact reachable.
- `RoomId` is a value class over a string, opaque outside `:ha-client` and `:layout`. It takes three forms: the area id (from `:ha-client`), `proposed:<room word key>`, and `created:<UUID>` for rooms made in edit mode. `RoomId.More` is fixed.
- `GroupId` takes two forms: `<room>/<family>` for generated groups and `created:<UUID>` for created ones.

### 3.2 Cards

1. **One card per device**, `CardId.Device(device.id)`, showing `Device.mainControl`. A device without a main control (bridges, hubs, a service whose only media player is hidden) has no card.
2. **A control that Home Assistant placed in a different area from its device gets a card of its own there** (`CardId.Control`). Setting an area on one entity is a deliberate act in Home Assistant, and the effective-area rule honours it too. In the grown home this puts the Netatmo station's CO₂ reading in the Wohnzimmer while the station itself, which has no area, stays in More.
3. **One card per control without a device**: helpers, Home Assistant groups, scenes, scripts and template entities (`CardId.Control`).

### 3.3 Room of a card: a fixed order of precedence

The first rule that yields a room wins:

| # | Rule | Grown-home example |
|---|---|---|
| 1 | A stored `Move` into a room, unless it has lapsed (§4.3) | – |
| 2 | The effective area of the card's main control (§2.4) | "Thermostat WZ" → Wohnzimmer |
| 3 | For a card that includes others (a Home Assistant group, `switch_as_x`): the single effective area of what it includes, else the room word in its name | "Küche Spots" (group, no area, members without area) → Küche |
| 4 | The room of the card that includes this control | the four Hue spots → Küche, where their group already stands |
| 5 | For a scene: the single room that everything it sets ended up in (members in More block it) | "Kino", "Abendstimmung" → Wohnzimmer; "Alles aus" (Wohnzimmer and Schlafzimmer) → More |
| 6 | **Assign**: the one room whose room word appears in the card's name, else in its device's name | "Schlafzimmer Rollo" and "Ventilator Schlafzimmer" → Schlafzimmer; a Sonos One named "Küche" → Küche |
| 7 | The "More" room | "Hue color lamp 2" |

Rule 6 is the brief's "Devices without an area are pre-sorted by name". If two rooms match, nothing is assigned: a wrong room is worse than More.

### 3.4 Room words, and why they come from string resources

A room's **room words** are its name, its Home Assistant `aliases`, and, when the name is one of the known room words, that word's synonyms. So an area named "Wohnzimmer" also answers to "wz" and "living room".

Finding a room word in a name:
- Normalise both sides: casefold, NFKD with combining marks removed, `ae`/`oe`/`ue` → `a`/`o`/`u`, so Küche, Kuche and Kueche agree. Split on everything that is not a letter or digit.
- A room word (one or more tokens) is found if the name contains its tokens in sequence. A word of five or more letters also counts as the start of a compound: "Kellerfenster" → Keller, "Garagen-Tor" → Garage. Words shorter than five letters ("bad", "wc", "wz") must stand alone.

The vocabulary holds about twenty entries in German and English, with their synonyms: living room, kitchen, dining room, bedroom, kids room, bathroom, toilet, hallway, stairs, office, guest room, basement, laundry, attic, garage, garden, patio, balcony, driveway. The brief puts German only in the German string resources, so the words live there. Each entry is a string array, `proposal_room_<key>_words`, in `values/strings.xml` and `values-de/strings.xml`, and the display name is `proposal_room_<key>`. `:app` reads both languages once, through a configuration context per language, because a German server can meet an English phone. It passes the union to `SelfSetup` as `List<RoomWord>`. The "retired" words of §3.6 live there in the same way.

### 3.5 Duplicates merge

After rooms are known: a card that includes others absorbs each included card in the same room (the included card is not generated, and its control joins `CardLayout.controls`). If any included card sits in another room, the including card is left out instead and the members stay. A group such as "Erdgeschoss Licht" across three rooms is a cross-room control, and Home already has the room light. Add card still finds it. Members that Home Assistant hid (`hide_members`, `group/config_flow.py` 386–393) are auxiliary anyway, so their group simply stands. A `switch_as_x` light and its hidden switch never produce two cards. Linked devices were merged in stage A.

What is not merged, because no registry relation states it: the same product through two integrations without a shared identifier or connection, and a relay wired in front of a smart bulb without `switch_as_x`. See §8.

### 3.6 What else self-setup leaves out (recorded per card, so edit mode can explain it)

| Rule | Reason |
|---|---|
| A Sensor card whose kind is not temperature, humidity, carbon dioxide, PM2.5, PM10, VOC or AQI (so not power, energy, voltage, battery, signal, timestamp, duration, enum, monetary, or no class) | "Only what a household uses daily". Energy is out of the beta. These readings stay in the device's details sheet |
| A Sensor card whose control is its area's temperature or humidity source | The room header already shows it (glossary: room temperature). In the tidy home this removes nine "Climate Sensor" cards |
| A name that contains a retired word: "test", "unused", "deprecated", "veraltet", "do not use", "nicht benutzen", "nicht verwenden", or a leading "[alt]", "(alt)", "[old]" or "(old)" | Grown homes keep test plugs and retired devices ("zz_Test Plug", "DO NOT USE - Heizlüfter", "test script alt") |

### 3.7 Rooms that stay out

A room with no actuator card (Light, Switch, Climate, Cover, Media, Scene, Lock, Generic) is generated hidden (`isGeneratedHidden`). "Show" in edit mode brings it back, and it is stored as a `Show` change because it differs from generation. Example: the tidy home's Utility Room, which holds a leak sensor only.

### 3.8 Groups inside a room

Generated groups by family, in the order of Home Assistant's own area strategy (`areas-strategy-helper.ts` 21–29): lights, climate (Climate and the remaining Sensor cards), covers, media, security (Lock, Camera, Detector), scenes, devices (Switch, Generic). `:app` shows titles only when a room has more than one group; that threshold belongs to the design specification.

In "More", cards whose name contains a room word come first, grouped under that word (Bad, Kinderzimmer, Flur, Keller…). Only the rest are grouped by family. Inside such a group the room word is trimmed from the name ("Fenster Bad" → "Fenster").

### 3.9 Order

- **Rooms:** by floor, in Home Assistant's floor order. Rooms without a floor come after all floors, as Home Assistant's own Home dashboard does (`areas-floor-hierarchy.ts` 14–53). Within a floor, by use step = ⌊log₂(1 + room use)⌋ descending, where room use is the sum of the room's card `UseScore`s. Then Home Assistant's area order. Then the stored room `Move`s apply. "More" is always last. Steps mean a room overtakes another only at 1, 3, 7, 15… uses, not after every tap, and the use snapshot only refreshes at start and on return to the foreground. Proposed rooms are ordered by card count.
- **Groups:** families as in 3.8, created groups by anchor.
- **Cards:** by name, with locale collation and digits compared as numbers ("Spot 2" before "Spot 10"), then stored `Move`s. Cards keep their places within a room. Ordering cards by use would move them under the finger, and the brief asks for use ordering only of rooms and favourites.

### 3.10 Names

First that applies: a stored `Rename`; for a device card, `name_by_user`, else `name` (Home Assistant's `computeDeviceName`); for a separate card or a control without a device, the control's own name. Then:
- A name that is a hardware id is not a name. That means a run of six or more hex characters with a digit in it ("0x84fd27fffe6d1a2e", "shellyplus1pm-a8032ab12cd4", "tasmota_5F3A21"). The card shows the main control's own name if it has one, else `name = null`, and `:app` shows the kind's or card type's name ("Licht", "Steckdose"). `name_by_user` is never second-guessed.
- Leading sorting prefixes `x_`, `z_`, `zz_` and `_` are dropped.
- A leading or trailing room word of the card's room is trimmed ("Schlafzimmer Rollo" → "Rollo", "Heizung Bad" → "Heizung"), unless nothing would remain. The glossary says "leading". Trailing is added because German names put the room last as often as first (§10).
- Favourites and search use `fullName`, untrimmed, because there the room is not around the card. Otherwise the tidy home's favourites read "Ceiling · Ceiling · Ceiling".

### 3.11 Sizes

Generated size by card type: Camera Large; Media and Climate Wide; all others Small. The design specification owns these values. `:layout` only holds the table. A `Resize` change wins.

### 3.12 Favourites

At most `favouriteSlots` (8, the default Home Assistant uses for the same purpose; the design specification owns the number), filled in this order:

1. **Pinned cards**, in pin order. As Home Assistant's own favourites put it: "Pinned entities always show. Predictions only fill the free slots" (`common-controls-section-strategy.ts` 89).
2. **By use on the phone:** cards with `UseScore ≥ 2.0`, highest first. A use adds 1; the score halves every 14 days (`value · 2^(−Δdays/14)`). One stray tap never makes a favourite, and habits from last winter fade.
3. **Before enough use: Home Assistant's own usage prediction.** `usage_prediction/common_control` returns the controls this user operated most in the last 30 days at this time of day (morning, afternoon, evening, night), counted from `call_service` events that carry the user's id (`common_control.py` 26–80, 122–140). It is per user, loaded by `default_config`, needs no admin, and is cached server-side for 24 h. The app's own commands count too: Home Assistant merges `target` into the event's `service_data` (`core.py` 2989–2990). Each returned control maps to the card that shows it, which may be a group that absorbed it, and controls without a generated card are dropped.
4. **Before any use at all:** room by room in room order, round robin, each room's best candidate by type (Scene, Light, Cover, Climate, Media, Switch), then by name. Hidden rooms are skipped. On the tidy home: Movie Night · Kitchen Ceiling · Dinner · Hallway Ceiling · Bedside Lamp Left · Bedtime Story · Bathroom Ceiling · Office Ceiling.

An `Unpin` of a card that was not pinned keeps it out of 2 to 4 (see 4.1).

### 3.13 Room proposal (no areas at all)

When `home.rooms` is empty and no `ConfirmProposal` is stored, `HomeLayout.proposal` lists every room word found in the names of at least two cards, most cards first. `RoomProposalScreen` shows it once, and the user can confirm it, unticking rooms, or skip it. Either answer is stored as one `ConfirmProposal(rooms)` change, empty when skipped. Confirmed rooms (`RoomId` `proposed:<key>`) then behave like areas for assigning: a device added later whose name contains "Bad" lands in the proposed Bad room with nothing stored. As soon as Home Assistant has areas, rooms come from the areas again and the proposed rooms stop being generated.

On the grown home with its three areas removed, the proposal is Bad (5), Kinderzimmer (5), Wohnzimmer (5), Flur (4), Schlafzimmer (4), Keller (3), Küche (2). After confirming, 30 of 72 cards are in proposed rooms. The tidy home without areas yields ten rooms holding 37 of 61 cards.

## 4. The change model

### 4.1 `LayoutChange`: one subtype per edit verb, keyed by stable ids

`@Serializable sealed interface LayoutChange`. Every subtype has an explicit `@SerialName`, so renaming a class never orphans a stored file. Every change carries `madeAt: Instant`.

| Subtype | Fields | Key (one stored change per key) | Applied as |
|---|---|---|---|
| `Move` (card) | `card: CardId`, `room: RoomId`, `group: GroupId?`, `after: CardId?`, `generatedRoom: RoomId?` | (move, card) | taken out of its generated place and put after `after` in that room and group (first if null). Lapses if `generatedRoom` is set and generation now puts the card elsewhere |
| `Move` (room, group) | `room: RoomId` or `group: GroupId`, `after` | (move, target) | room or group after its anchor |
| `Resize` | `card`, `size` | (resize, card) | size. Recorded only if it differs from `generatedSize`; resizing back deletes it |
| `Hide`, `Show` | `target: CardId \| GroupId \| RoomId` | (visibility, target) | `Show` deletes a `Hide`. It is stored only for a generated-hidden room |
| `Rename` | `target`, `name` | (rename, target) | name |
| `SetIcon` | `card`, `icon: IconName` | (icon, card) | icon |
| `SetImage`, `SetBackdrop` | `target: RoomId \| Home`, image file or backdrop choice | (image or backdrop, target) | for the palette and backdrop decision |
| `SetAccent` | `accent` | (accent) | app-wide |
| `AddCard` | `control: ControlId`, `room`, `group?`, `after?` | (add, control, room) | a `CardId.Control` card in that room, auxiliary controls included. It vanishes with its control |
| `CreateRoom` | `room: RoomId` (`created:<UUID>`), `name`, `after: RoomId?` | (create, room) | an empty room after its anchor |
| `CreateGroup` | `group: GroupId`, `room`, `name`, `after: GroupId?` | (create, group) | an empty group |
| `Pin`, `Unpin` | `card`, `after: CardId?` (pin only) | (pin, card) | pinned order by anchor. `Unpin` of a pinned card deletes the `Pin`; `Unpin` of an automatic favourite is stored and keeps it out |
| `ConfirmProposal` | `rooms: Set<String>` (room word keys) | (proposal) | §3.13 |

### 4.2 Recording

`LayoutChangeStore.add(change)` removes the stored change with the same key and appends the new one, so the list stays a compacted log of at most one entry per key, in the order the user acted. Edit mode cancels what equals generation (resizing back to the generated size, showing a card that generation shows, unpinning what was only pinned) by deleting the key instead of storing a change. In the prototype, seven edits (two moves of the same card, rename, resize, pin, create room, move from More) leave seven entries of about 970 bytes of JSON. The second move of the same card replaced the first.

### 4.3 Applying, inside `SelfSetup.layout`

The generated layout is built first (§3), then the changes are applied in stored order. Each change looks up its target by id. **A missing target makes the change do nothing**, and it stays stored. That single rule is what lets new devices appear and removed ones vanish:

- **A new device** is in the generated layout at its generated place: its area's room, its family's group, its name's position. It needs nothing stored, and the anchored moves of other cards still hold. Prototype: "new device appears in Wohnzimmer without a stored change; stored order of the other cards is unchanged".
- **A removed device** is not generated, so nothing renders it. Its own changes do nothing. A card that was anchored after it falls back to its generated position. Prototype: "removed device vanishes; its changes lie inert".
- **Home Assistant stays the source of truth for rooms.** A `Move` into another room records the room generation had given (`generatedRoom`). If the user later gives the device an area in Home Assistant, generation moves, the `Move` lapses, and the card goes to its new area. Prototype: "device given an area in Home Assistant leaves the app's room for its area". Names behave differently. A `Rename` never lapses, as `name_by_user` never lapses in Home Assistant when the integration renames a device.

### 4.4 Why anchors and stable ids, not indices or full orders

- An index ("third card") silently points at a different card when one is added before it. A stored full order per room freezes the whole room on the first move, and then still needs a rule for where new cards go. An anchor stores exactly what the user did ("put A after B"). Everything the user did not touch keeps following generation, which is the brief's "only changes are stored".
- Ids are registry ids where they exist. `DeviceId` is Home Assistant's random device id: it survives renaming the entity id, and a re-paired device gets a new one, so stale changes never attach to a different device. `ControlId` is used only for cards without a device. Whether it wraps the entity id or the registry id is glossary open point 2. If it is the entity id, deleting a scene "Kino" and creating a new one with the same entity id gives the old changes to the new scene.
- This is the same structure Home Assistant uses for its own user edits: the registry keeps the integration's `original_name` and the user's `name`, and a null user value means "automatic". Its Home dashboard stores only `favorite_entities` and a few options and regenerates the rest on every registry change (`home-overview-view-strategy.ts` 60–68, 129–140).

### 4.5 Reset

- **Per room:** deletes every change whose target is the room, a group in it, or a card that the current layout shows in it, plus every `Move` and `AddCard` into it. The room shows its generated layout again. Prototype: "reset of the room restores its generated order".
- **Overall:** deletes all changes, including backdrops and accent, and deletes the backdrop image files those changes referenced.

### 4.6 Orphaned changes

On each complete registry read while connected, a change is dropped if its target has been missing and it is more than 30 days old. Re-paired devices get new ids, so orphans almost never come back to life, and the file stays small. The cost: a device disabled in Home Assistant for more than 30 days loses its app changes and returns in generated form.

### 4.7 Uses

`UseStore` holds `Map<CardId, UseScore>` in `uses.json`. Each tap that sends a command updates one entry. The architecture options assumed `Map<ControlId, Int>`. Keying by card means a group card's uses do not split across its members, and the decayed score replaces the plain count (§10).

### 4.8 Storage

Storage is exactly as the architecture decision lays out persistence: `LayoutChangeStore` holds one `List<LayoutChange>` in `layout_changes.json` through DataStore with a kotlinx.serialization serializer, decoded entry by entry so one unreadable entry cannot lose the rest. DataStore "is ideal for small datasets", and the documentation requires one instance per file and an immutable type (developer.android.com/topic/libraries/architecture/datastore). A heavy user's changes are a few hundred entries of about 140 bytes each.

## 5. The precedence table, in one place

| Question | First that applies wins |
|---|---|
| Does a control exist? | device disabled → no; entity disabled → no; else yes |
| Is it auxiliary? | entity category → hidden → restored → domain outside the card table → no |
| Card type | domain table (§2.2), binary sensor device class decides Detector or Sensor |
| Which devices are one | linked (shared identifier or connection) → one; child devices → separate |
| Main control | named after the device → type rank → kind rank → most capabilities → smallest id |
| Card | per device; plus controls in another area than their device; plus controls without a device |
| Room | lapse-checked `Move` → own area → device area → parent area → common area of what it includes → room of its including card → common room of what it sets → one room word in its name → More |
| Merge | including card absorbs included cards in its room; including card spanning rooms is left out |
| Left out | room header source; sensor kind not listed; retired name; room without actuator (hidden, can be shown) |
| Order of rooms | room `Move` → floor order → use step → area order → More last |
| Order of cards | card `Move` → family group → name (collated, numeric) |
| Name | `Rename` → user's device name → device name (hardware id → own name → kind) → without sorting prefix → trimmed of room word |
| Size | `Resize` → type default |
| Favourites | pinned (anchor order) → `UseScore ≥ 2` → server prediction → round robin by type and room; minus `Unpin`; at most 8 |

## 6. How it meets each quoted rule

| Rule (brief, verbatim) | How |
|---|---|
| "The layout is always "generated plus the user's changes". Only changes are stored, so new devices appear in place and removed ones vanish." | `SelfSetup.layout` is a pure function of `Home` and the stored changes. The store holds only `LayoutChange`s keyed by stable ids and positioned by anchors (§4). The prototype shows both halves on real fixtures (§9.1) |
| "Rooms come from areas, ordered by floor, then use." | One room per area. Order is Home Assistant's floor order (the one its own Home dashboard shows, user-settable since floors could be reordered), then use steps, then Home Assistant's area order (§3.9) |
| "Rooms without controllable devices stay out." | Generated hidden when no actuator card is in them; edit mode can show them (§3.7) |
| "Devices without an area are pre-sorted by name; the rest go to "More"." | Precedence row 6, room words from area names, aliases and synonyms. The rest go to `RoomId.More`, grouped by the room words still found in their names (§3.3, §3.8) |
| "Without any areas, the app proposes rooms from device names on one confirmable, skippable screen." | `HomeLayout.proposal` and one `ConfirmProposal` change (§3.13) |
| "One device is one card showing its main function." | One card per `Device` with `Device.mainControl` by Home Assistant's main-feature rule. Child devices (Home Assistant's own split) and controls placed in another area in Home Assistant are the only further cards (§3.2) |
| "Diagnostic, configuration, hidden and disabled entities stay out." | Auxiliary from `ec` and `hb`; disabled entities are not even listed by `list_for_display` (§2.1) |
| "Duplicates (a group and its members, a light and the switch behind it) merge." | `includes` from group members and `switch_as_x`, merged per room; linked devices merged in stage A (§2.3, §2.4, §3.5) |
| "Card type follows from domain and capabilities, never from a choice." | Fixed table in `HomeMapping.kt`; no `LayoutChange` can set a card type (§2.2) |
| "Favourites fill from use, pinned first; before any use, the most plausible candidates." | Pinned → use score → Home Assistant's per-user prediction → round robin (§3.12) |
| "The measure: a grown, untidy instance yields a sensible home." | See §9.1 and the honest limit in §8: the rooms are right, junk is gone, and More is large but grouped |
| Edit mode: "move, resize (small, wide, large), hide, rename, change icon and image, add a card (search over every entity), create a room or group, pin a favourite, choose backdrop and accent, reset to automatic per room and overall." | One subtype each (§4.1); add card includes auxiliary controls; reset per room and overall (§4.5) |
| Acceptance 6: "All survive a restart." / 7: "A device created in Home Assistant appears in the right room unprompted." | Changes in DataStore. Registry event → re-read → recompute, with the effective area deciding the room (§1) |

## 7. Cost

- **Code** (estimates from the 720-line prototype, which also holds output and scenario code):
  - `:ha-client` mapping additions: about 250 lines (domain table, capabilities, includes, linked devices, main control).
  - `:layout`: about 900 to 1,000 lines. That covers the pipeline (about 450), applying changes (about 250), `LayoutChange` types (about 120), names (about 60) and the room-word logic (about 60).
  - `:app`: about 40 lines to read room words from two locales; string arrays for about 20 room-word entries in two languages.
  - Tests (the brief allows "self-setup against real registry data"): one `SelfSetupTest` over the tidy and grown fixtures plus the change scenarios of §9.1, about 300 lines.
- **Complexity:** low and local. No state besides the two stores, no learning, no network beyond one prediction call. Every rule is a row in §5 and can be tested on its own with a fixture. The one non-obvious mechanism is anchor application (§4.3).
- **Runtime:** one pass over the home, at most a few milliseconds, only on structural changes. No effect on frame time.
- **Maintenance:** the domain table must follow Home Assistant's new domains (about one a year). An unknown domain falls out as auxiliary, which is the safe side.
- **Dependencies:** none new (kotlinx.serialization and DataStore come from the architecture decision).

## 8. How it fails, and its weaknesses

1. **"More" is large when areas are few.** On the grown home (3 areas, 78 devices without one), 56 of 73 cards land in More, even after assigning by name. They are grouped (Bad 5, Kinderzimmer 5, Flur 4, Keller 3, then families), but More is still the biggest room by far. Names like "Hue color lamp 2", "Sonos Arc" or "TRADFRI bulb E27 WS opal 980lm" carry no room at all, and no registry relation can place them. This option reads the brief literally: no proposal while areas exist. The same proposal code could run whenever More holds room-word groups of two or more cards, at no extra cost. That is a reading of the brief for the lead to take, not something this option does silently.
2. **Room words are a fixed German and English vocabulary.** Names in other languages are assigned only through area names and aliases. Finding a word as the start of a compound can be wrong ("Officejet" → office). Two matching rooms mean no assignment.
3. **Duplicates without a registry relation stay duplicates.** In the grown home, "Fernseher" (Cast) and "LG webOS TV" (webOS) are the same television but share no connection in the fixture, so More shows two TV cards. A relay in front of a bulb without `switch_as_x` is two cards. This option deliberately does not merge by name similarity.
4. **The main control depends on integrations following Home Assistant's naming rules.** Old integrations that name every entity fall back to the type rank, which is reasonable but can be wrong (a fan with a light is shown as a light).
5. **Leaving things out can hide what a user wants:** a power meter they read daily, a test plug that is really in use. All of it stays reachable through Add card, and each card left out records its reason, so edit mode can show "left out because…" if the design specification wants that.
6. **Names stay imperfect.** Trimming yields "Temp" from "Balkon Temp" and "Lamp" from "Kidsroom lamp". Hardware ids become the kind's name, so several "Licht" cards can share a group. Nothing invents better names than the registries hold.
7. **The registry layout ignores state.** Unavailable devices keep their cards (the grown home has 13 unavailable entities, for example "Hue color lamp 3" and "Reolink E1 Zoom"). Only `restored` leftovers are dropped. That keeps cards from jumping when a device drops off the network, at the price of dead devices until the user hides them. During a Home Assistant restart, an entity of a slow integration can be `restored` for a few seconds, and its card then appears late.
8. **Favourites before use are a guess.** Home Assistant's prediction was empty on both fresh lab instances (live probe, `sources.txt`). On a real home it reflects only the last 30 days of the user's own commands, cached for 24 h. The round robin is an explicit, arbitrary but stable fallback.
9. **Anchors degrade, they do not break.** If a card's anchor vanishes, the card returns to its generated position. A chain of moves whose anchors vanish unravels to generation. Lapsing moves (§4.3) can surprise a user who set a room in the app and later another one in Home Assistant, but the Home Assistant change is the more recent and deliberate one.
10. **Changes to proposed rooms are lost when areas appear.** Proposed rooms stop being generated once Home Assistant has areas. Renames and backdrops of proposed rooms then do nothing and are dropped after 30 days.
11. **Room use steps still reorder rooms sometimes.** It happens at 1, 3, 7, 15… uses, and only at start or on return to the foreground.

## 9. Evidence

### 9.1 Prototype on the real lab fixtures

`prototype/selfsetup.py` (Python standard library) implements stages A and B and the change model as described above, against the fixtures exported from both lab instances (`evidence/ha-lab/fixtures/<instance>/`, files named after their commands, Home Assistant 2026.11.3). It runs without Gradle: `python3 -I selfsetup.py <fixture dir> --scenarios`. Full output: `run-tidy.log`, `run-grown.log`.

**Tidy** (175 states, 60 devices, 10 areas on 3 floors): ten rooms in floor order (Ground Floor, then First Floor, then Garden without a floor). The Utility Room is generated hidden because it holds only a leak sensor. Living Room has 11 cards: lights Ceiling, Floor Lamp, TV Backlight; Thermostat; Blinds; Speaker, TV; Patio Door, Window; Movie Night, Relax. More has 3 cards: two scenes that span rooms and the guest-mode switch. 76 categorised and 11 off-table controls stay out.

**Grown** (329 states, 88 devices, 3 areas, no floors):
```
Room Wohnzimmer 8 cards
  lights: Lichter (Light)                       <- "Wohnzimmer Lichter" group; its three hidden members merged
  climate: CO2 (Sensor), Thermostat (Climate)   <- CO2: Netatmo entity placed in this area in Home Assistant
  covers: Rollladen (Cover)
  security: Fenster WZ links, Fenster WZ rechts (Detector)
  scenes: Abendstimmung, Kino (Scene)           <- everything they set is in this room
Room Küche 3 cards
  lights: Spots (Light)                         <- "Küche Spots": group without area, assigned by name, 4 spots merged
  media: Küche (Media)                          <- Sonos named "Küche", assigned by name
  devices: Dunstabzug (Switch)                  <- child device of a Shelly 2PM, own area
Room Schlafzimmer 6 cards
  lights: Bedrom Ceiling, Hue white lamp 1; climate: Klimaanlage, Temp; covers: Rollo; devices: Ventilator
Room More 56 cards
  Bad: Fenster, Heizung, Spot Bad 1, Spot Bad 2, Temperatur
  Flur: Licht, Nachtlicht, PIR, Rauchmelder      <- "Licht" is the switch_as_x light "Licht Flur"; its switch is gone
  Kinderzimmer: Deckenleuchte …, Fenster, Lamp, Temperatur & Luftfeuchte, TRV
  Keller: Kellerfenster, Thermometer, Wassermelder
  … Arbeitszimmer, Balkon, Einfahrt, Garage, Terrasse, Treppenhaus (one each), then lights, climate,
  covers, media, security, scenes, devices for the 24 cards without a room word
Left out: "zz_Test Plug", "DO NOT USE - Heizlüfter", "test script alt" (retired names); power, energy, battery,
  enum, monetary and classless sensors; the 4 spots merged into "Küche Spots"; 14 devices without a control
  (bridges, remotes, the doorbell's event, weather services, the FRITZ!Box, a hidden Spotify, and the three
  lamps that "Wohnzimmer Lichter" hides as its members)
```

Change scenarios, all passing on both instances (`ok` lines in the logs):
- A moved card is first in its group, and a second move of the same card replaced the first.
- A moved card follows its anchor. Rename, resize and pin apply. A card moved from More into a created room stays there.
- A new device appears in Wohnzimmer without a stored change, and the stored order of the other cards is unchanged.
- A removed device vanishes, and its changes lie inert.
- A device given an area in Home Assistant leaves the app's room for its area.
- Reset of the room restores its generated order.
- Without areas, rooms are proposed (grown: 7, tidy: 10), and confirming places 30 of 72 and 37 of 61 cards in them.
- Generation is deterministic: same input, same output, 2.4–3.3 ms (tidy) and 10–17 ms (grown) per run in CPython.
- It does not depend on registry ids: two exports of each home, rebuilt from nothing and so with different device and entity ids, give identical layouts.

**Not exercised by the fixtures:** neither lab home has linked devices (no two devices share an identifier or connection), so §2.4's merge of linked devices is untested here. The prototype only approximates it, dropping the later device's card instead of merging its controls.

**Live probe:** `usage_prediction/common_control` answers `{"entities": []}` on both fresh instances, so acceptance runs will see the round-robin fallback (§3.12 step 4).

### 9.2 Sources read (exact lines in `sources.txt`)

- Home Assistant core, tag 2026.11.3 (identical to the lab image): `helpers/entity_registry.py` (display entry, `entity_name`, restored states, effective area), `helpers/device_registry.py` (effective area of child devices), `components/config/entity_registry.py`, `components/config/device_registry.py` (`list_for_display`, `list_linked_devices`), `helpers/floor_registry.py` and `helpers/area_registry.py` (order, reorder, the level-sorted migration), `components/usage_prediction/`, `components/default_config/manifest.json`, `core.py` (target merged into `service_data`), `auth/permissions/events.py`, `components/switch_as_x/`, `components/group/`, `components/homeassistant/scene.py`, `components/light/const.py`, `components/cover/const.py`. https://github.com/home-assistant/core/tree/2026.11.3
- Home Assistant developer docs: https://contributors.home-assistant.io/core/entities/naming/ (main feature), …/core/entities/entity-class/, …/core/entities/registry/ (categories and hidden "left out of auto-generated dashboards"), …/core/integrations/device-registry/ (child devices, via device, one device per config entry).
- Home Assistant frontend, dev at 9dd88a24: `src/common/areas/areas-floor-hierarchy.ts`, `strategies/home/home-overview-view-strategy.ts`, `strategies/usage_prediction/common-controls-section-strategy.ts`, `strategies/areas/helpers/areas-strategy-helper.ts`, `strategies/home/helpers/other-devices-filters.ts`, `src/common/entity/entity_filter.ts`, `compute_device_name.ts`. https://github.com/home-assistant/frontend
- Home Assistant Android app, main at 1c209fd3: `controls/HaControlsProviderService.kt`, `controls/LightControl.kt`. https://github.com/home-assistant/android
- Android: https://developer.android.com/develop/ui/views/device-control (device types, "pick the best template"); https://developer.android.com/topic/architecture/domain-layer (reusable pure logic, main-safe); https://developer.android.com/topic/architecture/data-layer (single source of truth); https://developer.android.com/topic/architecture/ui-layer/state-production (`combine`); https://developer.android.com/topic/libraries/architecture/datastore (small datasets, one instance per file, immutable type).

## 10. Glossary additions and open points

If this option is chosen, the glossary owner adds or changes these rows first:

- **Card id** (`CardId`: `Device`, `Control`): the stable id a card and its changes are keyed by. A device card uses its device's id; a card for a control without a device, or for a control placed apart from its device, uses the control's id.
- **Sets** (`Control.sets`): the controls a scene puts into a saved state. Used only to place a scene that has no area; never a reason to merge.
- **Room word** (`RoomWord`): a word or phrase that names a room ("Bad", "living room"), from the string resources, used to assign devices and to propose rooms.
- **Use score** (`UseScore`): a card's uses, each worth half as much after 14 days. This replaces `useCount`.
- **Likely favourites** (`Home.likelyFavourites`): the controls the server predicts this user operates at this time of day. They are used only before there is enough use on the phone.
- **Confirm proposal** (`LayoutChange.ConfirmProposal`): the stored answer to the room proposal, empty when skipped.
- **`…Layout` suffix** (`RoomLayout`, `GroupLayout`, `CardLayout`): a room, group or card as self-setup and changes arrange it, alongside `HomeLayout`. The plain names stay free (`Card` would clash with the Material composable).
- **Changed rows.** "Level": rooms are ordered by Home Assistant's floor order, which Home Assistant seeded from `level` and lets the user change, rather than by `level` itself. "Auxiliary control": also restored entities and domains outside the card table. "Name": a leading *or trailing* room name is trimmed.

Open points:
1. **Proposal while areas exist** (§8.1): the lead's reading of the brief, not this option's.
2. **`ControlId` contents** (glossary open point 2): this option needs only that it be stable for controls without a device. A registry id is safer for scenes and helpers.
3. **Values the design specification owns:** favourite slots (8), generated sizes, when group titles show.
