"""The tidy home: areas on floors, a device per card type, weather, area pictures."""

from collections.abc import Callable
from typing import Any

from catalog import (
    Spec,
    battery,
    binary,
    calendar,
    camera,
    climate_sensor,
    contact,
    cover,
    day,
    device,
    energy,
    event,
    fan,
    firmware,
    humidity,
    identify,
    later_today,
    light,
    linkquality,
    lock,
    player,
    power,
    remote,
    restart,
    rssi,
    select,
    sensor,
    switch,
    temperature,
    thermostat,
    vacuum,
    valve,
    weather,
)

LOCATION = {
    "location_name": "Maple House",
    "latitude": 52.5163,
    "longitude": 13.3777,
    "elevation": 34,
    "time_zone": "Europe/Berlin",
    "unit_system": "metric",
    "country": "DE",
    "currency": "EUR",
    "language": "en",
}
OWNER = "Alex"
LANGUAGE = "en"

FLOORS = [
    {"name": "Basement", "level": -1, "icon": "mdi:home-floor-negative-1"},
    {"name": "Ground Floor", "level": 0, "icon": "mdi:home-floor-0"},
    {"name": "First Floor", "level": 1, "icon": "mdi:home-floor-1"},
]

AREAS = [
    {"name": "Living Room", "floor": "Ground Floor", "icon": "mdi:sofa", "picture": "living",
     "temperature": "living_climate-temperature", "humidity": "living_climate-humidity"},
    {"name": "Kitchen", "floor": "Ground Floor", "icon": "mdi:stove", "picture": "kitchen",
     "temperature": "kitchen_climate-temperature", "humidity": "kitchen_climate-humidity"},
    {"name": "Dining Room", "floor": "Ground Floor", "icon": "mdi:table-chair",
     "temperature": "dining_climate-temperature"},
    {"name": "Hallway", "floor": "Ground Floor", "icon": "mdi:door", "temperature": "hall_motion-temperature"},
    {"name": "Bedroom", "floor": "First Floor", "icon": "mdi:bed", "picture": "bedroom",
     "temperature": "bedroom_climate-temperature", "humidity": "bedroom_climate-humidity"},
    {"name": "Kids Room", "floor": "First Floor", "icon": "mdi:teddy-bear",
     "temperature": "kids_climate-temperature", "humidity": "kids_climate-humidity"},
    {"name": "Bathroom", "floor": "First Floor", "icon": "mdi:shower",
     "temperature": "bath_climate-temperature", "humidity": "bath_climate-humidity"},
    {"name": "Office", "floor": "First Floor", "icon": "mdi:desk",
     "temperature": "office_climate-temperature", "humidity": "office_climate-humidity"},
    {"name": "Utility Room", "floor": "Basement", "icon": "mdi:washing-machine",
     "temperature": "utility_climate-temperature", "humidity": "utility_climate-humidity"},
    {"name": "Garden", "icon": "mdi:flower", "picture": "garden", "temperature": "outdoor-temperature"},
]


def hue(simulated_id: str, name: str, area: str, main: Spec, model: str = "Hue White Ambiance",
        model_id: str = "LTA009") -> Spec:
    return device(simulated_id, name, main, identify(), firmware("1.122.2"), rssi(-62),
                  manufacturer="Signify Netherlands B.V.", model=model, model_id=model_id, sw_version="1.122.2",
                  via="hue_bridge", area=area)


SPEAKER = ["play", "pause", "stop", "next", "previous", "seek", "volume", "mute", "power", "grouping"]
# A speaker that sets its volume without steps of its own.
SPEAKER_SET_VOLUME = [feature if feature != "volume" else "volume_set" for feature in SPEAKER]
GROUP = ["living_speaker-main", "office_speaker-main"]


def sonos(simulated_id: str, name: str, area: str, main: Spec, model: str) -> Spec:
    return device(simulated_id, name, main, firmware("17.2"),
                  select("audio_mode", "Audio mode", ["Standard", "Night"], category="config"),
                  manufacturer="Sonos", model=model, sw_version="17.2", area=area)


