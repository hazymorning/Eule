// Screen definitions for direction E.
'use strict';
const fs = require('fs');
const C = require('./lib/color.js');
const U = require('./lib/ui.js');
const D = require('./lib/data.js');

const SEEDS = JSON.parse(fs.readFileSync('/tmp/zuhause/direction-e/photo-seeds.json'));
const photo = (f) => `file://${U.PHOTOS}/${f}`;
const { icon, cardHtml, roomCardHtml, weatherHtml, statusbar, navbar, page, COPY } = U;

// ---------- palettes ----------
const HOME_SLOT = (name) => (C.fnv1a(name.toLowerCase()) % 12) * 30 + 15;
const tidyHues = C.assignHues(D.tidyRooms.map((r) => r.name));
const grownHues = C.assignHues(D.grownRooms.map((r) => r.name));
function seedFor(room, hues, usePhoto) {
  if (usePhoto && room.photo) return { h: SEEDS[room.photo].h, cs: SEEDS[room.photo].cs };
  return { h: hues[room.name] != null ? hues[room.name] : HOME_SLOT(room.name), cs: C.GENERATED_CHROMA };
}
const homeSeed = (name, photoFile) => (photoFile ? { h: SEEDS[photoFile].h, cs: SEEDS[photoFile].cs } : { h: HOME_SLOT(name), cs: C.GENERATED_CHROMA });

function roomModel(r, hues, theme, usePhoto, accent = 'lamp') {
  const seed = seedFor(r, hues, usePhoto);
  const tv = U.themeVars({ room: seed, theme, accent });
  return { ...r, vars: tv.css, photoUrl: usePhoto && r.photo ? photo(r.photo) : null, tv };
}

// ---------- shared pieces ----------
function backdrop({ photoFile, sharp, home } = {}) {
  if (!photoFile) return '<div class="bd"></div>';
  const url = photo(photoFile);
  return `<div class="bd" style="overflow:hidden"><div class="bd-photo ${home ? 'home' : ''}" style="background-image:url('${url}')"></div><div class="bd-tone ${home ? 'home' : ''}"></div>${sharp ? `<div class="bd-sharpwrap"><div class="bd-sharp" style="background-image:url('${url}')"></div><div class="bd-sharp-tone"></div></div><div class="bd-topscrim"></div>` : ''}</div>`;
}

function statusLine(parts, lang) {
  if (!parts.length) return `<div class="status t-display"><div class="quiet">${lang === 'de' ? 'Alles ruhig' : 'All quiet'}</div></div>`;
  return `<div class="status t-display">${parts.map((p) => `<a>${p}${icon('chevron-right', 24)}</a>`).join('')}</div>`;
}

function favouritesGrid(cards, lang, opts = {}) {
  return `<div class="grid ${opts.one ? 'one' : ''}">${cards.map((c) => cardHtml(c.card, { lang, room: c.room, ui: c.ui, size: opts.one ? 'wide' : c.card.size })).join('')}</div>`;
}

function homeScreen({ theme = 'light', lang = 'en', inst = 'tidy', homePhoto = null, roomPhotos = false, fs: fscale = 1, notice = null, ui = {}, extra = '', firstStart = false, tall = false, bare = false, greetingHtml = null, offline = false }) {
  const rooms = inst === 'tidy' ? D.tidyRooms : D.grownRooms;
  const hues = inst === 'tidy' ? tidyHues : grownHues;
  const homeName = inst === 'tidy' ? 'Maple House' : 'Haus Berger';
  const seed = homeSeed(homeName, homePhoto);
  const tv = U.themeVars({ room: seed, theme });
  const L = COPY[lang];
  const byKey = Object.fromEntries(rooms.map((r) => [r.key, r]));
  const find = (rk, id) => byKey[rk].groups.flatMap((g) => g.cards).find((c) => c.id === id);
  let favs, parts, weather;
  if (inst === 'tidy') {
    favs = [
      { card: find('living_room', 'light.living_room_ceiling'), room: 'Living Room' },
      { card: find('living_room', 'light.floor_lamp'), room: 'Living Room' },
      { card: find('dining_room', 'scene.dinner'), room: 'Dining Room' },
      { card: find('hallway', 'lock.front_door_lock'), room: 'Hallway' },
    ];
    parts = ['4 lights on', 'Patio door open'];
    weather = D.weatherTidy;
  } else {
    favs = [
      { card: find('wohnzimmer', 'light.wohnzimmer_lichter'), room: 'Wohnzimmer' },
      { card: find('kuche', 'light.kuche_spots'), room: 'Küche' },
      { card: D.card(D.G, 'scene.alles_aus', 'scene', { name: 'Alles aus', icon: 'palette' }), room: null },
      { card: D.card(D.G, 'script.gute_nacht', 'scene', { name: 'Gute Nacht', icon: 'moon' }), room: null },
    ];
    parts = ['8 Lichter an', 'Terrassentür und 1 Fenster offen'];
    weather = D.weatherGrown;
  }
  favs = favs.map((f) => ({ ...f, ui: ui[f.card.id] }));
  const rms = rooms.map((r) => roomModel(r, hues, theme, roomPhotos));
  const one = fscale >= 1.5;
  const greeting = lang === 'de' ? 'Guten Abend' : 'Good evening';
  const inner = `<div class="scroll">
    <div class="greeting t-body">${greetingHtml || greeting}</div>
    ${statusLine(parts, lang)}
    ${firstStart ? `<div class="t-body" style="color:var(--ink);margin-top:8px;display:flex;gap:10px;align-items:center;min-height:48px;padding:0 14px;border-radius:16px;background:var(--panel)">${icon('hand', 22, 'essential')}<span style="flex:1">${lang === 'de' ? 'Lang drücken, um etwas zu ändern.' : 'Press and hold anywhere to change things.'}</span>${icon('x', 20, 'essential')}</div>` : ''}
    <div class="label-row" style="margin-top:12px"><span class="t-label">${L.favourites}</span></div>
    ${favouritesGrid(favs, lang, { one })}
    ${weatherHtml(weather, lang, { noDays: one })}
    <div class="label-row" style="margin-top:12px;min-height:48px"><span class="t-label">${L.rooms}</span><span class="link t-label">${L.allRooms}${icon('chevron-right', 20)}</span></div>
    <div class="roomrow">${rms.slice(0, 3).map((r) => roomCardHtml(r, { lang, width: one ? 340 : undefined })).join('')}</div>
  </div>`;
  if (bare) return `<div style="${tv.css};position:absolute;inset:0;color:var(--ink)">${inner}</div>`;
  const body = `<div class="phone ${tall ? 'tall' : ''} ${offline ? 'offline' : ''}" style="${tv.css}">${backdrop({ photoFile: homePhoto, home: true })}${statusbar('18:40', false)}${inner}${notice || ''}${extra}${navbar()}</div>`;
  return page(body, { fs: fscale });
}


