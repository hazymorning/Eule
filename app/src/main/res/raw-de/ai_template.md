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

# Meine Entitäten

Entitäts-ID | Name | Zustand | Attribute

[[entities]]

# Aktionen

[[actions]]
