// Room transition storyboard, connection and error states, 200 % font, lock hold.
'use strict';
const { palette, HUES, vars } = require('./palette');
const { card, phone, esc, icon, roomCard } = require('./ui');
const { T, st } = require('./data');
const { build } = require('./model');
const { roomScreen, homeTidy, tidyFavourites } = require('./screens');
const { sheet } = require('./screens2');

const lerp = (a, b, p) => a + (b - a) * p;

// ---------- 14 room transition ----------
// Card rect on Home (from 01-home-light) -> full screen. p is the eased progress of the shared spring.
const CARD = { x: 20, y: 685, w: 324, h: 216, r: 28 };
function transitionFrame(p, pressed) {
  if (p === 0) return homeTidy({ roomOpts: { style: pressed ? 'transform:scale(.98)' : '' } });
  const home = palette(HUES.paper, 'light'), room = palette(HUES.clay, 'light');
  const x = lerp(CARD.x, 0, p), y = lerp(CARD.y, 0, p), w = lerp(CARD.w, 412, p), h = lerp(CARD.h, 915, p), r = lerp(CARD.r, 0, Math.min(1, p * 1.15));
  // The room rides with the top edge of the growing card; its header parts travel inside it.
  const groupsOpacity = Math.max(0, (p - 0.55) / 0.45), groupsShift = (1 - p) * 48;
  const sliderOpacity = Math.max(0, (p - 0.5) / 0.5);
  const inner = roomScreen({ theme: 'light' }).replace('<div class="phone ', '<div class="phone tr-inner ');
  const nameSize = lerp(26, 40, p);
  const nameTop = lerp(CARD.h - 20 - 20 - 4 - 30, 116, p), nameLeft = lerp(20, 20, p);
  const pd = Math.min(1, p * 1.3); // the switch leads the clip slightly so it never crosses the slider
  const discLeft = lerp(CARD.w - 20 - 64, 20, pd), discTop = lerp(CARD.h - 20 - 64, 228, pd);
  const metaTop = nameTop + nameSize * 1.1 + lerp(4, 8, p);
  const fieldH = lerp(CARD.h, 300, p);
  const homeLayer = homeTidy({ homeStyle: `opacity:${Math.max(0, 1 - p * 1.8)};transform:scale(${lerp(1, 0.94, p)});transform-origin:180px 790px` });
  return `<div style="position:relative;width:412px;height:915px;overflow:hidden">
    ${homeLayer}
    <div style="position:absolute;inset:0;background:${room.bg};opacity:${Math.min(1, p * 1.3)}" data-nocheck></div>
    <div style="position:absolute;inset:0;clip-path:inset(${y}px ${412 - x - w}px ${915 - y - h}px ${x}px round ${r}px)">
      <style>.tr-inner .room-top h1,.tr-inner .room-top .meta,.tr-inner .roomlight .lightdisc{visibility:hidden}
      .tr-inner .slider{opacity:${sliderOpacity}} .tr-inner .groups{opacity:${groupsOpacity};transform:translateY(${groupsShift}px)}
      .tr-inner .navrow{opacity:${Math.max(0, (p - 0.6) / 0.4)}} .tr-inner .statusbar{visibility:hidden}
      .tr-inner .room-top{background:transparent} .tr-inner .scroll{background:linear-gradient(${room.field} ${fieldH}px, transparent 0)}</style>
      <div style="position:absolute;left:${x}px;top:${y}px;width:412px;height:915px">
        ${inner}
        <div style="${vars(room)};position:absolute;left:${nameLeft}px;top:${nameTop}px;color:var(--fieldInk);font-size:${nameSize}px;line-height:1.1;font-weight:520;letter-spacing:-0.015em">Living Room</div>
        <div style="${vars(room)};position:absolute;left:${nameLeft}px;top:${metaTop}px;color:var(--fieldInkMuted)" class="t-state">${p < 0.5 ? '21.3° · 1 light on' : '21.3° · 46% humidity'}</div>
        <span class="lightdisc on" style="${vars(room)};position:absolute;left:${discLeft}px;top:${discTop}px">${icon('lightbulb', 28)}</span>
        ${p < 0.4 ? `<span style="${vars(room)};position:absolute;left:20px;top:20px;color:var(--fieldInk);opacity:${1 - p * 2.5}">${icon('sofa', 32)}</span>` : ''}
      </div>
    </div>
    <div style="position:absolute;left:0;right:0;top:0;${vars(p < 0.15 ? home : room)}">${require('./ui').statusbar()}</div>
  </div>`;
}