// ---------- room ----------
function roomLightBar(r, lang, opts = {}) {
  const L = COPY[lang];
  const on = r.lightsOn > 0;
  const fill = on && r.brightness ? `<div class="fill" style="width:${r.brightness}%"></div>` : '';
  const line = on ? `${L.ofOn(r.lightsOn, r.lightsTotal)}${r.brightness ? ' · ' + U.pctTxt(r.brightness, lang) : ''}` : L.lightsOff;
  return `<div class="roomlightbar ${on ? 'lit' : ''} ${opts.cls || ''}">${fill}${icon('lamp-ceiling', 28, 'main essential')}<div><div class="t-name">${L.lights}</div><div class="t-state">${line}</div></div></div>`;
}

function groupsHtml(r, lang, opts = {}) {
  return r.groups.map((g) => `${g.title ? `<div class="group-title t-label">${g.title}</div>` : '<div style="height:20px"></div>'}<div class="grid">${g.cards.map((c) => (opts.cardFn ? opts.cardFn(c) : cardHtml(c, { lang, ui: (opts.ui || {})[c.id] }))).join('')}</div>`).join('');
}

function roomScreen({ inst = 'tidy', key = 'living_room', theme = 'light', lang = 'en', usePhoto = false, overlay = '', ui = {}, header = null, cardFn = null, extraCss = '', tall = false, mutate = null, after = '', time = '18:40', fs: fscale = 1, notice = '', bare = false, hideTitle = false }) {
  const rooms = inst === 'tidy' ? D.tidyRooms : D.grownRooms;
  const hues = inst === 'tidy' ? tidyHues : grownHues;
  let r = rooms.find((x) => x.key === key);
  if (mutate) r = mutate(JSON.parse(JSON.stringify(r)));
  const m = roomModel(r, hues, theme, usePhoto);
  const L = COPY[lang];
  const sharp = usePhoto && r.photo;
  const meta = [r.temp != null ? U.deg(r.temp, lang) : null, r.humidity != null ? U.pctTxt(r.humidity, lang) : null].filter(Boolean).join(' · ');
  const head = header || `<div class="topbar"><div class="iconbtn solid">${icon('arrow-left', 24, 'essential')}</div></div>
    <div style="height:${sharp ? 150 : 8}px"></div>
    <div class="t-headline" style="${hideTitle ? 'visibility:hidden' : ''}">${r.name}</div>${meta ? `<div class="t-body num" style="color:var(--ink2);margin-top:4px">${meta}</div>` : ''}
    ${r.lightsTotal ? roomLightBar(r, lang, { cls: hideTitle ? 'hidebar' : '' }) : ''}`;
  const scroll = `<div class="scroll" style="padding-top:36px" ${overlay ? 'data-nocheck' : ''}>${head}${groupsHtml(r, lang, { ui, cardFn })}${after}<div style="height:40px"></div></div>`;
  if (bare) return `<div style="${m.tv.css};position:absolute;inset:0;color:var(--ink)">${scroll}</div>`;
  const body = `<div class="phone ${tall ? 'tall' : ''}" style="${m.tv.css}">${backdrop({ photoFile: sharp ? r.photo : null, sharp })}${statusbar(time, sharp)}
  ${scroll}${notice}${overlay}${navbar()}</div>`;
  return page(body, { css: extraCss, fs: fscale });
}

