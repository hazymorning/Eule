// Malu script: the behavior of the Malu style. The modules' data attributes name the entities and views it works
// with; the runtime handles taps on data-action itself.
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
    setText(element, String((FORMATS[format] || FORMATS.state)(entity, value)));
  }

  // Groups count by their members, also groups within groups; each device counts once.
  function counted(list) {
    const seen = new Set();
    let count = 0;
    const visit = (id) => {
      if (seen.has(id) || !valid(id)) return;
      seen.add(id);
      const members = ha.attr(id, "entity_id");
      if (Array.isArray(members) && members.length) return members.forEach(visit);
      if (ACTIVE.has(ha.state(id))) count++;
    };
    listOf(list).forEach(visit);
    return count;
  }

  function count(element) {
    const n = counted(element.dataset.count);
    if (element.classList.contains("badge")) {
      element.textContent = n ? String(n) : "";
      // Screen readers hear the number too, as in "Media, 1 on".
      const link = element.closest("a, button");
      if (!link) return;
      link.classList.toggle("on", n > 0);
      link.dataset.label ??= link.getAttribute("aria-label");
      const label = n ? T.countLabel(link.dataset.label, n) : link.dataset.label;
      if (link.getAttribute("aria-label") !== label) link.setAttribute("aria-label", label);
    } else {
      setText(element, n ? (element.dataset.unit ? `${n} ${element.dataset.unit}` : T.count(n)) : element.dataset.none || T.allOff);
      element.closest(".room")?.classList.toggle("on", n > 0);
    }
  }

  // The status's text joins all its parts, which may each come from somewhere else.
  function value(element) {
    element.setAttribute("aria-valuetext", quiet(element.querySelector(".status")?.textContent ?? ""));
  }

  // A scene's state is when it last ran; the one started last today shows as on.
  function scenes(row) {
    const started = all("[data-entity]", row).map((scene) => ({ scene, at: new Date(ha.state(scene.dataset.entity)) }));
    const latest = started.filter(({ at }) => at.toDateString() === new Date().toDateString()).sort((a, b) => b.at - a.at)[0];
    for (const { scene } of started) scene.classList.toggle("on", scene === latest?.scene);
  }

  // Where each band of T.bands begins, in degrees Celsius, and the color of its temperature.
  const BANDS = [-Infinity, 17, 18, 19, 19.5, 22, 23.5, 26];
  const TONES = ["cold", "cold", "cold", "cold", "mild", "mild", "warm", "hot"];

  // Line 2 of the greeting is the first entry that holds; it never judges the temperature, so that it suits any line 1.
  // Missing readings are NaN, and every comparison with NaN is false.
  const AROUND = [
    { when: (s) => s.window, say: () => T.window },
    { when: (s) => s.humidity >= 70, say: () => T.air },
    { when: (s) => s.vacuum, say: (s) => T.cleaning(s.vacuum) },
    { when: (s) => s.away, say: () => T.away },
    { when: (s) => s.humidity < 40, say: (s) => T.dry(percent(s.humidity)) },
    { when: (s) => s.humidity > 60, say: (s) => T.humid(percent(s.humidity)) },
    { when: (s) => s.outside <= 0 || s.outside >= 30, say: (s) => T.outside(degrees(s.outsideShown)) },
    { when: (s) => !isNaN(s.humidity), say: (s) => T.humidity(percent(s.humidity)) },
    { when: () => true, say: (s) => T.home(s.home) },
  ];

  const celsius = (value, unit) => (/F$/i.test(String(unit ?? "")) ? ((value - 32) * 5) / 9 : value);
  // Values are compared as they show, to a tenth of a degree and a whole percent, so that the same display always
  // makes the same sentence.
  const tenth = (value) => Math.round(value * 10) / 10 + 0;
  const average = (values) => (values.length ? values.reduce((sum, value) => sum + value, 0) / values.length : NaN);
  // Readings outside 5 to 40 °C, such as from a fridge, do not count.
  function indoor(heading) {
    const readings = listOf(heading.dataset.temperature).filter(exists)
      .map((id) => ({ value: number(ha.state(id)), unit: ha.attr(id, "unit_of_measurement") }))
      .filter(({ value }) => value !== null)
      .filter(({ value, unit }) => celsius(value, unit) >= 5 && celsius(value, unit) <= 40);
    if (!readings.length) return null;
    const mean = average(readings.map(({ value, unit }) => celsius(value, unit)));
    const fahrenheit = /F$/i.test(String(readings[0].unit ?? ""));
    const shown = tenth(fahrenheit ? mean * 1.8 + 32 : mean);
    return { shown, celsius: fahrenheit ? (shown - 32) / 1.8 : shown };
  }
  function circumstances(heading) {
    const states = (key) => listOf(heading.dataset[key]).filter(exists).map((id) => ha.state(id));
    const humidity = average(listOf(heading.dataset.humidity).filter(exists).map((id) => number(ha.state(id))).filter((value) => value !== null));
    const cleaning = listOf(heading.dataset.vacuums).find((id) => exists(id) && ha.state(id) === "cleaning");
    const people = states("people");
    const [weather] = listOf(heading.dataset.outside).filter(exists);
    const outside = weather ? number(ha.attr(weather, "temperature")) : null;
    const outsideShown = outside === null ? NaN : tenth(outside);
    return {
      window: states("windows").includes("on"),
      humidity: isNaN(humidity) ? NaN : Math.round(humidity) + 0,
      vacuum: cleaning ? String(friendly(cleaning)) : "",
      away: people.length > 0 && people.every((state) => !["home", "unknown", "unavailable"].includes(state)),
      outside: isNaN(outsideShown) ? NaN : celsius(outsideShown, ha.attr(weather, "temperature_unit")),
      outsideShown,
      home: heading.dataset.home || "",
    };
  }

  function greet() {
    for (const line of all("[data-today]")) {
      const calendar = valid(line.dataset.today) ? ha.entity(line.dataset.today) : null;
      const start = calendar && moment(calendar.attributes.start_time);
      const end = calendar && moment(calendar.attributes.end_time);
      const now = new Date();
      let event = null;
      if (calendar?.state === "on" && calendar.attributes.message && !isNaN(end)) event = T.eventUntil(calendar.attributes.message, clock.format(end));
      else if (start && calendar.attributes.message && start.toDateString() === now.toDateString() && start > now) {
        event = T.eventAt(calendar.attributes.message, clock.format(start));
      }
      setText(line, [today.format(now), event].filter(Boolean).join(" · "));
    }
    for (const heading of all("h1.climate")) {
      const warmth = indoor(heading);
      const band = warmth && BANDS.findLastIndex((from) => tenth(warmth.celsius) >= from);
      const state = circumstances(heading);
      const span = heading.querySelector(".warmth");
      setText(heading.querySelector(".word"), warmth ? `${T.bands[band]} ` : T.noReading[0]);
      setText(span, warmth ? degrees(warmth.shown) : "");
      setText(heading.querySelector(".around"), warmth ? AROUND.find((entry) => entry.when(state)).say(state) : T.noReading[1]);
      const color = warmth ? `var(--temp-${TONES[band]})` : "";
      if (span && span.style.getPropertyValue("--warmth") !== color) {
        if (color) span.style.setProperty("--warmth", color);
        else span.style.removeProperty("--warmth");
      }
      fit(heading);
    }
  }

  // Shrinks the greeting to fit its width, also with Android's larger text; the stylesheet's size is the largest.
  const fitted = new WeakMap();
  let typeface = 0;
  function fit(heading) {
    const room = heading.clientWidth;
    const lines = all(":scope > span", heading).filter((line) => !line.hidden);
    const key = `${room} ${typeface} ${lines.map((line) => line.textContent).join("|")}`;
    if (!room || fitted.get(heading) === key) return;
    fitted.set(heading, key);
    const range = document.createRange();
    const widest = () => Math.max(0, ...lines.map((line) => {
      range.selectNodeContents(line);
      return range.getBoundingClientRect().width;
    }));
    heading.style.removeProperty("font-size");
    if (widest() <= room) return;
    heading.style.fontSize = "20px";
    const needed = widest();
    if (needed > 0) heading.style.fontSize = `${Math.floor((200 * room) / needed) / 10}px`;
  }

  function cameras() {
    const slot = Math.floor(Date.now() / 10000);
    for (const image of all("img[data-camera]")) {
      if (image.closest("[data-module]")?.hidden || !valid(image.dataset.camera)) continue;
      const source = ha.attr(image.dataset.camera, "entity_picture");
      setPicture(image, source ? `${source}${source.includes("?") ? "&" : "?"}t=${slot}` : null);
    }
  }

  function faces() {
    for (const face of all("[data-person]")) {
      const id = face.dataset.person;
      if (!valid(id)) continue;
      setPicture(face.querySelector("img"), ha.attr(id, "entity_picture"));
      const state = ha.state(id);
      if (face.classList.contains("face")) face.classList.toggle("away", state !== undefined && state !== "home");
    }
    for (const people of all(".people")) {
      const names = all("[data-person]", people).map((face) => `${friendly(face.dataset.person)} ${String(word(ha.state(face.dataset.person))).toLowerCase()}`);
      const label = T.people(names.join(", "));
      if (people.getAttribute("aria-label") !== label) people.setAttribute("aria-label", label);
    }
  }

  function weather(icon) {
    const id = WEATHER[ha.state(icon.dataset.weather)] || "cloud";
    const use = icon.querySelector("use");
    if (use && use.getAttribute("href") !== `#${id}`) use.setAttribute("href", `#${id}`);
  }

  let pending = false;
  const STEPS = [
    () => all("[data-show]").filter((element) => !element.closest("[style*='--drag']")).forEach(show),
    () => all("[data-count]").forEach(count),
    () => all("[role='slider']").forEach(value),
    () => all("[data-scenes]").forEach(scenes),
    () => all("[data-weather]").forEach(weather),
    cameras,
    roomPictures,
    faces,
    greet,
    favoritesLine,
    forecast,
    todoLists,
    options,
    players,
    refreshInfo,
  ];
  function render() {
    pending = false;
    for (const step of STEPS) {
      try {
        step();
      } catch (error) {
        console.error(error);
      }
    }
  }
  const later = () => {
    if (!pending) {
      pending = true;
      requestAnimationFrame(render);
    }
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
    arrange();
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
      ha.call(how.action, how.data(share), { entity_id: drag.tile.dataset.entity }).catch(() => {});
    }
  }

  addEventListener("pointerdown", (event) => {
    const tile = event.target.closest?.("[data-drag]");
    drag = tile && DRAG[tile.dataset.drag] && valid(tile.dataset.entity) && !editing() && event.isPrimary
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

  // Favorites are kept on the phone; until the user chooses, the module's data-favorites apply.
  const KEY = "malu.favorites";
  const HOME = 6;
  const pool = document.querySelector("[data-favorites]");
  const SHEET = "favorites-edit";
  const chosen = () => {
    let list = null;
    try {
      const saved = JSON.parse(localStorage.getItem(KEY));
      if (Array.isArray(saved)) list = saved;
    } catch (error) {
      // Unreadable: the module's own choice applies.
    }
    list ??= listOf(pool.dataset.favorites);
    const known = new Set(all("[data-fav]", pool).map((tile) => tile.dataset.fav));
    return list.filter((id) => known.has(id));
  };
  function arrange() {
    if (!pool) return;
    const list = chosen();
    const limit = html.dataset.view === startView() ? HOME : Infinity;
    for (const tile of all("[data-fav]", pool)) {
      const place = list.indexOf(tile.dataset.fav);
      const hidden = place < 0 || place >= limit;
      if (tile.hidden !== hidden) tile.hidden = hidden;
      tile.style.order = place;
    }
  }
  function favoritesLine() {
    const line = document.querySelector("[data-fav-count]");
    if (!line || !pool) return;
    const list = chosen();
    const tiles = list.map((id) => pool.querySelector(`[data-fav="${CSS.escape(id)}"]`)).filter(Boolean);
    const on = tiles.filter((tile) => tile.classList.contains("on") || ACTIVE.has(tile.dataset.state)).length;
    setText(line, list.length ? `${T.favorites(list.length)} · ${on ? T.count(on) : T.allOff}` : T.noFavorites);
  }
  function choose(list) {
    localStorage.setItem(KEY, JSON.stringify(list));
    arrange();
    fill();
    later();
  }
  function fill() {
    const sheet = document.getElementById(SHEET);
    if (!sheet || !pool) return;
    const list = chosen();
    const at = (tile) => (list.includes(tile.dataset.fav) ? list.indexOf(tile.dataset.fav) : list.length);
    const tiles = all("[data-fav]", pool).sort((a, b) => at(a) - at(b));
    const rows = [];
    const label = (text) => Object.assign(document.createElement("h3"), { textContent: text });
    let rest = false;
    tiles.forEach((tile) => {
      const id = tile.dataset.fav;
      const place = list.indexOf(id);
      if (place === 0) rows.push(label(T.onStart));
      if (place === HOME) rows.push(label(T.onlyFavorites));
      if (place < 0 && !rest) {
        rest = true;
        rows.push(label(T.moreDevices));
      }
      const row = document.createElement("div");
      const tint = TINTS.find((name) => tile.classList.contains(name)) || "";
      row.className = ["tile", tint, place >= 0 && "on"].filter(Boolean).join(" ");
      row.innerHTML = `<button class="press"><span class="text"><span class="name"></span><span class="status"></span></span></button>
        <span class="keys"><button aria-label="${esc(T.moveUp)}"><svg class="icon"><use href="#up"/></svg></button>
        <button aria-label="${esc(T.moveDown)}"><svg class="icon"><use href="#down"/></svg></button></span>`;
      const press = row.querySelector(".press");
      const icon = tile.querySelector(".icon");
      if (icon) press.prepend(icon.cloneNode(true));
      // A name's text joins all its parts, which may each come from somewhere else.
      row.querySelector(".name").textContent = quiet(tile.querySelector(".name")?.textContent ?? String(friendly(id)));
      row.querySelector(".status").textContent = quiet(tile.dataset.where);
      press.setAttribute("aria-pressed", String(place >= 0));
      press.addEventListener("click", () => choose(place >= 0 ? list.filter((item) => item !== id) : [...list, id]));
      const [up, down] = row.querySelectorAll(".keys button");
      const move = (by) => {
        const next = [...list];
        next.splice(place, 1);
        next.splice(place + by, 0, id);
        choose(next);
      };
      up.disabled = place <= 0;
      down.disabled = place < 0 || place === list.length - 1;
      up.addEventListener("click", () => move(-1));
      down.addEventListener("click", () => move(1));
      row.querySelector(".keys").hidden = place < 0;
      row.toggleAttribute("data-chosen", place >= 0);
      finds.set(row, folded([row.querySelector(".name").textContent, tile.dataset.where, id].join(" ")));
      rows.push(row);
    });
    sheet.querySelector(".grid").replaceChildren(...rows);
    search();
  }

  // During a search the move arrows hide: they move within the whole list, also past rows the search hides. What a row
  // is found by stays off the page: folding drops the marks between two braces of a name, which then reads an entity.
  const finds = new WeakMap();
  const folded = (text) => String(text ?? "").normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/ß/g, "ss").toLowerCase();
  function search() {
    const sheet = document.getElementById(SHEET);
    const field = sheet?.querySelector(".search input");
    if (!field) return;
    const words = folded(field.value).split(/\s+/).filter(Boolean);
    let found = 0;
    let label = null;
    let under = 0;
    const close = () => {
      if (label) label.hidden = !under;
    };
    for (const child of sheet.querySelector(".grid").children) {
      if (child.tagName === "H3") {
        close();
        label = child;
        under = 0;
        continue;
      }
      const keys = child.querySelector(".keys");
      const resting = words.length > 0 || !child.hasAttribute("data-chosen");
      if (keys && keys.hidden !== resting) keys.hidden = resting;
      const hit = words.every((part) => (finds.get(child) || "").includes(part));
      if (child.hidden === hit) child.hidden = !hit;
      if (hit) {
        under += 1;
        found += 1;
      }
    }
    close();
    const empty = sheet.querySelector(".found");
    if (empty) empty.hidden = found > 0;
    const clear = sheet.querySelector(".search .clear");
    if (clear) clear.hidden = !field.value;
  }

  // Area pictures are kept on the phone so that they show at once the next time.
  const AREAS = "malu.rooms";
  // A smaller picture is enough for a room's card.
  const sized = (picture) => String(picture).replace(/\/original$/, "/512x512");
  // Any script on the page can write here, so only what this script itself keeps is taken back: a path on Home
  // Assistant, as an area's picture is. Anything else waits for the areas.
  const kept = (key, keep) => {
    const found = {};
    try {
      const saved = JSON.parse(localStorage.getItem(key));
      if (saved && typeof saved === "object") for (const [name, value] of Object.entries(saved)) if (keep(name, value)) found[name] = value;
    } catch (error) {
      // Unreadable: nothing is kept.
    }
    return found;
  };
  let rooms = kept(AREAS, (area, picture) => onServer(picture));
  function roomPictures() {
    for (const room of all(".room[data-area]")) setPicture(room.querySelector(".picture img"), rooms[room.dataset.area]);
  }
  let areasWait = 0;
  let areasTimer = 0;
  function areas() {
    if (!document.querySelector(".room[data-area]")) return;
    clearTimeout(areasTimer);
    ha.areas().then((list) => {
      areasWait = 0;
      const next = {};
      for (const area of list) if (area && area.area_id && area.picture) next[area.area_id] = sized(area.picture);
      rooms = next;
      localStorage.setItem(AREAS, JSON.stringify(next));
      roomPictures();
    }).catch(() => {
      // Not connected yet: try again later, waiting longer each time, at most ten minutes.
      areasWait = Math.min(areasWait ? areasWait * 3 : 5000, 600000);
      areasTimer = setTimeout(areas, areasWait);
    });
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

  // Scene colors come from the scenes' settings in Home Assistant, kept on the phone and asked again once a
  // session. Scenes without settings (YAML) keep their tone.
  const SCENES = "malu.scenes";
  // Only a gradient as sceneGradient writes it is taken back.
  const TONE = /^linear-gradient\(135deg(?:, rgb\(\d{1,3} \d{1,3} \d{1,3}\)){2,3}\)$/;
  let sceneColors = kept(SCENES, (id, tone) => valid(id) && typeof tone === "string" && TONE.test(tone));
  const asked = new Set();
  const queue = [];
  let asking = false;
  function sceneGradient(entities) {
    const colors = [];
    for (const [id, settings] of Object.entries(entities || {})) {
      if (domainOf(id) !== "light" || !settings || typeof settings !== "object") continue;
      if ((settings.state ?? "on") !== "on") continue;
      const brightness = number(settings.brightness);
      const color = mix(colorOf(settings), SAND, 0.12).map((v) => clamp(v * (brightness === null ? 1 : 0.62 + 0.38 * (brightness / 255))));
      if (!colors.some((known) => Math.hypot(...known.map((v, i) => v - color[i])) < 28)) colors.push(color);
    }
    if (!colors.length) return null;
    const sorted = colors.sort((a, b) => a.reduce((s, v) => s + v, 0) - b.reduce((s, v) => s + v, 0)).reverse();
    return gradient(sorted.slice(0, 3));
  }
  function paintScenes() {
    for (const dot of all(".scene[data-entity^='scene.'] .dot")) {
      const wanted = sceneColors[dot.closest(".scene").dataset.entity] || "";
      if (dot.style.getPropertyValue("--dot") !== wanted) {
        if (wanted) dot.style.setProperty("--dot", wanted);
        else dot.style.removeProperty("--dot");
      }
    }
  }
  function askScenes() {
    // Visible scenes first
    const dots = all(".scene[data-entity^='scene.'] .dot").sort((a, b) => Number(Boolean(a.closest("[data-module]")?.hidden)) - Number(Boolean(b.closest("[data-module]")?.hidden)));
    for (const dot of dots) {
      const id = dot.closest(".scene").dataset.entity;
      if (!valid(id) || asked.has(id) || sessionStorage.getItem(`${SCENES}.${id}`)) continue;
      asked.add(id);
      queue.push(id);
    }
    next();
  }
  function next() {
    if (asking || !queue.length) return;
    asking = true;
    const id = queue.shift();
    ha.scene(id).then((entities) => {
      const painted = entities ? sceneGradient(entities) : null;
      if (painted) sceneColors[id] = painted;
      else delete sceneColors[id];
      localStorage.setItem(SCENES, JSON.stringify(sceneColors));
      sessionStorage.setItem(`${SCENES}.${id}`, "1");
      paintScenes();
    }).catch(() => {}).finally(() => {
      asking = false;
      next();
    });
  }

  const INFO = "malu.info";
  const TINTS = ["lamp", "media", "air", "heat", "life"];
  const TINT_OF = {
    light: "lamp", scene: "lamp", media_player: "media", camera: "media", calendar: "media", climate: "heat", fan: "air",
    humidifier: "air", weather: "air", sensor: "air", binary_sensor: "air", vacuum: "life", person: "life", cover: "life",
    lock: "life", switch: "life", input_boolean: "life", script: "life", automation: "life", todo: "life",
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
      // No hashchange within the info view, so the new content fades in here.
      renderInfo();
      scrollTo({ top: 0, behavior: "instant" });
      fadeIn(document.querySelector(".info")?.closest("[data-module]"));
    } else {
      location.hash = "info";
    }
  }

  // Back returns to the previous more-info view, else to the view it came from at the same scroll position.
  let returning = null;
  function leaveInfo() {
    const state = readInfo();
    if (state?.stack?.length) {
      const stack = [...state.stack];
      const previous = stack.pop();
      writeInfo({ ...previous, from: state.from, scroll: state.scroll, stack });
      renderInfo();
      scrollTo({ top: 0, behavior: "instant" });
      fadeIn(document.querySelector(".info")?.closest("[data-module]"));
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

  document.addEventListener("click", (event) => {
    const source = event.target.closest?.("[data-info]");
    if (!source || editing() || event.defaultPrevented) return;
    event.preventDefault();
    openInfo(source.closest(".tile, .scene") || source);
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

  // A card for each player in data-players that plays or is paused; a tap opens the view in data-open.
  const PLAYING = new Set(["playing", "paused"]);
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
      + `<span class="cover">${svg(tv ? "tv" : "music")}<img alt=""></span>`
      + `<span class="text"><span class="name"></span><span class="status"></span></span></a>`
      + (supports(entity, 1) || supports(entity, 16384)
        ? `<button class="main" data-entity="${esc(id)}" data-action="media_player.media_play_pause" aria-label="${esc(T.playPause)}">${svg("play", "when-paused")}${svg("pause", "when-playing")}</button>` : "")
      + (supports(entity, 32) ? `<button class="skip" data-entity="${esc(id)}" data-action="media_player.media_next_track" aria-label="${esc(T.next)}">${svg("next")}</button>` : "")
      + `<span class="bar" data-playback="${esc(id)}" hidden><span></span></span>`;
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
    card.classList.toggle("active", entity.state === "playing");
  }

  function players() {
    const aside = document.querySelector(".mini[data-players]");
    const track = aside?.querySelector(".mini-track");
    const dots = aside?.querySelector(".mini-dots");
    if (!track || !dots) return;
    const list = listOf(aside.dataset.players).filter((id) => exists(id) && PLAYING.has(ha.state(id)));
    const keys = list.join(" ");
    if (track.dataset.keys !== keys) {
      track.dataset.keys = keys;
      track.replaceChildren(...list.map((id) => miniCard(id, aside.dataset.open || "#")));
      dots.replaceChildren(...list.map(() => document.createElement("span")));
      track.scrollLeft = 0;
    }
    list.forEach((id, index) => fillMini(track.children[index], id));
    if (aside.hidden !== !list.length) aside.hidden = !list.length;
    dots.hidden = list.length < 2;
    html.classList.toggle("mini-on", list.length > 0);
    html.classList.toggle("mini-two", list.length > 1);
    markDot();
  }
  function markDot() {
    const track = document.querySelector(".mini-track");
    if (!track || !track.children.length) return;
    const card = track.firstElementChild.getBoundingClientRect().width + (parseFloat(getComputedStyle(track).columnGap) || 0);
    const index = card ? Math.round(track.scrollLeft / card) : 0;
    all(".mini-dots span").forEach((dot, i) => dot.classList.toggle("on", i === index));
  }
  document.querySelector(".mini-track")?.addEventListener("scroll", markDot, { passive: true });

  // The stylesheet fades in newly shown modules; those that show in both views but move are faded here. Their places
  // are noted in the Navigation API's navigate event, which comes before the change.
  const FADE = { duration: 300, easing: "cubic-bezier(.4, 0, .2, 1)" };
  function fadeIn(module) {
    if (module && !editing()) module.animate({ opacity: [0, 1] }, FADE);
  }
  const inView = () => all("[data-malu-root] > [data-module]:not([hidden])").filter((module) => module.querySelector(":scope > [data-view]"));
  // For the module with the top-left button, the button's place counts: it stays put, also after scrolling.
  const onScreen = (module) => Math.round((module.querySelector(":scope > .top > .round:first-child") || module).getBoundingClientRect().top);
  let places = null;
  window.navigation?.addEventListener("navigate", () => {
    places = new Map(inView().map((module) => [module, onScreen(module)]));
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

  ha.on("*", later);
  setInterval(later, 30000);
  setInterval(cameras, 10000);
  addEventListener("resize", () => {
    keyboard();
    later();
  });
  document.fonts?.addEventListener("loadingdone", () => {
    typeface += 1;
    later();
  });
  // Back in the app or online again: failed pictures and areas are tried again at once.
  const again = () => {
    if (document.visibilityState !== "visible") return;
    failed.clear();
    if (areasWait) areas();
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
    askScenes();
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
  if (pool) {
    arrange();
    const sheet = document.getElementById(SHEET);
    const field = sheet?.querySelector(".search input");
    sheet?.addEventListener("toggle", (event) => {
      if (event.newState !== "open") return;
      if (field) field.value = "";
      fill();
    });
    field?.addEventListener("input", search);
    field?.addEventListener("keydown", (event) => {
      if (event.key === "Enter") field.blur();
    });
    sheet?.querySelector(".search .clear")?.addEventListener("click", () => {
      field.value = "";
      search();
      field.focus();
    });
  }
  roomPictures();
  areas();
  paintScenes();
  askScenes();
  keyboard();
  render();
})();
