// Screen compositions of direction B.
import fs from 'node:fs';
import { palette, seedFor, SEED_HUES, ACCENTS, accentRoles, oklch } from './lib/color.mjs';
import { icon } from './lib/icons.mjs';
import { tidy, grown, FIXTURE_IMAGES } from './lib/data.mjs';
import {
  vars, mixVars, backdrop, generatedBackground, statusBar, navBar, card, roomCard, sectionLabel, weather, homeHeader, backButton, roomLight,
  esc, SIZE, sheetHeader, toggle,
} from './lib/ui.mjs';
import { elevation } from './lib/tokens.mjs';

const PH = '/tmp/zuhause/photos';
const KEYS = JSON.parse(fs.readFileSync('/tmp/zuhause/direction-b/photo-keys.json', 'utf8'));
const photoUrl = (f) => `file://${PH}/${f}`;
const photoKey = (f) => { const k = KEYS[f]; return { h: k.h, c: k.c }; };

// Seeds per room. A hue already taken on this Home moves on by five places of the twelve,
// so neighbouring rooms never share a colour. "More" is always the quiet neutral.
export function seedRooms(home) {
  const used = new Set();
  for (const r of home.rooms) {
    const s = seedFor(r.name);
    if (r.id === 'more') { s.h = 70; s.c = 0.010; r.seed = s; continue; }
    let i = SEED_HUES.indexOf(s.h);
    for (let n = 0; n < SEED_HUES.length && used.has(SEED_HUES[i]); n++) i = (i + 5) % SEED_HUES.length;
    s.h = SEED_HUES[i];
    s.c = s.h >= 185 ? 0.024 : 0.032;
    used.add(s.h);
    r.seed = s;
  }
  return home;
}

export function roomPalette(room, theme, accent = 'moss') {
  if (room.photoFile) return palette(photoKey(room.photoFile), theme, accent);
  return palette(room.seed, theme, accent);
}

function withPhotos(home, map) {
  for (const r of home.rooms) if (map[r.id]) { r.photoFile = map[r.id]; r.photo = photoUrl(map[r.id]); }
  return home;
}
const PHOTOS = { living_room: 'living.jpg', kitchen: 'kitchen.jpg', dining_room: 'dining.jpg', bedroom: 'bedroom.jpg', kids_room: 'kids.jpg', garden: 'garden.jpg' };

function art(home) {
  const set = (roomId, id, file) => { const c = home.find(roomId, id); c.art = `${FIXTURE_IMAGES.tidy}/${file}`; home.favourites.forEach((f) => { if (f.id === id) f.art = c.art; }); };
  set('living_room', 'media_player.living_room_speaker', 'media_player.living_room_speaker.jpg');
  set('office', 'media_player.office_speaker', 'media_player.office_speaker.jpg');
  return home;
}
function artGrown(home) {
  const c = home.find('more', 'media_player.sonos_arc');
  c.art = `${FIXTURE_IMAGES.grown}/media_player.sonos_arc.jpg`;
  home.favourites.forEach((f) => { if (f.id === c.id) f.art = c.art; });
  return home;
}
const T = () => art(seedRooms(tidy()));
const G = () => artGrown(seedRooms(grown()));

// ------------------------------------------------------------------ shared bits
const disc = (ic, { size = 36, bg = 'var(--sheet)', fg = 'var(--on-sf)', target = 48, style = '' } = {}) =>
  `<div style="position:absolute;width:${target}px;height:${target}px;display:grid;place-items:center;${style}"><div class="disc" style="width:${size}px;height:${size}px;background:${bg};color:${fg};box-shadow:0 0 0 1px var(--outline)">${icon(ic, 20)}</div></div>`;

function notice(text, ic, { top = 40 } = {}) {
  return `<div class="notice t-label" style="top:${top}px"><span style="color:var(--on-sf-var)">${icon(ic, 20)}</span><span>${esc(text)}</span></div>`;
}

function homePalette(home, theme, o = {}) {
  return o.homePhoto ? palette(photoKey(o.homePhoto), theme, o.accent) : palette(seedFor(home.name), theme, o.accent);
}
function homeBackdrop(home, theme, o = {}) {
  return o.homePhoto
    ? backdrop({ photo: photoUrl(o.homePhoto), sharp: 0, settle: theme === 'dark' ? 0.66 : 0.6 }) +
      `<div class="layer" data-scrim="home-head" style="height:300px;background:linear-gradient(180deg, var(--settle) 0px, var(--settle) 200px, transparent 300px)"></div>`
    : backdrop({ seed: seedFor(home.name), sharp: 200, ramp: 200, settle: 0.55, horizon: 31 });
}

// ------------------------------------------------------------------ Home
function homeBody(home, p, o = {}) {
  const theme = p.theme;
  const fsc = o.fontScale || 1;
  const favDims = o.favDims || (fsc > 1.4 ? [380, 184] : undefined);
  const favs = home.favourites.slice(0, o.favCount ?? 4).map((c) => card(c, { size: 'small', fav: true, dims: favDims, state: o.favStates?.[c.id] }));
  const rooms = home.rooms.map((r) => roomCard(r, { palette: roomPalette(r, theme, o.accent), disabled: o.disabled, dims: o.roomDims || (fsc > 1.4 ? [340, 400] : [304, 320]) }));
  const de = home.lang === 'de';
  return `
  <div data-scrim-target="home-head">${homeHeader(home, { top: o.headerTop ?? 60 })}</div>
  <div style="padding:0 16px">
    ${sectionLabel(de ? 'Favoriten' : 'Favourites', '', { style: 'margin-top:30px' })}
    <div class="grid" style="margin-top:10px">${favs.join('')}</div>
    ${o.noWeather ? '' : `<div style="margin-top:28px">${weather(home.weather, fsc > 1.4 ? { days: 2, dayW: 96, dayGap: 8 } : {})}</div>`}
    ${sectionLabel(de ? 'Räume' : 'Rooms', home.rooms.length >= 6 ? (de ? 'Alle Räume' : 'All rooms') : '', { style: 'margin-top:26px' })}
  </div>
  <div style="display:flex;gap:12px;padding:10px 16px 0;width:max-content;transform:translateX(${-(o.rowScroll || 0)}px)">${rooms.join('')}</div>
  <div style="height:120px"></div>`;
}

function homeScreen(home, o = {}) {
  const theme = o.theme || 'light';
  const p = homePalette(home, theme, o);
  const protect = o.scrollY ? `<div class="layer" style="height:64px;background:linear-gradient(180deg, var(--settle) 0px, var(--settle) 34px, transparent 64px)"></div>` : '';
  return `<div class="screen" style="${vars(p)}">${homeBackdrop(home, theme, o)}
    <div class="layer" style="top:${o.scrollY ? -o.scrollY : 0}px">${homeBody(home, p, o)}</div>${protect}${statusBar(undefined, undefined, o.homePhoto && !o.scrollY ? 'data-scrim-target="home-head"' : '')}
    ${o.overlay || ''}${navBar()}</div>`;
}

// ------------------------------------------------------------------ Room
function roomBackdrop(room, theme, sharp) {
  return room.photo
    ? backdrop({ photo: room.photo, sharp, ramp: 120, settle: theme === 'dark' ? 0.8 : 0.76 })
    : backdrop({ seed: room.seed, sharp, ramp: 140, settle: 0.62, horizon: 25 });
}
// Over a photo, two computed scrims in the room's settle colour: one under the status bar and back
// button, one under the name. Their opacity is solved at render time for the worst pixel.
function roomHeadScrim(room, theme, sharp) {
  if (!room.photo) return '';
  return `<div class="layer" data-scrim="top" style="height:120px;background:linear-gradient(180deg, var(--settle) 0px, color-mix(in oklch, var(--settle) 70%, transparent) 56px, transparent 120px)"></div>
    <div class="layer" data-scrim="head" style="top:${sharp - 190}px;height:250px;background:linear-gradient(180deg, transparent 0px, color-mix(in oklch, var(--settle) 85%, transparent) 70px, var(--settle) 130px, var(--settle) 250px)"></div>`;
}

