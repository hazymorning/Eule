// Homes as self-setup would generate them, with every value read from the lab fixtures.
'use strict';
const fs = require('fs');
const path = require('path');
const FIX = '/home/user/Eule-workspace/evidence/ha-lab/fixtures';
const IMG = (inst, f) => `file://${FIX}/${inst}/images/${f}`;

function states(inst) {
  const m = {};
  for (const s of JSON.parse(fs.readFileSync(path.join(FIX, inst, 'get_states.json')))) m[s.entity_id] = s;
  return m;
}
const T = states('tidy');
const G = states('grown');

const pct = (b) => (b == null ? null : Math.round((b / 255) * 100));

// Build a card from a state object. `type` follows the card type rules; `o` adds the name, icon, size.
function card(S, id, type, o = {}) {
  const s = S[id];
  if (!s) throw new Error('missing ' + id);
  const a = s.attributes;
  const c = { id, type, size: 'small', ...o };
  const st = s.state;
  if (st === 'unavailable') c.ui = 'unavailable';
  switch (type) {
    case 'light':
      c.on = st === 'on';
      c.brightness = c.on ? (a.brightness != null ? pct(a.brightness) : 100) : 0;
      c.dimmable = !(a.supported_color_modes || []).includes('onoff');
      c.colour = (a.supported_color_modes || []).some((m) => ['hs', 'xy', 'rgb'].includes(m));
      c.temp = (a.supported_color_modes || []).includes('color_temp');
      c.details = c.dimmable;
      break;
    case 'switch': c.on = st === 'on'; break;
    case 'climate':
      c.current = a.current_temperature; c.target = a.temperature; c.action = a.hvac_action; c.mode = st;
      c.on = a.hvac_action === 'heating' || a.hvac_action === 'cooling';
      break;
    case 'cover':
      c.position = a.current_position != null ? a.current_position : st === 'open' ? 100 : 0;
      c.on = c.position > 0; c.kind = a.device_class; c.details = a.current_position != null;
      break;
    case 'media':
      c.playing = st === 'playing'; c.on = st === 'playing' || st === 'on';
      c.title = a.media_title; c.artist = a.media_artist; c.mstate = st; c.kind = a.device_class;
      c.volume = a.volume_level != null ? Math.round(a.volume_level * 100) : null; c.source = a.source; c.details = true;
      break;
    case 'detector': c.on = st === 'on'; c.kind = a.device_class; break;
    case 'lock': c.locked = st === 'locked'; c.on = st === 'unlocked'; break;
    case 'sensor': c.value = st; c.unit = a.unit_of_measurement; c.kind = a.device_class; break;
    case 'generic': c.raw = st; c.on = st === 'on'; break;
    default: break;
  }
  return c;
}

