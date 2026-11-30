// Card catalog sheets: every card type in every state (small) and in every size.
'use strict';
const U = require('./lib/ui.js');
const D = require('./lib/data.js');
const { icon, cardHtml, page } = U;

const T = D.T;
const base = {
  light: () => D.card(T, 'light.living_room_ceiling', 'light', { name: 'Ceiling', icon: 'lamp-ceiling', details: true }),
  lightOff: () => D.card(T, 'light.floor_lamp', 'light', { name: 'Floor Lamp', icon: 'lamp-floor' }),
  switch: () => D.card(T, 'switch.desk_plug', 'switch', { name: 'Desk Plug', icon: 'plug', power: '62.5 W' }),
  climate: () => D.card(T, 'climate.living_room_thermostat', 'climate', { name: 'Thermostat', icon: 'heater' }),
  climateIdle: () => D.card(T, 'climate.kids_room_thermostat', 'climate', { name: 'Thermostat', icon: 'heater' }),
  cover: () => D.card(T, 'cover.office_blind', 'cover', { name: 'Blind', icon: 'blinds' }),
  media: () => D.card(T, 'media_player.living_room_speaker', 'media', { name: 'Speaker', icon: 'speaker', art: D.IMG('tidy', 'media_player.living_room_speaker.jpg') }),
  mediaIdle: () => D.card(T, 'media_player.kitchen_speaker', 'media', { name: 'Speaker', icon: 'speaker' }),
  scene: () => D.card(T, 'scene.movie_night', 'scene', { name: 'Movie Night', icon: 'palette' }),
  sensor: () => D.card(T, 'sensor.office_climate_sensor_carbon_dioxide', 'sensor', { name: 'Carbon dioxide', icon: 'wind' }),
  door: () => D.card(T, 'binary_sensor.patio_door', 'detector', { name: 'Patio Door', icon: 'door-open' }),
  motion: () => D.card(T, 'binary_sensor.hallway_motion', 'detector', { name: 'Motion', icon: 'footprints' }),
  lock: () => D.card(T, 'lock.front_door_lock', 'lock', { name: 'Front Door Lock', icon: 'lock' }),
  camera: () => D.card(T, 'camera.front_door_camera', 'camera', { name: 'Front Door Camera', icon: 'cctv', still: D.IMG('tidy', 'camera.front_door_camera.jpg'), time: '18:38' }),
  generic: () => D.card(T, 'fan.bedroom_fan', 'generic', { name: 'Fan', icon: 'fan', text: 'Off' }),
};
const NA = (why) => ({ na: why });
const W = (f) => ({ ...f });