function groupHtml(g, o = {}) {
  const cards = g.cards.map((c) => {
    const ov = o.override?.[c.id] || {};
    const html = card(c, { lang: o.lang, state: o.disabled && !ov.state ? 'disabled' : undefined, edit: o.edit, ...ov });
    return o.wrap ? o.wrap(c, html, ov) : html;
  }).join('');
  const head = o.groupHead ? o.groupHead(g) : sectionLabel(g.name);
  return `<div style="margin-top:${o.top ?? 26}px">${head}<div class="grid" style="margin-top:10px">${cards}</div></div>`;
}

function roomContent(home, room, o = {}) {
  const meta = [room.temp, room.hum].filter(Boolean).join(' · ');
  const groups = room.groups.map((g, i) => groupHtml(g, { top: i === 0 ? 24 : 26, lang: home.lang, override: o.override, disabled: o.disabled, edit: o.edit, wrap: o.wrap, groupHead: o.groupHead })).join('');
  return `<div style="height:${o.nameTop ?? 168}px"></div>
      <div data-scrim-target="head">${o.nameHtml || `<div class="t-display" style="color:var(--on-bd);padding:0 4px">${esc(room.name)}</div>`}
      ${meta ? `<div class="t-label num" style="color:var(--on-bd-var);padding:2px 4px 0">${esc(meta)}</div>` : ''}</div>
      <div style="margin-top:20px">${o.roomLightHtml ?? roomLight(room, { lang: home.lang, level: o.roomLevel ?? 75, disabled: o.disabled })}</div>
      ${groups}${o.afterGroups || ''}<div style="height:140px"></div>`;
}

function roomScreen(home, roomId, o = {}) {
  const theme = o.theme || 'light';
  const room = home.rooms.find((r) => r.id === roomId);
  const p = roomPalette(room, theme, o.accent);
  const sharp = o.sharp ?? 300;
  return `<div class="screen" style="${vars(p)}">${roomBackdrop(room, theme, sharp)}${roomHeadScrim(room, theme, sharp)}${statusBar(undefined, undefined, room.photo ? 'data-scrim-target="top"' : '')}
    ${o.edit ? '' : backButton()}
    <div class="layer" style="top:${o.scrollY ? -o.scrollY : 0}px;padding:0 16px">${roomContent(home, room, o)}</div>${o.overlay || ''}${navBar()}</div>`;
}

// ------------------------------------------------------------------ All rooms
function allRoomsScreen(home, o = {}) {
  const theme = o.theme || 'light';
  const p = homePalette(home, theme, o);
  const byLevel = [];
  for (const r of home.rooms) {
    const key = r.level || '';
    let g = byLevel.find((x) => x.key === key);
    if (!g) byLevel.push((g = { key, rooms: [] }));
    g.rooms.push(r);
  }
  const blocks = byLevel.map((g, i) => `
    ${g.key ? sectionLabel(g.key, '', { style: `margin-top:${i ? 26 : 8}px` }) : `<div style="height:1px;margin:28px 4px 0;background:var(--outline-bd)"></div>`}
    <div class="grid" style="margin-top:${g.key ? 10 : 24}px">${g.rooms.map((r) => roomCard(r, { palette: roomPalette(r, theme, o.accent), dims: [184, 200] })).join('')}</div>`).join('');
  return `<div class="screen" style="${vars(p)}">${homeBackdrop(home, theme, o)}${statusBar()}${backButton()}
    <div class="layer" style="padding:0 16px;top:${o.scrollY ? -o.scrollY : 0}px"><div style="height:96px"></div>
      <div class="t-display" style="color:var(--on-bd);padding:0 4px">${home.lang === 'de' ? 'Alle Räume' : 'All rooms'}</div>
      ${blocks}<div style="height:80px"></div></div>${navBar()}</div>`;
}

// ------------------------------------------------------------------ sheets
function sheetOver(base, content, { height } = {}) {
  return base.replace(/<div class="nav-bar"[^>]*><\/div><\/div>$/, '') +
    `<div class="scrim"></div><div class="sheet" style="${height ? `height:${height}px` : ''}"><div class="handle"></div>${content}</div>${navBar('var(--on-sf)')}</div>`;
}

function whiteSwatches(sel) {
  const W = [['Evening', 2200], ['Relax', 2700], ['Read', 3500], ['Focus', 4500], ['Day', 6500]];
  return `<div style="display:flex;justify-content:space-between;margin-top:12px">${W.map(([n, k]) => {
    const t = (k - 2200) / 4300;
    const col = t < 0.75 ? oklch(0.84 + 0.12 * t, 0.09 * (1 - t / 0.75) + 0.01, 72) : oklch(0.96, 0.02, 230);
    const on = n === sel;
    return `<div style="width:64px;display:flex;flex-direction:column;align-items:center;gap:6px">
      <div style="width:56px;height:56px;border-radius:28px;background:${col};box-shadow:${on ? '0 0 0 3px var(--sheet), 0 0 0 6px var(--acc-sf)' : 'inset 0 0 0 1.5px var(--outline)'};display:grid;place-items:center;color:#2a2418">${on ? icon('check', 24) : ''}</div>
      <div class="t-label" style="color:${on ? 'var(--on-sf)' : 'var(--on-sf-var)'};font-weight:${on ? 650 : 520}">${n}</div></div>`;
  }).join('')}</div>`;
}
function colourSwatches() {
  const C = [[28, 0.17, 0.62], [55, 0.16, 0.72], [90, 0.15, 0.86], [145, 0.15, 0.72], [200, 0.12, 0.72], [250, 0.15, 0.62], [330, 0.13, 0.68]];
  return `<div style="display:flex;justify-content:space-between;margin-top:12px">${C.map(([h, c, l]) => `<div style="width:48px;height:48px;border-radius:24px;background:${oklch(l, c, h)};box-shadow:inset 0 0 0 1.5px var(--outline)"></div>`).join('')}</div>
    <div style="position:relative;height:48px;margin-top:14px;border-radius:24px;background:linear-gradient(90deg, ${[0, 40, 80, 120, 160, 200, 240, 280, 320, 360].map((h) => oklch(0.74, 0.13, h + 20)).join(',')});box-shadow:inset 0 0 0 1.5px var(--outline)">
      <div style="position:absolute;top:4px;left:120px;width:40px;height:40px;border-radius:20px;box-shadow:0 0 0 3px #fff, 0 0 0 4.5px rgba(0,0,0,.25)"></div></div>`;
}

function lightSheet() {
  return `${sheetHeader({ ic: 'lamp-floor', title: 'Floor Lamp', sub: 'Living Room', lit: true, right: toggle(true) })}
    <div class="slider" style="margin-top:16px"><div class="f" style="width:60%"></div><div class="lab">${icon('sun', 24)}<span class="t-name num">60%</span></div></div>
    <div class="t-section" style="margin-top:24px">White</div>${whiteSwatches('Relax')}
    <div class="t-section" style="margin-top:22px">Colour</div>${colourSwatches()}`;
}

