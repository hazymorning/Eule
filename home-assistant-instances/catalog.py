"""Builders for simulated devices and entities as the simulated integration reads them.

Keys beyond the integration's own: "area" (assigned through the registry like a user
would), "hidden" and "disabled" (set by the user), "rename" (a name given by the user).
"""

from __future__ import annotations

from typing import Any

type Spec = dict[str, Any]


def entity(platform: str, key: str = "main", name: str | None = None, **fields: Any) -> Spec:
    spec = {"platform": platform, "key": key, "name": name}
    spec.update({field: value for field, value in fields.items() if value is not None})
    return spec


def device(simulated_id: str, name: str, *entities: Spec, **fields: Any) -> Spec:
    spec = {"id": simulated_id, "name": name, "entities": list(entities)}
    spec.update({field: value for field, value in fields.items() if value is not None})
    return spec


def light(modes: tuple[str, ...] = ("brightness",), brightness: int = 200, kelvin: int = 2700,
          hs: tuple[float, float] | None = None, xy: tuple[float, float] | None = None,
          effects: list[str] | None = None, *, on: bool = False, **fields: Any) -> Spec:
    state = {"on": on, "brightness": brightness, "color_temp_kelvin": kelvin}
    if hs:
        state |= {"hs_color": list(hs), "color_mode": "hs"}
    if xy:
        state |= {"xy_color": list(xy), "color_mode": "xy"}
    options: dict[str, Any] = {"color_modes": list(modes)}
    if effects:
        options["effects"] = effects
    return entity("light", fields.pop("key", "main"), fields.pop("name", None), state=state, options=options, **fields)


def switch(device_class: str = "outlet", *, on: bool = False, **fields: Any) -> Spec:
    return entity("switch", fields.pop("key", "main"), fields.pop("name", None), device_class=device_class,
                  state={"on": on}, **fields)


def sensor(key: str, name: str | None, value: float | str | None, device_class: str | None = None,
           unit: str | None = None, state_class: str | None = "measurement", **fields: Any) -> Spec:
    return entity("sensor", key, name, device_class=device_class, unit=unit, state_class=state_class,
                  state={"value": value}, **fields)


def binary(key: str, name: str | None, device_class: str, *, on: bool, **fields: Any) -> Spec:
    return entity("binary_sensor", key, name, device_class=device_class, state={"on": on}, **fields)


def temperature(value: float, key: str = "temperature", name: str = "Temperature", **fields: Any) -> Spec:
    return sensor(key, name, value, "temperature", "°C", **fields)


def humidity(value: float, key: str = "humidity", name: str = "Humidity", **fields: Any) -> Spec:
    return sensor(key, name, value, "humidity", "%", **fields)


def power(value: float, key: str = "power", name: str = "Power", **fields: Any) -> Spec:
    return sensor(key, name, value, "power", "W", **fields)


def energy(value: float, key: str = "energy", name: str = "Energy", **fields: Any) -> Spec:
    return sensor(key, name, value, "energy", "kWh", "total_increasing", **fields)


def battery(level: float, name: str = "Battery", **fields: Any) -> Spec:
    return sensor("battery", name, level, "battery", "%", category="diagnostic", **fields)


def rssi(value: float, name: str = "Signal strength") -> Spec:
    return sensor("rssi", name, value, "signal_strength", "dBm", category="diagnostic", enabled=False)


def linkquality(value: float, name: str = "Linkquality") -> Spec:
    return sensor("linkquality", name, value, None, "lqi", category="diagnostic", icon="mdi:signal")


def voltage(value: float, name: str = "Voltage", **fields: Any) -> Spec:
    return sensor("voltage", name, value, "voltage", "V", category="diagnostic", **fields)


def firmware(installed: str, latest: str | None = None, name: str = "Firmware") -> Spec:
    return entity("update", "firmware", name, category="config",
                  state={"installed": installed, "latest": latest or installed})


def identify() -> Spec:
    return entity("button", "identify", "Identify", category="config", device_class="identify")


def restart(name: str = "Restart") -> Spec:
    return entity("button", "restart", name, category="config", device_class="restart")


def select(key: str, name: str, choices: list[str], option: str | None = None, **fields: Any) -> Spec:
    return entity("select", key, name, state={"option": option or choices[0]}, options={"choices": choices}, **fields)


def number(key: str, name: str, value: float, minimum: float, maximum: float, step: float = 1,
           unit: str | None = None, **fields: Any) -> Spec:
    return entity("number", key, name, unit=unit, state={"value": value},
                  options={"min": minimum, "max": maximum, "step": step, "mode": "box"}, **fields)


