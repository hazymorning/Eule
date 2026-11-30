// Components of direction A, as HTML strings. Measurements live in styles.css tokens.
'use strict';
const { icon } = require('./icons');
const { palette, vars, HUES } = require('./palette');

const PHOTOS = process.env.PHOTOS || '/tmp/zuhause/photos';
const FIXIMG = '/home/user/Eule-workspace/evidence/ha-lab/fixtures';
const photo = (id) => `file://${PHOTOS}/u-${id}.jpg`;
const fiximg = (inst, f) => `file://${FIXIMG}/${inst}/images/${f}`;
const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;');

function statusbar(time = '18:40') {
  return `<div class="statusbar"><span class="clock">${time}</span><span class="sys">${icon('signal-high', 16)}${icon('wifi', 16)}${icon('battery-medium', 18)}</span></div>`;
}

// A card. c = {type,size,icon,name,state,mode,fill,value,more,art,still,hold,unit,warn}
// mode: rest | pressed | on | off | disabled | unavailable | pending | error (pressed may combine with on)
function card(c) {
  const size = c.size || 's';
  if (c.na) return `<div class="card ${size} na-cell"${c.style ? ` style="${c.style}"` : ''}><div class="na t-meta">does not apply</div></div>`;
  const cls = ['card', size, c.type];
  const on = c.on ?? ['on'].includes(c.mode);
  if (on) cls.push('on');
  // Cards without a fill (everything but light and cover) flip to the solid accent when on.
  if (c.solid || (on && c.fill == null)) cls.push('solid');
  if (c.type === 'camera') cls.push('cam');
  if (c.hold != null) cls.push('holding');
  if (c.mode === 'pressed') cls.push('pressed');
  if (c.mode === 'disabled') { cls.push('disabled'); if (c.wasOn) cls.push('was-on'); }
  if (c.mode === 'unavailable') cls.push('unavailable');
  if (c.mode === 'error') cls.push('error');
  if (c.warn) cls.push('warn');
  if (c.extraClass) cls.push(c.extraClass);
  const icSize = size === 'l' ? 32 : 24;
  const ic = `<span class="ic">${icon(c.icon, icSize)}</span>`;
  const more = c.more && !c.grip && c.mode !== 'unavailable' ? `<span class="more"><span>${icon('sliders-horizontal', 20)}</span></span>` : '';
  const grip = c.grip ? `<span class="grip">${icon('grip-vertical', 20)}</span>` : '';
  const fill = c.fill != null && on && c.mode !== 'disabled' ? `<div class="fill${c.vfill ? ' v' : ''}${c.fill >= 100 ? ' full' : ''}" style="--fill:${c.fill}%"></div>` : '';
  const hold = c.hold != null ? `<div class="hold" style="--hold:${c.hold}%"></div>` : '';
  const pend = c.mode === 'pending' ? '<div class="pending-bar"></div>' : '';
  const errIcon = c.mode === 'error' ? icon('circle-alert', 16) : '';
  const stateTxt = `<div class="state t-state">${errIcon}<span>${esc(c.state ?? '')}</span></div>`;
  const nameTxt = `<div class="name ${size === 'l' ? 't-title' : 't-name'}">${esc(c.name)}</div>`;
  const style = c.style ? ` style="${c.style}"` : '';


  if (c.type === 'camera') {
    const band = `<div class="band"><div class="txt"><div class="name ${size === 'l' ? 't-title' : 't-name'}">${esc(c.name)}</div><div class="state t-state">${esc(c.state)}</div></div></div>`;
    const still = c.mode === 'unavailable' ? '' : `<div class="still" style="background-image:url('${c.still}')${c.mode === 'disabled' ? ';filter:grayscale(.6) brightness(1.05);opacity:.55' : ''}"></div>`;
    if (c.mode === 'unavailable') {
      return `<div class="${cls.join(' ')}" style="padding:16px"><div class="top">${ic}</div><div class="txt">${nameTxt}${stateTxt}</div></div>`;
    }
    return `<div class="${cls.join(' ')}"${style}>${still}<div class="camtop">${icon('cctv', 20)}</div>${band}${pend}${grip}</div>`;
  }

  let body;
  const valueBlock = (cls2) => `<div class="big ${cls2} tnum">${esc(c.value)}</div>`;
  if (['sensor', 'climate'].includes(c.type) && c.value != null) {
    if (size === 's') body = `<div class="top">${ic}</div><div class="txt">${valueBlock('t-value')}<div class="state t-state" style="color:inherit">${esc(c.name)}</div>${stateTxt}</div>`;
    else if (size === 'w') body = `<div class="top">${ic}</div><div class="row"><div class="txt">${nameTxt}${stateTxt}</div>${valueBlock('t-value')}</div>`;
    else body = `<div class="top">${ic}</div><div class="txt">${valueBlock('t-value-l')}${nameTxt}${stateTxt}</div>`;
  } else if (c.type === 'media' && size !== 's' && c.title && c.mode !== 'unavailable') {
    // Media is typographic: the title is the image. Artwork appears only in the media sheet.
    const title = `<div class="${size === 'l' ? 't-title' : 't-name'}" style="${size === 'l' ? '' : 'font-size:calc(19px*var(--fs));line-height:calc(24px*var(--fs))'}">${esc(c.title)}</div>`;
    body = `<div class="top">${ic}</div><div class="txt">${title}<div class="state t-state">${esc(c.artist)} · ${esc(c.name)}</div></div>`;
    if (size === 'l') body = `<div class="top">${ic}</div><div class="txt"><div class="t-value-l" style="font-size:calc(40px*var(--fs));line-height:calc(44px*var(--fs))">${esc(c.title)}</div><div class="state t-state" style="margin-top:4px">${esc(c.artist)}</div><div class="state t-state">${esc(c.name)} · ${c.playing ? (c.lang === 'de' ? 'Spielt' : 'Playing') : esc(c.state)}</div></div>`;
  } else if (c.type === 'light' && size === 'l') {
    body = `<div class="top">${ic}</div><div class="txt">${c.mode === 'on' || c.on ? valueBlock('t-value-l') : ''}${nameTxt}${stateTxt}</div>`;
  } else if (c.type === 'lock' && size !== 's') {
    const disc = `<span class="lockdisc">${icon(c.icon, 32)}</span>`;
    body = `<div class="row" style="height:100%;align-items:${size === 'l' ? 'flex-end' : 'center'}"><div class="txt">${nameTxt}${stateTxt}</div>${disc}</div>`;
    if (size === 'l') body = `<div class="top">${disc}</div><div class="txt">${nameTxt}${stateTxt}</div>`;
  } else {
    body = `<div class="top">${ic}</div><div class="txt">${nameTxt}${stateTxt}</div>`;
  }
  return `<div class="${cls.join(' ')}"${style}>${fill}${hold}${body}${more}${pend}${grip}</div>`;
}