function climateSheet() {
  return `${sheetHeader({ ic: 'thermometer', title: 'Thermostat', sub: 'Living Room · now 20.6 °C', lit: true })}
    <div style="display:flex;align-items:center;justify-content:space-between;margin:24px 4px 4px">
      <div class="disc" style="width:64px;height:64px;background:var(--sheet-raised);color:var(--on-sf)">${icon('minus', 28)}</div>
      <div style="text-align:center"><div class="t-label" style="color:var(--on-sf-var)">Heating to</div><div class="t-figureXL num" style="color:var(--on-sf);font-size:72px;line-height:78px">21°</div></div>
      <div class="disc" style="width:64px;height:64px;background:var(--sheet-raised);color:var(--on-sf)">${icon('plus', 28)}</div>
    </div>
    <div class="t-section" style="margin-top:20px">Mode</div>
    <div class="seg" style="margin-top:10px"><div class="sel">${icon('flame', 20)}Heat</div><div>${icon('repeat', 20)}Auto</div><div>${icon('power', 20)}Off</div></div>
    <div style="display:flex;justify-content:space-between;margin-top:20px;padding:14px 16px;border-radius:20px;background:var(--sheet-raised)">
      <span class="t-body" style="color:var(--on-sf-var)">Humidity</span><span class="t-name num">46%</span></div>`;
}

function coverSheet() {
  const slats = Array.from({ length: 9 }, (_, i) => `<div style="height:2px;margin-top:${i ? 9 : 8}px;background:color-mix(in oklch, var(--on-sf) 20%, transparent)"></div>`).join('');
  return `${sheetHeader({ ic: 'blinds', title: 'Blind', sub: 'Office · 60% open', lit: true })}
    <div style="display:flex;gap:16px;margin-top:18px;align-items:stretch">
      <div style="position:relative;width:176px;height:264px;border-radius:24px;background:var(--lit);overflow:hidden;box-shadow:inset 0 0 0 1.5px var(--outline)">
        <div style="position:absolute;left:0;right:0;top:0;height:40%;background:var(--sheet-raised);padding:0 14px;overflow:hidden">${slats}</div>
        <div style="position:absolute;left:50%;top:40%;width:64px;height:8px;margin:-4px 0 0 -32px;border-radius:4px;background:var(--acc-sf)"></div>
        <div style="position:absolute;left:0;right:0;bottom:18px;text-align:center" class="t-figure num"><span style="color:var(--on-lit)">60%</span></div>
      </div>
      <div style="flex:1;display:flex;flex-direction:column;gap:12px">
        ${[['arrow-up', 'Open'], ['square', 'Stop'], ['arrow-down', 'Close']].map(([i, t]) => `<div style="flex:1;border-radius:22px;background:var(--sheet-raised);display:flex;align-items:center;gap:12px;padding:0 18px;color:var(--on-sf)">${icon(i, 24)}<span class="t-name">${t}</span></div>`).join('')}
      </div></div>`;
}

function mediaSheet() {
  return `${sheetHeader({ ic: 'speaker', title: 'Speaker', sub: 'Living Room', lit: true })}
    <div style="display:flex;gap:18px;margin-top:18px;align-items:center">
      <div style="width:132px;height:132px;border-radius:20px;background:url('${FIXTURE_IMAGES.tidy}/media_player.living_room_speaker.jpg') center/cover;flex:none"></div>
      <div><div class="t-title">Weightless</div><div class="t-body" style="color:var(--on-sf-var)">Marconi Union</div></div></div>
    <div style="display:flex;align-items:center;justify-content:center;gap:28px;margin-top:22px">
      <div class="disc" style="width:64px;height:64px;color:var(--on-sf)">${icon('skip-back', 28)}</div>
      <div class="disc" style="width:80px;height:80px;background:var(--acc-sf);color:var(--on-acc-sf)">${icon('pause', 34)}</div>
      <div class="disc" style="width:64px;height:64px;color:var(--on-sf)">${icon('skip-forward', 28)}</div></div>
    <div class="t-section" style="margin-top:18px">Volume</div>
    <div class="slider" style="margin-top:10px;height:64px"><div class="f" style="width:25%"></div><div class="lab">${icon('volume-1', 24)}<span class="t-name num">25%</span></div></div>`;
}

// ------------------------------------------------------------------ edit mode
function editHeader(title) {
  return `<div style="position:absolute;left:0;right:0;top:32px;height:72px;display:flex;align-items:center;justify-content:space-between;padding:0 16px 0 20px;z-index:10">
    <div class="t-title" style="color:var(--on-bd)">${esc(title)}</div>
    <div class="btn main">Done</div></div>`;
}
function editBar(items) {
  return `<div style="position:absolute;left:16px;right:16px;bottom:34px;height:80px;border-radius:28px;background:var(--sheet);display:flex;z-index:12;box-shadow:inset 0 0 0 1px var(--outline)">
    ${items.map(([ic, t]) => `<div style="flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;color:var(--on-sf)">${icon(ic, 24)}<span class="t-label">${esc(t)}</span></div>`).join('')}</div>`;
}
const EDIT_ITEMS = [['plus', 'Add card'], ['image', 'Backdrop'], ['palette', 'Accent'], ['rotate-ccw', 'Reset']];

function editWrap(c, html, o = {}) {
  const [w, h] = o.dims || SIZE[o.size || c.size || 'small'];
  const lifted = o.lifted;
  const ctrls = [];
  if (!o.noHide) ctrls.push(disc(o.hidden ? 'eye' : 'eye-off', { style: 'top:4px;right:4px' }));
  if (o.pin !== undefined) ctrls.push(disc('pin', { style: 'top:4px;right:52px', bg: o.pin ? 'var(--acc-sf)' : 'var(--sheet)', fg: o.pin ? 'var(--on-acc-sf)' : 'var(--on-sf)' }));
  if (o.resize) ctrls.push(disc('move-diagonal-2', { style: 'bottom:4px;right:4px', bg: 'var(--sheet)', fg: 'var(--on-sf)' }));
  const ghost = o.hidden ? 'opacity:.45;' : '';
  const outline = o.hidden ? `<div style="position:absolute;inset:0;border-radius:22px;border:1.5px dashed var(--outline-bd)"></div>` : '';
  return `<div style="position:relative;width:${w}px;height:${h}px;flex:none;${lifted ? `transform:translate(${lifted[0]}px,${lifted[1]}px) scale(1.04);z-index:8;` : ''}${o.outerStyle || ''}">
    <div ${o.hidden ? 'data-nocheck' : ''} style="${ghost}${lifted ? `box-shadow:${elevation.lifted};border-radius:22px;` : ''}">${html}</div>${outline}${ctrls.join('')}</div>`;
}
function placeholder(w, h, label = '', ic = null) {
  return `<div style="width:${w}px;height:${h}px;flex:none;border-radius:22px;border:1.5px dashed var(--outline-bd);display:flex;align-items:center;justify-content:center;gap:10px;color:var(--on-bd)">${ic ? icon(ic, 24) : ''}${label ? `<span class="t-name">${esc(label)}</span>` : ''}</div>`;
}

