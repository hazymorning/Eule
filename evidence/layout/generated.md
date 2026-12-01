# Generated layouts of the two instances

What `:layout`'s self-setup makes of the recorded tidy and grown instances (fixtures exported live on 2026-12-01, `layout/src/test/resources/{tidy,grown}`), with no change by the user and use as at the first re-rank (no use yet; grown's 13 unavailable controls taken into account). Produced at `local/layout-fixes` afed816 (the review fixes on top of dev c61e9cd) by a throwaway test that called `SelfSetup.generate`, `UseRecord.rerank` and `GeneratedLayout.with(emptyList())` and printed the result; the test is not committed (kept at `/tmp/zuhause/layout-fixes/DumpTest.kt`). First produced at dev 6f0961c; what the review fixes changed is listed under "Changes since 6f0961c".

Reading the lists: rooms in order; per group its shown cards as name (card type, size when not Small, +n absorbed cards), then the cards left out with the reason. "(Light noun)" is a card whose name is null, which `:app` shows as the card type's noun. More lists its room-word groups first.

## Verdicts

**Tidy.** Eleven rooms in floor order (ground floor, first floor, basement, then the floorless garden), every card named as a resident would say it with the room word trimmed ("Ceiling", "Thermostat", "Speaker"), the climate sensors folded into the room temperature, the sensor-only utility room left out and the two home-wide routines in More; the favourites are the two routines and the two living-room lights. A resident recognises this home at once; the only flaws are cosmetic, such as a Living Room "Other" group that holds nothing shown (`:app` draws no empty group) and several cards all called "Ceiling", which is right inside their rooms.

