# Self-setup layout heuristics and the change model: the case against the favourite

Written 2026-12-01 by a fresh agent who wrote none of the options. Target: the favourite in `comparison.md` section 6 (option 3 as the base, five grafts from options 1 and 2, three parts of option 3 removed). Inputs: the three options, the comparison, the lab fixtures (`evidence/ha-lab/fixtures/{tidy,grown}`, Home Assistant 2026.11.3), Home Assistant core at tag 2026.11.3, the jury verdict and direction E's renders. Prototypes ran in Python only, under `/tmp/zuhause/layout-challenge/` (no Gradle).

## Verdict

The base holds. Option 3's pipeline, `DeviceId` keys, conservative matching and order snapshots for cards beat both rejected options, and its lead does not depend on the parts attacked here. Run as the favourite actually combines it, it leaves 28 cards in More on grown with the proposal confirmed and 36 without it. Options 1 and 2 leave 56 and 50 (section 3). So: **keep option 3 as the base. Do not adopt the favourite as written.** Six of its parts are wrong or incomplete:

1. **It names a data source that cannot deliver two fields it relies on (D1).** `list_for_display` merges the user's entity name with the integration's name. On grown this turns "Licht Flur", the one entity a user named, into a "Shelly 1" card in More, and the proposed Flur loses its light. Proven on the fixture.
2. **Order snapshots switch off "then use" (D2).** One drag in the room row freezes room order by use for good. One drag among the favourites does the same to "fill from use". Graft 5 makes that drag likely. Storing which cards the user moved fixes it at no cost: 3,000 random histories show exact reproduction, no side effects on removal, and the untouched cards keep following generation.
3. **The proposal trigger is a departure the brief already ruled against (D3).** The brief defines the grown instance as "few or no areas" and gives a separate rule for each case. "Few" means pre-sort by name, the rest to More. "None" means a proposal. Taking the literal trigger costs grown 8 controllable cards that stay in More instead of moving into a room. It removes a setup step from a home that has areas.
4. **The favourites prior still rotates four times a day (D4).** Verified in source: the prediction returns only the current time-of-day bucket. The slot count of 8 does not fit E's Home, which shows 4.
5. **German stays in code (D5).** Graft 1 moves the room words but not S6's junk words.
6. **Four rules are missing, and each one turns into a defect (D6):**
   - Add card on a left-out device creates a second key for the same device.
   - Merged linked devices have no key rule. They are common on real upgraded homes since Home Assistant split multi-entry devices, and the fixtures have none.
   - Absorbed group members need a list in the light sheet, which E's sheet lacks.
   - Proposal rooms have no rule for when Home Assistant later gains a matching area.

Amendments A1 to A8 (section 5) make the favourite sound. With them it is still option 3's base. No rejected option and no other combination does better.

## D1. `list_for_display` cannot tell the user's name from the integration's

The favourite reads entities from `config/entity_registry/list_for_display` (glossary row 139; option 3 §2.1). Option 3 §2.2 and S12 need two things from each control:
- `isUserNamed` ("A user-set entity name wins; otherwise the device name. That is how 'Licht Flur' beats 'Shelly1-AB12CD'");
- `isMainFeature` ("a device and no `en`").

What 2026.11.3 actually sends:
- **`en` is not the user's name.** It is `entity_name`, which is `name` (the user's), else `original_name_unprefixed`, else `original_name` (`helpers/entity_registry.py` 330–337, 361–362). Nothing in the display dict says which one it is. Its optional keys are `ai, lb, di, np, ic, tk` (221–229), plus `ec`, `hb` and `en`. There is no `hn` and no `original_name`.
- **So `isUserNamed` cannot be derived, and the marker is lost on every renamed main entity.** A user who renames a device's main entity gives it an `en`, so "device and no `en`" no longer marks it. In grown homes, renamed entities are the curated ones.
- **The prototype did not use this source.** `option-3/selfsetup.py` reads `entity_registry_list.json`, the full `config/entity_registry/list` (line 164), and takes `name` and `original_name` from it (lines 199–201). Its results therefore do not show what the decision specifies.