// state columns: rest, pressed, on, off, disabled, unavailable, pending, error
function rows() {
  const off = (c) => ({ ...c, on: false, brightness: 0 });
  return [
    ['Light', 'tap toggles, drag sets brightness', [
      { c: base.lightOff() }, { c: base.lightOff(), ui: 'pressed' }, { c: base.light() }, { c: off(base.light()) },
      { c: base.light(), ui: 'disabled' }, { c: base.lightOff(), ui: 'unavailable' }, { c: { ...base.lightOff(), on: true, brightness: 60 }, ui: 'pending' }, { c: base.lightOff(), ui: 'error' }]],
    ['Switch', 'tap toggles', [
      { c: off(base.switch()) }, { c: off(base.switch()), ui: 'pressed' }, { c: base.switch() }, { c: off(base.switch()) },
      { c: base.switch(), ui: 'disabled' }, { c: base.switch(), ui: 'unavailable' }, { c: base.switch(), ui: 'pending', pendingText: 'Switching on' }, { c: off(base.switch()), ui: 'error' }]],
    ['Climate', 'tap opens the sheet', [
      { c: base.climateIdle() }, { c: base.climateIdle(), ui: 'pressed' }, { c: base.climate() }, { c: { ...base.climate(), on: false, mode: 'off', action: 'off' } },
      { c: base.climate(), ui: 'disabled' }, { c: base.climate(), ui: 'unavailable' }, { c: { ...base.climate(), target: 21.5 }, ui: 'pending', pendingText: 'Heating to 21.5°' }, { c: base.climate(), ui: 'error' }]],
    ['Cover', 'tap opens or closes', [
      { c: base.cover() }, { c: base.cover(), ui: 'pressed' }, { c: { ...base.cover(), position: 100 } }, { c: { ...base.cover(), position: 0, on: false } },
      { c: base.cover(), ui: 'disabled' }, { c: base.cover(), ui: 'unavailable' }, { c: { ...base.cover(), position: 30 }, ui: 'pending', pendingText: 'Closing' }, { c: base.cover(), ui: 'error' }]],
    ['Media', 'tap plays or pauses', [
      { c: base.mediaIdle() }, { c: base.mediaIdle(), ui: 'pressed' }, { c: base.media() }, { c: { ...base.media(), on: false, playing: false, mstate: 'paused' } },
      { c: base.media(), ui: 'disabled' }, { c: base.media(), ui: 'unavailable' }, { c: { ...base.media(), on: false, mstate: 'paused' }, ui: 'pending', pendingText: 'Pausing' }, { c: base.media(), ui: 'error' }]],
    ['Scene, script', 'tap runs', [
      { c: base.scene() }, { c: base.scene(), ui: 'pressed' }, { c: base.scene(), done: true, stateOverride: 'Done' }, NA('has no off'),
      { c: base.scene(), ui: 'disabled' }, { c: base.scene(), ui: 'unavailable' }, { c: base.scene(), ui: 'pending', pendingText: 'Starting' }, { c: base.scene(), ui: 'error' }]],
    ['Sensor value', 'shows a value', [
      { c: base.sensor() }, NA('not operable'), NA('has no on'), NA('has no off'),
      { c: base.sensor(), ui: 'disabled' }, { c: base.sensor(), ui: 'unavailable' }, NA('not operable'), NA('not operable')]],
    ['Door, window', 'shows open or closed', [
      { c: { ...base.door(), on: false } }, NA('not operable'), { c: base.door() }, { c: { ...base.door(), on: false } },
      { c: base.door(), ui: 'disabled' }, { c: base.door(), ui: 'unavailable' }, NA('not operable'), NA('not operable')]],
    ['Motion', 'shows motion', [
      { c: base.motion() }, NA('not operable'), { c: { ...base.motion(), on: true } }, { c: base.motion() },
      { c: base.motion(), ui: 'disabled' }, { c: base.motion(), ui: 'unavailable' }, NA('not operable'), NA('not operable')]],
    ['Lock', 'hold only', [
      { c: base.lock() }, { c: base.lock(), hold: 0.4, stateOverride: 'Keep holding' }, { c: { ...base.lock(), on: true, locked: false } }, { c: base.lock() },
      { c: base.lock(), ui: 'disabled' }, { c: base.lock(), ui: 'unavailable' }, { c: { ...base.lock(), on: true }, ui: 'pending', pendingText: 'Unlocking' }, { c: base.lock(), ui: 'error' }]],
    ['Camera still', 'tap opens a larger still', [
      { c: base.camera() }, { c: base.camera(), ui: 'pressed' }, NA('has no on'), NA('has no off'),
      { c: base.camera(), stateOverride: 'Still · 18:32' }, { c: base.camera(), ui: 'unavailable' }, { c: base.camera(), stateOverride: 'Refreshing' }, { c: base.camera(), stateOverride: 'Still not loaded' }]],
    ['Generic', 'toggles if it can, else opens', [
      { c: base.generic() }, { c: base.generic(), ui: 'pressed' }, { c: { ...base.generic(), on: true, text: 'On' } }, { c: base.generic() },
      { c: { ...base.generic(), on: true, text: 'On' }, ui: 'disabled' }, { c: base.generic(), ui: 'unavailable' }, { c: { ...base.generic(), on: true, text: 'On' }, ui: 'pending', pendingText: 'Switching on' }, { c: base.generic(), ui: 'error' }]],
  ];
}

