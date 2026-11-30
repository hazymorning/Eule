// 08: card sheets. One sheet per card type: three sizes, then eight states (small size).
import { page, screen, card, esc, palette } from '../lib/components.mjs';
import { tidyRaw as T, lightOf } from '../lib/data.mjs';
import { tidy } from '../lib/model.mjs';
import { HOME_SEED } from './10-home.mjs';

const R = tidy.byId;
const find = (room, id) => room.groups.flatMap((g) => g.cards).find((c) => c.id === id);
const fav = (id) => tidy.favourites.find((c) => c.id === id);

const STATES = ['rest', 'pressed', 'on', 'off', 'disabled', 'unavailable', 'pending', 'error'];
const LABEL = { rest: 'Rest', pressed: 'Pressed', on: 'On', off: 'Off', disabled: 'Disabled', unavailable: 'Unavailable', pending: 'Pending', error: 'Error' };

const TYPES = [
  {
    key: '01-light', title: 'Light', rule: 'Tap switches. Drag sideways sets brightness, also from off. The level of light is the brightness; the colour is the light’s own.',
    sizes: [
      [find(R.living_room, 'light.living_room_ceiling'), 'small'], [find(R.kids_room, 'light.night_light'), 'small'],
      [find(R.office, 'light.desk_lamp'), 'wide'], [find(R.living_room, 'light.living_room_ceiling'), 'large'],
    ],
    sample: find(R.living_room, 'light.living_room_ceiling'),
    notes: { disabled: 'In edit mode' },
  },
  {
    key: '02-switch', title: 'Switch', rule: 'Tap switches. The whole card takes the accent when on.',
    sizes: [[find(R.office, 'switch.desk_plug'), 'small'], [find(R.kitchen, 'switch.coffee_machine'), 'small'], [find(R.office, 'switch.desk_plug'), 'wide'], [find(R.bathroom, 'switch.towel_warmer'), 'large']],
    sample: find(R.kitchen, 'switch.coffee_machine'),
  },
  {
    key: '03-climate', title: 'Climate', rule: 'Tap opens the climate sheet. Heating marks the card with the accent.',
    sizes: [[find(R.living_room, 'climate.living_room_thermostat'), 'small'], [find(R.kids_room, 'climate.kids_room_thermostat'), 'small'], [find(R.bedroom, 'climate.bedroom_thermostat'), 'wide'], [find(R.living_room, 'climate.living_room_thermostat'), 'large']],
    sample: find(R.living_room, 'climate.living_room_thermostat'),
  },
  {
    key: '04-cover', title: 'Cover', rule: 'Tap opens or closes, a tap while moving stops. The closed part comes down from the top.',
    sizes: [[find(R.living_room, 'cover.living_room_blinds'), 'small'], [find(R.office, 'cover.office_blind'), 'small'], [find(R.garden, 'cover.garden_gate'), 'wide'], [find(R.office, 'cover.office_blind'), 'large']],
    sample: find(R.office, 'cover.office_blind'),
  },
  {
    key: '05-media', title: 'Media', rule: 'Tap plays or pauses. The sheet has volume and the next track.',
    sizes: [[find(R.living_room, 'media_player.living_room_speaker'), 'small'], [find(R.office, 'media_player.office_speaker'), 'small'], [find(R.living_room, 'media_player.living_room_speaker'), 'wide'], [find(R.office, 'media_player.office_speaker'), 'large']],
    sample: find(R.living_room, 'media_player.living_room_speaker'),
  },
  {
    key: '06-scene-script', title: 'Scene and script', rule: 'Tap runs it. The card shows Running, then Done for two seconds.',
    sizes: [[find(R.living_room, 'scene.movie_night'), 'small'], [find(R.kids_room, 'script.bedtime_story'), 'small'], [find(R.dining_room, 'scene.dinner'), 'wide'], [find(R.living_room, 'scene.relax'), 'large']],
    sample: find(R.living_room, 'scene.movie_night'),
    map: { on: 'Running', off: 'Rest after Done' },
  },
  {
    key: '07-sensor', title: 'Sensor value', rule: 'Shows one value with its unit. Tap opens the sheet with the device’s other values. Sensors take no commands, so pending and error do not occur.',
    sizes: [[find(R.living_room, 'sensor.living_room_climate_sensor_temperature'), 'small'],
      [{ type: 'sensor', id: 'sensor.office_climate_sensor_carbon_dioxide', name: 'Office CO₂', value: '640', unit: 'ppm', kind: 'carbon_dioxide' }, 'small'],
      [{ type: 'sensor', id: 'sensor.outdoor_sensor_temperature', name: 'Outdoor Sensor', value: '4.6', unit: '°C', kind: 'temperature', secondary: '83%' }, 'wide'],
      [find(R.living_room, 'sensor.living_room_climate_sensor_temperature'), 'large']],
    sample: find(R.living_room, 'sensor.living_room_climate_sensor_temperature'),
    only: ['rest', 'pressed', 'unavailable'],
  },
  {
    key: '08-detector', title: 'Door, window and motion', rule: 'Shows open or closed, motion or none. Open takes the accent; water takes the fixed warning colour.',
    sizes: [[find(R.living_room, 'binary_sensor.patio_door'), 'small'], [find(R.living_room, 'binary_sensor.living_room_window'), 'small'],
      [find(R.hallway, 'binary_sensor.hallway_motion'), 'wide'], [{ type: 'detector', id: 'binary_sensor.water_leak_sensor', name: 'Water Leak Sensor', on: true, kind: 'moisture' }, 'large']],
    sample: find(R.living_room, 'binary_sensor.patio_door'),
    only: ['rest', 'pressed', 'on', 'off', 'unavailable'],
  },
  {
    key: '09-lock', title: 'Lock', rule: 'Only a hold on the lock’s own disc operates it (1.2 s, ring fills from touch-down). A tap shows the hint. A long press elsewhere opens edit mode.',
    sizes: [[fav('lock.front_door_lock'), 'small'], [{ ...fav('lock.front_door_lock'), locked: false }, 'small'], [fav('lock.front_door_lock'), 'wide'], [fav('lock.front_door_lock'), 'large']],
    sample: fav('lock.front_door_lock'),
    notes: { disabled: 'Door open', on: 'Unlocked', off: 'Locked' },
  },
  {
    key: '10-camera', title: 'Camera still', rule: 'A still, refreshed every 10 s while visible, never live. Tap opens it larger.',
    sizes: [[find(R.hallway, 'camera.front_door_camera'), 'small'], [find(R.garden, 'camera.garden_camera'), 'small'], [find(R.hallway, 'camera.front_door_camera'), 'wide'], [find(R.garden, 'camera.garden_camera'), 'large']],
    sample: find(R.hallway, 'camera.front_door_camera'),
    only: ['rest', 'pressed', 'unavailable'],
  },
  {
    key: '11-generic', title: 'Generic', rule: 'Everything else: icon, name, state. Tap switches when the control can, else opens the sheet.',
    sizes: [[find(R.hallway, 'vacuum.robot_vacuum'), 'small'], [find(R.garden, 'valve.irrigation'), 'small'], [find(R.bedroom, 'fan.bedroom_fan'), 'wide'], [{ type: 'generic', id: 'input_boolean.guest_mode', name: 'Guest Mode', stateText: 'off', icon: 'toggle' }, 'large']],
    sample: find(R.bedroom, 'fan.bedroom_fan'),
  },
];

