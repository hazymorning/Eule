// The two households, built from the Home Assistant fixtures. Names, values and units are
// read from get_states.json; the grouping into rooms follows the self-setup rules of the brief
// (areas by level, devices without an area assigned by name, the rest in "More").
import fs from 'node:fs';

const FIX = '/home/user/Eule-workspace/evidence/ha-lab/fixtures';
export const FIXTURE_IMAGES = { tidy: `${FIX}/tidy/images`, grown: `${FIX}/grown/images` };

function load(instance) {
  const states = JSON.parse(fs.readFileSync(`${FIX}/${instance}/get_states.json`, 'utf8'));
  const forecast = JSON.parse(fs.readFileSync(`${FIX}/${instance}/weather_subscribe_forecast.json`, 'utf8'));
  return { states: Object.fromEntries(states.map((s) => [s.entity_id, s])), forecast };
}

// ---------------------------------------------------------------- formatting
const NNBSP = ' ';
const NBSP = ' ';
export const fmt = {
  en: {
    pct: (v) => `${Math.round(v)}%`,
    temp: (v) => `${Number(v).toFixed(1)}${NBSP}°C`,
    deg: (v) => `${roundHalfAway(v)}°`.replace('-', '−'),
    set: (v) => `${Number.isInteger(Number(v)) ? Number(v) : Number(v).toFixed(1)}°`,
    hum: (v) => `${Math.round(v)}%`,
    num: (v, d = 1) => Number(v).toFixed(d),
    lightsOn: (n) => (n === 0 ? 'Lights off' : n === 1 ? '1 light on' : `${n} lights on`),
  },
  de: {
    pct: (v) => `${Math.round(v)}${NNBSP}%`,
    temp: (v) => `${Number(v).toFixed(1).replace('.', ',')}${NBSP}°C`,
    deg: (v) => `${roundHalfAway(v)}°`.replace('-', '−'),
    set: (v) => `${Number.isInteger(Number(v)) ? Number(v) : Number(v).toFixed(1).replace('.', ',')}°`,
    hum: (v) => `${Math.round(v)}${NNBSP}%`,
    num: (v, d = 1) => Number(v).toFixed(d).replace('.', ','),
    lightsOn: (n) => (n === 0 ? 'Licht aus' : n === 1 ? '1 Licht an' : `${n} Lichter an`),
  },
};
function roundHalfAway(v) { return v < 0 ? -Math.round(-v) : Math.round(v); }
export const bri = (b) => Math.round((b / 255) * 100);

// ---------------------------------------------------------------- copy
export const copy = {
  en: {
    evening: 'Good evening', favourites: 'Favourites', rooms: 'Rooms', allRooms: 'All rooms', on: 'On', off: 'Off',
    locked: 'Locked', unlocked: 'Unlocked', open: 'Open', closed: 'Closed', heating: 'Heating to', idle: 'Set to', ready: 'Ready',
    playing: 'Playing', paused: 'Paused', docked: 'Docked', noMotion: 'No motion', motion: 'Motion', dry: 'Dry',
    unavailable: 'Unavailable', run: 'Run', done: 'Done', holdToUnlock: 'Hold to unlock', keepHolding: 'Keep holding',
    weatherNow: 'Now', light: 'Light', done2: 'Done',
  },
  de: {
    evening: 'Guten Abend', favourites: 'Favoriten', rooms: 'Räume', allRooms: 'Alle Räume', on: 'An', off: 'Aus',
    locked: 'Verriegelt', unlocked: 'Entriegelt', open: 'Offen', closed: 'Geschlossen', heating: 'Heizt auf', idle: 'Auf', ready: 'Bereit',
    playing: 'Spielt', paused: 'Pausiert', docked: 'In der Station', noMotion: 'Keine Bewegung', motion: 'Bewegung', dry: 'Trocken',
    unavailable: 'Nicht erreichbar', run: 'Starten', done: 'Erledigt', holdToUnlock: 'Zum Entriegeln halten', keepHolding: 'Weiter halten',
    weatherNow: 'Jetzt', light: 'Licht', done2: 'Fertig',
  },
};

