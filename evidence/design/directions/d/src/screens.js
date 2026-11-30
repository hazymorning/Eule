// Screen definitions for direction D. Values come from the fixtures (data.js).
const fs = require('fs');
const C = require('./components');
const P = require('./palette');
const D = require('./data');
const { icon, card, roomCard, vars, statusbar, navhandle, STR } = C;

const PHOTO = '/tmp/zuhause/photos/d';
const SEEDS = fs.existsSync('/tmp/zuhause/design-d/seeds.json') ? JSON.parse(fs.readFileSync('/tmp/zuhause/design-d/seeds.json', 'utf8')) : {};
const T = D.tidy, G = D.grown;
const s = (id) => D.st(T, id);
const g = (id) => D.st(G, id);
const IMG = (inst, f) => `file://${inst.images}/${f}`;
const R = P.ROOM_SEEDS;
const rnd = (v) => (v < 0 ? -Math.round(-v) : Math.round(v));
const deg = (v) => { const r = rnd(v); return (r < 0 ? '\u2212' + (-r) : String(r)) + '°'; };

// ---------------- tidy home model ----------------
const tidyRooms = [
  { id: 'living_room', name: 'Living Room', icon: 'sofa', temp: 'sensor.living_room_climate_sensor_temperature', lights: ['light.living_room_ceiling', 'light.floor_lamp', 'light.tv_backlight'], photo: 'living-yellow.jpg' },
  { id: 'kitchen', name: 'Kitchen', icon: 'cooking-pot', temp: 'sensor.kitchen_climate_sensor_temperature', lights: ['light.kitchen_ceiling', 'light.under_cabinet_lights'], photo: 'kitchen.jpg' },
  { id: 'dining_room', name: 'Dining Room', icon: 'utensils', temp: 'sensor.dining_room_climate_sensor_temperature', lights: ['light.dining_pendant'] },
  { id: 'hallway', name: 'Hallway', icon: 'door-closed', temp: 'sensor.hallway_motion_temperature', lights: ['light.hallway_ceiling'] },
  { id: 'bedroom', name: 'Bedroom', icon: 'bed-double', temp: 'sensor.bedroom_climate_sensor_temperature', lights: ['light.bedroom_ceiling', 'light.bedside_lamp_left', 'light.bedside_lamp_right'], photo: 'bedroom.jpg' },
  { id: 'kids_room', name: 'Kids Room', icon: 'toy-brick', temp: 'sensor.kids_room_climate_sensor_temperature', lights: ['light.kids_room_ceiling', 'light.night_light'] },
  { id: 'bathroom', name: 'Bathroom', icon: 'bath', temp: 'sensor.bathroom_climate_sensor_temperature', lights: ['light.bathroom_ceiling', 'light.bathroom_mirror_light'] },
  { id: 'office', name: 'Office', icon: 'laptop-minimal', temp: 'sensor.office_climate_sensor_temperature', lights: ['light.desk_lamp', 'light.office_ceiling'] },
  { id: 'garden', name: 'Garden', icon: 'trees', temp: 'sensor.outdoor_sensor_temperature', lights: ['light.garden_path_lights', 'light.patio_wall_light'], photo: 'garden.jpg' },
];
function roomFacts(r, inst = T, lang = 'en') {
  const on = r.lights.filter((l) => D.st(inst, l).state === 'on').length;
  return { temp: r.temp ? D.temp(D.st(inst, r.temp).state, lang) : null, lights: on, lightOn: on > 0 };
}
function seedFor(roomId, photoName) {
  if (photoName && SEEDS[photoName.replace('.jpg', '')]) return SEEDS[photoName.replace('.jpg', '')];
  return R[roomId] || { h: P.hashHue(roomId), C: 0.035 };
}

function tidyFavourites(lang = 'en', extra = {}) {
  const lr = s('light.living_room_ceiling'), kc = s('light.kitchen_ceiling');
  return [
    card({ type: 'light', name: 'Ceiling', state: `${D.pct(D.bri(lr.attributes.brightness), lang)} · Living Room`, icon: 'lamp-ceiling', on: true, level: D.bri(lr.attributes.brightness), more: true, ...(extra[0] || {}) }),
    card({ type: 'light', name: 'Ceiling', state: `${D.pct(D.bri(kc.attributes.brightness), lang)} · Kitchen`, icon: 'lamp-ceiling', on: true, level: D.bri(kc.attributes.brightness), ...(extra[1] || {}) }),
    card({ type: 'switch', name: 'Coffee Machine', state: 'Off · Kitchen', icon: 'coffee', on: s('switch.coffee_machine').state === 'on', ...(extra[2] || {}) }),
    card({ type: 'lock', name: 'Front Door Lock', state: 'Locked · Hallway', icon: 'lock', on: false, ...(extra[3] || {}) }),
  ];
}

