# Layout heuristics and the change model: comparison

Decision: **Self-setup layout heuristics and the change model.** Compared on 2026-12-01 against the three options in this folder, the lab fixtures (`evidence/ha-lab/fixtures/{tidy,grown}`, Home Assistant 2026.11.3), Home Assistant core at tag 2026.11.3, and the jury verdict (`evidence/design/jury-verdict.md`, direction E).

**Favourite: option 3 as the base, with five parts from options 1 and 2 and three parts of option 3 removed** (section 6). Option 3 is the only option that yields a sensible grown home, and that is the brief's measure. The grafts fix its one rule violation (German words in code), its riskiest matching rules, and its gap in keeping Home Assistant the source of truth for rooms.

## 1. Criteria and weights

| # | Criterion | From | Weight |
|---|---|---|---|
| C1 | **Grown home is sensible**: rooms and More on the grown instance, new devices in the right room unprompted | 3.3 "The measure", acceptance 2 and 7 | 25 |
| C2 | **Change model is correct**: new devices appear in place, removed ones vanish *without side effects*, changes survive restarts and Home Assistant renames, reset per card, room, Home and everything | 3.3 first rule, 3.2 edit mode, acceptance 6 | 20 |
| C3 | **Fidelity to the brief's wording and the repository rules**: every 3.3 rule, the glossary, "German exists only in the German string resources" (7), card type never a choice | 3.3, 6, 7 | 15 |
| C4 | **Fit with direction E** as the jury chose it | jury verdict 1, 2.4, 3, 5 | 10 |
| C5 | **Calm and predictable**: nothing moves under the finger, favourites and the room row stay put for a child | 3.1.3, 3.6 | 10 |
| C6 | **Engineering cost**: lines, named parameters, one pattern per concern, no speculative rule | 6, 8 | 10 |
| C7 | **Risk**: wrong placement, a wanted device left out, rules no fixture exercises, dependence on server features | quality bar 5 | 10 |

Scores run from 1 (fails) to 5 (fully met). The weighted total is out of 500.

## 2. Are the options really different?

Yes, on the heuristics, which is most of the decision:
- Option 1 is a fixed precedence table over registry relations, with a room-word list in string resources.
- Option 2 is one plausibility score with a threshold and a word finder that needs no word list.
- Option 3 is Home Assistant's own `home` strategy carried through to one card per device. It adds a lexicon with typo matching, a "left out" state, a proposal triggered by area coverage, and Home Assistant's usage prediction as a fading prior.

On the change model there are only two real variants, and the comparison is made per axis:
- **Ordering:** anchors ("put A after B", option 1) against an order snapshot per container with newcomers inserted after their generated predecessor (options 2 and 3, the same mechanism).
- **Identity:** keys by `DeviceId` (options 1 and 3) against keys by entity id (option 2).

A third ordering model, storing the whole generated layout on the first edit, breaks "only changes are stored", so it is not developed.

## 3. Claims checked against sources

Only the claims that decide the outcome were re-read. Sources are Home Assistant core at tag 2026.11.3 (`https://github.com/home-assistant/core/tree/2026.11.3/…`) and Android's reference documentation.

