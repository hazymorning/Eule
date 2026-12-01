"""Writes design/src/main/res/drawable/icon_<name>.xml from the lucide-static 1.84.0 tarball.

Run by hand, never by the build: python3 design/icons/convert.py <path to lucide-static-1.84.0.tgz>
Every shape becomes one stroked path at stroke width 1.75 with round caps and joins; the colour is
set where the icon is drawn. The table below is the icon list of the specification (foundations 6.4).
"""

import pathlib
import sys
import tarfile
import xml.etree.ElementTree as ElementTree

VERSION = "1.84.0"

ICONS = {
    "light_ceiling": "lamp-ceiling",
    "light_floor": "lamp-floor",
    "light_desk": "lamp-desk",
    "light_table": "lamp",
    "light_wall": "lamp-wall-up",
    "light_bulb": "lightbulb",
    "light_strip": "blend",
    "outlet": "plug",
    "switch": "power",
    "heating": "flame",
    "thermostat": "thermometer",
    "cooling": "snowflake",
    "fan": "fan",
    "blind": "blinds",
    "curtain": "panel-top-open",
    "garage": "warehouse",
    "gate": "fence",
    "speaker": "speaker",
    "tv": "tv",
    "receiver": "radio",
    "scene": "circle-play",
    "humidity": "droplet",
    "air": "wind",
    "power": "zap",
    "battery": "battery-medium",
    "illuminance": "sun-dim",
    "sensor": "gauge",
    "door_open": "door-open",
    "door_closed": "door-closed",
    "window": "app-window",
    "motion": "footprints",
    "leak": "droplets",
    "smoke": "alarm-smoke",
    "detector": "circle-dot",
    "lock_closed": "lock",
    "lock_open": "lock-open",
    "camera": "cctv",
    "generic": "circle-dot",
    "scene_movie": "clapperboard",
    "scene_night": "moon",
    "scene_morning": "sunrise",
    "scene_evening": "sunset",
    "scene_dinner": "utensils",
    "scene_relax": "sofa",
    "scene_reading": "book-open",
    "scene_music": "music",
    "scene_off": "power-off",
    "scene_leave": "log-out",
    "scene_arrive": "house",
    "scene_bath": "bath",
    "scene_coffee": "coffee",
    "scene_sleep": "bed-double",
    "weather_clear_night": "moon",
    "weather_cloudy": "cloud",
    "weather_exceptional": "triangle-alert",
    "weather_fog": "cloud-fog",
    "weather_hail": "cloud-hail",
    "weather_lightning": "cloud-lightning",
    "weather_partly_cloudy": "cloud-sun",
    "weather_partly_cloudy_night": "cloud-moon",
    "weather_pouring": "cloud-rain-wind",
    "weather_rainy": "cloud-rain",
    "weather_snowy": "cloud-snow",
    "weather_sleet": "cloud-drizzle",
    "weather_sunny": "sun",
    "weather_windy": "wind",
    "weather_unknown": "cloud-off",
    "details": "sliders-horizontal",
    "chevron": "chevron-right",
    "back": "arrow-left",
    "close": "x",
    "search": "search",
    "add": "plus",
    "rename": "pencil",
    "move": "grip-vertical",
    "hide": "eye-off",
    "show": "eye",
    "pin": "pin",
    "unpin": "pin-off",
    "reset": "rotate-ccw",
    "undo": "undo-2",
    "backdrop": "image",
    "choose_image": "image-plus",
    "settings": "settings",
    "rooms": "layout-grid",
    "hint": "hand",
    "warning": "triangle-alert",
    "unavailable": "circle-off",
    "no_network": "wifi-off",
    "server_unreachable": "server-off",
    "server": "house",
    "address": "globe",
    "home_network": "house-wifi",
    "check": "check",
    "update": "download",
    "sign_out": "log-out",
    "brightness": "sun-medium",
    "volume": "volume-1",
    "play": "play",
    "pause": "pause",
    "previous": "skip-back",
    "next": "skip-forward",
    "open": "arrow-up",
    "stop": "square",
    "close_cover": "arrow-down",
    "warmer": "plus",
    "cooler": "minus",
    "mode_auto": "thermometer-sun",
    "mode_off": "power-off",
    "cleartext": "shield-alert",
}