function editHomeScreen(home, o = {}) {
  const theme = o.theme || 'light';
  const p = homePalette(home, theme, o);
  const f = home.favourites;
  const fav = (c, extra = {}) => editWrap(c, card(c, { size: 'small', fav: true, edit: true }), extra);
  const favs = [fav(f[0], { pin: true }), fav(f[1], { pin: false }), placeholder(184, 124), fav(f[3], { pin: false })].join('');
  const dragged = `<div style="position:absolute;left:16px;top:270px;z-index:9">${editWrap(f[2], card(f[2], { size: 'small', fav: true }), { pin: false, lifted: [14, -10] })}</div>`;
  const rooms = home.rooms.slice(0, 3).map((r) => `<div style="position:relative;flex:none">${roomCard(r, { palette: roomPalette(r, theme), dims: [304, 320], noButton: true, style: 'transform:scale(.965)' })}${disc('eye-off', { style: 'top:10px;right:10px' })}</div>`).join('');
  return `<div class="screen" style="${vars(p)}">${homeBackdrop(home, theme, o)}
    <div class="layer" style="background:color-mix(in oklch, var(--scrim-tone) 12%, transparent)"></div>${statusBar()}
    ${editHeader('Edit Home')}
    <div class="layer" style="top:96px">
      <div style="padding:0 16px">
        ${sectionLabel('Favourites', '', { style: 'margin-top:22px' })}
        <div class="grid" style="margin-top:10px">${favs}</div>
        <div style="position:relative;margin-top:28px">${weather(home.weather, { style: 'transform:scale(.965);padding-right:56px', days: 3 })}${disc('eye-off', { style: 'top:20px;right:8px' })}</div>
        ${sectionLabel('Rooms', '', { style: 'margin-top:26px' })}
      </div>
      <div style="display:flex;gap:12px;padding:10px 16px 0;width:max-content">${rooms}</div>
    </div>${dragged}
    ${editBar(EDIT_ITEMS)}${navBar()}</div>`;
}

function fieldRow(label, value) {
  return `<div style="margin-top:16px"><div class="t-label" style="color:var(--on-sf-var);margin:0 4px 6px">${esc(label)}</div>
    <div style="height:56px;border-radius:18px;background:var(--sheet-raised);display:flex;align-items:center;padding:0 4px 0 18px;box-shadow:inset 0 0 0 2px var(--acc-sf)">
      <span class="t-body" style="flex:1;color:var(--on-sf)">${esc(value)}<span style="display:inline-block;width:2px;height:22px;margin-left:2px;vertical-align:-5px;background:var(--acc-sf)"></span></span>
      <div style="width:48px;height:48px;display:grid;place-items:center;color:var(--on-sf-var)">${icon('x', 22)}</div></div></div>`;
}

function cardEditSheet() {
  const icons = ['lamp-ceiling', 'lightbulb', 'lamp', 'lamp-floor', 'lamp-desk', 'sun-dim'];
  return `${sheetHeader({ ic: 'lamp-ceiling', title: 'Ceiling', sub: 'Living Room · light' })}
    ${fieldRow('Name', 'Ceiling')}
    <div class="t-label" style="color:var(--on-sf-var);margin:18px 4px 8px">Icon or image</div>
    <div style="display:flex;justify-content:space-between;align-items:center">${icons.map((i, n) => `<div class="disc" style="width:48px;height:48px;flex:none;background:${n === 0 ? 'var(--acc-sf)' : 'var(--sheet-raised)'};color:${n === 0 ? 'var(--on-acc-sf)' : 'var(--on-sf)'}">${icon(i, 24)}</div>`).join('')}
      <div class="disc" style="width:48px;height:48px;flex:none;background:var(--sheet-raised);color:var(--on-sf)">${icon('image', 24)}</div></div>
    <div class="t-label" style="color:var(--on-sf-var);margin:18px 4px 8px">Size</div>
    <div class="seg"><div class="sel">Small</div><div>Wide</div><div>Large</div></div>
    <div style="display:flex;align-items:center;margin-top:10px;padding-left:4px"><span style="color:var(--on-sf);margin-right:12px">${icon('pin', 22)}</span><span class="t-body" style="flex:1">Pinned to favourites</span>${toggle(true)}</div>
    <div style="display:flex;gap:12px;margin-top:4px"><div class="btn tonal" style="flex:1;height:56px;border-radius:28px">${icon('eye-off', 20)}Hide</div><div class="btn main" style="flex:1">Done</div></div>`;
}

function backdropSheet(home, theme) {
  const p = homePalette(home, theme);
  const swatch = (k) => { const a = accentRoles(k); const sel = k === 'moss'; return `<div style="width:56px;display:flex;flex-direction:column;align-items:center;gap:6px"><div class="disc" style="width:48px;height:48px;background:${theme === 'dark' ? a.accentOnDark : a.accent};color:${theme === 'dark' ? a.onAccentOnDark : a.onAccent};box-shadow:${sel ? '0 0 0 3px var(--sheet), 0 0 0 5.5px var(--on-sf)' : 'none'}">${sel ? icon('check', 22) : ''}</div><span class="t-label" style="color:${sel ? 'var(--on-sf)' : 'var(--on-sf-var)'}">${ACCENTS[k].name}</span></div>`; };
  const thumb = (inner, label, sel) => `<div style="flex:1;display:flex;flex-direction:column;gap:8px"><div style="height:120px;border-radius:18px;overflow:hidden;position:relative;${sel ? 'box-shadow:0 0 0 3px var(--sheet), 0 0 0 5.5px var(--on-sf)' : 'box-shadow:inset 0 0 0 1.5px var(--outline)'}">${inner}</div><span class="t-label" style="color:${sel ? 'var(--on-sf)' : 'var(--on-sf-var)'};text-align:center">${label}</span></div>`;
  return `<div class="t-title" style="margin:4px 4px 0">Home backdrop</div>
    <div style="display:flex;gap:12px;margin-top:14px">
      ${thumb(`<div class="layer" style="${vars(p)};background:${generatedBackground(seedFor(home.name), 56)}"></div>`, 'Automatic', true)}
      ${thumb(`<div class="layer" style="background:var(--sheet-raised);display:grid;place-items:center;color:var(--on-sf)">${icon('image', 30)}</div>`, 'Choose image', false)}
    </div>
    <div class="t-title" style="margin:26px 4px 0">Accent</div>
    <div style="display:flex;justify-content:space-between;margin-top:14px">${Object.keys(ACCENTS).map(swatch).join('')}</div>
    <div class="t-label" style="color:var(--on-sf-var);margin:16px 4px 0">One colour for what is on and for the main button, in every room.</div>`;
}

function editRoomScreen(home, roomId, o = {}) {
  const theme = o.theme || 'light';
  const room = home.rooms.find((r) => r.id === roomId);
  const p = roomPalette(room, theme);
  const nameHtml = `<div style="display:flex;align-items:center;gap:10px;padding:0 4px"><span class="t-display" style="color:var(--on-bd);text-decoration:underline;text-decoration-thickness:2px;text-underline-offset:8px;text-decoration-color:var(--outline-bd)">${esc(room.name)}</span><span style="color:var(--on-bd-var)">${icon('pencil', 24)}</span></div>`;
  const groupHead = (g) => `<div class="sec"><span style="display:flex;align-items:center;gap:6px"><span style="color:var(--on-bd-var);margin-left:-4px">${icon('grip-vertical', 22)}</span><span class="t-section">${esc(g.name)}</span><span style="color:var(--on-bd-var)">${icon('pencil', 18)}</span></span></div>`;
  const wrap = (c, html, ov) => {
    if (c.id === 'light.tv_backlight') return editWrap(c, card(c, { edit: true }), { hidden: true });
    if (c.id === 'light.living_room_ceiling') {
      // the resize handle is held: the card previews its next size and its neighbours slide aside
      return `<div style="position:relative;width:380px;height:124px;flex:none">
        <div style="position:absolute;inset:0;border-radius:22px;box-shadow:inset 0 0 0 2px var(--acc-sf);background:color-mix(in oklch, var(--acc-soft) 55%, transparent)"></div>
        ${editWrap(c, card(c, { edit: true }), { resize: true })}
        <div class="t-name" style="position:absolute;left:236px;top:42px;height:40px;display:flex;align-items:center;gap:8px;padding:0 16px;border-radius:20px;background:var(--sheet);color:var(--on-sf);white-space:nowrap">${icon('move-diagonal-2', 18)}Wide</div></div>`;
    }
    return editWrap(c, card(c, { edit: true, size: ov.size }), { resize: true });
  };
  return `<div class="screen" style="${vars(p)}">${roomBackdrop(room, theme, 300)}${roomHeadScrim(room, theme, 300)}
    <div class="layer" style="background:color-mix(in oklch, var(--scrim-tone) 12%, transparent)"></div>${statusBar()}
    <div class="layer" style="top:${-(o.scrollY || 0)}px;padding:0 16px">${roomContent(home, room, { nameTop: 150, nameHtml, wrap, groupHead, edit: true,
      afterGroups: `<div style="margin-top:26px">${placeholder(380, 72, 'Create group', 'plus')}</div>` })}</div>
    ${editHeader('Edit room')}
    ${o.overlay || ''}${editBar([['plus', 'Add card'], ['image', 'Backdrop'], ['palette', 'Accent'], ['rotate-ccw', 'Reset']])}${navBar()}</div>`;
}

