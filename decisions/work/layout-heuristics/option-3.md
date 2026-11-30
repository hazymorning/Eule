# Layout heuristics, option 3: Home Assistant's own rules, carried through to one card per device, with order-keeping changes

Decision: "Self-setup layout heuristics and the change model". Proposer 3 of 3, angle 3 (the best result for the user against the brief's principles and quality bar, even at higher complexity). Seed: Home Assistant's own automatic generation in its frontend (`home`, `areas` and `original-states` strategies). Written 2026-11-30.

## Summary

Self-setup reproduces what Home Assistant's current `home` strategy does: rooms from areas by floor, the same exclusions, the same favourites model, and the same area-card temperature rule. It adds only what the brief needs beyond that:

- One card per device, with Home Assistant's own "main feature" marker picking the main control.
- Duplicates merged through group members and switch_as_x.
- Area-less devices assigned by name, with a German and English room-word list, compounds and typos.
- A room proposal when areas are absent or barely used.
- A "left out" state for probable noise, which edit mode shows and Show brings back.
- Favourites ranked by on-phone use, seeded from Home Assistant's own `usage_prediction/common_control` before any use.
- Rooms ordered by use, re-ranked only at app start and with hysteresis.

Changes are a compacted list of typed `LayoutChange` records keyed by stable ids, mostly the `DeviceId`. Each container keeps the order the user last saw, and a newcomer is inserted right after its generated predecessor. So new devices appear in place, removed ones vanish and their changes go dormant, and a reset drops exactly the changes scoped to a room.

A Python prototype ran on both instances:

- **Tidy:** 9 rooms in level order, plus More with two home-wide scene cards. The sensor-only Utility Room stays out. Each climate sensor is folded into its room temperature.
- **Grown:** the prototype proposes Flur, Bad and Kinderzimmer from device names. The light group "Küche Spots" absorbs its four area-less spots and lands in Küche. Test and "do not use" devices are left out. New devices after the proposal land in the right room.

The cost is roughly 1,600 lines of Kotlin in `:layout` and about 15 fixture tests, plus a de/en word list that needs care. The biggest weaknesses: "More" still shows 27 cards on grown even after the proposal, and the proposal trigger goes beyond the brief's literal "without any areas".

## 1. The seed: what Home Assistant does today, and what this option keeps

Read at frontend commit `9dd88a2` and core commit `ffecf98` (both dev, 29/30 November 2026). Exact lines are in `evidence/layout-heuristics/option-3/sources.txt`.

| Home Assistant rule (source) | Here |
|---|---|
| Rooms come from `getAreasFloorHierarchy(floors, areas)`: floors in registry order, areas in registry order inside each floor, floorless areas last (`common/areas/areas-floor-hierarchy.ts`, used by `home-overview-view-strategy.ts:158`) | Kept, with one change to floor order (2.3, S10) |
| A child device without an area inherits its parent's area (`get_device_context.ts`, core `async_get_effective_area_id`); an entity's own `area_id` wins over its device's | Kept |
| Shown only when `entity_category` is none and not hidden (`entity_filter.ts:98,129`); domains in `HIDE_DOMAIN` and platforms in `HIDE_PLATFORM` / `hidden_platform` never shown (`generate-lovelace-config.ts:32-49`, `other-devices-filters.ts`); disabled entities absent from `list_for_display` (core `config/entity_registry.py:103,115`) | Kept, plus a few domains the brief leaves out (S1) |
| Area-less entities appear only on the "other devices" page, only if they belong to a device (`home-other-devices-view-strategy.ts`); device-less, area-less entities never appear | Kept as the rule for device-less controls; the "other devices" page becomes the "More" room, after name assignment |
| Area view: lights, climate, security, media, then scenes, then everything else grouped by device (`home-area-view-strategy.ts:94-462`); the `areas` strategy groups lights, climate, covers, media, security, actions, others (`areas-strategy-helper.ts:21`) | Kept as generated groups (S11), but per device, not per entity |
| Favourites = pinned entities first, then `usage_prediction/common_control` fills the free slots; limit `max(8, pinned)`; a camera takes two slots; hidden and excluded entities skipped (`common-controls-section-strategy.ts`, `favorite-cards.ts`) | Kept as the structure; on-phone use added on top (2.4) |
| `usage_prediction/common_control`: per user, the `call_service` events of the last 30 days, first call per context, counted per entity in morning (6–12), afternoon (12–18), evening (18–22), night; cached 24 h (core `usage_prediction/common_control.py`, `__init__.py`) | Used as the "before any use" source (2.4) |
| Weather: the first weather entity with no category, by sorted entity_id (`home-overview-view-strategy.ts:386-400`) | Kept |
| Area temperature: `temperature_entity_id`, else the mean of same-unit temperature sensors in the area, plus the climate temperature of devices without such a sensor (`hui-area-card.ts:455-530`) | Kept for the room temperature |
| Stored only as deviations: per container a `hidden` list and an `order` list; `orderCompare` puts unknown ids at the end; the editor deletes values equal to the default (`areas-strategy-helper.ts:313-327`, `compare.ts:64`, `hui-areas-dashboard-strategy-editor.ts:205-232`) | Kept as the idea; changed so newcomers land in place, not at the end (2.5) |
| Duplicates: old-style groups swallow their members (`split_by_groups.ts`); the group helper's `hide_members` and switch_as_x set `hidden_by: integration` on members or the wrapped switch (core `group/config_flow.py:380-425`, `switch_as_x/config_flow.py:74`) | Kept; extended to visible members (S4) |
| An entity with `name: None` "is the main feature of its device" (developer docs, entity class); in `list_for_display` that is an entry with a device and no `en` (core `entity_registry.py:329-368`) | Used to pick the main control (S3) |

What Home Assistant does not do, and the brief needs:
- one card per device;
- merging visible group members;
- placing area-less devices by name;
- proposing rooms;
- leaving out obvious noise (test plugs, metering-only devices, a second copy of the room temperature);
- favourites before any recorded use;
- keeping newcomers in place inside a user-ordered container.

## 2. Mechanism

### 2.1 Data flow

```
Home Assistant ──WebSocket──► :ha-client
  config/area_registry/list, floor_registry/list, device_registry/list, entity_registry/list_for_display,
  subscribe_entities (states, attributes), get_config (language, components),
  usage_prediction/common_control {limit: 24}   (only if "usage_prediction" is in components)
        │  registries refetched on *_registry_updated, debounced 500 ms like the frontend
        ▼
  HomeMapping.kt  →  Home (app terms only: Level, Room, Device, Control, CardType, ControlKind,
                            Capabilities, includes, isAuxiliary, isMainFeature)
        ▼
:layout  SelfSetup.generate(home, createdRooms, use, prediction, now)  →  GeneratedLayout   (pure, deterministic)
         RoomProposal.of(home, generated)                              →  RoomProposal?     (pure)
         GeneratedLayout.with(changes)                                 →  HomeLayout        (pure)
        ▲                                    ▲
:app     LayoutChangeStore (layout_changes.json)   UseStore (use.json)   HomeStore (last known state)
```

Regeneration runs on `Dispatchers.Default` whenever the `Home` changes structurally. That means a registry event, an entity added or removed in `subscribe_entities`, or a change in a group's or scene's `entity_id` attribute. It never runs on a plain state change: the layout depends on registries and static attributes only, never on whether something is on, off or unavailable. A card therefore never moves or disappears because a bulb dropped off the network. On a cold start the same functions run on the last known `Home` from `HomeStore`, so the first frame needs no network. In the prototype a full run takes 7 ms (tidy) and 28–47 ms (grown) in CPython, JSON parsing included.

### 2.2 What `:layout` needs from `:ha-client`

Everything else stays behind the boundary (glossary section 2). New fields are marked **new**.

- `Level(id, name, number, createdAt)` from floors, in registry order. **new**: `createdAt`, used to tell a deliberate floor order from creation order.
- `Room(id, name, level, words, temperatureSource, humiditySource)` from areas, in registry order. `words` holds the aliases (**new**). I propose that `:ha-client` maps every area to a Room and `:layout` decides which rooms show. The glossary's mapping column currently filters there; see section 8.
- `Device(id, name, isUserNamed, room, parent, model, manufacturer, isService)`. `room` is the effective area. `name` is `name_by_user ?: name`. **new**: `isUserNamed`, `model`, `manufacturer` and `isService` (`entry_type: service`).
- `Control(id, device, room, cardType, kind, capabilities, includes, isAuxiliary, isMainFeature, name, isUserNamed)`:
  - `room` is the entity's own `area_id`.
  - `includes` comes from a group's or scene's `entity_id` attribute.
  - `isAuxiliary` is true for an entity category, `hidden_by`, a domain or platform self-setup never shows (S1), or an old-style `group.*`.
  - **new**: `isMainFeature` (a device and no `en`) and `isUserNamed` (the registry `name` is set).
- `weatherCandidates: List<ControlId>` in Home Assistant's order (sorted entity_id), so that `:layout` never parses entity ids.
- `prediction: List<ControlId>` from `usage_prediction/common_control`, empty if the integration is not loaded.

### 2.3 Self-setup, stage by stage

Each stage is one small function in `:layout`. Parameters are named in 2.7.

**S1 Eligibility.** A control can stand on a generated card only if it is not auxiliary.

Auxiliary means:
- `entity_category` config or diagnostic, or any `hidden_by` (Home Assistant's rule);
- a domain in the frontend's `HIDE_DOMAIN` plus `ASSIST_ENTITIES`, or a platform in `HIDE_PLATFORM` / `hidden_platform`;
- domains the brief leaves out: `update`, `person`, `image`, `calendar`, `wake_word`, `text`, `date`, `time`, `datetime`, `input_text`, `input_datetime`.

`weather` controls go to the weather slot, never to a card. Every auxiliary control stays findable through Add card.

**S2 Card units.** Controls are grouped by device.
- A control whose own room differs from its device's room becomes its own card in that room. In grown, the Netatmo's CO₂ entity was placed in Wohnzimmer and becomes a "CO2" card there. That is Home Assistant's "entity area wins". With the next rule, it is one of only two exceptions to one device, one card.
- A device that has several equal controls of its top domain, none of them the main feature, splits into one card per control, for example a two-gang relay without child devices. The fixtures do not exercise this; see section 7.
- Controls without a device are cards of their own only if they are scenes or scripts, or groups (they have `includes`), or have an area. Otherwise they are left alone, as in Home Assistant. That covers helpers, template sensors and "Jemand zuhause".

**S3 Main control.** Among a device's eligible controls, the one marked `isMainFeature` wins. If none or several are marked, the highest domain priority wins:

lock > climate > water_heater > cover > valve > light > fan > humidifier > media_player > vacuum > lawn_mower > alarm_control_panel > camera > switch > input_boolean > siren > remote > scene > script > select/number > button > binary_sensor (door, window, motion and the like first) > sensor.

Among sensors the order is temperature > humidity > CO₂ > PM2.5 > illuminance > enum > pressure > the rest. The other eligible controls stay on the card as its further controls, for the details sheet. I read every device in both fixtures' device lists. Wherever an entity carries the marker, it is the control a person would pick: Nuki → lock, camera doorbell → camera, plug → switch, TRV with window contact → climate.

**S4 Duplicates (Includes).** A group control G with members M, of platform group or domain light, switch or cover:
- All members auxiliary (`hide_members`): G stands for them.
- No member has a room of its own: G absorbs them, and they inherit G's room. In grown, "Küche Spots" with four area-less spots becomes one "Spots" card in Küche.
- All members in one room, and G in no other room: G absorbs them. One "Bedside lamps" card is calmer than two.
- Members spread over several rooms: G is not generated, since the rooms already show its members. Add card can still place it.

The wrapped switch of switch_as_x is hidden by integration and attached to the same device, so S1 and S2 merge it already ("Licht Flur" on the Shelly). Old-style `group.*` entities only feed `includes`. Name heuristics ("a switch called Licht") are deliberately not used, because the card type must follow from domain and capabilities.

**S5 Card type and capabilities.** The type comes from domain and capabilities only, computed in `HomeMapping.kt` because domains stay inside `:ha-client`.

| Domain(s) | Card type |
|---|---|
| light | Light |
| switch, input_boolean | Switch |
| climate with `ClimateEntityFeature.TARGET_TEMPERATURE` or `TARGET_TEMPERATURE_RANGE` (1, 2); water_heater with target temperature | Climate (otherwise Generic) |
| cover; valve | Cover |
| media_player | Media |
| scene, script | Scene |
| sensor | Sensor |
| binary_sensor | Detector |
| lock | Lock |
| camera | Camera |
| everything else (fan, vacuum, humidifier, select, number, button, …) | Generic |

Capabilities:
- **Light:** dim if any `supported_color_modes` other than `onoff`; colour if hs, xy, rgb, rgbw or rgbww (`COLOR_MODES_COLOR`); colour temperature if `color_temp`.
- **Cover:** position if `SET_POSITION` (4); tilt if 16, 32 or 128.

Card size: Camera and Media are Wide, everything else Small; Large is never generated. The design specification may change this table, but never per device.

**S6 Left out.** A **new** term: a generated card kept out of view because it is probably noise. Edit mode shows it dimmed and Show brings it back. These rules read names, kinds and room facts, never live state.
- Junk name: a token in {test, testing, dummy, unused, deprecated, kaputt, defekt, broken, alt, old}, or a phrase "do not use", "nicht benutzen", "nicht verwenden". Grown: "zz_Test Plug", "DO NOT USE - Heizlüfter", "test script alt".
- Technical reading: a sensor-only card whose main kind is power, energy, voltage, current, power factor, frequency, battery, signal strength, data rate or size, timestamp, duration, monetary, or none. Grown: Stromzähler, PV Anlage, System Monitor, the 2PM parent.
- Room temperature: a sensor-only card whose main control feeds the room temperature (S9). It is what the room card already shows. That covers every "Climate Sensor" in tidy and "Temp Schlafzimmer" in grown.
- Reading without a room: in More, Sensor and Detector cards are left out. They still feed the status line, which considers every non-auxiliary detector whether left out or not.

**S7 Assigning area-less cards** (the brief's "pre-sorted by name"). The first signal that matches wins:
1. The area names the card's main control as its temperature or humidity source.
2. A scene without an area whose members (`entity_id` attribute) all sit in one room goes there. Grown: "Abendstimmung" and "Kino" land in Wohnzimmer; "Alles aus" spans rooms and goes to More.
3. Room words in the card's name, then in its device's name.

Room words for each room are:
- its normalised name and aliases;
- the word class of the name from a de/en lexicon, for example Wohnzimmer = {wohnzimmer, wz, stube, living, livingroom, lounge}. The lexicon has 17 classes, listed in the prototype.

Name normalisation:
- casefold, ß→ss, ä→ae, ö→oe, ü→ue, then strip accents;
- split on non-letters and at camelCase;
- also join adjacent word pairs, so "Living Room" becomes "livingroom".

A word matches a room word in four ways:
- **Exact** (score 1.0).
- **Compound with the room first** (0.9): the room word has ≥ 4 letters and the remainder ≥ 3, as in "Kellerfenster" or "Küchenlicht".
- **Compound with the room last** (0.85): the room word has ≥ 6 letters, as in "Elternschlafzimmer".
- **Typo** (0.8): one Damerau–Levenshtein edit for words of ≥ 5 letters, as in "Livng" or "Bedrom".

The best score wins; on a tie, the leftmost word wins. Anything still unplaced goes to the "More" room. The same matching serves user-created rooms and confirmed proposal rooms, so a new "Deckenlampe Bad" lands in Bad without a prompt (prototype scenario).

**S8 Room proposal.** It appears once, after sign-in, when no proposal answer is stored and fewer than `PROPOSAL_COVERAGE` = 50 % of visible cards were placed by areas (S7 signals 1–2 count as areas). With no areas at all this is always true, which is the brief's case. With the three onboarding areas that German onboarding creates and almost nothing in them, which is the grown case, it is also true. Section 7 discusses this reading.

Unplaced cards are clustered by room-word class. A class becomes a proposed room if it has ≥ 2 cards with ≥ 1 controllable one and no area already covers it. Its name comes from the lexicon in the server language. The screen lists the proposed rooms and what each would hold, with one main action (confirm) and skip.

The answer is stored:
- **Confirm** writes `CreateRoom(fromProposal = true, words = class words)` for each proposed room, plus the answer.
- **Skip** writes the answer only.

Grown proposes Flur (4 cards), Bad (5) and Kinderzimmer (5). Keller (sensors only), Arbeitszimmer (1 card) and Treppenhaus (1 card) are not proposed. With every area removed, the same names propose Wohnzimmer, Küche, Schlafzimmer, Flur, Bad and Kinderzimmer.

**S9 Rooms.**
- A room shows only if it holds a visible controllable card: Light, Switch, Climate, Cover, Media, Scene, Lock or Generic. Others are generated left out and shown in edit mode. Tidy's Utility Room (washing machine, leak sensor, climate sensor) stays out.
- The "More" room shows when it holds such a card, and it has no room light.
- Room light = the main controls of the room's visible Light cards. A group card contributes its group control, and commands target entity_ids, never an area.
- Room temperature: the area's `temperatureSource`, else the mean of the room's same-unit temperature sensors, else the climate cards' current temperature. That is Home Assistant's area-card rule.

**S10 Order of rooms.** Rooms are grouped by level, and levels come in this order:
- If the floor registry's order differs from creation order (`createdAt`, all distinct), the user ordered floors in Home Assistant on purpose, and that order is used as is.
- Otherwise levels go from the ground up: 0, 1, 2, …, then −1, −2, …, then floors without a number in registry order, then rooms without a level.

Home Assistant itself shows registry order, which for tidy would put the basement first. The floor registry's 1.3 migration sorted floors top-down. Neither suits a sideways room row on a phone.

Inside a level, the order before any use is registry order for areas, then created rooms in creation order. Afterwards it is ordered by use (2.4), re-ranked only at app start or after 30 minutes in the background, never while visible. A room overtakes the one ahead only when its score exceeds `1.25 × ahead + 4` uses, and nothing moves until the level has 15 decayed uses (warm-up). The "More" room is always last. In a 90-day simulation with two starts a day, the room row changed order 2–5 times with hysteresis against 13–24 times without (five seeds; `use-order.txt`).

**S11 Groups and card order.**
- A room with fewer than 7 visible cards has one untitled group. Otherwise it gets generated groups by card type, in this order: Light, Scene, Climate, Cover, Media, Other (Switch, Generic, Sensor), Safety (Lock, Camera, Detector). Fans and humidifiers are Generic cards, so they land in Other.
- Group ids are derived as `<roomId>/<theme>`, so changes to them survive regeneration.
- Inside a group: left-out cards last, then type, light groups first, then natural name order with `java.text.Collator` for the server language and digit runs compared as numbers ("Spot 2" before "Spot 10").

**S12 Names.**
- A user-set entity name wins; otherwise the device name. That is how "Licht Flur" beats "Shelly1-AB12CD".
- Sort prefixes are stripped (`x_`, `zz_`, `_`, `01_`).
- The room's word is trimmed where it leads or ends the name: "Rollladen Wohnzimmer" in Wohnzimmer becomes "Rollladen", "Heizung Bad" becomes "Heizung". This goes beyond the glossary's "leading"; see section 8.
- Trimming happens against the room the card is finally shown in, so a card moved from Kitchen to Living Room is "Kitchen Ceiling" there. The prototype first got this wrong.
- If trimming leaves nothing (Sonos named "Küche" in Küche), the manufacturer and model are used ("Sonos One").
- A name generated from an address (an all-hex token of ≥ 6 characters with ≥ 2 digits, or `0x…`) becomes the model when it has ≤ 20 characters ("Shelly Plus 1PM", "Nous A1T"), else the card-type noun ("Licht").

**S13 Favourites.** See 2.4.

**S14 Weather.** The first of `weatherCandidates` that is not auxiliary, which is Home Assistant's rule. With none, weather is absent and leaves no gap.

### 2.4 Use and favourites

**Use** (glossary: counted on the phone):
- `UseStore` keeps, per `CardKey` and per room (for the room light), counts per epoch day and `TimeOfDay`, with the same four buckets Home Assistant's prediction uses. It is pruned to 60 days.
- Score now = Σ count × 0.5^(age / 14 days) × (1 in the current time-of-day bucket, 0.35 in the others).
- A room's score = its cards' scores + its room-light uses.

**Favourites**, recomputed at app start and on return from background, never under the finger. There are `FAVOURITE_SLOTS` = 8, as in Home Assistant, and a camera takes two. They fill in this order:
1. **Pinned cards** in pin order (`Pin`).
2. **Cards by score**, plus a fading prior from Home Assistant's prediction for the current time of day: `2 × (1 − rank / (n + 1)) × max(0, 1 − localUses / 30)`. The prediction counts this person's use from every client (dashboards, the companion app, this app: commands sent with `target` are counted, because core merges `target` into `service_data`), so it is the most honest "before any use" signal there is. Prediction entities map to cards through main and further controls and `includes`.
3. **Only if both are empty** (a fresh server, no recorder history, or no `usage_prediction`), plausible candidates. The score is type weight × room weight:
   - Type weights: home-wide scene or script 1.0, light 0.8 (+0.1 for a group card), lock 0.7, room scene 0.75, cover and media 0.6, climate 0.55, switch 0.5, camera 0.45, generic 0.3, sensor 0.15, detector 0.1.
   - Room weight: 1 / (1 + 0.15 × room position), halved in More.
   - At most 2 per room and 3 per type; unavailable cards are skipped at that moment.

Cards that are hidden, left out, or hidden from the favourites (`Hide(from = Favourites)`, Home Assistant's `exclude_entities`) never fill a slot. A favourite shows its room name next to its own name, as Home Assistant does with `area_name`.

Before any use, the prototype picks these:
- **Tidy:** Good Morning, Good Night, Living Room Ceiling, Floor Lamp, Kitchen Ceiling, Dinner, Kitchen Speaker, Front Door Lock.
- **Grown:** Alles aus, Gute Nacht, Wohnzimmer Lichter, Livng Room Lamp, Küche Spots, Sonos One, Rollo, Klimaanlage.

### 2.5 The change model

A change is one stored user edit: a sealed `LayoutChange`, one subtype per edit verb of the glossary.

```kotlin
@Serializable sealed interface CardKey {                      // new glossary row
    @Serializable @SerialName("device") data class OfDevice(val device: DeviceId) : CardKey
    @Serializable @SerialName("control") data class OfControl(val control: ControlId) : CardKey
}
@Serializable sealed interface LayoutKey { Card(CardKey) | Group(GroupId) | Room(RoomId) }
@Serializable sealed interface Container { Home | Room(RoomId) | Group(GroupId) | Favourites }

@Serializable sealed interface LayoutChange {
    Move(subject: LayoutKey, into: Container, order: List<LayoutKey>)   // order: the container as the user left it
    Resize(card: CardKey, size: CardSize)
    Hide(subject: LayoutKey, from: Container? = null)                  // from = Favourites: out of favourites only
    Show(subject: LayoutKey)                                           // a left-out card or room, or undoing Hide
    Rename(subject: LayoutKey, name: String)
    SetIcon(subject: LayoutKey, icon: String)                          // an icon_<name> of our family
    SetImage(room: RoomId?, image: String)                             // null = Home; file in app storage
    AddCard(control: ControlId, into: GroupId, order: List<LayoutKey>)
    CreateRoom(room: RoomId, name: String, words: List<String>, fromProposal: Boolean)
    CreateGroup(group: GroupId, room: RoomId, name: String)
    Pin(card: CardKey, order: List<CardKey>)
    Unpin(card: CardKey)
    SetBackdrop(room: RoomId?, backdrop: String)                       // payload owned by the backdrop decision
    SetAccent(accent: String)
}
```

**Identity.**
- A device card is keyed by its `DeviceId`, which survives renames of the device and of its entity ids. Its main control is re-derived every time.
- Only device-less cards (scenes, scripts, groups), split-off cards and added cards use a `ControlId`, which limits the glossary's open point 2 to those.
- Area rooms use the `area_id`, which survives area renames. Created rooms and groups use a UUID. Generated groups use `<roomId>/<theme>`.
- When an integration re-adds a device it deleted within 30 days, Home Assistant restores the device's id, area and name (`device_registry.py`, `ORPHANED_DEVICE_KEEP_SECONDS`). Changes to it come back with it.

**Storage.** `LayoutChangeStore` in `:app` writes `layout_changes.json` through `androidx.core.util.AtomicFile`, one write per edit, on `Dispatchers.IO`:

```json
{"version": 1, "proposal": "confirmed",
 "changes": [{"type": "move", "subject": {"card": {"device": "d986…"}}, "into": {"group": "kitchen/all"},
              "order": [{"card": {"device": "d986…"}}, {"card": {"device": "51a2…"}}]},
             {"type": "rename", "subject": {"card": {"device": "d986…"}}, "name": "Kaffee"}]}
```

The list is compacted on write: the latest change per slot wins, and pairs that cancel are dropped (Hide then Show, Pin then Unpin). The slots are:
- per subject: placement, visibility, name, icon, size;
- per container: order;
- per room: image and backdrop;
- per id: created rooms and groups;
- one slot for the accent.

A change whose subject or container is gone is **dormant** (new term). It is not applied and is kept. When the list passes 1,000 entries, the oldest dormant ones go first. Each change is decoded on its own, so a damaged entry is skipped, not the file.

**Applying** (`GeneratedLayout.with(changes)`, pure):
1. Add created rooms (after the rooms without a level, before More), created groups (after the generated ones) and added cards.
2. **Placement:** a card's latest live `Move` puts it in that group. If the group is gone, the card returns to its generated place.
3. **Order:** a container with a live order snapshot S shows the members of S that are still there, in S's order. Every other member is inserted right after its nearest generated predecessor that is already shown, or at the front if it has none. A container without a snapshot uses the generated order. This is where the option differs from Home Assistant, which puts newcomers at the end:
   - user order [Coffee, Ceiling, Under Cabinet, Speaker, Window] plus a new "Kitchen Pendant" generated after Ceiling gives [Coffee, Ceiling, Pendant, Under Cabinet, Speaker, Window];
   - removing the coffee machine gives [Ceiling, Pendant, Under Cabinet, Speaker, Window].
4. **Visibility:** shown = not (left out and not Shown) and not Hidden.
5. **Names** (Rename, else S12 against the final room), icons, sizes.
6. **Favourites** (2.4) and room visibility (S9) on the result.

**Reset.**
- *Per room R* drops every change whose scope touches R, judged against the current generated layout:
  - a `Move` of a card touches its generated room and its destination;
  - `Hide`, `Show`, `Rename`, `SetIcon`, `Resize`, `AddCard` and `CreateGroup` touch their room;
  - `SetImage` and `SetBackdrop` touch R.

  The prototype shows the first case: Kitchen Ceiling, moved into the living room, returns to the kitchen when the kitchen is reset. By the same scope rule, resetting the living room brings it back too. Two further rules are not prototyped: a room created from the proposal keeps existing on a room reset, and any other created room is removed, its cards returning to their generated rooms.
- *Overall* drops every change and the proposal answer, so the proposal is offered once more if its trigger still holds. Room order, pins and accent are Home-level and reset only overall.

Use counts are facts, not changes, and survive every reset.

### 2.6 Kotlin surface in `:layout`

```kotlin
public object SelfSetup {
    public fun generate(home: Home, createdRooms: List<LayoutChange.CreateRoom>, use: UseRecord,
                        prediction: List<ControlId>, now: Instant): GeneratedLayout
}
public object RoomProposal { public fun of(home: Home, generated: GeneratedLayout): RoomProposal? }
public fun GeneratedLayout.with(changes: List<LayoutChange>): HomeLayout
public fun List<LayoutChange>.reset(room: RoomId, generated: GeneratedLayout): List<LayoutChange>
public fun List<LayoutChange>.compact(generated: GeneratedLayout): List<LayoutChange>
```

Files: `SelfSetup.kt`, `MainControl.kt`, `Includes.kt`, `LeftOut.kt`, `RoomWords.kt` (lexicon and matching), `RoomProposal.kt`, `RoomOrder.kt`, `Favourites.kt`, `LayoutChange.kt`, `HomeLayout.kt` (`with`, `reset`, `compact`), `UseRecord.kt`.

### 2.7 Parameters

| Name | Value | Why |
|---|---|---|
| `PROPOSAL_COVERAGE` | 0.5 | Fewer than half the visible cards placed by areas → the areas don't describe the home. 0 gives the literal "without any areas" |
| `PROPOSAL_MIN_CARDS`, `PROPOSAL_MIN_CONTROLLABLE` | 2, 1 | A proposed room must be worth a card in the room row |
| `GROUPING_MIN_CARDS` | 7 | Up to six cards read calmly without headings |
| `FAVOURITE_SLOTS` | 8 (camera 2) | Home Assistant's `DEFAULT_LIMIT`; the design specification may lower it |
| `USE_HALF_LIFE_DAYS`, `OTHER_TIME_OF_DAY_WEIGHT`, `USE_HISTORY_DAYS` | 14, 0.35, 60 | Adapts within weeks; time of day tilts, never dominates |
| `ROOM_ORDER_MARGIN_FACTOR`, `ROOM_ORDER_MARGIN_USES`, `ROOM_ORDER_WARM_UP_USES` | 1.25, 4, 15 | Simulated: 2–5 reorders in 90 days |
| `PREDICTION_LIMIT`, `PRIOR_FADE_USES` | 24, 30 | Enough candidates after filtering; local use takes over within weeks |
| Name matching | exact; compound prefix ≥ 4 letters with ≥ 3 left; suffix ≥ 6; 1 edit at ≥ 5 letters | Precision over recall: More is safe, a wrong room is not |
| `MODEL_NAME_MAX` | 20 | "Shelly Plus 1PM" yes, "TRADFRI bulb E27 WS opal 980lm" no |
| `DORMANT_CAP` | 1,000 changes | Bounded file; dormant changes can revive |
| Regeneration debounce | 500 ms | As the frontend's registry collections |

## 3. How each quoted rule is met

| Rule (brief, verbatim) | Mechanism | Evidence |
|---|---|---|
| "The layout is always "generated plus the user's changes". Only changes are stored, so new devices appear in place and removed ones vanish." | `GeneratedLayout.with(changes)`; only `LayoutChange`s are stored; order snapshots insert newcomers after their generated predecessor; changes for missing subjects go dormant | Scenarios in `tidy.txt` (Pendant lands after Ceiling under a user order; the removed coffee machine vanishes) and `grown-first-start.txt` (new devices land in Bad, Kinderzimmer, Wohnzimmer) |
| "Rooms come from areas, ordered by floor, then use." | S9, S10: area rooms by level from the ground up (or a deliberate Home Assistant order), then registry order, re-ranked by use with hysteresis | Tidy: ground floor, then first floor, basement (left out), Garden; `use-order.txt` |
| "Rooms without controllable devices stay out." | S9; left out, Show-able in edit mode | Tidy Utility Room |
| "Devices without an area are pre-sorted by name; the rest go to "More"." | S7: area readings, scene members, room words with compounds, typos and de/en lexicon; then More | Grown: "Livng Room Lamp" → Wohnzimmer, "Schlafzimmer Rollo" → Schlafzimmer, Sonos "Küche" → Küche |
| "Without any areas, the app proposes rooms from device names on one confirmable, skippable screen." | S8; also when areas cover < 50 % (section 7) | `grown-without-areas.txt` (6 rooms), `grown-first-start.txt` (3 rooms) |
| "One device is one card showing its main function." | S2, S3 with Home Assistant's main-feature marker | Every device in both fixtures; exceptions: entity-area split-off, multi-relay split (untested) |
| "Diagnostic, configuration, hidden and disabled entities stay out." | S1 (Home Assistant's own rules; disabled entities never reach the app) | Both fixtures |
| "Duplicates (a group and its members, a light and the switch behind it) merge." | S4 absorption; switch_as_x through hidden_by and the shared device | Grown: Küche Spots (+4), Wohnzimmer Lichter (+3), Licht Flur, Steckdose Weihnachtsbaum |
| "Card type follows from domain and capabilities, never from a choice." | S5 table in `HomeMapping.kt`; edit mode cannot change a type; names never change a type | – |
| "Favourites fill from use, pinned first; before any use, the most plausible candidates." | 2.4: pins, on-phone use, Home Assistant's prediction as fading prior, plausibility as last resort | Favourites lists in both outputs |
| "The measure: a grown, untidy instance yields a sensible home." | All of the above, plus left out (S6) and names (S12) | `grown-proposal-confirmed.txt`: 6 rooms of 3–9 cards; More 27 shown, 19 left out |
| Edit mode: "move, resize (small, wide, large), hide, rename, change icon and image, add a card (search over every entity), create a room or group, pin a favourite, choose backdrop and accent, reset to automatic per room and overall." | One `LayoutChange` subtype per verb, `reset` per room and overall; Add card reaches auxiliary controls | Scenarios for move, rename, hide, reset |

The design also has to meet three items from the quality bar and acceptance:
- **"First start to switching a light … at most two taps"** (acceptance 1). On grown, the proposal costs one tap before Home. Its main action must be a single tap, and the favourites must hold a light. In the prototype the favourites hold "Wohnzimmer Lichter"; the single-tap main action is for the design specification.
- **"The extremes hold"** (quality bar). Generation is linear in entities, and three hundred entities take milliseconds.
- **"No crash"** (quality bar). Each change is decoded on its own, and missing ids go dormant.

## 4. Results on the instances (prototype)

**Tidy**, from `tidy.txt`:

| Room | Shown cards | Left-out cards |
|---|---|---|
| Living Room | 11, grouped Light / Scene / Climate / Cover / Media / Safety | 1 |
| Kitchen | 5 | 1 |
| Dining Room | 2 | 1 |
| Hallway | 5 (the motion sensor that feeds the temperature stays) | 0 |
| Bedroom | 6 | 1 |
| Kids Room | 4 | 1 |
| Bathroom | 5 | 1 |
| Office | 5 | 1 |
| Utility Room | left out | – |
| Garden | 5 | 1 |
| More | 2: the home-wide scene Good Morning and the script Good Night | – |

Living Room, Kitchen, Dining Room and Hallway are on the ground floor, Bedroom to Office on the first floor, the Utility Room in the basement, and the Garden has no floor. Each left-out card is the room's temperature sensor (a "Climate Sensor", or the Garden's "Outdoor Sensor"), shown as the room temperature instead.

**Grown, first start**, from `grown-first-start.txt`. Only 17 % of the visible cards sit in the three onboarding areas, so the proposal appears for Flur, Bad and Kinderzimmer.

**Grown with the proposal confirmed**, from `grown-proposal-confirmed.txt`:

| Room | Shown cards |
|---|---|
| Wohnzimmer | 9: Lichter +3, Livng Room Lamp, Abendstimmung, Kino, Thermostat, Rollladen, CO2, two windows |
| Küche | 3: Spots +4, Sonos One, Dunstabzug |
| Schlafzimmer | 5 |
| Flur | 4 |
| Bad | 4 |
| Kinderzimmer | 4 |
| Weitere | 27 shown, 19 more left out |

Weitere's left-out cards are test or junk names, metering devices, and sensors or detectors without a room. The cards it still shows include default-named lamps (Hue color lamp 2, Hue Go), plugs, three media players, two cameras, the lock, Robi and Luftreiniger.

**Grown with the proposal skipped**: the same three area rooms; Weitere shows 35 cards and leaves out 25.

## 5. What it costs

- **Code:** about 1,600 lines of Kotlin in `:layout`.

  | Part | Lines |
  |---|---|
  | Pipeline | ≈ 600 |
  | Room words and lexicon | ≈ 250 |
  | Proposal | ≈ 120 |
  | Favourites and use | ≈ 230 |
  | Change model and apply/reset/compact | ≈ 400 |

  Around 250 more lines live in `HomeMapping.kt` (card type, capabilities, kind, auxiliary, main feature, includes) and are needed by any option. `LayoutChangeStore` and `UseStore` in `:app` add ≈ 120 lines. The prototype is about 930 lines of Python for most of the same scope, without use ranking and compaction.
- **Tests,** allowed by the brief ("self-setup against real registry data"): about 15 `SelfSetupTest` cases on the tidy and grown fixtures, ≈ 400 lines. For example ``tidy instance orders rooms from the ground floor up``, ``grown instance proposes Flur, Bad and Kinderzimmer``, ``light group without area absorbs its spots and lands in the kitchen``, ``user order keeps a new device after its generated neighbour``, ``room reset brings a moved card home``.
- **Runtime:** a few milliseconds per regeneration on a phone (28–47 ms in CPython for grown).
- **Network:** one extra WebSocket call per start (`usage_prediction/common_control`, about 1 KB). Storage is two small JSON files.
- **Complexity:** high for a pure module. There are 14 stages, about 15 named parameters and a lexicon. Each stage is small and pure, testable against the real fixtures, and none needs Android. The lexicon is data, not code.
- **Dependencies:** none beyond the stack (kotlinx.serialization; `AtomicFile` from androidx.core in `:app`).

## 6. How it fails

| Failure | Effect | Containment |
|---|---|---|
| A room word misfires ("Bad Homburg Wetter", "Kinderwagen") | A card in the wrong room | Only existing or confirmed rooms receive cards; the proposal shows each room's cards; one Move fixes it for good |
| A left-out rule hides something wanted | A device seems missing | Controllable cards are left out only for junk names; edit mode shows every left-out card dimmed; Show is one tap |
| `usage_prediction` not loaded, recorder excluded, a new server | No prediction | Plausibility fills the favourites; nothing else depends on it |
| Home Assistant renames or reshapes the prediction command | Prediction call fails | The failure is caught and treated as empty |
| Registry fetch fails or the server is down | No new `Home` | Last known `Home` and changes give the same layout at once |
| Device re-paired with new ids | Old changes dormant, new card generated | Expected under "removed ones vanish" |
| An entity_id renamed for a scene, script or group with changes | Those changes go dormant | Device cards are immune; open point 2 decides the rest |
| A group's members change | Absorption recomputed | Members re-appear or vanish in place; changes keyed by device survive |
| A container's order snapshot gets old | Generated re-sorts (after renames) no longer apply there | Intended: the user's order wins; reset per room restores generated order |
| A damaged `layout_changes.json` entry | That change is skipped | Per-entry decoding; `AtomicFile` prevents torn writes |
| Close use between two rooms | The room row swaps once in a while | Hysteresis: 2–5 swaps in 90 days in simulation; a Move freezes the order |

## 7. Weaknesses

- **More stays large on grown.** After the proposal, 27 cards are still shown there:
  - 6 lights, mostly with default names (Hue color lamp 2, Hue Go, TRADFRI bulb);
  - 3 home-wide scenes and scripts and 3 covers;
  - 3 media players, two of which are probably one TV;
  - 9 plugs, switches and appliances;
  - 2 cameras and the lock.

  They are grouped, but it is a long room. Nothing in the registry or in their names says where these devices are. This is the honest limit of "pre-sorted by name"; only the user, or areas in Home Assistant, can do better.
- **The proposal trigger goes beyond the brief's literal words.** "Without any areas" read literally never fires on the grown instance, because German onboarding created three areas, and they hold 11 of its 89 devices, or 17 % of the visible cards. I read the measure ("a grown, untidy instance yields a sensible home") as decisive and trigger below 50 % coverage. If the lead prefers the literal rule, setting `PROPOSAL_COVERAGE` to 0 gives it, and grown then shows Weitere with 35 cards.
- **The proposal costs one tap before Home on grown.** That fits acceptance 1 only just.
- **Absorbing a group hides its members from the room.** Individual spots are then reachable only through the group's details sheet. If the light sheet does not list included lights, this becomes a dead end, which the brief forbids. The design specification must provide it.
- **Duplicates the data cannot show are not merged.** "Fernseher" (Chromecast built-in) and "LG webOS TV" are probably the same TV, but they share no connection, and name rules would be guesses.
- **The lexicon covers German and English only.** Other server languages get area names and aliases only. The lexicon needs care whenever a fixture or a real home shows a miss, and it is the part most likely to grow by accretion.
- **Untested rules.** The multi-relay split (S2) and the deliberate-floor-order test (S10) are not exercised by either fixture. Both need a fixture case before they ship.
- **Favourites tilt with the time of day.** Children who learn positions may notice a shift between morning and evening. Pins are the remedy, and the weight 0.35 keeps the tilt mild. Whether that is calm enough is a call for the first-time-user reviewer.
- **Order snapshots are coarse.** One move freezes the whole container's order. That is predictable, but a later generated improvement (such as a renamed device sorting better) does not reach it until a reset.
- **Several rules go beyond what Home Assistant itself does:** left out, trimming at the end of names, level order. Each is a place where the app may disagree with what the user sees in Home Assistant.
- **Scripts without an area stay in More.** Their targets are not in the state attributes. The `search/related` WebSocket command could find them, but at one call per script; it was rejected for cost.

## 8. What this option needs from others

- **Glossary rows** (add before use):
  - **Left out** (`Card.leftOut: LeftOutReason?`): self-setup keeps a generated card or room out of view; edit mode shows it and Show brings it back. Forbidden synonyms: muted, suppressed.
  - **Card key** (`CardKey`).
  - **Dormant** (a change whose subject is gone).
  - **Proposal answer** (`ProposalAnswer`: Confirmed, Skipped).
  - **Room words** (`Room.words`).
  - **Group theme** (`GroupTheme` for generated groups).
- **Glossary changes:**
  - The Name row: trim a room's name at the start or the end.
  - The area row: `:ha-client` maps every area to a Room; `:layout` decides whether it shows.
  - The Auxiliary row: also covers domains and platforms self-setup never shows.
- **`:ha-client`:** the new fields in 2.2, `weatherCandidates` in Home Assistant's order, the `usage_prediction/common_control` call, and the S5 card-type table in `HomeMapping.kt`.
- **Design specification:**
  - the proposal screen (one main action);
  - how left-out cards look in edit mode;
  - the light sheet listing included lights;
  - favourites showing the room name;
  - copy for the generated group names and for "Weitere";
  - whether `FAVOURITE_SLOTS` stays 8.
- **Edit-mode decision:** whether overall reset also drops pins and accent. This option says yes, because "automatic" then means "no changes".

## 9. Evidence

- `evidence/layout-heuristics/option-3/sources.txt`: every Home Assistant, Android and Kotlin source relied on, with commit-pinned paths and line ranges.
- `evidence/layout-heuristics/option-3/selfsetup.py`: the prototype. It covers the boundary mapping, S1–S9, S11, S12, the order of S10 before any use, and the plausibility part of S13. It also covers the proposal, change application and reset. Use ranking is simulated separately in `use_order.py`; weather (S14) and the multi-relay split are not prototyped. Run it with `python3 -I selfsetup.py <fixture dir> [--proposal confirm|skip] [--scenarios]`.
- `evidence/layout-heuristics/option-3/tidy.txt`: tidy result and change scenarios (move, rename, hide, new device in place, device removed, move to another room, room reset).
- `evidence/layout-heuristics/option-3/grown-first-start.txt`, `grown-proposal-confirmed.txt` and `grown-proposal-skipped.txt`: the grown results. The first-start file also holds the new-device scenario after a confirmed proposal.
- `evidence/layout-heuristics/option-3/grown-without-areas.txt` (from `no_areas.py`): the literal "without any areas" case.
- `evidence/layout-heuristics/option-3/use-order.txt` (from `use_order.py`): room-order simulation with and without hysteresis.
- Fixtures: `evidence/ha-lab/fixtures/{tidy,grown}`, Home Assistant 2026.11.3, `usage_prediction` loaded on both.
