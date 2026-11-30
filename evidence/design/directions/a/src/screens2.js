// Sheets, edit mode, add card, transition, states, 200 % font and the lock hold.
'use strict';
const { palette, HUES, vars, ACCENTS } = require('./palette');
const { oklch } = require('./color');
const { card, roomCard, phone, photo, esc, icon, homeHeader, weather } = require('./ui');
const { T, st, weather: wx } = require('./data');
const { build, TIDY_ROOMS, roomSummary } = require('./model');
const { roomScreen, homeTidy, PH, tidyFavourites } = require('./screens');

const lp = (theme = 'light') => palette(HUES.clay, theme, 'brass');
const sheet = (inner, extra = '') => `<div class="scrim"></div><div class="sheet" ${extra}><div class="grab"></div>${inner}</div>`;
const head = (ic, title, sub, right = '') => `<div class="head"><span class="lightdisc" style="width:48px;height:48px;background:var(--sunk)">${icon(ic, 24)}</span>
  <div class="txt"><div class="t-title">${esc(title)}</div><div class="t-state muted">${esc(sub)}</div></div>${right}</div>`;

// ---------- 09 light sheet ----------
function lightSheet() {
  const whites = [['Candle', 0.82, 0.10, 62], ['Warm', 0.86, 0.08, 70], ['Soft', 0.90, 0.055, 76], ['Neutral', 0.94, 0.028, 85], ['Daylight', 0.965, 0.012, 230]];
  const hues = [25, 50, 75, 105, 140, 170, 200, 230, 260, 290, 320, 350];
  const inner = `${head('lamp-floor', 'Floor Lamp', 'Living Room', `<span class="lightdisc on">${icon('lightbulb', 28)}</span>`)}
    <div class="sec"><div class="sec-title"><span class="t-heading">Brightness</span><span class="t-value tnum">60%</span></div>
      <div class="slider on" style="--fill:60%"><div class="sfill"></div><span>${icon('sun', 20)}</span><span>${icon('sun', 28)}</span></div></div>
    <div class="sec"><div class="sec-title"><span class="t-heading">White</span></div>
      <div class="swatches" style="justify-content:space-between">${whites.map(([n, L, C, H], i) => `<div class="sw ${i === 1 ? 'sel' : ''}"><span class="dot" style="background:${oklch(L, C, H)}"></span><span class="t-meta">${n}</span></div>`).join('')}</div></div>
    <div class="sec"><div class="sec-title"><span class="t-heading">Colour</span></div>
      <div class="swatches" style="justify-content:space-between;row-gap:12px">${hues.map((h) => `<div class="sw" style="width:48px"><span class="dot" style="background:${oklch(0.76, 0.095, h)}"></span></div>`).join('')}</div></div>`;
  return roomScreen({ theme: 'light', overlay: sheet(inner) });
}