// ------------------------------------------------------------------ add card
function addCardSheet() {
  const rows = [
    ['thermometer', 'Climate Sensor Temperature', 'Living Room', '21.3 °C', 'room header'],
    ['thermometer', 'Outdoor Sensor Temperature', 'Garden', '4.6 °C', null],
    ['thermometer', 'Motion Temperature', 'Hallway', '19.8 °C', null],
    ['thermometer', 'Climate Sensor Temperature', 'Kitchen', '22.1 °C', null],
    ['thermometer', 'Climate Sensor Temperature', 'Utility Room', '17.2 °C', null],
    ['thermometer', 'Climate Sensor Temperature', 'Bedroom', '18.4 °C', null],
    ['thermometer', 'Climate Sensor Temperature', 'Office', '21.8 °C', null],
  ];
  return `<div class="t-title" style="margin:2px 4px 0">Add card to Living Room</div>
    <div style="height:56px;border-radius:28px;background:var(--sheet-raised);display:flex;align-items:center;gap:12px;padding:0 4px 0 18px;margin-top:14px;box-shadow:inset 0 0 0 2px var(--acc-sf)">
      <span style="color:var(--on-sf-var)">${icon('search', 22)}</span><span class="t-body" style="flex:1;color:var(--on-sf)">temp<span style="display:inline-block;width:2px;height:22px;margin-left:2px;vertical-align:-5px;background:var(--acc-sf)"></span></span>
      <div style="width:48px;height:48px;display:grid;place-items:center;color:var(--on-sf-var)">${icon('x', 22)}</div></div>
    <div class="t-label" style="color:var(--on-sf-var);margin:14px 4px 2px">10 found, in every room</div>
    ${rows.map(([ic, n, r, v, note]) => `<div style="display:flex;align-items:center;gap:14px;min-height:72px;border-bottom:1px solid var(--outline)">
      <div class="disc" style="width:44px;height:44px;flex:none;background:var(--sheet-raised);color:var(--on-sf)">${icon(ic, 22)}</div>
      <div style="flex:1;min-width:0"><div class="t-name clip1">${esc(n)}</div><div class="t-label clip1" style="color:var(--on-sf-var)">${esc(r)} · ${esc(v)}${note ? ` · ${esc(note)}` : ''}</div></div>
      <div class="btn tonal" style="height:48px;padding:0 16px 0 12px;flex:none">${icon('plus', 20)}Add</div></div>`).join('')}`;
}

// ------------------------------------------------------------------ transition storyboard
export function springAt(t, stiffness = 200, zeta = 0.9) {
  const w = Math.sqrt(stiffness), wd = w * Math.sqrt(1 - zeta * zeta);
  return 1 - Math.exp(-zeta * w * t) * (Math.cos(wd * t) + (zeta / Math.sqrt(1 - zeta * zeta)) * Math.sin(wd * t));
}

function transitionFrame(home, k) {
  const theme = 'light';
  const room = home.rooms.find((r) => r.id === 'living_room');
  const hp = homePalette(home, theme, { homePhoto: 'home-day.jpg' });
  const rp = roomPalette(room, theme);
  const scroll = 330;
  const start = { x: 16, y: 626 - scroll + 10, w: 304, h: 320, r: 30 };
  const end = { x: 0, y: 0, w: 412, h: 915, r: 0 };
  const L = (a, b) => a + (b - a) * k;
  const rect = { x: L(start.x, end.x), y: L(start.y, end.y), w: L(start.w, end.w), h: L(start.h, end.h), r: L(start.r, end.r) };
  const homeLayer = `<div class="layer" style="transform:scale(${1 - 0.04 * k});transform-origin:50% 40%">
      ${homeBackdrop(home, theme, { homePhoto: 'home-day.jpg' })}<div class="layer" style="top:${-scroll}px">${homeBody(home, hp, {})}</div>
      <div class="layer" style="height:64px;background:linear-gradient(180deg, var(--settle) 0px, var(--settle) 34px, transparent 64px)"></div>
      <div class="layer" style="background:color-mix(in oklch, var(--scrim-tone) ${Math.round(40 * k)}%, transparent)"></div></div>`;
  const settleOpacity = Math.max(0, Math.min(1, (k - 0.3) / 0.7));
  const contentOpacity = Math.max(0, Math.min(1, (k - 0.55) / 0.45));
  const nameSize = L(26, 34);
  const nameY = L(18, 168);
  const metaText = k < 0.5 ? [room.temp, room.lightsText].join(' · ') : [room.temp, room.hum].join(' · ');
  const inner = `<div class="layer" style="left:${-rect.x}px;top:${-rect.y}px;width:412px;height:915px">
      <div class="layer" style="background:url('${room.photo}') center/cover"></div>
      <div class="layer" style="opacity:${settleOpacity}">
        <div class="layer" style="background:url('${room.photo}') center/cover;filter:blur(32px);transform:scale(1.12);-webkit-mask-image:linear-gradient(180deg, transparent 300px, #000 420px)"></div>
        <div class="layer" style="background:linear-gradient(180deg, transparent 300px, color-mix(in oklch, var(--settle) 76%, transparent) 420px)"></div>
        ${roomHeadScrim(room, theme, 300)}
      </div></div>
    ${k < 0.6 ? `<div class="layer" data-scrim="tname" style="background:linear-gradient(180deg, color-mix(in oklch, var(--scrim-tone) 92%, transparent) 0px, color-mix(in oklch, var(--scrim-tone) 90%, transparent) ${nameY + 88}px, transparent ${nameY + 150}px)"></div>` : ''}`;
  const light = k < 0.6;
  const roomUi = `<div class="layer" style="left:${-rect.x}px;top:${-rect.y}px;width:412px;height:915px;padding:0 16px;opacity:${contentOpacity};transform:translateY(${(1 - contentOpacity) * 16}px)">
      <div style="height:256px"></div>${roomLight(room, { level: 75 })}
      ${groupHtml(room.groups[0], { top: 24 })}</div>`;
  const nameEl = `<div ${light ? 'data-scrim-target="tname"' : ''} style="position:absolute;left:${L(20, 20) + (k > 0.6 ? 4 : 0)}px;top:${nameY}px;font-size:${nameSize}px;line-height:${nameSize * 1.2}px;font-weight:${Math.round(L(600, 620))};letter-spacing:-0.015em;color:${light ? '#fff' : 'var(--on-bd)'};z-index:3">${esc(room.name)}
      <div class="t-label" style="color:${light ? 'rgba(255,255,255,.92)' : 'var(--on-bd-var)'};letter-spacing:0;margin-top:${L(2, 4)}px">${esc(metaText)}</div></div>`;
  const btn = k < 0.45 ? `<div style="position:absolute;top:12px;right:12px;width:64px;height:64px;display:grid;place-items:center;opacity:${Math.max(0, 1 - k * 2.2)}"><i style="position:absolute;inset:4px;border-radius:28px;background:var(--acc-lit)"></i><span style="position:relative;color:var(--on-acc-lit)">${icon('lightbulb', 26)}</span></div>` : '';
  const cardLayer = `<div style="position:absolute;left:${rect.x}px;top:${rect.y}px;width:${rect.w}px;height:${rect.h}px;border-radius:${rect.r}px;overflow:hidden;${k === 0 ? 'transform:scale(.97);' : ''}z-index:5">${inner}${roomUi}${nameEl}${btn}</div>`;
  const back = k > 0.6 ? `<div style="opacity:${contentOpacity};position:absolute;inset:0;z-index:6">${backButton()}</div>` : '';
  const touch = k === 0 ? `<div data-nocheck style="position:absolute;left:150px;top:${start.y + 170}px;width:56px;height:56px;border-radius:28px;background:rgba(255,255,255,.35);box-shadow:0 0 0 2px rgba(255,255,255,.85);z-index:9"></div>` : '';
  return `<div class="screen" style="${mixVars(hp, rp, k)};flex:none">${homeLayer}${cardLayer}${back}${touch}${statusBar()}${navBar()}</div>`;
}