def tado(simulated_id: str, name: str, area: str, current: float, target: float) -> Spec:
    return device(simulated_id, name, thermostat(current, target, ("heat", "off", "auto"), presets=["home", "away"]),
                  sensor("battery_state", "Battery state", "normal", "enum", None, None, category="diagnostic",
                         options={"choices": ["normal", "low"]}),
                  manufacturer="tado°", model="Smart Radiator Thermostat X", sw_version="98.4", area=area)


def plug(simulated_id: str, name: str, area: str, watts: float, kwh: float, *, on: bool) -> Spec:
    return device(simulated_id, name, switch(on=on), power(watts), energy(kwh), rssi(-58), firmware("1.4.4"),
                  select("led", "LED indicator", ["power", "off", "on"], category="config"),
                  manufacturer="Shelly", model="Shelly Plug S Gen3", model_id="S3PL-00112EU", area=area)


PLAYLIST = [
    {"title": "Weightless", "artist": "Marconi Union", "album": "Weightless", "duration": 485},
    {"title": "Gymnopédie No. 1", "artist": "Erik Satie", "album": "Gymnopédies", "duration": 212},
    {"title": "So What", "artist": "Miles Davis", "album": "Kind of Blue", "duration": 562},
]
NEWS = [{"title": "Morning Edition", "artist": "Radio Eins", "album": "Live", "duration": 3600}]

