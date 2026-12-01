# App core: live check

2026-12-01, dev c7f2cd2 (`local/app-core`, 5 commits from 8d097c3). The `:app` core without screens: `App`, `AppState`
and its reducers, `Store<T>` with `Encryption` (Android Keystore) for `sign_in.json` and `revocations.json`, the five
stores and their writers (`StoredFiles.kt`), `PhoneRoutes` and `Discovery` (`connect/`), the `ACCESS_LOCAL_NETWORK`
state, `SetupWords` from `room_words.xml` in English and German, `card/CardSizes.kt`, the generation and re-rank flow,
`App.send`, `change(step)`, `undo`, `signOut`, and `BackdropImages` wired in. `MainActivity` still shows the empty
`HomeScreen`; it now holds the first frame until `isRestored` and calls `start()`/`stop()`.

## How to reproduce

```
cd /home/user/Eule   # instances running: python3 home-assistant-instances/instances.py start all
flock /tmp/zuhause-gradle.lock ./gradlew :app:liveCheck
```

`app/src/testDebug/kotlin/io/github/hazymorning/zuhause/live/LiveCheck.kt`, a Robolectric run (native graphics) that
`check` never runs. Per instance it signs in through the `:ha-client` stand-in (`signedInClient`, Home Assistant's own
login flow), stores only the sign-in through the app's own `signInStoreIn(…).write` (sealed by `Encryption`), then
builds a real `App` (attached to the Robolectric context, `onCreate()` called) on those files, delivers the home Wi-Fi to
the route callbacks `App` registered, and grants `ACCESS_LOCAL_NETWORK`. Two stand-ins only replace what the JVM lacks:
`KeystoreStandIn` answers as `AndroidKeyStore` with keys in memory, `ResolvingNetwork` resolves names for the
`Network` shadow. Times are JVM wall times including Robolectric's looper, not phone times.

## Result (third run, both instances)