// ---------- Maple House (tidy, English) ----------
const L = (id, name, icon, o) => card(T, id, 'light', { name, icon, ...o });
const tidyRooms = [
  { key: 'living_room', name: 'Living Room', level: 'Ground Floor', temp: +T['sensor.living_room_climate_sensor_temperature'].state, humidity: +T['sensor.living_room_climate_sensor_humidity'].state, photo: 'living.jpg',
    groups: [
      { title: 'Lights', cards: [L('light.living_room_ceiling', 'Ceiling', 'lamp-ceiling'), L('light.floor_lamp', 'Floor Lamp', 'lamp-floor'), L('light.tv_backlight', 'TV Backlight', 'lightbulb')] },
      { title: 'Scenes', cards: [card(T, 'scene.movie_night', 'scene', { name: 'Movie Night', icon: 'palette' }), card(T, 'scene.relax', 'scene', { name: 'Relax', icon: 'palette' })] },
      { title: 'Heating and blinds', cards: [card(T, 'climate.living_room_thermostat', 'climate', { name: 'Thermostat', icon: 'heater' }), card(T, 'cover.living_room_blinds', 'cover', { name: 'Blinds', icon: 'blinds' })] },
      { title: 'Music and TV', cards: [card(T, 'media_player.living_room_speaker', 'media', { name: 'Speaker', icon: 'speaker', size: 'wide', art: IMG('tidy', 'media_player.living_room_speaker.jpg') }), card(T, 'media_player.living_room_tv', 'media', { name: 'TV', icon: 'tv', size: 'wide' })] },
      { title: 'Doors and windows', cards: [card(T, 'binary_sensor.patio_door', 'detector', { name: 'Patio Door', icon: 'door-open' }), card(T, 'binary_sensor.living_room_window', 'detector', { name: 'Window', icon: 'app-window' })] },
    ] },
  { key: 'kitchen', name: 'Kitchen', level: 'Ground Floor', temp: +T['sensor.kitchen_climate_sensor_temperature'].state, humidity: 52, photo: 'kitchen.jpg',
    groups: [
      { title: 'Lights', cards: [L('light.kitchen_ceiling', 'Ceiling', 'lamp-ceiling'), L('light.under_cabinet_lights', 'Under Cabinet Lights', 'lightbulb')] },
      { title: 'Music', cards: [card(T, 'media_player.kitchen_speaker', 'media', { name: 'Speaker', icon: 'speaker', size: 'wide' })] },
      { title: 'Other', cards: [card(T, 'switch.coffee_machine', 'switch', { name: 'Coffee Machine', icon: 'coffee', power: T['sensor.coffee_machine_power'].state + ' W' }), card(T, 'binary_sensor.kitchen_window', 'detector', { name: 'Window', icon: 'app-window' })] },
    ] },
  { key: 'dining_room', name: 'Dining Room', level: 'Ground Floor', temp: +T['sensor.dining_room_climate_sensor_temperature'].state,
    groups: [{ title: null, cards: [L('light.dining_pendant', 'Pendant', 'lamp-ceiling'), card(T, 'scene.dinner', 'scene', { name: 'Dinner', icon: 'utensils' })] }] },
  { key: 'hallway', name: 'Hallway', level: 'Ground Floor', temp: +T['sensor.hallway_motion_temperature'].state,
    groups: [{ title: null, cards: [L('light.hallway_ceiling', 'Ceiling', 'lamp-ceiling'), card(T, 'lock.front_door_lock', 'lock', { name: 'Front Door Lock', icon: 'lock' }),
      card(T, 'camera.front_door_camera', 'camera', { name: 'Front Door Camera', icon: 'cctv', size: 'large', still: IMG('tidy', 'camera.front_door_camera.jpg'), time: '18:38' }),
      card(T, 'binary_sensor.hallway_motion', 'detector', { name: 'Motion', icon: 'footprints' }), card(T, 'vacuum.robot_vacuum', 'generic', { name: 'Robot Vacuum', icon: 'bot', text: 'Docked' })] }] },
  { key: 'bedroom', name: 'Bedroom', level: 'First Floor', temp: +T['sensor.bedroom_climate_sensor_temperature'].state, humidity: 51, photo: 'bedroom.jpg',
    groups: [
      { title: 'Lights', cards: [L('light.bedroom_ceiling', 'Ceiling', 'lamp-ceiling'), L('light.bedside_lamp_left', 'Bedside Lamp Left', 'lamp-desk'), L('light.bedside_lamp_right', 'Bedside Lamp Right', 'lamp-desk')] },
      { title: 'Heating and blinds', cards: [card(T, 'climate.bedroom_thermostat', 'climate', { name: 'Thermostat', icon: 'heater' }), card(T, 'cover.bedroom_shutter', 'cover', { name: 'Shutter', icon: 'blinds' })] },
      { title: 'Other', cards: [card(T, 'fan.bedroom_fan', 'generic', { name: 'Fan', icon: 'fan', text: 'Off' })] },
    ] },
  { key: 'kids_room', name: 'Kids Room', level: 'First Floor', temp: +T['sensor.kids_room_climate_sensor_temperature'].state,
    groups: [{ title: null, cards: [L('light.kids_room_ceiling', 'Ceiling', 'lamp-ceiling'), L('light.night_light', 'Night Light', 'moon'), card(T, 'script.bedtime_story', 'scene', { name: 'Bedtime Story', icon: 'palette' }), card(T, 'climate.kids_room_thermostat', 'climate', { name: 'Thermostat', icon: 'heater' })] }] },
  { key: 'bathroom', name: 'Bathroom', level: 'First Floor', temp: +T['sensor.bathroom_climate_sensor_temperature'].state,
    groups: [{ title: null, cards: [L('light.bathroom_ceiling', 'Ceiling', 'lamp-ceiling'), L('light.bathroom_mirror_light', 'Mirror Light', 'lightbulb'), card(T, 'climate.bathroom_thermostat', 'climate', { name: 'Thermostat', icon: 'heater' }), card(T, 'switch.towel_warmer', 'switch', { name: 'Towel Warmer', icon: 'heater' }), card(T, 'binary_sensor.bathroom_window', 'detector', { name: 'Window', icon: 'app-window' })] }] },
  { key: 'office', name: 'Office', level: 'First Floor', temp: +T['sensor.office_climate_sensor_temperature'].state,
    groups: [{ title: null, cards: [L('light.office_ceiling', 'Ceiling', 'lamp-ceiling'), L('light.desk_lamp', 'Desk Lamp', 'lamp-desk'), card(T, 'cover.office_blind', 'cover', { name: 'Blind', icon: 'blinds' }), card(T, 'switch.desk_plug', 'switch', { name: 'Desk Plug', icon: 'plug', power: T['sensor.desk_plug_power'].state + ' W' }), card(T, 'media_player.office_speaker', 'media', { name: 'Speaker', icon: 'speaker', size: 'wide', art: IMG('tidy', 'media_player.office_speaker.jpg') })] }] },
  { key: 'garden', name: 'Garden', level: null, temp: +T['sensor.outdoor_sensor_temperature'].state, photo: null,
    groups: [{ title: null, cards: [L('light.garden_path_lights', 'Path Lights', 'lightbulb'), L('light.patio_wall_light', 'Patio Wall Light', 'lamp-wall-down'), card(T, 'cover.garden_gate', 'cover', { name: 'Gate', icon: 'fence' }), card(T, 'valve.irrigation', 'generic', { name: 'Irrigation', icon: 'droplets', text: 'Closed' }), card(T, 'camera.garden_camera', 'camera', { name: 'Camera', icon: 'cctv', size: 'large', still: IMG('tidy', 'camera.garden_camera.jpg'), time: '18:38' })] }] },
  { key: 'more', name: 'More', level: null, temp: null,
    groups: [{ title: null, cards: [card(T, 'scene.good_morning', 'scene', { name: 'Good Morning', icon: 'sunrise' }), card(T, 'script.good_night', 'scene', { name: 'Good Night', icon: 'moon' }), card(T, 'input_boolean.guest_mode', 'generic', { name: 'Guest Mode', icon: 'house', text: 'Off' })] }] },
];

