// Cards and rooms built from fixture states. Names: the room's own name is trimmed inside a room.
'use strict';
const { st, bri, T } = require('./data');
const { fiximg } = require('./ui');

function trim(name, room) {
  if (!room) return name;
  for (const w of [room, room.replace(' Room', '')]) {
    if (name.startsWith(w + ' ') && name.length > w.length + 1) return name.slice(w.length + 1);
    if (name.endsWith(' ' + w) && name.length > w.length + 1) return name.slice(0, -(w.length + 1));
  }
  return name;
}
function lightIcon(name) {
  const n = name.toLowerCase();
  if (n.includes('ceiling') || n.includes('pendant') || n.includes('decke') || n.includes('spots')) return 'lamp-ceiling';
  if (n.includes('floor') || n.includes('steh')) return 'lamp-floor';
  if (n.includes('desk') || n.includes('bedside')) return 'lamp-desk';
  if (n.includes('wall') || n.includes('path')) return 'lamp-wall-up';
  return 'lightbulb';
}

const B = {
  light(inst, id, lang, room) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const name = trim(a.friendly_name, room);
    const on = s.state === 'on';
    const modes = a.supported_color_modes || [];
    const b = bri(s);
    return { type: 'light', id, icon: lightIcon(a.friendly_name), name, on, mode: on ? 'on' : 'off', fill: modes.includes('onoff') ? 100 : b, value: t.pct(b),
      state: on ? (modes.includes('onoff') ? t.on : t.pct(b)) : t.off, more: modes.some((m) => ['color_temp', 'hs', 'xy', 'rgb'].includes(m)) };
  },
  switch(inst, id, lang, room) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const on = s.state === 'on';
    const ic = a.device_class === 'outlet' ? 'plug' : (a.friendly_name.match(/towel|heiz/i) ? 'heater' : 'power');
    return { type: 'switch', id, icon: ic, name: trim(a.friendly_name, room), on, mode: on ? 'on' : 'off', state: on ? t.on : t.off };
  },
  climate(inst, id, lang, room) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const heating = a.hvac_action === 'heating';
    const name = trim(a.friendly_name, room);
    return { type: 'climate', id, icon: 'thermometer', name, on: heating, mode: heating ? 'on' : 'off', value: t.deg(a.current_temperature),
      state: s.state === 'off' ? t.off : heating ? t.heatingTo(t.deg(a.temperature)) : t.setTo(t.deg(a.temperature)) };
  },
  cover(inst, id, lang, room) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const pos = a.current_position ?? (s.state === 'open' ? 100 : 0);
    const ic = a.device_class === 'gate' ? 'fence' : a.device_class === 'garage' ? 'warehouse' : a.device_class === 'awning' ? 'parasol' : 'blinds';
    const open = pos > 0;
    return { type: 'cover', id, icon: ic, name: trim(a.friendly_name, room), on: open, mode: open ? 'on' : 'off', fill: pos, vfill: true,
      state: pos === 100 ? t.open : pos === 0 ? t.closed : (lang === 'de' ? `${pos} % offen` : `${pos}% open`), more: (a.supported_features & 4) === 4 };
  },
  media(inst, id, lang, room) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const playing = s.state === 'playing';
    const art = ['media_player.living_room_speaker', 'media_player.office_speaker'].includes(id) ? fiximg('tidy', id + '.jpg')
      : ['media_player.sonos_arc'].includes(id) ? fiximg('grown', id + '.jpg') : null;
    const state = playing ? (a.media_title || a.app_name || t.on) : s.state === 'paused' ? t.paused : s.state === 'on' ? (a.app_name || t.on) : t.notPlaying;
    return { type: 'media', id, icon: a.device_class === 'tv' ? 'tv' : 'speaker', name: trim(a.friendly_name, room), on: playing || s.state === 'on', playing,
      mode: playing || s.state === 'on' ? 'on' : 'off', state, title: a.media_title, artist: a.media_artist, art, more: true, lang };
  },
  scene(inst, id, lang, room) {
    const s = st(inst, id), a = s.attributes;
    return { type: 'scene', id, icon: id.startsWith('script.') ? 'play' : 'blend', name: trim(a.friendly_name, room), mode: 'rest', state: '' };
  },
  sensor(inst, id, lang, room, nameOverride) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const dc = a.device_class;
    const ic = { temperature: 'thermometer', humidity: 'droplet', power: 'zap', carbon_dioxide: 'wind', energy: 'zap', enum: 'washing-machine', duration: 'washing-machine' }[dc] || 'gauge';
    let value;
    const num = parseFloat(s.state);
    if (dc === 'temperature') value = t.deg(num);
    else if (!isNaN(num)) value = `${lang === 'de' ? String(s.state).replace('.', ',') : s.state} ${a.unit_of_measurement || ''}`.trim().replace(' %', lang === 'de' ? ' %' : '%');
    else value = { finished: lang === 'de' ? 'Fertig' : 'Finished' }[s.state] || s.state;
    return { type: 'sensor', id, icon: ic, name: nameOverride || trim(a.friendly_name, room), mode: 'rest', value, state: '' };
  },
  detector(inst, id, lang, room, nameOverride) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const dc = a.device_class;
    const active = s.state === 'on';
    let ic = 'door-closed', state;
    if (dc === 'door') { ic = active ? 'door-open' : 'door-closed'; state = active ? t.open : t.closed; }
    else if (dc === 'window') { ic = 'grid-2x2'; state = active ? t.open : t.closed; }
    else if (dc === 'motion' || dc === 'occupancy') { ic = 'footprints'; state = active ? t.motion : t.noMotion; }
    else if (dc === 'moisture') { ic = 'droplets'; state = active ? (lang === 'de' ? 'Wasser erkannt' : 'Water detected') : t.dry; }
    else if (dc === 'smoke') { ic = 'alarm-smoke'; state = active ? (lang === 'de' ? 'Rauch erkannt' : 'Smoke detected') : (lang === 'de' ? 'Kein Rauch' : 'No smoke'); }
    if (s.state === 'unavailable') return { type: 'detector', id, icon: ic, name: nameOverride || trim(a.friendly_name, room), mode: 'unavailable', state: t.unavailable };
    return { type: 'detector', id, icon: ic, name: nameOverride || trim(a.friendly_name, room), on: active && !['moisture', 'smoke'].includes(dc), warn: active && ['moisture', 'smoke'].includes(dc),
      mode: active ? 'on' : 'off', state };
  },
  lock(inst, id, lang, room, nameOverride) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const locked = s.state === 'locked';
    return { type: 'lock', id, icon: locked ? 'lock' : 'lock-open', name: nameOverride || trim(a.friendly_name, room), on: !locked, mode: locked ? 'off' : 'on', state: locked ? t.locked : t.unlocked };
  },
  camera(inst, id, lang, room, time = '18:39') {
    const s = st(inst, id), a = s.attributes;
    return { type: 'camera', id, icon: 'cctv', name: trim(a.friendly_name, room), mode: 'rest', state: time, still: fiximg(inst, id + '.jpg') };
  },
  generic(inst, id, lang, room) {
    const s = st(inst, id), t = T[lang], a = s.attributes;
    const dom = id.split('.')[0];
    const ic = { vacuum: 'robot-vacuum', fan: 'fan', valve: 'faucet', input_boolean: 'toggle-left' }[dom] || 'shapes';
    const on = ['on', 'open', 'cleaning'].includes(s.state);
    const word = { docked: lang === 'de' ? 'In der Station' : 'Docked', closed: t.closed, open: t.open, on: t.on, off: t.off, cleaning: lang === 'de' ? 'Saugt' : 'Cleaning' }[s.state] || s.state;
    return { type: 'generic', id, icon: ic, name: trim(a.friendly_name, room), on, mode: on ? 'on' : 'off', state: word };
  },
};
const build = (inst, lang, room) => (type, id, size, extra = {}) => Object.assign(B[type](inst, id, lang, room), { size }, extra);

