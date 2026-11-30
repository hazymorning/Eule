// Card catalog sheets: every card type x every state, in small, wide and large.
'use strict';
const { palette, vars, HUES } = require('./palette');
const { card, esc } = require('./ui');
const { build } = require('./model');
const { T } = require('./data');

const STATES = ['rest', 'pressed', 'on', 'off', 'disabled', 'unavailable', 'pending', 'error'];

// For each type: a builder of the eight state variants. null = the state does not apply to this type.
function rows(lang, size) {
  const t = T[lang];
  const b = build('tidy', lang, null);
  const v = (base, o) => Object.assign({}, base, { size }, o);
  const L = b('light', 'light.floor_lamp', size, { name: 'Floor Lamp' });
  const S = b('switch', 'switch.coffee_machine', size);
  const C = b('climate', 'climate.living_room_thermostat', size, { name: 'Living Room Thermostat' });
  const V = b('cover', 'cover.living_room_blinds', size, { name: 'Living Room Blinds' });
  const M = b('media', 'media_player.living_room_speaker', size, { name: 'Living Room Speaker' });
  const SC = b('scene', 'scene.movie_night', size);
  const SR = b('scene', 'script.bedtime_story', size);
  const SE = b('sensor', 'sensor.outdoor_sensor_temperature', size, { name: 'Outdoor Sensor' });
  const D = b('detector', 'binary_sensor.patio_door', size);
  const DW = b('detector', 'binary_sensor.water_leak_sensor', size);
  const K = b('lock', 'lock.front_door_lock', size);
  const CA = b('camera', 'camera.front_door_camera', size);
  const G = b('generic', 'vacuum.robot_vacuum', size);
  const un = (x) => v(x, { mode: 'unavailable', on: false, warn: false, state: t.unavailable });
  const dis = (x, wasOn) => v(x, { mode: 'disabled', on: false, warn: false, wasOn });
  const err = (x, msg) => v(x, { mode: 'error', state: msg || t.noResponse });
  return [
    ['Light', 'tap toggles · drag sets brightness · sheet: colour, white', [
      v(L, {}), v(L, { mode: 'pressed' }), v(L, { mode: 'on', on: true, fill: 60, state: t.pct(60), value: t.pct(60) }), v(L, { mode: 'off' }),
      dis(v(L, { fill: 60, state: t.pct(60) }), true), un(L), v(L, { mode: 'pending', on: true, fill: 60, state: t.turningOn, value: t.pct(60) }), err(L)]],
    ['Switch', 'tap toggles', [
      v(S, {}), v(S, { mode: 'pressed' }), v(S, { mode: 'on', on: true, solid: true, state: t.on }), v(S, { mode: 'off' }), dis(S), un(S),
      v(S, { mode: 'pending', on: true, solid: true, state: t.turningOn }), err(S)]],
    ['Climate', 'tap opens the climate sheet', [
      v(C, {}), v(C, { mode: 'pressed', on: true }), v(C, { mode: 'on', on: true, solid: true }), v(C, { mode: 'off', on: false, state: t.off }), dis(C, true), un(v(C, { value: '–' })),
      v(C, { mode: 'pending', on: true, solid: true, state: lang === 'de' ? 'Auf 21,5° …' : 'Setting 21.5°…' }), err(C)]],
    ['Cover', 'tap opens or closes, tap again stops · sheet: position', [
      v(V, {}), v(V, { mode: 'pressed', on: true }), v(V, { mode: 'on', on: true, fill: 40, state: lang === 'de' ? '40 % offen' : '40% open' }), v(V, { mode: 'off', on: false, state: t.closed }),
      dis(V, true), un(V), v(V, { mode: 'pending', on: true, fill: 70, state: t.closing }), err(V)]],
    ['Media', 'tap plays or pauses · sheet: volume, source', [
      v(M, {}), v(M, { mode: 'pressed', on: true }), v(M, { mode: 'on', on: true, solid: true }), v(M, { mode: 'off', on: false, playing: false, state: t.paused, title: 'Weightless' }),
      dis(M, true), un(M), v(M, { mode: 'pending', on: true, solid: true, state: t.starting, title: null }), err(M)]],
    ['Scene', 'tap sets the scene', [
      v(SC, {}), v(SC, { mode: 'pressed' }), v(SC, { mode: 'on', on: true, solid: true, state: t.done }), null, dis(SC), un(SC),
      v(SC, { mode: 'pending', on: true, solid: true, state: lang === 'de' ? 'Wird gesetzt …' : 'Setting…' }), err(SC)]],
    ['Script', 'tap runs the script', [
      v(SR, { name: 'Bedtime Story' }), v(SR, { mode: 'pressed', name: 'Bedtime Story' }), v(SR, { mode: 'on', on: true, solid: true, state: t.running, name: 'Bedtime Story' }), null,
      dis(v(SR, { name: 'Bedtime Story' })), un(v(SR, { name: 'Bedtime Story' })), v(SR, { mode: 'pending', on: true, solid: true, state: t.starting, name: 'Bedtime Story' }), err(v(SR, { name: 'Bedtime Story' }))]],
    ['Sensor value', 'tap opens the device’s other values', [
      v(SE, {}), v(SE, { mode: 'pressed' }), null, null, dis(v(SE, { state: lang === 'de' ? 'Stand 18:12' : 'As of 18:12' })), un(v(SE, { value: '–' })), null, null]],
    ['Door, window, motion', 'no command · colour shows open or detected', [
      v(D, {}), null, v(D, { mode: 'on', on: true, solid: true }), v(D, { mode: 'off', on: false, icon: 'door-closed', state: t.closed }), dis(D, true), un(D), null, null]],
    ['Leak, smoke', 'fixed warning colour when detected', [
      v(DW, {}), null, v(DW, { mode: 'on', warn: true, on: false, icon: 'droplets', state: lang === 'de' ? 'Wasser erkannt' : 'Water detected' }), v(DW, { mode: 'off' }), dis(DW), un(DW), null, null]],
    ['Lock', 'hold to lock or unlock · a tap only explains', [
      v(K, {}), v(K, { mode: 'pressed', hold: 40, state: t.keepHolding }), v(K, { mode: 'on', on: true, solid: true, icon: 'lock-open', state: t.unlocked }), v(K, { mode: 'off' }),
      dis(K), un(K), v(K, { mode: 'pending', on: true, solid: true, icon: 'lock-open', state: t.unlocking }), err(v(K, { state: t.jammed }), t.jammed)]],
    ['Camera still', 'tap opens the still large · refreshed, never live', [
      v(CA, {}), v(CA, { mode: 'pressed' }), null, null, dis(v(CA, { state: lang === 'de' ? 'Stand 18:12' : 'As of 18:12' })), un(v(CA, { state: t.unavailable })), null, null]],
    ['Generic', 'tap toggles when the control can · else shows state', [
      v(G, {}), v(G, { mode: 'pressed' }), v(G, { mode: 'on', on: true, solid: true, state: lang === 'de' ? 'Saugt' : 'Cleaning' }), v(G, { mode: 'off' }), dis(G), un(G),
      v(G, { mode: 'pending', on: true, solid: true, state: t.starting }), err(G)]],
  ];
}

