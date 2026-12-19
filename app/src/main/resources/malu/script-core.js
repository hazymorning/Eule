// Malu script: core.
(() => {
  const html = document.documentElement;
  const all = (selector, root = document) => [...root.querySelectorAll(selector)];
  const editing = () => html.classList.contains("malu-editing");
  const ENTITY = /^(?!.+__)(?!_)[\da-z_]+(?<!_)\.(?!_)[\da-z_]+(?<!_)$/;
  const valid = (id) => typeof id === "string" && ENTITY.test(id);
  const exists = (id) => valid(id) && ha.state(id) !== undefined;
  const domainOf = (id) => String(id).split(".")[0];
  const friendly = (id) => (valid(id) && ha.attr(id, "friendly_name")) || id;
  const listOf = (text) => String(text ?? "").split(/\s+/).filter(valid);
  const setText = (element, text) => {
    if (element && element.textContent !== text) element.textContent = text;
  };
  const esc = (text) => String(text ?? "").replace(/\0/g, "\ufffd").replace(/[&<>"']/g, (char) => `&#${char.charCodeAt(0)};`);
  const svg = (name, extra = "") => `<svg class="icon${extra ? ` ${extra}` : ""}"><use href="#${esc(name)}"/></svg>`;
  const lessMotion = matchMedia("(prefers-reduced-motion: reduce)");
  const still = () => editing() || lessMotion.matches;
  const FADE = { duration: 300, easing: "cubic-bezier(.4, 0, .2, 1)" };
  const readJSON = (storage, key, check) => {
    try {
      const value = JSON.parse(storage.getItem(key));
      return check(value) ? value : null;
    } catch {
      return null;
    }
  };
  // With gesture navigation a finger put down at a side edge means back: no gesture starts there.
  const atEdge = (event) => {
    const style = getComputedStyle(html);
    const edge = (side) => parseFloat(style.getPropertyValue(`--malu-edge-${side}`)) || 0;
    return event.clientX < edge("left") || event.clientX > innerWidth - edge("right");
  };

  // A failed read waits 30 seconds, then 5 and 15 minutes; the first full pass after its wait tries it again.
  const WAITS = [3e4, 3e5, 9e5];
  const failures = new Map();
  const failed = (key) => {
    const tries = (failures.get(key)?.tries ?? 0) + 1;
    failures.set(key, { tries, until: Date.now() + WAITS[Math.min(tries, WAITS.length) - 1] });
  };
  const waiting = (key) => failures.get(key)?.until > Date.now();
  const recovered = (key) => failures.delete(key);

  // Home Assistant's own pictures load from its server; any other picture on the web comes through the app.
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
  const onServer = (picture) => typeof picture === "string" && /^\/(?![/\\]|_malu\/)[^\s"'\\{}%?]*(\?[^\s"'\\{}]*)?$/.test(picture)
    && throughApp(picture) === picture;
  const pictureSource = (picture) => {
    const source = picture ? throughApp(String(picture)) : null;
    return source && !waiting(source) ? source : null;
  };
  const setPicture = (image, picture) => {
    if (!image) return;
    const source = pictureSource(picture);
    if (source) {
      if (image.getAttribute("src") !== source) image.src = source;
    } else if (image.hasAttribute("src")) {
      image.removeAttribute("src");
    }
  };
  // Covers load only from Home Assistant, never from an address a player names itself. A picture one of STAND_INS matches,
  // such as a logo an integration sends where a title has no cover, counts as none, and so does one that has shown in a
  // single flat colour, such as the black frame a TV sends for an app; its icon shows in its place.
  const STAND_INS = [];
  const flats = new Set();
  const untokened = (picture) => String(picture).replace(/([?&])token=[^&#]*&?/, "$1");
  const cover = (a) => [a.entity_picture_local, a.entity_picture]
    .find((picture) => onServer(picture) && !flats.has(untokened(picture)) && !STAND_INS.some((stand) => stand.test(picture)));
  // A picture drawn eight by eight, or null where the page may not read it.
  let sampler = null;
  const samples = (image) => {
    sampler ??= Object.assign(document.createElement("canvas"), { width: 8, height: 8 }).getContext("2d", { willReadFrequently: true });
    try {
      sampler.clearRect(0, 0, 8, 8);
      sampler.drawImage(image, 0, 0, 8, 8);
      return sampler.getImageData(0, 0, 8, 8).data;
    } catch {
      return null;
    }
  };
  const flat = (data) => [0, 1, 2, 3].every((channel) => {
    let low = 255;
    let high = 0;
    for (let i = channel; i < data.length; i += 4) {
      low = Math.min(low, data[i]);
      high = Math.max(high, data[i]);
    }
    return high - low <= 4;
  });
  document.addEventListener("load", (event) => {
    const image = event.target;
    if (!(image instanceof HTMLImageElement) || !image.closest(".cover, .thumb, .art")) return;
    const data = samples(image);
    if (!data || !flat(data)) return;
    flats.add(untokened(image.getAttribute("src")));
    image.removeAttribute("src");
    redraw();
  }, true);

  document.addEventListener("error", (event) => {
    const image = event.target;
    if (!(image instanceof HTMLImageElement) || !image.hasAttribute("src")) return;
    failed(image.getAttribute("src"));
    image.removeAttribute("src");
  }, true);

  // Texts in German or English; numbers and dates in the page's own locale, such as en-GB.
  const LANG = /^de(-|$)/i.test(html.lang) ? "de" : "en";
  const LOCALE = html.lang && html.lang.toLowerCase().startsWith(LANG) ? html.lang : LANG;

  const TEXTS = {
    de: {
      words: {
        on: "An", off: "Aus", playing: "Läuft", paused: "Pausiert", idle: "Bereit", standby: "Bereit", buffering: "Lädt",
        heat: "Heizen", cool: "Kühlen", heat_cool: "Heizen und Kühlen", dry: "Entfeuchten", fan_only: "Lüften",
        heating: "Heizt", preheating: "Heizt vor", cooling: "Kühlt", drying: "Entfeuchtet", fan: "Lüftet", defrosting: "Taut ab",
        auto: "Automatik", docked: "Angedockt", cleaning: "Saugt", returning: "Fährt zurück", open: "Offen",
        closed: "Geschlossen", opening: "Öffnet", closing: "Schließt", locked: "Verriegelt", unlocked: "Entriegelt",
        locking: "Verriegelt gerade", unlocking: "Entriegelt gerade", jammed: "Klemmt", error: "Fehler", home: "Zuhause",
        not_home: "Unterwegs", active: "Läuft", unavailable: "Nicht erreichbar", unknown: "Unbekannt", sunny: "Sonnig",
        "clear-night": "Klar", partlycloudy: "Teils bewölkt", cloudy: "Bewölkt", rainy: "Regen", pouring: "Starkregen",
        snowy: "Schnee", "snowy-rainy": "Schneeregen", fog: "Nebel", hail: "Hagel", lightning: "Gewitter",
        "lightning-rainy": "Gewitter", windy: "Windig", "windy-variant": "Windig", exceptional: "Ungewöhnlich",
        inactive: "Aus", ready: "Bereit", delayedstart: "Startet später", run: "Läuft", pause: "Pausiert",
        actionrequired: "Bitte nachsehen", finished: "Fertig", aborting: "Bricht ab", charging: "Lädt",
        backed_up: "Gesichert", pending: "Ausstehend", backing_up: "Sichert",
      },
      presets: {
        none: "Keins", eco: "Eco", away: "Abwesend", boost: "Boost", comfort: "Komfort", home: "Zuhause", sleep: "Schlafen",
        activity: "Aktiv", manual: "Manuell", schedule: "Zeitplan", normal: "Normal", natural: "Natürlich", smart: "Smart",
        breeze: "Brise", quiet: "Leise", silent: "Still", balanced: "Ausgewogen", standard: "Standard", strong: "Stark",
        max_plus: "Max+", gentle: "Sanft", custom: "Eigene",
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
      last: (when) => `Zuletzt ${when}`, never: "Noch nie", since: (stamp) => `Seit ${stamp}`, target: (degrees) => `Ziel ${degrees}`,
      detected: "Erkannt", clear: "Frei", problem: "Problem", ok: "OK", connected: "Verbunden", disconnected: "Getrennt",
      noEvents: "Keine Termine", muted: "Stumm",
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
      inside: "Innen", goal: "Ziel", targetOf: (name) => `Zieltemperatur ${name}`, degreesSaid: (value) => `${value} Grad`,
      brightness: "Helligkeit", brightnessOf: (name) => `Helligkeit ${name}`, darker: "Dunkler", brighter: "Heller",
      whiteOf: (name) => `Weißton ${name}`, colorOf: (name) => `Farbe ${name}`, percentSaid: (value) => `${value} Prozent`,
      roomTemperature: "Temperatur im Raum", roomHumidity: "Luftfeuchte im Raum",
      heatingTimes: "Heizzeiten", heatedWord: "geheizt", neverHeated: "Nicht geheizt",
      volume: "Lautstärke", volumeOf: (name) => `Lautstärke ${name}`, quieter: "Leiser", louder: "Lauter", source: "Quelle",
      power: "Ein und aus", previous: "Vorheriger Titel", playPause: "Wiedergabe oder Pause", next: "Nächster Titel",
      openMedia: "Medien öffnen", time: "Zeitpunkt", state: "Zustand",
      classes: {
        temperature: "Temperatur", humidity: "Luftfeuchte", power: "Leistung", energy: "Energie", battery: "Akku",
        illuminance: "Helligkeit", pressure: "Luftdruck", carbon_dioxide: "CO₂", pm25: "Feinstaub", voltage: "Spannung",
        current: "Stromstärke", moisture: "Feuchte", speed: "Geschwindigkeit",
      },
      apps: {
        home: "Startbildschirm", screensaver: "Bildschirmschoner", settings: "Einstellungen", setup: "Einrichtung",
        installer: "App-Installation", permissions: "Berechtigungen", keyboard: "Tastatur", speech: "Sprachausgabe",
        remote: "Fernbedienung", notifications: "Benachrichtigungen", calendar: "Kalender", services: "Google-Dienste", system: "System",
      },
      openWord: "offen", alwaysClosed: "Die ganze Zeit geschlossen", detectedWord: "erkannt", neverDetected: "Nichts erkannt",
      onWord: "an", alwaysOff: "Die ganze Zeit aus",
      clean: "Saugen", pause: "Pause", dock: "Zur Station", outWord: "unterwegs", neverOut: "Nicht unterwegs gewesen",
      resume: "Weitersaugen", station: "Station", battery: "Akku", batteryFull: "Akku voll", charging: "lädt",
      progress: "Fortschritt", suction: "Saugkraft", map: "Karte", mapOf: (name) => `Karte von ${name}`,
      atHome: "Zu Hause", homeWord: "zu Hause", neverHome: "Nicht zu Hause gewesen",
      turnOn: "Einschalten", turnOff: "Ausschalten", sceneLamps: "Lampen in dieser Szene",
      nextDays: "Die nächsten Tage", now: "Jetzt", wind: "Wind", clouds: "Bewölkung",
      nextWeeks: "Die nächsten zwei Wochen", event: "Termin", allDay: "ganztägig",
      less: "Weniger", more: "Mehr", reset: "Zurücksetzen", start: "Starten", cancel: "Abbrechen", choice: "Auswahl",
      nextChange: "Nächster Wechsel: ",
      open: "Öffnen", stop: "Stopp", close: "Schließen", position: "Position", lock: "Verriegeln", unlock: "Entriegeln",
      unlockedWord: "entriegelt", alwaysLocked: "Die ganze Zeit verriegelt",
      missing: "Home Assistant meldet dieses Gerät gerade nicht. Sobald es wieder da ist, steht hier alles dazu.",
      lastHours: (n) => `Letzte ${n} Std.`, noHistory: "Noch kein Verlauf", steady: (value) => `Gleichbleibend ${value}`,
      range: (low, high) => `${low} bis ${high}`, joined: (first, second) => `${first} ${second}`,
      changedSince: (word, stamp) => `${word} seit ${stamp}`,
      spanFrom: (day, start, end) => `${day ? `${day} ` : ""}von ${start} bis ${end}`, spanUntil: (end) => `bis ${end}`,
      spanSince: (start, again) => `${again ? "wieder " : ""}seit ${start}`,
      unchanged: "In den letzten 24 Stunden unverändert", noPast: "Verlauf nicht verfügbar",
      rainChance: "Regenwahrscheinlichkeit", openItems: (n) => `${n} offen`, allDone: "Alles erledigt",
      moreItems: (n) => (n === 1 ? "1 weiterer" : `${n} weitere`),
      addItem: "Hinzufügen", finished: "Erledigt", removeItem: "Löschen",
    },
    en: {
      words: {
        on: "On", off: "Off", playing: "Playing", paused: "Paused", idle: "Idle", standby: "Standby", buffering: "Buffering",
        heat: "Heat", cool: "Cool", heat_cool: "Heat and cool", dry: "Dry", fan_only: "Fan", auto: "Auto", docked: "Docked",
        heating: "Heating", preheating: "Preheating", cooling: "Cooling", drying: "Drying", fan: "Fan", defrosting: "Defrosting",
        cleaning: "Cleaning", returning: "Returning", open: "Open", closed: "Closed", opening: "Opening", closing: "Closing",
        locked: "Locked", unlocked: "Unlocked", locking: "Locking", unlocking: "Unlocking", jammed: "Jammed", error: "Error",
        home: "Home", not_home: "Away", active: "Running", unavailable: "Unavailable", unknown: "Unknown", sunny: "Sunny",
        "clear-night": "Clear", partlycloudy: "Partly cloudy", cloudy: "Cloudy", rainy: "Rain", pouring: "Heavy rain",
        snowy: "Snow", "snowy-rainy": "Sleet", fog: "Fog", hail: "Hail", lightning: "Thunderstorm",
        "lightning-rainy": "Thunderstorm", windy: "Windy", "windy-variant": "Windy", exceptional: "Unusual",
        inactive: "Off", ready: "Ready", delayedstart: "Delayed start", run: "Running", pause: "Paused",
        actionrequired: "Action required", finished: "Finished", aborting: "Aborting", charging: "Charging",
        backed_up: "Backed up", pending: "Pending", backing_up: "Backing up",
      },
      presets: {
        none: "None", eco: "Eco", away: "Away", boost: "Boost", comfort: "Comfort", home: "Home", sleep: "Sleep",
        activity: "Activity", manual: "Manual", schedule: "Schedule", normal: "Normal", natural: "Natural", smart: "Smart",
        breeze: "Breeze", quiet: "Quiet", silent: "Silent", balanced: "Balanced", standard: "Standard", strong: "Strong",
        max_plus: "Max+", gentle: "Gentle", custom: "Custom",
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
      last: (when) => `Last ${when}`, never: "Never", since: (stamp) => `Since ${stamp}`, target: (degrees) => `Target ${degrees}`,
      detected: "Detected", clear: "Clear", problem: "Problem", ok: "OK", connected: "Connected", disconnected: "Disconnected",
      noEvents: "No events", muted: "Muted",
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
      inside: "Inside", goal: "Target", targetOf: (name) => `Target temperature ${name}`, degreesSaid: (value) => `${value} degrees`,
      brightness: "Brightness", brightnessOf: (name) => `Brightness ${name}`, darker: "Darker", brighter: "Brighter",
      whiteOf: (name) => `White ${name}`, colorOf: (name) => `Color ${name}`, percentSaid: (value) => `${value} percent`,
      roomTemperature: "Room temperature", roomHumidity: "Room humidity",
      heatingTimes: "Heating times", heatedWord: "heating", neverHeated: "No heating",
      volume: "Volume", volumeOf: (name) => `Volume of ${name}`, quieter: "Quieter", louder: "Louder", source: "Source",
      power: "On and off", previous: "Previous", playPause: "Play or pause", next: "Next", openMedia: "Open media",
      time: "Time", state: "State",
      classes: {
        temperature: "Temperature", humidity: "Humidity", power: "Power", energy: "Energy", battery: "Battery",
        illuminance: "Illuminance", pressure: "Pressure", carbon_dioxide: "CO₂", pm25: "Particulates", voltage: "Voltage",
        current: "Current", moisture: "Moisture", speed: "Speed",
      },
      apps: {
        home: "Home screen", screensaver: "Screensaver", settings: "Settings", setup: "Setup", installer: "App installer",
        permissions: "Permissions", keyboard: "Keyboard", speech: "Text-to-speech", remote: "Remote", notifications: "Notifications",
        calendar: "Calendar", services: "Google services", system: "System",
      },
      openWord: "open", alwaysClosed: "Closed all the time", detectedWord: "detected", neverDetected: "Nothing detected",
      onWord: "on", alwaysOff: "Off all the time",
      clean: "Clean", pause: "Pause", dock: "Dock", outWord: "out", neverOut: "Never out",
      resume: "Resume", station: "Station", battery: "Battery", batteryFull: "Battery full", charging: "charging",
      progress: "Progress", suction: "Suction", map: "Map", mapOf: (name) => `Map of ${name}`,
      atHome: "At home", homeWord: "at home", neverHome: "Away all the time",
      turnOn: "Turn on", turnOff: "Turn off", sceneLamps: "Lights in this scene",
      nextDays: "Next few days", now: "Now", wind: "Wind", clouds: "Cloud cover",
      nextWeeks: "Next two weeks", event: "Event", allDay: "all day",
      less: "Less", more: "More", reset: "Reset", start: "Start", cancel: "Cancel", choice: "Choice",
      nextChange: "Next change: ",
      open: "Open", stop: "Stop", close: "Close", position: "Position", lock: "Lock", unlock: "Unlock",
      unlockedWord: "unlocked", alwaysLocked: "Locked all the time",
      missing: "Home Assistant does not report this device right now. Once it is back, everything about it shows here.",
      lastHours: (n) => `Last ${n} h`, noHistory: "No history yet", steady: (value) => `Steady at ${value}`,
      range: (low, high) => `${low} to ${high}`, joined: (first, second) => `${first} ${second}`,
      changedSince: (word, stamp) => `${word} since ${stamp}`,
      spanFrom: (day, start, end) => `from ${start} to ${end}${day ? ` ${day}` : ""}`, spanUntil: (end) => `until ${end}`,
      spanSince: (start, again) => `${again ? "again " : ""}since ${start}`,
      unchanged: "Unchanged in the last 24 hours", noPast: "History not available",
      rainChance: "Chance of rain", openItems: (n) => `${n} open`, allDone: "All done", moreItems: (n) => `${n} more`,
      addItem: "Add item", finished: "Completed", removeItem: "Delete",
    },
  };
  const T = TEXTS[LANG];

  const decimal = new Intl.NumberFormat(LOCALE, { maximumFractionDigits: 1 });
  const whole = new Intl.NumberFormat(LOCALE, { maximumFractionDigits: 0 });
  const today = new Intl.DateTimeFormat(LOCALE, { weekday: "long", day: "numeric", month: "long" });
  const day = new Intl.DateTimeFormat(LOCALE, { weekday: "short" });
  const date = new Intl.DateTimeFormat(LOCALE, { weekday: "short", day: "numeric", month: "short" });
  const clock = new Intl.DateTimeFormat(LOCALE, { hour: "2-digit", minute: "2-digit" });
  const listed = new Intl.ListFormat(LOCALE, { type: "conjunction" });
  const capital = (text) => String(text).charAt(0).toUpperCase() + String(text).slice(1);
  const mean = (values) => (values.length ? values.reduce((sum, value) => sum + value, 0) / values.length : NaN);

  // Android reports an app by its package, such as com.netflix.ninja: APPS names it, keyed in lower case, and a process
  // after a colon counts as the app. Else the last word of the package that says something names it.
  const APPS = {
    "de.exaring.waipu": "Waipu TV", "de.swr.avp.ard.tv": "ARD Mediathek", "com.zdf.android.mediathek": "ZDF Mediathek",
    "tv.arte.plus7": "ARTE", "de.rtli.tvnow": "RTL+", "de.prosiebensat1digital.seventv": "Joyn", "tv.pluto.android": "Pluto TV",
    "com.netflix.ninja": "Netflix", "com.netflix.mediaclient": "Netflix", "com.netflix.tokenmanager": "Netflix",
    "com.amazon.amazonvideo.livingroom": "Prime Video", "com.amazon.avod.thirdpartyclient": "Prime Video",
    "com.disney.disneyplus": "Disney+", "de.sky.online": "WOW", "de.sky.bw": "Sky Go", "com.cbs.ca": "Paramount+",
    "com.cbs.ott": "Paramount+", "com.wbd.stream": "Max", "com.apple.atve.androidtv.appletv": "Apple TV", "com.dazn": "DAZN",
    "com.crunchyroll.crunchyroid": "Crunchyroll", "com.google.android.videos": "Google TV",
    "com.google.android.youtube": "YouTube", "com.google.android.youtube.tv": "YouTube",
    "com.google.android.youtube.tv.recommendations": "YouTube", "com.google.android.youtube.tvkids": "YouTube Kids",
    "com.google.android.youtube.tvmusic": "YouTube Music", "com.liskovsoft.smarttubetv": "YouTube",
    "com.liskovsoft.smarttubetv.beta": "YouTube", "com.spotify.music": "Spotify", "com.apple.android.music": "Apple Music",
    "com.amazon.mp3": "Amazon Music", "com.plexapp.android": "Plex", "tv.emby.embyatv": "Emby", "org.videolan.vlc": "VLC",
    "com.stremio.one": "Stremio", "com.valvesoftware.steamlink": "Steam Link", "com.limelight": "Moonlight",
    "com.google.android.apps.mediashell": "Google Cast", "com.android.vending": "Play Store",
    "com.google.android.katniss": "Google Assistant", "com.dolby.android.audio.service": "Dolby Audio",
  };
  // Google TV's own parts and services go by what they are.
  for (const [part, packages] of Object.entries({
    home: ["google tv launcher", "com.google.android.apps.tv.launcherx", "com.google.android.tvlauncher", "com.google.android.leanbacklauncher"],
    screensaver: ["com.google.android.apps.tv.dreamx"],
    settings: ["com.android.tv.settings"],
    setup: ["com.google.android.tungsten.setupwraith", "com.google.android.partnersetup"],
    installer: ["com.google.android.packageinstaller"],
    permissions: ["com.google.android.permissioncontroller"],
    keyboard: ["com.google.android.inputmethod.latin"],
    speech: ["com.google.android.tts"],
    remote: ["com.google.android.tv.remote.service", "com.google.android.tv.remotecontrol.logging", "com.google.android.tv.dfuservice"],
    notifications: ["de.cyberdream.androidtv.notifications.google"],
    calendar: ["com.google.android.syncadapters.calendar", "com.android.providers.calendar"],
    services: ["com.google.android.gms", "com.google.process.gapps", "com.google.process.gservices", "com.google.android.adservices.api",
      "com.google.android.configupdater", "com.google.android.rkpdapp"],
    system: ["com.android.systemui", "com.android.providers.tv", "com.google.android.audioproxy", "com.google.android.ext.services",
      "com.google.android.devicelockcontroller", "com.google.android.providers.media.module", "com.google.android.tv.axel",
      "com.mediatek.nfxservice", "android.process.media", "android.process.acore"],
  })) packages.forEach((name) => { APPS[name] = T.apps[part]; });
  const VAGUE = new Set(["com", "de", "org", "net", "io", "tv", "app", "apps", "android", "androidtv", "mobile", "client",
    "player", "ott", "service", "services", "google", "beta", "release", "prod", "main"]);
  const PACKAGE = /^[a-z][a-z0-9_]*(\.[a-z0-9_]+)+$/i;
  function appName(reported) {
    const text = String(reported ?? "").trim();
    const key = text.toLowerCase();
    const app = key.split(":")[0];
    const named = (Object.hasOwn(APPS, key) && APPS[key]) || (Object.hasOwn(APPS, app) && APPS[app]);
    if (named || !PACKAGE.test(app)) return named || text;
    const last = app.split(".").reverse().find((part) => !VAGUE.has(part) && /[a-z]/.test(part));
    return last ? capital(last) : text;
  }

  const WEATHER = {
    sunny: "sun", "clear-night": "moon", partlycloudy: "partly", cloudy: "cloud", rainy: "rain", pouring: "rain",
    snowy: "snow", "snowy-rainy": "snow", fog: "fog", hail: "snow", lightning: "storm", "lightning-rainy": "storm",
    windy: "wind", "windy-variant": "wind", exceptional: "warning",
  };
  const OPENINGS = new Set(["door", "window", "opening", "garage_door"]);
  const DETECTIONS = new Set(["motion", "occupancy", "presence", "smoke", "gas", "carbon_monoxide", "sound", "vibration", "tamper"]);
  const CONNECTIONS = new Set(["connectivity", "plug"]);

  const number = (value) => (value === null || value === undefined || value === "" || isNaN(value) ? null : Number(value));
  const temp = (value) => (number(value) === null ? "–" : `${decimal.format(value)}°`);
  const percent = (value) => (number(value) === null ? "–" : `${whole.format(value)} %`);
  const word = (value) => T.words[value] ?? T.words[String(value).toLowerCase()] ?? value ?? "–";
  const named = (value) => T.presets[value] ?? T.words[value] ?? (value ? capital(value) : "–");
  const degrees = (value) => temp(value).replace("-", "−");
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
    const text = at.toDateString();
    if (text === new Date().toDateString()) return T.today;
    return text === new Date(Date.now() + 864e5).toDateString() ? T.tomorrow : format.format(at);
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
    if (time.toDateString() === new Date().toDateString()) return clock.format(time);
    if (time.toDateString() === new Date(Date.now() - 864e5).toDateString()) return `${T.yesterday} ${clock.format(time)}`;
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
    if (DETECTIONS.has(kind)) return [T.detected, T.clear];
    if (CONNECTIONS.has(kind)) return [T.connected, T.disconnected];
    if (kind === "problem") return [T.problem, T.ok];
    return [word("on"), word("off")];
  };
  const PLAYING = new Set(["playing", "paused"]);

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
      const doing = ["heating", "cooling"].includes(a.hvac_action) ? ` · ${word(a.hvac_action)}` : "";
      return `${now} · ${T.target(temp(a.temperature))}${doing}`;
    },
    heating: (entity) => {
      const a = entity.attributes;
      if (entity.state === "off") return `${temp(a.current_temperature)} · ${word("off")}`;
      return number(a.temperature) === null ? `${temp(a.current_temperature)} · ${word(entity.state)}` : `${temp(a.current_temperature)} → ${temp(a.temperature)}`;
    },
    // A speaker shows its Music Assistant twin while the twin plays from its queue.
    media: (entity) => {
      const shown = ha.entity(controlOf(entity.entity_id)) ?? entity;
      const { media_title: title, media_artist: artist, app_name: app, source } = shown.attributes;
      if (PLAYING.has(shown.state) && title) return [title, artist].filter(Boolean).join(" · ");
      if (["playing", "on"].includes(shown.state) && (app || source)) return `${word(shown.state)} · ${appName(app || source)}`;
      return word(shown.state);
    },
    volume: (entity) => {
      if (entity.attributes.is_volume_muted === true) return T.muted;
      return number(entity.attributes.volume_level) === null ? word(entity.state) : percent(entity.attributes.volume_level * 100);
    },
    // A robot away from its dock shows what its ring shows, from the sensors its card lists in data-info.
    vacuum: (entity, value, element) => {
      const { value: share } = vacuumReading(entity.entity_id, listOf(element.closest("[data-info]")?.dataset.info));
      return entity.state === "docked" || share === null ? word(entity.state) : `${word(entity.state)} · ${percent(share)}`;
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
  const SIMPLE = new Set(["opening", "binary", "light", "fan"]);
  const spoken = (format, state, attributes) => (SIMPLE.has(format) ? FORMATS[format]({ state, attributes: attributes || {} }) : word(state));

  // Entities joined by commas show as one number: their mean, or with low or high after the format their lowest or
  // highest. One without a number does not count; with none, the first shows its state.
  const COMBINE = {
    mean,
    low: (values) => Math.min(...values),
    high: (values) => Math.max(...values),
  };
  const sourcesOf = (element) => element.dataset.show.split(" ")[0].split(":")[0].split(",");
  function show(element) {
    const [source, format = "state", how = "mean"] = element.dataset.show.split(" ");
    const [list, attribute] = source.split(":");
    const ids = list.split(",");
    if (!ids.every(valid)) return;
    const valueOf = (entity) => (attribute ? entity.attributes[attribute] : entity.state);
    const entities = ids.map((id) => ha.entity(id)).filter(Boolean);
    const read = ids.length > 1 ? entities.filter((entity) => number(valueOf(entity)) !== null) : [];
    const entity = read[0] ?? entities[0];
    if (!entity) return;
    const combine = Object.hasOwn(COMBINE, how) ? COMBINE[how] : COMBINE.mean;
    const value = read.length ? combine(read.map((each) => Number(valueOf(each)))) : valueOf(entity);
    setText(element, String((FORMATS[format] || FORMATS.state)(entity, value, element)));
  }

  // Groups count by their members, each device once; an entity followed by >n counts while its number is above n.
  function counted(list, seen) {
    let total = 0;
    const visit = (id, above) => {
      if (seen.has(id) || !valid(id)) return;
      seen.add(id);
      const members = ha.attr(id, "entity_id");
      if (Array.isArray(members) && members.length) return members.forEach((member) => visit(member, above));
      const state = ha.state(id);
      if (above === undefined ? ha.active(state) : number(state) !== null && Number(state) > Number(above)) total++;
    };
    for (const item of String(list ?? "").split(/\s+/)) {
      const [, id, above] = item.match(/^([^>]+)(?:>(-?\d+(?:\.\d+)?))?$/) || [];
      visit(id, above);
    }
    return total;
  }

  // A menu key without a label of its own is named by what it holds, its count included.
  const labelOf = (key) => (key.dataset.label ??= key.getAttribute("aria-label") ?? "");
  const labels = () => all(".menu-bar :is(a, button)").forEach(labelOf);

  function count(element, seen) {
    const n = counted(element.dataset.count, seen);
    if (element.classList.contains("badge")) {
      element.textContent = n ? String(n) : "";
      const link = element.closest("a, button");
      if (!link) return;
      const name = labelOf(link);
      const label = n ? T.countLabel(name, n) : name;
      if (name && link.getAttribute("aria-label") !== label) link.setAttribute("aria-label", label);
    } else if (element.hasAttribute("data-mark")) {
      element.classList.toggle("on", n > 0);
    } else {
      setText(element, n ? (element.dataset.unit ? `${n} ${element.dataset.unit}` : T.count(n)) : element.dataset.none || T.allOff);
      element.closest(".room")?.classList.toggle("on", n > 0);
    }
  }

  // A pass gets the entities changed since the last one, or null for all; CLOCK among them means time went on.
  const PHASES = new Map(["values", "views", "info", "last"].map((phase) => [phase, []]));
  const CLOCK = "clock";
  let changed = null;
  let pending = false;
  let started = false;
  const attempt = (act) => {
    try {
      act();
    } catch (error) {
      reportError(error);
    }
  };
  function render() {
    pending = false;
    started = true;
    const only = changed;
    changed = new Set();
    for (const steps of PHASES.values()) for (const draw of steps) attempt(() => draw(only));
  }
  const schedule = () => {
    if (pending) return;
    pending = true;
    requestAnimationFrame(() => pending && render());
  };
  const redraw = () => {
    changed = null;
    schedule();
  };
  const mark = (id) => {
    changed?.add(id);
    schedule();
  };
  function step(draw, phase) {
    const steps = PHASES.get(phase);
    if (!steps) throw new TypeError(`Not a phase: ${phase}`);
    steps.push(draw);
    if (started) attempt(() => draw(null));
  }
  const drawing = () => {
    const drawn = new WeakSet();
    return (element, only, ids) => {
      if (only && drawn.has(element) && !ids.some((id) => only.has(id))) return false;
      drawn.add(element);
      return true;
    };
  };

  const drawnValues = new WeakSet();
  const held = new Set();
  let byEntity = null;
  const reshaped = (records) => records.some((record) => record.type === "attributes"
    || [...record.addedNodes, ...record.removedNodes].some((node) => node.nodeType === 1));
  const shapes = new MutationObserver((records) => {
    if (reshaped(records)) byEntity = null;
  });
  shapes.observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ["data-show"] });
  // A value depends on its own entity and a speaker's twin, on any entity its data attributes name for a format, such as
  // data-rest, and on those its card lists in data-info.
  const namesOf = (element) => {
    const own = sourcesOf(element);
    const ids = new Set([...own, ...own.map(twinOf), ...listOf(element.closest("[data-info]")?.dataset.info)].filter(Boolean));
    for (const [key, text] of Object.entries(element.dataset)) if (key !== "show") listOf(text).forEach((id) => ids.add(id));
    return ids;
  };
  // The formats drawn again as time goes on; a part adds the name of a format of its own that reads the clock.
  const TIMED = new Set(["when", "ago", "last", "since", "timer", "event"]);
  const timed = (element) => TIMED.has(element.dataset.show.split(" ")[1]);
  // A module of another view is drawn once its view shows, which draws the page in full.
  const away = (element) => Boolean(element.closest("[data-module]")?.hidden);
  function values(only) {
    if (reshaped(shapes.takeRecords())) byEntity = null;
    const fresh = !byEntity;
    if (fresh) {
      byEntity = new Map();
      for (const element of document.querySelectorAll("[data-show]")) {
        for (const id of namesOf(element)) {
          if (!byEntity.has(id)) byEntity.set(id, []);
          byEntity.get(id).push(element);
        }
      }
    }
    const aged = only?.has(CLOCK);
    const shown = new Set();
    for (const [id, elements] of byEntity) {
      if (only && !fresh && !aged && !only.has(id)) continue;
      for (const element of elements) {
        if (shown.has(element) || (only && !only.has(id) && drawnValues.has(element) && !(aged && timed(element)))) continue;
        if ((held.size && held.has(element.closest("[data-drag]"))) || away(element)) continue;
        show(element);
        shown.add(element);
        drawnValues.add(element);
      }
    }
  }
  const countedFrom = new WeakMap();
  function counts(only) {
    for (const element of document.querySelectorAll("[data-count]")) {
      const from = countedFrom.get(element);
      if (away(element) || (only && from?.list === element.dataset.count && ![...from.seen].some((id) => only.has(id)))) continue;
      const seen = new Set();
      count(element, seen);
      countedFrom.set(element, { list: element.dataset.count, seen });
    }
  }
  const speak = (slider) => {
    const status = slider.querySelector(".status");
    if (status && slider.getAttribute("aria-valuetext") !== status.textContent) slider.setAttribute("aria-valuetext", status.textContent);
  };
  const sliders = () => all("[role='slider']").forEach(speak);

  const viewTitle = (name) => (name ? document.querySelector(`header.greeting[data-view="${CSS.escape(name)}"] > h1:not(.climate)`)?.textContent.trim() ?? "" : "");

  // A drag moves a level by as much as the finger moves; a slanted drag stays a scroll.
  const DRAG = {
    light: { action: "light.turn_on", data: (share) => ({ brightness_pct: Math.round(share * 100) }), zero: () => word("off") },
    volume: { action: "media_player.volume_set", data: (share) => ({ volume_level: Math.round(share * 100) / 100 }) },
    fan: { action: "fan.set_percentage", data: (share) => ({ percentage: Math.round(share * 100) }), zero: () => word("off") },
    cover: { action: "cover.set_cover_position", data: (share) => ({ position: Math.round(share * 100) }), zero: () => word("closed") },
  };
  const dragAs = (kind, how) => {
    DRAG[kind] = how;
  };
  const LEVELS = { light: ["brightness", 255], volume: ["volume_level", 1], fan: ["percentage", 100], cover: ["current_position", 100] };
  function levels() {
    for (const fill of all("[data-drag] > .fill")) {
      const tile = fill.parentElement;
      const [attribute, most] = LEVELS[tile.dataset.drag] || [];
      if (!attribute || !valid(tile.dataset.entity)) continue;
      const level = number(ha.attr(tile.dataset.entity, attribute));
      const text = level === null ? "" : String(level);
      if (fill.style.getPropertyValue("--level") !== text) {
        if (text) fill.style.setProperty("--level", text);
        else fill.style.removeProperty("--level");
      }
      if (fill.style.getPropertyValue("--max") !== String(most)) fill.style.setProperty("--max", String(most));
    }
  }
  const filled = (tile) => {
    const fill = tile.querySelector(":scope > .fill");
    if (!fill || !tile.offsetWidth || getComputedStyle(fill).display === "none") return 0;
    return Math.min(1, fill.offsetWidth / tile.offsetWidth);
  };

  const SETTLE = 1500;
  const settling = new WeakMap();
  function showLevel(tile, share) {
    held.add(tile);
    tile.style.setProperty("--drag", share);
    const zero = DRAG[tile.dataset.drag]?.zero;
    const status = tile.querySelector(".status [data-show]") || tile.querySelector(".status");
    if (status) status.textContent = share > 0 || !zero ? percent(share * 100) : zero();
  }
  function settle(tile) {
    clearTimeout(settling.get(tile));
    settling.set(tile, setTimeout(() => {
      held.delete(tile);
      tile.style.removeProperty("--drag");
      if (valid(tile.dataset.entity)) mark(tile.dataset.entity);
      else redraw();
    }, SETTLE));
  }

  let drag = null;
  function sendDrag(last) {
    const now = performance.now();
    if (!last && now - drag.sent <= 250) return;
    drag.sent = now;
    const how = DRAG[drag.tile.dataset.drag];
    if (how.set) how.set(drag.share, drag.tile, last);
    else ha.call(how.action, how.data(drag.share), { entity_id: drag.tile.dataset.entity }).catch(() => {});
  }
  function slide(event, last) {
    drag.share = Math.min(1, Math.max(0, drag.from + (event.clientX - drag.x) / drag.tile.offsetWidth));
    showLevel(drag.tile, drag.share);
    sendDrag(last);
  }
  function endDrag() {
    drag.tile.classList.remove("sliding");
    settle(drag.tile);
    drag = null;
  }

  const GUARD = 400;
  const guards = new Set();
  function suppressClick(within, ms = GUARD) {
    const guard = { within };
    guards.add(guard);
    setTimeout(() => guards.delete(guard), ms);
  }
  addEventListener("click", (event) => {
    if (![...guards].some(({ within }) => within.contains(event.target))) return;
    event.stopPropagation();
    event.preventDefault();
  }, true);

  const HOLD = 480;
  let press = null;
  let pressed = false;
  function holdTarget(node) {
    const card = node.closest?.(".tile, :is(.scene, .chip)[data-entity], [data-hold]");
    if (!card || card.closest(".sheet, .section-head") || node.closest(".keys")) return null;
    const [id] = idsOf(card);
    return id && !(html.dataset.view === "info" && shown?.[0] === id) ? card : null;
  }
  function letGo() {
    clearTimeout(press?.timer);
    press = null;
  }
  function longPress() {
    const { card } = press;
    press = null;
    drag = null;
    pressed = true;
    ha.haptic();
    openInfo(card);
  }
  addEventListener("pointerdown", (event) => {
    drag = null;
    pressed = false;
    letGo();
    if (!event.isPrimary || event.button > 0 || editing() || atEdge(event)) return;
    const tile = event.target.closest?.("[data-drag]");
    const how = tile && DRAG[tile.dataset.drag];
    if (how && (valid(tile.dataset.entity) || how.set)) drag = { tile, x: event.clientX, y: event.clientY, from: 0, share: 0, moving: false, sent: 0 };
    const card = holdTarget(event.target);
    if (card) press = { card, x: event.clientX, y: event.clientY, timer: setTimeout(longPress, HOLD) };
  }, { passive: true });
  addEventListener("pointermove", (event) => {
    if (press && Math.hypot(event.clientX - press.x, event.clientY - press.y) > 8) letGo();
    if (!drag) return;
    const dx = event.clientX - drag.x;
    const dy = event.clientY - drag.y;
    if (!drag.moving) {
      if (Math.abs(dy) >= 8 && Math.abs(dy) * 2 > Math.abs(dx)) {
        drag = null;
        return;
      }
      if (Math.abs(dx) < 12 || Math.abs(dx) < Math.abs(dy) * 2) return;
      drag.moving = true;
      clearTimeout(settling.get(drag.tile));
      drag.from = filled(drag.tile);
      drag.tile.classList.add("sliding");
      letGo();
    }
    slide(event, false);
  }, { passive: true });
  addEventListener("pointerup", (event) => {
    letGo();
    if (pressed) suppressClick(html);
    pressed = false;
    if (!drag?.moving) {
      drag = null;
      return;
    }
    slide(event, true);
    suppressClick(drag.tile);
    endDrag();
  }, true);
  addEventListener("pointercancel", () => {
    letGo();
    pressed = false;
    if (drag?.moving) {
      sendDrag(true);
      endDrag();
    }
    drag = null;
  }, true);
  addEventListener("scroll", letGo, { capture: true, passive: true });
  // As in a native app, a long press selects no text and opens no menu, except in text fields.
  const FIELD = "input, textarea, [contenteditable]:not([contenteditable='false'])";
  const inField = (node) => Boolean((node instanceof Element ? node : node?.parentElement)?.closest(FIELD));
  document.addEventListener("selectstart", (event) => {
    if (!inField(event.target)) event.preventDefault();
  });
  addEventListener("contextmenu", (event) => {
    if (press || pressed || !inField(event.target)) event.preventDefault();
  });

  // Minus and plus move the slider beside them by a percent at once, or the level their ID names: a volume, a light's
  // brightness, a fan's speed or a cover's position. Quick taps add up from the last value sent until it settles, even
  // while Home Assistant reports the steps between.
  const KIND_OF = { media_player: "volume", light: "light", fan: "fan", cover: "cover" };
  const stepped = new Map();
  function levelShare(kind, slider, id) {
    if (valid(id)) {
      const [attribute, most] = LEVELS[kind] ?? [];
      const level = attribute ? number(ha.attr(id, attribute)) : null;
      return level === null ? null : level / most;
    }
    const fill = slider?.querySelector(":scope > .fill");
    const level = number(fill?.style.getPropertyValue("--level").trim());
    return level === null ? null : level / (number(fill.style.getPropertyValue("--max").trim()) || 1);
  }
  function sendStep(how, id, slider, share, up) {
    if (!valid(id)) return new Promise((resolve) => resolve(how.set(share, slider, true)));
    if (how === DRAG.volume && up && ha.attr(id, "is_volume_muted") === true) {
      ha.call("media_player.volume_mute", { is_volume_muted: false }, { entity_id: id }).catch(() => {});
    }
    return ha.call(how.action, how.data(share), { entity_id: id });
  }
  addEventListener("click", (event) => {
    const key = event.target.closest?.("[data-step]");
    if (!key || editing()) return;
    const words = key.dataset.step.trim().split(/\s+/);
    const direction = Math.sign(Number(words.at(-1)));
    const slider = key.parentElement?.querySelector(":scope > [data-drag]") ?? null;
    const id = words.length > 1 ? words[0] : slider?.dataset.entity;
    const kind = slider?.dataset.drag ?? KIND_OF[domainOf(id)];
    const how = DRAG[kind];
    const able = valid(id) ? how?.action && ha.state(id) !== undefined && ha.state(id) !== "unavailable" : how?.set;
    const from = able ? stepped.get(id ?? slider)?.value ?? levelShare(kind, slider, id) : null;
    const next = from === null || !direction ? null : Math.min(1, Math.max(0, Math.round(from * 100 + direction) / 100));
    if (next === null || next === from) return refuse(key);
    const holder = id ?? slider;
    clearTimeout(stepped.get(holder)?.timer);
    stepped.set(holder, { value: next, timer: setTimeout(() => stepped.delete(holder), SETTLE) });
    ha.haptic();
    if (slider) {
      showLevel(slider, next);
      settle(slider);
    }
    sendStep(how, id, slider, next, direction > 0).catch(() => {
      stepped.delete(holder);
      refuse(key);
    });
  });

  const REFUSED_TIME = 2500;
  const refusals = new WeakMap();
  function refuse(element) {
    if (!element) return;
    element.setAttribute("data-error", "failed");
    clearTimeout(refusals.get(element));
    refusals.set(element, setTimeout(() => element.removeAttribute("data-error"), REFUSED_TIME));
  }

  addEventListener("click", (event) => {
    const key = event.target.closest?.("[data-oscillate]");
    if (!key || editing() || event.defaultPrevented) return;
    const id = key.dataset.oscillate;
    ha.haptic();
    ha.call("fan.oscillate", { oscillating: !ha.attr(id, "oscillating") }, { entity_id: id }).catch(() => refuse(key));
  });

  // A key that shows a choice is lit while the choice holds, and a button says so to screen readers.
  const showChosen = (element, on) => {
    element.classList.toggle("on", on);
    if (element.matches("button, [role='button']") && element.getAttribute("aria-pressed") !== String(on)) element.setAttribute("aria-pressed", String(on));
  };

  const optionOf = new WeakMap();
  const dueOptions = drawing();
  function optionChips(only) {
    for (const row of all("[data-options]")) {
      const id = row.dataset.options;
      if (!valid(id) || !dueOptions(row, only, [id])) continue;
      const list = ha.attr(id, "options");
      const options = Array.isArray(list) ? list : [];
      const wanted = options.join("\n");
      if (row.dataset.shown !== wanted) {
        row.dataset.shown = wanted;
        row.classList.remove("one", "two", "three");
        row.classList.add(columnsOf(options.length));
        row.replaceChildren(...options.map((option) => {
          const button = document.createElement("button");
          button.className = "chip";
          button.dataset.entity = id;
          button.dataset.action = `${domainOf(id)}.select_option`;
          button.dataset.params = JSON.stringify({ option });
          button.innerHTML = `<span class="label"></span>`;
          button.firstChild.textContent = option;
          optionOf.set(button, option);
          return button;
        }));
      }
      const current = ha.state(id);
      for (const button of row.children) showChosen(button, optionOf.get(button) === current);
    }
  }

  // As Home Assistant reads them, an entity that names no supported_features supports none.
  const FEATURES = {
    cover: { open: 1, close: 2, position: 4, stop: 8 },
    lock: { open: 1 },
    media_player: {
      pause: 1, volume: 4, mute: 8, previous: 16, next: 32, turnOn: 128, turnOff: 256, source: 2048, play: 16384,
      shuffle: 32768, repeat: 262144, group: 524288,
    },
    todo: { create: 1, delete: 2, update: 4 },
    vacuum: { pause: 4, home: 16, fanSpeed: 32, start: 8192 },
    weather: { daily: 1 },
  };
  const supports = (id, feature) => (Number(ha.attr(id, "supported_features")) & FEATURES[domainOf(id)]?.[feature]) > 0;

  const forecasts = new Map();
  const forecastShown = new WeakMap();
  const DAYS = 10;
  const windSpeed = (value, unit) => `${(unit === "m/s" ? decimal : whole).format(value)} ${unit}`;
  function fillForecast(row) {
    const id = row.dataset.forecast;
    const days = forecasts.get(id)?.days;
    if (!days || forecastShown.get(row) === days) return;
    forecastShown.set(row, days);
    const unit = ha.attr(id, "wind_speed_unit") || "km/h";
    const midnight = new Date().setHours(0, 0, 0, 0);
    row.replaceChildren(...days.filter((entry) => Date.parse(entry.datetime) >= midnight).slice(0, DAYS).map((entry) => {
      const name = dayOf(new Date(entry.datetime), day);
      const temps = [entry.temperature, entry.templow].filter((value) => number(value) !== null).map((value) => degrees(Math.round(value) + 0));
      const facts = [
        ["umbrella", entry.precipitation_probability, percent, T.rainChance],
        ["wind", entry.wind_speed, (value) => windSpeed(value, unit), T.wind],
        ["drop", entry.humidity, percent, T.classes.humidity],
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
    const rows = all("[data-forecast]");
    for (const id of new Set(rows.map((row) => row.dataset.forecast))) {
      const known = forecasts.get(id);
      const key = `forecast ${id}`;
      if (known?.asking || Date.now() < (known?.next ?? 0) || waiting(key) || !exists(id) || ha.state(id) === "unavailable"
        || !supports(id, "daily")) continue;
      forecasts.set(id, { ...known, asking: true });
      const fill = () => all(`[data-forecast="${CSS.escape(id)}"]`).forEach(fillForecast);
      ha.call("weather.get_forecasts", { type: "daily" }, { entity_id: id }).then((answer) => {
        recovered(key);
        forecasts.set(id, { days: answer?.[id]?.forecast || [], next: Math.min(Date.now() + 3 * 36e5, new Date().setHours(24, 0, 0, 0)) });
        fill();
      }, () => {
        failed(key);
        forecasts.set(id, { days: known?.days });
      });
    }
    rows.forEach(fillForecast);
  }

  const clamp = (v) => Math.round(Math.min(255, Math.max(0, v)));
  // White light in soft tones that read on the page, from candle to daylight; between two anchors the tones blend.
  const WHITES = [[2200, [227, 150, 72]], [2700, [233, 176, 104]], [4000, [236, 218, 188]], [5500, [212, 221, 228]], [6500, [170, 196, 222]]];
  function whiteTone(kelvin) {
    const upper = WHITES.findIndex(([each]) => each >= kelvin);
    if (upper <= 0) return [...WHITES[upper < 0 ? WHITES.length - 1 : 0][1]];
    const [[from, low], [to, high]] = [WHITES[upper - 1], WHITES[upper]];
    const share = (kelvin - from) / (to - from);
    return low.map((value, i) => Math.round(value + (high[i] - value) * share));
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
    if (Array.isArray(settings.xy_color)) return xyColor(settings.xy_color) || whiteTone(2700);
    if (number(settings.color_temp_kelvin) !== null) return whiteTone(settings.color_temp_kelvin);
    if (number(settings.color_temp) > 0) return whiteTone(1e6 / settings.color_temp);
    return whiteTone(2700);
  }
  const mix = (a, b, share) => a.map((v, i) => clamp(v * (1 - share) + b[i] * share));
  const rgb = (color) => `rgb(${color.join(" ")})`;
  const SAND = [243, 236, 226];
  const gradient = (colors) => (colors.length === 1
    ? `linear-gradient(135deg, ${rgb(mix(colors[0], [255, 255, 255], 0.45))}, ${rgb(colors[0])})`
    : `linear-gradient(135deg, ${colors.map(rgb).join(", ")})`);

  const TINTS = ["lamp", "media", "air", "heat", "life"];
  const TINT_OF = {
    light: "lamp", scene: "lamp", media_player: "media", camera: "media", calendar: "media", climate: "heat", fan: "air",
    humidifier: "air", weather: "air", sensor: "air", binary_sensor: "air", vacuum: "life", person: "life", cover: "life",
    lock: "life", switch: "life", input_boolean: "life", script: "life", automation: "life", todo: "life", remote: "media",
  };
  const tintOf = (element, id) => TINTS.find((tint) => element.classList.contains(tint)) || TINT_OF[domainOf(id)] || "media";

  // The more-info view keeps its entities, the view it came from ("" for the start) and the scroll; the rest is its card's.
  const INFO = "malu.info";
  const CARDS = ".tile, :is(.scene, .chip)[data-entity], [data-hold], [data-info]";
  const readInfo = () => {
    const state = readJSON(sessionStorage, INFO, (value) => Array.isArray(value?.ids) && value.ids.length > 0 && value.ids.every(valid));
    return state && {
      ids: state.ids,
      from: typeof state.from === "string" ? state.from : "",
      scroll: Number.isFinite(state.scroll) ? state.scroll : 0,
      stack: Array.isArray(state.stack) ? state.stack.filter((ids) => Array.isArray(ids) && ids.length > 0 && ids.every(valid)) : [],
    };
  };
  const writeInfo = ({ ids, from, scroll, stack }) => sessionStorage.setItem(INFO, JSON.stringify({ ids, from, scroll, stack }));
  let opened = null;
  let shown = null;
  let unowned = null;

  function idsOf(card) {
    const source = card.matches(".tile") ? card.querySelector(":scope > .press[data-info]") || card : card;
    const listed = listOf(source.dataset.info || card.dataset.hold);
    const own = source.dataset.entity || card.dataset.entity;
    if (!listed.length) return valid(own) ? [own] : [];
    return valid(own) && !listed.includes(own) ? [own, ...listed] : listed;
  }
  // As in the runtime, the start view is the first that a link names.
  const viewOf = (from) => from || document.querySelector("[data-view-link]")?.dataset.viewLink || "";
  function seenIn(card, from) {
    const view = viewOf(from);
    const views = card.closest("[data-module]")?.querySelector(":scope > [data-view]")?.dataset.view.split(/\s+/) ?? [];
    return views.length && !views.includes(view) ? views[0] : view;
  }
  // The card a more-info view came from lists the same entities, else it is one that starts with the same.
  function cardFor(ids, from) {
    const cards = all(CARDS).filter((card) => !card.closest(".info") && idsOf(card)[0] === ids[0]);
    const pick = (list) => list.find((card) => seenIn(card, from) === viewOf(from)) ?? list[0];
    return pick(cards.filter((card) => idsOf(card).join(" ") === ids.join(" "))) ?? pick(cards) ?? null;
  }
  function placeOf(card, name, view) {
    const marked = card.closest("[data-where]")?.dataset.where;
    if (marked && marked !== name) return marked;
    const head = card.closest("section, .block")?.querySelector(".section-head h2");
    const spans = head ? all("span[data-in]", head) : [];
    const title = (spans.find((span) => span.dataset.in.split(/\s+/).includes(view)) ?? spans[0] ?? head)?.textContent.trim() ?? "";
    return title && title !== name ? title : viewTitle(view);
  }
  // By now the runtime has hidden what shows only in other views, the card's own view included.
  function statusOf(card, view) {
    const status = card.querySelector(".status");
    if (!status) return null;
    const copy = status.cloneNode(true);
    for (const element of all("[data-in]", copy)) {
      if (!element.dataset.in.split(/\s+/).includes(view)) {
        element.remove();
        continue;
      }
      element.removeAttribute("data-in");
      element.hidden = false;
    }
    all("[id]", copy).forEach((element) => element.removeAttribute("id"));
    return copy.textContent.trim() || copy.firstElementChild ? copy : null;
  }
  function describe(card, from) {
    const ids = idsOf(card);
    const source = card.matches(".tile") ? card.querySelector(":scope > .press[data-info]") || card : card;
    const name = card.dataset.name || card.querySelector(".name, .label")?.textContent.trim() || String(friendly(ids[0]));
    const view = seenIn(card, from);
    return {
      ids,
      name,
      where: placeOf(card, name, view),
      tint: tintOf(card, ids[0]),
      icon: card.querySelector(".icon use")?.getAttribute("href")?.match(/^#(.+)/)?.[1] || "",
      status: statusOf(card, view),
      action: (source.dataset.action || card.dataset.action || "").trim(),
      params: source.dataset.params || card.dataset.params || "",
    };
  }
  function specOf(state) {
    const [id] = state.ids;
    const card = opened?.isConnected && idsOf(opened)[0] === id ? opened : cardFor(state.ids, state.from);
    unowned = card ? null : state.ids;
    if (card) return describe(card, state.from);
    return { ids: state.ids, name: String(friendly(id)), where: "", tint: TINT_OF[domainOf(id)] || "media", icon: "", status: null, action: "", params: "" };
  }

  function openInfo(card) {
    const ids = idsOf(card);
    if (!ids.length) return;
    opened = card;
    const inside = html.dataset.view === "info";
    const now = inside ? readInfo() : null;
    writeInfo(now
      ? { ...now, ids, stack: [...now.stack, now.ids] }
      : { ids, from: html.classList.contains("at-start") ? "" : html.dataset.view ?? "", scroll: scrollY, stack: [] });
    if (inside) showInfoAgain();
    else location.hash = "info";
  }
  function showInfoAgain() {
    const change = () => {
      renderInfo();
      scrollTo({ top: 0, behavior: "instant" });
    };
    if (!still()) {
      document.startViewTransition(change);
      return;
    }
    change();
    const module = document.querySelector(".info")?.closest("[data-module]");
    if (module && !editing()) module.animate({ opacity: [0, 1] }, FADE);
  }

  let returning = null;
  function leaveInfo() {
    const state = readInfo();
    if (state?.stack.length) {
      const stack = [...state.stack];
      writeInfo({ ...state, ids: stack.pop(), stack });
      opened = null;
      showInfoAgain();
      return;
    }
    returning = state ? state.scroll : 0;
    location.replace(state?.from && state.from !== "info" ? `#${state.from}` : "#");
  }
  addEventListener("malu-back", (event) => {
    if (html.dataset.view !== "info") return;
    event.preventDefault();
    leaveInfo();
  });
  // Back, as the app's back key does: a view that takes malu-back goes its own way, else the start view shows.
  const goBack = () => {
    if (dispatchEvent(new Event("malu-back", { cancelable: true }))) location.replace("#");
  };
  document.addEventListener("click", (event) => {
    if (!event.target.closest?.("[data-back]") || editing() || event.defaultPrevented) return;
    event.preventDefault();
    goBack();
  });

  const openers = [];
  const opens = (act) => openers.push(act);
  document.addEventListener("click", (event) => {
    const source = event.target.closest?.("[data-info]");
    if (!source || editing() || event.defaultPrevented) return;
    event.preventDefault();
    const card = source.closest(".tile, .scene") || source;
    if (!openers.some((act) => act(card))) openInfo(card);
  });

  // A tile asks first on the start page and among the favorites, elsewhere only to start something; in a more-info view
  // or a sheet it acts. With ASK.everywhere on, a tile that switches or starts something asks wherever it stands; one
  // that switches through a script on the page has aria-pressed in place of data-action. Yes taps the tile again.
  const STARTS = /^(?:script\.(?!turn_off$)\w+|scene\.(?:turn_on|apply)|(?:input_)?button\.press|automation\.trigger|vacuum\.(?:start|clean_spot)|lawn_mower\.start_mowing)$/;
  const ASK = { everywhere: false };
  const asksFirst = (tile, action) => (ASK.everywhere && answerOf(tile) !== "run")
    || (!tile.closest(".info, .sheet, [popover]")
      && (STARTS.test(action) || html.classList.contains("at-start") || Boolean(tile.closest("[data-favorites]"))));
  let asking = null;
  let answered = null;
  document.addEventListener("click", (event) => {
    const tile = event.target instanceof Element ? event.target.closest("[data-action], .tile[aria-pressed]") : null;
    if (!tile?.matches(".tile:not([aria-disabled='true'])") || tile === answered || editing()) return;
    if (!asksFirst(tile, (tile.getAttribute("data-action") || "").trim())) return;
    event.preventDefault();
    ask(tile);
  }, true);

  // The word for what a tap on a tile does: "run" where it sends a command or sets a value, any other where it switches
  // something or starts it.
  const ANSWERS = { "lock.lock": "lock", "lock.unlock": "unlock", "lock.open": "open", "cover.open_cover": "open", "cover.close_cover": "close",
    "vacuum.return_to_base": "dock" };
  function answerOf(tile) {
    const action = (tile.getAttribute("data-action") || "").trim();
    if (!action) return tile.getAttribute("aria-pressed") === "true" ? "turnOff" : "turnOn";
    const id = tile.getAttribute("data-entity") || "";
    const [domain, service] = action.split(".");
    const active = exists(id) && ha.active(ha.state(id));
    if (ANSWERS[action]) return ANSWERS[action];
    if (domain === "cover" && service === "toggle") return active ? "close" : "open";
    if (domain === "scene") return "turnOn";
    if (service === "turn_off") return "turnOff";
    if (service === "turn_on" && domain !== "script") return "turnOn";
    if (service === "toggle" || (domain === "script" && exists(id) && domainOf(id) !== "script")) return active ? "turnOff" : "turnOn";
    return STARTS.test(action) ? "start" : "run";
  }

  const isOpen = (element) => element.matches(":popover-open");
  const closeSheet = (sheet) => {
    if (isOpen(sheet)) sheet.hidePopover();
  };
  function askSheet() {
    const known = document.getElementById("malu-ask");
    if (known) return known;
    const sheet = document.createElement("div");
    sheet.id = "malu-ask";
    sheet.className = "sheet ask";
    sheet.tabIndex = -1;
    sheet.setAttribute("popover", "");
    sheet.setAttribute("role", "dialog");
    sheet.setAttribute("aria-labelledby", "malu-ask-name");
    sheet.innerHTML = `<div class="what"><span class="sign"></span><span class="text"><span class="name" id="malu-ask-name"></span>`
      + `<span class="status"></span></span></div><div class="answers"><button type="button" class="answer" data-answer="no">${esc(T.cancel)}</button>`
      + `<button type="button" class="answer yes" data-answer="yes"></button></div>`;
    sheet.addEventListener("click", (event) => {
      const answer = event.target.closest("[data-answer]");
      if (!answer || !asking) return;
      const tile = asking;
      asking = null;
      closeSheet(sheet);
      if (answer.dataset.answer !== "yes" || !tile.isConnected) return;
      answered = tile;
      tile.click();
      answered = null;
    });
    sheet.addEventListener("toggle", (event) => {
      if (event.newState === "closed") asking = null;
    });
    document.body.append(sheet);
    return sheet;
  }
  function ask(tile) {
    const sheet = askSheet();
    asking = tile;
    tell(sheet, tile);
    if (!isOpen(sheet)) {
      // Inside a popover the question nests in it, as one auto popover closes the others outside it.
      const host = tile.closest("[popover]") ?? document.body;
      if (sheet.parentElement !== host) host.append(sheet);
      sheet.showPopover();
    }
    sheet.focus({ preventScroll: true });
    suppressClick(sheet);
  }
  function tell(sheet, tile) {
    const id = tile.getAttribute("data-entity") || "";
    const on = tile.classList.contains("on") || tile.hasAttribute("data-active");
    const icon = tile.querySelector(".icon");
    const sign = sheet.querySelector(".sign");
    const signClass = `sign ${tintOf(tile, id)}${on ? " on" : ""}`;
    if (sign.className !== signClass) sign.className = signClass;
    const signMarkup = icon ? icon.outerHTML : svg("play");
    if (sign.innerHTML !== signMarkup) sign.innerHTML = signMarkup;
    setText(sheet.querySelector(".name"), tile.querySelector(".name")?.textContent.trim() || String(friendly(id)));
    setText(sheet.querySelector(".status"), tile.querySelector(".status")?.textContent.trim() || "");
    const yes = sheet.querySelector(".yes");
    yes.classList.toggle("on", on);
    // A tile whose action does not tell what it does names it in data-yes.
    setText(yes, tile.dataset.yes || T[answerOf(tile)]);
  }

  // A surface follows a finger that pulls it down and closes once let go far enough or quickly. Sliders, fields and a
  // popover nested in the surface keep their touches, a finger at a side edge means back, and a surface scrolled away from
  // its top scrolls first. element takes the touches, moved follows the finger, scroller is what scrolls, and ready says
  // whether a pull may start.
  const PULL = { start: 8, far: 0.22, quick: 0.55, flick: 24 };
  const PULL_KEEPS = "[role='slider'], [data-drag], input, textarea, select";
  function pullable(element, { moved = element, scroller = moved, ready = () => true, close }) {
    let pull = null;
    const place = (shift) => {
      moved.style.translate = shift ? `0 ${shift.toFixed(1)}px` : "";
      moved.style.setProperty("--pull", Math.min(1, shift / Math.max(moved.offsetHeight, 1)).toFixed(3));
    };
    element.addEventListener("touchstart", (event) => {
      pull = null;
      const touch = event.touches[0];
      if (event.touches.length !== 1 || editing() || scroller.scrollTop > 0 || event.target.closest?.(PULL_KEEPS)
        || event.target.closest?.("[popover]") !== element.closest("[popover]") || atEdge(touch) || !ready()) return;
      pull = { x: touch.clientX, y: touch.clientY, shift: 0, claimed: false, last: touch.clientY, at: event.timeStamp, speed: 0 };
    }, { passive: true });
    element.addEventListener("touchmove", (event) => {
      if (!pull || event.touches.length !== 1) return;
      const { clientX, clientY } = event.touches[0];
      const dx = clientX - pull.x;
      const dy = clientY - pull.y;
      if (!pull.claimed) {
        if (!dx && !dy) return;
        if (dy <= 0 || Math.abs(dx) >= dy || !event.cancelable) {
          pull = null;
          return;
        }
        pull.claimed = true;
        moved.classList.add("pulled");
      }
      event.preventDefault();
      const time = event.timeStamp - pull.at;
      if (time > 0) pull.speed = 0.6 * ((clientY - pull.last) / time) + 0.4 * pull.speed;
      pull.last = clientY;
      pull.at = event.timeStamp;
      pull.shift = Math.max(0, dy - PULL.start);
      place(pull.shift);
    }, { passive: false });
    const letGoOf = (event) => {
      const done = pull;
      pull = null;
      if (!done?.claimed) return;
      const closing = event.type === "touchend"
        && (done.shift > Math.min(moved.offsetHeight, innerHeight) * PULL.far || (done.speed > PULL.quick && done.shift > PULL.flick));
      moved.classList.remove("pulled");
      for (const property of ["translate", "--pull"]) moved.style.removeProperty(property);
      if (!closing) return;
      ha.haptic();
      close();
    };
    element.addEventListener("touchend", letGoOf, { passive: true });
    element.addEventListener("touchcancel", letGoOf, { passive: true });
  }
  const pulled = new WeakSet();
  document.addEventListener("beforetoggle", (event) => {
    const sheet = event.target;
    if (event.newState !== "open" || !sheet.classList?.contains("sheet") || pulled.has(sheet)) return;
    pulled.add(sheet);
    pullable(sheet, { close: () => closeSheet(sheet) });
  }, true);

  const attributes = (map) => Object.entries(map)
    .filter(([, v]) => v !== undefined && v !== null && v !== false && v !== "")
    .map(([key, v]) => (v === true ? ` ${key}` : ` ${key}="${esc(typeof v === "object" ? JSON.stringify(v) : v)}"`))
    .join("");
  const live = (source, format = "state") => `<span data-show="${esc(`${source} ${format}`)}"></span>`;
  const block = (title, inner, key) => (inner
    ? `<section class="block"${attributes({ "data-block": key })}>${title ? `<div class="section-head"><h2>${esc(title)}</h2></div>` : ""}${inner}</section>`
    : "");
  const grid = (tiles) => (tiles.filter(Boolean).length ? `<div class="grid">${tiles.filter(Boolean).join("")}</div>` : "");

  function nameOf(id, where) {
    const card = all(`[data-entity="${CSS.escape(id)}"]`).find((element) => !element.closest(".info, .sheet") && element.querySelector(".name"));
    const own = card?.querySelector(".name")?.textContent.trim();
    if (own) return own;
    const text = String(friendly(id));
    const shorter = where ? text.replace(new RegExp(where.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"), "i"), " ").replace(/\s+/g, " ").trim() : text;
    return shorter || text;
  }

  // A tile acts on a tap, opens the more-info view of its entity with info, or only shows.
  function tileMarkup({ id, action, params, tint, icon, name, status, wide = true, fill, drag: dragged, meter, where, info, press: pressable, extra = {} }) {
    const tag = action || pressable || info ? "button" : "div";
    const classes = ["tile", tint, wide && "wide", meter && "meter"].filter(Boolean).join(" ");
    return `<${tag} class="${esc(classes)}"${attributes({ "data-entity": id, "data-action": action, "data-params": params, "data-drag": dragged, "data-where": where, "data-info": !action && info, role: meter && dragged ? "slider" : null, ...extra })}>`
      + `${fill ? '<span class="fill"></span>' : ""}${svg(icon || "dots")}`
      + `<span class="text"><span class="name">${esc(name)}</span><span class="status">${status}</span></span></${tag}>`;
  }
  const stepKey = (direction) => `<button class="step-key" data-step="${direction}"`
    + ` aria-label="${esc(direction < 0 ? T.quieter : T.louder)}">${svg(direction < 0 ? "minus" : "plus")}</button>`;
  const levelRow = (options) => `<div class="level-row">${stepKey(-1)}${tileMarkup({ ...options, wide: true })}${stepKey(1)}</div>`;
  const chip = ({ id, action, params, label, icon, dot, match, extra = {} }) => `<button class="chip"${attributes({ "data-entity": id, "data-action": action, "data-params": params, "data-match": match, ...extra })}>`
    + `${dot ? `<span class="dot" style="--dot: ${esc(dot)}"></span>` : ""}${icon ? svg(icon) : ""}<span class="label">${esc(label)}</span></button>`;
  // Text chips stand two or three to a row: four in a row leave their words too little room; one alone takes the row.
  const columnsOf = (count) => (count === 1 ? "one" : count <= 2 || count === 4 ? "two" : "three");
  const chips = (list) => {
    const shown = list.filter(Boolean);
    return shown.length ? `<div class="chips ${columnsOf(shown.length)}">${shown.join("")}</div>` : "";
  };

  const CARRY = "<span data-carry></span>";
  const head = (state, { icon, action, status, drag: dragged, meter, extra }, more = "") => block("", grid([tileMarkup({
    id: state.ids[0], action: state.action || action, params: state.action ? state.params : undefined, tint: state.tint,
    icon: state.icon || icon, name: state.name, status: state.status ? CARRY : status, drag: dragged, fill: Boolean(dragged), meter, extra,
  })]) + more, "head");

  const HOURS = 24;
  const axis = () => {
    const now = Date.now();
    return `<div class="axis"><span>${clock.format(now - HOURS * 36e5)}</span><span>${clock.format(now - (HOURS / 2) * 36e5)}</span><span>${esc(T.now)}</span></div>`;
  };
  const formatOf = (entity) => {
    const unit = entity?.attributes.unit_of_measurement;
    return unit === "°C" || unit === "°F" ? "temp" : unit === "%" ? "pct" : "unit";
  };
  // The area under a line fades out downwards, in a gradient of its own chart.
  let fades = 0;
  function lineChart(id, tint, { attribute = "", format = formatOf(ha.entity(id)), bars = null } = {}) {
    const fade = `malu-fade-${(fades += 1)}`;
    return `<div class="chart ${esc(tint)}"${attributes({
      "data-chart": id, "data-kind": "line", "data-format": format, "data-attribute": attribute, "data-bars": bars?.id,
      "data-bars-attribute": bars?.attribute, "data-bars-states": bars?.states, "data-word": bars && (bars.word || T.onWord),
      "data-none": bars && (bars.none || T.alwaysOff),
    })}>`
      + `<div class="head"><span class="value">${live(attribute ? `${id}:${attribute}` : id, format)}</span><span class="range"></span>`
      + `<span class="scrub" aria-hidden="true"><span class="at-value"></span><span class="at-time"></span></span></div>`
      + `<svg viewBox="0 0 300 96" preserveAspectRatio="none" aria-hidden="true"><defs><linearGradient id="${fade}" x1="0" y1="0" x2="0" y2="1">`
      + `<stop class="top" offset="0"/><stop class="bottom" offset="1"/></linearGradient></defs>`
      + `${bars ? `<path class="bars"/>` : ""}<path class="area" fill="url(#${fade})"/><path class="line"/></svg>`
      + `${axis()}${bars ? `<p class="note"><span class="key" hidden></span><span class="spent"></span></p>` : ""}`
      + `<span class="scrub-line" aria-hidden="true"><span class="scrub-dot"></span></span></div>`;
  }
  function bandChart(id, tint, { word: active = T.onWord, none = T.alwaysOff, format = "state", states = "", attribute = "", changes = true } = {}) {
    return `<div class="chart ${esc(tint)}"${attributes({
      "data-chart": id, "data-kind": "band", "data-word": active, "data-none": none, "data-format": format, "data-states": states,
      "data-attribute": attribute,
    })}>`
      + `<div class="head"><span class="value">–</span><span class="range">${esc(T.lastHours(HOURS))}</span></div>`
      + `<div class="band"><svg viewBox="0 0 1000 14" preserveAspectRatio="none" aria-hidden="true"></svg></div>${axis()}${changes ? `<p class="changes"></p>` : ""}</div>`;
  }
  function listChart(id, tint) {
    return `<div class="chart ${esc(tint)}" data-chart="${esc(id)}" data-kind="list" data-format="state">`
      + `<div class="head"><span class="value">${live(id, "state")}</span><span class="range"></span></div><p class="changes"></p></div>`;
  }

  // A line chart keeps its scale: the hours it spans, the value at its foot and the values it spans upwards.
  const scales = new WeakMap();
  // A reading stamped after now, by a server clock ahead of the phone's, is drawn at now.
  function drawLine(chart, points, from, to) {
    const readings = points.map((point) => ({ at: Math.min(Math.max(point.at, from), to), value: number(point.state) }))
      .filter((point) => point.value !== null);
    const line = chart.querySelector(".line");
    const area = chart.querySelector(".area");
    if (!readings.length) {
      line.removeAttribute("d");
      area.removeAttribute("d");
      scales.delete(chart);
      setText(chart.querySelector(".range"), T.noHistory);
      return;
    }
    readings.push({ at: to, value: readings[readings.length - 1].value });
    let drawn = readings;
    if (readings.length > 360) {
      const buckets = new Map();
      for (const point of readings) {
        const slot = Math.floor(((point.at - from) / (to - from)) * 180);
        const bucket = buckets.get(slot) || { at: 0, value: 0, n: 0 };
        bucket.at += point.at;
        bucket.value += point.value;
        bucket.n += 1;
        buckets.set(slot, bucket);
      }
      drawn = [...buckets.values()].map((bucket) => ({ at: bucket.at / bucket.n, value: bucket.value / bucket.n }));
      drawn.unshift(readings[0]);
      drawn.push(readings[readings.length - 1]);
    }
    const low = Math.min(...readings.map((point) => point.value));
    const high = Math.max(...readings.map((point) => point.value));
    const pad = (high - low) * 0.2 || Math.max(Math.abs(high) * 0.05, 1);
    const x = (at) => (((at - from) / (to - from)) * 300).toFixed(1);
    const y = (v) => (96 - ((v - (low - pad)) / (high - low + 2 * pad)) * 96).toFixed(1);
    const path = drawn.map((point, i) => `${i ? "L" : "M"}${x(point.at)} ${y(point.value)}`).join(" ");
    line.setAttribute("d", path);
    area.setAttribute("d", `${path} L300 96 L${x(drawn[0].at)} 96 Z`);
    scales.set(chart, { from, to, low: low - pad, span: high - low + 2 * pad, readings, drawn });
    const entity = ha.entity(chart.dataset.chart) || { attributes: {} };
    const format = FORMATS[chart.dataset.format] || FORMATS.unit;
    setText(chart.querySelector(".range"), low === high ? T.steady(format(entity, low)) : T.range(format(entity, low), format(entity, high)));
  }

  function spansOf(points, from, to, states) {
    const on = (state) => (states ? states.includes(state) : ha.active(state));
    const spans = [];
    points.forEach((point, i) => {
      const start = Math.max(point.at, from);
      const end = Math.min(i + 1 < points.length ? points[i + 1].at : to, to);
      if (end > start && on(point.state)) spans.push([start, end]);
    });
    return spans;
  }
  const spent = (spans) => spans.reduce((sum, [start, end]) => sum + end - start, 0);

  function drawBand(chart, points, from, to) {
    const spans = spansOf(points, from, to, chart.dataset.states?.split(" "));
    const x = (at) => ((at - from) / (to - from)) * 1000;
    chart.querySelector(".band svg").innerHTML = spans.map(([start, end]) => `<rect x="${x(start).toFixed(1)}" width="${Math.max(x(end) - x(start), 4).toFixed(1)}" height="14"/>`).join("");
    const total = spent(spans);
    setText(chart.querySelector(".value"), total ? T.joined(lasting(total), chart.dataset.word) : chart.dataset.none);
    if (chart.querySelector(".changes")) setText(chart.querySelector(".changes"), spansSaid(chart, spans, points, from, to));
  }

  // A band in words: its last three spans, one that runs on since it began, and then what the entity is since, where
  // that came after the last span. Spans that meet are one.
  const dayWord = (at) => {
    const text = new Date(at).toDateString();
    return text === new Date().toDateString() ? "" : text === new Date(Date.now() - 864e5).toDateString() ? T.yesterday : null;
  };
  function spansSaid(chart, spans, points, from, to) {
    if (!points.length) return T.noHistory;
    const joined = [];
    for (const [start, end] of spans) {
      if (joined.length && start <= joined[joined.length - 1][1]) joined[joined.length - 1][1] = end;
      else joined.push([start, end]);
    }
    const { state, at } = points[points.length - 1];
    const entity = ha.entity(chart.dataset.chart);
    const since = Math.min(at, (!chart.dataset.attribute && Date.parse(entity?.last_changed)) || Infinity);
    const said = joined.slice(-3).map(([start, end], i) => {
      if (end >= to) return T.spanSince(stamp(Math.min(start, since)), i > 0);
      if (start <= from) return T.spanUntil(stamp(end));
      const day = dayWord(start);
      return day !== null && day === dayWord(end) ? T.spanFrom(day, clock.format(start), clock.format(end))
        : T.spanFrom("", stamp(start), stamp(end));
    });
    const sentences = said.length ? [`${capital(chart.dataset.word)} ${listed.format(said)}.`] : [];
    const ended = joined.length ? joined[joined.length - 1][1] : -Infinity;
    if (ended < to && since > ended + 6e4) {
      sentences.push(`${T.changedSince(spoken(chart.dataset.format || "state", state, entity?.attributes), stamp(since))}.`);
    }
    return sentences.join(" ");
  }

  // The drawing stretches to the chart, so the corners of a bar are scaled back.
  const STRETCHES = [5, 10, 15, 20, 30, 60, 120, 180, 240, 360, 720].map((minutes) => minutes * 6e4);
  function drawBars(chart, points, from, to) {
    const spans = spansOf(points, from, to, chart.dataset.barsStates?.split(" "));
    const box = chart.querySelector("svg").getBoundingClientRect();
    const width = box.width || 300;
    const sx = 300 / width;
    const sy = 96 / (box.height || 96);
    const length = STRETCHES.find((size) => (to - from) / size <= Math.max(6, width / 12)) ?? STRETCHES[STRETCHES.length - 1];
    const zone = new Date(from).getTimezoneOffset() * 6e4;
    const x = (at) => ((at - from) / (to - from)) * 300;
    const fix = (value) => value.toFixed(2);
    let path = "";
    for (let start = Math.floor((from - zone) / length) * length + zone; start < to; start += length) {
      const a = Math.max(start, from);
      const b = Math.min(start + length, to);
      const lit = spans.reduce((sum, [on, off]) => sum + Math.max(0, Math.min(off, b) - Math.max(on, a)), 0);
      if (!lit) continue;
      const gap = Math.min(Math.max((x(b) - x(a)) * 0.22, sx), 4 * sx);
      const near = x(a) + gap / 2;
      const far = Math.max(x(b) - gap / 2, near + sx);
      const top = 96 - Math.max((lit / (b - a)) * 96 * 0.8, 1.5 * sy);
      const rx = Math.min(2.5 * sx, (far - near) / 2);
      const ry = Math.min(2.5 * sy, 96 - top);
      path += `M${fix(near)} 96V${fix(top + ry)}Q${fix(near)} ${fix(top)} ${fix(near + rx)} ${fix(top)}H${fix(far - rx)}`
        + `Q${fix(far)} ${fix(top)} ${fix(far)} ${fix(top + ry)}V96Z`;
    }
    chart.querySelector(".bars").setAttribute("d", path);
    const total = spent(spans);
    chart.querySelector(".note .key").hidden = !total;
    setText(chart.querySelector(".note .spent"), total ? T.joined(lasting(total), chart.dataset.word) : chart.dataset.none);
  }

  function drawChanges(chart, points) {
    const changes = [];
    for (const point of points) {
      if (!changes.length || changes[changes.length - 1].state !== point.state) changes.push(point);
    }
    const format = chart.dataset.format || "state";
    const attributesOf = (ha.entity(chart.dataset.chart) || {}).attributes;
    const recent = changes.slice(-3).reverse().filter((point) => !["unavailable", "unknown"].includes(point.state) || changes.length < 2);
    const text = recent.map((point, i) => (i ? T.joined : T.changedSince)(spoken(format, point.state, attributesOf), stamp(point.at))).join(" · ");
    setText(chart.querySelector(".changes"), text || T.unchanged);
  }

  const pasts = new WeakMap();
  function drawChart(chart) {
    const to = Date.now();
    const from = to - HOURS * 36e5;
    const { points, bars } = pasts.get(chart) ?? {};
    const [start, middle] = chart.querySelectorAll(":scope > .axis > span");
    setText(start, clock.format(from));
    setText(middle, clock.format(to - (HOURS / 2) * 36e5));
    if (points) {
      if (chart.dataset.kind === "line") drawLine(chart, points, from, to);
      if (chart.dataset.kind === "band") drawBand(chart, points, from, to);
      if (chart.dataset.kind === "list") drawChanges(chart, points.filter((point) => point.at >= from || point === points[points.length - 1]));
    }
    if (bars) drawBars(chart, bars, from, to);
  }

  // Where a share of a chart's width falls: the time, the last reading by then, and the height of the drawn line there.
  function chartAt(scale, share) {
    const { from, to, low, span, readings, drawn } = scale;
    const at = Math.max(from + Math.min(1, Math.max(0, share)) * (to - from), drawn[0].at);
    const found = readings.findLast((point) => point.at <= at) ?? readings[0];
    const next = Math.max(drawn.findIndex((point) => point.at >= at), 0);
    const [a, b] = [drawn[Math.max(next - 1, 0)], drawn[next]];
    const value = b.at > a.at ? a.value + ((b.value - a.value) * (at - a.at)) / (b.at - a.at) : b.value;
    return { at, value: found.value, height: (value - low) / span };
  }
  // A finger on a line chart reads it: a thin line follows the finger, a dot sits on the line, and the head says what
  // it was and when. The reading starts once the finger rests a moment or moves sideways; a scroll before that ends it.
  const READ = { rest: 120, aside: 6 };
  let reading = null;
  function scrub(chart, x) {
    const scale = scales.get(chart);
    const svg = chart.querySelector(":scope > svg");
    if (!scale || !svg) return;
    const box = svg.getBoundingClientRect();
    const card = chart.getBoundingClientRect();
    const { at, value, height } = chartAt(scale, (x - box.left) / (box.width || 1));
    const line = chart.querySelector(".scrub-line");
    line.style.left = `${(box.left - card.left + ((at - scale.from) / (scale.to - scale.from)) * box.width).toFixed(1)}px`;
    line.style.top = `${(box.top - card.top).toFixed(1)}px`;
    line.style.height = `${box.height.toFixed(1)}px`;
    line.firstElementChild.style.top = `${((1 - height) * box.height).toFixed(1)}px`;
    const format = FORMATS[chart.dataset.format] || FORMATS.unit;
    setText(chart.querySelector(".at-value"), String(format(ha.entity(chart.dataset.chart) || { attributes: {} }, value)));
    setText(chart.querySelector(".at-time"), capital(stamp(at)));
  }
  const startReading = () => {
    if (!reading || reading.live) return;
    clearTimeout(reading.timer);
    reading.live = true;
    reading.chart.classList.add("scrubbing");
    scrub(reading.chart, reading.x);
  };
  const doneReading = (event) => {
    if (!reading || event.pointerId !== reading.pointer) return;
    clearTimeout(reading.timer);
    reading.chart.classList.remove("scrubbing");
    reading = null;
  };
  addEventListener("pointerdown", (event) => {
    const chart = event.target.closest?.(".chart[data-kind='line'] > svg")?.parentElement;
    if (!chart || !scales.has(chart) || editing() || event.button > 0 || !event.isPrimary || atEdge(event)) return;
    reading = { chart, pointer: event.pointerId, x: event.clientX, from: event.clientX, top: event.clientY, live: false };
    reading.timer = setTimeout(startReading, event.pointerType === "mouse" ? 0 : READ.rest);
  });
  addEventListener("pointermove", (event) => {
    if (!reading || event.pointerId !== reading.pointer) return;
    const across = Math.abs(event.clientX - reading.from);
    const along = Math.abs(event.clientY - reading.top);
    if (!reading.live && along > READ.aside && along > across) return doneReading(event);
    reading.x = event.clientX;
    if (reading.live) scrub(reading.chart, event.clientX);
    else if (across > READ.aside) startReading();
  });
  addEventListener("pointerup", doneReading);
  addEventListener("pointercancel", doneReading);

  let infoRender = 0;
  // A chart reads the past hours of its entity once it shows and again once that read is half an hour old; changes join
  // it as they come. On a page a chart is a holder the core fills, an empty element of the class chart whose data-chart
  // names the entity: a line, or with data-kind="band" the hours it was on, or with "list" its last changes.
  const AGAIN = 30 * 6e4;
  const readAt = new WeakMap();
  const loading = new WeakSet();
  function fillChart(holder) {
    const { chart: id, kind, format, attribute = "", word: active, none, states } = holder.dataset;
    const template = document.createElement("template");
    template.innerHTML = kind === "band" ? bandChart(id, "", { word: active, none, format, states, attribute })
      : kind === "list" ? listChart(id, "") : lineChart(id, "", { attribute, format: format || undefined });
    const made = template.content.firstElementChild;
    for (const { name, value } of made.attributes) if (name !== "class" && !holder.hasAttribute(name)) holder.setAttribute(name, value);
    holder.classList.add("chart");
    holder.replaceChildren(...made.childNodes);
  }
  function readPasts(charts) {
    const reads = new Map();
    const want = (chart, id, attribute, key) => {
      if (!reads.has(attribute)) reads.set(attribute, { ids: new Set(), takers: [] });
      reads.get(attribute).ids.add(id);
      reads.get(attribute).takers.push({ chart, id, key });
    };
    for (const chart of charts) {
      readAt.set(chart, Date.now());
      loading.add(chart);
      want(chart, chart.dataset.chart, chart.dataset.attribute || "", "points");
      if (chart.dataset.bars) want(chart, chart.dataset.bars, chart.dataset.barsAttribute || "", "bars");
    }
    for (const [attribute, { ids, takers }] of reads) {
      const asked = new Set(takers.map(({ chart }) => chart));
      ha.history([...ids], HOURS, attribute || undefined).then((past) => {
        asked.forEach((chart) => recovered(pastKey(chart)));
        for (const { chart, id, key } of takers) {
          const points = past[id] || [];
          grow(points, id, attribute);
          pasts.set(chart, { ...pasts.get(chart), [key]: points });
          if (chart.isConnected) drawChart(chart);
        }
      }, () => {
        for (const chart of asked) {
          failed(pastKey(chart));
          readAt.delete(chart);
          if (!pasts.get(chart)?.points) setText(chart.querySelector(".range"), T.noPast);
        }
      }).finally(() => {
        asked.forEach((chart) => loading.delete(chart));
        schedule();
      });
    }
  }
  const pastKey = (chart) => `past ${chart.dataset.chart} ${chart.dataset.attribute || ""}`;
  function charts(only) {
    const due = [];
    for (const chart of all("[data-chart]")) {
      const id = chart.dataset.chart;
      if (!chart.firstElementChild) {
        if (!exists(id)) continue;
        fillChart(chart);
      }
      const past = pasts.get(chart);
      const grown = past && (!only || only.has(id) || only.has(chart.dataset.bars))
        && [grow(past.points, id, chart.dataset.attribute), grow(past.bars, chart.dataset.bars, chart.dataset.barsAttribute)].some(Boolean);
      if (!chart.checkVisibility()) continue;
      const fresh = Date.now() - (readAt.get(chart) ?? -Infinity) < AGAIN;
      if (!fresh && !loading.has(chart) && !waiting(pastKey(chart))) due.push(chart);
      else if (past && (grown || !only || only.has(CLOCK))) drawChart(chart);
    }
    if (due.length) readPasts(due);
  }
  // The readings a chart shows, each { state, at }, once its past is read.
  const pastOf = (chart) => (pasts.get(chart)?.points ? [...pasts.get(chart).points] : null);

  // An attribute's value as the app gives its past.
  const attributeState = (entity, attribute) => {
    const value = entity.attributes[attribute];
    if (value === undefined || value === null) return entity.state === "unavailable" ? "unavailable" : "unknown";
    return typeof value === "object" ? JSON.stringify(value) : String(value);
  };
  function grow(points, id, attribute) {
    const entity = points && id ? ha.entity(id) : null;
    if (!entity) return false;
    const value = attribute ? attributeState(entity, attribute) : entity.state;
    const at = Date.parse(attribute ? entity.last_updated : entity.last_changed) || Date.now();
    const last = points[points.length - 1];
    if (last && last.state === value) return false;
    points.push({ state: value, at: Math.max(at, last ? last.at + 1 : at) });
    return true;
  }
  // Dials: a heater's ring, and a light's brightness, white and colour on scales. A finger turns the knob or slides along
  // a scale, minus and plus step, and so do the keyboard's keys; meanwhile the face shows large what will be set. A
  // heater hears of its target as the finger lets go or once the taps pause, a light already while the finger slides.
  // What a dial sends, the runtime shows ahead of Home Assistant; a refused change shakes the dial, and it shows what is.
  const RING = { size: 320, outer: 152, knob: 140, sweep: 270 };
  const QUIET = 700;
  const LIVE = 300;
  const ASIDE = 6;
  const COLOR_MODES = ["hs", "xy", "rgb", "rgbw", "rgbww"];
  const GONE = new Set(["unavailable", "unknown"]);
  const ringPoint = (share, radius) => {
    const turn = ((share - 0.5) * RING.sweep * Math.PI) / 180;
    return [RING.size / 2 + radius * Math.sin(turn), RING.size / 2 - radius * Math.cos(turn)];
  };
  // 1 right at a point, falling softly to 0 at the given distance.
  const bell = (distance, width) => (distance >= width ? 0 : (1 + Math.cos((Math.PI * distance) / width)) / 2);
  const shareOf = (value, r) => Math.min(1, Math.max(0, (value - r.low) / (r.high - r.low)));
  const snapped = (value, r) => Math.min(r.high, Math.max(r.low, Number((Math.round(value / r.stride) * r.stride).toFixed(2))));
  // The knob is drawn at the top and turned to its place.
  const knob = (share) => {
    const [x, y] = ringPoint(0.5, RING.knob);
    return `<g class="dial-knob" style="transform: rotate(${((share - 0.5) * RING.sweep).toFixed(2)}deg)">`
      + `<circle class="halo" cx="${x}" cy="${y}" r="20"/><circle class="dot" cx="${x}" cy="${y}" r="10"/></g>`;
  };
  const dialKey = (step, label, icon) => `<button class="round key" data-dial-step="${step}" aria-label="${esc(label)}">${svg(icon)}</button>`;

  // The heater's ring: a tick every half degree, longer every degree and every five. Around the knob the ticks swell
  // evenly and leave it a gap; up to it they take the tint, and where the room has yet to warm while it heats they pulse.
  // A dot marks the room's temperature: the dial's data-room sensor, else the heater's own reading.
  const TICK = { half: 9, whole: 13, five: 19, peak: 27, calm: 12, reach: 30, gap: 8.5, room: 116 };
  function heatReading(id, sensor) {
    const entity = exists(id) ? ha.entity(id) : null;
    const a = entity?.attributes ?? {};
    const stride = number(a.target_temp_step) || 0.5;
    const low = number(a.min_temp) ?? 7;
    const high = Math.max(number(a.max_temp) ?? 35, low + stride);
    const gone = !entity || GONE.has(entity.state);
    const value = number(a.temperature);
    const room = number(exists(sensor) ? ha.state(sensor) : a.current_temperature);
    return { state: entity?.state, action: a.hvac_action, low, high, stride, near: stride / 2, room, value, gone,
      resting: gone || entity.state === "off" || value === null };
  }
  function heatDial(id, name, room) {
    const r = heatReading(id, room);
    const every = r.high - r.low > 40 ? 1 : 0.5;
    const lines = [];
    for (let value = r.low; value <= r.high + 0.001; value += every) {
      const [x, y] = ringPoint(shareOf(value, r), RING.outer);
      lines.push(`<line data-value="${value.toFixed(1)}" x1="${x.toFixed(1)}" y1="${y.toFixed(1)}"/>`);
    }
    return `<div class="dial heat"${attributes({ "data-dial": id, "data-kind": "heat", "data-room": room })}>`
      + `<svg class="dial-scale" viewBox="0 0 ${RING.size} ${RING.size}" aria-hidden="true"><g class="dial-ticks">${lines.join("")}</g>`
      + `<circle class="dial-room" r="2.5" hidden/>${knob(r.resting ? 0.5 : shareOf(r.value, r))}</svg>`
      + `<div class="dial-face"><p class="dial-label"><span class="doing"></span><span class="where"></span></p>`
      + `<p class="dial-value"><span class="number"></span><span class="unit">°</span></p><p class="dial-note"></p></div>`
      + `<div class="dial-grip" role="slider" tabindex="0" aria-label="${esc(T.targetOf(name))}"></div>`
      + `<div class="dial-keys">${dialKey(-1, T.cooler, "minus")}${dialKey(1, T.warmer, "plus")}</div></div>`;
  }
  const tickLength = (value) => (Math.abs(value % 5) < 0.01 ? TICK.five : Math.abs(value % 1) < 0.01 ? TICK.whole : TICK.half);
  function paintHeat(holder, r, target, large) {
    holder.classList.toggle("resting", r.resting);
    holder.classList.toggle("cool", r.state === "cool" || r.action === "cooling");
    holder.classList.toggle("warming", !r.resting && r.action === "heating");
    const doing = r.gone ? word(r.state ?? "unavailable")
      : ["heating", "cooling"].includes(r.action) ? word(r.action) : ["off", "auto"].includes(r.state) ? word(r.state) : "";
    setText(holder.querySelector(".doing"), large ? T.goal : doing);
    setText(holder.querySelector(".where"), large ? "" : T.inside);
    const big = large ? target : r.room;
    setText(holder.querySelector(".dial-value .number"), big === null ? "–" : decimal.format(big));
    const unit = holder.querySelector(".dial-value .unit");
    if (unit.hidden !== (big === null)) unit.hidden = big === null;
    setText(holder.querySelector(".dial-note"), large ? (r.room === null ? "" : `${T.inside} ${temp(r.room)}`) : r.resting ? "" : T.target(temp(target)));
    const knobAt = r.resting || target === null ? null : shareOf(target, r);
    const roomAt = r.room === null || r.room < r.low || r.room > r.high ? null : shareOf(r.room, r);
    for (const line of holder.querySelectorAll(".dial-ticks line")) {
      const value = Number(line.dataset.value);
      const share = shareOf(value, r);
      const away = knobAt === null ? Infinity : Math.abs(share - knobAt) * RING.sweep;
      const lens = TICK.half + (TICK.peak - TICK.half) * bell(away, TICK.reach);
      const even = away <= TICK.calm ? 1 : bell(away - TICK.calm, TICK.reach - TICK.calm);
      const [x, y] = ringPoint(share, RING.outer - (tickLength(value) * (1 - even) + lens * even));
      let kind = "";
      let mix = 20 + 34 * bell(away, 72);
      if (away < TICK.gap) kind = "gap";
      else if (knobAt === null) {
        kind = roomAt !== null && share <= roomAt + 0.001 ? "near" : "";
        mix = kind ? 64 : 20;
      } else if (share <= knobAt + 0.001) {
        kind = roomAt !== null && share > roomAt + 0.001 ? "due" : "lit";
        mix = 42 + 58 * (knobAt ? share / knobAt : 1);
      }
      const drawn = `${x.toFixed(1)} ${y.toFixed(1)} ${kind} ${Math.round(mix)}`;
      if (line.dataset.drawn === drawn) continue;
      line.dataset.drawn = drawn;
      line.setAttribute("x2", x.toFixed(1));
      line.setAttribute("y2", y.toFixed(1));
      if (kind) line.setAttribute("class", kind);
      else line.removeAttribute("class");
      line.style.setProperty("--mix", `${Math.round(mix)}%`);
    }
    const dot = holder.querySelector(".dial-room");
    dot.toggleAttribute("hidden", roomAt === null);
    if (roomAt !== null) {
      const [x, y] = ringPoint(roomAt, TICK.room);
      dot.setAttribute("cx", x.toFixed(1));
      dot.setAttribute("cy", y.toFixed(1));
      dot.classList.toggle("under", knobAt !== null && Math.abs(roomAt - knobAt) * RING.sweep < TICK.calm + 4);
    }
    const share = target === null ? 0 : shareOf(target, r);
    const turned = `rotate(${((share - 0.5) * RING.sweep).toFixed(2)}deg)`;
    const ring = holder.querySelector(".dial-knob");
    if (ring.style.transform !== turned) ring.style.transform = turned;
    const grip = holder.querySelector(".dial-grip");
    const [left, top] = ringPoint(share, RING.knob).map((each) => `${((each / RING.size) * 100).toFixed(2)}%`);
    if (grip.style.left !== left) grip.style.left = left;
    if (grip.style.top !== top) grip.style.top = top;
  }

  // A light: its brightness large over a scale with a tick every five percent, longer every quarter, and below it the
  // key that switches it, with darker and brighter beside it. Off, a finger on the scale switches it on where it lands.
  // A light that cannot dim has only the key.
  const LINE = { every: 5, short: 12, long: 20, peak: 34, calm: 16, reach: 64, clear: 11, open: 18, width: 2.5 };
  function lightReading(id) {
    const entity = exists(id) ? ha.entity(id) : null;
    const a = entity?.attributes ?? {};
    const modes = Array.isArray(a.supported_color_modes) ? a.supported_color_modes : [];
    const on = entity?.state === "on";
    const brightness = number(a.brightness);
    const gone = !entity || GONE.has(entity.state);
    return { state: entity?.state, gone, on, dims: !modes.length || modes.some((mode) => mode !== "onoff"), low: 1, high: 100,
      stride: 1, near: 1.5, value: on ? (brightness === null ? 100 : Math.max(1, Math.round((brightness / 255) * 100))) : null, resting: gone };
  }
  const ticksOf = (tone) => Array.from({ length: 100 / LINE.every + 1 }, (_, i) => `<i data-at="${i * LINE.every}"${tone ? ` style="--tone: ${tone(i * LINE.every / 100)}"` : ""}></i>`).join("");
  const scaleOf = (label, tone) => `<div class="dimmer-scale" role="slider" tabindex="0" aria-label="${esc(label)}">`
    + `<div class="dimmer-ticks">${ticksOf(tone)}<span class="dimmer-knob"></span></div></div>`;
  function lightDial(id, name, { action, params }) {
    const { dims } = lightReading(id);
    return `<div class="dimmer${dims ? "" : " plain"}" data-dial="${esc(id)}" data-kind="light">`
      + `<div class="dimmer-face"><p class="dial-label"></p><p class="dial-value"><span class="number"></span><span class="unit">%</span></p>`
      + `<p class="dial-note"></p></div>${dims ? scaleOf(T.brightnessOf(name)) : ""}<div class="dimmer-keys">${dims ? dialKey(-1, T.darker, "minus") : ""}`
      + `<button class="round main"${attributes({ "data-entity": id, "data-action": action || "light.toggle", "data-params": params, "aria-label": T.power })}>${svg("power")}</button>`
      + `${dims ? dialKey(1, T.brighter, "plus") : ""}</div></div>`;
  }
  // Around the knob the ticks swell evenly and leave it a gap; further out the scale's rhythm returns.
  function tickShape(tick, away) {
    const lens = LINE.short + (LINE.peak - LINE.short) * bell(away, LINE.reach);
    const even = away <= LINE.calm ? 1 : bell(away - LINE.calm, LINE.reach - LINE.calm);
    const length = (Number(tick.dataset.at) % 25 ? LINE.short : LINE.long) * (1 - even) + lens * even;
    return { length, seen: Math.min(1, Math.max(0, (away - LINE.clear) / (LINE.open - LINE.clear))) };
  }
  function placeKnob(holder, at) {
    const place = at === null ? "" : String(at);
    if (holder.style.getPropertyValue("--at") !== place) holder.style.setProperty("--at", place);
  }
  function paintTicks(holder, at, lit) {
    const ticks = holder.querySelector(".dimmer-ticks");
    if (!ticks) return;
    const span = Math.max(ticks.clientWidth - LINE.width, 1);
    for (const tick of ticks.children) {
      if (tick.localName !== "i") continue;
      const share = Number(tick.dataset.at) / 100;
      const away = at === null ? Infinity : Math.abs(share - at) * span;
      const { length, seen } = tickShape(tick, away);
      const on = lit && at !== null && share <= at + 0.001;
      const mix = on ? 42 + 58 * (at ? share / at : 1) : 20 + 34 * bell(away, 160);
      const drawn = `${length.toFixed(1)} ${seen.toFixed(2)} ${on ? 1 : 0} ${Math.round(mix)}`;
      if (tick.dataset.drawn === drawn) continue;
      tick.dataset.drawn = drawn;
      tick.style.height = `${length.toFixed(1)}px`;
      tick.style.opacity = seen < 1 ? seen.toFixed(2) : "";
      tick.classList.toggle("lit", on);
      if (lit) tick.style.setProperty("--mix", `${Math.round(mix)}%`);
    }
  }
  function paintLight(holder, r, level, large) {
    const shown = !r.gone && r.dims && (r.on || large) && level !== null;
    holder.classList.toggle("lit", shown);
    holder.classList.toggle("resting", r.resting);
    setText(holder.querySelector(".dial-label"), shown ? T.brightness : "");
    setText(holder.querySelector(".dial-value .number"), r.gone ? "–" : shown ? whole.format(level) : word(r.on ? "on" : "off"));
    const unit = holder.querySelector(".dial-value .unit");
    if (unit.hidden !== !shown) unit.hidden = !shown;
    setText(holder.querySelector(".dial-note"), r.gone ? word(r.state ?? "unavailable") : "");
    const at = shown ? level / 100 : null;
    placeKnob(holder, at);
    paintTicks(holder, at, true);
  }

  // White and colour lie on scales like the brightness, each tick in its own tone and the knob in the chosen one. The
  // knob shows on the scale of the mode the light is in; a finger on the other scale switches the light over.
  const hueTone = (hue) => `hsl(${Math.round(hue)} 62% 56%)`;
  const HUES = [[15, 0], [40, 1], [70, 2], [160, 3], [195, 4], [250, 5], [290, 6], [345, 7], [360, 0]];
  const hueName = (hue) => T.colors[HUES.find(([upto]) => hue < upto)?.[1] ?? 0];
  const kelvinSaid = (kelvin) => {
    const index = kelvin < 2450 ? 0 : kelvin < 3350 ? 1 : kelvin < 4750 ? 2 : 3;
    return `${T.kelvins[index]} · ${Math.round(kelvin / 100) * 100} K`;
  };
  function toneReading(id, read) {
    const entity = exists(id) ? ha.entity(id) : null;
    const gone = !entity || GONE.has(entity.state);
    return { state: entity?.state, gone, resting: gone, on: entity?.state === "on", ...read(entity?.attributes ?? {}, entity?.state === "on") };
  }
  const whiteReading = (id) => toneReading(id, (a, on) => {
    const low = number(a.min_color_temp_kelvin) ?? 2000;
    const high = Math.max(number(a.max_color_temp_kelvin) ?? 6500, low + 100);
    const kelvin = number(a.color_temp_kelvin) ?? (number(a.color_temp) > 0 ? 1e6 / a.color_temp : null);
    const active = on && a.color_mode === "color_temp" && kelvin !== null;
    return { low, high, stride: 100, near: 80, value: active ? Math.min(high, Math.max(low, kelvin)) : null };
  });
  const hueReading = (id) => toneReading(id, (a, on) => {
    const [hue, saturation] = Array.isArray(a.hs_color) ? a.hs_color.map(Number) : [];
    const active = on && COLOR_MODES.includes(a.color_mode) && Number.isFinite(hue);
    return { low: 0, high: 359, stride: 1, near: 6, value: active ? Math.round(hue) % 360 : null, saturation: active ? saturation : null };
  });
  function toneScale(id, kind, label) {
    const r = DIALS[kind].read(id);
    return `<div class="dimmer tone" data-dial="${esc(id)}" data-kind="${kind}">`
      + `${scaleOf(label, (share) => DIALS[kind].tone(r.low + share * (r.high - r.low)))}</div>`;
  }
  const toneBlock = (title, scale, key) => `<section class="block" data-block="${key}"><div class="section-head"><h2>${esc(title)}</h2>`
    + `<span class="tone-value"></span></div>${scale}</section>`;
  function paintTone(holder, r, value, large) {
    const shown = !r.gone && value !== null && (r.value !== null || large);
    const kind = DIALS[holder.dataset.kind];
    holder.classList.toggle("lit", shown);
    holder.classList.toggle("resting", r.resting);
    setText(holder.closest(".block")?.querySelector(".tone-value"), shown ? kind.say(value) : "");
    const tone = shown ? kind.tone(value) : "";
    if (holder.style.getPropertyValue("--knob") !== tone) holder.style.setProperty("--knob", tone);
    const at = shown ? shareOf(value, r) : null;
    placeKnob(holder, at);
    paintTicks(holder, at, false);
  }

  const DIALS = {
    heat: {
      read: heatReading, paint: paintHeat, step: (r) => r.stride,
      say: (value) => (value === null ? word("off") : T.degreesSaid(decimal.format(value))),
      send: (id, value) => ha.call("climate.set_temperature", { temperature: value }, { entity_id: id }),
    },
    light: {
      read: lightReading, paint: paintLight, step: () => 5, live: true,
      say: (value) => (value === null ? word("off") : T.percentSaid(whole.format(value))),
      send: (id, value) => ha.call("light.turn_on", { brightness_pct: value }, { entity_id: id }),
    },
    white: {
      read: whiteReading, paint: paintTone, step: () => 100, page: () => 500, live: true, tone: (value) => rgb(whiteTone(value)),
      say: (value) => (value === null ? word("off") : kelvinSaid(value)),
      send: (id, value) => ha.call("light.turn_on", { color_temp_kelvin: Math.round(value) }, { entity_id: id }),
    },
    hue: {
      read: hueReading, paint: paintTone, step: () => 10, page: () => 30, live: true, tone: hueTone,
      say: (value) => (value === null ? word("off") : hueName(value)),
      apart: (a, b) => Math.min(Math.abs(a - b), 360 - Math.abs(a - b)),
      send: (id, value) => {
        const saturation = hueReading(id).saturation;
        return ha.call("light.turn_on", { hs_color: [value, saturation >= 25 ? saturation : 80] }, { entity_id: id });
      },
    },
  };
  const kindOf = (holder) => DIALS[holder.dataset.kind];
  const readingOf = (holder) => kindOf(holder).read(holder.dataset.dial, holder.dataset.room);
  const apart = (kind, a, b) => (kind.apart ? kind.apart(a, b) : Math.abs(a - b));
  // White and colour are one setting of a light: what one scale sends ends a turn the other still waits on.
  const rivalsOf = (holder) => (holder.classList.contains("tone")
    ? all(".dimmer.tone").filter((other) => other !== holder && other.dataset.dial === holder.dataset.dial) : []);

  // A turn in progress, for each dial: the value it shows, until when it shows it large, and when it last sent. Its last
  // value is where the entity is headed: what it was as the turn began, then what the turn sent.
  const turns = new WeakMap();
  const placing = new WeakSet();
  const touched = new Set();
  let painting = 0;
  const repaint = (holder) => {
    touched.add(holder);
    painting ||= requestAnimationFrame(() => {
      painting = 0;
      const due = [...touched];
      touched.clear();
      due.forEach((each) => each.isConnected && paintDial(each));
    });
  };
  function paintDial(holder) {
    const kind = kindOf(holder);
    const r = readingOf(holder);
    let turn = turns.get(holder);
    const now = performance.now();
    if (turn && !turn.held && !turn.timer && turn.sent && now > turn.large) {
      turns.delete(holder);
      turn = null;
    }
    const value = turn ? turn.value : r.value;
    const large = Boolean(turn) && (turn.held || Boolean(turn.timer) || now < turn.large);
    holder.classList.toggle("turning", Boolean(turn?.held));
    kind.paint(holder, r, value, large);
    const handle = holder.querySelector("[role='slider']");
    if (handle) {
      const said = { "aria-valuemin": r.low, "aria-valuemax": r.high, "aria-valuenow": value ?? "", "aria-valuetext": kind.say(value) };
      for (const [name, each] of Object.entries(said)) if (handle.getAttribute(name) !== String(each)) handle.setAttribute(name, String(each));
      handle.tabIndex = r.resting ? -1 : 0;
    }
    const [minus, plus] = holder.querySelectorAll("[data-dial-step]");
    if (minus) minus.disabled = r.resting || value === null || value <= r.low;
    if (plus) plus.disabled = r.resting || (value !== null && value >= r.high);
    // Only what changes after the first picture moves.
    if (!placing.has(holder)) {
      placing.add(holder);
      requestAnimationFrame(() => requestAnimationFrame(() => holder.classList.add("placed")));
    }
  }

  function sendTurn(holder, final = true) {
    const turn = turns.get(holder);
    if (!turn) return;
    const kind = kindOf(holder);
    const r = readingOf(holder);
    const now = performance.now();
    clearTimeout(turn.timer);
    turn.timer = 0;
    if (final) Object.assign(turn, { sent: true, large: now + SETTLE });
    if (number(turn.last) === null || apart(kind, turn.last, turn.value) >= r.near / 3) {
      turn.last = turn.value;
      turn.at = now;
      for (const other of rivalsOf(holder)) {
        clearTimeout(turns.get(other)?.timer);
        turns.delete(other);
        repaint(other);
      }
      kind.send(holder.dataset.dial, turn.value).catch(() => {
        turns.delete(holder);
        refuse(holder);
        repaint(holder);
      });
    }
    if (final) setTimeout(() => repaint(holder), SETTLE + 50);
    repaint(holder);
  }
  // Keys move the value at once and send it once they pause.
  function nudge(holder, value) {
    const r = readingOf(holder);
    if (r.resting) return;
    const turn = turns.get(holder) ?? { last: r.value };
    clearTimeout(turn.timer);
    turns.set(holder, { ...turn, value: snapped(value, r), held: false, sent: false, large: performance.now() + QUIET + SETTLE,
      timer: setTimeout(() => sendTurn(holder), QUIET) });
    repaint(holder);
  }
  const valueOf = (holder) => turns.get(holder)?.value ?? readingOf(holder).value;
  const dialOf = (element) => {
    const holder = element?.closest("[data-dial]");
    return holder && kindOf(holder) && !editing() ? holder : null;
  };
  addEventListener("click", (event) => {
    const key = event.target.closest?.("[data-dial-step]");
    const holder = dialOf(key);
    if (!holder || key.disabled) return;
    const kind = kindOf(holder);
    const r = readingOf(holder);
    const from = valueOf(holder) ?? 0;
    const by = kind.step(r);
    const down = Number(key.dataset.dialStep) < 0;
    // Steps larger than the dial's own land on whole steps.
    const to = by > r.stride ? (down ? Math.ceil(from / by) * by - by : Math.floor(from / by) * by + by) : from + (down ? -by : by);
    ha.haptic();
    nudge(holder, to);
  });
  // The light's key switches it, and the dial shows at once what is, not what was being set.
  addEventListener("click", (event) => {
    const holder = dialOf(event.target.closest?.("[data-action]"));
    if (!holder) return;
    clearTimeout(turns.get(holder)?.timer);
    turns.delete(holder);
    repaint(holder);
  });
  addEventListener("keydown", (event) => {
    const holder = dialOf(event.target.closest?.("[role='slider']"));
    if (!holder) return;
    const kind = kindOf(holder);
    const r = readingOf(holder);
    const from = valueOf(holder) ?? r.low;
    const page = kind.page?.(r) ?? (kind.step(r) > r.stride ? 10 : 1);
    const to = { ArrowUp: from + r.stride, ArrowRight: from + r.stride, ArrowDown: from - r.stride, ArrowLeft: from - r.stride,
      PageUp: from + page, PageDown: from - page, Home: r.low, End: r.high }[event.key];
    if (to === undefined) return;
    event.preventDefault();
    nudge(holder, to);
  });

  // A finger turns the knob around the ring; at the opening below it stays at the end it came from. On a scale a finger
  // that moves sideways takes the knob along, one that moves up or down scrolls the page, and a tap sets the value where
  // it lands. Let go or taken away by the system, the dial keeps the value where the finger was.
  let grasp = null;
  const scaleShare = (holder, x) => {
    const box = holder.querySelector(".dimmer-ticks").getBoundingClientRect();
    return Math.min(1, Math.max(0, (x - box.left - LINE.width / 2) / Math.max(box.width - LINE.width, 1)));
  };
  function ringShare(holder, event, before) {
    const box = holder.getBoundingClientRect();
    const angle = (Math.atan2(event.clientX - (box.left + box.width / 2), box.top + box.height / 2 - event.clientY) * 180) / Math.PI;
    if (Math.abs(angle) > RING.sweep / 2) return before < 0.5 ? 0 : 1;
    const share = angle / RING.sweep + 0.5;
    return Math.abs(share - before) > 0.5 ? null : share;
  }
  const valueAt = (r, share) => snapped(r.low + share * (r.high - r.low), r);
  function take(holder, value, last) {
    const turn = turns.get(holder) ?? { last };
    clearTimeout(turn.timer);
    turns.set(holder, { ...turn, value, held: true, timer: 0, sent: false, large: performance.now() + SETTLE });
    repaint(holder);
  }
  addEventListener("pointerdown", (event) => {
    const handle = event.target.closest?.(".dial-grip, .dimmer-scale");
    const holder = dialOf(handle);
    if (!holder || event.button > 0 || !event.isPrimary || atEdge(event)) return;
    const r = readingOf(holder);
    if (r.resting) return;
    const ring = handle.matches(".dial-grip");
    const value = valueOf(holder);
    grasp = { holder, handle, ring, pointer: event.pointerId, x: event.clientX, moving: ring, start: r.value,
      share: value === null ? 0 : shareOf(value, r) };
    if (!ring) return;
    event.preventDefault();
    handle.setPointerCapture?.(event.pointerId);
    take(holder, value ?? r.low, r.value);
  });
  addEventListener("pointermove", (event) => {
    if (!grasp || event.pointerId !== grasp.pointer) return;
    const { holder, handle, ring } = grasp;
    const kind = kindOf(holder);
    const r = readingOf(holder);
    if (!grasp.moving) {
      if (Math.abs(event.clientX - grasp.x) < ASIDE) return;
      grasp.moving = true;
      handle.setPointerCapture?.(event.pointerId);
      take(holder, valueOf(holder) ?? valueAt(r, scaleShare(holder, event.clientX)), grasp.start);
    }
    const share = ring ? ringShare(holder, event, grasp.share) : scaleShare(holder, event.clientX);
    if (share === null) return;
    if (ring) grasp.share = share;
    const value = valueAt(r, share);
    const turn = turns.get(holder);
    if (!turn || turn.value === value) return;
    const tick = (each) => Math.floor((shareOf(each, r) * 100) / LINE.every);
    if (ring || tick(turn.value) !== tick(value)) ha.haptic();
    turn.value = value;
    if (kind.live) {
      clearTimeout(turn.timer);
      const wait = turn.at === undefined ? 0 : LIVE - (performance.now() - turn.at);
      if (wait <= 0) sendTurn(holder, false);
      else turn.timer = setTimeout(() => sendTurn(holder, false), wait);
    }
    repaint(holder);
  });
  function letGoOfDial(event) {
    if (!grasp || event.pointerId !== grasp.pointer) return;
    const { holder, moving, start } = grasp;
    grasp = null;
    const ends = event.type === "pointerup";
    if (!moving) {
      if (!ends) return;
      take(holder, valueAt(readingOf(holder), scaleShare(holder, event.clientX)), start);
    }
    const turn = turns.get(holder);
    if (!turn) return;
    turn.held = false;
    if (ends) ha.haptic();
    sendTurn(holder);
  }
  addEventListener("pointerup", letGoOfDial);
  addEventListener("pointercancel", letGoOfDial);

  // A robot's ring shows its battery, while it cleans or pauses its progress. Its main key pauses it while it cleans,
  // sends it home after an error, and else starts it. The card's data-info lists its sensors: a battery, a share of
  // the work done, and a text such as the room it is in.
  const OUT = new Set(["cleaning", "paused", "returning"]);
  const VACUUM_KEYS = {
    pause: ["vacuum.pause", "pause", () => T.pause],
    dock: ["vacuum.return_to_base", "home", () => T.dock],
    start: ["vacuum.start", "start", (state) => (state === "paused" ? T.resume : T.clean)],
  };
  function vacuumReading(id, listed) {
    const entity = exists(id) ? ha.entity(id) : null;
    const state = entity?.state ?? "unavailable";
    const sensors = listed.filter(exists);
    const battery = sensors.find((each) => ha.attr(each, "device_class") === "battery");
    const progress = sensors.find((each) => each !== battery && ha.attr(each, "unit_of_measurement") === "%");
    const place = sensors.find((each) => domainOf(each) === "sensor" && number(ha.state(each)) === null
      && ha.attr(each, "device_class") !== "timestamp" && !GONE.has(ha.state(each)) && String(ha.state(each)).toLowerCase() !== "none");
    const charge = number(battery ? ha.state(battery) : entity?.attributes.battery_level);
    const done = ["cleaning", "paused"].includes(state) && progress ? number(ha.state(progress)) : null;
    return { state, gone: !entity || GONE.has(state), battery: charge, shows: done === null ? "battery" : "progress",
      value: done ?? charge, place: place && OUT.has(state) ? String(ha.state(place)) : "" };
  }
  function vacuumDial(id, sensors) {
    const [x1, y1] = ringPoint(0, RING.knob);
    const [x2, y2] = ringPoint(1, RING.knob);
    const arc = `M ${x1.toFixed(1)} ${y1.toFixed(1)} A ${RING.knob} ${RING.knob} 0 1 1 ${x2.toFixed(1)} ${y2.toFixed(1)}`;
    const marks = [0.25, 0.5, 0.75].map((share) => {
      const [x, y] = ringPoint(share, RING.knob - 20);
      return `<circle cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="1.5"/>`;
    }).join("");
    return `<div class="dial vacuum"${attributes({ "data-vacuum": id, "data-sensors": sensors.join(" ") })}>`
      + `<svg class="dial-scale" viewBox="0 0 ${RING.size} ${RING.size}" aria-hidden="true"><path class="dial-track" d="${arc}"/>`
      + `<path class="dial-fill" d="${arc}" pathLength="100"/><g class="dial-marks">${marks}</g></svg>`
      + `<div class="dial-face"><p class="dial-label"><span class="doing"></span><span class="where"></span></p>`
      + `<p class="dial-value"><span class="number"></span><span class="unit">%</span></p><p class="dial-note"></p></div>`
      + `<div class="dial-keys"><button class="round main" data-entity="${esc(id)}" data-action="vacuum.start" data-does="start">`
      + `${svg("play", "start")}${svg("pause", "pause")}${svg("home", "dock")}</button></div></div>`;
  }
  function paintVacuum(holder) {
    const id = holder.dataset.vacuum;
    const r = vacuumReading(id, listOf(holder.dataset.sensors));
    holder.classList.toggle("cleaning", r.state === "cleaning");
    holder.classList.toggle("low", r.shows === "battery" && r.battery !== null && r.battery < 20 && r.state !== "docked");
    holder.classList.toggle("error", r.state === "error");
    setText(holder.querySelector(".doing"), word(r.state));
    setText(holder.querySelector(".where"), r.place);
    setText(holder.querySelector(".dial-value .number"), r.value === null ? "–" : whole.format(r.value));
    const unit = holder.querySelector(".dial-value .unit");
    if (unit.hidden !== (r.value === null)) unit.hidden = r.value === null;
    const battery = r.battery === null ? T.battery : `${T.battery} ${percent(r.battery)}`;
    setText(holder.querySelector(".dial-note"), r.shows === "progress" ? `${T.progress} · ${battery}`
      : r.state === "docked" && r.battery !== null ? (r.battery >= 100 ? T.batteryFull : `${T.battery} · ${T.charging}`) : T.battery);
    const fill = holder.querySelector(".dial-fill");
    const offset = `${(100 - Math.min(100, Math.max(0, r.value ?? 0))).toFixed(2)}px`;
    if (fill.style.strokeDashoffset !== offset) fill.style.strokeDashoffset = offset;
    const main = holder.querySelector(".dial-keys .main");
    const does = r.state === "cleaning" ? "pause" : r.state === "error" ? "dock" : "start";
    const [action, feature, label] = VACUUM_KEYS[does];
    if (main.dataset.does !== does) main.dataset.does = does;
    if (main.dataset.action !== action) main.dataset.action = action;
    if (main.getAttribute("aria-label") !== label(r.state)) main.setAttribute("aria-label", label(r.state));
    main.hidden = !Object.values(VACUUM_KEYS).some(([, each]) => supports(id, each));
    main.disabled = r.gone || !supports(id, feature);
    if (!placing.has(holder)) {
      placing.add(holder);
      requestAnimationFrame(() => requestAnimationFrame(() => holder.classList.add("placed")));
    }
  }

  // Dials paint while the more-info view shows: each when its entities change, while it turns, or never painted yet.
  const dueDial = drawing();
  function dials(only) {
    if (html.dataset.view !== "info") return;
    for (const holder of all(".info [data-dial]")) {
      if (kindOf(holder) && (dueDial(holder, only, [holder.dataset.dial, holder.dataset.room]) || turns.has(holder))) paintDial(holder);
    }
    for (const holder of all(".info [data-vacuum]")) {
      if (dueDial(holder, only, [holder.dataset.vacuum, ...listOf(holder.dataset.sensors)])) paintVacuum(holder);
    }
  }

  function lightBlocks(state, entity) {
    const [id] = state.ids;
    const a = entity.attributes;
    const modes = Array.isArray(a.supported_color_modes) ? a.supported_color_modes : [];
    const parts = [block("", lightDial(id, state.name, { action: state.action, params: state.action ? state.params : undefined }), "dial")];
    if (modes.includes("color_temp")) parts.push(toneBlock(T.white, toneScale(id, "white", T.whiteOf(state.name)), "white"));
    if (modes.some((mode) => COLOR_MODES.includes(mode))) parts.push(toneBlock(T.color, toneScale(id, "hue", T.colorOf(state.name)), "color"));
    if (Array.isArray(a.effect_list) && a.effect_list.length) {
      parts.push(block(T.effect, chips(a.effect_list.slice(0, 12).map((effect) => chip({ id, action: "light.turn_on", params: { effect }, label: effect === "off" || effect === "None" ? T.noEffect : effect, match: { attribute: "effect", value: effect } }))), "effect"));
    }
    const members = Array.isArray(a.entity_id) ? a.entity_id.filter((member) => valid(member) && domainOf(member) === "light" && member !== id) : [];
    if (members.length) {
      parts.push(block(T.lamps, grid(members.slice(0, 16).map((member) => tileMarkup({
        id: member, info: true, tint: "lamp", icon: "bulb", name: nameOf(member, state.where), status: live(member, "light"),
        drag: "light", fill: true, wide: false, where: state.name,
      }))), "lamps"));
    }
    parts.push(block(T.history, bandChart(id, state.tint), "history"));
    return parts;
  }

  function toggleBlocks(state) {
    const [id] = state.ids;
    const domain = domainOf(id);
    const parts = [head(state, { action: `${domain}.toggle`, status: live(id, "state") })];
    if (domain === "automation") {
      parts.push(block(T.run, chips([chip({ id, action: "automation.trigger", label: T.runNow, icon: "play" })])
        + `<p class="hint">${live(`${id}:last_triggered`, "last")}</p>`, "run"));
    }
    parts.push(block(T.history, bandChart(id, state.tint), "history"));
    return parts;
  }

  function fanBlocks(state, entity) {
    const [id] = state.ids;
    const a = entity.attributes;
    const parts = [head(state, { icon: "fan", action: "fan.toggle", status: live(id, "fan"), drag: "fan" })];
    const size = number(a.percentage_step);
    const speeds = size ? Math.round(100 / size) : 0;
    const list = [];
    if (speeds >= 2 && speeds <= 6) {
      for (let i = 1; i <= speeds; i++) {
        const percentage = Math.min(100, Math.round(i * size));
        list.push(chip({ id, action: "fan.set_percentage", params: { percentage }, label: T.speedOf(i), match: { attribute: "percentage", value: percentage, near: size / 2 } }));
      }
    }
    if (list.length) parts.push(block(T.speed, chips(list), "speed"));
    if (typeof a.oscillating === "boolean") {
      parts.push(block(T.oscillate, grid([tileMarkup({
        tint: state.tint, icon: "fan", name: T.oscillate, status: live(`${id}:oscillating`, "yes"), press: true,
        extra: { "data-oscillate": id, "data-match": { attribute: "oscillating", value: true, of: id } },
      })]), "oscillate"));
    }
    if (Array.isArray(a.preset_modes) && a.preset_modes.length) {
      parts.push(block(T.mode, chips(a.preset_modes.map((mode) => chip({ id, action: "fan.set_preset_mode", params: { preset_mode: mode }, label: named(mode), match: { attribute: "preset_mode", value: mode } }))), "mode"));
    }
    parts.push(block(T.history, bandChart(id, state.tint), "history"));
    return parts;
  }

  const HEATING_MODES = new Set(["heat", "heat_cool", "auto"]);
  function climateBlocks(state, entity) {
    const [id, ...sensors] = state.ids;
    const a = entity.attributes;
    const present = sensors.filter(exists);
    const humid = (sensor) => ha.attr(sensor, "device_class") === "humidity";
    const warm = (sensor) => ha.attr(sensor, "device_class") === "temperature" || ["°C", "°F"].includes(ha.attr(sensor, "unit_of_measurement"));
    const warmth = present.find(warm);
    const parts = [block("", heatDial(id, state.name, warmth), "dial")];
    const modes = Array.isArray(a.hvac_modes) ? a.hvac_modes : [];
    if (modes.length > 1) {
      parts.push(block(T.operation, chips(modes.map((mode) => chip({ id, action: "climate.set_hvac_mode", params: { hvac_mode: mode }, label: word(mode), match: { state: mode } }))), "operation"));
    }
    const presets = Array.isArray(a.preset_modes) ? a.preset_modes : [];
    if (presets.length) {
      parts.push(block(T.preset, chips(presets.map((preset) => chip({ id, action: "climate.set_preset_mode", params: { preset_mode: preset }, label: named(preset), match: { attribute: "preset_mode", value: preset } }))), "preset"));
    }
    const heats = a.hvac_action !== undefined && modes.some((mode) => HEATING_MODES.has(mode));
    const bars = heats ? { id, attribute: "hvac_action", states: "heating preheating", word: T.heatedWord, none: T.neverHeated } : null;
    if (warmth) {
      parts.push(block(T.roomTemperature, lineChart(warmth, "heat", { bars }), "temperature"));
    } else if (number(a.current_temperature) !== null) {
      parts.push(block(T.roomTemperature, lineChart(id, "heat", { attribute: "current_temperature", format: "temp", bars }), "temperature"));
    } else if (bars) {
      parts.push(block(T.heatingTimes, bandChart(id, state.tint, { ...bars, changes: false }), "heating"));
    }
    for (const other of present.filter((sensor) => sensor !== warmth)) {
      const title = humid(other) ? T.roomHumidity : warm(other) ? T.roomTemperature : nameOf(other);
      parts.push(block(title, lineChart(other, humid(other) ? "air" : "heat"), "reading"));
    }
    return parts;
  }

  const PLAYER_KEYS = {
    previous: [["previous"], "media_previous_track", () => T.previous, () => svg("prev")],
    playPause: [["pause", "play"], "media_play_pause", () => T.playPause, () => svg("play", "when-paused") + svg("pause", "when-playing")],
    next: [["next"], "media_next_track", () => T.next, () => svg("next")],
  };
  function playerKey(id, kind, look) {
    const [features, action, label, icons] = PLAYER_KEYS[kind];
    if (!features.some((feature) => supports(id, feature))) return "";
    return `<button class="${look}" data-entity="${esc(id)}" data-action="media_player.${action}" aria-label="${esc(label())}">${icons()}</button>`;
  }

  function mediaBlocks(state, entity) {
    const [id, ...listed] = state.ids;
    const device = deviceOf(id);
    const control = controlOf(device);
    const a = ha.entity(device)?.attributes ?? entity.attributes;
    const keys = playerKey(control, "previous", "round") + playerKey(control, "playPause", "round main") + playerKey(control, "next", "round");
    const parts = [block("", `<div class="now" data-now="${esc(control)}"><span class="cover">${svg(a.device_class === "tv" ? "tv" : "music")}<img alt=""></span>`
      + `<span class="text"><span class="title"></span><span class="status"></span></span></div>`
      + `<div class="progress" data-playback="${esc(control)}" data-idle><span></span></div><div class="times" data-idle><span></span><span></span></div>`
      + (keys ? `<div class="transport">${keys}</div>` : ""), "now")];
    if (supports(device, "turnOn") || supports(device, "turnOff")) {
      parts.push(block("", grid([tileMarkup({ id: device, action: "media_player.toggle", tint: "media", icon: "power", name: T.power, status: live(device, "state") })]), "power"));
    }
    // A player can name the one that sets its volume, such as a sound bar for a TV, among its data-info; the row then
    // bears that player's name.
    const volume = listed.findLast((each) => domainOf(each) === "media_player" && number(ha.attr(each, "volume_level")) !== null)
      ?? (number(a.volume_level) !== null ? device : null);
    if (volume) {
      const own = volume === device;
      const name = own ? T.volume : String(friendly(volume));
      parts.push(block(T.volume, grid([levelRow({
        id: volume, tint: "media", icon: "volume", name, status: live(volume, "volume"), meter: true,
        drag: "volume", fill: true, extra: { "aria-label": own ? name : T.volumeOf(name) },
      })]), "volume"));
    }
    const sources = a.source_list;
    if (Array.isArray(sources) && sources.length > 1 && sources.length <= 16) {
      parts.push(block(T.source, chips(sources.map((source) => chip({ id: device, action: "media_player.select_source", params: { source }, label: source, match: { attribute: "source", value: source } }))), "sources"));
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
        return block(title, `<div class="chart ${esc(tint)}"><div class="head"><span class="value">${live(id, "when")}</span><span class="range">${live(id, "ago")}</span></div></div>`, "reading");
      }
      return block(title, numeric ? lineChart(id, tint) : listChart(id, tint), "reading");
    });
  }

  function binaryBlocks(state, entity) {
    const [id] = state.ids;
    const kind = entity.attributes.device_class;
    const [active, none] = OPENINGS.has(kind) ? [T.openWord, T.alwaysClosed] : DETECTIONS.has(kind) ? [T.detectedWord, T.neverDetected] : [T.onWord, T.alwaysOff];
    const format = OPENINGS.has(kind) ? "opening" : "binary";
    return [head(state, { status: live(id, format) }), block(T.history, bandChart(id, state.tint, { word: active, none, format }), "history")];
  }

  function coverBlocks(state, entity) {
    const [id] = state.ids;
    const positioned = supports(id, "position") && entity.attributes.current_position !== undefined;
    const keys = chips([
      supports(id, "open") && chip({ id, action: "cover.open_cover", label: T.open, icon: "up", match: { state: "open" } }),
      supports(id, "stop") && chip({ id, action: "cover.stop_cover", label: T.stop, icon: "stop" }),
      supports(id, "close") && chip({ id, action: "cover.close_cover", label: T.close, icon: "down", match: { state: "closed" } }),
    ]);
    return [
      head(state, {
        icon: "blinds", status: live(id, "cover"), drag: positioned ? "cover" : null, meter: positioned,
        extra: positioned ? { "aria-label": `${state.name} · ${T.position}` } : {},
      }, keys),
      block(T.history, bandChart(id, state.tint, { word: T.openWord, none: T.alwaysClosed, states: "open opening closing" }), "history"),
    ];
  }

  function lockBlocks(state) {
    const [id] = state.ids;
    const keys = chips([
      chip({ id, action: "lock.lock", label: T.lock, icon: "lock", match: { state: "locked" } }),
      chip({ id, action: "lock.unlock", label: T.unlock, icon: "unlock", match: { state: "unlocked" } }),
      supports(id, "open") && chip({ id, action: "lock.open", label: T.open, icon: "door", match: { state: "open" } }),
    ]);
    return [
      head(state, { icon: "lock", status: live(id, "state") }, keys),
      block(T.history, bandChart(id, state.tint, { word: T.unlockedWord, none: T.alwaysLocked, states: "unlocked open opening" }), "history"),
    ];
  }

  function vacuumBlocks(state, entity) {
    const [id, ...listed] = state.ids;
    const a = entity.attributes;
    const parts = [block("", vacuumDial(id, listed), "dial")];
    if (supports(id, "home")) {
      parts.push(block("", grid([tileMarkup({
        id, action: "vacuum.return_to_base", tint: state.tint, icon: "home", name: T.station, status: live(id, "state"),
        extra: { "data-match": { state: "docked" } },
      })]), "station"));
    }
    const speeds = Array.isArray(a.fan_speed_list) ? a.fan_speed_list.map(String) : [];
    if (supports(id, "fanSpeed") && speeds.length > 1) {
      parts.push(block(T.suction, chips(speeds.map((speed) => chip({
        id, action: "vacuum.set_fan_speed", params: { fan_speed: speed }, label: named(speed), match: { attribute: "fan_speed", value: speed },
      }))), "suction"));
    }
    for (const map of listed.filter((each) => domainOf(each) === "image")) {
      parts.push(block(T.map, `<figure class="map"><img data-camera="${esc(map)}" alt="${esc(T.mapOf(state.name))}"></figure>`, "map"));
    }
    parts.push(block(T.history, bandChart(id, state.tint, { word: T.outWord, none: T.neverOut, states: "cleaning returning" }), "history"));
    return parts;
  }

  function personBlocks(state) {
    const [id] = state.ids;
    const initial = esc(String(friendly(id)).trim().charAt(0).toUpperCase());
    return [
      block("", `<div class="now"><span class="portrait" data-person="${esc(id)}">${initial}<img alt=""></span>`
        + `<span class="text"><span class="title">${live(id, "state")}</span><span class="status">${live(id, "since")}</span></span></div>`, "now"),
      block(T.atHome, bandChart(id, state.tint, { word: T.homeWord, none: T.neverHome, states: "home" }), "history"),
    ];
  }

  function sceneBlocks(state) {
    const [id] = state.ids;
    return [
      block("", grid([tileMarkup({ id, action: "scene.turn_on", tint: state.tint, icon: "bulb", name: T.turnOn, status: live(id, "last") })]), "head"),
      `<section class="block" data-block="lamps" data-scene-lamps="${esc(id)}" hidden></section>`,
    ];
  }

  function weatherBlocks(state) {
    const [id] = state.ids;
    return [
      head(state, { icon: WEATHER[ha.state(id)] || "cloud", status: live(id, "weather"), extra: { "data-weather": id } }),
      block(T.nextDays, `<div class="days" data-forecast="${esc(id)}"></div>`, "forecast"),
      block(T.now, grid([
        tileMarkup({ id, tint: "air", icon: "drop", name: T.classes.humidity, status: live(`${id}:humidity`, "pct"), wide: false }),
        tileMarkup({ id, tint: "air", icon: "wind", name: T.wind, status: live(id, "wind"), wide: false }),
        tileMarkup({ id, tint: "air", icon: "partly", name: T.clouds, status: live(`${id}:cloud_coverage`, "pct"), wide: false }),
        tileMarkup({ id, tint: "air", icon: "gauge", name: T.classes.pressure, status: live(id, "pressure"), wide: false }),
      ]), "now"),
    ];
  }

  function calendarBlocks(state) {
    const [id] = state.ids;
    return [
      head(state, { icon: "calendar", status: live(id, "event") }),
      `<section class="block" data-block="events" data-events="${esc(id)}" hidden><div class="section-head"><h2>${esc(T.nextWeeks)}</h2></div><div class="grid"></div></section>`,
    ];
  }

  function todoBlocks(state) {
    return [block("", `<div class="todo" data-todo="${esc(state.ids[0])}" data-done></div>`, "list")];
  }

  function counterBlocks(state) {
    const [id] = state.ids;
    return [head(state, { status: live(id, "raw") }, chips([
      chip({ id, action: "counter.decrement", label: T.less, icon: "minus" }),
      chip({ id, action: "counter.increment", label: T.more, icon: "plus" }),
      chip({ id, action: "counter.reset", label: T.reset, icon: "restart" }),
    ]))];
  }

  function timerBlocks(state) {
    const [id] = state.ids;
    return [head(state, { icon: "clock", status: live(id, "timer") }, chips([
      chip({ id, action: "timer.start", label: T.start, icon: "play" }),
      chip({ id, action: "timer.pause", label: T.pause, icon: "pause" }),
      chip({ id, action: "timer.cancel", label: T.cancel, icon: "close" }),
    ]))];
  }

  function selectBlocks(state) {
    const [id] = state.ids;
    return [head(state, { status: live(id, "raw") }), block(T.choice, `<div class="chips" data-options="${esc(id)}"></div>`, "options")];
  }

  function scriptBlocks(state) {
    const [id] = state.ids;
    return [head(state, { icon: "play", action: "script.turn_on", status: live(`${id}:last_triggered`, "last") })];
  }

  function scheduleBlocks(state) {
    const [id] = state.ids;
    return [
      head(state, { status: live(id, "state") }, `<p class="hint">${esc(T.nextChange)}${live(`${id}:next_event`, "when")}</p>`),
      block(T.history, bandChart(id, state.tint), "history"),
    ];
  }

  function plainBlocks(state) {
    const [id] = state.ids;
    return [head(state, { status: live(id, "state") }), block(T.history, listChart(id, state.tint), "history")];
  }

  // Each block of a more-info view carries its key in data-block, by which a part drops or replaces it; the head block
  // holds the entity's tile and what the view puts right under it, such as a cover's keys.
  const BUILDERS = {
    light: lightBlocks, switch: toggleBlocks, input_boolean: toggleBlocks, automation: toggleBlocks, humidifier: toggleBlocks,
    siren: toggleBlocks, fan: fanBlocks, climate: climateBlocks, media_player: mediaBlocks, sensor: sensorBlocks,
    number: sensorBlocks, binary_sensor: binaryBlocks, cover: coverBlocks, lock: lockBlocks, vacuum: vacuumBlocks,
    person: personBlocks, scene: sceneBlocks, weather: weatherBlocks, calendar: calendarBlocks, counter: counterBlocks,
    timer: timerBlocks, input_select: selectBlocks, select: selectBlocks, script: scriptBlocks, schedule: scheduleBlocks,
    todo: todoBlocks,
  };

  function renderInfo() {
    const section = document.querySelector(".info");
    if (!section) return;
    const state = readInfo();
    if (!state) {
      location.replace("#");
      return;
    }
    const spec = specOf(state);
    const token = ++infoRender;
    shown = spec.ids;
    setText(section.querySelector(".info-where"), spec.where || viewTitle(state.from));
    setText(section.querySelector(".info-name"), spec.name);
    const body = section.querySelector(".info-body");
    const [id] = spec.ids;
    const entity = ha.entity(id);
    body.innerHTML = entity
      ? (BUILDERS[domainOf(id)] || plainBlocks)(spec, entity).filter(Boolean).join("")
      : `<p class="hint" data-missing>${esc(T.missing)}</p>`;
    body.querySelector("[data-carry]")?.replaceWith(...spec.status.childNodes);
    all("[data-todo]", body).forEach((holder) => readTodo(holder.dataset.todo));
    sceneLamps(body, token, spec);
    events(body, token);
    render();
  }

  function sceneLamps(body, token, { where, name }) {
    const holder = body.querySelector("[data-scene-lamps]");
    if (!holder) return;
    const id = holder.dataset.sceneLamps;
    ha.scene(id).then((entities) => {
      if (token !== infoRender || !entities) return;
      const lamps = Object.keys(entities).filter((member) => valid(member) && domainOf(member) === "light");
      if (!lamps.length) return;
      holder.innerHTML = `<div class="section-head"><h2>${esc(T.sceneLamps)}</h2></div>${grid(lamps.map((member) => tileMarkup({
        id: member, action: "light.toggle", tint: "lamp", icon: "bulb", name: nameOf(member, where), status: live(member, "light"),
        drag: "light", fill: true, wide: false, where: name,
      })))}`;
      holder.hidden = false;
      schedule();
    }, () => {});
  }

  function events(body, token) {
    const holder = body.querySelector("[data-events]");
    if (!holder) return;
    const id = holder.dataset.events;
    ha.call("calendar.get_events", { duration: { days: 14 } }, { entity_id: id }).then((answer) => {
      if (token !== infoRender) return;
      const list = answer?.[id]?.events || [];
      if (!list.length) return;
      holder.querySelector(".grid").innerHTML = list.slice(0, 12).map((event) => {
        const start = moment(event.start);
        const allDay = /^\d{4}-\d{2}-\d{2}$/.test(String(event.start));
        const at = isNaN(start) ? "" : allDay ? `${date.format(start)}, ${T.allDay}` : when(event.start);
        return `<div class="tile wide media">${svg("calendar")}<span class="text"><span class="name">${esc(event.summary || T.event)}</span><span class="status">${esc(at)}</span></span></div>`;
      }).join("");
      holder.hidden = false;
    }, () => {});
  }

  // A change to an item shows at once and holds until a read that began after its call came back; a tick holds at least
  // SHOWN long, so that it shows where it was tapped before its row moves. A change Home Assistant refuses goes at once
  // and its row shakes.
  const todos = new Map();
  const SHOWN = 1000;
  const todoOf = (id) => {
    if (!todos.has(id)) todos.set(id, { items: null, state: undefined, reads: 0, seen: 0, reading: false, again: false, broken: false, pending: new Set() });
    return todos.get(id);
  };
  const keyOf = (item) => String(item.uid ?? item.summary ?? "");
  let editor = null;
  const fillLists = (id) => all(`[data-todo="${CSS.escape(id)}"]`).forEach(fillTodo);
  function todoLists() {
    for (const holder of all("[data-todo]")) {
      const id = holder.dataset.todo;
      if (!valid(id)) continue;
      if (!holder.querySelector(".todo-open")) fillTodo(holder);
      const list = todos.get(id);
      const state = ha.state(id);
      if (!list || (list.broken ? !waiting(`todo ${id}`) : state !== undefined && state !== list.state)) readTodo(id);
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
      const items = answer?.[id]?.items;
      list.items = Array.isArray(items) ? items.filter((item) => item && typeof item === "object") : [];
      list.broken = false;
      recovered(`todo ${id}`);
      list.seen = turn;
      settleTodo(id);
    }, () => {
      list.broken = true;
      failed(`todo ${id}`);
    }).finally(() => {
      list.reading = false;
      if (list.again) {
        list.again = false;
        readTodo(id);
      }
    });
  }
  function settleTodo(id) {
    const list = todoOf(id);
    for (const change of list.pending) if (change.shown && list.seen > change.turn) list.pending.delete(change);
    fillLists(id);
  }
  // to is how the item shows meanwhile: a status and the part of the list it stays in, a summary, or gone.
  function changeItem(id, key, to, action, data = {}, hold = 0) {
    const list = todoOf(id);
    const change = { key, to, turn: Infinity, shown: !hold };
    list.pending.add(change);
    if (hold) {
      setTimeout(() => {
        change.shown = true;
        settleTodo(id);
      }, hold);
    }
    fillLists(id);
    ha.call(`todo.${action}`, { item: key, ...data }, { entity_id: id }).then(() => {
      change.turn = list.reads;
    }, () => {
      list.pending.delete(change);
      fillLists(id);
      all(`[data-todo="${CSS.escape(id)}"] [data-key="${CSS.escape(key)}"]`).filter((row) => !leaving.has(row)).forEach(refuse);
    }).finally(() => readTodo(id));
  }
  const markups = new WeakMap();
  const leaving = new WeakSet();
  const fold = (row, opening) => {
    const frames = [
      { height: `${row.offsetHeight}px`, overflow: "hidden" },
      { height: 0, minHeight: 0, paddingTop: 0, paddingBottom: 0, marginTop: 0, marginBottom: `-${getComputedStyle(row.parentElement).rowGap}`, opacity: 0, overflow: "hidden" },
    ];
    return row.animate(opening ? frames.reverse() : frames, { ...FADE, fill: opening ? "none" : "forwards" });
  };
  function put(element, markup) {
    if (markups.get(element) === markup) return;
    const calm = markups.has(element) && !lessMotion.matches;
    markups.set(element, markup);
    const name = (child) => (child.dataset.key === undefined ? child.tagName + child.className : `#${child.dataset.key}`);
    const old = new Map([...element.children].map((child) => [name(child), child]));
    const template = document.createElement("template");
    template.innerHTML = markup;
    const fresh = [];
    const children = [...template.content.children].map((child) => {
      const kind = name(child);
      const same = old.get(kind);
      old.delete(kind);
      markups.set(child, child.outerHTML);
      // A child that comes back while it folds away takes the place of its fold.
      if (same && !leaving.has(same) && markups.get(same) === markups.get(child)) return same;
      if (same) same.replaceWith(child);
      else fresh.push(child);
      return child;
    });
    for (const child of [...element.children]) {
      if (leaving.has(child) || children.includes(child)) continue;
      if (!calm) {
        child.remove();
        continue;
      }
      leaving.add(child);
      fold(child, false).finished.then(() => child.remove(), () => child.remove());
    }
    let at = element.firstElementChild;
    for (const child of children) {
      while (at && leaving.has(at)) at = at.nextElementSibling;
      // The others move around a child that holds the focus, as moving it would take the focus and the keyboard away.
      if (child === at || child.contains(document.activeElement)) at = child.nextElementSibling;
      else element.insertBefore(child, at);
    }
    if (calm) fresh.forEach((child) => fold(child, true));
  }
  function fillTodo(holder) {
    const id = holder.dataset.todo;
    const list = todoOf(id);
    if (!holder.querySelector(".todo-open")) {
      holder.innerHTML = `<div class="todo-open"></div><label class="search todo-add" hidden>${svg("plus")}`
        + `<input type="text" placeholder="${esc(T.addItem)}" enterkeyhint="enter" autocomplete="off"></label>`
        + (holder.hasAttribute("data-done") ? `<div class="todo-done"></div>` : "");
    }
    const add = holder.querySelector(".todo-add");
    add.hidden = !supports(id, "create");
    add.lastElementChild.setAttribute("aria-label", `${friendly(id)}, ${T.addItem}`);
    if (!list.items) return;
    let edited = editor?.holder === holder ? editor : null;
    // An item stays in its part of the list, and among the rows that show, while its text is edited.
    const items = list.items.map((item) => {
      const key = keyOf(item);
      const shown = { ...item, key, part: item.status };
      for (const change of list.pending) if (change.key === key) Object.assign(shown, change.to);
      if (key === edited?.key) shown.part = edited.part;
      return shown;
    }).filter((item) => !item.gone);
    if (edited && !items.some((item) => item.key === edited.key)) edited = editor = null;
    const open = items.filter((item) => item.part !== "completed");
    const finished = items.filter((item) => item.part === "completed");
    const most = Number(holder.dataset.most) || Infinity;
    const updates = supports(id, "update");
    const check = (text, off) => `<button class="check" role="checkbox" aria-checked="false" aria-label="${esc(text)}"${off ? " disabled" : ""}>${svg("check")}</button>`;
    const row = (item) => (item.key === edited?.key
      ? `<div class="todo-item editing" data-key="${esc(item.key)}">${check(edited.text)}<input class="name" type="text" value="${esc(edited.text)}"`
        + ` aria-label="${esc(edited.text)}" enterkeyhint="done" autocomplete="off"${updates ? "" : " readonly"}>`
        + `${supports(id, "delete") ? `<button class="round" aria-label="${esc(T.removeItem)}">${svg("trash")}</button>` : ""}</div>`
      : `<div class="todo-item" data-key="${esc(item.key)}">${check(item.summary, !updates)}<span class="name">${esc(item.summary)}</span></div>`);
    const listed = open.filter((item, index) => index < most || item.key === edited?.key);
    put(holder.querySelector(".todo-open"), listed.map(row).join("")
      + (open.length > listed.length ? `<button class="todo-more" data-entity="${esc(id)}" data-info data-name="${esc(friendly(id))}">${esc(T.moreItems(open.length - listed.length))}</button>` : "")
      + (open.length ? "" : `<p class="hint">${esc(T.allDone)}</p>`));
    const done = holder.querySelector(".todo-done");
    if (done) put(done, finished.length ? `<h3>${esc(T.finished)}</h3>${finished.map(row).join("")}` : "");
    const statuses = new Map(items.map((item) => [item.key, item.status]));
    for (const element of all("[data-key]", holder).filter((each) => !leaving.has(each))) {
      const checked = statuses.get(element.dataset.key) === "completed";
      element.classList.toggle("done", checked);
      element.querySelector(".check").setAttribute("aria-checked", String(checked));
    }
  }

  // An item is finished or opened again with its check and edited with a tap elsewhere on it. Enter or leaving the field,
  // also with its view, keeps a changed text; Escape does not.
  const editable = (id) => supports(id, "update") || supports(id, "delete");
  const fieldOf = ({ holder, key }) => holder.querySelector(`.todo-item.editing[data-key="${CSS.escape(key)}"] input`);
  const editedRow = (node) => {
    const row = editor && node?.closest?.(".todo-item.editing");
    return row?.isConnected && !leaving.has(row) ? row : null;
  };
  function edit(row) {
    if (editor) stopEditing(true);
    const holder = row.closest("[data-todo]");
    editor = { holder, key: row.dataset.key, text: row.querySelector(".name").textContent, part: row.closest(".todo-done") ? "completed" : "needs_action" };
    fillTodo(holder);
    const field = fieldOf(editor);
    field.focus();
    field.setSelectionRange(field.value.length, field.value.length);
  }
  function stopEditing(keep) {
    const { holder, key, text } = editor;
    const typed = fieldOf(editor)?.value.trim();
    editor = null;
    if (keep && typed && typed !== text) changeItem(holder.dataset.todo, key, { summary: typed }, "update_item", { rename: typed });
    else fillTodo(holder);
  }
  document.addEventListener("click", (event) => {
    const row = event.target.closest?.(".todo-item");
    const holder = row?.closest("[data-todo]");
    if (!holder || editing() || leaving.has(row)) return;
    const id = holder.dataset.todo;
    if (row.classList.contains("editing")) {
      if (!event.target.closest(".round")) return;
      editor = null;
      ha.haptic();
      changeItem(id, row.dataset.key, { gone: true }, "remove_item");
      return;
    }
    if (!event.target.closest(".check")) {
      if (editable(id)) edit(row);
      return;
    }
    const check = row.querySelector(".check");
    if (check.disabled) return;
    const status = check.getAttribute("aria-checked") === "true" ? "needs_action" : "completed";
    ha.haptic();
    changeItem(id, row.dataset.key, { status, part: row.closest(".todo-done") ? "completed" : "needs_action" }, "update_item", { status }, SHOWN);
  });
  document.addEventListener("focusout", (event) => {
    const row = editedRow(event.target);
    if (row && !row.contains(event.relatedTarget)) stopEditing(true);
  });
  document.addEventListener("keydown", (event) => {
    if (!editedRow(event.target) || event.isComposing) return;
    if (event.key === "Escape" || (event.key === "Enter" && event.target.matches("input"))) {
      event.preventDefault();
      stopEditing(event.key === "Enter");
    }
  });
  addEventListener("malu-view", () => {
    if (editor) stopEditing(true);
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

  // A key or tile with data-match is on while its entity, or the one "of" names, is as the match says: in a state, with
  // an attribute's value, or with a number near a value. Words match in any case; a match that does not parse never holds.
  // Where "of" names another entity than the element's own, the element shows that entity missing or unavailable.
  const matches = new WeakMap();
  const matchOf = (element) => {
    const text = element.dataset.match;
    if (matches.get(element)?.text !== text) {
      let match = null;
      try {
        match = JSON.parse(text);
      } catch {
        match = null;
      }
      matches.set(element, { text, match: match && typeof match === "object" && !Array.isArray(match) ? match : null });
    }
    return matches.get(element).match;
  };
  const plain = (value) => ["string", "number", "boolean"].includes(typeof value);
  const same = (value, wanted) => value === wanted
    || (plain(value) && plain(wanted) && String(value).toLowerCase() === String(wanted).toLowerCase());
  function chosenNow(element, match = matchOf(element)) {
    const id = match?.of || element.dataset.entity;
    const entity = valid(id) ? ha.entity(id) : null;
    if (!entity) return false;
    if (match.state !== undefined) return same(entity.state, match.state);
    const value = entity.attributes[match.attribute];
    if (match.near === undefined) return same(value, match.value);
    return entity.state === "on" && number(value) !== null && Math.abs(Number(value) - Number(match.value)) <= Number(match.near);
  }
  const dueMatch = drawing();
  function matched(only) {
    for (const element of document.querySelectorAll("[data-match]")) {
      const match = matchOf(element);
      const of = match?.of;
      if (!dueMatch(element, only, [of || element.dataset.entity])) continue;
      showChosen(element, Boolean(match) && chosenNow(element, match));
      if (!of || element.hasAttribute("data-entity")) continue;
      const state = !exists(of) ? "missing" : ha.state(of) === "unavailable" ? "unavailable" : null;
      if (state === null) element.removeAttribute("data-state");
      else if (element.getAttribute("data-state") !== state) element.setAttribute("data-state", state);
    }
  }
  // A more-info view is drawn again once its entity is there, and a player's once its twin starts or stops playing.
  function refreshInfo(only) {
    if (html.dataset.view !== "info") return;
    const now = document.querySelector(".info-body [data-now]")?.dataset.now;
    if ((document.querySelector(".info-body > [data-missing]") && exists(shown?.[0])) || (now && controlOf(now) !== now)) {
      renderInfo();
      return;
    }
    nowPlaying(only);
  }

  function mediaLines(entity) {
    const a = entity.attributes;
    const name = String(friendly(entity.entity_id));
    const app = a.app_name && appName(a.app_name);
    const title = String(a.media_title || app || a.source || name);
    const second = [a.media_title && (a.media_artist || a.media_album_artist || a.media_series_title), app, a.source, name]
      .map((text) => String(text || "").trim()).find((text) => text && text !== title);
    return [title, second || word(entity.state)];
  }
  const dueNow = drawing();
  function nowPlaying(only) {
    for (const now of all("[data-now]")) {
      const id = now.dataset.now;
      if (!dueNow(now, only, [id])) continue;
      const entity = valid(id) ? ha.entity(id) : null;
      const [title, second] = entity ? mediaLines(entity) : ["–", String(friendly(id))];
      setText(now.querySelector(".title"), title);
      setText(now.querySelector(".status"), second);
      setPicture(now.querySelector(".cover img"), entity && cover(entity.attributes));
    }
  }

  function timeline(id) {
    if (!valid(id)) return null;
    const state = ha.state(id);
    const duration = number(ha.attr(id, "media_duration"));
    let position = number(ha.attr(id, "media_position"));
    if (!(duration > 0) || position === null || !PLAYING.has(state)) return null;
    const since = Date.parse(ha.attr(id, "media_position_updated_at"));
    if (state === "playing" && since) position += (Date.now() - since) / 1000;
    position = Math.min(duration, Math.max(0, position));
    return { id, duration, position, done: position / duration, running: state === "playing" };
  }
  // A playback bar runs on its own to the end of its title; times beside it step each second while they are in view. It
  // comes last, after the parts that build bars.
  let ticking = 0;
  function progress() {
    let running = false;
    for (const bar of all("[data-playback]")) {
      const id = bar.dataset.playback;
      const line = timeline(id);
      const seen = !away(bar);
      runProgress(bar, id, barMoves(bar), seen);
      const times = bar.nextElementSibling?.matches(".times") ? bar.nextElementSibling : null;
      if (!times) continue;
      if (times.hasAttribute("data-idle") !== !line) times.toggleAttribute("data-idle", !line);
      if (!line || !seen) continue;
      running ||= line.running;
      setText(times.firstElementChild, playtime(line.position));
      setText(times.lastElementChild, playtime(line.duration));
    }
    if (running && !ticking) ticking = setInterval(progress, 1000);
    if (!running && ticking) {
      clearInterval(ticking);
      ticking = 0;
    }
  }
  // A bar with nothing to show is data-idle; while it moves, it runs on its own to the end of the title.
  const runs = new WeakMap();
  function runProgress(holder, id, moves, moving = true) {
    const line = timeline(id);
    const run = runs.get(holder);
    if (holder.hasAttribute("data-idle") !== !line) holder.toggleAttribute("data-idle", !line);
    if (!line || !moving) {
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
    const animations = moves(line.done, to).filter(([element]) => element.animate).map(([element, frames]) => element.animate(frames, timing));
    runs.set(holder, { id: line.id, duration: line.duration, running: line.running, from: line.done, start: performance.now(), animations });
  }
  const barMoves = (bar) => (from, to) => [[bar.firstElementChild, [{ transform: `scaleX(${from})` }, { transform: `scaleX(${to})` }]]];

  // A group's leader: the member that reports group_role master, else the first of group_members.
  const leaderOf = (id) => {
    const members = ha.attr(id, "group_members");
    if (!Array.isArray(members) || members.length < 2 || !members.includes(id)) return id;
    const present = members.filter(exists);
    return present.find((member) => String(ha.attr(member, "group_role")).toLowerCase() === "master") ?? present[0] ?? id;
  };
  // A speaker can have a twin, Music Assistant's player of the same device, which its row among the speakers names with
  // data-twin. While the twin plays from its queue, the twin is what plays; the device keeps its volume and sources.
  let twins = null;
  const pairs = () => {
    if (twins) return twins;
    twins = { of: new Map(), device: new Map() };
    for (const row of all("[data-speaker][data-twin]")) {
      const { speaker, twin } = row.dataset;
      if (!valid(speaker) || !valid(twin) || speaker === twin) continue;
      twins.of.set(speaker, twin);
      twins.device.set(twin, speaker);
    }
    return twins;
  };
  const twinOf = (device) => pairs().of.get(device) ?? null;
  const deviceOf = (id) => pairs().device.get(id) ?? id;
  const SOUNDING = new Set(["playing", "paused", "buffering"]);
  function controlOf(id) {
    const device = deviceOf(id);
    const twin = twinOf(device);
    if (!twin || !SOUNDING.has(ha.state(twin))) return device;
    const app = ha.attr(twin, "app_id");
    const source = ha.attr(twin, "source");
    const queue = (app === undefined && source === undefined) || app === "music_assistant" || /^music assistant/i.test(String(source ?? ""));
    return queue ? twin : device;
  }
  // A playing speaker's tile shows its cover: small in the place of its icon, and faintly over the whole tile. Sliders,
  // source keys and the more-info view's own tiles stay as they are.
  const dueArt = drawing();
  function tileCovers(only) {
    for (const tile of all(".tile[data-entity^='media_player.']:not([data-drag], [data-match])")) {
      const id = tile.dataset.entity;
      const device = deviceOf(id);
      if (tile.closest(".info") || away(tile)) continue;
      if (!dueArt(tile, only, [id, device, twinOf(device)])) continue;
      const control = controlOf(device);
      const picture = ha.state(control) === "playing" ? cover(ha.entity(control).attributes) ?? cover(ha.entity(id)?.attributes ?? {}) : null;
      let thumb = tile.querySelector(":scope > .thumb");
      if (picture && !thumb) {
        thumb = document.createElement("span");
        thumb.className = "thumb";
        thumb.setAttribute("aria-hidden", "true");
        thumb.innerHTML = '<img alt="">';
        tile.prepend(thumb);
      }
      if (!thumb) continue;
      setPicture(thumb.firstElementChild, picture);
      const shown = thumb.firstElementChild.getAttribute("src");
      const look = shown ? `url(${JSON.stringify(new URL(shown, location.href).href)})` : "";
      if (tile.style.getPropertyValue("--cover") === look) continue;
      if (look) tile.style.setProperty("--cover", look);
      else tile.style.removeProperty("--cover");
    }
  }

  step(values, "values");
  step(labels, "values");
  step(counts, "values");
  step(forecast, "views");
  step(todoLists, "views");
  step(optionChips, "views");
  step(matched, "views");
  step(tileCovers, "views");
  step(refreshInfo, "info");
  step(charts, "info");
  step(dials, "info");
  step(progress, "last");
  step(levels, "last");
  step(sliders, "last");
  step(() => asking && tell(askSheet(), asking), "last");

  ha.on("*", (entity, previous) => mark((entity || previous)?.entity_id));
  let ticked = Date.now();
  setInterval(() => {
    const since = ticked;
    ticked = Date.now();
    if ([...failures.values()].some(({ until }) => until > since && until <= ticked)) redraw();
    else mark(CLOCK);
  }, 30000);
  addEventListener("resize", () => {
    all("[data-chart]").filter((chart) => pasts.has(chart) && chart.checkVisibility()).forEach(drawChart);
    all(".info [data-dial]").forEach(repaint);
  });
  const again = () => {
    if (document.visibilityState !== "visible") return;
    failures.clear();
    redraw();
  };
  document.addEventListener("visibilitychange", again);
  addEventListener("online", again);
  addEventListener("malu-view", (event) => {
    html.classList.add("navigated");
    if (event.detail.view === "info") {
      renderInfo();
    } else if (event.detail.previous === "info") {
      document.querySelector(".info-body")?.replaceChildren();
      opened = null;
      shown = null;
    }
    scrollTo({ top: returning ?? 0, behavior: "instant" });
    returning = null;
    redraw();
  });
  addEventListener("malu-modules", (event) => {
    twins = null;
    if (unowned && html.dataset.view === "info" && cardFor(unowned, readInfo()?.from ?? "")) renderInfo();
    if (event.detail?.modules?.some((module) => module.querySelector("[data-twin]"))) redraw();
    else schedule();
  });

  if (html.dataset.view === "info") renderInfo();
  if (!started) render();

  const offers = new Map();
  const offer = (name, api) => offers.set(name, api);
  const offered = (name) => offers.get(name);

  // A part that comes before the core waits in window.maluStyle; after each part the page is drawn again in full.
  const style = Object.freeze({
    html, all, editing, valid, exists, domainOf, friendly, listOf, setText, readJSON, onServer, pictureSource, setPicture,
    failed, waiting, recovered, LANG, T, decimal, whole, today, clock, WEATHER, number, temp, percent, word, named, degrees,
    moment, left, playtime, FORMATS, TIMED, show, esc, svg, attributes, live, block, grid, supports, tile: tileMarkup, levelRow,
    chip, chips, showChosen, TINTS, clamp, colorOf, mix, rgb, SAND, gradient, redraw, step, drawing, CLOCK, cover, APPS, appName, PLAYING,
    SOUNDING, GONE, dragAs, opens, refuse, suppressClick, isOpen, closeSheet, pullable, goBack, leaderOf, twinOf, deviceOf,
    controlOf, runProgress, playerKey, BUILDERS, bandChart, lineChart, pastOf, still, offer, offered, ASK, STAND_INS, listed, mean,
    samples,
  });
  const queued = Array.isArray(window.maluStyle) ? window.maluStyle : [];
  window.maluStyle = Object.freeze({
    push: (part) => {
      attempt(() => part(style));
      redraw();
    },
  });
  queued.forEach(window.maluStyle.push);
})();
