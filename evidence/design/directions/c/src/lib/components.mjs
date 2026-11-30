// HTML components for direction C. Each returns a string. Values come from tokens in styles.css
// and from palette.mjs; nothing here is a raw colour except the camera shade and the system bar.
import { icon, ICONS } from './icons.mjs';
import { palette, cssVars, litTones, roomLightTones, hueForRoom, hueForRoomKind } from './palette.mjs';
import { S, WEATHER_ICON } from './strings.mjs';
import { fmtTemp, fmtPct, fmtNum } from './data.mjs';
import { roomLights } from './model.mjs';

export const esc = (s) => String(s ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

// ------------------------------------------------------------------ frame
// Text styles: [size sp, line height sp, weight, tracking px]. Font scale follows Android 14's
// non-linear curve (FontScaleConverterFactory, table for 2.0: 8>16 10>20 12>24 14>26 18>30 20>34 24>36 30>38 100>100).
export const TEXT = {
  display: [34, 40, 600, -0.4], status: [22, 28, 600, -0.2], roomname: [26, 32, 600, -0.3], sheet: [22, 28, 600, -0.2],
  'value-l': [44, 48, 500, -0.8], value: [28, 32, 500, -0.4], name: [16, 20, 600, 0], state: [14, 18, 500, 0.1],
  body: [16, 22, 400, 0], section: [15, 20, 600, 0.1], greeting: [15, 20, 500, 0.1], button: [16, 20, 600, 0], caption: [13, 16, 500, 0.1],
};
const CURVE2 = [[8, 16], [10, 20], [12, 24], [14, 26], [18, 30], [20, 34], [24, 36], [30, 38], [100, 100]];
export function scaled(sp, fs) {
  if (fs <= 1) return sp * fs;
  const c = CURVE2; // only the 2.0 table is used by these mockups
  for (let i = 1; i < c.length; i++) if (sp <= c[i][0]) { const [a, A] = c[i - 1], [b, B] = c[i]; return A + ((sp - a) / (b - a)) * (B - A); }
  return sp;
}
function typeCss(fs) {
  if (fs === 1) return '';
  return Object.entries(TEXT).map(([k, [sz, lh]]) => { const z = scaled(sz, fs); return `.t-${k}{font-size:${z.toFixed(1)}px;line-height:${(z * lh / sz).toFixed(1)}px}`; }).join('');
}

export function page({ title = 'Zuhause', body, fs = 1, tall = false, extraCss = '' }) {
  return `<!doctype html><html><head><meta charset="utf-8"><title>${esc(title)}</title>
<link rel="stylesheet" href="styles.css"><style>:root{--fs:${fs}} ${typeCss(fs)} ${extraCss}</style></head>
<body class="${tall ? 'tall' : ''}">${body}</body></html>`;
}

export function sysbar(theme, onPhoto = false) {
  const col = onPhoto ? '#ffffff' : 'var(--on-surface)';
  return `<div class="sysbar" style="color:${col}"><span class="num">19:40</span><span class="sys-icons">${icon('wifi', 18)}${icon('battery-3', 20)}</span></div>`;
}
export const gesture = (col = 'var(--on-surface)') => `<div class="gesture" style="color:${col}"><i></i></div>`;

export function screen({ theme = 'light', pal, backdrop = 'generated', photo = null, tone = null, content, overlay = '', cls = '', style = '', tall = false, sysOnPhoto = false }) {
  const vars = cssVars(pal);
  let bd;
  if (backdrop === 'photo') {
    bd = `<div class="backdrop"><div class="photo" style="background-image:url('file://${photo}')"></div><div class="tone" style="background:${tone}"></div></div>`;
  } else if (backdrop === 'none') bd = '';
  else bd = `<div class="backdrop generated"></div>`;
  return `<div class="screen theme-${theme} ${tall ? 'tall' : ''} ${cls}" style="${vars};${style}">${bd}<div class="content" ${overlay && overlay.includes('class="scrim"') ? 'data-nocheck' : ''}>${sysbar(theme, sysOnPhoto)}${content}</div>${overlay}${gesture()}</div>`;
}

// ------------------------------------------------------------------ text helpers
function stateText(c, lang) {
  const s = S[lang];
  switch (c.type) {
    case 'light': return c.light.on ? (c.light.dimmable ? fmtPct(c.light.brightness, lang) : s.on) : s.off;
    case 'switch': return c.on ? s.on : s.off;
    case 'climate':
      if (c.mode === 'off') return s.off;
      return c.action === 'heating' ? s.heating_to(fmtTemp(c.target, lang, 'auto')) : s.holding(fmtTemp(c.target, lang, 'auto'));
    case 'cover':
      if (c.kind === 'gate' || c.position == null) return c.state === 'open' ? s.open : s.closed;
      if (c.position >= 100) return s.open; if (c.position <= 0) return s.closed;
      return s.pct_open(c.position);
    case 'media':
      if (c.state === 'playing') return c.title ? `${c.title}` : s.playing;
      if (c.state === 'paused') return s.paused;
      if (c.state === 'idle') return s.ready;
      if (c.state === 'on') return c.source || s.on;
      return s.off;
    case 'scene': return c.script ? s.script : s.scene;
    case 'sensor': return c.secondary || '';
    case 'detector':
      if (c.kind === 'motion' || c.kind === 'occupancy') return c.on ? s.motion : s.no_motion;
      if (c.kind === 'moisture') return c.on ? s.wet : s.dry;
      return c.on ? s.open : s.closed;
    case 'lock': return c.locked ? s.locked : s.unlocked;
    case 'camera': return s.still_at('19:38');
    case 'generic': return ({ docked: s.docked, off: s.off, closed: s.closed, on: s.on })[c.stateText] || c.stateText;
  }
  return '';
}

function iconFor(c) {
  if (c.icon && ICONS[c.icon]) return ICONS[c.icon];
  switch (c.type) {
    case 'light': return ICONS.light;
    case 'switch': return ICONS[c.kind] || ICONS.switch;
    case 'climate': return c.action === 'heating' ? ICONS.heat : ICONS.climate;
    case 'cover': return c.kind === 'gate' ? ICONS.gate : ICONS.cover;
    case 'media': return c.kind === 'tv' ? ICONS.tv : ICONS.media;
    case 'scene': return c.script ? ICONS.script : ICONS.scene;
    case 'sensor': return c.kind === 'humidity' ? ICONS.humidity : c.kind === 'carbon_dioxide' ? ICONS.co2 : c.kind === 'power' ? ICONS.power : ICONS.sensorTemp;
    case 'detector': return c.kind === 'window' ? ICONS.window : (c.kind === 'motion' || c.kind === 'occupancy') ? ICONS.motion : c.kind === 'moisture' ? ICONS.leak : (c.on ? ICONS.doorOpen : ICONS.door);
    case 'lock': return c.locked ? ICONS.lock : ICONS.unlock;
    case 'camera': return ICONS.camera;
  }
  return ICONS.generic;
}
const OFF_ICON = { bulb: 'bulb-off', plug: 'plug-off', lock: 'lock-off', 'device-tv': 'device-tv-off', 'device-speaker': 'device-speaker-off', temperature: 'temperature-off', door: 'door-off', window: 'window-off', 'device-cctv': 'camera-off', propeller: 'propeller-off' };

function valueText(c, lang) {
  if (c.type === 'climate') return fmtTemp(c.current, lang);
  if (c.type === 'sensor') {
    if (c.unit === '°C') return fmtTemp(c.value, lang);
    if (c.unit === '%') return fmtPct(c.value, lang);
    return `${fmtNum(c.value, lang, String(c.value).includes('.') ? 1 : 0)} ${c.unit}`;
  }
  return null;
}

// ------------------------------------------------------------------ cards
// o.state: rest | pressed | on | off | disabled | unavailable | pending | error
export function card(c0, o0 = {}) {
  let o = o0;
  const lang = o.lang || 'en';
  const s = S[lang];
  const theme = o.theme || 'light';
  const size = o.size || c0.size || 'small';
  const st = o.state || 'rest';
  const c = JSON.parse(JSON.stringify(c0));
  // apply a state override
  if (st === 'on' || st === 'off' || st === 'pending' || st === 'error') {
    const want = st === 'on' || st === 'pending';
    const pendingTarget = st === 'pending';
    const errorTarget = st === 'error';
    if (c.type === 'light') { c.light.on = errorTarget ? false : want; if (c.light.on && c.light.brightness == null) c.light.brightness = c.light.dimmable ? 60 : 100; if (c.light.on && !c.light.kelvin && !c.light.hs) c.light.kelvin = 2700; }
    if (c.type === 'switch') c.on = errorTarget ? false : want;
    if (c.type === 'cover') { const open = errorTarget ? false : want; c.state = open ? 'open' : 'closed'; if (c.kind !== 'gate') c.position = open ? (pendingTarget ? 100 : c.position || 100) : 0; }
    if (c.type === 'media') c.state = errorTarget ? 'paused' : (want ? 'playing' : 'paused');
    if (c.type === 'lock') c.locked = errorTarget ? true : !want;
    if (c.type === 'detector') c.on = want;
    if (c.type === 'climate') { c.mode = want || errorTarget ? 'heat' : 'off'; c.action = want ? 'heating' : (errorTarget ? 'idle' : 'off'); }
    if (c.type === 'generic') c.stateText = want ? 'on' : 'off';
  }
  const cls = ['card', size];
  let style = '';
  let layers = '';
  let ic = iconFor(c);
  let stTxt = stateText(c, lang);
  let val = valueText(c, lang);
  let more = ['light', 'cover', 'media'].includes(c.type) && !(c.type === 'light' && !c.light.dimmable && !c.light.colour && !c.light.temperature);
  if (c.type === 'scene' && (st === 'on')) stTxt = s.running;
  if (c.type === 'scene' && st === 'pending') stTxt = s.running;

  // surface by state
  const active =
    (c.type === 'switch' && c.on) || (c.type === 'media' && (c.state === 'playing' || c.state === 'on')) ||
    (c.type === 'climate' && c.action === 'heating') || (c.type === 'detector' && c.on && c.kind !== 'moisture') ||
    (c.type === 'lock' && !c.locked) || (c.type === 'cover' && c.state === 'open' && c.kind === 'gate') ||
    (c.type === 'generic' && c.stateText === 'on') || (c.type === 'scene' && (st === 'on' || st === 'pending'));
  if (c.type === 'light' && c.light.on && st !== 'unavailable') {
    const lt = litTones(c.light, theme);
    cls.push('lit');
    const lv = c.light.dimmable ? c.light.brightness / 100 : 1;
    style += `--lit-base:${lt.base};--lit-level:${lt.level};--lit-ink:${lt.ink};--lit-glow:${lt.glow};--lv:${lv};`;
    layers += `<div class="level"></div>`;
  } else if (c.type === 'detector' && c.on && (c.kind === 'moisture' || c.kind === 'smoke') && st !== 'unavailable') cls.push('warning');
  else if (active && st !== 'unavailable') cls.push('active');
  if (c.type === 'cover' && c.kind !== 'gate' && st !== 'unavailable') {
    const closedPart = 100 - (c.position ?? (c.state === 'open' ? 100 : 0));
    if (closedPart > 0) {
      style += `--blind-a:var(--surface-sunk);--blind-b:var(--outline);`;
      layers += `<div class="blind" style="height:${closedPart}%"></div>`;
    }
  }
  if (c.type === 'camera') {
    cls.push('camera');
    layers += `<div class="still" style="background-image:url('file://${c.still}')"></div><div class="shade" style="height:${size === 'large' ? 72 : 64}px"></div>`;
    more = false;
  }
  if (st === 'pressed' && c.type !== 'lock') cls.push('pressed'); // a lock presses only its disc
  if (st === 'disabled') cls.push('disabled');
  if (st === 'unavailable') { cls.push('unavailable'); stTxt = s.unavailable; ic = OFF_ICON[ic] || ic; val = c.type === 'sensor' || c.type === 'climate' ? '–' : null; more = false; }
  if (st === 'error') {
    // the card returns to the real state and says why
    cls.push('error');
    const real = stateText(c, lang);
    const lc = real.charAt(0).toLowerCase() + real.slice(1);
    stTxt = `${lang === 'de' ? 'Keine Antwort' : 'No response'} · ${lang === 'de' ? 'noch ' + lc : 'still ' + lc}`;
  }
  if (st === 'pressed' && c.type === 'lock') { o = { ...o, hold: o.hold ?? 0.35 }; stTxt = s.unlocking; }
  if (st === 'disabled' && c.type === 'lock') stTxt = s.close_door_first;
  if (o.hair !== false && theme === 'light' && !cls.includes('lit') && !cls.includes('active') && c.type !== 'camera') style += '--hair:var(--outline);';
  if (o.cls) cls.push(o.cls);

  const pend = st === 'pending' ? '<span class="pending-ring"></span>' : '';
  const showRoom = o.room && o.room !== 'Weitere' && o.room !== 'More' && !c.name.includes(o.room);
  const roomLbl = showRoom ? ` · ${esc(o.room)}` : '';
  // long names first use the narrower width of the variable font, then wrap to two lines
  const narrow = size !== 'large' && c.name.length > (size === 'small' ? 15 : 30) ? ' style="font-stretch:85%"' : '';
  const pinMark = o.pinned ? `<span style="color:var(--accent);display:inline-grid;vertical-align:-2px;margin-left:6px">${icon('pinned', 16)}</span>` : '';
  const nameH = `<div class="name t-name"${narrow}>${esc(c.name)}${pinMark}</div>`;
  const stateH = (txt) => `<div class="state t-state state-row">${pend}<span>${esc(txt)}${roomLbl}</span></div>`;
  if (o.noMore) more = false;
  if (o.noValue && size !== 'large') val = null; // edit mode: the top right belongs to the hide handle
  const moreH = more ? `<div class="more"><span>${icon('adjustments-horizontal', 18)}</span></div>` : '';
  const icH = `<span class="ic-main">${icon(ic, size === 'large' ? 28 : 24)}</span>`;

  let inner;
  if (c.type === 'lock') {
    const ring = lockRing(o.hold ?? 0, c.locked, size === 'large' ? 88 : 56, st);
    if (size === 'small') {
      inner = `<div class="top">${'<span></span>'}</div><div>${nameH}${stateH(stTxt)}</div>`;
      layers += `<div style="position:absolute;top:12px;left:12px;z-index:3">${ring}</div>`;
      inner = `<div class="top" style="min-height:56px"></div><div>${nameH}${stateH(stTxt)}</div>`;
    } else if (size === 'wide') {
      inner = `<div style="display:flex;align-items:center;gap:16px;flex:1">${ring}<div>${nameH}${stateH(stTxt)}</div></div>`;
    } else {
      inner = `<div class="top">${nameH}</div><div style="display:flex;align-items:flex-end;justify-content:space-between;gap:12px"><div>${stateH(stTxt)}<div class="t-state" style="color:var(--card-ink-2,var(--on-surface-2));margin-top:4px">${esc(c.locked ? s.hold_unlock : s.hold_lock)}</div></div>${ring}</div>`;
    }
  } else if (c.type === 'media' && size !== 'small') {
    const art = c.art ? `<div class="art" style="width:${size === 'large' ? 120 : 80}px;height:${size === 'large' ? 120 : 80}px;background-image:url('file://${c.art}')"></div>` : '';
    const sub = c.state === 'playing' && c.artist ? `${c.artist}` : '';
    if (size === 'wide') {
      inner = `<div style="display:flex;gap:16px;align-items:center;height:100%">${art || icH}<div style="min-width:0;padding-right:40px">${nameH}${stateH(stTxt)}${sub ? `<div class="state t-state">${esc(sub)}</div>` : ''}</div></div>`;
    } else {
      inner = `<div class="top">${icH}</div><div style="display:flex;gap:16px;align-items:flex-end">${art}<div style="min-width:0">${nameH}${stateH(stTxt)}${sub ? `<div class="state t-state">${esc(sub)}</div>` : ''}</div></div>`;
    }
  } else if (c.type === 'camera') {
    inner = `<div class="top"></div><div>${nameH}${stateH(stTxt)}</div>`;
  } else if (size === 'large') {
    // large: the value or the state is the big text
    const lightPct = c.type === 'light' && c.light.on && c.light.dimmable && st !== 'unavailable' ? fmtPct(c.light.brightness, lang) : null;
    const big = val ?? lightPct ?? (st === 'error' || st === 'pending' ? null : stTxt);
    const second = val != null ? stTxt : lightPct ? (lang === 'de' ? 'An' : 'On') : (big ? '' : stTxt);
    inner = `<div class="top">${icH}</div><div>${big ? `<div class="value t-value-l">${esc(big)}</div>` : ''}${nameH}${second ? stateH(second) : (pend ? stateH('') : '')}</div>`;
  } else if (val != null) {
    inner = `<div class="top">${icH}<div class="value t-value">${esc(val)}</div></div><div>${nameH}${stateH(stTxt)}</div>`;
  } else {
    inner = `<div class="top">${icH}</div><div>${nameH}${stateH(stTxt)}</div>`;
  }
  return `<div class="${cls.join(' ')}" style="${style}${o.style || ''}" ${o.attrs || ''}>${layers}<div class="inner">${inner}</div>${moreH}${o.overlay || ''}</div>`;
}

// The lock's own control: a disc with a ring that fills while held.
export function lockRing(progress, locked, d = 56, st = 'rest') {
  const r = d / 2 - 3, cx = d / 2, circ = 2 * Math.PI * r;
  const ic = locked ? 'lock' : 'lock-open';
  const fill = progress > 0 ? 'var(--accent-ct)' : 'var(--surface-sunk)';
  return `<div class="lockring" style="width:${d}px;height:${d}px;position:relative;border-radius:50%;background:${fill};color:${progress > 0 ? 'var(--on-accent-ct)' : 'var(--on-surface)'};display:grid;place-items:center;flex:none">
  <svg width="${d}" height="${d}" style="position:absolute;inset:0" viewBox="0 0 ${d} ${d}"><circle cx="${cx}" cy="${cx}" r="${r}" fill="none" stroke="var(--outline-strong)" stroke-width="2" opacity="0.55"/>
  ${progress > 0 ? `<circle cx="${cx}" cy="${cx}" r="${r}" fill="none" stroke="var(--accent)" stroke-width="4" stroke-linecap="round" stroke-dasharray="${(circ * progress).toFixed(1)} ${circ.toFixed(1)}" transform="rotate(-90 ${cx} ${cx})"/>` : ''}</svg>
  ${icon(ic, d >= 80 ? 32 : 24)}</div>`;
}

// ------------------------------------------------------------------ Home parts
export function header({ greeting, status, lang = 'en', glow = '#ffd9a8', fsScale = 1 }) {
  const parts = status.map((p) => {
    const lead = p.icon === 'glow'
      ? `<span style="width:20px;height:20px;display:grid;place-items:center;flex:none"><span style="width:14px;height:14px;border-radius:7px;background:${glow};box-shadow:0 0 0 4px color-mix(in srgb, ${glow} 40%, transparent), inset 0 0 0 1px color-mix(in srgb, var(--on-surface) 18%, transparent)"></span></span>`
      : `<span style="color:var(--on-surface-2);display:grid;place-items:center">${icon(p.icon, 20)}</span>`;
    return `<span class="status-part" style="display:inline-flex;align-items:center;gap:8px;min-height:48px;margin-right:18px">${lead}<span class="t-status">${esc(p.text)}</span></span>`;
  }).join('');
  return `<div style="padding:16px var(--margin) 4px"><div class="t-greeting" style="color:var(--on-surface-2)">${esc(greeting)}</div>
  <div style="display:flex;flex-wrap:wrap;align-items:center;margin-top:2px">${parts}</div></div>`;
}

export function sectionTitle(text, right = '') {
  return `<div class="section-title"><span class="t-section">${esc(text)}</span>${right}</div>`;
}

export function weather(w, lang, { stacked = false } = {}) {
  const s = S[lang];
  const days = w.daily.slice(1, 5).map((d) => `<div style="display:flex;flex-direction:column;align-items:center;gap:4px;min-width:48px">
    <span class="t-caption" style="color:var(--on-surface-2)">${esc(d.label)}</span>
    <span style="color:var(--on-surface)">${icon(WEATHER_ICON[d.condition] || 'cloud', 20)}</span>
    <span class="t-caption num" style="color:var(--on-surface)">${fmtNum(d.temperature, lang, 0)}°<span style="color:var(--on-surface-2)"> ${fmtNum(d.templow, lang, 0)}°</span></span></div>`).join('');
  return `<div class="card wide weatherc" style="--hair:var(--outline);min-height:96px;margin:0 var(--margin)"><div class="inner" style="flex-direction:${stacked ? 'column' : 'row'};align-items:${stacked ? 'stretch' : 'center'};justify-content:space-between;gap:${stacked ? 16 : 8}px;padding:14px 12px 14px 16px">
   <div style="display:flex;align-items:center;gap:12px;min-width:0">
     <span style="color:var(--on-surface)">${icon(WEATHER_ICON[w.condition] || 'cloud', 32)}</span>
     <div><div class="t-value num" style="color:var(--on-surface)">${fmtTemp(w.temperature, lang)}</div><div class="t-state" style="color:var(--on-surface-2)">${esc(s.cond[w.condition] || w.condition)}</div></div>
   </div>
   <div style="display:flex;gap:2px;justify-content:space-between">${days}</div></div></div>`;
}

// Room card on Home: backdrop (generated or image), name, temperature, lights-on count, room light switch.
export function roomCard(room, { theme = 'light', lang = 'en', photo = false, width = 316, height = 256, style = '', small = false, bare = false } = {}) {
  const s = S[lang];
  const h = hueForRoomKind(room.icon, room.id);
  const pal = palette({ h, c: 0.05 }, theme);
  const lights = roomLights(room);
  const on = lights.filter((l) => l.on);
  const rl = roomLightTones(lights, theme);
  let glow = '';
  if (rl) {
    const r = Math.round((small ? 70 : 110) + (small ? 120 : 200) * rl.level);
    const a = theme === 'light' ? 0.95 : 0.55;
    glow = `<div class="glow" style="background:radial-gradient(circle ${r}px at calc(100% - ${small ? 36 : 44}px) calc(100% - ${small ? 36 : 44}px), color-mix(in srgb, ${rl.glow} ${Math.round(a * 100)}%, transparent) 0%, color-mix(in srgb, ${rl.glow} ${Math.round(a * 45)}%, transparent) 45%, transparent 100%)"></div>`;
  }
  const vars = `--room-top:${pal.roomTop};--room-bottom:${pal.roomBottom};--room-light:${pal.roomLight};--on-room:${pal.onRoom};--on-room-2:${pal.onRoom2};--surface:${pal.surface};--on-surface:${pal.onSurface};--outline:${pal.outline};`;
  let bg = '';
  let ink = '';
  if (photo && room.photo) {
    glow = '';
    bg = `<div class="photo" style="background-image:url('file://${room.photo}')"></div><div class="glow" style="background:linear-gradient(180deg, rgba(14,12,10,0.7) 0%, rgba(14,12,10,0.6) 34%, rgba(14,12,10,0) 56%, rgba(14,12,10,0) 60%, rgba(14,12,10,0.64) 82%, rgba(14,12,10,0.7) 100%)"></div>`;
    ink = '--on-room:#ffffff;--on-room-2:#f1ece6;';
  }
  const temp = room.temp != null ? `<span class="num">${fmtTemp(room.temp, lang)}</span>` : '';
  const count = room.isMore ? `${room.deviceCount} ${lang === 'de' ? 'Geräte' : 'devices'}` : s.room_lights_on(on.length);
  const sw = lights.length
    ? `<div class="roomswitch ${rl ? 'on' : ''}" style="${rl ? `--sw-lit:${rl.switch};--sw-ink:${rl.ink};` : ''}${small ? 'right:8px;bottom:8px' : ''}">${icon(rl ? 'bulb' : 'bulb', small ? 22 : 26)}</div>`
    : '';
  if (bare) return `<div class="roomcard" style="${vars}${ink}width:${width}px;height:${height}px;${style}">${bg}${glow}${sw}</div>`;
  return `<div class="roomcard" style="${vars}${ink}width:${width}px;height:${height}px;${style}">${bg}${glow}
   <div class="rc-inner" style="${small ? 'padding:14px' : ''}">
     <div><div class="${small ? 't-name' : 't-roomname'} rc-name" style="${small ? 'font-size:calc(18px*var(--fs));line-height:calc(22px*var(--fs))' : ''}">${esc(room.name)}</div>
       <div class="rc-meta t-state" style="margin-top:${small ? 2 : 4}px">${temp}</div></div>
     <div class="rc-meta t-state" style="padding-right:${small ? 60 : 72}px;min-height:${small ? 24 : 40}px;align-items:flex-end">
        ${room.isMore ? '' : ''}<span>${esc(count)}</span></div>
   </div>${sw}</div>`;
}

export { icon, ICONS, palette, cssVars, hueForRoom, hueForRoomKind, litTones, roomLightTones };
