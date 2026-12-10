"""Writes design/src/main/res/drawable/glyph_<name>.xml from the lucide-static 1.84.0 tarball.

Run by hand, never by the build: python3 design/icons/convert.py <path to lucide-static-1.84.0.tgz>
Every shape becomes one stroked path at stroke width 1.6 with round caps and joins; the colour is
set where the glyph is drawn. The table lists every glyph of the Glyph enum.
"""

import pathlib
import sys
import tarfile
import xml.etree.ElementTree as ElementTree

VERSION = "1.84.0"

GLYPHS = {
    # Controls and navigation
    "back": "arrow-left",
    "close": "x",
    "chevron_right": "chevron-right",
    "chevron_left": "chevron-left",
    "chevron_up": "chevron-up",
    "chevron_down": "chevron-down",
    "settings": "settings",
    "play": "play",
    "pause": "pause",
    "next": "skip-forward",
    "previous": "skip-back",
    "volume": "volume-1",
    "volume_off": "volume-x",
    "power": "power",
    "check": "check",
    "star": "star",
    "plus": "plus",
    "minus": "minus",
    "arrow_down": "arrow-down",
    "arrow_up": "arrow-up",
    "warning": "triangle-alert",
    "offline": "wifi-off",
    "retry": "rotate-cw",
    "home": "house",
    "room": "sofa",
    "music": "music",
    "lights": "lightbulb",
    "link": "link",
    "details": "maximize-2",
    # Edit mode
    "edit": "pencil",
    "undo": "undo-2",
    "grip": "grip-vertical",
    "image": "image",
    "search": "search",
    "hidden": "eye-off",
    # Devices
    "light_ceiling": "lamp-ceiling",
    "light_floor": "lamp-floor",
    "light_desk": "lamp-desk",
    "light_table": "lamp",
    "light_wall": "lamp-wall-up",
    "light_strip": "blend",
    "outlet": "plug",
    "switch": "toggle-right",
    "heating": "flame",
    "heater": "heater",
    "thermostat": "thermometer",
    "cooling": "snowflake",
    "fan": "fan",
    "air_purifier": "air-vent",
    "blind": "blinds",
    "curtain": "panel-top-open",
    "garage": "warehouse",
    "gate": "fence",
    "speaker": "speaker",
    "tv": "tv",
    "receiver": "radio",
    "humidity": "droplet",
    "air": "wind",
    "energy": "zap",
    "battery": "battery-medium",
    "illuminance": "sun-dim",
    "sensor": "gauge",
    "door_open": "door-open",
    "door_closed": "door-closed",
    "window": "app-window",
    "motion": "footprints",
    "leak": "droplets",
    "smoke": "alarm-smoke",
    "lock_closed": "lock",
    "lock_open": "lock-open",
    "camera": "cctv",
    "dock": "house-plug",
    "locate": "locate-fixed",
    "spot": "scan",
    "washer": "washing-machine",
    "presence": "user",
    "calendar": "calendar",
    "generic": "circle-dot",
    # Rooms, beside the sofa, the house, the door, the sun, the flame, the bolt, the TV and the note above
    "bed": "bed-double",
    "kitchen": "cooking-pot",
    "dining": "utensils",
    "bath": "bath",
    "toilet": "toilet",
    "office": "laptop",
    "toys": "toy-brick",
    "car": "car",
    "garden": "tree-deciduous",
    "storage": "archive",
    "gym": "dumbbell",
    "workshop": "hammer",
    "library": "book-open",
    "closet": "shirt",
    "pool": "waves",
    # Weather conditions
    "weather_sunny": "sun",
    "weather_clear_night": "moon",
    "weather_cloudy": "cloud",
    "weather_partly_cloudy": "cloud-sun",
    "weather_fog": "cloud-fog",
    "weather_hail": "cloud-hail",
    "weather_lightning": "cloud-lightning",
    "weather_pouring": "cloud-rain-wind",
    "weather_rainy": "cloud-rain",
    "weather_drizzle": "cloud-drizzle",
    "weather_snowy": "cloud-snow",
    "weather_windy": "wind",
    "weather_exceptional": "cloud-alert",
}

# Drawn here because Lucide has no remote control, its square fills the grid where a stop sits as small as the
# arrows beside it, and its scene is sparkles, which look loud; same grid, stroke and corner style. A scene is
# Lucide's sunset without its arrow: a sun on the horizon, which neither rises nor sets. Lucide has no robot vacuum,
# and its bot is a chat robot's head: the vacuum is a round robot seen from above, its bumper's seam across its
# front and its laser turret behind it.
OWN_GLYPHS = {
    "vacuum": (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">'
        '<circle cx="12" cy="12" r="9"/>'
        '<path d="M4.2 7.5h15.6"/>'
        '<circle cx="12" cy="13" r="2.5"/></svg>'
    ),
    "remote": (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">'
        '<rect x="7" y="2" width="10" height="20" rx="3"/>'
        '<circle cx="12" cy="7.5" r="2"/>'
        '<path d="M10.5 13h3"/><path d="M10.5 16.5h3"/></svg>'
    ),
    "stop": (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">'
        '<rect x="6" y="6" width="12" height="12" rx="2"/></svg>'
    ),
    "scene": (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">'
        '<path d="M16 18a4 4 0 0 0-8 0"/><path d="M12 8v2"/>'
        '<path d="m4.93 10.93 1.41 1.41"/><path d="m19.07 10.93-1.41 1.41"/>'
        '<path d="M2 18h2"/><path d="M20 18h2"/><path d="M22 22H2"/></svg>'
    ),
}

# The reference draws its 24-unit icons at stroke 1.6.
STROKE_WIDTH = "1.6"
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


def drawable(svg_text, origin):
    root = ElementTree.fromstring(svg_text)
    paths = [path_data(element) for element in root.iter() if element is not root]
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        f"<!-- {origin}. Written by design/icons/convert.py. -->",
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
    lucide = f"Lucide {VERSION}, ISC licence: assets/licences/lucide-isc.txt"
    with tarfile.open(tarball) as archive:
        package = archive.extractfile("package/package.json").read().decode()
        if f'"version": "{VERSION}"' not in package:
            raise SystemExit(f"Expected lucide-static {VERSION}")
        for name, source in sorted(GLYPHS.items()):
            svg = archive.extractfile(f"package/icons/{source}.svg").read().decode()
            (output / f"glyph_{name}.xml").write_text(drawable(svg, lucide))
    for name, svg in OWN_GLYPHS.items():
        (output / f"glyph_{name}.xml").write_text(drawable(svg, "Drawn in the Lucide style"))
    print(f"Wrote {len(GLYPHS) + len(OWN_GLYPHS)} glyphs to {output}")


if __name__ == "__main__":
    main()
