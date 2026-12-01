"""The grown home: few areas, many entities, inconsistent names, groups, duplicates, unavailable devices.

Its owner runs Home Assistant in German, so its names are German as typed: self-setup has to read such names, and they
are Home Assistant data, not the app's copy.
"""

from collections.abc import Callable
from typing import Any

from catalog import (
    Spec,
    battery,
    binary,
    calendar,
    camera,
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
    number,
    player,
    power,
    restart,
    rssi,
    select,
    sensor,
    switch,
    temperature,
    thermostat,
    vacuum,
    valve,
    voltage,
    weather,
)

LOCATION = {
    "location_name": "Haus Berger",
    "latitude": 48.1372,
    "longitude": 11.5755,
    "elevation": 519,
    "time_zone": "Europe/Berlin",
    "unit_system": "metric",
    "country": "DE",
    "currency": "EUR",
    "language": "de",
}
OWNER = "Jonas"
LANGUAGE = "de"

# The three areas German onboarding creates; the kitchen ends up with one child device only.
AREAS = [
    {"name": "Wohnzimmer", "icon": "mdi:sofa"},
    {"name": "Küche"},
    {"name": "Schlafzimmer"},
]


def hue(simulated_id: str, name: str, main: Spec, area: str | None = None, model: str = "Hue color lamp",
        model_id: str = "LCA001", **fields: Any) -> Spec:
    return device(simulated_id, name, main, identify(), firmware("1.104.2", "1.122.2"), rssi(-66),
                  manufacturer="Signify Netherlands B.V.", model=model, model_id=model_id, sw_version="1.104.2",
                  via="hue_bridge", area=area, **fields)


def z2m(simulated_id: str, name: str, *entities: Spec, manufacturer: str, model: str, model_id: str | None = None,
        lqi: int = 96, **fields: Any) -> Spec:
    return device(simulated_id, name, *entities, linkquality(lqi), manufacturer=manufacturer, model=model,
                  model_id=model_id, via="z2m_bridge", **fields)


def tradfri(simulated_id: str, name: str, main: Spec, model: str = "TRADFRI bulb E27 WS opal 980lm",
            model_id: str = "LED1545G12", **fields: Any) -> Spec:
    return z2m(simulated_id, name, main,
               select("power_on_behavior", "Power-on behavior", ["off", "on", "toggle", "previous"], category="config"),
               firmware("2.3.087"),
               manufacturer="IKEA", model=model, model_id=model_id, **fields)


def aqara(simulated_id: str, name: str, temp: float, hum: float, level: float, pressure: float | None = None,
          **fields: Any) -> Spec:
    extra = [sensor("pressure", "Pressure", pressure, "atmospheric_pressure", "hPa")] if pressure else []
    return z2m(simulated_id, name, temperature(temp), humidity(hum), *extra, battery(level),
               voltage(2.9 + level / 1000, enabled=False), manufacturer="Aqara",
               model="Temperature and humidity sensor", model_id="WSDCGQ11LM", **fields)


def window(simulated_id: str, name: str, device_class: str = "window", level: float = 88, *, open_now: bool = False,
           **fields: Any) -> Spec:
    return z2m(simulated_id, name, binary("main", None, device_class, on=open_now), battery(level),
               voltage(3.0, enabled=False), manufacturer="Aqara", model="Door and window sensor", model_id="MCCGQ11LM",
               **fields)


def shelly_plug(simulated_id: str, name: str, watts: float = 0.0, kwh: float = 0.0, *, on: bool = False,
                **fields: Any) -> Spec:
    return device(simulated_id, name, switch(on=on), power(watts), energy(kwh), rssi(-61), restart(),
                  firmware("1.4.4", "1.5.1"),
                  manufacturer="Shelly", model="Shelly Plus Plug S", model_id="SNPL-00112EU", **fields)