const COLS = ['rest', 'pressed', 'on', 'off', 'disabled', 'unavailable', 'pending', 'error'];
const catCss = `.cat{position:relative;padding:28px 28px 36px;color:var(--ink)}
.cat h1{font-size:26px;line-height:32px;font-weight:600;margin-bottom:4px}
.cat .lead{font-size:15px;line-height:20px;color:var(--ink2);margin-bottom:18px;max-width:1100px}
.crow{display:grid;align-items:start;gap:16px;margin-bottom:18px}
.chead{font-size:14px;line-height:18px;font-weight:600;color:var(--ink2);padding-bottom:2px}
.rlab .t{font-size:16px;line-height:20px;font-weight:600}.rlab .s{font-size:13px;line-height:17px;color:var(--ink2);margin-top:2px}
.na{min-height:104px;border-radius:20px;border:1.5px dashed var(--line);display:flex;align-items:center;justify-content:center;font-size:13px;color:var(--ink2);text-align:center;padding:8px}
.cell .grid{display:block}`;

function statesSheet(theme) {
  const room = { h: 105, cs: 0.045 };
  const tv = U.themeVars({ room, theme });
  const cols = `150px repeat(8, 180px)`;
  const head = `<div class="crow" style="grid-template-columns:${cols}"><div></div>${COLS.map((c) => `<div class="chead">${c}</div>`).join('')}</div>`;
  const body = rows().map(([t, sub, cells]) => `<div class="crow" style="grid-template-columns:${cols}"><div class="rlab" data-nocheck><div class="t">${t}</div><div class="s">${sub}</div></div>${cells.map((x) => (x.na ? `<div class="na" data-nocheck>${x.na}</div>` : `<div class="cell">${cardHtml(x.c, { ui: x.ui, hold: x.hold, stateOverride: x.stateOverride, pendingText: x.pendingText, done: x.done })}</div>`)).join('')}</div>`).join('');
  const html = `<div class="phone tall" style="${tv.css};width:1800px"><div class="bd"></div><div class="cat"><h1 data-nocheck>Cards in every state · ${theme}</h1><div class="lead" data-nocheck>Small size, on the Living Room's generated backdrop. Lit means on, open, playing, heating or unlocked. Pressed scales to 97 % and deepens the surface within one frame. Disabled is the last known state while the phone has no network. Unavailable keeps only the outline. Pending shows the new state at once with a ring until Home Assistant confirms; error returns to the real state and says why.</div>${head}${body}</div></div>`;
  return page(html, { css: catCss, width: 1800 });
}

function sizesSheet(theme, part) {
  const room = { h: 105, cs: 0.045 };
  const tv = U.themeVars({ room, theme });
  const list = [
    ['Light', base.light()], ['Switch', base.switch()], ['Climate', base.climate()], ['Cover', base.cover()], ['Media', base.media()], ['Scene, script', base.scene()],
    ['Sensor value', base.sensor()], ['Door, window', base.door()], ['Motion', { ...base.motion(), on: true }], ['Lock', base.lock()], ['Camera still', base.camera()], ['Generic', { ...base.generic(), on: true, text: 'On' }],
  ].slice(part === 1 ? 0 : 6, part === 1 ? 6 : 12);
  const cols = `150px 180px 372px 372px`;
  const head = `<div class="crow" style="grid-template-columns:${cols}"><div></div><div class="chead">small · 1 × 1</div><div class="chead">wide · 2 × 1</div><div class="chead">large · 2 × 2</div></div>`;
  const body = list.map(([t, c]) => `<div class="crow" style="grid-template-columns:${cols}"><div class="rlab" data-nocheck><div class="t">${t}</div></div>${['small', 'wide', 'large'].map((sz) => `<div class="cell">${cardHtml(c, { size: sz })}</div>`).join('')}</div>`).join('');
  const html = `<div class="phone tall" style="${tv.css};width:1180px"><div class="bd"></div><div class="cat"><h1 data-nocheck>Cards in every size · ${theme} · ${part} of 2</h1><div class="lead" data-nocheck>Grid of two columns, 12 dp gap, 20 dp margin. Small 1 × 1 (180 × 104 dp on a 412 dp phone), wide 2 × 1 (372 × 104), large 2 × 2 (372 × 220). A larger card shows the same thing bigger; it never adds a second action.</div>${head}${body}</div></div>`;
  return page(html, { css: catCss, width: 1180 });
}

module.exports = { statesSheet, sizesSheet };
