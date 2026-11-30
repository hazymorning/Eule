# Glossary

Fixed in phase 0, 2026-11-30. It binds class, function, file, package and resource names, string keys, UI copy, tests, CI files and commit messages in `/home/user/Eule`.

Brief, section 6: "**One name per concept, everywhere.** Fix a glossary in phase 0 and extend it only deliberately. The same word names a concept in classes, functions, files, resources, string keys, tests and commits. Home Assistant vocabulary (area, entity) stays inside `:ha-client`, mapped at one boundary. Suffix conventions are decided once. A consistency sweep over the whole codebase ends every phase."

**Rules for using it**
- Use the term exactly as the Term column spells it. A word in the Forbidden column never names that concept in our code, keys, copy, tests or commits. It may appear only as the name of an external API (Kotlin, Android, Compose, Navigation 3, kotlinx), and Home Assistant words may also appear inside `:ha-client` (section 2).
- **Spelling is British** in everything we name: identifiers, keys, English copy and commits (colour, favourite, centre). This follows the brief, and one spelling keeps the sweep a plain search. External names keep their own spelling (`Color`, `colorScheme`, HA `rgb_color`).
- The product name lives only in the string `app_name`. No type, file, key or token is named after it. The package is the exception, because the brief fixes it.
- **Adding a term:** if a word is missing, add its row here first, with a workspace commit "Add <term> to glossary", and only then use it. Feature code never invents a name. A rename means changing the glossary and sweeping the codebase in the same phase.
- **Phase-end sweep:** search the whole repository for every Forbidden word that appears outside its allowed place, and for every Home Assistant term from section 2 outside `:ha-client`.

## 1. Product concepts