function sheet(t, theme) {
  const cap = (txt) => `<div class="t-caption" style="color:var(--on-surface-2);padding:0 2px 6px">${esc(txt)}</div>`;
  const sizes = t.sizes.map(([c, size], i) => `<div style="grid-column:span ${size === 'small' ? 1 : 2}">${cap(size[0].toUpperCase() + size.slice(1))}${card(c, { size, theme })}</div>`).join('');
  const states = (t.only || STATES).map((st) => `<div>${cap((t.notes && t.notes[st]) ? `${LABEL[st]} · ${t.notes[st]}` : (t.map && t.map[st]) ? `${LABEL[st]} · ${t.map[st]}` : LABEL[st])}${card(t.sample, { size: 'small', theme, state: st })}</div>`).join('');
  const missing = t.only ? STATES.filter((s) => !t.only.includes(s)) : [];
  return `<div style="padding:8px var(--margin) 0">
    <div class="t-sheet">${esc(t.title)}</div>
    <div class="t-body" style="color:var(--on-surface-2);margin:6px 0 14px">${esc(t.rule)}</div></div>
    <div class="grid" style="row-gap:14px">${sizes}</div>
    <div class="t-section" style="padding:22px var(--margin) 10px;color:var(--on-surface-2)">States</div>
    <div class="grid" style="row-gap:14px">${states}</div>
    ${missing.length ? `<div class="t-caption" style="color:var(--on-surface-2);padding:12px var(--margin) 0">Not applicable: ${missing.map((m) => LABEL[m]).join(', ')}.</div>` : ''}
    <div style="height:40px"></div>`;
}

export default function () {
  const out = [];
  for (const t of TYPES) {
    const pal = palette(HOME_SEED, 'light');
    out.push({ name: `08-cards-${t.key}`, fullPage: true, html: page({ tall: true, body: screen({ theme: 'light', pal, tall: true, content: sheet(t, 'light') }) }) });
  }
  // dark: every type, small, active and at rest
  const pal = palette(HOME_SEED, 'dark');
  const rows = TYPES.map((t) => `<div>${`<div class="t-caption" style="color:var(--on-surface-2);padding:0 2px 6px">${esc(t.title)} · on</div>`}${card(t.sample, { size: 'small', theme: 'dark', state: t.only && !t.only.includes('on') ? 'rest' : 'on' })}</div>
     <div><div class="t-caption" style="color:var(--on-surface-2);padding:0 2px 6px">${esc(t.title)} · off</div>${card(t.sample, { size: 'small', theme: 'dark', state: t.only && !t.only.includes('off') ? 'rest' : 'off' })}</div>`).join('');
  out.push({ name: '08-cards-12-dark', fullPage: true, html: page({ tall: true, body: screen({ theme: 'dark', pal, tall: true, content: `<div style="padding:8px var(--margin) 14px"><div class="t-sheet">Every type, dark</div></div><div class="grid" style="row-gap:14px">${rows}</div><div style="height:40px"></div>` }) }) });
  return out;
}