// ---------- sheets ----------
function sheet(inner, { height = null } = {}) {
  return `<div class="sheet-scrim"></div><div class="sheet" style="${height ? `min-height:${height}px` : ''}"><div class="grab"><span></span></div>${inner}</div>`;
}
function sheetHead(iconName, title, sub, right = '') {
  return `<div class="head"><div style="display:flex;gap:14px;align-items:center">${icon(iconName, 28, 'essential')}<div><div class="t-title">${title}</div><div class="t-state sub">${sub}</div></div></div>${right}</div>`;
}
const kelvinHex = { 2200: '#ffb46b', 2700: '#ffc58f', 3500: '#ffd9b5', 4500: '#ffe9d6', 6500: '#f4f6ff' };
function lightSheet(lang = 'en') {
  const whites = [[2200, 'Candle'], [2700, 'Warm'], [3500, 'Soft'], [4500, 'Neutral'], [6500, 'Daylight']];
  const colours = [['#ff8f80', 'Red'], ['#ffd36b', 'Yellow'], ['#93dc93', 'Green'], ['#86cdf2', 'Blue'], ['#c4a3f3', 'Violet']];
  const inner = `${sheetHead('lamp-floor', 'Floor Lamp', 'Living Room')}
    <div class="slab lit"><div class="fill" style="width:60%"></div>${icon('sun-medium', 28, 'main essential')}<div class="t-name">Brightness</div><div class="pc t-headline num">60%</div></div>
    <h3>White</h3>
    <div class="swatches">${whites.map(([k, n]) => `<div class="swatch ${k === 2700 ? 'sel' : ''}"><div class="dot" style="background:${kelvinHex[k]}"></div><div class="lab t-small">${n}</div></div>`).join('')}</div>
    <h3>Colour</h3>
    <div class="swatches">${colours.map(([c, n]) => `<div class="swatch"><div class="dot" style="background:${c}"></div><div class="lab t-small">${n}</div></div>`).join('')}</div>`;
  return sheet(inner);
}
function climateSheet() {
  const inner = `${sheetHead('flame', 'Thermostat', 'Living Room')}
    <div style="display:flex;align-items:center;justify-content:space-between;margin-top:8px">
      <div class="btn big round">${icon('minus', 28, 'essential')}</div>
      <div style="text-align:center"><div class="num" style="font-size:64px;line-height:68px;font-weight:500;letter-spacing:-0.02em">21.0°</div><div class="t-body" style="color:var(--ink2)">Now 20.6° · Heating</div></div>
      <div class="btn big round">${icon('plus', 28, 'essential')}</div>
    </div>
    <h3>Mode</h3>
    <div class="seg"><div class="sel">${icon('flame', 20)}Heat</div><div>Auto</div><div>Off</div></div>`;
  return sheet(inner);
}
function coverSheet() {
  const inner = `${sheetHead('blinds', 'Blind', 'Office')}
    <div style="display:flex;gap:20px;align-items:stretch">
      <div class="slab lit" style="width:150px;height:220px;flex:none;padding:0;border-radius:24px;align-items:flex-end"><div class="band" style="position:absolute;left:0;right:0;top:0;height:40%;background:var(--blind)"></div><div style="position:absolute;left:0;right:0;top:40%;height:3px;background:var(--litInk);opacity:.35"></div><div class="t-headline num" style="padding:0 0 16px 18px">60%</div></div>
      <div style="display:flex;flex-direction:column;gap:12px;flex:1;justify-content:center">
        <div class="btn big" style="justify-content:flex-start">${icon('arrow-up', 24, 'essential')}Open</div>
        <div class="btn big" style="justify-content:flex-start">${icon('square', 22, 'essential')}Stop</div>
        <div class="btn big" style="justify-content:flex-start">${icon('arrow-down', 24, 'essential')}Close</div>
      </div>
    </div>`;
  return sheet(inner);
}
function mediaSheet() {
  const art = D.IMG('tidy', 'media_player.living_room_speaker.jpg');
  const inner = `${sheetHead('speaker', 'Speaker', 'Living Room')}
    <div style="display:flex;gap:18px;align-items:center"><div style="width:120px;height:120px;border-radius:18px;background:url('${art}') center/cover;flex:none"></div><div><div class="t-title">Weightless</div><div class="t-body" style="color:var(--ink2)">Marconi Union</div></div></div>
    <div style="display:flex;justify-content:center;align-items:center;gap:28px;margin-top:24px">
      <div class="btn round" style="width:56px;min-height:56px">${icon('skip-back', 26, 'essential')}</div>
      <div class="btn main big round" style="width:80px;min-height:80px">${icon('pause', 32, 'essential')}</div>
      <div class="btn round" style="width:56px;min-height:56px">${icon('skip-forward', 26, 'essential')}</div>
    </div>
    <h3>Volume</h3>
    <div class="slab lit" style="min-height:72px"><div class="fill" style="width:25%"></div>${icon('volume-1', 26, 'main essential')}<div class="pc t-title num">25%</div></div>`;
  return sheet(inner);
}

// ---------- all rooms ----------
function allRoomsScreen({ theme = 'light', lang = 'en' } = {}) {
  const seed = homeSeed('Maple House');
  const tv = U.themeVars({ room: seed, theme });
  const levels = [['Ground Floor', ['living_room', 'kitchen', 'dining_room', 'hallway']], ['First Floor', ['bedroom', 'kids_room', 'bathroom', 'office']], ['Other rooms', ['garden', 'more']]];
  const L = COPY[lang];
  const tile = (r) => {
    const m = roomModel(r, tidyHues, theme, false);
    const lights = r.lightsTotal === 0 ? '' : r.lightsOn ? L.lightsOn(r.lightsOn) : r.lightsTotal === 1 ? L.lightOff : L.lightsOff;
    return `<div class="roomcard" style="${m.vars};width:auto;min-height:168px;padding:16px 14px 14px 16px;border-radius:24px;justify-content:space-between">
      <div><div class="t-name" style="font-size:19px;line-height:24px">${r.name}</div><div class="t-state num" style="color:var(--ink2);margin-top:2px">${r.temp != null ? U.deg(r.temp, lang) : ''}</div></div>
      <div class="bottom" style="align-items:flex-end"><div class="t-state" style="color:var(--ink2)">${lights}</div>${r.lightsTotal ? `<div class="roomlight ${r.lightsOn ? 'lit' : ''}">${icon('lamp-ceiling', 26, 'essential')}</div>` : ''}</div></div>`;
  };
  const body = `<div class="phone" style="${tv.css}"><div class="bd"></div>${statusbar()}
    <div class="scroll" style="padding-top:36px"><div class="topbar"><div class="iconbtn solid">${icon('arrow-left', 24, 'essential')}</div></div>
    <div class="t-headline" style="margin-top:8px">${L.allRooms}</div>
    ${levels.map(([lv, keys]) => `<div class="group-title t-label">${lv}</div><div class="grid">${keys.map((k) => tile(D.tidyRooms.find((r) => r.key === k))).join('')}</div>`).join('')}
    </div>${navbar()}</div>`;
  return page(body);
}

// ---------- registry ----------
const S = [];
const add = (name, html, o = {}) => S.push({ name, html, ...o });