DEVICES = [
    device("hue_bridge", "Hue Bridge",
           sensor("zigbee_channel", "Zigbee channel", 25, None, None, None, category="diagnostic"),
           manufacturer="Signify Netherlands B.V.", model="Hue Bridge", model_id="BSB002", sw_version="1.68.1968127000",
           mac="00:17:88:6a:1b:2c", area="Office"),
    hue("living_ceiling", "Living Room Ceiling", "Living Room", light(("color_temp",), 190, 2700, on=True)),
    hue("floor_lamp", "Floor Lamp", "Living Room", light(("color_temp", "hs"), 150, 2400, on=False, hs=(32, 70)),
        model="Hue Go", model_id="LLC020"),
    hue("tv_backlight", "TV Backlight", "Living Room", light(("color_temp", "xy"), 120, on=False, xy=(0.32, 0.14),
        effects=["candle", "fire", "sparkle", "off"]), model="Hue Play gradient lightstrip", model_id="LCX005"),
    device("living_tv", "Living Room TV",
           player("on", "tv", content_type="tvshow", sources=["Apple TV", "Live TV", "HDMI 2"],
                  features=["power", "volume", "mute", "source", "play", "pause"], on_state="on", volume=0.18,
                  values={"source": "Live TV", "app_name": "Live TV", "muted": False}),
           remote(),
           manufacturer="LG", model="OLED55C3", sw_version="23.20.66", area="Living Room"),
    sonos("living_speaker", "Living Room Speaker", "Living Room",
          player("playing", tracks=PLAYLIST, features=SPEAKER, volume=0.25,
                 values={"track": 0, "position": 120, "group": GROUP}), "Era 100"),
    tado("living_thermostat", "Living Room Thermostat", "Living Room", 20.6, 21.0),
    climate_sensor("living_climate", "Living Room Climate Sensor", "Living Room", 21.3, 46, 87),
    device("living_blinds", "Living Room Blinds", cover(100, "shade", 12), battery(74),
           manufacturer="IKEA of Sweden", model="PRAEKTLIG", model_id="E2102", area="Living Room"),
    contact("living_window", "Living Room Window", "Living Room", "window"),
    contact("patio_door", "Patio Door", "Living Room", "door", open_now=True, level=64),
    hue("kitchen_ceiling", "Kitchen Ceiling", "Kitchen", light(("brightness",), 230, on=True), model="Hue White",
        model_id="LWA017"),
    device("under_cabinet", "Under Cabinet Lights", light(("onoff",), on=False), rssi(-55),
           manufacturer="Shelly", model="Shelly Plus 1", model_id="SNSW-001X16EU", area="Kitchen"),
    plug("coffee_machine", "Coffee Machine", "Kitchen", 0.4, 41.7, on=False),
    sonos("kitchen_speaker", "Kitchen Speaker", "Kitchen",
          player("idle", tracks=NEWS, features=SPEAKER_SET_VOLUME, volume=0.35), "One SL"),
    climate_sensor("kitchen_climate", "Kitchen Climate Sensor", "Kitchen", 22.1, 52, 91),
    contact("kitchen_window", "Kitchen Window", "Kitchen", "window", level=58),
    hue("dining_pendant", "Dining Pendant", "Dining Room", light(("color_temp",), 200, 2200, on=False)),
    climate_sensor("dining_climate", "Dining Room Climate Sensor", "Dining Room", 21.0, 45, 95),
    hue("hall_ceiling", "Hallway Ceiling", "Hallway", light(("brightness",), 255, on=False), model="Hue White",
        model_id="LWA017"),
    device("front_door_lock", "Front Door Lock", lock("locked", openable=True),
           binary("door", "Door", "door", on=False), battery(81), firmware("4.2.6"), manufacturer="Nuki",
           model="Smart Lock Pro (4th Gen)", sw_version="4.2.6", area="Hallway"),
    device("hall_motion", "Hallway Motion", binary("main", None, "motion", on=False),
           sensor("illuminance", "Illuminance", 112, "illuminance", "lx"), temperature(19.8), battery(100),
           manufacturer="Signify Netherlands B.V.", model="Hue motion sensor", model_id="SML001", via="hue_bridge",
           area="Hallway"),
    device("doorbell", "Front Door Camera", camera("entrance", "Front Door"),
           event("ring", "Ring", ["ring"], "doorbell"), binary("person", "Person", "occupancy", on=False), restart(),
           manufacturer="Reolink", model="Video Doorbell PoE", sw_version="v3.0.0.3215", area="Hallway"),
    device("robot_vacuum", "Robot Vacuum", vacuum(), battery(100, name="Battery"),
           select("mop_intensity", "Mop intensity", ["off", "low", "medium", "high"], category="config"),
           sensor("filter_left", "Filter time left", 112, "duration", "h", None, category="diagnostic"),
           manufacturer="Roborock", model="Roborock S8", sw_version="02.18.36", area="Hallway"),
    hue("bedroom_ceiling", "Bedroom Ceiling", "Bedroom", light(("color_temp",), 160, 3000, on=False)),
    hue("bedside_left", "Bedside Lamp Left", "Bedroom", light(("color_temp", "hs"), 90, on=False, hs=(28, 80)),
        model="Hue Go", model_id="LLC020"),
    hue("bedside_right", "Bedside Lamp Right", "Bedroom", light(("color_temp", "hs"), 90, on=False, hs=(28, 80)),
        model="Hue Go", model_id="LLC020"),
    tado("bedroom_thermostat", "Bedroom Thermostat", "Bedroom", 18.2, 18.5),
    climate_sensor("bedroom_climate", "Bedroom Climate Sensor", "Bedroom", 18.4, 51, 77),
    device("bedroom_shutter", "Bedroom Shutter", cover(100, "shutter", 15), rssi(-64),
           manufacturer="Shelly", model="Shelly Plus 2PM", model_id="SNSW-102P16EU", area="Bedroom"),
    device("bedroom_fan", "Bedroom Fan", fan(30, on=False), manufacturer="Dyson", model="Pure Cool Link Tower",
           area="Bedroom"),
    hue("kids_ceiling", "Kids Room Ceiling", "Kids Room", light(("color_temp", "hs"), 200, 3500, on=False)),
    hue("night_light", "Night Light", "Kids Room", light(("hs",), 40, on=True, hs=(220, 60)), model="Hue Iris",
        model_id="LCT026"),
    tado("kids_thermostat", "Kids Room Thermostat", "Kids Room", 20.1, 20.0),
    climate_sensor("kids_climate", "Kids Room Climate Sensor", "Kids Room", 20.3, 49, 68),
    device("bath_mirror", "Bathroom Mirror Light", light(("onoff",), on=False), rssi(-60),
           manufacturer="Shelly", model="Shelly 1 Mini Gen3", model_id="S3SW-001X8EU", area="Bathroom"),
    hue("bath_ceiling", "Bathroom Ceiling", "Bathroom", light(("brightness",), 255, on=False), model="Hue White",
        model_id="LWA017"),
    tado("bath_thermostat", "Bathroom Thermostat", "Bathroom", 21.4, 22.0),
    climate_sensor("bath_climate", "Bathroom Climate Sensor", "Bathroom", 21.6, 63, 83),
    contact("bath_window", "Bathroom Window", "Bathroom", "window", level=71),
    device("towel_warmer", "Towel Warmer", switch("switch", on=False), power(0.0), rssi(-63),
           manufacturer="Shelly", model="Shelly Plus 1PM", model_id="SNSW-001P16EU", area="Bathroom"),
    hue("desk_lamp", "Desk Lamp", "Office", light(("color_temp",), 220, 4300, on=True)),
    hue("office_ceiling", "Office Ceiling", "Office", light(("brightness",), 255, on=False), model="Hue White",
        model_id="LWA017"),
    plug("desk_plug", "Desk Plug", "Office", 62.5, 128.3, on=True),
    device("office_blind", "Office Blind", cover(60, "blind", 10), battery(55),
           manufacturer="IKEA of Sweden", model="FYRTUR", model_id="E1757", area="Office"),
    sonos("office_speaker", "Office Speaker", "Office",
          player("paused", tracks=PLAYLIST, features=SPEAKER, volume=0.4, values={"group": GROUP}), "Roam 2"),
    climate_sensor("office_climate", "Office Climate Sensor", "Office", 21.8, 44, 92,
                   sensor("co2", "Carbon dioxide", 640, "carbon_dioxide", "ppm")),
    climate_sensor("utility_climate", "Utility Room Climate Sensor", "Utility Room", 17.2, 58, 88),
    device("leak_sensor", "Water Leak Sensor", binary("main", None, "moisture", on=False), battery(97),
           manufacturer="Aqara", model="Water Leak Sensor", model_id="SJCGQ11LM", area="Utility Room"),
    device("washing_machine", "Washing Machine",
           sensor("phase", "Program phase", "finished", "enum", None, None,
                  options={"choices": ["off", "washing", "rinsing", "spinning", "finished"]}),
           sensor("remaining", "Remaining time", 0, "duration", "min", None),
           manufacturer="Miele", model="WWD 320", area="Utility Room"),
    device("path_lights", "Garden Path Lights", light(("onoff",), on=False), rssi(-77),
           manufacturer="Paulmann", model="Plug & Shine Controller", area="Garden"),
    hue("patio_light", "Patio Wall Light", "Garden", light(("brightness",), 200, on=False), model="Hue Lucca",
        model_id="LWA003"),
    device("garden_camera", "Garden Camera", camera("garden", "Garden"), binary("motion", "Motion", "motion", on=False),
           manufacturer="Reolink", model="RLC-811A", sw_version="v3.1.0.2368", area="Garden"),
    device("garden_gate", "Garden Gate", cover(0, "gate", 10, positional=False),
           manufacturer="Shelly", model="Shelly Plus 1", model_id="SNSW-001X16EU", area="Garden"),
    device("irrigation", "Irrigation", valve(0), battery(66), linkquality(120),
           manufacturer="Gardena", model="Smart Water Control", area="Garden"),
    device("outdoor", "Outdoor Sensor", temperature(4.6), humidity(83), battery(52),
           manufacturer="Netatmo", model="Outdoor Module", model_id="NAModule1", area="Garden"),
    device("weather", "Home", weather("Forecast", "cloudy", 4.8, [
        day("cloudy", 6.0, 1.5, 0.2, 20, 14.0),
        day("rainy", 7.5, 3.0, 4.6, 80, 22.0),
        day("partlycloudy", 5.5, 0.5, 0.0, 10, 11.0),
        day("sunny", 4.0, -2.0, 0.0, 0, 8.0),
        day("snowy", 1.0, -3.5, 2.1, 70, 16.0),
        day("cloudy", 3.0, -1.0, 0.3, 30, 13.0),
        day("fog", 2.5, -0.5, 0.0, 10, 5.0),
    ], humidity=82, pressure=1016.4, wind_speed=13.0, wind_bearing=240, cloud_coverage=88,
        apparent_temperature=2.1, uv_index=0.4),
           entry_type="service", manufacturer="Simulated weather service", model="Forecast"),
    device("family_calendar", "Family", calendar([later_today("Dinner with Sam", 150, 120, "Trattoria Lupo")]),
           entry_type="service", manufacturer="Simulated calendar service", model="Calendar"),
]