**Proof on grown.** I reran the favourite as combined (A0 below) twice: once on the prototype's mapping, and once with names and the main-feature marker taken only from what `list_for_display` carries (`/tmp/zuhause/layout-challenge/proto/fav.py` and `fav_lfd.py`, outputs `fav*-{first,confirm,skip}.txt`). Grown has exactly one user-named entity, `light.shelly1_ab12cd`, named "Licht Flur". It is the only main-feature disagreement among 324 display entries.

| Grown, proposal confirmed | Prototype mapping (full list) | Mapping from `list_for_display` (what the favourite specifies) |
|---|---|---|
| The Shelly's card | "Licht" in Flur (room word trimmed) | "Shelly 1" in Weitere |
| Flur | 4 cards, room light 2 | 3 cards, room light 1 |
| Weitere | 28 shown | 29 shown |

**Fix (A1).** Read `config/entity_registry/list` instead. It needs no admin (`components/config/entity_registry.py` 38–66: no `require_admin`, unlike `update` at 153 and `remove` at 296). It carries `name` and `original_name` separately, and `original_name` there is already the unprefixed name (`helpers/entity_registry.py` 393–421). Then:
- **Main feature** = a device, `name == null` and `original_name` null or empty. The empty case covers legacy entities whose name equals the device name.
- **User-named** = `name != null`.
- **Disabled entities** must be filtered by `disabled_by`, which this list includes.

The cost is payload. Grown's full list is 216,708 bytes against 44,645 for the display list (tidy: 122,024 against 23,226). That is about 5×, once per start. After a change, fetch only the changed entries with `config/entity_registry/get_entries` (line 128, not admin-gated) instead of the whole list.

If that cost is refused, take option 2's name rule instead: the control's `en` wins when the device name is machine-made and `en` is more than its kind. That rule needs nothing beyond `en`. Either way, the glossary rows 134 and 139 change.

## D2. Order snapshots switch off ordering by use

The favourite stores a move as the whole order of its container (`Move(subject, into, order)`). Newcomers go in after their generated predecessor. That part is right, and the edit-mode decision depends on it. One-sided anchors with last-wins storage are wrong in 9.8 % of drops (brightness-and-edit-mode comparison, section 3). I also tried two-sided anchors ("X now sits between P and N"). They match the snapshot on every row of comparison §4.1, but compacting them breaks reproduction in 2.0 % of histories (table below). So the comparison's choice is right for containers whose generated order rarely changes: cards in a group, groups in a room.

Two containers are different, because their generated order *is* use:
- **Home's room row.** "Rooms come from areas, ordered by floor, then use." Option 3 §6 says it outright: "a Move freezes the order". After one drag the room row never follows use again, short of a reset.
- **Favourites.** "Favourites fill from use, pinned first." E's reset sheet counts "favourites order" as a change of its own (e/11-edit-home-reset). After one drag, the favourites' order stops following use.

Graft 5 makes the first case likely. It replaces Home Assistant's floor order, the user's only stated floor order (`floor_registry.py` 290–307, `async_reorder`, which leaves no marker), with ground-up by level. A household whose daily floor is not the ground floor must drag a room. That one drag switches off "then use" for every room.

**A small change fixes both (A2).** Store the set of cards the user moved with the snapshot. Apply the snapshot as now. Then fill the slots that belong to cards the user never moved with those cards in the *current* generated order:

```python
def apply_slot_snapshot(generated, snapshot, moved):
    base = apply_snapshot(generated, snapshot)                  # the favourite's rule, unchanged
    flowing = iter([c for c in generated if c not in moved])
    return [c if c in moved else next(flowing) for c in base]
```

`order_models2.py` checks this on 3,000 random histories of 1 to 4 drags in containers of 4 to 10 cards (output in `order_models2.txt`):

| Model | Reproduces the screen | Removing one card disturbs the others | Untouched cards follow a later re-sort |
|---|---|---|---|
| Two-sided anchors, full log | 100 % | 3.1 % | 100 % |
| Two-sided anchors, compacted | 98.0 % | 4.5 % | 100 % |
| Snapshot (the favourite) | 100 % | 0 % | 13.2 % |
| **Snapshot with moved ids (A2)** | **100 %** | **0 %** | **100 %** (moved cards keep their order: 100 %) |