add('01-home-light', () => homeScreen({ theme: 'light' }));
add('02-home-dark', () => homeScreen({ theme: 'dark' }));
add('03-home-photo', () => homeScreen({ theme: 'light', homePhoto: 'home-house.jpg', roomPhotos: true }));
add('04-home-grown', () => homeScreen({ theme: 'light', lang: 'de', inst: 'grown' }));
const CAT = require('./catalog.js');
add('08-cards-states-light', () => CAT.statesSheet('light'), { width: 1800, height: 900, fullPage: true });
add('08-cards-states-dark', () => CAT.statesSheet('dark'), { width: 1800, height: 900, fullPage: true });
add('08-cards-sizes-1-light', () => CAT.sizesSheet('light', 1), { width: 1180, height: 900, fullPage: true });
add('08-cards-sizes-2-light', () => CAT.sizesSheet('light', 2), { width: 1180, height: 900, fullPage: true });
add('08-cards-sizes-1-dark', () => CAT.sizesSheet('dark', 1), { width: 1180, height: 900, fullPage: true });
add('08-cards-sizes-2-dark', () => CAT.sizesSheet('dark', 2), { width: 1180, height: 900, fullPage: true });
add('05-all-rooms', () => allRoomsScreen({ theme: 'light' }));
add('06-room-light', () => roomScreen({ key: 'living_room', theme: 'light' }));
add('06-room-light-full', () => roomScreen({ key: 'living_room', theme: 'light', tall: true }), { fullPage: true });
add('07-room-dark-photo', () => roomScreen({ key: 'living_room', theme: 'dark', usePhoto: true }));
add('09-light-sheet', () => roomScreen({ key: 'living_room', theme: 'light', mutate: (r) => { const c = r.groups[0].cards[1]; c.on = true; c.brightness = 60; r.lightsOn = 2; r.brightness = 68; return r; }, overlay: lightSheet() }));
add('10-sheets-climate', () => roomScreen({ key: 'living_room', theme: 'light', overlay: climateSheet() }));
add('10-sheets-cover', () => roomScreen({ key: 'office', theme: 'light', overlay: coverSheet() }));
add('10-sheets-media', () => roomScreen({ key: 'living_room', theme: 'dark', overlay: mediaSheet() }));


module.exports = { list: () => S, roomScreen, sheet, sheetHead, groupsHtml, roomLightBar, homeScreen, roomModel, backdrop, tidyHues, grownHues, homeSeed, SEEDS, photo };

// ======================= edit mode, add card, states, transition, lock =======================

function ctl(iconName, pos, extra = '') {
  return `<div class="ctl" style="${pos}"><i style="${extra}">${icon(iconName, 18, 'essential')}</i></div>`;
}
// wrap a card with edit controls
function editCard(c, { lang = 'en', room = null, pinned = null, hidden = false, lifted = false, slot = false, size = null, resizing = false, ui } = {}) {
  const sz = size || c.size || 'small';
  const span = sz === 'small' ? 1 : 2;
  if (slot) return `<div class="slot" style="grid-column:span ${span}"></div>`;
  const inner = cardHtml(c, { lang, room, size: sz, noHandle: true, ui });
  const inside = (ic, pos, on) => `<div class="ctl" style="${pos}"><i style="background:${on ? 'var(--action)' : 'color-mix(in oklab,currentColor 10%,transparent)'};${on ? 'color:var(--onAction)' : 'color:inherit'};box-shadow:none">${icon(ic, 18, 'essential')}</i></div>`;
  const lit = c.on && !hidden;
  const tone = lit ? 'color:var(--litInk)' : 'color:var(--ink)';
  const ctls = [
    `<div class="ctl" style="left:-20px;top:-20px">${'<i>' + icon(hidden ? 'eye' : 'eye-off', 18, 'essential') + '</i>'}</div>`,
    `<div style="position:absolute;inset:0;${tone};pointer-events:none">${pinned != null ? inside('pin', 'right:2px;top:2px', pinned) : ''}${inside('move-diagonal-2', 'right:2px;bottom:2px', resizing)}</div>`,
  ].join('');
  return `<div class="editwrap ${lifted ? 'lifted' : ''}" style="grid-column:span ${span};border-radius:20px;transform:${lifted ? 'translate(-8px,16px) scale(1)' : 'scale(.94)'}">${hidden ? `<div class="ghost">${inner}</div><div class="hiddenmark"></div>` : inner}${ctls}</div>`;
}

function editHeader(title, lang = 'en', sub = null) {
  return `<div style="display:flex;align-items:center;justify-content:space-between;min-height:64px;margin-top:4px"><div class="t-title">${title}</div><div class="btn main">${lang === 'de' ? 'Fertig' : 'Done'}</div></div>${sub ? `<div class="t-state" style="color:var(--ink2);margin-top:2px">${sub}</div>` : ''}`;
}
function editBar(items) {
  return `<div class="editbar">${items.map(([ic, lab]) => `<div class="it">${icon(ic, 24, 'essential')}<div class="t-small">${lab}</div></div>`).join('')}</div>`;
}

