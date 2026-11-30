"""Builders for simulated devices and entities as the simulated integration reads them.

Keys beyond the integration's own: "area" (assigned through the registry like a user
would), "hidden" and "disabled" (set by the user), "rename" (a name given by the user).
"""

from __future__ import annotations

from typing import Any


def entity(platform: str, key: str = "main", name: str | None = None, **fields: Any) -> dict[str, Any]:
    spec = {"platform": platform, "key": key, "name": name}
    spec.update({field: value for field, value in fields.items() if value is not None})
    return spec


def device(simulated_id: str, name: str, *entities: dict[str, Any], **fields: Any) -> dict[str, Any]:
    spec = {"id": simulated_id, "name": name, "entities": list(entities)}
    spec.update({field: value for field, value in fields.items() if value is not None})
    return spec


def light(modes=("brightness",), on=False, brightness=200, kelvin=2700, hs=None, xy=None, effects=None, **fields):
    state = {"on": on, "brightness": brightness, "color_temp_kelvin": kelvin}
    if hs:
        state |= {"hs_color": list(hs), "color_mode": "hs"}
    if xy:
        state |= {"xy_color": list(xy), "color_mode": "xy"}
    options = {"color_modes": list(modes)}
    if effects:
        options["effects"] = effects
    return entity("light", fields.pop("key", "main"), fields.pop("name", None), state=state, options=options, **fields)


def switch(on=False, device_class="outlet", **fields):
    return entity("switch", fields.pop("key", "main"), fields.pop("name", None), device_class=device_class, state={"on": on}, **fields)


def sensor(key, name, value, device_class=None, unit=None, state_class="measurement", **fields):
    return entity("sensor", key, name, device_class=device_class, unit=unit, state_class=state_class, state={"value": value}, **fields)


def binary(key, name, on, device_class, **fields):
    return entity("binary_sensor", key, name, device_class=device_class, state={"on": on}, **fields)


def temperature(value, key="temperature", name="Temperature", **fields):
    return sensor(key, name, value, "temperature", "°C", **fields)


def humidity(value, key="humidity", name="Humidity", **fields):
    return sensor(key, name, value, "humidity", "%", **fields)


def power(value, key="power", name="Power", **fields):
    return sensor(key, name, value, "power", "W", **fields)


def energy(value, key="energy", name="Energy", **fields):
    return sensor(key, name, value, "energy", "kWh", "total_increasing", **fields)


def battery(level, name="Battery", **fields):
    return sensor("battery", name, level, "battery", "%", category="diagnostic", **fields)


def rssi(value, name="Signal strength"):
    return sensor("rssi", name, value, "signal_strength", "dBm", category="diagnostic", enabled=False)


def linkquality(value, name="Linkquality"):
    return sensor("linkquality", name, value, None, "lqi", category="diagnostic", icon="mdi:signal")


def voltage(value, name="Voltage", **fields):
    return sensor("voltage", name, value, "voltage", "V", category="diagnostic", **fields)


def firmware(installed, latest=None, name="Firmware"):
    return entity("update", "firmware", name, category="config", state={"installed": installed, "latest": latest or installed})


def identify():
    return entity("button", "identify", "Identify", category="config", device_class="identify")


def restart(name="Restart"):
    return entity("button", "restart", name, category="config", device_class="restart")


def select(key, name, choices, option=None, **fields):
    return entity("select", key, name, state={"option": option or choices[0]}, options={"choices": choices}, **fields)


def number(key, name, value, minimum, maximum, step=1, unit=None, **fields):
    return entity("number", key, name, unit=unit, state={"value": value},
                  options={"min": minimum, "max": maximum, "step": step, "mode": "box"}, **fields)


def thermostat(current, target, modes=("heat", "off"), mode="heat", humidity_value=None, presets=None, **fields):
    state = {"current_temperature": current, "temperature": target, "hvac_mode": mode}
    if humidity_value is not None:
        state["current_humidity"] = humidity_value
    options = {"hvac_modes": list(modes), "min_temp": 5, "max_temp": 30, "step": 0.5}
    if presets:
        options["presets"] = presets
        state["preset_mode"] = presets[0]
    return entity("climate", fields.pop("key", "main"), fields.pop("name", None), state=state, options=options, **fields)


def cover(position, device_class="shade", travel=12, positional=True, **fields):
    return entity("cover", fields.pop("key", "main"), fields.pop("name", None), device_class=device_class,
                  state={"position": position}, options={"travel": travel, "position": positional}, **fields)


def player(state="idle", device_class="speaker", tracks=None, sources=None, features=None, volume=0.3, **fields):
    options = {"tracks": tracks or []}
    if sources:
        options["sources"] = sources
    if features:
        options["features"] = features
    if fields.get("content_type"):
        options["content_type"] = fields.pop("content_type")
    if fields.get("on_state"):
        options["on_state"] = fields.pop("on_state")
    values = {"state": state, "volume": volume}
    values.update(fields.pop("values", {}))
    return entity("media_player", fields.pop("key", "main"), fields.pop("name", None), device_class=device_class,
                  state=values, options=options, **fields)


def lock(state="locked", openable=False, **fields):
    return entity("lock", fields.pop("key", "main"), fields.pop("name", None), state={"state": state},
                  options={"open": openable, "delay": 1.5}, **fields)


def camera(scene, label, **fields):
    return entity("camera", fields.pop("key", "main"), fields.pop("name", None), options={"scene": scene, "label": label}, **fields)


def vacuum(activity="docked", fan_speeds=("quiet", "balanced", "turbo", "max"), **fields):
    return entity("vacuum", fields.pop("key", "main"), fields.pop("name", None),
                  state={"activity": activity, "fan_speed": fan_speeds[1]}, options={"fan_speeds": list(fan_speeds)}, **fields)


def fan(on=False, percentage=40, speed_count=10, oscillate=True, **fields):
    return entity("fan", fields.pop("key", "main"), fields.pop("name", None), state={"on": on, "percentage": percentage},
                  options={"speed_count": speed_count, "oscillate": oscillate}, **fields)


def valve(position=0, device_class="water", **fields):
    return entity("valve", fields.pop("key", "main"), fields.pop("name", None), device_class=device_class,
                  state={"position": position}, options={"position": False}, **fields)


def event(key, name, event_types, device_class="button", **fields):
    return entity("event", key, name, device_class=device_class, options={"event_types": event_types}, **fields)


def weather(name, condition, temperature, days, **values):
    state = {"condition": condition, "temperature": temperature}
    state.update(values)
    return entity("weather", "main", name, state=state, options={"daily": days})


def day(condition, high, low, precipitation=0.0, probability=0, wind_speed=12.0):
    return {"condition": condition, "high": high, "low": low, "precipitation": precipitation,
            "probability": probability, "wind_speed": wind_speed}


def climate_sensor(simulated_id, name, area, temp, hum, level, *extra, **fields):
    return device(simulated_id, name, temperature(temp), humidity(hum), battery(level), rssi(-68), *extra,
                  manufacturer=fields.pop("manufacturer", "Aqara"), model=fields.pop("model", "Temperature and Humidity Sensor T1"),
                  model_id=fields.pop("model_id", "WSDCGQ12LM"), sw_version="0.0.0_0027", area=area, **fields)


def contact(simulated_id, name, area, device_class, open_now=False, level=90, **fields):
    return device(simulated_id, name, binary("main", None, open_now, device_class), battery(level), rssi(-71),
                  manufacturer=fields.pop("manufacturer", "Aqara"), model=fields.pop("model", "Door and Window Sensor P2"),
                  model_id="MCCGQ13LM", area=area, **fields)
