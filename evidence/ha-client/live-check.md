# :ha-client live check

Run 2026-12-01 on `dev` at `c3779d9`, against Home Assistant 2026.11.3 (tidy on 127.0.0.1:8123, grown on
127.0.0.1:8124), from the sandbox JVM:

```
cd /home/user/Eule && flock /tmp/zuhause-gradle.lock ./gradlew :ha-client:liveCheck
```

The live check (`ha-client/src/testFixtures/.../LiveCheck.kt`) is not shipped and `check` never runs it. It signs in
through the sign-in stand-in: the client's own address check, `signInRequest` and PKCE authorize request, with the
instances' owner given to Home Assistant's login flow where a person would type into the web view, then the client's
own code exchange (`completeSignIn`). Each instance's sign-in is then restored into a new client with no last known
state, as after process death, and that client is measured. Full output: `live-check.log`; an earlier run with the
same code that caught the `Starting` step: `live-check-earlier-run.log`.

## Measured

| | tidy | grown |
|---|---|---|
| Sign-in (address check, exchange, first connection) to first complete home | 925 ms | 372 ms |
| Connect to first complete home, cold, no last known state (`restore` to `Connected`) | 95 ms (27–35 ms in earlier runs) | 54 ms (38–41 ms) |
| Tap to expectation in `home` (`send` returns with it) | 0.1–0.3 ms; 10.5 ms for the first tap (class loading) | 0.1–0.4 ms; 4.9 ms first |
| Command to state change (`send` to pending ended, reported state matching), median of 5 | 5 ms (2–37 ms) | 5 ms (2–19 ms) |
| Command to state change after the restart, median of 5 | 2 ms | – |
| Restart: tidy stopped, then started (`instances.py stop/start tidy`) | Reconnecting after 156 ms; Connected again after 10.2 s; in the earlier run Starting at 10.4 s, Connected at 10.95 s | – |
| Controls and rooms while restarting | never fewer than 175 controls; rooms 10 before and after | – |
| Forecast (`weather/subscribe_forecast`, daily and hourly) | 7 days, 48 hours | 7 days, 48 hours |
| Revocations left after sign-out | 0 | 0 |

## What the mapping gives

- tidy "Maple House" (en): 3 levels, 10 rooms, 60 devices, 175 controls of which 83 are not auxiliary.
  Card types: Light 18, Switch 4, Climate 4, Cover 5, Media 4, Scene 6, Sensor 28, Detector 9, Lock 1, Camera 2,
  Generic 2. States: Light 18, Switch 7, Climate 4, Cover 5, Media 4, Detector 9, Lock 1, Value 118, Unknown 9.
  Weather `weather.home_forecast`, cloudy, 4.8 °C. Usage prediction after the toggles: `light.living_room_ceiling`.
- grown "Haus Berger" (de): no levels, 3 rooms, 88 devices, 329 controls of which 139 are not auxiliary;
  13 unavailable and 12 unknown states. Two weather candidates, in Home Assistant's order; the first,
  `weather.haus_berger_vorhersage`, feeds the weather (rainy, 5.2 °C).

Every command was confirmed through the call's context id or the expectation (no `NoEffect`, `TimedOut` or
`ConnectionLost`). The recorded frames show why both are needed: the state change arrives in the same coalesced
frame as, and before, the `call_service` answer that carries the context id (`ha-client/src/test/resources/tidy/call_service.json`).

## Limits of this check

- One machine, loopback, no Wi-Fi: discovery, routes, the home-network binding and cleartext on real networks are
  for the emulator run and a real phone (sign-in decision S15).
- The restart window here is about 10 s, shorter than the 13–25 s the architecture decision measured; merge-only
  during `Starting` was seen once live (earlier run) and is covered by `HomeTest`.