| Term (code form) | Meaning | German UI | Forbidden |
|---|---|---|---|
| **Home** (`Home`, `HomeScreen`) | The household as the app shows it (the rooms, devices, controls and weather of one server); also the name of the first screen | Zuhause | dashboard, overview, main screen, start screen, house |
| **Header** (`HomeHeader`, `RoomHeader`) | Top of Home: greeting and status line. Top of a room: its name and room light | – | hero, banner, top bar |
| **Greeting** (`Greeting`, `TimeOfDay`: Morning, Afternoon, Evening, Night) | The small time-of-day salutation in the Home header | copy only ("Guten Abend") | welcome, salutation, daypart |
| **Status line** (`StatusLine` made of `StatusPart`) | One line saying what is on or open ("4 lights on · Patio door open"); each part opens the devices concerned. It is **quiet** when nothing is ("All quiet") | – | summary, subtitle, alert, notification; "status" for anything else |
| **Room** (`Room`, `RoomId`) | A place in the home that holds cards. It is generated from an area, proposed from device names, or created in edit mode | Raum | area, zone, space, location |
| **Level** (`Level`) | The storey a room is on (from a floor). It orders rooms | Etage (if ever shown) | floor, storey, story |
| **"More" room** (`RoomId.More`) | The room for devices that have no area and match no room by name | Weitere | other, misc, unassigned, default room, uncategorised |
| **Room card** (`RoomCard`) | A room's large card on Home: the backdrop image shown sharp, the name, the room temperature, the lights-on count and the room-light switch | – | room tile, preview |
| **Room row** (`RoomRow`) | Home's row of room cards that slides sideways, with the next card showing | – | carousel, pager, strip, slider |
| **All rooms** (`AllRoomsScreen`) | A grid of every room, one tap from Home, offered from about six rooms | Alle Räume | room list, room grid, overview |
| **Room light** | All of a room's lights operated together: the switch on the room card, and the switch and brightness at the top of the room | Licht | master switch, all lights, light group, room controls |
| **Room temperature** | The temperature shown for a room, when the server names a temperature source for it | – | room climate |
| **Group** (`Group`, `GroupId`) | A titled set of cards inside a room, either generated ("calm groups") or created by the user. It is not a Home Assistant group (see **Includes**) | Gruppe | section, category, cluster, block |
| **Details sheet** (`<CardType>Sheet`) | The sheet over a room that holds a card's further settings, such as light colour and colour temperature. There is no third level | – | dialog, popup, modal, detail screen, bottom sheet (except as an API name) |
| **Settings** (`SettingsScreen`) | Connection, sign-out, version and update. Nothing else | Einstellungen | preferences, options, configuration |
| **Card** (`<CardType>Card`) | One tile that shows and operates one control with its whole surface. "Card" on its own always means this, never a room card | Kachel | tile, widget, item, cell, button |
| **Card type** (`CardType`: Light, Switch, Climate, Cover, Media, Scene, Sensor, Detector, Lock, Camera, Generic) | What a card is. It follows from its control and is never chosen. Scene covers scenes and scripts. Sensor shows a value. Detector shows whether a door or window is open or motion is detected. Camera shows a still | – | card kind, template, variant |
| **Card size** (`CardSize`: Small, Wide, Large) | The three sizes a card can take | klein, breit, groß | span, medium, big, S/M/L |
| **Favourite** (`Favourite`) | A card in Home's favourites, operable in place. Favourites fill from use, with pinned cards first. Before any use, they show the most plausible candidates | Favorit, Favoriten | star, bookmark, shortcut, quick access, frequent, recent |
| **Pin** (`pin`, `unpin`, `isPinned`) | Keeping a card among the favourites, ahead of the ones ranked by use | Anheften, Lösen | star, stick |
| **Use** (`useCount`) | One operation of a card by the user, counted on the phone. Use ranks favourites and rooms | – | usage, frequency, popularity, hits, analytics |
| **Device** (`Device`, `DeviceId`) | A physical unit in the home with one or more controls (from a Home Assistant device). It never means the phone | Gerät | accessory, thing, product, appliance, node |
| **Phone** | The Android device the app runs on | – | device (for the phone), handset |
| **Control** (`Control`, `ControlId`) | One thing the app can show or operate, from one Home Assistant entity: a light, a switch, a temperature sensor, a door contact, a scene. It never means a UI widget | – | entity, function, feature, point, channel, item |
| **Main control** (`Device.mainControl`) | The control that stands for its device on the device's card (the brief's "main function") | – | primary control, main function, master, default entity |
| **Kind** (`ControlKind`) | What a control is or measures within its card type: door, window, motion, temperature, humidity, outlet and so on (from the device class) | – | class, device class, category, subtype |
| **Capabilities** (`Capabilities`) | What a control can do: dim, colour, colour temperature, position, tilt and so on | – | features, supported features, traits, abilities |
| **Auxiliary control** (`Control.isAuxiliary`) | A control that self-setup leaves out: a diagnostic, configuration or hidden entity. It is never generated onto a card but can be found through Add card | – | diagnostic, config, hidden, internal, secondary |
| **Includes** (`Control.includes`) | The controls that another control operates as one: a Home Assistant group's members, or the switch behind a light. Self-setup merges such **duplicates** into one card | – | members, children, wrapped; group (for this meaning) |
| **Name** (`name`) | What the app shows for a room, device, control or group: the user's rename if there is one, else Home Assistant's name, with a leading room name trimmed | Name | label, title, friendly name, alias, display name, caption |
| **Icon** (`icon_<name>` drawables) | One icon family at one stroke weight, chosen from card type and kind, and changeable in edit mode. Home Assistant's `mdi:` icons are never shown | Symbol | glyph, pictogram, emoji; symbol (in code) |
| **State** (`ControlState`) | A control's current condition as Home Assistant reports it: on, off, a value or a position, or unavailable or unknown | – | status, reading; condition (weather only) |
| **Unavailable** (`ControlState.Unavailable`) | Home Assistant cannot get the control's state, for example because the device is unreachable or the integration is not loaded. The card says so and cannot be operated | Nicht erreichbar | offline, dead, disconnected, missing, error |
| **Unknown** (`ControlState.Unknown`) | Home Assistant has no value for the control | Unbekannt | empty, null, n/a, undefined |
| **Command** (`Command`) | What a tap asks Home Assistant to do to one or more controls: turn on, set brightness, open, lock, run and so on | – | action, service, call, request, intent, operation |
| **Pending** (`isPending`) | A command's effect is already shown (within 100 ms) but Home Assistant has not confirmed it yet | – | optimistic, loading, busy, waiting, syncing |
| **Error** (`error`) | A command did not take effect: the card returns to the real state and says why. Also used for a screen that cannot show its content | copy says why | failure, problem, issue |
| **Brightness**, **colour**, **colour temperature** | How bright a light is, its colour, and its white tone. Colour and colour temperature are set in the light sheet | Helligkeit, Farbe, Farbtemperatur | level, dim, intensity; rgb, mired, warmth |
| **Still** | The image a camera card shows. It is refreshed, never live | – | snapshot, thumbnail, stream, live view |
| **Tap**, **long press**, **hold** | A tap operates a card. A long press anywhere opens edit mode. Hold (pressing until it completes) is the only way to operate a lock | – | click (except `onClick`), press, long tap |
| **Backdrop** (`Backdrop`) | What fills the screen behind Home or a room: a backdrop image or a generated backdrop. It is soft and toned behind controls, and sharp only on the room card and at the top of the room | Hintergrund | background (except `Modifier.background`), wallpaper, hero, scenery |
| **Backdrop image** | A photo the user picked with the system photo picker, cropped and stored on the phone. Its starting value is the area picture from Home Assistant | Bild | picture, photo (except "photo picker"), cover image |
| **Generated backdrop** | The calm backdrop computed for each room when there is no image. This is the normal case and is designed first | – | default backdrop, fallback, placeholder, gradient |
| **Palette** (`Palette`) | The colours for every colour role, derived from one backdrop, in light and dark | – | theme, scheme, colour scheme (except the Material API), swatches |
| **Colour role** | A named slot in the palette, such as surface or on-surface, that components use | – | colour slot |
| **Tone** | One lightness step of a tonal ramp in the palette algorithm | – | shade, tint |
| **Accent** (`accent`) | The one app-wide colour, chosen by the user. It marks active state and the main action, nothing else | Akzentfarbe | primary, highlight, tint, brand colour, theme colour |
| **Warning colour** | The fixed colours used for warnings. They are never derived and never the accent | – | alert colour, danger colour |
| **Contrast guarantee** | Legibility is computed, not assumed: 4.5:1 for text, 3:1 for large text and essential icons, measured against the rendered backdrop at its worst spot, in light and dark | – | readability check |
| **Theme** | Light or dark, following the system's dark theme (`isSystemInDarkTheme()`) | – (system setting) | dark mode, night mode (except the `night` resource qualifier) |
| **Main action** | The single most important button on a screen or sheet, and the only one in the accent | – | primary action, CTA |
| **Main touch target** | 64 dp, for whatever operates a card, the room light or a sheet. Everything else gets the 48 dp **touch target** | – | hit area, tap area, primary target |
| **Room transition** | The room card growing into the room: its image becomes the backdrop, the name travels and the palette shifts. The back gesture reverses it under the finger | – | hero animation, zoom, expand; shared element (except the Compose API) |
| **Back gesture** | System back, including predictive back | – | swipe back |
| **Self-setup** (`SelfSetup`) | Computing the generated layout from what Home Assistant knows. It lives in `:layout` | – | onboarding, wizard, auto-config, auto-layout; setup (on its own) |
| **Layout** (`HomeLayout`) | What the app arranges: rooms and their order, groups, cards with their size and order, favourites, names, icons and backdrops. It is always the generated layout plus changes. The type is called `HomeLayout` because Compose already has `Layout` | – | dashboard, configuration, arrangement |
| **Generated layout** | What self-setup yields for the current Home Assistant content, before any changes. Users see it called "automatic" | Automatisch | default layout, auto layout, original layout, base layout |
| **Change** (`LayoutChange`) | One stored user edit. Only changes are stored, so new devices appear in place and removed ones vanish. "Change" on its own always means this | – | override, diff, patch, delta, customisation, modification; edit (as a noun) |
| **Edit mode** (`isEditing`) | The one mode, opened by a long press anywhere, that can change and reset everything automatic | Bearbeiten (to leave: Fertig) | customise mode, arrange mode, jiggle mode, configure |
| **Edit verbs** (one `LayoutChange` subtype each) | move, resize, hide, show, rename, set icon, set image, add card, create room, create group, pin, unpin, set backdrop, set accent | Verschieben, Größe ändern, Ausblenden, Einblenden, Umbenennen, Symbol ändern, Bild ändern, Kachel hinzufügen, Raum erstellen, Gruppe erstellen, Anheften, Lösen, Hintergrund wählen, Akzentfarbe wählen | delete or remove (for hide), customise |
| **Hide** | A change that keeps a card, group or room out of view. It is undone by show or reset and never touches Home Assistant | Ausblenden | remove, delete, archive, disable |
| **Reset** | Dropping changes so that the generated layout shows again, for one room or overall | Zurücksetzen | undo, revert, restore, clear |
| **Add card** | Searching every control, auxiliary ones included, and placing its card in a room | Kachel hinzufügen | add entity, add device, add widget |
| **Assign** | Self-setup placing a device that has no area into a room by its name | – | sort (only for ordering), classify, match, bucket |
| **Room proposal** (`RoomProposalScreen`) | When there are no areas at all: the one screen of rooms proposed from device names, which the user can confirm or skip | Vorschlag | wizard, suggestion, setup screen, onboarding |
| **Moment** (after the beta) | A saved state of a room, to bring back later. The word is reserved: nothing is named "moment" until it is built | Moment | scene, preset, snapshot, mood |
| **Server** (`Server`) | The user's Home Assistant. There is exactly one | – (copy says "Home Assistant") | instance, hub, backend, host, hass |
| **Home name** | The name the server gives the home. It is shown when the server is found | – | location, location name, server name |
| **Discovery** | Finding the server on the local network | Suchen | scan, browse, lookup; zeroconf and mDNS (outside `:ha-client`) |
| **Address** (`Address`) | Where the server is reached: the **internal address** at home and the **external address** from anywhere. The app switches between them by itself, and an entered address always works | Adresse | URL, host, endpoint, base URL, link |
| **Cleartext** | Plain-http traffic to a local server, allowed in the safest workable way. This is Android's own term | unverschlüsselt | insecure, unsafe, http mode |
| **Connect** (`ConnectScreen`) | The first run: find or enter the server, then sign in | Verbinden | setup, onboarding, login, pairing |
| **Sign-in** (`SignIn`, `signIn`) | Home Assistant's own sign-in flow in the browser. Also its stored result: the server address plus the access and refresh tokens | Anmelden | login, log in, authenticate, authorise, credentials; auth (outside `:ha-client`) |
| **Sign-out** (`signOut`) | Revoking the tokens and forgetting the server | Abmelden | logout, log out, disconnect, unlink |
| **Access token**, **refresh token** | Always written in full, because "token" on its own means a design token. They are encrypted on the phone, refreshed, and revoked on sign-out | – | token (on its own), key, password, session |
| **Connection** (`Connection`: Connected, Reconnecting, Offline) | The one live link to the server. Reconnecting means the link was lost and the app is retrying by itself. Offline means the phone has no network | Verbindung | session, link, online; socket (outside `:ha-client`) |
| **Notice** | The discreet line shown while the connection is not Connected. The screen itself stays | – | banner, toast, snackbar, alert, note |
| **Last known state** | The home as last seen, stored on the phone and shown at once on a cold start | – | cache, offline data, snapshot |
| **Loading**, **empty** | Loading means there is nothing to show yet; the first screen never shows a spinner. Empty means the server has nothing this app shows | – | blank, no data |
| **Weather** (`Weather`) | The current weather and forecast from the server's weather entity. If there is none, weather is absent and leaves no gap | Wetter | climate, meteo |
| **Current weather**, **forecast** (`Forecast`), **condition** (`WeatherCondition`) | The weather now; the weather ahead, hourly and daily; and the condition (sunny, cloudy, rainy and so on), mapped one to one from Home Assistant | Jetzt, Vorhersage | today, outlook, prediction; status or state (for condition) |
| **Update** | The app replacing itself with a newer version: check, download, verify, install. "Update" on its own means only this | Update | upgrade, OTA, patch; update (for state changes or refreshes) |
| **Update manifest**, **update address** | The manifest is the file that names the newest version, its download and its checksum. The update address is where it is fetched from: the repository's releases, otherwise a configured address | – | feed, release info, update URL |
| **Version** | The app's version name and version code, shown in Settings | Version | build, release |
| **Tidy instance**, **grown instance** | The two scripted Home Assistant setups used for testing. "Instance" means only these | – | clean, dirty, demo, small, big |
| **Catalog** | The debug-only rendering of every component in every state, size, theme and backdrop | – | gallery, showcase, storybook |
| **Token**, **token check** | A token is a named design value in `:design`: a colour role, text style, spacing, radius, stroke, icon size, elevation, blur, scrim, touch target, duration, easing or spring. The token check is the build check that rejects raw values outside `:design` | – | constant, magic number, dimen; style (on its own) |
| **Text style** | One named style of the one type family: size, line height, weight and tracking | – | font style, type scale; typography (except the Material API) |
| **Render** | A PNG of a real screen or component made by the render harness. Renders are looked at, never compared | – | screenshot (emulator runs only), snapshot, golden |
| **Render harness** (`RenderHarness`, `:app:render`) | The tool that makes renders: `app/src/testDebug/kotlin`, package `render`, run only by `:app:render`. It is a tool, not a test: it asserts nothing, and `check` only compiles and analyses it | – | test (for the harness), screenshot test, snapshot test |
| **Specimen** (`Specimen`, `specimens`) | A screen or component registered with the render harness under a name, with named states. Each state turns the live home into what is rendered. A specimen is not a navigation destination, so it never takes the `Screen` suffix | – | render screen, render target, preview, sample |
| **Emulator run** | The release APK running through scripted scenarios on a CI emulator (the brief's "device run") | – | device run (because "device" means a home device), e2e |
| **Scenario** (`<Subject>Scenario`, run by `ScenarioRule`) | One scripted path through the release app in an emulator run, against the tidy or grown instance. It is measured first, then recorded once and ends with a screenshot | – | test (for a scenario), journey, flow, e2e |
| **Frame statistics**, **dropped frame** | What an emulator run reports per scenario: time to first frame, frame CPU time percentiles, and how many frames went over their deadline. A dropped frame is one over its deadline | – | jank, stutter, fps |
| **Startup profile** (`StartupProfileGenerator`) | The profile, generated in an emulator run and committed under `app/src/release/generated/baselineProfiles/`, that puts startup code first in the DEX and has it compiled ahead of time | – | warm-up; baseline profile (except plugin, task and file names) |
| **Release**, **release keystore** | A release is a GitHub release `v<version name>` carrying one signed APK; it carries a version and is not one. The release keystore is the one key that signs every release. It lives in the draft release `release-keystore`, never in a repository | – | deploy, ship; build (for a release) |

## 2. Home Assistant vocabulary and its boundary

**The boundary.** `:ha-client`'s public API uses only section 1 terms; explicit API mode forces every public declaration to be marked public on purpose. Home Assistant terms live in `internal` types in the package `io.github.hazymorning.zuhause.haclient.protocol`. One internal file, `haclient/HomeMapping.kt`, is the only place where Home Assistant terms become app terms, and where a `Command` becomes a `call_service` message. No word from the left column appears in `:layout`, `:design`, `:app`, string resources, UI copy, tests outside `:ha-client`, or commit messages about those modules.

**Wire names, not prose names.** Home Assistant's documentation and UI renamed "services" to "actions" in 2024.8. The WebSocket command, however, is still `call_service` with the fields `domain`, `service`, `service_data` and `target`. `:ha-client` uses the wire names, so in our code "action" never names a Home Assistant thing.

| Home Assistant term (wire) | In Home Assistant | App term | Mapping at the boundary |
|---|---|---|---|
| area (`area_id`; area registry: `floor_id`, `picture`, `temperature_entity_id`, `humidity_entity_id`) | A grouping that "represents a room or space in your home"; areas sit on floors | Room | Becomes a room only if it has a control that is not auxiliary. `picture` is the backdrop image's starting value. `temperature_entity_id` gives the room temperature |
| floor (`floor_id`, `level`) | Groups areas like the physical floors of a house | Level | `level` orders rooms. The floor's name becomes the level's name |
| device (`device_id`, `name_by_user`, `name`, `area_id`, `disabled_by`) | "A physical device with its own control unit, or a service" | Device | The device's area is the default room for its controls. Disabled devices are dropped |
| entity and its registry entry (`entity_id`, `device_id`, `area_id`, `entity_category`, `hidden_by`, `disabled_by`, `platform`) | "A sensor, actor, or function" | Control | An entity's own `area_id` overrides its device's. `entity_category` `diagnostic` or `config`, or `hidden_by`, makes the control auxiliary (`hidden` in the display list). `disabled_by` means no control at all |
| entity_id (`light.kitchen`) | `<domain>.<object_id>` | ControlId | Opaque outside `:ha-client`; never parsed for meaning elsewhere |
| domain | An integration's identifier, also the first part of an entity_id | CardType | Combined with device class and capabilities to give the card type. The string itself never leaves `:ha-client` |
| device_class | What a sensor or binary sensor detects | Kind | |
| state (`state.state`; `unavailable`, `unknown`) | "The information of interest of an entity" | State (`ControlState`) | `unavailable` becomes Unavailable and `unknown` becomes Unknown |
| attributes | A dictionary that comes with the state | fields of `ControlState` and `Capabilities` | Attribute names never leave `:ha-client` |
| supported_features, capability attributes | What an entity supports | Capabilities | |
| unit_of_measurement | The unit of a value | unit | Same word |
| friendly_name; registry `name`, `original_name` | The entity's names | Name | |
| icon (`mdi:…`) on areas, floors, entities | Material Design Icons | – | Not used: the app has one icon family of its own |
| service / action (`call_service`: `domain`, `service`, `service_data`, `target`) | "An action makes Home Assistant do something" | Command | `target` always lists the controls' `entity_id`s, never `area_id`, `floor_id` or `label_id`, because a room is not an area |
| `subscribe_entities` (events with `a` add, `c` change, `r` remove) | The state subscription that the frontend's own client library uses | changes of `ControlState` | |
| group (members listed in the attribute `entity_id`); switch_as_x (the wrapped switch is `hidden_by` integration) | Several entities, or a wrapped one, acting as one | Includes | |
| registries (`config/area_registry/list`, `…floor_registry…`, `…device_registry…`, `config/entity_registry/list_for_display`, `…label_registry…`) | Home Assistant's records of all of the above | – | Read and followed only inside `:ha-client`; their result is the `Home` |
| config entry, integration, platform | How an entity got into Home Assistant | – | May inform Includes (for example the platforms `group` and `switch_as_x`); never leaves `:ha-client` |
| label | Groups elements "irrespective of their physical location or type" | – | Not used in the beta |
| scene, script (domains) | Saved states, and saved lists of steps | CardType.Scene | |
| weather entity; `weather/subscribe_forecast` (`forecast_type`: `daily`, `hourly`, `twice_daily`); conditions (`sunny`, `clear-night`, …) | | Weather, Forecast, WeatherCondition | |
| `location_name`, `internal_url`, `external_url` (from `get_config` and the zeroconf properties) | | home name, internal address, external address | |
| zeroconf `_home-assistant._tcp.local.` | | Discovery | |
| auth (`auth_required`, `auth`, `auth_ok`, `auth_invalid`), `access_token`, `refresh_token` | | Sign-in, access token, refresh token | `auth_invalid` after a failed refresh means the sign-in is gone, and the app returns to Connect |
| context, message `id`, `event`, `result` | | – | Protocol only |
| zone, person, automation, dashboard; card (Home Assistant's dashboard card) | | – | Not used. Home Assistant's "card" is not our card |

## 3. Naming conventions (decided once)

| Subject | Rule | Example |
|---|---|---|
| Composables | A PascalCase noun built from glossary terms. The role suffixes form a closed set. `Screen` marks a navigation destination, and there are exactly these: Connect, RoomProposal, Home, Room, AllRooms, Settings. `Sheet` marks a details sheet. `Card` marks a card or room card. Every other composable is the noun alone; if that noun is also a domain type, it is prefixed with its screen. Edit mode is a mode of `HomeScreen` and `RoomScreen`, not a screen of its own | `RoomScreen`, `LightSheet`, `LightCard`, `RoomCard`, `StatusLine`, `HomeWeather` |
| Composable parameters | `modifier` is the first optional parameter. Event lambdas are `on<Verb>`, using glossary verbs. Hoisted state is `<Composable>State`, created by `remember<Composable>State()`. CompositionLocals are named `Local<Value>`. The design system's provider is `AppTheme` | `onToggle`, `onBrightnessChange`, `RoomRowState`, `LocalPalette` |
| Immutable UI state | `<Screen>UiState`, plus `<Part>UiState` for parts of a screen; immutable data classes or sealed types. `UiState` follows Android's spelling, which is the one exception to Kotlin's rule for two-letter acronyms | `HomeUiState`, `CardUiState` |
| Type that holds and changes screen state | `<Screen>ViewModel`, an `androidx.lifecycle.ViewModel`, one per screen. It exposes `uiState`. Its public functions are glossary verbs without an `on` prefix | `RoomViewModel.toggle(id)`, `.setBrightness(…)`, `.move(…)`, `.reset()` |
| Navigation 3 keys | `<Screen>Key`, `@Serializable`, implementing `NavKey`. Navigation 3's own `Scene` APIs stay in the one navigation file, so that "scene" otherwise means only the card type | `HomeKey`, `RoomKey(roomId)` |
| Domain types (`:ha-client` public API, `:layout`) | Glossary nouns with no suffix. Ids are `<Concept>Id` value classes. Variants are sealed types, or enums with PascalCase entries | `Room`, `Control`, `ControlState.Unavailable`, `Command`, `HomeLayout`, `LayoutChange.Resize`, `RoomId` |
| Persistence types | `<Concept>Store` for whatever reads and writes stored data. A stored shape that differs from its domain type is `<Concept>Record`. Files on disk are named `snake_case.json` | `LayoutChangeStore`, `SignInStore`, `HomeStore` (last known state), `UseStore`, `layout_changes.json` |
| Home Assistant protocol types | A WebSocket frame is `<Type>Message`: Home Assistant's `type` in PascalCase, with a leading `config/` dropped. A nested payload is `<HaName>Json`. Properties are camelCase with `@SerialName("snake_case")`. Everything is `internal`, in `haclient.protocol` | `AuthOkMessage`, `CallServiceMessage`, `SubscribeEntitiesMessage`, `AreaRegistryListMessage`, `WeatherSubscribeForecastMessage`, `ResultMessage`, `AreaJson`, `EntityJson`, `CompressedStateJson`, `TokenJson` |
| "Home Assistant" in identifiers | Always spelled out, never `Ha`, `HA` or `Hass`. The abbreviation exists only in the fixed module `:ha-client` and its package `haclient` | `HomeAssistantClient` |
| String resource keys | `<scope>_<element>[_<variant>]` in lowercase snake_case. The scope is one of `app`, `connect`, `proposal`, `home`, `status`, `room`, `all_rooms`, `card`, `sheet`, `edit`, `weather`, `connection`, `settings`, `update`. A key names its slot, not the English words, so copy changes never rename keys. Content descriptions end in `_description`. Plurals follow the same pattern. Arguments are positional (`%1$s`). English (British) goes in `values/strings.xml`, German in `values-de/strings.xml` | `home_status_quiet`, `room_more_name`, `card_unavailable`, `edit_hide`, `connection_notice_reconnecting`, `settings_sign_out`, `status_lights_on` (plurals), `card_lock_description` |
| Other resources | Every icon is `icon_<name>`, including `icon_launcher`. Colours, dimensions and text styles exist only as Kotlin tokens in `:design`. Resource XML holds none, except what the platform needs before Compose runs (the launcher icon and the window theme) | `icon_light`, `icon_door` |
| Kotlin files | Named after their single top-level type or main composable. A file of top-level functions is named after its subject. There are no `Utils.kt`, `Extensions.kt` or `Common.kt` files | `HomeScreen.kt`, `HomeViewModel.kt`, `HomeMapping.kt`, `SelfSetup.kt` |
| Tests | Only in `src/test/kotlin` of `:ha-client`, `:layout` and `:design` (for the contrast guarantee). Test classes are `<Subject>Test`. Test functions are backtick sentences in the present tense that state a behaviour; regression tests follow the same rule and carry no ticket numbers. Fixtures are `src/test/resources/<tidy or grown>/<command>.json`, named after the Home Assistant command they record | ``SelfSetupTest.`grown instance without areas proposes rooms from device names` ``, `grown/area_registry_list.json` |
| Gradle modules (fixed) and packages | `:ha-client` uses `io.github.hazymorning.zuhause.haclient` for the public API and `.protocol` for internal types. `:layout` uses `….zuhause.layout`, flat. `:design` uses `….zuhause.design` for tokens and theme, plus `.component` and `.palette`. In `:app`, the namespace and root package are `io.github.hazymorning.zuhause`, holding `App`, `MainActivity`, navigation and wiring; the feature packages are `connect`, `home`, `room`, `allrooms`, `card` (cards and their sheets), `edit`, `settings` and `update`; the catalog is in the debug source set, package `catalog`. Package names are lowercase with words joined. Dependencies run `:app` → `:layout` → `:ha-client`, and `:app` → `:design` | `io.github.hazymorning.zuhause.card.LightCard` |
| Emulator run module and workflows | `:emulator-run` (`com.android.test`, never shipped) uses `io.github.hazymorning.zuhause.emulatorrun`, flat. One class per scenario, `<Subject>Scenario`, with one function per instance (`tidy`, `grown`); names are camelCase because DEX before API 30 forbids spaces. The Tests row does not apply: scenarios are not tests. Workflows are named after their term: `check.yml`, `emulator-run.yml`, `release.yml` | `ColdStartScenario.tidy`, `StartupProfileGenerator.startup` |
| Commit messages | `<Verb> <object>`: one line in English, imperative, at most 60 characters, no full stop. The verbs are Add, Remove, Fix, Rename, Move, Replace, Simplify, Split, Bump (for versions) and Tune (for token values). The object uses glossary terms. Product words (update, change, reset, hide, pin, merge) appear only as nouns in their glossary meaning. No prefixes, scopes, issue numbers or trailers | `Add light card`, `Fix reconnect after access token refresh`, `Tune room transition spring`, `Bump Compose BOM to <version>` |
| Banned words in names | `Manager`, `Helper`, `Util`/`Utils`, `Wrapper`, `Base`, `Impl`. Also `Data`, `Info`, `Handler`, `Processor`, `Controller` (it clashes with Control), `Service` (Android's service and Home Assistant's), `Repository` (it means the git repository), `Provider`, `Factory`, `Dto` (use `Json`), `Model` (except in `ViewModel`), `Item`, `Common`, `Core`, `Misc`, `Shared`, and `I`-prefixed interfaces. An exception needs a stated need, recorded here as a row first | – |

## Open points owned elsewhere

1. **Lock card gesture.** A long press anywhere opens edit mode, but a lock is operated only by hold. The design specification decides how the two coexist on a lock card.
2. **What `ControlId` contains.** If it holds the entity_id, renaming an entity in Home Assistant orphans the stored changes for it; if it holds the registry id, entities without a registry entry have none. The owner of `:ha-client` decides. The name `ControlId` stays either way.
3. **State holder.** The `ViewModel` row assumes that the state-model decision keeps `androidx.lifecycle.ViewModel`. If it does not, that row changes deliberately, and there is still exactly one suffix.
4. **German words.** The German UI words are first choices. The native German copy pass changes them here first, then in `values-de`.
5. **Module dependencies.** The direction above is my reading of brief section 6, which lists the modules without stating it.

## Sources (read 2026-11-30)

The exact lines relied on are in `evidence/glossary/sources.txt`.
- Home Assistant core source (branch `dev`): `helpers/area_registry.py`, `helpers/floor_registry.py`, `helpers/device_registry.py` and `helpers/entity_registry.py` for fields, `EntityCategory`, `RegistryEntryHider` and `RegistryEntryDisabler`; `const.py` for `STATE_UNAVAILABLE` and `STATE_UNKNOWN`; `components/websocket_api/commands.py` for `call_service` and `subscribe_entities`; `components/weather/websocket_api.py` and `const.py`; `components/zeroconf/`; `core_config.py`; `components/group/light.py`; `components/switch_as_x/config_flow.py`. https://github.com/home-assistant/core
- The frontend client library's state subscription: https://github.com/home-assistant/home-assistant-js-websocket/blob/master/lib/states.ts. The frontend's registry display entry: https://github.com/home-assistant/frontend/blob/dev/src/data/entity/entity_registry.ts
- Home Assistant developer docs, which now redirect from developers.home-assistant.io: https://contributors.home-assistant.io/core/integrations/area-registry/, …/device-registry/, https://contributors.home-assistant.io/core/entities/registry/, https://contributors.home-assistant.io/core/internals/websocket-api/
- https://www.home-assistant.io/docs/glossary/, https://www.home-assistant.io/docs/configuration/state_object/, https://www.home-assistant.io/blog/2024/08/07/release-20248/ (services renamed to actions)
- Android: https://developer.android.com/topic/architecture/ui-layer (UiState naming, ViewModel); https://developer.android.com/guide/navigation/navigation-3/basics and …/save-state (keys, `NavKey`, `Scene`, back gesture); https://developer.android.com/guide/topics/resources/string-resource; https://developer.android.com/develop/ui/compose/designsystems/material3 (dark theme); https://developer.android.com/training/data-storage/shared/photo-picker
- Kotlin: https://kotlinlang.org/docs/coding-conventions.html (file names, packages, acronyms, backtick test names, "avoid Manager, Wrapper, Util")
- Compose: https://github.com/androidx/androidx/blob/androidx-main/compose/docs/compose-api-guidelines.md and compose-component-api-guidelines.md (PascalCase nouns, `remember…`, `…State`, `Local…`, `…Defaults`)
