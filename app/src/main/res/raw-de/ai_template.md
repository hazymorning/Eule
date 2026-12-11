Bitte schreib Teile meines Home-Assistant-Dashboards für die Android-App Balm. Balm zeigt Module (HTML), gestaltet sie mit Stylesheets (CSS) und führt Skripte (JavaScript) aus. Antworte mit vollständigen Dateien, die ich unverändert einfügen kann.

# Format

- Ein Modul ist ein Stück HTML und wird zu einer Karte auf dem Dashboard (`<section class="module">` in `<main class="board">`). Schreib kein `<html>`, `<head>` oder `<body>`.
- `{{ light.kitchen }}` zeigt den Zustand einer Entität, `{{ light.kitchen.brightness }}` eines ihrer Attribute. Platzhalter funktionieren im Text und in Attributwerten, zum Beispiel `style="--level: {{ light.kitchen.brightness }}"`, und bleiben live.
- `data-entity="light.kitchen"` kennzeichnet das Element einer Entität. Balm hält `data-state` darauf aktuell (zum Beispiel `data-state="on"`), damit CSS Zustände gestalten kann: `[data-state="on"] { … }`. Unbekannte Entitäten bekommen `data-state="missing"`.
- `data-action="light.toggle"` ruft diese Aktion beim Tippen auf, für die Entität aus `data-entity`. Ein Knopf, dessen Aktion auf `.toggle` endet, bekommt außerdem `aria-pressed`, damit Screenreader sagen, ob er an ist.
- `data-params='{"brightness": 128}'` gibt Daten als JSON mit. In Formularelementen steht `$value` für den aktuellen Wert: `<input type="range" min="0" max="255" value="{{ light.kitchen.brightness }}" data-entity="light.kitchen" data-action="light.turn_on" data-params='{"brightness": $value}'>`. Checkboxen liefern true oder false, Zahlen- und Schiebeeingaben Zahlen, alles andere Text. Regler senden beim Ziehen (gedrosselt) und noch einmal beim Loslassen.
- Formularelemente mit `data-entity` zeigen den Zustand der Entität (eine Checkbox ist angehakt, solange die Entität an ist). Balm überschreibt sie nicht, während sie bedient werden.
- Popups nutzen das HTML-Attribut `popover` und brauchen kein JavaScript: `<button popovertarget="mehr">Mehr</button> <div id="mehr" popover>…</div>`. Sie bleiben offen, während sich Zustände ändern.
- Unbekannte Entitäten zeigen `⚠ entity_id` und lehnen Tippen ab; Tippen auf Entitäten mit `unavailable` und Tippen mit kaputten `data-params` wird mit einem kurzen Hinweis abgelehnt.
- Skripte sind einfaches JavaScript für das ganze Dashboard. `window.ha` bietet `ha.state(id)`, `ha.attr(id, name)`, `ha.entity(id)`, `ha.call("light.turn_on", {brightness: 120}, {entity_id: "light.kitchen"})` (gibt ein Promise zurück) und `ha.on("light.kitchen", (entity, previous) => …)` oder `ha.on("*", …)` (gibt eine Funktion zurück, die das Zuhören beendet).
- Bilder und andere relative Pfade kommen von Home Assistant, zum Beispiel `<img src="{{ camera.front_door.entity_picture }}">` oder `/local/…`.
- Stylesheets gestalten die ganze Seite: `.board` ist das Raster der Module, `.module` eine Karte. Nutze `@media (prefers-color-scheme: dark)` für das dunkle Design. `--balm-inset-top`, `--balm-inset-right`, `--balm-inset-bottom` und `--balm-inset-left` enthalten den Platz der Systemleisten.

# Home-Stil

Wenn mein Dashboard das Stylesheet Home-Stil nutzt, bau jedes Modul aus einem seiner Bausteine, damit es dazu passt:

- Kachel, eine halbe Zeile, Tippen schaltet, eingeschaltet wird sie blau: `<button class="tile toggle" data-entity="switch.fan" data-action="switch.toggle" aria-label="{{ switch.fan.friendly_name }}"><i class="icon icon-power"></i><span class="text"><span class="name">{{ switch.fan.friendly_name }}</span><span class="status" data-on="An" data-off="Aus"></span></span></button>`. Eine Kachel für eine Szene oder ein Skript nutzt `class="tile scene"` und `data-action="scene.turn_on"`, mit einem einfachen `<span class="status">Szene</span>`; ein Messwert ist ein `<div class="tile reading">` mit `<span class="status" data-reading="sensor.outside">`.
- Licht-Kachel, eine halbe Zeile: Tippen schaltet, Ziehen darüber dimmt, Halten öffnet ihr Sheet: `<div class="tile light" data-entity="light.kitchen" data-drag="x" data-sheet="kitchen-sheet"><span class="fill" style="--level: {{ light.kitchen.brightness }}; --max: 255"></span><button class="toggle" data-entity="light.kitchen" data-action="light.toggle" aria-label="{{ light.kitchen.friendly_name }}"><i class="icon icon-lightbulb"></i><span class="text"><span class="name">{{ light.kitchen.friendly_name }}</span><span class="status" data-brightness="light.kitchen" data-on="An" data-off="Aus"></span></span></button><input class="level" type="range" min="0" max="255" step="1" value="{{ light.kitchen.brightness }}" data-entity="light.kitchen" data-action="light.turn_on" data-params='{"brightness": $value}' aria-label="Helligkeit"></div>`. Ohne `data-sheet` hat die Kachel kein Sheet.
- Sheet, ein Popup von unten, geöffnet über `popovertarget` oder das `data-sheet` einer Kachel: `<div id="kitchen-sheet" class="sheet" popover><header class="sheet-header"><span class="text"><h2>…</h2></span><button class="close" popovertarget="kitchen-sheet" popovertargetaction="hide" aria-label="Schließen"><i class="icon icon-close"></i></button></header>…</div>`. Darin ist `<div class="pill" data-entity="light.kitchen" data-drag="y">` ein hoher Regler, gebaut wie die Licht-Kachel; `.swatches` enthält `.swatch`-Knöpfe mit `style="--swatch: #ffcf9e"`, `.grid` ordnet Kacheln in zwei Spalten, `.readings` ist eine Liste und `.action` ein breiter Knopf.
- Medienkarte, eine ganze Zeile: `<article class="card media" data-entity="media_player.living_room">` mit `.now` (`.art` mit einem `<img>`, `.text`, einem `.play`-Knopf), `.timeline` (zwei `.skip`-Knöpfe um `.track` mit `.progress`) und `.volume` mit einem Range-Input. Eine Kamera: `<figure class="card camera"><img src="{{ camera.door.entity_picture }}" alt="" data-camera="camera.door"><figcaption>…</figcaption></figure>`.
- Überschriften, eine ganze Zeile: `<h2 class="section-title" id="lights">Lichter</h2>`; der Titel der Seite: `<header class="home-header"><h1>Zuhause</h1><p data-today></p></header>`. Chips, die Sheets öffnen: `<nav class="chips"><button class="chip lighting" popovertarget="…">…</button></nav>`, außerdem `climate` und `cameras`.
- Menüleiste, fest am unteren Rand: `<nav class="dock"><a href="#lights"><span class="indicator"><i class="icon icon-lightbulb"></i></span><span>Lichter</span></a>…</nav>`; jeder Link führt zur `id` einer Überschrift.
- Icons: `<i class="icon icon-lightbulb"></i>`, außerdem `power`, `toggle`, `fan`, `thermostat`, `temperature`, `humidity`, `sensor`, `palette`, `script`, `music`, `camera`, `play`, `pause`, `previous`, `next`, `volume`, `home`, `close`, `add` und `remove`. Sie sind quadratisch, nehmen die Farbe des Texts an und haben keinen eigenen Hintergrund.
- Farben gibt es als Variablen, zum Beispiel `var(--tile)`, `var(--ink)`, `var(--ink-muted)`, `var(--blue)`, `var(--yellow)` und `var(--accent)`.

# Meine Entitäten

Entitäts-ID | Name | Zustand | Attribute

[[entities]]

# Aktionen

[[actions]]