// Tidy rooms, ordered by level (ground, first, basement), then outside.
const TIDY_ROOMS = [
  { id: 'living_room', name: 'Living Room', hue: 'clay', icon: 'sofa', level: 'Ground Floor', temp: 'sensor.living_room_climate_sensor_temperature', hum: 'sensor.living_room_climate_sensor_humidity',
    lights: ['light.living_room_ceiling', 'light.floor_lamp', 'light.tv_backlight'] },
  { id: 'kitchen', name: 'Kitchen', hue: 'ochre', icon: 'cooking-pot', level: 'Ground Floor', temp: 'sensor.kitchen_climate_sensor_temperature', lights: ['light.kitchen_ceiling', 'light.under_cabinet_lights'] },
  { id: 'dining_room', name: 'Dining Room', hue: 'olive', icon: 'utensils-crossed', level: 'Ground Floor', temp: 'sensor.dining_room_climate_sensor_temperature', lights: ['light.dining_pendant'] },
  { id: 'hallway', name: 'Hallway', hue: 'stone', icon: 'door-closed', level: 'Ground Floor', temp: 'sensor.hallway_motion_temperature', lights: ['light.hallway_ceiling'] },
  { id: 'bedroom', name: 'Bedroom', hue: 'slate', icon: 'bed-double', level: 'First Floor', temp: 'sensor.bedroom_climate_sensor_temperature', lights: ['light.bedroom_ceiling', 'light.bedside_lamp_left', 'light.bedside_lamp_right'] },
  { id: 'kids_room', name: 'Kids Room', hue: 'rose', icon: 'toy-brick', level: 'First Floor', temp: 'sensor.kids_room_climate_sensor_temperature', lights: ['light.kids_room_ceiling', 'light.night_light'] },
  { id: 'bathroom', name: 'Bathroom', hue: 'teal', icon: 'bath', level: 'First Floor', temp: 'sensor.bathroom_climate_sensor_temperature', lights: ['light.bathroom_mirror_light', 'light.bathroom_ceiling'] },
  { id: 'office', name: 'Office', hue: 'heather', icon: 'lamp-desk', level: 'First Floor', temp: 'sensor.office_climate_sensor_temperature', lights: ['light.desk_lamp', 'light.office_ceiling'] },
  { id: 'utility_room', name: 'Utility Room', hue: 'putty', icon: 'washing-machine', level: 'Basement', temp: 'sensor.utility_room_climate_sensor_temperature', lights: [] },
  { id: 'garden', name: 'Garden', hue: 'fern', icon: 'flower-2', level: null, temp: 'sensor.outdoor_sensor_temperature', lights: ['light.garden_path_lights', 'light.patio_wall_light'] },
];
function roomSummary(inst, lang, r) {
  const t = T[lang];
  const lightsOn = r.lights.filter((id) => st(inst, id).state === 'on').length;
  return Object.assign({}, r, { temp: r.temp ? t.deg(parseFloat(st(inst, r.temp).state)) : null, lightsOn, hasLights: r.lights.length > 0 });
}

module.exports = { B, build, trim, TIDY_ROOMS, roomSummary };