function editHomeScreen({ overlay = '' } = {}) {
  const seed = homeSeed('Maple House');
  const tv = U.themeVars({ room: seed, theme: 'light' });
  const lr = D.tidyRooms[0];
  const f = (id) => D.tidyRooms.flatMap((r) => r.groups.flatMap((g) => g.cards)).find((c) => c.id === id);
  const rms = D.tidyRooms.map((r) => roomModel(r, tidyHues, 'light', false));
  const rc = (r) => `<div class="editwrap" style="flex:none;transform:scale(.96);transform-origin:left center">${roomCardHtml(r)}${ctl('eye-off', 'left:-12px;top:-12px')}<div class="ctl" style="right:6px;top:6px"><i>${icon('image', 18, 'essential')}</i></div></div>`;
  const body = `<div class="phone" style="${tv.css}"><div class="bd"></div>${statusbar()}
  <div class="scroll" ${overlay ? 'data-nocheck' : ''}>
    ${editHeader('Edit Home', 'en', 'Drag to move. Tap a card to change it.')}
    <div class="label-row" style="margin-top:12px"><span class="t-label">Favourites</span></div>
    <div class="grid" style="gap:${U.TOK.gap}px">
      ${editCard(f('light.living_room_ceiling'), { room: 'Living Room', pinned: true })}
      <div style="position:relative"><div class="slot"></div><div style="position:absolute;inset:0">${editCard(f('light.floor_lamp'), { room: 'Living Room', pinned: false, lifted: true })}</div></div>
      ${editCard(f('scene.dinner'), { room: 'Dining Room', pinned: false })}
      ${editCard(f('lock.front_door_lock'), { room: 'Hallway', pinned: false })}
    </div>
    <div class="editwrap" style="margin-top:16px">${weatherHtml(D.weatherTidy, 'en', { style: 'margin-top:0' })}${ctl('eye-off', 'left:-14px;top:-14px')}</div>
    <div class="label-row" style="margin-top:12px;min-height:48px"><span class="t-label">Rooms</span><span class="link t-label">${icon('plus', 20)}New room</span></div>
    <div class="roomrow">${rms.slice(0, 2).map(rc).join('')}</div>
  </div>
  ${editBar([['plus', 'Add card'], ['image', 'Backdrop'], ['rotate-ccw', 'Reset'], ['settings', 'Settings']])}
  ${overlay}${navbar()}</div>`;
  return page(body);
}

function backdropAccentSheet() {
  const acc = Object.entries(C.ACCENTS);
  const sw = acc.map(([k, a]) => `<div class="swatch ${k === 'lamp' ? 'sel' : ''}"><div class="dot" style="background:${C.accentPalette({ accent: k, theme: 'light' }).swatch}"></div><div class="lab t-small">${a.en}</div></div>`).join('');
  const home = U.themeVars({ room: homeSeed('Maple House'), theme: 'light' }).v;
  const tile = (inner, label, sel) => `<div style="display:flex;flex-direction:column;gap:8px;align-items:center;width:104px"><div style="width:104px;height:136px;border-radius:20px;overflow:hidden;${sel ? 'box-shadow:0 0 0 3px var(--sheet),0 0 0 6px var(--mark)' : 'box-shadow:inset 0 0 0 1px var(--line)'}">${inner}</div><div class="t-small" style="${sel ? 'font-weight:600' : 'color:var(--ink2)'}">${label}</div></div>`;
  const inner = `${sheetHead('image', 'Backdrop and accent', 'Home')}
    <div style="display:flex;gap:16px">${tile(`<div style="width:100%;height:100%;background:linear-gradient(180deg,${home.wallTop},${home.wallBottom})"></div>`, 'Automatic', true)}${tile(`<div style="width:100%;height:100%;background:var(--field);display:flex;align-items:center;justify-content:center">${icon('image-plus', 32, 'essential')}</div>`, 'Choose image', false)}</div>
    <h3>Accent colour</h3>
    <div class="swatches">${sw}</div>
    <div class="t-state" style="color:var(--ink2);margin-top:14px">Used for what is on and for the main button.</div>`;
  return sheet(inner);
}
function resetSheet() {
  const inner = `${sheetHead('rotate-ccw', 'Reset to automatic', 'Home Assistant stays as it is')}
    <div style="display:flex;flex-direction:column;gap:12px">
      <div class="field" style="justify-content:space-between;min-height:72px"><div><div class="t-name">Home</div><div class="t-state" style="color:var(--ink2)">2 changes: favourites order, one pin</div></div><div class="btn">Reset</div></div>
      <div class="field" style="justify-content:space-between;min-height:72px"><div><div class="t-name">Everything</div><div class="t-state" style="color:var(--ink2)">9 changes in Home and 3 rooms</div></div><div class="btn">Reset</div></div>
    </div>
    <div class="t-state" style="color:var(--ink2);margin-top:14px">You can undo a reset right after it.</div>`;
  return sheet(inner);
}

function editRoomScreen({ overlay = '' } = {}) {
  const r = D.tidyRooms[0];
  const header = `<div class="topbar"><div class="iconbtn solid">${icon('arrow-left', 24, 'essential')}</div><div class="btn main">Done</div></div>
    <div class="field" style="margin-top:8px;background:var(--panel);min-height:64px;justify-content:space-between"><span class="t-headline" style="font-size:30px;line-height:36px">Living Room</span>${icon('pencil', 22, 'essential')}</div>
    ${roomLightBar(r, 'en')}`;
  const groupHead = (t) => `<div class="group-title t-label" style="justify-content:space-between;align-items:center;padding-bottom:4px"><span style="display:flex;gap:8px;align-items:center">${t}${icon('pencil', 18)}</span><span class="iconbtn" style="width:48px;height:48px">${icon('grip-vertical', 22, 'essential')}</span></div>`;
  const g = r.groups;
  const body = `
    ${groupHead('Lights')}<div class="grid">${editCard(g[0].cards[0], { size: 'wide', resizing: true })}${editCard(g[0].cards[1])}${editCard(g[0].cards[2], { hidden: true })}</div>
    ${groupHead('Scenes')}<div class="grid">${editCard(g[1].cards[0])}${editCard(g[1].cards[1])}</div>
    ${groupHead('Heating and blinds')}<div class="grid">${editCard(g[2].cards[0], { resizeTo: 'wide' })}${editCard(g[2].cards[1])}</div>`;
  const ex = `.scroll .grid{row-gap:20px;column-gap:20px}`;
  return roomScreen({ key: 'living_room', theme: 'light', header: header + '', cardFn: null, notice: editBar([['plus', 'Add card'], ['rows-3', 'New group'], ['image', 'Backdrop'], ['rotate-ccw', 'Reset room']]), overlay, extraCss: ex, mutate: (x) => { x.groups = []; return x; }, after: body });
}