TRACKS = [
    {"title": "Für Elise", "artist": "Ludwig van Beethoven", "album": "Klavierstücke", "duration": 175},
    {"title": "Ein Kompliment", "artist": "Sportfreunde Stiller", "album": "Die gute Seite", "duration": 230},
    {"title": "Major Tom (Völlig losgelöst)", "artist": "Peter Schilling", "album": "Fehler im System",
     "duration": 299},
]
TV_SOURCES = ["Live TV", "HDMI 1", "HDMI 2", "Netflix", "YouTube", "Prime Video", "Spotify"]

DEVICES = [
    # Hubs come first: other devices name them as their via device.
    device("hue_bridge", "Philips hue", sensor("zigbee", "Zigbee connectivity", "connected", "enum", None, None,
                                               category="diagnostic",
                                               options={"choices": ["connected", "disconnected"]}),
           manufacturer="Signify Netherlands B.V.", model="Philips hue bridge 2015", model_id="BSB002",
           sw_version="1.65.1965111030", mac="00:17:88:2b:4c:91"),
    device("z2m_bridge", "Zigbee2MQTT Bridge",
           binary("connection", "Connection state", "connectivity", on=True, category="diagnostic"),
           sensor("version", "Version", "2.6.3", None, None, None, category="diagnostic"), restart(),
           select("log_level", "Log level", ["error", "warning", "info", "debug"], "info", category="config"),
           manufacturer="Zigbee2MQTT", model="Bridge", sw_version="2.6.3"),
    hue("hue_color_1", "Hue color lamp 1", light(("color_temp", "hs"), 180, on=True, hs=(30, 64)), area="Wohnzimmer"),
    hue("hue_color_2", "Hue color lamp 2", light(("color_temp", "hs"), 254, on=False, hs=(240, 90))),
    hue("hue_color_3", "Hue color lamp 3", light(("color_temp", "hs"), on=False), available=False),
    hue("hue_white_1", "Hue white lamp 1", light(("brightness",), 200, on=False), area="Schlafzimmer",
        model="Hue white lamp", model_id="LWB010"),
    *[hue(f"hue_spot_{n}", f"Hue ambiance spot {n}", light(("color_temp",), 220, 3000, on=on),
          model="Hue ambiance spot", model_id="LTG002") for n, on in enumerate((True, True, True, False), 1)],
    hue("hue_go", "Hue Go", light(("color_temp", "hs"), 120, on=False, hs=(15, 85)), model="Hue Go", model_id="LLC020"),
    hue("hue_strip", "Hue lightstrip plus 1", light(("color_temp", "xy"), 90, on=True, xy=(0.45, 0.4)),
        area="Wohnzimmer", model="Hue lightstrip plus", model_id="LST002"),
    hue("sofa_lamp", "Wohnzimmer Stehlampe neben dem Sofa links", light(("color_temp",), 150, 2500, on=True),
        model="Hue white ambiance", model_id="LTA001"),
    hue("hue_motion", "Hue motion sensor 1", binary("main", None, "motion", on=False), model="Hue motion sensor",
        model_id="SML001"),
    tradfri("tradfri_1", "TRADFRI bulb E27 WS opal 980lm", light(("color_temp",), 254, 2700, on=False)),
    tradfri("tradfri_2", "TRADFRI bulb E14 W op/ch 400lm", light(("brightness",), 100, on=False),
            model="TRADFRI bulb E14 W op/ch 400lm", model_id="LED1649C5", rename="Nachtlicht Flur"),
    tradfri("zb_light_1", "0x84fd27fffe6d1a2e", light(("color_temp",), 200, 4000, on=False)),
    tradfri("old_kitchen", "[ALT] Küchenlicht", light(("brightness",), on=False), disabled=True),
    tradfri("kids_lamp", "Kidsroom lamp", light(("color_temp", "hs"), 180, on=False, hs=(300, 50)),
            model="TRADFRI bulb E27 CWS 806lm", model_id="LED1924G9"),
    tradfri("kids_ceiling", "Deckenleuchte Kinderzimmer mit Sternhimmel", light(("brightness",), 230, on=False)),
    tradfri("livng_lamp", "Livng Room Lamp", light(("color_temp",), 160, on=False)),
    tradfri("bedrom_ceiling", "Bedrom Ceiling", light(("brightness",), 70, on=True), area="Schlafzimmer"),
    tradfri("bath_spot_1", "x_Spot Bad 1", light(("brightness",), 255, on=False), model="TRADFRI bulb GU10 W 400lm",
            model_id="LED1837R5"),
    tradfri("bath_spot_2", "x_Spot Bad 2", light(("brightness",), 255, on=False), model="TRADFRI bulb GU10 W 400lm",
            model_id="LED1837R5"),
    device("shelly1_ab12cd", "Shelly1-AB12CD", switch("switch", on=False), rssi(-70),
           firmware("20230913-112003/v1.14.0-gcb84623"),
           binary("overpowering", "Overpowering", "problem", on=False, category="diagnostic"),
           manufacturer="Shelly", model="Shelly 1", model_id="SHSW-1", sw_version="v1.14.0"),
    device("shelly_1pm", "shellyplus1pm-a8032ab12cd4", switch("switch", on=True), power(11.2), energy(312.04),
           voltage(231.4), temperature(46.3, "device_temperature", "Device temperature", category="diagnostic"),
           sensor("uptime", "Uptime", "2026-11-12T06:40:00+00:00", "timestamp", None, None, category="diagnostic"),
           rssi(-63), restart(), firmware("1.4.4", "1.5.1"),
           manufacturer="Shelly", model="Shelly Plus 1PM", model_id="SNSW-001P16EU", sw_version="1.4.4",
           mac="a8:03:2a:b1:2c:d4"),
    device("shelly_2pm", "shellyplus2pm-c4d8d5a1b2c3", power(48.0), voltage(230.9), rssi(-59), restart(),
           firmware("1.4.4"), manufacturer="Shelly", model="Shelly Plus 2PM", model_id="SNSW-102P16EU"),
    device("shelly_2pm_0", "Dunstabzug", switch("switch", on=False), parent="shelly_2pm", area="Küche"),
    device("shelly_2pm_1", "Arbeitsplatte LED", switch("switch", on=True), parent="shelly_2pm"),
    device("tasmota_5f3a21", "tasmota_5F3A21", switch(on=False), power(0.0), rssi(-80), available=False,
           manufacturer="Tasmota", model="Nous A1T", sw_version="13.2.0"),
    shelly_plug("plug_washer", "Steckdose Waschmaschine", 3.1, 214.6, on=True),
    shelly_plug("plug_tv", "Steckdose TV", 1.2, 66.0, on=True),
    shelly_plug("plug_coffee", "Kaffeemaschine", 0.0, 38.9, on=False),
    shelly_plug("plug_test", "zz_Test Plug", on=False),
    shelly_plug("plug_tree", "Steckdose Weihnachtsbaum", 18.4, 2.2, on=True),
    shelly_plug("plug_desk", "Steckdose Arbeitszimmer Schreibtisch hinten", 74.0, 189.5, on=True),
    shelly_plug("plug_heater", "DO NOT USE - Heizlüfter", on=False),
    z2m("trv_wz", "Thermostat WZ", thermostat(20.4, 21.5, ("heat", "auto", "off")), battery(64),
        binary("window_open", "Window open", "window", on=False), manufacturer="Eurotronic", model="Spirit Zigbee",
        model_id="SPZB0001", area="Wohnzimmer"),
    z2m("trv_bad", "Heizung Bad", thermostat(21.9, 22.0, ("heat", "auto", "off")), battery(41),
        manufacturer="Eurotronic", model="Spirit Zigbee", model_id="SPZB0001"),
    z2m("trv_kids", "TRV Kinderzimmer", thermostat(19.6, 20.0, ("heat", "off")), battery(77),
        sensor("load_estimate", "Load estimate", -34, None, None, category="diagnostic"),
        number("window_detection", "Window open detection", 3, 1, 5, category="config"),
        manufacturer="Danfoss", model="Ally thermostat", model_id="eTRV0100"),
    device("aircon", "Klimaanlage Schlafzimmer",
           thermostat(23.1, 22.0, ("cool", "heat", "dry", "fan_only", "off"), "off", humidity_value=51),
           manufacturer="Daikin", model="FTXM25R", area="Schlafzimmer"),
    device("shutter_wz", "Rollladen Wohnzimmer", cover(100, "shutter", 15), power(0.0), rssi(-66),
           manufacturer="Shelly", model="Shelly Plus 2PM", model_id="SNSW-102P16EU", area="Wohnzimmer"),
    z2m("blind_sz", "Schlafzimmer Rollo", cover(80, "blind", 10), battery(49), manufacturer="IKEA",
        model="KADRILJ roller blind", model_id="E1926"),
    device("garage", "Garagen-Tor", cover(0, "garage", 12, positional=False), rssi(-74),
           manufacturer="Shelly", model="Shelly 1", model_id="SHSW-1"),
    device("awning", "Markise", cover(0, "awning", 20), manufacturer="Somfy", model="Sunea io"),
    device("sonos_arc", "Sonos Arc", player("playing", tracks=TRACKS, volume=0.18, values={"track": 1, "position": 40}),
           switch("switch", on=False, key="night_sound", name="Night sound", category="config", disabled=True),
           manufacturer="Sonos", model="Arc", sw_version="17.2"),
    device("sonos_kueche", "Küche", player("idle", tracks=TRACKS, volume=0.4), manufacturer="Sonos", model="One",
           sw_version="17.2"),
    device("webos", "LG webOS TV OLED55C1", player("off", "tv", content_type="tvshow", sources=TV_SOURCES,
                                                   features=["power", "volume", "mute", "source", "play", "pause"],
                                                   on_state="on", values={"source": "Live TV"}),
           manufacturer="LG", model="OLED55C1", sw_version="03.33.85"),
    device("chromecast", "Fernseher", player("idle", "tv", content_type="video", values={"app_name": "YouTube"},
                                             features=["play", "pause", "stop", "volume", "mute", "power"]),
           manufacturer="Google Inc.", model="Chromecast built-in"),
    device("spotify", "Spotify Jonas",
           player("playing", tracks=TRACKS, volume=0.18, values={"track": 1, "position": 40}, hidden=True,
                  features=["play", "pause", "next", "previous", "volume", "shuffle", "source"],
                  sources=["Sonos Arc", "Küche", "Pixel 8"]),
           entry_type="service", manufacturer="Spotify AB", model="Spotify Premium"),
    device("nuki", "Nuki Smart Lock 3.0 Pro", lock("locked", openable=True), binary("door", "Door", "door", on=False),
           battery(23), binary("battery_critical", "Battery critical", "battery", on=False, category="diagnostic"),
           manufacturer="Nuki", model="Smart Lock 3.0 Pro", sw_version="3.8.4"),
    device("cam_drive", "Kamera Einfahrt", camera("driveway", "Einfahrt"),
           binary("motion", "Bewegung", "motion", on=False), manufacturer="Reolink", model="RLC-520A",
           sw_version="v3.0.0.2356"),
    device("cam_e1", "Reolink E1 Zoom", camera("entrance", "E1"), available=False, manufacturer="Reolink",
           model="E1 Zoom"),
    aqara("temp_bad", "Temperatur Bad", 22.3, 68, 71, 951.2),
    aqara("temp_sz", "Temp Schlafzimmer", 19.1, 52, 88, area="Schlafzimmer"),
    aqara("temp_keller", "Thermometer Keller", 13.4, 71, 34, 952.0),
    aqara("temp_dead", "0x00158d0001a2b3c4", 20.0, 50, 2, available=False),
    aqara("temp_kids", "Temperatur & Luftfeuchte Kinderzimmer", 20.8, 47, 93),
    aqara("temp_balkon", "Balkon Temp", 3.9, 88, 61),
    device("netatmo_in", "Netatmo Wetterstation", temperature(21.2), humidity(45),
           sensor("co2", "CO2", 810, "carbon_dioxide", "ppm", area="Wohnzimmer"),
           sensor("noise", "Lautstärke", 38, "sound_pressure", "dB"),
           sensor("pressure", "Luftdruck", 1012.6, "atmospheric_pressure", "hPa"),
           manufacturer="Netatmo", model="Smart Home Weather Station", model_id="NAMain"),
    device("netatmo_out", "Netatmo Außenmodul", temperature(4.1), humidity(86), battery(57),
           manufacturer="Netatmo", model="Outdoor Module", model_id="NAModule1", via="netatmo_in"),
    window("win_bad", "Fenster Bad"),
    window("door_front", "Haustür", "door"),
    window("door_terrace", "Terrassentür", "door", open_now=True),
    window("win_kids", "Fenster Kinderzimmer"),
    window("win_cellar", "Kellerfenster", level=0, available=False),
    window("win_wz_l", "Fenster WZ links", area="Wohnzimmer"),
    window("win_wz_r", "Fenster WZ rechts", open_now=True, area="Wohnzimmer"),
    z2m("motion_stairs", "Bewegungsmelder Treppenhaus Obergeschoss", binary("main", None, "occupancy", on=False),
        sensor("illuminance", "Illuminance", 34, "illuminance", "lx"), battery(80),
        number("occupancy_timeout", "Occupancy timeout", 90, 0, 600, 10, "s", category="config"),
        manufacturer="Aqara", model="Motion sensor P1", model_id="RTCGQ14LM"),
    z2m("pir_flur", "PIR Flur", binary("main", None, "motion", on=True), battery(55), manufacturer="Aqara",
        model="Motion sensor", model_id="RTCGQ11LM"),
    z2m("leak_keller", "Wassermelder Keller", binary("main", None, "moisture", on=False), battery(98),
        manufacturer="Aqara", model="Water leak sensor", model_id="SJCGQ11LM"),
    z2m("smoke_flur", "Rauchmelder Flur", binary("main", None, "smoke", on=False), battery(91),
        binary("test", "Test", "problem", on=False, category="diagnostic"), manufacturer="Heiman",
        model="Smoke detector", model_id="HS1SA"),
    device("meter", "Stromzähler", power(1834.5, name="Leistung"), energy(10422.7, name="Verbrauch gesamt"),
           *[power(value, f"power_{phase}", f"Phase {phase.upper()} Leistung") for phase, value in
             (("a", 612.0), ("b", 801.4), ("c", 421.1))],
           voltage(229.8, "Phase A Spannung"),
           sensor("frequency", "Frequenz", 50.0, "frequency", "Hz", category="diagnostic"),
           manufacturer="Shelly", model="Shelly Pro 3EM", model_id="SPEM-003CEBEU"),
    device("pv", "PV Anlage", power(412.0, name="PV Leistung"), energy(3.1, "energy_today", "Ertrag heute"),
           energy(8123.4, "energy_total", "Ertrag gesamt"),
           sensor("status", "Status", "running", "enum", None, None,
                  options={"choices": ["running", "standby", "error"]}),
           manufacturer="Fronius", model="Symo GEN24 8.0 Plus", sw_version="1.30.7-1"),
    device("fritzbox", "FRITZ!Box 7590 AX",
           binary("connection", "Connection", "connectivity", on=True, category="diagnostic"),
           sensor("download", "Download throughput", 12.4, "data_rate", "kB/s", category="diagnostic"),
           sensor("upload", "Upload throughput", 3.1, "data_rate", "kB/s", category="diagnostic"),
           sensor("external_ip", "External IP", "203.0.113.42", None, None, None, category="diagnostic"),
           sensor("uptime", "Connection uptime", "2026-11-25T03:12:00+00:00", "timestamp", None, None,
                  category="diagnostic"),
           switch("switch", on=False, key="guest_wifi", name="Wi-Fi Gastzugang", category="config"),
           restart("Reboot"), manufacturer="AVM", model="FRITZ!Box 7590 AX", sw_version="8.02"),
    device("sysmon", "System Monitor", sensor("cpu", "Processor use", 7.3, None, "%"),
           sensor("memory", "Memory usage", 41.8, None, "%"), sensor("disk", "Disk usage /", 63.2, None, "%"),
           sensor("last_boot", "Last boot", "2026-11-20T04:02:11+00:00", "timestamp", None, None),
           entry_type="service", manufacturer="System Monitor"),
    device("pixel", "Pixel 8", sensor("battery_level", "Battery level", 76, "battery", "%"),
           sensor("battery_state", "Battery state", "discharging", "enum", None, None,
                  options={"choices": ["charging", "discharging", "full", "not_charging"]}),
           sensor("charger", "Charger type", "none", None, None, None),
           sensor("steps", "Steps sensor", 4210, None, "steps", "total_increasing"),
           manufacturer="Google", model="Pixel 8", sw_version="16"),
    device("robi", "Robi", vacuum(), battery(100),
           select("mop", "Mop intensity", ["off", "mild", "moderate", "intense"], category="config"),
           sensor("filter", "Filter time left", 41, "duration", "h", None, category="diagnostic"),
           switch("switch", on=False, key="dnd", name="Do not disturb", category="config"),
           manufacturer="Roborock", model="Roborock S7", sw_version="01.12.44"),
    device("fan_sz", "Ventilator Schlafzimmer", fan(20, 4, on=False, oscillate=True), manufacturer="Xiaomi",
           model="Mi Smart Standing Fan 2"),
    device("purifier", "Luftreiniger", fan(33, 3, on=True, oscillate=False),
           sensor("pm25", "PM2.5", 6, "pm25", "µg/m³"), manufacturer="IKEA", model="STARKVIND"),
    device("valve_beet", "Bewässerung Hochbeet", valve(0), battery(85), manufacturer="Gardena",
           model="Smart Water Control"),
    z2m("dimmer", "Hue dimmer switch 1", event("action", "Action", ["on_press", "off_press", "up_press", "down_press"]),
        battery(65), manufacturer="Philips", model="Hue dimmer switch", model_id="324131092621"),
    z2m("styrbar", "IKEA STYRBAR", event("action", "Action", ["on", "off", "brightness_move_up", "arrow_left_click"]),
        battery(100), manufacturer="IKEA", model="STYRBAR remote control", model_id="E2001/E2002"),
    device("bell", "Türklingel", event("ring", "Klingel", ["ring"], "doorbell"), manufacturer="Ring",
           model="Video Doorbell 4"),
    device("forecast", "Haus Berger", weather("Vorhersage", "rainy", 5.2, [
        day("rainy", 7.0, 3.5, 5.2, 90, 24.0),
        day("cloudy", 6.0, 2.0, 0.4, 30, 15.0),
        day("partlycloudy", 5.0, -1.0, 0.0, 10, 9.0),
        day("snowy-rainy", 3.0, -0.5, 3.1, 70, 18.0),
        day("snowy", 0.5, -4.0, 4.0, 80, 12.0),
        day("sunny", 1.5, -6.0, 0.0, 0, 6.0),
        day("cloudy", 2.0, -3.0, 0.1, 20, 10.0),
    ], humidity=91, pressure=1009.8, wind_speed=21.6, wind_bearing=250, cloud_coverage=100,
        apparent_temperature=1.4), entry_type="service", manufacturer="Simulated weather service", model="Forecast"),
    device("kalender", "Familie", calendar([later_today("Elternabend", 120, 90, "Grundschule")]),
           entry_type="service", manufacturer="Simulated calendar service", model="Calendar"),
    device("owm", "OpenWeatherMap", weather(None, "cloudy", 5.6, [
        day("cloudy", 6.8, 3.1, 3.0, 70, 22.0),
        day("cloudy", 6.2, 1.8, 0.2, 20, 14.0),
        day("sunny", 4.7, -1.4, 0.0, 0, 8.0),
        day("rainy", 3.4, 0.0, 2.2, 60, 16.0),
        day("snowy", 1.2, -3.6, 3.5, 75, 11.0),
    ], humidity=89, pressure=1010.0, wind_speed=19.4, wind_bearing=245), entry_type="service",
           manufacturer="OpenWeather", model="Onecall 3.0"),
]

