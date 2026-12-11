Baue die Android-App „Balm“ neu und liefere sie als installierbare APK. Niemand begleitet die Arbeit: keine Rückfragen, keine Zwischenfreigaben, du entscheidest selbst. Du bist Eigentümer und Maintainer der neuen Codebasis, Architektur und Design sind deine Sache.

Der Maßstab ist ein fertiges Produkt, kein Prototyp. Fertig heißt ausschließlich: Der Abschnitt „Abnahme“ ist erfüllt und belegt. Speichere diesen Auftrag unverändert als SPEC.md, als erste Datei im neuen Zweig. Er bleibt dein Maßstab, du änderst ihn nicht.

## Repository

Dieses Repository enthält bereits einen anderen Versuch einer Home-Assistant-App. Die neue App ersetzt ihn, baut aber nicht auf ihm auf.

- Lege einen neuen Zweig `rewrite` an, ohne gemeinsame Geschichte mit dem Bestand und ohne dessen Dateien.
- Du arbeitest und pushst ausschließlich auf `rewrite`. `main`, `dev`, alle anderen Zweige sowie bestehende Tags und Releases bleiben unberührt. Keine Pull Requests, keine Merges. Eigene Tags tragen das Präfix `rewrite-`.
- Die neue App soll sich als Update über die installierte alte App installieren lassen. Aus dem Zweig `dev` übernimmst du deshalb genau das: den Namen „Balm“, das Logo, die Application-ID, den Signaturschlüssel und einen höheren versionCode als den dort zuletzt verwendeten. Sieh dort nur dafür nach, auch wie signiert wird (Keystore im Repository oder Secrets im Workflow). Mehr liest du im Bestand nicht: keinen Code, keine Struktur, keine Abhängigkeiten, keine Commit-Nachrichten.
- Ist der Signaturschlüssel für dich nicht erreichbar, baust du alles andere fertig, signierst vorläufig mit einem eigenen Schlüssel und nennst das als ersten Punkt im Abschlussbericht.
- Daten der alten App, die nach dem Update im App-Verzeichnis liegen, stören die neue nicht: kein Absturz, nichts davon wird übernommen.

## Produkt

Ein eigenes Dashboard für Home Assistant. Der Nutzer legt in der App Stylesheets (CSS), Module (HTML) und Skripte (JavaScript) an. Jedes Modul ist eine Karte auf dem Dashboard, Stylesheets und Skripte gelten für alle Module. Die App verbindet das mit Home Assistant. Anlass: Die offizielle App ist zu langsam, und ihre Dashboards sind zu starr. Rangfolge bei Zielkonflikten: Geschwindigkeit, Gestaltungsfreiheit, Bedienbarkeit.

## Format

Module sind normales HTML, Stylesheets normales CSS, Skripte normales JavaScript. Die App ergänzt genau das:

1. `{{ sensor.temperatur }}` zeigt den Zustand, `{{ light.wohnzimmer.brightness }}` ein Attribut. Das gilt überall im HTML, auch in Attributwerten, und bleibt live.
2. Ein Tipp auf ein Element mit `data-action="light.toggle"` ruft die Aktion für `data-entity` auf. `data-params` nimmt JSON. Bei Eingabeelementen steht `$value` für den aktuellen Wert.
3. Jedes Element mit `data-entity` trägt `data-state` mit dem aktuellen Zustand.
4. `window.ha` für Skripte: Zustände lesen, Aktionen aufrufen, auf Änderungen hören.

Damit Dashboards wirklich interaktiv sind:

- Eine Zustandsänderung ändert nur die betroffenen Textstellen und Attribute. Das übrige DOM bleibt unangetastet, damit offene Popups, Fokus, Scrollposition und laufende CSS-Übergänge erhalten bleiben.
- Eingabeelemente zeigen den aktuellen Zustand. Während der Nutzer eines bedient, überschreibt eine eingehende Änderung dessen Wert nicht.
- Schieberegler senden beim Loslassen und gedrosselt während des Ziehens.
- Popups funktionieren mit dem HTML-Attribut `popover` ohne eigenes JavaScript.
- Unbekannte Entitäten, `unavailable` und fehlerhafte Parameter haben ein definiertes, sichtbares Verhalten.
- Bilder und andere relative Pfade aus Home Assistant funktionieren.