STROKE_WIDTH = "1.75"
SVG = "{http://www.w3.org/2000/svg}"


def number(value):
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    return "0" if text == "-0" else text


def attribute(element, name, default=0.0):
    value = element.get(name)
    return float(value) if value is not None else default


def ellipse(cx, cy, rx, ry):
    return (
        f"M{number(cx - rx)},{number(cy)}"
        f"a{number(rx)},{number(ry)} 0 1,0 {number(2 * rx)},0"
        f"a{number(rx)},{number(ry)} 0 1,0 {number(-2 * rx)},0Z"
    )


def rect(element):
    x, y = attribute(element, "x"), attribute(element, "y")
    width, height = attribute(element, "width"), attribute(element, "height")
    rx = element.get("rx")
    ry = element.get("ry")
    rx = float(rx) if rx is not None else (float(ry) if ry is not None else 0.0)
    ry = float(ry) if ry is not None else rx
    rx, ry = min(rx, width / 2), min(ry, height / 2)
    if rx == 0 or ry == 0:
        return f"M{number(x)},{number(y)}h{number(width)}v{number(height)}h{number(-width)}Z"
    corner = f"a{number(rx)},{number(ry)} 0 0,1"
    return (
        f"M{number(x + rx)},{number(y)}h{number(width - 2 * rx)}{corner} {number(rx)},{number(ry)}"
        f"v{number(height - 2 * ry)}{corner} {number(-rx)},{number(ry)}"
        f"h{number(-(width - 2 * rx))}{corner} {number(-rx)},{number(-ry)}"
        f"v{number(-(height - 2 * ry))}{corner} {number(rx)},{number(-ry)}Z"
    )


def points(element):
    values = element.get("points").replace(",", " ").split()
    pairs = [values[i : i + 2] for i in range(0, len(values), 2)]
    return "M" + "L".join(f"{x},{y}" for x, y in pairs)


def path_data(element):
    tag = element.tag.removeprefix(SVG)
    if tag == "path":
        return element.get("d")
    if tag == "circle":
        r = attribute(element, "r")
        return ellipse(attribute(element, "cx"), attribute(element, "cy"), r, r)
    if tag == "ellipse":
        cx, cy = attribute(element, "cx"), attribute(element, "cy")
        return ellipse(cx, cy, attribute(element, "rx"), attribute(element, "ry"))
    if tag == "rect":
        return rect(element)
    if tag == "line":
        start = f"M{element.get('x1', '0')},{element.get('y1', '0')}"
        return f"{start}L{element.get('x2', '0')},{element.get('y2', '0')}"
    if tag == "polyline":
        return points(element)
    if tag == "polygon":
        return points(element) + "Z"
    raise ValueError(f"Unknown shape {tag}")


def drawable(svg_text):
    root = ElementTree.fromstring(svg_text)
    paths = [path_data(element) for element in root.iter() if element is not root]
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        f"<!-- Lucide {VERSION}, ISC licence: assets/licences/lucide-isc.txt. Written by design/icons/convert.py. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="24dp"',
        '    android:height="24dp"',
        '    android:viewportWidth="24"',
        '    android:viewportHeight="24">',
    ]
    for data in paths:
        lines += [
            "    <path",
            f'        android:pathData="{data}"',
            '        android:fillColor="#00000000"',
            '        android:strokeColor="#FF000000"',
            f'        android:strokeWidth="{STROKE_WIDTH}"',
            '        android:strokeLineCap="round"',
            '        android:strokeLineJoin="round" />',
        ]
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def main():
    tarball = pathlib.Path(sys.argv[1])
    output = pathlib.Path(__file__).resolve().parent.parent / "src" / "main" / "res" / "drawable"
    with tarfile.open(tarball) as archive:
        package = archive.extractfile("package/package.json").read().decode()
        if f'"version": "{VERSION}"' not in package:
            raise SystemExit(f"Expected lucide-static {VERSION}")
        for name, source in sorted(ICONS.items()):
            svg = archive.extractfile(f"package/icons/{source}.svg").read().decode()
            (output / f"icon_{name}.xml").write_text(drawable(svg))
    print(f"Wrote {len(ICONS)} icons to {output}")


if __name__ == "__main__":
    main()