function sheet({ size = 's', theme = 'light', lang = 'en', cols = 8, types }) {
  const p = palette(HUES.clay, theme, 'brass');
  const cw = size === 's' ? 180 : 372;
  const ch = size === 'l' ? 244 : 116;
  let rs = rows(lang, size);
  if (types) rs = rs.filter(([n]) => types.includes(n));
  const head = (from) => `<div class="cat-row"><div class="cat-label"></div>${STATES.slice(from, from + cols).map((s) => `<div class="cat-col t-meta" style="width:${cw}px">${s}</div>`).join('')}</div>`;
  const cell = (c) => `<div style="width:${cw}px;display:grid">${c ? card(Object.assign({}, c, { style: `min-height:${ch}px` })) : card({ na: true, size, style: `min-height:${ch}px` })}</div>`;
  let body = '';
  for (const [name, note, cards] of rs) {
    for (let from = 0; from < 8; from += cols) {
      if (from === 0 || cols < 8) body += head(from);
      body += `<div class="cat-row"><div class="cat-label">${from === 0 ? `<div class="t-heading">${esc(name)}</div><div class="t-meta muted" style="margin-top:4px">${esc(note)}</div>` : ''}</div>${cards.slice(from, from + cols).map(cell).join('')}</div>`;
    }
  }
  const title = { s: 'Small', w: 'Wide', l: 'Large' }[size];
  const width = 40 + 190 + cols * (cw + 16);
  const html = `<div class="catalog" style="${vars(p)};width:${width}px">
    <div class="cat-title"><span class="t-title">Cards · ${title} · ${theme === 'light' ? 'light' : 'dark'}</span>
    <span class="t-state muted">${size === 's' ? '180 × 116 dp' : size === 'w' ? '372 × 116 dp' : '372 × 244 dp'} · radius 20 · padding 16 · on the Living Room backdrop (Clay) · accent Brass</span></div>${body}</div>`;
  return { html, w: width };
}

module.exports = { sheet, rows, STATES };