def thermostat(current: float, target: float, modes: tuple[str, ...] = ("heat", "off"), mode: str = "heat",
               humidity_value: float | None = None, presets: list[str] | None = None, **fields: Any) -> Spec:
    state: dict[str, Any] = {"current_temperature": current, "temperature": target, "hvac_mode": mode}
    if humidity_value is not None:
        state["current_humidity"] = humidity_value
    options: dict[str, Any] = {"hvac_modes": list(modes), "min_temp": 5, "max_temp": 30, "step": 0.5}
    if presets:
        options["presets"] = presets
        state["preset_mode"] = presets[0]
    return entity("climate", fields.pop("key", "main"), fields.pop("name", None), state=state, options=options,
                  **fields)


def cover(position: int, device_class: str = "shade", travel: float = 12, *, positional: bool = True,
          **fields: Any) -> Spec:
    return entity("cover", fields.pop("key", "main"), fields.pop("name", None), device_class=device_class,
                  state={"position": position}, options={"travel": travel, "position": positional}, **fields)


def player(state: str = "idle", device_class: str = "speaker", tracks: list[dict[str, Any]] | None = None,
           sources: list[str] | None = None, features: list[str] | None = None, volume: float = 0.3,
           **fields: Any) -> Spec:
    options: dict[str, Any] = {"tracks": tracks or []}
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


def remote(**fields: Any) -> Spec:
    return entity("remote", fields.pop("key", "remote"), fields.pop("name", None), state={"on": True}, **fields)


def calendar(events: list[Spec], **fields: Any) -> Spec:
    return entity("calendar", fields.pop("key", "main"), fields.pop("name", None), options={"events": events},
                  **fields)


def later_today(summary: str, minutes_from_now: int, duration: int = 60, location: str | None = None) -> Spec:
    """Return an event that starts minutes_from_now after each time it is read, so it never lies in the past."""
    return {"summary": summary, "in": minutes_from_now, "duration": duration, "location": location}


def lock(state: str = "locked", *, openable: bool = False, **fields: Any) -> Spec:
    return entity("lock", fields.pop("key", "main"), fields.pop("name", None), state={"state": state},
                  options={"open": openable, "delay": 1.5}, **fields)


def camera(scene: str, label: str, **fields: Any) -> Spec:
    return entity("camera", fields.pop("key", "main"), fields.pop("name", None),
                  options={"scene": scene, "label": label}, **fields)


def vacuum(activity: str = "docked", fan_speeds: tuple[str, ...] = ("quiet", "balanced", "turbo", "max"),
           **fields: Any) -> Spec:
    return entity("vacuum", fields.pop("key", "main"), fields.pop("name", None),
                  state={"activity": activity, "fan_speed": fan_speeds[1]}, options={"fan_speeds": list(fan_speeds)},
                  **fields)


def fan(percentage: int = 40, speed_count: int = 10, *, on: bool = False, oscillate: bool = True,
        **fields: Any) -> Spec:
    return entity("fan", fields.pop("key", "main"), fields.pop("name", None),
                  state={"on": on, "percentage": percentage},
                  options={"speed_count": speed_count, "oscillate": oscillate}, **fields)


def valve(position: int = 0, device_class: str = "water", **fields: Any) -> Spec:
    return entity("valve", fields.pop("key", "main"), fields.pop("name", None), device_class=device_class,
                  state={"position": position}, options={"position": False}, **fields)


def event(key: str, name: str, event_types: list[str], device_class: str = "button", **fields: Any) -> Spec:
    return entity("event", key, name, device_class=device_class, options={"event_types": event_types}, **fields)


def weather(name: str | None, condition: str, temperature: float, days: list[Spec], **values: float) -> Spec:
    state: dict[str, Any] = {"condition": condition, "temperature": temperature}
    state.update(values)
    return entity("weather", "main", name, state=state, options={"daily": days})


def day(condition: str, high: float, low: float, precipitation: float = 0.0, probability: int = 0,
        wind_speed: float = 12.0) -> Spec:
    return {"condition": condition, "high": high, "low": low, "precipitation": precipitation,
            "probability": probability, "wind_speed": wind_speed}


def climate_sensor(simulated_id: str, name: str, area: str, temp: float, hum: float, level: float, *extra: Spec,
                   **fields: Any) -> Spec:
    return device(simulated_id, name, temperature(temp), humidity(hum), battery(level), rssi(-68), *extra,
                  manufacturer=fields.pop("manufacturer", "Aqara"),
                  model=fields.pop("model", "Temperature and Humidity Sensor T1"),
                  model_id=fields.pop("model_id", "WSDCGQ12LM"), sw_version="0.0.0_0027", area=area, **fields)


def contact(simulated_id: str, name: str, area: str, device_class: str, level: float = 90, *,
            open_now: bool = False, **fields: Any) -> Spec:
    return device(simulated_id, name, binary("main", None, device_class, on=open_now), battery(level), rssi(-71),
                  manufacturer=fields.pop("manufacturer", "Aqara"),
                  model=fields.pop("model", "Door and Window Sensor P2"), model_id="MCCGQ13LM", area=area, **fields)