```
== tidy (http://127.0.0.1:8123)
sign-in stored, encrypted: 937 bytes
restored without a last known state: 321 ms
connected with a layout: 3583 ms
home 'Maple House' (en): 10 server rooms, 175 controls
layout: 11 rooms, 61 cards, weather weather.home_forecast
favourites: Good Morning, Good Night, Ceiling, Floor Lamp
  Living Room: 6 groups, 11 cards shown
    Light: Ceiling [Small], Floor Lamp [Small], TV Backlight [Small]
    Scene: Movie Night [Small], Relax [Small]
    Climate: Thermostat [Small]
    Cover: Blinds [Small]
    Media: Speaker [Wide], TV [Wide]
    Safety: Patio Door [Small], Window [Small]
  Kitchen: 1 groups, 5 cards shown
    -: Ceiling [Small], Under Cabinet Lights [Small], Speaker [Wide], Coffee Machine [Small], Window [Small]
  Dining Room: 1 groups, 2 cards shown
    -: Pendant [Small], Dinner [Small]
  Hallway: 1 groups, 5 cards shown
    -: Ceiling [Small], Robot Vacuum [Small], Front Door Lock [Small], Front Door Camera [Wide], Motion [Small]
  Bedroom: 1 groups, 6 cards shown
    -: Bedside Lamp Left [Small], Bedside Lamp Right [Small], Ceiling [Small], Thermostat [Small], Shutter [Small], Fan [Small]
  Kids Room: 1 groups, 4 cards shown
    -: Ceiling [Small], Night Light [Small], Bedtime Story [Small], Thermostat [Small]
  Bathroom: 1 groups, 5 cards shown
    -: Ceiling [Small], Mirror Light [Small], Thermostat [Small], Towel Warmer [Small], Window [Small]
  Office: 1 groups, 5 cards shown
    -: Ceiling [Small], Desk Lamp [Small], Blind [Small], Speaker [Wide], Desk Plug [Small]
  Utility Room: 1 groups, 2 cards shown
    -: Washing Machine [Small], Water Leak Sensor [Small]
  Garden: 1 groups, 5 cards shown
    -: Path Lights [Small], Patio Wall Light [Small], Gate [Small], Irrigation [Small], Camera [Wide]
  More: 1 groups, 2 cards shown
    -: Good Morning [Small], Good Night [Small]
sent TurnOff to light.living_room_ceiling: shown off, pending true, after 10665 us
reconciled after 34 ms: reported off, error none; uses 0 -> 1
backdrop images stored for 4 area pictures: 4099 ms
wifi lost: connection Offline, notice true, layout kept true, as of 2026-12-01T16:23:26.745Z
stopped; files: home.json 79662 bytes, sign_in.json 937 bytes
== cold start, network off
App.onCreate to a layout: 100 ms; restored true
connection Reconnecting, signed in true, as of 2026-12-01T16:23:21.740Z
same rooms as live: true
backdrop records before the first frame: 4
favourites after the cold start's re-rank: Ceiling, Good Morning, Good Night, Floor Lamp
network on to connected: 66 ms
signed out, revoked, both sign-in files gone: 2886 ms
home.json after sign-out: false
== grown (http://127.0.0.1:8124)
sign-in stored, encrypted: 937 bytes
restored without a last known state: 38 ms
connected with a layout: 245 ms
home 'Haus Berger' (de): 3 server rooms, 329 controls
layout: 4 rooms, 78 cards, weather weather.haus_berger_vorhersage
favourites: Alles aus, Gute Nacht, Lichter, Spots
  Wohnzimmer: 6 groups, 8 cards shown
    Light: Lichter [Small]
    Scene: Abendstimmung [Small], Kino [Small]
    Climate: Thermostat [Small]
    Cover: Rollladen [Small]
    Other: CO2 [Small]
    Safety: Fenster WZ links [Small], Fenster WZ rechts [Small]
  Küche: 1 groups, 3 cards shown
    -: Spots [Small], Sonos One [Wide], Dunstabzug [Small]
  Schlafzimmer: 1 groups, 5 cards shown
    -: Bedrom Ceiling [Small], Hue white lamp 1 [Small], Klimaanlage [Small], Rollo [Small], Ventilator [Small]
  More: 9 groups, 40 cards shown
    Kinderzimmer: Deckenleuchte Kinderzimmer mit Sternhimmel [Small], Kidsroom lamp [Small], TRV Kinderzimmer [Small]
    Bad: Spot Bad 1 [Small], Spot Bad 2 [Small], Heizung Bad [Small]
    Flur: Licht Flur [Small], Nachtlicht Flur [Small], Rauchmelder Flur [Small]
    Light: (Light) [Small], Hue color lamp 2 [Small], Hue color lamp 3 [Small], Hue Go [Small], Livng Room Lamp [Small], Steckdose Weihnachtsbaum [Small], TRADFRI bulb E27 WS opal 980lm [Small]
    Scene: Alles aus [Small], Gute Nacht [Small], Kaffee kochen [Small]
    Cover: Bewässerung Hochbeet [Small], Garagen-Tor [Small], Markise [Small]
    Media: Fernseher [Wide], LG webOS TV OLED55C1 [Wide], Sonos Arc [Wide]
    Other: Arbeitsplatte LED [Small], Kaffeemaschine [Small], Nous A1T [Small], Shelly Plus 1PM [Small], Steckdose Arbeitszimmer Schreibtisch hinten [Small], Steckdose TV [Small], Steckdose Waschmaschine [Small], Luftreiniger [Small], Robi [Small]
    Safety: Nuki Smart Lock 3.0 Pro [Small], Kamera Einfahrt [Wide], Reolink E1 Zoom [Wide], Haustür [Small], Terrassentür [Small], Wassermelder Keller [Small]
sent TurnOff to light.wohnzimmer_lichter: shown off, pending true, after 666 us
reconciled after 12 ms: reported off, error none; uses 0 -> 1
backdrop images stored for 0 area pictures: 268 ms
wifi lost: connection Offline, notice true, layout kept true, as of 2026-12-01T16:23:42.920Z
stopped; files: home.json 135281 bytes, sign_in.json 937 bytes
== cold start, network off
App.onCreate to a layout: 116 ms; restored true
connection Reconnecting, signed in true, as of 2026-12-01T16:23:37.915Z
same rooms as live: true
backdrop records before the first frame: 0
favourites after the cold start's re-rank: Lichter, Alles aus, Gute Nacht, Spots
network on to connected: 49 ms
signed out, revoked, both sign-in files gone: 2872 ms
home.json after sign-out: false
```

## What it shows