function cardEditSheet() {
  const icons = ['lamp-floor', 'lamp', 'lamp-desk', 'lamp-ceiling', 'lightbulb', 'lamp-wall-up'];
  const inner = `<div class="field" style="justify-content:space-between;min-height:64px"><span class="t-title">Floor Lamp</span>${icon('pencil', 22, 'essential')}</div>
    <h3>Size</h3><div class="seg"><div class="sel">Small</div><div>Wide</div><div>Large</div></div>
    <h3>Icon</h3><div style="display:flex;justify-content:space-between">${icons.map((n, i) => `<div style="width:52px;height:52px;border-radius:26px;display:flex;align-items:center;justify-content:center;background:var(--field);${i === 0 ? 'box-shadow:0 0 0 3px var(--sheet),0 0 0 6px var(--mark)' : ''}">${icon(n, 26, 'essential')}</div>`).join('')}</div>
    <div style="display:flex;align-items:center;justify-content:space-between;min-height:64px;margin-top:14px"><div><div class="t-name">Pin to favourites</div><div class="t-state" style="color:var(--ink2)">Stays on Home ahead of the others</div></div><div style="width:56px;height:34px;border-radius:17px;background:var(--action);position:relative;flex:none"><div style="position:absolute;right:4px;top:4px;width:26px;height:26px;border-radius:13px;background:var(--onAction)"></div></div></div>
    <div style="display:flex;align-items:center;justify-content:space-between;min-height:56px"><div class="t-name">Room</div><div class="t-body" style="display:flex;align-items:center;gap:4px;color:var(--ink2)">Living Room${icon('chevron-right', 20)}</div></div>
    <div style="display:flex;gap:12px;margin-top:12px"><div class="btn" style="flex:1">${icon('eye-off', 20, 'essential')}Hide</div><div class="btn" style="flex:1">${icon('rotate-ccw', 20, 'essential')}Reset card</div></div>`;
  return sheet(inner);
}
function roomBackdropSheet() {
  const m = roomModel(D.tidyRooms[0], tidyHues, 'light', false).tv.v;
  const tile = (inner, label, sel) => `<div style="display:flex;flex-direction:column;gap:8px;align-items:center;width:104px"><div style="width:104px;height:136px;border-radius:20px;overflow:hidden;${sel ? 'box-shadow:0 0 0 3px var(--sheet),0 0 0 6px var(--mark)' : 'box-shadow:inset 0 0 0 1px var(--line)'}">${inner}</div><div class="t-small" style="text-align:center;${sel ? 'font-weight:600' : 'color:var(--ink2)'}">${label}</div></div>`;
  const inner = `${sheetHead('image', 'Backdrop', 'Living Room')}
    <div style="display:flex;justify-content:space-between">
      ${tile(`<div style="width:100%;height:100%;background:linear-gradient(160deg,${m.cardTop},${m.cardBottom})"></div>`, 'Automatic', true)}
      ${tile(`<div style="width:100%;height:100%;background:url('${D.IMG('tidy', 'area-living_room-original.jpg')}') center/cover"></div>`, 'From Home Assistant', false)}
      ${tile(`<div style="width:100%;height:100%;background:var(--field);display:flex;align-items:center;justify-content:center">${icon('image-plus', 32, 'essential')}</div>`, 'Choose image', false)}
    </div>
    <div class="field" style="justify-content:space-between;min-height:72px;margin-top:24px"><div><div class="t-name">Reset Living Room</div><div class="t-state" style="color:var(--ink2)">3 changes: one hidden, one resized, a name</div></div><div class="btn">Reset</div></div>`;
  return sheet(inner);
}

function addCardScreen() {
  const rows = [
    ['coffee', 'Coffee Machine', 'Kitchen · Off', false],
    ['zap', 'Coffee Machine Power', 'Kitchen · 0.4 W', false],
    ['gauge', 'Coffee Machine Energy', 'Kitchen · 41.7 kWh', false],
    ['circle-dot', 'Coffee Machine LED indicator', 'Not shown automatically · Power', true],
    ['refresh-cw', 'Coffee Machine Firmware', 'Not shown automatically · Up to date', true],
  ];
  const list = rows.map(([ic, n, sub]) => `<div style="display:flex;align-items:center;gap:14px;min-height:72px;border-bottom:1px solid var(--line)"><div style="width:48px;height:48px;border-radius:24px;background:var(--field);display:flex;align-items:center;justify-content:center;flex:none">${icon(ic, 24, 'essential')}</div><div style="flex:1;min-width:0"><div class="t-name">${n}</div><div class="t-state" style="color:var(--ink2)">${sub}</div></div><div class="btn" style="padding:0 16px">${icon('plus', 20, 'essential')}Add</div></div>`).join('');
  const inner = `<div class="head" style="align-items:center"><div><div class="t-title">Add card</div><div class="t-state sub">To Living Room</div></div><div class="iconbtn" style="background:var(--field)">${icon('x', 24, 'essential')}</div></div>
    <div class="field" style="border-radius:999px;min-height:56px">${icon('search', 22, 'essential')}<span style="flex:1">coffee</span>${icon('x', 20)}</div>
    <div class="t-state" style="color:var(--ink2);margin:14px 0 4px">5 of 175 controls</div>${list}`;
  const ov = `<div class="sheet-scrim"></div><div class="sheet" style="top:56px"><div class="grab"><span></span></div>${inner}</div>`;
  return roomScreen({ key: 'living_room', theme: 'light', overlay: ov });
}

