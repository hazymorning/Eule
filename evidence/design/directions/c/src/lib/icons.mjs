// Tabler Icons (outline, MIT licence, https://tabler.io/icons, npm @tabler/icons 3.54.0).
// Read from a local copy outside the repository; set TABLER_DIR to its icons/outline folder.
// One stroke weight everywhere: 1.75 dp, whatever the icon size.
import fs from 'node:fs';
import path from 'node:path';

const DIR = process.env.TABLER_DIR ||
  '/tmp/zuhause/design-c/pkgs/tabler-icons-3.54.0/package/icons/outline';

export const STROKE_DP = 1.75;
const cache = new Map();

function inner(name) {
  if (cache.has(name)) return cache.get(name);
  const file = path.join(DIR, `${name}.svg`);
  if (!fs.existsSync(file)) throw new Error(`icon missing: ${name}`);
  const svg = fs.readFileSync(file, 'utf8');
  const body = svg
    .replace(/^[\s\S]*?<svg[^>]*>/, '')
    .replace(/<\/svg>\s*$/, '')
    .replace(/<path stroke="none" d="M0 0h24v24H0z" fill="none"\s*\/>/, '')
    .trim();
  cache.set(name, body);
  return body;
}

// size in dp (= CSS px). stroke-width is expressed in the 24-unit viewBox, so scale it back.
export function icon(name, size = 24, extra = '') {
  const sw = (STROKE_DP * 24) / size;
  return `<svg class="ic" ${extra} width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw.toFixed(3)}" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${inner(name)}</svg>`;
}

// Icon names used per card type and kind (the generated choice; edit mode can change it).
export const ICONS = {
  light: 'bulb', lightOff: 'bulb', lamp: 'lamp', switch: 'plug', outlet: 'plug', climate: 'temperature',
  heat: 'flame', cover: 'box-align-top', gate: 'fence', shutter: 'box-align-top', garage: 'car-garage', media: 'device-speaker',
  tv: 'device-tv', scene: 'palette', script: 'list-check', sensorTemp: 'temperature', humidity: 'droplet',
  co2: 'wind', power: 'bolt', door: 'door', doorOpen: 'door-enter', window: 'window', motion: 'walk',
  lock: 'lock', unlock: 'lock-open', camera: 'device-cctv', generic: 'circle-dot', toggle: 'toggle-left', vacuum: 'vacuum-cleaner',
  valve: 'droplet', fan: 'propeller', leak: 'droplet', washer: 'wash-machine', coffee: 'coffee',
  // rooms
  living: 'sofa', kitchen: 'tools-kitchen-2', dining: 'armchair', hallway: 'door', bedroom: 'bed',
  kids: 'horse-toy', bathroom: 'bath', office: 'desk', garden: 'plant-2', more: 'home',
};
