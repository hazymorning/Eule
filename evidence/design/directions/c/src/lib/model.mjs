// The two homes as self-setup would arrange them (brief 3.3), with values from the fixtures.
import path from 'node:path';
import { tidyRaw as T, grownRaw as G, lightOf, val, attr, fmtTemp, weatherOf } from './data.mjs';

const L = (raw, id, name, extra = {}) => ({ type: 'light', id, name, light: lightOf(raw, id), ...extra });
const SW = (raw, id, name, kind = 'outlet', extra = {}) => ({ type: 'switch', id, name, kind, on: val(raw, id) === 'on', unavailable: val(raw, id) === 'unavailable', ...extra });
const CL = (raw, id, name, extra = {}) => ({
  type: 'climate', id, name, mode: val(raw, id), current: attr(raw, id, 'current_temperature'),
  target: attr(raw, id, 'temperature'), action: attr(raw, id, 'hvac_action') || (val(raw, id) === 'heat' ? 'heating' : 'off'), ...extra,
});
const CV = (raw, id, name, extra = {}) => ({
  type: 'cover', id, name, state: val(raw, id), position: attr(raw, id, 'current_position') ?? (val(raw, id) === 'open' ? 100 : 0),
  kind: attr(raw, id, 'device_class') || 'blind', ...extra,
});
const MP = (raw, id, name, extra = {}) => ({
  type: 'media', id, name, state: val(raw, id), title: attr(raw, id, 'media_title'), artist: attr(raw, id, 'media_artist'),
  source: attr(raw, id, 'source'), kind: attr(raw, id, 'device_class') || 'speaker', volume: attr(raw, id, 'volume_level'), ...extra,
});
const SC = (raw, id, name, extra = {}) => ({ type: 'scene', id, name, script: id.startsWith('script.'), ...extra });
const SE = (raw, id, name, extra = {}) => ({
  type: 'sensor', id, name, value: val(raw, id), unit: attr(raw, id, 'unit_of_measurement'), kind: attr(raw, id, 'device_class'), ...extra,
});
const DT = (raw, id, name, extra = {}) => ({
  type: 'detector', id, name, on: val(raw, id) === 'on', unavailable: val(raw, id) === 'unavailable', kind: attr(raw, id, 'device_class'), ...extra,
});
const LK = (raw, id, name, extra = {}) => ({ type: 'lock', id, name, locked: val(raw, id) === 'locked', ...extra });
const CA = (raw, id, name, still, extra = {}) => ({ type: 'camera', id, name, still, ...extra });
const GE = (raw, id, name, stateText, icon, extra = {}) => ({ type: 'generic', id, name, stateText, icon, ...extra });

const timg = (f) => path.join(T.images, f);
const gimg = (f) => path.join(G.images, f);

export const PHOTOS = process.env.PHOTOS || '/tmp/zuhause/photos/c';