// ---------- 15 states ----------
function notice(ic, text, spin) {
  return `<div class="notice">${spin ? '<span class="dotspin"></span>' : icon(ic, 20)}<span class="t-state">${esc(text)}</span></div>`;
}
function disabledFavs() {
  return tidyFavourites('en').map((c) => Object.assign(c, { mode: 'disabled', wasOn: c.on, on: false }));
}
function stateReconnecting() {
  return homeTidy({ notice: notice(null, 'Connection lost. Reconnecting…', true), cardsOverride: disabledFavs(), roomOpts: { disabled: true } });
}
function stateOffline() {
  return homeTidy({ notice: notice('wifi-off', 'No network. Showing the home as of 18:32.'), cardsOverride: disabledFavs(), roomOpts: { disabled: true } });
}
function stateError() {
  return roomScreen({ cardTweak: { floor: { mode: 'error', state: 'Didn’t respond' } } });
}
function stateUnavailable() {
  const lang = 'de', t = T[lang];
  const b = build('grown', lang, null);
  const p = palette(HUES.stone, 'light', 'brass');
  const groups = [
    ['Keller', [b('detector', 'binary_sensor.kellerfenster', 's', { name: 'Kellerfenster' }), b('sensor', 'sensor.thermometer_keller_temperature', 's', { name: 'Thermometer' }), b('detector', 'binary_sensor.wassermelder_keller', 's', { name: 'Wassermelder' })]],
    ['Licht', [b('light', 'light.hue_color_lamp_3', 's', { mode: 'unavailable', on: false, state: t.unavailable, name: 'Hue color lamp 3' }), b('light', 'light.hue_color_lamp_2', 's'), b('light', 'light.steckdose_weihnachtsbaum', 's', { name: 'Weihnachtsbaum' })]],
  ];
  const top = `<div class="room-top" style="${vars(p)}"><div class="navrow"><span class="iconbtn">${icon('arrow-left', 24)}</span></div>
    <h1 class="t-display" style="margin-top:20px">Weitere</h1>
    <div class="roomlight"><span class="lightdisc on">${icon('lightbulb', 28)}</span><div class="slider on" style="--fill:100%"><div class="sfill"></div><span class="t-label">Licht</span><span class="t-state">1 von 13 an</span></div></div></div>`;
  const body = top + `<div class="groups">${groups.map(([g, cs]) => `<div class="group"><div class="group-title t-heading">${g}</div><div class="grid">${cs.map(card).join('')}</div></div>`).join('')}</div>`;
  const inner = `<div class="head"><span class="lightdisc" style="width:48px;height:48px;background:var(--sunk)">${icon('grid-2x2', 24)}</span><div class="txt"><div class="t-title">Kellerfenster</div><div class="t-state muted">Nicht erreichbar</div></div></div>
    <div class="t-body" style="margin-top:12px">Home Assistant bekommt von diesem Sensor gerade keine Meldung. Meist hilft eine neue Batterie oder ein kürzerer Funkweg.</div>
    <div style="display:flex;gap:12px;margin-top:24px"><span class="btn main t-label" style="flex:1">OK</span></div>`;
  return phone({ p, body, overlay: sheet(inner), extraClass: 'edge' });
}
function stateEmptyRoom() {
  const p = palette(HUES.olive, 'light', 'brass');
  const body = `<div class="room-top"><div class="navrow"><span class="iconbtn">${icon('arrow-left', 24)}</span></div>
    <h1 class="t-display" style="margin-top:28px">Guest Room</h1></div>
    <div style="padding:120px 40px 0;display:flex;flex-direction:column;align-items:center;gap:20px;text-align:center">
      <span style="width:96px;height:96px;border-radius:48px;display:grid;place-items:center;background:var(--surface);color:var(--ink)">${icon('square-plus', 32)}</span>
      <div class="t-heading">Nothing here yet</div>
      <span class="btn main t-label" style="min-width:200px">${icon('plus', 20)}Add card</span></div>`;
  return phone({ p, body, extraClass: 'edge' });
}
function stateFirstStart() {
  const tip = `<div class="notice" style="padding-right:4px;align-items:center">${icon('hand', 20)}<span class="t-state" style="flex:1;padding:12px 0">Set up from Home Assistant. Press and hold anywhere to change it.</span><span class="btn ghost t-label" style="padding:0 16px">OK</span></div>`;
  return homeTidy({ notice: tip });
}