function storyboard(home) {
  const frames = [[0, 'Touch', 'The card answers the finger at once: scale 0.97 in 90 ms, a light tick.'],
    [100, '100 ms', 'The card’s bounds grow on one spring. Home recedes to 98 % and dims. The palette is part way to the room’s.'],
    [200, '200 ms', 'The image becomes the backdrop: sharp at the top, softening and toning below. The name travels and grows to 34 sp.'],
    [380, '380 ms · at rest', 'Room colours in place; its controls faded in over the last 45 %. Back runs the same progress in reverse under the finger.']];
  const cells = frames.map(([ms, title, text]) => {
    const k = ms === 0 ? 0 : Math.min(1, springAt(ms / 1000));
    return `<div style="width:412px;flex:none"><div style="border-radius:28px;overflow:hidden;box-shadow:0 0 0 1px rgba(0,0,0,.12)">${transitionFrame(home, k)}</div>
      <div style="padding:18px 6px 0;color:#1d1b17"><div style="font-size:20px;line-height:26px;font-weight:640">${title}<span style="font-weight:450;color:#4d4941"> · progress ${Math.round(k * 100)} %</span></div>
      <div style="font-size:16px;line-height:22px;color:#33302a;margin-top:4px">${text}</div></div></div>`;
  }).join('');
  return `<div style="background:#ecebe6;width:1844px"><div style="display:flex;gap:28px;padding:32px">${cells}</div>
    <div style="padding:0 32px 32px;color:#33302a;font-size:16px;line-height:22px">One spring, damping ratio 0.9 and stiffness 200 (about 380 ms to rest), drives the bounds, the corner radius 30 → 0, the name’s position and size, the palette mix in OKLCH and the settling of the image. It can be caught at any frame and never blocks input. With “Remove animations” the room cross-fades in 150 ms.</div></div>`;
}

// ------------------------------------------------------------------ card catalog
const STATE_COLS = [
  ['offRest', 'Off · rest'], ['offPressed', 'Off · pressed'], ['onRest', 'On · rest'], ['onPressed', 'On · pressed'],
  ['disabled', 'Disabled'], ['unavailable', 'Unavailable'], ['pending', 'Pending'], ['error', 'Error'],
];

function catalogTypes(home) {
  const f = (room, id) => ({ ...home.find(room, id) });
  return [
    { label: 'Light', c: f('living_room', 'light.floor_lamp'), on: { level: 60, value: '60%' }, pending: 'Switching on…', error: 'Didn’t switch on' },
    { label: 'Switch', c: f('kitchen', 'switch.coffee_machine'), on: { value: 'On' }, pending: 'Switching on…', error: 'Didn’t switch on' },
    { label: 'Climate', c: f('living_room', 'climate.living_room_thermostat'), off: { value: 'Off' }, pending: 'Setting 21.5°…', error: 'Not set · try again' },
    { label: 'Cover', c: f('office', 'cover.office_blind'), off: { value: 'Closed', level: 0 }, pending: 'Opening…', error: 'Didn’t open' },
    { label: 'Media', c: f('living_room', 'media_player.living_room_speaker'), off: { value: 'Paused', playState: 'paused' }, pending: 'Starting…', error: 'Didn’t start' },
    { label: 'Scene', c: f('living_room', 'scene.movie_night'), on: { value: 'Done' }, pending: 'Starting…', error: 'Didn’t start' },
    { label: 'Script', c: f('kids_room', 'script.bedtime_story'), on: { value: 'Running' }, pending: 'Starting…', error: 'Didn’t run' },
    { label: 'Sensor value', c: f('office', 'sensor.office_climate_sensor_carbon_dioxide'), na: { onRest: 'Shows a value; no on or off', onPressed: 'Shows a value; no on or off', pending: 'Takes no commands', error: 'Takes no commands' } },
    { label: 'Door, window, motion', c: f('living_room', 'binary_sensor.patio_door'), off: { value: 'Closed' }, na: { pending: 'Takes no commands', error: 'Takes no commands' } },
    { label: 'Lock', c: f('hallway', 'lock.front_door_lock'), on: { value: 'Unlocked' }, off: { value: 'Locked' }, pending: 'Unlocking…', error: 'Didn’t unlock' },
    { label: 'Camera still', c: f('hallway', 'camera.front_door_camera'), na: { onRest: 'A still; no on or off', onPressed: 'A still; no on or off' }, pending: 'Refreshing…', error: 'No new still' },
    { label: 'Generic', c: f('more', 'input_boolean.guest_mode'), on: { value: 'On' }, pending: 'Switching on…', error: 'Didn’t switch on' },
  ];
}

function catalogCell(t, col, size) {
  const [w, h] = SIZE[size];
  if (t.na?.[col]) return `<div style="width:${w}px;height:${h}px;flex:none;border-radius:22px;border:1.5px dashed var(--outline-bd);display:flex;align-items:center;justify-content:center;padding:0 18px;text-align:center"><span class="t-label" style="color:var(--on-bd-var)">${esc(t.na[col])}</span></div>`;
  const binary = !['sensor', 'scene', 'script', 'camera'].includes(t.c.type);
  let c = { ...t.c };
  const onPatch = { ...(t.on || {}) };
  const offPatch = { ...(t.off || {}) };
  const isOn = col === 'onRest' || col === 'onPressed';
  const isOff = col === 'offRest' || col === 'offPressed';
  if (isOn) c = { ...c, status: binary || c.type === 'scene' || c.type === 'script' ? 'on' : c.status, ...onPatch };
  if (isOff) c = { ...c, status: binary ? 'off' : c.status, ...offPatch };
  if ((isOff || col === 'error') && c.type === 'light') c = { ...c, value: 'Off', level: 0 };
  const state = col.endsWith('Pressed') ? 'pressed' : ['disabled', 'unavailable', 'pending', 'error'].includes(col) ? col : 'rest';
  if (col === 'pending') { if (binary) c = { ...c, status: 'on', ...onPatch }; if (c.type === 'scene' || c.type === 'script') c = { ...c, status: 'on' }; c = { ...c, value: t.pending }; }
  if (col === 'error') {
    if (binary && !['climate', 'media'].includes(c.type)) c = { ...c, status: 'off', ...offPatch };
    c = { ...c, value: t.error };
  }
  if (col === 'unavailable') c = { ...c, status: 'unavailable', value: 'Unavailable' };
  return card(c, { size, state, lang: 'en' });
}