TEMPLATES = [
    {
        "sensor": [
            {"name": "Lichter an", "unique_id": "lights_on", "icon": "mdi:lightbulb-group",
             "state": "{{ states.light | selectattr('state', 'eq', 'on') | list | count }}"},
            {"name": "Stromkosten heute", "unique_id": "power_cost_today", "unit_of_measurement": "EUR",
             "device_class": "monetary", "state": "{{ 1.37 }}"},
        ],
        "binary_sensor": [
            {"name": "Jemand zuhause", "unique_id": "someone_home", "device_class": "occupancy",
             "state": "{{ is_state('person.jonas', 'home') }}"},
        ],
    },
]

HELPERS = [
    {"domain": "input_boolean", "name": "Urlaubsmodus", "icon": "mdi:palm-tree"},
    {"domain": "input_boolean", "name": "Gäste da", "icon": "mdi:account-group"},
    {"domain": "input_number", "name": "Wunschtemperatur", "min": 16, "max": 26, "step": 0.5, "mode": "slider",
     "unit_of_measurement": "°C", "icon": "mdi:thermometer"},
    {"domain": "input_select", "name": "Hausmodus", "options": ["Normal", "Abwesend", "Nacht", "Party"]},
    {"domain": "counter", "name": "Waschgänge", "initial": 0, "step": 1},
    {"domain": "timer", "name": "Kochtimer", "duration": "00:10:00"},
    {"domain": "input_datetime", "name": "Wecker", "has_date": False, "has_time": True},
    {"domain": "input_text", "name": "Notiz"},
]