- **Sign-in restored from the encrypted file.** `App` decrypts `sign_in.json` in parallel with the unencrypted files,
  hands it to the client, and the client connects by itself: Connected with a generated layout 0.1 to 0.6 s after
  `onCreate` (four runs), or 3.1 to 3.6 s in two of the eight (tidy in this run, grown in the second). The 3 s are the
  client's discovery window: the stored server has an id, discovery finds nothing in the JVM, and the client waits
  up to `DISCOVERY_WINDOW` (3 s, `ConnectionLoop.kt`) for an announcement before it uses the unannounced home address
  (sign-in S9). On a phone at home the announcement ends that wait.
- **Layout from the live home.** Tidy: 11 rooms (10 server rooms and More), 61 cards, grouping by topic in Living
  Room (11 cards, from `Counts.groupingMinCards` 7), Media and Camera generated Wide, favourites Good Morning, Good
  Night, Ceiling, Floor Lamp. Grown: 3 server rooms and More with 40 cards in 9 groups, junk and technical devices
  left out, the German room words matching (Kinderzimmer, Bad, Flur groups in More), favourites from the prior and
  plausibility (Alles aus, Gute Nacht, Lichter, Spots), as `evidence/layout/generated.md` predicts.
- **One command reconciles.** `App.send(TurnOff, [card, room])` puts the expectation and `pending` into
  `AppState.home` before it returns (0.7 to 24 ms on the JVM, first call includes JIT), the state change is attributed
  within 10 to 52 ms, no error, and one use is counted (`totalUses` 0 → 1). The tool turns the light back with
  `isUse = false`.
- **Connection loss.** With the Wi-Fi gone the state goes `Offline`, `isNoticeShown` turns true after
  `Timing.noticeDelay`, the layout stays, and `lastKnownAt` holds the time the home was last live.
- **Cold start from the last known state, network off.** A second `App` on the same files has a `HomeLayout` 100 to
  116 ms after `onCreate` (both instances; earlier runs 72 to 109 ms): three files decoded on IO, the words read, the
  client built on `home.json` (79 KB tidy, 135 KB grown), self-setup, the cold start's re-rank, self-setup again. The
  rooms equal the live run's; the favourites moved after the re-rank because the command counted a use (tidy: Ceiling
  first). The 4 backdrop records of tidy's area pictures are in the state before the first frame. Network on:
  Connected again in 42 to 66 ms, once 3.0 s (the discovery window again).
- **Sign-out.** `signOut()` resets the state, the client appends the revocation and revokes it after its discovery
  window; the writers store and then delete `revocations.json`, delete `sign_in.json` and the Keystore key, and the
  home writer deletes `home.json` (2.9 s in all).

## Readings and decisions made here

1. **Self-setup runs on `Dispatchers.Default`, not in `reduce`.** The architecture decision keeps it on the main thread
   behind a 4 ms gate and names the remedy: keep the old `generated`, generate on Default, apply the result only if
   structure and input are unchanged. Measured with the layout module's recorded fixtures (JUnit, warmed JVM, 200
   runs): `SelfSetup.generate` 3.6 ms on tidy, 10.5 ms on grown; `with(changes)` 0.7 to 0.9 ms. Grown is above the
   gate already on a desktop JVM, so the remedy is built (`generationDue` in `App`, reducer `AppState.generated`).
   The cold start generates both times on Default before it releases the first frame (`generatedAtStart`). The 500 ms
   debounce of layout §8.1 is the client's registry refetch debounce (`REFETCH_DELAY`); `:app` adds none, because it
   may hold no number and a running generation is conflated anyway.
2. **A return after `RERANK_BACKGROUND_MINUTES` re-ranks in `start()`** and the new generation follows on Default.
   Superseded by the review fixes below: the frames are held until it is applied (`AppState.isReranking`).
3. **Token check.** `Encryption.kt` (256-bit key, 128-bit tag, sign-in S6/S12) and `connect/Discovery.kt` (T
   extension levels 7 and 22, sign-in S3, `api-versions.xml`) are exempt from the number rule, with the reason in
   the root `build.gradle.kts`. They are platform parameters, not design values.
4. **`SetupWords`** (new type, `SetupWords.kt`) holds the merged word lists of both languages, read once on IO; the
   reducers pick the class names by the home's language. The word classes are listed once, in `room_words.xml`
   (`room_word_class_names`, `_words`, `_stems` typed arrays), so no word list or class id exists in Kotlin.