## Funktionsumfang

Einrichtung und Verbindung
- Home Assistant im lokalen Netz automatisch finden, alternativ URL eingeben.
- Anmeldung über die Loginseite von Home Assistant (Auth-API mit Refresh-Token), kein manuelles Token. Home Assistant verlangt, dass die Redirect-URI zum Host der Client-ID passt. Eine Website für diese App gibt es nicht.
- Interne und externe URL, die App nutzt selbst die erreichbare. `http` im lokalen Netz und `https` von außen funktionieren.
- Abmelden und Server wechseln, ohne Stylesheets, Module und Skripte zu verlieren.

Dashboard
- Startbildschirm der App, randlos, ohne App-Leiste. Der Weg in die Einstellungen ist trotzdem leicht zu finden.
- Beim Start sofort sichtbar mit den zuletzt bekannten Zuständen, danach live. Vor dem ersten Bild wartet die App auf kein Netzwerk.
- Ein Tipp gibt im selben Moment sichtbare Rückmeldung, nicht erst nach der Antwort des Servers.
- Verbindungsverlust wird dezent angezeigt und heilt von selbst: Netzwechsel, Neustart von Home Assistant, App lange im Hintergrund.

Baukasten
- Drei Listen, Stylesheets, Module und Skripte: anlegen, benennen, per Ziehen sortieren, ein- und ausschalten, duplizieren, löschen mit Rückgängig.
- Editor mit Syntaxhervorhebung, Rückgängig und Wiederholen, Autovervollständigung für die echten Entitäten und Aktionen des Servers, Markierung von Fehlern und Live-Vorschau mit echten Daten.
- Import und Export als Datei: einzelne Einträge und Gesamtsicherung. Teilen über das Android-Teilen-Menü.
- „KI-Vorlage kopieren“: die Formatregeln und die Entitätenliste als fertiger Text für die Zwischenablage.
- Nach der ersten Anmeldung ist das Dashboard nicht leer: ein Beispiel-Stylesheet und Beispielmodule aus Entitäten des Nutzers, darunter ein Schalter, ein Schieberegler und ein Popup.

Durchgehend
- Jede Ansicht hat einen Leer-, Lade- und Fehlerzustand mit verständlichem Text und nächstem Schritt.
- Deutsch und Englisch nach Systemsprache, helles und dunkles Design, große Schrift, Screenreader-Beschriftungen.
- Drehen, Hintergrund und Prozessende verlieren keine Eingabe.
- Eigenständige Gestaltung statt Vorlagen-Optik, also nicht das violette Standard-Theme der Projektvorlage.

## Technische Vorgaben

- Kotlin, native Ansichten in Compose, Android 10 und neuer.
- Das Dashboard rendert in einer WebView aus lokalen Dateien. Die Verbindung zu Home Assistant (WebSocket-API) läuft nativ.
- Tokens liegen verschlüsselt auf dem Gerät und sind für Skripte, Logs und Backups unerreichbar.
- Abonniert werden nur Entitäten, die aktive Module und Skripte verwenden.
- Keine eigenen Server, keine Dienste Dritter, keine Analyse. Abhängigkeiten sparsam.

## Arbeitsweise

- Der Aufwand gehört in die App. Tests gibt es genau im Umfang des Abschnitts „Abnahme“, nicht darüber hinaus. Keine Screenshots, weder erzeugen noch ansehen. Keine Benchmarks, keine Test-Infrastruktur auf Vorrat.
- Gearbeitet wird mit den schnellen Tests. Der Emulator-Lauf ist der Abschluss, nicht die Arbeitsschleife.
- Ein Commit pro abgeschlossenem Arbeitspaket, das baut und dessen Tests laufen, mit kurzer englischer Nachricht. Code und Bezeichner auf Englisch.
- Keine README, keine Dokumentations-Dateien. Kommentare nur dort, wo das Warum nicht aus dem Code hervorgeht. Kein Code auf Vorrat. Hilfsdateien räumst du wieder weg.
- Neben SPEC.md sind zwei Textdateien erlaubt: eine kurze Hinweisdatei mit den Befehlen für Build, Tests und Lint, und STATUS.md. Sie führt jeden Punkt aus „Format“ und „Funktionsumfang“ in einer Zeile: offen oder erledigt, mit der Stelle im Code. Halte sie aktuell, sie ist dein Arbeitsstand über lange Läufe.
- Richte ein, was deiner Umgebung fehlt (SDK, Emulator, Docker, gh). Gewöhnliche Hindernisse wie Fehler, Timeouts oder fehlende Werkzeuge untersuchst und behebst du.
- Solange die Abnahme offen ist, beendest du keinen Arbeitsschritt mit einer Zusammenfassung, einem Angebot weiterzumachen oder einer Liste offener Fragen. Entscheide, notiere die Entscheidung und arbeite weiter.