function tidyWeather(lang = 'en') {
  const w = s('weather.home_forecast');
  const daily = T.forecast['weather.home_forecast'].daily.slice(1, 5);
  const names = lang === 'de' ? ['Di', 'Mi', 'Do', 'Fr'] : ['Tue', 'Wed', 'Thu', 'Fri'];
  return C.weather({
    icon: C.COND_ICON[w.state], temp: deg(w.attributes.temperature), cond: C.COND_TEXT[lang][w.state],
    days: daily.map((d, i) => ({ day: names[i], icon: C.COND_ICON[d.condition], hi: deg(d.temperature), lo: deg(d.templow) })),
  });
}

// Backdrop image behind controls: blurred 28 dp, then toned with the palette's backdrop
// tones. Tone strength is computed: it starts at 0.50 / 0.66 and rises in 0.04 steps until every text on
// the backdrop meets its contrast at the worst spot (audit.py); these are the results.
const TONE = { light: [0.58, 0.74], dark: [0.62, 0.76] };
function backdrop(file, theme, tone = TONE[theme]) {
  return `<div class="backdrop-img soft" style="background-image:url('${file.startsWith('file:') ? file : `file://${PHOTO}/${file}`}')"></div>
    <div class="backdrop-tone" style="background:linear-gradient(180deg, color-mix(in srgb, var(--bd-top) ${Math.round(tone[0] * 100)}%, transparent) 0%, color-mix(in srgb, var(--bd-bottom) ${Math.round(tone[1] * 100)}%, transparent) 100%)"></div>`;
}

function homeTidy({ theme = 'light', photos = false, fs: fscale = 1, notice = '', offline = false } = {}) {
  const homeSeed = photos ? SEEDS.garden : R.home;
  const rootVars = vars(homeSeed, theme);
  const rooms = tidyRooms.slice(0, 3).map((r) => {
    const f = roomFacts(r);
    const usePhoto = photos && r.photo;
    return roomCard({ name: r.name, icon: r.icon, ...f, photo: usePhoto ? `file://${PHOTO}/${r.photo}` : null, vars: vars(seedFor(r.id, usePhoto ? r.photo : null), theme), disabled: offline });
  }).join('');
  const bg = photos
    ? backdrop('garden.jpg', theme)
    : '';
  const favExtra = offline ? [0, 1, 2, 3].map(() => ({ flags: ['disabled'] })) : {};
  const html = `<div class="screen ${fscale > 1 ? 'tall big-font' : ''} ${photos ? 'on-image' : ''}" style="${rootVars};--fs:${fscale}">${bg}
  ${statusbar()}
  <div class="content">
    <div class="home-header" style="padding-top:4px">
      ${notice || '<div class="t-greet greeting">Good evening</div>'}
      <div class="status">
        <span class="chip">${icon('lightbulb', 24)}<span class="t-name">4 lights on</span></span>
        <span class="chip">${icon('door-open', 24)}<span class="t-name">Patio door open</span></span>
      </div>
    </div>
    <div class="section" style="margin-top:16px"><div class="grid">${tidyFavourites('en', favExtra).join('')}</div></div>
    ${tidyWeather()}
    <div class="section" style="margin-top:8px"><div class="section-head"><span class="t-title">Rooms</span><span class="pill-btn">${icon('layout-grid', 24)}<span class="t-name">All rooms</span></span></div></div>
    <div class="room-row">${rooms}</div>
    <div style="height:40px"></div>
  </div>
  ${navhandle()}</div>`;
  return { html, full: fscale > 1, theme };
}