// ---------- states ----------
function notice(iconName, text, opts = {}) {
  return `<div class="notice">${opts.ring ? `<span style="color:var(--wallTop)">${U.ring(0.3)}</span>` : icon(iconName, 22, 'essential')}<span style="flex:1">${text}</span>${opts.action ? `<span class="t-name" style="min-height:48px;display:flex;align-items:center;padding-left:8px">${opts.action}</span>` : ''}</div>`;
}
function offlineHome() {
  const ui = { 'light.living_room_ceiling': 'disabled', 'light.floor_lamp': 'disabled', 'scene.dinner': 'disabled', 'lock.front_door_lock': 'disabled' };
  return homeScreen({ theme: 'light', ui, offline: true, greetingHtml: `<span style="display:flex;align-items:center;gap:8px;color:var(--ink)">${icon('wifi-off', 20, 'essential')}No network · as of 18:32</span>` });
}
function emptyRoom() {
  return roomScreen({ key: 'dining_room', theme: 'light', mutate: (r) => { r.name = 'Sunroom'; r.temp = null; r.lightsTotal = 0; r.lightsOn = 0; r.groups = []; return r; },
    after: `<div style="margin-top:96px;display:flex;flex-direction:column;align-items:center;gap:12px;text-align:center">${icon('layout-grid', 40, 'essential')}<div class="t-title">No cards yet</div><div class="t-body" style="color:var(--ink2);max-width:280px">Add the lights and devices that belong in this room.</div><div class="btn main big" style="margin-top:12px">${icon('plus', 22, 'essential')}Add card</div></div>` });
}

// ---------- transition storyboard ----------
function spring(t, k = 200, zeta = 0.9) {
  const w = Math.sqrt(k), wd = w * Math.sqrt(1 - zeta * zeta);
  return 1 - Math.exp(-zeta * w * t) * (Math.cos(wd * t) + ((zeta * w) / wd) * Math.sin(wd * t));
}
function transitionStoryboard() {
  const homeV = U.themeVars({ room: homeSeed('Maple House'), theme: 'light' }).v;
  const lr = roomModel(D.tidyRooms[0], tidyHues, 'light', false);
  const roomV = lr.tv.v;
  const mixVars = (p) => Object.keys(homeV).map((k) => `--${k}:${/^#/.test(homeV[k]) && /^#/.test(roomV[k]) ? C.mix(homeV[k], roomV[k], p) : p < 0.5 ? homeV[k] : roomV[k]}`).join(';');
  const lerp = (a, b, p) => a + (b - a) * p;
  const card0 = { x: 20, y: 629, w: 300, h: 236, r: 28 };
  const full = { x: 0, y: 0, w: 412, h: 915, r: 0 };
  const name0 = { x: 42, y: 790, s: 24 }, name1 = { x: 20, y: 101, s: 34 };
  const sw0 = { x: 238, y: 781, w: 64, h: 64, r: 32 }, sw1 = { x: 20, y: 186, w: 372, h: 80, r: 20 };
  const frames = [0, 0.1, 0.2, 0.42].map((t) => ({ t, p: t === 0 ? 0 : t >= 0.42 ? 1 : spring(t) }));
  const homeBare = homeScreen({ theme: 'light', bare: true });
  const roomBare = roomScreen({ key: 'living_room', theme: 'light', bare: true, hideTitle: true });
  const homeFull = homeScreen({ theme: 'light' }).split('<body')[1].replace(/^[^>]*>/, '').replace(/<\/body>[\s\S]*$/, '');
  const roomFull = roomScreen({ key: 'living_room', theme: 'light' }).split('<body')[1].replace(/^[^>]*>/, '').replace(/<\/body>[\s\S]*$/, '');
  const frameHtml = ({ p }) => {
    if (p === 0) return `<div style="position:relative">${homeFull}<div data-touch style="position:absolute;left:142px;top:690px;width:56px;height:56px;border-radius:28px;background:rgba(40,30,20,.16);box-shadow:0 0 0 2px rgba(255,255,255,.95);z-index:40"></div></div>`;
    if (p === 1) return roomFull;
    const r = { x: lerp(card0.x, full.x, p), y: lerp(card0.y, full.y, p), w: lerp(card0.w, full.w, p), h: lerp(card0.h, full.h, p), rad: lerp(card0.r, 0, p) };
    const n = { x: lerp(name0.x, name1.x, p), y: lerp(name0.y, name1.y, p), s: lerp(name0.s, name1.s, p) };
    const sw = { x: lerp(sw0.x, sw1.x, p), y: lerp(sw0.y, sw1.y, p), w: lerp(sw0.w, sw1.w, p), h: lerp(sw0.h, sw1.h, p), rad: lerp(32, 20, p) };
    const content = Math.pow(Math.max(0, Math.min(1, (p - 0.75) / 0.25)), 2);
    const fade = Math.max(0, 1 - p * 1.8);
    const labels = Math.max(0, (p - 0.5) / 0.5);
    return `<div class="phone" style="${mixVars(p)}">
      <div class="bd"></div>
      <div style="position:absolute;inset:0;opacity:${fade.toFixed(3)};transform:scale(${(1 - 0.04 * p).toFixed(4)});transform-origin:170px 747px" data-nocheck>${homeBare}</div>
      <div style="position:absolute;left:${r.x}px;top:${r.y}px;width:${r.w}px;height:${r.h}px;border-radius:${r.rad}px;background:linear-gradient(160deg,${C.mix(roomV.cardTop, roomV.wallTop, p)},${C.mix(roomV.cardBottom, roomV.wallBottom, p)})"></div>
      <div style="position:absolute;inset:0;opacity:${content.toFixed(3)};transform:translateY(${(24 * (1 - content)).toFixed(1)}px)" data-nocheck>${roomBare}</div>
      <div class="roomlightbar lit" style="position:absolute;left:${sw.x}px;top:${sw.y}px;width:${sw.w}px;height:${sw.h}px;min-height:0;margin:0;border-radius:${sw.rad}px;padding:0 ${lerp(18, 20, p)}px;${labels === 0 ? 'justify-content:center' : ''}"><div class="fill" style="width:75%;opacity:${labels.toFixed(3)}"></div>${icon('lamp-ceiling', 28, 'main essential')}<div style="opacity:${labels.toFixed(3)};white-space:nowrap;${labels === 0 ? 'display:none' : ''}"><div class="t-name">Lights</div><div class="t-state">1 of 3 on · 75%</div></div></div>
      <div style="position:absolute;left:${n.x}px;top:${n.y}px;font-size:${n.s.toFixed(1)}px;line-height:${(n.s * 1.18).toFixed(1)}px;font-weight:600;letter-spacing:-0.012em;color:var(--ink);white-space:nowrap">Living Room</div>
      ${statusbar()}${navbar()}</div>`;
  };
  const caps = [
    ['0 ms', 'Touch on the room card. It lifts 2 % at once.'],
    ['100 ms', `Spring ${Math.round(frames[1].p * 100)} %. The card grows, its colour field becomes the backdrop; Home fades out behind it.`],
    ['200 ms', `Spring ${Math.round(frames[2].p * 100)} %. The name travels to the title, the room-light switch widens into the room-light bar, the palette has shifted. Cards start to rise.`],
    ['420 ms', 'Settled. Cards rise in by 24 dp. Back gesture plays the same frames in reverse, following the finger.'],
  ];
  const body = `<div style="display:flex;gap:28px;padding:28px;background:#e9e6e1;width:${4 * 412 + 5 * 28}px;align-items:flex-start">${frames.map((f, i) => `<div style="width:412px;flex:none"><div style="border-radius:28px;overflow:hidden;box-shadow:0 0 0 1px rgba(0,0,0,.12)">${frameHtml(f)}</div><div class="caption" data-nocheck style="margin-top:14px;font-size:16px;line-height:20px">${caps[i][0]}</div><div class="caption" data-nocheck style="font-weight:400;font-size:14px;line-height:19px;margin-top:2px">${caps[i][1]}</div></div>`).join('')}</div>`;
  return page(body, { width: 4 * 412 + 5 * 28 });
}

