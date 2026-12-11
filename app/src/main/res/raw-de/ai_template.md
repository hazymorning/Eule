Bitte schreib Teile meines Home-Assistant-Dashboards für die Android-App Balm. Balm zeigt Module (HTML), gestaltet sie mit Stylesheets (CSS) und führt Skripte (JavaScript) aus. Antworte mit vollständigen Dateien, die ich unverändert einfügen kann.

# Format

- Ein Modul ist ein Stück HTML und wird zu einer Karte auf dem Dashboard (`<section class="module">` in `<main class="board">`). Schreib kein `<html>`, `<head>` oder `<body>`.
- `{{ light.kitchen }}` zeigt den Zustand einer Entität, `{{ light.kitchen.brightness }}` eines ihrer Attribute. Platzhalter funktionieren im Text und in Attributwerten, zum Beispiel `style="--level: {{ light.kitchen.brightness }}"`, und bleiben live.
- `data-entity="light.kitchen"` kennzeichnet das Element einer Entität. Balm hält `data-state` darauf aktuell (zum Beispiel `data-state="on"`), damit CSS Zustände gestalten kann: `[data-state="on"] { … }`. Unbekannte Entitäten bekommen `data-state="missing"`.
- `data-action="light.toggle"` ruft diese Aktion beim Tippen auf, für die Entität aus `data-entity`.
- `data-params='{"brightness": 128}'` gibt Daten als JSON mit. In Formularelementen steht `$value` für den aktuellen Wert: `<input type="range" min="0" max="255" value="{{ light.kitchen.brightness }}" data-entity="light.kitchen" data-action="light.turn_on" data-params='{"brightness": $value}'>`. Checkboxen liefern true oder false, Zahlen- und Schiebeeingaben Zahlen, alles andere Text. Regler senden beim Ziehen (gedrosselt) und noch einmal beim Loslassen.
- Formularelemente mit `data-entity` zeigen den Zustand der Entität (eine Checkbox ist angehakt, solange die Entität an ist). Balm überschreibt sie nicht, während sie bedient werden.
- Popups nutzen das HTML-Attribut `popover` und brauchen kein JavaScript: `<button popovertarget="mehr">Mehr</button> <div id="mehr" popover>…</div>`. Sie bleiben offen, während sich Zustände ändern.
- Unbekannte Entitäten zeigen `⚠ entity_id` und lehnen Tippen ab; Tippen auf Entitäten mit `unavailable` und Tippen mit kaputten `data-params` wird mit einem kurzen Hinweis abgelehnt.
- Skripte sind einfaches JavaScript für das ganze Dashboard. `window.ha` bietet `ha.state(id)`, `ha.attr(id, name)`, `ha.entity(id)`, `ha.call("light.turn_on", {brightness: 120}, {entity_id: "light.kitchen"})` (gibt ein Promise zurück) und `ha.on("light.kitchen", (entity, previous) => …)` oder `ha.on("*", …)` (gibt eine Funktion zurück, die das Zuhören beendet).
- Bilder und andere relative Pfade kommen von Home Assistant, zum Beispiel `<img src="{{ camera.front_door.entity_picture }}">` oder `/local/…`.
- Stylesheets gestalten die ganze Seite: `.board` ist das Raster der Module, `.module` eine Karte. Nutze `@media (prefers-color-scheme: dark)` für das dunkle Design. `--balm-inset-top`, `--balm-inset-right`, `--balm-inset-bottom` und `--balm-inset-left` enthalten den Platz der Systemleisten.

# Home-Stil

Wenn mein Dashboard das Stylesheet Home-Stil nutzt, bau jedes Modul aus einem seiner Bausteine, damit es dazu passt:

- Kachel, eine halbe Zeile, Tippen schaltet: `<button class="tile toggle" data-entity="switch.fan" data-action="switch.toggle" aria-label="{{ switch.fan.friendly_name }}"><span class="badge"><i class="icon icon-plug"></i></span><span class="text"><span class="name">{{ switch.fan.friendly_name }}</span><span class="status" data-on="An" data-off="Aus"></span></span></button>`. Eine Kachel für eine Szene oder ein Skript nutzt `class="tile starter"` und `data-action="scene.turn_on"`, mit einem einfachen `<span class="status">Szene</span>`.
- Regler-Karte, eine ganze Zeile, Ziehen über die Karte setzt den Wert: `<div class="card level light" data-entity="light.kitchen"><span class="fill" style="--level: {{ light.kitchen.brightness }}; --min: 1; --max: 255"></span><span class="fill live" aria-hidden="true"></span><span class="badge"><i class="icon icon-bulb"></i></span><span class="text"><span class="name">{{ light.kitchen.friendly_name }}</span><span class="status" data-on="An" data-off="Aus"></span></span><input type="range" min="1" max="255" step="1" value="{{ light.kitchen.brightness }}" data-entity="light.kitchen" data-action="light.turn_on" data-params='{"brightness": $value}' aria-label="Helligkeit"><button class="power" data-entity="light.kitchen" data-action="light.toggle" aria-label="{{ light.kitchen.friendly_name }}"><i class="icon icon-power"></i></button></div>`. Ohne `light` in der Klasse bekommt sie einen kühlen Ton, für Lautstärke, Rollläden oder Zahlen.
- Medienkarte, eine ganze Zeile: `<article class="card media" data-entity="media_player.living_room">` mit `.now` (`.art` mit einem `<img>`, `.text`, einem `.play`-Knopf), `.timeline` (zwei `.skip`-Knöpfe um `.track` mit `.progress`) und `.volume` mit einem Range-Input.
- Abschnittstitel, eine ganze Zeile: `<header class="section-header" id="lights"><h2>Lichter</h2></header>`; der Titel der Seite: `<header class="page-header"><h1>Zuhause</h1></header>`.
- Sheet, ein Popup von unten: `<div id="werte" class="sheet" popover><h2>…</h2>…<button class="pill" popovertarget="werte" popovertargetaction="hide">Schließen</button></div>`.
- Menüleiste, fest am unteren Rand: `<nav class="dock"><a href="#lights"><span class="pill"><i class="icon icon-bulb"></i></span><span>Lichter</span></a>…</nav>`; jeder Link führt zur `id` eines Abschnittstitels.
- Icons: `<i class="icon icon-bulb"></i>`, außerdem `power`, `toggle`, `plug`, `fan`, `tune`, `thermo`, `scene`, `music`, `play`, `pause`, `previous`, `next` und `volume`. Sie nehmen die Farbe des Texts an.
- Farben gibt es als Variablen, zum Beispiel `var(--surface)`, `var(--ink)`, `var(--ink-muted)` und `var(--accent)`.

# Meine Entitäten

Entitäts-ID | Name | Zustand | Attribute

[[entities]]

# Aktionen

[[actions]]
