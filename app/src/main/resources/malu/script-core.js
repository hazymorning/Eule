// Malu script: core. The behavior of the Malu style that every view shares: reading and showing states, drawing,
// views, sliders, taps and long presses, the more-info view, to-do lists, the forecast and the mini player. The modules'
// data attributes name the entities and views it works with; the runtime handles taps on data-action itself.
(() => {
  const html = document.documentElement;
  const all = (selector, root = document) => [...root.querySelectorAll(selector)];
  const editing = () => html.classList.contains("malu-editing");
  // With gesture navigation a finger put down at a side edge means back, also when it rests too long for the system to
  // take it as back; so neither a long press nor a drag starts there. The app names how wide these edges are.
  const edgeWidth = (side) => parseFloat(getComputedStyle(html).getPropertyValue(`--malu-edge-${side}`)) || 0;
  const atEdge = (event) => event.clientX < edgeWidth("left") || event.clientX > innerWidth - edgeWidth("right");
  const ENTITY = /^(?!.+__)(?!_)[\da-z_]+(?<!_)\.(?!_)[\da-z_]+(?<!_)$/;
  const valid = (id) => typeof id === "string" && ENTITY.test(id);
  const exists = (id) => valid(id) && ha.entity(id) !== null;
  const domainOf = (id) => String(id).split(".")[0];
  const friendly = (id) => (valid(id) && ha.attr(id, "friendly_name")) || id;
  const listOf = (text) => String(text ?? "").split(/\s+/).filter(valid);
  const setText = (element, text) => {
    if (element && element.textContent !== text) element.textContent = text;
  };
  // A picture on another server, such as one that a person in Home Assistant names, comes through the app: the page may
  // not load plain http, and only the app reaches a server at home. One that failed to load is tried again after a
  // minute, or at once when the app or the network comes back.
  const failed = new Map();
  const RETRY = 60000;
  // Home Assistant's own pictures are paths on its server; anything else but a picture on the web shows nothing. The
  // address is read as the page reads it, so no spelling of another server passes for a path. A path that starts with
  // "//" leads to another server once written into the page, and braces there, joined after the reading dropped a tab
  // between them, would become a placeholder; Home Assistant's own paths have neither.
  const throughApp = (url) => {
    let target;
    try {
      target = new URL(url.trim(), location.href);
    } catch {
      return null;
    }
    if (target.origin === location.origin) {
      const path = `${target.pathname}${target.search}`;
      return path.startsWith("//") || /[{}]/.test(path) ? null : path;
    }
    return /^https?:$/.test(target.protocol) ? `/_malu/image?url=${encodeURIComponent(target.href)}` : null;
  };
  // A path on Home Assistant as it names its own pictures: one leading slash, not the app's own route for pictures, no
  // escapes before the query (the app reads the path decoded), no braces, and the same once the page has read it.
  const onServer = (picture) => typeof picture === "string" && /^\/(?![/\\]|_malu\/)[^\s"'\\{}%?]*(\?[^\s"'\\{}]*)?$/.test(picture)
    && throughApp(picture) === picture;
  const setPicture = (image, picture) => {
    if (!image) return;
    const source = picture ? throughApp(String(picture)) : null;
    if (source && !(performance.now() - (failed.get(source) ?? -Infinity) < RETRY)) {
      if (image.getAttribute("src") !== source) image.src = source;
    } else if (image.hasAttribute("src")) {
      image.removeAttribute("src");
    }
  };
  document.addEventListener("error", (event) => {
    const image = event.target;
    if (!(image instanceof HTMLImageElement) || !image.hasAttribute("src")) return;
    failed.set(image.getAttribute("src"), performance.now());
    image.removeAttribute("src");
  }, true);

  // German on a German page, English otherwise; numbers and dates keep the page's own locale, such as en-GB.
  const LANG = /^de(-|$)/i.test(html.lang) ? "de" : "en";
  const LOCALE = html.lang && html.lang.toLowerCase().startsWith(LANG) ? html.lang : LANG;

  const TEXTS = {
    de: {
      words: {
        on: "An", off: "Aus", playing: "Läuft", paused: "Pausiert", idle: "Bereit", standby: "Bereit", buffering: "Lädt",
        heat: "Heizen", cool: "Kühlen", heat_cool: "Heizen und Kühlen", dry: "Entfeuchten", fan_only: "Lüften",
        auto: "Automatik", docked: "Angedockt", cleaning: "Saugt", returning: "Fährt zurück", open: "Offen",
        closed: "Geschlossen", opening: "Öffnet", closing: "Schließt", locked: "Verriegelt", unlocked: "Entriegelt",
        locking: "Verriegelt gerade", unlocking: "Entriegelt gerade", jammed: "Klemmt", error: "Fehler", home: "Zuhause",
        not_home: "Unterwegs", active: "Läuft", unavailable: "Nicht erreichbar", unknown: "Unbekannt", sunny: "Sonnig",
        "clear-night": "Klar", partlycloudy: "Teils bewölkt", cloudy: "Bewölkt", rainy: "Regen", pouring: "Starkregen",
        snowy: "Schnee", "snowy-rainy": "Schneeregen", fog: "Nebel", hail: "Hagel", lightning: "Gewitter",
        "lightning-rainy": "Gewitter", windy: "Windig", "windy-variant": "Windig", exceptional: "Ungewöhnlich",
        // Appliances such as ovens and washers, and backups, name their states like this.
        Run: "Läuft", Off: "Aus", Ready: "Bereit", Finished: "Fertig", Pause: "Pausiert", Inactive: "Aus",
        backed_up: "Gesichert", pending: "Ausstehend", backing_up: "Sichert",
      },
      presets: {
        none: "Keins", eco: "Eco", away: "Abwesend", boost: "Boost", comfort: "Komfort", home: "Zuhause", sleep: "Schlafen",
        activity: "Aktiv", manual: "Manuell", schedule: "Zeitplan", normal: "Normal", natural: "Natürlich", smart: "Smart",
        breeze: "Brise",
      },
      bands: ["Kalte", "Kühle", "Frische", "Etwas frische", "Angenehme", "Wohlige", "Warme", "Heiße"],
      noReading: ["Gerade keine", "Messwerte verfügbar"],
      window: "bei offenem Fenster",
      air: "und Zeit zum Lüften",
      cleaning: (name) => (`während ${name} saugt`.length <= 20 ? `während ${name} saugt` : "während gesaugt wird"),
      away: "und niemand zu Hause",
      dry: (share) => `bei trockenen ${share}`,
      humid: (share) => `bei feuchten ${share}`,
      outside: (degrees) => `und draußen ${degrees}`,
      humidity: (share) => `bei ${share} Luftfeuchte`,
      home: (name) => `in ${name}`,
      eventUntil: (title, time) => `${title} bis ${time}`,
      eventAt: (title, time) => `${title} um ${time}`,
      today: "Heute", tomorrow: "Morgen", yesterday: "gestern",
      minutesAgo: (n) => `vor ${n} Min.`, hoursAgo: (n) => `vor ${n} Std.`, daysAgo: (n) => `vor ${n} Tagen`,
      minutesLeft: (n) => `noch ${n} Min.`, almostDone: "Gleich fertig",
      briefly: "Kurz", minutes: (n) => `${n} Min.`, hours: (n) => `${n} Std.`, hoursMinutes: (h, m) => `${h} Std. ${m} Min.`,
      last: (when) => `Zuletzt ${when}`, never: "Noch nie", since: (stamp) => `Seit ${stamp}`,
      heating: "Heizt", cooling: "Kühlt", target: (degrees) => `Ziel ${degrees}`,
      detected: "Erkannt", clear: "Frei", noEvents: "Keine Termine",
      count: (n) => `${n} aktiv`, allOff: "Alles aus", countLabel: (label, n) => `${label}, ${n} aktiv`,
      people: (names) => `Personen: ${names}`,
      noFavorites: "Noch keine Favoriten", favorites: (n) => (n === 1 ? "1 Favorit" : `${n} Favoriten`),
      onStart: "Auf der Startseite", onlyFavorites: "Nur in den Favoriten", moreDevices: "Weitere Geräte",
      moveUp: "Nach oben", moveDown: "Nach unten",
      white: "Weißton", color: "Farbe", effect: "Effekt", noEffect: "Keiner", lamps: "Lampen", history: "Verlauf",
      kelvins: ["Kerze", "Warm", "Neutral", "Tag"],
      colors: ["Rot", "Orange", "Gelb", "Grün", "Türkis", "Blau", "Lila", "Rosa"],
      run: "Ausführen", runNow: "Jetzt ausführen", speed: "Stufe", speedOf: (n) => `Stufe ${n}`, oscillate: "Schwenken",
      mode: "Modus", operation: "Betrieb", preset: "Profil", cooler: "Kühler", warmer: "Wärmer",
      roomTemperature: "Temperatur im Raum", roomHumidity: "Luftfeuchte im Raum",
      volume: "Lautstärke", source: "Quelle", power: "Ein und aus", previous: "Vorheriger Titel",
      playPause: "Wiedergabe oder Pause", next: "Nächster Titel", openMedia: "Medien öffnen",
      time: "Zeitpunkt", state: "Zustand",
      classes: {
        temperature: "Temperatur", humidity: "Luftfeuchte", power: "Leistung", energy: "Energie", battery: "Akku",
        illuminance: "Helligkeit", pressure: "Luftdruck", carbon_dioxide: "CO₂", pm25: "Feinstaub", voltage: "Spannung",
        current: "Stromstärke", moisture: "Feuchte", speed: "Geschwindigkeit",
      },
      openWord: "offen", alwaysClosed: "Die ganze Zeit geschlossen", detectedWord: "erkannt", neverDetected: "Nichts erkannt",
      onWord: "an", alwaysOff: "Die ganze Zeit aus",
      clean: "Saugen", pause: "Pause", dock: "Zur Station", outWord: "unterwegs", neverOut: "Nicht unterwegs gewesen",
      atHome: "Zu Hause", homeWord: "zu Hause", neverHome: "Nicht zu Hause gewesen",
      turnOn: "Einschalten", sceneLamps: "Lampen in dieser Szene",
      nextDays: "Die nächsten Tage", now: "Jetzt", humidityName: "Luftfeuchte", wind: "Wind", clouds: "Bewölkung",
      pressure: "Luftdruck", nextWeeks: "Die nächsten zwei Wochen", event: "Termin", allDay: "ganztägig",
      less: "Weniger", more: "Mehr", reset: "Zurücksetzen", start: "Starten", cancel: "Abbrechen", choice: "Auswahl",
      nextChange: "Nächster Wechsel: ",
      open: "Öffnen", stop: "Stopp", close: "Schließen", position: "Position", lock: "Verriegeln", unlock: "Entriegeln",
      openDoor: "Öffnen", unlockedWord: "entriegelt", alwaysLocked: "Die ganze Zeit verriegelt",
      missing: "Home Assistant meldet dieses Gerät gerade nicht. Sobald es wieder da ist, steht hier alles dazu.",
      lastHours: (n) => `Letzte ${n} Std.`, noHistory: "Noch kein Verlauf", steady: (value) => `Gleichbleibend ${value}`,
      range: (low, high) => `${low} bis ${high}`, lasted: (time, word) => `${time} ${word}`,
      changedSince: (word, stamp) => `${word} seit ${stamp}`, changedAt: (word, stamp) => `${word} ${stamp}`,
      unchanged: "In den letzten 24 Stunden unverändert", noPast: "Verlauf nicht verfügbar",
      rainChance: "Regenwahrscheinlichkeit", openItems: (n) => `${n} offen`, allDone: "Alles erledigt",
      moreItems: (n) => (n === 1 ? "1 weiterer" : `${n} weitere`),
      addItem: "Hinzufügen", finished: "Erledigt",
    },
    en: {
      words: {
        on: "On", off: "Off", playing: "Playing", paused: "Paused", idle: "Idle", standby: "Standby", buffering: "Buffering",
        heat: "Heat", cool: "Cool", heat_cool: "Heat and cool", dry: "Dry", fan_only: "Fan", auto: "Auto", docked: "Docked",
        cleaning: "Cleaning", returning: "Returning", open: "Open", closed: "Closed", opening: "Opening", closing: "Closing",
        locked: "Locked", unlocked: "Unlocked", locking: "Locking", unlocking: "Unlocking", jammed: "Jammed", error: "Error",
        home: "Home", not_home: "Away", active: "Running", unavailable: "Unavailable", unknown: "Unknown", sunny: "Sunny",
        "clear-night": "Clear", partlycloudy: "Partly cloudy", cloudy: "Cloudy", rainy: "Rain", pouring: "Heavy rain",
        snowy: "Snow", "snowy-rainy": "Sleet", fog: "Fog", hail: "Hail", lightning: "Thunderstorm",
        "lightning-rainy": "Thunderstorm", windy: "Windy", "windy-variant": "Windy", exceptional: "Unusual",
        Run: "Running", Off: "Off", Ready: "Ready", Finished: "Finished", Pause: "Paused", Inactive: "Off",
        backed_up: "Backed up", pending: "Pending", backing_up: "Backing up",
      },
      presets: {
        none: "None", eco: "Eco", away: "Away", boost: "Boost", comfort: "Comfort", home: "Home", sleep: "Sleep",
        activity: "Activity", manual: "Manual", schedule: "Schedule", normal: "Normal", natural: "Natural", smart: "Smart",
        breeze: "Breeze",
      },
      bands: ["Cold", "Cool", "Fresh", "Slightly fresh", "Pleasant", "Cozy", "Warm", "Hot"],
      noReading: ["No readings", "right now"],
      window: "with a window open",
      air: "and time to air",
      cleaning: (name) => (`while ${name} cleans`.length <= 20 ? `while ${name} cleans` : "while vacuuming"),
      away: "and nobody home",
      dry: (share) => `with dry ${share}`,
      humid: (share) => `with humid ${share}`,
      outside: (degrees) => `and ${degrees} outside`,
      humidity: (share) => `with ${share} humidity`,
      home: (name) => `at ${name}`,
      eventUntil: (title, time) => `${title} until ${time}`,
      eventAt: (title, time) => `${title} at ${time}`,
      today: "Today", tomorrow: "Tomorrow", yesterday: "yesterday",
      minutesAgo: (n) => `${n} min ago`, hoursAgo: (n) => `${n} h ago`, daysAgo: (n) => `${n} days ago`,
      minutesLeft: (n) => `${n} min left`, almostDone: "Almost done",
      briefly: "Briefly", minutes: (n) => `${n} min`, hours: (n) => `${n} h`, hoursMinutes: (h, m) => `${h} h ${m} min`,
      last: (when) => `Last ${when}`, never: "Never", since: (stamp) => `Since ${stamp}`,
      heating: "Heating", cooling: "Cooling", target: (degrees) => `Target ${degrees}`,
      detected: "Detected", clear: "Clear", noEvents: "No events",
      count: (n) => `${n} on`, allOff: "All off", countLabel: (label, n) => `${label}, ${n} on`,
      people: (names) => `People: ${names}`,
      noFavorites: "No favorites yet", favorites: (n) => (n === 1 ? "1 favorite" : `${n} favorites`),
      onStart: "On the start page", onlyFavorites: "Only in favorites", moreDevices: "More devices",
      moveUp: "Move up", moveDown: "Move down",
      white: "White", color: "Color", effect: "Effect", noEffect: "None", lamps: "Lights", history: "History",
      kelvins: ["Candle", "Warm", "Neutral", "Daylight"],
      colors: ["Red", "Orange", "Yellow", "Green", "Turquoise", "Blue", "Purple", "Pink"],
      run: "Run", runNow: "Run now", speed: "Speed", speedOf: (n) => `Speed ${n}`, oscillate: "Oscillate",
      mode: "Mode", operation: "Mode", preset: "Preset", cooler: "Cooler", warmer: "Warmer",
      roomTemperature: "Room temperature", roomHumidity: "Room humidity",
      volume: "Volume", source: "Source", power: "On and off", previous: "Previous",
      playPause: "Play or pause", next: "Next", openMedia: "Open media",
      time: "Time", state: "State",
      classes: {
        temperature: "Temperature", humidity: "Humidity", power: "Power", energy: "Energy", battery: "Battery",
        illuminance: "Illuminance", pressure: "Pressure", carbon_dioxide: "CO₂", pm25: "Particulates", voltage: "Voltage",
        current: "Current", moisture: "Moisture", speed: "Speed",
      },
      openWord: "open", alwaysClosed: "Closed all the time", detectedWord: "detected", neverDetected: "Nothing detected",
      onWord: "on", alwaysOff: "Off all the time",
      clean: "Clean", pause: "Pause", dock: "Dock", outWord: "out", neverOut: "Never out",
      atHome: "At home", homeWord: "at home", neverHome: "Away all the time",
      turnOn: "Turn on", sceneLamps: "Lights in this scene",
      nextDays: "Next few days", now: "Now", humidityName: "Humidity", wind: "Wind", clouds: "Cloud cover",
      pressure: "Pressure", nextWeeks: "Next two weeks", event: "Event", allDay: "all day",
      less: "Less", more: "More", reset: "Reset", start: "Start", cancel: "Cancel", choice: "Choice",
      nextChange: "Next change: ",
      open: "Open", stop: "Stop", close: "Close", position: "Position", lock: "Lock", unlock: "Unlock",
      openDoor: "Open", unlockedWord: "unlocked", alwaysLocked: "Locked all the time",
      missing: "Home Assistant does not report this device right now. Once it is back, everything about it shows here.",
      lastHours: (n) => `Last ${n} h`, noHistory: "No history yet", steady: (value) => `Steady at ${value}`,
      range: (low, high) => `${low} to ${high}`, lasted: (time, word) => `${time} ${word}`,
      changedSince: (word, stamp) => `${word} since ${stamp}`, changedAt: (word, stamp) => `${word} ${stamp}`,
      unchanged: "Unchanged in the last 24 hours", noPast: "History not available",
      rainChance: "Chance of rain", openItems: (n) => `${n} open`, allDone: "All done", moreItems: (n) => `${n} more`,
      addItem: "Add item", finished: "Completed",
    },
  };
  const T = TEXTS[LANG];

  const decimal = new Intl.NumberFormat(LOCALE, { maximumFractionDigits: 1 });
  const whole = new Intl.NumberFormat(LOCALE, { maximumFractionDigits: 0 });
  const today = new Intl.DateTimeFormat(LOCALE, { weekday: "long", day: "numeric", month: "long" });
  const day = new Intl.DateTimeFormat(LOCALE, { weekday: "short" });
  const date = new Intl.DateTimeFormat(LOCALE, { weekday: "short", day: "numeric", month: "short" });
  const clock = new Intl.DateTimeFormat(LOCALE, { hour: "2-digit", minute: "2-digit" });

  const WEATHER = {
    sunny: "sun", "clear-night": "moon", partlycloudy: "partly", cloudy: "cloud", rainy: "rain", pouring: "rain",
    snowy: "snow", "snowy-rainy": "snow", fog: "fog", hail: "snow", lightning: "storm", "lightning-rainy": "storm",
    windy: "wind", "windy-variant": "wind", exceptional: "warning",
  };
  // States that count as on, matching the stylesheet.
  const ACTIVE = new Set(["on", "playing", "heat", "cool", "heat_cool", "auto", "dry", "fan_only", "cleaning", "returning", "home", "open"]);
  const OPENINGS = new Set(["door", "window", "opening", "garage_door"]);
  const PRESENCE = new Set(["motion", "occupancy", "presence"]);

  const number = (value) => (value === null || value === undefined || value === "" || isNaN(value) ? null : Number(value));
  const temp = (value) => (number(value) === null ? "–" : `${decimal.format(value)}°`);
  const percent = (value) => (number(value) === null ? "–" : `${whole.format(value)} %`);
  const word = (value) => T.words[value] ?? value ?? "–";
  const named = (value) => T.presets[value] ?? (value ? String(value).charAt(0).toUpperCase() + String(value).slice(1) : "–");
  // Temperatures with a typographic minus sign.
  const degrees = (value) => temp(value).replace("-", "−");
  // Home Assistant gives times as ISO, as "2026-12-11 22:30:00" or as a bare time of today.
  const moment = (value) => {
    const text = String(value ?? "");
    if (/^\d{1,2}:\d{2}(:\d{2})?$/.test(text)) {
      const [hours, minutes] = text.split(":").map(Number);
      const at = new Date();
      at.setHours(hours, minutes, 0, 0);
      return at;
    }
    return new Date(text.replace(" ", "T"));
  };
  const dayOf = (at, format) => {
    const named = at.toDateString();
    if (named === new Date().toDateString()) return T.today;
    return named === new Date(Date.now() + 864e5).toDateString() ? T.tomorrow : format.format(at);
  };
  const when = (value) => {
    const at = moment(value);
    return isNaN(at) ? value ?? "–" : `${dayOf(at, date)}, ${clock.format(at)}`;
  };
  const ago = (value) => {
    const minutes = Math.round((Date.now() - new Date(value)) / 60000);
    if (isNaN(minutes)) return value ?? "–";
    if (minutes < 60) return T.minutesAgo(Math.max(minutes, 1));
    if (minutes < 48 * 60) return T.hoursAgo(Math.round(minutes / 60));
    return T.daysAgo(Math.round(minutes / 1440));
  };
  const left = (until) => {
    const minutes = Math.ceil((moment(until) - Date.now()) / 60000);
    return isNaN(minutes) ? null : minutes > 0 ? T.minutesLeft(minutes) : T.almostDone;
  };
  const stamp = (at) => {
    const time = new Date(at);
    const yesterday = new Date(Date.now() - 864e5).toDateString();
    if (time.toDateString() === new Date().toDateString()) return clock.format(time);
    if (time.toDateString() === yesterday) return `${T.yesterday} ${clock.format(time)}`;
    return `${date.format(time)}, ${clock.format(time)}`;
  };
  const lasting = (milliseconds) => {
    const minutes = Math.round(milliseconds / 60000);
    if (minutes < 1) return T.briefly;
    if (minutes < 60) return T.minutes(minutes);
    const hours = Math.floor(minutes / 60);
    const rest = minutes % 60;
    return rest && hours < 10 ? T.hoursMinutes(hours, rest) : T.hours(Math.round(minutes / 60));
  };
  const playtime = (seconds) => {
    const total = Math.max(0, Math.floor(seconds));
    const hours = Math.floor(total / 3600);
    const minutes = Math.floor((total % 3600) / 60);
    const rest = String(total % 60).padStart(2, "0");
    return hours ? `${hours}:${String(minutes).padStart(2, "0")}:${rest}` : `${minutes}:${rest}`;
  };
  const binaryWords = (attributes) => {
    const kind = (attributes || {}).device_class;
    if (OPENINGS.has(kind)) return [word("open"), word("closed")];
    if (PRESENCE.has(kind)) return [T.detected, T.clear];
    return [word("on"), word("off")];
  };

  // Formats for data-show="entity[:attribute] format".
  const FORMATS = {
    raw: (entity, value) => value ?? "–",
    temp: (entity, value) => temp(value),
    pct: (entity, value) => percent(value),
    unit: (entity, value) => {
      if (number(value) === null) return word(value);
      const unit = entity.attributes.unit_of_measurement;
      return unit ? `${decimal.format(value)} ${unit}` : decimal.format(value);
    },
    state: (entity, value) => word(value),
    when: (entity, value) => when(value),
    ago: (entity, value) => ago(value),
    last: (entity, value) => (value && !isNaN(moment(value)) ? T.last(when(value)) : T.never),
    light: (entity) => {
      if (entity.state !== "on") return word(entity.state);
      const brightness = entity.attributes.brightness;
      return number(brightness) === null ? word("on") : percent((brightness / 255) * 100);
    },
    fan: (entity) => {
      if (entity.state !== "on") return word(entity.state);
      const share = number(entity.attributes.percentage);
      return share === null || share === 0 ? word("on") : `${word("on")} · ${percent(share)}`;
    },
    thermostat: (entity) => {
      const a = entity.attributes;
      const now = temp(a.current_temperature);
      if (entity.state === "off") return `${now} · ${word("off")}`;
      const doing = a.hvac_action === "heating" ? ` · ${T.heating}` : a.hvac_action === "cooling" ? ` · ${T.cooling}` : "";
      return `${now} · ${T.target(temp(a.temperature))}${doing}`;
    },
    // The short form for small thermostat cards.
    heating: (entity) => {
      const a = entity.attributes;
      if (entity.state === "off") return `${temp(a.current_temperature)} · ${word("off")}`;
      return number(a.temperature) === null ? `${temp(a.current_temperature)} · ${word(entity.state)}` : `${temp(a.current_temperature)} → ${temp(a.temperature)}`;
    },
    media: (entity) => {
      const { media_title: title, media_artist: artist, app_name: app, source } = entity.attributes;
      if (["playing", "paused"].includes(entity.state) && title) return [title, artist].filter(Boolean).join(" · ");
      if (["playing", "on"].includes(entity.state) && (app || source)) return `${word(entity.state)} · ${app || source}`;
      return word(entity.state);
    },
    volume: (entity) => (number(entity.attributes.volume_level) === null ? word(entity.state) : percent(entity.attributes.volume_level * 100)),
    vacuum: (entity) => {
      const share = entity.state === "docked" ? null : number(entity.attributes.battery_level);
      return share === null ? word(entity.state) : `${word(entity.state)} · ${percent(share)}`;
    },
    cover: (entity) => {
      const position = number(entity.attributes.current_position);
      return entity.state === "open" && position !== null && position < 100 ? `${word("open")} · ${percent(position)}` : word(entity.state);
    },
    timer: (entity) => (entity.state === "active" ? left(entity.attributes.finishes_at) ?? word("active") : word(entity.state === "paused" ? "paused" : "off")),
    opening: (entity) => (entity.state === "on" ? word("open") : entity.state === "off" ? word("closed") : word(entity.state)),
    binary: (entity) => {
      const [on, off] = binaryWords(entity.attributes);
      return entity.state === "on" ? on : entity.state === "off" ? off : word(entity.state);
    },
    yes: (entity, value) => (value === true ? word("on") : value === false ? word("off") : "–"),
    since: (entity) => (Date.parse(entity.last_changed) ? T.since(stamp(Date.parse(entity.last_changed))) : ""),
    // A to-do list's state is the number of its open items.
    todo: (entity) => (number(entity.state) === null ? word(entity.state) : Number(entity.state) ? T.openItems(entity.state) : T.allDone),
    weather: (entity) => `${temp(entity.attributes.temperature)} · ${word(entity.state)}`,
    wind: (entity) => {
      const speed = number(entity.attributes.wind_speed);
      return speed === null ? "–" : `${decimal.format(speed)} ${entity.attributes.wind_speed_unit ?? "km/h"}`;
    },
    pressure: (entity) => {
      const pressure = number(entity.attributes.pressure);
      return pressure === null ? "–" : `${whole.format(pressure)} ${entity.attributes.pressure_unit ?? "hPa"}`;
    },
    event: (entity) => {
      const { message, start_time: start } = entity.attributes;
      return message ? `${message} · ${when(start)}` : T.noEvents;
    },
  };
  // Formats that need only the state, so that they can word past states too.
  const SIMPLE = new Set(["opening", "binary", "light", "fan"]);
  const spoken = (format, state, attributes) => (SIMPLE.has(format) ? FORMATS[format]({ state, attributes: attributes || {} }) : word(state));

  function show(element) {
    const [source, format = "state"] = element.dataset.show.split(" ");
    const [id, attribute] = source.split(":");
    if (!valid(id)) return;
    const entity = ha.entity(id);
    if (!entity) return;
    const value = attribute ? entity.attributes[attribute] : entity.state;
    setText(element, String((FORMATS[format] || FORMATS.state)(entity, value, element)));
  }

  // Groups count by their members, also groups within groups; each device counts once. An entity followed by >n counts
  // while its number is above n, as in sensor.warnings>0. seen collects every entity the count looked at.
  function counted(list, seen = new Set()) {
    let count = 0;
    const visit = (id, above) => {
      if (seen.has(id) || !valid(id)) return;
      seen.add(id);
      const members = ha.attr(id, "entity_id");
      if (Array.isArray(members) && members.length) return members.forEach((member) => visit(member, above));
      const state = ha.state(id);
      if (above === undefined ? ACTIVE.has(state) : number(state) !== null && Number(state) > Number(above)) count++;
    };
    for (const item of String(list ?? "").split(/\s+/)) {
      const [, id, above] = item.match(/^([^>]+)(?:>(-?\d+(?:\.\d+)?))?$/) || [];
      visit(id, above);
    }
    return count;
  }

  function count(element, seen) {
    const n = counted(element.dataset.count, seen);
    if (element.classList.contains("badge")) {
      element.textContent = n ? String(n) : "";
      // Screen readers hear the number too, as in "Media, 1 on".
      const link = element.closest("a, button");
      if (!link) return;
      link.classList.toggle("on", n > 0);
      link.dataset.label ??= link.getAttribute("aria-label");
      const label = n ? T.countLabel(link.dataset.label, n) : link.dataset.label;
      if (link.getAttribute("aria-label") !== label) link.setAttribute("aria-label", label);
    } else if (element.hasAttribute("data-mark")) {
      element.classList.toggle("on", n > 0);
    } else {
      setText(element, n ? (element.dataset.unit ? `${n} ${element.dataset.unit}` : T.count(n)) : element.dataset.none || T.allOff);
      element.closest(".room")?.classList.toggle("on", n > 0);
    }
  }

  // A pass for some entities (only) draws a value, a count and a slider's spoken value again only where one of those
  // entities shows; a pass for everything (null) draws them all. What was never drawn, such as on a card just made, is
  // drawn in any case. A value under a finger that drags waits for the finger.
  const drawnValues = new WeakSet();
  let redrawn = [];
  // Which elements show which entity, looked up again only after elements came or went.
  let byEntity = null;
  new MutationObserver((records) => {
    if (records.some((record) => record.type === "attributes" || [...record.addedNodes, ...record.removedNodes].some((node) => node.nodeType === 1))) {
      byEntity = null;
    }
  }).observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ["data-show"] });
  function values(only) {
    redrawn = [];
    let candidates;
    if (!byEntity || !only) {
      byEntity = new Map();
      for (const element of document.querySelectorAll("[data-show]")) {
        const id = element.dataset.show.split(" ")[0].split(":")[0];
        if (!byEntity.has(id)) byEntity.set(id, []);
        byEntity.get(id).push(element);
      }
      candidates = [...byEntity.values()].flat();
    } else {
      candidates = [...only].flatMap((id) => byEntity.get(id) || []);
    }
    for (const element of candidates) {
      if (only && drawnValues.has(element) && !only.has(element.dataset.show.split(" ")[0].split(":")[0])) continue;
      if (element.closest("[style*='--drag']")) continue;
      show(element);
      drawnValues.add(element);
      redrawn.push(element);
    }
  }
  // Whether an element names one of these entities in one of its data attributes.
  const names = (element, only) => Object.values(element.dataset).some((value) => String(value).split(/\s+/).some((id) => only.has(id)));
  const countedFrom = new WeakMap();
  function counts(only) {
    for (const element of document.querySelectorAll("[data-count]")) {
      const from = countedFrom.get(element);
      if (only && from?.list === element.dataset.count && ![...from.seen].some((id) => only.has(id))) continue;
      const seen = new Set();
      count(element, seen);
      countedFrom.set(element, { list: element.dataset.count, seen });
    }
  }
  const spokenSliders = new WeakSet();
  function sliders(only) {
    const touched = new Set(redrawn.map((element) => element.closest("[role='slider']")));
    for (const slider of document.querySelectorAll("[role='slider']")) {
      if (only && spokenSliders.has(slider) && !touched.has(slider)) continue;
      value(slider);
      spokenSliders.add(slider);
    }
  }

  // The status's text joins all its parts, which may each come from somewhere else.
  function value(element) {
    const text = quiet(element.querySelector(".status")?.textContent ?? "");
    if (element.getAttribute("aria-valuetext") !== text) element.setAttribute("aria-valuetext", text);
  }

  let pending = false;
  // What changed since the last pass: the entities Home Assistant reported, or everything (null) when the page itself
  // changed, such as with another view, a resize or a value set here.
  let changed = null;
  // What each pass draws, by its place in the order; other parts of the style add theirs with step. Once the page has
  // been drawn, a step that comes later draws at once, so that it never waits for a change.
  const STEPS = [];
  let started = false;
  const attempt = (act) => {
    try {
      act();
    } catch (error) {
      console.error(error);
    }
  };
  function step(draw, place) {
    STEPS.push({ draw, place });
    STEPS.sort((a, b) => a.place - b.place);
    if (started) attempt(draw);
  }
  step(values, 10);
  step(counts, 20);
  step(sliders, 30);
  step(forecast, 110);
  step(todoLists, 120);
  step(options, 130);
  step(players, 140);
  step(refreshInfo, 150);
  function render() {
    pending = false;
    started = true;
    const only = changed;
    changed = new Set();
    for (const { draw } of STEPS) attempt(() => draw(only));
  }
  // What other parts do when the view changes (view), after a change of view is through (navigate) and when the app is
  // back or online again (again).
  const hooks = { view: [], navigate: [], again: [] };
  const on = (moment, act) => hooks[moment].push(act);
  const emit = (moment) => hooks[moment].forEach(attempt);
  const schedule = () => {
    if (!pending) {
      pending = true;
      requestAnimationFrame(render);
    }
  };
  // Draws everything in the next frame.
  const later = () => {
    changed = null;
    schedule();
  };
  // Draws in the next frame what shows this entity, unless everything is drawn then anyway.
  const soon = (id) => {
    changed?.add(id);
    schedule();
  };

  const views = () => [...new Set(all("[data-view-link]").map((link) => link.dataset.viewLink))];
  const startView = () => views()[0];
  // The heading's text joins all its parts, which may each come from somewhere else.
  const viewTitle = (name) => (name ? quiet(document.querySelector(`header.greeting[data-view="${CSS.escape(name)}"] > h1:not(.climate)`)?.textContent.trim()) : "");
  function view() {
    const names = views();
    let wanted = location.hash.slice(1);
    try {
      wanted = decodeURIComponent(wanted);
    } catch (error) {
      wanted = "";
    }
    const current = names.includes(wanted) ? wanted : names[0];
    html.dataset.view = current;
    for (const element of all("[data-in]")) element.hidden = !element.dataset.in.split(" ").includes(current);
    for (const link of all(".menu-bar a")) link.toggleAttribute("aria-current", link.dataset.viewLink === current);
    emit("view");
  }

  // Dragging across a tile sets its level. The level moves with the finger by as much as it moves, from where it stood,
  // and never jumps to where the finger lands; only a clearly sideways drag sets it, a slanted one stays a scroll. The
  // click that ends a drag is swallowed.
  const DRAG = {
    light: { action: "light.turn_on", data: (share) => ({ brightness_pct: Math.round(share * 100) }), zero: () => word("off") },
    volume: { action: "media_player.volume_set", data: (share) => ({ volume_level: Math.round(share * 100) / 100 }) },
    fan: { action: "fan.set_percentage", data: (share) => ({ percentage: Math.round(share * 100) }), zero: () => word("off") },
    cover: { action: "cover.set_cover_position", data: (share) => ({ position: Math.round(share * 100) }), zero: () => word("closed") },
  };
  let drag = null;
  // Where a tile's fill stands, as a share of the tile, also a level just dragged that waits for Home Assistant. Layout
  // widths, so the press effect's scale does not count.
  const filled = (tile) => {
    const fill = tile.querySelector(":scope > .fill");
    if (!fill || !tile.offsetWidth || getComputedStyle(fill).display === "none") return 0;
    return Math.min(1, fill.offsetWidth / tile.offsetWidth);
  };

  // Other parts of the style add kinds of their own: what they set may be more than one entity (set), or none.
  const dragAs = (kind, how) => {
    DRAG[kind] = how;
  };

  function slide(event, last) {
    const share = Math.min(1, Math.max(0, drag.from + (event.clientX - drag.x) / drag.tile.offsetWidth));
    const how = DRAG[drag.tile.dataset.drag];
    drag.tile.style.setProperty("--drag", share);
    // The level shows in place of the state; the render leaves the tile alone until --drag is removed.
    const status = drag.tile.querySelector(".status [data-show]") || drag.tile.querySelector(".status");
    if (status) status.textContent = share > 0 || !how.zero ? percent(share * 100) : how.zero();
    const now = performance.now();
    if (last || now - drag.sent > 250) {
      drag.sent = now;
      if (how.set) how.set(share, drag.tile, last);
      else ha.call(how.action, how.data(share), { entity_id: drag.tile.dataset.entity }).catch(() => {});
    }
  }

  addEventListener("pointerdown", (event) => {
    const tile = event.target.closest?.("[data-drag]");
    drag = tile && DRAG[tile.dataset.drag] && (valid(tile.dataset.entity) || DRAG[tile.dataset.drag].set) && !editing() && event.isPrimary
      && !atEdge(event) ? { tile, x: event.clientX, y: event.clientY, from: 0, moving: false, sent: 0 } : null;
  });
  addEventListener("pointermove", (event) => {
    if (!drag) return;
    const dx = event.clientX - drag.x;
    const dy = event.clientY - drag.y;
    if (!drag.moving) {
      if (Math.abs(dy) >= 8 && Math.abs(dy) * 2 > Math.abs(dx)) return (drag = null);
      if (Math.abs(dx) < 12 || Math.abs(dx) < Math.abs(dy) * 2) return;
      drag.moving = true;
      drag.from = filled(drag.tile);
      drag.tile.classList.add("sliding");
      letGo();
    }
    slide(event, false);
  });
  addEventListener("pointerup", (event) => {
    if (!drag?.moving) return (drag = null);
    const { tile } = drag;
    slide(event, true);
    drag = null;
    tile.classList.remove("sliding");
    const stop = (click) => {
      if (tile.contains(click.target)) {
        click.stopPropagation();
        click.preventDefault();
      }
    };
    addEventListener("click", stop, true);
    setTimeout(() => removeEventListener("click", stop, true), 400);
    // Keeps the dragged level until Home Assistant has had time to report the new one.
    setTimeout(() => {
      tile.style.removeProperty("--drag");
      later();
    }, 1500);
  });
  addEventListener("pointercancel", () => {
    drag?.tile.classList.remove("sliding");
    drag = null;
  });

  addEventListener("click", (event) => {
    const key = event.target.closest?.("[data-step]");
    if (!key || editing()) return;
    const [id, direction] = key.dataset.step.split(" ");
    const target = number(ha.attr(id, "temperature"));
    if (target === null) return;
    const step = number(ha.attr(id, "target_temp_step")) || 0.5;
    const low = number(ha.attr(id, "min_temp")) ?? -Infinity;
    const high = number(ha.attr(id, "max_temp")) ?? Infinity;
    const next = Math.min(high, Math.max(low, Math.round((target + Number(direction) * step) / step) * step));
    ha.haptic();
    ha.call("climate.set_temperature", { temperature: next }, { entity_id: id }).catch(() => {});
  });

  addEventListener("click", (event) => {
    const key = event.target.closest?.("[data-oscillate]");
    if (!key || editing()) return;
    const id = key.dataset.oscillate;
    ha.haptic();
    ha.call("fan.oscillate", { oscillating: !ha.attr(id, "oscillating") }, { entity_id: id }).catch(() => {});
  });

  function options() {
    for (const row of all("[data-options]")) {
      const id = row.dataset.options;
      if (!valid(id)) continue;
      const list = ha.attr(id, "options");
      const wanted = Array.isArray(list) ? list.join("\n") : "";
      if (row.dataset.shown !== wanted) {
        row.dataset.shown = wanted;
        row.replaceChildren(...(Array.isArray(list) ? list : []).map((option) => {
          const button = document.createElement("button");
          button.className = "scene";
          button.dataset.entity = id;
          button.dataset.action = `${domainOf(id)}.select_option`;
          button.dataset.params = JSON.stringify({ option });
          button.innerHTML = `<span class="label"></span>`;
          button.firstChild.textContent = option;
          return button;
        }));
      }
      const current = ha.state(id);
      for (const button of row.children) button.classList.toggle("on", JSON.parse(button.dataset.params).option === current);
    }
  }

  // Forecasts are read every three hours and at midnight; after a failure, again after 1, 5 and then every 15 minutes.
  const forecasts = new Map();
  const DAYS = 10;
  const DAILY = 1;
  const RETRIES = [6e4, 3e5, 9e5];
  const windSpeed = (value, unit) => `${(unit === "m/s" ? decimal : whole).format(value)} ${unit}`;
  function fillForecast(row) {
    const id = row.dataset.forecast;
    const days = forecasts.get(id)?.days;
    if (!days) return;
    const unit = ha.attr(id, "wind_speed_unit") || "km/h";
    const midnight = new Date().setHours(0, 0, 0, 0);
    row.replaceChildren(...days.filter((entry) => Date.parse(entry.datetime) >= midnight).slice(0, DAYS).map((entry) => {
      const name = dayOf(new Date(entry.datetime), day);
      const temps = [entry.temperature, entry.templow].filter((value) => number(value) !== null).map((value) => degrees(Math.round(value) + 0));
      const facts = [
        ["umbrella", entry.precipitation_probability, percent, T.rainChance],
        ["wind", entry.wind_speed, (value) => windSpeed(value, unit), T.wind],
        ["drop", entry.humidity, percent, T.humidityName],
      ].filter(([, value]) => number(value) !== null);
      const card = document.createElement("div");
      card.className = "day";
      card.setAttribute("role", "img");
      card.setAttribute("aria-label", [name, word(entry.condition), temps.length > 1 ? T.range(temps[1], temps[0]) : temps[0],
        ...facts.map(([, value, format, label]) => `${label} ${format(value)}`)].filter(Boolean).join(", "));
      card.innerHTML = `<span class="label">${esc(name)}</span>${svg(WEATHER[entry.condition] || "cloud")}`
        + `<span class="temps">${temps.map((text) => `<span>${esc(text)}</span>`).join("")}</span>`
        + (facts.length ? `<span class="facts">${facts.map(([icon, value, format]) => `<span>${svg(icon)}${esc(format(value))}</span>`).join("")}</span>` : "");
      return card;
    }));
  }
  function forecast() {
    for (const id of new Set(all("[data-forecast]").map((row) => row.dataset.forecast))) {
      const known = forecasts.get(id) || {};
      const entity = valid(id) ? ha.entity(id) : null;
      if (!entity || entity.state === "unavailable" || !supports(entity, DAILY) || known.asking || Date.now() < (known.next ?? 0)) continue;
      forecasts.set(id, { ...known, asking: true });
      const rows = () => all(`[data-forecast="${CSS.escape(id)}"]`).forEach(fillForecast);
      ha.call("weather.get_forecasts", { type: "daily" }, { entity_id: id }).then((answer) => {
        forecasts.set(id, { days: ((answer && answer[id]) || {}).forecast || [], next: Math.min(Date.now() + 3 * 36e5, new Date().setHours(24, 0, 0, 0)) });
        rows();
      }, () => {
        const failed = (known.failed ?? 0) + 1;
        forecasts.set(id, { days: known.days, failed, next: Date.now() + RETRIES[Math.min(failed, RETRIES.length) - 1] });
        rows();
      });
    }
  }

  const clamp = (v) => Math.round(Math.min(255, Math.max(0, v)));
  function kelvinColor(kelvin) {
    const t = kelvin / 100;
    const red = t <= 66 ? 255 : 329.698727446 * Math.pow(t - 60, -0.1332047592);
    const green = t <= 66 ? 99.4708025861 * Math.log(t) - 161.1195681661 : 288.1221695283 * Math.pow(t - 60, -0.0755148492);
    const blue = t >= 66 ? 255 : t <= 19 ? 0 : 138.5177312231 * Math.log(t - 10) - 305.0447927307;
    return [red, green, blue].map(clamp);
  }
  function hsColor([hue, saturation]) {
    const s = Math.min(100, Math.max(0, saturation)) / 100;
    const f = (n) => {
      const k = (n + hue / 60) % 6;
      return 255 * (1 - s * Math.max(0, Math.min(k, 4 - k, 1)));
    };
    return [f(5), f(3), f(1)].map(clamp);
  }
  function xyColor([x, y]) {
    if (!y) return null;
    const X = x / y;
    const Z = (1 - x - y) / y;
    const linear = [X * 1.656492 - 0.354851 - Z * 0.255038, -X * 0.707196 + 1.655397 + Z * 0.036152, X * 0.051713 - 0.121364 + Z * 1.01153];
    const top = Math.max(...linear, 1e-6);
    return linear.map((v) => {
      const c = Math.max(0, v / top);
      return clamp(255 * (c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1 / 2.4) - 0.055));
    });
  }
  function colorOf(settings) {
    if (Array.isArray(settings.rgb_color) && settings.rgb_color.length >= 3) return settings.rgb_color.slice(0, 3).map(clamp);
    if (Array.isArray(settings.hs_color)) return hsColor(settings.hs_color);
    if (Array.isArray(settings.xy_color)) return xyColor(settings.xy_color) || kelvinColor(2700);
    if (number(settings.color_temp_kelvin) !== null) return kelvinColor(settings.color_temp_kelvin);
    if (number(settings.color_temp) > 0) return kelvinColor(1e6 / settings.color_temp);
    return kelvinColor(2700);
  }
  const mix = (a, b, share) => a.map((v, i) => clamp(v * (1 - share) + b[i] * share));
  const rgb = (color) => `rgb(${color.join(" ")})`;
  const SAND = [243, 236, 226];
  const gradient = (colors) => (colors.length === 1
    ? `linear-gradient(135deg, ${rgb(mix(colors[0], [255, 255, 255], 0.45))}, ${rgb(colors[0])})`
    : `linear-gradient(135deg, ${colors.map(rgb).join(", ")})`);

  const INFO = "malu.info";
  const TINTS = ["lamp", "media", "air", "heat", "life"];
  const TINT_OF = {
    light: "lamp", scene: "lamp", media_player: "media", camera: "media", calendar: "media", climate: "heat", fan: "air",
    humidifier: "air", weather: "air", sensor: "air", binary_sensor: "air", vacuum: "life", person: "life", cover: "life",
    lock: "life", switch: "life", input_boolean: "life", script: "life", automation: "life", todo: "life", remote: "media",
  };
  const HOLD = 480;

  // Storage outlasts the page that wrote it, so the info view takes back only what it stores itself and never
  // markup. A status is kept as its text and plain inline elements, and built anew with harmless attributes only:
  // nothing in it can run, load, act or lie over the page, and no text in it becomes a placeholder.
  const stored = (value) => (typeof value === "string" ? value : "");
  // As the runtime keeps what Home Assistant reports: a brace, or a form that the URL parser turns into one, gets a
  // ZWNJ before another with only what a parser drops between them, and at the end, so that text put next to it never
  // completes "{{"; so does a backslash that starts a CSS escape of a brace, even one that text after it completes.
  const BRACE = /[{\ufe37\ufe5b\uff5b](?=(?:\\(?:[\n\r\f]|$)|(?!\u200c)[\0\t\n\r\p{Default_Ignorable_Code_Point}])*(?:[{\ufe37\ufe5b\uff5b]|$))/gu;
  const ESCAPED_BRACE = /\\(?=\{|0{0,3}7b(?![\da-f])|00007b|0{0,4}7?$)/gi;
  const quiet = (value) => stored(value).replace(BRACE, "$&\u200c").replace(ESCAPED_BRACE, "\\\u200c");
  const STATUS_TAGS = new Set(["span", "b", "strong", "i", "em", "small", "sub", "sup", "mark", "s", "u", "abbr", "time", "br", "svg", "use"]);
  const STATUS_ATTRIBUTES = new Set(["title", "lang", "dir", "viewBox", "aria-label", "aria-hidden", "data-show", "data-count",
    "data-none", "data-unit", "data-entity"]);
  const statusAttribute = (tag, name, value) => typeof value === "string"
    && (STATUS_ATTRIBUTES.has(name) || (tag === "use" && name === "href" && value.startsWith("#")));
  const MOST_STATUS_PARTS = 200;
  function statusParts(parts, depth = 0) {
    if (!Array.isArray(parts) || depth > 8) return [];
    // Texts side by side become one text in the view, so they are quieted as one.
    const joined = parts.slice(0, MOST_STATUS_PARTS).reduce((list, part) => {
      if (typeof part === "string" && typeof list.at(-1) === "string") list[list.length - 1] += part;
      else list.push(part);
      return list;
    }, []);
    return joined.flatMap((part) => {
      if (typeof part === "string") return [quiet(part)];
      if (!STATUS_TAGS.has(part?.tag)) return [];
      const attrs = Object.fromEntries(Object.entries(Object(part.attrs))
        .filter(([name, value]) => statusAttribute(part.tag, name, value)).map(([name, value]) => [name, quiet(value)]));
      return [{ tag: part.tag, attrs, children: statusParts(part.children, depth + 1) }];
    });
  }
  // A view comes back as stored only when this page stored it, from a card held here. Any other, such as one from
  // before a reload, is built again from its card on the page, else from the entity alone: storage can neither name
  // nor label it, nor turn its tap to another action or entity.
  const heldHere = new Set();
  const heldKey = (state) => JSON.stringify(["ids", "name", "where", "tint", "icon", "status", "format", "action", "params"]
    .map((key) => state[key] ?? null));
  function cardFor(id) {
    const mentions = (element) => element && listOf([element.dataset.entity, element.dataset.info, element.dataset.hold].join(" ")).includes(id);
    for (const card of all(".tile, .scene[data-entity], .mini-card, [data-info]")) {
      if (card.closest(".info") || !(mentions(card) || mentions(card.querySelector(":scope > .press")))) continue;
      const spec = describe(card);
      if (spec?.ids[0] === id) return spec;
    }
    return null;
  }
  function own(state) {
    if (heldHere.has(heldKey(state))) return state;
    const [id] = state.ids;
    const card = cardFor(id);
    const spec = card || { ids: [id], name: String(friendly(id)), tint: TINT_OF[domainOf(id)] || "media" };
    const rebuilt = { ...spec, from: state.from, scroll: state.scroll, stack: state.stack };
    if (card) {
      heldHere.add(heldKey(card));
      writeInfo(rebuilt);
    }
    return rebuilt;
  }
  function checked(state) {
    const icon = stored(state.icon);
    return {
      ids: state.ids,
      name: quiet(state.name),
      where: quiet(state.where),
      tint: TINTS.includes(state.tint) ? state.tint : "media",
      // Always written escaped into a reference within the page.
      icon: /^[^\s#/]+$/.test(icon) ? icon : "",
      status: statusParts(state.status),
      format: Object.hasOwn(FORMATS, stored(state.format)) ? state.format : "state",
      action: valid(state.action) ? state.action : "",
      params: quiet(state.params),
      from: stored(state.from),
      scroll: Number.isFinite(state.scroll) ? state.scroll : 0,
      stack: Array.isArray(state.stack) ? state.stack : [],
    };
  }
  const readInfo = () => {
    try {
      const state = JSON.parse(sessionStorage.getItem(INFO));
      return state && Array.isArray(state.ids) && state.ids.length && state.ids.every(valid) ? checked(own(state)) : null;
    } catch (error) {
      return null;
    }
  };
  const writeInfo = (state) => sessionStorage.setItem(INFO, JSON.stringify(state));
  // What the card's status shows right now: hidden parts, such as those of another view, stay behind.
  function statusOf(element) {
    const walk = (node) => [...node.childNodes].flatMap((child) => {
      if (child.nodeType === Node.TEXT_NODE) return [child.data];
      if (child.nodeType !== Node.ELEMENT_NODE || child.hidden || getComputedStyle(child).display === "none") return [];
      const own = STATUS_TAGS.has(child.localName);
      const attrs = Object.fromEntries([...child.attributes].map(({ name, value }) => [name, value])
        .filter(([name, value]) => statusAttribute(child.localName, name, value)));
      // An element of another kind stays only for what keeps it live, as a span.
      if (!own && !Object.keys(attrs).some((name) => name.startsWith("data-"))) return walk(child);
      return [{ tag: own ? child.localName : "span", attrs, children: walk(child) }];
    });
    return element ? walk(element) : [];
  }
  const statusMarkup = (parts) => parts.map((part) => {
    if (typeof part === "string") return esc(part);
    const open = `<${part.tag}${Object.entries(part.attrs).map(([name, value]) => ` ${name}="${esc(value)}"`).join("")}>`;
    return part.tag === "br" ? open : `${open}${statusMarkup(part.children)}</${part.tag}>`;
  }).join("");

  function placeOf(card, name) {
    const marked = card.closest("[data-where]")?.dataset.where;
    if (marked && marked !== name) return marked;
    const head = card.closest("section, .block")?.querySelector(".section-head h2");
    const title = head ? (all("span", head).find((span) => !span.hidden) || head).textContent.trim() : "";
    if (title && title !== name) return title;
    const tokens = card.closest("[data-module]")?.querySelector(":scope > [data-view]")?.dataset.view.split(/\s+/) || [];
    return viewTitle(tokens.find((token) => token === html.dataset.view) || tokens[0]);
  }

  function describe(card) {
    const source = card.matches(".tile") ? card.querySelector(":scope > .press[data-info]") || card : card;
    const listed = listOf(source.dataset.info || card.dataset.hold);
    const own = source.dataset.entity || card.dataset.entity;
    const ids = listed.length ? (valid(own) && !listed.includes(own) ? [own, ...listed] : listed) : valid(own) ? [own] : [];
    if (!ids.length) return null;
    const name = card.dataset.name || card.querySelector(".name, .label")?.textContent.trim() || String(friendly(ids[0]));
    const shown = card.querySelector(".status [data-show]")?.dataset.show.split(" ") || [];
    return {
      ids,
      name,
      where: placeOf(card, name),
      tint: TINTS.find((tint) => card.classList.contains(tint)) || TINT_OF[domainOf(ids[0])] || "media",
      icon: card.querySelector(".icon use")?.getAttribute("href")?.match(/^#(.+)/)?.[1] || "",
      status: statusOf(card.querySelector(".status")),
      format: shown[0]?.split(":")[0] === ids[0] ? shown[1] || "state" : "state",
      action: (source.dataset.action || card.dataset.action || "").trim(),
      params: source.dataset.params || card.dataset.params || "",
    };
  }

  function openInfo(card) {
    const spec = describe(card);
    if (!spec) return;
    heldHere.add(heldKey(spec));
    const now = readInfo();
    const inside = html.dataset.view === "info" && now;
    const { from, scroll, stack, ...shown } = now || {};
    writeInfo(inside
      ? { ...spec, from, scroll, stack: [...(stack || []), shown] }
      : { ...spec, from: html.dataset.view || startView(), scroll: scrollY, stack: [] });
    if (html.dataset.view === "info") {
      // No hashchange within the info view, so the new content cross-fades here, or fades in.
      showInfoAgain();
    } else {
      location.hash = "info";
    }
  }

  // Another more-info view in place of the one shown: without a change of view, it cross-fades, or fades in.
  function showInfoAgain() {
    const change = () => {
      renderInfo();
      scrollTo({ top: 0, behavior: "instant" });
    };
    if (!still()) return crossfade(change);
    change();
    fadeIn(document.querySelector(".info")?.closest("[data-module]"));
  }

  // Back returns to the previous more-info view, else to the view it came from at the same scroll position.
  let returning = null;
  function leaveInfo() {
    const state = readInfo();
    if (state?.stack?.length) {
      const stack = [...state.stack];
      const previous = stack.pop();
      writeInfo({ ...previous, from: state.from, scroll: state.scroll, stack });
      showInfoAgain();
      return;
    }
    returning = state ? state.scroll : 0;
    const from = state?.from;
    location.replace(!from || from === startView() || from === "info" ? "#" : `#${from}`);
  }
  addEventListener("malu-back", (event) => {
    if (html.dataset.view !== "info") return;
    event.preventDefault();
    leaveInfo();
  });
  document.addEventListener("click", (event) => {
    if (!event.target.closest?.("[data-back]") || html.dataset.view !== "info") return;
    event.preventDefault();
    leaveInfo();
  });

  // Another part of the style may open a card in a view of its own, such as a player in the music view; the first that
  // takes the card opens it, else the more-info view does.
  const openers = [];
  const opens = (act) => openers.push(act);
  document.addEventListener("click", (event) => {
    const source = event.target.closest?.("[data-info]");
    if (!source || editing() || event.defaultPrevented) return;
    event.preventDefault();
    const card = source.closest(".tile, .scene") || source;
    if (!openers.some((act) => act(card))) openInfo(card);
  });

  // A long press opens the more-info view; the click after it is swallowed.
  let hold = null;
  let swallow = false;
  function holdTarget(node) {
    const card = node.closest?.(".tile, .scene[data-entity], .mini-card");
    if (!card || card.closest(".sheet, .section-head") || node.closest(".keys")) return null;
    const spec = describe(card);
    if (!spec) return null;
    if (html.dataset.view === "info" && readInfo()?.ids[0] === spec.ids[0]) return null;
    return card;
  }
  function letGo() {
    if (!hold) return;
    clearTimeout(hold.timer);
    hold = null;
  }
  addEventListener("pointerdown", (event) => {
    swallow = false;
    letGo();
    if (!event.isPrimary || event.button > 0 || editing() || atEdge(event)) return;
    const card = holdTarget(event.target);
    if (!card) return;
    hold = {
      card,
      x: event.clientX,
      y: event.clientY,
      timer: setTimeout(() => {
        const { card: held } = hold;
        hold = null;
        drag = null;
        swallow = true;
        navigator.vibrate?.(12);
        openInfo(held);
      }, HOLD),
    };
  }, { passive: true });
  addEventListener("pointermove", (event) => {
    if (hold && Math.hypot(event.clientX - hold.x, event.clientY - hold.y) > 8) letGo();
  }, { passive: true });
  addEventListener("pointerup", letGo, true);
  addEventListener("pointercancel", letGo, true);
  addEventListener("scroll", letGo, { capture: true, passive: true });
  addEventListener("click", (event) => {
    if (!swallow) return;
    swallow = false;
    event.stopPropagation();
    event.preventDefault();
  }, true);
  // As in a native app, a long press selects no text and opens no menu, except in text fields.
  const FIELD = "input, textarea, [contenteditable]:not([contenteditable='false'])";
  const inField = (node) => Boolean((node instanceof Element ? node : node?.parentElement)?.closest(FIELD));
  document.addEventListener("selectstart", (event) => {
    if (!inField(event.target)) event.preventDefault();
  });
  addEventListener("contextmenu", (event) => {
    if (hold || swallow || !inField(event.target)) event.preventDefault();
  });

  // NUL first: the parser drops it from text, which would join what lies on either side, such as two braces.
  const esc = (text) => String(text ?? "").replace(/\0/g, "\ufffd").replace(/[&<>"']/g, (char) => `&#${char.charCodeAt(0)};`);
  const svg = (name, extra = "") => `<svg class="icon${extra ? ` ${extra}` : ""}"><use href="#${esc(name)}"/></svg>`;
  const attributes = (map) => Object.entries(map)
    .filter(([, v]) => v !== undefined && v !== null && v !== false && v !== "")
    .map(([key, v]) => (v === true ? ` ${key}` : ` ${key}="${esc(typeof v === "object" ? JSON.stringify(v) : v)}"`))
    .join("");
  const live = (source, format = "state") => `<span data-show="${esc(`${source} ${format}`)}"></span>`;
  const block = (title, inner) => (inner ? `<section class="block">${title ? `<div class="section-head"><h2>${esc(title)}</h2></div>` : ""}${inner}</section>` : "");
  const grid = (tiles) => (tiles.filter(Boolean).length ? `<div class="grid">${tiles.filter(Boolean).join("")}</div>` : "");
  const supports = (entity, bit) => {
    const features = Number(entity?.attributes.supported_features);
    return !Number.isFinite(features) || (features & bit) !== 0;
  };

  // A card's name joins all the parts of its text, which may each come from somewhere else; so may a shortened name end
  // in a brace that was not at its end before.
  function nameOf(id, where) {
    const card = all(`[data-entity="${CSS.escape(id)}"]`).find((element) => !element.closest(".info, .sheet") && element.querySelector(".name"));
    const own = quiet(card?.querySelector(".name")?.textContent.trim());
    if (own) return own;
    const text = String(friendly(id));
    const shorter = where ? text.replace(new RegExp(where.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"), "i"), " ").replace(/\s+/g, " ").trim() : text;
    return quiet(shorter || text);
  }

  function tile({ id, action, params, tint, icon, name, status, wide = true, fill, drag: dragged, meter, where, extra = {} }) {
    const tag = action ? "button" : "div";
    const classes = ["tile", tint, wide && "wide", meter && "meter"].filter(Boolean).join(" ");
    return `<${tag} class="${esc(classes)}"${attributes({ "data-entity": id, "data-action": action, "data-params": params, "data-drag": dragged, "data-where": where, role: meter && dragged ? "slider" : null, ...extra })}>`
      + `${fill ? `<span class="fill" style="${esc(fill)}"></span>` : ""}${svg(icon || "dots")}`
      + `<span class="text"><span class="name">${esc(name)}</span><span class="status">${status}</span></span></${tag}>`;
  }
  const chip = ({ id, action, params, label, icon, dot, match }) => `<button class="scene"${attributes({ "data-entity": id, "data-action": action, "data-params": params, "data-match": match })}>`
    + `${dot ? `<span class="dot" style="--dot: ${esc(dot)}"></span>` : ""}${icon ? svg(icon) : ""}<span class="label">${esc(label)}</span></button>`;
  // Columns by number of chips; any other number gets the stylesheet's four.
  const COLUMNS = { 1: " two", 2: " two", 3: " three", 5: " three", 6: " three", 9: " three" };
  const chips = (list) => (list.filter(Boolean).length ? `<div class="scenes${COLUMNS[list.filter(Boolean).length] || ""}">${list.filter(Boolean).join("")}</div>` : "");

  const HOURS = 24;
  const axis = () => {
    const now = Date.now();
    return `<div class="axis"><span>${clock.format(now - HOURS * 36e5)}</span><span>${clock.format(now - (HOURS / 2) * 36e5)}</span><span>${esc(T.now)}</span></div>`;
  };
  const formatOf = (entity) => {
    const unit = entity?.attributes.unit_of_measurement;
    return unit === "°C" || unit === "°F" ? "temp" : unit === "%" ? "pct" : "unit";
  };
  function lineChart(id, tint) {
    const format = formatOf(ha.entity(id));
    return `<div class="chart ${esc(tint)}" data-chart="${esc(id)}" data-kind="line" data-format="${format}">`
      + `<div class="head"><span class="value">${live(id, format)}</span><span class="range"></span></div>`
      + `<svg viewBox="0 0 300 96" preserveAspectRatio="none" aria-hidden="true"><path class="area"/><path class="line"/></svg>${axis()}</div>`;
  }
  function bandChart(id, tint, { word: active = T.onWord, none = T.alwaysOff, format = "state", states = "" } = {}) {
    return `<div class="chart ${esc(tint)}"${attributes({ "data-chart": id, "data-kind": "band", "data-word": active, "data-none": none, "data-format": format, "data-states": states })}>`
      + `<div class="head"><span class="value">–</span><span class="range">${esc(T.lastHours(HOURS))}</span></div>`
      + `<div class="band"><svg viewBox="0 0 1000 14" preserveAspectRatio="none" aria-hidden="true"></svg></div>${axis()}<p class="changes"></p></div>`;
  }
  function listChart(id, tint) {
    return `<div class="chart ${esc(tint)}" data-chart="${esc(id)}" data-kind="list" data-format="state">`
      + `<div class="head"><span class="value">${live(id, "state")}</span><span class="range"></span></div><p class="changes"></p></div>`;
  }

  function drawLine(chart, points, from, to) {
    const values = points.map((point) => ({ at: Math.max(point.at, from), value: number(point.state) })).filter((point) => point.value !== null);
    const line = chart.querySelector(".line");
    const area = chart.querySelector(".area");
    if (!values.length) {
      line.removeAttribute("d");
      area.removeAttribute("d");
      setText(chart.querySelector(".range"), T.noHistory);
      return;
    }
    values.push({ at: to, value: values[values.length - 1].value });
    let drawn = values;
    if (values.length > 360) {
      const buckets = new Map();
      for (const point of values) {
        const slot = Math.floor(((point.at - from) / (to - from)) * 180);
        const bucket = buckets.get(slot) || { at: 0, value: 0, n: 0 };
        bucket.at += point.at;
        bucket.value += point.value;
        bucket.n += 1;
        buckets.set(slot, bucket);
      }
      drawn = [...buckets.values()].map((bucket) => ({ at: bucket.at / bucket.n, value: bucket.value / bucket.n }));
      drawn.unshift(values[0]);
      drawn.push(values[values.length - 1]);
    }
    const low = Math.min(...values.map((point) => point.value));
    const high = Math.max(...values.map((point) => point.value));
    const pad = (high - low) * 0.2 || Math.max(Math.abs(high) * 0.05, 1);
    const x = (at) => (((at - from) / (to - from)) * 300).toFixed(1);
    const y = (v) => (96 - ((v - (low - pad)) / (high - low + 2 * pad)) * 96).toFixed(1);
    const path = drawn.map((point, i) => `${i ? "L" : "M"}${x(point.at)} ${y(point.value)}`).join(" ");
    line.setAttribute("d", path);
    area.setAttribute("d", `${path} L300 96 L${x(drawn[0].at)} 96 Z`);
    const entity = ha.entity(chart.dataset.chart) || { attributes: {} };
    const format = FORMATS[chart.dataset.format] || FORMATS.unit;
    setText(chart.querySelector(".range"), low === high ? T.steady(format(entity, low)) : T.range(format(entity, low), format(entity, high)));
  }

  function drawBand(chart, points, from, to) {
    const states = chart.dataset.states ? chart.dataset.states.split(" ") : null;
    const on = (state) => (states ? states.includes(state) : ACTIVE.has(state));
    let total = 0;
    const spans = [];
    points.forEach((point, i) => {
      const start = Math.max(point.at, from);
      const end = i + 1 < points.length ? points[i + 1].at : to;
      if (end > start && on(point.state)) {
        spans.push([start, end]);
        total += end - start;
      }
    });
    const x = (at) => ((at - from) / (to - from)) * 1000;
    chart.querySelector(".band svg").innerHTML = spans.map(([start, end]) => `<rect x="${x(start).toFixed(1)}" width="${Math.max(x(end) - x(start), 4).toFixed(1)}" height="14"/>`).join("");
    setText(chart.querySelector(".value"), total ? T.lasted(lasting(total), chart.dataset.word) : chart.dataset.none);
  }

  function drawChanges(chart, points) {
    const changes = [];
    for (const point of points) {
      if (!changes.length || changes[changes.length - 1].state !== point.state) changes.push(point);
    }
    const format = chart.dataset.format || "state";
    const attributesOf = (ha.entity(chart.dataset.chart) || {}).attributes;
    const recent = changes.slice(-3).reverse().filter((point) => !["unavailable", "unknown"].includes(point.state) || changes.length < 2);
    const text = recent.map((point, i) => (i ? T.changedAt : T.changedSince)(spoken(format, point.state, attributesOf), stamp(point.at))).join(" · ");
    setText(chart.querySelector(".changes"), text || T.unchanged);
  }

  function draw(chart) {
    const points = chart.maluPoints || [];
    const to = Date.now();
    const from = to - HOURS * 36e5;
    if (chart.dataset.kind === "line") drawLine(chart, points, from, to);
    if (chart.dataset.kind === "band") drawBand(chart, points, from, to);
    if (chart.querySelector(".changes")) drawChanges(chart, points.filter((point) => point.at >= from || point === points[points.length - 1]));
  }

  let run = 0;
  function loadPast(body, token) {
    const charts = all("[data-chart]", body);
    if (!charts.length) return;
    const wanted = [...new Set(charts.map((chart) => chart.dataset.chart))];
    ha.history(wanted, HOURS).then((past) => {
      if (token !== run) return;
      for (const chart of charts) {
        chart.maluPoints = past[chart.dataset.chart] || [];
        draw(chart);
      }
    }).catch(() => {
      if (token !== run) return;
      for (const chart of charts) setText(chart.querySelector(".range"), T.noPast);
    });
  }

  function extendPast() {
    for (const chart of all(".info [data-chart]")) {
      if (!chart.maluPoints) continue;
      const entity = ha.entity(chart.dataset.chart);
      if (!entity) continue;
      const at = Date.parse(entity.last_changed) || Date.now();
      const last = chart.maluPoints[chart.maluPoints.length - 1];
      if (!last || last.state !== entity.state) {
        chart.maluPoints.push({ state: entity.state, at: Math.max(at, last ? last.at + 1 : at) });
        draw(chart);
      }
    }
  }

  const KELVINS = [2200, 2700, 4000, 5500];
  const COLORS = [[255, 72, 52], [255, 142, 46], [255, 205, 60], [96, 200, 88], [52, 196, 180], [62, 116, 255], [152, 88, 255], [255, 104, 168]];
  const COLOR_MODES = ["hs", "xy", "rgb", "rgbw", "rgbww"];

  function lightBlocks(state, entity) {
    const [id] = state.ids;
    const a = entity.attributes;
    const modes = Array.isArray(a.supported_color_modes) ? a.supported_color_modes : [];
    const dims = !modes.length || modes.some((mode) => mode !== "onoff");
    const parts = [block("", grid([tile({
      id, action: state.action || "light.toggle", params: state.params, tint: state.tint, icon: state.icon || "bulb", name: state.name,
      status: state.status || live(id, "light"), drag: dims ? "light" : null, fill: dims ? `--level: {{ ${id}.brightness }}` : null,
    })]))];
    if (modes.includes("color_temp")) {
      const low = number(a.min_color_temp_kelvin) ?? 2000;
      const high = number(a.max_color_temp_kelvin) ?? 6500;
      const seen = new Set();
      const list = KELVINS.map((kelvin, i) => [T.kelvins[i], Math.min(high, Math.max(low, kelvin))])
        .filter(([, kelvin]) => !seen.has(kelvin) && seen.add(kelvin))
        .map(([label, kelvin]) => chip({ id, action: "light.turn_on", params: { color_temp_kelvin: kelvin }, label, dot: gradient([kelvinColor(kelvin)]), match: { kelvin } }));
      parts.push(block(T.white, chips(list)));
    }
    if (modes.some((mode) => COLOR_MODES.includes(mode))) {
      parts.push(block(T.color, chips(COLORS.map((color, i) => chip({ id, action: "light.turn_on", params: { rgb_color: color }, label: T.colors[i], dot: gradient([mix(color, SAND, 0.12)]), match: { rgb: color } })))));
    }
    if (Array.isArray(a.effect_list) && a.effect_list.length) {
      parts.push(block(T.effect, chips(a.effect_list.slice(0, 12).map((effect) => chip({ id, action: "light.turn_on", params: { effect }, label: effect === "off" || effect === "None" ? T.noEffect : effect, match: { attribute: "effect", value: effect } })))));
    }
    const members = Array.isArray(a.entity_id) ? a.entity_id.filter((member) => valid(member) && domainOf(member) === "light" && member !== id) : [];
    if (members.length) {
      parts.push(block(T.lamps, grid(members.slice(0, 16).map((member) => tile({
        id: member, action: "light.toggle", tint: "lamp", icon: "bulb", name: nameOf(member, state.where), status: live(member, "light"),
        drag: "light", fill: `--level: {{ ${member}.brightness }}`, wide: false, where: state.name,
      })))));
    }
    parts.push(block(T.history, bandChart(id, state.tint)));
    return parts;
  }

  function toggleBlocks(state) {
    const [id] = state.ids;
    const domain = domainOf(id);
    const parts = [block("", grid([tile({
      id, action: state.action || `${domain}.toggle`, params: state.params, tint: state.tint, icon: state.icon, name: state.name,
      status: state.status || live(id, "state"),
    })]))];
    if (domain === "automation") {
      parts.push(block(T.run, chips([chip({ id, action: "automation.trigger", label: T.runNow, icon: "play" })])
        + `<p class="hint">${live(`${id}:last_triggered`, "last")}</p>`));
    }
    parts.push(block(T.history, bandChart(id, state.tint)));
    return parts;
  }

  function fanBlocks(state, entity) {
    const [id] = state.ids;
    const a = entity.attributes;
    const parts = [block("", grid([tile({
      id, action: "fan.toggle", tint: state.tint, icon: state.icon || "fan", name: state.name, status: live(id, "fan"),
      drag: "fan", fill: `--level: {{ ${id}.percentage }}; --max: 100`,
    })]))];
    const step = number(a.percentage_step);
    const speeds = step ? Math.round(100 / step) : 0;
    const list = [];
    if (speeds >= 2 && speeds <= 6) {
      for (let i = 1; i <= speeds; i++) {
        const percentage = Math.min(100, Math.round(i * step));
        list.push(chip({ id, action: "fan.set_percentage", params: { percentage }, label: T.speedOf(i), match: { attribute: "percentage", value: percentage, near: step / 2 } }));
      }
    }
    if (list.length) parts.push(block(T.speed, chips(list)));
    if (typeof a.oscillating === "boolean") {
      parts.push(block(T.oscillate, grid([`<button class="tile wide ${esc(state.tint)}"${attributes({ "data-oscillate": id, "data-match": { attribute: "oscillating", value: true, of: id } })}>`
        + `${svg("fan")}<span class="text"><span class="name">${esc(T.oscillate)}</span><span class="status">${live(`${id}:oscillating`, "yes")}</span></span></button>`])));
    }
    if (Array.isArray(a.preset_modes) && a.preset_modes.length) {
      parts.push(block(T.mode, chips(a.preset_modes.map((mode) => chip({ id, action: "fan.set_preset_mode", params: { preset_mode: mode }, label: named(mode), match: { attribute: "preset_mode", value: mode } })))));
    }
    parts.push(block(T.history, bandChart(id, state.tint)));
    return parts;
  }

  function climateBlocks(state, entity) {
    const [id, ...sensors] = state.ids;
    const a = entity.attributes;
    const parts = [block("", `<div class="grid"><div class="tile wide ${esc(state.tint)}" data-entity="${esc(id)}"><span class="press">${svg(state.icon || "heat")}`
      + `<span class="text"><span class="name">${esc(state.name)}</span><span class="status">${live(id, "thermostat")}</span></span></span>`
      + (number(a.temperature) === null ? "" : `<span class="keys"><button class="round key" data-step="${esc(id)} -1" aria-label="${esc(T.cooler)}">${svg("minus")}</button>`
        + `<button class="round key" data-step="${esc(id)} 1" aria-label="${esc(T.warmer)}">${svg("plus")}</button></span>`)
      + `</div></div>`)];
    const modes = Array.isArray(a.hvac_modes) ? a.hvac_modes : [];
    if (modes.length > 1) {
      parts.push(block(T.operation, chips(modes.map((mode) => chip({ id, action: "climate.set_hvac_mode", params: { hvac_mode: mode }, label: word(mode), match: { state: mode } })))));
    }
    const presets = Array.isArray(a.preset_modes) ? a.preset_modes : [];
    if (presets.length) {
      parts.push(block(T.preset, chips(presets.map((preset) => chip({ id, action: "climate.set_preset_mode", params: { preset_mode: preset }, label: named(preset), match: { attribute: "preset_mode", value: preset } })))));
    }
    for (const sensor of sensors.filter(exists)) {
      const humidity = ha.attr(sensor, "device_class") === "humidity";
      parts.push(block(humidity ? T.roomHumidity : T.roomTemperature, lineChart(sensor, humidity ? "air" : "heat")));
    }
    return parts;
  }

  function mediaBlocks(state, entity) {
    const [id] = state.ids;
    const a = entity.attributes;
    const tv = a.device_class === "tv";
    const keys = [];
    if (supports(entity, 16)) keys.push(`<button class="round" data-entity="${esc(id)}" data-action="media_player.media_previous_track" aria-label="${esc(T.previous)}">${svg("prev")}</button>`);
    if (supports(entity, 1) || supports(entity, 16384)) {
      keys.push(`<button class="round main" data-entity="${esc(id)}" data-action="media_player.media_play_pause" aria-label="${esc(T.playPause)}">${svg("play", "when-paused")}${svg("pause", "when-playing")}</button>`);
    }
    if (supports(entity, 32)) keys.push(`<button class="round" data-entity="${esc(id)}" data-action="media_player.media_next_track" aria-label="${esc(T.next)}">${svg("next")}</button>`);
    const parts = [block("", `<div class="now" data-now="${esc(id)}"><span class="cover">${svg(tv ? "tv" : "music")}<img alt=""></span>`
      + `<span class="text"><span class="title"></span><span class="status"></span></span></div>`
      + `<div class="progress" data-playback="${esc(id)}" hidden><span></span></div><div class="times" hidden><span></span><span></span></div>`
      + (keys.length ? `<div class="transport">${keys.join("")}</div>` : ""))];
    if (supports(entity, 128) || supports(entity, 256)) {
      parts.push(block("", grid([tile({ id, action: "media_player.toggle", tint: "media", icon: "power", name: T.power, status: live(id, "state") })])));
    }
    if (a.volume_level !== undefined) {
      parts.push(block(T.volume, grid([tile({
        id, tint: "media", icon: "volume", name: T.volume, status: live(id, "volume"), meter: true,
        drag: "volume", fill: `--level: {{ ${id}.volume_level }}; --max: 1`, extra: { "aria-label": T.volume },
      })])));
    }
    const sources = a.source_list;
    if (Array.isArray(sources) && sources.length > 1 && sources.length <= 16) {
      parts.push(block(T.source, chips(sources.map((source) => chip({ id, action: "media_player.select_source", params: { source }, label: source, match: { attribute: "source", value: source } })))));
    }
    return parts;
  }

  function sensorBlocks(state) {
    const classes = state.ids.map((id) => ha.attr(id, "device_class"));
    return state.ids.filter(exists).map((id) => {
      const a = ha.entity(id).attributes;
      const twice = classes.filter((known) => known && known === a.device_class).length > 1;
      const numeric = number(ha.state(id)) !== null || a.unit_of_measurement !== undefined || a.state_class !== undefined;
      const title = a.device_class === "timestamp" ? T.time : (!twice && T.classes[a.device_class])
        || (!numeric ? T.state : state.ids.length > 1 ? nameOf(id) : T.history);
      const tint = { temperature: "heat", humidity: "air", moisture: "air", battery: "life" }[a.device_class] || state.tint;
      if (a.device_class === "timestamp") {
        return block(title, `<div class="chart ${esc(tint)}"><div class="head"><span class="value">${live(id, "when")}</span><span class="range">${live(id, "ago")}</span></div></div>`);
      }
      return block(title, numeric ? lineChart(id, tint) : listChart(id, tint));
    });
  }

  function binaryBlocks(state, entity) {
    const [id] = state.ids;
    const kind = entity.attributes.device_class;
    const [active, none] = OPENINGS.has(kind) ? [T.openWord, T.alwaysClosed] : PRESENCE.has(kind) ? [T.detectedWord, T.neverDetected] : [T.onWord, T.alwaysOff];
    const format = OPENINGS.has(kind) ? "opening" : "binary";
    return [
      block("", grid([tile({ id, tint: state.tint, icon: state.icon, name: state.name, status: state.status || live(id, format) })])),
      block(T.history, bandChart(id, state.tint, { word: active, none, format })),
    ];
  }

  function coverBlocks(state, entity) {
    const [id] = state.ids;
    const positioned = supports(entity, 4) && entity.attributes.current_position !== undefined;
    const keys = [
      supports(entity, 1) && chip({ id, action: "cover.open_cover", label: T.open, icon: "up", match: { state: "open" } }),
      supports(entity, 8) && chip({ id, action: "cover.stop_cover", label: T.stop, icon: "stop" }),
      supports(entity, 2) && chip({ id, action: "cover.close_cover", label: T.close, icon: "down", match: { state: "closed" } }),
    ];
    return [
      block("", grid([tile({
        id, tint: state.tint, icon: state.icon || "blinds", name: state.name, status: live(id, "cover"), meter: positioned,
        drag: positioned ? "cover" : null, fill: positioned ? `--level: {{ ${id}.current_position }}; --max: 100` : null,
        extra: positioned ? { "aria-label": `${state.name} · ${T.position}` } : {},
      })]) + chips(keys)),
      block(T.history, bandChart(id, state.tint, { word: T.openWord, none: T.alwaysClosed, states: "open opening closing" })),
    ];
  }

  function lockBlocks(state, entity) {
    const [id] = state.ids;
    const opens = (Number(entity.attributes.supported_features) & 1) !== 0;
    return [
      block("", grid([tile({ id, tint: state.tint, icon: state.icon || "lock", name: state.name, status: live(id, "state") })])
        + chips([
          chip({ id, action: "lock.lock", label: T.lock, icon: "lock", match: { state: "locked" } }),
          chip({ id, action: "lock.unlock", label: T.unlock, icon: "unlock", match: { state: "unlocked" } }),
          opens && chip({ id, action: "lock.open", label: T.openDoor, icon: "door", match: { state: "open" } }),
        ])),
      block(T.history, bandChart(id, state.tint, { word: T.unlockedWord, none: T.alwaysLocked, states: "unlocked open opening" })),
    ];
  }

  function vacuumBlocks(state) {
    const [id] = state.ids;
    return [
      block("", grid([tile({ id, tint: state.tint, icon: state.icon || "vacuum", name: state.name, status: live(id, "vacuum") })])
        + chips([
          chip({ id, action: "vacuum.start", label: T.clean, icon: "play" }),
          chip({ id, action: "vacuum.pause", label: T.pause, icon: "pause" }),
          chip({ id, action: "vacuum.return_to_base", label: T.dock, icon: "home" }),
        ])),
      block(T.history, bandChart(id, state.tint, { word: T.outWord, none: T.neverOut, states: "cleaning returning" })),
    ];
  }

  function personBlocks(state) {
    const [id] = state.ids;
    const initial = esc(String(friendly(id)).trim().charAt(0).toUpperCase());
    return [
      block("", `<div class="now"><span class="portrait" data-person="${esc(id)}">${initial}<img alt=""></span>`
        + `<span class="text"><span class="title">${live(id, "state")}</span><span class="status">${live(id, "since")}</span></span></div>`),
      block(T.atHome, bandChart(id, state.tint, { word: T.homeWord, none: T.neverHome, states: "home" })),
    ];
  }

  function sceneBlocks(state) {
    const [id] = state.ids;
    return [
      block("", grid([tile({ id, action: "scene.turn_on", tint: state.tint, icon: "bulb", name: T.turnOn, status: live(id, "last") })])),
      `<section class="block" data-scene-lamps="${esc(id)}" hidden></section>`,
    ];
  }

  function weatherBlocks(state) {
    const [id] = state.ids;
    return [
      block("", grid([tile({ id, tint: state.tint, icon: WEATHER[ha.state(id)] || "cloud", name: state.name, status: live(id, "weather"), extra: { "data-weather": id } })])),
      block(T.nextDays, `<div class="days" data-forecast="${esc(id)}"></div>`),
      block(T.now, grid([
        tile({ id, tint: "air", icon: "drop", name: T.humidityName, status: live(`${id}:humidity`, "pct"), wide: false }),
        tile({ id, tint: "air", icon: "wind", name: T.wind, status: live(id, "wind"), wide: false }),
        tile({ id, tint: "air", icon: "partly", name: T.clouds, status: live(`${id}:cloud_coverage`, "pct"), wide: false }),
        tile({ id, tint: "air", icon: "gauge", name: T.pressure, status: live(id, "pressure"), wide: false }),
      ])),
    ];
  }

  function calendarBlocks(state) {
    const [id] = state.ids;
    return [
      block("", grid([tile({ id, tint: state.tint, icon: "calendar", name: state.name, status: live(id, "event") })])),
      `<section class="block" data-events="${esc(id)}" hidden><div class="section-head"><h2>${esc(T.nextWeeks)}</h2></div><div class="grid"></div></section>`,
    ];
  }

  function todoBlocks(state) {
    return [block("", `<div class="todo" data-todo="${esc(state.ids[0])}" data-done></div>`)];
  }

  function counterBlocks(state) {
    const [id] = state.ids;
    return [block("", grid([tile({ id, tint: state.tint, icon: state.icon, name: state.name, status: state.status || live(id, "raw") })])
      + chips([
        chip({ id, action: "counter.decrement", label: T.less, icon: "minus" }),
        chip({ id, action: "counter.increment", label: T.more, icon: "plus" }),
        chip({ id, action: "counter.reset", label: T.reset, icon: "restart" }),
      ]))];
  }

  function timerBlocks(state) {
    const [id] = state.ids;
    return [block("", grid([tile({ id, tint: state.tint, icon: state.icon || "clock", name: state.name, status: live(id, "timer") })])
      + chips([
        chip({ id, action: "timer.start", label: T.start, icon: "play" }),
        chip({ id, action: "timer.pause", label: T.pause, icon: "pause" }),
        chip({ id, action: "timer.cancel", label: T.cancel, icon: "close" }),
      ]))];
  }

  function selectBlocks(state) {
    const [id] = state.ids;
    return [
      block("", grid([tile({ id, tint: state.tint, icon: state.icon, name: state.name, status: live(id, "raw") })])),
      block(T.choice, `<div class="scenes three" data-options="${esc(id)}"></div>`),
    ];
  }

  function scriptBlocks(state) {
    const [id] = state.ids;
    return [block("", grid([tile({ id, action: "script.turn_on", tint: state.tint, icon: state.icon || "play", name: state.name, status: live(`${id}:last_triggered`, "last") })]))];
  }

  function scheduleBlocks(state) {
    const [id] = state.ids;
    return [
      block("", grid([tile({ id, tint: state.tint, icon: state.icon, name: state.name, status: live(id, "state") })])
        + `<p class="hint">${esc(T.nextChange)}${live(`${id}:next_event`, "when")}</p>`),
      block(T.history, bandChart(id, state.tint)),
    ];
  }

  function plainBlocks(state) {
    const [id] = state.ids;
    return [
      block("", grid([tile({ id, tint: state.tint, icon: state.icon, name: state.name, status: state.status || live(id, state.format) })])),
      block(T.history, listChart(id, state.tint)),
    ];
  }

  const BUILDERS = {
    light: lightBlocks, switch: toggleBlocks, input_boolean: toggleBlocks, automation: toggleBlocks, humidifier: toggleBlocks,
    siren: toggleBlocks, fan: fanBlocks, climate: climateBlocks, media_player: mediaBlocks, sensor: sensorBlocks,
    number: sensorBlocks, binary_sensor: binaryBlocks, cover: coverBlocks, lock: lockBlocks, vacuum: vacuumBlocks,
    person: personBlocks, scene: sceneBlocks, weather: weatherBlocks, calendar: calendarBlocks, counter: counterBlocks,
    timer: timerBlocks, input_select: selectBlocks, select: selectBlocks, script: scriptBlocks, schedule: scheduleBlocks,
    todo: todoBlocks,
  };

  function renderInfo() {
    const state = readInfo();
    const section = document.querySelector(".info");
    if (!section) return;
    if (!state) {
      location.replace("#");
      return;
    }
    run += 1;
    const token = run;
    setText(section.querySelector(".info-where"), state.where || viewTitle(state.from));
    setText(section.querySelector(".info-name"), state.name);
    const body = section.querySelector(".info-body");
    const [id] = state.ids;
    const entity = ha.entity(id);
    const build = BUILDERS[domainOf(id)] || plainBlocks;
    body.innerHTML = entity
      ? build({ ...state, status: statusMarkup(state.status) }, entity).filter(Boolean).join("")
      : `<p class="hint" data-missing>${esc(T.missing)}</p>`;
    all("[data-forecast]", body).forEach(fillForecast);
    for (const holder of all("[data-todo]", body)) {
      fillTodo(holder);
      readTodo(holder.dataset.todo);
    }
    loadPast(body, token);
    sceneLamps(body, token);
    events(body, token);
    options();
    players();
    refreshInfo();
    later();
  }

  function sceneLamps(body, token) {
    const holder = body.querySelector("[data-scene-lamps]");
    if (!holder) return;
    const id = holder.dataset.sceneLamps;
    ha.scene(id).then((entities) => {
      if (token !== run || !entities) return;
      const lamps = Object.keys(entities).filter((member) => valid(member) && domainOf(member) === "light");
      if (!lamps.length) return;
      holder.innerHTML = `<div class="section-head"><h2>${esc(T.sceneLamps)}</h2></div>${grid(lamps.map((member) => tile({
        id: member, action: "light.toggle", tint: "lamp", icon: "bulb", name: nameOf(member, readInfo()?.where), status: live(member, "light"),
        drag: "light", fill: `--level: {{ ${member}.brightness }}`, wide: false, where: readInfo()?.name,
      })))}`;
      holder.hidden = false;
      later();
    }).catch(() => {});
  }

  function events(body, token) {
    const holder = body.querySelector("[data-events]");
    if (!holder) return;
    const id = holder.dataset.events;
    ha.call("calendar.get_events", { duration: { days: 14 } }, { entity_id: id }).then((answer) => {
      if (token !== run) return;
      const list = ((answer && answer[id]) || {}).events || [];
      if (!list.length) return;
      holder.querySelector(".grid").innerHTML = list.slice(0, 12).map((event) => {
        const start = moment(event.start);
        const allDay = /^\d{4}-\d{2}-\d{2}$/.test(String(event.start));
        const at = isNaN(start) ? "" : allDay ? `${date.format(start)}, ${T.allDay}` : when(event.start);
        return `<div class="tile wide media">${svg("calendar")}<span class="text"><span class="name">${esc(event.summary || T.event)}</span><span class="status">${esc(at)}</span></span></div>`;
      }).join("");
      holder.hidden = false;
    }).catch(() => {});
  }

  // Items are read again when the list's state (its open count) changes, after a change made here and a minute after
  // a failed read. data-most limits the open items shown; data-done adds the finished ones.
  const todos = new Map();
  const CREATE_ITEM = 1;
  const UPDATE_ITEM = 4;
  const todoOf = (id) => {
    if (!todos.has(id)) todos.set(id, { items: null, state: undefined, reads: 0, seen: 0, reading: false, again: false, failed: 0, pending: new Map(), timer: 0 });
    return todos.get(id);
  };
  const keyOf = (item) => String(item.uid ?? item.summary ?? "");
  function todoLists() {
    for (const holder of all("[data-todo]")) {
      const id = holder.dataset.todo;
      if (!valid(id)) continue;
      if (!holder.querySelector(".todo-open")) fillTodo(holder);
      const list = todos.get(id);
      const state = ha.state(id);
      if (!list || (list.failed ? Date.now() - list.failed > 6e4 : state !== undefined && state !== list.state)) readTodo(id);
    }
  }
  function readTodo(id) {
    const list = todoOf(id);
    if (list.reading) {
      list.again = true;
      return;
    }
    list.reading = true;
    list.state = ha.state(id);
    const turn = ++list.reads;
    ha.call("todo.get_items", {}, { entity_id: id }).then((answer) => {
      const items = ((answer && answer[id]) || {}).items;
      list.items = Array.isArray(items) ? items.filter((item) => item && typeof item === "object") : [];
      list.failed = 0;
      list.seen = turn;
      settle(id);
    }).catch(() => {
      list.failed = Date.now();
    }).finally(() => {
      list.reading = false;
      if (list.again) {
        list.again = false;
        readTodo(id);
      }
    });
  }
  // A change made here shows for at least a second and until a read that started after Home Assistant took it.
  const SHOWN = 1000;
  function settle(id) {
    const list = todoOf(id);
    const now = Date.now();
    let next = Infinity;
    for (const [key, change] of list.pending) {
      if (list.seen <= change.turn) continue;
      if (now < change.until) next = Math.min(next, change.until);
      else list.pending.delete(key);
    }
    all(`[data-todo="${CSS.escape(id)}"]`).forEach(fillTodo);
    clearTimeout(list.timer);
    if (next < Infinity) list.timer = setTimeout(() => settle(id), next - now);
  }
  // Rows fold away and in with the same timing, so that what lies below stays still.
  const lessMotion = matchMedia("(prefers-reduced-motion: reduce)");
  const fold = (row, opening) => {
    const frames = [
      { height: `${row.offsetHeight}px`, overflow: "hidden" },
      { height: 0, minHeight: 0, paddingTop: 0, paddingBottom: 0, marginTop: 0, marginBottom: `-${getComputedStyle(row.parentElement).rowGap}`, opacity: 0, overflow: "hidden" },
    ];
    return row.animate(opening ? frames.reverse() : frames, { ...FADE, fill: opening ? "none" : "forwards" });
  };
  // Children are matched by data-key, else by tag and class. Unchanged ones keep their node, so that a tapped check
  // changes in place.
  const put = (element, markup) => {
    if (element.maluMarkup === markup) return;
    const calm = element.maluMarkup !== undefined && !lessMotion.matches;
    element.maluMarkup = markup;
    const name = (child) => (child.dataset.key === undefined ? child.tagName + child.className : `#${child.dataset.key}`);
    const old = new Map([...element.children].filter((child) => !child.maluGone).map((child) => [name(child), child]));
    const template = document.createElement("template");
    template.innerHTML = markup;
    const fresh = [];
    const children = [...template.content.children].map((child) => {
      const kind = name(child);
      const same = old.get(kind);
      old.delete(kind);
      child.maluMarkup = child.outerHTML;
      if (same?.maluMarkup === child.maluMarkup) return same;
      if (same) same.replaceWith(child);
      else fresh.push(child);
      return child;
    });
    for (const child of [...element.children]) {
      if (child.maluGone || children.includes(child)) continue;
      if (!calm) {
        child.remove();
        continue;
      }
      child.maluGone = true;
      fold(child, false).finished.then(() => child.remove(), () => child.remove());
    }
    let at = element.firstElementChild;
    for (const child of children) {
      while (at?.maluGone) at = at.nextElementSibling;
      if (child === at) at = at.nextElementSibling;
      else element.insertBefore(child, at);
    }
    if (calm) fresh.forEach((child) => fold(child, true));
  };
  function fillTodo(holder) {
    const id = holder.dataset.todo;
    const list = todoOf(id);
    const entity = ha.entity(id);
    if (!holder.querySelector(".todo-open")) {
      holder.innerHTML = `<div class="todo-open"></div><label class="search todo-add" hidden>${svg("plus")}`
        + `<input type="text" placeholder="${esc(T.addItem)}" enterkeyhint="enter" autocomplete="off"></label>`
        + (holder.hasAttribute("data-done") ? `<div class="todo-done"></div>` : "");
    }
    const add = holder.querySelector(".todo-add");
    add.hidden = !entity || !supports(entity, CREATE_ITEM);
    add.lastElementChild.setAttribute("aria-label", `${friendly(id)}, ${T.addItem}`);
    if (!list.items) return;
    // A row stays in its section while a change made here still shows.
    const part = (item) => list.pending.get(keyOf(item))?.from ?? item.status;
    const open = list.items.filter((item) => part(item) !== "completed");
    const finished = list.items.filter((item) => part(item) === "completed");
    const most = Number(holder.dataset.most) || Infinity;
    const locked = supports(entity, UPDATE_ITEM) ? "" : " disabled";
    const row = (item) => `<div class="todo-item" data-key="${esc(keyOf(item))}"><button class="check" role="checkbox" aria-checked="false"`
      + ` aria-label="${esc(item.summary)}"${locked}>${svg("check")}</button><span class="name">${esc(item.summary)}</span></div>`;
    put(holder.querySelector(".todo-open"), open.slice(0, most).map(row).join("")
      + (open.length > most ? `<button class="todo-more" data-entity="${esc(id)}" data-info data-name="${esc(friendly(id))}">${esc(T.moreItems(open.length - most))}</button>` : "")
      + (open.length ? "" : `<p class="hint">${esc(T.allDone)}</p>`));
    const done = holder.querySelector(".todo-done");
    if (done) put(done, finished.length ? `<h3>${esc(T.finished)}</h3>${finished.map(row).join("")}` : "");
    for (const item of all("[data-key]", holder).filter((row) => !row.maluGone)) {
      const checked = (list.pending.get(item.dataset.key)?.status ?? (item.closest(".todo-done") ? "completed" : "needs_action")) === "completed";
      item.classList.toggle("done", checked);
      item.querySelector(".check").setAttribute("aria-checked", String(checked));
    }
  }
  document.addEventListener("click", (event) => {
    const item = event.target.closest?.(".todo-item");
    const holder = item?.closest("[data-todo]");
    const check = item?.querySelector(".check");
    // An open item is finished with its check; a finished one opens again with a tap anywhere on it.
    if (!holder || editing() || check.disabled || item.maluGone || !(event.target.closest(".check") || item.closest(".todo-done"))) return;
    const id = holder.dataset.todo;
    const list = todoOf(id);
    const change = {
      status: check.getAttribute("aria-checked") === "true" ? "needs_action" : "completed",
      from: item.closest(".todo-done") ? "completed" : "needs_action",
      turn: Infinity,
      until: Date.now() + SHOWN,
    };
    list.pending.set(item.dataset.key, change);
    ha.haptic();
    all(`[data-todo="${CSS.escape(id)}"]`).forEach(fillTodo);
    ha.call("todo.update_item", { item: item.dataset.key, status: change.status }, { entity_id: id }).catch(() => {}).finally(() => {
      change.turn = list.reads;
      readTodo(id);
    });
  });
  document.addEventListener("keydown", (event) => {
    const field = event.target.closest?.(".todo-add input");
    if (!field || event.key !== "Enter" || event.isComposing) return;
    event.preventDefault();
    const id = field.closest("[data-todo]").dataset.todo;
    const text = field.value.trim();
    if (!text || editing()) return;
    field.value = "";
    ha.call("todo.add_item", { item: text }, { entity_id: id }).catch(() => {
      if (!field.value) field.value = text;
    }).finally(() => readTodo(id));
  });

  function chosenNow(element) {
    const match = JSON.parse(element.dataset.match);
    const id = match.of || element.dataset.entity;
    const entity = valid(id) ? ha.entity(id) : null;
    if (!entity) return false;
    const a = entity.attributes;
    if (match.state !== undefined) return entity.state === match.state;
    if (match.kelvin !== undefined) return entity.state === "on" && a.color_mode === "color_temp" && Math.abs(number(a.color_temp_kelvin) - match.kelvin) <= 150;
    if (match.rgb) {
      return entity.state === "on" && COLOR_MODES.includes(a.color_mode) && Array.isArray(a.rgb_color)
        && Math.hypot(...a.rgb_color.slice(0, 3).map((v, i) => v - match.rgb[i])) < 60;
    }
    if (match.near !== undefined) return entity.state === "on" && Math.abs(number(a[match.attribute]) - match.value) <= match.near;
    return a[match.attribute] === match.value;
  }
  function refreshInfo() {
    if (html.dataset.view !== "info") return;
    if (document.querySelector(".info-body > [data-missing]") && exists(readInfo()?.ids?.[0])) {
      renderInfo();
      return;
    }
    for (const element of all(".info [data-match]")) element.classList.toggle("on", chosenNow(element));
    nowPlaying();
    progress();
    extendPast();
  }

  // The copy Home Assistant keeps of a cover from the web, else its own path to one, so that only it, not the phone,
  // asks the web for it. An address that a player names itself, perhaps a guest's, is never fetched from the phone.
  const cover = (a) => [a.entity_picture_local, a.entity_picture].find(onServer);

  function nowPlaying() {
    for (const now of all("[data-now]")) {
      const id = now.dataset.now;
      const entity = valid(id) ? ha.entity(id) : null;
      const a = entity?.attributes || {};
      const title = a.media_title || a.app_name || (entity ? word(entity.state) : "–");
      const status = [a.media_artist || a.media_series_title, a.media_album_name].filter(Boolean).join(" · ")
        || (a.media_title && (a.app_name || a.source)) || String(friendly(id));
      setText(now.querySelector(".title"), String(title));
      setText(now.querySelector(".status"), String(status));
      setPicture(now.querySelector(".cover img"), cover(a));
    }
  }

  const PLAYING = new Set(["playing", "paused"]);
  function progress() {
    for (const bar of all("[data-playback]")) {
      const entity = valid(bar.dataset.playback) ? ha.entity(bar.dataset.playback) : null;
      const a = entity?.attributes || {};
      const duration = number(a.media_duration);
      let position = number(a.media_position);
      const known = duration > 0 && position !== null && ["playing", "paused"].includes(entity?.state);
      const times = bar.nextElementSibling?.matches(".times") ? bar.nextElementSibling : null;
      if (bar.hidden !== !known) bar.hidden = !known;
      if (times && times.hidden !== !known) times.hidden = !known;
      if (!known) continue;
      if (entity.state === "playing" && a.media_position_updated_at) position += (Date.now() - Date.parse(a.media_position_updated_at)) / 1000;
      position = Math.min(duration, Math.max(0, position));
      bar.style.setProperty("--done", (position / duration).toFixed(4));
      if (times) {
        setText(times.firstElementChild, playtime(position));
        setText(times.lastElementChild, playtime(duration));
      }
    }
  }
  setInterval(() => {
    if (document.querySelector("[data-playback]")) progress();
  }, 1000);

  // The progress of a title as movement rather than ticking: the page works out once where the title stands and how long
  // it still runs, and the browser carries it on evenly (Web Animations). It is set again only when something really
  // changes: another title, a pause, a skip or a jump. When Home Assistant only reports in between where the title stands,
  // and that fits within a second and a half, it simply runs on and does not hop.
  function timeline(id) {
    if (!valid(id)) return null;
    const state = ha.state(id);
    const duration = number(ha.attr(id, "media_duration"));
    let position = number(ha.attr(id, "media_position"));
    if (!(duration > 0) || position === null || !PLAYING.has(state)) return null;
    const since = Date.parse(ha.attr(id, "media_position_updated_at"));
    if (state === "playing" && since) position += (Date.now() - since) / 1000;
    position = Math.min(duration, Math.max(0, position));
    return { id, duration, done: position / duration, running: state === "playing" };
  }
  // holder is what shows or rests (a bar, a ring); moves says what moves how, from one share of the title to another. Only
  // what is in sight moves (live): a hidden view leaves the phone alone.
  const runs = new WeakMap();
  function runProgress(holder, id, moves, live = true) {
    const line = timeline(id);
    const run = runs.get(holder);
    if (holder.hidden !== !line) holder.hidden = !line;
    if (!line || !live) {
      run?.animations.forEach((animation) => animation.cancel());
      runs.delete(holder);
      return;
    }
    if (run && run.id === line.id && run.duration === line.duration && run.running === line.running) {
      const now = run.running ? run.from + (performance.now() - run.start) / 1000 / run.duration : run.from;
      if (Math.abs(now - line.done) * line.duration < 1.5) return;
    }
    run?.animations.forEach((animation) => animation.cancel());
    const to = line.running ? 1 : line.done;
    const timing = { duration: line.running ? (1 - line.done) * line.duration * 1000 : 1, easing: "linear", fill: "forwards" };
    // Without Web Animations, as in a page that only reads the dashboard, nothing moves.
    const animations = moves(line.done, to).filter(([element]) => element.animate).map(([element, frames]) => element.animate(frames, timing));
    runs.set(holder, { id: line.id, duration: line.duration, running: line.running, from: line.done, start: performance.now(), animations });
  }
  // The bar of the mini player grows from the left.
  const barMoves = (bar) => (from, to) => [[bar.firstElementChild, [{ transform: `scaleX(${from})` }, { transform: `scaleX(${to})` }]]];

  // A card for each player in data-players that plays or is paused; a tap opens the view in data-open. Players that play
  // together in a group share one card, the one of the player that leads them: the first in group_members. In the views
  // named in data-rest, such as one that shows the player itself, the mini player stays away.
  const leaderOf = (id) => {
    const members = ha.attr(id, "group_members");
    return Array.isArray(members) && members.length > 1 && members.includes(id) && exists(members[0]) ? members[0] : id;
  };
  const together = (id) => {
    const members = ha.attr(leaderOf(id), "group_members");
    return Array.isArray(members) ? members.filter(exists).length : 1;
  };
  const whereOf = (id) => all(`[data-entity="${CSS.escape(id)}"]`).map((element) => element.closest("[data-where]")?.dataset.where).find(Boolean) || "";

  function lines(id, entity) {
    const a = entity.attributes || {};
    const title = String(a.media_title || a.app_name || a.source || friendly(id));
    const second = [a.media_title && (a.media_artist || a.media_album_artist || a.media_series_title), a.app_name, a.source, friendly(id), whereOf(id)]
      .map((text) => String(text || "").trim()).find((text) => text && text !== title);
    return [title, second || word(entity.state)];
  }

  function miniCard(id, open) {
    const entity = ha.entity(id);
    const card = document.createElement("div");
    card.className = "mini-card media";
    card.dataset.hold = id;
    const tv = entity?.attributes.device_class === "tv";
    card.innerHTML = `<a class="mini-open" href="${esc(open)}" aria-label="${esc(T.openMedia)}">`
      + `<span class="cover">${svg(tv ? "tv" : "music")}<img alt=""><span class="group" hidden>${svg("link")}</span></span>`
      + `<span class="text"><span class="name"></span><span class="status"></span></span></a>`
      + (supports(entity, 1) || supports(entity, 16384)
        ? `<button class="main" data-entity="${esc(id)}" data-action="media_player.media_play_pause" aria-label="${esc(T.playPause)}">${svg("play", "when-paused")}${svg("pause", "when-playing")}</button>` : "")
      + (supports(entity, 32) ? `<button class="skip" data-entity="${esc(id)}" data-action="media_player.media_next_track" aria-label="${esc(T.next)}">${svg("next")}</button>` : "")
      + `<span class="bar" hidden><span></span></span>`;
    return card;
  }

  function fillMini(card, id) {
    const entity = ha.entity(id);
    if (!entity) return;
    const [title, second] = lines(id, entity);
    card.dataset.name = String(friendly(id));
    card.dataset.where = whereOf(id);
    setText(card.querySelector(".name"), title);
    setText(card.querySelector(".status"), second);
    setPicture(card.querySelector(".cover img"), cover(entity.attributes));
    const group = card.querySelector(".group");
    if (group && group.hidden !== together(id) < 2) group.hidden = together(id) < 2;
    card.classList.toggle("active", entity.state === "playing");
    const bar = card.querySelector(".bar");
    if (bar) runProgress(bar, id, barMoves(bar));
  }

  function players(only) {
    const aside = document.querySelector(".mini[data-players]");
    const track = aside?.querySelector(".mini-track");
    const dots = aside?.querySelector(".mini-dots");
    if (!track || !dots) return;
    const resting = String(aside.dataset.rest ?? "").split(/\s+/).includes(html.dataset.view);
    const leaders = new Map();
    for (const id of resting ? [] : listOf(aside.dataset.players).filter((each) => exists(each) && PLAYING.has(ha.state(each)))) {
      const lead = leaderOf(id);
      if (!leaders.has(lead) || id === lead) leaders.set(lead, id);
    }
    const list = [...leaders.values()];
    const keys = list.join(" ");
    // Which dot is lit depends on the cards and the scroll; measured only when they may have changed, since measuring
    // makes the browser lay the page out first.
    const moved = !only || track.dataset.keys !== keys;
    if (track.dataset.keys !== keys) {
      track.dataset.keys = keys;
      track.replaceChildren(...list.map((id) => miniCard(id, aside.dataset.open || "#")));
      dots.replaceChildren(...list.map(() => document.createElement("span")));
      track.scrollLeft = 0;
    }
    list.forEach((id, index) => {
      if (moved || only.has(id)) fillMini(track.children[index], id);
    });
    if (aside.hidden !== !list.length) aside.hidden = !list.length;
    dots.hidden = list.length < 2;
    html.classList.toggle("mini-on", list.length > 0);
    html.classList.toggle("mini-two", list.length > 1);
    if (moved) markDot();
  }
  function markDot() {
    const track = document.querySelector(".mini-track");
    if (!track || !track.children.length) return;
    const card = track.firstElementChild.getBoundingClientRect().width + (parseFloat(getComputedStyle(track).columnGap) || 0);
    const index = card ? Math.round(track.scrollLeft / card) : 0;
    all(".mini-dots span").forEach((dot, i) => dot.classList.toggle("on", i === index));
  }
  document.querySelector(".mini-track")?.addEventListener("scroll", markDot, { passive: true });

  // Views cross-fade. Every change of view, by the menu, a room, back or the app's back key, first shows in the
  // Navigation API's navigate event, before anything changes. There the page holds it, lets the browser keep the old
  // view and runs the change as a View Transition: the dashboard changes as always (hashchange), and the browser fades the
  // new view over the old one (html.crossfade). Without the Navigation API or View Transitions, while the dashboard is
  // edited and for someone who wants less motion, the stylesheet fades newly shown modules in instead, and modules that
  // show in both views but move are faded here.
  const FADE = { duration: 300, easing: "cubic-bezier(.4, 0, .2, 1)" };
  const lessMotionWanted = () => Boolean(window.matchMedia?.("(prefers-reduced-motion: reduce)").matches);
  const crossfades = Boolean(document.startViewTransition && window.navigation);
  html.classList.toggle("crossfade", crossfades && !lessMotionWanted());
  const still = () => !crossfades || editing() || lessMotionWanted();
  // A change of the page without a change of view, such as one more-info view in place of another, fades as one too.
  const crossfade = (change) => (still() ? change() : document.startViewTransition(change));
  let replaying = false;
  window.navigation?.addEventListener("navigate", (event) => {
    if (replaying || still() || !event.hashChange || !event.cancelable || event.navigationType === "traverse") return;
    const target = event.destination.url;
    if (target === location.href) return;
    event.preventDefault();
    const replace = event.navigationType === "replace";
    document.startViewTransition(() => new Promise((done) => {
      // The change is through once the dashboard has shown the new view; this listener comes after its own.
      addEventListener("hashchange", () => done(), { once: true });
      setTimeout(done, 1000);
      replaying = true;
      try {
        if (replace) location.replace(target);
        else location.href = target;
      } finally {
        replaying = false;
      }
    }));
  });
  function fadeIn(module) {
    if (module && !editing()) module.animate({ opacity: [0, 1] }, FADE);
  }
  const inView = () => all("[data-malu-root] > [data-module]:not([hidden])").filter((module) => module.querySelector(":scope > [data-view]"));
  // For the module with the top-left button, the button's place counts: it stays put, also after scrolling.
  const onScreen = (module) => Math.round((module.querySelector(":scope > .top > .round:first-child") || module).getBoundingClientRect().top);
  let places = null;
  window.navigation?.addEventListener("navigate", () => {
    places = still() ? new Map(inView().map((module) => [module, onScreen(module)])) : null;
  });
  function fadeMoved() {
    const before = places;
    places = null;
    if (!before || editing()) return;
    for (const module of inView()) {
      const was = before.get(module);
      if (was !== undefined && Math.abs(was - onScreen(module)) > 1) fadeIn(module);
    }
  }

  // The keyboard counts as up while the page is shorter than it has been at this width; the stylesheet then hides the
  // floating bars above a field.
  let wide = 0;
  let tall = 0;
  function keyboard() {
    if (innerWidth !== wide) [wide, tall] = [innerWidth, 0];
    tall = Math.max(tall, innerHeight);
    html.classList.toggle("keyboard", innerHeight < tall);
  }

  ha.on("*", (entity, previous) => soon((entity || previous)?.entity_id));
  setInterval(later, 30000);
  addEventListener("resize", () => {
    keyboard();
    later();
  });
  document.fonts?.addEventListener("loadingdone", later);
  // Back in the app or online again: failed pictures and areas are tried again at once.
  const again = () => {
    if (document.visibilityState !== "visible") return;
    failed.clear();
    emit("again");
    later();
  };
  document.addEventListener("visibilitychange", again);
  addEventListener("online", again);
  addEventListener("hashchange", () => {
    // Turns on the stylesheet's fade-in from the first view change; set before view() so that the new modules fade.
    html.classList.add("navigated");
    const before = html.dataset.view;
    view();
    if (html.dataset.view === "info") renderInfo();
    else if (before === "info") document.querySelector(".info-body")?.replaceChildren();
    emit("navigate");
    const top = returning ?? 0;
    returning = null;
    scrollTo({ top, behavior: "instant" });
    fadeMoved();
    later();
  });

  // The rail of a large screen names its keys below them; the label stays the key's name while its count changes.
  for (const key of all(".menu-bar :is(a, button)")) key.dataset.label ??= key.getAttribute("aria-label") || "";
  view();
  if (html.dataset.view === "info") renderInfo();
  keyboard();
  render();

  // What a part offers the ones after it, such as the views part's greeting, by name.
  const offers = new Map();
  const offer = (name, api) => offers.set(name, api);
  const offered = (name) => offers.get(name);

  // The other parts of the style, such as its views, use what this part offers. A part that comes before it waits in
  // window.maluStyle; each one runs as soon as this part is there. FORMATS and BUILDERS take formats and more-info views
  // of a part's own, by name and by domain.
  const style = Object.freeze({ html, all, editing, valid, exists, domainOf, friendly, listOf, setText, throughApp, onServer, setPicture, LANG, LOCALE, T, decimal, whole, today, day, date, clock, WEATHER, ACTIVE, OPENINGS, PRESENCE, number, temp, percent, word, named, degrees, moment, dayOf, when, ago, left, stamp, lasting, playtime, FORMATS, show, quiet, esc, svg, attributes, live, block, grid, supports, tile, chip, chips, TINTS, clamp, kelvinColor, hsColor, xyColor, colorOf, mix, rgb, SAND, gradient, views, startView, openInfo, later, step, on, names, cover, failed, RETRY, dragAs, opens, value, leaderOf, runProgress, PLAYING, BUILDERS, bandChart, lineChart, crossfade, still, offer, offered });
  const waiting = Array.isArray(window.maluStyle) ? window.maluStyle : [];
  window.maluStyle = Object.freeze({ push: (part) => attempt(() => part(style)) });
  waiting.forEach(window.maluStyle.push);
})();