for (const r of tidyRooms) {
  const lights = r.groups.flatMap((g) => g.cards).filter((c) => c.type === 'light');
  r.lightsTotal = lights.length; r.lightsOn = lights.filter((c) => c.on).length;
  const on = lights.filter((c) => c.on && c.dimmable);
  r.brightness = on.length ? Math.round(on.reduce((s, c) => s + c.brightness, 0) / on.length) : 0;
}

const weatherTidy = (() => {
  const w = T['weather.home_forecast'];
  const f = JSON.parse(fs.readFileSync(path.join(FIX, 'tidy/weather_subscribe_forecast.json')))['weather.home_forecast'];
  return { now: w.attributes.temperature, condition: w.state, feels: w.attributes.apparent_temperature, daily: f.daily.slice(1, 5), hourly: f.hourly };
})();

// ---------- Haus Berger (grown, German; generated layout after the room proposal was confirmed) ----------
const GL = (id, name, icon, o) => card(G, id, 'light', { name, icon, ...o });
const grownRooms = [
  { key: 'wohnzimmer', name: 'Wohnzimmer', temp: null, lightsOn: 3, lightsTotal: 4, groups: [
    { title: 'Licht', cards: [GL('light.wohnzimmer_lichter', 'Lichter', 'lamp-floor', { count: 3 }), GL('light.livng_room_lamp', 'Livng Room Lamp', 'lamp')] },
    { title: 'Szenen', cards: [card(G, 'scene.abendstimmung', 'scene', { name: 'Abendstimmung', icon: 'palette' }), card(G, 'scene.kino', 'scene', { name: 'Kino', icon: 'palette' })] },
    { title: 'Heizung und Rollläden', cards: [card(G, 'climate.thermostat_wz', 'climate', { name: 'Thermostat', icon: 'heater' }), card(G, 'cover.rollladen_wohnzimmer', 'cover', { name: 'Rollladen', icon: 'blinds' })] },
    { title: 'Sonstiges', cards: [card(G, 'sensor.netatmo_wetterstation_co2', 'sensor', { name: 'CO2', icon: 'wind' })] },
    { title: 'Türen und Fenster', cards: [card(G, 'binary_sensor.fenster_wz_links', 'detector', { name: 'Fenster WZ links', icon: 'app-window' }), card(G, 'binary_sensor.fenster_wz_rechts', 'detector', { name: 'Fenster WZ rechts', icon: 'app-window' })] },
  ] },
  { key: 'kuche', name: 'Küche', temp: null, lightsOn: 3, lightsTotal: 4, groups: [{ title: null, cards: [GL('light.kuche_spots', 'Spots', 'lamp-ceiling'), card(G, 'media_player.kuche', 'media', { name: 'Sonos One', icon: 'speaker', size: 'wide' }), card(G, 'switch.shellyplus2pm_c4d8d5a1b2c3_dunstabzug', 'switch', { name: 'Dunstabzug', icon: 'air-vent' })] }] },
  { key: 'schlafzimmer', name: 'Schlafzimmer', temp: +G['sensor.temp_schlafzimmer_temperature'].state, lightsOn: 1, lightsTotal: 2, groups: [{ title: null, cards: [GL('light.bedrom_ceiling', 'Bedrom Ceiling', 'lamp-ceiling'), GL('light.hue_white_lamp_1', 'Hue white lamp 1', 'lamp-desk'), card(G, 'climate.klimaanlage_schlafzimmer', 'climate', { name: 'Klimaanlage', icon: 'air-vent' }), card(G, 'cover.schlafzimmer_rollo', 'cover', { name: 'Rollo', icon: 'blinds' }), card(G, 'fan.ventilator_schlafzimmer', 'generic', { name: 'Ventilator', icon: 'fan', text: 'Aus' })] }] },
  { key: 'flur', name: 'Flur', temp: null, lightsOn: 0, lightsTotal: 2, groups: [{ title: null, cards: [GL('light.shelly1_ab12cd', 'Licht', 'lamp-ceiling'), GL('light.tradfri_bulb_e14_w_op_ch_400lm', 'Nachtlicht', 'moon'), card(G, 'binary_sensor.pir_flur', 'detector', { name: 'PIR', icon: 'footprints' }), card(G, 'binary_sensor.rauchmelder_flur', 'detector', { name: 'Rauchmelder', icon: 'alarm-smoke' })] }] },
  { key: 'bad', name: 'Bad', temp: +G['sensor.temperatur_bad_temperature'].state, lightsOn: 0, lightsTotal: 2, groups: [{ title: null, cards: [GL('light.x_spot_bad_1', 'Spot Bad 1', 'lamp-ceiling'), GL('light.x_spot_bad_2', 'Spot Bad 2', 'lamp-ceiling'), card(G, 'climate.heizung_bad', 'climate', { name: 'Heizung', icon: 'heater' }), card(G, 'binary_sensor.fenster_bad', 'detector', { name: 'Fenster', icon: 'app-window' })] }] },
  { key: 'kinderzimmer', name: 'Kinderzimmer', temp: +G['sensor.temperatur_luftfeuchte_kinderzimmer_temperature'].state, lightsOn: 0, lightsTotal: 2, groups: [{ title: null, cards: [GL('light.deckenleuchte_kinderzimmer_mit_sternhimmel', 'Deckenleuchte Kinderzimmer mit Sternhimmel', 'lamp-ceiling'), GL('light.kidsroom_lamp', 'Lamp', 'lamp'), card(G, 'climate.trv_kinderzimmer', 'climate', { name: 'TRV', icon: 'heater' }), card(G, 'binary_sensor.fenster_kinderzimmer', 'detector', { name: 'Fenster', icon: 'app-window' })] }] },
  { key: 'weitere', name: 'Weitere', temp: null, lightsOn: 1, lightsTotal: 6, groups: [
    { title: 'Licht', cards: [GL('light.hue_color_lamp_2', 'Hue color lamp 2', 'lightbulb'), GL('light.hue_color_lamp_3', 'Hue color lamp 3', 'lightbulb'), GL('light.hue_go', 'Hue Go', 'lamp'), GL('light.steckdose_weihnachtsbaum', 'Steckdose Weihnachtsbaum', 'trees'), GL('light.tradfri_bulb_e27_ws_opal_980lm', 'TRADFRI bulb E27 WS opal 980lm', 'lightbulb')] },
    { title: 'Sicherheit', cards: [card(G, 'lock.nuki_smart_lock_3_0_pro', 'lock', { name: 'Nuki Smart Lock 3.0 Pro', icon: 'lock' }), card(G, 'camera.reolink_e1_zoom', 'camera', { name: 'Reolink E1 Zoom', icon: 'cctv', size: 'wide' })] },
    { title: 'Sonstiges', cards: [card(G, 'switch.tasmota_5f3a21', 'switch', { name: 'Nous A1T', icon: 'plug' }), card(G, 'switch.kaffeemaschine', 'switch', { name: 'Kaffeemaschine', icon: 'coffee' }), card(G, 'cover.garagen_tor', 'cover', { name: 'Garagen-Tor', icon: 'warehouse' }), card(G, 'vacuum.robi', 'generic', { name: 'Robi', icon: 'bot', text: 'Angedockt' })] },
  ] },
];
const weatherGrown = (() => {
  const w = G['weather.haus_berger_vorhersage'];
  const f = JSON.parse(fs.readFileSync(path.join(FIX, 'grown/weather_subscribe_forecast.json')))['weather.haus_berger_vorhersage'];
  return { now: w.attributes.temperature, condition: w.state, daily: f.daily.slice(1, 5), hourly: f.hourly };
})();

module.exports = { T, G, card, tidyRooms, grownRooms, weatherTidy, weatherGrown, IMG, pct };