**Grown.** The three areas read like the rooms they are (Wohnzimmer with its light group, two scenes, thermostat and shutter; Küche with the absorbed spots and "Sonos One"; Schlafzimmer), test plugs, metering devices, phones and stray thermometers stay out, and the favourites are Alles aus, Gute Nacht, Lichter and Spots. It is a sensible home but a heavy one at the bottom: More shows 40 cards, led by the groups Kinderzimmer, Bad and Flur, because Home Assistant knows no room for most devices; one New room from a More group moves each of those into a room. The smoke and water detectors and the two door contacts without a room now show in More (Flur's group and Safety) instead of being left out, which costs four cards in More and keeps what warns in view.

**Grown without areas.** The proposal offers Wohnzimmer, Küche, Schlafzimmer, Kinderzimmer, Bad and Flur. Confirmed, it yields six recognisable rooms with trimmed names ("Spot Bad 1" keeps its number, "Licht", "Nachtlicht", "Heizung"); skipped, everything is in More in calm groups and the four favourites are still filled.

**Changes since 6f0961c** (review fixes, decision amendment of 2026-12-01 "review fixes"):
- Scene groups are in natural order: scenes no longer come before scripts because a scene lists members ("Abendstimmung, Alles aus, Gute Nacht, Kaffee kochen, Kino" in More without areas).
- S6: smoke, water (moisture), gas and carbon monoxide detectors and door contacts without a room are shown in More: Rauchmelder Flur (in More's Flur group or the proposal room Flur), Wassermelder Keller, Haustür and Terrassentür (More's Safety group). Window contacts and motion sensors without a room stay left out. More on grown: 36 to 40 shown cards.
- Favourites are unchanged in all four cases.

## tidy

Proposal offered: none

**Living Room** · temperature from sensor.living_room_climate_sensor_temperature

- Light: Ceiling (Light), Floor Lamp (Light), TV Backlight (Light)
- Scene: Movie Night (Scene), Relax (Scene)
- Climate: Thermostat (Climate)
- Cover: Blinds (Cover)
- Media: Speaker (Media, Wide), TV (Media, Wide)
- Other: nothing shown; left out: Climate Sensor (RoomTemperature)
- Safety: Patio Door (Detector), Window (Detector)

**Kitchen** · temperature from sensor.kitchen_climate_sensor_temperature

- one group: Ceiling (Light), Under Cabinet Lights (Light), Speaker (Media, Wide), Coffee Machine (Switch), Window (Detector); left out: Climate Sensor (RoomTemperature)

**Dining Room** · temperature from sensor.dining_room_climate_sensor_temperature

- one group: Pendant (Light), Dinner (Scene); left out: Climate Sensor (RoomTemperature)

**Hallway** · temperature from sensor.hallway_motion_temperature

- one group: Ceiling (Light), Robot Vacuum (Generic), Front Door Lock (Lock), Front Door Camera (Camera, Wide), Motion (Detector)

**Bedroom** · temperature from sensor.bedroom_climate_sensor_temperature

- one group: Bedside Lamp Left (Light), Bedside Lamp Right (Light), Ceiling (Light), Thermostat (Climate), Shutter (Cover), Fan (Generic); left out: Climate Sensor (RoomTemperature)

**Kids Room** · temperature from sensor.kids_room_climate_sensor_temperature

- one group: Ceiling (Light), Night Light (Light), Bedtime Story (Scene), Thermostat (Climate); left out: Climate Sensor (RoomTemperature)

**Bathroom** · temperature from sensor.bathroom_climate_sensor_temperature

- one group: Ceiling (Light), Mirror Light (Light), Thermostat (Climate), Towel Warmer (Switch), Window (Detector); left out: Climate Sensor (RoomTemperature)

**Office** · temperature from sensor.office_climate_sensor_temperature

- one group: Ceiling (Light), Desk Lamp (Light), Blind (Cover), Speaker (Media, Wide), Desk Plug (Switch); left out: Climate Sensor (RoomTemperature)

**Utility Room** (left out: NoControllableCard) · temperature from sensor.utility_room_climate_sensor_temperature

- one group: Washing Machine (Sensor), Water Leak Sensor (Detector); left out: Climate Sensor (RoomTemperature)

**Garden** · temperature from sensor.outdoor_sensor_temperature

- one group: Path Lights (Light), Patio Wall Light (Light), Gate (Cover), Irrigation (Cover), Camera (Camera, Wide); left out: Outdoor Sensor (RoomTemperature)

**More**

- one group: Good Morning (Scene), Good Night (Scene)

Favourites: Good Morning (More), Good Night (More), Ceiling (Living Room), Floor Lamp (Living Room)

## grown

Proposal offered: none

**Wohnzimmer** · temperature from climate.thermostat_wz

- Light: Lichter (Light)
- Scene: Abendstimmung (Scene), Kino (Scene)
- Climate: Thermostat (Climate)
- Cover: Rollladen (Cover)
- Other: CO2 (Sensor)
- Safety: Fenster WZ links (Detector), Fenster WZ rechts (Detector)

**Küche**

- one group: Spots (Light, +4), Sonos One (Media, Wide), Dunstabzug (Switch)

**Schlafzimmer** · temperature from sensor.temp_schlafzimmer_temperature

- one group: Bedrom Ceiling (Light), Hue white lamp 1 (Light), Klimaanlage (Climate), Rollo (Cover), Ventilator (Generic); left out: Temp (RoomTemperature)

**More**

- Kinderzimmer: Deckenleuchte Kinderzimmer mit Sternhimmel (Light), Kidsroom lamp (Light), TRV Kinderzimmer (Climate); left out: Temperatur & Luftfeuchte Kinderzimmer (ReadingWithoutRoom), Fenster Kinderzimmer (ReadingWithoutRoom)
- Bad: Spot Bad 1 (Light), Spot Bad 2 (Light), Heizung Bad (Climate); left out: Temperatur Bad (ReadingWithoutRoom), Fenster Bad (ReadingWithoutRoom)
- Flur: Licht Flur (Light), Nachtlicht Flur (Light), Rauchmelder Flur (Detector); left out: PIR Flur (ReadingWithoutRoom)
- Light: (Light noun) (Light), Hue color lamp 2 (Light), Hue color lamp 3 (Light), Hue Go (Light), Livng Room Lamp (Light), Steckdose Weihnachtsbaum (Light), TRADFRI bulb E27 WS opal 980lm (Light)
- Scene: Alles aus (Scene), Gute Nacht (Scene), Kaffee kochen (Scene); left out: test script alt (JunkName)
- Cover: Bewässerung Hochbeet (Cover), Garagen-Tor (Cover), Markise (Cover)
- Media: Fernseher (Media, Wide), LG webOS TV OLED55C1 (Media, Wide), Sonos Arc (Media, Wide)
- Other: Arbeitsplatte LED (Switch), Kaffeemaschine (Switch), Nous A1T (Switch), Shelly Plus 1PM (Switch), Steckdose Arbeitszimmer Schreibtisch hinten (Switch), Steckdose TV (Switch), Steckdose Waschmaschine (Switch), Luftreiniger (Generic), Robi (Generic); left out: DO NOT USE - Heizlüfter (JunkName), Test Plug (JunkName), null (ReadingWithoutRoom), Balkon Temp (ReadingWithoutRoom), Netatmo Außenmodul (ReadingWithoutRoom), Netatmo Wetterstation (ReadingWithoutRoom), Pixel 8 (ReadingWithoutRoom), PV Anlage (ReadingWithoutRoom), Shelly Plus 2PM (TechnicalReading), Stromzähler (TechnicalReading), System Monitor (TechnicalReading), Thermometer Keller (ReadingWithoutRoom)
- Safety: Nuki Smart Lock 3.0 Pro (Lock), Kamera Einfahrt (Camera, Wide), Reolink E1 Zoom (Camera, Wide), Haustür (Detector), Terrassentür (Detector), Wassermelder Keller (Detector); left out: Bewegungsmelder Treppenhaus Obergeschoss (ReadingWithoutRoom), Hue motion sensor 1 (ReadingWithoutRoom), Kellerfenster (ReadingWithoutRoom)

Favourites: Alles aus (More), Gute Nacht (More), Lichter (Wohnzimmer), Spots (Küche)

## grown without areas, proposal confirmed

Proposal offered: none

**Wohnzimmer** · temperature from climate.thermostat_wz

- one group: Lichter (Light), Thermostat (Climate), Rollladen (Cover), Fenster WZ links (Detector), Fenster WZ rechts (Detector)

**Küche**

- one group: Spots (Light, +4), Sonos One (Media, Wide)

**Schlafzimmer** · temperature from sensor.temp_schlafzimmer_temperature

- one group: Klimaanlage (Climate), Rollo (Cover), Ventilator (Generic); left out: Temp (RoomTemperature)

**Kinderzimmer** · temperature from sensor.temperatur_luftfeuchte_kinderzimmer_temperature

- one group: Deckenleuchte Kinderzimmer mit Sternhimmel (Light), Lamp (Light), TRV (Climate), Fenster (Detector); left out: Temperatur & Luftfeuchte (RoomTemperature)

**Bad** · temperature from sensor.temperatur_bad_temperature

- one group: Spot Bad 1 (Light), Spot Bad 2 (Light), Heizung (Climate), Fenster (Detector); left out: Temperatur (RoomTemperature)

**Flur**

- one group: Licht (Light), Nachtlicht (Light), PIR (Detector), Rauchmelder (Detector)

**More**

- Light: (Light noun) (Light), Bedrom Ceiling (Light), Hue color lamp 2 (Light), Hue color lamp 3 (Light), Hue Go (Light), Hue white lamp 1 (Light), Livng Room Lamp (Light), Steckdose Weihnachtsbaum (Light), TRADFRI bulb E27 WS opal 980lm (Light)
- Scene: Abendstimmung (Scene), Alles aus (Scene), Gute Nacht (Scene), Kaffee kochen (Scene), Kino (Scene); left out: test script alt (JunkName)
- Cover: Bewässerung Hochbeet (Cover), Garagen-Tor (Cover), Markise (Cover)
- Media: Fernseher (Media, Wide), LG webOS TV OLED55C1 (Media, Wide), Sonos Arc (Media, Wide)
- Other: Arbeitsplatte LED (Switch), Dunstabzug (Switch), Kaffeemaschine (Switch), Nous A1T (Switch), Shelly Plus 1PM (Switch), Steckdose Arbeitszimmer Schreibtisch hinten (Switch), Steckdose TV (Switch), Steckdose Waschmaschine (Switch), Luftreiniger (Generic), Robi (Generic); left out: DO NOT USE - Heizlüfter (JunkName), Test Plug (JunkName), null (ReadingWithoutRoom), Balkon Temp (ReadingWithoutRoom), Netatmo Außenmodul (ReadingWithoutRoom), Netatmo Wetterstation (ReadingWithoutRoom), Pixel 8 (ReadingWithoutRoom), PV Anlage (ReadingWithoutRoom), Shelly Plus 2PM (TechnicalReading), Stromzähler (TechnicalReading), System Monitor (TechnicalReading), Thermometer Keller (ReadingWithoutRoom)
- Safety: Nuki Smart Lock 3.0 Pro (Lock), Kamera Einfahrt (Camera, Wide), Reolink E1 Zoom (Camera, Wide), Haustür (Detector), Terrassentür (Detector), Wassermelder Keller (Detector); left out: Bewegungsmelder Treppenhaus Obergeschoss (ReadingWithoutRoom), Hue motion sensor 1 (ReadingWithoutRoom), Kellerfenster (ReadingWithoutRoom)

Favourites: Abendstimmung (More), Alles aus (More), Lichter (Wohnzimmer), Spots (Küche)

## grown without areas, proposal skipped

Proposal offered: none

**More**

- Wohnzimmer: Wohnzimmer Lichter (Light), Thermostat WZ (Climate), Rollladen Wohnzimmer (Cover); left out: Fenster WZ links (ReadingWithoutRoom), Fenster WZ rechts (ReadingWithoutRoom)
- Küche: Küche Spots (Light, +4), Küche (Media, Wide)
- Schlafzimmer: Klimaanlage Schlafzimmer (Climate), Schlafzimmer Rollo (Cover), Ventilator Schlafzimmer (Generic); left out: Temp Schlafzimmer (ReadingWithoutRoom)
- Kinderzimmer: Deckenleuchte Kinderzimmer mit Sternhimmel (Light), Kidsroom lamp (Light), TRV Kinderzimmer (Climate); left out: Temperatur & Luftfeuchte Kinderzimmer (ReadingWithoutRoom), Fenster Kinderzimmer (ReadingWithoutRoom)
- Bad: Spot Bad 1 (Light), Spot Bad 2 (Light), Heizung Bad (Climate); left out: Temperatur Bad (ReadingWithoutRoom), Fenster Bad (ReadingWithoutRoom)
- Flur: Licht Flur (Light), Nachtlicht Flur (Light), Rauchmelder Flur (Detector); left out: PIR Flur (ReadingWithoutRoom)
- Light: (Light noun) (Light), Bedrom Ceiling (Light), Hue color lamp 2 (Light), Hue color lamp 3 (Light), Hue Go (Light), Hue white lamp 1 (Light), Livng Room Lamp (Light), Steckdose Weihnachtsbaum (Light), TRADFRI bulb E27 WS opal 980lm (Light)
- Scene: Abendstimmung (Scene), Alles aus (Scene), Gute Nacht (Scene), Kaffee kochen (Scene), Kino (Scene); left out: test script alt (JunkName)
- Cover: Bewässerung Hochbeet (Cover), Garagen-Tor (Cover), Markise (Cover)
- Media: Fernseher (Media, Wide), LG webOS TV OLED55C1 (Media, Wide), Sonos Arc (Media, Wide)
- Other: Arbeitsplatte LED (Switch), Dunstabzug (Switch), Kaffeemaschine (Switch), Nous A1T (Switch), Shelly Plus 1PM (Switch), Steckdose Arbeitszimmer Schreibtisch hinten (Switch), Steckdose TV (Switch), Steckdose Waschmaschine (Switch), Luftreiniger (Generic), Robi (Generic); left out: DO NOT USE - Heizlüfter (JunkName), Test Plug (JunkName), null (ReadingWithoutRoom), Balkon Temp (ReadingWithoutRoom), Netatmo Außenmodul (ReadingWithoutRoom), Netatmo Wetterstation (ReadingWithoutRoom), Pixel 8 (ReadingWithoutRoom), PV Anlage (ReadingWithoutRoom), Shelly Plus 2PM (TechnicalReading), Stromzähler (TechnicalReading), System Monitor (TechnicalReading), Thermometer Keller (ReadingWithoutRoom)
- Safety: Nuki Smart Lock 3.0 Pro (Lock), Kamera Einfahrt (Camera, Wide), Reolink E1 Zoom (Camera, Wide), Haustür (Detector), Terrassentür (Detector), Wassermelder Keller (Detector); left out: Bewegungsmelder Treppenhaus Obergeschoss (ReadingWithoutRoom), Hue motion sensor 1 (ReadingWithoutRoom), Kellerfenster (ReadingWithoutRoom)

Favourites: Abendstimmung (More), Alles aus (More), Wohnzimmer Lichter (More), Küche Spots (More)