5. **`card/CardSizes.kt`** holds `sizeRules`: allowed sizes from components 3.1, generated sizes from layout S5 (Wide
   for Media and Camera). `:design` has no per-type rule to read; the `:layout`→`:design` `CardSize` mapping is not
   written yet because nothing draws a card.
6. **Writers and stores live in `StoredFiles.kt`** as top-level functions, so `App` stays under its 300-line limit
   (297) and detekt's 11 functions per class. `Store` gained `exists()` (the sign-in files' existence decides
   `isSignedIn` before decryption) and `isCurrent` (a record of another version is unreadable and set aside).
7. **Discovery** runs while started, allowed, a local route exists and the connection is not Connected. The S3
   triggers "while Connect is visible" (no Connect yet) and "10 s after a local route appears" (no named duration;
   architecture risk table) are not wired.
8. **Manifest**: INTERNET, ACCESS_NETWORK_STATE, ACCESS_LOCAL_NETWORK (declared; requesting is Connect's),
   CHANGE_WIFI_MULTICAST_STATE; `network_security_config.xml` as S11 without the update domain (the update
   decision's); backup rules include only `layout_changes.json` and `use.json`.
9. **Window size for `BackdropImages`** is `resources.displayMetrics` of the application; a window that changes size
   is not passed on.

## Emulator

No emulator in the sandbox (no `/dev/kvm`, no emulator package; brief section 9), so the emulator run's cold-start
scenario was not run locally. It runs on GitHub Actions at the next version bump.

## Review fixes (dev 691c852..9a4cdf5)

Thirteen review findings; eleven fixed, one declined as written, one left open. Recorded as amendments 27 to 35 in
`decisions/architecture-and-state.md`; the glossary gained the names the review listed.

| Finding | Commit |
|---|---|
| Re-rank drew the old order, or a layout before the first home's re-rank | 9eb8b7a `AppState.isReranking`, pre-draw listener kept for the activity's life |
| Client (OkHttp, TLS) built on the main thread | 9a4cdf5 built on Default |
| A passing Keystore or read failure signed out for good | 6ddc601 S6 list only is permanent; others keep files and key, read again at the next start |
| A failed seal deleted the sign-in without storing the revocation | ff82dea `Store.write` returns a result; `sign_in.json` deleted only after the revocation is stored |
| The sign-in writer's `drop(1)` could drop a real change | ff82dea skips only values identical to the restored pair |
| A malformed area picture crashed at every start | b1079f0 caught per picture |
| `change(step)`, `undo()` unused | 036b2f8 removed |
| Discovery: callbacks left registered after close, unregister of a failed registration crashed, unsynchronised flag | 1b36ba4 closed flag under the map's lock, unregister tolerant, flag removed |
| `stop()` stored a stale home with a fresh time | d7458d5 written when the home stops being live; `stop()` writes only while Connected |
| WebView Safe Browsing and metrics on | 691c852 S11 meta-data |
| Names missing from the glossary | glossary rows (workspace) |
| `card/CardSizes.kt` holds per-type rules | declined: `:design` has no per-type rule to expose and does not know `CardType`; layout S5 sanctions the starting values; amendment 34 |
| Discovery's Connect and 10 s triggers missing | open: no Connect yet, no token for 10 s; amendment 35 |

Not fixed, by the finding's own condition: `backdropKey`, `backdropOf`, `generatedRoomSeeds` and
`BackdropImages.backdropImage` stay in main code. They are the read side of the backdrop pipeline that Home, Room and
All rooms will call, and the render harness renders them as the product's own code; moving them into the harness would
make it render a copy.

Live check after the fixes (`flock /tmp/zuhause-gradle.lock ./gradlew :app:liveCheck`, both instances, 2 tests
passed): tidy cold start to a layout 104 ms, grown 124 ms; Connected again 49 ms and 2953 ms (discovery window);
sign-out revoked and both sign-in files gone in 2.9 s; `home.json` deleted. The cold start's "as of" is now the moment
the Wi-Fi was lost (tidy 16:51:29.740 after the loss at 16:51:29.737), not the later stop. Check (`./gradlew check`)
and `assembleRelease` pass. Not covered here (needs a phone or emulator): the held frame on a return after 30 minutes,
and a busy Keystore.