## Was nicht als erledigt zählt

- Stubs, TODOs, Platzhalter-Ansichten, auskommentierter Code.
- Ein Punkt in STATUS.md, der als erledigt geführt wird, aber nur teilweise gebaut ist.
- Tests, die abgeschwächt, übersprungen oder gelöscht wurden, damit der Lauf grün wird.
- Tests gegen Attrappen, wo die Abnahme die echte Instanz verlangt.
- Sonderfälle im Code, die nur die Testdaten bedienen.
- Eine Vorgabe, die du enger auslegst, als sie dasteht.
- Aussagen wie „sollte funktionieren“. Was du nicht prüfen konntest, bleibt offen und steht im Abschlussbericht.

## Abnahme

1. Schnelle Tests, ohne Emulator:
   - Format: Platzhalter für Zustand und Attribut in Text und Attributwerten, `$value`, `data-params`, unbekannte Entität.
   - Verbindung gegen eine echte Home-Assistant-Instanz im Container mit Demo-Entitäten: Anmeldung bis zum Token und dessen Erneuerung. Eine Zustandsänderung kommt über das Abonnement an. Eine Aktion schaltet. Nach einem Neustart der Instanz verbindet sich der Client selbst neu und liefert wieder Änderungen.
2. Ein Ende-zu-Ende-Test auf dem Emulator gegen dieselbe Instanz, als ein durchgehender Ablauf:
   a. Frische App, URL eingeben, über die Home-Assistant-Seite anmelden: Das Dashboard zeigt den Beispielinhalt.
   b. Ein Testmodul zeigt einen Zustand im Text und in einem Attributwert. Nach einer Änderung in Home Assistant stimmen beide und `data-state` innerhalb einer Sekunde.
   c. Ein Tipp auf einen Schalter und das Bewegen eines Schiebereglers ändern den Zustand in Home Assistant.
   d. Ein Skript liest über `window.ha` einen Zustand und ruft eine Aktion auf. An das Token kommt es nicht.
   e. Ein offenes Popup bleibt offen, während sich ein Zustand ändert.
   f. Ein im Baukasten angelegtes Modul erscheint auf dem Dashboard und übersteht einen Neustart der App.
   g. App beenden, Netz aus, Kaltstart: Das Dashboard zeigt die letzten Werte ohne Ladeansicht.
3. Lint ohne Fehler. Fehlende Übersetzungen und fest eingetragene Texte gelten als Fehler.
4. Vollständigkeit: STATUS.md hat keinen offenen Punkt. Ein frischer Subagent, der die Entstehung nicht kennt, prüft das einmal gegen SPEC.md, nur durch Lesen des Codes: fehlende Punkte, Stubs, Tests, die nichts prüfen. Was die Korrektheit betrifft, ist behoben. Stilfragen nicht.
5. Lieferung: Ein Workflow in GitHub Actions führt bei jedem Push auf `rewrite` die schnellen Tests und Lint aus. Bei einem Tag `rewrite-*` baut er zusätzlich die signierte APK und veröffentlicht sie als Pre-Release. Der Lauf zum letzten Tag ist grün. Der Ende-zu-Ende-Test ist gegen genau diesen Stand gelaufen, in der CI oder lokal. Die APK lässt sich über die alte App und über die vorherige eigene Version installieren.

## Abschluss

Der Abschlussbericht ist kurz und für jemanden ohne Vorwissen geschrieben: Link zur APK, je Abnahmepunkt eine Zeile mit Beleg, deine wichtigsten Entscheidungen und was ungeprüft blieb.