An example from the same script. The user drags Bad to the front once. Later, use ranks the rooms Küche, Kinderzimmer, Wohnzimmer, Bad, Flur, Schlafzimmer:
- the snapshot keeps showing Bad, Wohnzimmer, Küche, Schlafzimmer, Flur, Kinderzimmer, the row of the day of the drag;
- A2 shows Bad, Küche, Kinderzimmer, Wohnzimmer, Flur, Schlafzimmer.

A2 needs one field, `moved: Set<LayoutKey>`. It is still one change per container, so E's "favourites order" count holds, and so do the edit-mode decision's undo snapshots. Use A2 in every container, not just these two, so that there is one rule. Inside a room it lets a card the user never touched follow a rename in Home Assistant. That is the brief's "only changes are stored".

## D3. The proposal trigger is a departure the brief already ruled against

The favourite shows the proposal when areas place fewer than half the visible cards. The comparison defends this with the onboarding fact: `DEFAULT_AREAS` are created on the user step (`components/onboarding/views.py` 231–238, verified), so "without any areas" rarely holds. That fact is true, but the conclusion does not follow from it:

1. **The brief already decided the few-areas case.** It defines the grown instance as "*grown* (few or no areas, 150+ entities, …)" (section 9). Its self-setup rules then give each case its own answer: "Devices without an area are pre-sorted by name; the rest go to 'More'. Without any areas, the app proposes rooms …". The author had homes with few areas in mind and did not prescribe a proposal for them. Reading the measure as overriding that is not a reading of an unclear rule. It replaces a clear one.
2. **The trigger adds setup where the brief promises none.** The goal says "After sign-in a finished, beautiful home is on screen with no setup", and acceptance 1 says "no setup, at most two taps". On grown, the proposal spends one of the two taps and is a setup step in a home that has areas. An acceptance agent reading section 3.3 literally can file it as a violation (acceptance 11).
3. **50 % rests on one synthetic fixture.** Grown sits at 17 %. No real instance was measured, so there is no evidence for 50 against 25 or 75. A real home at 45 % gets a modal step on first start that a home at 55 % does not, for no reason the user can see.
4. **It invents rooms that Home Assistant does not know.** Graft 6 keeps confirmed rooms through every reset. If the user later creates an area "Bad" in Home Assistant, the app holds two "Bad" rooms. Name ties go to the area room, so the proposal "Bad" usually empties and stays out. But any card the user moved into it keeps it alive, and then the room row shows "Bad" twice. No rule covers this (A7).
5. **The base wins without it.** With the literal trigger, the combined favourite leaves Weitere at 36 shown cards (`fav-skip.txt`), against options 1 and 2 at 56 and 50. What the proposal adds on grown is 8 controllable cards placed in rooms (Licht Flur, Nachtlicht Flur, Spot Bad 1 and 2, Heizung Bad, Deckenleuchte Kinderzimmer, Kidsroom lamp, TRV Kinderzimmer), plus the windows and detectors that More leaves out. That is real, but it is a small gain to pay for with a departure.