// ---------------- Living Room ----------------
function livingCards(lang = 'en', over = {}) {
  const lr = s('light.living_room_ceiling');
  const th = s('climate.living_room_thermostat');
  const cs = s('sensor.living_room_climate_sensor_temperature'), hu = s('sensor.living_room_climate_sensor_humidity');
  const sp = s('media_player.living_room_speaker');
  const o = (k, base) => card({ ...base, ...(over[k] || {}) });
  return {
    lights: [
      o('ceiling', { type: 'light', size: 'wide', name: 'Ceiling', icon: 'lamp-ceiling', on: true, level: D.bri(lr.attributes.brightness), value: D.pct(D.bri(lr.attributes.brightness), lang), state: 'Warm white', more: true }),
      o('floor', { type: 'light', name: 'Floor Lamp', icon: 'lamp-floor', on: false, state: STR[lang].off, more: true }),
      o('tv', { type: 'light', name: 'TV Backlight', icon: 'lightbulb', on: false, state: STR[lang].off, more: true }),
    ],
    scenes: [
      o('movie', { type: 'scene', name: 'Movie Night', icon: 'clapperboard', state: '' }),
      o('relax', { type: 'scene', name: 'Relax', icon: 'armchair', state: '' }),
    ],
    climate: [
      o('thermo', { type: 'climate', name: 'Thermostat', icon: 'heater', on: th.state !== 'off', value: D.temp(th.attributes.current_temperature, lang), state: STR[lang].heatingTo(D.temp(th.attributes.temperature, lang, 0)) }),
      o('sensor', { type: 'sensor', name: 'Climate Sensor', icon: 'thermometer', value: D.temp(cs.state, lang), state: `${D.pct(hu.state, lang)} humidity` }),
    ],
    openings: [
      o('blinds', { type: 'cover', size: 'wide', name: 'Blinds', icon: 'blinds', on: true, level: s('cover.living_room_blinds').attributes.current_position, value: D.pct(s('cover.living_room_blinds').attributes.current_position, lang), state: STR[lang].open, more: true }),
      o('patio', { type: 'detector', name: 'Patio Door', icon: 'door-open', on: true, state: STR[lang].open }),
      o('window', { type: 'detector', name: 'Window', icon: 'grid-2x2', on: false, state: STR[lang].closed }),
    ],
    media: [
      o('speaker', { type: 'media', size: 'wide', name: 'Speaker', icon: 'speaker', on: true, state: `${sp.attributes.media_title} · ${sp.attributes.media_artist}`, art: IMG(T, 'media_player.living_room_speaker.jpg'), more: true }),
      o('tvm', { type: 'media', size: 'wide', name: 'TV', icon: 'tv', on: true, state: `${STR[lang].on} · ${s('media_player.living_room_tv').attributes.source}`, more: true }),
    ],
  };
}
const GROUPS = { en: { lights: 'Lights', scenes: 'Scenes', climate: 'Climate', openings: 'Windows and doors', media: 'Music and TV' } };

function roomHeader({ name, icon: ic, facts, photo, theme }) {
  const f = facts.map((x) => `<span class="fact">${icon(x[0], 22)}<span class="t-name">${x[1]}</span></span>`).join('');
  return `<div class="room-head ${photo ? 'photo-head' : ''}">
    ${photo ? `<div class="photo" style="background-image:url('${photo}')"></div><div class="scrim"></div>` : `<div class="big-ic">${icon(ic, 128)}</div>`}
    ${statusbar()}
    <div class="back round-btn">${icon('arrow-left', 24)}</div>
    <div class="title"><div class="t-display">${name}</div><div class="facts">${f}</div></div>
  </div>`;
}
function roomLight({ on = true, level = 75, lang = 'en', label = 'Lights' }) {
  return `<div class="roomlight"><div class="light-switch ${on ? 'on' : ''}">${icon('lightbulb', 30)}</div>
    <div class="slider ${on ? 'on' : ''}">${on ? `<div class="fill" style="width:${level}%"></div>` : ''}<div class="lbl">${icon('sun-dim', 28)}<span class="t-value" style="font-size:calc(22px * var(--fs))">${on ? D.pct(level, lang) : STR[lang].off}</span></div></div></div>`;
}
function groups(cards, lang = 'en', only) {
  const keys = only || Object.keys(cards);
  return keys.map((k) => `<div class="group"><div class="group-head t-label">${GROUPS[lang][k]}</div><div class="grid">${cards[k].join('')}</div></div>`).join('');
}

function livingRoom({ theme = 'light', photo = false, full = false, sheet = '', over = {}, only, extraTop = '', edit = false } = {}) {
  const seed = photo ? SEEDS['living-yellow'] : R.living_room;
  const rv = vars(seed, theme);
  const cards = livingCards('en', over);
  const bg = photo ? backdrop('living-yellow.jpg', theme) : '';
  const html = `<div class="screen ${full ? 'tall' : ''} ${photo ? 'on-image' : ''}" style="${rv}">${bg}
    <div class="content">
      ${roomHeader({ name: 'Living Room', icon: 'sofa', facts: [['thermometer', '21.3°'], ['droplets', '46%']], photo: photo ? `file://${PHOTO}/living-yellow.jpg` : null, theme })}
      ${extraTop}
      ${roomLight({ on: true, level: 75 })}
      <div style="padding:0 var(--margin) 48px">${groups(cards, 'en', only)}</div>
    </div>
    ${sheet}
    ${navhandle()}</div>`;
  return { html, full, theme };
}
const SCREENS = {
  '01-home-light': () => homeTidy({ theme: 'light' }),
  '02-home-dark': () => homeTidy({ theme: 'dark' }),
  '03-home-photo': () => homeTidy({ theme: 'light', photos: true }),
  '06-room-light': () => livingRoom({ theme: 'light' }),
  '06-room-light-full': () => livingRoom({ theme: 'light', full: true }),
  '07-room-dark-photo': () => livingRoom({ theme: 'dark', photo: true }),
};
Object.assign(SCREENS, require('./screens-more')({ T, G, s, g, IMG, R, SEEDS, PHOTO, deg, rnd, tidyRooms, roomFacts, seedFor, tidyFavourites, tidyWeather, backdrop, homeTidy, livingCards, livingRoom, roomHeader, roomLight, groups, GROUPS }));
module.exports = SCREENS;