const WEEKDAY = { en: ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'], de: ['So', 'Mo', 'Di', 'Mi', 'Do', 'Fr', 'Sa'] };
const CONDITION = {
  en: { cloudy: 'Cloudy', rainy: 'Rain', partlycloudy: 'Partly cloudy', sunny: 'Sunny', snowy: 'Snow', 'snowy-rainy': 'Sleet', fog: 'Fog' },
  de: { cloudy: 'Bewölkt', rainy: 'Regen', partlycloudy: 'Heiter', sunny: 'Sonnig', snowy: 'Schnee', 'snowy-rainy': 'Schneeregen', fog: 'Nebel' },
};

// ---------------------------------------------------------------- card builder
function card(S, lang, id, o) {
  const s = S.states[id];
  if (!s) throw new Error(`no state for ${id}`);
  const a = s.attributes;
  const f = fmt[lang], c = copy[lang];
  const base = { id, name: o.name, room: o.room, type: o.type, kind: o.kind, size: o.size || 'small', raw: s.state, sheet: false };
  if (s.state === 'unavailable') return { ...base, status: 'unavailable', value: c.unavailable };
  switch (o.type) {
    case 'light': {
      const on = s.state === 'on';
      const modes = a.supported_color_modes || [];
      const dim = !modes.includes('onoff');
      const b = on && a.brightness != null ? bri(a.brightness) : on ? 100 : 0;
      return { ...base, status: on ? 'on' : 'off', level: dim ? b : on ? 100 : 0, value: on ? (dim ? f.pct(b) : c.on) : c.off, sheet: modes.some((m) => ['color_temp', 'hs', 'xy', 'rgb'].includes(m)), dim, colour: a.rgb_color };
    }
    case 'switch': case 'generic': {
      const map = { on: c.on, off: c.off, docked: c.docked, closed: c.closed, open: c.open };
      const on = ['on', 'open', 'cleaning'].includes(s.state);
      return { ...base, status: on ? 'on' : 'off', value: o.value || map[s.state] || s.state };
    }
    case 'climate': {
      const heating = a.hvac_action === 'heating';
      return { ...base, status: heating ? 'on' : s.state === 'off' ? 'off' : 'rest', current: a.current_temperature, target: a.temperature,
        value: s.state === 'off' ? c.off : heating ? `${c.heating} ${f.set(a.temperature)}` : `${c.idle} ${f.set(a.temperature)}`, sheet: true,
        currentShort: f.num(a.current_temperature) + '°', targetShort: f.set(a.temperature),
        currentText: f.temp(a.current_temperature), targetText: f.temp(a.temperature) };
    }
    case 'cover': {
      const pos = a.current_position ?? (s.state === 'open' ? 100 : 0);
      const open = s.state === 'open' || pos > 0;
      return { ...base, status: open ? 'on' : 'off', level: pos, value: open ? (pos === 100 ? c.open : `${c.open} · ${f.pct(pos)}`) : c.closed, sheet: a.current_position != null };
    }
    case 'media': {
      const playing = s.state === 'playing';
      const title = a.media_title ? `${a.media_title}` : null;
      const artist = a.media_artist || null;
      let value = playing ? c.playing : s.state === 'paused' ? c.paused : s.state === 'on' ? (a.source || c.on) : s.state === 'idle' ? c.ready : c.off;
      if (title && playing) value = title;
      return { ...base, status: playing || s.state === 'on' ? 'on' : 'off', value, title, artist, volume: a.volume_level, sheet: true, playState: s.state };
    }
    case 'scene': case 'script':
      return { ...base, status: 'rest', value: o.value || (lang === 'de' ? 'Szene' : 'Scene') };
    case 'sensor':
      return { ...base, status: 'rest', value: o.format ? o.format(s.state, a) : `${s.state} ${a.unit_of_measurement || ''}`.trim() };
    case 'detector': {
      const on = s.state === 'on';
      const dc = a.device_class;
      const v = dc === 'motion' || dc === 'occupancy' ? (on ? c.motion : c.noMotion) : dc === 'moisture' ? (on ? (lang === 'de' ? 'Wasser erkannt' : 'Water detected') : c.dry) : on ? c.open : c.closed;
      return { ...base, status: on ? 'on' : 'off', value: v, alert: dc === 'moisture' && on };
    }
    case 'lock':
      return { ...base, status: s.state === 'locked' ? 'off' : 'on', value: s.state === 'locked' ? c.locked : c.unlocked };
    case 'camera':
      return { ...base, status: 'rest', value: lang === 'de' ? 'Vor 2 Min.' : '2 min ago', image: o.image, sheet: true };
    default:
      return { ...base, status: 'rest', value: s.state };
  }
}

function weather(S, lang, id) {
  const s = S.states[id];
  const daily = S.forecast[id].daily;
  const f = fmt[lang];
  return {
    now: { condition: s.state, text: CONDITION[lang][s.state], temp: f.deg(s.attributes.temperature) },
    days: daily.slice(1, 5).map((d) => {
      const dt = new Date(`${d.datetime.slice(0, 10)}T12:00:00Z`); // the local calendar day of the forecast
      return { day: WEEKDAY[lang][dt.getUTCDay()], condition: d.condition, hi: f.deg(d.temperature), lo: f.deg(d.templow), text: CONDITION[lang][d.condition] };
    }),
  };
}

// ---------------------------------------------------------------- Maple House (tidy, English)
export function tidy() {
  const S = load('tidy');
  const L = 'en';
  const C = (id, o) => card(S, L, id, o);
  const t = (id) => S.states[id].state;
  const f = fmt.en;
  const room = (id, name, level, tempId, humId, groups, extra = {}) => {
    const cards = groups.flatMap((g) => g.cards);
    const lightsOn = cards.filter((c) => c.type === 'light' && c.status === 'on').length;
    return { id, name, level, temp: tempId ? f.temp(t(tempId)) : null, hum: humId ? f.hum(t(humId)) : null, lightsOn, lightsText: f.lightsOn(lightsOn),
      lightCount: cards.filter((c) => c.type === 'light').length, groups, ...extra };
  };

  const living = room('living_room', 'Living Room', 'Ground Floor', 'sensor.living_room_climate_sensor_temperature', 'sensor.living_room_climate_sensor_humidity', [
    { name: 'Lights', cards: [
      C('light.living_room_ceiling', { type: 'light', kind: 'ceiling', name: 'Ceiling', room: 'Living Room' }),
      C('light.floor_lamp', { type: 'light', kind: 'floorLamp', name: 'Floor Lamp', room: 'Living Room' }),
      C('light.tv_backlight', { type: 'light', kind: 'strip', name: 'TV Backlight', room: 'Living Room' }),
    ] },
    { name: 'Scenes', cards: [
      C('scene.relax', { type: 'scene', kind: 'scene', name: 'Relax', room: 'Living Room' }),
      C('scene.movie_night', { type: 'scene', kind: 'scene', name: 'Movie Night', room: 'Living Room' }),
    ] },
    { name: 'Media', cards: [
      C('media_player.living_room_speaker', { type: 'media', kind: 'speaker', name: 'Speaker', room: 'Living Room', size: 'wide' }),
      C('media_player.living_room_tv', { type: 'media', kind: 'tv', name: 'TV', room: 'Living Room' }),
      C('climate.living_room_thermostat', { type: 'climate', kind: 'thermostat', name: 'Thermostat', room: 'Living Room' }),
    ] },
    { name: 'Windows and doors', cards: [
      C('cover.living_room_blinds', { type: 'cover', kind: 'blind', name: 'Blinds', room: 'Living Room' }),
      C('binary_sensor.patio_door', { type: 'detector', kind: 'door', name: 'Patio Door', room: 'Living Room' }),
      C('binary_sensor.living_room_window', { type: 'detector', kind: 'window', name: 'Window', room: 'Living Room' }),
    ] },
  ]);
  const kitchen = room('kitchen', 'Kitchen', 'Ground Floor', 'sensor.kitchen_climate_sensor_temperature', 'sensor.kitchen_climate_sensor_humidity', [
    { name: 'Lights', cards: [
      C('light.kitchen_ceiling', { type: 'light', kind: 'ceiling', name: 'Ceiling', room: 'Kitchen' }),
      C('light.under_cabinet_lights', { type: 'light', kind: 'strip', name: 'Under Cabinet Lights', room: 'Kitchen' }),
    ] },
    { name: 'Devices', cards: [
      C('switch.coffee_machine', { type: 'switch', kind: 'coffee', name: 'Coffee Machine', room: 'Kitchen' }),
      C('media_player.kitchen_speaker', { type: 'media', kind: 'speaker', name: 'Speaker', room: 'Kitchen' }),
      C('binary_sensor.kitchen_window', { type: 'detector', kind: 'window', name: 'Window', room: 'Kitchen' }),
    ] },
  ]);
  const dining = room('dining_room', 'Dining Room', 'Ground Floor', 'sensor.dining_room_climate_sensor_temperature', null, [
    { name: 'Lights', cards: [
      C('light.dining_pendant', { type: 'light', kind: 'lamp', name: 'Pendant', room: 'Dining Room' }),
      C('scene.dinner', { type: 'scene', kind: 'scene', name: 'Dinner', room: 'Dining Room' }),
    ] },
  ]);
  const hallway = room('hallway', 'Hallway', 'Ground Floor', 'sensor.hallway_motion_temperature', null, [
    { name: 'Lights', cards: [C('light.hallway_ceiling', { type: 'light', kind: 'ceiling', name: 'Ceiling', room: 'Hallway' })] },
    { name: 'Front door', cards: [
      C('lock.front_door_lock', { type: 'lock', kind: 'lock', name: 'Front Door Lock', room: 'Hallway', size: 'wide' }),
      C('camera.front_door_camera', { type: 'camera', kind: 'camera', name: 'Front Door Camera', room: 'Hallway', size: 'large', image: `${FIXTURE_IMAGES.tidy}/camera.front_door_camera.jpg` }),
      C('binary_sensor.hallway_motion', { type: 'detector', kind: 'motion', name: 'Motion', room: 'Hallway' }),
      C('vacuum.robot_vacuum', { type: 'generic', kind: 'vacuum', name: 'Robot Vacuum', room: 'Hallway' }),
    ] },
  ]);
  const bedroom = room('bedroom', 'Bedroom', 'First Floor', 'sensor.bedroom_climate_sensor_temperature', 'sensor.bedroom_climate_sensor_humidity', [
    { name: 'Lights', cards: [
      C('light.bedroom_ceiling', { type: 'light', kind: 'ceiling', name: 'Ceiling', room: 'Bedroom' }),
      C('light.bedside_lamp_left', { type: 'light', kind: 'lamp', name: 'Bedside Lamp Left', room: 'Bedroom' }),
      C('light.bedside_lamp_right', { type: 'light', kind: 'lamp', name: 'Bedside Lamp Right', room: 'Bedroom' }),
    ] },
    { name: 'Climate', cards: [
      C('climate.bedroom_thermostat', { type: 'climate', kind: 'thermostat', name: 'Thermostat', room: 'Bedroom', size: 'wide' }),
      C('fan.bedroom_fan', { type: 'generic', kind: 'fan', name: 'Fan', room: 'Bedroom' }),
      C('cover.bedroom_shutter', { type: 'cover', kind: 'shutter', name: 'Shutter', room: 'Bedroom' }),
    ] },
  ]);
  const kids = room('kids_room', 'Kids Room', 'First Floor', 'sensor.kids_room_climate_sensor_temperature', 'sensor.kids_room_climate_sensor_humidity', [
    { name: 'Lights', cards: [
      C('light.kids_room_ceiling', { type: 'light', kind: 'ceiling', name: 'Ceiling', room: 'Kids Room' }),
      C('light.night_light', { type: 'light', kind: 'bulb', name: 'Night Light', room: 'Kids Room' }),
      C('script.bedtime_story', { type: 'script', kind: 'script', name: 'Bedtime Story', room: 'Kids Room', value: 'Script' }),
      C('climate.kids_room_thermostat', { type: 'climate', kind: 'thermostat', name: 'Thermostat', room: 'Kids Room' }),
    ] },
  ]);
  const bathroom = room('bathroom', 'Bathroom', 'First Floor', 'sensor.bathroom_climate_sensor_temperature', 'sensor.bathroom_climate_sensor_humidity', [
    { name: 'Lights', cards: [
      C('light.bathroom_ceiling', { type: 'light', kind: 'ceiling', name: 'Ceiling', room: 'Bathroom' }),
      C('light.bathroom_mirror_light', { type: 'light', kind: 'bulb', name: 'Mirror Light', room: 'Bathroom' }),
      C('switch.towel_warmer', { type: 'switch', kind: 'heater', name: 'Towel Warmer', room: 'Bathroom' }),
      C('climate.bathroom_thermostat', { type: 'climate', kind: 'thermostat', name: 'Thermostat', room: 'Bathroom' }),
    ] },
  ]);
  const office = room('office', 'Office', 'First Floor', 'sensor.office_climate_sensor_temperature', 'sensor.office_climate_sensor_humidity', [
    { name: 'Lights', cards: [
      C('light.desk_lamp', { type: 'light', kind: 'deskLamp', name: 'Desk Lamp', room: 'Office' }),
      C('light.office_ceiling', { type: 'light', kind: 'ceiling', name: 'Ceiling', room: 'Office' }),
      C('switch.desk_plug', { type: 'switch', kind: 'outlet', name: 'Desk Plug', room: 'Office', value: `${fmt.en.num(t('sensor.desk_plug_power'))} W` }),
      C('cover.office_blind', { type: 'cover', kind: 'blind', name: 'Blind', room: 'Office' }),
      C('media_player.office_speaker', { type: 'media', kind: 'speaker', name: 'Speaker', room: 'Office' }),
      C('sensor.office_climate_sensor_carbon_dioxide', { type: 'sensor', kind: 'co2', name: 'Carbon dioxide', room: 'Office' }),
    ] },
  ]);
  const garden = room('garden', 'Garden', null, 'sensor.outdoor_sensor_temperature', 'sensor.outdoor_sensor_humidity', [
    { name: 'Lights', cards: [
      C('light.garden_path_lights', { type: 'light', kind: 'bulb', name: 'Path Lights', room: 'Garden' }),
      C('light.patio_wall_light', { type: 'light', kind: 'lamp', name: 'Patio Wall Light', room: 'Garden' }),
      C('cover.garden_gate', { type: 'cover', kind: 'gate', name: 'Gate', room: 'Garden' }),
      C('valve.irrigation', { type: 'generic', kind: 'valve', name: 'Irrigation', room: 'Garden' }),
      C('camera.garden_camera', { type: 'camera', kind: 'camera', name: 'Camera', room: 'Garden', size: 'large', image: `${FIXTURE_IMAGES.tidy}/camera.garden_camera.jpg` }),
    ] },
  ]);
  const more = room('more', 'More', null, null, null, [
    { name: 'Scenes', cards: [
      C('scene.good_morning', { type: 'scene', kind: 'scene', name: 'Good Morning', room: 'More' }),
      C('script.good_night', { type: 'script', kind: 'script', name: 'Good Night', room: 'More', value: 'Script' }),
      C('input_boolean.guest_mode', { type: 'generic', kind: 'guest', name: 'Guest Mode', room: 'More' }),
      C('binary_sensor.water_leak_sensor', { type: 'detector', kind: 'leak', name: 'Water Leak Sensor', room: 'More' }),
    ] },
  ]);
  const rooms = [living, kitchen, dining, hallway, bedroom, kids, bathroom, office, garden, more];
  const find = (roomId, id) => rooms.find((r) => r.id === roomId).groups.flatMap((g) => g.cards).find((c) => c.id === id);
  const favourites = [
    find('living_room', 'light.living_room_ceiling'),
    find('kitchen', 'light.kitchen_ceiling'),
    find('living_room', 'scene.movie_night'),
    find('hallway', 'lock.front_door_lock'),
    find('living_room', 'media_player.living_room_speaker'),
    find('living_room', 'climate.living_room_thermostat'),
  ].map((c) => ({ ...c, size: 'small', fav: true }));
  return {
    lang: L, name: 'Maple House', rooms, favourites, find,
    greeting: copy.en.evening,
    status: [{ text: '4 lights on' }, { text: 'Patio door open' }],
    weather: weather(S, L, 'weather.home_forecast'),
  };
}

// ---------------------------------------------------------------- Haus Berger (grown, German)
export function grown() {
  const S = load('grown');
  const L = 'de';
  const C = (id, o) => card(S, L, id, o);
  const t = (id) => S.states[id].state;
  const f = fmt.de;
  const room = (id, name, tempId, groups) => {
    const cards = groups.flatMap((g) => g.cards);
    const lightsOn = cards.filter((c) => c.type === 'light' && c.status === 'on').length;
    return { id, name, level: null, temp: tempId ? f.temp(t(tempId)) : null, hum: null, lightsOn, lightsText: f.lightsOn(lightsOn), lightCount: cards.filter((c) => c.type === 'light').length, groups };
  };
  const wohnzimmer = room('wohnzimmer', 'Wohnzimmer', null, [
    { name: 'Licht', cards: [C('light.wohnzimmer_lichter', { type: 'light', kind: 'bulb', name: 'Lichter', room: 'Wohnzimmer' })] },
    { name: 'Klima', cards: [C('climate.thermostat_wz', { type: 'climate', kind: 'thermostat', name: 'Thermostat WZ', room: 'Wohnzimmer' })] },
    { name: 'Fenster und Türen', cards: [
      C('cover.rollladen_wohnzimmer', { type: 'cover', kind: 'shutter', name: 'Rollladen Wohnzimmer', room: 'Wohnzimmer' }),
      C('binary_sensor.fenster_wz_links', { type: 'detector', kind: 'window', name: 'Fenster WZ links', room: 'Wohnzimmer' }),
      C('binary_sensor.fenster_wz_rechts', { type: 'detector', kind: 'window', name: 'Fenster WZ rechts', room: 'Wohnzimmer' }),
    ] },
  ]);
  const kueche = room('kuche', 'Küche', null, [
    { name: 'Licht', cards: [C('light.kuche_spots', { type: 'light', kind: 'ceiling', name: 'Spots', room: 'Küche' })] },
    { name: 'Geräte', cards: [
      C('switch.shellyplus2pm_c4d8d5a1b2c3_dunstabzug', { type: 'switch', kind: 'fan', name: 'Dunstabzug', room: 'Küche' }),
      C('media_player.kuche', { type: 'media', kind: 'speaker', name: 'Küche', room: 'Küche' }),
    ] },
  ]);
  const schlafzimmer = room('schlafzimmer', 'Schlafzimmer', 'sensor.temp_schlafzimmer_temperature', [
    { name: 'Licht', cards: [
      C('light.bedrom_ceiling', { type: 'light', kind: 'ceiling', name: 'Bedrom Ceiling', room: 'Schlafzimmer' }),
      C('light.hue_white_lamp_1', { type: 'light', kind: 'lamp', name: 'Hue white lamp 1', room: 'Schlafzimmer' }),
    ] },
    { name: 'Klima', cards: [
      C('climate.klimaanlage_schlafzimmer', { type: 'climate', kind: 'thermostat', name: 'Klimaanlage Schlafzimmer', room: 'Schlafzimmer' }),
      C('cover.schlafzimmer_rollo', { type: 'cover', kind: 'blind', name: 'Rollo', room: 'Schlafzimmer' }),
      C('fan.ventilator_schlafzimmer', { type: 'generic', kind: 'fan', name: 'Ventilator Schlafzimmer', room: 'Schlafzimmer' }),
    ] },
  ]);
  const weitere = room('more', 'Weitere', null, [
    { name: 'Licht', cards: [
      C('light.hue_ambiance_spot_1', { type: 'light', kind: 'ceiling', name: 'Hue ambiance spot 1', room: 'Weitere' }),
      C('light.hue_ambiance_spot_2', { type: 'light', kind: 'ceiling', name: 'Hue ambiance spot 2', room: 'Weitere' }),
      C('light.hue_ambiance_spot_3', { type: 'light', kind: 'ceiling', name: 'Hue ambiance spot 3', room: 'Weitere' }),
      C('light.steckdose_weihnachtsbaum', { type: 'light', kind: 'outlet', name: 'Steckdose Weihnachtsbaum', room: 'Weitere' }),
      C('light.hue_color_lamp_3', { type: 'light', kind: 'lamp', name: 'Hue color lamp 3', room: 'Weitere' }),
      C('light.deckenleuchte_kinderzimmer_mit_sternhimmel', { type: 'light', kind: 'ceiling', name: 'Deckenleuchte Kinderzimmer mit Sternhimmel', room: 'Weitere' }),
    ] },
    { name: 'Sicherheit', cards: [
      C('lock.nuki_smart_lock_3_0_pro', { type: 'lock', kind: 'lock', name: 'Nuki Smart Lock 3.0 Pro', room: 'Weitere' }),
      C('binary_sensor.terrassentur', { type: 'detector', kind: 'door', name: 'Terrassentür', room: 'Weitere' }),
      C('binary_sensor.kellerfenster', { type: 'detector', kind: 'window', name: 'Kellerfenster', room: 'Weitere' }),
      C('camera.reolink_e1_zoom', { type: 'camera', kind: 'camera', name: 'Reolink E1 Zoom', room: 'Weitere' }),
      C('switch.tasmota_5f3a21', { type: 'switch', kind: 'outlet', name: 'tasmota_5F3A21', room: 'Weitere' }),
    ] },
    { name: 'Medien', cards: [
      C('media_player.sonos_arc', { type: 'media', kind: 'speaker', name: 'Sonos Arc', room: 'Weitere', size: 'wide' }),
      C('script.kaffee', { type: 'script', kind: 'coffee', name: 'Kaffee kochen', room: 'Weitere', value: 'Skript' }),
    ] },
  ]);
  const rooms = [wohnzimmer, kueche, schlafzimmer, weitere];
  const find = (roomId, id) => rooms.find((r) => r.id === roomId).groups.flatMap((g) => g.cards).find((c) => c.id === id);
  const favourites = [
    find('wohnzimmer', 'light.wohnzimmer_lichter'),
    find('kuche', 'light.kuche_spots'),
    find('more', 'script.kaffee'),
    find('wohnzimmer', 'cover.rollladen_wohnzimmer'),
    find('more', 'media_player.sonos_arc'),
    find('wohnzimmer', 'climate.thermostat_wz'),
  ].map((c) => ({ ...c, size: 'small', fav: true }));
  return {
    lang: L, name: 'Haus Berger', rooms, favourites, find,
    greeting: copy.de.evening,
    status: [{ text: '7 Lichter an' }, { text: 'Terrassentür offen' }, { text: '1 Fenster offen' }],
    weather: weather(S, L, 'weather.haus_berger_vorhersage'),
  };
}