**Recommendation (A3).**
- **Take the brief literally**: `PROPOSAL_COVERAGE = 0`, the switch option 3 already exposes. This also keeps the glossary's Room proposal row and the jury's list ("the skippable room-proposal screen when there are no areas") as they are.
- **Make the grown home sensible inside the brief's own rules:**
  - In More, cards whose names share a room word form calm groups titled by that word, ahead of the type groups (option 1 §3.8, option 2 §3.6). On grown that is Flur 2, Bad 3 and Kinderzimmer 3.
  - E's New room flow, which the jury lists as still undesigned (§5), offers those words as one-tap names. A room created this way pulls in every matching card through the favourite's existing matching, with nothing more stored (option 2's `run-grown-created-rooms.log`).
- **Record the coverage trigger in the handover** as a decision the user can revisit, with the numbers above.

If the lead keeps the coverage trigger anyway, three guards become necessary:
- the check runs only at first sign-in (option 3's "once, after sign-in" is ambiguous about a home whose coverage later drops);
- A7;
- the single main action must be specified, so that acceptance 1 holds.

## D4. Favourites: a prior that rotates, and a slot count E does not have

- **The prior follows the clock.** `ws_common_control` returns `getattr(result, time_category)[:limit]` for the current hour only (`components/usage_prediction/__init__.py` 40–55; buckets at `common_control.py` 26, 71–79). Graft 2 dropped time of day from local use, but the prior still carries it. Until about 30 local uses, the favourites are recomputed at every start and return. So they can show a different set in the morning, afternoon, evening and night. A child who learns positions meets a moving target (3.1.3; 3.6 "decoration does not move" in spirit).

  **A4:** fetch the prediction once, at first sign-in, and keep that list as the fixed prior until local use replaces it. That is about 10 lines and one stored list.
- **Slot count.** The favourite keeps `FAVOURITE_SLOTS = 8` with "a camera takes two". Every E render of Home shows four favourites in a 2 × 2 grid, with weather and the room row's top edge below them (e/01, e/04, e/11). Eight would push the room row, Home's main navigation, below the fold on a 412 dp phone. In E's grid a camera is a wide card, not "two slots".

  **A5:** `:layout` takes the slot count from the specification (4 in E). Drop the camera rule. Re-check the per-room and per-type caps at 4: before any use on tidy, two home-wide scenes take half the slots.

## D5. German is still in code

Graft 1 moves the room words to `values/` and `values-de/` to meet section 7 ("German exists only in the German string resources"). S6's junk words stay in `LeftOut.kt`: "kaputt", "defekt", "alt", "nicht benutzen", "nicht verwenden" (option 3 S6; prototype lines 245–246). The prototype's generic nouns ("Licht", "Gerät", `generic_name`) are another case, though in Kotlin they would naturally become resources in `:app`.

**A6:** the junk words travel the same way as the room words, as `List<String>` from both languages' string arrays, as option 1 already does for its "retired" words (§3.4, §3.6). No German literal stays in `:layout`.

## D6. Missing rules that turn into defects

- **Add card on a left-out device creates a second key** (departure 1 of comparison §7). Left-out devices surface only through Add card. E's Add card lists *controls* and adds to the current room (e/13). If that writes `AddCard(control)`, the device lives under a `ControlId` while its generated card, keyed by `DeviceId`, stays left out. Suppose the left-out reason later lapses, for example "zz_Test Plug" is renamed in Home Assistant. Then the device shows twice, which breaks "One device is one card" and "Duplicates … merge". **Rule:** adding the main control of a left-out or hidden device card writes `Show(device)` plus a placement `Move`. `AddCard` is only for controls that no generated card shows.
- **Linked devices: the merge has no key or room rule** (graft 4). Since 2026, Home Assistant keeps one device per config entry. Devices that used to belong to several entries were split, and each split device keeps the old id only as a `composite_device_id` (`helpers/device_registry.py` 2344–2357; `list_linked_devices` at `components/config/device_registry.py` 107–147). On a real upgraded home, linked devices are therefore common: a TV in two integrations, a plug seen by its own integration and by the router. The fixtures are fresh 2026.11.3 installs on the `simulated` integration and have none. **Rules:**
  - a change applies when its `DeviceId` is any member of the merged card;
  - it is written under the member that holds the main control;
  - the card's room is that member's effective area, else any member's.
  - Add a fixture case before this ships. The comparison already asks for one.
- **Absorbed members need a list E does not have.** "Küche Spots +4" absorbs four lights. E's light sheet (e/09) has brightness, whites and colours, and no member list. Comparison §7 does not record this as a departure from E. Without a list, the four spots are a dead end, which the brief forbids ("No dead control"). **Record it as departure 3:** the light sheet lists included lights, each switchable, and the specification draws it.
- **The status line can point at cards that exist nowhere.** Detectors left out in More ("reading without a room") and rooms without controllable devices still feed the status line ("Patio door open", a leak). The brief makes the line "tappable to the devices concerned", and the jury lists "where each line leads" as undesigned (§5). The target must be a sheet that lists the devices concerned whether or not they have a card. Otherwise, with A3, a tap on "1 Fenster offen" for "Fenster Bad" leads nowhere.

## 3. Numbers for the combined favourite (A0)

The comparison scored option 3 raw. The favourite as combined was never run, so I applied grafts 1 and 2 to option 3's prototype: exact matches plus a compound prefix from five letters, with "hall" and "speicher" removed. The other grafts do not change grown's first layout. Grown fixture:

| | Option 3 raw | Favourite (A0) | Favourite, `list_for_display` mapping |
|---|---|---|---|
| Proposal fires (coverage 0.17) | Flur 4, Bad 5, Kinderzimmer 5 | same | Bad 5, Kinderzimmer 5, Flur 3 |
| Weitere, proposal confirmed | 27 shown, 19 left out | 28 shown, 19 left out ("Livng Room Lamp" no longer matched) | 29 shown |
| Weitere, proposal skipped | 35 shown | 36 shown | – |
| Favourites before use (first 4) | Alles aus, Gute Nacht, Lichter, Livng Room Lamp | Alles aus, Gute Nacht, Lichter, Spots | same |

One correction to comparison §6, graft 2: "Proposal classes already use exact matches only" is not what the prototype does. `propose_rooms` falls back to `term_score(...) >= 0.8` (prototype lines 585–593), which includes the typo and suffix rules. Once those rules are removed, the fallback is just the compound prefix. That is harmless, but the record should say so.

## 4. Checked and true

All sources are at tag 2026.11.3, `https://github.com/home-assistant/core/blob/2026.11.3/homeassistant/…`.

| Claim (comparison or option 3) | Verdict | Source |
|---|---|---|
| Onboarding creates living room, kitchen and bedroom unless an area of that name exists | True | `components/onboarding/views.py` 231–238, `const.py` `DEFAULT_AREAS` |
| `usage_prediction/common_control` needs no admin; per user; cached 24 h | True; returns the current bucket only (D4) | `components/usage_prediction/__init__.py` 21, 31–55 |
| Linked devices share an identifier or connection; child devices are never linked | True; the device list carries `identifiers` and `connections`, so it can be computed locally | `components/config/device_registry.py` 104–147; `helpers/device_registry.py` 752–790 |
| `list_for_display` keys; disabled entities absent | True, but `en` is the merged name (D1) | `helpers/entity_registry.py` 221–229, 330–368 |
| The full entity list is available to non-admins | True | `components/config/entity_registry.py` 38–66 |
| Floor reorder leaves no marker that would tell a deliberate order from creation order | True, so graft 5 cannot be refined from data | `helpers/floor_registry.py` 290–307 |

## 5. Amendments to make part of the decision

| # | Change | Cost |
|---|---|---|
| A0 | Run and record the favourite as combined (section 3); the scores in comparison §5 are for option 3 raw | done here |
| A1 | Entities from `config/entity_registry/list` (or option 2's name rule); main feature = `name` null and `original_name` empty; glossary rows 134 and 139 | about 5× registry payload once per start |
| A2 | Order snapshot plus `moved` ids in every container; room row and favourites keep following use | one field, about 5 lines |
| A3 | Literal proposal trigger; More grouped by room word; New room offers those words; the coverage trigger goes into the handover as a decision to revisit | removes the proposal from grown; about 40 lines for More grouping |
| A4 | Prediction prior fetched once at first sign-in and frozen | about 10 lines |
| A5 | Favourite slot count from the specification (4 in E); drop "camera takes two"; re-check caps | none |
| A6 | Junk words from string resources, like room words | none |
| A7 | A proposal room merges into an area that later covers its word class; its changes go dormant | about 15 lines (only if A3 is rejected) |
| A8 | The rules of D6: `Show` before `AddCard`; key and room rule for linked devices plus a fixture case; light sheet lists included lights (departure 3 from E); the status line target lists devices without cards | specification and about 30 lines |

None of these changes the choice of base. Without A1 and A2, the favourite ships two silent errors: names and rooms lost on renamed entities, and a room row that stops learning after the first drag. Without A3 it ships a departure that the brief's own definition of the grown instance argues against.