// ---------------------------------------------------------------- tidy, English
const t = {
  living_room: {
    id: 'living_room', name: 'Living Room', icon: 'living', temp: val(T, 'sensor.living_room_climate_sensor_temperature'),
    humidity: val(T, 'sensor.living_room_climate_sensor_humidity'), photo: `${PHOTOS}/living-room.jpg`,
    groups: [
      { title: 'lights', cards: [
        L(T, 'light.living_room_ceiling', 'Ceiling', { size: 'wide' }),
        L(T, 'light.floor_lamp', 'Floor Lamp'),
        L(T, 'light.tv_backlight', 'TV Backlight'),
      ] },
      { title: 'climate', cards: [
        CL(T, 'climate.living_room_thermostat', 'Thermostat'),
        SE(T, 'sensor.living_room_climate_sensor_temperature', 'Climate Sensor', { secondary: `${val(T, 'sensor.living_room_climate_sensor_humidity')}%` }),
      ] },
      { title: 'openings', cards: [
        CV(T, 'cover.living_room_blinds', 'Blinds'),
        DT(T, 'binary_sensor.patio_door', 'Patio Door'),
        DT(T, 'binary_sensor.living_room_window', 'Window'),
      ] },
      { title: 'media', cards: [
        MP(T, 'media_player.living_room_speaker', 'Speaker', { art: timg('media_player.living_room_speaker.jpg'), size: 'wide' }),
        MP(T, 'media_player.living_room_tv', 'TV'),
      ] },
      { title: 'scenes', cards: [SC(T, 'scene.movie_night', 'Movie Night'), SC(T, 'scene.relax', 'Relax')] },
    ],
  },
  kitchen: {
    id: 'kitchen', name: 'Kitchen', icon: 'kitchen', temp: val(T, 'sensor.kitchen_climate_sensor_temperature'),
    humidity: val(T, 'sensor.kitchen_climate_sensor_humidity'), photo: `${PHOTOS}/kitchen.jpg`,
    groups: [
      { title: 'lights', cards: [L(T, 'light.kitchen_ceiling', 'Ceiling'), L(T, 'light.under_cabinet_lights', 'Under Cabinet Lights')] },
      { title: 'climate', cards: [SE(T, 'sensor.kitchen_climate_sensor_temperature', 'Climate Sensor', { secondary: `${val(T, 'sensor.kitchen_climate_sensor_humidity')}%` })] },
      { title: 'more', cards: [
        SW(T, 'switch.coffee_machine', 'Coffee Machine', 'coffee'),
        MP(T, 'media_player.kitchen_speaker', 'Speaker'),
        DT(T, 'binary_sensor.kitchen_window', 'Window'),
      ] },
    ],
  },
  dining_room: {
    id: 'dining_room', name: 'Dining Room', icon: 'dining', temp: val(T, 'sensor.dining_room_climate_sensor_temperature'), photo: `${PHOTOS}/dining.jpg`,
    groups: [{ title: 'lights', cards: [L(T, 'light.dining_pendant', 'Dining Pendant')] }, { title: 'scenes', cards: [SC(T, 'scene.dinner', 'Dinner')] }],
  },
  hallway: {
    id: 'hallway', name: 'Hallway', icon: 'hallway', temp: val(T, 'sensor.hallway_motion_temperature'),
    groups: [
      { title: 'lights', cards: [L(T, 'light.hallway_ceiling', 'Ceiling')] },
      { title: 'openings', cards: [LK(T, 'lock.front_door_lock', 'Front Door Lock'), DT(T, 'binary_sensor.hallway_motion', 'Motion')] },
      { title: 'more', cards: [CA(T, 'camera.front_door_camera', 'Front Door Camera', timg('camera.front_door_camera.jpg')), GE(T, 'vacuum.robot_vacuum', 'Robot Vacuum', 'docked', 'vacuum')] },
    ],
  },
  bedroom: {
    id: 'bedroom', name: 'Bedroom', icon: 'bedroom', temp: val(T, 'sensor.bedroom_climate_sensor_temperature'),
    groups: [
      { title: 'lights', cards: [L(T, 'light.bedroom_ceiling', 'Ceiling'), L(T, 'light.bedside_lamp_left', 'Bedside Lamp Left'), L(T, 'light.bedside_lamp_right', 'Bedside Lamp Right')] },
      { title: 'climate', cards: [CL(T, 'climate.bedroom_thermostat', 'Thermostat'), GE(T, 'fan.bedroom_fan', 'Fan', 'off', 'fan')] },
      { title: 'openings', cards: [CV(T, 'cover.bedroom_shutter', 'Shutter')] },
    ],
  },
  kids_room: {
    id: 'kids_room', name: 'Kids Room', icon: 'kids', temp: val(T, 'sensor.kids_room_climate_sensor_temperature'),
    groups: [
      { title: 'lights', cards: [L(T, 'light.night_light', 'Night Light'), L(T, 'light.kids_room_ceiling', 'Ceiling')] },
      { title: 'climate', cards: [CL(T, 'climate.kids_room_thermostat', 'Thermostat')] },
      { title: 'scenes', cards: [SC(T, 'script.bedtime_story', 'Bedtime Story')] },
    ],
  },
  bathroom: {
    id: 'bathroom', name: 'Bathroom', icon: 'bathroom', temp: val(T, 'sensor.bathroom_climate_sensor_temperature'),
    groups: [
      { title: 'lights', cards: [L(T, 'light.bathroom_ceiling', 'Ceiling'), L(T, 'light.bathroom_mirror_light', 'Mirror Light')] },
      { title: 'climate', cards: [CL(T, 'climate.bathroom_thermostat', 'Thermostat'), SW(T, 'switch.towel_warmer', 'Towel Warmer', 'heat')] },
    ],
  },
  office: {
    id: 'office', name: 'Office', icon: 'office', temp: val(T, 'sensor.office_climate_sensor_temperature'),
    groups: [
      { title: 'lights', cards: [L(T, 'light.desk_lamp', 'Desk Lamp'), L(T, 'light.office_ceiling', 'Ceiling')] },
      { title: 'more', cards: [SW(T, 'switch.desk_plug', 'Desk Plug'), CV(T, 'cover.office_blind', 'Blind'), MP(T, 'media_player.office_speaker', 'Speaker', { art: timg('media_player.office_speaker.jpg') })] },
      { title: 'climate', cards: [SE(T, 'sensor.office_climate_sensor_temperature', 'Climate Sensor', { secondary: `${val(T, 'sensor.office_climate_sensor_humidity')}%` })] },
    ],
  },
  garden: {
    id: 'garden', name: 'Garden', icon: 'garden', temp: val(T, 'sensor.outdoor_sensor_temperature'),
    groups: [
      { title: 'lights', cards: [L(T, 'light.patio_wall_light', 'Patio Wall Light'), L(T, 'light.garden_path_lights', 'Path Lights')] },
      { title: 'more', cards: [CV(T, 'cover.garden_gate', 'Garden Gate'), GE(T, 'valve.irrigation', 'Irrigation', 'closed', 'valve'), CA(T, 'camera.garden_camera', 'Garden Camera', timg('camera.garden_camera.jpg'))] },
    ],
  },
};

export function roomLights(room) {
  return room.groups.flatMap((g) => g.cards).filter((c) => c.type === 'light').map((c) => c.light);
}