// ---------- 17 lock hold ----------
function lockHold() {
  const t = T.en;
  const p = palette(HUES.stone, 'light', 'brass');
  const b = build('tidy', 'en', 'Hallway');
  const base = () => b('lock', 'lock.front_door_lock', 'w', { name: 'Front Door' });
  const steps = [
    ['0.0 s', 'At rest', 'Locked. Long press elsewhere opens edit mode; on a lock it starts the hold.', base()],
    ['tap', 'A short tap only explains', 'Light tick, card bounces, hint for 2 s. Nothing moves.', Object.assign(base(), { state: t.holdToUnlock, mode: 'pressed' })],
    ['0.3 s', 'Holding', 'Card turns soft accent at touch-down; the fill grows over 1.2 s.', Object.assign(base(), { hold: 25, state: t.keepHolding, mode: 'pressed' })],
    ['0.9 s', 'Holding', 'Ticks at 1/3 and 2/3. Lifting the finger now drains the fill: “Still locked”.', Object.assign(base(), { hold: 75, state: t.keepHolding, mode: 'pressed' })],
    ['1.2 s', 'Command sent', 'Strong haptic. Pending until Home Assistant confirms.', Object.assign(base(), { mode: 'pending', on: true, solid: true, icon: 'lock-open', state: t.unlocking })],
    ['2.1 s', 'Unlocked', 'Accent marks the active state. Locking again is the same hold.', Object.assign(base(), { mode: 'on', on: true, solid: true, icon: 'lock-open', state: t.unlocked })],
    ['0.7 s, released', 'Released early', 'Fill drains in 200 ms; nothing is sent.', Object.assign(base(), { state: t.stillLocked })],
  ];
  const body = `<div class="room-top" style="padding-bottom:20px"><div class="navrow"><span class="iconbtn">${icon('arrow-left', 24)}</span></div>
    <h1 class="t-display" style="margin-top:8px">Hallway</h1><div class="meta t-state">Front door lock · press and hold</div></div>
    <div style="padding:16px 20px 0">${steps.map(([tm, h, n, c]) => `<div style="margin-bottom:18px"><div style="display:flex;gap:10px;align-items:baseline;margin-bottom:8px"><span class="t-label tnum" style="min-width:56px">${tm}</span><span class="t-name">${h}</span></div>
      <div class="grid" style="padding:0">${card(c)}</div><div class="t-meta muted" style="margin-top:6px">${n}</div></div>`).join('')}</div>`;
  return `<div class="phone full edge" style="${vars(p)};--fs:1">${body.replace('<div class="room-top"', '<div class="room-top" style="padding-top:24px;padding-bottom:20px"')}</div>`;
}

function more() {
  return [
    { name: '14-transition', title: 'Room transition · the card grows into the room', subtitle: 'One spring (stiffness 380, damping ratio 0.86, ~400 ms) drives clip, name, light switch and palette together. The back gesture plays it in reverse under the finger. With “Remove animations”: 120 ms cross-fade.',
      frames: [
        { name: '14-frame-1', html: transitionFrame(0, true), caption: '0 ms · touch', note: 'Card presses in to 0.98. Haptic tick on release.' },
        { name: '14-frame-2', check: false, html: transitionFrame(0.32), caption: '120 ms · grows', note: 'The card’s clip grows from its own rect; corners 28 → 18. Name and light switch travel. Home fades and recedes to 0.94.' },
        { name: '14-frame-3', check: false, html: transitionFrame(0.74), caption: '240 ms · palette shifts', note: 'Backdrop moves from Paper to the room’s Clay in the same motion. Room light slider and groups fade in, rising 48 → 12 dp.' },
        { name: '14-frame-4', html: roomScreen({ theme: 'light' }), caption: '400 ms · the room', note: 'Settled. Input was never blocked: a tap during the motion lands on the final layout.' },
      ] },
    { name: '15-states', title: 'States · connection, failure, unavailable, empty, first start', subtitle: 'The screen always stays. Notices are one quiet line; failures are said on the card that failed.',
      frames: [
        { name: '15-reconnecting', html: stateReconnecting(), caption: 'Reconnecting', note: 'Home Assistant went away. Last state stays, controls rest muted until the link is back.' },
        { name: '15-offline', html: stateOffline(), caption: 'Offline', note: 'The phone has no network. Same screen, the notice says how old it is.' },
        { name: '15-error', html: stateError(), caption: 'Error after a failed command', note: 'Floor Lamp was tapped on, did not answer in 5 s: the card returns to Off and says so in the warning colour.' },
        { name: '15-unavailable', html: stateUnavailable(), caption: 'Unavailable (grown, German)', note: 'Outlined card, no command. A tap opens the reason in plain words.' },
        { name: '15-empty-room', html: stateEmptyRoom(), caption: 'Empty room', note: 'A room made in edit mode, before its first card.' },
        { name: '15-first-start', html: stateFirstStart(), caption: 'First start', note: 'Finished home at once. One note, shown once, tells about press and hold.' },
      ] },
    { name: '16-home-font-200', html: homeTidy({ fs: 2 }) },
    { name: '17-lock-hold', html: lockHold(), full: true, h: 915 },
  ];
}
module.exports = { more };