function catalogSheet(home, { size, types, theme = 'light', title, room = 'living_room', perRow = 8 }) {
  const r = home.rooms.find((x) => x.id === room);
  const p = roomPalette(r, theme);
  const [w] = SIZE[size];
  const ts = catalogTypes(home).filter((t) => !types || types.includes(t.label));
  const colHead = (list) => `<div style="display:flex;gap:16px">${list.map(([, l]) => `<div class="t-section" style="width:${w}px;flex:none;color:var(--on-bd-var)">${l}</div>`).join('')}</div>`;
  const rows = ts.map((t) => {
    const chunks = [];
    for (let i = 0; i < STATE_COLS.length; i += perRow) chunks.push(STATE_COLS.slice(i, i + perRow));
    return `<div style="margin-top:24px"><div class="t-title" style="color:var(--on-bd);margin-bottom:8px">${esc(t.label)}</div>
      ${chunks.map((ch) => `${perRow < 8 ? colHead(ch) : ''}<div style="display:flex;gap:16px;margin-top:6px;margin-bottom:12px">${ch.map(([k]) => catalogCell(t, k, size)).join('')}</div>`).join('')}</div>`;
  }).join('');
  const width = perRow * w + (perRow - 1) * 16 + 64;
  return { width, height: 900, html: `<div style="${vars(p)};position:relative;width:${width}px;padding:28px 32px 40px;background:var(--settle)">
    <div class="t-display" style="color:var(--on-bd)">${esc(title)}</div>
    <div class="t-body" style="color:var(--on-bd-var);margin-top:4px">${esc(`${SIZE[size].join(' × ')} dp, ${theme} theme, on the ${r.name} palette. Lit surface = on; the accent marks the icon of what is on. Every text and essential icon here is measured against what lies behind it.`)}</div>
    ${perRow === 8 ? `<div style="margin-top:22px">${colHead(STATE_COLS)}</div>` : ''}${rows}</div>` };
}

// ------------------------------------------------------------------ remaining screens
function resetSheet() {
  return `<div class="t-title" style="margin:4px 4px 0">Reset Living Room?</div>
    <div class="t-body" style="color:var(--on-sf-var);margin:6px 4px 0">The room goes back to automatic. These changes are removed:</div>
    <div style="margin-top:12px;border-radius:20px;background:var(--sheet-raised);padding:4px 16px">
      ${[['eye-off', 'TV Backlight hidden'], ['move-diagonal-2', 'Ceiling made wide'], ['pencil', 'Group “Windows and doors” renamed']].map(([i, t]) => `<div style="display:flex;align-items:center;gap:12px;min-height:52px;color:var(--on-sf)">${icon(i, 20)}<span class="t-body">${t}</span></div>`).join('')}</div>
    <div class="t-label" style="color:var(--on-sf-var);margin:12px 4px 0">Home and the other rooms keep their changes.</div>
    <div style="display:flex;gap:12px;margin-top:20px"><div class="btn tonal" style="flex:1;height:56px;border-radius:28px">Cancel</div><div class="btn main" style="flex:1">Reset room</div></div>`;
}

function errorSheet() {
  return `${sheetHeader({ ic: 'coffee', title: 'Coffee Machine', sub: 'Kitchen · off' })}
    <div style="display:flex;gap:12px;margin-top:16px;padding:16px;border-radius:20px;background:var(--sheet-raised)"><span style="color:var(--alert-sf)">${icon('triangle-alert', 24)}</span>
      <div><div class="t-name">Didn’t switch on</div><div class="t-body" style="color:var(--on-sf-var);margin-top:2px">The plug did not answer Home Assistant within 10 seconds. It is still off.</div></div></div>
    <div style="display:flex;gap:12px;margin-top:20px"><div class="btn tonal" style="flex:1;height:56px;border-radius:28px">Close</div><div class="btn main" style="flex:1">Try again</div></div>`;
}

function emptyRoomScreen() {
  const seed = { ...seedFor('Guest Room') };
  const p = palette(seed, 'light');
  return `<div class="screen" style="${vars(p)}">${backdrop({ seed, sharp: 300, ramp: 140, settle: 0.62, horizon: 25 })}${statusBar()}${backButton()}
    <div class="layer" style="padding:0 20px"><div style="height:168px"></div><div class="t-display" style="color:var(--on-bd)">Guest Room</div>
      <div style="margin-top:200px;display:flex;flex-direction:column;align-items:center;text-align:center;gap:6px">
        <div class="t-title" style="color:var(--on-bd)">No cards yet</div>
        <div class="t-body" style="color:var(--on-bd-var);max-width:300px">Any light, plug or sensor in the home can go here.</div>
        <div class="btn main" style="margin-top:22px">${icon('plus', 22)}Add card</div></div></div>${navBar()}</div>`;
}

function firstStartScreen() {
  const seed = { h: 70, c: 0.022, side: 'right', horizon: 40 };
  const p = palette(seed, 'light');
  return `<div class="screen" style="${vars(p)}">${backdrop({ seed, sharp: 420, ramp: 160, settle: 0.5, horizon: 44 })}${statusBar()}
    <div class="layer" style="padding:0 20px"><div style="height:150px"></div>
      <div class="t-display" style="color:var(--on-bd);font-size:44px;line-height:50px">Zuhause</div>
      <div class="t-body" style="color:var(--on-bd-var);margin-top:6px">Your home, from Home Assistant.</div>
      <div style="margin-top:236px" class="t-section"><span style="color:var(--on-bd)">Found on this network</span></div>
      <div style="margin-top:10px;display:flex;align-items:center;gap:14px;height:88px;border-radius:22px;background:var(--lit);padding:0 18px;box-shadow:inset 0 0 0 2px var(--acc-lit)">
        <div class="disc" style="width:48px;height:48px;background:var(--acc-soft);color:var(--acc-lit)">${icon('house', 26)}</div>
        <div style="flex:1"><div class="t-name" style="color:var(--on-lit)">Maple House</div><div class="t-label" style="color:var(--on-lit-var)">homeassistant.local:8123</div></div>
        <span style="color:var(--acc-lit)">${icon('check', 24)}</span></div>
      <div class="btn main" style="width:100%;margin-top:20px;height:64px;border-radius:32px">Connect to Maple House</div>
      <div class="btn quiet" style="width:100%;margin-top:6px;color:var(--on-bd)">Enter an address</div>
    </div>${navBar()}</div>`;
}

function lockSequence(home) {
  const room = home.rooms.find((r) => r.id === 'hallway');
  const p = roomPalette(room, 'light');
  const c = home.find('hallway', 'lock.front_door_lock');
  const steps = [
    ['Rest', 'Locked. The ring says: this one is held, not tapped.', { value: 'Locked' }],
    ['Tap', 'Released before 150 ms: the hint shows for 2 s with one light tick. Nothing moves.', { value: 'Hold to unlock' }],
    ['Hold · 0.6 s', 'Progress from touch-down: the ring closes and light fills the card. A tick at each quarter.', { hold: 40, value: 'Keep holding' }],
    ['Hold · 1.2 s', 'Unlocking takes 1.5 s, locking 0.6 s. Letting go early runs it back in 200 ms.', { hold: 80, value: 'Keep holding' }],
    ['Sent', 'At 100 % the command goes out with a confirm haptic, pending until Home Assistant reports it.', { state: 'pending', value: 'Unlocking…', status: 'on' }],
    ['Unlocked', 'Lit, like everything on or open. The status line says “Front door unlocked”.', { status: 'on', value: 'Unlocked' }],
  ];
  const rows = steps.map(([t, d, o]) => `<div style="display:flex;gap:24px;align-items:center;margin-top:16px">
    ${card({ ...c, status: o.status || c.status, value: o.value }, { size: 'wide', hold: o.hold, state: o.state })}
    <div style="width:300px"><div class="t-name" style="color:var(--on-bd)">${t}</div><div class="t-label" style="color:var(--on-bd-var);margin-top:2px">${d}</div></div></div>`).join('');
  return { width: 772, height: 900, html: `<div style="${vars(p)};width:772px;padding:28px 32px 40px;background:var(--settle)"><div class="t-display" style="color:var(--on-bd)">Lock · press and hold</div>
    <div class="t-body" style="color:var(--on-bd-var);margin-top:4px">Front Door Lock, Hallway. The whole card is the hold target; a long press anywhere else opens edit mode.</div>${rows}</div>` };
}

