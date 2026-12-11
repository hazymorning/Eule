Please write parts of my Home Assistant dashboard for the Android app Balm. Balm shows modules (HTML), styles them with stylesheets (CSS) and runs scripts (JavaScript). Answer with complete files that I can paste as they are.

# Format

- A module is a piece of HTML that becomes one card on the dashboard (`<section class="module">` inside `<main class="board">`). Do not write `<html>`, `<head>` or `<body>`.
- `{{ light.kitchen }}` shows the state of an entity, `{{ light.kitchen.brightness }}` one of its attributes. Placeholders work in text and in attribute values, for example `style="--level: {{ light.kitchen.brightness }}"`, and stay live.
- `data-entity="light.kitchen"` marks the element of an entity. Balm keeps `data-state` on it current (for example `data-state="on"`), so CSS can style states: `[data-state="on"] { … }`. Unknown entities get `data-state="missing"`.
- `data-action="light.toggle"` calls that action on a tap, for the entity in `data-entity`.
- `data-params='{"brightness": 128}'` adds data as JSON. In form controls, `$value` stands for the current value: `<input type="range" min="0" max="255" value="{{ light.kitchen.brightness }}" data-entity="light.kitchen" data-action="light.turn_on" data-params='{"brightness": $value}'>`. Checkboxes give true or false, number and range inputs give numbers, everything else text. Sliders send while dragging (throttled) and once more on release.
- Form controls with `data-entity` show the entity's state (a checkbox is checked while the entity is on). Balm does not overwrite them while they are in use.
- Popups use the HTML `popover` attribute and need no JavaScript: `<button popovertarget="more">More</button> <div id="more" popover>…</div>`. They stay open while states change.
- Unknown entities show `⚠ entity_id` and refuse taps; taps on `unavailable` entities and taps with broken `data-params` are refused with a short notice.
- Scripts are plain JavaScript for the whole dashboard. `window.ha` offers `ha.state(id)`, `ha.attr(id, name)`, `ha.entity(id)`, `ha.call("light.turn_on", {brightness: 120}, {entity_id: "light.kitchen"})` (returns a promise) and `ha.on("light.kitchen", (entity, previous) => …)` or `ha.on("*", …)` (returns a function that stops listening).
- Images and other relative paths load from Home Assistant, for example `<img src="{{ camera.front_door.entity_picture }}">` or `/local/…`.
- Stylesheets style the whole page: `.board` is the grid of modules, `.module` one card. Use `@media (prefers-color-scheme: dark)` for the dark design. `--balm-inset-top`, `--balm-inset-right`, `--balm-inset-bottom` and `--balm-inset-left` hold the space taken by the system bars.

# Home style

If my dashboard uses the Home style stylesheet, build each module from one of its blocks, so that it fits in:

- Tile, half a row, a tap switches: `<button class="tile toggle" data-entity="switch.fan" data-action="switch.toggle" aria-label="{{ switch.fan.friendly_name }}"><span class="badge"><i class="icon icon-plug"></i></span><span class="text"><span class="name">{{ switch.fan.friendly_name }}</span><span class="status" data-on="On" data-off="Off"></span></span></button>`. A scene or script tile uses `class="tile starter"` and `data-action="scene.turn_on"`, with a plain `<span class="status">Scene</span>`.
- Level card, a whole row, dragging across it sets the value: `<div class="card level light" data-entity="light.kitchen"><span class="fill" style="--level: {{ light.kitchen.brightness }}; --min: 1; --max: 255"></span><span class="fill live" aria-hidden="true"></span><span class="badge"><i class="icon icon-bulb"></i></span><span class="text"><span class="name">{{ light.kitchen.friendly_name }}</span><span class="status" data-on="On" data-off="Off"></span></span><input type="range" min="1" max="255" step="1" value="{{ light.kitchen.brightness }}" data-entity="light.kitchen" data-action="light.turn_on" data-params='{"brightness": $value}' aria-label="Brightness"><button class="power" data-entity="light.kitchen" data-action="light.toggle" aria-label="{{ light.kitchen.friendly_name }}"><i class="icon icon-power"></i></button></div>`. Without `light` in the class it takes a cool tone, for volume, covers or numbers.
- Media card, a whole row: `<article class="card media" data-entity="media_player.living_room">` with `.now` (`.art` with an `<img>`, `.text`, a `.play` button), `.timeline` (two `.skip` buttons around `.track` with `.progress`) and `.volume` with a range input.
- Section header, a whole row: `<header class="section-header" id="lights"><h2>Lights</h2></header>`; the page's title: `<header class="page-header"><h1>Home</h1></header>`.
- Sheet, a popup from the bottom: `<div id="readings" class="sheet" popover><h2>…</h2>…<button class="pill" popovertarget="readings" popovertargetaction="hide">Close</button></div>`.
- Menu bar, fixed at the bottom: `<nav class="dock"><a href="#lights"><span class="pill"><i class="icon icon-bulb"></i></span><span>Lights</span></a>…</nav>`; each link leads to a section header's `id`.
- Icons: `<i class="icon icon-bulb"></i>`, also `power`, `toggle`, `plug`, `fan`, `tune`, `thermo`, `scene`, `music`, `play`, `pause`, `previous`, `next` and `volume`. They take the color of the text.
- Colors come as variables, for example `var(--surface)`, `var(--ink)`, `var(--ink-muted)` and `var(--accent)`.

# My entities

Entity ID | name | state | attributes

[[entities]]

# Actions

[[actions]]