export const tidy = {
  lang: 'en', name: T.config.location_name,
  rooms: [t.living_room, t.kitchen, t.dining_room, t.hallway, t.bedroom, t.kids_room, t.bathroom, t.office, t.garden],
  byId: t,
  weather: weatherOf(T, 'weather.home_forecast', 'en'),
  favourites: [
    { ...L(T, 'light.living_room_ceiling', 'Ceiling'), room: 'Living Room' },
    { ...L(T, 'light.kitchen_ceiling', 'Ceiling'), room: 'Kitchen' },
    { ...LK(T, 'lock.front_door_lock', 'Front Door Lock'), room: 'Hallway' },
    { ...CL(T, 'climate.living_room_thermostat', 'Thermostat'), room: 'Living Room' },
    { ...MP(T, 'media_player.living_room_speaker', 'Speaker'), room: 'Living Room' },
    { ...SC(T, 'scene.movie_night', 'Movie Night'), room: 'Living Room' },
  ],
  status: [
    { icon: 'glow', text: '4 lights on' },
    { icon: 'door-enter', text: 'Patio door open' },
  ],
};

// ---------------------------------------------------------------- grown, German
const g = {
  wohnzimmer: {
    id: 'wohnzimmer', name: 'Wohnzimmer', icon: 'living', temp: attr(G, 'climate.thermostat_wz', 'current_temperature'),
    groups: [
      { title: 'lights', cards: [L(G, 'light.wohnzimmer_lichter', 'Wohnzimmer Lichter', { size: 'wide' })] },
      { title: 'climate', cards: [CL(G, 'climate.thermostat_wz', 'Thermostat WZ'), SE(G, 'sensor.netatmo_wetterstation_co2', 'Netatmo Wetterstation CO2')] },
      { title: 'openings', cards: [CV(G, 'cover.rollladen_wohnzimmer', 'Rollladen Wohnzimmer'), DT(G, 'binary_sensor.fenster_wz_links', 'Fenster WZ links'), DT(G, 'binary_sensor.fenster_wz_rechts', 'Fenster WZ rechts')] },
      { title: 'media', cards: [MP(G, 'media_player.sonos_arc', 'Sonos Arc', { art: gimg('media_player.sonos_arc.jpg') }), MP(G, 'media_player.lg_webos_tv_oled55c1', 'LG webOS TV OLED55C1')] },
    ],
  },
  kuche: {
    id: 'kuche', name: 'Küche', icon: 'kitchen', temp: null,
    groups: [{ title: 'lights', cards: [L(G, 'light.kuche_spots', 'Küche Spots')] }, { title: 'more', cards: [SW(G, 'switch.shellyplus2pm_c4d8d5a1b2c3_dunstabzug', 'Dunstabzug', 'fan'), MP(G, 'media_player.kuche', 'Küche')] }],
  },
  schlafzimmer: {
    id: 'schlafzimmer', name: 'Schlafzimmer', icon: 'bedroom', temp: val(G, 'sensor.temp_schlafzimmer_temperature'),
    groups: [
      { title: 'lights', cards: [L(G, 'light.bedrom_ceiling', 'Bedrom Ceiling'), L(G, 'light.hue_white_lamp_1', 'Hue white lamp 1')] },
      { title: 'climate', cards: [CL(G, 'climate.klimaanlage_schlafzimmer', 'Klimaanlage Schlafzimmer'), GE(G, 'fan.ventilator_schlafzimmer', 'Ventilator Schlafzimmer', 'off', 'fan')] },
      { title: 'openings', cards: [CV(G, 'cover.schlafzimmer_rollo', 'Schlafzimmer Rollo')] },
    ],
  },
  weitere: {
    id: 'weitere', name: 'Weitere', icon: 'more', temp: null, isMore: true, deviceCount: 41,
    groups: [{ title: 'lights', cards: [L(G, 'light.steckdose_weihnachtsbaum', 'Steckdose Weihnachtsbaum'), L(G, 'light.hue_color_lamp_3', 'Hue color lamp 3')] }],
  },
};

export const grown = {
  lang: 'de', name: G.config.location_name,
  rooms: [g.wohnzimmer, g.kuche, g.schlafzimmer, g.weitere],
  byId: g,
  weather: weatherOf(G, 'weather.haus_berger_vorhersage', 'de'),
  favourites: [
    { ...L(G, 'light.wohnzimmer_lichter', 'Wohnzimmer Lichter'), room: 'Wohnzimmer' },
    { ...L(G, 'light.kuche_spots', 'Küche Spots'), room: 'Küche' },
    { ...LK(G, 'lock.nuki_smart_lock_3_0_pro', 'Nuki Smart Lock 3.0 Pro'), room: 'Weitere' },
    { ...SC(G, 'script.kaffee', 'Kaffee kochen'), room: 'Weitere' },
  ],
  status: [
    { icon: 'glow', text: '4 Lichter an' },
    { icon: 'door-enter', text: 'Terrassentür und 1 Fenster offen' },
  ],
};

export { fmtTemp };