// Room card on Home. r = {name, hue|seed, photo, temp, lightsOn, hasLights, icon}
function roomCard(r, theme, accent, lang, opts = {}) {
  const T = require('./data').T[lang];
  const p = palette(r.seed || HUES[r.hue], theme, accent);
  const meta = [r.temp, r.hasLights === false ? null : T.lightsOn(r.lightsOn)].filter(Boolean).join(' · ');
  const ph = r.photo ? `<div class="photo" style="background-image:url('${r.photo}')"></div><div class="band" style="--band:${r.band || 86}%"></div>` : '';
  const disc = r.hasLights === false ? '' : `<span class="lightdisc ${r.lightsOn > 0 && !opts.disabled ? 'on' : ''}" ${opts.disabled ? 'style="background:color-mix(in oklab,var(--surface) 45%,var(--field));color:var(--fieldInkMuted)"' : ''}>${icon('lightbulb', 28)}</span>`;
  const grip = opts.grip ? `<span class="grip" style="top:12px;right:12px;width:40px;height:40px;display:grid;place-items:center;border-radius:20px;background:var(--surface);color:var(--ink)">${icon('grip-vertical', 20)}</span>` : '';
  const topIcon = r.photo ? `<span style="width:44px;height:44px;border-radius:22px;display:grid;place-items:center;background:var(--field);color:var(--fieldInk)">${icon(r.icon, 24)}</span>` : `<span>${icon(r.icon, 32)}</span>`;
  return `<div class="roomcard ${r.photo ? 'photo-on' : ''}" style="${vars(p)};${opts.style || ''}">${ph}<div>${topIcon}</div>
    <div class="bottom"><div><div class="t-title">${esc(r.name)}</div><div class="meta t-state">${esc(meta)}</div></div>${disc}</div>${grip}</div>`;
}