// ---------- 10 climate, cover, media ----------
function climateSheet() {
  const inner = `${head('thermometer', 'Thermostat', 'Living Room · Heating')}
    <div style="display:flex;align-items:center;justify-content:space-between;margin-top:28px">
      <span class="roundbtn">${icon('minus', 28)}</span>
      <div style="text-align:center"><div class="t-meta muted">Set to</div><div class="t-value-l" style="font-size:calc(64px*var(--fs));line-height:calc(68px*var(--fs))">21.0°</div><div class="t-state muted">Now 20.6°</div></div>
      <span class="roundbtn">${icon('plus', 28)}</span></div>
    <div class="sec"><div class="sec-title"><span class="t-heading">Mode</span></div>
      <div class="seg"><div class="sel t-label">${icon('flame', 20)}Heat</div><div class="t-label">${icon('refresh-cw', 20)}Auto</div><div class="t-label">${icon('power', 20)}Off</div></div></div>
    <div class="sec"><div class="sec-title"><span class="t-heading">Preset</span></div>
      <div class="seg"><div class="sel t-label">${icon('house', 20)}Home</div><div class="t-label">${icon('door-open', 20)}Away</div></div></div>`;
  return roomScreen({ theme: 'light', overlay: sheet(inner) });
}
function coverSheet() {
  const inner = `${head('blinds', 'Blinds', 'Living Room · Open')}
    <div style="display:flex;gap:24px;align-items:stretch;margin-top:24px">
      <div style="position:relative;width:148px;height:300px;border-radius:20px;background:var(--sunk);overflow:hidden;flex:none">
        <div style="position:absolute;left:0;right:0;bottom:0;height:100%;background:var(--accent)"></div>
        <div style="position:absolute;left:0;right:0;top:0;height:14px;background:var(--onAccent);opacity:.18"></div>
        <div style="position:absolute;left:50%;top:22px;margin-left:-20px;width:40px;height:4px;border-radius:2px;background:var(--onAccent);opacity:.5"></div>
        <div style="position:absolute;left:0;right:0;bottom:16px;text-align:center;color:var(--onAccent)" class="t-value">100%</div></div>
      <div style="display:flex;flex-direction:column;justify-content:space-between;flex:1">
        <div class="btn t-label" style="justify-content:flex-start;min-height:64px">${icon('chevrons-up', 24)}Open</div>
        <div class="btn t-label" style="justify-content:flex-start;min-height:64px">${icon('square', 24)}Stop</div>
        <div class="btn t-label" style="justify-content:flex-start;min-height:64px">${icon('chevrons-down', 24)}Close</div></div></div>
`;
  return roomScreen({ theme: 'light', overlay: sheet(inner) });
}
function mediaSheet() {
  const s = st('tidy', 'media_player.living_room_speaker').attributes;
  const mm = (x) => `${Math.floor(x / 60)}:${String(x % 60).padStart(2, '0')}`;
  const pos = s.media_position, dur = s.media_duration;
  const inner = `${head('speaker', 'Speaker', 'Living Room · Playing')}
    <div style="display:flex;gap:16px;align-items:flex-end;margin-top:20px">
      <div style="width:120px;height:120px;border-radius:16px;background:var(--sunk);overflow:hidden;flex:none"><div style="width:100%;height:100%;background:url('file:///home/user/Eule-workspace/evidence/ha-lab/fixtures/tidy/images/media_player.living_room_speaker.jpg') center/cover;filter:grayscale(1) contrast(.8) brightness(1.15);mix-blend-mode:multiply"></div></div>
      <div><div class="t-title">${esc(s.media_title)}</div><div class="t-state muted">${esc(s.media_artist)} · ${esc(s.media_album_name)}</div></div></div>
    <div style="margin-top:20px"><div style="height:4px;border-radius:2px;background:var(--sunk);position:relative"><div style="position:absolute;left:0;top:0;bottom:0;width:${(pos / dur) * 100}%;border-radius:2px;background:var(--ink)"></div></div>
      <div style="display:flex;justify-content:space-between;margin-top:6px" class="t-meta muted"><span>${mm(pos)}</span><span>${mm(dur)}</span></div></div>
    <div style="display:flex;align-items:center;justify-content:center;gap:28px;margin-top:8px">
      <span class="iconbtn" style="width:56px;height:56px">${icon('skip-back', 28)}</span><span class="roundbtn main" style="width:72px;height:72px;border-radius:36px">${icon('pause', 32)}</span><span class="iconbtn" style="width:56px;height:56px">${icon('skip-forward', 28)}</span></div>
    <div class="sec"><div class="slider" style="--fill:25%;background:var(--sunk)"><div class="sfill" style="background:var(--ink);opacity:.14"></div><span>${icon('volume-1', 24)}</span><span class="t-state">Volume 25%</span></div></div>`;
  return roomScreen({ theme: 'light', overlay: sheet(inner) });
}

// ---------- 11 edit Home ----------
function editHome() {
  const t = T.en;
  const p = palette(HUES.paper, 'light', 'brass');
  const favs = tidyFavourites('en');
  favs[0].grip = true; favs[0].state = '75% · pinned';
  favs[2].grip = true; favs[3].grip = true;
  const lifted = Object.assign({}, favs[1], { grip: true, extraClass: 'lifted', style: 'position:absolute;left:214px;top:62px;width:180px;z-index:6' });
  const rooms = TIDY_ROOMS.map((r) => roomSummary('tidy', 'en', r));
  const body = `<div class="edit-head"><span class="t-title">Edit Home</span><span class="btn main t-label" style="min-height:48px">${icon('check', 20)}Done</span></div>
    <div class="section" style="margin-top:8px"><div class="section-head"><span class="t-heading">${t.favourites}</span><span class="t-state muted">Pinned first, then most used</span></div>
      <div class="grid" style="position:relative">${card(favs[0])}<div class="slot"></div>${card(favs[2])}${card(favs[3])}${card(lifted)}</div></div>
    <div class="section" style="margin-top:24px"><div class="section-head"><span class="t-heading">Weather</span></div>
      <div style="margin:0 20px;border-radius:20px;background:var(--surface);display:flex;align-items:center;gap:12px;padding:0 8px 0 16px;min-height:64px">${icon('cloud', 24)}<span class="t-name" style="flex:1">Shown on Home</span>
        <span class="btn t-label" style="min-height:48px">${icon('eye-off', 20)}Hide</span></div></div>
    <div class="section" style="margin-top:24px"><div class="section-head"><span class="t-heading">${t.rooms}</span><span class="t-state muted">Drag to reorder</span></div>
      <div class="roomrow">${rooms.slice(0, 2).map((r) => roomCard(r, 'light', 'brass', 'en', { grip: true })).join('')}</div></div>`;
  const bar = `<div class="editbar">${[['plus', 'Add card'], ['square-plus', 'New room'], ['palette', 'Backdrop'], ['rotate-ccw', 'Reset']].map(([i, l]) => `<div class="tool">${icon(i, 24)}<span class="t-meta">${l}</span></div>`).join('')}</div>`;
  return phone({ p, body, overlay: bar, extraClass: 'editing' });
}

