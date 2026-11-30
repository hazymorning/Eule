# Instance tooling: scope, static analysis, names

Written 2026-11-30. Code on `dev` (`home-assistant-instances/`), not pushed. Evidence: `evidence/instance-tooling/`.

| Commit | What |
|---|---|
| `2ba667d` Remove verify command from instance tooling | `checks.py` gone (~400 lines). `forecasts` moved into `instances.py` for `export`; `status` now also counts floors, areas and devices |
| `fc206c3` Remove dead code from instance tooling | `simulated_device_ids`, `call(instance, …)`, `ha_version`, the unused `contact` import. One builder: `WebSocket.call_service`, also used for the two REST service calls in population |
| `8f8d8dc` Remove banners and lint markers from instance tooling | `sys.dont_write_bytecode`, six `# noqa: E402`, the section banners, the comment that pointed at the glossary |
| `36abca8` Rename url to address in instance tooling | `Instance.address`, `Rest(address, …)`, `WebSocket(address, …)` (it parses host and port from the address) |
| `7fd89b2` Rename action to service in instance tooling | Help texts and `_register_services`: Home Assistant's wire name, as the glossary fixes |
| `0306fd9` Rename access token files and their default directory | `<instance>.access_token` in `/tmp/home-assistant-instances`; `Instance.access_token()`/`access_token_path`; `INSTANCES_DIR`; the render harness reads the same file (`Render.kt`, two lines) |
| `1dc7a46` Fix unseeded noise in simulated pictures | see "Pictures" |
| `dd8b1ed` Add ruff check for instance tooling | `ruff.toml`, the `instance-tooling` job in `check.yml`, and the code brought to the rule set |

## Why `verify` went

Brief, section 8: "Not written: … tests that check their own fakes". `verify` commanded each simulated device of our own integration and asserted that it changed, restored it, and checked added devices, area pictures and camera stills: all of it tests of the simulation, not of the app. What stays is what builds and feeds the instances: `reset`, `start`, `stop`, `status` (counts only, no assertions), the device commands for staging renders, `export` (fixtures, including the forecast subscription) and `ws`.

## Static analysis: ruff

Brief, section 6: "Strict static analysis, explicit API mode for library modules, warnings are errors, no suppression without a stated reason. Every dependency is justified." Until now nothing checked the ~3 000 lines of Python that every render and emulator run depends on; `check.yml` skipped them.

**Why ruff, and why it is justified as a dependency**
- It is used only to check the tooling (developer machine and CI), never shipped and never imported.
- One pinned package covers what otherwise takes several: pyflakes, pycodestyle, isort, bugbear, bandit, pylint's checks, annotations, pathlib and more. flake8 with the same plugins is five or more packages to pin and keep in step.
- It analyses source without importing it. pylint and a type checker (mypy, pyright) need the imported packages installed to analyse the custom component, which means all of Home Assistant (hundreds of MB of dependencies) in CI for a test tool. Not adopted.
- Version: 0.17.6, the current release, uploaded to PyPI on 2026-11-19 (read 2026-11-30 from https://pypi.org/pypi/ruff/json).

**Rule set** (`home-assistant-instances/ruff.toml`), mirroring detekt's "all rules on, each one turned off carries its reason":
- `select = ["ALL"]`, stable rules only. `required-version = "==0.17.6"`: any other ruff refuses to run, so the pin cannot drift between CI and a local run. `target-version = "py312"`: the runner's Python is 3.12.3, the container's 3.14.10. `line-length = 120`, as detekt for the Kotlin code.
- Ignored everywhere: `D1` (docstrings not required: comments only where the reason is not evident), `CPY001` (the LICENSE covers every file, as in detekt), `ANN401` (Home Assistant's JSON and entity method signatures are untyped), `EM101`, `EM102`, `TRY003` (a message where the error is raised).
- Ignored per file, each with its reason in the file: `PLR0913`/`PLR0917` for the device builders (one parameter per attribute); `T201`, `S603`, `S607` for `instance*.py` (a command-line tool prints; docker runs from PATH with arguments built there); `S310` for `connection.py` (only the instances' own http addresses); `ARG001`, `ARG002`, `FBT001` for the Home Assistant platform modules (Home Assistant fixes those signatures); `S311` for `pictures.py` (repeatable, not secure, randomness).
- Two inline suppressions, each under a comment that states the reason: `S105` on the test-only owner password, `S108` on the fixed default directory.
- Brought to the rules: every function annotated; boolean parameters keyword-only (`light(…, on=True)`, about 80 call sites rewritten; the generated `tidy`/`grown` data compared equal as JSON before and after); population split into named steps; frame constants named in the WebSocket client; `Rest.request` takes encoded bytes (`post`, `post_form`, `upload` encode); `start_new_session` instead of `preexec_fn`; `pathlib` instead of `open`; `typing.Self`.
- Not adopted: `ruff format` (it would re-lay the device tables), preview rules, a type checker (above). Ruff has no warning level: every finding fails the run.

**CI** (`.github/workflows/check.yml`): every push to `dev` starts a small `paths` job that diffs the push (`github.event.before`; an unknown base counts as touching everything). The `gradle` job runs when anything outside `home-assistant-instances/` changed, the `instance-tooling` job when anything inside it or `check.yml` itself changed. It runs `pipx run --spec ruff==0.17.6 ruff check --output-format=github home-assistant-instances`; pipx 1.16.7 and Python 3.12.3 are on `ubuntu-latest` (https://github.com/actions/runner-images/blob/main/images/ubuntu/Ubuntu2404-Readme.md). The same command ran locally with pipx 1.16.7.

**Local run:** `python3 -m venv /tmp/zuhause/instance-tooling/venv && /tmp/zuhause/instance-tooling/venv/bin/pip install ruff==0.17.6`, then from `/home/user/Eule`: `/tmp/zuhause/instance-tooling/venv/bin/ruff check home-assistant-instances`.

## Pictures

`pictures.py` called `random.seed(seed)` before `Image.effect_noise`, which draws from C's `rand()` and ignores Python's seed. Area pictures came out the same only because each is drawn in a fresh process; camera stills differed on every request (measured: two stills in one process differed), and the call reseeded Home Assistant's global `random` on every camera still. The grain now comes from `random.Random(seed).randbytes`, mapped through the normal quantile with the same mean and sigma (128, 24), so it looks the same (compared side by side). The seed is the room or scene name. Two runs give byte-identical JPEGs, and the area pictures stored by `reset` are byte-identical to direct runs.

## Verified

- `ruff check home-assistant-instances`: all checks passed; `ruff` 0.16.9 refuses the config.
- `instances.py reset all` with the final code: tidy 23 s, grown 51 s. `status`: tidy 3 floors, 10 areas, 60 devices, 175 states (0 unavailable); grown 0 floors, 3 areas, 89 devices, 329 states (13 unavailable), as before. Tidy export after the reset: entity registry, devices, areas and every state equal to the export before the changes.
- `add-device`, `set-available`, `remove-device`, `set-state`, `call`, `ws`, `export` exercised against the running instances.
- `./gradlew check` passed; `./gradlew :app:render -Prender.instance=tidy -Prender.theme=light -Prender.fontScale=1.0 -Prender.phone=small` rendered "Maple House" from `/tmp/home-assistant-instances/tidy.access_token`.