def extras(e: Callable[[str], str]) -> dict[str, Any]:
    """Return the groups, scenes, scripts and automations; e() turns a simulated unique id into its entity id."""
    return {
        "light_groups": [
            {"name": "Küche Spots", "members": [e(f"hue_spot_{n}-main") for n in range(1, 5)], "hide_members": False},
            {"name": "Wohnzimmer Lichter", "members": [e("hue_color_1-main"), e("hue_strip-main"), e("sofa_lamp-main")],
             "hide_members": True, "area": "Wohnzimmer"},
        ],
        "switch_as_x": [
            {"switch": e("shelly1_ab12cd-main"), "rename": "Licht Flur"},
            {"switch": e("plug_tree-main")},
        ],
        "legacy_groups": {
            "erdgeschoss": {"name": "Erdgeschoss", "entities": [
                e("hue_color_1-main"), e("hue_color_2-main"), e("tradfri_1-main"), e("plug_tv-main")]},
            "alle_fenster": {"name": "Alle Fenster", "entities": [
                e("win_bad-main"), e("win_kids-main"), e("win_wz_l-main"), e("win_wz_r-main"), e("win_cellar-main")]},
        },
        "scenes": [
            {"id": "1700000000001", "name": "Abendstimmung", "entities": {
                e("hue_color_1-main"): {"state": "on", "brightness": 120, "hs_color": [30, 70]},
                e("sofa_lamp-main"): {"state": "on", "brightness": 90, "color_temp_kelvin": 2200}}},
            {"id": "1700000000002", "name": "Kino", "icon": "mdi:movie", "entities": {
                e("hue_color_1-main"): {"state": "off"}, e("hue_strip-main"): {"state": "on", "brightness": 40},
                e("shutter_wz-main"): {"state": "closed", "current_position": 0}}},
            {"id": "1700000000003", "name": "Alles aus", "entities": {
                e(uid): {"state": "off"} for uid in ("hue_color_1-main", "hue_color_2-main", "sofa_lamp-main",
                                                     "bedrom_ceiling-main", "hue_strip-main")}},
        ],
        "scripts": [
            {"id": "gute_nacht", "alias": "Gute Nacht", "icon": "mdi:sleep", "sequence": [
                {"action": "light.turn_off", "target": {"entity_id": "all"}},
                {"action": "lock.lock", "target": {"entity_id": e("nuki-main")}}]},
            {"id": "kaffee", "alias": "Kaffee kochen", "sequence": [
                {"action": "switch.turn_on", "target": {"entity_id": e("plug_coffee-main")}},
                {"delay": {"minutes": 5}},
                {"action": "switch.turn_off", "target": {"entity_id": e("plug_coffee-main")}}]},
            {"id": "test_script_alt", "alias": "test script alt", "sequence": [
                {"action": "persistent_notification.create", "data": {"message": "test"}}]},
        ],
        "automations": [
            automation("1700000000101", "Licht Flur bei Bewegung", e("pir_flur-main"), "on", "switch.turn_on",
                       e("shelly1_ab12cd-main")),
            automation("1700000000102", "Rollladen runter bei Sonnenuntergang", None, None, "cover.close_cover",
                       e("shutter_wz-main"), sun="sunset"),
            automation("1700000000103", "Weihnachtsbaum an", None, None, "switch.turn_on", e("plug_tree-main"),
                       time="16:30:00"),
            automation("1700000000104", "Waschmaschine fertig", e("plug_washer-power"), None,
                       "persistent_notification.create", None, below=5, data={"message": "Waschmaschine ist fertig"}),
            automation("1700000000105", "Heizung Urlaubsmodus", "input_boolean.urlaubsmodus", "on",
                       "climate.set_temperature", e("trv_wz-main"), data={"temperature": 16}),
            automation("1700000000106", "Alte Automation", None, None, "light.turn_on", e("tradfri_1-main"),
                       time="06:00:00", enabled=False),
            automation("1700000000107", "New automation", None, None, "light.toggle", e("hue_go-main"),
                       time="23:59:00", enabled=False),
            automation("1700000000108", "Garage zu nach 10 min", e("garage-main"), "open", "cover.close_cover",
                       e("garage-main"), for_minutes=10),
            automation("1700000000109", "Kaffeemaschine aus", e("plug_coffee-main"), "on", "switch.turn_off",
                       e("plug_coffee-main"), for_minutes=30),
            automation("1700000000110", "Alarm Wassermelder", e("leak_keller-main"), "on",
                       "persistent_notification.create", None, data={"message": "Wasser im Keller"}),
        ],
    }


def automation(automation_id: str, alias: str, entity_id: str | None, to: str | None, action: str,
               target: str | list[str] | None, *, sun: str | None = None, time: str | None = None,
               below: float | None = None, for_minutes: int | None = None, data: dict[str, Any] | None = None,
               enabled: bool = True) -> Spec:
    if sun:
        trigger = {"trigger": "sun", "event": sun}
    elif time:
        trigger = {"trigger": "time", "at": time}
    elif below is not None:
        trigger = {"trigger": "numeric_state", "entity_id": entity_id, "below": below}
    else:
        trigger = {"trigger": "state", "entity_id": entity_id, "to": to}
        if for_minutes:
            trigger["for"] = {"minutes": for_minutes}
    step = {"action": action}
    if target:
        step["target"] = {"entity_id": target}
    if data:
        step["data"] = data
    spec = {"id": automation_id, "alias": alias, "description": "", "triggers": [trigger], "conditions": [],
            "actions": [step], "mode": "single"}
    if not enabled:
        spec["enabled"] = False
    return spec