// ---------- 12 edit room ----------
function editRoom() {
  const t = T.en;
  const b = build('tidy', 'en', 'Living Room');
  const hiddenTv = Object.assign(b('light', 'light.tv_backlight', 's'), { mode: 'unavailable', state: 'Hidden', icon: 'eye-off', noGrip: true, extraClass: 'ghost' });
  const groups = [
    [t.groups.lights, [b('light', 'light.living_room_ceiling', 'w'), Object.assign(b('light', 'light.floor_lamp', 's'), { extraClass: 'sel' }), hiddenTv]],
    [t.groups.media, [b('media', 'media_player.living_room_speaker', 'w')]],
  ];
  const tray = `<div class="sheet" style="padding-bottom:36px;box-shadow:0 -1px 0 var(--line)"><div class="grab"></div>
    <div style="display:flex;align-items:center;justify-content:space-between;min-height:48px"><span class="t-title">Floor Lamp</span><span class="t-state muted">Light · Living Room</span></div>
    <div class="seg" style="margin-top:12px"><div class="sel t-label">Small</div><div class="t-label">Wide</div><div class="t-label">Large</div></div>
    <div style="display:grid;grid-template-columns:repeat(5,1fr);gap:8px;margin-top:16px">${[['pencil-line', 'Rename'], ['shapes', 'Icon'], ['image', 'Image'], ['pin', 'Pin'], ['eye-off', 'Hide']].map(([i, l]) => `<div class="btn" style="flex-direction:column;min-height:72px;padding:0;gap:6px">${icon(i, 24)}<span class="t-meta">${l}</span></div>`).join('')}</div></div>`;
  const topExtra = `<div style="display:flex;gap:8px;margin-top:16px"><span class="chip t-label" style="background:var(--surface)">${icon('pencil-line', 20)}Rename</span><span class="chip t-label" style="background:var(--surface)">${icon('palette', 20)}Backdrop and accent</span></div>`;
  let html = roomScreen({ theme: 'light', groups, edit: true, overlay: tray, topExtra });
  html = html.replace(/<div class="navrow">[\s\S]*?<\/div>/, `<div class="navrow" style="justify-content:space-between;margin-right:-4px"><span class="t-name" style="margin-left:12px">Editing room</span><span class="btn main t-label" style="min-height:48px">${icon('check', 20)}Done</span></div>`);
  return html;
}
function editBackdrop() {
  const hueKeys = ['clay', 'ochre', 'olive', 'fern', 'teal', 'slate', 'heather', 'rose', 'stone', 'putty'];
  const inner = `<div class="head"><div class="txt"><div class="t-title">Backdrop and accent</div><div class="t-state muted">Living Room</div></div></div>
    <div class="sec" style="margin-top:12px"><div class="sec-title"><span class="t-heading">Backdrop</span></div>
      <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:12px">
        <div class="bdopt sel"><div class="bdprev" style="background:${palette(HUES.clay, 'light').field}"></div><span class="t-meta">Automatic</span></div>
        <div class="bdopt"><div class="bdprev" style="background:url('file:///home/user/Eule-workspace/evidence/ha-lab/fixtures/tidy/images/area-living_room.jpg') center/cover"></div><span class="t-meta">From Home Assistant</span></div>
        <div class="bdopt"><div class="bdprev" style="background:var(--sunk);display:grid;place-items:center">${icon('image', 28)}</div><span class="t-meta">Choose photo</span></div></div></div>
    <div class="sec"><div class="sec-title"><span class="t-heading">Colour</span><span class="t-state muted">Automatic: Clay</span></div>
      <div class="swatches" style="justify-content:space-between;row-gap:12px">${hueKeys.map((k, i) => `<div class="sw ${i === 0 ? 'sel' : ''}" style="width:56px"><span class="dot" style="background:${palette(HUES[k], 'light').field}"></span></div>`).join('')}</div></div>
    <div class="sec"><div class="sec-title"><span class="t-heading">Accent</span><span class="t-state muted">For the whole app</span></div>
      <div class="swatches" style="justify-content:space-between;gap:4px">${Object.entries(ACCENTS).map(([k, a], i) => `<div class="sw ${i === 0 ? 'sel' : ''}"><span class="dot" style="background:${palette(HUES.paper, 'light', k).accent}"></span><span class="t-meta">${a.name}</span></div>`).join('')}</div></div>
    <div class="sec" style="display:flex;justify-content:space-between;align-items:center;border-top:1px solid var(--line);padding-top:12px">
      <div><div class="t-name">Reset Living Room</div><div class="t-state muted">Automatic cards, names and backdrop</div></div><span class="btn t-label">${icon('rotate-ccw', 20)}Reset</span></div>`;
  return roomScreen({ theme: 'light', edit: true, overlay: sheet(inner) });
}
function editCard() {
  const icons = ['lamp-floor', 'lamp-ceiling', 'lamp-desk', 'lamp-wall-up', 'lightbulb', 'sofa', 'tv', 'flower-2', 'bed-double', 'toy-brick', 'heater', 'plug'];
  const inner = `<div class="head"><div class="txt"><div class="t-title">Floor Lamp</div><div class="t-state muted">Light · Living Room</div></div></div>
    <div class="sec" style="margin-top:8px"><div class="sec-title"><span class="t-heading">Name</span><span class="t-state muted">Automatic: Floor Lamp</span></div>
      <div class="textfield"><span class="t-body" style="flex:1">Reading lamp</span><span class="caret"></span>${icon('x', 20)}</div></div>
    <div class="sec"><div class="sec-title"><span class="t-heading">Icon</span><span class="t-state muted">Automatic: floor lamp</span></div>
      <div style="display:grid;grid-template-columns:repeat(6,1fr);gap:8px">${icons.map((i, k) => `<div style="height:56px;border-radius:16px;display:grid;place-items:center;background:${k === 0 ? 'var(--accent)' : 'var(--sunk)'};color:${k === 0 ? 'var(--onAccent)' : 'var(--ink)'}">${icon(i, 24)}</div>`).join('')}</div></div>
    <div class="sec"><div class="sec-title"><span class="t-heading">Image</span></div>
      <div style="display:flex;gap:12px"><span class="btn t-label" style="flex:1">${icon('image', 20)}Choose photo</span><span class="btn t-label" style="flex:1">${icon('rotate-ccw', 20)}Automatic</span></div></div>
    <div style="display:flex;gap:12px;margin-top:28px"><span class="btn ghost t-label" style="flex:1">Cancel</span><span class="btn main t-label" style="flex:2">Save</span></div>`;
  return roomScreen({ theme: 'light', edit: true, overlay: sheet(inner) });
}