// ---------- lock hold storyboard ----------
function lockHold() {
  const lk = D.tidyRooms.find((r) => r.key === 'hallway').groups[0].cards.find((c) => c.type === 'lock');
  const tv = U.themeVars({ room: { h: tidyHues.Hallway, cs: C.GENERATED_CHROMA }, theme: 'light' });
  const fr = [
    ['Rest', 'Locked. A tap alone does nothing to the lock.', { c: lk }],
    ['Tap', 'A short tap shows how it works, with one tick.', { c: lk, ui: 'pressed', stateOverride: 'Hold to unlock' }],
    ['Hold 0.4 s', 'The card lights at touch-down and fills from the left.', { c: lk, hold: 0.33, stateOverride: 'Keep holding' }],
    ['Hold 0.9 s', 'Three ticks mark a quarter, half and three quarters.', { c: lk, hold: 0.75, stateOverride: 'Keep holding' }],
    ['1.2 s, full', 'Command sent; confirm haptic; the ring waits for Home Assistant.', { c: { ...lk, on: true }, ui: 'pending', pendingText: 'Unlocking' }],
    ['Unlocked', 'Lit, open lock. The status line now says Front door unlocked.', { c: { ...lk, on: true, locked: false } }],
  ];
  const cell = ([t, s, o]) => `<div><div>${cardHtml(o.c, { ui: o.ui, hold: o.hold, stateOverride: o.stateOverride, pendingText: o.pendingText })}</div><div class="caption" data-nocheck style="margin-top:8px;color:var(--ink)">${t}</div><div class="caption" data-nocheck style="font-weight:400;color:var(--ink2);margin-top:2px">${s}</div></div>`;
  const early = cardHtml(lk, { size: 'wide', hold: 0.42, stateOverride: 'Hold longer' });
  const body = `<div class="phone tall" style="${tv.css}"><div class="bd"></div>${statusbar()}<div class="scroll" style="padding-top:44px">
    <div class="t-title">Front Door Lock</div><div class="t-body" style="color:var(--ink2);margin:4px 0 20px">Press and hold, 1.2 s. On a lock card, holding operates the lock; edit mode opens from a long press anywhere else.</div>
    <div class="grid" style="row-gap:20px">${fr.map(cell).join('')}</div>
    <div style="margin-top:20px">${early}<div class="caption" data-nocheck style="margin-top:8px;color:var(--ink)">Released at 0.5 s</div><div class="caption" data-nocheck style="font-weight:400;color:var(--ink2);margin-top:2px">The fill drains back in 200 ms with a soft reject haptic. Nothing is sent.</div></div>
  </div>${navbar()}</div>`;
  return page(body);
}

// ---------- registry (continued) ----------
add('11-edit-home', () => editHomeScreen());
add('11-edit-home-backdrop', () => editHomeScreen({ overlay: backdropAccentSheet() }));
add('11-edit-home-reset', () => editHomeScreen({ overlay: resetSheet() }));
add('12-edit-room', () => editRoomScreen());
add('12-edit-room-card', () => editRoomScreen({ overlay: cardEditSheet() }));
add('12-edit-room-backdrop', () => editRoomScreen({ overlay: roomBackdropSheet() }));
add('13-add-card', () => addCardScreen());
add('14-transition', () => transitionStoryboard(), { width: 4 * 412 + 5 * 28, height: 1040, fullPage: true });
add('15-states-reconnecting', () => homeScreen({ theme: 'light', greetingHtml: `<span style="display:flex;align-items:center;gap:8px;color:var(--ink)">${U.ring(0.3)}Reconnecting to Home Assistant</span>` }));
add('15-states-offline', () => offlineHome());
add('15-states-error', () => roomScreen({ key: 'kitchen', theme: 'light', ui: { 'light.kitchen_ceiling': 'error' }, mutate: (r) => { r.lightsOn = 0; r.brightness = 0; r.groups[0].cards[0].on = false; return r; } }));
add('15-states-unavailable', () => roomScreen({ inst: 'grown', key: 'weitere', lang: 'de', theme: 'dark' }));
add('15-states-empty-room', () => emptyRoom());
add('15-states-first-start', () => homeScreen({ theme: 'light', firstStart: true, ui: {} }));
add('16-home-font-200', () => homeScreen({ theme: 'light', fs: 2 }));
add('17-lock-hold', () => lockHold(), { fullPage: true });