function weather(w) {
  return `<div class="weather">
    <div class="wx-now">${icon(w.icon, 32)}<span class="t-value t">${w.temp}</span><span class="t-state"><span class="t-name">${esc(w.cond)}</span>${w.feels ? `<span class="muted"> · ${esc(w.feels)}</span>` : ''}</span></div>
    <div class="wx-hours">${w.hours.map((h) => `<div class="h"><span class="t-meta muted">${h.time}</span>${icon(h.icon, 24)}<span class="t-state">${h.temp}</span></div>`).join('')}</div>
  </div>`;
}

// Parts share one line, joined by a middle dot, when they fit (<= 22 characters in all at 1x);
// otherwise each part takes its own line. Each part is a 48 dp target that opens the devices concerned.
function homeHeader(greeting, parts, opts = {}) {
  const fits = parts.join(' · ').length <= (opts.fit || 22);
  const line = fits ? parts.map((p) => `<span class="part">${esc(p)}</span>`).join('<span class="sep"> · </span>')
    : parts.map((p) => `<div><span class="part">${esc(p)}</span></div>`).join('');
  return `<div class="home-header"><div class="greeting t-greeting">${esc(greeting)}</div><div class="statusline t-headline">${line}</div></div>`;
}

// Android 14+ non-linear font scaling, table for 2.0 from AOSP FontScaleConverterFactory.java
// (https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/content/res/FontScaleConverterFactory.java).
const FROM_SP = [8, 10, 12, 14, 18, 20, 24, 30, 100], TO_DP_2X = [16, 20, 24, 26, 30, 34, 36, 38, 100];
function scale2(sp) {
  for (let i = 1; i < FROM_SP.length; i++) if (sp <= FROM_SP[i]) { const a = FROM_SP[i - 1], b = FROM_SP[i]; return TO_DP_2X[i - 1] + ((sp - a) / (b - a)) * (TO_DP_2X[i] - TO_DP_2X[i - 1]); }
  return sp;
}
const TEXT_STYLES = { 't-display': [40, 44], 't-headline': [30, 36], 't-title': [26, 30], 't-value': [28, 32], 't-value-l': [52, 56], 't-heading': [17, 24], 't-name': [16, 20],
  't-state': [15, 20], 't-body': [16, 24], 't-label': [16, 20], 't-meta': [14, 18], 't-greeting': [16, 22] };
function fontScaleCss(fs) {
  if (fs !== 2) return '';
  return '<style>' + Object.entries(TEXT_STYLES).map(([c, [sz, lh]]) => `.fs2 .${c}{font-size:${scale2(sz).toFixed(1)}px;line-height:${scale2(lh).toFixed(1)}px}`).join('') + '</style>';
}
function phone({ p, body, fs = 1, extraClass = '', time, backdrop = '', overlay = '', gesture = true }) {
  return `${fontScaleCss(fs)}<div class="phone ${fs > 1 ? 'fs2' : ''} ${extraClass}" style="${vars(p)};--fs:${fs > 1 ? 1 : fs}">${backdrop}${statusbar(time)}<div class="scroll">${body}</div>${overlay}${gesture ? '<div class="gesturebar"></div>' : ''}</div>`;
}

function photoBackdrop(url, tone, blur = 40) {
  return `<div class="backdrop"><div class="photo" style="background-image:url('${url}');--blur:${blur}px"></div><div class="tone" style="--tone:${tone}"></div></div>`;
}

module.exports = { scale2, card, roomCard, weather, homeHeader, phone, photoBackdrop, statusbar, photo, fiximg, esc, icon };