| Claim | Verdict | Source |
|---|---|---|
| Home Assistant onboarding always creates three areas, so "without any areas" almost never holds on a real home (option 3, section 7) | **True.** `DEFAULT_AREAS = (living_room, kitchen, bedroom)`, created on the user step unless an area of that name exists. The grown fixture shows exactly these three (Wohnzimmer, Küche, Schlafzimmer), holding 11 of 89 devices | `components/onboarding/const.py` 22–26, `onboarding/views.py` 231–238 |
| `list_for_display` omits disabled entities and carries `ec`, `hb`, `en` but no registry id (all options; option 2's F9) | **True.** Keys are `ei`, `pl`, `ai`, `lb`, `di`, `np`, `ic`, `tk`, `ec`, `hb`, `en`, `dp`. So a control key from this list can only be the entity id | `components/config/entity_registry.py` 90; `helpers/entity_registry.py` 221–229, 344–368 |
| Floor order: the 1.3 migration sorted floors, `async_reorder` keeps the user's order | **True, top-down:** the sort key is `-level`, then name. New floors are appended in creation order. Tidy's registry order is therefore Basement (−1), Ground, First, because they were created in that order | `helpers/floor_registry.py` 104–112, 289–307; tidy `floor_registry_list.json` |
| A child device without an area inherits its parent's (options 1–3) | **True** | `helpers/device_registry.py` 4987–5002 |
| Linked devices share a connection or identifier; a child device is never linked (option 1) | **True.** The lab fixtures cannot exercise it: every device uses the `simulated` integration with distinct identifiers (the two TVs: `webos`, `chromecast`) | `components/config/device_registry.py` 104–147 |
| `usage_prediction/common_control` is per user, 30 days of `call_service`, cached 24 h, returns only the current time-of-day bucket (options 1 and 3) | **True** | `usage_prediction/__init__.py` 21, 31–51, 56–77; `common_control.py` 26, 70–74, 122–137 |
| Registry update events reach a non-admin user (all options) | **True** | `auth/permissions/events.py` 30–50 |
| switch_as_x hides the wrapped switch with `hidden_by=integration` (all options) | **True** | `switch_as_x/config_flow.py` 72 |
| A device re-added within 30 days gets its old id back (option 3) | **True**, `ORPHANED_DEVICE_KEEP_SECONDS = 86400 * 30` | `helpers/device_registry.py` 93, 4798 |
| `:app` can read the room words of both languages at once (option 1) | **True.** `Context.createConfigurationContext(Configuration)` exists since API level 17, below minSdk 29 | https://developer.android.com/reference/android/content/Context#createConfigurationContext(android.content.res.Configuration) |
| Prototype headline numbers (More 56 / 50 / 27 cards on grown) | **Reproduced** by re-running each prototype on the fixtures | the three prototypes under `evidence/layout-heuristics/option-*/` |

Option 2 says the 1.3 migration sorts "by level, then name". It sorts by *descending* level. This does not change option 2's own rule, which ignores the registry order.

## 4. Prototypes that settled disputed points

All three ran in a few minutes in `/tmp/zuhause/layout-compare/`, in Python only, without Gradle.

**4.1 Anchors against order snapshots** (`order_models.py`). It uses each option's own apply rule on one container. The generated order is A B C D E. The user drags E behind A, then C to the front, and sees C A E B D.

| Then in Home Assistant | Anchors (option 1, §4.3) | Snapshot (options 2 and 3) |
|---|---|---|
| a new N, generated after B | C A E B **N** D | C A E B **N** D |
| A removed | C B D **E**: E, placed by the user, jumps to the end | C **E** B D |
| B removed | C A E D | C A E D |

Anchors break "removed ones vanish": removing one device moves another device the user had placed. Option 1 states this itself (§4.3, §8.9). Snapshots only drop the removed card. Snapshots are also what E's reset sheet already says: "2 changes: favourites order, one pin" (e/11-edit-home-reset) counts an order as one change.

**4.2 Room order by use** (`use_order_compare.py`). This is option 3's 90-day simulation (two starts a day), extended with option 1's rule and run over five seeds. It counts how often the room row changes order.

| Rule | Order changes in 180 starts (seeds 1, 2, 3, 7, 11) |
|---|---|
| plain ranking | 24, 13, 14, 13, 20 |
| option 1: ⌊log₂(1 + use)⌋ steps | 8, 8, 10, 13, 8 |
| option 3: hysteresis (1.25 × ahead + 4, warm-up 15) | 2, 5, 2, 5, 4 |

Hysteresis is about three times calmer than log steps for about 15 lines more.

**4.3 Option 3's name matching on likely German names** (`probe.py`). This calls option 3's own `match_room` with all 17 lexicon classes as rooms.

| Name | Option 3 assigns | Rule that fired |
|---|---|---|
| Halloween Deko | Flur | compound prefix "hall" |
| Hallenbad Pumpe | Flur | compound prefix "hall" |
| Hausspeicher, Batteriespeicher Ladung (home battery) | Dachboden | suffix "speicher" (≥ 6) |
| Stufe Beleuchtung (step light) | Wohnzimmer | typo of "stube" |
| Officejet Pro | Arbeitszimmer | compound prefix "office" |
| Kinderwagen Ladegerät | Kinderzimmer | compound prefix "kinder" |
| Livng Room Lamp | Wohnzimmer | typo (the intended hit) |
| Badheizkörper | – (a miss) | "bad" is too short for a compound |

The typo and suffix rules buy one hit on grown ("Livng") and cost plausible false hits on common German names. Home-battery "Speicher" names are frequent in PV homes. Option 3's own principle is "precision over recall: More is safe, a wrong room is not". These two rules break it.

## 5. Scores

| Criterion (weight) | Option 1: rule pipeline, anchors | Option 2: plausibility, snapshots | Option 3: HA strategy+, snapshots |
|---|---|---|---|
| **C1 Grown home (25)** | **2.** More holds 56 of 73 cards, grouped under room words. No proposal fires, because the onboarding areas exist (§3) | **2.** More holds 50 of 67. "Make this a room" on name groups helps, but only after the user acts | **4.** The proposal fires at 17 % area coverage. Wohnzimmer 9, Küche 3, Schlafzimmer 5, Flur 4, Bad 4, Kinderzimmer 4; More shows 27 (19 left out). Skipped: More shows 35. Still a long More, which the data cannot avoid |
| **C2 Change model (20)** | **3.** `DeviceId` keys, compaction, a Move that lapses when Home Assistant moves the device (good). But anchors move user-placed cards when an anchor is removed (§4.1) | **3.** Snapshots are correct (§4.1). Keys by entity id orphan a card's changes when its entity id is renamed or a new control outranks the main control (its F9). Never pruned | **4.** Snapshots, `DeviceId` keys, dormant changes that revive within Home Assistant's 30-day id restore, per-entry decoding. A card moved in the app stays there even after the user gives the device an area in Home Assistant (no lapse) |
| **C3 Brief fidelity (15)** | **4.** Literal rules throughout. Room words in `values`/`values-de` meet section 7. Home Assistant's main-feature marker decides the main control | **3.** Literal proposal trigger. Main feature is only a tie-break, so a fan with a light becomes a light, against Home Assistant's own marker. A working light with a hex name gets no card | **3.** German lexicon in `RoomWords.kt` breaks "German exists only in the German string resources". The proposal trigger departs from "without any areas" (justified in §3, but a departure). The multi-relay split is a name-free heuristic that Home Assistant's child devices now cover |
| **C4 Fit with E (10)** | **3.** Favourites show the untrimmed full name; E puts the room on the second line ("Lichter / Wohnzimmer · 55 %", e/04). Anchors count each move, not "favourites order" | **3.** Favourites untrimmed. `Move.Favourites` matches E's "favourites order" | **5.** E's grown renders were drawn from this option's output (direction.md, "the grown layout from the layout-heuristics run, proposal confirmed"). Favourites carry the room name. Per-card, room and Home resets map onto its scopes. The order snapshot is E's "favourites order" |
| **C5 Calm (10)** | **4.** Cards in a room never reorder by use. Room order uses log steps (8–13 changes in 90 days) | **4.** Use snapshot per start, no time of day. Room order has no damping beyond decay | **3.** Hysteresis is the calmest room row (2–5 changes). But local use is weighted by time of day (0.35 off-bucket), so favourites shift between morning and evening |
| **C6 Cost (10)** | **4.** About 1,250 lines (250 mapping, 950 layout, 40 app), few parameters | **5.** About 750 to 870 lines, one table, three weights | **2.** About 1,600 in `:layout` plus 250 mapping and 120 stores; 15 named parameters; time-of-day buckets; a creation-time heuristic for floor order |
| **C7 Risk (10)** | **4.** Conservative matching (exact, compounds from 5 letters). Linked-device merge untested on fixtures | **3.** The word finder misreads some homes (its F7). English-only junk markers. No prediction | **3.** False hits in §4.3. The multi-relay split and the floor-order heuristic are untested. The floor heuristic misreads every install migrated by 1.3 whose floors were created bottom-up as "deliberately ordered" (§3) |
| **Weighted total** | **320** | **305** | **355** |

## 6. Favourite: option 3, combined

**Kept from option 3:**
- the stages S1–S12 (Home Assistant's exclusions, one card per device with the main-feature marker first, S4 absorption of groups, left out, room temperature as the area card computes it, weather slot);
- the proposal trigger: under 50 % of visible cards placed by areas, with the onboarding fact of §3 as its justification;
- order snapshots per container, with newcomers after their generated predecessor;
- `CardKey` by `DeviceId`, dormant changes, per-entry decoding;
- room order by level, then use with hysteresis;
- favourites: pinned, then local use, then Home Assistant's prediction as a fading prior, then plausibility with per-room and per-type caps.

**Taken from option 1:**
1. **Room words live in string resources** (`values/` and `values-de/` string arrays, read through a configuration context per language by `:app`) and reach `:layout` as `List<RoomWord>`. That meets section 7. The lexicon's classes stay those of option 3.
2. **Conservative matching:** exact tokens and word pairs, plus a compound prefix for room words of five or more letters. Option 3's typo rule and suffix rule are dropped (§4.3). "hall" and "speicher" leave the lexicon, because they are short or ambiguous. Proposal classes already use exact matches only.
3. **A placement `Move` lapses** when generation puts the card in a different room than it did when the user moved it (option 1's `generatedRoom`). Home Assistant stays the source of truth for rooms: giving a device an area there wins over an older move in the app.
4. **Linked devices merge** into one card (shared identifier or connection, computed locally from the device list, never for child devices). This is the registry's own statement of "the same device through two integrations". A fixture case must exist before it ships.

**Taken from option 2:**
5. **Floor order is ground-up by level:** 0, 1, 2, …, then −1, −2, …, then floors without a level, then rooms without a floor. Option 3's creation-time heuristic is dropped (§5, C7). The user reorders rooms in edit mode.
6. **The proposal answer is not a change.** It is stored beside the changes, survives every reset, and keeps the confirmed rooms as a fixed set with their words. "Everything" in E's reset sheet therefore never brings the screen back. Option 3 lets an overall reset re-offer it.

**Removed from option 3:**
- the multi-relay split in S2 (child devices are Home Assistant's own split; untested);
- the time-of-day weighting of local use (plain decayed count, half-life 14 days, one snapshot per start or return). Home Assistant's prediction is still used, only as the fading prior, because it is the one real "before any use" signal on a lived-in server;
- the `createdAt` field on `Level`.

**Expected cost:** about 1,350 lines in `:layout`, plus 250 in `HomeMapping.kt` and 120 for the two stores. About 15 fixture tests, including one regression case each for §4.1 and §4.3.

## 7. Where the favourite meets direction E, and where it departs

- **Favourites** show the trimmed name with the room on the second line, as e/04 does.
- **Card sheet** (e/12-edit-room-card, plus A's rows): every changeable property in `CardLayout` carries its generated value beside the changed one, so Name, Icon and Image can show "Automatic: …". The Room row writes a placement `Move`. "Reset card" drops the changes keyed by that `CardKey`.
- **Reset sheet** (e/11-edit-home-reset): the change-count scopes are the reset scopes, namely card, room, Home (room order, favourites order, pins, Home backdrop) and Everything. One order snapshot counts as one change ("favourites order"). Undo restores the previous change list, which works unchanged with this model.
- **Hidden cards** are E's dashed ghosts with Show in the sheet (jury 2.4).
- **Departure 1, left-out cards:** option 3 wanted every left-out card shown dimmed in edit mode. That would put about 19 ghosts into grown's More. Instead, left-out cards surface through Add card, which in E already searches "including the ones not shown automatically" and shows each result's room (e/13). Only a left-out *room* appears as a ghost room card in edit mode, so Show can bring it back. Reason: reduced (3.1.2), and edit mode stays legible.
- **Departure 2, the proposal screen:** the jury's list (section 5) asks for "the skippable room-proposal screen when there are no areas". This decision shows it also when areas cover less than half the cards, as on grown. The specification must design it with one main action (confirm), so that acceptance 1 (at most two taps to a light) still holds. Favourites on grown hold "Wohnzimmer Lichter".
- **Groups:** the "fewer than 7 cards means one untitled group" threshold and E's merged group titles belong to the design specification. `:layout` delivers the groups and their order.
- **Sizes:** the generated size per card type and the allowed sizes per type (jury 4.15: Large only where it shows more) come from the specification as a table that `:layout` reads.

## 8. For the lead, and for the agent who argues against the favourite

**Readings of the brief that the user should be able to revisit** (record in the handover):
1. The proposal trigger is "areas place under half the cards", not literally "without any areas".
2. Name trimming is leading *or trailing*. All three options ask for it; the glossary says "leading".

**Glossary changes needed first:**
- the Room proposal row (trigger);
- the Name row (trailing);
- Auxiliary control (also domains self-setup never shows);
- new rows: left out, card key, dormant, room word, proposal answer, likely favourites.

**Weak points to attack:**
- More still shows 27 to 35 cards on grown.
- Absorbed group members are reachable only through the light sheet, which must list them (option 3, section 7).
- The prediction prior still follows the time of day before local use exists.
- The hysteresis parameters come from one synthetic household.
- The linked-device merge is untested against real integrations.