// ------------------------------------------------------------------ registry
const tidyFavDisabled = () => Object.fromEntries(T().favourites.map((f) => [f.id, 'disabled']));
const fingerAt = (x, y) => `<div data-nocheck style="position:absolute;left:${x}px;top:${y}px;width:56px;height:56px;border-radius:28px;background:rgba(255,255,255,.35);box-shadow:0 0 0 2px rgba(0,0,0,.35);z-index:9"></div>`;

export const SCREENS = {
  '01-home-light': () => ({ html: homeScreen(T(), { theme: 'light' }) }),
  '02-home-dark': () => ({ html: homeScreen(T(), { theme: 'dark' }) }),
  '03-home-photo': () => ({ html: homeScreen(withPhotos(T(), PHOTOS), { theme: 'light', homePhoto: 'home-day.jpg' }) }),
  '03b-home-photo-dark': () => ({ html: homeScreen(withPhotos(T(), PHOTOS), { theme: 'dark', homePhoto: 'home-dusk.jpg' }) }),
  '04-home-grown': () => ({ html: homeScreen(G(), { theme: 'light' }) }),
  '05-all-rooms': () => ({ html: allRoomsScreen(withPhotos(T(), { living_room: 'living.jpg', kitchen: 'kitchen.jpg', garden: 'garden.jpg' }), { theme: 'light' }) }),
  '06-room-light': () => ({ html: roomScreen(T(), 'living_room', { theme: 'light' }) }),
  '07-room-dark-photo': () => ({ html: roomScreen(withPhotos(T(), { bedroom: 'bedroom-dark.jpg' }), 'bedroom', { theme: 'dark' }) }),
  '08-cards-small-light': () => ({ ...catalogSheet(T(), { size: 'small', title: 'Cards · small · light' }), fullPage: true }),
  '08-cards-small-dark': () => ({ ...catalogSheet(T(), { size: 'small', theme: 'dark', room: 'bedroom', title: 'Cards · small · dark' }), fullPage: true }),
  '08-cards-wide-1-light': () => ({ ...catalogSheet(T(), { size: 'wide', perRow: 4, types: ['Light', 'Switch', 'Climate', 'Cover', 'Media', 'Scene'], title: 'Cards · wide · light' }), fullPage: true }),
  '08-cards-wide-2-dark': () => ({ ...catalogSheet(T(), { size: 'wide', perRow: 4, theme: 'dark', room: 'office', types: ['Script', 'Sensor value', 'Door, window, motion', 'Lock', 'Camera still', 'Generic'], title: 'Cards · wide · dark' }), fullPage: true }),
  '08-cards-large-1-light': () => ({ ...catalogSheet(T(), { size: 'large', perRow: 4, types: ['Light', 'Switch', 'Climate', 'Cover'], title: 'Cards · large · light' }), fullPage: true }),
  '08-cards-large-2-dark': () => ({ ...catalogSheet(T(), { size: 'large', perRow: 4, theme: 'dark', room: 'kids_room', types: ['Media', 'Scene', 'Script', 'Sensor value'], title: 'Cards · large · dark' }), fullPage: true }),
  '08-cards-large-3-light': () => ({ ...catalogSheet(T(), { size: 'large', perRow: 4, room: 'kitchen', types: ['Door, window, motion', 'Lock', 'Camera still', 'Generic'], title: 'Cards · large · light' }), fullPage: true }),
  '09-light-sheet': () => { const h = T(); Object.assign(h.find('living_room', 'light.floor_lamp'), { status: 'on', level: 60, value: '60%' }); h.rooms[0].lightsOn = 2; return { html: sheetOver(roomScreen(h, 'living_room', { theme: 'light', roomLevel: 68 }), lightSheet()) }; },
  '10-sheet-climate': () => ({ html: sheetOver(roomScreen(T(), 'living_room', { theme: 'light' }), climateSheet()) }),
  '10-sheet-cover': () => ({ html: sheetOver(roomScreen(T(), 'office', { theme: 'light', roomLevel: 86 }), coverSheet()) }),
  '10-sheet-media': () => ({ html: sheetOver(roomScreen(T(), 'living_room', { theme: 'dark' }), mediaSheet()) }),
  '11-edit-home': () => ({ html: editHomeScreen(T(), { theme: 'light' }) }),
  '11b-edit-card': () => ({ html: sheetOver(editHomeScreen(T(), { theme: 'light' }), cardEditSheet()) }),
  '11c-edit-backdrop-accent': () => ({ html: sheetOver(editHomeScreen(T(), { theme: 'light' }), backdropSheet(T(), 'light')) }),
  '12-edit-room': () => ({ html: editRoomScreen(T(), 'living_room', { theme: 'light' }) }),
  '12b-edit-room-reset': () => ({ html: sheetOver(editRoomScreen(T(), 'living_room', { theme: 'light' }), resetSheet()) }),
  '13-add-card': () => ({ html: sheetOver(editRoomScreen(T(), 'living_room', { theme: 'light' }), addCardSheet(), { height: 808 }) }),
  '14-transition': () => ({ html: storyboard(withPhotos(T(), PHOTOS)), width: 1844, height: 1100, fullPage: true }),
  '15-states-offline': () => ({ html: homeScreen(T(), { theme: 'light', headerTop: 104, disabled: true, favStates: tidyFavDisabled(), overlay: notice('No network · as of 18:42', 'wifi-off', { top: 44 }) }) }),
  '15-states-reconnecting': () => ({ html: roomScreen(T(), 'living_room', { theme: 'dark', disabled: true, overlay: notice('Reconnecting to Home Assistant…', 'refresh-cw', { top: 92 }) }) }),
  '15-states-error': () => ({ html: roomScreen(T(), 'kitchen', { theme: 'light', override: { 'switch.coffee_machine': { state: 'error', value: 'Didn’t switch on' } } }) }),
  '15-states-error-sheet': () => ({ html: sheetOver(roomScreen(T(), 'kitchen', { theme: 'light', override: { 'switch.coffee_machine': { state: 'error', value: 'Didn’t switch on' } } }), errorSheet()) }),
  '15-states-unavailable': () => ({ html: roomScreen(G(), 'more', { theme: 'light', roomLevel: 86 }) }),
  '15-states-empty-room': () => ({ html: emptyRoomScreen() }),
  '15-states-first-start': () => ({ html: firstStartScreen() }),
  '16-home-font-200': () => ({ html: homeScreen(T(), { theme: 'light', fontScale: 2, headerTop: 56 }), fontScale: 2 }),
  '17-lock-hold': () => ({ html: roomScreen(T(), 'hallway', { theme: 'light', override: { 'lock.front_door_lock': { hold: 62, value: 'Keep holding' } }, overlay: fingerAt(292, 604) }) }),
  '17b-lock-hold-sequence': () => ({ ...lockSequence(T()), fullPage: true }),
};