HELPERS = [
    {"domain": "input_boolean", "name": "Guest Mode", "icon": "mdi:account-multiple"},
]


def extras(e: Callable[[str], str]) -> dict[str, Any]:
    """Return the scenes, scripts, automations and groups; e() turns a simulated unique id into its entity id."""
    return {
        "scenes": [
            {"id": "movie_night", "name": "Movie Night", "icon": "mdi:movie-open", "area": "Living Room", "entities": {
                e("living_ceiling-main"): {"state": "off"},
                e("floor_lamp-main"): {"state": "on", "brightness": 60, "color_temp_kelvin": 2200},
                e("tv_backlight-main"): {"state": "on", "brightness": 120},
                e("living_blinds-main"): {"state": "closed", "current_position": 0},
            }},
            {"id": "relax", "name": "Relax", "icon": "mdi:sofa-single", "area": "Living Room", "entities": {
                e("living_ceiling-main"): {"state": "on", "brightness": 90, "color_temp_kelvin": 2400},
                e("floor_lamp-main"): {"state": "on", "brightness": 120, "color_temp_kelvin": 2400},
            }},
            {"id": "dinner", "name": "Dinner", "icon": "mdi:silverware-fork-knife", "area": "Dining Room", "entities": {
                e("dining_pendant-main"): {"state": "on", "brightness": 170, "color_temp_kelvin": 2300},
                e("kitchen_ceiling-main"): {"state": "on", "brightness": 80},
            }},
            {"id": "good_morning", "name": "Good Morning", "icon": "mdi:weather-sunset-up", "entities": {
                e("bedroom_ceiling-main"): {"state": "on", "brightness": 140, "color_temp_kelvin": 4000},
                e("bedroom_shutter-main"): {"state": "open", "current_position": 100},
                e("kitchen_ceiling-main"): {"state": "on", "brightness": 255},
            }},
        ],
        "scripts": [
            {"id": "good_night", "alias": "Good Night", "icon": "mdi:weather-night", "mode": "single", "sequence": [
                {"action": "light.turn_off", "target": {"entity_id": [e(uid) for uid in LIGHTS]}},
                {"action": "lock.lock", "target": {"entity_id": e("front_door_lock-main")}},
                {"action": "cover.close_cover",
                 "target": {"entity_id": [e("living_blinds-main"), e("bedroom_shutter-main")]}},
            ]},
            {"id": "bedtime_story", "alias": "Bedtime Story", "icon": "mdi:book-open-variant", "mode": "restart",
             "area": "Kids Room", "sequence": [
                {"action": "light.turn_off", "target": {"entity_id": e("kids_ceiling-main")}},
                {"action": "light.turn_on", "target": {"entity_id": e("night_light-main")},
                 "data": {"brightness": 30, "hs_color": [30, 70]}},
            ]},
        ],
        "automations": [
            {"id": "hall_light_motion", "alias": "Hallway light on motion", "triggers": [
                {"trigger": "state", "entity_id": e("hall_motion-main"), "to": "on"}],
             "conditions": [{"condition": "numeric_state", "entity_id": e("hall_motion-illuminance"), "below": 40}],
             "actions": [{"action": "light.turn_on", "target": {"entity_id": e("hall_ceiling-main")}}],
             "mode": "restart"},
            {"id": "blinds_sunset", "alias": "Close blinds at sunset", "triggers": [
                {"trigger": "sun", "event": "sunset"}],
             "actions": [{"action": "cover.close_cover", "target": {"entity_id": e("living_blinds-main")}}],
             "mode": "single"},
        ],
        "light_groups": [],
        "switch_as_x": [],
        "legacy_groups": {},
    }


LIGHTS = [
    f"{spec['id']}-main" for spec in DEVICES
    if any(entity["platform"] == "light" and entity["key"] == "main" for entity in spec["entities"])
]