// ---------- 13 add card ----------
function addCard() {
  const rows = [
    ['door-open', 'Patio Door', 'Living Room · Open', true],
    ['zap', 'Patio Door Battery', 'Living Room · 64% · usually left out', false],
    ['lamp-wall-up', 'Patio Wall Light', 'Garden · Off', false],
    ['shapes', 'Patio Wall Light Identify', 'Garden · Button · usually left out', false],
    ['zap', 'Patio Wall Light Firmware', 'Garden · Up to date · usually left out', false],
  ];
  const inner = `<div class="head"><div class="txt"><div class="t-title">Add card</div><div class="t-state muted">To Living Room</div></div></div>
    <div class="textfield" style="margin-top:8px">${icon('search', 24)}<span class="t-body" style="flex:1">patio</span><span class="caret"></span>${icon('x', 20)}</div>
    <div class="t-meta muted" style="margin:20px 0 4px">5 of 214 controls</div>
    ${rows.map(([i, n, m, shown]) => `<div class="list-row"><span class="ico">${icon(i, 24)}</span><div class="txt"><div class="t-name">${esc(n)}</div><div class="t-state muted">${esc(m)}</div></div>
      ${shown ? `<span class="btn ghost t-label" style="padding:0 8px">${icon('check', 20)}Shown</span>` : `<span class="btn t-label" style="padding:0 14px">${icon('plus', 20)}Add</span>`}</div>`).join('')}
    <div class="t-meta muted" style="margin-top:16px">Includes the controls the automatic layout leaves out.</div>`;
  return roomScreen({ theme: 'light', edit: true, overlay: sheet(inner, 'style="top:72px"') });
}

module.exports = { lightSheet, climateSheet, coverSheet, mediaSheet, editHome, editRoom, editBackdrop, editCard, addCard, lp, sheet };
