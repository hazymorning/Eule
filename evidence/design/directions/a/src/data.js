// Realistic content from the lab fixtures (tidy "Maple House", grown "Haus Berger").
'use strict';
const fs = require('fs');
const FIX = process.env.FIXTURES || '/home/user/Eule-workspace/evidence/ha-lab/fixtures';
const load = (inst, n) => JSON.parse(fs.readFileSync(`${FIX}/${inst}/${n}.json`, 'utf8'));
const STATES = {
  tidy: Object.fromEntries(load('tidy', 'get_states').map((s) => [s.entity_id, s])),
  grown: Object.fromEntries(load('grown', 'get_states').map((s) => [s.entity_id, s])),
};
const FORECAST = { tidy: load('tidy', 'weather_subscribe_forecast'), grown: load('grown', 'weather_subscribe_forecast') };
const CONFIG = { tidy: load('tidy', 'get_config'), grown: load('grown', 'get_config') };

// Copy, English (British) and German.
const T = {
  en: {
    greeting: 'Good evening', favourites: 'Favourites', rooms: 'Rooms', allRooms: 'All rooms',
    on: 'On', off: 'Off', open: 'Open', closed: 'Closed', locked: 'Locked', unlocked: 'Unlocked',
    motion: 'Motion', noMotion: 'No motion', dry: 'Dry', unavailable: 'Unavailable', paused: 'Paused', notPlaying: 'Not playing',
    turningOn: 'Turning on…', turningOff: 'Turning off…', opening: 'Opening…', closing: 'Closing…', unlocking: 'Unlocking…', starting: 'Starting…',
    noResponse: 'Didn’t respond', jammed: 'Jammed', holdToUnlock: 'Hold to unlock', keepHolding: 'Keep holding', stillLocked: 'Still locked',
    done: 'Done', running: 'Running', heatingTo: (t) => `Heating to ${t}`, setTo: (t) => `Set to ${t}`, feels: (t) => `Feels like ${t}`,
    lightsOn: (n) => (n === 0 ? 'Lights off' : n === 1 ? '1 light on' : `${n} lights on`),
    ofOn: (a, b) => `${a} of ${b} on`, light: 'Light', lights: 'Lights',
    groups: { lights: 'Lights', climate: 'Climate and blinds', media: 'Media', openings: 'Doors and windows', scenes: 'Scenes', security: 'Door and camera', other: 'Other' },
    cond: { cloudy: 'Cloudy', rainy: 'Rain', partlycloudy: 'Partly cloudy', sunny: 'Sunny', snowy: 'Snow', fog: 'Fog', 'clear-night': 'Clear' },
    pct: (n) => `${n}%`, num: (x, d = 1) => x.toFixed(d), deg: (x, d = 1) => `${x.toFixed(d)}°`,
    since: (t) => `since ${t}`, humidity: (h) => `${h}% humidity`,
  },
  de: {
    greeting: 'Guten Abend', favourites: 'Favoriten', rooms: 'Räume', allRooms: 'Alle Räume',
    on: 'An', off: 'Aus', open: 'Offen', closed: 'Zu', locked: 'Verriegelt', unlocked: 'Entriegelt',
    motion: 'Bewegung', noMotion: 'Keine Bewegung', dry: 'Trocken', unavailable: 'Nicht erreichbar', paused: 'Pausiert', notPlaying: 'Spielt nichts',
    turningOn: 'Schaltet ein …', turningOff: 'Schaltet aus …', opening: 'Öffnet …', closing: 'Schließt …', unlocking: 'Entriegelt …', starting: 'Startet …',
    noResponse: 'Keine Antwort', jammed: 'Blockiert', holdToUnlock: 'Halten zum Entriegeln', keepHolding: 'Weiter halten', stillLocked: 'Noch verriegelt',
    done: 'Erledigt', running: 'Läuft', heatingTo: (t) => `Heizt auf ${t}`, setTo: (t) => `Auf ${t}`, feels: (t) => `Gefühlt ${t}`,
    lightsOn: (n) => (n === 0 ? 'Licht aus' : n === 1 ? '1 Licht an' : `${n} Lichter an`),
    ofOn: (a, b) => `${a} von ${b} an`, light: 'Licht', lights: 'Licht',
    groups: { lights: 'Licht', climate: 'Klima und Rollläden', media: 'Medien', openings: 'Türen und Fenster', scenes: 'Szenen', security: 'Tür und Kamera', other: 'Weitere' },
    cond: { cloudy: 'Bewölkt', rainy: 'Regen', partlycloudy: 'Teils bewölkt', sunny: 'Sonnig', snowy: 'Schnee', fog: 'Nebel', 'clear-night': 'Klar' },
    pct: (n) => `${n} %`, num: (x, d = 1) => x.toFixed(d).replace('.', ','), deg: (x, d = 1) => `${x.toFixed(d).replace('.', ',')}°`,
    since: (t) => `seit ${t}`, humidity: (h) => `${h} % Luftfeuchte`,
  },
};

const WX_ICON = { cloudy: 'cloud', rainy: 'cloud-rain', partlycloudy: 'cloud-sun', sunny: 'sun', snowy: 'snowflake', fog: 'cloud-fog', 'clear-night': 'moon' };

function weather(inst, lang) {
  const t = T[lang];
  const id = inst === 'tidy' ? 'weather.home_forecast' : 'weather.haus_berger_vorhersage';
  const s = STATES[inst][id];
  const hourly = FORECAST[inst][id].hourly;
  // Evening view: the five hours after 18:00 local, taken from the hourly forecast.
  const idx = hourly.findIndex((h) => h.datetime.slice(11, 16) === '19:00');
  const hours = hourly.slice(idx, idx + 6).map((h) => ({ time: h.datetime.slice(11, 16), icon: WX_ICON[h.condition] || 'cloud', temp: t.deg(h.temperature, 0) }));
  return {
    icon: WX_ICON[s.state], temp: t.deg(s.attributes.temperature), cond: t.cond[s.state],
    feels: s.attributes.apparent_temperature != null ? t.feels(t.deg(s.attributes.apparent_temperature)) : null,
    hours,
  };
}

const st = (inst, id) => STATES[inst][id];
const bri = (s) => (s.attributes.brightness ? Math.round((s.attributes.brightness / 255) * 100) : 0);

module.exports = { STATES, FORECAST, CONFIG, T, weather, st, bri, WX_ICON };
