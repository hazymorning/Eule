// Lucide icons (ISC), one family at one stroke weight: 1.75 dp at every size.
// The SVGs are fetched by fetch-assets.sh into /tmp and inlined at build time.
import fs from 'node:fs';
import path from 'node:path';

export const ICON_DIR = '/tmp/zuhause/direction-b/vendor/lucide/package/icons';
export const STROKE_DP = 1.75;
const cache = new Map();

function inner(name) {
  if (cache.has(name)) return cache.get(name);
  const file = path.join(ICON_DIR, `${name}.svg`);
  if (!fs.existsSync(file)) throw new Error(`icon missing: ${name}`);
  const src = fs.readFileSync(file, 'utf8');
  const body = src.slice(src.indexOf('>', src.indexOf('<svg')) + 1, src.lastIndexOf('</svg>')).trim();
  cache.set(name, body);
  return body;
}

// size in dp; the stroke is scaled so it renders at STROKE_DP whatever the size
export function icon(name, size = 24, { cls = '', style = '', label = '' } = {}) {
  const sw = ((STROKE_DP * 24) / size).toFixed(3);
  const aria = label ? `role="img" aria-label="${label}"` : 'aria-hidden="true"';
  return `<svg class="ic ${cls}" ${aria} data-icon="${name}" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round" style="${style}">${inner(name)}</svg>`;
}

// Icon per card type and kind (the app's own mapping; Home Assistant's mdi icons are never shown)
export const KIND_ICON = {
  ceiling: 'lamp-ceiling', lamp: 'lamp', floorLamp: 'lamp-floor', deskLamp: 'lamp-desk', bulb: 'lightbulb', strip: 'lightbulb',
  outlet: 'plug', switch: 'power', thermostat: 'thermometer', heater: 'heater', blind: 'blinds', shutter: 'blinds', gate: 'fence', garage: 'warehouse',
  speaker: 'speaker', tv: 'tv', scene: 'sun-dim', script: 'play', temperature: 'thermometer', humidity: 'droplet', power: 'zap', co2: 'wind',
  door: 'door-closed', doorOpen: 'door-open', window: 'app-window', motion: 'footprints', leak: 'droplets', lock: 'lock', unlocked: 'lock-open',
  camera: 'cctv', fan: 'fan', vacuum: 'circle-dot', valve: 'droplet', guest: 'house', coffee: 'coffee', washer: 'washing-machine', generic: 'circle-dot',
};

export const WEATHER_ICON = {
  cloudy: 'cloud', rainy: 'cloud-rain', partlycloudy: 'cloud-sun', sunny: 'sun', snowy: 'cloud-snow', 'snowy-rainy': 'cloud-snow', fog: 'cloud-fog', 'clear-night': 'moon',
};
