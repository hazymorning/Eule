// Realistic data for the mockups, read from the Home Assistant fixtures (tidy "Maple House",
// grown "Haus Berger"). Layout choices (which card goes into which group) follow brief 3.3 by hand.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const FIX = process.env.FIXTURES || path.resolve(HERE, '../../../../../ha-lab/fixtures');

function load(inst) {
  const j = (f) => JSON.parse(fs.readFileSync(path.join(FIX, inst, f), 'utf8'));
  const states = Object.fromEntries(j('get_states.json').map((s) => [s.entity_id, s]));
  return {
    states,
    areas: j('area_registry_list.json'),
    config: j('get_config.json'),
    forecast: j('weather_subscribe_forecast.json'),
    images: path.join(FIX, inst, 'images'),
  };
}

export const tidyRaw = load('tidy');
export const grownRaw = load('grown');

const pct = (b) => (b == null ? null : Math.round((b / 255) * 100));

// Light state in app terms.
export function lightOf(raw, id) {
  const s = raw.states[id];
  const a = s.attributes;
  const modes = a.supported_color_modes || [];
  return {
    on: s.state === 'on',
    unavailable: s.state === 'unavailable',
    brightness: s.state === 'on' ? (a.brightness != null ? pct(a.brightness) : 100) : null,
    kelvin: a.color_mode === 'color_temp' ? a.color_temp_kelvin : null,
    hs: a.color_mode === 'hs' || a.color_mode === 'xy' ? a.hs_color : null,
    dimmable: modes.some((m) => m !== 'onoff'),
    colour: modes.some((m) => ['hs', 'xy', 'rgb', 'rgbw', 'rgbww'].includes(m)),
    temperature: modes.includes('color_temp'),
    minK: a.min_color_temp_kelvin, maxK: a.max_color_temp_kelvin,
  };
}

export function st(raw, id) { return raw.states[id]; }
export function val(raw, id) { return raw.states[id].state; }
export function attr(raw, id, k) { return raw.states[id].attributes[k]; }

// --- number formats -------------------------------------------------------
export function fmtNum(x, lang, digits = 1) {
  const s = Number(x).toFixed(digits);
  return lang === 'de' ? s.replace('.', ',') : s;
}
export function fmtTemp(x, lang, digits = 1) {
  if (digits === 'auto') digits = Number(x) % 1 === 0 ? 0 : 1;
  return `${fmtNum(x, lang, digits)} °C`.replace(' ', ' ');
}
export function fmtPct(x, lang) { return lang === 'de' ? `${x} %` : `${x}%`; }

// --- weather ---------------------------------------------------------------
export function weatherOf(raw, entity, lang) {
  const s = raw.states[entity];
  const daily = raw.forecast[entity].daily.slice(0, 5);
  return {
    condition: s.state, temperature: s.attributes.temperature, apparent: s.attributes.apparent_temperature,
    daily: daily.map((d, i) => ({ ...d, label: dayLabel(d.datetime, i, lang) })),
  };
}
function dayLabel(iso, i, lang) {
  if (i === 0) return lang === 'de' ? 'Heute' : 'Today';
  const d = new Date(iso.slice(0, 10) + 'T12:00:00Z');
  const en = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  const de = ['So', 'Mo', 'Di', 'Mi', 'Do', 'Fr', 'Sa'];
  return (lang === 'de' ? de : en)[d.getUTCDay()];
}
